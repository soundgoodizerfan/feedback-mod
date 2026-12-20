// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * What the live heads of a hafted tool do together, read off {@link GearHead}: the family a swing is judged as, what the heads do on use, which
 * tool abilities and digs they give, and the head-by-head wear ({@link #wear}). A head worn through is spent and gives nothing. Not a hafted
 * item (no head sockets) gives nothing here.
 */
public final class GearFaces {

    /** A fill's live state key: how much of its life a head has used. */
    public static final String WORN = "worn";

    /** Which head the next durability point lands on (an index into the live heads); the front head unless {@link #use} named another. */
    private static final ThreadLocal<Integer> ACTIVE = ThreadLocal.withInitial(() -> 0);

    private GearFaces() {
    }

    private static List<GearHead> heads(ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        return build == null ? List.of() : GearHead.of(build, GearData.known());
    }

    private static List<GearHead> live(ItemStack stack) {
        return heads(stack).stream().filter(h -> !h.spent()).toList();
    }

    /** The blow family a swing of {@code stack} is judged as, from its front live head ({@code dig}, {@code blade}, {@code hammer}, {@code hand}); empty when it is not hafted. */
    public static String combat(ItemStack stack) {
        List<GearHead> all = heads(stack);
        if (all.isEmpty())
            return "";
        return live(stack).stream().findFirst().map(GearHead::family).orElse("dig");
    }

    /** What the live heads of {@code stack} do to a block they are used on, merged: strip, scrape, till and the rest. */
    public static Set<String> actions(ItemStack stack) {
        Set<String> out = new LinkedHashSet<>();
        for (GearHead h : live(stack))
            out.addAll(h.actions());
        return out;
    }

    /** Whether a live head of {@code stack} is the head kind {@code kind} ({@code sickle_head}). */
    public static boolean has(ItemStack stack, String kind) {
        return live(stack).stream().anyMatch(h -> h.kind().equals(kind));
    }

    /** Whether a live head digs {@code mineable/<tool>} ({@code pickaxe}, {@code axe}, {@code shovel}, {@code hoe}). */
    public static boolean digs(ItemStack stack, String tool) {
        for (GearHead h : live(stack))
            for (GearHead.Mine m : h.mines())
                if (m.tag().getPath().equals("mineable/" + tool))
                    return true;
        return false;
    }

    /** Whether the build is a hammer that can be worked with at a bench. */
    public static boolean handStrikes(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.BENCH_HAMMER) > 0f && has(stack, "hammer_head");
    }

    /** Whether the build is a blade that can be worked with as a knife. */
    public static boolean benchKnife(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.BENCH_KNIFE) > 0f && has(stack, "blade");
    }

    /** Whether a live head is a bench tool's: a file or driver bit, or a hammer or blade small enough to work with: the item is also a hand tool. */
    public static boolean hand(ItemStack stack) {
        return live(stack).stream().anyMatch(h -> h.family().equals("hand")) || handStrikes(stack) || benchKnife(stack);
    }

    /** The Engineering Table's tool abilities a live head gives: a hammer head is the hammer, a file head the file, a driver bit the driver. */
    public static boolean toolAbility(ItemStack stack, ItemAbility ability) {
        for (GearHead h : live(stack)) {
            ItemAbility has = ToolAbilities.forFace(h.kind());
            if (has != null && has.equals(ability))
                return true;
        }
        return false;
    }

    /** Names the head the next durability point lands on: the first live head that digs {@code state}, else the front one. */
    public static void use(ItemStack stack, BlockState state) {
        List<GearHead> all = heads(stack);
        int chosen = 0;
        if (state != null)
            for (int i = 0; i < all.size(); i++)
                if (!all.get(i).spent() && all.get(i).digs(state)) {
                    chosen = i;
                    break;
                }
        ACTIVE.set(chosen);
    }

    /** Names head {@code index} (front first) as the one the next durability point lands on: the head a blow was delivered with. */
    public static void useHead(int index) {
        ACTIVE.set(index);
    }

    /** The head the next point lands on is the front one again. */
    public static void done() {
        ACTIVE.set(0);
    }

    /**
     * Charges {@code amount} points to the head in use: its share of its own life (figure {@link Fig#DURABILITY} for the front head,
     * {@link Fig#DURABILITY_B} and {@link Fig#DURABILITY_C} for the others) goes up, the bar shows the most worn live head, and a head
     * that passes its life is spent and the tool rebaked without it. Returns the points the vanilla call should add: none, the bar is set here.
     */
    public static int wear(ItemStack stack, int amount) {
        GearBuild d = ModularStacks.build(stack);
        ModularFigures f = ModularStacks.figures(stack);
        if (d == null || f == null || amount <= 0)
            return 0;
        List<GearHead> all = heads(stack);
        if (all.isEmpty())
            return 0;
        int index = Math.min(ACTIVE.get(), all.size() - 1);
        // A spent head is not worn further: the point lands on the next head that still lives.
        if (all.get(index).spent())
            for (int i = 0; i < all.size(); i++)
                if (!all.get(i).spent()) {
                    index = i;
                    break;
                }
        GearHead head = all.get(index);
        if (head.spent())
            return 0;
        GearBuild.Fill face = d.fill(head.socket());
        float life = Math.max(1f, f.get(index == 0 ? Fig.DURABILITY : index == 1 ? Fig.DURABILITY_B : Fig.DURABILITY_C));
        float worn = Math.min(1f, face.state(WORN, 0f) + ModularStacks.soak(stack, amount) / life);
        boolean wasSpent = worn >= 1f;
        GearBuild.Fill next = face.withState(WORN, worn);
        if (wasSpent)
            next = next.withState(GearHead.SPENT, 1f);
        GearBuild now = d.with(head.socket(), List.of(next));
        stack.set(FModular.BUILD.get(), now);
        float worst = 0f;
        boolean allSpent = true;
        for (GearHead h : GearHead.of(now, GearData.known())) {
            GearBuild.Fill p = now.fill(h.socket());
            worst = Math.max(worst, h.spent() ? 1f : p.state(WORN, 0f));
            allSpent &= h.spent();
        }
        int max = Math.max(1, stack.getMaxDamage());
        stack.setDamageValue(allSpent ? max - 1 : Math.min(max - 2, Math.round(worst * max)));
        if (wasSpent || ModularStacks.stepOf(stack) != f.step())
            ModularStacks.rebake(stack);
        return 0;
    }
}
