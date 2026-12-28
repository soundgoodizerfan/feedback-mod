// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Unit;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;

import net.minecraft.resources.ResourceLocation;

/**
 * The one place that works out what a design's attunements do: the elemental capacity of a material, the load written effects put on a
 * part, what leaks between touching parts, how opposed signs cancel, and the flaws of overload. The acting levels it returns are what
 * every effect handler, the bake's flaw shift and the tooltips read.
 *
 * <p>In order: written levels; one hop of leaking from written levels only; written plus leaked per part and effect, clamped to
 * {@code ±RITE_MAX_LEVEL}; load per element and sign; cancel where a part loads both signs of an element; a flaw for each started
 * {@code ATTUNE_OVER_PER_FLAW} of load over capacity.
 */
public final class AttunementField {

    private AttunementField() {
    }

    /** Index of an element's side in a load or capacity array: + then -, in element order. */
    public static int side(AttunementElement element, boolean mirror) {
        return element.ordinal() * 2 + (mirror ? 1 : 0);
    }

    /**
     * One part resolved.
     *
     * @param acting   each effect's acting level on the part, signed (negative on the mirror side), never 0: the written level after leak and
     *                 cancel, moved one by the part's grain.
     * @param grain    per effect, +1 where the part is with the grain (the level is a step higher), -1 where it is against it (a step lower, never
     *                 under 1), 0 where it is neither.
     * @param twists   the twists on each acting effect that has any: the part's own, else those that leaked in with it and mean something here.
     * @param load     load per element side ({@link #side}), after cancel.
     * @param overload flaws from load past capacity.
     */
    public record Resolved(Map<Attunements.Effect, Integer> acting, Map<Attunements.Effect, Integer> grain, Map<Attunements.Effect, Set<Twist>> twists,
            int[] load, int overload) {

        static final Resolved NONE = new Resolved(Map.of(), Map.of(), Map.of(), new int[AttunementElement.values().length * 2], 0);

        /** Flaws this adds to the part in a role of this name and class: overload, plus each behaviour's flaw times its acting level. */
        public int flaw(String role, String cls) {
            int shift = overload;
            for (Map.Entry<Attunements.Effect, Integer> e : acting.entrySet()) {
                Attunements.Behaviour b = e.getKey().on(role, cls, e.getValue() < 0);
                if (b != null)
                    shift += b.flaw() * Math.abs(e.getValue());
            }
            return shift;
        }
    }

    /** A counted leak: from the part at {@code source} into the part at {@code receiver} (indices into the design's parts), signed. */
    public record Leak(int source, int receiver, Attunements.Effect effect, int level) {
    }

    /** A design resolved: {@code parts} runs beside the design's parts, empty when nothing in it is attuned. */
    public record Field(List<Resolved> parts, List<Leak> leaks) {

        static final Field NONE = new Field(List.of(), List.of());

        public Resolved part(int index) {
            return index >= 0 && index < parts.size() ? parts.get(index) : Resolved.NONE;
        }
    }

    private static final Map<GearBuild, Field> CACHE = new ConcurrentHashMap<>();

    /** Forget every resolved design: the materials, types or effects it was worked out from have been reloaded or synced. */
    public static void clear() {
        int size = CACHE.size();
        CACHE.clear();
        AttunedTint.clear();
        io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.forgetAttunements();
        if (size > 0)
            Feedback.LOGGER.debug("Cleared {} cached attunement designs", size);
    }

    /** {@code design} resolved, cached by its value. */
    public static Field of(GearBuild design) {
        if (design == null || design.fills().stream().allMatch(p -> p.attuned().isEmpty()))
            return Field.NONE;
        Field field = CACHE.get(design);
        if (field == null) {
            field = compute(design, MaterialIngredient.materialsNow());
            // shortcut: a design carrying live food state is a new key every time it changes; drop the lot past a bound.
            if (CACHE.size() >= ModularTuning.ATTUNE_CACHE_MAX)
                CACHE.clear();
            CACHE.put(design, field);
        }
        return field;
    }

