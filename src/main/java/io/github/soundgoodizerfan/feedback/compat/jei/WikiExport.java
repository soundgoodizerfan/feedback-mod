// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Optional;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.card.CardDisplay;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Every JEI recipe as data for the web wiki ({@code scripts/wiki_export.sh}, drawn by {@code scripts/wiki_hooks.py}): each recipe's panel
 * as JEI draws it with its slots left empty, the slots' places and everything each slot cycles through, and one picture per ingredient.
 * A flat material sprite is not drawn: its form sprite and colour are written instead, and the site build tints it. Runs a slice per
 * client tick on the render thread; only ingredients of this mod and vanilla are written. Client only.
 */
public final class WikiExport {

    /** Pixels per GUI pixel; the page scales pictures up unsmoothed. A panel is flat GUI art and loses nothing at one; a block's render wants two. */
    private static final int PANEL_SCALE = 1, ICON_SCALE = 2;
    private static final int PROGRESS_EVERY = 500;
    /** GUI pixels watched past a panel's right and bottom edges for a card drawing outside itself. */
    private static final int SPILL = 96;
    private static final int MAX_ALTERNATIVES = 64;
    /** Hover sampling: a coarse lattice finds the areas, the blocks round a hit are sampled finer. Scroll positions kept at most. */
    private static final int COARSE = 4, FINE = 2, MAX_SCROLL = 60;
    private static final Gson KEY = new Gson();
    private static final long TICK_BUDGET_NANOS = 40_000_000L;
    private static final Set<String> NAMESPACES = Set.of(Feedback.MOD_ID, "minecraft");
    private static final String FORM_PREFIX = "item/form/";
    private static final String[] FOLDERS = { "icons", "panels" };

    private final IJeiRuntime runtime;
    private final Path out;
    /** Also look for cards drawing past their edge or under a slot; it costs more than the export itself. */
    private final boolean lint;
    /** Every picture this export names; others in the folders are an earlier export's and go at the end. */
    private final Set<Path> pictures = new HashSet<>();
    private int written;
    private final List<Runnable> work = new ArrayList<>();
    private final Map<String, Integer> iconIndex = new HashMap<>();
    private final List<Map<String, Object>> icons = new ArrayList<>();
    private final Map<String, String> categories = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> recipes = new TreeMap<>();
    /** Hover texts and hover area lists, each written once and named by index. */
    private final List<Object> tips = new ArrayList<>(), areas = new ArrayList<>();
    private final Map<String, Integer> tipIndex = new HashMap<>(), areaIndex = new HashMap<>();
    private int hoverFailures;
    private final Map<ResourceLocation, ResourceLocation> materialOf = new HashMap<>();
    private final List<String> problems = new ArrayList<>();
    private final Map<String, Spill> spills = new TreeMap<>();
    private final Map<String, Spill> covered = new TreeMap<>();
    private final long began = System.currentTimeMillis();
    private int next, skipped;

    /** A category's cards that draw past their own edge: how many, the furthest (GUI pixels) and one of them. */
    private record Spill(int cards, int right, int bottom, String example) {
    }

    private static WikiExport running;

    private WikiExport(IJeiRuntime runtime, Path out, boolean lint) {
        this.runtime = runtime;
        this.out = out;
        this.lint = lint;
    }

    /** Starts an export into {@code dir}; false when JEI is not up. */
    public static boolean start(File dir, boolean lint) throws IOException {
        IJeiRuntime runtime = FeedbackJeiPlugin.runtime();
        if (runtime == null)
            return false;
        WikiExport export = new WikiExport(runtime, dir.toPath(), lint);
        export.prepare();
        running = export;
        return true;
    }

