// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.twilight;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.lang.reflect.Method;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Lets a tool with the giant dig perk start Twilight Forest's own 4x4x4 dig. Its giant pickaxe marks the player with the tick a block is broken
 * in; a modular tool is not that item, so the mark is made here, by name, and its code does the rest (the volume, and one giant block for 64
 * alike). Warns once and stops if the attachment changes.
 */
public final class GiantDig {

    private static boolean broken;

    private GiantDig() {
    }

    /** Marks this tick as a giant dig, unless it is marked already (the dig breaks its other blocks within the same tick). */
    public static void mark(Player player) {
        if (broken)
            return;
        try {
            AttachmentType<?> type = NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.parse("twilightforest:giant_pickaxe_mining"));
            Object mark = player.getData(type);
            long now = player.level().getGameTime();
            Method read = mark.getClass().getMethod("getMining");
            if ((long) read.invoke(mark) == now)
                return;
            mark.getClass().getMethod("setMining", long.class).invoke(mark, now);
            mark.getClass().getMethod("setBreaking", boolean.class).invoke(mark, false);
            mark.getClass().getMethod("setGiantBlockConversion", int.class).invoke(mark, 0);
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            Feedback.LOGGER.warn("Twilight Forest's giant pickaxe mark could not be set; the giant dig perk does nothing", e);
        }
    }
}
