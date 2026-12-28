// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * A spellbook's and a staff's numbers on the Blueprint Table ({@link BenchUses}): the caster's figures {@link MagicGear} reads, the same
 * the item gives its holder. All print as words ({@link BenchRows}): a share of a base, a flat figure, or the school an inlay focuses.
 */
final class MagicUses {

    /** Every line's id begins with this; a school's power is the prefix and the school's name. */
    private static final String PREFIX = "magic.";

    private MagicUses() {
    }

    static List<BenchUses.Use> of(GearBuild d, GearType t) {
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        List<BenchUses.Use> out = new ArrayList<>();
        if (t.behaviour().equals("spellbook")) {
            MagicGear.Stats s = MagicGear.book(d, GearData.known(), mats, 0);
            out.add(use("magic.slots", s.slots()));
            out.add(use("magic.most", s.most()));
            casting(s, out);
            share(out, "magic.power", s, MagicGear.SPELL_POWER);
            share(out, "magic.walk", s, MagicGear.MOVESPEED);
            share(out, "magic.resist", s, MagicGear.RESIST);
            share(out, "magic.summon", s, MagicGear.SUMMON);
            if (s.focus() != null)
                out.add(use("magic.focus", MagicGear.SCHOOLS.indexOf(s.focus())));
            schools(s, out);
        } else if (t.behaviour().equals("staff")) {
            float mass = BenchUses.bake(d, GearData.known(), mats, false).map(f -> f.get(Fig.MASS)).orElse(0f);
            MagicGear.Stats s = MagicGear.staff(d, GearData.known(), mats, mass);
            casting(s, out);
            out.add(use("magic.damage", (float) s.damage()));
            out.add(use("magic.swing", (float) s.swing()));
            out.add(use("magic.reach", (float) s.reach()));
            schools(s, out);
        }
        else if (List.of("jewel", "accessory", "ornament", "glove").contains(t.behaviour()))
            gems(d, t, mats, out);
        pairs(d, t, mats, out);
        return out;
    }

    /** A curio's stones: what the gem parts hold of mana (summed) and how fast they pass it (the mean). */
    private static void gems(GearBuild d, GearType t, Map<ResourceLocation, Material> mats, List<BenchUses.Use> out) {
        float capacity = 0, flow = 0;
        int stones = 0;
        GearData data = GearData.known();
        for (GearBuild.Fill p : d.fills()) {
            GearPart part = data.parts().get(p.part());
            Material m = mats.get(GearBake.main(p, data));
            if (part == null || m == null || part.materials().values().stream().noneMatch(x -> x.takes().contains("@gem")))  // a trim plate cut from a gem still holds the stone
                continue;
            capacity += AttunementField.manaCapacity(m, mats);
            flow += AttunementField.manaFlow(m, mats);
            stones++;
        }
        if (capacity <= 0)
            return;
        out.add(use("magic.capacity", capacity));
        out.add(use("magic.flow", flow / stones));
    }

    /** Where the enchantable parts of any type lean on each element pair: the mean over those parts, a pair every one of them takes no part in left out. */
    private static void pairs(GearBuild d, GearType t, Map<ResourceLocation, Material> mats, List<BenchUses.Use> out) {
        float[] lean = new float[AttunementElement.values().length];
        int[] voices = new int[lean.length];
        for (var socket : d.sockets().entrySet())
          for (GearBuild.Fill p : socket.getValue()) {
            Material m = mats.get(GearBake.main(p, GearData.known()));
            if (m == null || !ModularMeasures.attunable(t, t.roleOf(socket.getKey(), GearData.known().parts().get(p.part()))))
                continue;
            for (AttunementElement e : AttunementElement.values())
                if (!AttunementField.isNull(m, e, mats)) {
                    lean[e.ordinal()] += AttunementField.lean(m, e, mats);
                    voices[e.ordinal()]++;
                }
          }
        for (AttunementElement e : AttunementElement.values())
            if (voices[e.ordinal()] > 0)
                out.add(use(PAIR + e.getSerializedName(), PAIR_SCALE * lean[e.ordinal()] / voices[e.ordinal()]));
    }

    /** A stone's lean on an element pair, as its own row: id prefix, and the scale of its number (-10 wholly the mirror side, 10 wholly the element). */
    private static final String PAIR = "magic.pair.";
    private static final float PAIR_SCALE = 10f;

    static boolean pair(String id) {
        return id.startsWith(PAIR);
    }

    /** "Ember/Stasis": the two sides of the pair row {@code id} names. */
    static String pairName(String id) {
        AttunementElement e = AttunementElement.valueOf(id.substring(PAIR.length()).toUpperCase(Locale.ROOT));
        return e.label(false).getString() + "/" + e.label(true).getString();
    }

    private static void casting(MagicGear.Stats s, List<BenchUses.Use> out) {
        out.add(use("magic.mana", (float) s.mana()));
        share(out, "magic.regen", s, MagicGear.MANA_REGEN);
        share(out, "magic.cooldown", s, MagicGear.COOLDOWN);
        share(out, "magic.cast", s, MagicGear.CAST_TIME);
    }

    private static void share(List<BenchUses.Use> out, String id, MagicGear.Stats s, String attribute) {
        out.add(use(id, (float) s.share(attribute)));
    }

    /** One line for each school the build moves at all. */
    private static void schools(MagicGear.Stats s, List<BenchUses.Use> out) {
        for (String school : MagicGear.SCHOOLS) {
            float v = (float) s.share(MagicGear.power(school));
            if (Math.abs(v) >= 0.0005f)
                out.add(use(PREFIX + path(school), v));
        }
    }

    private static String path(String school) {
        return school.substring(school.indexOf(':') + 1);
    }

    private static BenchUses.Use use(String id, float value) {
        return new BenchUses.Use(id, Component.translatable(ModularMeasures.langKey(id), word(id, value)), value);
    }

    static boolean owns(String id) {
        return id.startsWith(PREFIX);
    }

    /** What the value of line {@code id} reads as. */
    static String word(String id, float v) {
        if (pair(id))
            return String.format(Locale.ROOT, "%+.1f", v);
        return switch (id) {
            case "magic.slots", "magic.most" ->Integer.toString(Math.round(v));
            case "magic.capacity", "magic.flow" -> Integer.toString(Math.round(v));
            case "magic.mana" -> String.format(Locale.ROOT, "%+d", Math.round(v));
            case "magic.damage" -> String.format(Locale.ROOT, "%+.1f", v);
            // The attack speed modifier on a bare hand's four swings a second.
            case "magic.swing" -> String.format(Locale.ROOT, "%.1f/s", 4 + v);
            case "magic.reach" -> String.format(Locale.ROOT, "%+.2f m", v);
            case "magic.focus" -> Language.getInstance().getOrDefault("gui.feedback.blueprint_table.magic.focus."
                    + path(MagicGear.SCHOOLS.get(Math.max(0, Math.min(MagicGear.SCHOOLS.size() - 1, Math.round(v))))));
            default -> String.format(Locale.ROOT, "%+d%%", Math.round(v * 100));
        };
    }
}
