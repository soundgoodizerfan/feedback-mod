// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

/**
 * A foreign item that works by its own mod's enchantments (a Goety focus, a haunted broom): the Enchanting Table writes the enchantment
 * itself, under the word whose {@code books} name it, so the other mod reads it as its own. It has no material, so the level goes up to the
 * enchantment's own most.
 */
public final class Vessel {

    private Vessel() {
    }

    /** One word the item takes, on one side, and the enchantment it writes. */
    public record Word(Attunements.Effect effect, boolean mirror, Holder<Enchantment> enchantment) {
    }

    /** Mods whose items hold their enchantments this way. */
    private static final String GOETY = "goety";

    public static List<Word> of(ItemStack stack, Level level) {
        List<Word> out = new ArrayList<>();
        var item = stack.getItem();
        if (stack.isEmpty() || item instanceof Modular || item instanceof ModularPartItem || item instanceof CutterHeadItem)
            return out;
        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(h -> h.key().location().getNamespace().equals(GOETY) && stack.supportsEnchantment(h))
                .forEach(h -> Rites.phraseOf(h.key().location())
                        .ifPresent(p -> out.add(new Word(p.effect(), p.mirrored(), h))));
        return out;
    }
}
