// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.BarrelGeometry;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.MagazineSize;

import io.github.soundgoodizerfan.feedback.client.render.GlowColours;
import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.GunCondition;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * What a gun stack looks like, read off its design: the receiver type, the action, the barrel's
 * real length and diameter, which parts are fitted and each part's material colour. Everything the
 * renderer and the motion read; nothing here is stored.
 *
 * <p>Units are model pixels (1/16 block) on a quarter-pixel grid. The frame: the bore axis runs along
 * z with the muzzle toward -z, the rear of the receiver near z = 0, y up, x to the gun's right.
 *
 * @param action   the action part's variant ({@code self_loading}, {@code bolt}, {@code lever}, ...),
 *                 or {@code none}
 * @param slide    whether the action is a slide (role A) rather than a bolt group (role K)
 * @param len      barrel length
 * @param r        barrel radius (half the outer diameter)
 * @param bore     bore radius
 * @param mag      the detachable magazine in the gun, or null
 * @param surfaces each part's surface kind, from its material
 * @param woods    each wooden part's own bark, a low-contrast copy of its log's side ({@link GunWood})
 * @param glow     the barrel's glow as a block light level (0 cold): {@code Incandescence} of the gun's heat
 * @param rounds   rounds held, chamber included
 * @param electric whether it is a pulse gun: a pulse barrel and a seat, and it carries a cell bay
 * @param pulse    a pulse gun's seat as it is now (null for any other gun)
 * @param cell     the battery's state of charge, 0 to 1, or -1 with no battery loaded
 */
