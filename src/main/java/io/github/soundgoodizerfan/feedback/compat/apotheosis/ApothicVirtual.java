// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Virtual enchantment levels from Apotheosis affixes and gems, as attunement effects on modular gear. Apotheosis grants those levels through
 * {@code GetEnchantmentLevelEvent} (what {@code ItemStack.getAllEnchantments} reports), which modular gear has no vanilla effect for. Here each
 * level an attunement names (its {@code books}, or {@code mirror_books} for the reversed side) acts as that attunement on the part whose role does the
 * most good with it (fewest flaws, a working face over any other), exactly as a converted tool's enchantments are laid ({@code Rites.attuneConverted}),
 * but never written: it lives while the affix or gem does. Only a stack carrying Apotheosis affixes or socketed gems is asked; a re-entrant ask
 * (our own events asking the same stack) is answered with none. Taken: the component ids and the event. Rejected: their level-boosting rules.
 */
public final class ApothicVirtual {

    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);

    private ApothicVirtual() {
    }

    /** {@code base} with the stack's virtual levels added. */
    public static List<MaterialPerks.Attunement> addTo(ItemStack stack, List<MaterialPerks.Attunement> base) {
        if (stack.isEmpty() || ASKING.get() || !ApothicCarry.loaded() || !carries(stack))
            return base;
        var server = ServerLifecycleHooks.getCurrentServer();
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (server == null || type == null)
            return base;
        ASKING.set(true);
        try {
            List<MaterialPerks.Attunement> out = new ArrayList<>(base);
            var enchantments = stack.getAllEnchantments(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
            for (var entry : enchantments.entrySet()) {
                ResourceLocation id = entry.getKey().unwrapKey().map(k -> k.location()).orElse(null);
                Attunements.Effect effect = id == null ? null : Rites.effectOf(id).orElse(null);
                if (effect == null)
                    continue;
                boolean mirrored = effect.mirrorBooks().contains(id) && !effect.books().contains(id);
                int level = Math.min(ModularTuning.riteCeiling(), entry.getIntValue());
                int bestScore = Integer.MIN_VALUE;
                Attunements.Behaviour best = null;
                Material bestMaterial = null;
                for (ModularDesign.Part p : design.parts()) {
                    ModularType.Role role = type.roles().get(p.role());
                    Material m = MaterialIngredient.materialsNow().get(p.material());
                    if (role == null || m == null)
                        continue;
                    Attunements.Behaviour b = effect.on(role.name(), role.cls(), mirrored);
                    if (b == null || b.kind().isEmpty())
                        continue;
                    int score = -10 * b.flaw() + ("working_face".equals(role.cls()) ? 5 : 0);
                    if (score > bestScore) {
                        bestScore = score;
                        best = b;
                        bestMaterial = m;
                    }
                }
                if (best != null)
                    out.add(new MaterialPerks.Attunement(best.kind(), level, bestMaterial));
            }
            return out;
        } finally {
            ASKING.set(false);
        }
    }

    /** Whether the stack carries Apotheosis affixes or socketed gems at all (a cheap component read, so plain gear is never asked). */
    private static boolean carries(ItemStack stack) {
        for (String name : new String[] {"affixes", "socketed_gems"}) {
            var type = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(ApothicCarry.MOD, name));
            if (type.isPresent() && stack.get(type.get()) != null)
                return true;
        }
        return false;
    }
}
