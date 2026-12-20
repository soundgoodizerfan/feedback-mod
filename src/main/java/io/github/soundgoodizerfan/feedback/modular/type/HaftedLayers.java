// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

/**
 * Where each layer of a hafted tool's sprite goes: the pure half of the layered drawing (the client turns the placements into quads).
 * Every layer is a 16x16 grey sprite drawn at the reference pose (one stick of haft, no extra edge); a placement moves it by a whole
 * number of texels and never scales it, so one texel stays 1/16 of a block face. The contract the sprites follow is
 * {@code docs/specs/hafted_sprite_layers_spec.md}.
 *
 * <p>Stick count moves the socket along the haft and stamps the haft's one-step slice to fill; the head's edge length stamps the head's
 * one-step middle slice between its two ends. A layer whose files are missing falls back (variant to plain), and a tool whose haft or head
 * has no files at all is not drawn in layers (the whole-tool sprite is).
 */
public final class HaftedLayers {

    private HaftedLayers() {
    }

    /** Texel size of every layer. */
    public static final int SIZE = 16;
    /** The most extra edge slices a head grows by, and the most a head along the haft (a blade) shortens by: the front cut pulled back over the back cut, no middle slice left. */
    public static final int MAX_EDGE_STEPS = 5, MIN_EDGE_STEPS = -5;
    /** What {@link #head} returns when the head's layer files are missing. */
    private static final int MISSING = Integer.MIN_VALUE;
    /** Steps of haft a stick adds beyond the first. */
    public static final int STEPS_PER_STICK = 2;

    /** What the layer drawing needs to know about the sprites: whether a file exists, and where its opaque texels are. */
    public interface Sprites {
        boolean has(String file);

        /** {@code {minX, minY, maxX, maxY}} of the opaque texels, or null if there are none. */
        int[] bounds(String file);

        /** The sum of red, green and blue of the texel (x, y) of a sprite, or -1 where it is transparent. */
        int lum(String file, int x, int y);
    }

    /**
     * One layer in place: its sprite file (under {@code textures/item/hafted/}), the role whose material tints it, its shift in texels (y down),
     * and which side of the haft's line it keeps ({@link #SPLIT}): 0 all of it, -1 only up-left of the line, +1 only down-right.
     */
    public record Placement(String file, String role, int dx, int dy, int side) {
        public Placement(String file, String role, int dx, int dy) {
            this(file, role, dx, dy, 0);
        }

        /** Whether this layer draws its texel at canvas (x, y). */
        public boolean keeps(int x, int y) {
            int d = x + y - SPLIT;
            return side == 0 || (side < 0 ? d <= 0 : d >= 0);
        }
    }

    /** Which 3D head files exist (names as {@code hammer_mace}, from {@code hafted_head/<name>.json}). */
    public interface Solids {
        boolean has(String name);

        Solids NONE = name -> false;
    }

    /** The head kinds where every head is 3D, so a relic or variant with its own flat cuts but no 3D file of its own still uses the kind's. */
    public static final Set<String> ALL_SOLID_KINDS = Set.of("hammer");

    /** The file prefix of a 3D head's marker placement. */
    private static final String SOLID = "solid:";

    /** Whether {@code p} is a 3D head's marker (it has no sprite: the client draws the head's boxes at its place). */
    public static boolean isSolid(Placement p) {
        return p.file().startsWith(SOLID);
    }

    /**
     * A 3D head on a held tool: its file name, the role (mount letter) that tints it, its extra edge steps, whether it is the mirrored second
     * head and whether it has a twin (then it keeps only its own side of the haft), and its socket: {@code dx}/{@code dy} are the shift in texels of the socket from the reference pose ({@link #SOCKET_X},
     * {@link #SOCKET_Y}) including the tool's origin shift. {@code tip} and {@code guard} say whether this head carries the fitted tip and
     * whether an edge guard is fitted, so boxes marked for them take that part's tint.
     */
    public record SolidHead(String name, String role, int edge, boolean mirrored, boolean twin, int dx, int dy, boolean tip, boolean guard) {
    }

    private static Placement mark(String name, Face face, boolean mirrored, boolean twin, int dx, int dy) {
        return new Placement(SOLID + name + ":" + face.edge() + (mirrored ? ":r" : twin ? ":f" : ":n"), face.letter(), dx, dy);
    }

    /** The 3D heads among {@code layers}, in layer order (the first carries the tip). */
    public static List<SolidHead> solidHeads(List<Placement> layers) {
        boolean tipFitted = layers.stream().anyMatch(p -> p.role().equals("T")), guarded = layers.stream().anyMatch(p -> p.role().equals("Z"));
        String carrier = null;
        for (Placement p : layers)
            if (carrier == null && (isSolid(p) || p.file().startsWith("head_")))
                carrier = p.role();
        List<SolidHead> out = new ArrayList<>();
        for (Placement p : layers) {
            if (!isSolid(p))
                continue;
            String[] f = p.file().substring(SOLID.length()).split(":");
            out.add(new SolidHead(f[0], p.role(), Integer.parseInt(f[1]), f[2].equals("r"), !f[2].equals("n"), p.dx(), p.dy(), tipFitted && p.role().equals(carrier), guarded));
        }
        return List.copyOf(out);
    }

