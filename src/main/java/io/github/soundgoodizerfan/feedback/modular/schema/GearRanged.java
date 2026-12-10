// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.unit.Mu;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.modular.bake.CasterSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.LauncherSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.SpecPart;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.BarrelGeometry;
import io.github.soundgoodizerfan.feedback.weapon.FittingPhysics;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.GunOption;
import io.github.soundgoodizerfan.feedback.weapon.GunOptions;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.resources.ResourceLocation;

/**
 * The {@code ranged} behaviour: a powder gun read into a {@link GunSpec}, whose physics is unchanged. The action is the part in the
 * {@code action} socket (a slide carries the breech), the feed the part in {@code feed} by what it answers to, the layout the receiver's
 * and the action's variants; fittings are the gun options whose form is the part's id; traits are the features of each part and its variant.
 */
final class GearRanged {

    /** Fittings that do something of their own (a muzzle device, a vent, a shroud), each one to a slot. */
    private static final List<String> FITTED = List.of("suppressor", "muzzle_brake", "eddy_sleeve", "relief_vent", "barrel_shroud");
    /** Add-ons that only hang their metal on the gun; what they do is their trait's. */
    private static final List<String> HUNG = List.of("counterweight", "bayonet", "bipod", "selector_switch", "resonance_weight");

    private GearRanged() {
    }

    /** The stats of a ranged build, or empty when it is not a gun the physics can fire. */
    static Map<String, Float> bake(GearType type, List<Placed> placed, Map<ResourceLocation, Material> table) {
        Optional<GunSpec> spec = gun(type, placed, table);
        Optional<GunFigures> baked = spec.flatMap(s -> s.bake(table));
        if (baked.isEmpty())
            return Map.of();
        Map<String, Float> f = new LinkedHashMap<>();
        figs(baked.get(), f);
        GunSpec gun = spec.get();
        var fitted = gun.fitted(table).values();
        if (!fitted.isEmpty()) {
            f.put("fitting_wear", gun.fittingWear(table, false));
            f.put("fitting_limit", fitted.stream().map(fp -> fp.serviceTu()).min(Float::compare).orElse(0f));
        }
        // a gun with neither a stock nor a bipod has nothing to brace on: both stay out
        if (gun.hand().core() != null || gun.hand().bipod() != null) {
            var brace = gun.hand().braced();
            f.put("brace_kick", brace.kick());
            f.put("brace_spread", brace.spread());
            var folded = gun.hand().bracedFolded();
            f.put("folded_brace_kick", folded.kick());
            f.put("folded_brace_spread", folded.spread());
        }
        return f;
    }

