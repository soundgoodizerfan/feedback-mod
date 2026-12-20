// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The {@code swung} and {@code shears} behaviours: a head on a haft (or a blade on a pivot) swung by hand. Mass, balance and swing from
 * where each part hangs; each head's blow, bite and dig from the wear zone; the joint from what holds the head on.
 *
 * <p>Geometry is the type's (each socket's {@code at}, {@code rides} and {@code length} per item), except where a head sits on the haft,
 * which the head gives ({@code seat}: a sword's blade starts at the grip, other heads sit 8 cm up).
 */
public final class GearSwung {

    private GearSwung() {
    }

    /**
     * The stats of {@code build}, by name, or an empty map when it is not a swung build (no wearing part). {@code step} is how worn it is
     * ({@link ModularTuning#WEAR_FACTOR}); {@code edge} how it was ground.
     */
    public static Map<String, Float> bake(GearBuild build, GearData data, Map<ResourceLocation, Material> table, int step, Edge edge) {
        Map<String, Float> f = new LinkedHashMap<>();
        GearType type = data.types().get(build.type());
        if (type == null)
            return f;
        List<Placed> placed = Placed.all(build, type, data, table);
        if (placed == null)
            return f;
        Placed front = placed.stream().filter(p -> p.socket().wears()).findFirst().orElse(null);
        if (front == null)
            return f;
        boolean faced = type.sockets().values().stream().anyMatch(s -> "head".equals(s.wants().word()));
        List<Placed> heads = faced ? placed.stream().filter(p -> "head".equals(p.word())).toList() : List.of(front);
        JsonObject typeCarry = GearBake.carry(type.carry());
        JsonObject frontFace = faced ? face(front) : null;
        float wearLitres = GearBake.number(frontFace != null ? frontFace : typeCarry, "wear_litres", 0.375f);
        float worn = ModularTuning.WEAR_FACTOR[Math.min(step, ModularTuning.WEAR_FACTOR.length - 1)];

        // The wear zone: the front head's edge, a harder tip set into it, as thick and as flawed as forged.
        Material body = front.view().body(table);
        Placed set = placed.stream().filter(p -> p.carry().has("set") && front.name().equals(p.socket().on())).findFirst().orElse(null);
        // shortcut: attunement flaw shift and file marks are stack state not carried by a GearBuild yet; add them with the stack data.
        ModularBake.Zone zone = ModularBake.section(ModularBake.mix(front.view().edgeZone(table), body, set == null ? null : set.view().body(table),
                        1f, ModularTuning.TIP_SHARE), front.view().section() * (set == null ? 1f : set.view().section()),
                Math.max(0, Math.min(ForgeRhythm.MAX_FLAW, front.view().fill().flaw())));
        // shortcut: a plated coat is stack state too; the bake reads none until the stack data moves.
        f.put("corrosion", body.corrosionResistance().orElse(0f));
        f.put("durability", (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * zone.wear() * wearLitres)));
        f.put("hardness", zone.hardness());
        f.put("edge_toughness", zone.toughness());

        // Mass and lever of every part: the one gear mass figure, each part's real weight at its distance from the hand.
        GearMass gear = GearMass.hand(placed, table, p -> true);
        float rodLength = gear.rod(), reachLength = gear.reach();
        float total = gear.total(), feltTotal = gear.felt(), rodMass = 0, struck = 0;
        Map<String, Float> headMass = new HashMap<>();
        for (Placed p : placed) {
            float m = p.view().mass(p.socket(), table);
            if (rod(p))
                rodMass += m;
            else if (heads.contains(p)) {
                struck += m;
                headMass.put(p.name(), m);
            }
        }
        if (struck == 0)
            struck = rodMass;
        float swing = net.minecraft.util.Mth.clamp(ModularTuning.SWING_K / (float) Math.pow(gear.inertia() + ModularTuning.BALANCE_K * gear.lift(), ModularTuning.SWING_EXPONENT),
                ModularTuning.SWING_MIN, ModularTuning.SWING_MAX);
        float tip = reachLength * swing * (float) Math.PI;
        float bestDamage = -1;
        for (int i = 0; i < heads.size(); i++) {
            Placed head = heads.get(i);
            ModularBake.Zone z = i == 0 ? zone : ModularBake.section(head.view().edgeZone(table), head.view().section(), head.view().fill().flaw());
            float mass = headMass.getOrDefault(head.name(), rodMass);
            float impact = 0.5f * (mass + ModularTuning.ROD_STRIKE_SHARE * rodMass) * tip * tip;
            float bite = ModularBake.bite(z.bite(), edge);
            JsonObject face = faced ? face(head) : null;
            float strike = (faced ? GearBake.number(face, "strike", 1f) : GearBake.number(typeCarry, "strike", 1f)) * head.view().strike();
            float damage = 1 + ModularTuning.DAMAGE_K * strike * bite * (float) Math.sqrt(impact) * worn;
            float dig = ModularTuning.DIG_K * bite * (float) Math.sqrt(impact) * worn;
            String suffix = i == 2 ? "_third" : i > 0 ? "_off" : "";
            f.put("dig_speed" + suffix, dig);
            if (i > 0) {
                f.put("hardness" + suffix, z.hardness());
                f.put("edge_toughness" + suffix, z.toughness());
            }
            if (faced) {
                // Each face lasts as long as its own edge and stock do; the bar follows the most worn one.
                float litres = (i == 0 ? wearLitres : GearBake.number(face, "wear_litres", wearLitres))
                        * net.minecraft.util.Mth.clamp(head.view().volumeScale(), ModularTuning.WEAR_VOLUME_MIN, ModularTuning.WEAR_VOLUME_MAX);
                f.put(i == 0 ? "durability" : i == 1 ? "durability_b" : "durability_c",
                        (float) Math.max(1, Math.round(ModularTuning.DURABILITY_K * z.wear() * litres)));
                // A hammer face lands the hand's blow; how much of it the head's size allows is the bench fit, below.
                if (face != null && "hammer".equals(string(face, "family")) && GearBake.number(face, "strike", 1f) > 0f)
                    f.put("strike_st", Math.max(f.getOrDefault("strike_st", 0f),
                            ModularTuning.HAND_ST_PER_MU_COMPETENCE * total * z.wear() * worn * strike));
            }
            if (damage > bestDamage) {
                bestDamage = damage;
                f.put("impact", impact);
                f.put("bite", bite);
                f.put("damage", damage);
            }
        }
        if (bestDamage < 0)
            f.put("damage", 1f);
        f.put("mass", total);
        f.put("balance", feltTotal > 0 && reachLength > 0 ? Math.min(1f, gear.moment() / (feltTotal * reachLength)) : 0f);
        f.put("swing", swing);
        f.put("attack_speed", swing * worn);
        f.put("reach", Math.max(0, reachLength - ModularTuning.REACH_REFERENCE) * ModularTuning.REACH_PER_METRE);
        f.put("haft_length", rodLength);
        f.put("joint", joint(placed, heads, struck, reachLength, rodLength, table));
        bound(placed, f, table);
        fits(heads.isEmpty() ? null : heads.getFirst(), faced, headMass, rodLength, f);
        styles(build, data, heads, headMass, rodLength, f);
        if ("shears".equals(type.behaviour()))
            shears(front, placed, f, worn, table);
        return f;
    }

    /** Whether the part is swung as a rod about the hand: the haft, which has a length. */
    private static boolean rod(Placed p) {
        return GearBake.number(p.carry(), "length", 0f) > 0f;
    }

    /** The face a head part was folded from: its strike, wear litres and family. shortcut: read from carry until heads are ported. */
    private static JsonObject face(Placed head) {
        JsonObject face = GearBake.carry(head.view().part().carry()).getAsJsonObject("face");
        return face == null ? new JsonObject() : face;
    }

    private static String string(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
    }

    /** Leverage on the joint over what the haft, head and any binding, edge guard or guard carry together. */
    private static float joint(List<Placed> placed, List<Placed> heads, float struck, float reachLength, float rodLength,
                               Map<ResourceLocation, Material> table) {
        if (rodLength == 0)
            return 0;
        float weakest = Float.MAX_VALUE, binding = 0;
        for (Placed p : placed) {
            if ("binding".equals(p.word()) || "edge_guard".equals(p.word()))
                binding += p.read("joint_rating", 0f, table);
            else if ("guard".equals(p.word()))
                // a guard seated where head meets grip braces the joint with a share of its own strength
                binding += ModularTuning.GUARD_JOINT_SHARE * ModularBake.strength(p.view().body(table));
            else if (rod(p) || heads.contains(p))
                weakest = Math.min(weakest, ModularBake.strength(p.view().body(table)));
        }
        float capacity = ModularTuning.JOINT_K * (weakest + binding);
        return capacity > 0 ? struck * reachLength / capacity : 0;
    }

    /** A binding takes knocks the head would: the stronger it holds, the longer every face lasts. */
    private static void bound(List<Placed> placed, Map<String, Float> f, Map<ResourceLocation, Material> table) {
        float held = 0;
        for (Placed p : placed)
            if ("binding".equals(p.word()))
                held += p.read("joint_rating", 0f, table);
        if (held <= 0)
            return;
        float life = 1f + ModularTuning.BINDING_DURABILITY * GearTuning.saturate(held, ModularTuning.FITTING_STRENGTH_HALF);
        for (String fig : new String[] {"durability", "durability_b", "durability_c"})
            if (f.containsKey(fig))
                f.put(fig, (float) Math.max(1, Math.round(f.get(fig) * life)));
    }

    /** The front head's mass, and how well it does a hammer's bench work, or for a blade how well it works as a knife. */
    private static void fits(Placed head, boolean faced, Map<String, Float> headMass, float haft, Map<String, Float> f) {
        if (head == null)
            return;
        float mass = headMass.getOrDefault(head.name(), 0f);
        f.put("head_mass", mass);
        String combat = faced ? string(face(head), "family") : "";
        GearBake.View v = head.view();
        if (combat.equals("hammer")) {
            float bench = fade(mass, ModularTuning.BENCH_HAMMER_FULL_MU, ModularTuning.BENCH_HAMMER_NONE_MU);
            f.put("bench_hammer", bench);
            if (f.containsKey("strike_st"))
                f.put("strike_st", f.get("strike_st") * bench);
            f.put("face_area", faceArea(v));
        }
        if (!combat.equals("blade"))
            return;
        float edge = v.axes().containsKey("length") ? v.axis("length") : 20f;
        float long_ = net.minecraft.util.Mth.clamp((haft - ModularTuning.KNIFE_HAFT_FROM) / (ModularTuning.KNIFE_HAFT_TO - ModularTuning.KNIFE_HAFT_FROM), 0f, 1f);
        f.put("bench_knife", fade(edge, ModularTuning.KNIFE_FULL_CM, ModularTuning.KNIFE_NONE_CM) * (1f - ModularTuning.KNIFE_HAFT_LOSS * long_));
    }

    /**
     * Bakes the fit of every style the live heads offer, front head first, as {@code style.<id>}, and the index of the head that
     * delivers it as {@code style_head.<id>}. A head that already gave an id keeps it; a style whose {@code needs} the build does not
     * reach is not offered. A point's face ({@code face_cm2}) stands as {@code face_area} when no hammer face gave one.
     */
    private static void styles(GearBuild build, GearData data, List<Placed> heads, Map<String, Float> headMass, float haft, Map<String, Float> f) {
        List<GearHead> gearHeads = GearHead.of(build, data);
        for (int i = 0; i < gearHeads.size(); i++) {
            GearHead gh = gearHeads.get(i);
            Placed head = heads.stream().filter(p -> p.name().equals(gh.socket())).findFirst().orElse(null);
            if (head == null || gh.spent())
                continue;
            GearBuild.Fill fill = build.fill(gh.socket());
            var raw = GearHead.rawStyles(fill, data);
            for (StrikeStyle style : gh.styles()) {
                String key = StrikeStyle.key(style.id());
                if (f.containsKey(key) || !style.needs().entrySet().stream().allMatch(n -> f.getOrDefault(n.getKey(), 0f) >= n.getValue()))
                    continue;
                float face = "hammer".equals(gh.family()) ? faceArea(head.view()) : StrikeStyle.faceCm2(raw, style.id());
                if (face > 0f && !f.containsKey("face_area"))
                    f.put("face_area", face);
                f.put(key, net.minecraft.util.Mth.clamp(fit(style.id(), head.view(), headMass.getOrDefault(head.name(), 0f), haft, face, f), 0.01f, 1f));
                f.put(StrikeStyle.headKey(style.id()), (float) i);
            }
        }
    }

    /** A hammer head's striking face, square centimetres. */
    private static float faceArea(GearBake.View v) {
        float across = v.axes().containsKey("head_size") ? v.axis("head_size") : ModularTuning.FACE_DEFAULT_CM;
        return across * across * v.param("face", 1f);
    }

    /** How well a head of mass {@code mass} on {@code haft} metres of rod does style {@code id}, 0 to 1 before clamping. */
    private static float fit(String id, GearBake.View v, float mass, float haft, float face, Map<String, Float> f) {
        float balance = f.getOrDefault("balance", 0f);
        float heavy = mass / (mass + ModularTuning.SMASH_FIT_HALF_MU);
        return switch (id) {
            case "slash" -> {
                float edge = v.axes().containsKey("length") ? v.axis("length") : 20f;
                yield ModularTuning.SWING_SCALE * edge / (ModularTuning.SWING_EDGE_CM + edge)
                        * (ModularTuning.SWING_BALANCE_FLOOR + (1f - ModularTuning.SWING_BALANCE_FLOOR) * balance) * v.param("swing", 1f);
            }
            case "thrust" -> {
                float edge = v.axes().containsKey("length") ? v.axis("length") : 20f;
                float width = v.axes().containsKey("width") ? v.axis("width") : 4f;
                float thickness = v.axes().containsKey("thickness") ? v.axis("thickness") : 5f;
                float point = Math.min(1f, (float) Math.sqrt(ModularTuning.STAB_SECTION / Math.max(0.1f, width * thickness))) * v.param("stab", 1f);
                float behind = ModularTuning.STAB_HAFT_FLOOR + (1f - ModularTuning.STAB_HAFT_FLOOR) * net.minecraft.util.Mth.clamp(haft / ModularTuning.STAB_HAFT_FULL, 0f, 1f);
                yield point * ModularTuning.STAB_HEAD_MU / (ModularTuning.STAB_HEAD_MU + mass) * behind
                        * ModularTuning.STAB_EDGE_CM / (ModularTuning.STAB_EDGE_CM + edge);
            }
            case "smash" -> heavy * (ModularTuning.SWING_BALANCE_FLOOR + (1f - ModularTuning.SWING_BALANCE_FLOOR) * balance);
            case "sweep" -> 0.5f * balance + 0.5f * net.minecraft.util.Mth.clamp(f.getOrDefault("reach", 0f) / ModularTuning.SWEEP_FIT_FULL_REACH, 0f, 1f);
            case "pierce" -> fade(face, ModularTuning.PIERCE_FACE_FULL, ModularTuning.PIERCE_FACE_NONE) * heavy;
            case "chop" -> {
                float edge = v.axes().containsKey("edge_length") ? v.axis("edge_length") : 10f;
                yield heavy * edge / (edge + ModularTuning.CHOP_EDGE_CM);
            }
            case "hook" -> 0.5f + 0.5f * balance;
            default -> 1f;
        };
    }

    /** Shears: how they clip (long blades cut wide, short ones fine), and how long a pivoted pair lasts on its pin. */
    private static void shears(Placed blade, List<Placed> placed, Map<String, Float> f, float worn, Map<ResourceLocation, Material> table) {
        GearBake.View v = blade.view();
        float snap = v.param("snap", 1f);
        var length = v.axes().get("length");
        float ratio = length == null || length.def() <= 0f ? 1f : v.axis("length") / length.def();
        float hold = v.param("hold", 1f);
        if (v.param("pivoted", 0f) > 0f) {
            Material pin = placed.stream().filter(p -> p.name().equals("pivot")).findFirst().map(p -> p.view().body(table)).orElse(null);
            hold *= pin == null ? ModularTuning.SHEARS_NO_PIN_HOLD : Math.min(1f, ModularBake.strength(pin) / ModularBake.strength(v.body(table)));
        }
        f.put("durability", (float) Math.max(1, Math.round(f.get("durability") * hold)));
        f.put("clip", worn * snap * (float) Math.pow(ratio, ModularTuning.SHEARS_CLIP_EXPONENT));
        f.put("clip_fine", worn * snap * (float) Math.pow(ratio, -ModularTuning.SHEARS_CLIP_EXPONENT));
        f.put("reach", Math.max(0f, (ratio - 1f) * ModularTuning.SHEARS_REACH_PER_RATIO));
    }

    /** 1 up to {@code full}, falling to 0 at {@code none}. */
    private static float fade(float value, float full, float none) {
        return net.minecraft.util.Mth.clamp((none - value) / (none - full), 0f, 1f);
    }

}
