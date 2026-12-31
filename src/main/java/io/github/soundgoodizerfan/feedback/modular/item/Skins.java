// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A found build's skin ({@code feedback:skin}): a name and a look over an ordinary build, and nothing it does. It rides the stack
 * through repair and part swaps (which copy the stack) and is gone once the thing is taken apart (parts are new stacks).
 */
public final class Skins {

    private Skins() {
    }

    /** The skin {@code stack} wears, or null. */
    @Nullable
    public static ResourceLocation of(ItemStack stack) {
        return stack.get(FDataComponents.SKIN.get());
    }

    public static Component name(ResourceLocation skin) {
        return Component.translatable(key(skin));
    }

    /**
     * The skin's lines, lang keys {@code skin.<ns>.<path>.flavor.1}, {@code .2}, ... read until a number is missing. A leading
     * {@code "+ "} stays white before a red line; a leading {@code "= "} makes the whole line white.
     */
    public static void tooltip(ItemStack stack, List<Component> tooltip) {
        ResourceLocation skin = of(stack);
        if (skin == null)
            return;
        String base = key(skin) + ".flavor.";
        for (int i = 1; Language.getInstance().has(base + i); i++) {
            if (i == 1)
                tooltip.add(Component.empty());
            String raw = Language.getInstance().getOrDefault(base + i);
            if (raw.startsWith("= "))
                tooltip.add(Component.literal(raw.substring(2)).withStyle(ChatFormatting.WHITE));
            else if (raw.startsWith("+ "))
                tooltip.add(Component.literal("+ ").withStyle(ChatFormatting.WHITE)
                        .append(Component.literal(raw.substring(2)).withStyle(ChatFormatting.RED)));
            else
                tooltip.add(Component.translatable(base + i).withStyle(ChatFormatting.RED));
        }
    }

    private static String key(ResourceLocation skin) {
        return "skin." + skin.getNamespace() + "." + skin.getPath();
    }
}
