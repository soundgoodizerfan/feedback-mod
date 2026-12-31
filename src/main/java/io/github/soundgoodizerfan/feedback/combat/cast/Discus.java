// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FEntities;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Discus: the shield itself, thrown flat. A springy one that meets something hard comes off it, at the next foe if one is near, and then flies
 * home to the hand it left; any other hits one body and drops there, its thrower's to pick up. The blow is its mass and how hard its rim is.
 */
public final class Discus extends ThrownWeapon {

    private float blow;
    private boolean springy, bounced, offhand;
    private int last = -1;
    /** Whose it is, kept apart from the arrow's owner, whom it forgets when they leave. */
    private UUID whose;
    /** The body it goes for off a bounce, and how fast: it turns to it at the start of the next tick, so it cannot pass it in the same step. */
    private LivingEntity next;
    private double pace;

    public Discus(EntityType<? extends Discus> type, Level level) {
        super(type, level);
    }

    private Discus(ServerPlayer p, ItemStack shield, float blow, boolean offhand) {
        super(FEntities.DISCUS.get(), p.level(), p, shield, new Flight(blow, 0f, 0f, 0f, 1f, false, 0f));
        this.whose = p.getUUID();
        this.blow = blow;
        this.offhand = offhand;
        this.springy = Touch.of(shield).springy();
    }