    /** Does a tick's worth of the export; the report lines when it is finished, else null. */
    public static List<String> step() throws IOException {
        if (running == null)
            return List.of("FAILED wiki: no export is running");
        // JEI answers nothing without a world: leaving it ends the export.
        if (Minecraft.getInstance().level == null) {
            running = null;
            return List.of("FAILED wiki: the world was left during the export");
        }
        long until = System.nanoTime() + TICK_BUDGET_NANOS;
        while (running.next < running.work.size() && System.nanoTime() < until) {
            running.work.get(running.next++).run();
            if (running.next % PROGRESS_EVERY == 0)
                Feedback.LOGGER.info("wiki export: {} of {}", running.next, running.work.size());
        }
        if (running.next < running.work.size())
            return null;
        List<String> report = running.finish();
        running = null;
        return report;
    }

    private void prepare() throws IOException {
        for (String folder : FOLDERS)
            Files.createDirectories(out.resolve(folder));
        FormItems.materials().forEach((id, material) -> material.forms().forEach((form, item) -> materialOf.put(item, id)));
        FormItems.all().forEach(g -> materialOf.put(BuiltInRegistries.ITEM.getKey(g.item().get()), g.material()));
        runtime.getRecipeManager().createRecipeCategoryLookup().get()
                .filter(c -> NAMESPACES.contains(c.getRecipeType().getUid().getNamespace()))
                // JEI's own listing of every tag's members is not a recipe.
                .filter(c -> !c.getRecipeType().getUid().getPath().startsWith("tag_recipes/"))
                .sorted(Comparator.comparing(c -> c.getRecipeType().getUid().toString()))
                .forEach(this::queue);
    }

    private <T> void queue(IRecipeCategory<T> category) {
        RecipeType<T> type = category.getRecipeType();
        String uid = type.getUid().toString();
        categories.put(uid, category.getTitle().getString());
        List<T> all = runtime.getRecipeManager().createRecipeLookup(type).get().toList();
        for (int i = 0; i < all.size(); i++) {
            T recipe = all.get(i);
            int index = i;
            work.add(() -> {
                try {
                    export(category, recipe, index);
                } catch (Exception e) {
                    problems.add(uid + " #" + index + ": " + e);
                    Feedback.LOGGER.error("wiki export: {} #{}", uid, index, e);
                }
            });
        }
    }

