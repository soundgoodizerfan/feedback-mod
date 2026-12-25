// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FluidBuckets;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Which of the mod's own items do nothing without another mod. Such an item is left out of the creative tabs (and so out of JEI) while
 * that mod is absent, and its recipes carry the matching load condition. A new interop item is added here in the same change as its recipe.
 * Items generated from another mod's material need no entry: they are not registered at all without it. A register whose items exist only
 * with their mod goes through {@link #register}, which gives them its name.
 */
public final class Interop {

    public static final String THAUMATURGE = "thaumaturge";
    public static final String ARS_NOUVEAU = "ars_nouveau";
    public static final String IRONS_SPELLBOOKS = "irons_spellbooks";
    public static final String OCCULTISM = "occultism";
    public static final String BOTANIA = "botania";
    public static final String APOTHIC_ENCHANTING = "apothic_enchanting";

    private static Boolean energyMod;

    /** Items and entities registered only while the mod they are made for is loaded, by id. */
    private static final Map<ResourceLocation, String> OWNED = new HashMap<>();

    private Interop() {
    }

    /** Registers {@code things} (items or entity types), all made for {@code mod} and only registered with it, so they carry its name in JEI and Jade. */
    public static void register(String mod, DeferredRegister<?> things, IEventBus modBus) {
        things.getEntries().forEach(entry -> OWNED.put(entry.getId(), mod));
        things.register(modBus);
    }

    /** Whether {@code item} has nothing to work with in this pack. */
    public static boolean hidden(Item item) {
        if (item == FItems.ENERGY_FITTING.get())
            return !energyModPresent();
        String mod = modOf(item);
        return mod != null && !ModList.get().isLoaded(mod);
    }

    /** The mod name JEI and Jade print for an item made for another mod ("Feedback: Goety"), or null for every other item. */
    public static String brand(Item item) {
        return name(modOf(item));
    }

    /** {@link #brand(Item)} for a placed block: its item's, or a placed fluid's bucket's. */
    public static String brand(Block block) {
        return block instanceof LiquidBlock liquid ? brand(liquid.fluid) : brand(block.asItem());
    }

    /** {@link #brand(Item)} for a fluid: its bucket's. */
    public static String brand(Fluid fluid) {
        return brand(FluidBuckets.filled(fluid).getItem());
    }

    /** {@link #brand(Item)} for a creature. */
    public static String brand(EntityType<?> type) {
        return name(OWNED.get(BuiltInRegistries.ENTITY_TYPE.getKey(type)));
    }

    private static String name(String mod) {
        if (mod == null)
            return null;
        return ModList.get().getModContainerById(mod).map(c -> "Feedback: " + c.getModInfo().getDisplayName()).orElse(null);
    }

    /** The mod one of the mod's own items is made for, or null. */
    private static String modOf(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(Feedback.MOD_ID))
            return null;
        String owner = OWNED.get(id);
        if (owner != null)
            return owner;
        // Ars makes the glyph items itself, from the spell parts we register with it.
        if (arsNouveau(item) || id.getPath().startsWith("glyph_"))
            return ARS_NOUVEAU;
        if (item == FItems.ORDER_READER.get())
            return "townstead";
        if (item == FItems.WARD_GAUGE.get() || ironsGear(item))
            return IRONS_SPELLBOOKS;
        if (item instanceof io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem core)
            return core.kind().mod;
        if (io.github.soundgoodizerfan.feedback.compat.malum.MalumRegistry.owns(item))
            return io.github.soundgoodizerfan.feedback.compat.malum.MalumCompat.MOD;
        if (io.github.soundgoodizerfan.feedback.compat.goety.GoetyRegistry.owns(item))
            return io.github.soundgoodizerfan.feedback.compat.goety.GoetyLink.MOD;
        if (item == FItems.MATRIX_TALLY.get() || item == FItems.BINDING_BRAZIER.get() || item == FItems.DEMON_CORE.get())
            return OCCULTISM;
        if (item == FItems.MANA_GAUGE.get() || item == FItems.AMPERELLIA.get() || item == FItems.AMPERELLIA_COLLECTOR.get())
            return BOTANIA;
        if (item == FModular.RAVEN_ENCHANTING_TABLE_ITEM.get())
            return APOTHIC_ENCHANTING;
        // The molten buckets are registered only with Thaumaturge, so hiding never reaches them; the name does.
        if (thaumaturge(item) || id.getPath().startsWith("molten_thaumium") || id.getPath().startsWith("molten_essentia_"))
            return THAUMATURGE;
        return null;
    }

    private static boolean ironsGear(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return (id.getPath().equals("spellbook") || id.getPath().startsWith("spellbook_") || id.getPath().equals("staff_focus")
                        || item == FItems.RADIATION_LINED_CLOTH.get());
    }

    private static boolean arsNouveau(Item item) {
        return item == FItems.SOURCE_GAUGE.get() || item == FItems.SPELL_RECEIVER.get() || item == FItems.SOURCE_HEARTH.get();
    }

    private static boolean thaumaturge(Item item) {
        return item == FItems.VIS_COIL.get() || item == FItems.VIS_TAP.get() || item == FItems.ESSENTIA_ADAPTER.get()
                || item == FItems.ESSENTIA_VENT.get() || item == FItems.AURA_SENSOR.get() || item == FItems.TAINT_GLAZE.get()
                || item == FItems.SCRUBBING_BED.get();
    }

    /**
     * Whether any other mod brings Forge Energy, which is what the Energy Fitting feeds. There is no one mod to ask for, so this looks for
     * another mod's item that stores it. Asked once, after registration: during the first datapack load or later.
     */
    public static synchronized boolean energyModPresent() {
        if (energyMod == null)
            energyMod = BuiltInRegistries.ITEM.entrySet().stream().anyMatch(e -> {
                ResourceLocation id = e.getKey().location();
                if (id.getNamespace().equals(Feedback.MOD_ID) || id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE))
                    return false;
                try {
                    return new ItemStack(e.getValue()).getCapability(Capabilities.EnergyStorage.ITEM) != null;
                } catch (RuntimeException broken) {
                    // Another mod's capability provider that cannot answer for a bare stack says nothing either way.
                    Feedback.LOGGER.debug("interop: {} could not be asked for energy storage", id, broken);
                    return false;
                }
            });
        return energyMod;
    }
}
