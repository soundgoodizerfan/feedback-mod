// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Tells another mod which player cooked a food through, for its own cooking experience. The station remembers the last player whose hand was on it, and
 * the credit falls at the tick a food passes done, which happens once in a food's life: taking it out and putting it back earns nothing. With no
 * {@link #listener} nothing is stored or compared.
 *
 * <p>shortcut: food a hopper brings to a station still counts for the player who last used it; forget the hand on automated input if that gets farmed.
 *
 * <p>Townstead (GPL-3.0) keeps the same memory on the block entity ({@code PlayerWorkHooks.rememberCookingPlayer}). Rejected: calling it, since it forgets the
 * player after the first piece and our stations finish pieces one by one.
 */
public final class CookCredit {

    @FunctionalInterface
    public interface Listener {
        void cooked(ServerPlayer cook, ItemStack food, int amount, String method);
    }

    /** Filled in by a compat package once at start; null when nobody wants to know. */
    public static volatile @Nullable Listener listener;

    private static final String KEY = "FeedbackCook";

    private CookCredit() {
    }

    /** {@code who}'s hand is on this station; null (a villager's) forgets the player before them. */
    public static void hand(BlockEntity station, @Nullable Player who) {
        if (listener == null || station.getLevel() == null || station.getLevel().isClientSide)
            return;
        CompoundTag data = station.getPersistentData();
        if (who instanceof ServerPlayer && !(who instanceof FakePlayer))
            data.putUUID(KEY, who.getUUID());
        else
            data.remove(KEY);
        station.setChanged();
    }

    /** {@code amount} of {@code food} was just cooked through at this station. */
    public static void done(BlockEntity station, ItemStack food, int amount, String method) {
        Listener to = listener;
        if (to == null || amount <= 0 || !(station.getLevel() instanceof ServerLevel level) || !station.getPersistentData().hasUUID(KEY))
            return;
        if (level.getServer().getPlayerList().getPlayer(station.getPersistentData().getUUID(KEY)) instanceof ServerPlayer cook)
            to.cooked(cook, food, amount, method);
    }

    /** {@link Cooking#tick} at a station, crediting the cook on the tick the food passes from raw to done. */
    public static ItemStack tick(BlockEntity station, ItemStack food, Cooking.Entry entry, Tu temperature, float smoke, String method) {
        boolean raw = listener != null && Cooking.state(food, entry).cook() < 1f;
        ItemStack out = Cooking.tick(food, entry, temperature, smoke, station.getLevel(), method);
        if (raw) {
            FoodState now = out.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.FOOD_STATE.get());
            if (now != null && now.cook() >= 1f)
                done(station, out, out.getCount(), method);
        }
        return out;
    }
}
