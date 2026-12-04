// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.HashSet;
import java.util.Set;

import com.Polarice3.Goety.common.entities.ally.Summoned;

import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.Raised;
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

    private int downed;
    private long nextSlam;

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
        level.playSound(null, from.blockPosition(), SoundEvents.RAVAGER_ROAR, mutant.getSoundSource(), 2f, 0.6f);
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
            playSound(SoundEvents.ZOMBIE_VILLAGER_DEATH, 2f, 0.5f);
            return;
        }
        super.die(source);
    }

    @Override
    protected boolean isImmobile() {
        return isDowned() || super.isImmobile();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || downed <= 0 || !isAlive())
            return;
        if (isOnFire()) {
            hurt(damageSources().onFire(), Float.MAX_VALUE);
            return;
        }
        setDowned(downed - 1);
        if (downed == 0) {
            setHealth(getMaxHealth() / 2f);
            playSound(SoundEvents.RAVAGER_ROAR, 2f, 0.7f);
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

    /** The ground slam: a wave that travels a block at a time toward where the target stood. */
    private final class Slam extends Goal {

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return !isDowned() && target != null && target.isAlive() && onGround() && level().getGameTime() >= nextSlam
                    && distanceToSqr(target) <= MagicTuning.SLAM_RANGE * MagicTuning.SLAM_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level))
                return;
            nextSlam = level.getGameTime() + MagicTuning.SLAM_COOLDOWN;
            lookAt(target, 180f, 30f);
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.RAVAGER_ATTACK, 2f, 0.6f);
            Vec3 from = position();
            Vec3 way = target.position().subtract(from).multiply(1, 0, 1).normalize();
            int length = (int) Math.min(MagicTuning.SLAM_RANGE, Math.ceil(distanceTo(target)) + 2);
            Set<LivingEntity> thrown = new HashSet<>();
            for (int step = 1; step <= length; step++) {
                Vec3 at = from.add(way.scale(step));
                Later.in(step * MagicTuning.SLAM_STEP, () -> wave(level, at, thrown));
            }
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
