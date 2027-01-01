// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.roll.WallKickTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Cling, held: hung on the wall beside the fighter. A jump kicks off it, as a wall kick does. */
public final class Cling {

    static final Casts.Hold HOLD = new Casts.Hold(MoveTuning.CLING_DRAIN, Cling::tick, p -> end(p, "let go"));

    private record Grip(net.minecraft.server.level.ServerLevel level, Vec3 way, double y) {
    }

    private static final Transient<Grip> HELD = Transient.create();

    private Cling() {
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        if (p.onGround() || p.isInWater())
            return Casts.refuse(p, "cling_wall");
        Vec3 look = Moves.look(p), way = null;
        boolean slick = false;
        // the wall faced first, then each further round
        for (int i = 0; i < 8 && way == null; i++) {
            Vec3 d = look.yRot((float) ((i + 1) / 2 * Math.PI / 4 * (i % 2 == 0 ? 1 : -1)));
            Boolean holds = face(p, d);
            if (Boolean.TRUE.equals(holds))
                way = d;
            else if (holds != null)
                slick = true;
        }
        if (way == null)
            return Casts.refuse(p, slick ? "cling_slick" : "cling_wall");
        HELD.put(p.getUUID(), new Grip(p.serverLevel(), way, p.getY()));
        Moves.go(p, way.scale(0.08));
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_LOCK.get(), 0.7f, 1.5f);
        Feedback.LOGGER.info("[cling] {} hangs at {}", p.getScoreboardName(), p.blockPosition().toShortString());
        return true;
    }

    /** Whether the face toward {@code way} can be hung on: null with no wall there, false for one too slick. */
    @Nullable
    private static Boolean face(ServerPlayer p, Vec3 way) {
        AABB box = p.getBoundingBox().inflate(0, -0.2, 0).move(way.scale(MoveTuning.CLING_NEAR));
        Boolean holds = null;
        for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState s = p.level().getBlockState(at);
            if (s.getCollisionShape(p.level(), at).toAabbs().stream().noneMatch(b -> b.move(at).intersects(box)))
                continue;
            if (!(s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(BlockTags.ICE)
                    || s.getFriction(p.level(), at, p) > MoveTuning.CLING_SLICK))
                return true;
            holds = false;
        }
        return holds;
    }

    private static boolean tick(ServerPlayer p) {
        Grip g = HELD.get(p.getUUID());
        if (g == null)
            return false;
        if (Moves.barred(p) || p.serverLevel() != g.level() || p.onGround() || p.isInWater() || !Features.has(p, "claws")
                || !Boolean.TRUE.equals(face(p, g.way()))) {
            end(p, "lost the wall");
            return false;
        }
        Moves.go(p, new Vec3(g.way().x * 0.05, Mth.clamp((g.y() - p.getY()) * 0.5, -0.2, 0.2), g.way().z * 0.05));
        return true;
    }

    /** The jump off the wall, if {@code p} hangs on one. */
    public static boolean kick(ServerPlayer p) {
        Grip g = HELD.get(p.getUUID());
        if (g == null)
            return false;
        BlockState wall = p.level().getBlockState(BlockPos.containing(p.position().add(g.way().scale(0.6)).add(0, 0.5, 0)));
        end(p, "kicked off");
        Moves.go(p, new Vec3(-g.way().x * WallKickTuning.PUSH, WallKickTuning.UP, -g.way().z * WallKickTuning.PUSH));
        if (!wall.isAir())
            p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wall), p.getX(), p.getY() + 0.5, p.getZ(), 10, 0.2, 0.3, 0.2, 0.1);
        CombatCues.everyone(p, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.2f);
        return true;
    }

    private static void end(ServerPlayer p, String why) {
        if (HELD.get(p.getUUID()) == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[cling] {} off: {}", p.getScoreboardName(), why);
    }
}
