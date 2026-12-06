// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * What worn bead strands add to every ring, bangle or charm cast: each attuned bead is a rider, its side's act run again after the cast at a
 * quarter of a level per bead level (never below the first, never above {@link JewelTuning#RIDER_LEVEL_MOST}). A cast of one aimed act gets
 * aimed riders (the same look), a burst gets burst riders. Which beads count, and which sides cancel along the strand, is the strand's own
 * resolution in {@link MaterialPerks#attunements}. Riders cost {@link JewelTuning#RIDER_XP} of the cast's experience each, wear the strand
 * once per cast it rides, and never set off riders themselves.
 */
final class JewelRiders {

    private JewelRiders() {
    }

    record Rider(JewelCasts.Spec side, int level, ItemStack strand) {
    }

    private static boolean riding;

    /** The riders of every worn strand, in strand order. */
    static List<Rider> worn(ServerPlayer p) {
        List<Rider> out = new ArrayList<>();
        if (riding)
            return out;
        CuriosApi.getCuriosInventory(p).ifPresent(inv -> inv.findCurios(s -> s.getItem() instanceof ModularCurio && !ModularStacks.broken(s)).forEach(f -> {
            ModularDesign design = ModularStacks.design(f.stack());
            if (design == null || !design.type().getPath().equals("bead_strand"))
                return;
            for (MaterialPerks.Attunement a : MaterialPerks.attunements(f.stack())) {
                JewelCasts.Spec side = a.kind().startsWith("cast_") && a.level() > 0 ? JewelCasts.parseKind(a.kind(), false) : null;
                if (side != null)
                    out.add(new Rider(side, a.level(), f.stack()));
            }
        }));
        return out;
    }

    /** Runs the riders of a cast that has just acted, then wears each strand once. */
    static void ride(ServerPlayer p, List<Rider> riders, boolean burst, float size) {
        if (riders.isEmpty() || riding)
            return;
        riding = true;
        try {
            java.util.Set<ItemStack> worn = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            for (Rider r : riders) {
                JewelEffects.Effect effect = JewelEffects.get(r.side().effect(), r.side().mirror());
                if (effect == null)
                    continue;
                int level = Math.min(JewelTuning.RIDER_LEVEL_MOST, Math.max(1, (r.level() + 3) / 4));
                var ctx = new JewelEffects.Ctx(p, level, size, r.side().mirror(), r.strand());
                boolean did = (burst ? effect.burst() : effect.aimed()).run(ctx);
                Feedback.LOGGER.debug("jewel rider {}{}: level {} {}", r.side().effect(), r.side().mirror() ? " mirror" : "", level, did ? "acted" : "found nothing");
                if (did)
                    worn.add(r.strand());
            }
            for (ItemStack strand : worn)
                strand.hurtAndBreak(ModularStacks.cap(strand, JewelTuning.RIDER_WEAR), p, EquipmentSlot.MAINHAND);
        } finally {
            riding = false;
        }
    }
}
