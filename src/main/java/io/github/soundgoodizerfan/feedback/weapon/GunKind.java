// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

/**
 * What sort of gun a ranged type is, declared by the type's own file ({@code carry.gun_kind}) and never guessed from which sockets it has or lacks:
 * a powder gun (a firearm or a flintlock), a pulse gun (a seat and a cell), a spring or steam launcher, a fluid caster.
 */
public enum GunKind {
    POWDER, PULSE, LAUNCHER, CASTER;

    /** The kind the type declares, or null for a type that is no gun. */
    public static GunKind of(GearType type) {
        if (type == null || !type.carried().has("gun_kind"))
            return null;
        String name = type.carried().get("gun_kind").getAsString();
        for (GunKind k : values())
            if (k.name().equalsIgnoreCase(name))
                return k;
        throw new IllegalStateException("a type declares the unknown gun_kind " + name);
    }

    /** Whether {@code type} is a gun of this kind. */
    public boolean is(GearType type) {
        return of(type) == this;
    }
}
