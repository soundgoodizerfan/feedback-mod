// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import java.util.EnumMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Material.Perk;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * Perks that are an attribute: a build with such a part grants it while held (a tool) or worn (armour). Several parts take the highest
 * level, never a sum. An attribute of an absent mod is skipped.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class GrantPerks {

    private record Grant(ResourceLocation attribute, double perLevel, Operation operation) {
    }

    private static final Map<Perk, Grant> GRANTS = new EnumMap<>(Map.of(
            Perk.MANA_WELL, new Grant(ResourceLocation.parse("irons_spellbooks:max_mana"), 30, Operation.ADD_VALUE),
            Perk.MANA_FLOW, new Grant(ResourceLocation.parse("irons_spellbooks:mana_regen"), 0.05, Operation.ADD_MULTIPLIED_BASE),
            Perk.SPELL_FORCE, new Grant(ResourceLocation.parse("irons_spellbooks:spell_power"), 0.02, Operation.ADD_MULTIPLIED_BASE),
            Perk.GUARD, new Grant(ResourceLocation.parse("minecraft:generic.armor"), 1, Operation.ADD_VALUE),
            Perk.FEEBLE, new Grant(ResourceLocation.parse("minecraft:generic.attack_damage"), -0.05, Operation.ADD_MULTIPLIED_BASE),
            Perk.LONG_REACH, new Grant(ResourceLocation.parse("minecraft:player.block_interaction_range"), 0.5, Operation.ADD_VALUE)));

    /** Long reach is two attributes: the hand's on a block (above) and the blow's on a creature. */
    private static final Grant BLOW_REACH = new Grant(ResourceLocation.parse("minecraft:player.entity_interaction_range"), 0.5, Operation.ADD_VALUE);

    private GrantPerks() {
    }

    /** The highest level of {@code perk} among the materials of {@code stack}'s parts, 0 for none. */
    public static int level(ItemStack stack, Perk perk) {
        GearBuild design = ModularStacks.build(stack);
        if (design == null)
            return 0;
        int out = 0;
        for (GearBuild.Fill part : design.fills()) {
            Material m = MaterialTable.get().materials().get(GearBake.main(part, GearData.known()));
            if (m != null)
                out = Math.max(out, m.get(MaterialFacets.PERKS).getOrDefault(perk, 0));
        }
        return out;
    }

    private static boolean carried(ItemStack stack, ResourceLocation attribute) {
        var kept = stack.get(FDataComponents.CARRIED_ATTRIBUTES.get());
        return kept != null && kept.modifiers().stream().anyMatch(e -> e.attribute().unwrapKey().map(k -> k.location().equals(attribute)).orElse(false));
    }

    /**
     * The attributes a build's perks grant, one per perk at the highest level on any part, handed to {@code sink} under {@code piece} (a worn
     * curio passes its slot, so two worn pieces never share an id). The same grants a piece in an armour slot or a hand gets from
     * {@link #attributes}; a curio takes them through its own event ({@code ModularCurio}).
     */
    public static void grants(ItemStack stack, String piece, java.util.function.BiConsumer<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, AttributeModifier> sink) {
        GRANTS.forEach((perk, grant) -> {
            int level = level(stack, perk);
            if (level > 0 && !carried(stack, grant.attribute()))
                BuiltInRegistries.ATTRIBUTE.getHolder(grant.attribute()).ifPresent(attribute -> sink.accept(attribute,
                        new AttributeModifier(Feedback.id("grant_" + perk.getSerializedName() + "_" + piece), level * grant.perLevel(), grant.operation())));
        });
    }

    @SubscribeEvent
    public static void attributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        // A worn curio is given its grants by its own event, not as a held item.
        if (ModularStacks.build(stack) == null || ModularStacks.broken(stack) || stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularCurio)
            return;
        var slot = stack.getItem() instanceof ModularArmor armor ? EquipmentSlotGroup.bySlot(armor.getType().getSlot()) : EquipmentSlotGroup.MAINHAND;
        String piece = stack.getItem() instanceof ModularArmor armor ? armor.getType().getName() : "held";
        GRANTS.forEach((perk, grant) -> {
            int level = level(stack, perk);
            // A found piece converted into this build already carries that attribute from the mod's own item: never both.
            if (level > 0 && !carried(stack, grant.attribute()))
                BuiltInRegistries.ATTRIBUTE.getHolder(grant.attribute()).ifPresent(attribute -> event.addModifier(attribute,
                        new AttributeModifier(Feedback.id("grant_" + perk.getSerializedName() + "_" + piece), level * grant.perLevel(),
                                grant.operation()), slot));
        });
        int reach = level(stack, Perk.LONG_REACH);
        if (reach > 0 && !carried(stack, BLOW_REACH.attribute()))
            BuiltInRegistries.ATTRIBUTE.getHolder(BLOW_REACH.attribute()).ifPresent(attribute -> event.addModifier(attribute,
                    new AttributeModifier(Feedback.id("grant_long_reach_" + piece), reach * BLOW_REACH.perLevel(), BLOW_REACH.operation()), slot));
    }
}
