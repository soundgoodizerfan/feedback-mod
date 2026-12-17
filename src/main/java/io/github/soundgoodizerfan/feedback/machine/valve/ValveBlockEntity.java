// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.valve;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import java.util.Set;
import java.util.Collections;
import io.github.soundgoodizerfan.feedback.control.Switchable;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * A gate on a {@link Blown} line. No new mechanic -- {@link Switchable} and {@code Blown} already
 * exist for the Bellows/Firebox/Pressure Vessel chain, and a Valve is simply a block that sits
 * between two of them and answers both. Engaged state lives on the blockstate, the same choice
 * {@code DamperBlockEntity} already makes -- nothing here needs to be synced by hand.
 *
 * <h2>Air, not the switch, is what it moves</h2>
 * Open, it forwards whatever is blown into it to whatever {@code Blown} sits on its output face.
 * Closed, the air is simply lost -- the same "anything over the buffer is lost to the room" rule
 * {@link Blown#addAir} already states, applied one block earlier. Nothing here decides what the
 * air is for; that is entirely the far end's business, the same separation the Bellows keeps.
 *
 * <h2>Steam is the same valve</h2>
 * The roadmap's "steam valve" is not a second block. A valve is a cutoff on a line, and a fluid
 * line is the same shape as an air line with a different handle: so this one block also gates a
 * {@link Capabilities.FluidHandler} line, with no identity check on what flows through it. It
 * holds nothing -- it is not a tank -- so a neighbour that pulls from its output face is handed
 * whatever the block behind its input face offers, while open, and nothing while closed. That is
 * exactly how a {@code SteamEngineBlockEntity} already reaches a {@code BoilerBlockEntity}, so
 * putting a valve between them needs nothing from either. Flow is one way, input to output, like
 * {@link Blown}; {@link #getFluidLine} says which face answers to what.
 */
public class ValveBlockEntity extends BlockEntity implements Blown, Switchable, DataNode, io.github.soundgoodizerfan.feedback.control.Analog,
        io.github.soundgoodizerfan.feedback.fitting.StoredFittable {

    private final io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings = new io.github.soundgoodizerfan.feedback.fitting.FittingStore();

    @Override
    public io.github.soundgoodizerfan.feedback.fitting.FittingStore fittings() {
        return fittings;
    }

    /** How far open it is, 0 to 1: a redstone adapter on a face sets it, a controller leaves it full. Scales the flow it passes. */
    private float opening = 1f;

    /** Set while forwarding, so valves facing round in a loop lose the air rather than recurse forever. */
    private boolean forwarding;

    /** A thermal valve's spring (a coil spring item of any material); empty on a plain valve. */
    private net.minecraft.world.item.ItemStack spring = net.minecraft.world.item.ItemStack.EMPTY;

    /** The temperature (Tu) the spring's material returns to its set shape at; NaN when it has none or no spring is fitted. */
    private float opensAt = Float.NaN;

    /** Fluid hotter than the transition by this much opens it, and it closes again this far under (the spring returns with a lag). */
    private static final float SPRING_LAG_TU = 10f;

    public ValveBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.VALVE.get(), pos, state);
    }

    public net.minecraft.world.item.ItemStack spring() {
        return spring;
    }

    /** The temperature the fitted spring opens the valve at, NaN when there is none or its material remembers no shape. */
    public float opensAt() {
        return opensAt;
    }

    /** Fits one spring (any coil spring item); returns what is left in hand. A valve takes one and the one in it comes out first. */
    public net.minecraft.world.item.ItemStack fitSpring(net.minecraft.world.item.ItemStack stack) {
        if (level == null || level.isClientSide || !spring.isEmpty())
            return stack;
        var located = io.github.soundgoodizerfan.feedback.process.Material.find(
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials(), stack.getItem());
        if (located.isEmpty() || !located.get().form().equals("coil_spring"))
            return stack;
        spring = stack.copyWithCount(1);
        opensAt = located.get().material().get(MaterialFacets.TRANSITION).orElse(Float.NaN);
        setChanged();
        net.minecraft.world.item.ItemStack rest = stack.copy();
        rest.shrink(1);
        return rest;
    }

    /** Takes the spring out and shuts the valve (nothing holds it open). */
    public net.minecraft.world.item.ItemStack removeSpring() {
        net.minecraft.world.item.ItemStack out = spring;
        spring = net.minecraft.world.item.ItemStack.EMPTY;
        opensAt = Float.NaN;
        setChanged();
        setEngaged(false);
        return out;
    }

    /**
     * A thermal valve's step, every ten ticks: it reads the temperature of what is behind its input face (a one-millibucket probe that
     * is never taken) and the spring decides. Open at or above the spring material's {@code transition}, shut again {@link #SPRING_LAG_TU}
     * under it; a spring whose material remembers no shape, or no spring, leaves it shut. Nothing here moves a fluid.
     */
    public void tickThermal() {
        if (level == null || level.isClientSide || level.getGameTime() % 10 != 0)
            return;
        if (Float.isNaN(opensAt)) {
            setEngaged(false);
            return;
        }
        IFluidHandler upstream = beyond(getBlockState().getValue(ValveBlock.FACING).getOpposite());
        FluidStack probe = upstream == null ? FluidStack.EMPTY : upstream.drain(1, IFluidHandler.FluidAction.SIMULATE);
        if (probe.isEmpty()) {
            setEngaged(false);
            return;
        }
        float tu = io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat.of(probe, level, worldPosition).value();
        if (tu >= opensAt)
            setEngaged(true);
        else if (tu < opensAt - SPRING_LAG_TU)
            setEngaged(false);
    }

    @Override
    public void addAir(Mb air) {
        if (level == null || forwarding || !isEngaged())
            return;
        if (level.getBlockEntity(worldPosition.relative(getBlockState().getValue(ValveBlock.FACING)))
                instanceof Blown blown) {
            forwarding = true;
            try {
                blown.addAir(opening >= 1f ? air : new Mb(air.value() * opening));
            } finally {
                forwarding = false;
            }
        }
    }

    // --- fluids -------------------------------------------------------------------------------

    /**
     * What the line exposes on {@code side}: the output face is the pull side (drain from whatever
     * is behind the input face), the input face is the push side (fill into whatever is in front
     * of the output face), and the four others are walls.
     */
    @Nullable
    public IFluidHandler getFluidLine(@Nullable Direction side) {
        Direction out = getBlockState().getValue(ValveBlock.FACING);
        if (side == out)
            return pull;
        return side == out.getOpposite() ? push : null;
    }

    /** The neighbour {@code face} of this valve, as seen from the valve; null if it has none. */
    @Nullable
    private IFluidHandler beyond(Direction face) {
        return level == null ? null
                : level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(face),
                        face.getOpposite());
    }

    private boolean flowing() {
        return level != null && !forwarding && isEngaged();
    }

    /** Output face. A pull is forwarded to the input side's handler and nothing is ever stored. */
    private final IFluidHandler pull = new Line() {
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            IFluidHandler upstream = flowing() ? beyond(getBlockState().getValue(ValveBlock.FACING).getOpposite()) : null;
            return upstream == null ? FluidStack.EMPTY : through(() -> upstream.drain(resource.copyWithAmount(Math.round(resource.getAmount() * opening)), action));
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            IFluidHandler upstream = flowing() ? beyond(getBlockState().getValue(ValveBlock.FACING).getOpposite()) : null;
            return upstream == null ? FluidStack.EMPTY : through(() -> upstream.drain(Math.round(maxDrain * opening), action));
        }
    };

    /** Input face. A fill is forwarded to the output side's handler and nothing is ever stored. */
    private final IFluidHandler push = new Line() {
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!flowing())
                return 0;
            IFluidHandler downstream = beyond(getBlockState().getValue(ValveBlock.FACING));
            if (downstream == null)
                return 0;
            forwarding = true;
            try {
                return downstream.fill(resource.copyWithAmount(Math.round(resource.getAmount() * opening)), action);
            } finally {
                forwarding = false;
            }
        }
    };

    /** Runs a forwarded drain with {@link #forwarding} set, so valves round in a loop lose rather than recurse. */
    private FluidStack through(java.util.function.Supplier<FluidStack> drain) {
        forwarding = true;
        try {
            return drain.get();
        } finally {
            forwarding = false;
        }
    }

    /** A handler with no tank in it: every method refuses unless a subclass overrides it. */
    private abstract static class Line implements IFluidHandler {
        @Override
        public int getTanks() {
            return 0;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    // --- DataNode: so a Punch Card actuator can target it ------------------------------------

    @Override
    public BlockPos getNodePos() {
        return worldPosition;
    }

    @Override
    public Direction getNodeSide() {
        return null;
    }

    @Override
    public Level getNodeLevel() {
        return level;
    }

    @Override
    public BlockEntity getNodeOwner() {
        return this;
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Opening", opening);
        if (!spring.isEmpty())
            tag.put("Spring", spring.save(registries));
        fittings.save(tag);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        opening = tag.contains("Opening") ? tag.getFloat("Opening") : 1f;
        spring = net.minecraft.world.item.ItemStack.parseOptional(registries, tag.getCompound("Spring"));
        // The material figure is read again on load, so a reloaded datapack changes where the spring opens.
        opensAt = Float.NaN;
        if (!spring.isEmpty())
            io.github.soundgoodizerfan.feedback.process.Material.find(
                    io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials(), spring.getItem())
                    .flatMap(l -> l.material().get(MaterialFacets.TRANSITION)).ifPresent(t -> opensAt = t);
        fittings.load(tag, this);
    }

    /** The clients tracking a valve get what it keeps, so the fitting renderer draws the fittings it carries. */
    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @org.jetbrains.annotations.Nullable
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Analog: the opening ------------------------------------------------------------------

    @Override
    public void setLevel(int channel, float level) {
        opening = Math.max(0f, Math.min(1f, level));
        setChanged();
    }

    @Override
    public String[] channelKeys() {
        return new String[]{"feedback.analog.opening"};
    }

    // --- Switchable ---------------------------------------------------------------------------

    @Override
    public boolean isEngaged() {
        return getBlockState().getValue(ValveBlock.OPEN);
    }

    @Override
    public void setEngaged(boolean engaged) {
        if (level == null || level.isClientSide || isEngaged() == engaged)
            return;
        io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.setState(this, getBlockState().setValue(ValveBlock.OPEN, engaged), 3);
        level.playSound(null, worldPosition,
                engaged ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 0.4f, 1.0f);
    }
}
