// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.thaumaturge.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;

import io.github.soundgoodizerfan.feedback.compat.thaumaturge.AspectReplacements;
import io.github.soundgoodizerfan.feedback.data.AspectData;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.process.FormType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.registry.FModular;

/**
 * What a modular item scans as: the aspects of the materials it is built from, by how much of each went in, so an iron-headed and a
 * bronze-headed pickaxe differ. Thaumaturge's index keys aspects by item id, but for a stack it first asks the stack's
 * {@code EssentiaCapabilities.CONTAINER} (an item capability) and uses that view's aspects when it has any; every modular item and part item
 * answers that here. Loaded only through {@link #init}.
 *
 * <p>Taken from Thaumaturge (source-available, publishing barred, dormancy converts it to MIT): the public item capability
 * {@code EssentiaCapabilities.CONTAINER} and the interface {@code IItemEssentia} (and that the index reads it for a stack), {@code AspectList},
 * {@code AspectInstance} and {@code Aspects.resolve}, as a reader of its source, and its rule for the aspects equipment adds (four
 * warding a point of armour, a tool aspect by durability grade, harm by attack damage, harm and flight for a launcher). Rejected: its code, its values, and treating the item as an
 * essentia container (the view takes nothing and stores nothing; {@code setAspects} does nothing).
 */
public final class ThaumaturgeModularAspects {

    /** Thaumaturge's own cap per aspect per item. */
    private static final int MAX_AMOUNT = 500;
    /** The craft an assembly adds, as {@code AspectData} gives an engineered item. */
    private static final int ASSEMBLY_FABRICO = 2;
    // Thaumaturge's rule for equipment, so a made tool carries what a vanilla one does.
    private static final int ASPECT_PER_POINT = 4;
    private static final int SWORD_BASE = 2;
    private static final int LAUNCHER_AVERSIO = 10;
    private static final int LAUNCHER_VOLATUS = 5;

    /** The registries of each side, kept from the last tag update: an aspect is a dynamic registry entry, and a capability gets no level. */
    private static volatile HolderLookup.Provider serverRegistries;
    private static volatile HolderLookup.Provider clientRegistries;
    /** A material's aspects for an ingot-sized piece, so a tooltip does not rework them every frame; cleared whenever data reloads. */
    private static final Map<ResourceLocation, Map<String, Float>> PER_INGOT = new ConcurrentHashMap<>();