    private <T> void export(IRecipeCategory<T> category, T recipe, int index) {
        ResourceLocation name = category.getRegistryName(recipe);
        if (name != null && !NAMESPACES.contains(name.getNamespace())) {
            skipped++;
            return;
        }
        var layout = runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe,
                runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElse(null);
        if (layout == null) {
            skipped++;
            return;
        }
        layout.setPosition(0, 0);
        Rect2i border = layout.getRectWithBorder();
        int left = -border.getX(), top = -border.getY();
        List<Map<String, Object>> slots = new ArrayList<>();
        List<IRecipeSlotDrawable> drawn = new ArrayList<>();
        // Per slot (JEI's order), the stack each written entry shows, and the slot's place: what a card's text may follow.
        List<List<ItemStack>> alts = new ArrayList<>();
        List<Rect2i> masks = new ArrayList<>();
        @SuppressWarnings("unchecked")
        ViewCategory<T> card = category instanceof ViewCategory<?> v ? (ViewCategory<T>) v : null;
        for (IRecipeSlotView view : layout.getRecipeSlotsView().getSlotViews()) {
            if (!(view instanceof IRecipeSlotDrawable slot))
                continue;
            drawn.add(slot);
            List<ITypedIngredient<?>> all = slot.getAllIngredientsList();
            List<Object> items = new ArrayList<>();
            List<ItemStack> stacks = new ArrayList<>();
            alts.add(stacks);
            masks.add(slot.getRect());
            for (ITypedIngredient<?> ingredient : all) {
                if (items.size() >= MAX_ALTERNATIVES)
                    break;
                if (ingredient == null)
                    continue;
                int[] entry = icon(ingredient);
                if (entry != null) {
                    items.add(entry);
                    stacks.add(ingredient.getItemStack().orElse(ItemStack.EMPTY));
                }
            }
            if (stacks.isEmpty())
                stacks.add(ItemStack.EMPTY);
            // A slot that only another mod's things can fill makes the whole recipe that mod's.
            if (items.isEmpty() && !all.isEmpty()) {
                skipped++;
                return;
            }
            if (items.isEmpty())
                continue;
            Rect2i r = slot.getRect();
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("x", r.getX() + left);
            out.put("y", r.getY() + top);
            out.put("w", r.getWidth());
            out.put("h", r.getHeight());
            out.put("role", slot.getRole().name().toLowerCase(java.util.Locale.ROOT));
            out.put("items", items);
            if (card != null) {
                List<Component> extra = card.slotTooltip(recipe, alts.size() - 1);
                if (!extra.isEmpty())
                    out.put("tip", tip(extra));
            }
            slots.add(out);
        }
        if (lint && covers(category, recipe, layout, drawn, border))
            covered.merge(category.getRecipeType().getUid().toString(), new Spill(1, 0, 0, name != null ? name.toString() : "#" + index),
                    (a, b) -> new Spill(a.cards() + 1, 0, 0, a.example()));
        // An empty override draws the slot's frame and nothing in it.
        drawn.forEach(IRecipeSlotDrawable::createDisplayOverrides);
        int[] spill = lint ? new int[2] : null;
        Rect2i rect = layout.getRect();
        CardView view = card != null ? card.cardOf(recipe) : null;
        int[] scrollArea = view != null ? view.scrollArea() : null;
        // Every distinct drawing of the card (its picture and hover areas), and which one shows at each scroll position and cycle step.
        List<List<Object>> views = new ArrayList<>();
        List<List<Integer>> seq = new ArrayList<>();
        String panel = null, previous = null;
        if (scrollArea != null)
            for (int i = 0; i < MAX_SCROLL; i++)
                view.scrolled(-1);
        for (int pos = 0; pos < (scrollArea != null ? MAX_SCROLL : 1); pos++) {
            State base = state(category, recipe, layout, border, rect, masks, alts, new int[alts.size()], left, top, pos == 0 ? spill : null);
            String key = base.frame + "|" + base.area;
            if (key.equals(previous))
                break;
            previous = key;
            int steps = steps(category, recipe, layout, border, rect, masks, alts, left, top, base);
            List<Integer> row = new ArrayList<>();
            for (int step = 0; step < steps; step++) {
                int[] pick = new int[alts.size()];
                for (int i = 0; i < pick.length; i++)
                    pick[i] = step % alts.get(i).size();
                State shown = step == 0 ? base : state(category, recipe, layout, border, rect, masks, alts, pick, left, top, null);
                List<Object> one = List.of(shown.frame, shown.area);
                int at = views.indexOf(one);
                if (at < 0) {
                    views.add(one);
                    at = views.size() - 1;
                }
                row.add(at);
            }
            seq.add(row);
            if (panel == null)
                panel = base.frame;
            if (scrollArea != null)
                view.scrolled(1);
        }
        if (scrollArea != null)
            for (int i = 0; i < MAX_SCROLL; i++)
                view.scrolled(-1);
        String uid = category.getRecipeType().getUid().toString();
        String id = name != null ? name.toString() : uid + "/" + index;
        if (recipes.containsKey(id))
            id = id + "@" + uid + "/" + index;
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("category", uid);
        entry.put("w", border.getWidth());
        entry.put("h", border.getHeight());
        entry.put("panel", panel);
        entry.put("views", views);
        entry.put("seq", seq);
        if (scrollArea != null)
            entry.put("scroll", new int[] { scrollArea[0] + left, scrollArea[1] + top, scrollArea[2], scrollArea[3] });
        entry.put("slots", slots);
        recipes.put(id, entry);
        if (spill != null && (spill[0] > 0 || spill[1] > 0)) {
            String example = id;
            spills.merge(uid, new Spill(1, spill[0], spill[1], example), (a, b) -> new Spill(a.cards() + 1,
                    Math.max(a.right(), b.right()), Math.max(a.bottom(), b.bottom()), b.bottom() > a.bottom() ? b.example() : a.example()));
        }
    }

