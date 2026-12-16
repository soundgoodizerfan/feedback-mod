// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.bimetallic;

import io.github.soundgoodizerfan.feedback.control.Switchable;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A piece of bent metal that snaps over at one temperature.
 *
 * <h2>Why there is no controller in this slice</h2>
 * Beat 2 has exactly one condition to watch, and a single condition needs no logic. Putting a
 * programmable controller here would waste it -- and worse, it would teach the player that
 * automation means programming, when the thing they actually need to learn first is that
 * automation means <em>closing a loop</em>. A strip wired to a clutch is a thermostat, and it
 * closes the loop with no logic block anywhere.
 * <p>
 * Slice 2's controller then arrives at the moment §13 says it should: when one condition stops
 * being enough, because a bellows and a damper are two actuators and two conditions and a strip
 * cannot express that. It <em>replaces</em> the strip rather than appearing beside it.
 *
 * <h2>It has no setting, and that is the design</h2>
 * Philosophy 3. The trip point is where this strip's two metals say it is. Wanting a different one
 * means crafting a different strip, which is how the family grows -- and it is why the strip never
 * becomes the thing a player tunes their way out of a problem with.
 *
 * <h2>Nothing in the system knows that 1425 Tu matters</h2>
 * The firebox does not, the bellows does not, the crucible does not, and the thermometer certainly
 * does not. The player built the only thing that knows (§8), out of a part they chose because of
 * what it trips at. That is the whole of what automation is in this mod.
 *
 * <h2>The bug it ships with is the lesson</h2>
 * The loop overshoots, and it is meant to. A small crucible climbs at roughly 8 Tu/t under air, so
 * by the time this has snapped over and the clutch has let go, the vessel has sailed past the
 * window. Good enough information, and still unable to hold the condition -- philosophy 10's second
 * half delivered as a bug the player fixes rather than a paragraph they read. Every available fix
 * is physical (§4): a bigger vessel, more insulation, a shorter throw on the bellows, or a gear
 * train that strokes it less often.
 */
public class BimetallicStripBlockEntity extends BlockEntity {

    /**
     * How often it looks.
     *
     * <h3>Why a strip does not read every tick</h3>
     * It is a lump of metal that has to warm up before it can bend, and a sensor with no lag would
     * make the loop tighter than any physical part could be -- which would quietly remove the
     * problem this block exists to hand the player. Response time is one of §8's six apparatus
     * properties, and this is the first place it has cost anything.
     */
    private static final int READ_INTERVAL = 20;

    private int sinceRead;

    public BimetallicStripBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.BIMETALLIC_STRIP.get(), pos, state);
    }

    /** Read off the blockstate, which is saved -- a separate field was not, and came back false. */
    public boolean isTripped() {
        return getBlockState().getValue(BimetallicStripBlock.TRIPPED);
    }

    private Bimetal metals = Bimetal.DEFAULT;

    /** Where this strip's two metals say it trips; huge for a pair that never bends over. */
    public Tu getTripPoint() {
        return new Tu((float) metals.tripTu(MaterialIngredient.materialsNow()).orElse(Float.MAX_VALUE));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        metals = input.getOrDefault(FDataComponents.BIMETAL.get(), Bimetal.DEFAULT);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(FDataComponents.BIMETAL.get(), metals);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("First", metals.first().toString());
        tag.putString("Second", metals.second().toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        metals = tag.contains("First")
                ? new Bimetal(ResourceLocation.parse(tag.getString("First")), ResourceLocation.parse(tag.getString("Second")))
                : Bimetal.DEFAULT;
    }

    /** The vessel it is clipped to, if any. */
    @Nullable
    public ThermalBody getWatched() {
        if (level == null)
            return null;
        for (Direction face : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(face));
            // A sealed vessel cannot be got at, which is the wall the whole beat is built around.
            if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(be) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body && body.hasThermowell())
                return body.host();
        }
        return null;
    }

    public void tickServer() {
        if (level == null || ++sinceRead < READ_INTERVAL)
            return;
        sinceRead = 0;

        ThermalBody watched = getWatched();
        if (watched == null)
            return;

        boolean nowTripped =
                watched.getTemperature().value() >= getTripPoint().value();
        if (nowTripped == isTripped())
            return;

        boolean tripped = nowTripped;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BimetallicStripBlock.TRIPPED, tripped));

        // Cold calls for heat; hot stops asking. The strip has no idea what it is switching, and
        // whatever it is switching has no idea a temperature was involved.
        for (Direction face : Direction.values())
            if (level.getBlockEntity(worldPosition.relative(face)) instanceof Switchable switchable)
                switchable.setEngaged(!tripped);
    }
}
