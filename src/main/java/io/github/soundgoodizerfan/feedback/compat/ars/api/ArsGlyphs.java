// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellSchools;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAOE;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAccelerate;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentAmplify;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentDampen;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentExtendTime;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentPierce;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentRandomize;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentSensitive;

/** Feedback's own effect glyphs: what each costs, which augments it takes and what they do. Behaviour is in {@link ArsWorkings}. */
final class ArsGlyphs {

    private static final List<FGlyph> ALL = new ArrayList<>();

    private ArsGlyphs() {
    }

    static void register() {
        AbstractAugment amp = AugmentAmplify.INSTANCE, damp = AugmentDampen.INSTANCE, aoe = AugmentAOE.INSTANCE, pierce = AugmentPierce.INSTANCE,
                time = AugmentExtendTime.INSTANCE, fine = AugmentSensitive.INSTANCE, fast = AugmentAccelerate.INSTANCE,
                random = AugmentRandomize.INSTANCE, invert = InvertAugment.INSTANCE;
        add("irradiate", "Irradiate", 60, SpellTier.TWO, SpellSchools.ELEMENTAL,
                "Conjures a dose of radiation. Heavy armor and radiation wards stop part of it.", ArsWorkings::irradiate,
                amp, "A heavier dose.", damp, "A lighter dose.", aoe, "Catches those nearby.", pierce, "Gets through armor.",
                time, "Leaves the spot hot for a while.");
        add("siphon_heat", "Siphon Heat", 30, SpellTier.TWO, SpellSchools.MANIPULATION,
                "Cast once to mark where heat comes from, and again to move it into what is struck.", ArsWorkings::siphon,
                amp, "Moves more heat.", damp, "Moves less heat.", invert, "Moves heat from the second target into the first.");
        add("discharge", "Discharge", 50, SpellTier.TWO, SpellSchools.ELEMENTAL_AIR,
                "A conjured arc. Wet feet and metal armour take more of it; wiring takes it as a surge.", ArsWorkings::discharge,
                amp, "A higher voltage band.", aoe, "Jumps to those nearby.");
        add("strike", "Strike", 25, SpellTier.TWO, SpellSchools.ELEMENTAL_EARTH,
                "A hammer blow from nowhere. Workpieces on the ground or on a station are worked as by a hammer.", ArsWorkings::strike,
                amp, "A heavier blow.", damp, "A lighter blow.", aoe, "Strikes more pieces.", fast, "Several quick, light taps.");
        add("torque", "Torque", 25, SpellTier.TWO, SpellSchools.MANIPULATION,
                "Kicks a turning part faster.", ArsWorkings::torque,
                amp, "A harder kick.", damp, "A gentler kick.", aoe, "Reaches more parts.", invert, "Brakes instead.");
        add("pressurize", "Pressurize", 40, SpellTier.TWO, SpellSchools.ELEMENTAL_AIR,
                "Conjures air into a tank or pressure holder.", ArsWorkings::pressurize,
                amp, "More air.", damp, "Less air.", invert, "Bleeds what is held.");
        add("miasma", "Miasma", 40, SpellTier.TWO, SpellSchools.CONJURATION,
                "Takes up a cloud of fumes where it strikes. Where there is none, lets the held one go, or conjures a weak one.", ArsWorkings::miasma,
                amp, "A fouler conjured cloud.", aoe, "Spreads it wider and thinner.", time, "It lasts longer.", invert, "Clears the air.");
        add("weather", "Weather", 35, SpellTier.TWO, SpellSchools.ELEMENTAL_WATER,
                "Years pass on a surface: copper greens, worn gear corrodes, faster when wet.", ArsWorkings::weather,
                amp, "More years.", aoe, "A wider area.", invert, "Strips the patina off.");
        add("unstable_hop", "Unstable Hop", 40, SpellTier.TWO, SpellSchools.MANIPULATION,
                "Throws what it strikes a random way off.", ArsWorkings::hop,
                amp, "Farther.", damp, "Nearer.", aoe, "Takes those nearby along.");
        add("threshold", "Threshold", 10, SpellTier.ONE, SpellSchools.MANIPULATION,
                "The spell goes on only if what it strikes reads at least 200 Tu on a thermometer the caster carries.", ArsWorkings::threshold,
                amp, "Raises the mark by 200 Tu.", damp, "Lowers the mark by 100 Tu.", fine, "Halves the instrument's step.",
                invert, "Goes on only under the mark.");
        add("magnetize", "Magnetize", 50, SpellTier.TWO, SpellSchools.MANIPULATION,
                "A conjured field drags whatever carries magnetic metal, worn, held or lying loose. Hot metal past its Curie point is let be.",
                ArsWorkings::magnetize,
                amp, "A stronger field; twice over, it tears tools from hands.", damp, "A weaker field.", aoe, "A wider field.",
                time, "The field holds.", fine, "Leaves bodies be and only disarms or moves loose things.", invert, "Repels instead.");
        add("shroud", "Shroud", 60, SpellTier.TWO, SpellSchools.CONJURATION,
                "A ball of inert gas: no fire, no breath, and vessels inside run their airless work.", ArsWorkings::shroud,
                aoe, "A bigger ball.", time, "It lasts longer.", invert, "Leaves a vacuum, which also hurts.");
        add("carve", "Carve", 15, SpellTier.TWO, SpellSchools.MANIPULATION,
                "Cuts one mote out of finespace or out of a block that can be cut.", ArsWorkings::carve,
                aoe, "Cuts a wider cube.", random, "Misses some of them.", invert, "Sets a mote from the caster's pack instead.");
        add("weld", "Weld", 40, SpellTier.TWO, SpellSchools.ELEMENTAL_FIRE,
                "Welds what it strikes to what lies behind it.", ArsWorkings::weld,
                aoe, "Welds a wider patch.", invert, "Cuts the weld struck.");
    }

    private static void add(String id, String name, int mana, SpellTier tier, SpellSchool school, String book, ArsInvert.Reverse behaviour,
                            Object... augmentLines) {
        LinkedHashMap<AbstractAugment, String> augments = new LinkedHashMap<>();
        for (int i = 0; i < augmentLines.length; i += 2)
            augments.put((AbstractAugment) augmentLines[i], (String) augmentLines[i + 1]);
        FGlyph glyph = new FGlyph(id, name, mana, tier, school, book, augments, behaviour);
        GlyphRegistry.registerSpell(glyph);
        ALL.add(glyph);
    }

    static void offerAugments() {
        ALL.forEach(FGlyph::offerAugments);
    }
}
