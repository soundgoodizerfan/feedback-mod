// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.occultism;

import io.github.soundgoodizerfan.feedback.compat.HostMaterials;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Makes a modular digging tool with an iesnium (or other Occultism-material) part count as Occultism's own otherworld tool, so it uncovers
 * otherworld blocks as an iesnium pickaxe does. Occultism reads a tool's harvest tier from the item class and, for any other stack, from the
 * public data component {@code occultism:otherworld_tool_tier} (an int: 1 or 2); this sets that component by registry lookup, so no
 * Occultism type is named and a pack without the mod never gets here.
 *
 * <p>Taken: the component id and its meaning (tier two, as its iesnium and infused pickaxes report). Rejected: its item-identity checks
 * (breaking covered otherworld logs and the iesnium knife's player heads test the item id and are not reachable without a mixin), any code.
 */
public final class OccultismGear {

    private static final ResourceLocation TIER = ResourceLocation.fromNamespaceAndPath("occultism", "otherworld_tool_tier");
    private static final int DIGGING_TIER = 2;

    private OccultismGear() {
    }

    /** Sets or clears the otherworld tier on {@code stack} from the materials of {@code design}; {@code digs} is whether the bake gave it a tool. */
    @SuppressWarnings("unchecked")
    public static void apply(ItemStack stack, ModularDesign design, boolean digs) {
        if (!ModList.get().isLoaded("occultism"))
            return;
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(TIER);
        if (type == null)
            return;
        boolean host = digs && design.parts().stream().anyMatch(p -> HostMaterials.of(p, "occultism"));
        if (host)
            stack.set((DataComponentType<Integer>) type, DIGGING_TIER);
        else
            stack.remove(type);
    }
}
