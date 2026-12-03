// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.HeatCycle;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Plating;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;

import net.minecraft.world.item.ItemStack;

/**
 * Two stuffs bonded face to face that grow unlike each other: a big temperature swing works the join. A plating or a rigid
 * lining against the part under it, and structural parts permanently bonded ({@link #PAIRS}, told by role name). Fixings are
 * left out, as they are interchangeable; a soft layer (cloth, leather, wood) takes the difference up and costs nothing.
 * A swing is charged once, as it grows: strain is the difference in expansion times the swing, less what a join stands.
 */
public final class BondStrain {

    /** Roles bonded to each other where a type has both. */
    private static final List<String[]> PAIRS = List.of(
            new String[] { "head", "tip" },
            new String[] { "engine_block", "cylinder_head" },
            new String[] { "vessel_shell", "reinforcing_bands" },
            new String[] { "boiler_shell", "reinforcing_bands" },
            new String[] { "tank_shell", "reinforcing_bands" },
            new String[] { "exchanger_core", "fin_stack" },
            new String[] { "plate", "underlayer" });

    private BondStrain() {
    }

    private static boolean rigid(@Nullable Material m) {
        return m != null && m.thermal().expansion().isPresent() && m.kind().filter(k -> k == Material.Kind.METAL
                || k == Material.Kind.CERAMIC || k == Material.Kind.GLASS || k == Material.Kind.CRYSTAL).isPresent();
    }

    /** The difference in expansion across a join, 0 when either side takes it up. */
    private static float difference(@Nullable Material a, @Nullable Material b) {
        return rigid(a) && rigid(b) ? Math.abs(a.thermal().expansion().get() - b.thermal().expansion().get()) : 0f;
    }

    /** The worst mismatch among a design's bonded pairs and linings. */
    public static float mismatch(@Nullable ModularDesign design) {
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null)
            return 0f;
        float worst = 0f;
        for (var a : type.roles().entrySet()) {
            Material under = materialAt(design, a.getKey());
            if (under == null)
                continue;
            for (var b : type.roles().entrySet()) {
                String an = a.getValue().name(), bn = b.getValue().name();
                boolean bonded = PAIRS.stream().anyMatch(p -> p[0].equals(an) && p[1].equals(bn))
                        // A lining sits against the type's wearing part.
                        || a.getKey().equals(type.wearRole()) && bn.endsWith("lining");
                if (bonded)
                    worst = Math.max(worst, difference(under, materialAt(design, b.getKey())));
            }
        }
        // A shell's lining is a slot of the one part, bonded to the shell's own metal.
        for (var part : design.parts()) {
            var role = type.roles().get(part.role());
            if (role != null)
                worst = Math.max(worst, difference(materialAt(design, part.role()),
                        ModularBake.slotMaterial(role, part, "lining", ClientMaterials.known())));
        }
        return worst;
    }

    @Nullable
    private static Material materialAt(ModularDesign design, String role) {
        var part = design.part(role);
        return part == null ? null : ClientMaterials.known().get(part.material());
    }

    private static float platingMismatch(ItemStack stack) {
        Plating coat = stack.get(FDataComponents.PLATING.get());
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (coat == null || coat.intact() <= 0f || type == null)
            return 0f;
        return difference(ClientMaterials.known().get(coat.metal()), materialAt(design, type.wearRole()));
    }

    /** What a swing of {@code swing} Tu costs a join of {@code difference}, as a share of condition. */
    private static float cost(float difference, float swing) {
        return Math.max(0f, difference * swing - ModularTuning.BOND_FREE_STRAIN) * ModularTuning.BOND_WEAR_PER_STRAIN;
    }

    /** One look at a join's temperature: the cycle it is in now and what the swing since last look cost it. */
    public record Step(HeatCycle cycle, float cost) {
    }

    public static Step step(@Nullable HeatCycle was, float before, float now, float difference) {
        HeatCycle c = was == null ? new HeatCycle(before, before) : was;
        if (before < c.high() - ModularTuning.BOND_CYCLE_RESET_TU)
            c = new HeatCycle(before, before);
        if (now <= c.high())
            return new Step(c, 0f);
        float cost = cost(difference, now - c.low()) - cost(difference, c.high() - c.low());
        return new Step(new HeatCycle(c.low(), now), cost);
    }

    /** A modular item is brought from {@code before} to {@code now} Tu. */
    public static void heated(ItemStack stack, float before, float now) {
        if (ModularStacks.design(stack) == null)
            return;
        float parts = mismatch(ModularStacks.design(stack));
        float coat = platingMismatch(stack);
        float worst = Math.max(parts, coat);
        if (worst <= 0f)
            return;
        HeatCycle was = stack.get(FDataComponents.HEAT_CYCLE.get());
        Step part = step(was, before, now, parts);
        Step skin = step(was, before, now, coat);
        stack.set(FDataComponents.HEAT_CYCLE.get(), part.cycle());
        if (skin.cost() > 0f) {
            Plating plating = stack.get(FDataComponents.PLATING.get());
            stack.set(FDataComponents.PLATING.get(), plating.withIntact(plating.intact() - skin.cost() * ModularTuning.BOND_COAT_SHARE));
            ModularStacks.rebake(stack);
        }
        if (part.cost() > 0f) {
            wear(stack, part.cost());
            Feedback.LOGGER.debug("Bond strain: {} to {} Tu cost {} of {}", before, now, part.cost(), stack);
        }
    }

    /** Take {@code share} of condition off a modular item, never the last of it. */
    private static void wear(ItemStack stack, float share) {
        ModularType type = ModularTypes.known(ModularStacks.design(stack).type());
        if (stack.has(FWeapons.GUN_WEAR.get()) || type.family() == ModularType.Family.GUN) {
            GunCondition.misuse(stack, share);
        } else if (stack.isDamageableItem()) {
            float exact = share * stack.getMaxDamage();
            int points = (int) exact + (Math.random() < exact - (int) exact ? 1 : 0);
            stack.setDamageValue(Math.max(stack.getDamageValue(), Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + points)));
            ModularStacks.refresh(stack);
        } else {
            float condition = stack.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
            stack.set(FDataComponents.TOOL_CONDITION.get(), Math.max(ModularTuning.BOND_CONDITION_FLOOR, condition - share));
        }
    }
}
