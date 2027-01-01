// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.phys.Vec3;

/** Blast Jump: a charge set off under a hard sole. It throws the fighter up and hurts what is by them; no block is broken. */
final class BlastJump {

    private BlastJump() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        InteractionHand hand = strength(p.getMainHandItem()) > 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack charge = p.getItemInHand(hand);
        float strength = strength(charge);
        if (strength <= 0)
            return Casts.refuse(p, "blast_jump_charge");
        if (!p.getAbilities().instabuild)
            charge.shrink(1);
        Vec3 at = p.position(), moving = p.getKnownMovement();
        Material plate = Boot.wearingMaterial(p.getItemBySlot(EquipmentSlot.FEET));
        float share = Mth.clampedLerp(MoveTuning.BLAST_SHARE_LEAST, MoveTuning.BLAST_SHARE_MOST,
                plate == null ? 0 : plate.hardness().value() / MoveTuning.BLAST_SOLE_BEST);
        float damage = strength * MoveTuning.BLAST_HURT;
        p.hurt(p.damageSources().explosion(p, p), damage * (1 - share));
        if (!p.isAlive())
            return true;
        double up = Math.min(MoveTuning.BLAST_UP_MOST, MoveTuning.BLAST_UP * Math.sqrt(strength));
        Moves.forgive(p);
        Moves.go(p, new Vec3(moving.x, up, moving.z));
        for (LivingEntity e : Casts.near(p, at, MoveTuning.BLAST_REACH)) {
            Vec3 away = e.position().subtract(at).multiply(1, 0, 1).normalize();
            Casts.commit(p, e, damage);
            Casts.fling(e, away.x * 0.6, 0.45, away.z * 0.6);
        }
        ServerLevel lv = p.serverLevel();
        lv.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.2, at.z, 3, 0.4, 0.1, 0.4, 0);
        CastFx.debris(lv, at, 20, 0.8);
        CastFx.sound(lv, at, SoundEvents.GENERIC_EXPLODE.value(), 1f, 1.1f);
        Feedback.LOGGER.info("[blast_jump] {} on {}, sole takes {}", p.getScoreboardName(), strength, share);
        return true;
    }

    /** How hard {@code stack} goes up as a charge, 0 for what is none. */
    private static float strength(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof TntBlock)
            return MoveTuning.BLAST_BLOCK;
        var figures = ModularStacks.figures(stack);
        return figures == null || ModularStacks.broken(stack) ? 0 : figures.get(Fig.BLAST);
    }
}