    /**
     * The 3D file a head draws from, or null for the flat cuts. Looked up in the order the flat cuts are: the relic's, the variant's, the
     * kind's. A more specific head with its own flat cuts but no 3D file stays flat, except in {@link #ALL_SOLID_KINDS}.
     */
    private static String solidFor(Solids solids, Sprites sprites, Face face, boolean mirrored) {
        String stem = face.kind();
        String[] tries = {face.material().isEmpty() ? null : stem + RELIC + face.material(), face.variant().isEmpty() ? null : stem + "_" + face.variant(), stem};
        for (String t : tries) {
            if (t == null)
                continue;
            if (solids.has(t))
                return t;
            if (!ALL_SOLID_KINDS.contains(stem) && cuts(sprites, "head_" + t, mirrored))
                return null;
        }
        return null;
    }

    /**
     * The haft's line on the canvas, {@code x + y = SPLIT}: the haft runs along (+1,-1) through the socket, (6,9) at the reference pose, and
     * neither a haft step nor {@link #ORIGIN_X}/{@link #ORIGIN_Y} moves it off the line. With a front and a second face fitted, each head keeps
     * only its own side of it, so the two merge at the eye instead of each drawing its poll over the other's blade.
     */
    public static final int SPLIT = 15;

    /**
     * The sprite variant of a fitting: its shape if it has one, else the step its axis is at (a binding's wraps, a pommel's weight, a tip's
     * thickness), so the same sprites draw it as when each was a variant.
     */
    private static String artVariant(String role, GearBuild.Fill p) {
        return artVariant(role, p.variant(), p);
    }

    /**
     * The sprite variant of a head. A plain blade draws what its axes make of it: three tines a trident, four or more a
     * pitchfork (two a trident too, for want of a forked sprite), a single hooked one a harpoon, a short one a socketed
     * point. A plain hammer with a small head draws small. Else the head's own variant.
     */
    public static String faceVariant(String kind, String variant, GearBuild.Fill m) {
        if (kind.equals("sickle") && (variant.isEmpty() || variant.equals("standard")))
            return m.axis("edge_length", 0f) > ModularTuning.SICKLE_ART_SCYTHE ? "scythe" : variant;
        if (!variant.isEmpty())
            return variant;
        if (kind.equals("hammer"))
            return m.axis("head_size", ModularTuning.HAMMER_ART_SIZE) <= ModularTuning.HAMMER_ART_SMALL ? "small" : "";
        if (!kind.equals("blade"))
            return variant;
        int tines = Math.round(m.axis("tines", 1f));
        if (tines >= 4)
            return "pitchfork";
        if (tines >= 2)
            return "trident";
        if (Math.round(m.axis("barb", 0f)) >= 3)
            return "harpoon";
        return m.axis("length", ModularTuning.BLADE_ART_LENGTH) <= ModularTuning.BLADE_ART_POINT ? "point" : "";
    }

    /** The art variant of an addon part: its own variant, else the one its measures read as (wraps, weight, thickness). */
    public static String artVariant(String role, String variant, GearBuild.Fill m) {
        if (!variant.isEmpty())
            return variant;
        return switch (role) {
            case "B" -> switch (Math.round(m.axis("wraps", 1f))) { case 2 -> "wrapped"; case 3 -> "double"; default -> ""; };
            case "P" -> switch (Math.round(m.axis("weight", 1f))) { case 2 -> "ball"; case 3 -> "counterweight"; default -> ""; };
            case "T" -> m.axis("thickness", 1f) < ModularTuning.TIP_ART_NEEDLE_BELOW ? "needle"
                    : m.axis("thickness", 1f) > ModularTuning.TIP_ART_CAPPED_ABOVE ? "capped" : "";
            default -> "";
        };
    }

    /**
     * The tip's placement file stem: {@code tip} or {@code tip_<variant>}. The tip has no shape of its own; the renderer re-tints the front
     * head's own texels farthest from the socket (how deep by variant), so it always lands on the head's point, spike or bit whatever the
     * kind, variant or edge length. A sprite of that name, if there is one, is an overlay texture sampled at canvas position over those texels.
     */
    public static final String TIP = "tip";

    /**
     * The edge guard's marker layer. It has no sprite: the guard is the outline texels of the heads that face away from the socket, drawn in the
     * guard's material, so it follows the edge of whatever head, variant and length is fitted (see {@link #flatten}).
     */
    public static final String EDGE_GUARD = "edge_guard";

    /** Canvas texel of the socket at the reference pose: the head side of the haft's base layer. */
    public static final int SOCKET_X = 6, SOCKET_Y = 9;

    /** The head kinds' file names, by the form a head part records. */
    private static final Map<String, String> KIND_FILE = Map.ofEntries(
            Map.entry("pickaxe_head", "pickaxe"), Map.entry("axe_head", "axe"), Map.entry("shovel_head", "shovel"),
            Map.entry("hoe_head", "hoe"), Map.entry("hammer_head", "hammer"), Map.entry("sickle_head", "sickle"),
            Map.entry("blade", "blade"), Map.entry("file_head", "file"),
            Map.entry("driver_bit", "screwdriver"), Map.entry("drill_tip", "hand_drill"),
            Map.entry("pry_head", "pry_bar"));
    /** The kinds whose edge runs with the haft rather than across it. */
    private static final Set<String> ALONG = Set.of("blade", "hand_drill", "file", "screwdriver", "pry_bar");

    /** The file name of a head kind (a form such as {@code pickaxe_head}), or empty. */
    public static Optional<String> kindFile(String form) {
        return Optional.ofNullable(KIND_FILE.get(form));
    }

