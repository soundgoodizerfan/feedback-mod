// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

/**
 * Grades a delivered item against an {@link Order}, on the item's true figures. A pure function:
 * no villager, no world. Every term and ask is a deviation measured in just-noticeable differences
 * (Weber: the smallest change a villager notices scales with the figure's size, never under
 * {@link VillageTuning#JND_FLOOR} of its span): zero inside a band, the distance past the band's edge
 * over the JND outside it, the shortfall over the JND for a must (a failed must also costs a class), and
 * {@link VillageTuning#ASK_MISS_JNDS} times the miss for a part ask. The closeness is
 * {@code 1 / (1 + sqrt(weighted mean of d^2))}, and the single worst weighted deviation is what the
 * villager complains about.
 */
public final class CommissionJudge {

    private CommissionJudge() {
    }

    /** Rejected to Exceptional. */
    public enum Grade {
        REJECTED, POOR, FAIR, GOOD, EXCEPTIONAL;

        public float payFactor() {
            return VillageTuning.CLASS_PAY[ordinal()];
        }

        public int xp() {
            return VillageTuning.CLASS_XP[ordinal()];
        }
    }

    /**
     * @param worst     the figure of the biggest miss, or null if there was none worth naming
     * @param worstHigh whether that figure came out above what the villager wanted
     * @param worstAsk  index of the part ask of the biggest miss, or -1; when set, {@code worst} is null
     */
    public record Result(float closeness, Grade grade, boolean mustFailed, Fig worst, boolean worstHigh, int worstAsk) {
    }

    /**
     * How well {@code got} answers what the order asked of one part: 1 for the named material or a material of the named class;
     * for a missed material, its likeness (same kind, near hardness and density) capped at {@link VillageTuning#SUBSTITUTE_CAP};
     * 0 for a missed class or an absent part.
     */
    static float score(Order.Ask ask, Material got, ResourceLocation gotId, Material wanted) {
        if (got == null)
            return 0f;
        if (ask.kind() != null)
            return got.kind().filter(ask.kind()::equals).isPresent() ? 1f : 0f;
        if (ask.material().equals(gotId))
            return 1f;
        if (wanted == null)
            return 0f;
        float kind = got.kind().isPresent() && got.kind().equals(wanted.kind()) ? 0.5f : 0f;
        float apart = (logGap(got.hardness().value(), wanted.hardness().value()) + logGap(got.density().muPerMb(), wanted.density().muPerMb())) / 2f;
        return VillageTuning.SUBSTITUTE_CAP * (kind + 0.5f * Math.max(0f, 1f - apart / (float) Math.log(4)));
    }

    private static float logGap(float a, float b) {
        return a <= 0f || b <= 0f ? (a == b ? 0f : (float) Math.log(4)) : (float) Math.abs(Math.log(a / b));
    }

    /**
     * The build of {@code build} as an order for {@code orderType} sees it (a commission for a sword, a cleaver): the build itself when it
     * is of that type, or a hafted build whose live head is of that kind (and of {@code variant}, when the order names a shape); else null.
     * shortcut: the order's type id is matched to the head part's id path, since the face types are gone; fix when commissions name head parts.
     */
    public static GearBuild forOrder(GearBuild build, ResourceLocation orderType, String variant) {
        if (build == null)
            return null;
        if (build.type().equals(orderType))
            return build;
        for (GearHead h : GearHead.of(build, GearData.known())) {
            GearBuild.Fill fill = build.fill(h.socket());
            if (!h.spent() && h.kind().equals(orderType.getPath()) && (variant.isEmpty() || fill.variant().equals(variant)))
                return build;
        }
        return null;
    }

    /** Whether {@code item} answers an order for {@code type}: a dish (old schema) of that type, or a gear build {@link #forOrder} takes. */
    public static boolean answers(ItemStack item, ResourceLocation type, String variant) {
        var dish = item.get(FModular.DISH_DESIGN.get());
        return dish != null ? dish.type().equals(type) : forOrder(ModularStacks.build(item), type, variant) != null;
    }

    public static Result judge(Order order, ModularFigures figures, GearBuild design, Map<ResourceLocation, Material> materials) {
        float sum = 0, weights = 0, worstMiss = 0;
        boolean mustFailed = false, worstHigh = false;
        Fig worst = null;
        int worstAsk = -1;
        for (int i = 0; i < order.asks().size(); i++) {
            Order.Ask a = order.asks().get(i);
            GearBuild.Fill part = design == null ? null : design.fill(a.role());
            ResourceLocation partMaterial = part == null ? null : GearBake.main(part, GearData.known());
            float score = score(a, partMaterial == null ? null : materials.get(partMaterial), partMaterial,
                    a.material() == null ? null : materials.get(a.material()));
            float d = (1f - score) * VillageTuning.ASK_MISS_JNDS;
            sum += d * d;
            weights += 1f;
            if (d > worstMiss) {
                worstMiss = d;
                worstAsk = i;
            }
        }
        for (int pass = 0; pass < 3; pass++) {
            float w = pass == 0 ? 1f : pass == 1 ? VillageTuning.LEAN_WEIGHT : VillageTuning.QUIRK_WEIGHT;
            for (Order.Term t : pass == 0 ? order.terms() : pass == 1 ? order.leans() : order.quirks()) {
                float v = figures.get(t.fig());
                float d;
                boolean high = v > t.target();
                float jnd = Math.max(VillageTuning.JND_FLOOR * t.range(), VillageTuning.WEBER_FRACTION * Math.abs(v));
                if (t.must()) {
                    float short_ = t.above() ? t.target() - v : v - t.target();
                    mustFailed |= short_ > 0;
                    d = Math.max(0f, short_) / jnd;
                    high = !t.above();
                } else
                    d = Math.max(0f, Math.abs(v - t.target()) - t.tol() * 0.5f * t.range()) / jnd;
                sum += w * d * d;
                weights += w;
                float miss = w * d;
                if (miss > worstMiss) {
                    worstMiss = miss;
                    worstAsk = -1;
                    worst = t.fig();
                    worstHigh = high;
                }
            }
        }
        float closeness = weights == 0 ? 1f : 1f / (1f + (float) Math.sqrt(sum / weights));
        int g = 0;
        for (float cut : VillageTuning.CLASS_CUTS)
            if (closeness >= cut)
                g++;
        if (mustFailed)
            g = Math.max(0, g - 1);
        return new Result(closeness, Grade.values()[g], mustFailed,
                worstMiss >= VillageTuning.COMPLAINT_FLOOR ? worst : null, worstHigh,
                worstMiss >= VillageTuning.COMPLAINT_FLOOR ? worstAsk : -1);
    }
}