    static boolean act(ServerPlayer p) {
        if (p.getData(FCombat.SURF) != 0)
            return Casts.refuse(p, SkillKey.DISCUS);
        InteractionHand hand = Features.shield(p.getOffhandItem()) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = p.getItemInHand(hand);
        ModularFigures figures = ModularStacks.figures(held);
        if (figures == null)
            return false;
        p.stopUsingItem();
        held.hurtAndBreak(ModularStacks.cap(held, 1), p, LivingEntity.getSlotForHand(hand));
        float mass = figures.mass().value();
        float blow = Math.min(BareTuning.DISCUS_MOST, BareTuning.DISCUS_HURT + mass * BareTuning.DISCUS_PER_MU) * rim(held) * Casts.power(p);
        Discus d = new Discus(p, held.copyWithCount(1), blow, hand == InteractionHand.OFF_HAND);
        d.shootFromRotation(p, p.getXRot(), p.getYRot(), 0f, Throwing.launchSpeed(mass), 0f);
        if (p.hasInfiniteMaterials())
            d.pickup = Pickup.CREATIVE_ONLY;
        else
            p.setItemInHand(hand, ItemStack.EMPTY);
        p.level().addFreshEntity(d);
        p.swing(hand, true);
        CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.CAST_WHOOSH.get(), 1f, 0.9f);
        Feedback.LOGGER.info("[discus] {} throws {} Mu, blow {}, springy {}", p.getScoreboardName(), mass, blow, d.springy);
        return true;
    }

    /** What the rim makes of the blow: a soft one gives, a hard one does not. */
    private static float rim(ItemStack shield) {
        GearBuild build = ModularStacks.build(shield);
        GearBuild.Fill rim = build == null ? null : build.fill("rim");
        Material m = rim == null ? null : MaterialIngredient.materialsNow().get(GearBake.main(rim, GearData.known()));
        return m == null ? BareTuning.DISCUS_SOFT : Mth.lerp(ModularBake.hard(m), BareTuning.DISCUS_SOFT, BareTuning.DISCUS_HARD);
    }

    @Override
    protected double getDefaultGravity() {
        return BareTuning.DISCUS_GRAVITY;
    }

    @Override
    public void tick() {
        if (next != null && !level().isClientSide) {
            if (next.isAlive()) {
                setDeltaMovement(next.getBoundingBox().getCenter().subtract(position()).normalize().scale(pace));
                hasImpulse = true;
            }
            next = null;
        }
        super.tick();
        if (!level().isClientSide && !isRemoved() && !isReturning() && tickCount > BareTuning.DISCUS_TICKS)
            fall();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return getOwner() != null && target.getId() != last && super.canHitEntity(target)
                && !(getOwner() instanceof Player p && target instanceof LivingEntity e && (Allies.of(p, e) || EmptyCoat.of(p, e) || e instanceof Player other && !p.canHarmPlayer(other)));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide)
            return;
        Entity target = result.getEntity();
        last = target.getId();
        Vec3 way = getDeltaMovement().normalize();
        target.invulnerableTime = 0;
        boolean hurt = target.hurt(damageSources().thrown(this, getOwner() == null ? this : getOwner()), blow);
        boolean hard = target instanceof LivingEntity e && Boot.struck(e) >= BareTuning.DISCUS_OFF;
        if (hurt && target instanceof LivingEntity e) {
            Casts.fling(e, way.x * BareTuning.DISCUS_FLING, 0.15, way.z * BareTuning.DISCUS_FLING);
            if (getOwner() instanceof ServerPlayer p) {
                ModularFigures f = ModularStacks.figures(stack());
                Casts.stagger(p, e, new Work((f == null ? 0f : f.mass().value()) * (float) getDeltaMovement().length() * FTuning.GRAVITY_BLOCKS_PER_S2 * BareTuning.DISCUS_HURT));
                StateMoves.land(p, SkillKey.DISCUS, e);
            }
        }
        playSound(SoundEvents.SHIELD_BLOCK, 1f, 0.8f);
        meet(hard, way);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide)
            return;
        var at = result.getBlockPos();
        var state = level().getBlockState(at);
        state.onProjectileHit(level(), state, result, this);
        setPos(result.getLocation().add(Vec3.atLowerCornerOf(result.getDirection().getNormal()).scale(0.3)));
        playSound(SoundEvents.SHIELD_BLOCK, 0.8f, 1.2f);
        meet(Boot.struck(level(), state, at) >= BareTuning.DISCUS_OFF, getDeltaMovement().normalize());
    }

    /** It has met something, {@code hard} or not: off it, home, or down. */
    private void meet(boolean hard, Vec3 way) {
        double speed = getDeltaMovement().length();
        if (bounced) {
            home();
            return;
        }
        if (!springy || !hard || speed < BareTuning.DISCUS_LEAST) {
            fall();
            return;
        }
        bounced = true;
        if (getOwner() instanceof ServerPlayer p)
            for (LivingEntity e : Casts.near(p, position(), BareTuning.DISCUS_NEXT))
                if (e.getId() != last && canHitEntity(e) && e.hasLineOfSight(this) && (next == null || e.distanceToSqr(this) < next.distanceToSqr(this)))
                    next = e;
        CastFx.pulse((ServerLevel) level(), position(), way, CastFx.STEEL, 1f, 6);
        Feedback.LOGGER.info("[discus] comes off something hard, {}", next == null ? "home" : "at " + next.getName().getString());
        if (next == null) {
            home();
            return;
        }
        pace = speed;
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
    }

    private void home() {
        setDeltaMovement(getDeltaMovement().scale(-0.3));
        recall(BareTuning.DISCUS_HOME);
    }

    /** It lies where it is, its thrower's for a while. */
    @Override
    protected void fall() {
        if (isRemoved())
            return;
        if (pickup == Pickup.ALLOWED)
            Claim.drop(level(), position(), getPickupItem(), whose);
        discard();
    }

    /** Back in the hand it left, if that is empty. */
    @Override
    protected void catchBy(Entity owner) {
        if (pickup == Pickup.ALLOWED && owner instanceof Player p) {
            InteractionHand hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (p.getItemInHand(hand).isEmpty())
                p.setItemInHand(hand, getPickupItem());
            else
                Claim.give(p, getPickupItem());
            p.level().playSound(null, p, SoundEvents.ARMOR_EQUIP_IRON.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
        }
        discard();
    }

    /** Only its thrower catches it, and only on its way home. */
    @Override
    public void playerTouch(Player player) {
        if (!level().isClientSide && !isRemoved() && isReturning() && ownedBy(player))
            catchBy(player);
    }

    @Override
    protected void onBelowWorld() {
        if (!level().isClientSide && !isRemoved() && pickup == Pickup.ALLOWED)
            Claim.rescue(level(), position(), getPickupItem(), whose);
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (whose != null)
            tag.putUUID("whose", whose);
        tag.putFloat("blow", blow);
        tag.putBoolean("springy", springy);
        tag.putBoolean("bounced", bounced);
        tag.putBoolean("offhand", offhand);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        whose = tag.hasUUID("whose") ? tag.getUUID("whose") : null;
        blow = tag.getFloat("blow");
        springy = tag.getBoolean("springy");
        bounced = tag.getBoolean("bounced");
        offhand = tag.getBoolean("offhand");
    }
}