    /** A thing that is one part (raw stock, a cutter head, a lone shaped part): no leaking. */
    public static Resolved single(Map<String, Float> attuned, Material material, Map<ResourceLocation, Material> materials) {
        return attuned.isEmpty() || material == null ? Resolved.NONE : resolve(written(attuned), twists(attuned), Map.of(), material, materials);
    }

    private static Field compute(GearBuild design, Map<ResourceLocation, Material> materials) {
        GearData data = GearData.known();
        GearType type = data.types().get(design.type());
        if (type == null)
            return Field.NONE;
        List<String> sockets = new ArrayList<>();
        List<GearBuild.Fill> parts = new ArrayList<>();
        design.sockets().forEach((socket, fills) -> fills.forEach(f -> {
            sockets.add(socket);
            parts.add(f);
        }));
        int n = parts.size();
        Material[] stuff = new Material[n];
        // The role (its socket's name, or that of the socket made for it) and the class (a word the part answers to) a part is read under; null where the part is not part-built.
        String[] roles = new String[n], classes = new String[n];
        List<Map<Attunements.Effect, Integer>> written = new ArrayList<>(n), incoming = new ArrayList<>(n);
        List<Map<Attunements.Effect, Set<Twist>>> twists = new ArrayList<>(n), carried = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            GearBuild.Fill p = parts.get(i);
            GearPart part = data.parts().get(p.part());
            // A held sub-item is its own build: nothing leaks into or out of it.
            if (p.held().isEmpty() && part != null) {
                stuff[i] = materials.get(GearBake.main(p, data));
                roles[i] = type.roleOf(sockets.get(i), part);
                classes[i] = Attunements.classOf(part);
            }
            written.add(stuff[i] == null || roles[i] == null ? Map.of() : written(p.attuned()));
            incoming.add(new LinkedHashMap<>());
            twists.add(written.get(i).isEmpty() ? Map.of() : twists(p.attuned()));
            carried.add(new LinkedHashMap<>());
        }
        List<Leak> raw = new ArrayList<>();
        if (!type.behaviour().equals("dish")) {
            Set<String> touching = touching(type);
            for (int from = 0; from < n; from++)
                for (int to = 0; to < n; to++) {
                    if (from == to || stuff[to] == null || roles[to] == null || written.get(from).isEmpty()
                            || !touching.contains(sockets.get(from) + "|" + sockets.get(to)))
                        continue;
                    for (Map.Entry<Attunements.Effect, Integer> e : written.get(from).entrySet()) {
                        AttunementElement element = e.getKey().element();
                        double share = Math.sqrt(carries(stuff[from], element) * carries(stuff[to], element));
                        int level = e.getValue();
                        int leaked = Integer.signum(level) * (int) Math.floor(Math.abs(level) * ModularTuning.ATTUNE_LEAK_SHARE * share + 0.5);
                        if (leaked == 0)
                            continue;
                        incoming.get(to).merge(e.getKey(), leaked, Integer::sum);
                        // A twisted word leaks twisted, unless the part has the word written on itself.
                        if (twists.get(from).containsKey(e.getKey()) && !written.get(to).containsKey(e.getKey())) {
                            String role = roles[to], cls = classes[to];
                            Set<Twist> fits = twists.get(from).get(e.getKey()).stream().filter(t -> e.getKey().takes(t, role, cls, leaked < 0))
                                    .collect(java.util.stream.Collectors.toCollection(() -> java.util.EnumSet.noneOf(Twist.class)));
                            if (!fits.isEmpty())
                                carried.get(to).put(e.getKey(), fits);
                        }
                        raw.add(new Leak(from, to, e.getKey(), leaked));
                    }
                }
        }
        List<Resolved> out = new ArrayList<>(n);
        List<Leak> counted = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (stuff[i] == null || roles[i] == null) {
                out.add(Resolved.NONE);
                continue;
            }
            Map<Attunements.Effect, Integer> combined = new LinkedHashMap<>(written.get(i));
            for (Map.Entry<Attunements.Effect, Integer> e : incoming.get(i).entrySet()) {
                Attunements.Effect effect = e.getKey();
                int own = combined.getOrDefault(effect, 0);
                int sum = clamp(own + e.getValue());
                // A leak counts only where the effect does something on this role on the side the total lands; a total of nothing, where it does anything here.
                boolean counts = sum == 0 ? effect.acts(roles[i], classes[i])
                        : effect.on(roles[i], classes[i], sum < 0) != null;
                if (!counts)
                    continue;
                if (sum == 0)
                    combined.remove(effect);
                else
                    combined.put(effect, sum);
                for (Leak l : raw)
                    if (l.receiver() == i && l.effect().equals(effect))
                        counted.add(l);
            }
            out.add(resolve(combined, twists.get(i), carried.get(i), stuff[i], materials));
        }
        return new Field(List.copyOf(out), List.copyOf(counted));
    }

    private static int clamp(int level) {
        return Math.max(-ModularTuning.riteCeiling(), Math.min(ModularTuning.riteCeiling(), level));
    }

    /** The written levels of a part by effect, an effect no row names and a level of 0 left out. */
    private static Map<Attunements.Effect, Integer> written(Map<String, Float> attuned) {
        Map<Attunements.Effect, Integer> out = new LinkedHashMap<>();
        attuned.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            Attunements.Effect effect = Attunements.byKey(e.getKey());
            int level = clamp(Math.round(e.getValue()));
            if (effect != null && level != 0)
                out.put(effect, level);
        });
        return out;
    }

    /** The twists written on a part, by the effect each is on. */
    private static Map<Attunements.Effect, Set<Twist>> twists(Map<String, Float> attuned) {
        Map<Attunements.Effect, Set<Twist>> out = new LinkedHashMap<>();
        for (String key : attuned.keySet()) {
            Attunements.Effect effect = Twist.is(key) ? Attunements.byKey(Twist.word(key)) : null;
            if (effect != null)
                out.put(effect, Twist.of(attuned, effect.key()));
        }
        return out;
    }

    /** Load of each element side from {@code levels}, before cancel. Each twist, written on the part or leaked in, loads as one more level of its word. */
    private static int[] loads(Map<Attunements.Effect, Integer> levels, Map<Attunements.Effect, Set<Twist>> twists) {
        int[] load = new int[AttunementElement.values().length * 2];
        levels.forEach((effect, level) -> load[side(effect.element(), level < 0)] +=
                ModularTuning.ATTUNE_LOAD_PER_LEVEL * (Math.abs(level) + twists.getOrDefault(effect, Twist.NONE).size()));
        return load;
    }

    /** Cancel and overload for one part holding {@code combined} levels, with the {@code twists} written on it and those {@code carried} in by a leak. */
    private static Resolved resolve(Map<Attunements.Effect, Integer> combined, Map<Attunements.Effect, Set<Twist>> twists, Map<Attunements.Effect, Set<Twist>> carried,
            Material material, Map<ResourceLocation, Material> materials) {
        Map<Attunements.Effect, Set<Twist>> bent = new LinkedHashMap<>(carried);
        bent.putAll(twists);
        int[] load = loads(combined, bent);
        boolean[] opposed = new boolean[AttunementElement.values().length];
        for (AttunementElement element : AttunementElement.values()) {
            int plus = side(element, false), minus = side(element, true);
            int smaller = Math.min(load[plus], load[minus]);
            if (smaller <= 0)
                continue;
            opposed[element.ordinal()] = true;
            int drop = Math.round(smaller * ModularTuning.ATTUNE_CANCEL_SHARE);
            load[plus] -= drop;
            load[minus] -= drop;
        }
        Map<Attunements.Effect, Integer> acting = new LinkedHashMap<>(), moved = new LinkedHashMap<>();
        combined.forEach((effect, level) -> {
            int held = !opposed[effect.element().ordinal()] ? Math.abs(level)
                    : Math.max(1, Math.round(Math.abs(level) * ModularTuning.ATTUNE_CANCEL_LEVEL));
            // Grain moves the level last: a part that takes the side gladly acts one higher, one that resists acts one lower.
            float grain = grain(material, effect.element(), level < 0, materials);
            int way = grain >= ModularTuning.ATTUNE_GRAIN_WITH ? 1 : grain <= -ModularTuning.ATTUNE_GRAIN_WITH ? -1 : 0;
            acting.put(effect, Integer.signum(level) * Math.max(1, held + way));
            moved.put(effect, way);
        });
        int overload = 0;
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                int over = load[side(element, mirror)] - capacity(material, element, mirror, materials);
                if (over > 0)
                    overload += (over + ModularTuning.ATTUNE_OVER_PER_FLAW - 1) / ModularTuning.ATTUNE_OVER_PER_FLAW;
            }
        return new Resolved(acting, moved, bent, load, overload);
    }

    // --- writing ----------------------------------------------------------------------------------

    /**
     * The level of {@code effect} that fits a part already holding {@code attuned}, on the side {@code signed} names: {@code signed} lowered
     * until that side's load, with any older writing of the effect replaced, is within capacity plus {@code headroom}. 0 when level 1 does
     * not fit, or the side is a mirror the effect lacks. Twists {@code attuned} already has on the effect count in the load.
     */
    public static int fit(Map<String, Float> attuned, Attunements.Effect effect, int signed, Material material,
                          Map<ResourceLocation, Material> materials, int headroom) {
        int sign = Integer.signum(signed);
        if (sign != 0 && !effect.writes(sign < 0))
            return 0;
        int limit = capacity(material, effect.element(), sign < 0, materials) + headroom(material, effect.element(), sign < 0, materials, headroom);
        Map<Attunements.Effect, Integer> held = written(attuned);
        Map<Attunements.Effect, Set<Twist>> twists = twists(attuned);
        for (int level = Math.min(Math.abs(signed), ModularTuning.riteCeiling()); level > 0; level--) {
            held.put(effect, sign * level);
            if (resolve(held, twists, Map.of(), material, materials).load()[side(effect.element(), sign < 0)] <= limit)
                return sign * level;
        }
        return 0;
    }

    /**
     * {@code headroom} as a part of {@code material} gets it on one side: all of it at grain 0 or with the grain, falling linearly to half
     * at grain -1, none where the pair is null.
     */
    public static int headroom(Material material, AttunementElement element, boolean mirror, Map<ResourceLocation, Material> materials, int headroom) {
        if (isNull(material, element, materials))
            return 0;
        float grain = grain(material, element, mirror, materials);
        return grain >= 0f ? headroom : Math.round(headroom * (1f + ModularTuning.ATTUNE_HEADROOM_LOSS * grain));
    }

    /** Whether level 1 of either side of {@code effect} can be written on a part holding {@code attuned}. */
    public static boolean room(Map<String, Float> attuned, Attunements.Effect effect, Material material, Map<ResourceLocation, Material> materials) {
        return fit(attuned, effect, 1, material, materials, ModularTuning.ATTUNE_WRITE_OVER) != 0
                || fit(attuned, effect, -1, material, materials, ModularTuning.ATTUNE_WRITE_OVER) != 0;
    }

    // --- capacity ---------------------------------------------------------------------------------

    /**
     * What a part of {@code material} holds of one side of an element: the file's figure if it states the element; else, if a constituent
     * of its composition states it, the shares of the constituents' figures (stated or derived, one level deep) with the unlisted
     * remainder at this material's derived figure; else the figure derived from its properties.
     */
    public static int capacity(Material material, AttunementElement element, boolean mirror, Map<ResourceLocation, Material> materials) {
        return isNull(material, element, materials) ? 0 : side(lean(material, element, materials), mirror);
    }

    /**
     * Whether {@code material} takes no part in a pair: its file says so, or its composition's null constituents (one level deep) hold
     * more than half of it.
     */
    public static boolean isNull(Material material, AttunementElement element, Map<ResourceLocation, Material> materials) {
        if (material.get(MaterialFacets.NULL_ELEMENTS).contains(element))
            return true;
        Map<ResourceLocation, Float> composition = material.get(MaterialFacets.COMPOSITION);
        if (composition.isEmpty())
            return false;
        float total = 0f;
        for (float share : composition.values())
            total += share;
        float scale = total > 1f ? 1f / total : 1f;
        float nulled = 0f;
        for (Map.Entry<ResourceLocation, Float> e : composition.entrySet()) {
            Material part = materials.get(e.getKey());
            if (part != null && part.get(MaterialFacets.NULL_ELEMENTS).contains(element))
                nulled += e.getValue() * scale;
        }
        return nulled > 0.5f;
    }

    /** What a part of {@code material} leans toward one side of an element: its lean, sign flipped for the mirror side. Above 0 is with the grain, below 0 against it. */
    public static float grain(Material material, AttunementElement element, boolean mirror, Map<ResourceLocation, Material> materials) {
        float lean = lean(material, element, materials);
        return mirror ? -lean : lean;
    }

    /**
     * Where {@code material} stands on a pair, -1 (wholly the mirror) to 1 (wholly the element), 0 the middle that takes both alike:
     * the file's figure if it states the element; else, if a constituent of its composition states it, the shares of the constituents'
     * leans (stated or derived, one level deep) with the unlisted remainder at this material's derived one; else derived from its
     * properties. A null element has no lean and reads 0.
     */
    public static float lean(Material material, AttunementElement element, Map<ResourceLocation, Material> materials) {
        if (isNull(material, element, materials))
            return 0f;
        Map<ResourceLocation, Float> composition = material.get(MaterialFacets.COMPOSITION);
        if (!material.get(MaterialFacets.ATTUNING_ELEMENTS).containsKey(element)
                && composition.keySet().stream().map(materials::get).anyMatch(m -> m != null && m.get(MaterialFacets.ATTUNING_ELEMENTS).containsKey(element))) {
            float total = 0f;
            for (float share : composition.values())
                total += share;
            // Shares written as parts (summing past 1) are normalised; fractions short of 1 leave a remainder.
            float scale = total > 1f ? 1f / total : 1f;
            float sum = 0f, listed = 0f;
            for (Map.Entry<ResourceLocation, Float> e : composition.entrySet()) {
                Material part = materials.get(e.getKey());
                if (part == null)
                    continue;
                float share = e.getValue() * scale;
                sum += share * ownLean(part, element);
                listed += share;
            }
            return sum + Math.max(0f, 1f - listed) * derived(material, element);
        }
        return ownLean(material, element);
    }

    /** {@link #lean} by the material's own file alone, no composition. */
    public static float ownLean(Material m, AttunementElement element) {
        if (m.get(MaterialFacets.NULL_ELEMENTS).contains(element))
            return 0f;
        Integer stated = m.get(MaterialFacets.ATTUNING_ELEMENTS).get(element);
        return stated != null ? stated / 100f : derived(m, element);
    }

    /** {@link #capacity} by the material's own file alone, no composition. */
    public static int own(Material m, AttunementElement element, boolean mirror) {
        return m.get(MaterialFacets.NULL_ELEMENTS).contains(element) ? 0 : side(ownLean(m, element), mirror);
    }

    /**
     * What a lean holds of one side: the middle's figure raised by the span toward the favoured side (to {@code ATTUNE_DERIVED_MAX} at
     * most), and on the opposed half falling linearly from the middle to nothing at the full opposite lean.
     */
    private static int side(float lean, boolean mirror) {
        float grain = mirror ? -lean : lean;
        float held = grain >= 0f ? ModularTuning.ATTUNE_CAP_MIDDLE + ModularTuning.ATTUNE_CAP_SPAN * grain
                : ModularTuning.ATTUNE_CAP_MIDDLE * (1f + grain);
        return Math.max(0, Math.min(ModularTuning.ATTUNE_DERIVED_MAX, Math.round(held)));
    }

    /**
     * The lean a material's own figures give: its element side less its mirror side. Each side is the geometric mean of two figures
     * ({@link #both}), so neither alone says much and no lean follows one figure in a line. A missing figure says nothing. Derived
     * leans stop short of the full step, which only a stated figure reaches.
     */
    private static float derived(Material m, AttunementElement element) {
        var thermal = m.thermal();
        var mech = m.mechanical();
        var conductivity = m.electrical().conductivity();
        boolean metal = m.kind().orElse(null) == Material.Kind.METAL;
        boolean fluid = m.kind().orElse(null) == Material.Kind.FLUID;
        float fuel = fuel(m);
        float score = switch (element) {
            case EMBER -> both(fuel, ease(m))
                    - (fuel > 0f || living(m) ? 0f : both(
                            ratio(thermal.specificHeat().map(Unit::raw), ModularTuning.ATTUNE_STASIS_SPECIFIC_HEAT),
                            ratio(thermal.latentHeatFusion().map(Unit::raw), ModularTuning.ATTUNE_STASIS_LATENT_HEAT)));
            case BRINE -> (fluid ? both(runniness(m), 1f - fuel) : 0f)
                    - both(mech.friction().map(v -> share(1f - v)).orElse(fluid ? ModularTuning.ATTUNE_OLEUM_FLUID_SLIP : 0f), fuel);
            case LOAM -> both(ratio(mech.toughness().map(Unit::raw), ModularTuning.ATTUNE_LOAM_TOUGHNESS),
                            ratio(mech.yieldStrength().map(Unit::raw), ModularTuning.ATTUNE_LOAM_YIELD))
                    - both(ratio(mech.ductility().map(v -> (float) v), ModularTuning.ATTUNE_LOAM_DUCTILITY), softness(m));
            case ZEPHYR -> (airy(m) ? both(lightness(m), softness(m)) : 0f)
                    - both(order(m), share(m.hardness().raw() / ModularTuning.ATTUNE_DESMOS_HARDNESS));
            case FULGUR -> both(conductivity.map(AttunementField::share).orElse(0f),
                            ratio(thermal.conductivity().map(Unit::raw), ModularTuning.ATTUNE_CARRY_THERMAL))
                    - (metal ? 0f : both(insulates(m), 1f - ratio(thermal.conductivity().map(Unit::raw), ModularTuning.ATTUNE_CARRY_THERMAL)));
            case ANIMA -> (living(m) ? ModularTuning.ATTUNE_PLAIN_LIFE * both(moisture(m), nourishment(m)) : 0f)
                    - both(m.get(MaterialFacets.SOUL).orElse(0f), m.corrosionResistance().orElse(ModularTuning.ATTUNE_SOUL_KEPT));
            case MOROS -> emits(m) ? -thelema(m)
                    : both(Math.max(m.corrosionResistance().map(r -> 1f - r).orElse(0f),
                                    share(MaterialFacets.corrosivity(m) / ModularTuning.ATTUNE_MOROS_CORROSIVE)),
                            share(ModularTuning.ATTUNE_MOROS_WEIGHTLESS + m.density().raw() / ModularTuning.ATTUNE_MOROS_HEAVY))
                    - thelema(m);
        };
        return ModularTuning.ATTUNE_DERIVED_LEAN * Math.max(-1f, Math.min(1f, score));
    }

    /** The geometric mean of two figures, each 0 to 1: nothing unless both speak. */
    private static float both(float a, float b) {
        return (float) Math.sqrt(share(a) * share(b));
    }

    private static float ratio(java.util.Optional<Float> figure, float full) {
        return figure.map(v -> share(v / full)).orElse(0f);
    }

    /** How much of a fuel it is: its flame's heat, else a flat figure for what is only marked flammable. */
    private static float fuel(Material m) {
        var flame = m.get(MaterialFacets.COMBUSTION).flatMap(c -> c.flameTemperature());
        if (flame.isPresent())
            return share(flame.get().raw() / ModularTuning.ATTUNE_EMBER_FLAME);
        return m.traits().contains(Material.Trait.FLAMMABLE) ? ModularTuning.ATTUNE_EMBER_MARKED : 0f;
    }

    /** How readily it takes light: from its flash point where it has one, else from how fast its fire spreads. */
    private static float ease(Material m) {
        var burn = m.get(MaterialFacets.COMBUSTION);
        var flash = burn.flatMap(c -> c.flashPoint());
        if (flash.isPresent())
            return share(1f - flash.get().raw() / ModularTuning.ATTUNE_EMBER_FLASH);
        float spread = burn.map(c -> c.spread()).orElse(0f);
        return share(ModularTuning.ATTUNE_EMBER_EASE + spread / ModularTuning.ATTUNE_EMBER_SPREAD);
    }

    private static float runniness(Material m) {
        return m.molten().viscosity().map(v -> share(1f - (float) Math.log10(Math.max(1f, v)) / ModularTuning.ATTUNE_BRINE_THICK)).orElse(0f);
    }

    private static float softness(Material m) {
        return share(1f - m.hardness().raw() / ModularTuning.ATTUNE_LOAM_HARDNESS);
    }

    /** Only gases, porous or plant stuff and very light metals can be airy at all: a rock at rest is not. */
    private static boolean airy(Material m) {
        Material.Kind kind = m.kind().orElse(null);
        float density = m.density().raw();
        return density > 0f && (density < ModularTuning.ATTUNE_ZEPHYR_GAS || m.traits().contains(Material.Trait.POROUS)
                || kind == Material.Kind.METAL && density < ModularTuning.ATTUNE_ZEPHYR_LIGHT_METAL);
    }

    private static float lightness(Material m) {
        return share(1f - m.density().raw() / ModularTuning.ATTUNE_ZEPHYR_LIGHT);
    }

    private static float order(Material m) {
        float order = m.get(MaterialFacets.STRUCTURAL_ORDER).orElseGet(() -> m.kind().orElse(null) == Material.Kind.CRYSTAL
                ? ModularTuning.ATTUNE_DESMOS_CRYSTAL + ModularTuning.ATTUNE_DESMOS_HARD * share(m.hardness().raw() / ModularTuning.ATTUNE_DESMOS_HARDNESS)
                : 0f);
        return Math.max(order, share(m.separation().magnetism()));
    }

    private static float insulates(Material m) {
        return m.electrical().insulation()
                .map(band -> share(ModularTuning.ATTUNE_OBEX_LV + ModularTuning.ATTUNE_OBEX_PER_BAND * band.ordinal()))
                .orElseGet(() -> m.electrical().conductivity().map(c -> ModularTuning.ATTUNE_OBEX_UNRATED * (1f - share(c))).orElse(0f));
    }

    private static float moisture(Material m) {
        return m.get(MaterialFacets.FOOD).map(food -> food.moisture()).orElse(m.traits().contains(Material.Trait.WOODY) ? ModularTuning.ATTUNE_ANIMA_SAP : 0f);
    }

    private static float nourishment(Material m) {
        return m.get(MaterialFacets.FOOD).map(food -> share(ModularTuning.ATTUNE_ANIMA_FOOD + food.fat() + food.fibre()))
                .orElse(m.traits().contains(Material.Trait.WOODY) ? ModularTuning.ATTUNE_ANIMA_GRAIN : 0f);
    }

    private static boolean emits(Material m) {
        return m.get(MaterialFacets.RADIOACTIVITY).map(r -> r.raw() > 0f).orElse(false);
    }

    /** How far a material's own make weathers, on the experience level's scale: it corrodes and lets things in. What makes a store leak. */
    public static float decay(Material m) {
        return m.corrosionResistance().map(r -> ModularTuning.XP_DECAY_CORRODES * share(1f - r)).orElse(0f)
                + (m.traits().contains(Material.Trait.POROUS) ? ModularTuning.XP_DECAY_POROUS : 0f);
    }

    /** Magic's own stuff, 0 to 1: a crystal by how it bends light and how hard it is, an emitter by its dose rate and weight. */
    private static float thelema(Material m) {
        if (emits(m))
            return both(ratio(m.get(MaterialFacets.RADIOACTIVITY).map(Unit::raw), ModularTuning.ATTUNE_THELEMA_DOSE),
                    share(ModularTuning.ATTUNE_THELEMA_WEIGHTLESS + m.density().raw() / ModularTuning.ATTUNE_THELEMA_HEAVY));
        if (m.kind().orElse(null) != Material.Kind.CRYSTAL)
            return 0f;
        float refraction = m.get(MaterialFacets.REFRACTIVE_INDEX).orElse(ModularTuning.ATTUNE_THELEMA_CRYSTAL_INDEX);
        return both(share((refraction - 1f) / ModularTuning.ATTUNE_THELEMA_INDEX_SPAN), share(m.hardness().raw() / ModularTuning.ATTUNE_DESMOS_HARDNESS));
    }

    /** How much mana a magic part of {@code m} holds: the file's figure, else the mean of every capacity of every element. */
    public static float manaCapacity(Material m, Map<ResourceLocation, Material> materials) {
        return m.get(MaterialFacets.MANA_CAPACITY).orElseGet(() -> meanCapacity(m, materials));
    }

    /** How fast a magic part of {@code m} passes mana: the file's figure, else as {@link #manaCapacity}'s derivation. */
    public static float manaFlow(Material m, Map<ResourceLocation, Material> materials) {
        return m.get(MaterialFacets.MANA_FLOW).orElseGet(() -> meanCapacity(m, materials));
    }

    /** How strongly a material leans at all, on the mana figures' scale: from the mean distance from the middle over every pair, a null one counting as none. */
    public static float meanCapacity(Material m, Map<ResourceLocation, Material> materials) {
        float total = 0f;
        for (AttunementElement element : AttunementElement.values())
            total += Math.abs(lean(m, element, materials));
        return ModularTuning.MANA_DERIVED_BASE + ModularTuning.MANA_DERIVED_SPAN * total / AttunementElement.values().length;
    }

    private static float share(float ratio) {
        return Math.max(0f, Math.min(1f, ratio));
    }


    /** Whether it is, or was, alive: grown wood, or a foodstuff or plant kind. */
    private static boolean living(Material m) {
        if (m.traits().contains(Material.Trait.WOODY))
            return true;
        Material.Kind kind = m.kind().orElse(null);
        return kind != null && switch (kind) {
            case ORGANIC, GRAIN, VEGETABLE, FRUIT, FUNGUS, HERB, FLOWER, ANIMAL, SEAFOOD, DAIRY, CONFECTION, DOUGH, DISH -> true;
            default -> false;
        };
    }

    /** How well a part of {@code m} passes an element on, 0 to 1; a missing figure passes nothing. */
    private static float carries(Material m, AttunementElement element) {
        return switch (element) {
            case EMBER -> m.thermal().conductivity().map(c -> share(c.raw() / ModularTuning.ATTUNE_CARRY_THERMAL)).orElse(0f);
            case BRINE -> m.corrosionResistance().map(r -> share(1f - r)).orElse(0f);
            case LOAM -> m.mechanical().toughness().map(t -> share(t.raw() / ModularTuning.ATTUNE_LOAM_TOUGHNESS)).orElse(0f);
            case ZEPHYR -> m.density().raw() <= 0f ? 0f : share(1f - m.density().raw() / ModularTuning.ATTUNE_ZEPHYR_LIGHT);
            case FULGUR -> m.electrical().conductivity().map(AttunementField::share).orElse(0f);
            case ANIMA -> living(m) ? 1f : 0f;
            case MOROS -> m.kind().orElse(null) == Material.Kind.CRYSTAL ? 1f
                    : m.kind().orElse(null) == Material.Kind.GLASS ? ModularTuning.ATTUNE_CARRY_GLASS : 0f;
        };
    }

    /**
     * Socket name pairs ({@code "head|haft"}, both ways) that touch: a socket and the one it hangs on.
     * shortcut: the old model also read the drawn patterns and the board's joins; the hang is the declared contact until a type states more.
     */
    private static Set<String> touching(GearType type) {
        Set<String> out = new HashSet<>();
        type.sockets().forEach((name, socket) -> {
            if (!socket.on().isEmpty()) {
                out.add(name + "|" + socket.on());
                out.add(socket.on() + "|" + name);
            }
        });
        return out;
    }

    private static void link(Set<String> out, List<String> pair) {
        if (pair.size() != 2 || pair.get(0).equals(pair.get(1)))
            return;
        out.add(pair.get(0) + "|" + pair.get(1));
        out.add(pair.get(1) + "|" + pair.get(0));
    }
}
