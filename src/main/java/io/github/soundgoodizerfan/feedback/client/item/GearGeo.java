// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Worn armour's extra pieces as Blockbench geo files: {@code assets/feedback/models/armor/<extra>.geo.json} (Bedrock geometry; one
 * bone named for the vanilla part it rides, cubes in Bedrock's biped space) and the table {@code models/armor/gear.json} (which
 * extras each slot's plate variant wears, which a fitted role such as a collar or spurs adds, and the fit rules). Read at every resource reload (F3+T), baked
 * into a vanilla humanoid mesh per shell; a file that fails to parse is logged and left out.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GearGeo {

    /** The vanilla part's pivot in Bedrock's biped space (x, y up from the floor, z). */
    private static final Map<String, float[]> PIVOTS = Map.of(
            "head", new float[]{0, 24, 0}, "body", new float[]{0, 24, 0},
            "right_arm", new float[]{-5, 22, 0}, "left_arm", new float[]{5, 22, 0},
            "right_leg", new float[]{-1.9f, 12, 0}, "left_leg", new float[]{1.9f, 12, 0});

    /**
     * One cube in its node's own pixel space (y down), its unwrap's offset and size in texels, and the shift on the thin
     * leggings shell. The unwrap is smaller than the cube where a texel covers more than a model unit, as on the shell.
     */
    record Cube(float x, float y, float z, float w, float h, float d, int u, int v, float[] texels, float[] inner, boolean mirror, float[] taper) {
        /** Adds the cube: an unwrap-sized box grown about its centre to the drawn size. */
        void addTo(CubeListBuilder cubes, boolean innerShell, int textureWidth, int textureHeight) {
            float[] s = innerShell ? inner : new float[3];
            float gx = (w - texels[0]) / 2, gy = (h - texels[1]) / 2, gz = (d - texels[2]) / 2;
            cubes.mirror(mirror).texOffs(u, v).addBox(x + s[0] + gx, y + s[1] + gy, z + s[2] + gz, texels[0], texels[1], texels[2],
                    new CubeDeformation(gx, gy, gz), (float) textureWidth / SHEET_WIDTH, (float) textureHeight / SHEET_HEIGHT);
        }
    }

    /** A bone, or one rotated cube: where it sits in its parent, its cubes and what hangs from it. */
    record Node(String name, PartPose pose, List<Cube> cubes, List<Node> children) {
        void addTo(PartDefinition parent, String as, boolean innerShell, Extra extra) {
            CubeListBuilder built = CubeListBuilder.create();
            for (Cube c : cubes)
                c.addTo(built, innerShell, extra.textureWidth(), extra.textureHeight());
            PartDefinition part = parent.addOrReplaceChild(as, built, pose);
            for (Node child : children)
                child.addTo(part, child.name(), innerShell, extra);
        }

        /** Each tapered cube's taper, keyed by the path and index {@link ModelPart#visit} will report it under. */
        void tapers(String path, Map<String, float[]> out) {
            for (int i = 0; i < cubes.size(); i++)
                if (!java.util.Arrays.equals(cubes.get(i).taper(), new float[4]))
                    out.put(path + "#" + i, cubes.get(i).taper());
            for (Node child : children)
                child.tapers(path + "/" + child.name(), out);
        }
    }

    /** An extra: the size of the sheet its unwraps are laid out on, and what it hangs from each vanilla part it rides. */
    record Extra(String name, int textureWidth, int textureHeight, Map<String, Node> hosts) {
    }

    /** The armour layer's own sheet, which the shell's unwraps are laid out on. */
    static final int SHEET_WIDTH = 64, SHEET_HEIGHT = 32;

    /** A fit rule: when {@code slot}'s plate axis is (or is not) in {@code band}, add and remove extras. */
    record Rule(String slot, String axis, String band, boolean not, List<String> add, List<String> remove) {
    }

    /** A stretch: an extra's bone scaled along {@code dim} from {@code from} at the plate axis's least to {@code to} at its most. */
    record Stretch(String extra, String bone, String slot, String axis, int dim, float from, float to) {
    }

    private static List<Stretch> stretches = List.of();
    private static java.util.Set<String> glass = java.util.Set.of();
    private static Map<String, Extra> extras = Map.of();
    private static Map<String, Map<String, List<String>>> slots = Map.of();
    private static Map<String, Map<String, List<String>>> roles = Map.of();
    private static Map<String, Map<String, List<String>>> looks = Map.of();
    private static Map<String, Glow> glow = Map.of();
    private static Map<String, String> hiddenBy = Map.of();
    private static Map<String, Map<String, List<String>>> views = Map.of();
    private static List<Rule> rules = List.of();
    private static Map<String, String> sheets = Map.of();
    private static Map<String, List<String>> bare = Map.of();
    private static Map<String, List<String>> shells = Map.of();
    private static ModelPart outerRoot, innerRoot;
    private static int generation;

    private GearGeo() {
    }

    /** Bumps at every reload, so a cached model knows to rebuild. */
    static int generation() {
        return generation;
    }

    static Map<String, Extra> extras() {
        return extras;
    }

    static List<Rule> rules() {
        return rules;
    }

    static List<Stretch> stretches() {
        return stretches;
    }

    /** Whether an extra is made of glass cubes, which are drawn see-through. */
    static boolean glass(String extra) {
        return glass.contains(extra);
    }

    private static java.util.Set<String> trimmed = java.util.Set.of();

    /** Whether a worn look takes the piece's trim over it (a pauldron addon: user 2026-12-09), from the looks sheet's accent overlay. */
    static boolean trimmed(String look) {
        return trimmed.contains(look);
    }

    /** The extras a slot's plate variant wears ("default" when the variant has no line of its own). */
    static List<String> wears(String slot, String variant) {
        var table = slots.get(slot);
        if (table == null)
            return List.of();
        var list = table.get(variant);
        return list != null ? list : table.getOrDefault("default", List.of());
    }

    /** A worn look that lights up: full bright in {@code tint} while switch {@code when} is on (null, from {@code powered}: while the suit has charge). */
    record Glow(io.github.soundgoodizerfan.feedback.suit.Ability when, int tint) {
    }

    /** The sheet every worn module look is unwrapped on. */
    static final ResourceLocation LOOKS = Feedback.id("textures/models/armor/suit_looks.png");

    /**
     * The worn looks a slot draws for key {@code key} ({@code module_thruster}, {@code module_mount.back_mount}, {@code battery_bay}); with
     * {@code second} the copy a second module of one mechanism draws, where there is one. Empty if the key draws nothing.
     */
    static List<String> looks(String slot, String key, boolean second) {
        List<String> names = looks.getOrDefault(slot, Map.of()).getOrDefault(key, List.of());
        return second ? names.stream().map(n -> n + "_2").filter(extras::containsKey).toList() : names;
    }

    /** How a worn look glows, or null for one that does not. */
    static Glow glow(String extra) {
        return glow.get(extra);
    }

    /**
     * The variant extra an addon's look was cut from, or null: while the piece already draws that extra (the frame the addon was cut
     * from), the addon's copy of the same cubes is not drawn.
     */
    static String hiddenBy(String look) {
        return hiddenBy.get(look);
    }

    /**
     * The glass extras a helm view of shape {@code shape} draws on the profile {@code variant}, from the profile's own sheet (so glass
     * keeps its see-through pass and the view's tint); empty where that profile takes no view look (the fishbowl's dome is its glass).
     */
    static List<String> views(String slot, String variant, String shape) {
        return views.getOrDefault(slot, Map.of()).getOrDefault(variant + "." + shape, List.of());
    }

    /** The extras a fitted role of this slot adds, drawn in that role's material colour; empty if the role draws nothing. */
    static List<String> fitted(String slot, String role) {
        return roles.getOrDefault(slot, Map.of()).getOrDefault(role, List.of());
    }

    /** The texture an extra is drawn from instead of the shared gear sheet, or null. */
    static ResourceLocation sheet(String extra) {
        String name = sheets.get(extra);
        return name == null ? null : Feedback.id("textures/models/armor/" + name + ".png");
    }

    /** The sheet vanilla's cubes wear on a slot's plate variant, or null for the plain plate sprite. */
    static ResourceLocation shell(String slot, String variant) {
        return shells.getOrDefault(slot, List.of()).contains(variant)
                ? Feedback.id("textures/models/armor/modular_shell_" + variant + ".png") : null;
    }

    /** A variant sheet's accent overlay, or null for no sheet. */
    static ResourceLocation accent(ResourceLocation sheet) {
        return sheet == null ? null : sheet.withPath(path -> path.replace(".png", "_accent.png"));
    }

    private static final Map<ResourceLocation, Boolean> PATTERNED = new HashMap<>();

    /**
     * A sheet's accent overlay in a trim pattern ({@code _accent_<pattern>.png}), or the plain accent overlay where that pattern is
     * not drawn for the sheet (or no pattern was chosen). Existence is looked up once per file, per reload.
     */
    static ResourceLocation accent(ResourceLocation sheet, String pattern) {
        if (sheet == null || pattern == null || pattern.isEmpty())
            return accent(sheet);
        ResourceLocation own = sheet.withPath(path -> path.replace(".png", "_accent_" + pattern + ".png"));
        return drawn(own) ? own : accent(sheet);
    }

    /** A curio sheet with its trim pieces stamped in a pattern ({@code <type>_<pattern>.png}), or the plain sheet where none is drawn. */
    static ResourceLocation patterned(ResourceLocation sheet, String pattern) {
        if (pattern == null || pattern.isEmpty())
            return sheet;
        ResourceLocation own = sheet.withPath(path -> path.replace(".png", "_" + pattern + ".png"));
        return drawn(own) ? own : sheet;
    }

    private static boolean drawn(ResourceLocation id) {
        return PATTERNED.computeIfAbsent(id, i -> net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(i).isPresent());
    }

    /** Whether a slot's plate variant is drawn by its extras alone, with no armour shell under them. */
    static boolean bare(String slot, String variant) {
        return bare.getOrDefault(slot, List.of()).contains(variant);
    }

    /** The baked humanoid mesh with the extras on it (vanilla's cubes at the armour layer's deformation), rebuilt each reload. */
    static ModelPart root(boolean inner) {
        return inner ? innerRoot : outerRoot;
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) GearGeo::load);
        ModularArmor.wornTexture = GearModels::texture;
    }

    private static void load(ResourceManager rm) {
        PATTERNED.clear();
        Map<String, Extra> found = new LinkedHashMap<>();
        rm.listResources("models/armor", id -> id.getPath().endsWith(".geo.json")).forEach((id, resource) -> {
            if (!id.getNamespace().equals(Feedback.MOD_ID))
                return;
            String path = id.getPath();
            String name = path.substring(path.lastIndexOf('/') + 1, path.length() - ".geo.json".length());
            try (Reader reader = resource.openAsReader()) {
                found.put(name, parse(name, JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception e) {
                Feedback.LOGGER.error("Armour model {} did not load, leaving it out", id, e);
            }
        });
        extras = found;
        try (Reader reader = rm.getResourceOrThrow(Feedback.id("models/armor/gear.json")).openAsReader()) {
            table(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (Exception e) {
            Feedback.LOGGER.error("Armour table models/armor/gear.json did not load", e);
            slots = Map.of();
            roles = Map.of();
            looks = Map.of();
            views = Map.of();
            glow = Map.of();
            rules = List.of();
            sheets = Map.of();
            bare = Map.of();
            shells = Map.of();
        }
        outerRoot = taper(layer(false).bakeRoot());
        innerRoot = taper(layer(true).bakeRoot());
        found.values().forEach(e -> Feedback.LOGGER.debug("Armour model {}: unwraps on a {}x{} sheet", e.name(), e.textureWidth(), e.textureHeight()));
        generation++;
    }

    /**
     * Pulls corners of each tapered cube in by its {@code taper} (model units at its low-x, high-x, low-z and high-z ends; positive
     * trims the top corners, negative the bottom ones), so a plate becomes a trapezoid and leant plates meet on the diagonal.
     * Standing tilted plates and cut-out layers are a design taken from Immersive Armors (GPL-3.0); its sets, ornaments, code and
     * assets are not. A box is all the mesh builder makes, so the baked corners are moved.
     */
    private static ModelPart taper(ModelPart root) {
        Map<String, float[]> tapers = new HashMap<>();
        for (Extra e : extras.values())
            e.hosts().forEach((host, node) -> node.tapers("/" + host + "/" + e.name(), tapers));
        Map<ModelPart.Cube, ModelPart.Cube> moved = new java.util.IdentityHashMap<>();
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            float[] t = tapers.get(path + "#" + index);
            if (t == null)
                return;
            moved.put(cube, new Tapered(cube));
            float x = (cube.minX + cube.maxX) / 2, y = (cube.minY + cube.maxY) / 2, z = (cube.minZ + cube.maxZ) / 2;
            // faces share their corner vectors, so each is moved once
            var corners = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<org.joml.Vector3f, Boolean>());
            for (var polygon : cube.polygons)
                for (var vertex : polygon.vertices)
                    corners.add(vertex.pos);
            var shifts = new java.util.IdentityHashMap<org.joml.Vector3f, org.joml.Vector3f>();
            for (var p : corners) {
                boolean top = p.y < y; // the part's y runs down, so the lesser is the top
                float tx = p.x < x ? t[0] : t[1], tz = p.z < z ? t[2] : t[3];
                var shift = new org.joml.Vector3f(tx != 0 && tx > 0 == top ? -Math.signum(p.x - x) * Math.abs(tx) : 0, 0,
                        tz != 0 && tz > 0 == top ? -Math.signum(p.z - z) * Math.abs(tz) : 0);
                if (shift.x != 0 || shift.z != 0)
                    shifts.put(p, shift);
            }
            // the sheet is cut along the slant, not squeezed: a moved corner's u moves with it
            int axis = t[0] != 0 || t[1] != 0 ? 0 : 2;
            for (var polygon : cube.polygons) {
                var old = polygon.vertices.clone();
                for (int i = 0; i < old.length; i++) {
                    var shift = shifts.get(old[i].pos);
                    if (shift == null)
                        continue;
                    for (var other : old) {
                        float along = other.pos.get(axis) - old[i].pos.get(axis);
                        if (along != 0 && other.pos.y == old[i].pos.y) {
                            polygon.vertices[i] = old[i].remap(old[i].u + (other.u - old[i].u) / along * shift.get(axis), old[i].v);
                            break;
                        }
                    }
                }
            }
            shifts.forEach(org.joml.Vector3f::add);
        });
        root.getAllParts().forEach(part -> part.cubes = part.cubes.stream().map(c -> moved.getOrDefault(c, c)).toList());
        return root;
    }

    /**
     * Draws a box whose corners were moved. Sodium draws a plain {@link ModelPart.Cube} from a copy of the box it took when the box was
     * built, never from its corners; a subclass that compiles itself is drawn from them.
     */
    private static final class Tapered extends ModelPart.Cube {
        private final ModelPart.Cube of;

        Tapered(ModelPart.Cube of) {
            super(0, 0, of.minX, of.minY, of.minZ, of.maxX - of.minX, of.maxY - of.minY, of.maxZ - of.minZ, 0, 0, 0, false, 1, 1,
                    java.util.EnumSet.noneOf(net.minecraft.core.Direction.class));
            this.of = of;
        }

        @Override
        public void compile(PoseStack.Pose pose, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
            var at = new org.joml.Vector3f();
            var normal = new org.joml.Vector3f();
            for (var polygon : of.polygons) {
                pose.transformNormal(polygon.normal, normal);
                for (var vertex : polygon.vertices) {
                    pose.pose().transformPosition(vertex.pos.x / 16, vertex.pos.y / 16, vertex.pos.z / 16, at);
                    buffer.addVertex(at.x, at.y, at.z, color, vertex.u, vertex.v, packedOverlay, packedLight, normal.x, normal.y, normal.z);
                }
            }
        }
    }

    /**
     * A geo file's bones: one named for a vanilla part sits on that part, and any other names its parent and may be turned
     * about its pivot. A cube with a rotation of its own turns about its own pivot.
     */
    static Extra parse(String name, JsonObject file) {
        JsonObject geometry = file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        Map<String, JsonObject> bones = new LinkedHashMap<>();
        for (JsonElement el : geometry.getAsJsonArray("bones"))
            bones.put(el.getAsJsonObject().get("name").getAsString(), el.getAsJsonObject());
        Map<String, Node> hosts = new LinkedHashMap<>();
        for (String bone : bones.keySet()) {
            float[] pivot = PIVOTS.get(bone);
            if (pivot != null)
                hosts.put(bone, node(bone, bones, pivot, pivot, PartPose.ZERO));
            else if (!bones.get(bone).has("parent"))
                throw new IllegalArgumentException("bone " + bone + " is no vanilla part and has no parent");
        }
        if (hosts.isEmpty())
            throw new IllegalArgumentException("no bone is a vanilla part");
        JsonObject description = geometry.getAsJsonObject("description");
        return new Extra(name, description.get("texture_width").getAsInt(), description.get("texture_height").getAsInt(), hosts);
    }

    private static Node node(String name, Map<String, JsonObject> bones, float[] host, float[] pivot, PartPose pose) {
        List<Cube> cubes = new ArrayList<>();
        List<Node> children = new ArrayList<>();
        JsonObject bone = bones.get(name);
        if (bone.has("cubes"))
            for (JsonElement el : bone.getAsJsonArray("cubes")) {
                JsonObject c = el.getAsJsonObject();
                if (c.has("rotation")) {
                    float[] about = floats(c, "pivot", pivot);
                    children.add(new Node(name + "_cube" + children.size(), turned(host, about, pivot, c),
                            List.of(cube(c, host, about)), List.of()));
                } else {
                    cubes.add(cube(c, host, pivot));
                }
            }
        for (var e : bones.entrySet()) {
            if (!e.getValue().has("parent") || !e.getValue().get("parent").getAsString().equals(name))
                continue;
            float[] about = floats(e.getValue(), "pivot", pivot);
            children.add(node(e.getKey(), bones, host, about, turned(host, about, pivot, e.getValue())));
        }
        return new Node(name, pose, cubes, children);
    }

    /** Bedrock's y runs up from the floor, the vanilla part's runs down from its pivot. */
    private static float[] local(float[] host, float[] point) {
        return new float[]{point[0] - host[0], host[1] - point[1], point[2] - host[2]};
    }

    private static PartPose turned(float[] host, float[] pivot, float[] parentPivot, JsonObject owner) {
        float[] here = local(host, pivot), parent = local(host, parentPivot);
        float[] turn = floats(owner, "rotation", new float[3]);
        return PartPose.offsetAndRotation(here[0] - parent[0], here[1] - parent[1], here[2] - parent[2],
                turn[0] * Mth.DEG_TO_RAD, turn[1] * Mth.DEG_TO_RAD, turn[2] * Mth.DEG_TO_RAD);
    }

    private static Cube cube(JsonObject c, float[] host, float[] pivot) {
        float[] origin = floats(c, "origin", null), size = floats(c, "size", null), uv = floats(c, "uv", null);
        float[] corner = local(host, new float[]{origin[0], origin[1] + size[1], origin[2]});
        float[] base = local(host, pivot);
        return new Cube(corner[0] - base[0], corner[1] - base[1], corner[2] - base[2], size[0], size[1], size[2],
                (int) uv[0], (int) uv[1], floats(c, "texels", size), floats(c, "inner_offset", new float[3]),
                c.has("mirror") && c.get("mirror").getAsBoolean(), floats(c, "taper", new float[4]));
    }

    private static float[] floats(JsonObject owner, String key, float[] otherwise) {
        if (!owner.has(key)) {
            if (otherwise == null)
                throw new IllegalArgumentException("missing " + key);
            return otherwise;
        }
        JsonArray array = owner.getAsJsonArray(key);
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++)
            out[i] = array.get(i).getAsFloat();
        return out;
    }

    /** A slot table: slot to key to extra names. */
    private static Map<String, Map<String, List<String>>> lists(JsonObject json) {
        Map<String, Map<String, List<String>>> out = new HashMap<>();
        for (var slot : json.entrySet()) {
            Map<String, List<String>> keys = new HashMap<>();
            for (var v : slot.getValue().getAsJsonObject().entrySet())
                keys.put(v.getKey(), names(v.getValue()));
            out.put(slot.getKey(), keys);
        }
        return out;
    }

    private static void table(JsonObject json) {
        slots = lists(json.getAsJsonObject("slots"));
        roles = lists(json.getAsJsonObject("roles"));
        looks = json.has("looks") ? lists(json.getAsJsonObject("looks")) : Map.of();
        views = json.has("views") ? lists(json.getAsJsonObject("views")) : Map.of();
        Map<String, Glow> lit = new HashMap<>();
        if (json.has("glow"))
            for (var e : json.getAsJsonObject("glow").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                String when = o.get("when").getAsString();
                lit.put(e.getKey(), new Glow(when.equals("powered") ? null : io.github.soundgoodizerfan.feedback.suit.Ability.valueOf(when.toUpperCase(java.util.Locale.ROOT)), 0xFF000000 | Integer.parseInt(o.get("tint").getAsString().substring(1), 16)));
            }
        glow = lit;
        Map<String, String> hiding = new HashMap<>();
        if (json.has("hidden_by"))
            for (var e : json.getAsJsonObject("hidden_by").entrySet())
                hiding.put(e.getKey(), e.getValue().getAsString());
        hiddenBy = hiding;
        Map<String, String> own = new HashMap<>();
        for (var e : json.getAsJsonObject("sheets").entrySet())
            own.put(e.getKey(), e.getValue().getAsString());
        sheets = own;
        Map<String, List<String>> shellless = new HashMap<>();
        for (var e : json.getAsJsonObject("bare").entrySet())
            shellless.put(e.getKey(), names(e.getValue()));
        bare = shellless;
        Map<String, List<String>> sheeted = new HashMap<>();
        for (var e : json.getAsJsonObject("shells").entrySet())
            sheeted.put(e.getKey(), names(e.getValue()));
        shells = sheeted;
        List<Rule> r = new ArrayList<>();
        for (JsonElement el : json.getAsJsonArray("fit")) {
            JsonObject o = el.getAsJsonObject();
            boolean not = o.has("band_not");
            r.add(new Rule(o.get("slot").getAsString(), o.get("axis").getAsString(),
                    o.get(not ? "band_not" : "band").getAsString(), not,
                    o.has("add") ? names(o.get("add")) : List.of(), o.has("remove") ? names(o.get("remove")) : List.of()));
        }
        rules = r;
        List<Stretch> s = new ArrayList<>();
        if (json.has("stretch"))
            for (JsonElement el : json.getAsJsonArray("stretch")) {
                JsonObject o = el.getAsJsonObject();
                s.add(new Stretch(o.get("extra").getAsString(), o.get("bone").getAsString(), o.get("slot").getAsString(),
                        o.get("axis").getAsString(), o.get("dim").getAsInt(), o.get("from").getAsFloat(), o.get("to").getAsFloat()));
            }
        stretches = List.copyOf(s);
        glass = json.has("glass") ? java.util.Set.copyOf(names(json.get("glass"))) : java.util.Set.of();
        trimmed = json.has("trimmed") ? java.util.Set.copyOf(names(json.get("trimmed"))) : java.util.Set.of();
    }

    private static List<String> names(JsonElement array) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array.getAsJsonArray())
            out.add(e.getAsString());
        return List.copyOf(out);
    }

    private static LayerDefinition layer(boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(inner ? 0.5f : 1.0f), 0f);
        PartDefinition root = mesh.getRoot();
        for (Extra e : extras.values())
            e.hosts().forEach((host, node) -> node.addTo(root.getChild(host), e.name(), inner, e));
        return LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT);
    }
}
