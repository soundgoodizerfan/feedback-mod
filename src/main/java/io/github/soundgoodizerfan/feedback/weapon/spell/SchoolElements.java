// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.ANIMA;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.BRINE;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.EMBER;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.FULGUR;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.LOAM;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.MOROS;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement.ZEPHYR;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;

/**
 * The one table of which side of which attunement element a school of magic answers to: a bullet's capacity of it sets the power of
 * the spell it carries and the most mana it can take. Keys are {@code <mod>:<school>}; a school not listed answers to moros. Cold is ember's mirror. Evocation and nuclear are both moros's mirror,
 * thelema, and part by {@link SpellSide.Source}: willed magic in general against deliberate nuclear work.
 */
public final class SchoolElements {

    private SchoolElements() {
    }

    private static final SpellSide DEFAULT = side(MOROS);

    private static final Map<String, SpellSide> TABLE = Map.ofEntries(
            Map.entry("irons_spellbooks:fire", side(EMBER)),
            Map.entry("irons_spellbooks:ice", mirror(EMBER)),
            Map.entry("irons_spellbooks:lightning", side(FULGUR)),
            Map.entry("irons_spellbooks:nature", side(LOAM)),
            Map.entry("irons_spellbooks:evocation", new SpellSide(MOROS, true, SpellSide.Source.WILLED)),
            Map.entry("irons_spellbooks:holy", side(ANIMA)),
            Map.entry("irons_spellbooks:blood", mirror(ANIMA)),
            Map.entry("irons_spellbooks:ender", side(MOROS)),
            Map.entry("irons_spellbooks:eldritch", side(MOROS)),
            Map.entry("feedback:nuclear", new SpellSide(MOROS, true, SpellSide.Source.EMITTED)),
            Map.entry("goety:nether", side(EMBER)),
            Map.entry("goety:frost", mirror(EMBER)),
            Map.entry("goety:storm", side(FULGUR)),
            Map.entry("goety:geomancy", side(LOAM)),
            Map.entry("goety:wind", side(ZEPHYR)),
            Map.entry("goety:wild", side(ANIMA)),
            Map.entry("goety:necromancy", mirror(ANIMA)),
            Map.entry("goety:void", side(MOROS)),
            Map.entry("goety:ill", side(MOROS)),
            Map.entry("goety:abyss", side(BRINE)),
            Map.entry("ars_nouveau:fire", side(EMBER)),
            Map.entry("ars_nouveau:water", side(BRINE)),
            Map.entry("ars_nouveau:earth", side(LOAM)),
            Map.entry("ars_nouveau:air", side(ZEPHYR)));

    private static SpellSide side(AttunementElement element) {
        return new SpellSide(element, false, SpellSide.Source.ANY);
    }

    private static SpellSide mirror(AttunementElement element) {
        return new SpellSide(element, true, SpellSide.Source.ANY);
    }

    public static SpellSide of(String school) {
        return TABLE.getOrDefault(school, DEFAULT);
    }
}
