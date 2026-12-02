// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Apothic Enchanting's scrapping and extraction tomes at the Anvil's Repair tab (MIT, Shadows-of-Fire, read at {@code 1.21}, commit {@code eebc552}; only the
 * item ids are taken, found by registry id). The tome in the material slot and an attuned part or tool in the first slot:
 * <ul>
 *   <li><b>Scrapping</b> ({@code scrap_tome}, {@code improved_scrap_tome}): the part is lost and the lower-named half of its attunements, rounded up,
 *       come back as rites, one the output and the rest into the player's inventory. At least one rite.</li>
 *   <li><b>Extraction</b> ({@code extraction_tome}): every attunement comes back as a rite and the part is kept, stripped of them.</li>
 * </ul>
 * Each rite is of the effect at the lowest quality that lets its level be written ({@link Rites#qualityFor}), so a round trip never gains. The part's
 * flaws stay, as at the disenchant stone. Which half scrapping returns is the stone's rule (lowest names first), not a choice.
 */
final class AnvilTomes {

    private static final ResourceLocation EXTRACTION = ResourceLocation.parse("apothic_enchanting:extraction_tome");
    private static final List<ResourceLocation> SCRAPPING = List.of(ResourceLocation.parse("apothic_enchanting:scrap_tome"),
            ResourceLocation.parse("apothic_enchanting:improved_scrap_tome"));

    private AnvilTomes() {
    }

    /** What the tome does to {@code item}, or null when {@code material} is no tome of ours to read or the item holds no attunement. */
    static AnvilRepair.Made make(ItemStack item, ItemStack material) {
        if (item.isEmpty() || material.isEmpty() || item.getCount() != 1)
            return null;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(material.getItem());
        boolean extract = id.equals(EXTRACTION), scrap = SCRAPPING.contains(id);
        if (!extract && !scrap)
            return null;
        MadeOf made = item.get(FDataComponents.MADE_OF.get());
        ModularDesign design = made == null ? ModularStacks.design(item) : null;
        Map<String, Float> held = new TreeMap<>();
        if (made != null)
            held.putAll(made.measures().attuned());
        else if (design != null)
            for (ModularDesign.Part p : design.parts())
                held.putAll(p.measures().attuned());
        if (held.isEmpty())
            return null;
        List<String> keys = new ArrayList<>(held.keySet());
        List<String> taken = extract ? keys : keys.subList(0, (keys.size() + 1) / 2);
        List<ItemStack> rites = new ArrayList<>();
        Map<String, Attunements.Effect> byKey = new HashMap<>();
        Attunements.known().values().forEach(e -> byKey.put(e.key(), e));
        for (String key : taken) {
            Attunements.Effect e = byKey.get(key);
            if (e != null)
                rites.add(Rites.of(e.id(), Rites.qualityFor(Math.round(Math.abs(held.get(key))))));
        }
        if (rites.isEmpty())
            return null;
        if (scrap)
            return new AnvilRepair.Made(rites.get(0), 1, rites.subList(1, rites.size()));
        ItemStack stripped = item.copy();
        if (made != null)
            stripped.set(FDataComponents.MADE_OF.get(), new MadeOf(made.material(), made.stock(), made.cells(), made.variant(), made.flaw(), made.measures().withAttuned(new HashMap<>())));
        else {
            ModularDesign out = design;
            for (ModularDesign.Part p : design.parts())
                if (!p.measures().attuned().isEmpty())
                    out = out.withPart(p.withMeasures(p.measures().withAttuned(new HashMap<>())));
            stripped.set(FModular.DESIGN.get(), out);
            ModularStacks.rebake(stripped);
        }
        return new AnvilRepair.Made(stripped, 1, rites);
    }
}
