// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * The found builds as stacks, whole, for the creative tab and JEI. Read from the mod's own loot tables
 * ({@code data/feedback/loot_table/famous}), so each build is written once; the tables' chance and wear are left out.
 */
public final class FamousBuilds {

    private static final List<String> NAMES = List.of("feedbacker", "knuckleblaster", "whiplash", "pip_boy");

    private FamousBuilds() {
    }

    /** Skin path to its stack, unbaked; a build that does not read is logged and left out. */
    public static Map<String, ItemStack> stacks(HolderLookup.Provider registries) {
        Map<String, ItemStack> out = new LinkedHashMap<>();
        for (String name : NAMES) {
            var path = ModList.get().getModFileById(Feedback.MOD_ID).getFile().findResource("data", Feedback.MOD_ID, "loot_table", "famous", name + ".json");
            try (Reader reader = Files.newBufferedReader(path)) {
                JsonObject entry = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject()
                        .getAsJsonArray("entries").get(0).getAsJsonObject();
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.get("name").getAsString())));
                for (JsonElement function : entry.getAsJsonArray("functions")) {
                    JsonElement components = function.getAsJsonObject().get("components");
                    if (components != null)
                        stack.applyComponents(DataComponentPatch.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), components)
                                .getOrThrow());
                }
                out.put(name, stack);
            } catch (IOException | RuntimeException e) {
                Feedback.LOGGER.error("Famous build {} did not read", path, e);
            }
        }
        return out;
    }

    /** The items the builds are made on. */
    public static List<net.minecraft.world.item.Item> items() {
        return List.of(FModular.curio("bracer"), FModular.EXO_BRACER.get());
    }
}
