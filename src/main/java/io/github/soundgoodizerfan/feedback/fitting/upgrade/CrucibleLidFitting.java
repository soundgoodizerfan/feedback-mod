// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.upgrade;

import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleLidItem;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A plate lid fitted on a placed crucible. Shut, it keeps air from the charge, so the rows that want none run in the crucible
 * ({@code ThermalVesselCore.airlessRun}); open, the crucible is the open pot it was. Its material sets the heat it stands
 * (the service temperature: past it the lid wears, a tick at a time, as a wall does) and whether it seals at all (a porous
 * material never does). A worn lid seals worse: under {@link VesselTuning#LID_SEALS_ABOVE} of its condition air gets in again.
 */
public class CrucibleLidFitting implements UpgradeFitting {

    private final ResourceLocation material;
    private boolean open;
    private float condition = 1f;

    public CrucibleLidFitting(ResourceLocation material) {
        this.material = material;
    }

    public ResourceLocation material() {
        return material;
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public float condition() {
        return condition;
    }

    public void setCondition(float condition) {
        this.condition = condition;
    }

    /** The hottest the lid stands before it wears; none given means it never wears. */
    public float serviceTu() {
        Material m = MaterialTable.get().materials().get(material);
        return m == null ? Float.MAX_VALUE : m.thermal().serviceTemperature().map(t -> t.value()).orElse(Float.MAX_VALUE);
    }

    /** Whether the lid's material can seal at all: not a porous one. */
    public boolean sealsAtAll() {
        Material m = MaterialTable.get().materials().get(material);
        return m != null && !m.traits().contains(Material.Trait.POROUS);
    }

    /** Whether the charge is shut off from air: shut, a sealing material, and whole enough. */
    public boolean sealed() {
        return !open && sealsAtAll() && condition >= VesselTuning.LID_SEALS_ABOVE;
    }

    @Override
    public ResourceLocation tintMaterial() {
        return material;
    }

    @Override
    public ItemStack getPickItem() {
        ItemStack lid = CrucibleLidItem.of(material);
        if (condition < 1f)
            lid.set(FDataComponents.TOOL_CONDITION.get(), condition);
        return lid;
    }
}
