// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.command;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The op-only {@code /feedback} tree: testing shortcuts, never a survival route. Grouped by what a command does: {@code give} hands over an item
 * ({@link GiveCommands}), {@code set} changes a state ({@link SetCommands}), {@code show} reads one ({@link ShowCommands}), {@code audit} writes a
 * report file, {@code summon} places a mob. The client adds its own leaves to {@code show} ({@code client/ClientCommands}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FCommands {

    private FCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("feedback").requires(s -> s.hasPermission(2))
                .then(GiveCommands.node())
                .then(SetCommands.node())
                .then(ShowCommands.node())
                .then(Commands.literal("audit").then(Commands.literal("materials").executes(FCommands::auditMaterials)))
                .then(GiveCommands.summon()));
    }

    /** Writes {@code material_audit.txt} in the run directory, one line per part or slot saying whether its material changes any figure. */
    private static int auditMaterials(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        List<String> lines = ToolDesigns.materialAudit(GearData.get(), MaterialTable.get().materials());
        Path file = Path.of("material_audit.txt");
        try {
            Files.write(file, lines);
        } catch (IOException e) {
            throw error("audit.failed", e.getMessage());
        }
        say(c, "audit", lines.size(), lines.stream().filter(l -> l.endsWith("DEAD")).count(), file.toAbsolutePath().toString());
        return lines.size();
    }

    // --- shared by the command classes ---

    /** A failure worded by {@code commands.feedback.<key>}. */
    static CommandSyntaxException error(String key, Object... args) {
        return new SimpleCommandExceptionType(Component.translatable("commands.feedback." + key, args)).create();
    }

    /** Answers the caller with {@code commands.feedback.<key>}. */
    static int say(CommandContext<CommandSourceStack> c, String key, Object... args) {
        c.getSource().sendSuccess(() -> Component.translatable("commands.feedback." + key, args), false);
        return 1;
    }

    /** What a command does to the players it names. */
    @FunctionalInterface
    public interface Run {
        int run(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException;
    }

    /** {@code node} runs on the caller, or on each player of a trailing selector. */
    public static <T extends ArgumentBuilder<CommandSourceStack, T>> T targets(T node, Run run) {
        return node.executes(c -> run.run(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("players", EntityArgument.players())
                        .executes(c -> run.run(c, EntityArgument.getPlayers(c, "players"))));
    }
}
