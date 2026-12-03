// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The glowing undead the Irradiated Husk spell raises: husks that fight what their raiser fights and what fights them, dose what stands
 * by them, drop nothing and crumble when their time is up. The ownership rides the mob's persistent data, so a saved one keeps it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class IrradiatedHusks {

    private static final String OWNER = "feedback_husk_owner", UNTIL = "feedback_husk_until";

    private IrradiatedHusks() {
    }

    public static void raise(Work w, Vec3 at, float damage, int ticks) {
        Husk husk = EntityType.HUSK.create(w.level());
        if (husk == null)
            return;
        husk.moveTo(at.x, at.y, at.z, w.caster().getYRot(), 0);
        if (!w.level().noCollision(husk))
            husk.moveTo(w.caster().getX(), w.caster().getY(), w.caster().getZ(), w.caster().getYRot(), 0);
        husk.finalizeSpawn(w.level(), w.level().getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
        husk.setBaby(false);
        husk.setCanPickUpLoot(false);
        var attack = husk.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null)
            attack.setBaseValue(Math.max(2, damage));
        CompoundTag data = husk.getPersistentData();
        data.putUUID(OWNER, w.caster().getUUID());
        data.putLong(UNTIL, w.level().getGameTime() + Math.round(ticks * w.power()));
        w.level().addFreshEntity(husk);
        husk.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
    }

    private static UUID owner(Entity entity) {
        return entity.getPersistentData().hasUUID(OWNER) ? entity.getPersistentData().getUUID(OWNER) : null;
    }

    /** Whether {@code body} is a husk {@code caster} raised, which their own nuclear spells pass over. */
    public static boolean owns(LivingEntity caster, LivingEntity body) {
        return caster.getUUID().equals(owner(body));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !(event.getEntity() instanceof Husk husk) || owner(husk) == null)
            return;
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.targetSelector.addGoal(1, new Serve(husk));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Husk husk) || !(husk.level() instanceof ServerLevel level) || husk.tickCount % 20 != 0
                || owner(husk) == null)
            return;
        if (level.getGameTime() >= husk.getPersistentData().getLong(UNTIL)) {
            level.sendParticles(ParticleTypes.POOF, husk.getX(), husk.getY(0.5), husk.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
            husk.discard();
            return;
        }
        LivingEntity target = husk.getTarget();
        if (target != null && husk.distanceToSqr(target) < 9)
            Dose.give(target, 6f);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (owner(event.getEntity()) != null)
            event.setCanceled(true);
    }

    private static final class Serve extends TargetGoal {

        private LivingEntity pick;

        Serve(Mob mob) {
            super(mob, false);
        }

        @Override
        public boolean canUse() {
            UUID id = owner(mob);
            if (id == null || !(mob.level() instanceof ServerLevel level) || !(level.getEntity(id) instanceof LivingEntity raiser))
                return false;
            pick = first(raiser.getLastHurtMob(), raiser.getLastHurtByMob(), mob.getLastHurtByMob(),
                    raiser instanceof Mob m ? m.getTarget() : null);
            return pick != null;
        }

        private LivingEntity first(LivingEntity... candidates) {
            UUID id = owner(mob);
            for (LivingEntity c : candidates)
                if (c != null && c.isAlive() && c != mob && !c.getUUID().equals(id) && !(id != null && id.equals(owner(c))))
                    return c;
            return null;
        }

        @Override
        public void start() {
            mob.setTarget(pick);
            super.start();
        }
    }
}
