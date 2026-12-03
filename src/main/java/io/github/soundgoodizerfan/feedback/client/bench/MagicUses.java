// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A spellbook's and a staff's numbers on the Blueprint Table ({@link BenchUses}): the caster's figures {@link MagicGear} reads, the same
 * the item gives its holder. All print as words ({@link BenchRows}): a share of a base, a flat figure, or the school an inlay focuses.
 */
final class MagicUses {

    /** Every line's id begins with this; a school's power is the prefix and the school's name. */
    private static final String PREFIX = "magic.";

    private MagicUses() {
    }

    static List<BenchUses.Use> of(ModularDesign d, ModularType t) {
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        List<BenchUses.Use> out = new ArrayList<>();
        if (t.family() == ModularType.Family.SPELLBOOK) {
            MagicGear.Stats s = MagicGear.book(d, t, mats, 0);
            out.add(use("magic.slots", s.slots()));
            out.add(use("magic.most", s.most()));
            casting(s, out);
            share(out, "magic.power", s, MagicGear.SPELL_POWER);
            share(out, "magic.walk", s, MagicGear.MOVESPEED);
            share(out, "magic.resist", s, MagicGear.RESIST);
            share(out, "magic.ward", s, MagicGear.NUCLEAR_RESIST);
            share(out, "magic.summon", s, MagicGear.SUMMON);
            if (s.focus() != null)
                out.add(use("magic.focus", MagicGear.SCHOOLS.indexOf(s.focus())));
            schools(s, out);
        } else if (t.family() == ModularType.Family.STAFF) {
            float mass = ModularBake.bake(d, t, mats, 0).map(f -> f.get(Fig.MASS)).orElse(0f);
            MagicGear.Stats s = MagicGear.staff(d, t, mats, mass);
            casting(s, out);
            out.add(use("magic.damage", (float) s.damage()));
            out.add(use("magic.swing", (float) s.swing()));
            out.add(use("magic.reach", (float) s.reach()));
            schools(s, out);
        }
        return out;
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
        return switch (id) {
            case "magic.slots", "magic.most" ->Integer.toString(Math.round(v));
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
