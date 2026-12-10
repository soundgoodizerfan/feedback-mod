// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.botania;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.HostMaterials;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * Botania's armour sets, honoured on a Feedback piece made of the set's metal. A modular helmet, chestplate, leggings or boots whose plate part
 * is manasteel, elementium or terrasteel (a material that lists a {@code botania} item, {@link HostMaterials}) counts for the set exactly as the
 * Botania piece does; four of one set worn is the set. Nothing here reads an item id.
 *
 * <ul>
 * <li><b>Mana discount</b> (the helmet only, as Botania's helmets are the carriers): Botania asks each worn helmet for its item capability
 * {@code botania:mana_discount_armor}. The interface is Botania's, so it is answered with a {@link Proxy} over the class found by name; the
 * capability object is {@link ItemCapability#createVoid} on its id (NeoForge interns it, so it is the one Botania registered). Manasteel and
 * elementium give 0.1 with the set, terrasteel 0.2.</li>
 * <li><b>Manaweave:</b> the cloth set (a plate or lining of manaweave) gives 0.4 and answers {@code botania:mana_proficiency_armor} with the full set.</li>
 * <li><b>Elementium pixies:</b> each worn elementium piece adds its chance (helmet 0.11, chestplate 0.17, leggings 0.15, boots 0.09, as
 * Botania's) to the attribute {@code botania:pixie_spawn_chance}, with or without the set.</li>
 * <li><b>Terrasteel mending:</b> with the full terrasteel set, a hungry (food under 18) and hurt wearer heals 1 every 80 ticks and the helmet
 * draws 10 mana every 10 ticks from the wearer's mana items ({@code ManaItemHandler.dispatchManaExact}, by reflection).</li>
 * </ul>
 *
 * <p>Taken from Botania (Botania License; read at {@code 1.21.1-porting}, commit {@code 1c06e13}): the capability id and interface name, the
 * attribute id, and the numbers above. Rejected: its code, its set-name tooltips and its armour materials.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BotaniaArmor {

    private static final Map<String, Float> DISCOUNT = Map.of("manasteel", 0.1f, "elementium", 0.1f, "terrasteel", 0.2f, "manaweave", 0.4f);
    private static final Map<EquipmentSlot, Double> PIXIE = Map.of(EquipmentSlot.HEAD, 0.11, EquipmentSlot.CHEST, 0.17,
            EquipmentSlot.LEGS, 0.15, EquipmentSlot.FEET, 0.09);
    private static final Set<EquipmentSlot> SLOTS = Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private BotaniaArmor() {
    }

    private static boolean on() {
        return ModList.get().isLoaded("botania");
    }

    /** The set a piece belongs to ({@code manasteel}, {@code elementium}, {@code terrasteel}, {@code manaweave}) from its plate's or lining's material, or null. */
    public static String setOf(ItemStack stack) {
        if (!(stack.getItem() instanceof ModularArmor))
            return null;
        GearBuild build = ModularStacks.build(stack);
        if (build == null)
            return null;
        for (String socket : new String[]{"plate", "underlayer"}) {
            GearBuild.Fill part = build.fill(socket);
            ResourceLocation material = part == null ? null : GearBake.main(part, GearData.known());
            if (HostMaterials.of(part, "botania") && DISCOUNT.containsKey(material.getPath()))
                return material.getPath();
        }
        return null;
    }

    /** The set the wearer has all four pieces of, or null. */
    public static String fullSet(Player player) {
        String set = null;
        for (EquipmentSlot slot : SLOTS) {
            String piece = setOf(player.getItemBySlot(slot));
            if (piece == null || set != null && !set.equals(piece))
                return null;
            set = piece;
        }
        return set;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!on() || !(event.getItemStack().getItem() instanceof ModularArmor armor) || !"elementium".equals(setOf(event.getItemStack())))
            return;
        EquipmentSlot slot = armor.getEquipmentSlot();
        var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath("botania", "pixie_spawn_chance"));
        if (attribute.isPresent() && PIXIE.containsKey(slot))
            event.addModifier(attribute.get(), new AttributeModifier(Feedback.id("botania_pixie_" + slot.getName()), PIXIE.get(slot),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(slot));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!on() || player.level().isClientSide || player.tickCount % 10 != 0 || !"terrasteel".equals(fullSet(player)))
            return;
        int food = player.getFoodData().getFoodLevel();
        if (food > 0 && food < 18 && player.isHurt() && player.tickCount % 80 == 0)
            player.heal(1f);
        drawMana(player.getItemBySlot(EquipmentSlot.HEAD), player, 10);
    }

    private static void drawMana(ItemStack helm, Player player, int mana) {
        try {
            Class<?> handler = Class.forName("org.violetmoon.botania.api.mana.ManaItemHandler");
            Object instance = handler.getMethod("instance").invoke(null);
            Method m = handler.getMethod("dispatchManaExact", ItemStack.class, Player.class, int.class, boolean.class);
            m.invoke(instance, helm, player, mana, true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.debug("botania: mana draw for the terrasteel set failed", e);
        }
    }

    /** Answers Botania's {@code mana_discount_armor} capability on Feedback helmets. Called from {@link BotaniaArmorCaps}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(RegisterCapabilitiesEvent event) {
        if (!on())
            return;
        try {
            Class<?> iface = Class.forName("org.violetmoon.botania.api.item.capability.ManaDiscountArmor");
            ItemCapability capability = ItemCapability.create(ResourceLocation.fromNamespaceAndPath("botania", "mana_discount_armor"), (Class) iface, Void.class);
            Object discount = Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface}, (proxy, method, args) -> {
                if (!method.getName().equals("getDiscount"))
                    return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "feedback botania discount";
                        default -> null;
                    };
                Player player = (Player) args[2];
                String set = fullSet(player);
                return set == null ? 0f : DISCOUNT.get(set);
            });
            event.registerItem(capability, (stack, ctx) -> setOf(stack) == null ? null : discount, FModular.HELMET.get());
            Class<?> prof = Class.forName("org.violetmoon.botania.api.item.capability.ManaProficiencyArmor");
            ItemCapability proficiency = ItemCapability.create(ResourceLocation.fromNamespaceAndPath("botania", "mana_proficiency_armor"), (Class) prof, Void.class);
            Object give = Proxy.newProxyInstance(prof.getClassLoader(), new Class<?>[]{prof}, (proxy, method, args) -> {
                if (!method.getName().equals("shouldGiveProficiency"))
                    return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "feedback botania proficiency";
                        default -> null;
                    };
                return "manaweave".equals(fullSet((Player) args[2]));
            });
            event.registerItem(proficiency, (stack, ctx) -> "manaweave".equals(setOf(stack)) ? give : null, FModular.HELMET.get());
        } catch (ReflectiveOperationException | RuntimeException e) {
            Feedback.LOGGER.warn("botania: could not register the mana discount capability for Feedback helmets", e);
        }
    }
}
