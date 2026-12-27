// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.net.StandInputPayload;
import io.github.soundgoodizerfan.feedback.net.StandStatePayload;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandMenu;
import io.github.soundgoodizerfan.feedback.potion.PotionBrew;
import io.github.soundgoodizerfan.feedback.potion.PotionEffects;
import io.github.soundgoodizerfan.feedback.potion.PotionTuning;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The brewing stand: a parchment map over an alchemist's bench ({@link BrewBench}, {@link MortarBowl}), with the slots on the page beside it.
 * The map is the subject of the screen and scrolls under the flask, which stands for the brew: its liquid is the potency left, its numeral the
 * level it would come out at now. Every effect is a flask outline of the same size to be covered by it; one never made is a faint ink mark that
 * sharpens as the flask, or a previewed path, comes near.
 * <p>
 * A plant's path is drawn from the same arithmetic the server uses ({@link PotionBrew}): solid dashes to a cross for the plant as it is, then
 * hollow ones for what grinding (or a hotter pot) would add to the same curve. Pale is a preview, dark is in the pot.
 * <p>
 * Nothing is graded here: the stand is live on the server, this screen sends a pace and a choice and draws what comes back. Map colours are the
 * map's own, not the skin's. The layout is a homage to Potion Craft; what was taken and rejected is on {@link BrewBench}.
 */
public class StandScreen extends SkinnedScreen<BrewingStandMenu> {

    /** The map's viewport and the page beside it, relative to the panel. */
    private static final int MX = 14, MY = 14, MW = 244, MH = 160, PAGE = 273, PAGE_W = 161, PLAQUE_Y = 92, PLAQUE_H = 68, SEND_EVERY = 4, TRAIL = 96, CURVE_N = 40;
    /**
     * The zoom steps: the flask's belly radius on screen at each, its picture's height, the rows of that its neck takes, and its effect icon's size in
     * halves. Each step has a picture drawn for it, so a flask is never stretched. A picture's cells: liquid to tint, corked glass, ink, the player's own glass.
     */
    private static final int[] RADII = {5, 7, 11, 16, 22}, TALL = {17, 23, 35, 50, 68}, NECKS = {4, 5, 6, 8, 11}, ICONS = {0, 1, 2, 2, 4};
    private static final int HOME_STEP = 2, LIQUID_CELL = 0, GLASS_CELL = 1, INK_CELL = 2, OWN_CELL = 3;
    private static final ResourceLocation[] FLASKS = new ResourceLocation[RADII.length];
    /** Map units from the flask at which an unmade effect's mark is sharp, and at which it is faintest. */
    private static final float SHARP = 0.12f, FAINT = 0.5f;
    private static final int PARCHMENT = 0xFFD9C7A0, EDGE = 0x24402810, SPECK = 0x30402810, RING = 0x30503820, FOG = 0x58A48E64, TRAIL_INK = 0x90402818, INK = 0xFF3A2414, PALE = 0xD0885020,
            PRECIPITATE = 0x40503020, SCORCH = 0x38502010, SCORCH_HOT = 0x60C8641E, CHAR = 0xFF4A2A18, EMBER = 0xFFFFA030, BONE = 0xFFF0E4C8, VORTEX = 0xFF3A6A98, VORTEX_COLD = 0x603A6A98,
            MARK = 0xFF70281C, LIQUID = 0xFF58B8E8, LIQUID_SPENT = 0xFFA83828, ROLLER = 0xFF7A5634, ROLLER_LIGHT = 0xFFA47C4C, ROLLER_DARK = 0xFF4A321C;
    private static final int[] SPECKS = new int[150];

    static {
        Random random = new Random(7);
        for (int i = 0; i < SPECKS.length; i++)
            SPECKS[i] = random.nextInt(MW * MH);
        for (int i = 0; i < RADII.length; i++)
            FLASKS[i] = Feedback.id("textures/gui/brew_bench/flask_" + RADII[i] + ".png");
    }

    /** The last state the server sent, for a screen that opens just after it arrives. */
    private static StandStatePayload last;

    private StandStatePayload s;
    private TextureAtlasSprite[] sprites = new TextureAtlasSprite[0];
    private Component[] names = new Component[0];
    private int[] colours = new int[0];
    private Component heading = Component.empty();
    private List<FormattedCharSequence> reason = List.of(), bowlHint = List.of();
    private boolean dirty = true;
    private final float[] trail = new float[TRAIL * 2];
    private int trailCount, trailHead;
    private double camX, camY;
    private int step = HOME_STEP;
    private boolean panning, follow = true;
    /** The flask as drawn: it glides between the server's updates. */
    private float flaskX, flaskY, swirl;
    private long lastNanos;
    /** What is previewed: each plant in the grinding bowl, then the hovered or carried one. */
    private final Preview[] previews = new Preview[BrewingStandMenu.MORTAR_SLOTS + 1];
    private final float[] tmp = new float[2];
    private final int[] curveX = new int[CURVE_N + 1], curveY = new int[CURVE_N + 1];
    private int ticks, sound, mouseX, mouseY, seenIngredients, splashWait, shakeUntil;
    private float seenPotency, poured;
    private final MortarBowl bowl;
    private final BrewBench bench = new BrewBench();
    private boolean bowlClosed;

    /** The curve a plant would add now, and the same curve at its longest (ground fine, in a hot pot). */
    private record Preview(PotionBrew.Segment now, PotionBrew.Segment full) {}

