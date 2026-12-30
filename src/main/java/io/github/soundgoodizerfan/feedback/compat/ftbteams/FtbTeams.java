// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ftbteams;

import java.util.Optional;
import java.util.UUID;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.client.ClientTeamManager;

/**
 * What FTB Teams (FTB; its published API, compile-only) says of two players. Loaded only through {@code combat/Allies}, which checks the mod is in first.
 */
public final class FtbTeams {

    private FtbTeams() {
    }

    /** Whether {@code other} is in {@code self}'s party or on its list of allies. The client answers from what the server has synced to it. */
    public static boolean allied(UUID self, UUID other, boolean client) {
        return team(self, client).map(t -> side(t.getRankForPlayer(other))).orElse(false);
    }

    private static Optional<Team> team(UUID player, boolean client) {
        FTBTeamsAPI.API api = FTBTeamsAPI.api();
        if (!client)
            return api.isManagerLoaded() ? api.getManager().getTeamForPlayerID(player) : Optional.empty();
        if (!api.isClientManagerLoaded())
            return Optional.empty();
        ClientTeamManager known = api.getClientManager();
        return known.getKnownPlayer(player).flatMap(p -> known.getTeamByID(p.teamId()));
    }

    /** Invited sits between ally and member in the ranks, and an open party calls every stranger invited: it is no side at all. */
    private static boolean side(TeamRank rank) {
        return rank == TeamRank.ALLY || rank.isMemberOrBetter();
    }
}
