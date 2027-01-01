// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.ShowGear;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Through the Floor: the digger breaks the floor under the fighter, 3x3, as the fighter mines, and they drop through onto whoever is below, floor
 * after floor. Every block is the player's own break: drops, wear and claims are mining's.
 */
final class ThroughTheFloor {

    private final ServerPlayer p;
    private final double top;
    private final Set<UUID> struck = new HashSet<>();
    /** The height of the last layer broken, and how many floors have been gone through: layers with no air between are one floor. */
    private int ticks, floors, last = Integer.MAX_VALUE;

    private ThroughTheFloor(ServerPlayer p) {
        this.p = p;
        this.top = p.getY();
    }

    static boolean act(ServerPlayer p) {
        if (!p.onGround() || !p.mayBuild() || !ShowGear.carriesDigger(p.getMainHandItem()))
            return Casts.refuse(p, "through_the_floor");
        BlockPos under = under(p);
        if (under == null || !mines(p, under))
            return Casts.refuse(p, "through_the_floor_hard");
        ThroughTheFloor run = new ThroughTheFloor(p);
        CastFx.clip(p, "two_handed_slash_vertical_right", CastFx.TWO, 12, 6);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SLAM.get(), 1f, 0.8f);
        run.tick();
        return true;
    }

    /** The block that holds the fighter up, or null in the air. */
    private static BlockPos under(ServerPlayer p) {
        BlockPos at = BlockPos.containing(p.getX(), p.getY() - 0.4, p.getZ());
        return p.level().getBlockState(at).getCollisionShape(p.level(), at).isEmpty() ? null : at;
    }

    private static boolean mines(ServerPlayer p, BlockPos at) {
        BlockState state = p.level().getBlockState(at);
        ItemStack tool = p.getMainHandItem();
        return !state.isAir() && state.getDestroySpeed(p.level(), at) >= 0 && (tool.isCorrectToolForDrops(state) || tool.getDestroySpeed(state) > 1f)
                && p.level().mayInteract(p, at);
    }

    private void tick() {
        ServerLevel lv = p.serverLevel();
        p.fallDistance = 0f;
        double down = top - p.getY();
        if (++ticks > ShowTuning.FLOOR_TICKS || p.isPassenger() || p.isInWater() || p.getAbilities().flying)
            return;
        BlockPos floor = under(p);
        if (floor != null) {
            if (floor.getY() < last - 1)
                floors++;
            if (floors > ShowTuning.FLOOR_FLOORS || down + 0.5 >= ShowTuning.FLOOR_DEPTH || !ShowGear.carriesDigger(p.getMainHandItem()) || !mines(p, floor))
                return;
            for (BlockPos at : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1)))
                if (ShowGear.carriesDigger(p.getMainHandItem()) && mines(p, at))
                    p.gameMode.destroyBlock(at.immutable());
            if (!p.level().getBlockState(floor).isAir())
                return; // something will not let it be broken
            last = floor.getY();
        }
        p.setDeltaMovement(0, -ShowTuning.FLOOR_FALL, 0);
        p.hurtMarked = true;
        meet(lv, down);
        Casts.later(p, 2, this::tick);
    }

    private void meet(ServerLevel lv, double down) {
        for (LivingEntity e : Casts.near(p, p.position(), ShowTuning.FLOOR_NEAR)) {
            if (down < 1 || e.getY() > p.getY() || !struck.add(e.getUUID()))
                continue;
            float dmg = Casts.blow(p) + Math.min(ShowTuning.FLOOR_MOST, (float) down * ShowTuning.FLOOR_PER_BLOCK);
            p.swing(InteractionHand.MAIN_HAND, true);
            if (Casts.commit(p, e, dmg))
                Casts.stagger(p, e, new Work(dmg * ParryTuning.WORK_PER_DAMAGE));
            CastFx.debris(lv, e.position(), 20, 0.6);
            CastFx.sound(lv, e.position(), FSounds.CAST_SLAM.get(), 1f, 0.7f);
            Feedback.LOGGER.info("[through_the_floor] {} lands on {} for {}", p.getScoreboardName(), e.getName().getString(), dmg);
        }
    }
}
