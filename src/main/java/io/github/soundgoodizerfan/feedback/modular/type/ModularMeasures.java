// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;

import net.minecraft.resources.ResourceLocation;

/**
 * Reads a type's {@link ModularType.Measures}: the one place that says which figures matter for a type (and for a part of it), in what
 * order, and which of them the Blueprint Table's swatches may be sorted by. The table, its sort and a blueprint's tooltip read only this.
 * <p>
 * A measure id is a figure (the lower-case {@link Fig} name), a number a family's bake gives beside the figures (one of {@link #USES},
 * or {@code block.<Key>} for a placed block's figure), or a part's as-built axis ({@code axis.<name>}). A type that declares none lists
 * every figure it bakes, as before ({@link #figs}); one that declares some lists exactly those, in that order, that it bakes.
 */
public final class ModularMeasures {

    private ModularMeasures() {
    }

    /** The numbers beside the figures that the Blueprint Table reads off a family's spec: id to the lang key of its line. */
    public static final Set<String> USES = Set.of(
            "cell.cells", "cell.band", "cell.capacity",
            "machine.frame", "machine.amps", "machine.band", "machine.rpm", "machine.heat",
            "tank.room", "tank.danger", "tank.critical",
            "vessel.points", "vessel.level",
            "pack.slots", "pack.carry", "pack.points", "pack.stores",
            "bed.comfort", "bed.warmth",
            "head.ceiling", "head.hardness",
            // weapons, tools and hand types (client/bench/WeaponUses)
            "gun.fire", "gun.seal", "gun.sear", "gun.sleeve", "gun.reticle", "spatula.drain", "robot.sensor", "noise.voice", "egun.fork", "egun.sight", "charge.shaped", "machine.winding",
            "hammer.blow", "dig.class", "throw.speed", "gun.rounds", "gun.heat", "gun.cool", "gun.aim", "charge.frag", "charge.fuse",
            "shield.slow", "shield.hot", "spoon.stir", "spoon.skim", "spoon.hold", "spring.damage",
            "parry.window", "parry.recover", "parry.cone", "parry.rating", "chip.limit", "gun.wear", "shield.wear", "shield.chip",
            "bow.draw", "bow.speed", "bow.damage", "bow.spread", "bow.pierce", "bow.slow", "armour.slash", "armour.blunt", "armour.shock",
            "file.cut", "file.finish", "driver.fit", "driver.ratchet", "knife.cut",
            "egun.band", "egun.hold", "egun.pump", "egun.zoom", "egun.gauge", "egun.sense", "egun.lining", "egun.sink", "egun.lead", "egun.loss", "egun.charge", "egun.shots", "egun.bounces",
            "engine.cylinders", "engine.displacement", "engine.torque", "engine.peak", "engine.redline",
            "gearbox.gears", "gearbox.low", "gearbox.top", "gearbox.wear",
            "prop.blades", "prop.diameter", "prop.pitch",
            "belt.grip", "belt.heat",
            "suit.optic", "suit.actuator", "suit.thruster", "suit.coil", "suit.heatpump", "suit.mask", "suit.dispenser", "suit.winch", "suit.blade", "suit.program", "suit.cost",
            "robot.speed", "robot.dig", "robot.lift", "robot.step", "robot.drift", "robot.cards", "robot.sense", "robot.places", "robot.leash",
            "pack.free", "pack.fire", "resp.airtime", "resp.filtertime", "bed.heal", "bed.nights",
            "dish.buffs", "dish.eat", "dish.seal", "dish.spill",
            // spellbooks and staves (client/bench/MagicUses)
            "magic.slots", "magic.most", "magic.capacity", "magic.flow", "magic.pair.ember", "magic.pair.brine", "magic.pair.loam", "magic.pair.zephyr", "magic.pair.fulgur", "magic.pair.anima", "magic.pair.moros", "magic.mana", "magic.regen", "magic.cooldown", "magic.cast", "magic.walk",
            "magic.power", "magic.resist", "magic.summon", "magic.damage", "magic.swing", "magic.reach", "magic.focus",
            "magic.fire", "magic.ice", "magic.lightning", "magic.holy", "magic.ender", "magic.blood",
            "magic.evocation", "magic.nature", "magic.eldritch", "magic.nuclear");

