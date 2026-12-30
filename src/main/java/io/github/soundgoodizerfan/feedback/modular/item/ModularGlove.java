// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.Grip;
import io.github.soundgoodizerfan.feedback.core.hazard.Insulator;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import org.jetbrains.annotations.Nullable;

import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

/**
 * A glove worn in the Curios {@code hands} slot. The body (leather, cloth) is the glove: it keeps heat and a weak
 * shock off the hand as far as its own file stands it ({@link Grip}), the way a tongs' grip does, and an optional
 * lining sits against the hand. A metacarpal plate (role {@code M}, hard stock) laid over the back of the hand
 * is what makes it a fighting glove: it adds {@link Fig#FIST} to a barehanded swing ({@code FistStances}), armour
 * while worn, and a barehanded parry ({@code CombatGear.granting}); a heavy plate costs swing speed
 * ({@link Fig#SWING_DRAG}). The plate never changes what the body keeps off the hand.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class ModularGlove extends ModularItem implements Insulator {

    /** The body role's letter in the type file (an exo glove's underglove). */
    public static final String BODY = "body";
    /** The metacarpal plate role's letter in the type file. */
    public static final String PLATE = "metacarpal";

    public ModularGlove(Properties properties) {
        super(properties);
    }

    /** Damage {@code stack} adds to a barehanded swing: 0 for anything else, an unplated glove or a broken one. */
    public static float fist(ItemStack stack) {
        if (!plated(stack))
            return 0f;
        ModularFigures f = ModularStacks.figures(stack);
        return f == null ? 0f : f.get(Fig.FIST);
    }

    /** The numbers the plate's variant names in the type file (claws: the bleed a barehanded hit opens); empty for a standard plate. */
    public static java.util.Map<String, Float> plateParams(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearBuild.Fill plate = d == null ? null : d.fill(PLATE);
        io.github.soundgoodizerfan.feedback.modular.schema.GearPart part = plate == null ? null : GearData.known().parts().get(plate.part());
        if (part == null)
            return java.util.Map.of();
        return GearBake.variant(part, plate.variant()).map(io.github.soundgoodizerfan.feedback.modular.schema.GearPart.Variant::params).orElse(java.util.Map.of());
    }

    /** Whether {@code stack} is a plated glove whose plate is the claw variant: its barehanded hits open a bleed. */
    public static boolean claws(ItemStack stack) {
        return plated(stack) && plateParams(stack).containsKey("bleed_damage");
    }

    /** Whether {@code stack} is a whole glove carrying a metacarpal plate. */
    public static boolean plated(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularGlove) || ModularStacks.broken(stack))
            return false;
        GearBuild d = ModularStacks.build(stack);
        return d != null && d.fill(PLATE) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip,
            net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (plated(stack))
            tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.feedback.glove.parry")
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    /** The plate's armour, and the swing speed its weight takes, while the glove is worn. */
    @SubscribeEvent
    public static void onCurioAttributes(CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!plated(stack))
            return;
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return;
        ResourceLocation id = Feedback.id("glove_" + event.getSlotContext().identifier() + "_" + event.getSlotContext().index());
        event.addModifier(Attributes.ARMOR, new AttributeModifier(id, f.get(Fig.ARMOUR), AttributeModifier.Operation.ADD_VALUE));
        event.addModifier(Attributes.ATTACK_SPEED, new AttributeModifier(id, -f.get(Fig.SWING_DRAG), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Nullable
    private static ResourceLocation material(ItemStack stack, String role) {
        GearBuild d = ModularStacks.build(stack);
        GearBuild.Fill p = d == null ? null : d.fill(role);
        return p == null ? null : p.material();
    }

    /**
     * Unlined, the body alone is the glove (cloth holds warm work, bare leather less). A lining that insulates
     * sits against the hand and cuts what reaches it, so the glove is the better of the body alone and the lining at the
     * smaller exposure: never worse than the same body unlined, and a leather body over wool protects too.
     * shortcut: the body is not asked to stand the piece itself (a leather skin would char before the wool behind it
     * mattered); add a ceiling when a thick-bodied material needs it.
     */
    @Override
    public float handlesUpToTu(ItemStack stack, Level level) {
        ResourceLocation body = material(stack, BODY);
        if (body == null || ModularStacks.broken(stack))
            return 0f;
        // The cut leaves more or less of the hand bare: a fingerless glove lets a share through that a cuffed one stops.
        ModularFigures figures = ModularStacks.figures(stack);
        float leak = figures == null || figures.get(Fig.HEAT_LEAK) <= 0f ? 1f : figures.get(Fig.HEAT_LEAK);
        float alone = Grip.safeUpTo(level, body, Math.min(1f, FTuning.GLOVE_EXPOSURE * leak));
        return Math.max(alone, linedUpToTu(stack, level));
    }

    /** What the lining alone keeps off the hand, 0 without one that insulates: all that stands between the hand and a glove that is hot itself. */
    public float linedUpToTu(ItemStack stack, Level level) {
        ResourceLocation lining = material(stack, "lining");
        if (lining == null || ModularStacks.broken(stack) || Grip.material(level, lining).filter(Grip::insulates).isEmpty())
            return 0f;
        ModularFigures figures = ModularStacks.figures(stack);
        float leak = figures == null || figures.get(Fig.HEAT_LEAK) <= 0f ? 1f : figures.get(Fig.HEAT_LEAK);
        // The lining's own conductivity sets what reaches the hand through it: the reference lining leaves GLOVE_LINING_SHARE of the
        // glove's exposure, a better insulator less, a poorer one more (a figure-less organic is taken as the reference).
        float conductivity = Grip.material(level, lining).flatMap(m -> m.thermal().conductivity()).map(c -> c.workPerTickPerTu())
                .orElse(ModularTuning.LINING_REF_CONDUCTIVITY);
        float exposure = Math.min(1f, FTuning.GLOVE_EXPOSURE * leak * ModularTuning.GLOVE_LINING_SHARE * conductivity / ModularTuning.LINING_REF_CONDUCTIVITY);
        return Grip.safeUpTo(level, lining, exposure);
    }

    /**
     * The band a layer's material is rated to: its {@code electrical.insulation} when it states one, else the bottom band for a
     * material that keeps heat off the hand (dry cloth or leather stops the smallest packet and no more); null for a layer that
     * insulates nothing.
     */
    @Nullable
    private static VoltageBand layerBand(ItemStack stack, Level level, ResourceLocation id) {
        if (id == null)
            return null;
        return Grip.material(level, id).filter(Grip::insulates)
                .map(m -> m.electrical().insulation().orElse(VoltageBand.LV)).orElse(null);
    }

    /** Either layer stops a wire, and the glove is rated to the better of the body and the lining, by their materials' own insulation. */
    @Override
    @Nullable
    public VoltageBand shockProofBand(ItemStack stack, Level level) {
        if (material(stack, BODY) == null || ModularStacks.broken(stack))
            return null;
        VoltageBand body = layerBand(stack, level, material(stack, BODY)), lining = layerBand(stack, level, material(stack, "lining"));
        return body == null ? lining : lining == null || body.compareTo(lining) > 0 ? body : lining;
    }
}