    /**
     * A ranged build with a seat or a tank: a launcher (a seat and a piston), an electric gun (a seat) or a caster (a tank), each read into its
     * spec and baked at a reference shot. False when the spec refuses the parts.
     * shortcut: attunements on the parts (store, release, pulse bank) are stack state a GearBuild does not carry yet; add with the stack data.
     */
    static boolean spec(GearType type, List<Placed> placed, float worn, Map<ResourceLocation, Material> table, Map<String, Float> f) {
        boolean launcher = type.sockets().containsKey("piston");
        List<SpecPart> parts = new ArrayList<>();
        float total = 0;
        for (Placed p : placed) {
            // the launcher's seat is the spring role its spec knows by name
            parts.add(p.spec(launcher && p.name().equals("seat") ? LauncherSpec.SPRING : p.name(), table));
            total += p.view().mass(p.socket(), table);
        }
        f.put("mass", total);
        if (launcher) {
            Optional<LauncherSpec> spec = LauncherSpec.of(parts, List.of());
            if (spec.isEmpty())
                return false;
            LauncherSpec air = spec.get();
            f.put("spring_energy", air.energy() * worn);
            f.put("air_efficiency", air.efficiency());
            f.put("velocity", air.shot(ModularTuning.AIR_REF_DENSITY, 1f - worn).speed() / ModularTuning.AIR_BOW_ARROW_SPEED);
            f.put("draw", air.cockTicks());
            f.put("joint", air.load(0f));
            // The shared gun figures at a reference shell: what the gun pipeline reads (cycle, kick, sound, the HUD).
            float refKg = air.pelletLitres() * ModularTuning.AIR_REF_DENSITY;
            figs(air.figures(refKg, air.energy() * (air.seat() == LauncherSpec.Seat.RESERVOIR ? ModularTuning.SEAT_RES_SPEND : 1f), total, 1f), f);
            f.put("mass", total);
            return true;
        }
        if (type.sockets().containsKey("tank")) {
            Optional<CasterSpec> spec = CasterSpec.of(parts);
            if (spec.isEmpty())
                return false;
            CasterSpec caster = spec.get();
            f.put("caster_capacity", caster.capacityMb() * worn);
            f.put("caster_rating", caster.danger() * worn);
            // At the pressure the walls hold (or a pump's steady head), of water: the stream the design can make at best.
            float v = caster.speed(caster.pump() ? caster.pumpPu() : caster.danger(), 1f);
            f.put("caster_reach", caster.reach(v));
            f.put("caster_flow", caster.flow(v));
            f.put("caster_head", caster.head());
            f.put("caster_resist", caster.weakestResist());
            f.put("caster_service", Math.min(caster.tankServiceTu(), 99999f));
            f.put("caster_pump_load", caster.pump() ? caster.pumpOverWalls() : 0f);
            f.put("caster_drive", !caster.pump() ? 0f : caster.electric() ? 2f : 1f);
            // The shared gun figures the pipeline reads (cycle, sound, the stance spread): a stream has no shot, only a tick's flow.
            figs(new GunFigures(new Pu(0f), new Pu(caster.danger()), v, 0f, new Mu(0.001f), new Mu(caster.massKg()), 0f, 50, caster.spreadDeg(), 0f, 0.1f, 0f, 1f), f);
            f.put("mass", caster.massKg());
            return true;
        }
        Optional<ElectricGunSpec> spec = ElectricGunSpec.of(parts, List.of());
        if (spec.isEmpty())
            return false;
        ElectricGunSpec egun = spec.get();
        f.put("shot_energy", egun.pulseWork() * egun.seatMult() * worn);
        GunSpec.Hand hand = hand(placed, table);
        if (hand.core() != null || hand.bipod() != null) {
            f.put("brace_kick", hand.braced().kick());
            f.put("brace_spread", hand.braced().spread());
            f.put("folded_brace_kick", hand.bracedFolded().kick());
            f.put("folded_brace_spread", hand.bracedFolded().spread());
        }
        // The shared gun figures at an ordinary pulse: what the gun pipeline reads (cycle, kick, sound, the HUD).
        figs(egun.figures(egun.pulseWork() * egun.seatMult(), total, egun.cycleTicks(false), 0f, 1f), f);
        f.put("mass", total);
        // What the fittings can take: the weakest one's service temperature and the wear a shot gives through the brake.
        float limit = Float.MAX_VALUE, wear = 0f;
        for (Placed p : placed) {
            Optional<GunOption> option = GunOptions.ofForm(p.view().fill().part().getPath());
            if (option.isEmpty() || !FittingPhysics.suits(option.get(), p.body(table)))
                continue;
            FittingPhysics fp = FittingPhysics.of(option.get(), p.body(table));
            limit = Math.min(limit, fp.serviceTu());
            wear += fp.erosion();
        }
        if (limit < Float.MAX_VALUE) {
            f.put("fitting_limit", limit);
            f.put("fitting_wear", wear);
        }
        return true;
    }

    private static void figs(GunFigures g, Map<String, Float> f) {
        g.figs().forEach((k, v) -> f.put(k.name().toLowerCase(Locale.ROOT), v));
    }