    private ThaumaturgeModularAspects() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(ThaumaturgeModularAspects::capabilities);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> {
            PER_INGOT.clear();
            if (e.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
                serverRegistries = e.getRegistryAccess();
            else
                clientRegistries = e.getRegistryAccess();
        });
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        // A replacement scans as what it replaces (ThaumaturgeAspectRules), whatever it is built of.
        var replacements = AspectReplacements.map().keySet();
        for (Item item : BuiltInRegistries.ITEM)
            if ((item instanceof Modular || item instanceof ModularPartItem) && !replacements.contains(item))
                event.registerItem(EssentiaCapabilities.CONTAINER, (stack, ctx) -> view(stack), item);
    }

    /** The view for a stack that is built of something, else none (so Thaumaturge falls back to the item's own entry). */
    private static IItemEssentia view(ItemStack stack) {
        AspectList list = aspects(stack);
        // One line per item the first time it scans, to check in run/logs/latest.log that Thaumaturge asked and what it was told.
        if (LOGGED.add(stack.getItem()))
            LOG.info("modular aspects for {}: {}", BuiltInRegistries.ITEM.getKey(stack.getItem()), list.isEmpty() ? "none (registries or parts missing)" : list);
        return list.isEmpty() ? null : new View(list);
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("feedback/aspects");
    private static final java.util.Set<Item> LOGGED = ConcurrentHashMap.newKeySet();

    private static AspectList aspects(ItemStack stack) {
        Map<String, Float> sum = new LinkedHashMap<>();
        gather(stack, sum, 0);
        if (sum.isEmpty())
            return AspectList.EMPTY;
        sum.merge("fabrico", (float) ASSEMBLY_FABRICO, Float::sum);
        equipment(stack).forEach((aspect, amount) -> sum.merge(aspect, amount, Math::max));
        HolderLookup.Provider registries = registries();
        if (registries == null)
            return AspectList.EMPTY;
        AspectList out = AspectList.EMPTY;
        for (Map.Entry<String, Float> e : sum.entrySet()) {
            var holder = Aspects.resolve(registries, ResourceKey.<IAspect>create(IAspect.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath("thaumaturge", e.getKey())));
            if (holder != null)
                out = out.add(new AspectInstance(holder, Math.max(1, Math.min(MAX_AMOUNT, Math.round(e.getValue())))));
        }
        // What the thing is for, which no material says (a sensing probe senses): the item's own entry lies under the sum.
        return out.merge(AspectIndexAccess.index().of(stack.getItem()));
    }

    /** What the stack does in the hand or on the body, from its own figures: warding for armour, tool or harm aspects for the rest. */
    private static Map<String, Float> equipment(ItemStack stack) {
        Map<String, Float> out = new LinkedHashMap<>();
        double armour = 0;
        double attack = 0;
        for (var entry : stack.getAttributeModifiers().modifiers()) {
            if (entry.modifier().operation() != AttributeModifier.Operation.ADD_VALUE)
                continue;
            if (entry.attribute().equals(Attributes.ARMOR))
                armour += entry.modifier().amount();
            else if (entry.attribute().equals(Attributes.ATTACK_DAMAGE))
                attack += entry.modifier().amount();
        }
        if (armour >= 1)
            out.put("praemunio", (float) ((int) armour * ASPECT_PER_POINT));
        if (stack.canPerformAction(ItemAbilities.SWORD_SWEEP) || stack.is(ItemTags.SWORDS)) {
            if (attack >= 1)
                out.put("aversio", (float) (Math.max(1, (int) attack - SWORD_BASE) * ASPECT_PER_POINT));
        } else if (stack.getItem() instanceof ProjectileWeaponItem) {
            out.put("aversio", (float) LAUNCHER_AVERSIO);
            out.put("volatus", (float) LAUNCHER_VOLATUS);
        } else if (stack.canPerformAction(ItemAbilities.PICKAXE_DIG) || stack.canPerformAction(ItemAbilities.AXE_DIG)
                || stack.canPerformAction(ItemAbilities.SHOVEL_DIG) || stack.canPerformAction(ItemAbilities.HOE_DIG)
                || stack.canPerformAction(ItemAbilities.SHEARS_DIG)) {
            int durability = stack.getMaxDamage();
            int grade = durability <= 59 ? 1 : durability <= 131 ? 2 : durability <= 250 ? 3 : 4;
            out.put("instrumentum", (float) (grade * ASPECT_PER_POINT));
        }
        return out;
    }

    /** Adds what the stack is made of to {@code sum}; a part nested in a design (a suit's module) is counted in turn. */
    private static void gather(ItemStack stack, Map<String, Float> sum, int depth) {
        if (depth > 4)
            return;
        GearData data = GearData.known();
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made != null)
            add(sum, GearBake.main(made, data), made.stock(), made.count());
        GearBuild design = ModularStacks.build(stack);
        if (design == null)
            return;
        for (GearBuild.Fill part : design.fills()) {
            if (!part.held().isEmpty())
                gather(part.held(), sum, depth + 1);
            else
                add(sum, GearBake.main(part, data), part.form(), part.count());
        }
    }

    private static void add(Map<String, Float> sum, ResourceLocation id, String form, int count) {
        Material material = id == null ? null : MaterialTable.get().materials().get(id);
        if (material == null)
            return;
        float volume = (float) FormItems.volume(form) / FormType.DEFAULT_MB * Math.max(1, count);
        PER_INGOT.computeIfAbsent(id, k -> AspectData.aspects(material, ""))
                .forEach((aspect, perIngot) -> sum.merge(aspect, perIngot * volume, Float::sum));
    }

    /** The server's registries on the server thread, the client's otherwise (a dedicated server has no client's). */
    private static HolderLookup.Provider registries() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.isSameThread() || clientRegistries == null)
            return serverRegistries;
        return clientRegistries;
    }

    /** A read-only view: the item is not a container, it only says what it is made of. */
    private record View(AspectList aspects) implements IItemEssentia {
        @Override
        public AspectList getAspects() {
            return aspects;
        }

        @Override
        public void setAspects(AspectList ignored) {
        }
    }
}
