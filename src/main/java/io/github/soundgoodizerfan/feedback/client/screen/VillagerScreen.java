// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.net.VillagerActionPayload;
import io.github.soundgoodizerfan.feedback.village.Order;
import io.github.soundgoodizerfan.feedback.village.CommissionJudge;
import io.github.soundgoodizerfan.feedback.village.VillageTuning;
import io.github.soundgoodizerfan.feedback.village.VillagerMenu;
import io.github.soundgoodizerfan.feedback.village.VillagerView;
import io.github.soundgoodizerfan.feedback.village.VillagerView.GoodView;
import io.github.soundgoodizerfan.feedback.village.VillagerView.OrderView;
import io.github.soundgoodizerfan.feedback.village.VillagerView.TermView;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.client.gui.FolderTabs;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The villager's counter: Orders (commissions to a spec, a delivery slot and the villager's
 * answer), Goods (the shop) and Standing (rank and reputation). A wandering trader shows Goods
 * alone. Everything shown comes from the {@link VillagerView} the server sends; the screen holds
 * only which row is picked and how far a list is scrolled.
 */
public class VillagerScreen extends SkinnedScreen<VillagerMenu> {

    private static final int ORDERS = 0, GOODS = 1, SELL = 2, STANDING = 3;
    private static final int ROW = 20, ROWS = 5;
    /** Left list and right detail on Orders and Sell; the shop's list is wider. */
    private static final int LIST_W = 120, DETAIL_X = 134, DETAIL_W = 158, SHOP_W = 170, SHOP_DETAIL_X = 184, SHOP_DETAIL_W = 108;
    private static final int PAD = 8, TOP = 22;

    private int tab = -1;
    private int order, good, want;
    private final GuiStyle.RowList orderList = new GuiStyle.RowList(ROW, ROW * ROWS), goodList = new GuiStyle.RowList(ROW, ROW * ROWS),
            wantList = new GuiStyle.RowList(ROW, ROW * ROWS);
    private Button deliver, buy, sell, hintBtn;
    /** Coins thrown up when a commission is accepted (panel-relative). */
    private final io.github.soundgoodizerfan.feedback.client.gui.Specks coins = new io.github.soundgoodizerfan.feedback.client.gui.Specks(48);
    private boolean hintOpen;
    private VillagerView seen = VillagerView.EMPTY;
    private long stampedAt = -1;

