// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.parry;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.ElementWard;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The deflector bracer shell's one question: how well does this shell turn this spell? A property, never an item id. A spell of one side of
 * an element is turned by the shell's capacity on the opposite side (a mirror spell by the written side's capacity); a shell material null
 * to the element turns both sides as if it held the most. The press opens the full window, and a spell is turned only if it lands inside
 * its own share of it. Mundane damage is never turned; magic with no element tag is Thelema, which Moros' capacity turns. The strap is not
 * read: it is the rune strap that carries the bracer.
 */
public final class MagicDeflection {

    private MagicDeflection() {
    }

    /** The shell of a deflector bracer stack, or null when it has none. */
    private static Material shell(ItemStack bracer) {
        GearBuild design = ModularStacks.build(bracer);
        GearBuild.Fill part = design == null ? null : design.fill("bracer_shell");
        return part == null ? null : MaterialTable.get().materials().get(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(part, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known()));
    }

    /** How much of the full window this shell gives against {@code source}, 0 to 1; 0 for mundane damage. */
    public static float share(ItemStack bracer, DamageSource source) {
        Material shell = shell(bracer);
        Optional<SpellSide> side = ElementWard.sideOf(source);
        if (shell == null || side.isEmpty())
            return 0f;
        var materials = MaterialTable.get().materials();
        int held = AttunementField.isNull(shell, side.get().element(), materials) ? ModularTuning.ATTUNE_DERIVED_MAX
                : AttunementField.capacity(shell, side.get().element(), !side.get().mirror(), materials);
        return Math.max(0f, Math.min(1f, held / (float) ModularTuning.ATTUNE_DERIVED_MAX));
    }

    /** The whole deflector {@code who} wears (it grants {@link ParryTuning#MAGIC_DEFLECT}, is not worn down to its last point), or empty. */
    public static ItemStack worn(LivingEntity who) {
        return CombatGear.granting(who, ParryTuning.MAGIC_DEFLECT);
    }

    /** Ticks into the window a spell may land and still be turned: the full window scaled by {@link #share}, at least one while it turns at all. */
    public static int allowed(ItemStack bracer, DamageSource source) {
        float share = share(bracer, source);
        return share <= 0f ? 0 : Math.max(1, Math.round(ParryTuning.DEFLECT_WINDOW_MAX * share));
    }
}