    public StandScreen(BrewingStandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiSkin.WOOD);
        imageWidth = BrewingStandMenu.W;
        imageHeight = BrewingStandMenu.H;
        titleLabelX = PAGE;
        titleLabelY = 8;
        inventoryLabelX = BrewingStandMenu.INV_X;
        inventoryLabelY = BrewingStandMenu.INV_Y - 11;
        bowl = new MortarBowl(menu);
        s = last != null && last.pos().equals(menu.pos()) ? last : new StandStatePayload(menu.pos(), 0f, 0f, -1, 1f, 20f, 0, 0, 0, 225f, 1f, "", List.of(), List.of(), new long[0]);
        camX = flaskX = s.x();
        camY = flaskY = s.y();
        seenIngredients = s.ingredients();
        seenPotency = s.potency();
    }

    /** The server's word: update the stand's screen if it is open, and keep it for one about to open. */
    public static void state(StandStatePayload payload) {
        last = payload;
        if (Minecraft.getInstance().screen instanceof StandScreen screen && screen.menu.pos().equals(payload.pos())) {
            screen.s = payload;
            screen.dirty = true;
        }
    }

    @Override
    protected void init() {
        super.init();
        bowlHint = font.split(Component.translatable("gui.feedback.mortar.hint"), 150);
        bowl.layout(leftPos, topPos);
        bench.layout(leftPos, topPos);
        addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.stand.tip"), b -> send(StandInputPayload.TIP), leftPos + 334, topPos + 67, 48, 14))
                .setTooltip(Tooltip.create(Component.translatable("gui.feedback.stand.tip.hint")));
        addRenderableWidget(GuiStyle.button(skin, Component.translatable("gui.feedback.stand.bottle"), b -> send(StandInputPayload.BOTTLE), leftPos + 386, topPos + 67, 48, 14))
                .setTooltip(Tooltip.create(Component.translatable("gui.feedback.stand.bottle.hint")));
    }

    private void send(int action) {
        PacketDistributor.sendToServer(new StandInputPayload(menu.pos(), Math.round(bench.pace() * 100f), action));
    }

    // ---- what the state says -------------------------------------------------------------------------------------------------------------------------

    /** Rebuild what depends on the server's state: the plaque's words, and the sprites and names of the nodes made. */
    private void rebuild() {
        dirty = false;
        List<StandStatePayload.Mark> marks = s.marks();
        sprites = new TextureAtlasSprite[marks.size()];
        names = new Component[marks.size()];
        colours = new int[marks.size()];
        for (int i = 0; i < sprites.length; i++) {
            ResourceLocation id = marks.get(i).kind() == 3 ? ResourceLocation.tryParse(marks.get(i).label()) : null;
            if (id == null)
                continue;
            var holder = BuiltInRegistries.MOB_EFFECT.getHolder(id);
            if (holder.isPresent()) {
                sprites[i] = Minecraft.getInstance().getMobEffectTextures().get(holder.get());
                names[i] = holder.get().value().getDisplayName();
                colours[i] = holder.get().value().getColor();
            } else if (id.getNamespace().equals(Feedback.MOD_ID)) {
                // A special no MobEffect holds (Fire, Explosion): its name is the lang key, its icon the item that stands for it.
                var stand = id.equals(PotionEffects.IGNITE) ? Items.FIRE_CHARGE : id.equals(PotionEffects.EXPLOSION) ? Items.TNT : null;
                if (stand != null) {
                    sprites[i] = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(stand).getParticleIcon();
                    names[i] = Component.translatable("effect." + id.getNamespace() + "." + id.getPath());
                    colours[i] = stand == Items.TNT ? 0xC8B8A0 : 0xE8882C;
                }
            }
        }
        boolean empty = s.ingredients() == 0, cold = s.temperature() < PotionTuning.COOK_TU;
        if (s.level() >= 0) {
            Component name = landed();
            heading = Component.translatable("gui.feedback.stand.levelled", name == null ? Component.translatable("gui.feedback.stand.unknown") : name, numeral());
        } else
            heading = Component.translatable(empty ? "gui.feedback.stand.quiet" : "gui.feedback.stand.unfinished");
        // One line of why, the first that holds: what stands between the player and a potion.
        String why = s.water() <= 0 ? s.last().isEmpty() ? "feedback.stand.dry" : s.last() : cold ? "gui.feedback.stand.why.cold" : empty ? "gui.feedback.stand.why.empty"
                : s.level() >= 0 ? strongest() ? "gui.feedback.stand.why.strongest" : "gui.feedback.stand.why.ready" : s.stirred() < s.ingredients() ? "gui.feedback.stand.why.stir" : "gui.feedback.stand.why.more";
        reason = font.split(Component.translatable(why), PAGE_W - 12);
    }

    private Component numeral() {
        return Component.translatable("enchantment.level." + (s.level() + 1));
    }

    /** Whether the brew is at the highest level the effect it is on can give. */
    private boolean strongest() {
        return s.marks().stream().filter(m -> m.kind() == 6).min(java.util.Comparator.comparingDouble(m -> Math.hypot(m.x() - s.x(), m.y() - s.y())))
                .map(m -> s.level() >= m.b()).orElse(false);
    }

    /** The name of the effect the flask is on, or null if the player has never made it. */
    private Component landed() {
        Component name = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < s.marks().size() && i < names.length; i++) {
            StandStatePayload.Mark m = s.marks().get(i);
            double d = Math.hypot(m.x() - s.x(), m.y() - s.y());
            if ((m.kind() == 3 || m.kind() == 6 && m.a() == 0f) && d < best) {
                best = d;
                name = names[i];
            }
        }
        return name;
    }

    // ---- the map's transform -------------------------------------------------------------------------------------------------------------------------

    /** The viewport's centre on the screen. */
    private int mapX() {
        return leftPos + MX + MW / 2;
    }

    private int mapY() {
        return topPos + MY + MH / 2;
    }

    /** Pixels to a map unit now: the same transform draws every mark, and turns the cursor into map coordinates. */
    private float scale() {
        return RADII[step] / PotionTuning.MARKER_RADIUS;
    }

    private int px(float x) {
        return mapX() + Math.round((x - (float) camX) * scale());
    }

    private int py(float y) {
        return mapY() - Math.round((y - (float) camY) * scale());
    }

    private boolean onMap(double x, double y) {
        return x >= leftPos + MX && x < leftPos + MX + MW && y >= topPos + MY && y < topPos + MY + MH;
    }

    // ---- hands ---------------------------------------------------------------------------------------------------------------------------------------

    /** Closing hands every plant left in the grinding bowl back at its crush fraction, once. */
    @Override
    public void onClose() {
        if (!bowlClosed) {
            bowlClosed = true;
            bowl.close();
        }
        super.onClose();
    }

    /** Ctrl-click on a plant in the inventory puts one straight into the grinding bowl. */
    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        if (slot != null && settled() && !closing() && hasControlDown() && slotId >= BrewingStandMenu.INV_START && slotId < BrewingStandMenu.INV_END) {
            if (bowl.accepts(slot.getItem()))
                bowl.put(slotId);
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (settled() && !closing()) {
            // Either button lets one of the cursor's stack go: into the pot, or to fall wherever else it is over the map or bench.
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty() && button <= 1 && bowl.area(mx, my)) {
                if (bench.overPot(mx, my))
                    dropCarried(carried, mx, my);
                else if (bowl.accepts(carried))
                    bowl.put(-1, mx, my);
                else
                    say(Component.translatable(menu.steers(carried) ? "gui.feedback.stand.crowded" : "gui.feedback.stand.inert"));
                return true;
            }
            if (bowl.click(mx, my, button))
                return true;
            if (carried.isEmpty() && button == 0 && bench.click(mx, my))
                return true;
            // Right or middle drag pans the map.
            if ((button == 1 || button == 2) && onMap(mx, my)) {
                panning = true;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    /** Let one of the carried stack fall into the pot, through the slot it belongs in; or say why it will not go. */
    private void dropCarried(ItemStack carried, double mx, double my) {
        Slot water = menu.slots.get(BrewingStandBlockEntity.WATER_SLOT);
        if (!water.hasItem() && water.mayPlace(carried)) {
            super.slotClicked(water, water.index, 1, ClickType.PICKUP);
            bench.splash();
            return;
        }
        int free = menu.freeIngredient(carried);
        if (free < 0) {
            say(refusal(carried));
            // It still leaves the hand, and lies on the pot's rim.
            if (bowl.accepts(carried))
                bowl.put(-1, mx, my);
            return;
        }
        bench.drop(carried, mx, my);
        splashWait = 20;
        super.slotClicked(menu.slots.get(free), free, 1, ClickType.PICKUP);
    }

    private Component refusal(ItemStack stack) {
        return Component.translatable(!menu.steers(stack) ? "gui.feedback.stand.inert" : s.water() <= 0 ? "feedback.stand.dry" : "feedback.stand.full");
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) {
            bench.release();
            ItemStack held = bowl.held() < 0 || !bench.overPot(mx, my) ? ItemStack.EMPTY : bowl.stack(bowl.held()).copy();
            boolean pot = !held.isEmpty() && menu.freeIngredient(held) >= 0;
            if (pot) {
                bench.drop(held, mx, my);
                splashWait = 20;
            } else if (!held.isEmpty())
                say(refusal(held));
            bowl.release(pot);
        }
        if (panning && (button == 1 || button == 2)) {
            panning = false;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (panning) {
            follow = false;
            camX = Mth.clamp(camX - dx / scale(), -s.boundary(), s.boundary());
            camY = Mth.clamp(camY + dy / scale(), -s.boundary(), s.boundary());
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    /** Zoom about the cursor, or about the flask while the view follows it. */
    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!settled() || !onMap(mx, my))
            return super.mouseScrolled(mx, my, scrollX, scrollY);
        double fx = (mx - mapX()) / scale() + camX, fy = (mapY() - my) / scale() + camY;
        step = Mth.clamp(step + (int) Math.signum(scrollY), 0, RADII.length - 1);
        if (!follow) {
            camX = Mth.clamp(fx - (mx - mapX()) / scale(), -s.boundary(), s.boundary());
            camY = Mth.clamp(fy + (my - mapY()) / scale(), -s.boundary(), s.boundary());
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // R puts the view back on the flask.
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R && settled() && onMap(mouseX, mouseY)) {
            follow = true;
            step = HOME_STEP;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------------------------------

    @Override
    public void containerTick() {
        super.containerTick();
        if (!settled())
            return;
        ticks++;
        bowl.tick();
        bench.tick(s.temperature(), s.water() > 0);
        if (dirty)
            rebuild();
        float pace = bench.pace();
        boolean pouring = bench.pouring();
        swirl += 0.05f;
        if (pace > 0.15f || pouring)
            follow = true;
        if (pace > 0.25f && --sound <= 0) {
            sound = 6;
            GuiSkin.play(SoundEvents.PLAYER_SWIM, 0.6f + 0.4f * pace, 0.5f);
        }
        if (bench.pumped()) {
            send(StandInputPayload.COOK);
            // The server says why a cold or empty pot will not cook; off an effect it spends nothing and says nothing, so say it here.
            if (s.water() > 0 && s.ingredients() > 0 && s.level() < 0 && s.temperature() >= PotionTuning.COOK_TU)
                say(Component.translatable("gui.feedback.stand.nothing_here"));
        } else if (pouring) {
            // One slop of water each time enough has run out: every other tick tipped right over, one in ten just tilted.
            poured += Mth.lerp(bench.flow(), 0.2f, 1f);
            if (poured >= PotionTuning.LADLE_TICKS) {
                poured = 0f;
                send(StandInputPayload.LADLE);
            }
        } else if (ticks % SEND_EVERY == 0)
            send(0);
        int landed = bowl.landed();
        if (landed >= 0 && menu.freeIngredient(bowl.stack(landed)) >= 0) {
            bench.drop(bowl.stack(landed), bowl.x(landed), bowl.y(landed));
            splashWait = 20;
            bowl.pot(landed);
        }
        // Something went in without falling from the hand (a shift-click, a slot): it still splashes.
        splashWait--;
        if (s.ingredients() > seenIngredients && splashWait <= 0)
            bench.splash();
        seenIngredients = s.ingredients();
        if (s.potency() < seenPotency - 0.001f && !pouring)
            shakeUntil = ticks + 6;
        seenPotency = s.potency();
        // The trail behind the flask: a point each time it has moved on, gone with the brew it belongs to.
        if (s.ingredients() == 0)
            trailCount = trailHead = 0;
        int end = (trailHead + trailCount - 1 + TRAIL) % TRAIL;
        if (trailCount == 0 || Math.hypot(s.x() - trail[end * 2], s.y() - trail[end * 2 + 1]) > 0.012) {
            int at = (trailHead + trailCount) % TRAIL;
            trail[at * 2] = s.x();
            trail[at * 2 + 1] = s.y();
            if (trailCount < TRAIL)
                trailCount++;
            else
                trailHead = (trailHead + 1) % TRAIL;
        }
        for (int i = 0; i < BrewingStandMenu.MORTAR_SLOTS; i++)
            previews[i] = bowl.charted(i, mouseX, mouseY) ? preview(bowl.stack(i), Mth.lerp(bowl.fraction(i), PotionTuning.GRIND_WHOLE, PotionTuning.GRIND_CRUSHED)) : null;
        ItemStack stack = !menu.getCarried().isEmpty() ? menu.getCarried() : hoveredSlot == null ? ItemStack.EMPTY : hoveredSlot.getItem();
        // An item hovered in JEI's overlay previews like one in the inventory (JEI is optional: its class is touched only when it is loaded).
        if (stack.isEmpty() && net.neoforged.fml.ModList.get().isLoaded("jei"))
            stack = io.github.soundgoodizerfan.feedback.compat.jei.FeedbackJeiPlugin.hoveredStack();
        // One already in the pot has its path drawn.
        boolean inPot = menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.index < BrewingStandMenu.INV_START;
        previews[BrewingStandMenu.MORTAR_SLOTS] = stack.isEmpty() || inPot ? null : preview(stack, BrewingStandBlockEntity.surface(stack));
    }

    /** The curve a plant would add at this surface, as the server would work it out; null for what carries no path. */
    private Preview preview(ItemStack stack, float surface) {
        var level = Minecraft.getInstance().level;
        var plant = level == null ? null : BrewingStandBlockEntity.potionOf(level, stack).orElse(null);
        if (plant == null)
            return null;
        float rot = BrewingStandBlockEntity.rotOf(level, stack);
        return new Preview(PotionBrew.segment(plant, rot, PotionBrew.extraction(surface, s.temperature()), s.rotDegrees()),
                PotionBrew.segment(plant, rot, PotionBrew.extraction(PotionTuning.GRIND_CRUSHED, PotionTuning.COOK_TU), s.rotDegrees()));
    }

    /** Where the path in the pot ends, into {@link #tmp}: what a plant added now would start from. */
    private void pathEnd() {
        tmp[0] = s.x();
        tmp[1] = s.y();
        if (!s.path().isEmpty())
            s.path().get(s.path().size() - 1).at(1f, tmp);
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------------------------------------

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        mouseX = mx;
        mouseY = my;
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Mth.clamp((now - lastNanos) / 1e9f, 0f, 0.05f), glide = 1f - (float) Math.exp(-dt * 12f), pan = 1f - (float) Math.exp(-dt * 6f);
        lastNanos = now;
        flaskX += (s.x() - flaskX) * glide;
        flaskY += (s.y() - flaskY) * glide;
        if (follow) {
            camX += (flaskX - camX) * pan;
            camY += (flaskY - camY) * pan;
        }
        // The tools are read at full precision: how fast the hand moves is the play.
        var mc = Minecraft.getInstance();
        float pointerX = (float) (mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth()),
                pointerY = (float) (mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight());
        bench.step(pointerX, pointerY);
        bowl.step(pointerX, pointerY);
        BrewBench.Tool over = menu.getCarried().isEmpty() && bowl.hovered(mx, my) < 0 ? bench.at(mx, my) : BrewBench.Tool.NONE;

        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        bench.backdrop(g);
        drawMap(g, over == BrewBench.Tool.LADLE || bench.pouring());
        bench.render(g, s.temperature(), s.water() > 0, over);
        bowl.render(g, skin, mx, my);
        bench.loose(g, over);

        skin.plaque(g, leftPos + PAGE - 1, topPos + PLAQUE_Y, PAGE_W + 2, PLAQUE_H);
        GuiStyle.marquee(g, font, heading, leftPos + PAGE + 5, topPos + PLAQUE_Y + 6, PAGE_W - 10, s.level() >= 0 ? skin.accent() : skin.ink());
        for (Slot slot : menu.slots)
            if (slot.isActive())
                skin.slot(g, leftPos + slot.x, topPos + slot.y);
        // The ingredient being stirred in is partly in the water: its socket is dimmed.
        for (int i = 0; i < BrewingStandBlockEntity.INGREDIENTS; i++)
            if (menu.locked(i)) {
                Slot slot = menu.slots.get(BrewingStandBlockEntity.FIRST_INGREDIENT + i);
                g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x80000000);
            }
    }

    private void drawMap(GuiGraphics g, boolean homeward) {
        int x0 = leftPos + MX, y0 = topPos + MY, x1 = x0 + MW, y1 = y0 + MH;
        g.fill(x0 - 3, y0 - 3, x1 + 3, y1 + 3, 0x50000000);
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, ROLLER_DARK);
        g.fill(x0, y0, x1, y1, PARCHMENT);
        // Darker towards the edge, like paper handled at its borders.
        for (int i = 0; i < 9; i++)
            g.renderOutline(x0 + i, y0 + i, MW - 2 * i, MH - 2 * i, EDGE);
        for (int k : SPECKS)
            g.fill(x0 + k % MW, y0 + k / MW, x0 + k % MW + 1, y0 + k / MW + 1, SPECK);
        g.enableScissor(x0, y0, x1, y1);
        int cx = px(0), cy = py(0);
        float far = s.boundary() * scale();
        for (int k = 0; k < 8; k++)
            dashed(g, cx, cy, cx + Math.round(Mth.cos(k * Mth.PI / 4) * far), cy + Math.round(Mth.sin(k * Mth.PI / 4) * far), RING, 3, 5);
        GuiStyle.ring(g, cx, cy, Math.round(far / 2), 1, RING);
        // The wall.
        GuiStyle.ring(g, cx, cy, Math.round(far), 2, 0x80503820);
        GuiStyle.ring(g, cx, cy, flaskRadius() + 3, 1, 0x60503820);
        List<StandStatePayload.Mark> marks = s.marks();
        for (int i = 0; i < marks.size(); i++) {
            StandStatePayload.Mark m = marks.get(i);
            switch (m.kind()) {
                case 0 -> hazard(g, m, i, PRECIPITATE, false, false);
                // Harmless cold: char with no glow until the pot is over its temperature.
                case 1 -> hazard(g, m, i, s.temperature() > m.a() ? SCORCH_HOT : SCORCH, true, s.temperature() > m.a());
                case 2 -> vortex(g, m);
                default -> {
                }
            }
        }
        fog(g, false);
        fog(g, true);
        pathEnd();
        float endX = tmp[0], endY = tmp[1];
        for (int i = 0; i < marks.size(); i++) {
            StandStatePayload.Mark m = marks.get(i);
            int x = px(m.x()), y = py(m.y());
            switch (m.kind()) {
                case 6 -> {
                    if (m.a() == 0f)
                        unknown(g, m, x, y, endX, endY);
                }
                case 3 -> {
                    if (i < sprites.length)
                        made(g, x, y, sprites[i], colours[i]);
                }
                case 7 -> {
                    // A landmark: a small mineral outcrop, harmless, to steer by.
                    GuiStyle.line(g, x - 5, y + 4, x - 2, y - 5, 0xA0402818);
                    GuiStyle.line(g, x - 2, y - 5, x + 1, y + 4, 0xA0402818);
                    GuiStyle.line(g, x + 1, y + 4, x + 4, y - 2, 0xA0402818);
                    GuiStyle.line(g, x + 4, y - 2, x + 6, y + 4, 0xA0402818);
                    GuiStyle.line(g, x - 6, y + 4, x + 7, y + 4, 0xA0402818);
                }
                // A residue: where a brew went wrong; hovering it names the class of compound the nearest unmade node leans on.
                case 4 -> cross(g, x, y, 2, MARK);
                default -> {
                }
            }
        }
        for (int i = 0; i < trailCount - 1; i++) {
            int a = (trailHead + i) % TRAIL, b = (a + 1) % TRAIL;
            GuiStyle.line(g, px(trail[a * 2]), py(trail[a * 2 + 1]), px(trail[b * 2]), py(trail[b * 2 + 1]), TRAIL_INK);
        }
        for (Preview p : previews)
            if (p != null) {
                stroke(g, p.now, endX, endY, 0f, PALE, false);
                cross(g, curveX[CURVE_N], curveY[CURVE_N], 3, PALE);
                if (p.now.extent() < p.full.extent() - 0.01f) {
                    stroke(g, p.full, endX, endY, p.now.extent() / p.full.extent(), PALE, true);
                    // What the hollow part is waiting for: heat first, then the grinding bowl.
                    promise(g, curveX[CURVE_N], curveY[CURVE_N], s.temperature() < PotionTuning.COOK_TU);
                }
            }
        for (StandStatePayload.Seg q : s.path())
            stroke(g, q.segment(), q.x(), q.y(), q.from(), INK, false);
        if (!s.path().isEmpty())
            cross(g, curveX[CURVE_N], curveY[CURVE_N], 4, INK);
        int fx = px(flaskX), fy = py(flaskY);
        if (homeward && Math.hypot(cx - fx, cy - fy) > flaskRadius() + 8)
            arrow(g, fx, fy, cx, cy);
        if (ticks < shakeUntil && !ClientSettings.reduceMotion())
            fx += (int) (GuiStyle.time() * 2) % 2 * 2 - 1;
        // Its liquid is the potency left: it sinks and turns as the brew spoils.
        float full = Mth.clamp(s.potency(), 0f, 1f);
        flask(g, LIQUID_CELL, fx, fy, GuiSkin.lerp(LIQUID_SPENT, LIQUID, full), NECKS[step] + Math.round((TALL[step] - 1 - NECKS[step]) * (1f - full)));
        flask(g, OWN_CELL, fx, fy, 0xFFFFFFFF, 0);
        if (s.level() >= 0)
            g.drawCenteredString(font, numeral(), fx + 1, fy - 3, 0xFFFFFFFF);
        g.disableScissor();
        // The scroll's rollers, over the paper's ends.
        roller(g, y0 - 5);
        roller(g, y1 - 1);
    }

    private void roller(GuiGraphics g, int y) {
        int x0 = leftPos + MX - 4, x1 = leftPos + MX + MW + 4;
        g.fill(x0, y, x1, y + 6, ROLLER_DARK);
        g.fill(x0, y + 1, x1, y + 5, ROLLER);
        g.fill(x0, y + 1, x1, y + 2, ROLLER_LIGHT);
        for (int x : new int[] {x0 - 2, x1 - 2}) {
            g.fill(x, y - 1, x + 4, y + 7, ROLLER_DARK);
            g.fill(x + 1, y, x + 3, y + 6, ROLLER_LIGHT);
        }
    }

    /** The flask's radius on screen: its contact radius on the map, so what looks covered is covered. */
    private int flaskRadius() {
        return RADII[step];
    }

    /** One cell of the flask picture for this zoom, its belly centred on the point, multiplied by a colour; only what lies at or under row {@code from}. */
    private void flask(GuiGraphics g, int cell, int x, int y, int colour, int from) {
        int r = RADII[step], w = 2 * r + 5, h = TALL[step];
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, (colour >>> 24) / 255f);
        g.blit(FLASKS[step], x - r - 2, y + r + 1 - h + from, cell * w, from, w, h - from, 4 * w, h);
        g.setColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    /** An effect the player has made: corked glass full of its colour, with its icon in whole pixels where there is room for one. */
    private void made(GuiGraphics g, int x, int y, TextureAtlasSprite sprite, int colour) {
        flask(g, LIQUID_CELL, x, y, 0xFF000000 | colour, 0);
        if (sprite != null && ICONS[step] > 0) {
            int icon = sprite.contents().width() * ICONS[step] / 2;
            // A little low, where the belly is widest.
            g.blit(x - icon / 2, y - icon / 2 + flaskRadius() / 11, 0, icon, icon, sprite);
        }
        flask(g, GLASS_CELL, x, y, 0xFFFFFFFF, 0);
    }

    /** An effect never made: a flask outline in ink, faint until the flask or the end of a path is near. */
    private void unknown(GuiGraphics g, StandStatePayload.Mark m, int x, int y, float endX, float endY) {
        double d = Math.min(Math.hypot(m.x() - flaskX, m.y() - flaskY), Math.hypot(m.x() - endX, m.y() - endY));
        for (Preview p : previews)
            if (p != null) {
                p.now.at(1f, tmp);
                d = Math.min(d, Math.hypot(m.x() - endX - tmp[0], m.y() - endY - tmp[1]));
            }
        flask(g, INK_CELL, x, y, Math.round(Mth.lerp(Mth.clamp(((float) d - SHARP) / (FAINT - SHARP), 0f, 1f), 240f, 110f)) << 24 | 0xFFFFFF, 0);
    }

    /** A zone that spoils the brew: a haze with shards of what fell out, or char that glows once hot; a piece the flask touches rattles. */
    private void hazard(GuiGraphics g, StandStatePayload.Mark m, int seed, int haze, boolean char_, boolean hot) {
        int x = px(m.x()), y = py(m.y()), r = Math.round(m.radius() * scale());
        GuiStyle.disc(g, x, y, r, haze);
        GuiStyle.disc(g, x, y, r * 4 / 5, haze);
        int n = Mth.clamp(Math.round(m.radius() * m.radius() * 700f), 4, 40);
        for (int k = 0; k < n; k++) {
            float a = k * 2.4f + seed, rad = r * 0.92f * Mth.sqrt((k + 0.5f) / n);
            int gx = x + Math.round(Mth.cos(a) * rad), gy = y + Math.round(Mth.sin(a) * rad);
            if (Math.hypot(gx - px(flaskX), gy - py(flaskY)) < flaskRadius() + 3 && !ClientSettings.reduceMotion())
                gx += (int) (GuiStyle.time() * 2 + k) % 2 * 2 - 1;
            if (char_) {
                g.fill(gx - 2, gy, gx + 3, gy + 2, CHAR);
                g.fill(gx - 1, gy - 2, gx + 1, gy, hot ? EMBER : CHAR);
                g.fill(gx + 1, gy - 1, gx + 2, gy, hot ? EMBER : CHAR);
            } else {
                // A shard, leaning one way or the other, pale with an inked side.
                int lean = k % 2 * 2 - 1;
                GuiStyle.line(g, gx - 2 * lean, gy + 3, gx + 2 * lean, gy - 3, BONE);
                GuiStyle.line(g, gx - 2 * lean + 1, gy + 3, gx + 2 * lean + 1, gy - 3, INK);
                g.fill(gx - 2, gy + 3, gx + 3, gy + 4, INK);
            }
        }
    }

    private void vortex(GuiGraphics g, StandStatePayload.Mark m) {
        boolean hot = s.temperature() >= PotionTuning.VORTEX_TU;
        int x = px(m.x()), y = py(m.y()), colour = hot ? VORTEX : VORTEX_COLD, ox = x, oy = y;
        float r = m.radius() * scale(), turn = hot && !ClientSettings.reduceMotion() ? swirl : 0f;
        for (int k = 1; k <= 28; k++) {
            float a = turn + k * 0.55f, rad = r * k / 28f;
            int nx = x + Math.round(Mth.cos(a) * rad), ny = y + Math.round(Mth.sin(a) * rad);
            GuiStyle.line(g, ox, oy, nx, ny, colour);
            GuiStyle.line(g, ox, oy + 1, nx, ny + 1, colour);
            ox = nx;
            oy = ny;
        }
        if (!Float.isNaN(m.a()))
            GuiStyle.ring(g, px(m.a()), py(m.b()), 4, 1, VORTEX);
    }

    /** What the flask has not passed near, as runs along each row. Drawn twice: every hidden cell, then ({@code deep}) those with no open neighbour, so the edge is soft. */
    private void fog(GuiGraphics g, boolean deep) {
        int n = PotionTuning.FOG_N;
        float cell = 2f * PotionTuning.FOG_EXTENT / n;
        for (int row = 0; row < n; row++) {
            int y0 = py(-PotionTuning.FOG_EXTENT + (row + 1) * cell), y1 = py(-PotionTuning.FOG_EXTENT + row * cell);
            if (y1 < topPos + MY || y0 > topPos + MY + MH)
                continue;
            int run = -1;
            for (int col = 0; col <= n; col++) {
                boolean on = col < n && hidden(col, row) && (!deep || hidden(col - 1, row) && hidden(col + 1, row) && hidden(col, row - 1) && hidden(col, row + 1));
                if (on && run < 0)
                    run = col;
                else if (!on && run >= 0) {
                    g.fill(px(-PotionTuning.FOG_EXTENT + run * cell), y0, px(-PotionTuning.FOG_EXTENT + col * cell), y1, FOG);
                    run = -1;
                }
            }
        }
    }

    private boolean hidden(int col, int row) {
        int n = PotionTuning.FOG_N, c = row * n + col;
        return col < 0 || row < 0 || col >= n || row >= n || c / 64 >= s.fog().length || (s.fog()[c / 64] >> (c % 64) & 1L) == 0L;
    }

    private static void cross(GuiGraphics g, int x, int y, int r, int colour) {
        for (int d = 0; d <= 1; d++) {
            GuiStyle.line(g, x - r + d, y - r, x + r + d, y + r, colour);
            GuiStyle.line(g, x - r + d, y + r, x + r + d, y - r, colour);
        }
    }

    /** The mark at the end of a hollow path: a flame if the pot's heat holds it back, else a mortar. */
    private static void promise(GuiGraphics g, int x, int y, boolean heat) {
        if (heat) {
            g.fill(x - 3, y, x + 4, y + 4, INK);
            g.fill(x - 2, y - 2, x + 3, y, INK);
            g.fill(x, y - 5, x + 2, y - 2, INK);
            g.fill(x - 1, y + 1, x + 2, y + 4, EMBER);
            return;
        }
        GuiStyle.line(g, x + 1, y - 2, x + 5, y - 7, INK);
        GuiStyle.line(g, x + 2, y - 2, x + 6, y - 7, INK);
        g.fill(x - 5, y - 2, x + 6, y, INK);
        g.fill(x - 4, y, x + 5, y + 3, INK);
        g.fill(x - 2, y + 3, x + 3, y + 4, INK);
        g.fill(x - 3, y + 4, x + 4, y + 5, INK);
    }

    /** Where a pour would send the flask: an arrow from it toward the centre. */
    private void arrow(GuiGraphics g, int x0, int y0, int x1, int y1) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0), ux = (x1 - x0) / len, uy = (y1 - y0) / len, reach = Math.min(len, flaskRadius() + 34);
        int sx = x0 + Math.round(ux * (flaskRadius() + 3)), sy = y0 + Math.round(uy * (flaskRadius() + 3)), ex = x0 + Math.round(ux * reach), ey = y0 + Math.round(uy * reach);
        for (int d = 0; d <= 1; d++) {
            GuiStyle.line(g, sx + d, sy, ex + d, ey, VORTEX);
            GuiStyle.line(g, ex + d, ey, ex + d - Math.round((ux - uy) * 6), ey - Math.round((uy + ux) * 6), VORTEX);
            GuiStyle.line(g, ex + d, ey, ex + d - Math.round((ux + uy) * 6), ey - Math.round((uy - ux) * 6), VORTEX);
        }
    }

    /**
     * A segment of path from arc fraction {@code from} to its end, as dashes three pixels wide; hollow ones keep only their edges. Leaves the
     * sampled points in {@link #curveX} and {@link #curveY}.
     */
    private void stroke(GuiGraphics g, PotionBrew.Segment seg, float x, float y, float from, int colour, boolean hollow) {
        for (int i = 0; i <= CURVE_N; i++) {
            seg.at(from + (1f - from) * i / CURVE_N, tmp);
            curveX[i] = px(x + tmp[0]);
            curveY[i] = py(y + tmp[1]);
        }
        final int dash = 7, period = 11;
        float carry = 0f;
        for (int i = 0; i < CURVE_N; i++) {
            int dx = curveX[i + 1] - curveX[i], dy = curveY[i + 1] - curveY[i];
            float len = (float) Math.hypot(dx, dy);
            boolean flat = Math.abs(dx) >= Math.abs(dy);
            for (float t = 0f; t < len; ) {
                float phase = carry % period, run = phase < dash ? dash - phase : period - phase, end = Math.min(len, t + Math.max(run, 0.01f));
                if (phase < dash)
                    for (int o = -1; o <= 1; o++)
                        if (o != 0 || !hollow)
                            GuiStyle.line(g, curveX[i] + (flat ? 0 : o) + Math.round(dx * t / len), curveY[i] + (flat ? o : 0) + Math.round(dy * t / len),
                                    curveX[i] + (flat ? 0 : o) + Math.round(dx * end / len), curveY[i] + (flat ? o : 0) + Math.round(dy * end / len), colour);
                carry += end - t;
                t = end;
            }
        }
    }

    /** A thin straight line of dashes. */
    private static void dashed(GuiGraphics g, int x0, int y0, int x1, int y1, int colour, int dash, int gap) {
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        for (float t = 0f; t < len; t += dash + gap) {
            float u = Math.min(len, t + dash);
            GuiStyle.line(g, x0 + Math.round((x1 - x0) * t / len), y0 + Math.round((y1 - y0) * t / len),
                    x0 + Math.round((x1 - x0) * u / len), y0 + Math.round((y1 - y0) * u / len), colour);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        super.renderLabels(g, mx, my);
        g.drawString(font, Component.translatable("gui.feedback.stand.ingredients"), PAGE, 21, skin.dim(), false);
        Component water = Component.translatable("gui.feedback.stand.water");
        g.drawString(font, water, PAGE + PAGE_W - font.width(water), 21, skin.dim(), false);
        g.drawString(font, Component.translatable("gui.feedback.stand.bottles"), PAGE, 55, skin.dim(), false);
        int y = PLAQUE_Y + 19;
        for (int i = 0; i < reason.size() && i < 4; i++, y += 10)
            g.drawString(font, reason.get(i), PAGE + 5, y, skin.ink(), false);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        super.renderTooltip(g, mx, my);
        if (hoveredSlot != null || !menu.getCarried().isEmpty())
            return;
        int o = bowl.hovered(mx, my);
        if (o >= 0 || bowl.inside(mx, my) && bench.at(mx, my) != BrewBench.Tool.SPOON) {
            if (o >= 0)
                g.renderTooltip(font, Component.translatable("gui.feedback.mortar.crushed", bowl.stack(o).getHoverName(), Math.round(bowl.fraction(o) * 100f)), mx, my);
            else
                g.renderTooltip(font, bowlHint, mx, my);
            return;
        }
        String tool = switch (bench.at(mx, my)) {
            case SPOON -> "gui.feedback.stand.tool.spoon";
            case LADLE -> "gui.feedback.stand.tool.ladle";
            case BELLOWS -> "gui.feedback.stand.tool.bellows";
            case POT -> "gui.feedback.stand.tool.pot";
            case NONE -> null;
        };
        if (tool != null) {
            // A tool in use needs no telling.
            if (bench.held())
                return;
            List<FormattedCharSequence> lines = new ArrayList<>(font.split(Component.translatable(tool), 170));
            if (bench.at(mx, my) == BrewBench.Tool.POT) {
                lines.add(Readout.temperatureReading(new Tu(s.temperature())).getVisualOrderText());
                lines.add(Component.translatable("gui.feedback.stand.pot", s.stirred(), s.ingredients()).getVisualOrderText());
            }
            g.renderTooltip(font, lines, mx, my);
            return;
        }
        if (!onMap(mx, my))
            return;
        int r = flaskRadius();
        if (Math.hypot(mx - px(flaskX), my - py(flaskY)) <= r) {
            g.renderTooltip(font, List.of(heading, Component.translatable("gui.feedback.stand.potency", Math.round(s.potency() * 100f))), Optional.empty(), mx, my);
            return;
        }
        List<StandStatePayload.Mark> marks = s.marks();
        for (int i = 0; i < marks.size() && i < names.length; i++) {
            StandStatePayload.Mark m = marks.get(i);
            double d = Math.hypot(mx - px(m.x()), my - py(m.y()));
            Component text = names[i] != null && d <= r ? names[i] : m.kind() == 6 && m.a() == 0f && d <= r ? Component.translatable("gui.feedback.stand.unknown")
                    : m.kind() == 4 && !m.label().isEmpty() && d <= 5 ? Component.translatable("gui.feedback.stand.smells", Component.translatable("compound.feedback." + m.label())) : null;
            if (text != null) {
                g.renderTooltip(font, text, mx, my);
                return;
            }
        }
    }
}
