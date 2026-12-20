// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.basin;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.process.Casting;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.MoltenVessel;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A casting basin: a crucible tapped over it runs into it, and the melt sets where it lands.
 *
 * <h2>Two ways to hold a pour</h2>
 * With molds set, the melt fills them top to bottom -- the first to its capacity, then the next --
 * and each is an ordinary filled {@link MoldItem}, cooling by its own {@link ItemHeat}. With none,
 * the basin is an open pool that takes one block's worth ({@link MachineTuning#BASIN_POOL_MB}) and cools
 * as a single heap.
 *
 * <h2>Nothing is delivered</h2>
 * The basin never hands anything on. A set pour waits in the basin until somebody knocks it out
 * (sneak, empty-handed), which takes only what has gone solid; a mold can equally be lifted out
 * and used by hand. Leaving a pour in is not neutral: the basin keeps pouring on top of whatever
 * has room, and does not know whether the last one is done.
 *
 * <p>shortcut: a mold takes the temperature of the pour as a mix by volume, with no latent heat of
 * its own, and the pool cools by a fixed share of the gap per tick; give the pool a
 * {@code ThermalBody} mass when a heap's size should matter.
 */
public class CastingBasinBlockEntity extends BaseContainerBlockEntity implements io.github.soundgoodizerfan.feedback.process.MeltReceiver, io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody {

    public static final int SLOTS = 4;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final FluidTank pool = new FluidTank(MachineTuning.BASIN_POOL_MB);
    private float poolTu = ThermalTuning.AMBIENT_TU.value();
    /** Changed since the last block update; at most one is sent every {@link #SYNC_TICKS}. */
    private boolean dirty;
    private static final int SYNC_TICKS = 5;

    /** Pool amount and temperature, synced to an open menu. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> pool.getFluidAmount();
                case 1 -> Math.round(poolTu);
                default -> net.minecraft.core.registries.BuiltInRegistries.FLUID.getId(pool.getFluid().getFluid());
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public CastingBasinBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CASTING_BASIN.get(), pos, state);
    }

    // --- the tick ---------------------------------------------------------------------------

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Tu getTemperature() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Tu(poolTu);
    }

    @Override
    public void setTemperature(io.github.soundgoodizerfan.feedback.core.unit.Tu tu) {
        poolTu = tu.value();
    }

    /** What the pool weighs thermally: its metal's density and specific heat times how much there is. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.ThermalMass getThermalMass() {
        return io.github.soundgoodizerfan.feedback.core.thermal.Contents.mass(pool.getFluid());
    }

    /** An open pool sheds a fixed share of its heat a tick, whatever its size: its leak is its mass times that share. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Conductance getLeak() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Conductance(Math.max(1f, getThermalMass().workPerTu()) * MachineTuning.BASIN_COOL_PER_TICK);
    }

    private final io.github.soundgoodizerfan.feedback.core.thermal.Catchup offline = new io.github.soundgoodizerfan.feedback.core.thermal.Catchup();

    public void tickServer() {
        if (level != null)
            io.github.soundgoodizerfan.feedback.core.thermal.Catchup.resume(offline, this, level, worldPosition);
        if (level == null)
            return;
        if (!pool.isEmpty()) {
            var room = AmbientTable.at(level, worldPosition);
            io.github.soundgoodizerfan.feedback.core.thermal.Heat.tick(this, room, room, false);
            super.setChanged(); // saved, not sent: the client cools the pool itself (tickClient)
        }
        if (level.getBlockEntity(worldPosition.above()) instanceof MoltenVessel source)
            pourFrom(source);
        // A pool of molten metal glows as hot metal does; one that has set, or none, is dark.
        io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.apply(level, worldPosition,
                pool.isEmpty() ? 0 : io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.light(poolTu));
        if (dirty && level.getGameTime() % SYNC_TICKS == 0L) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Client only: the pool cools by the same law the server runs, from the last temperature it was sent, so a cooling pour costs
     * no packets. Count on the client, send only on change.
     * Molds need nothing here: their {@link ItemHeat} stamp is already closed-form.
     */
    public void tickClient() {
        if (level != null && !pool.isEmpty()) {
            var room = AmbientTable.at(level, worldPosition);
            io.github.soundgoodizerfan.feedback.core.thermal.Heat.tick(this, room, room, false);
        }
    }

    /** Whatever changed what the basin holds is sent at the next {@link #SYNC_TICKS} boundary, not every tick of a pour. */
    @Override
    public void setChanged() {
        super.setChanged();
        dirty = true;
    }

    /** The pool and the molds as the renderer needs them; {@link #poolTu} is read live through {@link #getTemperature}. */
    public FluidStack pool() {
        return pool.getFluid();
    }

