// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import com.aetherianartificer.townstead.work.site.ProfessionWorksites;
import com.aetherianartificer.townstead.work.site.Worksites;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.StationSupplies;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.level.block.entity.BlockEntity;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.CookCredit;
import org.jetbrains.annotations.Nullable;

/**
 * A villager's pair of hands at a Feedback station: take a matching stack from their inventory, give back, fetch a tool by tag from village
 * storage and wear it, and remember who is tending a station so the adapter can flip, stir or pump while it waits.
 *
 * <p>Taken from Townstead: the station supply seam ({@code StationSupplies}) and the inventory give-back of {@code StationProtocols}.
 * Rejected: a hand-written tool fetch; the engine's own fetch reads the village's storage and its bounds already.
 */
final class VillagerHands {

    /** How often a tender acts, in ticks; a pan is turned about as fast as a person would. */
    private static final long TEND_EVERY = 10L;

    /** Who last loaded a station, by block position. shortcut: keyed by position alone, so two dimensions' stations at one x/y/z share a slot; key by dimension too if that ever bites. */
    private static final Map<Long, Tender> TENDERS = new ConcurrentHashMap<>();

    private static final class Tender {
        final WeakReference<VillagerEntityMCA> who;
        long last;
        long beat;

        Tender(VillagerEntityMCA who) {
            this.who = new WeakReference<>(who);
            this.beat = who.level().getGameTime();
        }
    }

    private VillagerHands() {
    }

    /** The extent of the villager's worksite, as the engine's own fetches read it. */
    static Set<Long> bounds(ServerLevel level, VillagerEntityMCA villager) {
        ProfessionWorksites.Assignment assignment = ProfessionWorksites.resolveForWork(level, villager);
        return assignment == null ? Set.of() : Worksites.extentOf(level, assignment.site());
    }

    /** One piece the villager carries that {@code wanted} accepts, taken out of their inventory; empty when there is none. */
    static ItemStack takeOne(VillagerEntityMCA villager, Predicate<ItemStack> wanted) {
        var inv = villager.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && wanted.test(stack))
                return stack.split(1);
        }
        return ItemStack.EMPTY;
    }

    /** The best piece by {@code preference} (highest first) among those {@code wanted} accepts, taken out of the inventory. */
    static ItemStack takeBest(VillagerEntityMCA villager, Predicate<ItemStack> wanted, java.util.function.ToIntFunction<ItemStack> preference) {
        var inv = villager.getInventory();
        int best = -1;
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !wanted.test(stack))
                continue;
            int score = preference.applyAsInt(stack);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best < 0 ? ItemStack.EMPTY : inv.getItem(best).split(1);
    }

    /** Give a stack back to the villager (a refused piece, a product); what does not fit is dropped at their feet, as the engine does. */
    static void give(VillagerEntityMCA villager, ItemStack stack) {
        if (!stack.isEmpty())
            StationProtocols.giveBack(villager, stack);
    }

    /** The tool of {@code tag} in the villager's inventory, or empty. */
    static ItemStack tool(VillagerEntityMCA villager, TagKey<Item> tag) {
        var inv = villager.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.is(tag) && !ModularStacks.broken(stack))
                return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Bring a tool of {@code tag} from village storage into the inventory if it is not already there; whether the villager now holds one. */
    static boolean fetchTool(ServerLevel level, VillagerEntityMCA villager, TagKey<Item> tag, BlockPos center) {
        if (!tool(villager, tag).isEmpty())
            return true;
        return StationSupplies.pullTool(level, villager, s -> s.is(tag) && !ModularStacks.broken(s), center, bounds(level, villager));
    }

    /** Put the tool of {@code tag} back in village storage (what does not fit stays with the villager). */
    static void returnTool(ServerLevel level, VillagerEntityMCA villager, TagKey<Item> tag, BlockPos center) {
        ItemStack held = tool(villager, tag);
        if (held.isEmpty())
            return;
        ItemStack out = held.copy();
        held.setCount(0);
        store(level, villager, out, center);
    }

    /** Put every borrowed stack {@code borrowed} accepts back in village storage: the engine returns tools only for its own kind of station. */
    static void returnAll(ServerLevel level, VillagerEntityMCA villager, Predicate<ItemStack> borrowed, BlockPos center) {
        var inv = villager.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (!inv.getItem(i).isEmpty() && borrowed.test(inv.getItem(i)))
                store(level, villager, inv.removeItemNoUpdate(i), center);
    }

    /** Put a stack into village storage near {@code center}; what does not fit goes back to the villager. */
    static void store(ServerLevel level, VillagerEntityMCA villager, ItemStack stack, BlockPos center) {
        if (stack.isEmpty())
            return;
        int stored = StationSupplies.storeOutput(level, villager, stack, center, bounds(level, villager));
        if (stored < stack.getCount())
            give(villager, stack.copyWithCount(stack.getCount() - stored));
    }

    /** One use of a tool, as a player's use wears it. */
    static void wear(VillagerEntityMCA villager, ItemStack tool) {
        tool.hurtAndBreak(1, villager, EquipmentSlot.MAINHAND);
    }

    // --- tending ---

    static void tender(BlockPos pos, VillagerEntityMCA who) {
        TENDERS.put(pos.asLong(), new Tender(who));
        // The villager's food is not the last player's cooking.
        if (who.level().getBlockEntity(pos) instanceof BlockEntity station)
            CookCredit.hand(station, null);
    }

    static void release(BlockPos pos) {
        TENDERS.remove(pos.asLong());
    }

    /** True once per {@code ticks} of tending this station: for what a tender does slowly (wear a stirring spoon, look for more fuel). */
    static boolean beat(ServerLevel level, BlockPos pos, int ticks) {
        Tender t = TENDERS.get(pos.asLong());
        if (t == null || level.getGameTime() - t.beat < ticks)
            return false;
        t.beat = level.getGameTime();
        return true;
    }

    /** The villager tending this station if one is, alive and close, and it has been long enough since they last acted; else null. */
    static @Nullable VillagerEntityMCA due(ServerLevel level, BlockPos pos) {
        Tender t = TENDERS.get(pos.asLong());
        if (t == null)
            return null;
        VillagerEntityMCA who = t.who.get();
        if (who == null || !who.isAlive() || who.level() != level || who.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0) {
            TENDERS.remove(pos.asLong());
            return null;
        }
        long now = level.getGameTime();
        if (now - t.last < TEND_EVERY)
            return null;
        t.last = now;
        return who;
    }
}
