// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.client.combat.ChargeClient;

import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Tints each layer of a modular item by the material of the part it draws (layer n is the type's nth role), and a shaped part by its own. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModularClient {

    private ModularClient() {
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(ModularClient::tint, FModular.items().toArray(net.minecraft.world.item.Item[]::new));
        event.register((stack, layer) -> {
            io.github.soundgoodizerfan.feedback.process.MadeOf made =
                    stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.MADE_OF.get());
            return made == null || layer != 0 ? 0xFFFFFFFF : 0xFF000000 | MaterialColors.of(made);
        }, FModular.PARTS.stream().map(p -> (net.minecraft.world.item.Item) p.get()).toArray(net.minecraft.world.item.Item[]::new));
    }

    /** A dud draught is tinted by the class it leans toward; a real potion keeps its look. */
    @SubscribeEvent
    public static void registerPotionColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            var state = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.POTION_STATE.get());
            return state != null && state.dud() && state.tint() >= 0 && layer == 0 ? 0xFF000000 | state.tint() : 0xFFFFFFFF;
        }, io.github.soundgoodizerfan.feedback.registry.FItems.POTION.get());
    }

    @SubscribeEvent
    public static void registerExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(new ChargeClient.Extension(), FModular.HAFTED_TOOL.get());
        event.registerItem(new ShieldRenderer.Extension(), FModular.SHIELD.get());
        // The staff and its loose parts are drawn in boxes, in each piece's own material.
        event.registerItem(new StaffRenderer.Extension(), java.util.stream.Stream.concat(java.util.stream.Stream.of(FModular.STAFF.get()),
                FModular.PARTS.stream().filter(p -> p.getId().getPath().startsWith("staff_")).map(p -> (net.minecraft.world.item.Item) p.get()))
                .toArray(net.minecraft.world.item.Item[]::new));
        event.registerItem(new MoteRenderer.Extension(),io.github.soundgoodizerfan.feedback.registry.FItems.MOTE.get());
        event.registerItem(new GearModels.Extension(), FModular.HELMET.get(), FModular.CHESTPLATE.get(), FModular.LEGGINGS.get(), FModular.BOOTS.get(),
                FModular.EXO_HELM.get(), FModular.EXO_CHEST.get(), FModular.EXO_LEGS.get(), FModular.EXO_BOOTS.get());
        event.registerItem(new io.github.soundgoodizerfan.feedback.client.robot.RobotItemRenderer.Extension(), FModular.ROBOT.get());
        event.registerItem(new io.github.soundgoodizerfan.feedback.client.gun.GunRenderer.Extension(),
                io.github.soundgoodizerfan.feedback.registry.FWeapons.GUN.get(), io.github.soundgoodizerfan.feedback.registry.FWeapons.FLINTLOCK.get(),
                io.github.soundgoodizerfan.feedback.registry.FModular.ELECTRIC_GUN.get(), io.github.soundgoodizerfan.feedback.registry.FModular.LAUNCHER.get(), io.github.soundgoodizerfan.feedback.registry.FModular.CASTER.get());
    }

    /**
     * {@code feedback:variant}: 1 + the index of the first layer's part shape among its role's variants, 0 for the
     * standard shape. Models read it as a threshold, so the highest listed override at or under it wins.
     */
    @SubscribeEvent
    public static void registerProperties(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("variant"), (stack, level, entity, seed) -> variant(stack)));
            // The same for the second layer's part (a spellbook's pages).
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("second_variant"), (stack, level, entity, seed) -> variant(stack, 1)));
            // 1 once the type's second role is fitted (the antenna's loading coil), so a model can draw that layer only then.
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("fitted"), (stack, level, entity, seed) -> {
                        ModularDesign d = ModularStacks.design(stack);
                        ModularType t = d == null ? null : ModularTypes.known(d.type());
                        return t != null && t.order().size() > 1 && d.part(t.order().get(1)) != null ? 1f : 0f;
                    }));
            // A shaped part's icon follows its variant too (the bedroll and the flat mattress, the bedstead and the cot).
            FModular.PARTS.forEach(part -> net.minecraft.client.renderer.item.ItemProperties.register(
                    part.get(), Feedback.id("variant"), (stack, level, entity, seed) -> partVariant(stack)));
            // The hafted tool is drawn as its front face's tool: 1 plus the place of the face's head kind in ModularFaces.KINDS.
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.HAFTED_TOOL.get(), Feedback.id("face"),
                    (stack, level, entity, seed) -> face(stack));
            // The XP vial shows liquid in its glass once it holds any (1), an empty glass otherwise (0).
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.XP_CONTAINER.get(), Feedback.id("xp_filled"),
                    (stack, level, entity, seed) -> {
                        var store = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.XP_STORE.get());
                        return store != null && store.points() > 0 ? 1f : 0f;
                    });
            registerDraw();
        });
    }

    /** The vanilla bow and crossbow model predicates, read off the modular bow's and crossbow's own draw time. */
    private static void registerDraw() {
        var bow = FModular.BOW.get();
        net.minecraft.client.renderer.item.ItemProperties.register(bow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack ? 0f
                        : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks())
                                / (ModularStacks.drawTicks(stack) * io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch.drawScale(stack)));
        net.minecraft.client.renderer.item.ItemProperties.register(bow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f);
        var crossbow = FModular.CROSSBOW.get();
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack || net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 0f
                        : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks())
                                / io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow.loadTicks(stack));
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1f : 0f);
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged"), (stack, level, entity, seed) ->
                net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1f : 0f);
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("firework"), (stack, level, entity, seed) ->
                stack.getOrDefault(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES, net.minecraft.world.item.component.ChargedProjectiles.EMPTY)
                        .contains(net.minecraft.world.item.Items.FIREWORK_ROCKET) ? 1f : 0f);
    }

    private static float face(ItemStack stack) {
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null || type.family() != ModularType.Family.HAFTED)
            return 0;
        for (ModularDesign.Part part : io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.faces(design))
            if (!io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.spent(part))
                return 1 + io.github.soundgoodizerfan.feedback.modular.type.ModularFaces.KINDS.indexOf(
                        io.github.soundgoodizerfan.feedback.modular.type.ModularHeads.kindOf(part, type.roles().get(part.role())));
        return 0;
    }

    /** One plus the place of a part stack's variant among the variants of the role whose part item it is; 0 for the base or none. */
    private static float partVariant(ItemStack stack) {
        var made = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.MADE_OF.get());
        if (made == null || made.variant().isEmpty())
            return 0;
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (ModularType type : ModularTypes.known().values())
            for (ModularType.Role role : type.roles().values()) {
                var shaping = role.part().orElse(null);
                if (shaping == null || !shaping.item().equals(id))
                    continue;
                for (int i = 0; i < shaping.variants().size(); i++)
                    if (shaping.variants().get(i).name().equals(made.variant()))
                        return i + 1;
            }
        return 0;
    }

    private static float variant(ItemStack stack) {
        return variant(stack, 0);
    }

    private static float variant(ItemStack stack, int layer) {
        ModularDesign design = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.type.Modular
                ? ModularStacks.design(stack) : null;
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null || layer >= type.order().size())
            return 0;
        String role = type.order().get(layer);
        ModularDesign.Part part = design.part(role);
        if (part == null || part.variant().isEmpty())
            return 0;
        List<ModularType.Variant> variants = type.family() == ModularType.Family.HAFTED
                ? io.github.soundgoodizerfan.feedback.modular.type.ModularHeads.of(io.github.soundgoodizerfan.feedback.modular.type.ModularHeads.kindOf(part, type.roles().get(role)))
                        .map(h -> h.shaping().variants()).orElse(List.of())
                : type.roles().get(role).part().map(ModularType.Shaping::variants).orElse(List.of());
        for (int i = 0; i < variants.size(); i++)
            if (variants.get(i).name().equals(part.variant()))
                return i + 1;
        return 0;
    }

    private static int tint(ItemStack stack, int layer) {
        ModularDesign design = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.type.Modular
                ? ModularStacks.design(stack) : null; // a blueprint carries a design and is paper, not parts
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null)
            return 0xFFFFFFFF;
        List<String> order = type.order();
        // An optional layer of a type that hides absent parts (a book with no clasp) is not seen at all.
        if (type.hideAbsent() && layer < order.size() && design.part(order.get(layer)) == null)
            return 0x00FFFFFF;
        // A role with no sprite layer (layer 9) is not drawn, so a layer past the drawn roles (a nocked arrow) stays untinted.
        // A hafted tool's model (HaftedModel) tints by the role's place in the order, and its binding, tip, edge guard and spring have no layer number, so they are tinted all the same.
        boolean drawn = type.family() == ModularType.Family.HAFTED || (layer < order.size() && type.roles().get(order.get(layer)).layer() < 9);
        ModularDesign.Part part = layer < order.size() && drawn ? design.part(order.get(layer)) : null;
        return part == null ? 0xFFFFFFFF : 0xFF000000 | MaterialColors.of(part);
    }
}
