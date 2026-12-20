// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.attunement.ConductKinds;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.Pierce;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.Direction;

/**
 * What every hammer head does by being one, so no shape's trait can displace it, each by the baked figures: it
 * <b>staggers</b> by its blow's impact (capped); it <b>smashes</b> on a fall and <b>slams</b> a full swing into the
 * ground, both by the head's mass and both paid in stamina (short of it, the blow lands plain; a slam also stretches
 * the next swing); and in the pierce style a small striking face <b>pierces</b> armour, the smaller the more (any head that offers it).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Hammer {

    private Hammer() {
    }

    /** Whether {@code stack}'s front live face is a hammer. */
    public static boolean is(ItemStack stack) {
        return !ModularStacks.broken(stack) && "hammer".equals(io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.combat(stack));
    }

    /** The head's mass against the reference heavy head: what a smash and a slam are scaled by. */
    public static float weight(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f == null ? 0f : Mth.clamp(f.get(Fig.HEAD_MASS) / ModularTuning.SMASH_REFERENCE_MU, 0f, ModularTuning.SMASH_MAX);
    }

    /** The share of armour a blow of this face ignores. */
    public static float pierce(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null || f.get(Fig.FACE_AREA) <= 0f)
            return 0f;
        return ModularTuning.PIERCE_SHARE * Mth.clamp((ModularTuning.PIERCE_FACE_NONE - f.get(Fig.FACE_AREA))
                / (ModularTuning.PIERCE_FACE_NONE - ModularTuning.PIERCE_FACE_FULL), 0f, 1f);
    }

    /** Whether {@code attacker} can pay for a smash with {@code stack}: only a player pays, on the server. */
    public static boolean affordsSmash(LivingEntity attacker, ItemStack stack) {
        return !(attacker instanceof ServerPlayer p) || p.getAbilities().instabuild
                || Stamina.get(p) >= ModularTuning.SMASH_STAMINA * weight(stack);
    }

    /** Takes a smash's stamina. */
    public static void paySmash(LivingEntity attacker, ItemStack stack) {
        if (attacker instanceof ServerPlayer p && !p.getAbilities().instabuild)
            Stamina.spend(p, ModularTuning.SMASH_STAMINA * weight(stack));
        Feedback.LOGGER.debug("[intrinsic] smash by {} weight {}", attacker.getScoreboardName(), weight(stack));
    }

    /** The stagger of an ordinary blow. */
    public static void stagger(LivingEntity target, LivingEntity attacker, ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return;
        int ticks = Math.min(ModularTuning.STAGGER_CAP_TICKS, Math.round(f.get(Fig.IMPACT) * ModularTuning.STAGGER_TICKS_PER_WORK));
        if (ticks > 0)
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1), attacker);
    }

    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide)
            return;
        ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
        if (!io.github.soundgoodizerfan.feedback.combat.hit.StyleEffects.isMelee(attacker, event.getSource())
                || !io.github.soundgoodizerfan.feedback.combat.hit.StyleEffects.has(attacker, weapon, "pierce"))
            return;
        float share = pierce(weapon);
        if (share > 0f)
            Pierce.apply(event, attacker, share, Math.round(ModularTuning.PIERCE_DENT_SECONDS * FTuning.TICKS_PER_SECOND));
    }

    /** A full swing at the top of a block, standing: the head's weight goes into the ground as a ring of shove. */
    @SubscribeEvent
    public static void onGround(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer p) || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || event.getFace() != Direction.UP || !player.onGround() || player.getAttackStrengthScale(0.5f) < 0.95f)
            return;
        ItemStack weapon = player.getMainHandItem();
        if (!is(weapon))
            return;
        float weight = weight(weapon);
        float radius = ModularTuning.SLAM_RADIUS * Mth.sqrt(weight);
        if (radius < ModularTuning.SLAM_MIN_RADIUS || !p.getAbilities().instabuild && !Stamina.spend(p, ModularTuning.SLAM_STAMINA * weight))
            return;
        Vec3 at = Vec3.atBottomCenterOf(event.getPos().above());
        Smash.shockwave(player.level(), player, at, event.getPos(), radius, weight, false);
        ConductKinds.call(player, weapon, at);
        // The head has to be hauled back up: the next swing recharges from below empty.
        player.attackStrengthTicker = -Math.round(player.getCurrentItemAttackStrengthDelay() * ModularTuning.SLAM_RECOVERY * weight);
        weapon.hurtAndBreak(ModularStacks.cap(weapon, Math.max(1, Math.round(ModularTuning.SLAM_WEAR * weight))), player, EquipmentSlot.MAINHAND);
        Feedback.LOGGER.debug("[intrinsic] slam by {} weight {} radius {}", p.getScoreboardName(), weight, radius);
    }
}
