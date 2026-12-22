// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;


import java.util.List;

import io.github.soundgoodizerfan.feedback.combat.hit.SweptVolume;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * A gun swung as a bludgeon (gun-fu, the melee stance). Every figure is the gun's baked mass
 * ({@link GunFigures#gunMass()}); no gun has a row of its own. Server side it resolves one swing: a short
 * line from the eye ({@link SweptVolume#targets}), the nearest living thing on it takes a normal
 * player-attack {@code hurt}, so the damage event and every trait and perk resolve as for any hit
 * (traits read the main hand, so an off-hand swing carries the main hand's traits until the per-hand
 * work lands). Free to anyone holding a gun, the off-hand one too; a fitted bayonet makes it a thrust. A swing wears nothing: misuse wears, a swing is not misuse.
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

    /** A bayonet of {@code mat}'s blow before any edge attunement: its hardness sets it, within bounds. */
    public static float bayonetBase(io.github.soundgoodizerfan.feedback.process.Material mat) {
        return Mth.clamp((mat == null ? 1f : mat.hardness().value()) * GunFuTuning.BAYONET_DAMAGE_PER_HARDNESS, GunFuTuning.BAYONET_DAMAGE_MIN, GunFuTuning.BAYONET_DAMAGE_MAX);
    }

    /** A bayonet thrust's blow: the bayonet part's own material hardness sets it, within bounds. */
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

    /**
     * A creature with no skills swinging its gun at a target that has closed in (a village guard): the same damage, knockback and
     * sound as a player's plain swing ({@link #damage}, {@link #cooldownTicks}), a mob's own attack as the source, and no wear, as a
     * player's plain swing has none.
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
        // With a bayonet fitted the swing is a thrust that rides the gun's own cycle.
        boolean thrust = GunSpec.of(gun).map(g -> g.has("bayonet")).orElse(false);
        float dmg = thrust ? bayonetDamage(gun, f) : damage(f);
        long now = player.level().getGameTime();
        long[] next = NEXT_TICK.computeIfAbsent(player.getUUID(), u -> new long[2]);
        int i = offHand ? 1 : 0;
        // One tick of grace for network jitter.
        if (now + 1 < next[i])
            return;
        int base = thrust ? Math.max(GunFuTuning.BAYONET_MIN_TICKS, Math.round(f.cycleMs() / 50f)) : cooldownTicks(f);
        next[i] = now + base;

        player.swing(hand, true);
        List<LivingEntity> targets = SweptVolume.targets(player, GunTuning.GUN_BLUDGEON_HALF_WIDTH).stream().limit(1).toList();
        var sound = SoundEvents.PLAYER_ATTACK_NODAMAGE;
        float pitch = 1f;
        for (LivingEntity target : targets) {
            if (!target.hurt(player.damageSources().playerAttack(player), dmg))
                continue;
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            target.knockback((GunTuning.GUN_BLUDGEON_KNOCKBACK_BASE + GunTuning.GUN_BLUDGEON_KNOCKBACK_PER_MU * f.gunMass().value())
                    * GunFuTuning.HEAVY_BUTT_KNOCK, Mth.sin(yaw), -Mth.cos(yaw));
            sound = io.github.soundgoodizerfan.feedback.registry.FSounds.GUN_BUTT.get();
            pitch = f.gunMass().value() >= GunTuning.GUN_BLUDGEON_HEAVY_MU ? 0.7f : 1.1f;
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), 1f, pitch);
    }
}
