// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.hit.SweptVolume;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A gun swung as a bludgeon (gun-fu, the melee stance). Every figure is the gun's baked mass
 * ({@link GunFigures#gunMass()}); no gun has a row of its own. Server side it resolves one swing: a short
 * line from the eye ({@link SweptVolume#targets}), the nearest living thing on it takes a normal
 * player-attack {@code hurt}, so the damage event and every trait and perk resolve as for any hit
 * (traits read the main hand, so an off-hand swing carries the main hand's traits until the per-hand
 * work lands). Skill-gated moves: the swing is {@code gun_fu_pistol_whip}, the off-hand swing {@code gun_fu_dual},
 * the free shot {@code gun_fu_chamber}, a sneaking all-round swing {@code gun_fu_spin}. A plain swing wears nothing: misuse wears, a swing is not misuse.
 */
public final class GunBludgeon {

    /** Earliest game tick each player's hand may swing again; [main, off]. */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<long[]> NEXT_TICK = io.github.soundgoodizerfan.feedback.core.Transient.create(1200);

    private GunBludgeon() {
    }

    /** Damage of a swing of a gun of this baked mass. */
    public static float damage(GunFigures f) {
        return Math.min(GunTuning.GUN_BLUDGEON_DAMAGE_MAX,
                GunTuning.GUN_BLUDGEON_DAMAGE_BASE + GunTuning.GUN_BLUDGEON_DAMAGE_PER_MU * f.gunMass().value());
    }

    /** Ticks before the same hand can swing again: a heavy gun is slow to bring round. */
    public static int cooldownTicks(GunFigures f) {
        return Mth.clamp(Math.round(GunTuning.GUN_BLUDGEON_TICKS_PER_MU * f.gunMass().value()),
                GunTuning.GUN_BLUDGEON_TICKS_MIN, GunTuning.GUN_BLUDGEON_TICKS_MAX);
    }

    /**
     * A hit whose impact over the target's stand-in mass staggers it (the parry's formula, shared through
     * {@link ParryTuning}) chambers one free shot at it: the gun's normal trigger path, so the round comes
     * from the chambered ammo, the hand's own cycle, jam and condition rules apply, and an empty or spent gun
     * simply does not fire. Per hand, since the shot books that hand's cycle. A target already staggered or
     * rolling is not staggered again, so one stagger buys one shot.
     */
    private static void freeShot(ServerPlayer player, InteractionHand hand, ItemStack gun, LivingEntity target, float damage) {
        if (!Skills.unlocked(player, SkillKey.GUN_FU_CHAMBER))
            return;
        float raw = ParryTuning.rawStaggerTicks(damage * ParryTuning.WORK_PER_DAMAGE, ParryTuning.standInMass(target));
        if (raw < GunTuning.GUN_BLUDGEON_STAGGER_MIN_TICKS || CombatState.of(target).phase() == CombatPhase.STAGGER)
            return;
        CombatTicker.stagger(target, ParryTuning.staggerTicks(new Work(damage * ParryTuning.WORK_PER_DAMAGE), ParryTuning.standInMass(target)),
                ParryTuning.STAGGER_SLOW);
        if (CombatState.of(target).phase() != CombatPhase.STAGGER)
            return; // a rolling target slipped it
        io.github.soundgoodizerfan.feedback.combat.skill.Rearms.on(player, io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Rearm.STAGGER);
        Vec3 d = target.getBoundingBox().getCenter().subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        GunShots.triggerHeard(player.serverLevel(), player, gun, yaw, pitch, System.currentTimeMillis(), false, hand);
    }

    /** The target and the game tick until which a shot at it counts as Muzzle Stagger's follow-up. */
    public record Whip(UUID target, long until) {
    }

    private static final io.github.soundgoodizerfan.feedback.core.Transient<Whip> WHIPPED = io.github.soundgoodizerfan.feedback.core.Transient.create(200);

    /** The whip {@code shooter} landed lately, if still live. */
    public static Whip whip(LivingEntity shooter) {
        Whip w = WHIPPED.get(shooter.getUUID());
        return w != null && shooter.level().getGameTime() <= w.until() ? w : null;
    }

    /** A bayonet of {@code mat}'s blow before any edge attunement: its hardness sets it, within bounds. */
    public static float bayonetBase(io.github.soundgoodizerfan.feedback.process.Material mat) {
        return Mth.clamp((mat == null ? 1f : mat.hardness().value()) * GunFuTuning.BAYONET_DAMAGE_PER_HARDNESS, GunFuTuning.BAYONET_DAMAGE_MIN, GunFuTuning.BAYONET_DAMAGE_MAX);
    }

    /** Bayonet Drill's blow: the bayonet part's own material hardness sets it, within bounds. */
    private static float bayonetDamage(ItemStack gun, GunFigures f) {
        var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(gun);
        var part = design == null ? null : design.fill("bayonet");
        var mat = part == null ? null : io.github.soundgoodizerfan.feedback.process.ClientMaterials.known().get(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(part, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known()));
        float hard = mat == null ? 1f : mat.hardness().value();
        // Edge on the bayonet: a keener point cuts deeper, a padded one (the mirror) does less.
        float keen = 1f + GunFuTuning.BAYONET_EDGE_PER_LEVEL * (io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.level(gun, "bayonet_edge")
                - io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds.level(gun, "bayonet_pad"));
        return Mth.clamp(hard * GunFuTuning.BAYONET_DAMAGE_PER_HARDNESS, GunFuTuning.BAYONET_DAMAGE_MIN, GunFuTuning.BAYONET_DAMAGE_MAX) * Math.max(0.2f, keen);
    }

    /** Brand: a whip with the barrel above the burn line sears the target by that temperature, and the barrel gives the heat up. */
    private static void brand(ServerPlayer player, ItemStack gun, LivingEntity target) {
        if (!Skills.unlocked(player, SkillKey.GUN_FU_BRAND))
            return;
        var tu = GunCondition.temperature(gun, player.level());
        target.invulnerableTime = 0; // the sear is its own blow, not part of the whip
        if (io.github.soundgoodizerfan.feedback.core.hazard.HotContact.burn(target, tu)) {
            gun.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.TEMPERATURE.get(),
                    Math.max(0f, tu.value() - GunFuTuning.BRAND_COOL_TU));
            gun.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.HEATED_AT.get(), player.level().getGameTime());
        }
    }

    /**
     * A creature with no skills swinging its gun at a target that has closed in (a village guard): the same damage, knockback and
     * sound as a player's plain swing ({@link #damage}, {@link #cooldownTicks}), a mob's own attack as the source, and the gun is
     * worn by {@link GunTuning#GUN_BASH_WEAR} (a gun used as a club is misused).
     *
     * @return ticks until it may swing again, or 0 if the gun has no figures.
     */
    public static int bash(LivingEntity mob, ItemStack gun, LivingEntity target) {
        var f = GunSpec.of(gun).flatMap(d -> d.bake(io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials())).orElse(null);
        if (f == null || !(mob.level() instanceof net.minecraft.server.level.ServerLevel level))
            return 0;
        mob.swing(InteractionHand.MAIN_HAND);
        if (target.hurt(mob.damageSources().mobAttack(mob), damage(f))) {
            target.knockback(GunTuning.GUN_BLUDGEON_KNOCKBACK_BASE + GunTuning.GUN_BLUDGEON_KNOCKBACK_PER_MU * f.gunMass().value(),
                    target.getX() - mob.getX(), target.getZ() - mob.getZ());
            GunCondition.misuse(gun, GunTuning.GUN_BASH_WEAR);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), io.github.soundgoodizerfan.feedback.registry.FSounds.GUN_BUTT.get(),
                    mob.getSoundSource(), 1f, f.gunMass().value() >= GunTuning.GUN_BLUDGEON_HEAVY_MU ? 0.7f : 1.1f);
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("gun bash: {} bashed {}", mob.getName().getString(), target.getName().getString());
        }
        return cooldownTicks(f);
    }

    public static void swing(ServerPlayer player, boolean offHand) {
        InteractionHand hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack gun = player.getItemInHand(hand);
        GunFigures f = gun.getItem() instanceof GunItem ? GunItem.figures(gun) : null;
        if (f == null || (offHand && !GunItem.offHandFires(player)))
            return;
        // The skill tree gates the moves: the swing itself is pistol_whip, the off-hand swing is dual.
        if (!Skills.unlocked(player, SkillKey.GUN_FU_PISTOL_WHIP) || offHand && !Skills.unlocked(player, SkillKey.GUN_FU_DUAL)) {
            player.playNotifySound(FSounds.PRESS_DENIED.get(), SoundSource.PLAYERS, FeelTuning.DENY_VOLUME, FeelTuning.DENY_PITCH);
            return;
        }
        // Bayonet Drill: with a bayonet lug fitted the swing is a thrust that rides the gun's own cycle.
        boolean thrust = Skills.unlocked(player, SkillKey.GUN_FU_BAYONET) && GunSpec.of(gun).map(g -> g.has("bayonet")).orElse(false);
        float dmg = thrust ? bayonetDamage(gun, f) : damage(f);
        boolean spin = player.isShiftKeyDown() && Skills.unlocked(player, SkillKey.GUN_FU_SPIN);
        long now = player.level().getGameTime();
        long[] next = NEXT_TICK.computeIfAbsent(player.getUUID(), u -> new long[2]);
        int i = offHand ? 1 : 0;
        // One tick of grace for network jitter.
        if (now + 1 < next[i])
            return;
        int base = thrust ? Math.max(GunFuTuning.BAYONET_MIN_TICKS, Math.round(f.cycleMs() / 50f)) : cooldownTicks(f);
        next[i] = now + Math.round(base * (spin ? GunTuning.GUN_SPIN_COOLDOWN_MULT : 1f));

        player.swing(hand, true);
        // Spin (skill unlock): a sneaking swing comes all the way round and takes every body within reach, not the nearest on a line.
        List<LivingEntity> targets = spin
                ? player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GunTuning.GUN_SPIN_RADIUS),
                        e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e))
                : SweptVolume.targets(player, GunTuning.GUN_BLUDGEON_HALF_WIDTH).stream().limit(1).toList();
        var sound = SoundEvents.PLAYER_ATTACK_NODAMAGE;
        float pitch = 1f;
        for (LivingEntity target : targets) {
            if (!target.hurt(player.damageSources().playerAttack(player), dmg))
                continue;
            brand(player, gun, target);
            if (Skills.unlocked(player, SkillKey.GUN_FU_MUZZLE_STAGGER))
                WHIPPED.put(player.getUUID(), new Whip(target.getUUID(), now + GunFuTuning.MUZZLE_TICKS));
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            double dx = spin ? target.getX() - player.getX() : Mth.sin(yaw), dz = spin ? target.getZ() - player.getZ() : -Mth.cos(yaw);
            target.knockback((GunTuning.GUN_BLUDGEON_KNOCKBACK_BASE + GunTuning.GUN_BLUDGEON_KNOCKBACK_PER_MU * f.gunMass().value())
                    * (Skills.unlocked(player, SkillKey.GUN_FU_HEAVY_BUTT) ? GunFuTuning.HEAVY_BUTT_KNOCK : 1f), dx, dz);
            sound = io.github.soundgoodizerfan.feedback.registry.FSounds.GUN_BUTT.get();
            pitch = f.gunMass().value() >= GunTuning.GUN_BLUDGEON_HEAVY_MU ? 0.7f : 1.1f;
            freeShot(player, hand, gun, target, dmg);
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), 1f, pitch);
    }
}
