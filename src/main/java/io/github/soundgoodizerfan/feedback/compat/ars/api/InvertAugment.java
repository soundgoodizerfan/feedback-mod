// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.List;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHarm;
import com.hollingsworth.arsnouveau.common.spell.effect.EffectHeal;

import io.github.soundgoodizerfan.feedback.Feedback;

/**
 * The Invert augment: the glyph before it does the opposite. It changes nothing of the cast's figures; each effect that has an honest
 * opposite looks for it ({@link ArsInvert} for Ars's own). Where the opposite is another glyph's work (Harm and Heal) the cast pays the
 * dearer one's mana. A second Invert on one effect adds nothing.
 */
public final class InvertAugment extends AbstractAugment {

    public static final InvertAugment INSTANCE = new InvertAugment();

    private static final int MANA = 15;

    private InvertAugment() {
        super(Feedback.id("glyph_invert"), "Invert");
    }

    /** Whether the cast carries it. */
    static boolean on(SpellStats stats) {
        return stats.getBuffCount(INSTANCE) > 0;
    }

    @Override
    protected int getDefaultManaCost() {
        return MANA;
    }

    @Override
    public int getCostForPart(AbstractSpellPart part) {
        int own = super.getCostForPart(part);
        if (part == EffectHarm.INSTANCE)
            return own + Math.max(0, EffectHeal.INSTANCE.getCastingCost() - EffectHarm.INSTANCE.getCastingCost());
        if (part == EffectHeal.INSTANCE)
            return own + Math.max(0, EffectHarm.INSTANCE.getCastingCost() - EffectHeal.INSTANCE.getCastingCost());
        return own;
    }

    @Override
    public SpellTier defaultTier() {
        return SpellTier.TWO;
    }

    @Override
    public String getBookDescription() {
        return "Reverses the effect before it, where that effect has an opposite.";
    }
}
