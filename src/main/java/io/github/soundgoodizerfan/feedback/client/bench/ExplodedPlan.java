// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gun.GunPreview;
import io.github.soundgoodizerfan.feedback.client.item.HaftedModel;
import io.github.soundgoodizerfan.feedback.client.item.PartTrace;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedLayers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/**
 * How the Blueprint Table draws a design as a picture of the finished item with each part pointed out (a callout drawing), found
 * from what the game already knows about the item rather than hand-placed per type:
 * <ul>
 * <li>{@link Kind#FLAT}: the item's sprite, enlarged. A hafted tool's texels carry the part that owns them ({@code HaftedLayers.flatten});
 * any other type whose item model has one sprite layer per part (the tint layer n is the type's nth socket) is read from those
 * textures. A part's mark sits on the owned texel nearest the middle of its texels, and a click on a texel picks its part.</li>
 * <li>{@link Kind#MODEL}: a 3D model (a gun's mesh, a worn piece on the mannequin) that can be turned. Where its parts are is read from the
 * geometry the renderer really draws ({@link PartTrace}): {@link #draw} records every vertex under the socket the renderer named, and a part's
 * mark is a point on its geometry that the viewer sees at the current turn, so it is on its part for every build. A part that draws nothing
 * has no mark; its callout points at the picture's edge.</li>
 * </ul>
 * A type with neither (its art does not yet draw each part on its own) has no plan and the board shows its schematic of icons.
 */
final class ExplodedPlan {

    enum Kind {FLAT, MODEL}

    private static final ResourceLocation DATA = Feedback.id("blueprint/exploded.json");

    final Kind kind;
    final ItemStack stack;
    /** FLAT: the mark of each socket as (u, v) across the sprite, 0 to 1. Empty for MODEL (see {@link #trace}). */
    final Map<String, float[]> spots;
    /** FLAT: the socket owning each texel of the {@link #grid} x grid sprite (row by row), null where the sprite is clear. */
    private final String[] owner;
    final int grid;
    /** FLAT: where the sprite's upper left corner is in the tool's own frame ({@code HaftedLayers.Icon}): a long tool's sprite is centred on it, so the corner moves as it grows. */
    private int originX, originY;
    /** MODEL: the piece is shown worn on the mannequin (the entry's "worn"; a held item says false). */
    final boolean worn;
    /** MODEL: what the last {@link #draw} recorded: each part's geometry on screen, its mark and its bounds in the model's frame. */
    final PartTrace.Trace trace = new PartTrace.Trace();
    /** MODEL: the picture's box as last drawn (centre and side), which normalises a mark for seating the callouts. */
    private float drawnX, drawnY, drawnSide;
    private boolean drawn;
    private final Set<String> reported = new HashSet<>();
    /** MODEL: how much of the picture's box the model fills (a staff's renderer draws it taller than one unit), from the entry's "scale". */
    float scale = 1f;
    /** MODEL: the type this plan is of, and the turn the board starts it at (NaN: leave the view as it is; a gun's side view is the board's default). */
    String type = "";
    float yaw = Float.NaN, pitch = 10f;
    private final Map<String, List<int[]>> cells = new HashMap<>();

    private ExplodedPlan(Kind kind, ItemStack stack, Map<String, float[]> spots, String[] owner, int grid, boolean worn) {
        this.kind = kind;
        this.stack = stack;
        this.spots = spots;
        this.owner = owner;
        this.grid = grid;
        this.worn = worn;
        if (owner != null)
            for (int i = 0; i < owner.length; i++)
                if (owner[i] != null)
                    cells.computeIfAbsent(owner[i], k -> new ArrayList<>()).add(new int[]{i % grid, i / grid});
    }

    /** The socket owning the texel under (u, v) of a FLAT picture, or null. */
    String roleAt(float u, float v) {
        if (owner == null || u < 0 || v < 0 || u >= 1 || v >= 1)
            return null;
        return owner[(int) (u * grid) + (int) (v * grid) * grid];
    }

    /** FLAT: a point of the frame {@link #bounds} is in, as pixels in the picture's box centred on (cx, cy). */
    float[] flatToScreen(float x, float y, float cx, float cy, float side) {
        return new float[]{cx - side / 2 + (x - originX) * side / grid, cy - side / 2 + (y - originY) * side / grid};
    }

