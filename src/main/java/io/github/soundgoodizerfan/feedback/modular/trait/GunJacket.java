// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A barrel jacket that stores the barrel's vibration: active on a gun whose barrel has its {@code jacket} slot filled. The jacket's material
 * states how ({@code mechanical.damping}): cold, the group tightens to {@code cold_spread}; as the barrel heats past {@code spoil_at}
 * (a share of the way from the room to the round's ignition) the stored vibration goes bad and the group opens to {@code spoiled_spread},
 * worse than bare. The reverse of the thermal sleeve, which wants a warm barrel. A jacket of a material with no damping does nothing.
 * Read live off the stack, so the client predicts the shot.
 */
public class GunJacket implements ModularTrait {

    @Override
    public GunFigures gunAimed(Player shooter, ItemStack gun, GunFigures f, Params p) {
        GearBuild design = ModularStacks.build(gun);
        var type = design == null ? null : GearData.known().types().get(design.type());
        if (type == null)
            return f;
        GearBuild.Fill barrel = design.fill(type.wearing());
        var jacketId = barrel == null ? null : barrel.materials().get("jacket");
        Material jacket = jacketId == null ? null : ClientMaterials.on(shooter.level()).get(jacketId);
        Material.Mechanical.Damping d = jacket == null ? null : jacket.mechanical().damping().orElse(null);
        if (d == null)
            return f;
        float ambient = AmbientTable.at(shooter.level(), shooter.blockPosition()).value();
        float heat = Math.max(0f, (GunCondition.temperature(gun, shooter.level()).value() - ambient)
                / (FTuning.GUN_PROPELLANT_IGNITION_TU - ambient));
        return f.withSpread(heat < d.spoilAt() ? d.coldSpread()
                : Mth.lerp(Math.min(1f, (heat - d.spoilAt()) / (1f - d.spoilAt())), 1f, d.spoiledSpread()));
    }
}
