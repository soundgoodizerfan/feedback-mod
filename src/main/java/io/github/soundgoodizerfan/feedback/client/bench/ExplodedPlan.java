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
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedLayers;

import net.minecraft.client.Minecraft;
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
 * <li>{@link Kind#MODEL}: a 3D model (a gun's mesh, a worn piece on the mannequin) that can be turned. Where its parts are cannot be read
 * from the mesh, so they come from {@code assets/feedback/blueprint/exploded.json}: per type, a mark per socket in the model's own
 * frame ({@link GunPreview#projector}). A part with no entry has no mark; its callout points at the picture's edge until one is written.</li>
 * </ul>
 * A type with neither (its art does not yet draw each part on its own) has no plan and the board shows its schematic of icons.
 */
final class ExplodedPlan {

    enum Kind {FLAT, MODEL}

    private static final ResourceLocation DATA = Feedback.id("blueprint/exploded.json");

    final Kind kind;
    final ItemStack stack;
    /** FLAT: the mark of each socket as (u, v) across the sprite, 0 to 1. MODEL: its point in the model's frame; absent where unwritten. */
    final Map<String, float[]> spots;
    /** FLAT: the socket owning each texel of the {@link #grid} x grid sprite (row by row), null where the sprite is clear. */
    private final String[] owner;
    final int grid;
    /** MODEL: the piece is shown worn on the mannequin, so its marks are in blocks from the feet. */
    final boolean worn;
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

    /** The texels (x, y) a socket owns in a FLAT picture. */
    List<int[]> cellsOf(String role) {
        return cells.getOrDefault(role, List.of());
    }

    /**
     * Where a part's mark sits in the picture seen at the default turn, each axis from -1 to 1 across it (y down), or null when it has no mark:
     * used to seat the part's box on the side its mark lies on.
     */
    float[] project(String role, float yaw, float pitch) {
        float[] p = spots.get(role);
        if (p == null)
            return null;
        if (kind == Kind.FLAT)
            return new float[]{p[0] * 2 - 1, p[1] * 2 - 1};
        if (worn)
            return new float[]{p[0] / 0.5f, -(p[1] - 0.9f) / 0.9f};
        double a = Math.toRadians(yaw);
        return new float[]{(float) (p[0] * Math.cos(a) + p[2] * Math.sin(a)), -p[1]};
    }

    boolean hasSpot(String role) {
        return spots.containsKey(role);
    }

    // --- the plan of a design -------------------------------------------------------------------------

    private static final Map<GearBuild, java.util.Optional<ExplodedPlan>> CACHE = new HashMap<>();
    private static ResourceManager cachedFor;
    private static JsonObject data = new JsonObject();

    /** The plan for {@code design}, or null when the type's art does not show each part (the schematic is drawn instead). */
    static ExplodedPlan of(GearType type, GearBuild design) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        // Calibration aid: a file run/blueprint_marks.json replaces the resource and is re-read whenever it changes, so marks are tuned with no restart.
        java.nio.file.Path override = Minecraft.getInstance().gameDirectory.toPath().resolve("blueprint_marks.json");
        long stamp = java.nio.file.Files.isRegularFile(override) ? override.toFile().lastModified() : 0;
        if (rm != cachedFor || stamp != overrideStamp) {
            cachedFor = rm;
            overrideStamp = stamp;
            CACHE.clear();
            data = stamp == 0 ? read(rm) : readFile(override);
        }
        if (CACHE.size() > 24)
            CACHE.clear();
        return CACHE.computeIfAbsent(design, d -> java.util.Optional.ofNullable(build(type, d))).orElse(null);
    }

    private static long overrideStamp;

    private static JsonObject readFile(java.nio.file.Path file) {
        try (Reader r = java.nio.file.Files.newBufferedReader(file)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (Exception e) {
            Feedback.LOGGER.warn("blueprint marks override unreadable: {}", e.toString());
            return new JsonObject();
        }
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
            if (entry.has("spots"))
                entry.getAsJsonObject("spots").entrySet().forEach(e -> {
                    var a = e.getValue().getAsJsonArray();
                    if (a.size() == 3 && type.sockets().containsKey(e.getKey()))
                        spots.put(e.getKey(), new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()});
                });
            // A worn piece's parts are layers of one body region: the type names the zone, and the parts it has no mark for share it in a small ring.
            if (entry.has("zone") && data.has("_zones") && data.getAsJsonObject("_zones").has(entry.get("zone").getAsString())) {
                var z = data.getAsJsonObject("_zones").getAsJsonArray(entry.get("zone").getAsString());
                List<String> loose = type.sockets().keySet().stream().filter(k -> !spots.containsKey(k)).toList();
                for (int i = 0; i < loose.size(); i++) {
                    double a = Math.PI * 2 * i / Math.max(1, loose.size());
                    float r = loose.size() == 1 ? 0f : 0.09f;
                    spots.put(loose.get(i), new float[]{z.get(0).getAsFloat() + (float) Math.cos(a) * r, z.get(1).getAsFloat() + (float) Math.sin(a) * r, z.get(2).getAsFloat()});
                }
            }
            // A held item the mannequin does not wear (a staff, a shield) says so with "worn": false; its marks are in the item model's own box, centred, y up.
            boolean onMannequin = entry.has("worn") ? entry.get("worn").getAsBoolean() : !type.behaviour().equals("ranged");
            ExplodedPlan plan = new ExplodedPlan(Kind.MODEL, stack, spots, null, 0, onMannequin);
            plan.type = id;
            if (entry.has("scale"))
                plan.scale = entry.get("scale").getAsFloat();
            if (entry.has("yaw"))
                plan.yaw = entry.get("yaw").getAsFloat();
            if (entry.has("pitch"))
                plan.pitch = entry.get("pitch").getAsFloat();
            return plan;
        }
        String[] owner = new String[256];
        if (!type.heads().isEmpty()) {
            for (HaftedLayers.Texel t : HaftedModel.iconTexels(design, type)) {
                String socket = HaftedLayers.socketOf(type, t.role());
                if (t.x() >= 0 && t.x() < 16 && t.y() >= 0 && t.y() < 16 && type.sockets().containsKey(socket))
                    owner[t.x() + t.y() * 16] = socket;
            }
        } else if (!layered(type, stack, owner))
            return null;
        Set<String> seen = new HashSet<>();
        for (String o : owner)
            if (o != null)
                seen.add(o);
        if (seen.size() < 2)
            return null;
        Map<String, float[]> spots = new LinkedHashMap<>();
        ExplodedPlan plan = new ExplodedPlan(Kind.FLAT, stack, spots, owner, 16, false);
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
            spots.put(role, new float[]{(best[0] + 0.5f) / 16f, (best[1] + 0.5f) / 16f});
        }
        // A hand-written entry overrides what was read (a part the art draws in more than one place, a mark moved off a thin line).
        if (entry.has("spots"))
            entry.getAsJsonObject("spots").entrySet().forEach(e -> {
                var a = e.getValue().getAsJsonArray();
                if (a.size() == 2)
                    spots.put(e.getKey(), new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat()});
            });
        return plan;
    }

    private static boolean worn(ItemStack stack) {
        return top.theillusivec4.curios.api.client.CuriosRendererRegistry.getRenderer(stack.getItem()).isPresent();
    }

    /**
     * Fills {@code owner} from the item model's sprite layers: layer n is the type's nth socket, the later layers drawn over the earlier.
     * False when the model has no such layers (its art is not split by part yet).
     */
    private static boolean layered(GearType type, ItemStack stack, String[] owner) {
        ResourceManager rm = Minecraft.getInstance().getResourceManager();
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        JsonObject textures = textures(rm, item.withPath("models/item/" + item.getPath() + ".json"), 0);
        if (textures == null)
            return false;
        List<String> order = List.copyOf(type.sockets().keySet());
        boolean any = false;
        for (int n = 0; n < order.size(); n++) {
            if (!textures.has("layer" + n))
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
