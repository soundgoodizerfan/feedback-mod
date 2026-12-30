// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat;

import java.util.UUID;

import io.github.soundgoodizerfan.feedback.modular.attunement.PackKinds;
import io.github.soundgoodizerfan.feedback.compat.ftbteams.FtbTeams;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Team;

import net.neoforged.fml.ModList;

/**
 * The one answer to "is this body on my side", for sweeps, blasts, casts, traits and attunements. A sweep is judged on both sides, so this runs on both.
 *
 * <p>Asked in order (author, 2026-12-29): opposite scoreboard teams are never allies, whatever else is true, so friends can fight in an arena; then the
 * same or an allied FTB Teams party, when that mod is in; then vanilla's scoreboard teams. Without FTB Teams, {@link AllyCommand} lets players make a
 * scoreboard team of their own. A tamed creature takes its owner's side.
 */
public final class Allies {

    /** Whether FTB Teams answers for players; {@link FtbTeams} may only be touched when it is true. */
    static final boolean FTB = ModList.get().isLoaded("ftbteams");

    private Allies() {
    }

    /**
     * Whether {@code self} counts {@code other} as an ally. Ask it from the side of whoever acts: a party's list of allies is its own, and an enemy
     * who lists you gains nothing by it.
     */
    public static boolean of(Entity self, Entity other) {
        if (self == other)
            return true;
        UUID mine = player(self), theirs = player(other);
        if (mine != null && mine.equals(theirs))
            return true;
        boolean vanilla = self.isAlliedTo(other) || other.isAlliedTo(self);
        if (vanilla || mine == null || theirs == null)
            return vanilla;
        Team a = self.getTeam(), b = other.getTeam();
        if (a != null && b != null)
            return false; // each has a side, and they are not the same one
        return FTB && FtbTeams.allied(mine, theirs, self.level().isClientSide);
    }

    /** Whether {@code self} may tend {@code other}: an ally, a villager, or a creature that stands with anyone and that nobody owns. The last two are no allies in a fight. */
    public static boolean tends(Entity self, Entity other) {
        return of(self, other) || other instanceof AbstractVillager || player(other) == null && other.getType().is(PackKinds.ALLIES);
    }

    /** The player {@code e} is or belongs to, or null. */
    private static UUID player(Entity e) {
        return e instanceof Player ? e.getUUID() : e instanceof OwnableEntity pet ? pet.getOwnerUUID() : null;
    }
}