    /** Where a tool with no pommel sits on the canvas: up and right of the corner, as vanilla's tools do, so nothing is clipped at the edge. */
    public static final int ORIGIN_X = 2, ORIGIN_Y = -1;

    /**
     * How far off the haft's line a head's body sits, in texels, by head kind: vanilla seats its axe, pick and hoe heads with the body on the
     * upper-left side of the haft and the haft entering at the head's lower right. Applied to the front head (negated for a mirrored second
     * head); {@link #seat} gives a shape its own.
     */
    private static final Map<String, int[]> SEAT = Map.of("axe", new int[] {-1, -1}, "pickaxe", new int[] {-1, -1}, "hoe", new int[] {-1, -1},
            // A long blade is seated one step down its own haft (along (-1,+1)), so its base meets the guard and binding and no bare haft shows between them.
            "blade", new int[] {-1, 1});

    /** The seat of a head of file kind {@code kind} shaped {@code variant}, or null for none: a cleaver's body and a socketed point sit their own way. */
    private static int[] seat(String kind, String variant) {
        if (kind.equals("axe") && (variant.equals("butcher") || variant.equals("bardiche")))
            return new int[] {-1, 0};
        if (kind.equals("blade") && SOCKETED.contains(variant))
            return null;
        return SEAT.get(kind);
    }

    /** The blade art that sockets onto the haft's end as a spear head does. */
    private static final Set<String> SOCKETED = Set.of("point", "trident", "pitchfork", "harpoon");

    /** One head on the plan: its file kind ({@code pickaxe}), variant, extra edge slices, and the letter of the mount it sits on ({@code H}, {@code J}, {@code K}). */
    public record Face(String letter, String kind, String variant, int edge, String material) {
        public Face(String letter, String kind, String variant, int edge) {
            this(letter, kind, variant, edge, "");
        }
    }

    /**
     * Everything the layer drawing reads of a build, as plain values: the haft's form and stick count, its faces in mount order (only those whose
     * head kind has layer files), and each addon part's variant by role letter ({@code Z} edge guard, {@code Y} lanyard, {@code R} spring,
     * {@code P} pommel, {@code G} guard, {@code B} binding, {@code T} tip). {@code frontKind} is the kind parts that depend
     * on the head follow, or null. Nothing here touches Minecraft, so {@code scripts/HaftedDump.java} runs the same placement as the game.
     */
    public record Plan(String haft, int sticks, List<Face> faces, Map<String, String> parts, String frontKind) {
    }

    /** The mount letters of the faces, front first. */
    public static final List<String> LETTERS = List.of("H", "J", "K");

    /** The socket of an old role letter: the type's {@code carry.letters}, else the letter. */
    public static String socketOf(GearType type, String letter) {
        com.google.gson.JsonObject c = type.carried();
        com.google.gson.JsonObject letters = c.has("letters") ? c.getAsJsonObject("letters") : new com.google.gson.JsonObject();
        return letters.has(letter) ? letters.get(letter).getAsString() : letter;
    }

    /** The plan of {@code build}, or null when it has no haft. */
    public static Plan plan(GearBuild build, GearType type) {
        GearBuild.Fill haft = build.fill("haft");
        if (haft == null)
            return null;
        GearData data = GearData.known();
        List<Face> faces = new ArrayList<>();
        String front = null;
        boolean first = true;
        for (String letter : LETTERS) {
            GearBuild.Fill face = build.fill(socketOf(type, letter));
            if (face == null || !type.sockets().containsKey(socketOf(type, letter)))
                continue;
            Optional<String> kind = kindFile(face.part().getPath());
            if (first)
                front = kind.orElse(null);
            first = false;
            if (kind.isPresent())
                faces.add(new Face(letter, kind.get(), faceVariant(kind.get(), face.variant(), face), edgeSteps(face, data), headMaterial(face, data)));
        }
        Map<String, String> parts = new java.util.HashMap<>();
        for (String r : List.of("Z", "Y", "R", "P", "G", "B", "T")) {
            GearBuild.Fill p = build.fill(socketOf(type, r));
            if (p != null)
                parts.put(r, artVariant(r, p));
        }
        return new Plan(haft.form().isEmpty() ? "stick" : haft.form(), Math.max(1, Math.min(4, haft.count())), List.copyOf(faces), Map.copyOf(parts), front);
    }

    private static String headMaterial(GearBuild.Fill face, GearData data) {
        net.minecraft.resources.ResourceLocation m = GearBake.main(face, data);
        return m == null ? "" : m.getPath();
    }

    /** As {@link #of(GearBuild, GearType, Sprites)}, from a plan. */
    public static List<Placement> of(Plan plan, Sprites sprites) {
        List<Placement> last = List.of();
        for (int steps = STEPS_PER_STICK * (plan.sticks() - 1); steps >= 0; steps--) {
            last = shifted(place(plan, sprites, steps, true, Solids.NONE));
            if (last.isEmpty() || fits(sprites, last))
                return last;
        }
        return last;
    }

    /**
     * The layers at the tool's true length: every stick and edge slice drawn, never shortened to fit the canvas, so layers may run past
     * it. For the tool held or lying in the world, where a longer tool takes up more space at the same texel size; {@link #of} is the
     * inventory icon, which only has to fit its slot.
     */
    public static List<Placement> full(GearBuild design, GearType type, Sprites sprites) {
        Plan plan = plan(design, type);
        return plan == null ? List.of() : full(plan, sprites);
    }

