// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.kick.Kicking;
import io.github.soundgoodizerfan.feedback.combat.kick.KickTuning;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;

/** Sunder: a blow into the shield or weapon a body holds. A raised shield is knocked out of use, what is struck wears, and a staggered creature loses its grip on it. */
final class Sunder {

    /** STAND-INS: the body's share of the blow, wear points between equals (double on what is struck), the limits of a hardness ratio, and ticks before a knocked weapon can be picked up. */
    private static final float SHARE = 0.5f, MIN_RATIO = 0.25f, MAX_RATIO = 4f;
    private static final int WEAR = 12, LOOSE = 60;

    private Sunder() {
    }

    static boolean act(ServerPlayer p) {
        if (!Casts.melee(p))
            return Casts.refuse(p, "sunder_bare");
        LivingEntity t = ahead(p, 3.5, 0.5);
        if (t == null)
            return false;
        boolean guard = t.isBlocking();
        InteractionHand hand = guard ? t.getUsedItemHand() : t.getMainHandItem().isEmpty() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack mine = p.getMainHandItem(), theirs = t.getItemInHand(hand);
        if (theirs.isEmpty())
            return Casts.refuse(p, "sunder");
        float ratio = hardness(mine) / hardness(theirs);
        boolean loose = !guard && t instanceof Mob && FightStates.has(t, FightState.STAGGERED); // read before the blow can stagger it
        if (guard)
            Kicking.breakGuard(t, KickTuning.DISABLE_MAX); // before the wear, which may leave no shield to put on cooldown
        if (theirs.isDamageableItem())
            theirs.hurtAndBreak(wear(ratio), t, LivingEntity.getSlotForHand(hand));
        if (loose && !theirs.isEmpty()) {
            t.setItemInHand(hand, ItemStack.EMPTY);
            ItemEntity dropped = t.spawnAtLocation(theirs);
            if (dropped != null)
                dropped.setPickUpDelay(LOOSE); // long enough that it is not simply picked up again
        }
        if (mine.isDamageableItem())
            mine.hurtAndBreak(ModularStacks.cap(mine, wear(0.5f / ratio)), p, EquipmentSlot.MAINHAND);
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), Casts.blow(p) * SHARE);
        p.swing(InteractionHand.MAIN_HAND, true);
        ServerLevel lv = p.serverLevel();
        Vec3 at = t.position().add(0, t.getBbHeight() * 0.7, 0);
        CastFx.shards(lv, at, CastFx.STEEL, 1.4f, 7);
        CastFx.streak(lv, at.add(0, 0.9, 0), at.add(0, -0.3, 0), 0xFFFFFF, 0.05f, 4);
        CastFx.sound(lv, at, guard || loose ? FSounds.CAST_SHATTER.get() : FSounds.CAST_GUARD.get(), 1f, 0.8f);
        return true;
    }

    /** A stack's material hardness: the baked figure, else iron class (unbaked gear is read as iron). */
    private static float hardness(ItemStack s) {
        var f = ModularStacks.figures(s);
        return f == null ? ModularTuning.IRON_CLASS_HARDNESS : Math.max(0.1f, f.get(Fig.HARDNESS));
    }

    private static int wear(float ratio) {
        return Math.max(1, Math.round(WEAR * Mth.clamp(ratio, MIN_RATIO, MAX_RATIO)));
    }
}
