// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.modular.schema.GearMass;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A gun's balance: where its centre of mass sits against the grip, from the one gear mass figure ({@link GearMass}): every part at its
 * real mass and its lever from the grip, the barrels at their tubes. A gun whose centre sits farther ahead of the grip than a palm's
 * width is nose-heavy: the hand has to hold the muzzle up, so the view sinks slowly while it is held ({@link #drift}), and spread and
 * kick grow ({@link #apply}). The figure is felt, never printed. Only a one-handed gun feels it; a two-handed gun holds the muzzle up
 * with the other hand. A bipod braced on the ground takes the front's weight off the hand.
 */
public final class GunBalance {

    private GunBalance() {
    }

    /** The gun as one mass figure: its parts (stock, sight, sleeves, buffer and the rest) and its barrels at their tubes. Empty if a part's material is unknown. */
    public static Optional<GearMass> mass(GunSpec spec, Map<ResourceLocation, Material> materials) {
        Material barrel = materials.get(spec.material());
        if (barrel == null)
            return Optional.empty();
        List<GearMass.Part> tubes = new ArrayList<>();
        float root = GunTuning.GUN_BARREL_ROOT_M;
        float mu = GunSpec.tubeMu(spec.barrel(), barrel);
        tubes.add(new GearMass.Part("barrel", mu, mu, root + spec.barrel().lengthM() / 2f, 0f));
        if (spec.parts().second().isPresent()) {
            Material other = materials.get(spec.parts().second().get().material());
            if (other == null)
                return Optional.empty();
            GunSpec.Second second = spec.parts().second().get();
            float tube = GunSpec.tubeMu(second.built(), other);
            tubes.add(new GearMass.Part("second_barrel", tube, tube, root + second.built().lengthM() / 2f, 0f));
        }
        return Optional.of(spec.parts().gear().with(tubes));
    }

    /** How nose-heavy the gun is: 0 while the centre of mass is within a palm of the grip, 1 at {@link GunTuning#GUN_NOSE_REF_M} past that, and on. */
    public static float nose(GunSpec spec) {
        Optional<GearMass> m = mass(spec, io.github.soundgoodizerfan.feedback.process.ClientMaterials.known());
        if (m.isEmpty())
            return 0f;
        return Math.min(GunTuning.GUN_NOSE_MAX, Math.max(0f, (m.get().centre() - GunTuning.GUN_NOSE_FREE_M) / GunTuning.GUN_NOSE_REF_M));
    }

    /** The nose-heaviness {@code shooter} feels from {@code gun}: none while a bipod holds the muzzle up. */
    public static float felt(Player shooter, ItemStack gun) {
        // Balance is a one-handed gun's problem: a second hand on a long gun holds the muzzle up.
        if (!GunItem.oneHanded(gun))
            return 0f;
        Optional<GunSpec> spec = GunSpec.of(gun);
        if (spec.isEmpty())
            return 0f;
        if (shooter.isCrouching() && shooter.getDeltaMovement().horizontalDistanceSqr() <= 1.0E-3
                && spec.get().fittings().keySet().stream().anyMatch(o -> GunOptions.find(o).map(x -> x.slot().equals("bipod")).orElse(false)))
            return 0f;
        return nose(spec.get());
    }

    /** {@code f} with the spread and kick a nose-heavy gun adds. */
    public static GunFigures apply(Player shooter, ItemStack gun, GunFigures f) {
        float n = felt(shooter, gun);
        return n <= 0f ? f : f.withSpread(1 + GunTuning.GUN_NOSE_SPREAD * n).withKick(1 + GunTuning.GUN_NOSE_KICK * n);
    }

    /** Degrees per second the view sinks while the gun is held: the muzzle the hand must keep up. */
    public static float drift(Player holder, ItemStack gun) {
        return felt(holder, gun) * GunTuning.GUN_NOSE_DRIFT_DEG_PER_S;
    }
}
