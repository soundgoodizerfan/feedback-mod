// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Another mod asking by item class or vanilla tool tag whether a stack is a sword, an axe or a pickaxe. Every hafted tool is one item, so
 * neither can answer for it; its tool abilities do, computed from its live faces (a broken tool is none of them).
 */
public final class ForeignTools {

    private static final Map<TagKey<Item>, ItemAbility> TOOL_TAGS = Map.of(ItemTags.PICKAXES, ItemAbilities.PICKAXE_DIG,
            ItemTags.AXES, ItemAbilities.AXE_DIG, ItemTags.SHOVELS, ItemAbilities.SHOVEL_DIG, ItemTags.HOES, ItemAbilities.HOE_DIG);

    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private ForeignTools() {
    }

    public static boolean sword(ItemStack stack, String hook) {
        return can(stack, ItemAbilities.SWORD_SWEEP, hook);
    }

    public static boolean axe(ItemStack stack, String hook) {
        return can(stack, ItemAbilities.AXE_DIG, hook);
    }

    /** Whether {@code stack} does the work of the vanilla tool tag {@code tag}; false for any other tag. */
    public static boolean tagged(ItemStack stack, TagKey<Item> tag, String hook) {
        ItemAbility ability = TOOL_TAGS.get(tag);
        return ability != null && can(stack, ability, hook);
    }

    /** Logs a hook's first acceptance, so the log shows the mixin took. */
    private static boolean can(ItemStack stack, ItemAbility ability, String hook) {
        if (!stack.canPerformAction(ability))
            return false;
        if (SEEN.add(hook))
            Feedback.LOGGER.debug("tool compat: {} accepts a tool by ability", hook);
        return true;
    }
}
