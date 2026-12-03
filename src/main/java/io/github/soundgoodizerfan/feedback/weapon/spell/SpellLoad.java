// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The spell a weapon holds, as its own mod reads it for one shooter at one trigger pull. */
public interface SpellLoad {

    Component name();

    /** The element sides it answers to; a spell of several schools averages them. */
    List<SpellSide> sides();

    /** The most a bullet of capacity 1 can take, in this mod's currency. */
    float capPerPoint();

    /** The level the spell is held at; 1 for magic without levels. */
    int level();

    float cost(int level);

    /** What the shooter has to pay with. */
    float have(ServerPlayer shooter);

    void spend(ServerPlayer shooter, float amount);

    /** Whether the mod itself would let this shooter off paying. */
    default boolean free(ServerPlayer shooter) {
        return shooter.isCreative();
    }

    /** Whether the spell is still cooling for this shooter: the bullet then flies plain. */
    default boolean cooling(ServerPlayer shooter) {
        return false;
    }

    default void startCooldown(ServerPlayer shooter, int level) {
    }

    /** Whether the host mod forbids the cast outright just now (its own event, a dimension rule); said by the host. */
    default boolean allowed(ServerPlayer shooter, int level) {
        return true;
    }

    /** The round has left the weapon with the spell aboard. */
    default void fired(ServerPlayer shooter, int level, float power) {
    }

    /** The spell goes off where the round came down. {@code power} multiplies its strength. */
    void land(ServerPlayer shooter, SpellImpact impact, int level, float power);
}
