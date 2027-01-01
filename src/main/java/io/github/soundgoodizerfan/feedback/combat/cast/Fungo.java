// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.Wielding;
import io.github.soundgoodizerfan.feedback.combat.skill.ShowGear;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.Blast;
import io.github.soundgoodizerfan.feedback.weapon.GrenadeEntity;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Fungo: the charge in the off hand is tossed up and batted where you look. It goes off by its own fuse and strength. */
final class Fungo {

    private Fungo() {
    }

    static boolean act(ServerPlayer p) {
        ItemStack charge = p.getOffhandItem();
        if (!ShowGear.charge(charge))
            return Casts.refuse(p, "fungo_charge");
        if (!Casts.melee(p))
            return Casts.refuse(p, "fungo_bare");
        var packed = Blast.packed(charge).orElseThrow();
        ServerLevel lv = p.serverLevel();
        GrenadeEntity ball = new GrenadeEntity(lv, p, packed.impact(), packed.impact() ? GunTuning.DEMO_FUSE_TICKS : packed.fuseTicks());
        ball.setItem(charge.copyWithCount(1));
        Vec3 look = p.getLookAngle();
        ball.setPos(p.getEyePosition().add(look.x * 0.8, -0.3, look.z * 0.8));
        ball.setDeltaMovement(0, ShowTuning.FUNGO_UP, 0);
        lv.addFreshEntity(ball);
        if (!p.hasInfiniteMaterials())
            charge.shrink(1);
        p.swing(InteractionHand.OFF_HAND, true);
        CastFx.clip(p, "two_handed_slash_horizontal_right", CastFx.TWO, 16, ShowTuning.FUNGO_TOSS);
        Casts.later(p, ShowTuning.FUNGO_TOSS, () -> bat(p, ball));
        return true;
    }

    private static void bat(ServerPlayer p, GrenadeEntity ball) {
        if (ball.isRemoved() || ball.level() != p.level() || ball.distanceTo(p) > 5 || p.getMainHandItem().isEmpty())
            return;
        double speed = Mth.lerp(Wielding.heaviness(p.getMainHandItem()), ShowTuning.FUNGO_LIGHT, ShowTuning.FUNGO_HEAVY) * Casts.power(p);
        ball.setDeltaMovement(p.getLookAngle().scale(speed));
        ball.hasImpulse = true;
        ball.hurtMarked = true;
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.shards(p.serverLevel(), ball.position(), CastFx.GOLD, 1.2f, 6);
        CastFx.sound(p.serverLevel(), ball.position(), FSounds.CAST_PUNCH.get(), 1f, 1.2f);
        Feedback.LOGGER.info("[fungo] {} bats a charge at {} blocks a tick", p.getScoreboardName(), speed);
    }
}
