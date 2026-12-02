// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.fml.ModList;

/**
 * Where Feedback's benches meet Apotheosis' item state, with no compile-time dependency (MIT, Shadows-of-Fire, read at branch
 * {@code 1.21}, commit {@code 84e27e7}; clone {@code ../Apotheosis-reference}).
 * <p>
 * <b>Carry.</b> Rarity, affixes, sockets and the gems in them are data components in the {@code apotheosis} namespace. A modular tool keeps
 * them on its whole stack; taken apart, they ride the primary part's stack and come back when that part is built into a tool, so a socketed
 * gem is never lost. Taken: the component ids ({@code apotheosis:affixes}, {@code rarity}, {@code affix_name}, {@code sockets},
 * {@code socketed_gems}, {@code durability_bonus}, the loot-origin flags). Rejected: their salvaging table's rule that rework destroys them,
 * and any side table keyed on item id.
 * <p>
 * <b>Smithing reaction.</b> Their {@code ReactiveSmithingRecipe.onCraft} is called by a mixin on vanilla's {@code SmithingMenu} only, so
 * at Feedback's smithing bench the withdrawal, malice and supremacy recipes never ran. {@link #craft} calls it. Taken: the interface and
 * its three-slot container contract (template, base, addition). Rejected: their mixin, and the sized upgrade recipes (disabled in data).
 */
public final class ApothicCarry {

    public static final String MOD = "apotheosis";

    private static final String REACTIVE = "dev.shadowsoffire.apotheosis.socket.ReactiveSmithingRecipe";

    private static Class<?> reactive;
    private static Method onCraft;
    private static boolean resolved;

    private ApothicCarry() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD);
    }

    /** Every Apotheosis component type the item's state is made of. */
    private static List<DataComponentType<?>> types() {
        List<DataComponentType<?>> out = new ArrayList<>();
        for (var e : BuiltInRegistries.DATA_COMPONENT_TYPE.entrySet())
            if (e.getKey().location().getNamespace().equals(MOD))
                out.add(e.getValue());
        return out;
    }

    /** Puts {@code tool}'s Apotheosis state on {@code part}, the primary part given back by a take-apart. */
    public static void leaveWith(ItemStack tool, ItemStack part) {
        if (loaded())
            copy(tool, part);
    }

    /** Gives {@code tool}, being built, the Apotheosis state of {@code primary}, the primary part going into it. */
    public static void takeFrom(ItemStack tool, ItemStack primary) {
        if (loaded())
            copy(primary, tool);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void copy(ItemStack from, ItemStack to) {
        if (from.isEmpty() || to.isEmpty())
            return;
        for (DataComponentType type : types()) {
            Object value = from.get(type);
            if (value != null)
                to.set(type, value);
        }
    }

    /**
     * Calls Apotheosis' reaction for a smithing recipe that has one, as their menu does when the output is taken: before the inputs shrink,
     * on a three-slot view (template, base, addition). {@code output} is what the player takes; the reaction may change it.
     */
    public static void craft(Recipe<?> recipe, ItemStack template, ItemStack base, ItemStack addition, Player player, ItemStack output) {
        if (!loaded() || !resolve() || !reactive.isInstance(recipe))
            return;
        Container view = new SimpleContainer(template, base, addition);
        try {
            onCraft.invoke(recipe, view, player, output);
        } catch (ReflectiveOperationException | RuntimeException broken) {
            Feedback.LOGGER.warn("apotheosis smithing reaction failed for {}", recipe, broken);
        }
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            try {
                reactive = Class.forName(REACTIVE);
                onCraft = reactive.getMethod("onCraft", Container.class, Player.class, ItemStack.class);
            } catch (ReflectiveOperationException missing) {
                Feedback.LOGGER.warn("apotheosis is loaded but {} was not found: smithing reactions are off", REACTIVE);
                reactive = null;
            }
        }
        return reactive != null;
    }
}
