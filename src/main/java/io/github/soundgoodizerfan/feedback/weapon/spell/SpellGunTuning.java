// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

/** Figures of the spell guns. All invented. */
public final class SpellGunTuning {

    private SpellGunTuning() {
    }

    /** Spell power: {@code POWER_BASE + capacity / POWER_PER}, within the bounds. A middling metal (capacity 20) gives the spell as written. */
    public static final float POWER_BASE = 0.5f, POWER_PER = 40f, POWER_MIN = 0.6f, POWER_MAX = 2.25f;

    /** The most a bullet can take, per point of capacity, in each mod's own currency. */
    public static final float CAP_MANA_PER_POINT = 4f, CAP_SOURCE_MANA_PER_POINT = 8f, CAP_SOULS_PER_POINT = 5f;

    /** Over the cap: the weapon's overpressure damage (1 is spent), a flat part plus a part per cap's worth over, to a ceiling. */
    public static final float OVER_GUN_DAMAGE = 0.04f, OVER_GUN_DAMAGE_PER_RATIO = 0.12f, OVER_GUN_DAMAGE_MAX = 0.5f;

    /** Over the cap: what the shooter takes, in health, the same way. */
    public static final float OVER_HURT = 2f, OVER_HURT_PER_RATIO = 4f, OVER_HURT_MAX = 14f;

    /** How far behind the point of impact the caster's eye is put for the instant of a cast, in blocks. */
    public static final double CAST_BACK_OFF = 0.6;

    /** A channelled spell shot from a gun runs this long at the impact, ticks, stepping this often. */
    public static final int CHANNEL_TICKS = 30, CHANNEL_STEP = 5;
}
