// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.client.gui.SkinPopup;
import io.github.soundgoodizerfan.feedback.net.DieCutPickPayload;
import io.github.soundgoodizerfan.feedback.process.DieCutting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The vice's family pick: what the die-stock ingot in the jaws is to be hand-cut into. The list is every die family (a searchable
 * {@link SkinPopup}, each row the die it would make in this ingot's metal); a pick marks the ingot ({@link DieCutPickPayload}) and the screen
 * says so. Filing it with a hard enough file, with Machine Shop Treatise II in reach, then cuts that die.
 */
public class DieCutScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ANVIL;
    private static final int W = 220, H = 110;

    private final BlockPos pos;
    private final ItemStack blank;
    private final Opening opening = new Opening(SKIN);
    private final SkinPopup<String> popup = new SkinPopup<>(SKIN, Component.translatable("screen.feedback.die_cut.pick"));
    private String chosen;

    public DieCutScreen(BlockPos pos, ItemStack blank) {
        super(Component.translatable("screen.feedback.die_cut.title"));
        this.pos = pos;
        this.blank = blank;
        this.chosen = DieCutting.marked(blank);
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        opening.start();
        addRenderableWidget(GuiStyle.primary(SKIN, Component.translatable("screen.feedback.die_cut.choose"), b -> pick(),
                left() + 12, top() + H - 30, 110, 18, null));
        addRenderableWidget(GuiStyle.button(SKIN, Component.translatable("gui.done"), b -> onClose(), left() + W - 82, top() + H - 30, 70, 18));
        if (chosen.isEmpty())
            pick();
    }

    private void pick() {
        var level = Minecraft.getInstance().level;
        if (level == null)
            return;
        List<SkinPopup.Entry<String>> rows = new ArrayList<>();
        for (String family : DieCutting.families()) {
            ItemStack die = DieCutting.dieOf(blank, family, level);
            if (!die.isEmpty())
                rows.add(new SkinPopup.Entry<>(family, die.getHoverName(), List.of()));
        }
        popup.open(rows, family -> {
            chosen = family;
            PacketDistributor.sendToServer(new DieCutPickPayload(pos, family));
        });
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        int x = left(), y = top();
        opening.render(g, width, height, x, y, W, H, () -> {
            SKIN.panel(g, x, y, W, H);
            g.drawString(font, title, x + 12, y + 10, SKIN.ink(), false);
            g.drawString(font, Component.translatable("screen.feedback.die_cut.blank", blank.getHoverName()), x + 12, y + 28, SKIN.dim(), false);
            Component line = chosen.isEmpty() ? Component.translatable("screen.feedback.die_cut.none")
                    : Component.translatable("screen.feedback.die_cut.cutting", dieName());
            g.drawString(font, line, x + 12, y + 42, chosen.isEmpty() ? SKIN.dim() : SKIN.accent(), false);
            g.drawString(font, Component.translatable("screen.feedback.die_cut.hint"), x + 12, y + 60, SKIN.dim(), false);
            super.render(g, mx, my, partial);
        });
        popup.render(g, x, y, W, H, mx, my);
    }

    private Component dieName() {
        var level = Minecraft.getInstance().level;
        ItemStack die = level == null ? ItemStack.EMPTY : DieCutting.dieOf(blank, chosen, level);
        return die.isEmpty() ? Component.literal(chosen) : die.getHoverName();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
    }

    @Override
    public void onClose() {
        opening.close();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (popup.mouseClicked(mx, my, b))
            return true;
        return !opening.settled() || super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return popup.mouseScrolled(sy) || super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int k, int s, int m) {
        if (popup.keyPressed(k, s, m))
            return true;
        return opening.closing() || super.keyPressed(k, s, m);
    }

    @Override
    public boolean charTyped(char c, int m) {
        return popup.charTyped(c, m) || super.charTyped(c, m);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