    /** As {@link #full(GearBuild, GearType, Sprites)}, from a plan. */
    public static List<Placement> full(Plan plan, Sprites sprites) {
        return full(plan, sprites, Solids.NONE);
    }

    /**
     * The tool as held, with each head that has a 3D file (see {@link Solids}) marked for the client to draw its boxes ({@link #solidHeads});
     * its flat cuts stay in the list (they place the heads above it) but {@link #flatten} leaves them out.
     */
    public static List<Placement> full(GearBuild design, GearType type, Sprites sprites, Solids solids) {
        Plan plan = plan(design, type);
        return plan == null ? List.of() : full(plan, sprites, solids);
    }

    /** As above, from a plan. */
    public static List<Placement> full(Plan plan, Sprites sprites, Solids solids) {
        return shifted(place(plan, sprites, STEPS_PER_STICK * (plan.sticks() - 1), false, solids));
    }

    /** The layers moved to where the tool sits on the canvas: in the corner when a pommel is fitted (it sits flush there), else off it by the origin. */
    private static List<Placement> shifted(List<Placement> layers) {
        boolean pommel = layers.stream().anyMatch(p -> p.role().equals("P"));
        int ox = pommel ? 0 : ORIGIN_X, oy = pommel ? 0 : ORIGIN_Y;
        List<Placement> out = new ArrayList<>(layers.size());
        for (Placement p : layers)
            out.add(new Placement(p.file(), p.role(), p.dx() + ox, p.dy() + oy, p.side()));
        return List.copyOf(out);
    }

    private static List<Placement> place(Plan plan, Sprites sprites, int steps, boolean clamp, Solids solids) {
        String form = plan.haft();
        if (!sprites.has("handle_" + form + "_base") || !sprites.has("handle_" + form + "_ext"))
            return List.of();
        // Heads that lie across the haft (the sides) share the socket; a head along it (a blade or spear) or on the top mount rides further up
        // the haft, just clear of whatever sits below it, so a halberd's axe and point read as two heads and not one tangle.
        List<Face> sides = new ArrayList<>(), tops = new ArrayList<>();
        for (Face face : plan.faces())
            (isTop(face) ? tops : sides).add(face);
        List<Placement> heads = new ArrayList<>();
        boolean any = false, twin = sides.size() == 2;
        for (int i = 0; i < sides.size(); i++) {
            // Two side heads face each other across the haft, each keeping its own side; one alone is never mirrored.
            int side = !twin ? 0 : i == 0 ? -1 : 1;
            any |= head(heads, sprites, sides.get(i), steps, twin && i == 1, side, clamp, solids) != MISSING;
        }
        int top = steps, below = heads.isEmpty() ? Integer.MIN_VALUE : reach(sprites, heads)[1];
        for (Face face : tops) {
            int lift = 0;
            if (below != Integer.MIN_VALUE) {
                List<Placement> probe = new ArrayList<>();
                head(probe, sprites, face, steps, false, 0, clamp, solids);
                if (!probe.isEmpty())
                    lift = Math.max(0, Math.floorDiv(below + 1 - reach(sprites, probe)[0] + 1, 2));
            }
            List<Placement> mine = new ArrayList<>();
            any |= head(mine, sprites, face, steps + lift, false, 0, clamp, solids) != MISSING;
            if (!mine.isEmpty()) {
                // The highest head comes first in the list, so the tip (which goes on the first head layer) lands on the tool's far end.
                heads.addAll(0, mine);
                below = reach(sprites, mine)[1];
                top = Math.max(top, steps + lift);
            }
        }
        List<Placement> out = new ArrayList<>();
        out.add(new Placement("handle_" + form + "_base", "S", 0, 0));
        for (int j = 1; j <= top; j++)
            out.add(new Placement("handle_" + form + "_ext", "S", j, -j));
        // Parts at the butt stay; parts at the socket ride up the haft.
        part(out, sprites, plan, "Y", "lanyard", 0);
        part(out, sprites, plan, "R", "spring", 0);
        part(out, sprites, plan, "W", "ratchet", 0);
        part(out, sprites, plan, "P", "pommel", 0);
        // Handle, then head, then binding, then guard: the binding sits between the head and the guard, and the guard is above the head.
        out.addAll(heads);
        // A mace's head spreads over the socket, so its binding sits two steps down the haft, clear of it.
        boolean mace = !plan.faces().isEmpty() && plan.faces().get(0).kind().equals("hammer") && plan.faces().get(0).variant().equals("mace");
        part(out, sprites, plan, "B", "binding", mace ? steps - 2 : steps);
        part(out, sprites, plan, "G", "guard", steps);
        if (!any)
            return List.of();
        if (plan.parts().containsKey("Z"))
            out.add(new Placement(EDGE_GUARD, "Z", 0, 0));
        String tip = plan.parts().get("T");
        if (tip != null)
            out.add(new Placement(tip.isEmpty() ? TIP : TIP + "_" + tip, "T", 0, 0));
        return List.copyOf(out);
    }

    /** A part's layer: its variant's file if there is one, else the plain file, else nothing. {@code lift} steps up the haft ride it with the socket. */
    private static void part(List<Placement> out, Sprites sprites, Plan plan, String role, String name, int lift) {
        part(out, sprites, plan, role, name, lift, null);
    }

