// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Collects a card's slots as the cards are written: {@code addInputSlot(x, y).addItemStacks(stacks)}. The frames (standard or output) are
 * the viewer's; the calls that name one are kept so a card reads the same wherever it is shown. The names a slot may be given let a card
 * read what another slot shows.
 */
public final class CardLayout {

    private final List<Slot> slots = new ArrayList<>();

    public Slot addInputSlot(int x, int y) {
        return addSlot(CardSlot.Role.INPUT, x, y);
    }

    public Slot addOutputSlot(int x, int y) {
        return addSlot(CardSlot.Role.OUTPUT, x, y);
    }

    public Slot addSlot(CardSlot.Role role, int x, int y) {
        Slot slot = new Slot(role, x, y);
        slots.add(slot);
        return slot;
    }

    public List<CardSlot> slots() {
        return slots.stream().map(Slot::build).toList();
    }

    /** The slot called {@code name}, or null. */
    public Slot named(String name) {
        for (Slot s : slots)
            if (name.equals(s.name))
                return s;
        return null;
    }

    public final class Slot {
        private final CardSlot.Role role;
        private final int x, y;
        private final List<ItemStack> items = new ArrayList<>();
        private final List<ItemStack> lookup = new ArrayList<>();
        private final List<FluidStack> fluids = new ArrayList<>();
        private final List<Component> tooltip = new ArrayList<>();
        private String name;
        private int fluidCapacity;

        private Slot(CardSlot.Role role, int x, int y) {
            this.role = role;
            this.x = x;
            this.y = y;
        }

        public Slot setStandardSlotBackground() {
            return this;
        }

        public Slot setOutputSlotBackground() {
            return this;
        }

        /** The amount a fluid here is drawn against, so a small amount still fills the slot; the slot is always 16 by 16. */
        public Slot setFluidRenderer(long capacity, boolean showCapacity, int width, int height) {
            this.fluidCapacity = (int) capacity;
            return this;
        }

        public Slot addItemStack(ItemStack stack) {
            items.add(stack);
            return this;
        }

        public Slot addItemStacks(Collection<ItemStack> stacks) {
            items.addAll(stacks);
            return this;
        }

        /** A material, not an item: one plain form on show, the material named on hover, and every other item of it found by a lookup only. */
        public Slot addMaterial(ResourceLocation id, Material material) {
            if (!addPlain(id, material))
                return this;
            return addTooltip(Component.translatable("feedback.jei.any_form", Material.name(id)));
        }

        /** As {@link #addMaterial}, unnamed: for a slot that cycles several materials. False when the material has no item. */
        public boolean addPlain(ResourceLocation id, Material material) {
            ItemStack plain = material.plainStack(id);
            if (plain.isEmpty())
                return false;
            items.add(plain);
            for (ItemStack stack : material.shownStacks(id))
                if (!ItemStack.isSameItemSameComponents(stack, plain))
                    lookup.add(stack);
            return true;
        }

        public Slot addIngredients(Ingredient ingredient) {
            for (ItemStack stack : ingredient.getItems())
                items.add(stack);
            return this;
        }

        public Slot addFluidStack(Fluid fluid, long amount) {
            fluids.add(new FluidStack(fluid, (int) amount));
            return this;
        }

        public Slot addTooltip(Component line) {
            tooltip.add(line);
            return this;
        }

        /** What the slot shows first, for a card that reads another slot. */
        public ItemStack first() {
            return items.isEmpty() ? ItemStack.EMPTY : items.get(0);
        }

        private CardSlot build() {
            return new CardSlot(x, y, role, List.copyOf(items), List.copyOf(fluids), List.copyOf(tooltip), fluidCapacity, List.copyOf(lookup));
        }
    }
}
