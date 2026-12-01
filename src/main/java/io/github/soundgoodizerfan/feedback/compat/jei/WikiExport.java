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
        for (IRecipeSlotView view : layout.getRecipeSlotsView().getSlotViews()) {
            if (!(view instanceof IRecipeSlotDrawable slot))
                continue;
            drawn.add(slot);
            List<ITypedIngredient<?>> all = slot.getAllIngredientsList();
            List<Object> items = new ArrayList<>();
            for (ITypedIngredient<?> ingredient : all) {
                if (items.size() >= MAX_ALTERNATIVES)
                    break;
                if (ingredient == null)
                    continue;
                int[] entry = icon(ingredient);
                if (entry != null)
                    items.add(entry);
            }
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
            slots.add(out);
        }
        if (lint && covers(category, recipe, layout, drawn, border))
            covered.merge(category.getRecipeType().getUid().toString(), new Spill(1, 0, 0, name != null ? name.toString() : "#" + index),
                    (a, b) -> new Spill(a.cards() + 1, 0, 0, a.example()));
        // An empty override draws the slot's frame and nothing in it.
        drawn.forEach(IRecipeSlotDrawable::createDisplayOverrides);
        int[] spill = lint ? new int[2] : null;
        String panel = picture("panels", border.getWidth(), border.getHeight(), PANEL_SCALE, spill, graphics -> {
            layout.setPosition(left, top);
            layout.drawRecipe(graphics, -10000, -10000);
        });
        String uid = category.getRecipeType().getUid().toString();
        String id = name != null ? name.toString() : uid + "/" + index;
        if (recipes.containsKey(id))
            id = id + "@" + uid + "/" + index;
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("category", uid);
        entry.put("w", border.getWidth());
        entry.put("h", border.getHeight());
        entry.put("panel", panel);
        entry.put("slots", slots);
        recipes.put(id, entry);
        if (spill != null && (spill[0] > 0 || spill[1] > 0)) {
            String example = id;
            spills.merge(uid, new Spill(1, spill[0], spill[1], example), (a, b) -> new Spill(a.cards() + 1,
                    Math.max(a.right(), b.right()), Math.max(a.bottom(), b.bottom()), b.bottom() > a.bottom() ? b.example() : a.example()));
        }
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
        report.add("pictures: " + pictures.size() + ", " + written + " new, " + removed + " dropped, in " + (System.currentTimeMillis() - began) / 1000 + " s");
        report.addAll(problems.stream().limit(40).toList());
        spills.forEach((uid, s) -> report.add("spill: " + uid + " " + s.cards() + " cards draw past the edge, up to " + s.right() + " right and "
                + s.bottom() + " down, such as " + s.example()));
        covered.forEach((uid, c) -> report.add("covered: " + uid + " " + c.cards() + " cards draw under a slot, such as " + c.example()));
        return report;
    }
}