    /** The gun the parts make, or empty: a part missing or of a metal no gun is made of, an action the feed does not suit. */
    static Optional<GunSpec> gun(GearType type, List<Placed> placed, Map<ResourceLocation, Material> table) {
        Placed barrel = at(placed, "barrel"), receiver = at(placed, "receiver"), trigger = at(placed, "trigger"), grip = at(placed, "grip"),
                action = at(placed, "action"), second = at(placed, "second_barrel"), feedPart = at(placed, "feed");
        if (barrel == null || receiver == null || trigger == null || grip == null || action == null)
            return Optional.empty();
        GunLayout.Action act = GunLayout.Action.of(action.view().fill().variant());
        GunLayout.Type kind = GunLayout.Type.of(receiver.view().fill().variant());
        if (kind != GunLayout.Type.HANDGUN && at(placed, "stock") == null)
            return Optional.empty();
        GunLayout.Feed feed = feedPart == null ? (act == GunLayout.Action.BREAK ? GunLayout.Feed.BARRELS
                : act == GunLayout.Action.BOLT || act == GunLayout.Action.LEVER || act == GunLayout.Action.FLINTLOCK ? GunLayout.Feed.SINGLE : GunLayout.Feed.BOX)
                : answers(feedPart, "cylinder") ? GunLayout.Feed.CYLINDER : answers(feedPart, "magazine_tube") ? GunLayout.Feed.TUBE
                : answers(feedPart, "box_feed") ? GunLayout.Feed.BOX : GunLayout.Feed.BELT;
        if (!feed.fits(act) || (second != null && (act != GunLayout.Action.BREAK || feed != GunLayout.Feed.BARRELS)))
            return Optional.empty();
        if (placed.stream().filter(p -> p.name().equals("feed")).count() > 1)
            return Optional.empty();
        for (Placed p : new Placed[] {barrel, trigger, action, feedPart, second})
            if (p != null && (p.body(table) == null || !GunSpec.buildable(p.body(table))))
                return Optional.empty();
        if (receiver.body(table) == null || !GunSpec.receiverMaterial(receiver.body(table)))
            return Optional.empty();
        if (grip.body(table) == null || !GunSpec.gripMaterial(grip.body(table)))
            return Optional.empty();
        Optional<GunSpec.Second> other = second == null ? Optional.empty() : Optional.of(new GunSpec.Second(main(second), geometry(second)));
        Placed sightPart = at(placed, "sight");
        GunSpec.Sight sight = sightPart == null ? GunSpec.Sight.IRON : sight(sightPart, table);
        Map<ResourceLocation, ResourceLocation> fittings = new LinkedHashMap<>();
        List<GunSpec.Hung> hung = new ArrayList<>();
        for (Placed p : placed) {
            String form = p.view().fill().part().getPath();
            Optional<GunOption> option = GunOptions.ofForm(form);
            if (HUNG.contains(form))
                hung.add(new GunSpec.Hung(main(p), option.map(GunOption::metalMb).orElse(GunTuning.GUN_RESONANCE_METAL_MB)));
            if (!FITTED.contains(form))
                continue;
            if (option.isEmpty() || p.body(table) == null || !FittingPhysics.suits(option.get(), p.body(table)))
                return Optional.empty();
            // One device to a slot: a suppressor and a brake cannot both be on the muzzle.
            String slot = option.get().slot();
            if (fittings.keySet().stream().anyMatch(o -> GunOptions.find(o).map(x -> x.slot().equals(slot)).orElse(false)))
                return Optional.empty();
            fittings.put(option.get().id(), main(p));
        }
        GunSpec.Parts parts = new GunSpec.Parts(main(action), main(trigger), main(grip), main(receiver), Optional.ofNullable(feedPart).map(GearRanged::main),
                other, grip.view().param("friction_mult", 1f) * wrapGrip(grip, table), answers(action, "slide"), hung);
        return Optional.of(new GunSpec(main(barrel), geometry(barrel), sight, parts, new GunLayout(kind, act, feed), fittings,
                traits(type, placed), hand(placed, table)));
    }

