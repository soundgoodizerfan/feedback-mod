// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.gear;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The one armour rule, for every entity. Vanilla stops counting armour at 20 points (at most 80% off) and caps the attribute at 30, so past
 * steel every material read the same. Here the attribute and toughness ceilings are lifted ({@link #lift}) and the reduction is a diminishing
 * curve that never reaches 100%: toughness keeps vanilla's job (a big hit strips armour, so toughness holds it), and the armour that stands
 * against the hit, {@code max(armour x FLOOR_SHARE, armour - damage / (2 + toughness / 4))}, takes {@code e^1.5 / (e^1.5 + 40)} off.
 * The one seam is {@link DamageContainer.Reduction#ARMOR} on {@link LivingIncomingDamageEvent}: vanilla and NeoForge set that reduction once
 * per hit for players and mobs alike ({@code LivingEntity#getDamageAfterArmorAbsorb}), and a modifier added first replaces the vanilla value.
 * The shape is fitted so iron (15) and diamond (20, toughness 2) sets reduce a typical 7-damage hit within 10% (relative) of vanilla's reduction.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ArmourCurve {

    /** The shape: {@code e^POWER / (e^POWER + HALF)} is the share stopped; a power above 1 keeps small sets near vanilla's straight line while the tail still never reaches 100%. */
    public static final float POWER = 1.5f, HALF = 40f;
    /** Vanilla's floor: armour always counts at least this share however big the hit. */
    public static final float FLOOR_SHARE = 0.2f;
    /** The attribute ceilings, far above anything a build reaches (vanilla: 30 and 20). */
    public static final double ATTRIBUTE_MAX = 1024;

    private ArmourCurve() {
    }

    /** The damage left after armour of {@code armour} points and {@code toughness} take their share of a {@code damage} hit. */
    public static float after(float damage, float armour, float toughness) {
        if (armour <= 0f || damage <= 0f)
            return damage;
        float effective = Math.max(armour * FLOOR_SHARE, armour - damage / (2f + toughness / 4f));
        float p = (float) Math.pow(effective, POWER);
        return damage * (1f - p / (p + HALF));
    }

    /** The share an armour of {@code armour} and {@code toughness} would take off a hit of {@code damage}. */
    public static float reduction(float damage, float armour, float toughness) {
        return damage <= 0f ? 0f : 1f - after(damage, armour, toughness) / damage;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, vanilla) -> {
            float damage = container.getNewDamage();
            float armour = (float) victim.getAttributeValue(Attributes.ARMOR) * io.github.soundgoodizerfan.feedback.combat.cast.CanOpener.left(victim);
            float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            return damage - after(damage, armour, toughness);
        });
    }

    /** The mod bus: lifts the ceilings once the registries are built. */
    @EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void onSetup(FMLCommonSetupEvent event) {
            event.enqueueWork(ArmourCurve::lift);
        }
    }

    /** Raises the armour and toughness attribute maxima (an access-transformed field) so the curve, not a clamp, is the limit. */
    public static void lift() {
        for (var attribute : java.util.List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS))
            ((RangedAttribute) attribute.value()).maxValue = ATTRIBUTE_MAX;
    }
}
