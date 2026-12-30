// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import io.github.soundgoodizerfan.feedback.command.FCommands;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /feedback set skill}: {@code grant <points>} adds to the pool (negative takes away), {@code unlock <style|all>} climbs to the top
 * for free and past the cap, {@code reset <style|all>} forgets it ({@code all}: a new player's, no points and no remembered awards).
 * Op test shortcuts, never a survival route.
 */
public final class SkillCommand {

    private static final String ALL = "all";

    private SkillCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("skill")
                .then(Commands.literal("grant").then(FCommands.targets(Commands.argument("points", IntegerArgumentType.integer()), SkillCommand::grant)))
                .then(Commands.literal("unlock").then(FCommands.targets(style(), SkillCommand::unlock)))
                .then(Commands.literal("reset").then(FCommands.targets(style(), SkillCommand::reset)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> style() {
        return Commands.argument("style", StringArgumentType.word()).suggests((c, b) -> {
            b.suggest(ALL);
            return SharedSuggestionProvider.suggest(Styles.get().styles().stream().map(Style::style), b);
        });
    }

    /** The style named, or every style; a name that is neither is refused. */
    private static List<Style> styles(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String name = StringArgumentType.getString(c, "style");
        List<Style> found = Styles.get().styles().stream().filter(t -> name.equals(ALL) || t.style().equals(name)).toList();
        if (found.isEmpty())
            throw new SimpleCommandExceptionType(Component.translatable("commands.feedback.skill.no_style", name)).create();
        return found;
    }

    private static int grant(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        int points = IntegerArgumentType.getInteger(c, "points");
        for (ServerPlayer p : players) {
            SkillPools.set(p, SkillPools.of(p).withPoints(SkillPools.of(p).points() + points));
            int now = SkillPools.of(p).points();
            c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.points", p.getDisplayName(), now), false);
        }
        return players.size();
    }

    /** Climbs to the top without paying and without the cap, for testing. */
    private static int unlock(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        List<Style> styles = styles(c);
        for (ServerPlayer p : players) {
            SkillPools next = SkillPools.of(p);
            for (Style s : styles)
                next = next.withLevel(s.style(), Style.LEVELS);
            SkillPools.set(p, next);
            c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.unlocked", p.getDisplayName(), styles.size()), false);
        }
        return players.size();
    }

    private static int reset(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        List<Style> styles = styles(c);
        boolean all = StringArgumentType.getString(c, "style").equals(ALL);
        for (ServerPlayer p : players) {
            // "all" also drops what a removed or renamed style left behind.
            SkillPools.set(p, all ? SkillPools.EMPTY : SkillPools.of(p).withLevel(styles.get(0).style(), 0));
            c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.reset", p.getDisplayName(), styles.size()), false);
        }
        return players.size();
    }
}
