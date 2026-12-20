// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.net.VillagerTradePayload;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A Counter button in place of the Trade button of MCA's interaction screen (that opens the vanilla trade menu, which Feedback removes; the button is
 * hidden each frame and Counter drawn on its spot), drawn and clicked here because MCA's screen rebuilds its own widgets on every
 * page change and its {@code assets/mca/api/gui} lists are keyed by file name alone (a second {@code interact.json} replaces, never adds), so neither
 * a data merge nor an added widget survives. Taken: the screen class name, its {@code villager} field and {@code asEntity()}, and the translation key
 * {@code gui.button.trade} of the button it sits beside. Rejected: MCA's button data format.
 */
final class McaClient {

    private static final String SCREEN = "net.conczin.mca.client.gui.InteractScreen";
    private static final net.minecraft.resources.ResourceLocation ICON = Feedback.id("textures/gui/mca_counter.png");

    private static Button button;
    private static Field villagerField;
    private static Method asEntity;
    private static boolean broken, logged;

    private McaClient() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(McaClient::render);
        NeoForge.EVENT_BUS.addListener(McaClient::click);
    }

    private static AbstractWidget tradeButton(Screen screen) {
        if (!screen.getClass().getName().equals(SCREEN) || broken)
            return null;
        for (var child : screen.children())
            if (child instanceof AbstractWidget w && w.active
                    && w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("gui.button.trade"))
                return w;
        return null;
    }

    private static Entity villager(Screen screen) {
        try {
            if (villagerField == null) {
                villagerField = screen.getClass().getDeclaredField("villager");
                villagerField.setAccessible(true);
                asEntity = Class.forName("net.conczin.mca.entity.VillagerLike").getMethod("asEntity");
            }
            return (Entity) asEntity.invoke(villagerField.get(screen));
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            Feedback.LOGGER.warn("mca compat: the interaction screen's villager could not be read, no Counter button: {}", e.toString());
            return null;
        }
    }

    private static Button placed(AbstractWidget trade) {
        if (button == null)
            button = Button.builder(Component.translatable("gui.feedback.mca.counter"), b -> {
                var screen = net.minecraft.client.Minecraft.getInstance().screen;
                Entity e = screen == null ? null : villager(screen);
                if (e != null)
                    PacketDistributor.sendToServer(new VillagerTradePayload(e.getId()));
            }).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.feedback.mca.counter.tooltip")))
                    .size(trade.getWidth(), trade.getHeight()).build(b -> new Button(b) {
                        @Override
                        public void renderString(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.gui.Font font, int color) {
                            g.blit(ICON, getX() + 3, getY() + (getHeight() - 16) / 2, 0, 0, 16, 16, 16, 16);
                            renderScrollingString(g, font, getMessage(), getX() + 21, getY(), getX() + getWidth() - 2, getY() + getHeight(), color);
                        }
                    });
        button.setPosition(trade.getX(), trade.getY());
        return button;
    }

    private static void render(ScreenEvent.Render.Post event) {
        AbstractWidget trade = tradeButton(event.getScreen());
        if (trade == null)
            return;
        trade.visible = false;
        if (!logged) {
            logged = true;
            Feedback.LOGGER.info("mca compat: Counter button drawn over MCA's Trade button");
        }
        placed(trade).render(event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick());
    }

    private static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        AbstractWidget trade = tradeButton(event.getScreen());
        if (trade == null)
            return;
        Button b = placed(trade);
        if (event.getButton() == 0 && b.isMouseOver(event.getMouseX(), event.getMouseY())) {
            b.onPress();
            event.setCanceled(true);
        }
    }
}
