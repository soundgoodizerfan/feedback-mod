// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.function.ToIntFunction;

import com.aetherianartificer.townstead.supply.SupplyLines;
import com.aetherianartificer.townstead.supply.TownsteadSupplyLines;

import com.aetherianartificer.townstead.work.station.StationSupplies;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.machine.firebox.FireboxBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlockEntity;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.process.Fuel;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a villager fetches to fire a vessel: two supply lines that rank Feedback's fuels by their flame, and a wrapper around Townstead's furnace
 * fuel line so a furnace-role recipe's fixed fuel input is ranked the same way.
 *
 * <p>The cook wants the coolest fuel that still cooks food and falls back to hotter when that is all there is; the smith wants the hottest.
 * A fuel is a plain one (item tag {@code feedback:village/fuel}) at the flame the material table gives it ({@link Fuel}), never a vanilla burn time.
 *
 * <p>Taken from Townstead: the supply line contract and the id of its furnace fuel line. Rejected: its vanilla burn-time test, kept
 * only as a second way to match so vanilla furnaces still work.
 */
final class VesselFuel {

    static final ResourceLocation COOKING = Feedback.id("cooking_fuel");
    static final ResourceLocation SMELTING = Feedback.id("smelting_fuel");
    private static final TagKey<Item> PLAIN_FUEL = TagKey.create(Registries.ITEM, Feedback.id("village/fuel"));

    /** How often, in ticks, a tender whose fire is out looks through storage for more fuel. */
    static final int LOOK_EVERY = 100;

    private VesselFuel() {
    }

    static void register() {
        SupplyLines.register(new Line(COOKING, false));
        SupplyLines.register(new Line(SMELTING, true));
    }

    /**
     * Wrap Townstead's furnace fuel line (once, after its own setup has run) so Feedback's fuels match it and rank by the cook's preference.
     * shortcut: the cook's ranking also applies to a vanilla furnace's fuel (coolest cooking fuel first), because the engine hands every furnace
     * recipe this one line and cannot tell which block is next; split by station when the engine can.
     */
    static void wrapFurnaceLine() {
        SupplyLines.Line original = SupplyLines.byId(TownsteadSupplyLines.FURNACE_FUEL);
        if (original == null || original instanceof Wrapped)
            return;
        SupplyLines.register(new Wrapped(original));
    }

    /**
     * The heat source under a pan or pot (a vessel or a firebox of Feedback's) is burning, or is fuelled from the village's stock so it will be; false when it is
     * out and cannot be lit. Any other source, and a campfire that is lit, is taken as it stands. Nothing is conjured: the fuel is a piece taken from
     * storage and put in the fuel slot as a hand would.
     */
    static boolean stokeBelow(ServerLevel level, VillagerEntityMCA villager, BlockPos above) {
        return stoke(level, villager, above.below(), false);
    }

    /** {@link #stokeBelow} for the fire at {@code pos} itself, with the hottest fuel there is ({@code hottest}, a smith's) or the coolest that cooks. */
    static boolean stoke(ServerLevel level, VillagerEntityMCA villager, BlockPos pos, boolean hottest) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ThermalVesselBlockEntity v) {
            if (v.lit() || !v.getItem(ThermalVesselBlockEntity.SLOT_FUEL).isEmpty())
                return true;
            ItemStack piece = piece(level, villager, pos, hottest);
            if (piece.isEmpty() ||!v.canPlaceItem(ThermalVesselBlockEntity.SLOT_FUEL, piece)) {
                VillagerHands.give(villager, piece);
                return false;
            }
            v.setItem(ThermalVesselBlockEntity.SLOT_FUEL, piece);
        } else if (be instanceof FireboxBlockEntity box) {
            if (box.isLit() || !box.getFuel().isEmpty())
                return true;
            ItemStack piece = piece(level, villager, pos, hottest);
            if (piece.isEmpty())
                return false;
            boolean took = box.insertFuel(piece);
            VillagerHands.give(villager, piece);
            if (!took)
                return false;
        } else
            return !(be instanceof net.minecraft.world.level.block.entity.CampfireBlockEntity) || net.minecraft.world.level.block.CampfireBlock.isLitCampfire(level.getBlockState(pos));
        TownsteadCompat.applied("villagers fuel the fire under a pan or pot");
        return true;
    }

    private static ItemStack piece(ServerLevel level, VillagerEntityMCA villager, BlockPos near, boolean hottest) {
        ToIntFunction<ItemStack> rank = hottest ? VesselFuel::heatRank : VesselFuel::cookRank;
        ItemStack piece = VillagerHands.takeBest(villager, VesselFuel::burns, rank);
        if (!piece.isEmpty())
            return piece;
        // The storage fetch takes the first match, so look first (taking nothing) for the best rank there is, then fetch only that.
        var bounds = VillagerHands.bounds(level, villager);
        int[] best = { 0 };
        StationSupplies.pullMatching(level, villager, s -> {
            if (burns(s))
                best[0] = Math.max(best[0], rank.applyAsInt(s));
            return false;
        }, 1, near, bounds);
        if (best[0] == 0 || StationSupplies.pullMatching(level, villager, s -> burns(s) && rank.applyAsInt(s) == best[0], 1, near, bounds) <= 0)
            return ItemStack.EMPTY;
        return VillagerHands.takeBest(villager, VesselFuel::burns, rank);
    }

    /** What a villager will put on a fire: the item tag of plain fuels, as far as the material table says they burn. Much else burns (wool, feathers, a cloth hood) and is not theirs to burn. */
    private static boolean burns(ItemStack stack) {
        return stack.is(PLAIN_FUEL) && Fuel.findInAir(stack).isPresent();
    }

    private static int cookRank(ItemStack stack) {
        float tu = Fuel.findInAir(stack).map(f -> f.temperature().value()).orElse(0f);
        // Positive, so the engine reads it as a preference: fuels that cook rank by how cool they are, those too cool to cook last.
        return tu >= FTuning.FOOD_COOK_TU.value() ? 1_000_000 - Math.min(900_000, Math.round(tu)) : 1;
    }

    private static int heatRank(ItemStack stack) {
        return Math.max(1, Math.round(Fuel.findInAir(stack).map(f -> f.temperature().value()).orElse(0f)));
    }

    private record Line(ResourceLocation id, boolean hottest) implements SupplyLines.Line {
        @Override
        public boolean active() {
            return true;
        }

        @Override
        public boolean matches(ItemStack stack, ServerLevel level) {
            return burns(stack);
        }

        @Override
        public int preference(ItemStack stack, ServerLevel level) {
            return hottest ? heatRank(stack) : cookRank(stack);
        }
    }

    private record Wrapped(SupplyLines.Line inner) implements SupplyLines.Line {
        @Override
        public ResourceLocation id() {
            return inner.id();
        }

        @Override
        public boolean active() {
            return inner.active();
        }

        @Override
        public boolean matches(ItemStack stack, ServerLevel level) {
            return inner.matches(stack, level) || burns(stack);
        }

        @Override
        public int preference(ItemStack stack, ServerLevel level) {
            return burns(stack) ? cookRank(stack) : inner.preference(stack, level);
        }
    }
}
