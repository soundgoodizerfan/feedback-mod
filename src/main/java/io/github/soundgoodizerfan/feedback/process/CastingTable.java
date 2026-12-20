// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * What a mold makes of a cooling melt: no casting is authored and no mold shape is registered. A mold carries its
 * {@link Impression}, and every metal or glass with a molten fluid freezes into the impression's form of itself ({@link Impression#resultIn}) at the
 * material's own melting point, taking the impression's own volume of melt.
 * {@link io.github.soundgoodizerfan.feedback.item.MoldItem}, the basin and the casting table read {@link #find}; the client's copy
 * ({@code net/CastingSyncPayload}) is only for the recipe browser, where {@link #entries} lists each melt freezing into an ingot as the example.
 */
public final class CastingTable {

    /** A fluid that is a material's melt: which material, and where it sets. */
    public record Melt(ResourceLocation id, Material material, Tu freezing) {
    }

    private static final CastingTable INSTANCE = new CastingTable();

    private volatile Map<Fluid, Melt> melts = Map.of();
    private volatile List<Casting> entries = List.of();
    private volatile boolean dirty = true;

    private CastingTable() {
    }

    public static CastingTable get() {
        return INSTANCE;
    }

    void invalidate() {
        dirty = true;
    }

    private synchronized void rebuild() {
        if (!dirty)
            return;
        Map<Fluid, Melt> found = new HashMap<>();
        // known(): a remote client's MaterialTable is empty, and its renderers and screens read melts too.
        ClientMaterials.known().forEach((id, material) -> {
            var melt = material.thermal().meltingPoint();
            var fluid = BuiltInRegistries.FLUID.getOptional(id.withPath("molten_" + id.getPath()))
                    // polymers: soul_resin -> soul_resin_melt
                    .or(() -> BuiltInRegistries.FLUID.getOptional(id.withPath(id.getPath() + "_melt")));
            if (melt.isPresent() && fluid.isPresent())
                found.put(fluid.get(), new Melt(id, material, melt.get()));
        });
        Map<Fluid, Melt> built = Map.copyOf(found);
        List<Casting> all = new ArrayList<>();
        built.forEach((fluid, melt) -> {
            var items = melt.material().items(melt.id());
            for (String form : List.of("ingot", "block")) {
                var item = items.get(form);
                FormType type = FormItems.types().get(form);
                if (item != null && type != null)
                    all.add(new Casting(new SizedFluidIngredient(FluidIngredient.of(fluid), type.mb()), melt.freezing(), new ItemStack(item), form));
            }
        });
        melts = built;
        entries = List.copyOf(all);
        dirty = false;
    }

    /** The melt a fluid is, if it is any material's. */
    public Optional<Melt> melt(FluidStack fluid) {
        rebuild();
        return fluid.isEmpty() ? Optional.empty() : Optional.ofNullable(melts.get(fluid.getFluid()));
    }

    /** Each melt freezing into an ingot and into a block: the recipe browser's list (any mold shape freezes the same way, into its own form). */
    public List<Casting> entries() {
        rebuild();
        return entries;
    }

    /** The casting a mold's impression makes of the melt it now holds, if that melt has such a thing. */
    public Optional<Casting> find(FluidStack contents, Impression impression) {
        Optional<Melt> melt = melt(contents);
        if (melt.isEmpty())
            return Optional.empty();
        return impression.resultIn(melt.get().id(), melt.get().material()).map(result -> new Casting(
                new SizedFluidIngredient(FluidIngredient.of(contents.getFluid()), impression.volume()),
                impression.quenched() ? ThermalTuning.WARM_TU : melt.get().freezing(), result, impression.form()));
    }
}
