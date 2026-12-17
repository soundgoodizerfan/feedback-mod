// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaftfurnace;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Part;
import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The bottom of a shaft furnace and where the burden ends up. Ore goes in slot 0, fuel in slot 1; slot 2 is the metal, slot 3 the lining
 * (any item whose material has a service temperature).
 * <p>
 * The blast decides the metal: an air blast (bellows on the tuyeres) burns the fuel, and a fuel flame, raised by the blast as in a firebox, over {@code CAST_IRON_FLAME_TU} makes
 * cast iron; a hydrogen blast reduces the ore in a cooler gas and makes pure iron, with no carbon taken up. The burden's time in the gas is
 * the shaft's height: each course adds to {@code DESCENT} and to the share of the ore that is reduced ({@code 1 - e^(-K x (courses + 1))}).
 * Overrun (more courses than {@code OPTIMAL_COURSES}) takes up carbon: an air blast burns more fuel for every ore. A flame hotter than the
 * lining's service temperature wears the lining (misuse), and a worn lining slows the descent. More tuyeres blow more at once.
 */
public class HearthBlockEntity extends BlockEntity implements Part {

    private static final ResourceLocation PURE_IRON = ResourceLocation.fromNamespaceAndPath("feedback", "iron_ingot");

    @Nullable
    private Structure structure;
    private float progress;
    private float owedFuel;
    private float lining = 1f;
    private int courses;
    private int tuyeres;
    private boolean blasting;

    /** 0 ore (iron bearers), 1 fuel (anything with a combustion flame), 2 metal out, 3 lining. */
    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case 0 -> stack.is(FTags.IRON_BEARERS);
                case 1 -> flameOf(stack) > 0f;
                case 3 -> serviceOf(stack) > 0f;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == 3)
                lining = 1f;
            setChanged();
        }
    };

    public HearthBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.FURNACE_HEARTH.get(), pos, state);
    }

    public ItemStackHandler items() {
        return items;
    }

    public float lining() {
        return lining;
    }

    public int courses() {
        return courses;
    }

    public int tuyeres() {
        return tuyeres;
    }

    public boolean blasting() {
        return blasting;
    }

    private static Material material(ItemStack stack) {
        return stack.isEmpty() ? null : Material.find(MaterialTable.get().materials(), stack).map(l -> l.material()).orElse(null);
    }

    /** How hot the item burns (Tu), 0 if it does not. */
    static float flameOf(ItemStack stack) {
        Material m = material(stack);
        return m == null ? 0f : m.get(MaterialFacets.COMBUSTION).flatMap(c -> c.flameTemperature()).map(t -> t.value()).orElse(0f);
    }

    /** The hottest the item's material runs without wearing (Tu), 0 if it has no figure. */
    static float serviceOf(ItemStack stack) {
        Material m = material(stack);
        return m == null ? 0f : m.thermal().serviceTemperature().map(t -> t.value()).orElse(0f);
    }

    /** Once per level tick from the structure. */
    void run(Level level, Structure structure) {
        courses = structure.count(ShaftFurnaceStructure.SHAFT);
        var tuyereParts = structure.parts(ShaftFurnaceStructure.TUYERE);
        tuyeres = tuyereParts.size();
        ItemStack ore = items.getStackInSlot(0);
        ItemStack out = items.getStackInSlot(2);
        int air = 0, h2 = 0;
        for (Part p : tuyereParts)
            if (p instanceof TuyereBlockEntity t) {
                if (t.hydrogen() > 0)
                    h2++;
                if (t.blowAir())
                    air++;
            }
        boolean hydrogen = h2 > 0;
        int blown = hydrogen ? h2 : air;
        blasting = blown > 0 && structure.count(ShaftFurnaceStructure.BOSH) > 0;
        ItemStack fuel = items.getStackInSlot(1);
        // The firebox's law: blown air multiplies the fuel's own flame, up to FULL_AIR_TEMPERATURE_FACTOR at a full blast.
        float flame = hydrogen ? 0f : flameOf(fuel) * net.minecraft.util.Mth.lerp(Math.min(air, ShaftFurnaceTuning.FULL_BLAST_TUYERES)
                / (float) ShaftFurnaceTuning.FULL_BLAST_TUYERES, 1f, io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.FULL_AIR_TEMPERATURE_FACTOR);
        if (!blasting || ore.isEmpty() || (!hydrogen && flame <= 0f)
                || (!out.isEmpty() && out.getCount() >= out.getMaxStackSize())) {
            return;
        }
        if (!hydrogen) {
            // The flame against the lining: hotter than it takes, and it wears.
            float service = items.getStackInSlot(3).isEmpty() ? ShaftFurnaceTuning.BARE_LINING_TU : serviceOf(items.getStackInSlot(3));
            if (flame > service) {
                lining = Math.max(ShaftFurnaceTuning.LINING_FLOOR, lining - ShaftFurnaceTuning.LINING_WEAR_PER_TICK * (flame - service) / service);
                setChanged();
            }
        }
        float rate = Math.min(blown, ShaftFurnaceTuning.FULL_BLAST_TUYERES) / (float) ShaftFurnaceTuning.FULL_BLAST_TUYERES * lining;
        progress += rate;
        int descent = ShaftFurnaceTuning.DESCENT_BASE_TICKS + courses * ShaftFurnaceTuning.DESCENT_COURSE_TICKS;
        if (progress < descent)
            return;
        progress = 0f;
        items.extractItem(0, 1, false);
        if (!hydrogen) {
            owedFuel += 1f + ShaftFurnaceTuning.OVERRUN_FUEL_PER_COURSE * Math.max(0, courses - ShaftFurnaceTuning.OPTIMAL_COURSES);
            int burn = (int) owedFuel;
            owedFuel -= burn;
            items.extractItem(1, burn, false);
        } else {
            int need = ShaftFurnaceTuning.HYDROGEN_MB_PER_ORE;
            for (Part p : tuyereParts)
                if (need > 0 && p instanceof TuyereBlockEntity t) {
                    int take = Math.min(need, t.hydrogen());
                    t.drainHydrogen(take);
                    need -= take;
                }
        }
        float reduced = 1f - (float) Math.exp(-ShaftFurnaceTuning.REDUCTION_PER_COURSE * (courses + 1));
        boolean cast = !hydrogen && flame >= ShaftFurnaceTuning.CAST_IRON_FLAME_TU;
        if ((hydrogen || cast) && level.random.nextFloat() < reduced)
            items.insertItem(2, new ItemStack(hydrogen ? BuiltInRegistries.ITEM.get(PURE_IRON) : Items.IRON_INGOT), false);
    }

    // --- Part -----------------------------------------------------------------------------------

    @Override
    public String role() {
        return ShaftFurnaceStructure.HEARTH;
    }

    @Override
    public boolean connects(Direction face) {
        return face.getAxis() == Direction.Axis.Y;
    }

    @Override
    public RoleRule rule() {
        return ShaftFurnaceStructure.RULE;
    }

    @Nullable
    @Override
    public Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(@Nullable Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        Multiblocks.remove(this);
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putFloat("Progress", progress);
        tag.putFloat("Lining", lining);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getFloat("Progress");
        lining = tag.contains("Lining") ? tag.getFloat("Lining") : 1f;
    }
}
