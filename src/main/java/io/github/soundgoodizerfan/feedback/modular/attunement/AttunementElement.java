// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.Locale;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * The seven elements an attunement loads ({@code docs/dev/modular/perks-attunements-and-their-kinds.md}), in the order they are listed
 * everywhere. A material holds a + and a - capacity for each ({@code Material.attuning_elements}); an effect row names one
 * ({@code element}). Not the rite game's {@code aspect}, which is a separate set of names.
 */
public enum AttunementElement implements StringRepresentable {
    EMBER(0xE0662A, 0x6FA8E8), BRINE(0x2F9FA8, 0x6B5320), LOAM(0x8A6A3C, 0xE0A458), ZEPHYR(0xBFE3D0, 0x5B5F9A), FULGUR(0xE8D44D, 0x5E5E66),
    ANIMA(0x7FC46B, 0x2E7A80), MOROS(0x7A4FA8, 0xE255B0);

    public static final Codec<AttunementElement> CODEC = StringRepresentable.fromEnum(AttunementElement::values);

    private final int colour, mirrorColour;

    AttunementElement(int colour, int mirrorColour) {
        this.colour = colour;
        this.mirrorColour = mirrorColour;
    }

    /** The flat RGB its bars are drawn in. */
    public int colour() {
        return colour;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component label() {
        return Component.translatable("attunement_element.feedback." + getSerializedName());
    }

    /** The flat RGB of one side. */
    public int colour(boolean mirror) {
        return mirror ? mirrorColour : colour;
    }

    /** The name of one side: "Ember", or the - side's own name, "Stasis". */
    public Component label(boolean mirror) {
        return mirror ? Component.translatable("attunement_element.feedback." + getSerializedName() + ".mirror") : label();
    }
}
