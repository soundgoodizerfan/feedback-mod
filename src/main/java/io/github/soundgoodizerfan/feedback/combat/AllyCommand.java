// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * {@code /ally invite <player>}, {@code /ally accept} and {@code /ally leave}: teams for players on a server without FTB Teams, open to anyone. Each is an
 * ordinary scoreboard team, so {@link Allies} and vanilla read it with nothing more. It never moves a player who is on somebody else's team.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class AllyCommand {

    /** Marks a scoreboard team as one of ours. */
    private static final String PREFIX = "feedback_ally_";
    /** Ticks an invitation stands (60 s). */
    private static final int STANDS = 1200;

    private record Invite(UUID from, int until) {
    }

    /** The last invitation each player was sent. */
    private static final Map<UUID, Invite> INVITES = new HashMap<>();

    private AllyCommand() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        if (Allies.FTB)
            return; // its parties do this job
        event.getDispatcher().register(Commands.literal("ally")
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(AllyCommand::invite)))
                .then(Commands.literal("accept").executes(AllyCommand::accept))
                .then(Commands.literal("leave").executes(AllyCommand::leave)));
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        INVITES.clear();
    }

    private static int invite(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer from = c.getSource().getPlayerOrException(), to = EntityArgument.getPlayer(c, "player");
        if (from == to)
            throw no("self");
        PlayerTeam team = teamOf(from);
        if (team != null && !ours(team))
            throw no("other_team");
        if (teamOf(to) != null)
            throw no("taken", to.getDisplayName());
        INVITES.put(to.getUUID(), new Invite(from.getUUID(), c.getSource().getServer().getTickCount() + STANDS));
        to.sendSystemMessage(Component.translatable("commands.feedback.ally.invited", from.getDisplayName()));
        c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.ally.sent", to.getDisplayName()), false);
        return 1;
    }

    private static int accept(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer to = c.getSource().getPlayerOrException();
        Invite invite = INVITES.remove(to.getUUID());
        ServerPlayer from = invite == null || c.getSource().getServer().getTickCount() > invite.until() ? null
                : c.getSource().getServer().getPlayerList().getPlayer(invite.from());
        if (from == null)
            throw no("none");
        PlayerTeam team = teamOf(from);
        if (teamOf(to) != null || team != null && !ours(team))
            throw no("other_team");
        Scoreboard board = c.getSource().getServer().getScoreboard();
        if (team == null) {
            team = board.addPlayerTeam(PREFIX + UUID.randomUUID());
            team.setDisplayName(Component.translatable("commands.feedback.ally.team", from.getGameProfile().getName()));
            board.addPlayerToTeam(from.getScoreboardName(), team);
        }
        board.addPlayerToTeam(to.getScoreboardName(), team);
        from.sendSystemMessage(Component.translatable("commands.feedback.ally.joined", to.getDisplayName()));
        c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.ally.joined", from.getDisplayName()), false);
        return 1;
    }

    private static int leave(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer who = c.getSource().getPlayerOrException();
        PlayerTeam team = teamOf(who);
        if (team == null || !ours(team))
            throw no("no_team");
        Scoreboard board = c.getSource().getServer().getScoreboard();
        board.removePlayerFromTeam(who.getScoreboardName(), team);
        if (team.getPlayers().size() < 2)
            board.removePlayerTeam(team); // one player is no team, and would be barred from joining another
        c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.ally.left"), false);
        return 1;
    }

    private static PlayerTeam teamOf(ServerPlayer p) {
        return p.server.getScoreboard().getPlayersTeam(p.getScoreboardName());
    }

    private static boolean ours(PlayerTeam team) {
        return team.getName().startsWith(PREFIX);
    }

    private static CommandSyntaxException no(String why, Object... with) {
        return new SimpleCommandExceptionType(Component.translatable("commands.feedback.ally.no." + why, with)).create();
    }
}
