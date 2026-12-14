// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.SkinShowcaseScreen;
import io.github.soundgoodizerfan.feedback.client.gun.GunArmTuneScreen;
import io.github.soundgoodizerfan.feedback.client.hud.CombatDebugHud;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * The leaves of {@code /feedback show} that need nothing from the server: {@code combat} switches {@link CombatDebugHud}, {@code gunarm} and
 * {@code guiskins} open their dev screens.
 *
 * <p>They share the {@code feedback} and {@code show} words with the server's tree ({@code command/FCommands}). NeoForge tries a typed command here
 * first and passes it to the server only when it fails as an unknown command or argument, which is how a literal that does not match fails. An
 * argument node here would fail with its own parse error instead and swallow the server's commands beside it, so this tree is literals only.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class ClientCommands {

    private ClientCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("feedback").requires(s -> s.hasPermission(2)).then(Commands.literal("show")
                .then(Commands.literal("combat").executes(c -> {
                    boolean on = CombatDebugHud.toggle();
                    c.getSource().sendSuccess(() -> Component.translatable("commands.feedback.combat." + (on ? "on" : "off")), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(screen("gunarm", GunArmTuneScreen::open))
                .then(screen("guiskins", SkinShowcaseScreen::open))));
    }

    /** Opened a tick late: the chat screen the command was typed in closes after it runs, and would take the new one with it. */
    private static LiteralArgumentBuilder<CommandSourceStack> screen(String name, Runnable open) {
        return Commands.literal(name).executes(c -> {
            Minecraft.getInstance().tell(open);
            return Command.SINGLE_SUCCESS;
        });
    }
}
