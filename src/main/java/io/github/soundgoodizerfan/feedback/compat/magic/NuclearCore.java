// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FEntities;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

/**
 * What a nuclear spell leaves standing in the world: a thrown fission orb counting down, an unstable core that pulls in before it blows,
 * a hot spot, or tainted ground. Server rules only, and never saved: a stopped server drops it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class NuclearCore extends Entity {

    public enum Kind {
        ORB, CORE, HOT, TAINT
    }

    /** Raises a body where one died on tainted ground, for the ground's owner. */
    public interface Rise {
        void at(ServerLevel level, LivingEntity owner, Vec3 at);
    }

    /** Set by the mod whose focus taints. */
    public static Rise rise = (level, owner, at) -> {
    };

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(NuclearCore.class, EntityDataSerializers.INT);

    @Nullable
    private Work work;
    private int life;

    public NuclearCore(EntityType<? extends NuclearCore> type, Level level) {
        super(type, level);
    }

    public static NuclearCore place(Work w, Kind kind, Vec3 at, int ticks) {
        NuclearCore core = new NuclearCore(FEntities.NUCLEAR_CORE.get(), w.level());
        core.work = w;
        core.life = Math.max(1, ticks);
        core.entityData.set(KIND, kind.ordinal());
        core.setPos(at.x, at.y, at.z);
        w.level().addFreshEntity(core);
        return core;
    }

    /** The orb thrown from the caster's eye along their look. */
    public static NuclearCore throwOrb(Work w) {
        NuclearCore orb = place(w, Kind.ORB, w.caster().getEyePosition().subtract(0, 0.25, 0), MagicTuning.FUSE_TICKS);
        orb.setDeltaMovement(w.caster().getLookAngle().scale(MagicTuning.ORB_SPEED * w.range()));
        return orb;
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    /** Sets a fused charge off now. */
    public void detonate() {
        if (work != null && !isRemoved()) {
            NuclearWorks.blast(work, position());
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = kind();
        if (kind == Kind.ORB) {
            if (!onGround())
                setDeltaMovement(getDeltaMovement().add(0, -MagicTuning.ORB_GRAVITY, 0));
            move(MoverType.SELF, getDeltaMovement());
            if (onGround() || horizontalCollision)
                setDeltaMovement(getDeltaMovement().scale(0.4));
        }
        if (!(level() instanceof ServerLevel level))
            return;
        if (work == null) {
            discard();
            return;
        }
        boolean fused = kind == Kind.ORB || kind == Kind.CORE;
        if (tickCount >= life) {
            if (fused)
                detonate();
            else
                discard();
            return;
        }
        if (fused) {
            int left = life - tickCount;
            if (left % (left > 20 ? 10 : 4) == 0)
                playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1f, 1.9f - left / 100f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(0.5), getZ(), 2, 0.3, 0.3, 0.3, 0.02);
            if (kind == Kind.CORE)
                pull(level);
        } else if (tickCount % MagicTuning.ZONE_STEP == 0)
            soakGround(level, kind);
    }

    private void pull(ServerLevel level) {
        double radius = MagicTuning.BOMB_RADIUS * work.radius();
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                e -> !e.getUUID().equals(work.caster().getUUID()) && e.isAlive() && !e.isSpectator() && !NuclearWorks.own(work, e))) {
            Vec3 way = position().subtract(body.position());
            if (way.lengthSqr() < 1 || way.lengthSqr() > radius * radius)
                continue;
            body.push(way.normalize().scale(MagicTuning.CORE_PULL * (float) tickCount / life));
            body.hurtMarked = true;
        }
    }

    private void soakGround(ServerLevel level, Kind kind) {
        boolean hot = kind == Kind.HOT;
        double radius = (hot ? MagicTuning.HOT_RADIUS : MagicTuning.TAINT_RADIUS) * work.radius();
        level.sendParticles(new DustParticleOptions(new Vector3f(0.45f, 1f, 0.3f), hot ? 1.4f : 0.9f), getX(), getY() + 0.15, getZ(),
                (int) (radius * 8), radius * 0.5, 0.05, radius * 0.5, 0);
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(radius),
                e -> e.isAlive() && !e.isSpectator())) {
            if (hot)
                NuclearWorks.hurt(work, body, MagicTuning.HOT_DAMAGE);
            Dose.give(body, (hot ? MagicTuning.HOT_DOSE : MagicTuning.TAINT_DOSE) * work.power());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !(dead instanceof Mob) || dead instanceof Raised
                || dead instanceof OwnableEntity owned && owned.getOwnerUUID() != null)
            return;
        for (NuclearCore core : level.getEntitiesOfClass(NuclearCore.class, dead.getBoundingBox().inflate(12),
                c -> c.kind() == Kind.TAINT && c.work != null)) {
            double radius = MagicTuning.TAINT_RADIUS * core.work.radius();
            if (core.distanceToSqr(dead) <= radius * radius) {
                // The owner as they are now: a player who died or came back since is a new body.
                LivingEntity owner = level.getServer().getPlayerList().getPlayer(core.work.caster().getUUID());
                if (owner != null)
                    rise.at(level, owner, dead.position());
                return;
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