    private void pourFrom(MoltenVessel source) {
        FluidTank tank = source.getTank();
        FluidStack offered = tank.drain(MachineTuning.BASIN_POUR_MB_PER_TICK, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty())
            return;
        int took = hasMolds() ? fillMolds(offered, source.getTemperature()) : fillPool(offered, source.getTemperature());
        if (took <= 0)
            return;
        FluidStack drawn = tank.drain(took, IFluidHandler.FluidAction.EXECUTE);
        source.onDrained(drawn);
        setChanged();
    }

    /** Pours a held melt (a copper bucket) in as a vessel above would; returns the mB taken. */
    @Override
    public int pourIn(FluidStack offered, Tu pourTu) {
        int took = hasMolds() ? fillMolds(offered, pourTu) : fillPool(offered, pourTu);
        if (took > 0)
            setChanged();
        return took;
    }

    private boolean hasMolds() {
        for (ItemStack stack : items)
            if (stack.getItem() instanceof MoldItem)
                return true;
        return false;
    }

    /** Fills the first mold, top to bottom, that is empty or part-full of the same melt. A metal mold the melt melts is lost with the pour. */
    private int fillMolds(FluidStack offered, Tu pourTu) {
        for (int i = 0; i < items.size(); i++) {
            ItemStack mold = items.get(i);
            if (!(mold.getItem() instanceof MoldItem))
                continue;
            MoldItem.Fill fill = MoldItem.fill(mold, offered, pourTu, level);
            if (fill.added() <= 0)
                continue;
            if (fill.fused()) {
                items.set(i, ItemStack.EMPTY);
                level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.8f);
            }
            return fill.added();
        }
        return 0;
    }

    private int fillPool(FluidStack offered, Tu pourTu) {
        int before = pool.getFluidAmount();
        int added = pool.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        if (added > 0)
            poolTu = (poolTu * before + pourTu.value() * added) / (before + added);
        return added;
    }

    // --- knocking out and quenching ---------------------------------------------------------

    /** Hands the player whatever has gone solid. Returns how many things came out. */
    public int knockOut(Player player) {
        int out = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack mold = items.get(i);
            if (!(mold.getItem() instanceof MoldItem) || !MoldItem.isSet(mold, level))
                continue;
            give(player, MoldItem.turnOut(mold));
            if (mold.isEmpty())
                items.set(i, ItemStack.EMPTY);
            out++;
        }
        if (!hasMolds() && pool.getFluidAmount() >= MachineTuning.BASIN_POOL_MB) {
            var melt = CastingTable.get().melt(pool.getFluid());
            if (melt.isPresent() && poolTu <= melt.get().freezing().value()) {
                ItemStack block = blockOf(melt.get());
                if (!block.isEmpty()) {
                    give(player, block);
                    pool.setFluid(FluidStack.EMPTY);
                    out++;
                }
            }
        }
        if (out > 0)
            setChanged();
        return out;
    }

    /** The block form of a melt's metal; nine of its ingot where it has none. */
    private static ItemStack blockOf(CastingTable.Melt melt) {
        var items = melt.material().items(melt.id());
        if (items.get("block") != null)
            return new ItemStack(items.get("block"));
        return items.get("ingot") == null ? ItemStack.EMPTY : new ItemStack(items.get("ingot"), 9);
    }

    private static void give(Player player, ItemStack stack) {
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    /** Water on a pour: everything in the basin is at the room's temperature at once. */
    public boolean quench() {
        if (level == null)
            return false;
        boolean warm = false;
        float room = AmbientTable.at(level, worldPosition).value();
        if (!pool.isEmpty() && poolTu > room) {
            poolTu = room;
            warm = true;
        }
        for (ItemStack mold : items)
            if (mold.getItem() instanceof MoldItem && !MoldItem.contentOf(mold).isEmpty()
                    && ItemHeat.get(mold, level).value() > room) {
                ItemHeat.set(mold, new Tu(room), level);
                warm = true;
            }
        if (warm) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 2.0f);
            if (level instanceof ServerLevel server)
                server.sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.01);
            setChanged();
        }
        return warm;
    }

    // --- container --------------------------------------------------------------------------

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.feedback.casting_basin");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new CastingBasinMenu(id, inventory, this, data);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof MoldItem;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        offline.save(tag, level);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.put("Pool", pool.writeToNBT(registries, new CompoundTag()));
        tag.putFloat("PoolTu", poolTu);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        offline.load(tag);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        pool.readFromNBT(registries, tag.getCompound("Pool"));
        poolTu = tag.contains("PoolTu") ? tag.getFloat("PoolTu") : ThermalTuning.AMBIENT_TU.value();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