    /** One look of a card: its picture, its hover areas (index into {@code areas}) and the coarse hover samples that tell two looks apart. */
    private record State(String frame, int area, int[][] coarse) {
    }

    /** What each slot shows when slot {@code i} is on entry {@code pick[i]}, in JEI's slot order. */
    private static List<ItemStack> shownAt(List<List<ItemStack>> alts, int[] pick) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < alts.size(); i++)
            out.add(alts.get(i).get(pick[i]));
        return out;
    }

    private <T> State state(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, Rect2i border, Rect2i rect, List<Rect2i> masks,
            List<List<ItemStack>> alts, int[] pick, int left, int top, int[] spill) {
        CardDisplay.force(shownAt(alts, pick));
        try {
            String frame = picture("panels", border.getWidth(), border.getHeight(), PANEL_SCALE, spill, graphics -> {
                layout.setPosition(left, top);
                layout.drawRecipe(graphics, -10000, -10000);
            });
            int[][] coarse = coarse(category, recipe, layout, rect, masks);
            return new State(frame, area(category, recipe, layout, rect, masks, coarse, left, top), coarse);
        } finally {
            CardDisplay.force(null);
        }
    }

    /** A cheaper look for telling whether showing other stacks changes the card: the picture's name and the coarse hover samples. */
    private <T> boolean differs(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, Rect2i border, Rect2i rect, List<Rect2i> masks,
            List<List<ItemStack>> alts, int[] pick, int left, int top, State base) {
        CardDisplay.force(shownAt(alts, pick));
        try {
            String[] frame = new String[1];
            render(border.getWidth(), border.getHeight(), PANEL_SCALE, graphics -> {
                layout.setPosition(left, top);
                layout.drawRecipe(graphics, -10000, -10000);
            }, image -> {
                try {
                    frame[0] = name(image);
                } catch (NoSuchAlgorithmException e) {
                    throw new IllegalStateException(e);
                }
            });
            return !frame[0].equals(base.frame) || !Arrays.deepEquals(coarse(category, recipe, layout, rect, masks), base.coarse);
        } finally {
            CardDisplay.force(null);
        }
    }

    /**
     * How many cycle steps the card needs: the least common multiple of the slot lengths of the slots whose stack changes the card's picture or
     * hover text (found by showing their other entries), at most {@link #MAX_ALTERNATIVES}; 1 when none does.
     */
    private <T> int steps(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, Rect2i border, Rect2i rect, List<Rect2i> masks,
            List<List<ItemStack>> alts, int left, int top, State base) {
        List<Integer> many = new ArrayList<>();
        for (int i = 0; i < alts.size(); i++)
            if (alts.get(i).size() > 1)
                many.add(i);
        if (many.isEmpty())
            return 1;
        List<Integer> moves = new ArrayList<>();
        for (int which = 0; which < 2; which++) {
            int[] all = new int[alts.size()];
            for (int i : many)
                all[i] = which == 0 ? 1 : alts.get(i).size() - 1;
            if (differs(category, recipe, layout, border, rect, masks, alts, all, left, top, base))
                moves.add(which);
        }
        if (moves.isEmpty())
            return 1;
        long steps = 1;
        boolean any = false;
        for (int i : many) {
            boolean moved = false;
            for (int which = 0; which < 2 && !moved; which++) {
                int[] one = new int[alts.size()];
                one[i] = which == 0 ? 1 : alts.get(i).size() - 1;
                moved = differs(category, recipe, layout, border, rect, masks, alts, one, left, top, base);
            }
            any |= moved;
            if (moved)
                steps = lcm(steps, alts.get(i).size());
        }
        // Several slots only change it together: every changing slot counts.
        if (!any)
            for (int i : many)
                steps = lcm(steps, alts.get(i).size());
        return (int) Math.min(steps, MAX_ALTERNATIVES);
    }

    private static long lcm(long a, long b) {
        long x = a, y = b;
        while (y != 0) {
            long t = x % y;
            x = y;
            y = t;
        }
        return Math.min(a / x * b, 1L << 20);
    }

    private <T> int hoverAt(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, List<Rect2i> masks, int x, int y) {
        for (Rect2i mask : masks)
            if (mask.contains(x, y))
                return -1;
        List<Component> lines;
        try {
            lines = category.getTooltipStrings(recipe, layout.getRecipeSlotsView(), x, y);
        } catch (RuntimeException e) {
            if (hoverFailures++ < 5)
                problems.add("hover " + category.getRecipeType().getUid() + ": " + e);
            return -1;
        }
        return lines == null || lines.isEmpty() ? -1 : tip(lines);
    }

    /** The hover text at every {@link #COARSE}th pixel: any area at least that wide and tall has a sample in it. */
    private <T> int[][] coarse(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, Rect2i rect, List<Rect2i> masks) {
        int cw = (rect.getWidth() + COARSE - 1) / COARSE, ch = (rect.getHeight() + COARSE - 1) / COARSE;
        int[][] grid = new int[ch][cw];
        for (int y = 0; y < ch; y++)
            for (int x = 0; x < cw; x++)
                grid[y][x] = hoverAt(category, recipe, layout, masks, x * COARSE, y * COARSE);
        return grid;
    }

    /**
     * The hover areas of one look, {@code [x, y, w, h, tip]} in picture pixels: the coarse samples say where to look, the blocks round a hit are
     * sampled every {@link #FINE} pixels, and cells with the same text are merged into rectangles. Returns the index of the (shared) area list.
     */
    private <T> int area(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, Rect2i rect, List<Rect2i> masks, int[][] coarse,
            int left, int top) {
        int ch = coarse.length, cw = ch == 0 ? 0 : coarse[0].length;
        int per = COARSE / FINE;
        int fw = cw * per, fh = ch * per;
        int[][] fine = new int[fh][fw];
        for (int[] row : fine)
            Arrays.fill(row, -1);
        for (int by = 0; by < ch; by++)
            for (int bx = 0; bx < cw; bx++) {
                boolean near = false;
                for (int dy = -1; dy <= 1 && !near; dy++)
                    for (int dx = -1; dx <= 1 && !near; dx++)
                        near = by + dy >= 0 && by + dy < ch && bx + dx >= 0 && bx + dx < cw && coarse[by + dy][bx + dx] >= 0;
                if (!near)
                    continue;
                for (int fy = by * per; fy < by * per + per; fy++)
                    for (int fx = bx * per; fx < bx * per + per; fx++)
                        fine[fy][fx] = fx % per == 0 && fy % per == 0 ? coarse[by][bx] : hoverAt(category, recipe, layout, masks, fx * FINE, fy * FINE);
            }
        // Runs along a row, then equal runs on consecutive rows join.
        List<int[]> open = new ArrayList<>(), done = new ArrayList<>();
        for (int y = 0; y < fh; y++) {
            List<int[]> next = new ArrayList<>();
            for (int x = 0; x < fw; ) {
                int tip = fine[y][x], end = x;
                while (end < fw && fine[y][end] == tip)
                    end++;
                if (tip >= 0) {
                    int[] joined = null;
                    for (int[] o : open)
                        if (o[0] == x && o[2] == end - x && o[4] == tip && o[1] + o[3] == y)
                            joined = o;
                    if (joined != null) {
                        open.remove(joined);
                        joined[3]++;
                        next.add(joined);
                    } else {
                        next.add(new int[] { x, y, end - x, 1, tip });
                    }
                }
                x = end;
            }
            done.addAll(open);
            open = next;
        }
        done.addAll(open);
        List<List<Integer>> out = new ArrayList<>();
        for (int[] r : done) {
            int x = r[0] * FINE, y = r[1] * FINE;
            int w = Math.min(r[2] * FINE, rect.getWidth() - x), h = Math.min(r[3] * FINE, rect.getHeight() - y);
            if (w > 0 && h > 0)
                out.add(List.of(x + left, y + top, w, h, r[4]));
        }
        out.sort(Comparator.comparing((List<Integer> r) -> r.get(1)).thenComparing(r -> r.get(0)));
        String key = KEY.toJson(out);
        Integer known = areaIndex.get(key);
        if (known == null) {
            known = areas.size();
            areas.add(out);
            areaIndex.put(key, known);
        }
        return known;
    }

    /** Hover text as the site draws it: a list of lines, each a list of runs, a run plain text or {@code [text, colour hex, flags]} (1 bold, 2 italic, 4 underline, 8 strike). Shared; the index. */
    private int tip(List<Component> lines) {
        List<Object> out = new ArrayList<>();
        for (Component line : lines) {
            List<Object> runs = new ArrayList<>();
            line.<Object>visit((style, text) -> {
                if (text.isEmpty())
                    return Optional.empty();
                int flags = (style.isBold() ? 1 : 0) | (style.isItalic() ? 2 : 0) | (style.isUnderlined() ? 4 : 0) | (style.isStrikethrough() ? 8 : 0);
                TextColor colour = style.getColor();
                if (colour == null && flags == 0)
                    runs.add(text);
                else
                    runs.add(List.of(text, colour == null ? "" : String.format("%06x", colour.getValue() & 0xFFFFFF), flags));
                return Optional.empty();
            }, Style.EMPTY);
            out.add(runs);
        }
        String key = KEY.toJson(out);
        Integer known = tipIndex.get(key);
        if (known == null) {
            known = tips.size();
            tips.add(out);
            tipIndex.put(key, known);
        }
        return known;
    }

    /** Whether the card draws anything of its own where a slot (and its frame) then goes over it: words a player cannot read. */
    private <T> boolean covers(IRecipeCategory<T> category, T recipe, IRecipeLayoutDrawable<T> layout, List<IRecipeSlotDrawable> slots, Rect2i border) {
        boolean[] hit = new boolean[1];
        render(border.getWidth(), border.getHeight(), 1,
                graphics -> category.draw(recipe, layout.getRecipeSlotsView(), graphics, -10000, -10000),
                own -> {
                    for (IRecipeSlotDrawable slot : slots) {
                        // The slot and the one pixel of frame round it.
                        Rect2i area = slot.getRect();
                        for (int y = Math.max(0, area.getY() - 1); y < Math.min(own.getHeight(), area.getY() + area.getHeight() + 1); y++)
                            for (int x = Math.max(0, area.getX() - 1); x < Math.min(own.getWidth(), area.getX() + area.getWidth() + 1); x++)
                                hit[0] |= (own.getPixelRGBA(x, y) >>> 24) != 0;
                    }
                });
        return hit[0];
    }

    /** {@code [icon, amount]} for an ingredient, or null for another mod's. */
    private <V> int[] icon(ITypedIngredient<V> typed) {
        IIngredientHelper<V> helper = runtime.getIngredientManager().getIngredientHelper(typed.getType());
        V value = typed.getIngredient();
        ResourceLocation id = helper.getResourceLocation(value);
        if (!NAMESPACES.contains(id.getNamespace()))
            return null;
        long amount = value instanceof ItemStack stack ? stack.getCount() : Math.max(1, helper.getAmount(value));
        String key = typed.getType().getUid() + "|" + helper.getUid(value, UidContext.Ingredient) + "|" + helper.getDisplayName(value);
        if (value instanceof ItemStack stack)
            key += "|" + stack.getComponentsPatch();
        Integer known = iconIndex.get(key);
        if (known == null) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("id", id.toString());
            out.put("name", helper.getDisplayName(value));
            if (!(value instanceof ItemStack stack) || !flat(stack.copyWithCount(1), out)) {
                IIngredientRenderer<V> renderer = runtime.getIngredientManager().getIngredientRenderer(typed.getType());
                @SuppressWarnings("unchecked")
                V one = value instanceof ItemStack stack ? (V) stack.copyWithCount(1) : value;
                Consumer<GuiGraphics> draw = value instanceof FluidStack fluid ? graphics -> fluid(graphics, fluid)
                        : graphics -> renderer.render(graphics, one);
                out.put("icon", picture("icons", renderer.getWidth(), renderer.getHeight(), ICON_SCALE, null, draw));
            }
            known = icons.size();
            icons.add(out);
            iconIndex.put(key, known);
        }
        return new int[] { known, (int) Math.min(amount, Integer.MAX_VALUE) };
    }

    /** A fluid as a full square of its still sprite in its tint; JEI's own renderer leaves nothing in an off-screen picture. */
    private void fluid(GuiGraphics graphics, FluidStack stack) {
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(stack.getFluid());
        ResourceLocation still = look.getStillTexture(stack);
        if (still == null) {
            problems.add("fluid with no still texture: " + BuiltInRegistries.FLUID.getKey(stack.getFluid()));
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
        int tint = look.getTintColor(stack);
        graphics.blit(0, 0, 0, 16, 16, sprite, (tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f, (tint >>> 24) / 255f);
    }

    /** Whether {@code stack} draws as one form sprite in one colour; if so says which, for the site to tint. */
    private boolean flat(ItemStack stack, Map<String, Object> into) {
        if (!stack.getComponentsPatch().isEmpty())
            return false;
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, mc.level, null, 0);
        if (model.isCustomRenderer())
            return false;
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, RandomSource.create(0)));
        for (Direction side : Direction.values())
            quads.addAll(model.getQuads(null, side, RandomSource.create(0)));
        ResourceLocation sprite = null;
        for (BakedQuad quad : quads) {
            ResourceLocation name = quad.getSprite().contents().name();
            if (quad.getTintIndex() != 0 || sprite != null && !sprite.equals(name))
                return false;
            sprite = name;
        }
        if (sprite == null || !sprite.getNamespace().equals(Feedback.MOD_ID) || !sprite.getPath().startsWith(FORM_PREFIX))
            return false;
        ResourceLocation material = materialOf.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        int colour = material != null ? MaterialColors.of(material) : mc.getItemColors().getColor(stack, 0);
        into.put("form", sprite.getPath().substring(FORM_PREFIX.length()));
        if (material != null)
            into.put("material", material.toString());
        into.put("colour", String.format("#%06x", colour & 0xFFFFFF));
        return true;
    }

    /**
     * Draws off screen and saves {@code width} by {@code height} GUI pixels of it, named by its pixels (one already on disk is not encoded or
     * written again); the file name. With {@code spill}, also
     * draws a margin past the right and bottom edges, left out of the picture, and writes there how far anything reached.
     */
    private String picture(String folder, int width, int height, int scale, int[] spill, Consumer<GuiGraphics> draw) {
        String[] file = new String[1];
        int margin = spill == null ? 0 : SPILL;
        render(width + margin, height + margin, scale, draw, canvas -> {
            try (NativeImage image = new NativeImage(width * scale, height * scale, false)) {
                canvas.copyRect(image, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, false);
                if (spill != null)
                    for (int y = 0; y < canvas.getHeight(); y++)
                        for (int x = 0; x < canvas.getWidth(); x++)
                            if ((x >= image.getWidth() || y >= image.getHeight()) && (canvas.getPixelRGBA(x, y) >>> 24) != 0) {
                                spill[0] = Math.max(spill[0], x / scale - width + 1);
                                spill[1] = Math.max(spill[1], y / scale - height + 1);
                            }
                file[0] = name(image);
                Path path = out.resolve(folder).resolve(file[0]);
                if (pictures.add(path) && !Files.exists(path)) {
                    Files.write(path, image.asByteArray());
                    written++;
                }
            } catch (IOException | NoSuchAlgorithmException e) {
                throw new IllegalStateException("cannot save a wiki picture", e);
            }
        });
        return file[0];
    }

    private static String name(NativeImage image) throws NoSuchAlgorithmException {
        ByteBuffer bytes = ByteBuffer.allocate(8 + 4 * image.getWidth() * image.getHeight());
        bytes.putInt(image.getWidth()).putInt(image.getHeight());
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++)
                bytes.putInt(image.getPixelRGBA(x, y));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes.array()), 0, 8) + ".png";
    }

    /** Draws into a clear off-screen target of {@code width} by {@code height} GUI pixels and hands over the pixels. */
    private static void render(int width, int height, int scale, Consumer<GuiGraphics> draw, Consumer<NativeImage> read) {
        Minecraft mc = Minecraft.getInstance();
        TextureTarget target = new TextureTarget(width * scale, height * scale, true, Minecraft.ON_OSX);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        RenderSystem.backupProjectionMatrix();
        view.pushMatrix();
        try (NativeImage pixels = new NativeImage(width * scale, height * scale, false)) {
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, width, height, 0, 1000, ClientHooks.getGuiFarPlane()),
                    VertexSorting.ORTHOGRAPHIC_Z);
            view.translation(0, 0, 10000 - ClientHooks.getGuiFarPlane());
            RenderSystem.applyModelViewMatrix();
            Lighting.setupFor3DItems();
            GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
            draw.accept(graphics);
            graphics.flush();
            RenderSystem.bindTexture(target.getColorTextureId());
            pixels.downloadTexture(0, false);
            pixels.flipY();
            read.accept(pixels);
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            target.destroyBuffers();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    private List<String> finish() throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("categories", categories);
        root.put("icons", icons);
        root.put("tips", tips);
        root.put("areas", areas);
        root.put("recipes", recipes);
        Gson gson = new GsonBuilder().disableHtmlEscaping().create();
        // One recipe or icon to a line, so a re-export's diff reads.
        String json = gson.toJson(root).replace("},{\"id\":", "},\n{\"id\":").replace("]},\"", "]},\n\"");
        Files.writeString(out.resolve("recipes.json"), json + "\n", StandardCharsets.UTF_8);
        int removed = 0;
        for (String folder : FOLDERS)
            try (var files = Files.list(out.resolve(folder))) {
                for (Path file : files.filter(f -> f.toString().endsWith(".png") && !pictures.contains(f)).toList()) {
                    Files.delete(file);
                    removed++;
                }
            }
        List<String> report = new ArrayList<>();
        report.add("wiki export: " + recipes.size() + " recipes in " + categories.size() + " categories, " + icons.size() + " ingredients, "
                + icons.stream().filter(i -> i.containsKey("form")).count() + " tinted at build, " + skipped + " skipped, " + problems.size() + " failed");
        report.add("hovers: " + tips.size() + " texts, " + areas.size() + " area lists, "
                + recipes.values().stream().filter(r -> ((List<?>) r.get("views")).size() > 1).count() + " cards with several looks, "
                + recipes.values().stream().filter(r -> r.containsKey("scroll")).count() + " scrolling");
        report.add("pictures: " + pictures.size() + ", " + written + " new, " + removed + " dropped, in " + (System.currentTimeMillis() - began) / 1000 + " s");
        report.addAll(problems.stream().limit(40).toList());
        spills.forEach((uid, s) -> report.add("spill: " + uid + " " + s.cards() + " cards draw past the edge, up to " + s.right() + " right and "
                + s.bottom() + " down, such as " + s.example()));
        covered.forEach((uid, c) -> report.add("covered: " + uid + " " + c.cards() + " cards draw under a slot, such as " + c.example()));
        return report;
    }
}
