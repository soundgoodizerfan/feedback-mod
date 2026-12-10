// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The real-world name of a gun (spec 8.4): the first of the type's ordered {@code designations}
 * ({@link ModularType.Designation}) whose conditions hold of the gun's variant, action, feed, sight, barrel,
 * calibre class and traits. A revolver is a handgun with a cylinder, a sawn-off a short double shotgun. Nothing in
 * play depends on it; it is how a player and the wiki call the thing, read by a rule exactly as an adjective is
 * read off a figure.
 */
public final class GunDesignation {

    /** A bore this wide or wider takes a shell: the line between a rifle and a shotgun, a pistol and a shot pistol. */
    private static final int WIDE_BORE_MM = 14;

    private GunDesignation() {
    }

    public static Optional<String> of(ItemStack stack, GunSpec spec) {
        var design = ModularStacks.build(stack);
        var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().get(design.type());
        if (type == null)
            return Optional.empty();
        Set<String> traits = ModularTraits.allOf(stack).stream().map(ModularTraits.Active::id).collect(Collectors.toSet());
        return of(type, spec, traits);
    }

    /** As {@link #of(ItemStack, GunSpec)}, from the facts. */
    public static Optional<String> of(io.github.soundgoodizerfan.feedback.modular.schema.GearType type, GunSpec spec, Set<String> traits) {
        int bore = Math.round(spec.barrel().boreMm());
        Map<String, String> facts = Map.of(
                "variant", spec.layout().type().getSerializedName(),
                "action", spec.layout().action().getSerializedName(),
                "feed", spec.layout().feed().getSerializedName(),
                "sight", spec.sight().name().toLowerCase(Locale.ROOT),
                "barrel", spec.barrelBand().name().toLowerCase(Locale.ROOT),
                "calibre", GunCalibres.nearest(bore).name(),
                "bore", String.valueOf(bore),
                // Barrel length in whole centimetres: the longest barrel a gun can be fitted with reads "80".
                "length", String.valueOf(Math.round(spec.barrel().lengthM() * 100)),
                // How the bore is finished; and whether the bore is wide enough to take a shell.
                "finish", traits.contains("gun_rifling") ? "rifled" : "smooth",
                "gauge", bore >= WIDE_BORE_MM ? "wide" : "narrow");
        // The designations ride in the type's carry (names.designations): every written condition must hold, a value may list alternatives with |.
        var names = type.carried().has("names") ? type.carried().getAsJsonObject("names") : null;
        if (names == null || !names.has("designations"))
            return Optional.empty();
        for (var element : names.getAsJsonArray("designations")) {
            var d = element.getAsJsonObject();
            boolean ok = true;
            if (d.has("is"))
                for (var e : d.getAsJsonObject("is").entrySet())
                    ok &= java.util.Arrays.asList(e.getValue().getAsString().split("\\|")).contains(facts.getOrDefault(e.getKey(), ""));
            if (d.has("traits"))
                for (var t : d.getAsJsonArray("traits"))
                    ok &= traits.contains(t.getAsString());
            if (d.has("without"))
                for (var t : d.getAsJsonArray("without"))
                    ok &= !traits.contains(t.getAsString());
            if (ok)
                return Optional.of(d.get("name").getAsString());
        }
        return Optional.empty();
    }
}