    /** As above, but a part that depends on the head ({@code kind}, a file kind name) looks for its kind's file first: {@code name_kind_variant}, {@code name_kind}. */
    private static void part(List<Placement> out, Sprites sprites, Plan plan, String role, String name, int lift, String kind) {
        String variant = plan.parts().get(role);
        if (variant == null)
            return;
        String file = fileFor(sprites, name, variant, kind);
        if (file != null)
            out.add(new Placement(file, role, lift, -lift));
    }

    private static String fileFor(Sprites sprites, String name, String variant, String kind) {
        List<String> tries = new ArrayList<>();
        if (kind != null) {
            if (!variant.isEmpty())
                tries.add(name + "_" + kind + "_" + variant);
            tries.add(name + "_" + kind);
        }
        if (!variant.isEmpty())
            tries.add(name + "_" + variant);
        tries.add(name);
        for (String t : tries)
            if (sprites.has(t))
                return t;
        return null;
    }

    /** A head in its three cuts, lengthened by its edge axis as far as the canvas allows: the slices its far end moved out by, or {@link #MISSING} if its files are missing (a blade pulled back returns a negative count, so -1 cannot mean missing). */
    private static int head(List<Placement> out, Sprites sprites, Face face, int steps, boolean mirrored, int side, boolean clamp, Solids solids) {
        String kind = face.kind();
        // Only a head along the haft shortens: its cuts overlap. One across it (an axe, a pick) stays at its default.
        if (face.edge() < 0 && !ALONG.contains(kind))
            face = new Face(face.letter(), kind, face.variant(), 0, face.material());
        String stem = "head_" + kind;
        String named = face.variant().isEmpty() ? null : stem + "_" + face.variant();
        // A relic (a mod's named blade) has its own cuts, named by its material, drawn before the kind's variant or plain cuts.
        String relic = face.material().isEmpty() ? null : stem + RELIC + face.material();
        String use = relic != null && cuts(sprites, relic, mirrored) ? relic
                : named != null && cuts(sprites, named, mirrored) ? named : cuts(sprites, stem, mirrored) ? stem : null;
        String solid = solids == Solids.NONE ? null : solidFor(solids, sprites, face, mirrored);
        if (use == null && solid == null)
            return MISSING;
        if (solid != null)
            out.add(mark(solid, face, mirrored, side != 0, steps, -steps));
        if (use == null)
            return face.edge();
        String r = mirrored ? "_r" : "";
        int dirX = 1, dirY = ALONG.contains(kind) ? -1 : 1;
        int[] seat = Optional.ofNullable(seat(kind, face.variant())).orElse(new int[] {0, 0});
        int sx = mirrored ? -seat[0] : seat[0], sy = mirrored ? -seat[1] : seat[1];
        boolean oddToBack = dirY == -1 || oddSliceToBack(sprites, use, r, steps, sx, sy, side);
        // A crescent hung by its heel grows from the point's end only, or the heel would walk off the haft; the heel is the front cut (the back one mirrored).
        boolean heel = kind.equals("sickle") && !face.variant().equals("billhook");
        int floor = ALONG.contains(kind) ? MIN_EDGE_STEPS : 0;
        for (int k = face.edge(); k >= floor; k--) {
            // The back end steps out by half the extra slices, the front by the rest; the slices fill between. A head across the haft
            // gives its odd slice to the end that keeps it nearest the haft's line, so it grows about the rod and not off to one side.
            int a = k < 0 ? 0 : heel ? (mirrored ? 0 : k) : oddToBack ? (k + 1) / 2 : k / 2, c = k - a;
            List<Placement> cut = new ArrayList<>();
            cut.add(new Placement(use + "_back" + r, face.letter(), steps - a * dirX + sx, -steps - a * dirY + sy, side));
            for (int j = -a; j <= c; j++)
                cut.add(new Placement(use + "_mid" + r, face.letter(), steps + j * dirX + sx, -steps + j * dirY + sy, side));
            cut.add(new Placement(use + "_front" + r, face.letter(), steps + c * dirX + sx, -steps + c * dirY + sy, side));
            if (k == floor || !clamp || fits(sprites, shifted(cut))) {
                out.addAll(cut);
                return c;
            }
        }
        return 0;
    }

    /**
     * Whether a head lying across the haft, at its unextended length, sits at or beyond the haft's line ({@code x + y = 15}) on its front
     * side, so an odd extra slice (a whole step of two) belongs at the back end to bring it back; the other way round, at the front.
     */
    private static boolean oddSliceToBack(Sprites sprites, String use, String r, int steps, int sx, int sy, int side) {
        List<Placement> base = List.of(new Placement(use + "_back" + r, "F", steps + sx, -steps + sy, side),
                new Placement(use + "_mid" + r, "F", steps + sx, -steps + sy, side),
                new Placement(use + "_front" + r, "F", steps + sx, -steps + sy, side));
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (Placement p : base)
            for (int y = 0; y < SIZE; y++)
                for (int x = 0; x < SIZE; x++)
                    if (sprites.lum(p.file(), x, y) >= 0) {
                        lo = Math.min(lo, x + p.dx() + y + p.dy());
                        hi = Math.max(hi, x + p.dx() + y + p.dy());
                    }
        return lo > hi || lo + hi >= 2 * (SIZE - 1);
    }