    /** The numbers {@code client/bench/MachineUses} works out from a machine part's figures (derived: nothing is baked for them). */
    public static final Set<String> MACHINE_USES = Set.of(
            "tank.air", "tank.relief", "engine.fuels", "engine.fuel", "engine.plug", "gearbox.ratios",
            "prop.rpm", "prop.servo", "belt.slope", "machine.loss", "machine.shed", "cell.amps", "cell.efficiency", "cell.cold", "head.wear");

    /** The lean-on-a-pair rows ({@code magic.pair.<element>}): a part an attunement acts on lists them, whatever its type declares, so what a material leans to is always on show. */
    public static final String PAIR = "magic.pair.";

    /** Whether some attunement acts on {@code socket} of {@code type}: the part can be enchanted. */
    public static boolean attunable(GearType type, String socket) {
        // shortcut: the part class (working_face, housing, mount) is not on the socket; match by the socket name alone, until attunements key on words.
        return type.sockets().containsKey(socket)
                && io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.known().values().stream().anyMatch(e -> e.acts(socket, ""));
    }

    /** The pair rows for the picked part (every enchantable part of the type when {@code socket} is null). */
    private static List<String> pairs(GearType type, String socket) {
        boolean any = socket != null ? attunable(type, socket) : type.sockets().keySet().stream().anyMatch(k -> attunable(type, k));
        return !any ? List.of() : java.util.Arrays.stream(io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.values())
                .map(e -> PAIR + e.getSerializedName()).toList();
    }

    /** The prefixes of ids that name a figure outside the two lists above: a placed block's, and a part's axis. */
    public static final String BLOCK = "block.", AXIS = "axis.";

    /** The lang key of a use line's label, which the board translates ({@code gui.feedback.blueprint_table.<id>}; a block's is {@code figure.feedback.block.<Key>}). */
    public static String langKey(String id) {
        return id.startsWith(BLOCK) ? "figure.feedback.block." + id.substring(BLOCK.length()) : id.startsWith(AXIS) ? "modular.feedback.axis." + id.substring(AXIS.length())
                : "gui.feedback.blueprint_table." + id;
    }

