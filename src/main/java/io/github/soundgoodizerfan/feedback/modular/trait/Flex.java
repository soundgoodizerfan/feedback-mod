// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * The tapered blade: it springs round a guard. Part of a blow caught on a shield (or a parry, {@link #through}) gets
 * past, more the springier the metal (yield strength over {@code ref_yield}) and the more the blade comes in from the
 * side of the guard; a blow square on it passes least.
 */
public final class Flex implements ModularTrait {

    @Override
    public void onBlockedByTarget(LivingShieldBlockEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
        float share = through(event.getEntity(), attacker, weapon, params);
        event.setBlockedDamage(event.getBlockedDamage() * (1f - share));
    }

    /** The share of a blow of {@code weapon} that bends past {@code defender}'s guard. */
    public static float through(LivingEntity defender, LivingEntity attacker, ItemStack weapon, Params params) {
        ModularDesign design = ModularStacks.design(weapon);
        var faces = design == null ? null : io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.faces(design);
        if (faces == null || faces.isEmpty())
            return 0f;
        Material metal = MaterialTable.get().materials().get(faces.get(0).material());
        float strength = metal == null ? 0f : io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.strength(metal);
        float spring = Mth.clamp(strength / params.get("ref_yield", 20f), 0.25f, 1.25f);
        Vec3 to = attacker.position().subtract(defender.position()).multiply(1, 0, 1).normalize();
        float square = (float) Math.max(0, defender.getViewVector(1f).multiply(1, 0, 1).normalize().dot(to));
        return Mth.clamp(params.get("share", 0.5f) * spring * (1f - (1f - params.get("square", 0.25f)) * square), 0f, 0.75f);
    }
}
