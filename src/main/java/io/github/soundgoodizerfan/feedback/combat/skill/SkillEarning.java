// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Where skill points are earned: fighting, and nothing else, all into one pool ({@link SkillPools}). Every award is diminished by
 * how often that same act has paid on that same target lately ({@link SkillPools#awarded}).
 * <ul>
 * <li>A parry that lands ({@link #parried}), per attacker.</li>
 * <li>A roll that cancelled a blow struck by something ({@link #dodged}), per attacker. Fire ticks and other sourceless damage do not pay.</li>
 * <li>A landed blow or shot ({@link #hit}), per target, once whatever kind of blow it was.</li>
 * <li>A new kind of disorder left on a target ({@link #disorder}), per kind and target.</li>
 * <li>Holding against a tether's pull ({@link #heldPull}), per source.</li>
 * </ul>
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SkillEarning {

    private SkillEarning() {
    }

    /** A parry landed against {@code source}. */
    public static void parried(LivingEntity defender, DamageSource source) {
        award(defender, "parry", keyOf(source), SkillTuning.PARRY);
    }

    /** A roll's i-frames swallowed {@code source}. */
    public static void dodged(LivingEntity who, DamageSource source) {
        if (source.getEntity() != null)
            award(who, "dodge", keyOf(source), SkillTuning.EVASION);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (event.getNewDamage() > 0f) {
            if (source.getEntity() instanceof ServerPlayer attacker)
                Rearms.fight(attacker);
            if (event.getEntity() instanceof ServerPlayer victim)
                Rearms.fight(victim);
        }
        if (!(source.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0f || event.getEntity() == player
                || !(source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow)
                && (source.getDirectEntity() != player || !source.is(DamageTypes.PLAYER_ATTACK)))
            return;
        Rearms.on(player, SkillTree.Rearm.STRIKE);
        int before = SkillPools.of(player).points();
        hit(player, event.getEntity());
        if (event.getEntity().isDeadOrDying() && SkillPools.of(player).points() > before)
            wisp(player, event.getEntity());
    }

    /** A kill that paid: one wisp, sent to the killer alone. */
    private static void wisp(ServerPlayer player, LivingEntity target) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new io.github.soundgoodizerfan.feedback.net.SkillWispPayload(
                TreeHue.POINTS, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ()));
    }

    /** A blow, bullet or arrow of {@code player}'s has landed on {@code target}. */
    public static void hit(ServerPlayer player, LivingEntity target) {
        award(player, "hit", target.getStringUUID(), SkillTuning.HIT);
    }

    /** {@code player} left {@code target} in a {@code kind} of disorder: paid per kind per target, diminishing as that pair repeats. */
    public static void disorder(ServerPlayer player, LivingEntity target, String kind) {
        award(player, "disorder/" + kind, target.getStringUUID(), SkillTuning.DISORDER);
    }

    /** {@code who} held footing against a tether {@code source}'s pull; paid per source and decaying, so a long reel pays once. */
    public static void heldPull(ServerPlayer who, java.util.UUID source) {
        award(who, "pull", source.toString(), SkillTuning.HELD_PULL);
    }

    /** The baked family of a modular stack, or null for anything else. */
    public static String family(ItemStack stack) {
        return io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.combat(stack);
    }

    /** The attacker's uuid, or the damage type's name when nothing struck. */
    private static String keyOf(DamageSource source) {
        return source.getEntity() != null ? source.getEntity().getStringUUID() : source.getMsgId();
    }

    private static void award(LivingEntity who, String act, String target, int base) {
        if (!(who instanceof ServerPlayer player) || player.isSpectator())
            return;
        SkillPools before = SkillPools.of(player), next = before.awarded(act, target, base, player.level().getGameTime());
        SkillPools.set(player, next);
        // Only the earner hears the chime (the client's HUD shows the gain, and a kill sends a wisp).
        if (next.points() > before.points())
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35f, 1.1f);
    }
}