    /** The texels (x, y) a socket owns in a FLAT picture, on its {@link #grid}. */
    List<int[]> cellsOf(String role) {
        return cells.getOrDefault(role, List.of());
    }

    /**
     * Draws the model into the box centred on (cx, cy) with this side, turned by yaw and pitch, recording where each part is. The one draw
     * the Blueprint board and the marks tool share.
     */
    void draw(GuiGraphics g, float cx, float cy, float side, float yaw, float pitch) {
        GunPreview.drawStack(g, stack, cx, cy, side * scale, yaw, pitch, 200f, trace);
        drawnX = cx;
        drawnY = cy;
        drawnSide = side;
        drawn = true;
        if (reported.add(type)) {
            Set<String> silent = new java.util.LinkedHashSet<>(sockets);
            silent.removeAll(trace.drawn());
            if (!silent.isEmpty())
                Feedback.LOGGER.debug("blueprint marks: {} draws no geometry for {}", type, silent);
        }
    }

    /** MODEL: draws the model for its geometry alone (nothing reaches the screen), as {@link #draw} would, to read {@link #bounds} off it. */
    void probe(GuiGraphics g, float cx, float cy, float side, float yaw, float pitch) {
        GunPreview.drawStack(g, stack, cx, cy, side * scale, yaw, pitch, 200f, trace, true);
        drawnX = cx;
        drawnY = cy;
        drawnSide = side;
        drawn = true;
    }

    /** A plan of {@code design} that is not shared with the board's cache, for a probe that draws it on its own schedule. */
    static ExplodedPlan fresh(GearType type, GearBuild design) {
        of(type, design); // reads the data file and settles the cache's resources
        return build(type, design);
    }

    /** The parts this picture shows: those that drew geometry (a model) or own texels (a flat picture). */
    Set<String> roles() {
        return kind == Kind.MODEL ? trace.drawn() : cells.keySet();
    }

