// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;
import java.util.function.BiPredicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/**
 * The look of another mod's armour that a converted piece keeps. A piece in {@link #KEEPS_LOOK} converts to modular armour as any other, and its
 * plate remembers the item it was ({@link GearBuild.Fill#look}); worn and as an icon it is drawn as that item, by that item's own mod. The look
 * belongs to the plate: it goes with the plate when the armour is taken apart, and a different plate has its own.
 */
public final class HostLook {

    private HostLook() {
    }

    /** Armour that is still drawn as itself once converted. */
    public static final TagKey<Item> KEEPS_LOOK = TagKey.create(Registries.ITEM, Feedback.id("keeps_look"));

    /** Whether a look worn in a slot hides the wearer's outer skin layer there; the host's own compat sets it. */
    public static BiPredicate<ItemStack, EquipmentSlot> hidesSkin = (look, slot) -> false;

    /** The components a host's armour chooses its own model, texture or colour by; everything else stays with the converted stack. */
    private static final List<ResourceLocation> DRAWN_BY = List.of(ResourceLocation.withDefaultNamespace("base_color"),
            ResourceLocation.withDefaultNamespace("dyed_color"), ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "clothing_variant"));

    /** What a plate made from {@code piece} remembers of it: the bare item and the components it is drawn by. */
    static ItemStack remember(ItemStack piece) {
        ItemStack look = new ItemStack(piece.getItem());
        for (ResourceLocation id : DRAWN_BY) {
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id);
            if (type != null)
                copy(type, piece, look);
        }
        return look;
    }

    private static <T> void copy(DataComponentType<T> type, ItemStack from, ItemStack to) {
        T value = from.get(type);
        if (value != null)
            to.set(type, value);
    }

    /**
     * The stack {@code worn} is drawn as, or empty for a piece with a look of its own. A dye put on the plate since shows on a host piece that takes
     * dye, and the worn piece's shimmer shows on it.
     */
    public static ItemStack of(ItemStack worn) {
        if (!(worn.getItem() instanceof ModularArmor))
            return ItemStack.EMPTY;
        GearBuild build = ModularStacks.build(worn);
        GearType type = build == null ? null : GearData.known().types().get(build.type());
        GearBuild.Fill plate = type == null ? null : build.fill(type.wearing());
        if (plate == null || plate.look().isEmpty())
            return ItemStack.EMPTY;
        ItemStack look = plate.look();
        boolean dyed = plate.dye() != GearBuild.UNDYED && look.is(ItemTags.DYEABLE);
        boolean foil = worn.hasFoil();
        if (!dyed && !foil)
            return look;
        look = look.copy();
        if (dyed)
            look.set(DataComponents.DYED_COLOR, new DyedItemColor(plate.dye(), false));
        if (foil)
            look.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return look;
    }
}
