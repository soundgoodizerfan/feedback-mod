// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.research.ResearchTableMenu;
import io.github.soundgoodizerfan.feedback.modular.research.Researching;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Research Table as an open book. The left page is a list of what can be researched, in a skin of its own (the console's for treatises, the
 * mystic's for attunements) with a tab for each, spinning icons and the wheel to scroll. The right page is the picked one's: its name, what the book
 * is said to hold (a line of what is in it, then a silly line of what it has been used for), what it asks for, then the slots the research is
 * done on (a blank and a specimen for a treatise; an offering and a reagent potion for an attunement) and the button. Inventory underneath.
 */
public class ResearchTableScreen extends SkinnedScreen<ResearchTableMenu> {

    private static final GuiSkin TREATISES = GuiSkin.CONSOLE, ATTUNEMENTS = GuiSkin.MYSTIC, APPS = GuiSkin.TERMINAL;
    private static final int LIST_X = 10, LIST_Y = 28, LIST_W = 136, LIST_H = 142, ROW = 26, TAB_Y = 10, TAB_W = 50, TAB_GAP = 2, PAGE_X = ResearchTableMenu.PAGE_X, PAGE_W = 138;

    private int tabMode = -1, descIndex = -1, descMode = -1;
    private final GuiStyle.RowList list = new GuiStyle.RowList(ROW, LIST_H - 4);
    private List<FormattedCharSequence> nameLines = List.of(), blurbLines = List.of(), hintLines = List.of();
    private Component labelA = Component.empty(), labelB = Component.empty(), labelC = Component.empty();
    private ItemStack[] icons;
    private ItemStack book;
    private Button treatises, attunements, apps;
    private ItemStack[] appIcons;

    public ResearchTableScreen(ResearchTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.WOOD);
        imageWidth = ResearchTableMenu.W;
        imageHeight = ResearchTableMenu.H;
        titleLabelX = 4000;
        inventoryLabelX = ResearchTableMenu.INV_X;
        inventoryLabelY = ResearchTableMenu.INV_Y - 11;
    }

    private GuiSkin listSkin() {
        return menu.mode() == 1 ? ATTUNEMENTS : menu.mode() == 2 ? APPS : TREATISES;
    }

    @Override
    protected void init() {
        super.init();
        tabs();
        addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.research_table.research"),
                b -> press(ResearchTableMenu.BTN_RESEARCH), leftPos + PAGE_X + 4, topPos + 191, 70, 16, null));
    }

    /** The two tabs, the picked one drawn as the primary (lit) button; rebuilt when the pick changes. */
    private void tabs() {
        if (treatises != null)
            removeWidget(treatises);
        if (attunements != null)
            removeWidget(attunements);
        if (apps != null)
            removeWidget(apps);
        tabMode = menu.mode();
        var a = Component.translatable("gui.feedback.research_table.tab.treatises");
        var b = Component.translatable("gui.feedback.research_table.tab.attunements");
        var c = Component.translatable("gui.feedback.research_table.tab.apps");
        int x1 = leftPos + LIST_X, x2 = x1 + TAB_W + TAB_GAP, x3 = x2 + TAB_W + TAB_GAP, w3 = LIST_W - 2 * (TAB_W + TAB_GAP);
        treatises = addRenderableWidget(tabMode == 0
                ? GuiStyle.primary(TREATISES, a, x -> press(ResearchTableMenu.BTN_TREATISES), x1, topPos + TAB_Y, TAB_W, 14, null)
                : GuiStyle.button(TREATISES, a, x -> press(ResearchTableMenu.BTN_TREATISES), x1, topPos + TAB_Y, TAB_W, 14));
        attunements = addRenderableWidget(tabMode == 1
                ? GuiStyle.primary(ATTUNEMENTS, b, x -> press(ResearchTableMenu.BTN_ATTUNEMENTS), x2, topPos + TAB_Y, TAB_W, 14, null)
                : GuiStyle.button(ATTUNEMENTS, b, x -> press(ResearchTableMenu.BTN_ATTUNEMENTS), x2, topPos + TAB_Y, TAB_W, 14));
        apps = addRenderableWidget(tabMode == 2
                ? GuiStyle.primary(APPS, c, x -> press(ResearchTableMenu.BTN_APPS), x3, topPos + TAB_Y, w3, 14, null)
                : GuiStyle.button(APPS, c, x -> press(ResearchTableMenu.BTN_APPS), x3, topPos + TAB_Y, w3, 14));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (tabMode != menu.mode())
            tabs();
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        if (id == ResearchTableMenu.BTN_TREATISES || id == ResearchTableMenu.BTN_ATTUNEMENTS || id == ResearchTableMenu.BTN_APPS) {
            list.snapTo(0);
            descIndex = -1;
        }
    }

    /** The names listed now, in the order the menu indexes them. */
    private List<Component> names() {
        List<Component> out = new ArrayList<>();
        if (menu.mode() == 0) {
            for (int[] v : Researching.volumes())
                out.add(Component.translatable(School.values()[v[0]].itemKey(v[1])));
        } else if (menu.mode() == 2) {
            for (String app : ComputerApps.DISK_APPS)
                out.add(Component.translatable("item.feedback.app." + app));
        } else
            for (var e : Researching.effects())
                out.add(Component.translatable("attunement.feedback." + e.id().getPath()));
        return out;
    }

    /** The icon of the {@code i}-th entry: a volume's treatise, or a book for an attunement. */
    private ItemStack icon(int i) {
        if (menu.mode() == 2) {
            if (appIcons == null) {
                appIcons = new ItemStack[ComputerApps.DISK_APPS.size()];
                for (int k = 0; k < appIcons.length; k++)
                    appIcons[k] = ComputerApps.disk(ComputerApps.DISK_APPS.get(k));
            }
            return appIcons[i];
        }
        if (menu.mode() == 1) {
            if (book == null)
                book = new ItemStack(Items.ENCHANTED_BOOK);
            return book;
        }
        if (icons == null) {
            List<int[]> all = Researching.volumes();
            icons = new ItemStack[all.size()];
            for (int k = 0; k < icons.length; k++)
                icons[k] = new ItemStack(BuiltInRegistries.ITEM.get(Feedback.id(School.values()[all.get(k)[0]].itemId(all.get(k)[1]))));
        }
        return icons[i];
    }

    /** The right page's words for the picked entry, wrapped once per pick. */
    private void refreshPage(List<Component> names) {
        if (descIndex == menu.index() && descMode == menu.mode())
            return;
        descIndex = menu.index();
        descMode = menu.mode();
        Font f = font;
        nameLines = names.isEmpty() ? List.of() : f.split(Component.empty().append(names.get(Mth.clamp(menu.index(), 0, names.size() - 1))).withStyle(net.minecraft.ChatFormatting.BOLD), PAGE_W);
        blurbLines = f.split(blurb(), PAGE_W);
        hintLines = f.split(hint(), PAGE_W);
        labelA = Component.translatable(menu.mode() == 1 ? "gui.feedback.research_table.offering" : menu.mode() == 2 ? "gui.feedback.research_table.disk" : "gui.feedback.research_table.blank");
        labelB = Component.translatable(menu.mode() == 1 ? "gui.feedback.research_table.reagent" : "gui.feedback.research_table.subject");
        labelC = Component.translatable("gui.feedback.research_table.blank");
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        // the spine
        g.fill(leftPos + 150, topPos + 8, leftPos + 152, topPos + 190, 0x66000000);
        GuiSkin ls = listSkin();
        ls.panel(g, leftPos + LIST_X, topPos + LIST_Y, LIST_W, LIST_H);
        List<Component> names = names();
        refreshPage(names);
        list.size(names.size());
        list.update(ls);
        list.begin(g, leftPos + LIST_X + 3, topPos + LIST_Y + 2, LIST_W - 12);
        for (int k = 0; k < list.drawn(); k++) {
            int i = list.first() + k;
            boolean picked = i == menu.index();
            int x = leftPos + LIST_X + 3, y = topPos + LIST_Y + 2 + k * ROW - list.offset();
            boolean hover = mx >= x && mx < x + LIST_W - 12 && my >= y && my < y + ROW;
            ls.row(g, x, y, LIST_W - 12, ROW - 2, picked, hover);
            ls.slot(g, x + 3, y + 3);
            GuiStyle.spinItem(g, icon(i), x + 11, y + 11, 1f, picked || hover);
            String label = names.get(i).getString().replace(" Treatise", "");
            int avail = LIST_W - 46, over = font.width(label) - avail;
            int shift = 0;
            if (over > 0) {
                // marquee: dwell at each end, glide between, ping-pong
                double t = (net.minecraft.Util.getMillis() % (long) (over * 40 + 2400)) / (double) (over * 40 + 2400);
                double ph = t < 0.5 ? t * 2 : 2 - t * 2;
                shift = (int) (Mth.clamp((ph - 0.15) / 0.7, 0, 1) * over);
            }
            g.enableScissor(x + 26, y, x + 26 + avail, y + ROW);
            g.drawString(font, label, x + 26 - shift, y + 9, picked ? ls.accent() | 0xFF000000 : ls.ink(), false);
            g.disableScissor();
        }
        list.end(g);
        list.bar(g, ls, leftPos + LIST_X + LIST_W - 8, topPos + LIST_Y + 2, LIST_H - 4);
        skin.slot(g, leftPos + ResearchTableMenu.BLANK_X, topPos + ResearchTableMenu.SLOT_Y);
        if (menu.mode() != 0)
            skin.slot(g, leftPos + ResearchTableMenu.SECOND_X, topPos + ResearchTableMenu.SLOT_Y);
        if (menu.mode() == 1)
            skin.slot(g, leftPos + ResearchTableMenu.RITE_X, topPos + ResearchTableMenu.SLOT_Y);
        inventory(g, ResearchTableMenu.INV_X, ResearchTableMenu.INV_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        super.renderLabels(g, mx, my);
        int y = 12;
        for (FormattedCharSequence line : nameLines) {
            g.drawString(font, line, PAGE_X + 4, y, listSkin().accent() | 0xFF000000, false);
            y += 10;
        }
        y += 4;
        for (FormattedCharSequence line : blurbLines) {
            g.drawString(font, line, PAGE_X + 4, y, skin.ink(), false);
            y += 10;
        }
        y += 4;
        for (FormattedCharSequence line : hintLines) {
            g.drawString(font, line, PAGE_X + 4, y, skin.dim(), false);
            y += 10;
        }
        g.drawString(font, labelA, ResearchTableMenu.BLANK_X, ResearchTableMenu.SLOT_Y - 10, skin.dim(), false);
        if (menu.mode() != 0)
            g.drawString(font, labelB, ResearchTableMenu.SECOND_X, ResearchTableMenu.SLOT_Y - 10, skin.dim(), false);
        if (menu.mode() == 1)
            g.drawString(font, labelC, ResearchTableMenu.RITE_X, ResearchTableMenu.SLOT_Y - 10, skin.dim(), false);
        int n = menu.note();
        if (n > 0) {
            boolean good = n == ResearchTableMenu.NOTE_WRITTEN || n == ResearchTableMenu.NOTE_LEARNED || n == ResearchTableMenu.NOTE_APP_WRITTEN;
            int ny = LIST_Y + LIST_H + 6;
            for (FormattedCharSequence line : font.split(Component.translatable("gui.feedback.research_table.note." + n), LIST_W)) {
                g.drawString(font, line, LIST_X, ny, (good ? skin.accent() : skin.warn()) | 0xFF000000, false);
                ny += 10;
            }
        }
    }

    /** Flavour: what the book is said to hold, then a silly line of what it has been used for. */
    private Component blurb() {
        if (menu.mode() == 2)
            return Component.translatable("gui.feedback.research_table.blurb.app." + Researching.app(menu.index()));
        if (menu.mode() == 1) {
            var list = Researching.effects();
            if (list.isEmpty())
                return Component.translatable("gui.feedback.research_table.nothing");
            return Component.translatable("gui.feedback.research_table.blurb.attuned." + list.get(Math.floorMod(menu.index(), list.size())).id().getPath());
        }
        int[] v = Researching.volume(menu.index());
        return Component.translatable("gui.feedback.research_table.blurb." + School.values()[v[0]].id() + "_" + v[1]);
    }

    /** What the research asks for. */
    private Component hint() {
        if (menu.mode() == 2)
            return Component.translatable("gui.feedback.research_table.hint.app");
        if (menu.mode() == 1) {
            var list = Researching.effects();
            if (list.isEmpty())
                return Component.empty();
            Attunements.Effect e = list.get(Math.floorMod(menu.index(), list.size()));
            String grade = e.target() < 0.35f ? "modest" : e.target() < 0.65f ? "good" : e.target() < 0.85f ? "fine" : "exceptional";
            Component line = Component.translatable("gui.feedback.research_table.hint.offer", Component.translatable("gui.feedback.research_table.grade." + grade),
                    Component.translatable("gui.feedback.research_table.property." + e.offering().orElse("hardness")));
            Attunements.Effect written = Researching.variant(e, menu.offering());
            if (written != e)
                return Component.translatable("gui.feedback.research_table.hint.variant", Component.translatable("attunement.feedback." + written.id().getPath()));
            if (Attunements.known().values().stream().anyMatch(v -> v.variantOf().filter(e.id()::equals).isPresent()))
                line = Component.empty().append(line).append(" ").append(Component.translatable("gui.feedback.research_table.hint.variants"));
            return e.reagent().isEmpty() ? line : Component.empty().append(line).append(" ").append(Component.translatable("gui.feedback.research_table.hint.reagent"));
        }
        int[] v = Researching.volume(menu.index());
        var school = School.values()[v[0]];
        if (v[1] <= 1)
            return Component.translatable("gui.feedback.research_table.hint.plain");
        return Component.translatable("gui.feedback.research_table.hint.built", Component.translatable(school.itemKey(v[1] - 1)));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (settled() && !closing() && button == 0 && mx >= leftPos + LIST_X && mx < leftPos + LIST_X + LIST_W - 8) {
            int row = list.rowAt(my, topPos + LIST_Y + 2);
            if (row >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ResearchTableMenu.BTN_PICK + row);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(listSkin().click(), 1f));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx >= leftPos + LIST_X && mx < leftPos + LIST_X + LIST_W && my >= topPos + LIST_Y && my < topPos + LIST_Y + LIST_H) {
            list.wheel(dy);
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }
}