    public VillagerScreen(VillagerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.WOOD);
        imageWidth = VillagerMenu.WIDTH;
        imageHeight = VillagerMenu.HEIGHT;
    }

    private boolean wanderer() {
        return menu.view().wanderer();
    }

    /** The tab showing; a wandering trader has no orders or standing, so those fall back to its shop. */
    private int tabKind() {
        return wanderer() && (tab == ORDERS || tab == STANDING) ? GOODS : Math.max(tab, ORDERS);
    }

    @Override
    protected void init() {
        super.init();
        if (tab < 0)
            tab = ORDERS;
        folderTabs(List.of(new FolderTabs.Def(Component.translatable("gui.feedback.villager.orders")),
                new FolderTabs.Def(Component.translatable("gui.feedback.villager.goods")),
                new FolderTabs.Def(Component.translatable("gui.feedback.villager.sell")),
                new FolderTabs.Def(Component.translatable("gui.feedback.villager.standing"))), () -> tabKind(), i -> {
                    if (!wanderer() || i == GOODS || i == SELL) {
                        tab = i;
                        skin.cue(GuiSkin.Cue.STAGE);
                    }
                });
        deliver = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.villager.deliver"),
                b -> PacketDistributor.sendToServer(new VillagerActionPayload(menu.containerId, VillagerActionPayload.DELIVER, order,
                        order < menu.view().orders().size() ? menu.view().orders().get(order).key() : 0)),
                leftPos + DETAIL_X + 56, topPos + VillagerMenu.SLOT_Y - 1, 72, 18, null));
        hintBtn = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.villager.hint"), b -> {
            if (hintOpen) {
                hintOpen = false;
            } else if (order < menu.view().orders().size()) {
                hintOpen = true;
                PacketDistributor.sendToServer(new VillagerActionPayload(menu.containerId, VillagerActionPayload.HINT, order,
                        menu.view().orders().get(order).key()));
            }
        }, leftPos + DETAIL_X + DETAIL_W - 46, topPos + TOP + 70 - 18, 42, 14, null));
        sell = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.villager.sell_button"),
                b -> {
                    GoodView trade = trade(menu.view());
                    if (trade != null)
                        PacketDistributor.sendToServer(new VillagerActionPayload(menu.containerId, VillagerActionPayload.TRADE, trade.id(), trade.id()));
                    else if (want < menu.view().wants().size())
                        PacketDistributor.sendToServer(new VillagerActionPayload(menu.containerId, VillagerActionPayload.SELL, want,
                                menu.view().wants().get(want).id()));
                },
                leftPos + DETAIL_X + 56, topPos + VillagerMenu.SLOT_Y - 1, 72, 18, null));
        buy = addRenderableWidget(GuiStyle.primary(skin, Component.translatable("gui.feedback.villager.buy"),
                b -> {
                    List<GoodView> shop = offers(menu.view(), false);
                    if (good < shop.size())
                        PacketDistributor.sendToServer(new VillagerActionPayload(menu.containerId, VillagerActionPayload.BUY, shop.get(good).id(), shop.get(good).id()));
                },
                leftPos + SHOP_DETAIL_X + 6, topPos + VillagerMenu.SLOT_Y - 1, 96, 18, null));
    }

    @Override
    protected void containerTick() {
        coins.tick(0.22f);
        VillagerView v = menu.view();
        if (v != seen) {
            if (v.grade() != VillagerView.NONE && v.grade() >= VillagerView.SHORT) {
                stampedAt = System.currentTimeMillis();
                int g = v.grade();
                if (g == CommissionJudge.Grade.REJECTED.ordinal() || g < 0)
                    skin.cue(GuiSkin.Cue.REJECT);
                else {
                    skin.cue(GuiSkin.Cue.FINISH, null, g >= CommissionJudge.Grade.GOOD.ordinal() ? 1.15f : g <= CommissionJudge.Grade.POOR.ordinal() ? 0.88f : 1f);
                    // The deal: the counter thumps and the payment's coins fly up and fall, more for a better grade.
                    int pay = g >= CommissionJudge.Grade.GOOD.ordinal() ? 18 : g <= CommissionJudge.Grade.POOR.ordinal() ? 4 : 9;
                    impact(pay > 10 ? 1.8f : 1f);
                    coins.burst(DETAIL_X + 60, 36, pay, 1.8f, 4.2f, 0xF4D35E, 44, 2);
                }
            }
            seen = v;
            if (v.hint().isEmpty())
                hintOpen = false;
            order = Mth.clamp(order, 0, Math.max(0, v.orders().size() - 1));
            good = Mth.clamp(good, 0, Math.max(0, offers(v, false).size() - 1));
            want = Mth.clamp(want, 0, Math.max(0, v.wants().size() + offers(v, true).size() - 1));
        }
        menu.slotLive(tabKind() == ORDERS || tabKind() == SELL);
        VillagerView view = menu.view();
        boolean orders = tabKind() == ORDERS;
        deliver.visible = orders;
        hintBtn.visible = orders && order < view.orders().size() && !view.orders().get(order).terms().isEmpty();
        hintBtn.setMessage(Component.translatable(hintOpen ? "gui.feedback.villager.hint_back" : "gui.feedback.villager.hint"));
        if (!orders)
            hintOpen = false;
        deliver.active = orders && order < view.orders().size() && (view.doneMask() & (1 << order)) == 0 && !menu.delivered().isEmpty();
        sell.visible = tabKind() == SELL;
        sell.active = sell.visible && want < view.wants().size() + offers(view, true).size() && !menu.delivered().isEmpty();
        buy.visible = tabKind() == GOODS;
        List<GoodView> shop = offers(view, false);
        buy.active = good < shop.size() && shop.get(good).left() > 0;
    }

    /** The merchant's offers for one tab: those that pay emeralds for the player's items (Sell), or the rest (Goods). */
    private static List<GoodView> offers(VillagerView v, boolean buysFromPlayer) {
        return v.goods().stream().filter(o -> o.buysFromPlayer() == buysFromPlayer).toList();
    }

    /** The picked Sell row when it is an offer (they follow the day's wants), else null. */
    private GoodView trade(VillagerView v) {
        List<GoodView> trades = offers(v, true);
        int i = want - v.wants().size();
        return i >= 0 && i < trades.size() ? trades.get(i) : null;
    }

    // --- drawing ---

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        VillagerView v = menu.view();
        int x = leftPos, y = topPos;
        switch (tabKind()) {
            case ORDERS -> orders(g, v, x, y, mx, my);
            case GOODS -> goods(g, v, x, y, mx, my);
            case SELL -> sell(g, v, x, y, mx, my);
            default -> standing(g, v, x, y);
        }
        skin.inset(g, x + PAD, y + 128, imageWidth - 2 * PAD, 30);
        var lines = font.split(speech(v), imageWidth - 2 * PAD - 12);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            g.drawString(font, lines.get(i), x + PAD + 6, y + 132 + i * 11, skin.ink(), false);
        inventory(g, INV_X, VillagerMenu.INV_Y);
    }

    private static final int INV_X = VillagerMenu.INV_X;

    private void orders(GuiGraphics g, VillagerView v, int x, int y, int mx, int my) {
        skin.inset(g, x + PAD, y + TOP, LIST_W, ROW * ROWS + 2);
        GuiStyle.RowList list = orderList;
        list.size(v.orders().size());
        list.update(skin);
        list.begin(g, x + PAD + 1, y + TOP + 1, LIST_W - 2);
        for (int i = 0; i < list.drawn(); i++) {
            int idx = list.first() + i;
            OrderView o = v.orders().get(idx);
            int ry = y + TOP + 1 + i * ROW - list.offset();
            skin.row(g, x + PAD + 1, ry, LIST_W - 2, ROW, idx == order, over(mx, my, x + PAD, ry, LIST_W, ROW));
            ItemStack icon = io.github.soundgoodizerfan.feedback.village.OrderWords.icon(o.type());
            g.renderItem(icon, x + PAD + 3, ry + 2);
            boolean done = (v.doneMask() & (1 << idx)) != 0;
            g.drawString(font, fit(io.github.soundgoodizerfan.feedback.village.OrderWords.typeName(o.type(), o.head(), o.variant()), LIST_W - 28), x + PAD + 22, ry + 2, done ? skin.dim() : skin.ink(), false);
            g.drawString(font, done ? Component.translatable("gui.feedback.villager.done") : Component.translatable("gui.feedback.villager.pay", o.pay()),
                    x + PAD + 22, ry + 11, skin.dim(), false);
        }
        list.end(g);
        list.bar(g, skin, leftPos + PAD + LIST_W + 2, topPos + TOP + 1, ROW * ROWS);
        skin.inset(g, x + DETAIL_X, y + TOP, DETAIL_W, 70);
        if (v.orders().isEmpty()) {
            g.drawString(font, Component.translatable("gui.feedback.villager.no_orders"), x + DETAIL_X + 6, y + TOP + 6, skin.dim(), false);
        } else if (order < v.orders().size()) {
            OrderView o = v.orders().get(order);
            int ty = y + TOP + 5;
            g.drawString(font, fit(io.github.soundgoodizerfan.feedback.village.OrderWords.typeName(o.type(), o.head(), o.variant()), DETAIL_W - 12), x + DETAIL_X + 6, ty, skin.accent(), false);
            for (TermView t : o.terms()) {
                ty += 11;
                marquee(g, term(t), x + DETAIL_X + 6, ty, DETAIL_W - 12 - BAR_W - 4, skin.ink());
                bar(g, t, x + DETAIL_X + DETAIL_W - 6 - BAR_W, ty);
            }
            for (Order.Ask a : o.asks()) {
                ty += 11;
                marquee(g, ask(o, a), x + DETAIL_X + 6, ty, DETAIL_W - 12, skin.ink());
            }
            if (hintOpen && !v.hint().isEmpty()) {
                int hw = DETAIL_X + DETAIL_W - PAD, hh = ROW * ROWS + 2;
                skin.inset(g, x + PAD, y + TOP, hw, hh);
                int hy = y + TOP + 5;
                for (Component line : v.hint())
                    for (var part : font.split(line, hw - 12)) {
                        if (hy + 9 > y + TOP + hh - 18)
                            break;
                        g.drawString(font, part, x + PAD + 6, hy, skin.ink(), false);
                        hy += 10;
                    }
            }
        }
        skin.slot(g, x + VillagerMenu.SLOT_X, y + VillagerMenu.SLOT_Y);
    }

    private void goods(GuiGraphics g, VillagerView v, int x, int y, int mx, int my) {
        skin.inset(g, x + PAD, y + TOP, SHOP_W, ROW * ROWS + 2);
        GuiStyle.RowList list = goodList;
        List<GoodView> shop = offers(v, false);
        list.size(shop.size());
        list.update(skin);
        list.begin(g, x + PAD + 1, y + TOP + 1, SHOP_W - 2);
        for (int i = 0; i < list.drawn(); i++) {
            int idx = list.first() + i;
            GoodView gv = shop.get(idx);
            int ry = y + TOP + 1 + i * ROW - list.offset();
            skin.row(g, x + PAD + 1, ry, SHOP_W - 2, ROW, idx == good, over(mx, my, x + PAD, ry, SHOP_W, ROW));
            boolean off = gv.left() == 0;
            g.renderItem(gv.stack(), x + PAD + 3, ry + 2);
            g.renderItemDecorations(font, gv.stack(), x + PAD + 3, ry + 2);
            g.drawString(font, fit(gv.stack().getHoverName(), SHOP_W - 64), x + PAD + 22, ry + 2, off ? skin.dim() : skin.ink(), false);
            g.drawString(font, Component.translatable("gui.feedback.villager.left", gv.left()), x + PAD + 22, ry + 11, off ? skin.warn() : skin.dim(), false);
            int cx = x + PAD + SHOP_W - 22;
            if (!gv.costB().isEmpty()) {
                g.renderItem(gv.costB(), cx, ry + 2);
                g.renderItemDecorations(font, gv.costB(), cx, ry + 2);
                cx -= 18;
            }
            g.renderItem(gv.cost(), cx, ry + 2);
            g.renderItemDecorations(font, gv.cost(), cx, ry + 2);
        }
        list.end(g);
        list.bar(g, skin, leftPos + PAD + SHOP_W + 2, topPos + TOP + 1, ROW * ROWS);
        skin.inset(g, x + SHOP_DETAIL_X, y + TOP, SHOP_DETAIL_W, 70);
        if (shop.isEmpty())
            g.drawString(font, Component.translatable("gui.feedback.villager.no_goods"), x + SHOP_DETAIL_X + 6, y + TOP + 6, skin.dim(), false);
        else if (good < shop.size()) {
            GoodView gv = shop.get(good);
            g.drawString(font, Component.translatable("gui.feedback.villager.cost_line", gv.cost().getCount(), gv.cost().getHoverName()), x + SHOP_DETAIL_X + 6, y + TOP + 6, skin.ink(), false);
            int dy = 17;
            if (!gv.costB().isEmpty()) {
                g.drawString(font, Component.translatable("gui.feedback.villager.cost_line", gv.costB().getCount(), gv.costB().getHoverName()), x + SHOP_DETAIL_X + 6, y + TOP + dy, skin.ink(), false);
                dy += 11;
            }
            g.drawString(font, Component.translatable("gui.feedback.villager.left", gv.left()), x + SHOP_DETAIL_X + 6, y + TOP + dy, skin.dim(), false);
        }
    }

    private void sell(GuiGraphics g, VillagerView v, int x, int y, int mx, int my) {
        skin.inset(g, x + PAD, y + TOP, LIST_W, ROW * ROWS + 2);
        GuiStyle.RowList list = wantList;
        List<GoodView> trades = offers(v, true);
        int wants = v.wants().size();
        list.size(wants + trades.size());
        list.update(skin);
        list.begin(g, x + PAD + 1, y + TOP + 1, LIST_W - 2);
        for (int i = 0; i < list.drawn(); i++) {
            int idx = list.first() + i;
            int ry = y + TOP + 1 + i * ROW - list.offset();
            skin.row(g, x + PAD + 1, ry, LIST_W - 2, ROW, idx == want, over(mx, my, x + PAD, ry, LIST_W, ROW));
            if (idx >= wants) {
                GoodView t = trades.get(idx - wants);
                g.renderItem(t.cost(), x + PAD + 3, ry + 2);
                g.renderItemDecorations(font, t.cost(), x + PAD + 3, ry + 2);
                g.drawString(font, fit(t.cost().getHoverName(), LIST_W - 28), x + PAD + 22, ry + 2, t.left() == 0 ? skin.dim() : skin.ink(), false);
                g.drawString(font, Component.translatable("gui.feedback.villager.trade_line", t.stack().getCount(), t.left()), x + PAD + 22, ry + 11, skin.dim(), false);
                continue;
            }
            VillagerView.WantView w = v.wants().get(idx);
            g.renderItem(w.icon(), x + PAD + 3, ry + 2);
            Component name = w.food() ? Component.translatable("village.feedback.want.food") : w.icon().getHoverName();
            g.drawString(font, fit(name, LIST_W - 28), x + PAD + 22, ry + 2, w.left() == 0 ? skin.dim() : skin.ink(), false);
            g.drawString(font, Component.translatable("gui.feedback.villager.want_line", w.price(), w.left()), x + PAD + 22, ry + 11, skin.dim(), false);
        }
        list.end(g);
        list.bar(g, skin, leftPos + PAD + LIST_W + 2, topPos + TOP + 1, ROW * ROWS);
        skin.inset(g, x + DETAIL_X, y + TOP, DETAIL_W, 70);
        g.drawString(font, Component.translatable(wants + trades.size() == 0 ? "gui.feedback.villager.no_wants" : "gui.feedback.villager.sell_hint"),
                x + DETAIL_X + 6, y + TOP + 6, skin.dim(), false);
        GoodView t = trade(v);
        if (t != null) {
            int ty = y + TOP + 17;
            for (ItemStack cost : List.of(t.cost(), t.costB()))
                if (!cost.isEmpty()) {
                    g.drawString(font, fit(Component.translatable("gui.feedback.villager.give_line", cost.getCount(), cost.getHoverName()), DETAIL_W - 12), x + DETAIL_X + 6, ty, skin.ink(), false);
                    ty += 11;
                }
            g.drawString(font, Component.translatable("gui.feedback.villager.pay", t.stack().getCount()), x + DETAIL_X + 6, ty, skin.ink(), false);
            g.drawString(font, Component.translatable("gui.feedback.villager.left", t.left()), x + DETAIL_X + 6, ty + 11, skin.dim(), false);
        }
        skin.slot(g, x + VillagerMenu.SLOT_X, y + VillagerMenu.SLOT_Y);
    }

    private void standing(GuiGraphics g, VillagerView v, int x, int y) {
        skin.inset(g, x + PAD, y + TOP, imageWidth - 2 * PAD, ROW * ROWS + 2);
        int tx = x + PAD + 8, ty = y + TOP + 8;
        g.drawString(font, Component.translatable("merchant.level." + Mth.clamp(v.level(), 1, 5)), tx, ty, skin.accent(), false);
        if (v.xpMax() > 0) {
            skin.bar(g, tx, ty + 14, 120, 6, Mth.clamp(v.xp() / (float) v.xpMax(), 0f, 1f), -1f);
            g.drawString(font, Component.translatable("gui.feedback.villager.rank_hint"), tx, ty + 24, skin.dim(), false);
        }
        boolean personal = v.hearts() != VillagerView.NO_HEARTS;
        // The left side is the professional standing; the villager's own hearts are shown beside it and lift what they do for you.
        int standing = personal ? v.standing() - VillageTuning.heartsStanding(v.hearts()) : v.standing();
        int tier = tierOf(standing);
        g.drawString(font, standing < 0 ? Component.translatable("village.feedback.standing.wary")
                : Component.translatable("village.feedback.standing." + tier), tx, ty + 42, skin.ink(), false);
        float next = tier < VillageTuning.STANDING_TIERS.length ? VillageTuning.STANDING_TIERS[tier] : 0;
        float base = tier == 0 ? 0 : VillageTuning.STANDING_TIERS[tier - 1];
        skin.bar(g, tx, ty + 56, 120, 6, next == 0 ? 1f : Mth.clamp((standing - base) / (next - base), 0f, 1f), -1f);
        if (!personal)
            return;
        int rx = tx + 140;
        g.drawString(font, Component.translatable("gui.feedback.villager.personal"), rx, ty, skin.accent(), false);
        int h = v.hearts();
        g.drawString(font, Component.translatable("village.feedback.heart." + (h < 0 ? "wary" : h < 20 ? "0" : h < 50 ? "1" : h < 100 ? "2" : "3")),
                rx, ty + 14, skin.ink(), false);
        skin.bar(g, rx, ty + 28, 100, 6, Mth.clamp(h / (float) VillageTuning.HEARTS_FULL, 0f, 1f), -1f);
        int treated = tierOf(v.standing());
        if (treated > tier)
            g.drawString(font, Component.translatable("gui.feedback.villager.treats", Component.translatable("village.feedback.standing." + treated)),
                    rx, ty + 42, skin.dim(), false);
    }

    private static int tierOf(int standing) {
        int tier = 0;
        for (int t : VillageTuning.STANDING_TIERS)
            if (standing >= t)
                tier++;
        return tier;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, skin.ink(), false);
        coins.draw(g, net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        VillagerView v = menu.view();
        if (stampedAt >= 0 && v.grade() >= 0) {
            CommissionJudge.Grade grade = CommissionJudge.Grade.values()[v.grade()];
            GuiStyle.stamp(g, Component.translatable("village.feedback.grade." + grade.name().toLowerCase(Locale.ROOT)),
                    leftPos + DETAIL_X + 100, topPos + 62, System.currentTimeMillis() - stampedAt,
                    grade == CommissionJudge.Grade.REJECTED || grade == CommissionJudge.Grade.POOR ? 0xC83C32 : 0x2E7D32);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        super.renderTooltip(g, mx, my);
        VillagerView v = menu.view();
        if (tabKind() == ORDERS && !hintOpen && order < v.orders().size()) {
            var terms = v.orders().get(order).terms();
            for (int i = 0; i < terms.size(); i++)
                if (over(mx, my, leftPos + DETAIL_X + 4, topPos + TOP + 5 + 11 * (i + 1) - 1, DETAIL_W - 8, 11)) {
                    TermView t = terms.get(i);
                    String name = t.fig().name().toLowerCase(Locale.ROOT);
                    g.renderComponentTooltip(font, List.of(Component.translatable("modular.feedback.fig." + name),
                            Component.translatable("modular.feedback.fig." + name + ".tip").withStyle(net.minecraft.ChatFormatting.GRAY),
                            Component.translatable("village.feedback.bar_tip").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)), mx, my);
                    break;
                }
        }
        if (tabKind() == GOODS)
        {
            int gi = goodList.rowAt(my, topPos + TOP + 1);
            if (gi >= 0 && mx >= leftPos + PAD && mx < leftPos + PAD + SHOP_W)
                g.renderTooltip(font, offers(v, false).get(gi).stack(), mx, my);
        }
    }

    // --- words ---

    private static Component term(TermView t) {
        String fig = t.fig().name().toLowerCase(Locale.ROOT);
        Component word = Component.translatable("village.feedback.term." + fig + "." + t.band());
        return Component.translatable("village.feedback.line", Component.translatable("village.feedback.noun." + fig),
                t.must() ? Component.translatable("village.feedback.must." + (t.above() ? "above" : "below"), word) : word);
    }

    /** "blade: bronze" or "blade: any metal": the part by the type's own name for it, then the material or its class. */
    private static Component ask(OrderView o, Order.Ask a) {
        var role = a.role();
        Component what = a.material() != null
                ? io.github.soundgoodizerfan.feedback.process.Material.name(a.material())
                : Component.translatable("village.feedback.ask.class", Component.translatable("feedback.jei.kind." + a.kind().name().toLowerCase(Locale.ROOT)).getString().toLowerCase(Locale.ROOT));
        return Component.translatable("village.feedback.ask", role, what);
    }

    private static final int BAR_W = 28;

    /** Where the term sits in the usual range, as four cells: a band fills its one cell, a must fills the cells it allows. */
    private void bar(GuiGraphics g, TermView t, int bx, int by) {
        for (int c = 0; c < 4; c++) {
            boolean on = t.must() ? (t.above() ? c >= t.band() : c <= t.band()) : c == t.band();
            g.fill(bx + c * 7, by + 2, bx + c * 7 + 6, by + 7, on ? skin.accent() : skin.dim());
        }
    }

    private Component speech(VillagerView v) {
        int grade = v.grade();
        if (grade == VillagerView.WRONG)
            return Component.translatable("village.feedback.speech.wrong");
        if (grade == VillagerView.SOLD)
            return Component.translatable("village.feedback.speech.sold");
        if (grade == VillagerView.NOT_WANTED)
            return Component.translatable("village.feedback.speech.not_wanted");
        if (grade == VillagerView.FULL)
            return Component.translatable("village.feedback.speech.full");
        if (grade == VillagerView.SHORT)
            return Component.translatable("village.feedback.speech.short");
        if (grade == VillagerView.SALE)
            return Component.translatable("village.feedback.speech.sale", v.paid());
        if (grade == VillagerView.POOR_PURSE)
            return Component.translatable("village.feedback.speech.purse");
        if (grade < 0)
            return Component.translatable("village.feedback.speech.greet");
        Component said = Component.translatable("village.feedback.speech." + CommissionJudge.Grade.values()[grade].name().toLowerCase(Locale.ROOT));
        if (v.fig() >= Fig.values().length) {
            var o = order < v.orders().size() ? v.orders().get(order) : null;
            int i = v.fig() - Fig.values().length;
            if (o != null && i < o.asks().size()) {
                var role = o.asks().get(i).role();
                said = Component.empty().append(said).append(" ").append(Component.translatable("village.feedback.complaint.part",
                        role));
            }
        } else if (v.fig() >= 0) {
            Fig f = Fig.values()[v.fig()];
            said = Component.empty().append(said).append(" ").append(Component.translatable(
                    "village.feedback.complaint." + (v.high() ? "high" : "low"),
                    Component.translatable("village.feedback.noun." + f.name().toLowerCase(Locale.ROOT))));
        }
        return v.paid() > 0 ? Component.empty().append(said).append(" ").append(Component.translatable("gui.feedback.villager.paid", v.paid())) : said;
    }

    private void marquee(GuiGraphics g, Component text, int x, int y, int width, int color) {
        GuiStyle.marquee(g, font, text, x, y, width, color);
    }

    private Component fit(Component text, int width) {
        String s = text.getString();
        return Component.literal(font.width(s) <= width ? s : font.plainSubstrByWidth(s, width - font.width("...")) + "...");
    }

    // --- input ---

    private static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (settled() && button == 0) {
            VillagerView v = menu.view();
            int top = topPos + TOP + 1;
            if (tabKind() == SELL && mx >= leftPos + PAD && mx < leftPos + PAD + LIST_W && wantList.rowAt(my, top) >= 0) {
                want = wantList.rowAt(my, top);
                skin.cue(GuiSkin.Cue.SEAT);
                return true;
            }
            if (tabKind() == ORDERS && mx >= leftPos + PAD && mx < leftPos + PAD + LIST_W && orderList.rowAt(my, top) >= 0) {
                order = orderList.rowAt(my, top);
                hintOpen = false;
                skin.cue(GuiSkin.Cue.SEAT);
                return true;
            }
            if (tabKind() == GOODS && mx >= leftPos + PAD && mx < leftPos + PAD + SHOP_W && goodList.rowAt(my, top) >= 0) {
                good = goodList.rowAt(my, top);
                skin.cue(GuiSkin.Cue.SEAT);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (settled()) {
            VillagerView v = menu.view();
            if (tabKind() == SELL && over((int) mx, (int) my, leftPos + PAD, topPos + TOP, LIST_W, ROW * ROWS)) {
                wantList.wheel(sy);
                return true;
            }
            if (tabKind() == ORDERS && over((int) mx, (int) my, leftPos + PAD, topPos + TOP, LIST_W, ROW * ROWS)) {
                orderList.wheel(sy);
                return true;
            }
            if (tabKind() == GOODS && over((int) mx, (int) my, leftPos + PAD, topPos + TOP, SHOP_W, ROW * ROWS)) {
                goodList.wheel(sy);
                return true;
            }
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
