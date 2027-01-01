// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud;
import io.github.soundgoodizerfan.feedback.core.hazard.Vapour;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.SteamCloud;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Fan: one sweep of a broad face drives smoke, gas, vapor, fire and light bodies on ahead. */
final class Fan {

    private Fan() {
    }

    static boolean act(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        double reach = ShowTuning.FAN_REACH;
        Predicate<Vec3> in = at -> {
            Vec3 to = at.subtract(eye);
            double d = to.length();
            return d <= reach && (d < 1.5 || to.scale(1 / d).dot(look) >= ShowTuning.FAN_WIDE);
        };
        Vec3 flat = look.multiply(1, 0, 1).normalize();
        Vec3 by = flat.scale(ShowTuning.FAN_CARRY);
        BlockPos step = BlockPos.containing(by.add(0.5, 0.5, 0.5));

        SmokeStep.blow(lv, in, by);
        VaporCloud.blow(lv, in, by);
        FumeCloud.blow(lv, in, by);
        Vapour.blow(lv, in, step);
        AABB box = new AABB(eye, eye).inflate(reach);
        for (Entity e : lv.getEntities(p, box, e -> (e instanceof SteamCloud || e instanceof AreaEffectCloud || e instanceof ItemEntity) && in.test(e.position()))) {
            if (e instanceof ItemEntity) {
                e.setDeltaMovement(flat.x * ShowTuning.FAN_PUSH, 0.25, flat.z * ShowTuning.FAN_PUSH);
                e.hurtMarked = true;
            } else
                e.setPos(e.position().add(by));
        }
        for (LivingEntity e : Casts.near(p, eye, reach))
            if (in.test(e.getBoundingBox().getCenter()) && BodyMass.of(e) + BodyMass.worn(e) <= ShowTuning.FAN_LIGHT && p.hasLineOfSight(e))
                Casts.fling(e, flat.x * ShowTuning.FAN_PUSH, 0.25, flat.z * ShowTuning.FAN_PUSH);
        fire(p, lv, in, step);

        for (int d = 1; d <= reach; d++) {
            Vec3 at = eye.add(look.scale(d));
            lv.sendParticles(ParticleTypes.POOF, at.x, at.y - 0.3, at.z, 2 + d, d * 0.2, d * 0.15, d * 0.2, 0.05);
        }
        CastFx.clip(p, "two_handed_slash_horizontal_right", CastFx.TWO, 10, 4);
        p.swing(InteractionHand.MAIN_HAND, true);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.6f);
        Feedback.LOGGER.info("[fan] {} fans ahead", p.getScoreboardName());
        return true;
    }

    /** Carries each fire in the sweep along, where the caster may take it from and set it down; with no room it only goes out. */
    private static void fire(ServerPlayer p, ServerLevel lv, Predicate<Vec3> in, BlockPos step) {
        int r = (int) Math.ceil(ShowTuning.FAN_REACH);
        BlockPos c = BlockPos.containing(p.getEyePosition());
        List<BlockPos> fires = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r)))
            if (lv.getBlockState(at).is(BlockTags.FIRE) && in.test(at.getCenter()))
                fires.add(at.immutable());
        for (BlockPos at : fires) {
            if (!lv.mayInteract(p, at) || !HandlessBreak.allowed(lv, p, List.of(at)))
                continue;
            lv.removeBlock(at, false);
            BlockPos to = at.offset(step);
            if (lv.getBlockState(to).isAir() && BaseFireBlock.canBePlacedAt(lv, to, p.getDirection()) && lv.mayInteract(p, to)
                    && HandlessBreak.allowed(lv, p, List.of(to)))
                lv.setBlockAndUpdate(to, BaseFireBlock.getState(lv, to));
        }
    }
}