    /**
     * Where a part is in the picture's own frame as {minX, minY, minZ, maxX, maxY, maxZ}, or null when it shows nothing: a model's bounds in
     * the frame it was drawn in, a flat picture's texels in the tool's own frame (y down, z 0), so two sizes of one tool compare.
     */
    float[] bounds(String role) {
        if (kind == Kind.MODEL)
            return trace.bounds(role);
        List<int[]> own = cells.get(role);
        if (own == null || own.isEmpty())
            return null;
        float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, 0, -Float.MAX_VALUE, -Float.MAX_VALUE, 0};
        for (int[] c : own) {
            b[0] = Math.min(b[0], originX + c[0]);
            b[1] = Math.min(b[1], originY + c[1]);
            b[3] = Math.max(b[3], originX + c[0] + 1);
            b[4] = Math.max(b[4], originY + c[1] + 1);
        }
        return b;
    }

    /** The sockets of the type this plan is of (set with the plan). */
    Set<String> sockets = Set.of();

    /** MODEL: the screen point of a part's mark from the last {@link #draw}, or null when it drew nothing. */
    float[] markOf(String role) {
        return kind == Kind.MODEL ? trace.mark(role) : null;
    }

    /** MODEL: the part whose geometry is frontmost under the screen point, or null. */
    String partAt(double x, double y) {
        return kind == Kind.MODEL ? trace.partAt(x, y) : null;
    }

    /** Whether a drawn picture has a mark for the part (FLAT: its texels; MODEL: its geometry at the last draw). */
    boolean hasMark(String role) {
        return kind == Kind.FLAT ? spots.containsKey(role) : trace.mark(role) != null;
    }

    /**
     * Where a part's mark sits in the picture, each axis from -1 to 1 across it (y down), or null when it has no mark: used to seat the part's
     * box on the side its mark lies on. A MODEL's marks are known once it has been drawn.
     */
    float[] project(String role, float yaw, float pitch) {
        if (kind == Kind.FLAT) {
            float[] p = spots.get(role);
            return p == null ? null : new float[]{p[0] * 2 - 1, p[1] * 2 - 1};
        }
        float[] m = trace.mark(role);
        if (m == null || !drawn || drawnSide <= 0)
            return null;
        return new float[]{(m[0] - drawnX) / (drawnSide / 2), (m[1] - drawnY) / (drawnSide / 2)};
    }

    /** Whether the model has been drawn and so has marks to seat the callouts by. */
    boolean marked() {
        return drawn && !trace.drawn().isEmpty();
    }

    // --- the plan of a design -------------------------------------------------------------------------

    private static final Map<GearBuild, java.util.Optional<ExplodedPlan>> CACHE = new HashMap<>();
    private static ResourceManager cachedFor;
    private static JsonObject data = new JsonObject();

    /** The plan for {@code design}, or null when the type's art does not show each part (the schematic is drawn instead). */
    static ExplodedPlan of(GearType type, GearBuild design) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        if (rm != cachedFor) {
            cachedFor = rm;
            CACHE.clear();
            data = read(rm);
        }
        if (CACHE.size() > 24)
            CACHE.clear();
        return CACHE.computeIfAbsent(design, d -> java.util.Optional.ofNullable(build(type, d))).orElse(null);
    }

    private static JsonObject read(ResourceManager rm) {
        try (Reader r = rm.openAsReader(DATA)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception e) {
            Feedback.LOGGER.warn("blueprint exploded data unreadable: {}", e.toString());
            return new JsonObject();
        }
    }

    private static ExplodedPlan build(GearType type, GearBuild design) {
        ItemStack stack = GunPreview.stackOf(design);
        if (stack.isEmpty())
            return null;
        String id = design.type().getPath();
        JsonObject entry = data.has(id) && data.get(id).isJsonObject() ? data.getAsJsonObject(id) : new JsonObject();
        String mode = entry.has("mode") ? entry.get("mode").getAsString() : "auto";
        if (mode.equals("schematic"))
            return null;
        boolean model = mode.equals("model") || mode.equals("auto") && (type.behaviour().equals("ranged") || type.behaviour().equals("armour") || worn(stack));
        if (model) {
            Map<String, float[]> spots = new LinkedHashMap<>();
            // A held item the mannequin does not wear (a staff, a shield) says so with "worn": false.
            boolean onMannequin = entry.has("worn") ? entry.get("worn").getAsBoolean() : !type.behaviour().equals("ranged");
            ExplodedPlan plan = new ExplodedPlan(Kind.MODEL, stack, spots, null, 0, onMannequin);
            plan.type = id;
            plan.sockets = design.sockets().keySet();
            if (entry.has("scale"))
                plan.scale = entry.get("scale").getAsFloat();
            if (entry.has("yaw"))
                plan.yaw = entry.get("yaw").getAsFloat();
            if (entry.has("pitch"))
                plan.pitch = entry.get("pitch").getAsFloat();
            return plan;
        }
        // A hafted tool too long for 16 texels has a wider icon canvas; the marks are placed on that one.
        HaftedLayers.Icon icon = type.heads().isEmpty() ? null : HaftedModel.icon(design, type);
        int grid = icon == null ? 16 : icon.size();
        String[] owner = new String[grid * grid];
        if (!type.heads().isEmpty()) {
            if (icon == null)
                return null;
            for (HaftedLayers.Texel t : icon.texels()) {
                String socket = HaftedLayers.socketOf(type, t.role());
                if (type.sockets().containsKey(socket))
                    owner[t.x() + t.y() * grid] = socket;
            }
        } else if (!layered(type, design, stack, owner))
            return null;
        Set<String> seen = new HashSet<>();
        for (String o : owner)
            if (o != null)
                seen.add(o);
        if (seen.size() < 2)
            return null;
        Map<String, float[]> spots = new LinkedHashMap<>();
        ExplodedPlan plan = new ExplodedPlan(Kind.FLAT, stack, spots, owner, grid, false);
        if (icon != null) {
            plan.originX = icon.left();
            plan.originY = icon.top();
        }
        for (String role : seen) {
            List<int[]> mine = plan.cellsOf(role);
            double mx = 0, my = 0;
            for (int[] c : mine) {
                mx += c[0];
                my += c[1];
            }
            mx /= mine.size();
            my /= mine.size();
            int[] best = mine.get(0);
            double bd = Double.MAX_VALUE;
            for (int[] c : mine) {
                double d = (c[0] - mx) * (c[0] - mx) + (c[1] - my) * (c[1] - my);
                if (d < bd) {
                    bd = d;
                    best = c;
                }
            }
            spots.put(role, new float[]{(best[0] + 0.5f) / grid, (best[1] + 0.5f) / grid});
        }
        return plan;
    }

    private static boolean worn(ItemStack stack) {
        return top.theillusivec4.curios.api.client.CuriosRendererRegistry.getRenderer(stack.getItem()).isPresent();
    }

    /**
     * Fills {@code owner} from the item model the game really draws in a slot: the baked model the stack resolves to (its predicate overrides
     * and its gui perspective applied), whose front quad of layer n is tinted n and is the type's nth socket; the later layers are drawn over the
     * earlier. A socket the type hides while empty ({@code hide_absent}) owns nothing when it has no part. False when the model has no such
     * layers (its art is not split by part yet); the model's JSON textures are read then instead.
     */
    private static boolean layered(GearType type, GearBuild design, ItemStack stack, String[] owner) {
        var mc = Minecraft.getInstance();
        List<String> order = List.copyOf(type.sockets().keySet());
        boolean hide = type.carried().has("hide_absent");
        boolean any = false;
        try {
            var model = mc.getItemRenderer().getModel(stack, mc.level, null, 0);
            model = model.applyTransform(net.minecraft.world.item.ItemDisplayContext.GUI, new com.mojang.blaze3d.vertex.PoseStack(), false);
            var random = net.minecraft.util.RandomSource.create(42);
            java.util.TreeMap<Integer, net.minecraft.client.renderer.block.model.BakedQuad> front = new java.util.TreeMap<>();
            for (var quad : model.getQuads(null, net.minecraft.core.Direction.SOUTH, random))
                if (quad.getTintIndex() >= 0)
                    front.putIfAbsent(quad.getTintIndex(), quad);
            for (var e : front.entrySet()) {
                int n = e.getKey();
                if (n >= order.size() || hide && design.fill(order.get(n)) == null)
                    continue;
                var contents = e.getValue().getSprite().contents();
                int w = contents.width(), h = contents.height();
                if (w != 16 || h != 16)
                    continue;
                NativeImage img = contents.getOriginalImage();
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++)
                        if ((img.getPixelRGBA(x, y) >>> 24) > 0) {
                            owner[x + y * 16] = order.get(n);
                            any = true;
                        }
            }
        } catch (RuntimeException ex) {
            Feedback.LOGGER.debug("blueprint flat plan: baked model unreadable for {}: {}", type, ex.toString());
        }
        return any || layeredFromJson(type, design, stack, owner);
    }

    /** The texture layers named in the item model's JSON, for a model that gives no tinted front quads. */
    private static boolean layeredFromJson(GearType type, GearBuild design, ItemStack stack, String[] owner) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        JsonObject textures = textures(rm, item.withPath("models/item/" + item.getPath() + ".json"), 0);
        if (textures == null)
            return false;
        List<String> order = List.copyOf(type.sockets().keySet());
        boolean any = false;
        boolean hide = type.carried().has("hide_absent");
        for (int n = 0; n < order.size(); n++) {
            if (!textures.has("layer" + n) || hide && design.fill(order.get(n)) == null)
                continue;
            ResourceLocation tex = ResourceLocation.parse(textures.get("layer" + n).getAsString());
            try (var in = rm.open(tex.withPath("textures/" + tex.getPath() + ".png")); NativeImage img = NativeImage.read(in)) {
                if (img.getWidth() != 16 || img.getHeight() != 16)
                    continue;
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++)
                        if ((img.getPixelRGBA(x, y) >>> 24) > 0) {
                            owner[x + y * 16] = order.get(n);
                            any = true;
                        }
            } catch (Exception e) {
                return false;
            }
        }
        return any;
    }

    /** The texture table of a model file: its own, the gui perspective's, or its parent's. */
    private static JsonObject textures(ResourceManager rm, ResourceLocation file, int depth) {
        if (depth > 3)
            return null;
        try (Reader r = rm.openAsReader(file)) {
            JsonObject m = JsonParser.parseReader(r).getAsJsonObject();
            if (m.has("textures") && m.getAsJsonObject("textures").has("layer0"))
                return m.getAsJsonObject("textures");
            if (m.has("perspectives") && m.getAsJsonObject("perspectives").has("gui")) {
                JsonObject gui = m.getAsJsonObject("perspectives").getAsJsonObject("gui");
                if (gui.has("textures"))
                    return gui.getAsJsonObject("textures");
            }
            if (m.has("parent")) {
                JsonElement p = m.get("parent");
                ResourceLocation parent = ResourceLocation.parse(p.getAsString());
                if (!parent.getNamespace().equals("minecraft"))
                    return textures(rm, parent.withPath("models/" + parent.getPath() + ".json"), depth + 1);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }
}
