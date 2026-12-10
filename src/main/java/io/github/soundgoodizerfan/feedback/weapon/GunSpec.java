// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A built gun as the physics reads it: the {@link GearBuild} of a gun, with the receiver's
 * variant, the action and feed kinds, the barrel's real shape and the fitted options pulled out of
 * its parts. Not stored and not a second design:
 * the design on the stack is the only record, and this is what {@link #of} reads off it.
 *
 * <p>It is also where the round-dependent physics lives, <em>moved</em> from the retired
 * {@code GunDesign} and not rewritten: {@link #bake(Map, Cartridge)} derives every figure of this
 * gun firing one round. The same parts in the same materials bake the same figures as they did
 * before the gun was a tool type. A pure function; nothing keys on an id.
 *
 * <p>What it models is interior ballistics cut down to three things a player can act on: the
 * chamber's rating (its metal and its wall), the pressure the charge makes, and how long the
 * barrel is that the pressure acts over (guns spec 3.2 and 3.3).
 *
 * @param material the barrel's metal.
 * @param barrel   the barrel's real shape: its part's {@code axes}.
 * @param sight    iron without a sight part, else the sight part's variant.
 * @param parts    the metals of the other parts.
 * @param layout   the receiver's variant, the action and the feed.
 * @param fittings the options fitted (suppressor, brake, vent, shroud, eddy sleeve), each to its metal.
 * @param traits   what the gun's parts give it (blowback, a bolt lockup, a belt feed...), which reshape the
 *                 figures it bakes ({@link ModularTraits#gunBaked}).
 */
public record GunSpec(ResourceLocation material, BarrelGeometry barrel, Sight sight, Parts parts,
                      GunLayout layout, Map<ResourceLocation, ResourceLocation> fittings, List<ModularTraits.Active> traits, Hand hand) {

    public static final int MIN_BORE_MM = 5, MAX_BORE_MM = 20;

    /** The sockets of the gun type ({@code modular/type/gun.json}). The action socket holds a slide or a bolt, the feed socket a cylinder, tube, belt or box. */
    private static final String BARREL = "barrel", SECOND = "second_barrel", RECEIVER = "receiver", ACTION = "action", TRIGGER = "trigger",
            GRIP = "grip", FEED = "feed", SIGHT = "sight", STOCK = "stock", FOREGRIP = "foregrip";
    private static final List<String> FITTED = List.of("suppressor", "muzzle_brake", "eddy_sleeve", "vent", "shroud");
    /** Add-ons that are no fitting but still hang their metal on the gun: counterweight, bayonet, bipod, selector, resonance weight. */
    private static final List<String> HUNG = List.of("counterweight", "bayonet", "bipod", "selector", "resonance");

    private static GearData data() {
        return GearData.known();
    }

    /** The name of the fill's variant; empty when it has none. */
    private static String variantOf(GearBuild.Fill fill) {
        GearBake.View v = GearBake.View.of(fill, data());
        return v == null ? "" : v.variant().map(GearPart.Variant::name).orElse("");
    }

    private static ResourceLocation metal(GearBuild.Fill fill) {
        return GearBake.main(fill, data());
    }

    /** The metal of the fill's material slot {@code name}, or null. */
    private static Material slotMaterial(GearBuild.Fill fill, String name, Map<ResourceLocation, Material> materials) {
        GearPart part = data().parts().get(fill.part());
        ResourceLocation id = part == null ? fill.materials().get(name) : GearBake.material(part, fill, name);
        return id == null ? null : materials.get(id);
    }

    /** Whether the type is a powder gun: ranged, with no tank, piston or seat to make it a caster, launcher or electric gun. */
    private static boolean powder(GearType type) {
        return type != null && type.behaviour().equals("ranged") && !type.sockets().containsKey("tank")
                && !type.sockets().containsKey("piston") && !type.sockets().containsKey("seat");
    }

    private static boolean isSlide(GearBuild.Fill action) {
        return action.part().getPath().equals("slide");
    }

    /** The feed fill of the gun, or null; its part says whether it is a cylinder, tube, belt or box. */
    private static GunLayout.Feed feedKind(GearBuild.Fill feed) {
        return switch (feed.part().getPath()) {
            case "cylinder" -> GunLayout.Feed.CYLINDER;
            case "magazine_tube" -> GunLayout.Feed.TUBE;
            case "box_feed" -> GunLayout.Feed.BOX;
            default -> GunLayout.Feed.BELT;
        };
    }

    /** Whether the gun has the trait {@code id}. */
    public boolean has(String id) {
        return traits.stream().anyMatch(a -> a.id().equals(id));
    }

    /** Whether the option {@code f} is fitted. */
    public boolean has(ResourceLocation f) {
        return fittings.containsKey(f);
    }

    /**
     * What the player looks through: how far in aiming zooms, and how long it takes to come up. A scope's is its {@code zoom} axis
     * through its lens: the view closes to {@code 1 / (zoom * transmission)} of the field.
     */
    public record Sight(String name, float fov, int raiseMs) {
        public static final Sight IRON = new Sight("IRON", GunTuning.GUN_SIGHT_FOV_IRON, GunTuning.GUN_SIGHT_MS_IRON);
        public static final Sight REFLEX = new Sight("REFLEX", GunTuning.GUN_SIGHT_FOV_REFLEX, GunTuning.GUN_SIGHT_MS_REFLEX);

        /**
         * A scope at {@code zoom} times, its lens passing {@code transmission} (0 to 1) of the light, on a tube of {@code tubeMm}
         * held {@code reliefMm} from the eye: a wide tube and a near eye are both slower to bring up.
         */
        public static Sight scope(float zoom, float transmission, float tubeMm, float reliefMm) {
            float wide = (tubeMm - GunTuning.GUN_SCOPE_TUBE_NARROW_MM) / (GunTuning.GUN_SCOPE_TUBE_WIDE_MM - GunTuning.GUN_SCOPE_TUBE_NARROW_MM);
            float tube = GunTuning.GUN_SCOPE_RAISE_NARROW + wide * (GunTuning.GUN_SCOPE_RAISE_WIDE - GunTuning.GUN_SCOPE_RAISE_NARROW);
            float relief = (float) Math.pow(GunTuning.GUN_SCOPE_RELIEF_REF_MM / Math.max(1f, reliefMm), GunTuning.GUN_SCOPE_RAISE_RELIEF_POWER);
            return new Sight("SCOPE", 1f / Math.max(1f, zoom * transmission), Math.round(GunTuning.GUN_SIGHT_MS_SCOPE * tube * relief));
        }
    }

    /** Barrel length, named so a designation can say "short" (read off the real length, never chosen). */
    public enum Band {
        SHORT(GunTuning.GUN_BARREL_SHORT_M), MEDIUM(GunTuning.GUN_BARREL_MEDIUM_M), LONG(GunTuning.GUN_BARREL_LONG_M);

        private final float metres;

        Band(float metres) {
            this.metres = metres;
        }

        public float metres() {
            return metres;
        }
    }

    /**
     * The materials of the parts off the barrel. {@code slide} is whatever the action works -- a
     * slide or a bolt.
     *
     * @param feed   the metal of the feed's own part (a cylinder, a tube, a belt) when the gun has one.
     * @param second a double gun's other barrel, with its own metal and real shape: it weighs, and
     *               every other shot is fired down it ({@link #firing}).
     * @param slid   whether the action is a slide that carries the breech (a slide pistol); otherwise the receiver holds it.
     * @param hold   the grip variant's multiplier on the friction the hand gets from the grip.
     * @param hung   the add-ons that only weigh here (what they do is their trait's).
     */
    public record Parts(ResourceLocation slide, ResourceLocation trigger, ResourceLocation grip, ResourceLocation receiver,
                        Optional<ResourceLocation> feed, Optional<Second> second, float hold, boolean slid, List<Hung> hung) {
        Parts withSecond(Optional<Second> s) {
            return new Parts(slide, trigger, grip, receiver, feed, s, hold, slid, hung);
        }
    }

    /** An add-on's metal and how much of it there is. */
    public record Hung(ResourceLocation material, float metalMb) {
    }

    private static List<Hung> hung(GearBuild design) {
        List<Hung> out = new ArrayList<>();
        for (String socket : HUNG) {
            GearBuild.Fill p = design.fill(socket);
            if (p != null)
                out.add(new Hung(metal(p), GunOptions.ofForm(p.part().getPath()).map(GunOption::metalMb).orElse(GunTuning.GUN_RESONANCE_METAL_MB)));
        }
        return out;
    }

    /**
     * The metals that hold the gun steady, found once at the bake: a stock's core and pad and its variant's length, a bipod's leg, a foregrip's
     * frame and its variant's leverage. Any of them is null when the gun has no such part.
     */
    public record Hand(float stockLength, Material core, Material pad, Material bipod, float leverage, Material foregrip) {
        static final Hand NONE = new Hand(1f, null, null, null, 1f, null);

        /** Kick and spread multipliers braced and still with a bipod folded: the stock alone; 1 and 1 without one. */
        public HandlingPhysics.Brace bracedFolded() {
            if (core == null)
                return new HandlingPhysics.Brace(1f, 1f);
            return HandlingPhysics.stock(stockLength, core, pad);
        }

        /** Kick and spread multipliers braced and still: the stock and the bipod together; 1 and 1 with neither. */
        public HandlingPhysics.Brace braced() {
            float kick = 1f, spread = 1f;
            if (core != null) {
                var b = HandlingPhysics.stock(stockLength, core, pad);
                kick *= b.kick();
                spread *= b.spread();
            }
            if (bipod != null) {
                var b = HandlingPhysics.bipod(bipod);
                kick *= b.kick();
                spread *= b.spread();
            }
            return new HandlingPhysics.Brace(kick, spread);
        }
    }

    public static Hand hand(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        GearBuild.Fill stock = design.fill(STOCK), bipod = design.fill("bipod"), fore = design.fill(FOREGRIP);
        Material core = null, pad = null;
        float length = 1f, leverage = 1f;
        if (stock != null) {
            core = slotMaterial(stock, "core", materials);
            pad = slotMaterial(stock, "pad", materials);
            GearBake.View v = GearBake.View.of(stock, data());
            length = v == null ? 1f : v.param("length", 1f);
        }
        if (fore != null) {
            GearBake.View v = GearBake.View.of(fore, data());
            leverage = v == null ? 1f : v.param("leverage", 1f);
        }
        return new Hand(length, core, pad, bipod == null ? null : materials.get(metal(bipod)), leverage, fore == null ? null : materials.get(metal(fore)));
    }

    /** A double gun's other barrel: its metal, and its shape as machined. */
    public record Second(ResourceLocation material, BarrelGeometry built) {
    }

    /** Whether this gun has two barrels side by side. */
    public boolean doubled() {
        return parts.second().isPresent();
    }

    /**
     * The gun as the next shot sees it: a double fires its first barrel with two rounds in and its
     * second with one, so the round count says which barrel is loaded. Swapping the two keeps the
     * mass the same, because both tubes are always weighed.
     */
    public GunSpec firing(int roundsHeld) {
        if (roundsHeld != 1 || parts.second().isEmpty())
            return this;
        Second other = parts.second().get();
        return new GunSpec(other.material(), other.built(), sight,
                parts.withSecond(Optional.of(new Second(material, barrel))), layout, fittings, traits, hand);
    }

    // --- reading a design -------------------------------------------------------------------------

    private static final Map<GearBuild, Optional<GunSpec>> CACHE = new HashMap<>();
    private static int cachedFor = -1;
    private static Map<ResourceLocation, Material> cachedMaterials = Map.of();

    /**
     * The gun on {@code stack}, read off its design on whichever side this is; empty for anything else. A remote client has
     * no material table of its own, only the copy the server synced ({@link ClientMaterials}); the server's table is used
     * where there is no such copy, as {@link GearData#known()} does for the types.
     */
    public static Optional<GunSpec> of(ItemStack stack) {
        GearBuild design = ModularStacks.build(stack);
        if (design == null)
            return Optional.empty();
        Map<ResourceLocation, Material> materials = ClientMaterials.known();
        int generation = MaterialTable.generation() * 31 + GearData.generation();
        synchronized (CACHE) {
            if (cachedFor != generation || cachedMaterials != materials || CACHE.size() > 64) {
                CACHE.clear();
                FittingHeat.clearCache();
                cachedFor = generation;
                cachedMaterials = materials;
            }
            return CACHE.computeIfAbsent(design, d -> of(d, data().types().get(d.type()), materials));
        }
    }

    /**
     * A gun from its parts, or empty if it is not one the physics can fire: a part names a material
     * the table lacks or that is no gun metal, the action and the feed do not work together, or a
     * second barrel sits on an action that is not a break.
     */
    public static Optional<GunSpec> of(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        if (!powder(type))
            return Optional.empty();
        GearBuild.Fill barrel = design.fill(BARREL), receiver = design.fill(RECEIVER), trigger = design.fill(TRIGGER),
                grip = design.fill(GRIP), second = design.fill(SECOND), action = design.fill(ACTION);
        if (barrel == null || receiver == null || trigger == null || grip == null || action == null)
            return Optional.empty();
        GunLayout.Action act = GunLayout.Action.of(variantOf(action));
        GunLayout.Type kind = GunLayout.Type.of(variantOf(receiver));
        if (kind != GunLayout.Type.HANDGUN && design.fill(STOCK) == null)
            return Optional.empty();
        GearBuild.Fill feedPart = design.fill(FEED);
        GunLayout.Feed feed = feedPart == null ? (act == GunLayout.Action.BREAK ? GunLayout.Feed.BARRELS
                : act == GunLayout.Action.BOLT || act == GunLayout.Action.LEVER || act == GunLayout.Action.FLINTLOCK ? GunLayout.Feed.SINGLE : GunLayout.Feed.BOX)
                : feedKind(feedPart);
        if (!feed.fits(act) || (second != null && (act != GunLayout.Action.BREAK || feed != GunLayout.Feed.BARRELS)))
            return Optional.empty();
        Material metal = materials.get(metal(barrel));
        if (metal == null || !buildable(metal))
            return Optional.empty();
        for (GearBuild.Fill p : List.of(trigger, action))
            if (materials.get(metal(p)) == null || !buildable(materials.get(metal(p))))
                return Optional.empty();
        if (materials.get(metal(receiver)) == null || !receiverMaterial(materials.get(metal(receiver))))
            return Optional.empty();
        if (materials.get(metal(grip)) == null || !gripMaterial(materials.get(metal(grip))))
            return Optional.empty();
        if (feedPart != null && (materials.get(metal(feedPart)) == null || !buildable(materials.get(metal(feedPart)))))
            return Optional.empty();
        Optional<Second> other = Optional.empty();
        if (second != null) {
            Material sm = materials.get(metal(second));
            if (sm == null || !buildable(sm))
                return Optional.empty();
            other = Optional.of(new Second(metal(second), geometry(second)));
        }
        GearBuild.Fill sightPart = design.fill(SIGHT);
        Sight sight = sightPart == null ? Sight.IRON : sight(sightPart, materials);
        Map<ResourceLocation, ResourceLocation> fittings = new HashMap<>();
        for (String socket : FITTED) {
            GearBuild.Fill p = design.fill(socket);
            if (p == null)
                continue;
            Material fm = materials.get(metal(p));
            Optional<GunOption> option = GunOptions.ofForm(p.part().getPath());
            if (fm == null || option.isEmpty() || !FittingPhysics.suits(option.get(), fm))
                return Optional.empty();
            // One device to a slot: a suppressor and a brake cannot both be on the muzzle.
            String slot = option.get().slot();
            if (fittings.keySet().stream().anyMatch(o -> GunOptions.find(o).map(x -> x.slot().equals(slot)).orElse(false)))
                return Optional.empty();
            fittings.put(option.get().id(), metal(p));
        }
        GearBake.View gripView = GearBake.View.of(grip, data());
        Parts parts = new Parts(metal(action), metal(trigger), metal(grip), metal(receiver),
                Optional.ofNullable(feedPart).map(GunSpec::metal), other,
                (gripView == null ? 1f : gripView.param("friction_mult", 1f)) * wrapGrip(grip, materials),
                isSlide(action), hung(design));
        return Optional.of(new GunSpec(metal(barrel), geometry(barrel), sight, parts,
                new GunLayout(kind, act, feed), fittings, ModularTraits.allOf(design, type), hand(design, type, materials)));
    }

    /** What a grip's wrap does to the hold: its material's sliding friction against the reference (a leather wrap grips as a standard one). */
    private static float wrapGrip(GearBuild.Fill grip, Map<ResourceLocation, Material> materials) {
        if (!grip.materials().containsKey("wrap"))
            return 1f;
        Material wrap = slotMaterial(grip, "wrap", materials);
        return wrap == null ? 1f : wrap.mechanical().friction().orElse(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.GRIP_REF_FRICTION)
                / io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.GRIP_REF_FRICTION;
    }

    /** The sight a sight part is: a reflex, or a scope whose zoom axis and lens give its field. */
    private static Sight sight(GearBuild.Fill part, Map<ResourceLocation, Material> materials) {
        GearBake.View v = GearBake.View.of(part, data());
        if (v == null || !"scope".equals(variantOf(part)))
            return Sight.REFLEX;
        Material lens = slotMaterial(part, "lens", materials);
        float loss = lens == null ? 0f : lens.separation().reflectivity().orElse(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.LENS_DEFAULT_LOSS);
        return Sight.scope(v.axis("zoom"), 1f - loss, v.axis("tube_diameter"), v.axis("eye_relief"));
    }

    /**
     * Where a drawing fails to be a gun: the socket names at fault (two for a pair that do not work together, one for
     * a part that cannot be built) and a lang key tail under {@code message.feedback.blueprint_table.fault.}. The
     * Blueprint Table draws it on the failing link. Mirrors the checks of {@link #of(GearBuild, GearType, Map)}
     * in order; empty when none of them is what failed.
     */
    public record Fault(List<String> roles, String reason) {
    }

    public static Optional<Fault> fault(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        return faults(design, type, materials).stream().findFirst();
    }

    /** Every place the drawing fails, not only the first, so the Blueprint Table can mark each failing link. */
    public static List<Fault> faults(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        List<Fault> out = new java.util.ArrayList<>();
        if (!powder(type))
            return out;
        GearBuild.Fill action = design.fill(ACTION);
        if (action == null || design.fill(BARREL) == null)
            return out;
        GearBuild.Fill feedPart = design.fill(FEED);
        GunLayout.Action act = GunLayout.Action.of(variantOf(action));
        GunLayout.Feed feed = feedPart == null ? (act == GunLayout.Action.BREAK ? GunLayout.Feed.BARRELS
                : act == GunLayout.Action.BOLT || act == GunLayout.Action.LEVER || act == GunLayout.Action.FLINTLOCK ? GunLayout.Feed.SINGLE : GunLayout.Feed.BOX)
                : feedKind(feedPart);
        boolean second = design.fill(SECOND) != null;
        GearBuild.Fill rec = design.fill(RECEIVER);
        if (rec != null && GunLayout.Type.of(variantOf(rec)) != GunLayout.Type.HANDGUN && design.fill(STOCK) == null)
            out.add(new Fault(List.of(RECEIVER), "stock"));
        if (design.fill(FOREGRIP) != null && rec != null && GunLayout.Type.of(variantOf(rec)) == GunLayout.Type.HANDGUN)
            out.add(new Fault(List.of(FOREGRIP), "foregrip"));
        if (!feed.fits(act))
            out.add(new Fault(List.of(ACTION, feedPart == null ? BARREL : FEED), "feed"));
        if (second && (act != GunLayout.Action.BREAK || feed != GunLayout.Feed.BARRELS))
            out.add(new Fault(List.of(SECOND, ACTION), "second"));
        for (String r : List.of(BARREL, RECEIVER, TRIGGER, ACTION, SECOND, FEED)) {
            GearBuild.Fill p = design.fill(r);
            if (p != null && (materials.get(metal(p)) == null
                    || !(r.equals(RECEIVER) ? receiverMaterial(materials.get(metal(p))) : buildable(materials.get(metal(p))))))
                out.add(new Fault(List.of(r), "material"));
        }
        GearBuild.Fill grip = design.fill(GRIP);
        if (grip != null && (materials.get(metal(grip)) == null || !gripMaterial(materials.get(metal(grip)))))
            out.add(new Fault(List.of(GRIP), "grip"));
        Map<String, String> slots = new HashMap<>();
        for (String socket : FITTED) {
            GearBuild.Fill p = design.fill(socket);
            if (p == null)
                continue;
            Material fm = materials.get(metal(p));
            Optional<GunOption> option = GunOptions.ofForm(p.part().getPath());
            if (fm == null || option.isEmpty() || !FittingPhysics.suits(option.get(), fm)) {
                out.add(new Fault(List.of(socket), "material"));
                continue;
            }
            String clash = slots.put(option.get().slot(), socket);
            if (clash != null)
                out.add(new Fault(List.of(clash, socket), "slot"));
        }
        return out;
    }

    /** The barrel part's real shape: its {@code axes}, else what its calibre class and the part default to. */
    private static BarrelGeometry geometry(GearBuild.Fill barrel) {
        GearBake.View v = GearBake.View.of(barrel, data());
        if (v == null)
            return new BarrelGeometry(0f, 0f, 0f);
        return new BarrelGeometry(v.axis(BarrelGeometry.BORE), v.axis(BarrelGeometry.OUTER), v.axis(BarrelGeometry.LENGTH));
    }

    // --- what the design is, in words the rest of the gun code uses ---------------------------------

    /** The bore a round must match, whole millimetres: the real bore rounded. */
    public int boreMm() {
        return Math.round(barrel.boreMm());
    }

    /** The bore the barrel really has. */
    public float boreMmReal() {
        return barrel.boreMm();
    }

    /** The length band the barrel is nearest: what a tube under it is sized by. */
    public Band barrelBand() {
        Band nearest = Band.SHORT;
        for (Band b : Band.values())
            if (Math.abs(b.metres() - barrel.lengthM()) < Math.abs(nearest.metres() - barrel.lengthM()))
                nearest = b;
        return nearest;
    }

    /** Every metal this gun names, barrel first, fittings last. */
    public List<ResourceLocation> materials() {
        List<ResourceLocation> out = new java.util.ArrayList<>(List.of(material, parts.slide(), parts.trigger(), parts.grip(),
                parts.receiver()));
        out.addAll(fittings.values());
        return out;
    }

    /**
     * Rounds the gun's own feed holds, chamber included, or empty when its rounds come in a
     * magazine item: a break action one per barrel, a lone chamber one, a cylinder its chambers, a tube as many as fit
     * under the barrel.
     */
    public java.util.OptionalInt internalCapacity() {
        return switch (layout.feed()) {
            case SINGLE -> java.util.OptionalInt.of(1);
            case BARRELS -> java.util.OptionalInt.of(doubled() ? 2 : 1);
            case CYLINDER -> java.util.OptionalInt.of(GunTuning.GUN_CYLINDER_ROUNDS);
            case TUBE -> java.util.OptionalInt.of(switch (barrelBand()) {
                case SHORT -> GunTuning.GUN_TUBE_ROUNDS_SHORT;
                case MEDIUM -> GunTuning.GUN_TUBE_ROUNDS_MEDIUM;
                case LONG -> GunTuning.GUN_TUBE_ROUNDS_LONG;
            });
            case BOX, BELT -> java.util.OptionalInt.empty();
        };
    }

    // --- the physics: moved from GunDesign ------------------------------------------------------------

    /**
     * Whether a gun can be made of {@code m}: a metal, weighed, with a yield strength to read the
     * chamber's rating from.
     */
    public static boolean buildable(Material m) {
        return m.kind().orElse(null) == Material.Kind.METAL && m.density().muPerMb() > 0
                && m.mechanical().yieldStrength().isPresent();
    }

    /**
     * A receiver holds the action and takes none of the chamber's pressure (the barrel's metal sets the rating),
     * so a weighed polymer will do as well as a metal: a plastic frame.
     */
    public static boolean receiverMaterial(Material m) {
        return buildable(m) || (m.kind().orElse(null) == Material.Kind.POLYMER && m.density().muPerMb() > 0);
    }

    /**
     * A grip is held, not stressed, so it needs no yield strength: a gun metal, or anything
     * organic that has been weighed -- wood, bone, bamboo, turned on the lathe like a metal one.
     */
    public static boolean gripMaterial(Material m) {
        return buildable(m) || (m.kind().orElse(null) == Material.Kind.ORGANIC && m.density().muPerMb() > 0);
    }

    /**
     * What a round asks of a chamber and a barrel: the gas pressure it peaks at, and how much
     * barrel it takes to burn ({@link Material.Propellant}).
     */
    public record Load(float peakPressure, float burnRatePerM, float ignitionTu, float charge) {
        /** Gunpowder at its nominal charge: the figures a gun's spec sheet is read against. */
        public static final Load REFERENCE = new Load(GunTuning.GUN_PROPELLANT_PEAK_PU, GunTuning.GUN_PROPELLANT_BURN_RATE_PER_M,
                FTuning.GUN_PROPELLANT_IGNITION_TU, GunTuning.GUN_CHARGE_NOMINAL);
    }

    /** What a barrel tube of this shape weighs in {@code m}: outer and inner diameter, a little over its length; 1 m3 = 1000 mB. */
    static float tubeMu(BarrelGeometry g, Material m) {
        double bore = g.boreMm() / 1000.0, outer = g.outerMm() / 1000.0;
        return (float) (Math.PI / 4 * (outer * outer - bore * bore) * (g.lengthM() + 0.1) * 1000 * m.density().muPerMb());
    }

    /**
     * The parts off the barrel: what they weigh, how well the grip holds the hand, and how hard the
     * fitted sleeves drag a bullet that couples to them ({@link #eddyOf}, summed).
     */
    private record Frame(float mu, float gripFriction, float eddy, float receiverRating, java.util.List<FittingPhysics> fits, float flex, float actionMass, float feedDrag) {
    }

    /** A grip's friction; one never measured holds like the reference. */
    private static float gripFriction(Material grip) {
        return grip.mechanical().friction().orElse(GunTuning.GUN_KICK_REFERENCE_FRICTION);
    }

    /** The feed's own part, in mB of metal; none for any other feed. */
    private float feedMb() {
        return switch (layout.feed()) {
            case CYLINDER -> GunTuning.GUN_CYLINDER_METAL_MB;
            case TUBE -> GunTuning.GUN_TUBE_METAL_MB;
            case BELT -> GunTuning.GUN_BELT_METAL_MB;
            case BOX -> parts.feed().isPresent() ? GunTuning.GUN_BOX_METAL_MB : 0f;
            default -> 0f;
        };
    }

    /** What the parts off the barrel weigh, each in its own metal -- the feed's part and a double's other barrel included. */
    private Optional<Frame> frame(Map<ResourceLocation, Material> materials) {
        Material slide = materials.get(parts.slide()), trigger = materials.get(parts.trigger()), grip = materials.get(parts.grip()),
                receiver = materials.get(parts.receiver()), feed = materials.get(parts.feed().orElse(parts.slide())),
                other = materials.get(parts.second().map(Second::material).orElse(material));
        if (slide == null || trigger == null || grip == null || receiver == null || feed == null || other == null
                || !buildable(slide) || !buildable(trigger) || !gripMaterial(grip) || !receiverMaterial(receiver) || !buildable(feed)
                || !buildable(other))
            return Optional.empty();
        float mu = GunTuning.GUN_RECEIVER_METAL_MB * receiver.density().muPerMb()
                + GunTuning.GUN_SLIDE_METAL_MB * slide.density().muPerMb()
                + GunTuning.GUN_TRIGGER_METAL_MB * trigger.density().muPerMb()
                + GunTuning.GUN_GRIP_METAL_MB * grip.density().muPerMb()
                + feedMb() * feed.density().muPerMb();
        if (doubled())
            mu += tubeMu(parts.second().get().built(), other);
        for (Hung h : parts.hung()) {
            Material hm = materials.get(h.material());
            if (hm == null)
                return Optional.empty();
            mu += h.metalMb() * hm.density().muPerMb();
        }
        float eddy = 0;
        java.util.List<FittingPhysics> fits = new java.util.ArrayList<>();
        for (var fitted : fittings.entrySet()) {
            Material fm = materials.get(fitted.getValue());
            var option = GunOptions.find(fitted.getKey());
            if (fm == null || option.isEmpty() || !FittingPhysics.suits(option.get(), fm))
                return Optional.empty();
            FittingPhysics fp = FittingPhysics.of(option.get(), fm);
            fits.add(fp);
            eddy += fp.eddy();
            mu += option.get().metalMb() * fm.density().muPerMb();
        }
        return Optional.of(new Frame(mu, gripFriction(grip) * parts.hold(), eddy,
                parts.slid() ? Float.MAX_VALUE : receiver.mechanical().yieldStrength().map(y -> y.value() * GunTuning.GUN_RECEIVER_RATING_PER_ST).orElse(Float.MAX_VALUE), fits,
                (1f + GunTuning.GUN_TRIGGER_FLEX_SPREAD * (1f - HandlingPhysics.rigidity(trigger))) * (1f + GunTuning.GUN_FRAME_FLEX_SPREAD * (1f - HandlingPhysics.rigidity(receiver))),
                GunTuning.GUN_SLIDE_METAL_MB * slide.density().muPerMb() / (GunTuning.GUN_SLIDE_METAL_MB * GunTuning.GUN_ACTION_REF_DENSITY),
                // rounds slide up the feed: a rough way drags the cycle, a smooth one frees it
                feed.mechanical().friction().orElse(GunTuning.GUN_KICK_REFERENCE_FRICTION) - GunTuning.GUN_KICK_REFERENCE_FRICTION));
    }

    /** What the fitted options do to the bake, folded: every figure the gun owns and an option reaches. */
    private record Effects(float reliefAt, float bleed, float gasCut, float blast, float heat, float shed) {
    }

    private static Effects effects(java.util.List<FittingPhysics> fits, float barrelYield) {
        float relief = Float.MAX_VALUE, keep = 1, gasKeep = 1, blast = 1, heat = 1, shed = 1;
        for (FittingPhysics f : fits) {
            relief = Math.min(relief, f.reliefAt(barrelYield));
            keep *= 1 - f.bleed();
            gasKeep *= 1 - f.gasCut();
            blast *= f.blast();
            heat *= f.heat();
            shed *= f.shed();
        }
        return new Effects(relief, 1 - keep, 1 - gasKeep, blast, heat, shed);
    }

    /**
     * The wear a shot adds to this gun from its fittings: a brake's ports cut by the gas, and a vent's seat when the chamber
     * pushed it open ({@code ventOpened}). A soft metal against a hard gas is the case; a matched one barely ages.
     */
    public float fittingWear(Map<ResourceLocation, Material> materials, boolean ventOpened) {
        float wear = 0f;
        for (var fitted : fittings.entrySet()) {
            Material fm = materials.get(fitted.getValue());
            var option = GunOptions.find(fitted.getKey());
            if (fm == null || option.isEmpty())
                continue;
            FittingPhysics fp = FittingPhysics.of(option.get(), fm);
            wear += fp.erosion() + (ventOpened ? fp.ventErosion() : 0f);
        }
        return wear;
    }

    /** The fittings and the physics of each, by option id: what the heat rule and the Blueprint Table read. */
    public Map<ResourceLocation, FittingPhysics> fitted(Map<ResourceLocation, Material> materials) {
        Map<ResourceLocation, FittingPhysics> out = new java.util.TreeMap<>();
        for (var fitted : fittings.entrySet()) {
            Material fm = materials.get(fitted.getValue());
            var option = GunOptions.find(fitted.getKey());
            if (fm != null && option.isPresent())
                out.put(fitted.getKey(), FittingPhysics.of(option.get(), fm));
        }
        return out;
    }

    /**
     * Bake against the material table at the reference load, lead shot. Named once, here: this is what the stack's
     * figures are and what the spec sheet starts from; what is fired is baked per round.
     */
    public Optional<GunFigures> bake(Map<ResourceLocation, Material> materials) {
        Material metal = materials.get(material);
        Material bullet = materials.get(Feedback.id("lead"));
        Optional<Frame> frame = frame(materials);
        int bore = Math.round(boreMmReal());
        return metal == null || bullet == null || frame.isEmpty() ? Optional.empty()
                : bake(metal, frame.get(), Cartridge.Slug.of(bullet),
                        Cartridge.reference(bore).load(materials).orElse(Load.REFERENCE), boreMmReal() - bore);
    }

    /**
     * The figures of this gun firing one particular round, derived now rather than stored: a gun
     * is a baked design, a round is what it is fed, and nothing keys on either's id.
     *
     * @return empty if the round is for another bore, or names a material that cannot fill its
     *         part.
     */
    public Optional<GunFigures> bake(Map<ResourceLocation, Material> materials, Cartridge round) {
        // Only a smooth bore throws a pattern: rifling spins the shot into a ring (spec 12).
        if (round.shot() && has("gun_rifling"))
            return Optional.empty();
        // A built barrel takes what will chamber in the bore it really has, and how loose or tight
        // it sits is in the figures.
        float loose = boreMmReal() - round.boreMm();
        if (Math.abs(loose) > GunTuning.GUN_BORE_FIT_MM)
            return Optional.empty();
        Material metal = materials.get(material);
        Optional<Cartridge.Slug> bullet = round.slug(materials);
        Optional<Frame> frame = frame(materials);
        if (metal == null || bullet.isEmpty() || frame.isEmpty())
            return Optional.empty();
        Optional<Load> load = round.load(materials);
        return load.flatMap(l -> bake(metal, frame.get(), bullet.get(), l, loose));
    }

    /** @param loose how much wider the bore is than the round, in mm; negative is a squeeze. */
    private Optional<GunFigures> bake(Material m, Frame frame, Cartridge.Slug projectile, Load load, float loose) {
        if (!buildable(m) || projectile.density() <= 0)
            return Optional.empty();
        double boreM = boreMmReal() / 1000.0, barrelM = barrel.lengthM();
        double area = Math.PI / 4 * boreM * boreM;

        // The barrel's metal and wall set the rating; where the receiver holds the breech (no slide to carry it),
        // a weak receiver is the weak link.
        float rating = Math.min(m.mechanical().yieldStrength().get().value() * barrel.wallMm() / (boreMmReal() / 2f), frame.receiverRating());
        // A round squeezed into too tight a bore makes more pressure; one rattling in too loose a
        // bore leaks it past (below). Precision is never a gate: a sloppy barrel is a worse gun.
        float peak = load.peakPressure() * (1 + Math.max(0, -loose) * GunTuning.GUN_BORE_SQUEEZE_PER_MM);
        // A relief vent opens short of the rating: what the chamber sees never passes it, and the
        // charge's surplus goes out of the port and not into the gun or the hand.
        float barrelYield = m.mechanical().yieldStrength().map(y -> y.value()).orElse(1f);
        Effects fx = effects(frame.fits(), barrelYield);
        if (fx.reliefAt() < Float.MAX_VALUE)
            peak = Math.min(peak, rating * fx.reliefAt());
        double leak = Math.max(GunTuning.GUN_BORE_LEAK_FLOOR, 1 - Math.max(0, loose) * GunTuning.GUN_BORE_LEAK_PER_MM);

        // Only the part of the charge burned by the muzzle does work: a slow powder wants a long barrel.
        double burned = Math.min(1.0, load.burnRatePerM() * barrelM);
        // A chamber past its rating vents rather than delivers: the push is the pressure it held.
        double work = Math.min(peak, rating) * GunTuning.GUN_PRESSURE_FILL * area * barrelM * burned * GunTuning.GUN_WORK_PER_PU_M3;
        // The powder is the energy budget: a wider or longer barrel can use more of it but never makes more than
        // the charge holds, so a big gun is paid for in powder. A soft ceiling, so bore and length still matter.
        double budget = GunTuning.GUN_WORK_PER_NOMINAL_CHARGE * GunTuning.GUN_BUDGET_HEADROOM * (load.peakPressure() / GunTuning.GUN_PROPELLANT_PEAK_PU) * Cartridge.caseScale(boreMmReal());
        work = budget <= 0 ? 0 : work * budget / (work + budget);
        work *= leak;
        work *= 1 - fx.bleed(); // a port leaks a little of every shot

        // 1 m3 is 1000 mB. A bullet is its own bore's area over a length of some bores.
        double roundM = (boreMmReal() - loose) / 1000.0;
        double bulletMb = Math.PI / 4 * roundM * roundM * (roundM * GunTuning.GUN_PROJECTILE_LENGTH_PER_BORE) * 1000;
        float bulletMu = (float) (bulletMb * projectile.density());
        float exitMs = (float) Math.sqrt(2 * work / bulletMu);
        // An eddy sleeve drags the bullet after it has left the barrel, so the recoil is the exit
        // speed's and the muzzle figures are the slowed one's: a bullet that does not couple to the
        // field (not magnetic) is dragged only a little. The energy goes into the sleeve as heat.
        float couple = projectile.magnetic() ? 1f : GunTuning.GUN_EDDY_NONMAGNETIC_COUPLING;
        float drained = Mth.clamp(frame.eddy() * couple, 0f, GunTuning.GUN_EDDY_MAX_DRAIN);
        work *= 1 - drained;
        float speedMs = exitMs * (float) Math.sqrt(1 - drained);

        // A brake throws the gas sideways: most of its share of the recoil is gone.
        float gas = GunTuning.GUN_GAS_IMPULSE_FRACTION * (1 - fx.gasCut());
        float impulse = bulletMu * exitMs * (1 + gas);

        // Barrel tube in its metal, the rest in theirs.
        float gunMu = tubeMu(new BarrelGeometry(boreMmReal(), boreMmReal() + 2 * barrel.wallMm(), (float) barrelM), m) + frame.mu();

        // the moving mass of the action: a heavier slide or bolt cycles slower, a light one quicker
        float actionLag = Mth.clamp(1f + GunTuning.GUN_ACTION_CYCLE_PER_MASS * (frame.actionMass() - 1f) + GunTuning.GUN_FEED_CYCLE_PER_FRICTION * frame.feedDrag(), GunTuning.GUN_ACTION_CYCLE_MIN, GunTuning.GUN_ACTION_CYCLE_MAX);
        int cycleMs = Math.round((GunTuning.GUN_CYCLE_BASE_MS + GunTuning.GUN_CYCLE_MS_PER_IMPULSE * impulse) * actionLag)
                + Math.round(layout.action().manualMs() * Mth.clamp((float) Math.sqrt(gunMu / GunTuning.GUN_KICK_REFERENCE_MU), GunTuning.GUN_MANUAL_MASS_MIN, GunTuning.GUN_MANUAL_MASS_MAX));
        float spread = Math.max(GunTuning.GUN_SPREAD_FLOOR_DEG,
                GunTuning.GUN_SPREAD_AT_MEDIUM_DEG * GunTuning.GUN_BARREL_MEDIUM_M / (float) barrelM)
                + Math.max(0, loose) * GunTuning.GUN_BORE_SPREAD_DEG_PER_MM;
        spread *= frame.flex();
        // Kick is recoil velocity, impulse over the gun's mass, and the grip's friction is how
        // much of it the hand lets through: a heavy gun with a grippy grip kicks least.
        float kick = GunTuning.GUN_KICK_DEG_PER_IMPULSE * impulse * (GunTuning.GUN_KICK_REFERENCE_MU / gunMu)
                * (GunTuning.GUN_KICK_REFERENCE_FRICTION / frame.gripFriction());

        // Blast is the gas's, and a muzzle device works on it; the crack is the round's speed, which no
        // fitting sets (guns spec 13.3), so a suppressed supersonic round is still loud. Only a sleeve that
        // slows the bullet below sound quiets it, and it pays for that in muzzle energy and heat.
        float blast = fx.blast();
        float crack = Mth.clamp((speedMs / GunTuning.SOUND_MS - (1 - GunTuning.GUN_CRACK_RAMP)) / (2 * GunTuning.GUN_CRACK_RAMP), 0f, 1f);
        float report = (1 - GunTuning.GUN_CRACK_SHARE) * blast + GunTuning.GUN_CRACK_SHARE * crack;
        float heatFactor = fx.heat() * (1 + drained * GunTuning.GUN_EDDY_HEAT);
        float leakFactor = fx.shed();
        return Optional.of(ModularTraits.gunBaked(new GunFigures(new Pu(peak), new Pu(rating), speedMs / FTuning.TICKS_PER_SECOND, (float) work,
                new Mu(bulletMu), new Mu(gunMu), impulse, cycleMs, spread, kick, report, heatFactor, leakFactor), this));
    }
}
