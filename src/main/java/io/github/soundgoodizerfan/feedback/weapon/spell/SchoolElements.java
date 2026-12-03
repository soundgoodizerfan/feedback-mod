// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.ANIMA;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.BRINE;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.EMBER;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.FULGUR;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.LOAM;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.UMBRA;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.ZEPHYR;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;

/**
 * The one table of which side of which attunement element a school of magic answers to: a bullet's capacity of it sets the power of
 * the spell it carries and the most mana it can take. Keys are {@code <mod>:<school>}; a school not listed answers to umbra. Cold is ember's mirror. Nuclear is
 * umbra's mirror: radiation is a kind of light, and light is the opposite of umbra.
 */
public final class SchoolElements {

    private SchoolElements() {
    }

    private static final SpellSide DEFAULT = side(UMBRA);

    private static final Map<String, SpellSide> TABLE = Map.ofEntries(
            Map.entry("irons_spellbooks:fire", side(EMBER)),
            Map.entry("irons_spellbooks:ice", mirror(EMBER)),
            Map.entry("irons_spellbooks:lightning", side(FULGUR)),
            Map.entry("irons_spellbooks:nature", side(LOAM)),
            Map.entry("irons_spellbooks:evocation", side(ZEPHYR)),
            Map.entry("irons_spellbooks:holy", side(ANIMA)),
            Map.entry("irons_spellbooks:blood", mirror(ANIMA)),
            Map.entry("irons_spellbooks:ender", side(UMBRA)),
            Map.entry("irons_spellbooks:eldritch", side(UMBRA)),
            Map.entry("feedback:nuclear", mirror(UMBRA)),
            Map.entry("goety:nether", side(EMBER)),
            Map.entry("goety:frost", mirror(EMBER)),
            Map.entry("goety:storm", side(FULGUR)),
            Map.entry("goety:geomancy", side(LOAM)),
            Map.entry("goety:wind", side(ZEPHYR)),
            Map.entry("goety:wild", side(ANIMA)),
            Map.entry("goety:necromancy", mirror(ANIMA)),
            Map.entry("goety:void", side(UMBRA)),
            Map.entry("goety:ill", side(UMBRA)),
            Map.entry("goety:abyss", side(BRINE)),
            Map.entry("ars_nouveau:fire", side(EMBER)),
            Map.entry("ars_nouveau:water", side(BRINE)),
            Map.entry("ars_nouveau:earth", side(LOAM)),
            Map.entry("ars_nouveau:air", side(ZEPHYR)));

    private static SpellSide side(AttunementElement element) {
        return new SpellSide(element, false);
    }

    private static SpellSide mirror(AttunementElement element) {
        return new SpellSide(element, true);
    }

    public static SpellSide of(String school) {
        return TABLE.getOrDefault(school, DEFAULT);
    }
}
