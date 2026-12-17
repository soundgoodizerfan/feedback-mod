// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.EventTrigger;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The ages ({@link Age}, {@code data/<ns>/age/*.json}), and the moment a player enters one: taking a made tool or part out of a craft,
 * a bench or the Engineering Table fires the age advancement of each material it is made of. Found gear never passes through here, so it
 * does not count. Display only: nothing reads an age to allow or refuse a thing. The machine age is entered by an act, not a material
 * ({@link #MACHINE}). Synced to the client so a tooltip can name an age.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class Ages extends io.github.soundgoodizerfan.feedback.core.DataTable<Age> {

    /** The machine age's event: a shop machine cut a part to a measured size (a lathe, drill press or grinding wheel). */
    public static final String MACHINE = "progress/age/machine";

    private static final Ages INSTANCE = new Ages();


    private Ages() {
        super("age", Age.CODEC, Age.CODEC, "ages");
    }

    public static Ages get() {
        return INSTANCE;
    }

    @Override
    protected com.google.gson.JsonElement prepare(ResourceLocation id, com.google.gson.JsonElement file) {
        if (file.isJsonObject())
            file.getAsJsonObject().addProperty("id", id.toString());
        return file;
    }

    /** The age whose specimen yields this treatise volume ({@code school} id, from 1), if one lists it. */
    public Optional<Age> ofVolume(String school, int volume) {
        String key = school + ":" + volume;
        return clientEntries().stream().filter(a -> a.volumes().contains(key)).findFirst();
    }

    /** The player made {@code stack}: enter the age of each material it is made of, and award a bed built. Server only. */
    public static void made(Player player, ItemStack stack) {
        io.github.soundgoodizerfan.feedback.modular.part.ModularBed.made(player, stack);
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularHafted)
            EventTrigger.fire(player, "progress/survival/hafted");
        if (!(player instanceof ServerPlayer) || stack.isEmpty() || INSTANCE.entries().isEmpty())
            return;
        Map<ResourceLocation, Material> table = MaterialTable.get().materials();
        for (ResourceLocation id : materialsOf(stack)) {
            Material m = table.get(id);
            if (m != null)
                for (Age a : INSTANCE.entries())
                    if (a.has(id, m))
                        EventTrigger.fire(player, a.event());
        }
    }

    /** Every material a made part or built tool carries, main and extra slots; none for stock and found vanilla items. */
    static List<ResourceLocation> materialsOf(ItemStack stack) {
        List<ResourceLocation> out = new ArrayList<>();
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made != null)
            out.addAll(made.materials().values());
        GearBuild design = ModularStacks.build(stack);
        if (design != null)
            for (GearBuild.Fill p : design.fills())
                out.addAll(p.materials().values());
        return out;
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        made(event.getEntity(), event.getCrafting());
    }
}
