// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** The material of a fitting on a built gun, found by the form it was made as: fittings whose effect is the stuff itself read it here. */
public final class GunFitting {

    private GunFitting() {
    }

    /** Whether the gun carries a part made as {@code form}. */
    public static boolean has(ItemStack gun, String form) {
        var design = ModularStacks.build(gun);
        if (design == null)
            return false;
        for (var p : design.fills())
            if (p.part().getPath().equals(form))
                return true;
        return false;
    }

    @Nullable
    static Material of(ItemStack gun, String form) {
        var design = ModularStacks.build(gun);
        if (design == null)
            return null;
        for (var p : design.fills())
            if (p.part().getPath().equals(form))
                return MaterialTable.get().materials().get(GearBake.main(p, GearData.known()));
        return null;
    }

    /** The material in {@code slot} of the part made as {@code form}: its own slot material, else the part's main one; null if no such part. */
    @Nullable
    static Material slot(ItemStack gun, String form, String slot) {
        var design = ModularStacks.build(gun);
        if (design == null)
            return null;
        var materials = MaterialTable.get().materials();
        for (var p : design.fills())
            if (p.part().getPath().equals(form)) {
                var named = p.materials().get(slot);
                Material m = named == null ? null : materials.get(named);
                return m != null ? m : materials.get(GearBake.main(p, GearData.known()));
            }
        return null;
    }
}
