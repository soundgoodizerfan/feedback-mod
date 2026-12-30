// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Operation;
import io.github.soundgoodizerfan.feedback.process.RecordGroove;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A record stamper: the metal negative of a music disc, grown on the disc in an Electrolytic Cell
 * ({@code ElectrolyticCellBlockEntity#takeWork}). Seated in the Press as its die it presses that disc's groove into a blank one. What it was
 * grown from and in is its {@link RecordGroove}; its hardness is its metal's ({@code Dies}).
 */
public class RecordStamperItem extends Item {

    /** The form a blank disc is of its material (a material's {@code forms} names the item): the only stock a stamper presses. */
    public static final String BLANK_FORM = "music_disc";

    public RecordStamperItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code stack} is a disc whose groove can be copied: anything a jukebox plays, from any mod. */
    public static boolean isDisc(ItemStack stack) {
        return stack.has(DataComponents.JUKEBOX_PLAYABLE);
    }

    /** A stamper of {@code disc} in {@code metal}; a {@code rough} one (burnt or mixed metal) starts half worn. */
    public static ItemStack of(ItemStack disc, ResourceLocation metal, boolean rough) {
        ItemStack stack = new ItemStack(FItems.RECORD_STAMPER.get());
        stack.set(FDataComponents.RECORD_GROOVE.get(), new RecordGroove(disc, metal));
        if (rough)
            stack.setDamageValue(stack.getMaxDamage() / 2);
        return stack;
    }

    /** Cuts {@code disc} into one blank disc the player carries, if they carry one: how the music of a game just won is had the first time. */
    public static void cut(ServerPlayer player, Item disc) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack blank = inventory.getItem(i);
            if (!blank.is(FItems.BLANK_MUSIC_DISC.get()))
                continue;
            if (!player.getAbilities().instabuild)
                blank.shrink(1);
            ItemStack made = new ItemStack(disc);
            JukeboxPlayable song = made.get(DataComponents.JUKEBOX_PLAYABLE);
            if (song != null)
                song.addToTooltip(TooltipContext.of(player.level()), line ->
                        player.sendSystemMessage(Component.translatable("message.feedback.music_disc.cut", line)), TooltipFlag.NORMAL);
            inventory.placeItemBackInInventory(made);
            return;
        }
    }

    /** What a stamper of each disc in the game makes of a blank, for a recipe browser: the press itself reads the seated stamper. */
    public static List<Deformation> cards(Map<ResourceLocation, Material> materials) {
        Item blank = FItems.BLANK_MUSIC_DISC.get();
        Material stock = Material.find(materials, blank).map(Material.Located::material).orElse(null);
        List<Deformation> out = new ArrayList<>();
        if (stock == null)
            return out;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack disc = new ItemStack(item);
            if (isDisc(disc) && !io.github.soundgoodizerfan.feedback.compat.Interop.hidden(item))
                out.add(new Deformation(Ingredient.of(blank), 1, stock.hardness(), disc, stock.minTemperature(), stock.maxTemperature(),
                        Operation.BLOW, ItemStack.EMPTY, BuiltInRegistries.ITEM.getKey(FItems.RECORD_STAMPER.get()).getPath()));
        }
        return out;
    }

    @Override
    public Component getName(ItemStack stack) {
        RecordGroove groove = stack.get(FDataComponents.RECORD_GROOVE.get());
        return groove == null ? super.getName(stack)
                : Component.translatable("item.feedback.record_stamper.of", Material.name(groove.metal()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        RecordGroove groove = stack.get(FDataComponents.RECORD_GROOVE.get());
        JukeboxPlayable song = groove == null ? null : groove.disc().get(DataComponents.JUKEBOX_PLAYABLE);
        if (song != null)
            song.addToTooltip(context, tooltip::add, flag);
    }
}
