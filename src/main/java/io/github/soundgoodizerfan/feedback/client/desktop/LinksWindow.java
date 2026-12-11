// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The Links app: the blocks linked to the Computer, with the name its program calls each (Feedtape spec §12), their positions and link
 * colors. Click a name to rename it: type, Enter to keep, Escape to drop; an empty name gives back the made one.
 */
final class LinksWindow extends DesktopWindow {

    private final ComputerContext ctx;
    private final ScrollArea scroll = new ScrollArea();
    /** Rows as last drawn (content y, link), and the link being renamed with the text typed so far. */
    private final java.util.List<java.util.Map.Entry<Integer, DataNodeRef>> rows = new java.util.ArrayList<>();
    private DataNodeRef renaming;
    private String typed = "";
    private static final int NAME_W = 64;

    LinksWindow(ComputerContext ctx) {
        super(100, 30, 200, 120, 140, 80, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.links");
    }

    @Override
    public Glyph glyph() {
        return Glyph.LINKS;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        var computer = ctx.computer();
        java.util.List<DataNodeRef> refs = computer == null ? java.util.List.of() : new java.util.ArrayList<>(computer.getNodeLinks());
        refs.sort(java.util.Comparator.naturalOrder());
        if (refs.isEmpty()) {
            ui.wrapped(0, 0, ui.w(), Component.translatable("gui.feedback.computer.no_links"), skin.dim());
            return;
        }
        int y = scroll.begin(ui, 0, 0, ui.w(), ui.h());
        int top = y;
        int width = scroll.innerWidth() - 4;
        var level = Minecraft.getInstance().level;
        rows.clear();
        for (DataNodeRef ref : refs) {
            rows.add(java.util.Map.entry(y, ref));
            boolean editing = ref.equals(renaming);
            String name = editing ? typed + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "") : computer.linkNames().getOrDefault(ref, "?");
            ui.clipped(4, y, NAME_W - 4, name, editing ? skin.accent() : skin.ink());
            var node = level == null ? null : io.github.soundgoodizerfan.feedback.control.data.DataNode.resolveOrNull(level, ref);
            String kind = node != null && node.dataSpec().writes() ? "out" : "in";
            int color = io.github.soundgoodizerfan.feedback.control.data.DataLinkStore.colorOf(level, computer.getNodeRef(), ref);
            String where = level == null ? "?" : (node instanceof io.github.soundgoodizerfan.feedback.fitting.mount.Mount mount
                    ? mount.stack().getHoverName().getString() + " / " : "") + level.getBlockState(ref.pos()).getBlock().getName().getString()
                    + " " + ref.pos().getX() + "," + ref.pos().getY() + "," + ref.pos().getZ()
                    + (color >= 0 ? " (" + net.minecraft.network.chat.Component.translatable("color.minecraft." + net.minecraft.world.item.DyeColor.byId(color).getName()).getString() + ")" : "");
            ui.text(NAME_W, y, kind, skin.dim());
            ui.clipped(NAME_W + 20, y, width - NAME_W - 16, where, skin.dim());
            y += Ui.LINE;
        }
        scroll.end(ui, y - top + 4);
    }

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        for (var row : rows)
            if (lx < NAME_W && ly >= row.getKey() && ly < row.getKey() + Ui.LINE) {
                renaming = row.getValue();
                var computer = ctx.computer();
                typed = computer == null ? "" : computer.linkNames().getOrDefault(renaming, "");
                return true;
            }
        renaming = null;
        return false;
    }

    @Override
    protected boolean typing() {
        return renaming != null || super.typing();
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        if (renaming == null)
            return false;
        switch (key) {
            case 257, 335 -> {
                if (io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload.valid(typed))
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                            new io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload(ctx.menu().getPos(), renaming, typed));
                else
                    ctx.toast(Component.translatable("gui.feedback.computer.bad_name"));
                renaming = null;
            }
            case 256 -> renaming = null;
            case 259 -> typed = typed.isEmpty() ? typed : typed.substring(0, typed.length() - 1);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean charTyped(char c, int modifiers) {
        if (renaming == null || typed.length() >= io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload.NAME_MAX
                || !(Character.isLetterOrDigit(c) || c == '_'))
            return renaming != null;
        typed += c;
        return true;
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        return scroll.scrolled(lx, ly, wheel);
    }
}