    /** The least and greatest {@code x - y} of the layers' opaque texels: how far down and up the haft (which runs along {@code x - y}) they reach. */
    private static int[] reach(Sprites sprites, List<Placement> layers) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (Placement p : layers)
            for (int y = 0; y < SIZE && !isSolid(p); y++)
                for (int x = 0; x < SIZE; x++)
                    if (sprites.lum(p.file(), x, y) >= 0) {
                        int v = x + p.dx() - (y + p.dy());
                        lo = Math.min(lo, v);
                        hi = Math.max(hi, v);
                    }
        return new int[] {lo, hi};
    }

    /** Whether a head rides above the others: one along the haft, or on the top mount. */
    private static boolean isTop(Face face) {
        return ALONG.contains(face.kind()) || face.letter().equals("K");
    }

    private static boolean cuts(Sprites sprites, String stem, boolean mirrored) {
        String r = mirrored ? "_r" : "";
        return sprites.has(stem + "_back" + r) && sprites.has(stem + "_mid" + r) && sprites.has(stem + "_front" + r);
    }

    /**
     * Extra middle slices the head's edge axis asks for: none at the default, {@link #MAX_EDGE_STEPS} at the top of the range, and below the
     * default up to {@link #MIN_EDGE_STEPS} (negative: the cuts overlap) at the bottom, in whole texels.
     */
    static int edgeSteps(GearBuild.Fill face, GearData data) {
        GearBake.View v = GearBake.View.of(face, data);
        return v == null ? 0 : edgeSteps(face, v.axes());
    }

    /** As above, from a head's fill and the axes it is measured by (a head part on its own has no socket to ask). */
    public static int edgeSteps(GearBuild.Fill measures, Map<String, GearAxis> axes) {
        for (Map.Entry<String, GearAxis> e : axes.entrySet()) {
            if (!e.getKey().equals("edge_length") && !e.getKey().equals("length"))
                continue;
            GearAxis axis = e.getValue();
            float value = measures.axis(e.getKey(), axis.def());
            // The scythe's art (a plain sickle past the long band) grows from the band's start, not from the sickle's default length.
            boolean scythe = measures.part().getPath().equals("sickle_head") && value > ModularTuning.SICKLE_ART_SCYTHE
                    && (measures.variant().isEmpty() || measures.variant().equals("standard"));
            float base = scythe ? ModularTuning.SICKLE_ART_SCYTHE : axis.def();
            float span = axis.max() - base, low = base - axis.min();
            if (value < base)
                return low <= 0 ? 0 : Math.max(MIN_EDGE_STEPS, Math.round(MIN_EDGE_STEPS * (base - value) / low));
            if (span <= 0 || value == base)
                return 0;
            return Math.min(MAX_EDGE_STEPS, Math.round(MAX_EDGE_STEPS * (value - base) / span));
        }
        return 0;
    }

    /**
     * A head part drawn alone, as it sits on a tool at the reference pose with no haft under it: what a head part's icon shows, so the part
     * looks like what it will be. {@code full} keeps every edge slice (the part held or lying in the world), else the head is shortened to fit
     * the canvas. Empty when the kind's layer files are missing.
     */
    public static List<Placement> headAlone(String kind, String variant, int edge, Sprites sprites, boolean full) {
        return headAlone(kind, variant, edge, "", sprites, full);
    }

    /** As above, for a head made of {@code material} (a path), which may have a sprite of its own ({@code head_<kind>_relic_<material>}). */
    public static List<Placement> headAlone(String kind, String variant, int edge, String material, Sprites sprites, boolean full) {
        List<Placement> out = new ArrayList<>();
        if (head(out, sprites, new Face("H", kind, variant, edge, material), 0, false, 0, !full, Solids.NONE) == MISSING)
            return List.of();
        return centred(out, sprites);
    }

    /** As above, with the 3D head's marker (the held part): {@code solids} names which heads have one. */
    public static List<Placement> headAlone(String kind, String variant, int edge, String material, Sprites sprites, boolean full, Solids solids) {
        List<Placement> out = new ArrayList<>();
        if (head(out, sprites, new Face("H", kind, variant, edge, material), 0, false, 0, !full, solids) == MISSING)
            return List.of();
        return centred(out, sprites);
    }

    /** The layers moved by whole texels so their bounding box sits in the middle of the canvas: a part has no tool around it to place it. */
    private static List<Placement> centred(List<Placement> layers, Sprites sprites) {
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        for (Placement p : layers) {
            int[] b = isSolid(p) ? null : sprites.bounds(p.file());
            if (b == null)
                continue;
            x0 = Math.min(x0, b[0] + p.dx());
            y0 = Math.min(y0, b[1] + p.dy());
            x1 = Math.max(x1, b[2] + p.dx());
            y1 = Math.max(y1, b[3] + p.dy());
        }
        if (x1 < x0)
            return List.of();
        int mx = (SIZE - 1 - (x0 + x1)) / 2, my = (SIZE - 1 - (y0 + y1)) / 2;
        List<Placement> out = new ArrayList<>(layers.size());
        for (Placement p : layers)
            out.add(new Placement(p.file(), p.role(), p.dx() + mx, p.dy() + my, p.side()));
        return List.copyOf(out);
    }

    /** A guard, binding or pommel part drawn alone at its place on a tool at the reference pose; empty when it has no layer file. */
    public static List<Placement> addonAlone(String role, String name, String variant, Sprites sprites) {
        List<Placement> out = new ArrayList<>();
        part(out, sprites, new Plan("stick", 1, List.of(), Map.of(role, variant), null), role, name, 0);
        return centred(out, sprites);
    }

    /** Whether every layer, shifted, keeps all its opaque texels on the canvas (the tip and the edge guard are drawn on the head, so they always do). */
    private static boolean fits(Sprites sprites, List<Placement> layers) {
        for (Placement p : layers) {
            if (p.role().equals("T") || p.role().equals("Z") || isSolid(p))
                continue;
            int[] b = sprites.bounds(p.file());
            if (b != null && (b[0] + p.dx() < 0 || b[2] + p.dx() >= SIZE || b[1] + p.dy() < 0 || b[3] + p.dy() >= SIZE))
                return false;
        }
        return true;
    }

    /** Canvas texels the flattened grid reaches past the 16x16 canvas on every side: room for a full-length tool. */
    public static final int PAD = 16, GRID = SIZE + 2 * PAD;

    /** One visible texel of the flattened tool: its canvas position, the role whose material tints it, and the sprite texel it shows. */
    public record Texel(int x, int y, String role, String file, int ux, int uy) {
        /** Whether the texel is drawn in its sprite's own colours: a relic's head is painted whole, so no material tints it. */
        public boolean ownColour() {
            return file.contains(RELIC);
        }
    }

    /** What marks a relic's own cuts in a sprite's name ({@code head_<kind>_relic_<material>_<cut>}). */
    private static final String RELIC = "_relic_";

    /**
     * The grey sprite whose ramp a tip or an edge guard on {@code file} takes its shades from: the file itself, or, for a relic's painted head,
     * the plain head of its kind, as a material's tint over a painted texel would mix the two colours.
     */
    private static String grey(Sprites sprites, String file) {
        int at = file.indexOf(RELIC);
        String plain = at < 0 ? file : file.substring(0, at) + "_mid";
        return sprites.has(plain) ? plain : file;
    }

    /**
     * The tool as the model draws it, one texel per canvas position: each position belongs to the topmost layer that draws it (so no two faces
     * share a plane and two heads merge into one outline), and the tip, if there is one, recolours the front head's texels farthest from the
     * socket. This is the whole of the drawing short of making quads, so the offline sheet and the game cannot differ.
     */
    public static List<Texel> flatten(List<Placement> layers, Sprites sprites) {
        int n = GRID;
        int[] owner = new int[n * n];
        java.util.Arrays.fill(owner, -1);
        Placement tip = null;
        boolean guarded = false;
        // A head drawn as boxes leaves its flat cuts out of the texels.
        Set<String> solidRoles = new java.util.HashSet<>();
        for (Placement p : layers)
            if (isSolid(p))
                solidRoles.add(p.role());
        for (int i = 0; i < layers.size(); i++) {
            Placement p = layers.get(i);
            if (isSolid(p) || (p.file().startsWith("head_") && solidRoles.contains(p.role())))
                continue;
            if (p.role().equals("T")) {
                tip = p;
                continue;
            }
            if (p.role().equals("Z")) {
                guarded = true;
                continue;
            }
            for (int sy = 0; sy < SIZE; sy++)
                for (int sx = 0; sx < SIZE; sx++) {
                    int x = sx + p.dx() + PAD, y = sy + p.dy() + PAD;
                    if (x >= 0 && x < n && y >= 0 && y < n && p.keeps(x - PAD, y - PAD) && sprites.lum(p.file(), sx, sy) >= 0)
                        owner[x + y * n] = i;
                }
        }
        boolean[] edged = guarded ? edgeMask(layers, owner) : null;
        boolean[] tipped = tip == null ? null : tipMask(layers, owner, tip);
        boolean overlay = tip != null && sprites.has(tip.file());
        List<Texel> out = new ArrayList<>();
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++) {
                int i = owner[x + y * n];
                if (i < 0)
                    continue;
                Placement p = layers.get(i);
                String role = p.role(), file = p.file();
                int cx = x - PAD, cy = y - PAD, ux = cx - p.dx(), uy = cy - p.dy();
                if (tipped != null && tipped[x + y * n]) {
                    // The tip is the head's own texel in the tip's material, or the tip overlay's texel at this canvas spot where it has one.
                    role = "T";
                    if (overlay && cx >= 0 && cx < SIZE && cy >= 0 && cy < SIZE && sprites.lum(tip.file(), cx, cy) >= 0) {
                        file = tip.file();
                        ux = cx;
                        uy = cy;
                    } else if (rim(owner, x + y * n)) {
                        // On the silhouette: the outline shade (the head sprite's darkest texel) in the tip's material, so the tip is outlined.
                        file = grey(sprites, file);
                        int[] dark = darkest(sprites, file);
                        ux = dark[0];
                        uy = dark[1];
                    } else if (file.contains(RELIC)) {
                        int lum = sprites.lum(file, ux, uy);
                        file = grey(sprites, file);
                        int[] like = shade(sprites, file, lum);
                        ux = like[0];
                        uy = like[1];
                    }
                }
                if (edged != null && edged[x + y * n] && !role.equals("T")) {
                    // The guard's texel is the head's own at a plate-like light shade, in the guard's material.
                    role = "Z";
                    file = grey(sprites, file);
                    int[] light = shade(sprites, file, EDGE_SHADE);
                    ux = light[0];
                    uy = light[1];
                }
                out.add(new Texel(cx, cy, role, file, ux, uy));
            }
        return List.copyOf(out);
    }

    /**
     * The canvas texels the tip covers: the front head's own texels farthest from the socket, in a band as deep as the tip's variant
     * asks (a needle is the very point, a cap runs further back). Being picked from the head's texels, it cannot miss the head.
     */
    private static boolean[] tipMask(List<Placement> layers, int[] owner, Placement tip) {
        int n = GRID;
        String frontRole = null;
        int sx = SOCKET_X + PAD, sy = SOCKET_Y + PAD;
        for (Placement p : layers) {
            if (frontRole == null && (p.file().startsWith("head_") || isSolid(p)))
                frontRole = p.role();
            if (p.file().startsWith("handle_")) {
                // The last haft layer drawn is the topmost step: the socket is its head end.
                sx = SOCKET_X + p.dx() + PAD;
                sy = SOCKET_Y + p.dy() + PAD;
            }
        }
        boolean[] out = new boolean[n * n];
        if (frontRole == null)
            return out;
        float[] dist = new float[n * n];
        float far = -1;
        for (int k = 0; k < n * n; k++) {
            if (owner[k] < 0 || !layers.get(owner[k]).role().equals(frontRole))
                continue;
            dist[k] = (float) Math.hypot(k % n - sx, k / n - sy);
            far = Math.max(far, dist[k]);
        }
        float depth = tip.file().endsWith("_needle") ? TIP_NEEDLE : tip.file().endsWith("_capped") ? TIP_CAPPED : TIP_PLAIN;
        for (int k = 0; k < n * n; k++)
            out[k] = owner[k] >= 0 && layers.get(owner[k]).role().equals(frontRole) && dist[k] >= far - depth;
        return out;
    }

    /**
     * The head texels the edge guard covers: those on the head's outline, in the band farthest from the socket, whose open side faces away from it (a texel to the right of
     * or above its own, from a socket below and left), so the guard runs along the leading edge of an axe's bit, a pick's prongs, a blade's
     * upper side and its point, whatever the kind, variant or length. Where the head meets the haft or another head there is no open side.
     */
    private static boolean[] edgeMask(List<Placement> layers, int[] owner) {
        int n = GRID;
        int sx = SOCKET_X + PAD, sy = SOCKET_Y + PAD;
        for (Placement p : layers)
            if (p.file().startsWith("handle_")) {
                sx = SOCKET_X + p.dx() + PAD;
                sy = SOCKET_Y + p.dy() + PAD;
            }
        boolean[] out = new boolean[n * n];
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        float far = 0, near = Float.MAX_VALUE;
        for (int k = 0; k < n * n; k++)
            if (owner[k] >= 0 && layers.get(owner[k]).file().startsWith("head_")) {
                float d = (float) Math.hypot(k % n - sx, k / n - sy);
                far = Math.max(far, d);
                near = Math.min(near, d);
            }
        float band = (far - near) * EDGE_SHARE;
        for (int y = 1; y < n - 1; y++)
            for (int x = 1; x < n - 1; x++) {
                int i = owner[x + y * n];
                if (i < 0 || !layers.get(i).file().startsWith("head_") || Math.hypot(x - sx, y - sy) < far - band)
                    continue;
                for (int[] d : dirs)
                    if (owner[x + d[0] + (y + d[1]) * n] < 0 && d[0] * (x - sx) + d[1] * (y - sy) > 0) {
                        out[x + y * n] = true;
                        break;
                    }
            }
        return out;
    }

    /** The share of the head's reach, from its nearest texel to its farthest from the socket, the guard runs back over. */
    private static final float EDGE_SHARE = 0.4f;

    /** The red-green-blue sum of the guard's shade in the grey ramp: a light plate shade, 178 a channel. */
    private static final int EDGE_SHADE = 3 * 178;

    /** The texel of a sprite whose red-green-blue sum is nearest {@code target}, {@code {x, y}}. */
    private static int[] shade(Sprites sprites, String file, int target) {
        int[] best = {0, 0};
        int gap = Integer.MAX_VALUE;
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) {
                int lum = sprites.lum(file, x, y);
                if (lum >= 0 && Math.abs(lum - target) < gap) {
                    gap = Math.abs(lum - target);
                    best = new int[] {x, y};
                }
            }
        return best;
    }

    /** Whether texel {@code k} is on the silhouette's outline (a side neighbour empty or off the canvas). */
    private static boolean rim(int[] owner, int k) {
        int n = GRID, x = k % n, y = k / n;
        return x == 0 || y == 0 || x == n - 1 || y == n - 1
                || owner[k - 1] < 0 || owner[k + 1] < 0 || owner[k - n] < 0 || owner[k + n] < 0;
    }

    /** The darkest opaque texel of a sprite, {@code {x, y}}: the outline shade in this grey ramp. */
    private static int[] darkest(Sprites sprites, String file) {
        int[] best = {0, 0};
        int low = Integer.MAX_VALUE;
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) {
                int lum = sprites.lum(file, x, y);
                if (lum >= 0 && lum < low) {
                    low = lum;
                    best = new int[] {x, y};
                }
            }
        return best;
    }

    /** How far back from the head's farthest texel each tip runs, in texels: tuned by eye. */
    private static final float TIP_NEEDLE = 1.5f, TIP_PLAIN = 2.5f, TIP_CAPPED = 3.5f;
}
