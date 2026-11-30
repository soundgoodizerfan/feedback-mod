// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Bash: drive the shield into everything just ahead. The shield's mass is the blow. */
final class Bash {

    /** [OPEN] stand-ins: reach, damage and knock bare and per Mu of shield, stagger work per Mu, wear. */
    private static final double REACH = 2.5;
    private static final float DAMAGE = 1.5f, DAMAGE_PER_MU = 0.3f, KNOCK = 0.6f, KNOCK_PER_MU = 0.15f, WORK_PER_MU = 12f;
    private static final int WEAR = 1;

    private Bash() {
    }

    static boolean act(ServerPlayer p) {
        InteractionHand hand = Features.shield(p.getOffhandItem()) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack shield = p.getItemInHand(hand);
        var f = ModularStacks.figures(shield);
        if (!Features.shield(shield) || f == null)
            return false;
        float mass = f.get(Fig.MASS);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (LivingEntity t : near(p, p.position().add(look), REACH))
            if (t.position().subtract(p.position()).multiply(1, 0, 1).normalize().dot(look) > 0.5) {
                t.hurt(p.damageSources().playerAttack(p), DAMAGE + DAMAGE_PER_MU * mass);
                t.knockback(Math.min(2f, KNOCK + KNOCK_PER_MU * mass), -look.x, -look.z);
                t.hurtMarked = true;
                stagger(p, t, new io.github.soundgoodizerfan.feedback.core.unit.Work(WORK_PER_MU * mass));
            }
        p.swing(hand, true);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_PUNCH.get(), 1f, 0.7f);
        shield.hurtAndBreak(WEAR, p, LivingEntity.getSlotForHand(hand));
        return true;
    }
}
