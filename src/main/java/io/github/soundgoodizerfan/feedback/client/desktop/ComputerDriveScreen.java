// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBays;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDriveMenu;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The physical drive way: the case front with its four drive faces, and a column of slots beside them where discs go. A drive face shows
 * empty until a disc is put in; then the disc slides into it (a Floppy Disk into the slot, a USB Drive into the socket the USB Port fills
 * the gap with) and stays there, its lamp lit. It is a case, not the Computer's screen: no phosphor, no terminal text.
 */
public class ComputerDriveScreen extends SkinnedScreen<ComputerDriveMenu> {

    private static final ResourceLocation FACE = tex("computer_drive_face"), SOCKET = tex("computer_drive_usb"),
            FLOPPY = tex("computer_disc_floppy"), STICK = tex("computer_disc_usb");
    private static final int FACE_X = 8, FACE_W = 128, FACE_H = 16;
    /** Seconds a disc takes to go in or out. */
    private static final float SLIDE_SECONDS = 0.3f;

    /** How far in each bay's disc is (0 out, 1 in), what kind it last was (true: USB), and when this was last advanced. */
    private final float[] slide = new float[ComputerBays.SIZE];
    private final boolean[] stick = new boolean[ComputerBays.SIZE];
    private long last;

    private static ResourceLocation tex(String name) {
        return Feedback.id("textures/gui/computer/" + name + ".png");
    }

    public ComputerDriveScreen(ComputerDriveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.CONSOLE);
        imageWidth = ComputerDriveMenu.WIDTH;
        imageHeight = ComputerDriveMenu.HEIGHT;
    }

    private boolean usbFitted() {
        ComputerBlockEntity computer = menu.getComputer();
        return computer != null && computer.core().usbPort();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f);
        last = now;
        boolean usb = usbFitted();
        skin.plaque(g, leftPos + ComputerDriveMenu.BAY_X - 4, topPos + ComputerDriveMenu.BAY_Y - 4, 26, ComputerBays.SIZE * ComputerDriveMenu.BAY_STEP + 4);
        for (int i = 0; i < ComputerBays.SIZE; i++) {
            int fx = leftPos + FACE_X, fy = topPos + ComputerDriveMenu.BAY_Y + i * ComputerDriveMenu.BAY_STEP;
            ItemStack medium = menu.slots.get(i).getItem();
            if (!medium.isEmpty())
                stick[i] = medium.is(FTags.PORT_CARDS);
            float target = medium.isEmpty() ? 0f : 1f;
            float step = dt / SLIDE_SECONDS;
            if (target > slide[i])
                slide[i] = Math.min(1f, slide[i] + step);
            else if (target < slide[i])
                slide[i] = Math.max(0f, slide[i] - step);
            g.blit(FACE, fx, fy, 0, 0, FACE_W, FACE_H, FACE_W, FACE_H);
            if (usb)
                g.blit(SOCKET, fx + 14, fy + 4, 0, 0, 48, 8, 48, 8);
            g.drawString(font, String.valueOf((char) ('A' + i)), fx + 9, fy + 4, 0xFF3F3A2C, false);
            if (slide[i] > 0f) {
                if (stick[i]) {
                    g.enableScissor(fx + 14, fy + 4, fx + 62, fy + 12);
                    g.blit(STICK, fx + Math.round(-8 + 26 * slide[i]), fy + 4, 0, 0, 22, 8, 22, 8);
                } else {
                    g.enableScissor(fx + 66, fy + 1, fx + 122, fy + 15);
                    g.blit(FLOPPY, fx + Math.round(122 - 26 * slide[i]), fy + 1, 0, 0, 24, 14, 24, 14);
                }
                g.disableScissor();
            }
            if (!medium.isEmpty())
                g.fill(fx + 5, fy + 7, fx + 7, fy + 9, 0xFF5AC26A);
        }
        for (var slot : menu.slots)
            skin.slot(g, leftPos + slot.x, topPos + slot.y);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
    }
}
