// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.HashSet;
import java.util.Set;

import com.Polarice3.Goety.common.entities.ally.Summoned;

import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.Raised;
import io.github.soundgoodizerfan.feedback.compat.magic.SpellLook;
import io.github.soundgoodizerfan.feedback.core.Later;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The super mutant a ghoul grows into: a slow heavy brute whose ground slam runs along the ground to its target and throws what it
 * meets, breaking nothing. Struck down it lies and gets up again, unless it is set alight where it lies.
 *
 * <p>Taken from Goety (Polarice3; MIT, {@code com/Polarice3/**} only): the {@code Summoned} servant it extends. The slam and the getting
 * up follow the way the mutant zombie of the Mutant Creatures mod fights, as a player knows it; none of its code or assets was read or
 * taken.
 */
class SuperMutant extends Summoned implements Raised {

    private static final EntityDataAccessor<Boolean> DOWNED = SynchedEntityData.defineId(SuperMutant.class, EntityDataSerializers.BOOLEAN);

    /** Entity events the clients play animations from, clear of vanilla's. */
    private static final byte PUNCH_RIGHT = 110, PUNCH_LEFT = 111, SLAM = 112, ROAR = 113, BIRTH = 114, FALL = 115, RISE = 116;
    /** How long each lasts, ticks. */
    static final int PUNCH_TICKS = 14, SLAM_TICKS = MagicTuning.SLAM_WINDUP + MagicTuning.SLAM_RECOVER, ROAR_TICKS = 24, BIRTH_TICKS = 44,
            FALL_TICKS = 22, GET_UP_TICKS = 28, RISE_TICKS = GET_UP_TICKS + ROAR_TICKS;

    private int downed;
    private long nextSlam, nextRoar;
    /** Server: ticks it stands still through a roar, its birth or its getting up; ticks to the slam's impact; where that slam runs. */
    private int busy, slamIn, slamLength;
    private Vec3 slamWay = Vec3.ZERO;
    private boolean leftNext;
    /** Client: the animation last told of, and the tick it began. */
    private byte anim;
    private int animAt;

    SuperMutant(EntityType<? extends Summoned> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 150).add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    public void setConfigurableAttributes() {
    }

    static boolean room(ServerLevel level, LivingEntity owner) {
        for (ServerLevel each : level.getServer().getAllLevels())
            if (!each.getEntities(GoetyEntities.SUPER_MUTANT.get(), mutant -> mutant.isAlive() && mutant.raisedBy(owner)).isEmpty())
                return false;
        return true;
    }

    static void grow(ServerLevel level, LivingEntity owner, LivingEntity from) {
        SuperMutant mutant = GoetyEntities.SUPER_MUTANT.get().create(level);
        if (mutant == null)
            return;
        mutant.moveTo(from.getX(), from.getY(), from.getZ(), from.getYRot(), 0);
        mutant.setTrueOwner(owner);
        mutant.setPersistenceRequired();
        level.addFreshEntity(mutant);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, from.getX(), from.getY(1), from.getZ(), 1, 0, 0, 0, 0);
        SpellLook.RISE.at(level, mutant, mutant.position(), 2.2);
        mutant.act(BIRTH, BIRTH_TICKS);
        // It roars once it has stood.
        Later.in(BIRTH_TICKS - ROAR_TICKS, () -> mutant.roar());
    }

    private void act(byte what, int still) {
        busy = still;
        getNavigation().stop();
        level().broadcastEntityEvent(this, what);
    }

    private void roar() {
        if (isAlive() && !isDowned() && level() instanceof ServerLevel level)
            SpellLook.cue(level, position(), "mutant_roar", 2f, 1f);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Slam());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWNED, false);
    }

    boolean isDowned() {
        return entityData.get(DOWNED);
    }

    private void setDowned(int ticks) {
        if (ticks > 0) {
            busy = 0;
            slamIn = 0;
        }
        downed = ticks;
        entityData.set(DOWNED, ticks > 0);
    }

    @Override
    public boolean raisedBy(LivingEntity caster) {
        return caster.getUUID().equals(getOwnerId());
    }

    @Override
    public void soak(float dose) {
        if (!isDowned())
            heal(dose / MagicTuning.DOSE_PER_HEAL);
    }

    private static boolean finishes(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return (!isDowned() || finishes(source)) && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isDowned() && !isOnFire() && !finishes(source)) {
            setHealth(1f);
            setDowned(MagicTuning.DOWNED_TICKS);
            setTarget(null);
            getNavigation().stop();
            level().broadcastEntityEvent(this, FALL);
            if (level() instanceof ServerLevel level)
                SpellLook.cue(level, position(), "mutant_fall", 2f, 1f);
            return;
        }
        super.die(source);
    }

    @Override
    protected boolean isImmobile() {
        return isDowned() || busy > 0 || slamIn > 0 || super.isImmobile();
    }

    @Override
    public void setTarget(LivingEntity target) {
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (level().isClientSide || target == null || getTarget() != target || before != null || isDowned() || busy > 0 || slamIn > 0
                || !onGround() || level().getGameTime() < nextRoar)
            return;
        nextRoar = level().getGameTime() + MagicTuning.ROAR_COOLDOWN;
        lookAt(target, 180f, 30f);
        act(ROAR, ROAR_TICKS);
        roar();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!level().isClientSide) {
            leftNext = !leftNext;
            level().broadcastEntityEvent(this, leftNext ? PUNCH_LEFT : PUNCH_RIGHT);
            if (level() instanceof ServerLevel level)
                SpellLook.cue(level, position(), "mutant_swing", 1.5f, 1f);
        }
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id < PUNCH_RIGHT || id > RISE) {
            super.handleEntityEvent(id);
            return;
        }
        anim = id;
        animAt = tickCount;
    }

    private float since(byte what, float partialTick) {
        return anim == what ? tickCount + partialTick - animAt : Float.MAX_VALUE;
    }

    /** Ticks into a hook of this arm, or a huge number. */
    float punching(boolean left, float partialTick) {
        return since(left ? PUNCH_LEFT : PUNCH_RIGHT, partialTick);
    }

    float slamming(float partialTick) {
        return since(SLAM, partialTick);
    }

    float born(float partialTick) {
        return since(BIRTH, partialTick);
    }

    /** Ticks into a roar, whether at new prey, at the end of its birth or once it is up again; else a huge number. */
    float roaring(float partialTick) {
        float t = since(ROAR, partialTick);
        if (anim == BIRTH)
            t = since(BIRTH, partialTick) - (BIRTH_TICKS - ROAR_TICKS);
        if (anim == RISE)
            t = since(RISE, partialTick) - GET_UP_TICKS;
        return t >= 0 && t < ROAR_TICKS ? t : Float.MAX_VALUE;
    }

    /** How far gone down it is: 0 on its feet, 1 flat. */
    float fallen(float partialTick) {
        float up = since(RISE, partialTick);
        if (up < GET_UP_TICKS)
            return 1f - up / GET_UP_TICKS;
        // Getting up is told before the flag drops.
        if (!isDowned() || anim == RISE && up < GET_UP_TICKS + 3)
            return 0f;
        return Math.min(1f, since(FALL, partialTick) / FALL_TICKS);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (level() instanceof ServerLevel level) {
            SpellLook.cue(level, position(), "mutant_step", 0.9f, 1f);
            SpellLook.THUD.at(level, this, position(), 0.8);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive())
            return;
        if (busy > 0)
            busy--;
        if (slamIn > 0 && --slamIn == 0)
            impact();
        if (downed <= 0)
            return;
        if (isOnFire()) {
            hurt(damageSources().onFire(), Float.MAX_VALUE);
            return;
        }
        setDowned(downed - 1);
        if (downed == 0) {
            setHealth(getMaxHealth() / 2f);
            act(RISE, RISE_TICKS);
            Later.in(GET_UP_TICKS, this::roar);
        }
    }

    /** Anything that lights a creeper lights a mutant that is down. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isDowned() || !held.is(ItemTags.CREEPER_IGNITERS))
            return super.mobInteract(player, hand);
        playSound(SoundEvents.FLINTANDSTEEL_USE, 1f, 1f);
        if (!level().isClientSide) {
            igniteForSeconds(5);
            if (held.isDamageableItem())
                held.hurtAndBreak(1, player, getSlotForHand(hand));
            else
                held.consume(1, player);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("feedback_downed", downed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDowned(tag.getInt("feedback_downed"));
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    /** The ground slam: a wind-up, then a wave that travels a block at a time toward where the target stood as the fists rose. */
    private final class Slam extends Goal {

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return !isDowned() && busy == 0 && slamIn == 0 && target != null && target.isAlive() && onGround()
                    && level().getGameTime() >= nextSlam && distanceToSqr(target) <= MagicTuning.SLAM_RANGE * MagicTuning.SLAM_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target == null)
                return;
            nextSlam = level().getGameTime() + MagicTuning.SLAM_COOLDOWN;
            lookAt(target, 180f, 30f);
            setYBodyRot(getYRot());
            slamWay = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            slamLength = (int) Math.min(MagicTuning.SLAM_RANGE, Math.ceil(distanceTo(target)) + 2);
            slamIn = MagicTuning.SLAM_WINDUP;
            act(SLAM, SLAM_TICKS);
            playSound(SoundEvents.RAVAGER_ATTACK, 2f, 0.6f);
        }
    }

    private void impact() {
        if (isDowned() || !(level() instanceof ServerLevel level))
            return;
        Vec3 from = position();
        SpellLook.SLAM.at(level, this, from.add(slamWay.scale(1.5)), 2);
        SpellLook.cue(level, from, "mutant_slam", 2.5f, 1f);
        Set<LivingEntity> thrown = new HashSet<>();
        for (int step = 1; step <= slamLength; step++) {
            Vec3 at = from.add(slamWay.scale(step));
            Later.in(step * MagicTuning.SLAM_STEP, () -> wave(level, at, thrown));
        }
    }

    private void wave(ServerLevel level, Vec3 at, Set<LivingEntity> thrown) {
        if (!isAlive() || isDowned() || !level.isLoaded(BlockPos.containing(at)))
            return;
        BlockPos under = BlockPos.containing(at.x, at.y - 0.5, at.z);
        BlockState ground = level.getBlockState(under);
        if (!ground.isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.2, at.z, 30, 0.5, 0.3, 0.5, 0.2);
        level.playSound(null, under, ground.getSoundType(level, under, this).getBreakSound(), getSoundSource(), 1.2f, 0.7f);
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(1.2, 1.5, 1.2),
                e -> e != this && e != getTrueOwner() && e.isAlive() && !e.isSpectator() && !isAlliedTo(e))) {
            if (thrown.add(body) && body.hurt(damageSources().mobAttack(this), MagicTuning.SLAM_DAMAGE)) {
                body.setDeltaMovement(body.getDeltaMovement().add(0, MagicTuning.SLAM_LIFT, 0));
                body.hurtMarked = true;
            }
        }
    }
}
