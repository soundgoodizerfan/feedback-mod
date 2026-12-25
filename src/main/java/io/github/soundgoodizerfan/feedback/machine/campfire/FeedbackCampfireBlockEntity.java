// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.campfire;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.FireSpan;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlock;
import io.github.soundgoodizerfan.feedback.process.CookCredit;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;

import java.util.List;

import net.minecraft.core.Direction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The food on a campfire. Extends vanilla's block entity so its four slots, saving, syncing,
 * renderer and drop-on-break all stay; none of vanilla's timed cooking is used. Each slot holds the
 * heat of its own piece, which closes on the flame's (or on ambient when the fire is out) the way
 * food in a pan does, and {@link Cooking#tick} cooks, dries and chars it from that heat.
 * Also the {@link HeatSource} for whatever sits on the fire.
 */
public class FeedbackCampfireBlockEntity extends CampfireBlockEntity implements HeatSource, io.github.soundgoodizerfan.feedback.process.CookingHolder {

    @Override
    public java.util.List<net.minecraft.world.item.ItemStack> cookingPieces() {
        return getItems();
    }

    private final float[] tu = new float[4];
    /** Progress of each slot's airless thermal process (TPu), as a vessel keeps it. */
    private final float[] tpu = new float[4];
    /** No air block touches the fire (buried): it runs airless rows, and smoulders cooler. */
    private boolean buried;

    public FeedbackCampfireBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntityType<?> getType() {
        return io.github.soundgoodizerfan.feedback.registry.FBlockEntities.CAMPFIRE.get();
    }

    private boolean lit() {
        return CampfireBlock.isLitCampfire(getBlockState());
    }

    @Override
    public Tu getFireTu() {
        if (!lit())
            return AmbientTable.at(level, worldPosition);
        // A foreign campfire taken over by tag is a blue flame.
        Tu flame = getBlockState().getBlock() instanceof FeedbackCampfireBlock b ? b.flame() : VesselTuning.FIRE_TU_SOUL_CAMPFIRE;
        return buried && flame.value() > VesselTuning.FIRE_TU_BURIED_CAMPFIRE.value() ? VesselTuning.FIRE_TU_BURIED_CAMPFIRE : flame;
    }

    @Override
    public FireSpan catchUp(long gap) {
        return lit() ? new FireSpan(gap, getFireTu().value()) : FireSpan.NONE;
    }

    public boolean buried() {
        return buried;
    }

    /** Every face neighbour is solid on the face towards the fire, so no air touches it. */
    private boolean scanBuried() {
        for (Direction d : Direction.values())
            if (!level.getBlockState(worldPosition.relative(d)).isFaceSturdy(level, worldPosition.relative(d), d.getOpposite()))
                return false;
        return true;
    }

    /** Does {@code stack} feed an airless row of its own (logs to charcoal)? */
    static boolean airlessInput(ItemStack stack) {
        return ThermalProcessTable.get().find(List.of(stack), true).filter(ThermalProcess::airless).isPresent();
    }

    public boolean hasFood() {
        return getItems().stream().anyMatch(s -> !s.isEmpty());
    }

    /** Put one of {@code held} on the first free slot, at the heat it already has. */
    boolean put(Player player, ItemStack held) {
        return put((net.minecraft.world.entity.LivingEntity) player, held);
    }

    /** As {@link #put(Player, ItemStack)} for any hand (a villager's); the piece placed is {@code held} itself, so pass a one-piece stack. */
    public boolean put(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity who, ItemStack held) {
        for (int i = 0; i < getItems().size(); i++) {
            if (!getItems().get(i).isEmpty())
                continue;
            tu[i] = ItemHeat.get(held, level).value();
            tpu[i] = 0f;
            ItemHeat.enter(held, level);
            placeFood(who, held, 0);
            CookCredit.hand(this, who instanceof Player player ? player : null);
            // a villager's piece is the only kind a village cook takes off again
            if (who != null && !(who instanceof Player))
                io.github.soundgoodizerfan.feedback.process.VillagerLoad.mark(this, i);
            else
                io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, i);
            return true;
        }
        return false;
    }

    /** Hand over the most recently placed piece, carrying its heat. */
    void take(Player player) {
        ItemStack stack = take(-1);
        if (!stack.isEmpty())
            net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    /** Take the piece in {@code slot}, or the most recently placed one for -1, carrying its heat; empty when there is none. */
    public ItemStack take(int slot) {
        for (int i = slot >= 0 ? slot : getItems().size() - 1; i >= 0 && i < getItems().size(); i = slot >= 0 ? getItems().size() : i - 1) {
            ItemStack stack = getItems().get(i);
            if (stack.isEmpty())
                continue;
            ItemHeat.set(stack, new Tu(tu[i]), level);
            tpu[i] = 0f;
            getItems().set(i, ItemStack.EMPTY);
            io.github.soundgoodizerfan.feedback.process.VillagerLoad.clear(this, i);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            setChanged();
            return stack;
        }
        return ItemStack.EMPTY;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeedbackCampfireBlockEntity fire) {
        if (level.getGameTime() % 20 == 0)
            fire.buried = fire.scanBuried();
        float target = fire.getFireTu().value();
        boolean changed = false;
        for (int i = 0; i < fire.getItems().size(); i++) {
            ItemStack in = fire.getItems().get(i);
            if (in.isEmpty())
                continue;
            fire.tu[i] = SkilletBlock.warm(fire.tu[i], target, Cooking.findCookable(level, in).map(e -> e.food().mass()).orElse(1f));
            if (fire.buried && fire.advanceAirless(i, in)) {
                changed = true;
                continue;
            }
            var entry = Cooking.findCookable(level, in);
            if (entry.isEmpty())
                continue;
            ItemStack out = CookCredit.tick(fire, in, entry.get(), new Tu(fire.tu[i]), 0f, "roasted");
            if (out != in) {
                fire.getItems().set(i, out);
                changed = true;
            }
        }
        if (changed) {
            level.sendBlockUpdated(pos, state, state, 3);
            fire.setChanged();
        }
    }

    /** A vessel's advance for one piece, sealed from air; true if the slot changed (finished or spoiled). */
    private boolean advanceAirless(int i, ItemStack in) {
        var found = ThermalProcessTable.get().find(List.of(in), true).filter(ThermalProcess::airless);
        if (found.isEmpty())
            return false;
        ThermalProcess process = found.get();
        Tu now = new Tu(tu[i]);
        if (process.spoilsAt(now)) {
            getItems().set(i, io.github.soundgoodizerfan.feedback.process.Failure.ruined(process, in));
            tpu[i] = 0f;
            return true;
        }
        float suit = process.suitability(now);
        if (suit <= 0f) {
            tpu[i] = Math.max(0f, tpu[i] - FTuning.TPU_DECAY_PER_TICK);
            return false;
        }
        tpu[i] += suit;
        if (tpu[i] < process.requiredTpu())
            return false;
        getItems().set(i, process.result().copy());
        tpu[i] = 0f;
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        int[] bits = new int[tu.length];
        for (int i = 0; i < bits.length; i++)
            bits[i] = Float.floatToIntBits(tu[i]);
        tag.putIntArray("Tus", bits);
        int[] progress = new int[tpu.length];
        for (int i = 0; i < progress.length; i++)
            progress[i] = Float.floatToIntBits(tpu[i]);
        tag.putIntArray("Tpus", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] bits = tag.getIntArray("Tus");
        for (int i = 0; i < tu.length && i < bits.length; i++)
            tu[i] = Float.intBitsToFloat(bits[i]);
        int[] progress = tag.getIntArray("Tpus");
        for (int i = 0; i < tpu.length && i < progress.length; i++)
            tpu[i] = Float.intBitsToFloat(progress[i]);
    }
}
