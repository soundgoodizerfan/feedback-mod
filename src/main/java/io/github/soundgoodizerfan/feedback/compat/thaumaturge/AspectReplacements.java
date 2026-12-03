// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.thaumaturge;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Which vanilla item each Feedback replacement stands in for; a replacement scans as exactly that item does. */
public final class AspectReplacements {

    private AspectReplacements() {
    }

    /** Feedback item to the vanilla item it replaces. Only once the registries are filled. */
    public static Map<Item, Item> map() {
        Map<Item, Item> out = new LinkedHashMap<>();
        // Where several vanilla blocks become one of ours, the plain one speaks for it.
        out.put(VanillaVesselSwap.swaps().get(Blocks.ANVIL).asItem(), Items.ANVIL);
        out.put(VanillaVesselSwap.swaps().get(Blocks.PISTON).asItem(), Items.PISTON);
        // The placed bed has no item of its own: the bed a player holds is the modular one.
        out.put(FModular.BED.get(), Items.WHITE_BED);
        VanillaVesselSwap.swaps().forEach((vanilla, ours) -> out.putIfAbsent(ours.asItem(), vanilla.asItem()));
        VanillaVesselSwap.fitted().forEach((vanilla, ours) -> out.putIfAbsent(ours, vanilla.asItem()));
        for (Item vanilla : new Item[] {Items.BOW, Items.CROSSBOW, Items.SHIELD, Items.SHEARS}) {
            var id = Feedback.id(BuiltInRegistries.ITEM.getKey(vanilla).getPath());
            if (BuiltInRegistries.ITEM.containsKey(id))
                out.put(BuiltInRegistries.ITEM.get(id), vanilla);
        }
        out.remove(Items.AIR);
        return out;
    }
}