    /** What the parts give the gun: each part's features and its variant's, a gun option's trait, a jacketed barrel's damping. */
    private static List<ModularTraits.Active> traits(GearType type, List<Placed> placed) {
        Map<String, ModularTraits.Active> out = new LinkedHashMap<>();
        String primary = GearBake.carry(type.carry()).has("primary") ? GearBake.carry(type.carry()).get("primary").getAsString() : "";
        List<Placed> order = new ArrayList<>(placed);
        order.sort((a, b) -> Boolean.compare(!a.name().equals(primary), !b.name().equals(primary)));
        for (Placed p : order) {
            GearBake.View v = p.view();
            v.variant().ifPresent(x -> ModularTraits.add(out, String.join(",", x.features()), x.params()));
            ModularTraits.add(out, String.join(",", v.part().features()), v.part().params());
            String form = v.fill().part().getPath();
            GunOptions.ofForm(form).ifPresent(o -> ModularTraits.add(out, o.trait(), o.params()));
            if (v.fill().materials().containsKey("jacket"))
                ModularTraits.add(out, "jacket_damping", Map.of());
        }
        // An open bolt holds no round in the chamber, whatever the action fitted to it says.
        if (out.containsKey("open_bolt"))
            out.remove("closed_bolt");
        return List.copyOf(out.values());
    }

    /** What holds the gun steady: a stock's core and pad and its variant's length, a bipod's metal, a foregrip's and its leverage. */
    private static GunSpec.Hand hand(List<Placed> placed, Map<ResourceLocation, Material> table) {
        Placed stock = at(placed, "stock"), bipod = at(placed, "bipod"), fore = at(placed, "foregrip");
        Material core = null, pad = null;
        float length = 1f, leverage = 1f;
        if (stock != null) {
            core = table.get(GearBake.material(stock.view().part(), stock.view().fill(), "core"));
            pad = table.get(GearBake.material(stock.view().part(), stock.view().fill(), "pad"));
            length = stock.view().variant().map(v -> v.params().getOrDefault("length", 1f)).orElse(1f);
        }
        if (fore != null)
            leverage = fore.view().variant().map(v -> v.params().getOrDefault("leverage", 1f)).orElse(1f);
        return new GunSpec.Hand(length, core, pad, bipod == null ? null : bipod.body(table), leverage, fore == null ? null : fore.body(table));
    }

    /** What a grip's wrap does to the hold: its material's sliding friction against the reference. */
    private static float wrapGrip(Placed grip, Map<ResourceLocation, Material> table) {
        if (!grip.view().fill().materials().containsKey("wrap"))
            return 1f;
        Material wrap = table.get(grip.view().fill().materials().get("wrap"));
        return wrap == null ? 1f : wrap.mechanical().friction().orElse(ModularTuning.GRIP_REF_FRICTION) / ModularTuning.GRIP_REF_FRICTION;
    }

    /** A reflex sight, or a scope whose zoom axis and lens give its field. */
    private static GunSpec.Sight sight(Placed part, Map<ResourceLocation, Material> table) {
        if (!"scope".equals(part.view().fill().variant()))
            return GunSpec.Sight.REFLEX;
        Material lens = table.get(GearBake.material(part.view().part(), part.view().fill(), "lens"));
        float loss = lens == null ? 0f : lens.separation().reflectivity().orElse(ModularTuning.LENS_DEFAULT_LOSS);
        return GunSpec.Sight.scope(part.view().axis("zoom"), 1f - loss, part.view().axis("tube_diameter"), part.view().axis("eye_relief"));
    }

    private static BarrelGeometry geometry(Placed barrel) {
        return new BarrelGeometry(barrel.view().axis(BarrelGeometry.BORE), barrel.view().axis(BarrelGeometry.OUTER), barrel.view().axis(BarrelGeometry.LENGTH));
    }

    private static ResourceLocation main(Placed p) {
        return GearBake.material(p.view().part(), p.view().fill(), p.view().part().materials().keySet().iterator().next());
    }

    private static boolean answers(Placed p, String word) {
        return p.view().part().answers().contains(word);
    }

    private static Placed at(List<Placed> placed, String name) {
        return placed.stream().filter(p -> p.name().equals(name)).findFirst().orElse(null);
    }
}
