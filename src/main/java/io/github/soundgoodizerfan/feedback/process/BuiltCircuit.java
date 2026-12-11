// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The circuit item built into a machine item, as a data component value. A component must compare by value and never
 * change, which a bare {@link ItemStack} does not, so the stack is copied on the way in and out. It is saved as the stack alone.
 */
public final class BuiltCircuit {

    public static final Codec<BuiltCircuit> CODEC = ItemStack.CODEC.xmap(BuiltCircuit::new, BuiltCircuit::stack);
    public static final StreamCodec<RegistryFriendlyByteBuf, BuiltCircuit> STREAM_CODEC =
            ItemStack.STREAM_CODEC.map(BuiltCircuit::new, BuiltCircuit::stack);

    private final ItemStack stack;

    public BuiltCircuit(ItemStack stack) {
        this.stack = stack.copy();
    }

    /** A copy of the circuit item. */
    public ItemStack stack() {
        return stack.copy();
    }

    /** The circuit in a component read, or null when the item carries none. */
    @Nullable
    public static ItemStack stackOf(@Nullable BuiltCircuit built) {
        return built == null ? null : built.stack();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof BuiltCircuit b && ItemStack.matches(stack, b.stack);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount();
    }
}
