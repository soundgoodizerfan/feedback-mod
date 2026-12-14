// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
 * {@code /feedback set skill}: {@code grant <tree|all> <points>} adds to a pool (negative takes away), {@code unlock <tree|all>} owns every node
 * for free, {@code reset <tree|all>} puts a tree back to a new player's: no nodes, no points, no remembered awards. Op test shortcuts, never a
 * survival route.
 */
public final class SkillCommand {

    private static final String ALL = "all";

    private SkillCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("skill")
                .then(Commands.literal("grant").then(tree()
                        .then(FCommands.targets(Commands.argument("points", IntegerArgumentType.integer()), SkillCommand::grant))))
                .then(Commands.literal("unlock").then(FCommands.targets(tree(), SkillCommand::unlock)))
                .then(Commands.literal("reset").then(FCommands.targets(tree(), SkillCommand::reset)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> tree() {
        return Commands.argument("tree", StringArgumentType.word()).suggests((c, b) -> {
            b.suggest(ALL);
            return SharedSuggestionProvider.suggest(SkillTrees.get().trees().stream().map(SkillTree::tree), b);
        });
    }

    /** The tree named, or every tree; a name that is neither is refused. */
    private static List<SkillTree> trees(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String name = StringArgumentType.getString(c, "tree");
        List<SkillTree> found = SkillTrees.get().trees().stream().filter(t -> name.equals(ALL) || t.tree().equals(name)).toList();
        if (found.isEmpty())
            throw new SimpleCommandExceptionType(Component.translatable("commands.feedback.skill.no_tree", name)).create();
        return found;
    }

    private static int grant(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        int points = IntegerArgumentType.getInteger(c, "points");
        for (SkillTree t : trees(c))
            for (ServerPlayer p : players) {
                SkillPools.set(p, SkillPools.of(p).withPoints(t.pool(), SkillPools.of(p).points(t.pool()) + points));
                int now = SkillPools.of(p).points(t.pool());
                c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.points", p.getDisplayName(), t.pool(), now), false);
            }
        return players.size();
    }

    /** Owns every node without paying. Of nodes sharing an exclusive tag only the first is taken, as buying could not own two. */
    private static int unlock(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        List<SkillTree> trees = trees(c);
        for (ServerPlayer p : players) {
            int added = unlock(p, trees);
            c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.unlocked", p.getDisplayName(), added, trees.size()), false);
        }
        return players.size();
    }

    private static int unlock(ServerPlayer p, List<SkillTree> trees) {
        Set<String> owned = new HashSet<>(SkillPools.of(p).unlocked());
        int added = 0;
        for (SkillTree t : trees) {
            Set<String> taken = new HashSet<>();
            for (SkillTree.Node n : t.nodes())
                if (SkillPools.of(p).has(t.tree(), n.id()))
                    n.exclusive().ifPresent(taken::add);
            for (SkillTree.Node n : t.nodes()) {
                if (n.exclusive().isPresent() && !taken.add(n.exclusive().get()))
                    continue;
                if (SkillPools.of(p).withUnlocked(owned).has(t.tree(), n.id()))
                    continue; // already owned, or its twin in another tree is: a shared skill is bought once
                owned.add(SkillPools.key(t.tree(), n.id()));
                added++;
            }
        }
        SkillPools.set(p, SkillPools.of(p).withUnlocked(owned));
        return added;
    }

    private static int reset(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        List<SkillTree> trees = trees(c);
        boolean all = StringArgumentType.getString(c, "tree").equals(ALL);
        for (ServerPlayer p : players) {
            SkillPools now = SkillPools.of(p);
            // "all" also drops what a removed or renamed tree left behind.
            SkillPools next = all ? SkillPools.EMPTY : without(now, trees.get(0));
            SkillPools.set(p, next);
            int lost = now.unlocked().size() - next.unlocked().size();
            c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.skill.reset", p.getDisplayName(), trees.size(), lost), false);
        }
        return players.size();
    }

    private static SkillPools without(SkillPools pools, SkillTree tree) {
        Map<String, Integer> points = new HashMap<>(pools.points());
        points.remove(tree.pool());
        return new SkillPools(Map.copyOf(points),
                Set.copyOf(pools.unlocked().stream().filter(k -> !k.startsWith(tree.tree() + "/")).toList()),
                pools.recent().stream().filter(r -> !r.key().startsWith(tree.tree() + ":")).toList());
    }
}