record GunView(GunLayout.Type type, String action, boolean slide, float len, float r, float bore, float len2, float r2,
               Map<String, Integer> colours, Map<String, String> variants, Map<String, Surface> surfaces, Map<String, ResourceLocation> woods, int glow,
               MagazineSize mag, int rounds, boolean electric, Pulse pulse, float cell, Optic optic) {

    private static final int BARE = 0xFFB4B4B8;

    /** A scope's measures: tube diameter and eye relief (mm), and its zoom. */
    record Optic(float tubeMm, float reliefMm, float zoom) {
        static final Optic REST = new Optic(32f, GunTuning.GUN_SCOPE_RELIEF_REF_MM, 2.5f);

        static Optic of(GearBuild design, GearType type) {
            GearBuild.Fill part = design.fill("sight");
            GearBake.View view = part == null ? null : GearBake.View.of(part, GearData.known());
            if (view == null || !view.variant().map(v -> v.name().equals("scope")).orElse(false))
                return REST;
            return new Optic(view.axis("tube_diameter"), view.axis("eye_relief"), view.axis("zoom"));
        }
    }

    /** A view with the scope at rest. */
    GunView(GunLayout.Type type, String action, boolean slide, float len, float r, float bore, float len2, float r2,
            Map<String, Integer> colours, Map<String, String> variants, Map<String, Surface> surfaces, Map<String, ResourceLocation> woods, int glow,
            MagazineSize mag, int rounds, boolean electric, Pulse pulse, float cell) {
        this(type, action, slide, len, r, bore, len2, r2, colours, variants, surfaces, woods, glow, mag, rounds, electric, pulse, cell, Optic.REST);
    }

    /** This view with a scope of these measures. */
    GunView with(Optic o) {
        return new GunView(type, action, slide, len, r, bore, len2, r2, colours, variants, surfaces, woods, glow, mag, rounds, electric, pulse, cell, o);
    }

    /**
     * A pulse gun's seat as it looks now.
     *
     * @param angle the drum's or wheel's turn, degrees
     * @param lit   chambers of a cylinder lit, or a bank's charge in chambers (0 to 6)
     * @param heat  the barrel's heat, 0 to 1
     * @param beam  the beam colour the drawing was given, an RGB
     * @param hot    a core breech's cores are hot from the last shot (they glow red until it is vented)
     * @param charge a hold charge's or pump charge's build, 0 to 1 (a pump's count over its most), or -1 with neither fitted: it sets the
     *              colour of the seat's lit lamps (green, yellow, red, blinking red)
     */
    record Pulse(float angle, float lit, float heat, int beam, float charge, boolean hot) {
        static final Pulse REST = new Pulse(0f, 6f, 0f, 0x3F7FFF, -1f, false);
    }

    /** This view with the seat shown as {@code p}: a preview animates the drum and the wheel this way. */
    GunView with(Pulse p) {
        return new GunView(type, action, slide, len, r, bore, len2, r2, colours, variants, surfaces, woods, glow, mag, rounds, electric, p, cell, optic);
    }

    /** What a part's material looks like on the surface, which picks its tile: grain only on wood, brushing only on metal. */
    public enum Surface {
        METAL, WOOD, POLYMER, GLASS, OTHER;

        public static Surface of(Material m) {
            if (m == null)
                return METAL;
            Material.Kind kind = m.kind().orElse(Material.Kind.METAL);
            // See-through is the material's: anything with the transparent trait (glass, a crystal, ice, slime, honey) is, wherever it is on a gun.
            if (m.traits().contains(Material.Trait.TRANSPARENT))
                return GLASS;
            if (kind == Material.Kind.METAL || kind == Material.Kind.METALLOID)
                return METAL;
            if (kind == Material.Kind.ORGANIC && m.traits().contains(Material.Trait.FIBROUS))
                return WOOD;
            return kind == Material.Kind.POLYMER ? POLYMER : OTHER;
        }
    }

    /**
     * The layer letter of the part in {@code socket}: the type's letter for the socket, told apart by the part where one socket holds
     * several old roles (a slide or a bolt in the action, a cylinder, tube, belt or box in the feed).
     */
    static String letter(GearBuild design, GearType type, String socket, GearBuild.Fill fill) {
        String part = fill.part().getPath();
        if (socket.equals("action") || socket.equals("feed")) {
            switch (part) {
                case "slide": return "A";
                case "bolt": return "K";
                case "cylinder": return "F";
                case "magazine_tube": return "E";
                case "belt_feed": return "Y";
                case "box_feed": return "b";
                default: break;
            }
        }
        var carried = type.carried();
        if (carried.has("letters"))
            for (var e : carried.getAsJsonObject("letters").entrySet())
                if (e.getValue().getAsString().equals(socket))
                    return e.getKey();
        return socket;
    }

    /** The client's level, in a class of its own so that reading a view with no client (the dev audit) never loads the client's classes. */
    private static final class Live {
        static net.minecraft.world.level.Level level() {
            return Minecraft.getInstance().level;
        }
    }

    static GunView of(ItemStack stack) {
        return of(stack, Live.level(), null, ClientMaterials.get(), true);
    }

    /**
     * The view of {@code stack} in {@code level} (null: no world, so a cold barrel and a battery with no clock). {@code temperature} overrides the
     * barrel's heat in Tu when not null, and {@code materials} are the loaded materials, {@code textures} false skips the bark textures: the dev audit reads every gun without a world or a client.
     */
    static GunView of(ItemStack stack, net.minecraft.world.level.Level level, Float temperature, Map<ResourceLocation, Material> materials, boolean textures) {
        GearBuild design = ModularStacks.build(stack);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.types().get(design.type());
        Map<String, Integer> colours = new HashMap<>();
        Map<String, String> variants = new HashMap<>();
        MagazineSize mag = stack.get(FWeapons.MAGAZINE_SIZE.get());
        int rounds = GunAmmo.count(stack);
        if (design == null || type == null)
            return bare(stack, mag, rounds);
        Map<String, Surface> surfaces = new HashMap<>();
        Map<String, ResourceLocation> woods = new HashMap<>();
        // The sockets that take the bore's heat and glow with it: the type's own list.
        java.util.Set<String> hot = new java.util.HashSet<>();
        if (type.carried().has("hot"))
            type.carried().getAsJsonArray("hot").forEach(e -> hot.add(e.getAsString()));
        float tu = temperature != null ? temperature : level == null ? 0f : GunCondition.temperature(stack, level).value();
        int glow = Incandescence.light(tu);
        // A part cut from a generic form (a grip) names no tree: it takes the species of the gun's planks (the stock).
        String species = design.fills().stream().map(GearBuild.Fill::form).filter(f -> f.endsWith("_planks")).findFirst().orElse(null);
        for (var entry : design.sockets().entrySet()) for (GearBuild.Fill p : entry.getValue()) {
            String role = letter(design, type, entry.getKey(), p);
            Material material = materials.get(GearBake.main(p, data));
            Surface surface = Surface.of(material);
            surfaces.put(role, surface);
            if (surface == Surface.WOOD) {
                String cut = species != null && !p.form().endsWith("_planks") ? species : p.form();
                // The audit has no texture manager: the species the bark is cut from stands in for it.
                ResourceLocation bark = textures ? GunWood.texture(material, cut) : ResourceLocation.fromNamespaceAndPath("audit", cut);
                if (bark != null)
                    woods.put(role, bark);
            }
            int rgb = MaterialColors.of(p);
            if (glow > 0 && hot.contains(entry.getKey()) && material != null && Incandescence.glows(material))
                rgb = GlowColours.heated(rgb, tu);
            colours.put(role, 0xFF000000 | rgb);
            GearPart def = data.parts().get(p.part());
            String variant = p.variant();
            if (variant.isEmpty() && def != null && !def.variants().isEmpty())
                variant = def.variants().getFirst().name();
            // The resonance weight has no variants: its place along the barrel (axis position, percent) rides in the variant slot.
            if (role.equals("P"))
                variant = Integer.toString(Math.round(p.axis("position", 50f)));
            variants.put(role, variant);
        }
        // A barrel's jacket is a slot of the barrel, drawn as the jacket layer (letter J) in the jacket's own material.
        GearBuild.Fill jacketed = design.fill("barrel");
        if (jacketed != null && jacketed.materials().get("jacket") != null) {
            ResourceLocation jacket = jacketed.materials().get("jacket");
            colours.put("J", 0xFF000000 | MaterialColors.of(jacket));
            surfaces.put("J", Surface.of(materials.get(jacket)));
        }
        // A grip's wrap is a slot of the grip, drawn as the sleeve layer (letter Gw) in the wrap's own material.
        GearBuild.Fill gripPart = design.fill("grip");
        if (gripPart != null && gripPart.materials().get("wrap") != null) {
            ResourceLocation wrap = gripPart.materials().get("wrap");
            colours.put("Gw", 0xFF000000 | MaterialColors.of(wrap));
            surfaces.put("Gw", Surface.of(materials.get(wrap)));
        }
        // A stock's pad (its second material, the wrap over the cheek and wrist) is drawn as bands in its own material (letter iw).
        GearBuild.Fill stockPart = design.fill("stock");
        if (stockPart != null && stockPart.materials().get("pad") != null) {
            ResourceLocation pad = stockPart.materials().get("pad");
            colours.put("iw", 0xFF000000 | MaterialColors.of(pad));
            surfaces.put("iw", Surface.of(materials.get(pad)));
        }
        // A beam lens is its lens material (glass or a crystal, see-through) in a standard steel housing (letter lh).
        if (design.fill("beam_lens") != null) {
            var housing = design.fill("beam_lens").materials().get("housing");
            colours.put("lh", housing == null ? 0xFF8A8F96 : 0xFF000000 | MaterialColors.of(housing));
            surfaces.put("lh", Surface.METAL);
        }
        io.github.soundgoodizerfan.feedback.weapon.GunKind declared = io.github.soundgoodizerfan.feedback.weapon.GunKind.of(type);
        String tool = declared == io.github.soundgoodizerfan.feedback.weapon.GunKind.LAUNCHER ? "launcher"
                : declared == io.github.soundgoodizerfan.feedback.weapon.GunKind.CASTER ? "caster" : null;
        GunLayout.Type kind = tool != null ? GunLayout.Type.LONG_GUN : GunLayout.Type.of(variants.getOrDefault("R", ""));
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun) {
            // A pulse gun has no action and no slide: a frame, a cell bay, a seat, and a pulse barrel.
            GearBuild.Fill barrelPart = design.fill("barrel");
            GearBake.View barrelView = barrelPart == null ? null : GearBake.View.of(barrelPart, data);
            float[] eb = new float[3];
            if (barrelView != null) {
                float metres = barrelView.axis(BarrelGeometry.LENGTH), boreMm = barrelView.axis("bore");
                eb[0] = snap(Math.max(1.5f, Math.min(metres * 20f, 16f)), 0.25f);
                eb[1] = snap(Math.max(0.75f, Math.min(0.5f + boreMm * 0.04f, 1.5f)), 0.125f);
                eb[2] = snap(Math.max(0.125f, Math.min(boreMm * 0.04f, eb[1] - 0.125f)), 0.125f);
            }
            net.minecraft.world.item.ItemStack battery = io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.cell(stack);
            var state = battery.isEmpty() ? null : io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.state(battery);
            float soc = state == null ? -1f : io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.stateOfCharge(state);
            long game = level == null ? 0L : level.getGameTime();
            float spin = io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.spinShown(stack, game);
            float angle = variants.getOrDefault("s", "").equals("flywheel") ? (System.currentTimeMillis() % 100_000L) * 0.36f * spin * 3f
                    : io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.chamberIndex(stack) * 60f;
            float lit = variants.getOrDefault("s", "").equals("cylinder")
                    ? io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.chambersShown(stack, game)
                    : io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.bankShown(stack, game) * 6f;
            float charge = -1f;
            if (variants.containsKey("h"))
                charge = io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.holdShare(stack, game);
            if (variants.containsKey("p"))
                charge = Math.max(charge, io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.pumps(stack)
                        / (float) io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.EGUN_PUMP_MAX);
            Pulse pulse = new Pulse(angle % 360f, lit, io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.heatFraction(stack, level),
                    design.colour(), charge, io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun.hot(stack));
            return new GunView(kind, "none", false, eb[0], eb[1], eb[2], 0, 0, colours, variants, surfaces, woods, 0, null, 0, true, pulse, soc).with(Optic.of(design, type));
        }
        if (tool != null) {
            // A launcher is drawn from its barrel; a caster from its tank (length: centimetres) and nozzle (bore: millimetres).
            if (tool.equals("launcher")) {
                float[] lb = barrel(design.fill("barrel"));
                return new GunView(kind, tool, false, lb[0], lb[1], lb[2], 0, 0, colours, variants, surfaces, woods, glow, null, rounds, false, null, -1f);
            }
            GearBake.View tr = design.fill("tank") == null ? null : GearBake.View.of(design.fill("tank"), data);
            GearBake.View nr = design.fill("nozzle") == null ? null : GearBake.View.of(design.fill("nozzle"), data);
            float tankLen = tr != null ? snap(Math.max(5f, Math.min(tr.axis("length") * 0.5f, 20f)), 0.25f) : 10f;
            float tankR = tr != null ? snap(1f + tr.axis("wall") * 0.0625f, 0.125f) : 1.25f;
            float outR = nr != null ? snap(0.25f + nr.axis("bore") * 0.0625f, 0.125f) : 0.5f;
            // The frame decides how the tank and pipe sit: a lance's pipe is long and the tank hangs under it, a pack's wand is short and the tank is behind.
            String frame = variants.getOrDefault("S", "squirt_frame");
            float tip = frame.equals("lance_frame") ? Math.max(14f, tankLen - 1f) : frame.equals("backpack_frame") ? 7f : Math.max(tankLen - 6f, 1f) + 4f;
            return new GunView(kind, tool, false, tip, outR, outR * 0.5f, frame.equals("backpack_frame") ? Math.min(tankLen, 12f) : tankLen, tankR,
                    colours, variants, surfaces, woods, glow, null, 0, false, null, -1f);
        }
        boolean slide = colours.containsKey("A");
        String action = slide ? variants.getOrDefault("A", "self_loading")
                : colours.containsKey("K") ? variants.getOrDefault("K", "bolt") : "none";
        float[] b = barrel(design.fill("barrel"));
        // A pistol barrel sits inside the slide (half 0.875 wide, 0.75 tall); wider than 0.625 it shares or pokes through the slide's faces.
        if (kind == GunLayout.Type.HANDGUN && slide && b[0] > 0) {
            b[1] = Math.min(b[1], 0.625f);
            b[2] = Math.min(b[2], b[1] - 0.125f);
        }
        float[] d = barrel(design.fill("second_barrel"));
        return new GunView(kind, action, slide, b[0], b[1], b[2], d[0], d[1], colours, variants, surfaces, woods, glow, mag, rounds, false, null, -1f)
                .with(Optic.of(design, type));
    }

    /**
     * A gun item with no design (creative tab, JEI, the web wiki): unpainted, in the shape of its own item, so the four read apart.
     * A firearm is a self-loading pistol, a pulse gun a cylinder handgun, a launcher a spring launcher, a caster a squirt frame.
     * Each of these types has exactly one item, so the item says which.
     */
    private static GunView bare(ItemStack stack, MagazineSize mag, int rounds) {
        Map<String, Integer> colours = new HashMap<>();
        Map<String, String> variants = new HashMap<>();
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun) {
            bare(colours, "R", "B", "s", "G", "T");
            variants.put("s", "cylinder");
            return new GunView(GunLayout.Type.HANDGUN, "none", false, 5f, 0.75f, 0.25f, 0, 0, colours, variants,
                    Map.of(), Map.of(), 0, mag, rounds, true, Pulse.REST, -1f);
        }
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularLauncher) {
            bare(colours, "S", "B", "W", "P");
            variants.put("W", "spring_seat");
            return new GunView(GunLayout.Type.LONG_GUN, "launcher", false, 10f, 0.875f, 0.5f, 0, 0, colours, variants,
                    Map.of(), Map.of(), 0, mag, rounds, false, null, -1f);
        }
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularCaster) {
            bare(colours, "S", "T", "N", "V");
            variants.put("S", "squirt_frame");
            return new GunView(GunLayout.Type.LONG_GUN, "caster", false, 6f, 0.5f, 0.25f, 8f, 0.75f, colours, variants,
                    Map.of(), Map.of(), 0, mag, 0, false, null, -1f);
        }
        bare(colours, "R", "B", "A", "T", "G");
        return new GunView(GunLayout.Type.HANDGUN, "self_loading", true, 4f, 0.625f, 0.25f, 0, 0, colours, variants,
                Map.of(), Map.of(), 0, mag, rounds, false, null, -1f);
    }

    private static void bare(Map<String, Integer> colours, String... roles) {
        for (String role : roles)
            colours.put(role, BARE);
    }

    /**
     * {length, radius, bore radius} in model pixels (1/16 block), zeros when the role is empty. Guns
     * are drawn in Minecraft's own proportions, not to scale: a barrel's length maps to 20 px per metre
     * and its diameter to a quarter pixel per millimetre over a floor, so a pistol is about 9 px long
     * and a rifle 25 to 30 (numbers taken from Scorched Guns' models, GPL-3.0, read for proportions
     * only). Radii snap to an eighth of a pixel so every face lands on the half-pixel texel grid.
     */
    private static float[] barrel(GearBuild.Fill part) {
        GearBake.View role = part == null ? null : GearBake.View.of(part, GearData.known());
        if (role == null)
            return new float[3];
        float metres = role.axis(BarrelGeometry.LENGTH);
        float outerMm = role.axis(BarrelGeometry.OUTER), boreMm = role.axis(BarrelGeometry.BORE);
        float length = snap(Math.max(1.5f, Math.min(metres * 20f, 16f)), 0.25f);
        float r = snap(Math.max(0.5f, Math.min(0.25f + outerMm * 0.025f, 1.25f)), 0.125f);
        float bore = snap(Math.max(0.125f, Math.min(boreMm * 0.04f, r - 0.125f)), 0.125f);
        return new float[]{length, r, bore};
    }

    static float snap(float v, float grid) {
        return Math.round(v / grid) * grid;
    }

    boolean has(String letter) {
        return colours.containsKey(letter);
    }

    int colour(String letter) {
        return colours.getOrDefault(letter, BARE);
    }

    Surface surface(String letter) {
        return surfaces.getOrDefault(letter, Surface.METAL);
    }

    /** The bark image a wooden part draws with, or null for the sheet's grain. */
    ResourceLocation wood(String letter) {
        return woods.get(letter);
    }

    String variant(String letter) {
        return variants.getOrDefault(letter, "");
    }

    /** Whether it is a launcher or a fluid caster: drawn from its own parts by {@link GunDraw#tool}, not as a firearm. */
    boolean tool() {
        return action.equals("launcher") || action.equals("caster");
    }

    boolean longGun() {
        return type != GunLayout.Type.HANDGUN;
    }

    /** A handgun on a hammer action with no slide: a revolver or derringer frame. */
    boolean openFrame() {
        return type == GunLayout.Type.HANDGUN && !slide;
    }

    /** Whether the action cycles itself, so it locks open on the last round. */
    boolean selfLoading() {
        return action.equals("self_loading") || action.equals("automatic");
    }

    /** The detachable box magazine, if one is in and the gun takes one. */
    boolean boxMagazine() {
        return mag != null && mag.feed() == GunLayout.Feed.BOX && !has("F") && !has("E") && !has("b");
    }

    /** Where the hand holds the gun: the grip's middle, or a long gun's wrist. */
    float[] hand() {
        return switch (type) {
            case HANDGUN -> openFrame() ? new float[]{0, -3.25f, 1.25f} : new float[]{0, -3.25f, 0f};
            case LONG_GUN -> new float[]{0, -1.5f, 6.75f};
            case MACHINE_GUN -> new float[]{0, -2.75f, 7.75f};
        };
    }

    /** Half the receiver's width. */
    float halfWidth() {
        return switch (type) {
            case HANDGUN -> 0.875f;
            case LONG_GUN -> 0.75f;
            case MACHINE_GUN -> 1f;
        };
    }

    /** Rear of the receiver, where a stock starts. */
    float back() {
        return switch (type) {
            case HANDGUN -> 0.5f;
            case LONG_GUN -> 5.5f;
            case MACHINE_GUN -> 9f;
        };
    }

    /** Top of the receiver or slide, where a sight sits. */
    float top() {
        if (tool())
            return action.equals("launcher") ? 2.0f : variant("S").equals("lance_frame") ? 1.5f : variant("S").equals("backpack_frame") ? 1.0f : 3.0f; // the fit adds 1.75 (a gun with a sight role; "S" is the receiver here): the drawing's top
        return switch (type) {
            case HANDGUN -> openFrame() ? 1f : 0.75f;
            case LONG_GUN -> slide ? 1.5f : 1f;
            case MACHINE_GUN -> 1.75f;
        };
    }

    /** A pistol slide's front: the slide covers the barrel up to here. */
    float slideFront() {
        return 6f;
    }

    /** Where the muzzle is: the barrel's end, or a pistol slide's face when the barrel ends inside it. */
    float muzzle() {
        if (type == GunLayout.Type.HANDGUN)
            return slide ? Math.max(len, slideFront()) : len + 3.5f;
        return len;
    }

    /** Height of the bore's axis at the muzzle, in model pixels: a caster's pipe rides at the height its frame sets; other guns' bores sit on the origin. */
    float muzzleY() {
        if (!action.equals("caster"))
            return 0f;
        return variant("S").equals("lance_frame") ? 1.5f : 0.25f;
    }

    /** Front of an optic's mount. */
    float opticZ() {
        return switch (type) {
            case HANDGUN -> openFrame() ? -1.5f : -2f;
            case LONG_GUN -> 0.5f;
            case MACHINE_GUN -> 1.75f;
        };
    }

    float scopeLength() {
        return type == GunLayout.Type.HANDGUN ? 3f : 4.5f;
    }

    /** The scope's size against its full-size drawing: what every width of it is multiplied by. */
    float scopeSize() {
        return optic.tubeMm() / GunTuning.GUN_SCOPE_TUBE_REF_MM;
    }

    /** The height of a scope's axis: its eyepiece clears the mount, on a grid line so the snapped bells sit evenly about it. */
    float scopeAxis() {
        return (float) Math.ceil((mount() + 0.125f + 0.875f * scopeSize()) / GunModelFile.GRID) * GunModelFile.GRID;
    }

    /** The scope lens's plane: a hair behind the rear bell's end face as drawn (the bell is a solid box, so a lens inside it is hidden). */
    float lensZ() {
        return snap(opticZ() - 0.5f + scopeLength() + 1f, GunModelFile.GRID) + 0.03125f;
    }

    /** Whether it aims by its iron sights: nothing on top takes their place (a laser hangs under the barrel). */
    boolean ironSights() {
        return !tool() && (!has("S") || variant("S").equals("laser"));
    }

    /** Whether the seat stands proud of the receiver on the center line (a flywheel's disc), so sights are carried over it. */
    boolean raisedSights() {
        return electric && variant("s").equals("flywheel");
    }

    /** What a sight stands on: the receiver's top, or a riser's over a flywheel. */
    float mount() {
        if (!raisedSights())
            return top();
        float disc = (float) Math.ceil(GunDraw.flywheelTop(this) / GunModelFile.GRID) * GunModelFile.GRID;
        return ironSights() ? disc : disc + RISER_CAP;
    }

    /** Thickness of the plate an optic stands on over a flywheel. */
    static final float RISER_CAP = 0.5f;

    /** Half the width of the lens window, pixels. */
    float lensHalf() {
        return 0.75f * scopeSize();
    }

    /** The angle the lens window spans from the eye, degrees: the field of view a zoom of 1 would show in it. */
    float lensAngle() {
        return (float) Math.toDegrees(2 * Math.atan(lensHalf() / (eye()[2] - lensZ())));
    }

    /** Front of a long gun's rear iron sight. */
    float rearSight() {
        return type == GunLayout.Type.MACHINE_GUN ? back() - 3.5f : back() - 2f;
    }

    /**
     * Where the eye goes when aimed, in model pixels: on the line of sight, a little behind the rear
     * sight or the optic's eyepiece. Aiming moves the gun so this point is the camera, the way Scorched
     * Guns places its iron-sight and scope cameras: so the eye looks down the sights and the receiver is
     * behind it, never filling the screen.
     */
    float[] eye() {
        float z;
        if (!ironSights())
            z = variant("S").equals("scope") ? lensZ() + 2f * optic.reliefMm() / GunTuning.GUN_SCOPE_RELIEF_REF_MM : opticZ() + 3.5f;
        else if (type == GunLayout.Type.HANDGUN)
            z = 3.5f;
        else
            z = rearSight() + 3.5f;
        return new float[]{0f, sightLine(), z};
    }

    /**
     * The height of the line of sight above the bore: what aiming lines up with the middle of the screen. It is measured on the sights as
     * drawn, after the half-pixel grid ({@link GunModelFile#snap}) has moved them: level with the top of the rear notch and of the front
     * post on iron sights, the middle of a reflex's window, and clear of whatever stands on the center line. {@link GunModelCheck} fails
     * on a gun whose own parts cross it.
     */
    float sightLine() {
        if (action.equals("launcher"))
            return switch (variant("W")) { // over the steam seat's chimney, the solenoid's terminal, or the seat's bands
                case "steam_seat" -> 5.75f;
                case "solenoid_seat" -> 4.25f;
                default -> 3.75f;
            };
        if (action.equals("caster"))
            return switch (variant("S")) { // over the wand, the valve wheel, or the tank's bands
                case "backpack_frame" -> 2.25f;
                case "lance_frame" -> 3.75f;
                default -> snap(1.875f + 2f * r2, GunModelFile.GRID) + 0.25f;
            };
        if (!ironSights())
            return switch (variant("S")) {
                case "scope" -> scopeAxis();
                case "rangefinder" -> snap(mount() + 1.125f, GunModelFile.GRID) + 0.25f; // over its housing
                default -> snap(mount() + 0.25f, GunModelFile.GRID) + 0.5f;
            };
        if (openFrame())
            return Math.max(1.5f, mount()) + 0.25f; // no rear sight: over the hammer or the top rail
        return snap(mount(), GunModelFile.GRID) + 1f;
    }

    /** Top of the drawing, for fitting it in a box. */
    float height() {
        return Math.max(top() + (has("S") ? 1.75f : 0.5f), sightLine() + 0.25f);
    }

    /** How far forward of the muzzle the furthest muzzle device reaches. */
    float muzzleReach() {
        float reach = 0;
        if (has("N"))
            reach += 1.5f;
        if (has("M"))
            reach += 4.5f;
        if (has("a"))
            reach = Math.max(reach, 6.5f);
        return reach;
    }

    /** Rearmost point: slide back, stock butt. */
    float rear() {
        if (tool())
            return action.equals("launcher") ? 14.25f : variant("S").equals("lance_frame") ? 14.75f : variant("S").equals("backpack_frame") ? 10f + len2 : 8.75f;
        return type == GunLayout.Type.HANDGUN ? 1.75f : back() + 10f;
    }

    /** Lowest point: grip butt or the bottom of the magazine. */
    float bottom() {
        float base = type == GunLayout.Type.HANDGUN ? -5.75f : -4f;
        if (boxMagazine() && longGun())
            base = Math.min(base, -1f - magLength() - 0.5f);
        return base;
    }

    /** A box magazine's body length below its well (a handgun's hangs below the grip only when extended). */
    float magLength() {
        if (mag == null)
            return 0;
        boolean pistol = type == GunLayout.Type.HANDGUN;
        return switch (mag) {
            case SMALL -> pistol ? 0f : 1.5f;
            case STANDARD, DRUM, BELT -> pistol ? 0f : 2.5f;
            case EXTENDED -> pistol ? 2f : 4.5f;
        };
    }
}
