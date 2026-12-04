// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.compat.magic.Dose;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.Raised;
import io.github.soundgoodizerfan.feedback.compat.magic.SpellLook;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericCopyOwnerTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericFollowOwnerGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericOwnerHurtByTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericOwnerHurtTargetGoal;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A ghoul as an Iron's summon: it follows and defends its summoner, doses what it fights, and drops nothing. */
final class IronsGhoul extends Zombie implements IMagicSummon, Raised {

    IronsGhoul(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    @Nullable
    static IronsGhoul raise(ServerLevel level, LivingEntity owner, Vec3 at, float damage) {
        IronsGhoul ghoul = IronsEntities.GHOUL.get().create(level);
        if (ghoul == null)
            return null;
        ghoul.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        if (!level.noCollision(ghoul))
            ghoul.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        var attack = ghoul.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null)
            attack.setBaseValue(Math.max(2, damage));
        level.addFreshEntity(ghoul);
        SpellLook.RISE.at(level, ghoul, ghoul.position(), 1);
        ghoul.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        return ghoul;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new GenericFollowOwnerGoal(this, this::getSummoner, 1.0, 9, 4, false, 25));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new GenericOwnerHurtByTargetGoal(this, this::getSummoner));
        targetSelector.addGoal(2, new GenericOwnerHurtTargetGoal(this, this::getSummoner));
        targetSelector.addGoal(3, new GenericCopyOwnerTargetGoal(this, this::getSummoner));
        targetSelector.addGoal(4, new HurtByTargetGoal(this));
    }

    @Override
    public boolean raisedBy(LivingEntity caster) {
        var summoner = getSummoner();
        return summoner != null && summoner.getUUID().equals(caster.getUUID());
    }

    /** A summon turns nobody: no zombie villager is left unowned behind it. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity killed) {
        return true;
    }

    @Override
    public void soak(float dose) {
        heal(dose / MagicTuning.DOSE_PER_HEAL);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = getTarget();
        if (!level().isClientSide && tickCount % 20 == 0 && target != null && distanceToSqr(target) < 9)
            Dose.give(target, MagicTuning.GHOUL_AURA_DOSE);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return super.isAlliedTo(other) || isAlliedHelper(other);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !shouldIgnoreDamage(source) && super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        onDeathHelper();
        super.die(source);
    }

    @Override
    public void onRemovedFromLevel() {
        onRemovedHelper(this);
        super.onRemovedFromLevel();
    }

    @Override
    public void onUnSummon() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 20, 0.3, 0.6, 0.3, 0.02);
            discard();
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