    /** The figure an id names, or empty for a use or an axis. */
    public static Optional<Fig> fig(String id) {
        if (id.indexOf('.') >= 0)
            return Optional.empty();
        try {
            return Optional.of(Fig.valueOf(id.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** The id of a figure. */
    public static String id(Fig fig) {
        return fig.name().toLowerCase(Locale.ROOT);
    }

    /** Whether {@code id} names something the table can read: a figure, a family number, a block figure or an axis. */
    public static boolean known(String id) {
        return fig(id).isPresent() || USES.contains(id) || MACHINE_USES.contains(id) || id.startsWith(BLOCK) && id.length() > BLOCK.length() || id.startsWith(AXIS) && id.length() > AXIS.length();
    }

    /** The measures a type declares (its {@code carry.measures}); none for a type that declares none. */
    public static ModularType.Measures of(GearType type) {
        com.google.gson.JsonObject c = type.carried();
        if (!c.has("measures"))
            return ModularType.Measures.NONE;
        return ModularType.Measures.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, c.get("measures")).result().orElse(ModularType.Measures.NONE);
    }

    /** The socket an addon's old role letter names: the type's {@code carry.letters}, else the letter as it stands. */
    private static String socketOf(GearType type, String letter) {
        com.google.gson.JsonObject letters = type.carried().has("letters") ? type.carried().getAsJsonObject("letters") : new com.google.gson.JsonObject();
        return letters.has(letter) ? letters.get(letter).getAsString() : letter;
    }

    /** Whether the type states what matters. A type that does not shows everything it bakes. */
    public static boolean declared(GearType type) {
        return type != null && !of(type).show().isEmpty();
    }

    /**
     * The ids the figure panel lists for {@code type} while part {@code socket} is the one picked (null for none), in order: the part's
     * own measures first, then the rest of the type's. Empty when the type declares none.
     */
    public static List<String> show(GearType type, String socket, GearBuild build) {
        if (!declared(type))
            return List.of();
        ModularType.Measures m = of(type);
        Set<String> out = new LinkedHashSet<>();
        if (socket != null)
            out.addAll(m.roles().getOrDefault(socket, List.of()));
        out.addAll(m.show());
        out.addAll(pairs(type, null));
        out.addAll(added(type, build));
        return List.copyOf(out);
    }

    /** What the fitted addons and chosen variants of {@code build} add: each fitted addon's, then each held variant's, in part order. */
    public static List<String> added(GearType type, GearBuild build) {
        if (type == null || build == null)
            return List.of();
        ModularType.Measures m = of(type);
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet())
            for (GearBuild.Fill p : e.getValue()) {
                m.addons().forEach((letter, ids) -> {
                    if (socketOf(type, letter).equals(e.getKey()))
                        out.addAll(ids);
                });
                if (p.variant() != null && !p.variant().isEmpty())
                    out.addAll(m.variants().getOrDefault(p.variant(), List.of()));
            }
        return out;
    }

    /**
     * The ids the swatches of part {@code socket} may be sorted by: the part's own, else the type's {@code sort}, else everything it shows.
     * Never an axis: a part's measure is the same for every swatch of it, so sorting by one sorts nothing. Null when the type
     * declares none (every listed figure sorts).
     */
    public static Set<String> sortKeys(GearType type, String socket, GearBuild build) {
        if (!declared(type))
            return null;
        ModularType.Measures m = of(type);
        Set<String> out = new LinkedHashSet<>(added(type, build));
        List<String> own = socket == null ? List.of() : m.roles().getOrDefault(socket, List.of());
        if (!own.isEmpty())
            out.addAll(own);
        else
            out.addAll(m.sort().isEmpty() ? m.show() : m.sort());
        out.addAll(pairs(type, socket));
        out.removeIf(id -> id.startsWith(AXIS));
        return out;
    }

    /**
     * The figures to list for a build with {@code figures}: those the type names, in its order (with the picked part's first), that the
     * build has; every figure it has when the type names none, or none of the named is baked, so the list is never blank.
     */
    public static List<Fig> figs(GearType type, String socket, GearBuild build, ModularFigures figures) {
        List<Fig> out = new ArrayList<>();
        for (String id : show(type, socket, build))
            fig(id).filter(f -> figures.get(f) != 0).ifPresent(out::add);
        if (out.isEmpty() && !hasUses(type))
            for (Fig f : Fig.values())
                if (figures.get(f) != 0)
                    out.add(f);
        return List.copyOf(out);
    }

    /** Whether the type names any measure that is not a figure: a type that lists only numbers is not given every figure as well. */
    private static boolean hasUses(GearType type) {
        return show(type, null, null).stream().anyMatch(id -> fig(id).isEmpty());
    }

    /**
     * Ids a type names that nothing can read, for the load log. A face definition's {@code roles} and {@code addons} are keyed by the
     * letters of the hafted plan it is fitted to, and its (and the plan's) {@code variants} may name a head variant of any face.
     */
    public static List<String> problems(Map<ResourceLocation, ModularType> types) {
        List<String> out = new ArrayList<>();
        ModularType plan = types.get(io.github.soundgoodizerfan.feedback.Feedback.id("hafted_tool"));
        Set<String> faceVariants = new java.util.HashSet<>();
        for (ModularType f : types.values())
            if (f.face())
                faceVariants.addAll(variantNames(f));
        types.forEach((id, t) -> {
            // A face is fitted to the plan: its role letters are the plan's.
            ModularType letters = t.face() && plan != null ? plan : t;
            List<String> all = new ArrayList<>(t.measures().show());
            all.addAll(t.measures().sort());
            t.measures().roles().forEach((role, ids) -> {
                if (!letters.roles().containsKey(role))
                    out.add(id + " measures: role '" + role + "' is not a role of the type");
                all.addAll(ids);
            });
            t.measures().addons().forEach((role, ids) -> {
                if (!letters.roles().containsKey(role))
                    out.add(id + " measures: addon '" + role + "' is not a role of the type");
                all.addAll(ids);
            });
            Set<String> names = variantNames(t);
            if (t.face() || t.family() == ModularType.Family.HAFTED)
                names.addAll(faceVariants);
            t.measures().variants().forEach((name, ids) -> {
                if (!names.contains(name))
                    out.add(id + " measures: '" + name + "' is no variant of the type");
                all.addAll(ids);
            });
            for (String m : all)
                if (!known(m))
                    out.add(id + " measures: '" + m + "' is no figure, family number or axis");
        });
        return out;
    }

    /** The names of the variants of every part of {@code t}. */
    private static Set<String> variantNames(ModularType t) {
        Set<String> names = new java.util.HashSet<>();
        t.roles().values().forEach(r -> r.part().ifPresent(sh -> sh.variants().forEach(v -> names.add(v.name()))));
        return names;
    }
}
