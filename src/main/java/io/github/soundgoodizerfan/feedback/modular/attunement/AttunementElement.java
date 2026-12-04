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
    EMBER(0xE0662A), BRINE(0x2F9FA8), LOAM(0x8A6A3C), ZEPHYR(0xBFE3D0), FULGUR(0xE8D44D), ANIMA(0x7FC46B), MOROS(0x7A4FA8);

    public static final Codec<AttunementElement> CODEC = StringRepresentable.fromEnum(AttunementElement::values);

    private final int colour;

    AttunementElement(int colour) {
        this.colour = colour;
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

    /** The name of one side: "Ember", or the - side's own name, "Stasis". */
    public Component label(boolean mirror) {
        return mirror ? Component.translatable("attunement_element.feedback." + getSerializedName() + ".mirror") : label();
    }
}
