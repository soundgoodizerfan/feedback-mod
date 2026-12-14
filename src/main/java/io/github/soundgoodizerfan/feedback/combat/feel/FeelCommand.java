// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.feel;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiFunction;

/**
 * {@code /feedback show feel}, op only: fires a {@link Feel} at yourself so the impact frames can be
 * tuned in game before any combat depends on them.
 *
 * <pre>
 * /feedback show feel light | heavy      a preset
 * /feedback show feel light flash 1      a preset with one figure replaced (flash, roll, fov, sparks)
 * </pre>
 */
public final class FeelCommand {

    private FeelCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("feel").then(preset("light", FeelTuning.LIGHT)).then(preset("heavy", FeelTuning.HEAVY));
    }

    /** A preset by itself, and with each figure replaceable. */
    private static ArgumentBuilder<CommandSourceStack, ?> preset(String name, Feel base) {
        var node = Commands.literal(name).executes(c -> fire(c, base));
        node.then(override("flash", FloatArgumentType.floatArg(0f, 1f), base,
                (f, c) -> new Feel(FloatArgumentType.getFloat(c, "value"), f.rollDegrees(), f.fovPop(), f.heavy(), f.sparks())));
        node.then(override("roll", FloatArgumentType.floatArg(0f, FeelTuning.MAX_ROLL_DEG), base,
                (f, c) -> new Feel(f.flash(), FloatArgumentType.getFloat(c, "value"), f.fovPop(), f.heavy(), f.sparks())));
        node.then(override("fov", FloatArgumentType.floatArg(0f, FeelTuning.MAX_FOV_POP), base,
                (f, c) -> new Feel(f.flash(), f.rollDegrees(), FloatArgumentType.getFloat(c, "value"), f.heavy(), f.sparks())));
        node.then(override("sparks", IntegerArgumentType.integer(0, FeelTuning.MAX_SPARKS), base,
                (f, c) -> new Feel(f.flash(), f.rollDegrees(), f.fovPop(), f.heavy(), IntegerArgumentType.getInteger(c, "value"))));
        return node;
    }

    private static <T> ArgumentBuilder<CommandSourceStack, ?> override(String field,
            com.mojang.brigadier.arguments.ArgumentType<T> type, Feel base,
            BiFunction<Feel, CommandContext<CommandSourceStack>, Feel> apply) {
        return Commands.literal(field).then(Commands.argument("value", type).executes(c -> fire(c, apply.apply(base, c))));
    }

    private static int fire(CommandContext<CommandSourceStack> c, Feel feel) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        feel.fire(player, player.getEyePosition().add(player.getLookAngle().scale(FeelTuning.COMMAND_DISTANCE)));
        c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.feel", feel.flash(), feel.rollDegrees(), feel.fovPop(), feel.sparks(),
                Component.translatable(feel.heavy() ? "commands.feedback.feel.heavy" : "commands.feedback.feel.light")), false);
        return 1;
    }
}
