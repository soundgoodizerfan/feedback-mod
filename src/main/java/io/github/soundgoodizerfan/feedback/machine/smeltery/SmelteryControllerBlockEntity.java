// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import java.util.List;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.multiblock.BoxAssembler;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Catchup;
import io.github.soundgoodizerfan.feedback.core.thermal.FireSpan;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.crucible.ChargeVessel;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleMenu;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The smeltery: a crucible that is the room built round it. The controller finds the open-topped box behind its face
 * ({@link BoxAssembler}), reads each wall block's material, and runs the same vessel core the crucible does with figures taken from the
 * box instead of a design.
 *
 * <ul>
 *   <li><b>Mass</b> is the wall: a fixed mass a wall or floor cell, so a bigger box heats slower.</li>
 *   <li><b>Leak</b> is the interior's faces times the walls' mean conductivity, so a bigger box holds heat better than it gains it and a wall
 *       of insulating brick keeps more.</li>
 *   <li><b>Heat in</b> is every fire that reaches a wall or floor cell ({@link HeatSource#at} per cell): the hottest sets the temperature
 *       it pulls toward, and how many cells it reaches set how hard.</li>
 *   <li><b>The limit</b> is the weakest wall block's service temperature. Past it that one block wears, readably, and when it is spent the
 *       block breaks and the melt runs out of the hole as real molten blocks.</li>
 * </ul>
 * Nothing here knows what is melted: the charge, the alloy ledger and the process rows are {@link ThermalVesselCore}'s.
 */
public class SmelteryControllerBlockEntity extends ThermalVesselCore implements net.minecraft.world.MenuProvider, ChargeVessel {

    /** Ticks between sweeps for items in the open top and bodies in the pit. */
    private static final int SWEEP_TICKS = 10;

    private NonNullList<ItemStack> contents = NonNullList.withSize(1, ItemStack.EMPTY);

    // Read off the world by rescan(): runtime, except the bounds the client draws the melt by.
    private boolean formed;
    private BlockPos boxMin = BlockPos.ZERO, boxMax = BlockPos.ZERO;
    private int wallCells, faces;
    private float meanConductivity = SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu();
    private float limitTu = Float.MAX_VALUE;
    @Nullable
    private BlockPos limitPos;
    private List<Structure.Flaw> flaws = List.of();
    private float[] cellTu = new float[0];
    private BlockPos[] cellPos = new BlockPos[0];
    private float fireTu, contact;
    /** Open dampers set in the wall, counted by the scan. */
    private int openDampers;

    /** Condition of the limiting wall block (1 whole), and which block it is. */
    private float wall = 1f;
    @Nullable
    private BlockPos wornPos;
    /** Where a wall gave way and the melt is running out, and the mB running out not yet set down as a block. */
    @Nullable
    private BlockPos breach;
    private int spilled;
    private int sinceScan = SmelteryTuning.RECHECK_TICKS;
    /** The melt changed by a pour or a draw since the last block update: the pit's surface and layers are sent at most every {@link SmelteryTuning#MELT_SYNC_TICKS}. */
    private boolean meltDirty;

    public SmelteryControllerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SMELTERY.get(), pos, state);
    }

    @Override
    protected int tankCapacity() {
        return SmelteryTuning.TANK_MB_PER_CELL * 27;
    }

    @Override
    protected List<ItemStack> processSlots() {
        return contents;
    }

    // --- shape ------------------------------------------------------------------------------

    public boolean isFormed() {
        return formed;
    }

    public BlockPos boxMin() {
        return boxMin;
    }

    public BlockPos boxMax() {
        return boxMax;
    }

    public List<Structure.Flaw> flaws() {
        return flaws;
    }

    public float wallCondition() {
        return wall;
    }

    @Nullable
    public BlockPos limitingBlock() {
        return limitPos;
    }

    /** Fraction of the melt tank filled, for the picture of it. */
    public float fill() {
        // The tank shows only the top of a layered melt; the pit stands as high as everything in it.
        int held = ledgerHeld() ? tank.getCapacity() - freeSpace() : tank.getFluidAmount();
        return tank.getCapacity() <= 0 ? 0f : held / (float) tank.getCapacity();
    }

    private void rescan() {
        if (level == null)
            return;
        var face = getBlockState().getValue(SmelteryControllerBlock.FACING);
        var box = BoxAssembler.scan(level, worldPosition.relative(face.getOpposite()), SmelteryTuning.MIN_SIDE, SmelteryTuning.MAX_SIDE,
                SmelteryTuning.MIN_HEIGHT, SmelteryTuning.MAX_HEIGHT, SmelteryWalls::of);
        boolean was = formed;
        formed = box.formed();
        flaws = box.flaws();
        if (formed) {
            boxMin = box.min();
            boxMax = box.max();
            faces = box.faces();
            wallCells = box.walls().size();
            float sum = 0f, limit = Float.MAX_VALUE;
            int open = 0;
            BlockPos weakest = null;
            cellPos = new BlockPos[wallCells];
            cellTu = new float[wallCells];
            for (int i = 0; i < wallCells; i++) {
                var cell = box.walls().get(i);
                sum += cell.wall().conductivity();
                cellPos[i] = cell.pos();
                if (cell.wall().serviceTu() < limit) {
                    limit = cell.wall().serviceTu();
                    weakest = cell.pos();
                }
                if (level.getBlockEntity(cell.pos()) instanceof io.github.soundgoodizerfan.feedback.machine.damper.DamperBlockEntity damper && damper.isEngaged())
                    open++;
                if (level.getBlockEntity(cell.pos()) instanceof SmelteryDrainBlockEntity drain)
                    drain.link(worldPosition);
            }
            openDampers = open;
            meanConductivity = sum / Math.max(1, wallCells);
            limitTu = limit;
            limitPos = weakest;
            if (weakest != null && !weakest.equals(wornPos)) {
                wornPos = weakest;
                wall = 1f;
            }
            breach = null;
            size(box.width() * box.depth(), box.volume() * SmelteryTuning.TANK_MB_PER_CELL);
        } else {
            limitTu = Float.MAX_VALUE;
            limitPos = null;
        }
        if (was != formed)
            sync();
    }

    /** Resizes the charge list and the tank to the box, keeping what they held (a piece with no slot left is put out in the pit). */
    private void size(int slots, int tankMb) {
        if (slots != contents.size()) {
            NonNullList<ItemStack> resized = NonNullList.withSize(slots, ItemStack.EMPTY);
            for (int i = 0; i < contents.size(); i++)
                if (i < slots)
                    resized.set(i, contents.get(i));
                else if (!contents.get(i).isEmpty() && level != null)
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), contents.get(i));
            contents = resized;
            sync();
        }
        if (tank.getCapacity() != tankMb) {
            tank.setCapacity(tankMb);
            sync();
        }
    }

    /** Reads the fire reaching each wall and floor cell: the hottest sets the pull, the share of cells it reaches sets the contact. */
    private void readFire() {
        float ambient = AmbientTable.at(level, worldPosition).value();
        float best = ambient;
        for (int i = 0; i < cellPos.length; i++) {
            float tu = HeatSource.at(level, cellPos[i]).value();
            cellTu[i] = tu;
            if (tu > best)
                best = tu;
        }
        float sum = 0f;
        if (best > ambient)
            for (float tu : cellTu)
                if (tu > ambient)
                    sum += (tu - ambient) / (best - ambient);
        fireTu = best;
        contact = sum;
    }

    // --- thermal ----------------------------------------------------------------------------

    @Override
    public ThermalMass getThermalMass() {
        float base = formed ? wallCells * SmelteryTuning.WALL_CELL_MASS.workPerTu() : VesselTuning.CRUCIBLE_SMALL_MASS.workPerTu();
        return new ThermalMass(base + chargeWorkPerTu());
    }

    @Override
    public Conductance getLeak() {
        if (!formed)
            return ThermalTuning.VESSEL_LEAK;
        return new Conductance(faces * SmelteryTuning.FACE_LEAK.workPerTickPerTu() * meanConductivity / SmelteryTuning.REFERENCE_CONDUCTIVITY.workPerTickPerTu()
                + openDampers * SmelteryTuning.WALL_DAMPER_LEAK.workPerTickPerTu());
    }

    // --- contents ---------------------------------------------------------------------------

    @Override
    public List<ItemStack> getContents() {
        return contents;
    }

    @Override
    public ItemStack getItem(int slot) {
        return contents.get(slot);
    }

    @Override
    public boolean insert(ItemStack stack) {
        if (stack.isEmpty() || !formed)
            return false;
        for (int slot = 0; slot < contents.size(); slot++) {
            if (!contents.get(slot).isEmpty())
                continue;
            ItemStack taken = stack.split(1);
            soakStart(slot, taken);
            contents.set(slot, taken);
            resetSlot(slot);
            sync();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack removeItem(int slot) {
        ItemStack taken = contents.get(slot);
        if (taken.isEmpty())
            return ItemStack.EMPTY;
        Tu now = slotTemperature(slot);
        contents.set(slot, ItemStack.EMPTY);
        resetSlot(slot);
        if (level != null)
            ItemHeat.set(taken, now, level);
        sync();
        return taken;
    }

    @Override
    public ItemStack takeFrom(int slot, int count) {
        ItemStack held = contents.get(slot);
        if (held.isEmpty())
            return ItemStack.EMPTY;
        if (count >= held.getCount())
            return removeItem(slot);
        Tu now = slotTemperature(slot);
        ItemStack taken = held.split(count);
        if (level != null)
            ItemHeat.set(taken, now, level);
        sync();
        return taken;
    }

    @Override
    public void putItem(int slot, ItemStack stack) {
        soakStart(slot, stack);
        contents.set(slot, stack);
        resetSlot(slot);
        sync();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CrucibleMenu(FMenus.SMELTERY.get(), id, inventory, this);
    }

    // --- the tick ---------------------------------------------------------------------------

    private final Catchup offline = new Catchup();

    /**
     * Across a gap the smeltery was unloaded: it relaxes towards the hottest fire its cells held for as long as that fire burned (a lava cell burns the whole gap), then
     * towards the room. A smeltery that is not formed only cools. The melt is not advanced.
     */
    private void catchUp(long away) {
        Tu ambient = AmbientTable.at(level, worldPosition);
        FireSpan best = FireSpan.NONE;
        if (formed) {
            rescan(); // the cells are read from the world, not saved
            for (BlockPos cell : cellPos) {
                FireSpan span = HeatSource.spanAt(level, cell, away);
                if (span.litTicks() > 0L && (best.litTicks() <= 0L || span.tu() > best.tu()))
                    best = span;
            }
        }
        Catchup.settle(this, best, ambient, away);
    }

    public void tickServer() {
        if (level == null)
            return;
        long gone = offline.take(level);
        if (gone > 0L && !level.isClientSide)
            catchUp(gone);
        long time = level.getGameTime();
        if (meltDirty && time % SmelteryTuning.MELT_SYNC_TICKS == 0L) {
            meltDirty = false;
            sync();
        }
        if (++sinceScan >= SmelteryTuning.RECHECK_TICKS) {
            sinceScan = 0;
            rescan();
            if (formed)
                readFire();
        }
        Tu ambient = AmbientTable.at(level, worldPosition);
        if (!formed) {
            Heat.tick(this, ambient, ambient, false);
            measureDelta();
            spill();
            glow();
            setChanged();
            return;
        }
        Tu fire = new Tu(fireTu);
        Heat.tick(this, fire, ambient, fireTu > ambient.value(), Math.max(contact, 0.01f));
        measureDelta();
        wear();
        if (time % SWEEP_TICKS == 0L)
            sweep();
        if (time % SmelteryTuning.AMBIENT_SOUND_TICKS == 0L)
            roar();
        boilOff();
        runProcess();
        glow();
        setChanged();
    }

    /** Past the weakest block's limit that block wears; spent, it breaks and the melt escapes through the hole. */
    private void wear() {
        float excess = temperature - limitTu;
        if (excess <= 0f || limitPos == null)
            return;
        wall = Math.max(0f, wall - SmelteryTuning.WEAR_PER_TU_EXCESS * excess);
        if (level instanceof ServerLevel server && level.getGameTime() % SWEEP_TICKS == 0L && wall < 0.7f) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, limitPos.getX() + 0.5, limitPos.getY() + 1.0, limitPos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
            server.sendParticles(ParticleTypes.LAVA, limitPos.getX() + 0.5, limitPos.getY() + 0.5, limitPos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.0);
            server.playSound(null, limitPos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.7f, 0.6f + (1f - wall));
        }
        if (wall > SmelteryTuning.WALL_BREAK)
            return;
        BlockPos hole = limitPos;
        level.destroyBlock(hole, false);
        level.playSound(null, hole, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.4f, 1.4f);
        breach = hole;
        wornPos = null;
        wall = 1f;
        rescan();
    }

    /** Items that fell into the open top take a free slot; anything alive in the pit burns at the pool's heat. */
    private void sweep() {
        AABB pit = new AABB(boxMin.getX(), boxMin.getY(), boxMin.getZ(), boxMax.getX() + 1, boxMax.getY() + 1, boxMax.getZ() + 1);
        for (ItemEntity dropped : level.getEntitiesOfClass(ItemEntity.class, pit)) {
            ItemStack stack = dropped.getItem();
            int before = stack.getCount();
            while (!stack.isEmpty() && insert(stack)) {
                // one at a time, as a hand does
            }
            if (stack.getCount() != before)
                splash(dropped.position().x, surfaceY(), dropped.position().z, stack.getFoodProperties(null) != null);
            if (stack.isEmpty())
                dropped.discard();
            else
                dropped.setItem(stack);
        }
        if (temperature >= ThermalTuning.CONTACT_PAIN_TU.value() && fill() > 0f)
            for (LivingEntity inside : level.getEntitiesOfClass(LivingEntity.class, pit))
                HotContact.burn(inside, new Tu(temperature));
    }

    @Override
    public void onDrained(FluidStack drained) {
        super.onDrained(drained);
        meltDirty = true;
    }

    @Override
    public int addMolten(FluidStack stack) {
        int took = super.addMolten(stack);
        if (took > 0)
            meltDirty = true;
        return took;
    }

    /** How many mB of melt lie under the middle of the wall cell at world height {@code y}. */
    int heightMb(int y) {
        float share = (y + 0.5f - boxMin.getY()) / (boxMax.getY() - boxMin.getY() + 1);
        return Math.max(0, (int) (share * tank.getCapacity()));
    }

    /** World height of the melt's surface, or the floor when the pit is dry. */
    private double surfaceY() {
        return boxMin.getY() + (boxMax.getY() - boxMin.getY() + 1) * Math.max(fill(), 0.03f);
    }

    /** What something dropped into the melt does: a hiss, a burst of sparks, and steam where it was wet or organic. */
    private void splash(double x, double y, double z, boolean wet) {
        if (!(level instanceof ServerLevel server) || temperature < ThermalTuning.CONTACT_PAIN_TU.value())
            return;
        server.playSound(null, x, y, z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.3f + server.random.nextFloat() * 0.3f);
        server.sendParticles(ParticleTypes.LAVA, x, y + 0.1, z, 6, 0.15, 0.05, 0.15, 0.0);
        server.sendParticles(wet ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, wet ? 8 : 3, 0.2, 0.1, 0.2, 0.03);
    }

    /** The pit's voice: a lava rumble and a fire crackle that grow with how hot and how full it is, louder for a bigger room. */
    private void roar() {
        if (!(level instanceof ServerLevel server) || fill() <= 0f
                || temperature < ThermalTuning.CONTACT_PAIN_TU.value())
            return;
        float heat = Math.min(1f, (temperature - ThermalTuning.CONTACT_PAIN_TU.value()) / 1500f);
        float size = Math.min(1f, (boxMax.getX() - boxMin.getX() + boxMax.getZ() - boxMin.getZ() + 2) / 18f);
        double x = (boxMin.getX() + boxMax.getX() + 1) / 2.0, z = (boxMin.getZ() + boxMax.getZ() + 1) / 2.0;
        server.playSound(null, x, surfaceY(), z, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.3f + 0.6f * size, 0.6f + 0.5f * heat);
        if (heat > 0.2f)
            server.playSound(null, x, surfaceY(), z, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.4f + 0.5f * heat, 0.8f + 0.4f * heat);
    }

    /** Client only: embers and smoke lifting off a glowing melt, thicker the hotter it is. */
    public void tickClient() {
        if (!formed || level == null || fill() <= 0f)
            return;
        int glow = getBlockState().getValue(io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.GLOW);
        if (glow < 2)
            return;
        RandomSource r = level.random;
        if (r.nextInt(Math.max(1, 7 - glow / 3)) != 0)
            return;
        double x = boxMin.getX() + r.nextDouble() * (boxMax.getX() - boxMin.getX() + 1);
        double z = boxMin.getZ() + r.nextDouble() * (boxMax.getZ() - boxMin.getZ() + 1);
        double y = surfaceY() + 0.05;
        level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
        if (r.nextInt(3) == 0)
            level.addParticle(ParticleTypes.SMOKE, x, y + 0.1, z, 0.0, 0.04, 0.0);
        if (glow > 8 && r.nextInt(4) == 0)
            level.addParticle(ParticleTypes.FLAME, x, y, z, (r.nextDouble() - 0.5) * 0.02, 0.05, (r.nextDouble() - 0.5) * 0.02);
    }

    /** A wall has gone: the tank runs out of the hole, a block's worth at a time setting down as real molten metal. */
    private void spill() {
        if (breach == null || level == null || level.isClientSide)
            return;
        if (tank.isEmpty()) {
            breach = null;
            spilled = 0;
            return;
        }
        FluidStack shown = tank.getFluid();
        FluidStack drawn = tank.drain(SmelteryTuning.BREACH_MB_PER_TICK, IFluidHandler.FluidAction.EXECUTE);
        if (drawn.isEmpty())
            return;
        onDrained(drawn);
        spilled += drawn.getAmount();
        if (spilled >= 1000) {
            BlockState pool = shown.getFluid().defaultFluidState().createLegacyBlock();
            if (!pool.isAir() && level.getBlockState(breach).canBeReplaced()) {
                level.setBlockAndUpdate(breach, pool);
                spilled -= 1000;
            } else if (pool.isAir()) {
                spilled = 0;
            }
        }
        if (level.getGameTime() % SWEEP_TICKS == 0L) {
            AABB near = new AABB(breach).inflate(1.5);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, near))
                HotContact.burn(victim, new Tu(temperature));
            if (level instanceof ServerLevel server)
                server.sendParticles(ParticleTypes.LAVA, breach.getX() + 0.5, breach.getY() + 0.5, breach.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.0);
        }
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, contents, true, registries);
        tag.putInt("Slots", contents.size());
        tag.putInt("TankMb", tank.getCapacity());
        saveCore(tag);
        tag.putBoolean("Formed", formed);
        tag.putLong("BoxMin", boxMin.asLong());
        tag.putLong("BoxMax", boxMax.asLong());
        tag.putFloat("Wall", wall);
        if (limitPos != null)
            tag.putLong("LimitPos", limitPos.asLong());
        if (wornPos != null)
            tag.putLong("WornPos", wornPos.asLong());
        tag.putInt("Spilled", spilled);
        if (breach != null)
            tag.putLong("Breach", breach.asLong());
        offline.save(tag, level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int slots = Math.max(1, tag.getInt("Slots"));
        if (slots != contents.size())
            contents = NonNullList.withSize(slots, ItemStack.EMPTY);
        if (tag.contains("TankMb"))
            tank.setCapacity(tag.getInt("TankMb"));
        contents.clear();
        ContainerHelper.loadAllItems(tag, contents, registries);
        loadCore(tag);
        formed = tag.getBoolean("Formed");
        boxMin = BlockPos.of(tag.getLong("BoxMin"));
        boxMax = BlockPos.of(tag.getLong("BoxMax"));
        wall = tag.contains("Wall") ? tag.getFloat("Wall") : 1f;
        limitPos = tag.contains("LimitPos") ? BlockPos.of(tag.getLong("LimitPos")) : null;
        wornPos = tag.contains("WornPos") ? BlockPos.of(tag.getLong("WornPos")) : null;
        spilled = tag.getInt("Spilled");
        breach = tag.contains("Breach") ? BlockPos.of(tag.getLong("Breach")) : null;
        sinceScan = SmelteryTuning.RECHECK_TICKS;
        offline.load(tag);
    }
}
