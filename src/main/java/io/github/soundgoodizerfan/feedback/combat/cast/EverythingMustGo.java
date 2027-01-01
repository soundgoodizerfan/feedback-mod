// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHafted;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.modular.trait.Throw;
import io.github.soundgoodizerfan.feedback.potion.PotionItem;
import io.github.soundgoodizerfan.feedback.weapon.ModularCharge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything Must Go: one of each different thing on the belt and in the bandolier that can be thrown, in a row where you look, each by its own
 * item's throw. Pearls stay.
 */
final class EverythingMustGo {

    /** Where a thing is to be thrown from, and what it was: a hotbar slot, or a slot of the worn pack's contents. */
    private record Shot(boolean pack, int slot, ItemStack what) {
    }

    private EverythingMustGo() {
    }

    static boolean act(ServerPlayer p) {
        List<Shot> shots = new ArrayList<>();
        for (int i = 0; i < 9; i++)
            add(shots, false, i, p.getInventory().getItem(i));
        ItemStack bag = ModularBackpack.wornStack(p);
        if (!bag.isEmpty()) {
            List<ItemStack> in = contents(bag);
            int[] extra = ModularBackpack.extraRow(bag);
            int kind = ModularBackpack.STORE_ROLES.indexOf(ModularBackpack.BANDOLIER) + 1;
            // the store row is the last of the pack's rows
            int first = Math.min(3, Math.round(figure(bag)) / 9) * 9;
            for (int i = 0; i < extra.length; i++)
                if (extra[i] == kind && first + i < in.size())
                    add(shots, true, first + i, in.get(first + i));
        }
        if (shots.isEmpty())
            return Casts.refuse(p, "nothing_to_throw");
        for (int i = 0; i < shots.size(); i++) {
            Shot s = shots.get(i);
            Casts.later(p, i * FightTuning.THROW_EVERY, () -> send(p, s));
        }
        Feedback.LOGGER.info("[everything_must_go] {} throws {} things", p.getScoreboardName(), shots.size());
        return true;
    }

    private static float figure(ItemStack bag) {
        var f = ModularStacks.figures(bag);
        return f == null ? 0f : f.get(Fig.SLOTS);
    }

    private static List<ItemStack> contents(ItemStack bag) {
        return new ArrayList<>(bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
    }

    private static void add(List<Shot> shots, boolean pack, int slot, ItemStack stack) {
        if (shots.size() < FightTuning.THROWS_MOST && throwable(stack) && shots.stream().noneMatch(s -> ItemStack.isSameItemSameComponents(s.what(), stack)))
            shots.add(new Shot(pack, slot, stack.copy()));
    }

    /** What an item's own use throws, and a dagger: a pearl is not one of them, and an arrow throws nothing by itself. */
    private static boolean throwable(ItemStack stack) {
        var item = stack.getItem();
        if (stack.isEmpty())
            return false;
        if (item instanceof PotionItem || item instanceof ModularCharge)
            return true;
        if (item instanceof ProjectileItem)
            return !(item instanceof net.minecraft.world.item.ArrowItem || item instanceof net.minecraft.world.item.FireworkRocketItem
                    || item instanceof net.minecraft.world.item.FireChargeItem || item instanceof net.minecraft.world.item.TridentItem);
        return dagger(stack);
    }

    /** A blade made to be thrown, or a light one with a point. */
    private static boolean dagger(ItemStack stack) {
        if (!ModularHafted.canThrow(stack))
            return false;
        if (ModularTraits.find(stack, Throw.class).isPresent())
            return true;
        var f = ModularStacks.figures(stack);
        return f != null && f.get(StrikeStyle.key("thrust")) > 0f && f.get(Fig.MASS) <= FightTuning.DAGGER_MU;
    }

    /** Throws {@code s} if it is still where it was, by putting it in the selected slot for the one call its own throw takes. */
    private static void send(ServerPlayer p, Shot s) {
        var inv = p.getInventory();
        ItemStack bag = s.pack() ? ModularBackpack.wornStack(p) : ItemStack.EMPTY;
        List<ItemStack> in = s.pack() ? contents(bag) : List.of();
        ItemStack now = !s.pack() ? inv.getItem(s.slot()) : s.slot() < in.size() ? in.get(s.slot()).copy() : ItemStack.EMPTY;
        if (p.isSpectator() || !ItemStack.isSameItemSameComponents(now, s.what()))
            return;
        int selected = inv.selected;
        ItemStack borrowed = ItemStack.EMPTY;
        if (s.pack()) {
            borrowed = inv.getItem(selected);
            inv.setItem(selected, now);
        } else
            inv.selected = s.slot();
        int hand = inv.selected;
        boolean sneaking = p.isShiftKeyDown();
        try {
            if (dagger(now) && !(now.getItem() instanceof ProjectileItem))
                dart(p, now);
            else {
                // a potion in a bottle is thrown sneaking, and drunk otherwise
                p.setShiftKeyDown(now.getItem() instanceof PotionItem);
                p.gameMode.useItem(p, p.serverLevel(), now, InteractionHand.MAIN_HAND);
                p.stopUsingItem();
            }
        } finally {
            p.setShiftKeyDown(sneaking);
            if (s.pack()) {
                in.set(s.slot(), inv.getItem(hand));
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(in));
                inv.setItem(selected, borrowed);
            }
            inv.selected = selected;
            p.connection.send(new ClientboundSetCarriedItemPacket(selected));
        }
    }

    private static void dart(ServerPlayer p, ItemStack blade) {
        var thrown = ModularTraits.find(blade, Throw.class);
        ModularTrait.Params params = thrown.isPresent() ? thrown.get().params() : new ModularTrait.Params(java.util.Map.of("tumble", 0f));
        Throwing.release(blade, p.serverLevel(), p, 100, params, 1);
    }
}
