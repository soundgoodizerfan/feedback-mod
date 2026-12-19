// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.FreeConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.net.PhysicsWandPayload;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The creative physics wand, for testing builds: right-click holds a body and carries it with the view, scroll changes
 * the distance, Tab with the mouse turns it, left-click freezes it where it is. The controls, the constraint with a motor
 * on every axis and the motor figures are Create Simulated's Creative Physics Staff (MIT, (c) The Simulated Team).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class PhysicsWand {

    public static final double RANGE = 128;
    private static final double LINEAR_STIFFNESS = 2650, LINEAR_DAMPING = 125, ANGULAR_STIFFNESS = 10000, ANGULAR_DAMPING = 850;
    /** Simulated's figures suit a body of about this mass (kpg); a lighter one gets them in proportion, so a micro build is not flung. */
    private static final double FULL_STRENGTH_MASS = 50;

    private static final class Drag {
        ServerPlayer player;
        PhysicsWandPayload want;
        PhysicsConstraintHandle hold;

        void release() {
            if (hold != null && hold.isValid())
                hold.remove();
            hold = null;
        }
    }

    /** Held bodies by player, and frozen bodies by id. Server thread only. */
    private static final Map<UUID, Drag> DRAGS = new HashMap<>();
    // shortcut: locks live until the server stops; keep them in SavedData if a frozen build must survive a reload.
    private static final Map<UUID, PhysicsConstraintHandle> LOCKS = new HashMap<>();

    private PhysicsWand() {
    }

    public static boolean holds(Player player) {
        return player.getMainHandItem().getItem() == FItems.PHYSICS_WAND.get();
    }

    public static void act(ServerPlayer player, PhysicsWandPayload want) {
        if (want.action() == PhysicsWandPayload.Action.STOP) {
            Drag drag = DRAGS.remove(player.getUUID());
            if (drag != null)
                drag.release();
            return;
        }
        ServerLevel level = player.serverLevel();
        // The client is not trusted: creative, wand in hand, finite figures, a body in range.
        if (!player.isCreative() || !holds(player) || !want.anchor().isFinite() || !want.goal().isFinite() || !want.turn().isFinite()
                || want.goal().length() > RANGE + 1
                || !(ServerSubLevelContainer.getContainer(level).getSubLevel(want.body()) instanceof ServerSubLevel body)
                || body.isRemoved()
                || body.logicalPose().transformPosition(new Vector3d(want.anchor())).distance(player.getX(), player.getEyeY(), player.getZ()) > RANGE + 16)
            return;
        PhysicsConstraintHandle lock = LOCKS.remove(want.body());
        if (lock != null && lock.isValid())
            lock.remove();
        if (want.action() == PhysicsWandPayload.Action.LOCK) {
            Drag drag = DRAGS.remove(player.getUUID());
            if (drag != null)
                drag.release();
            boolean unlock = lock != null;
            if (!unlock)
                LOCKS.put(want.body(), ServerSubLevelContainer.getContainer(level).physicsSystem().getPipeline().addConstraint(null, body,
                        new FixedConstraintConfiguration(body.logicalPose().position(), body.logicalPose().rotationPoint(),
                                body.logicalPose().orientation())));
            player.displayClientMessage(Component.translatable("message.feedback.physics_wand." + (unlock ? "unlocked" : "locked")), true);
            return;
        }
        Drag drag = DRAGS.computeIfAbsent(player.getUUID(), id -> new Drag());
        if (drag.want != null && !drag.want.body().equals(want.body()))
            drag.release();
        drag.player = player;
        drag.want = want;
    }

    /** The hold is made anew each step toward where the view now asks for it. */
    @SubscribeEvent
    public static void onPhysicsTick(ForgeSablePrePhysicsTickEvent event) {
        ServerLevel level = event.getPhysicsSystem().getLevel();
        var drags = DRAGS.values().iterator();
        while (drags.hasNext()) {
            Drag drag = drags.next();
            if (drag.player.serverLevel() != level)
                continue;
            drag.release();
            if (drag.player.isRemoved() || drag.player.hasDisconnected() || !drag.player.isCreative() || !holds(drag.player)
                    || !(ServerSubLevelContainer.getContainer(level).getSubLevel(drag.want.body()) instanceof ServerSubLevel body)
                    || body.isRemoved()) {
                drags.remove();
                continue;
            }
            PhysicsPipeline pipeline = event.getPhysicsSystem().getPipeline();
            drag.hold = pipeline.addConstraint(null, body,
                    new FreeConstraintConfiguration(new Vector3d(), drag.want.anchor(), drag.want.turn()));
            Vector3d goal = new Vector3d(drag.want.goal()).add(drag.player.getX(), drag.player.getEyeY(), drag.player.getZ());
            drag.want.turn().transformInverse(goal);
            // shortcut: the body's own mass, not the whole vehicle's; a light part dragged by a heavy build is held softly.
            double strength = Math.clamp(body.getMassTracker().getMass() / FULL_STRENGTH_MASS, 0.005, 1);
            for (ConstraintJointAxis axis : ConstraintJointAxis.ANGULAR)
                drag.hold.setMotor(axis, 0, ANGULAR_STIFFNESS * strength, ANGULAR_DAMPING * strength, false, 0);
            drag.hold.setMotor(ConstraintJointAxis.LINEAR_X, goal.x, LINEAR_STIFFNESS * strength, LINEAR_DAMPING * strength, false, 0);
            drag.hold.setMotor(ConstraintJointAxis.LINEAR_Y, goal.y, LINEAR_STIFFNESS * strength, LINEAR_DAMPING * strength, false, 0);
            drag.hold.setMotor(ConstraintJointAxis.LINEAR_Z, goal.z, LINEAR_STIFFNESS * strength, LINEAR_DAMPING * strength, false, 0);
            pipeline.wakeUp(body);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        DRAGS.clear();
        LOCKS.clear();
    }

    /** The item only carries the controls: it breaks no block. */
    public static class WandItem extends Item {
        public WandItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean canAttackBlock(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, Player player) {
            return false;
        }
    }
}
