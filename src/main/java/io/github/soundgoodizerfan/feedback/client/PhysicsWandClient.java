// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.net.PhysicsWandPayload;
import io.github.soundgoodizerfan.feedback.vehicle.PhysicsWand;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.AxisAngle4d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

/** The controls of the creative physics wand (see {@link PhysicsWand}). */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class PhysicsWandClient {

    private static final KeyMapping ROTATE = new KeyMapping("key.feedback.physics_wand_rotate", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_TAB, "key.categories.feedback");

    /** The body held, the point of it held (its own space), how it is turned, and how far from the eyes. */
    private static ClientSubLevel held;
    private static Vector3d anchor;
    private static Quaterniond turn;
    private static double distance;
    /** Where the view stood when rotating began; NaN while not rotating. */
    private static float yaw = Float.NaN, pitch;
    /** Whether a button was already down last tick: a click acts once, however long it is held. */
    private static boolean useWas, attackWas;

    private PhysicsWandClient() {
    }

    @EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Keys {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(ROTATE);
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !PhysicsWand.holds(player) || !event.isUseItem() && !event.isAttack())
            return;
        event.setSwingHand(false);
        event.setCanceled(true);
        if (event.isUseItem() ? useWas : attackWas)
            return;
        if (event.isUseItem())
            useWas = true;
        else
            attackWas = true;
        if (event.isUseItem()) {
            if (held != null)
                stop();
            else
                grab(player);
            return;
        }
        // Left click: freeze what is held or aimed at, or free it again.
        if (held == null && !grab(player))
            return;
        send(PhysicsWandPayload.Action.LOCK, new Vector3d());
        held = null;
    }

    private static boolean grab(LocalPlayer player) {
        HitResult hit = player.pick(PhysicsWand.RANGE, 1f, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() == HitResult.Type.MISS
                || !(SableCompanion.INSTANCE.getContainingClient(block.getBlockPos()) instanceof ClientSubLevel body))
            return false;
        held = body;
        Vec3 centre = Vec3.atCenterOf(block.getBlockPos());
        anchor = new Vector3d(centre.x, centre.y, centre.z);
        turn = new Quaterniond(body.logicalPose().orientation());
        Vec3 eye = player.getEyePosition();
        distance = Mth.clamp(body.logicalPose().transformPosition(new Vector3d(anchor)).distance(eye.x, eye.y, eye.z), 2, PhysicsWand.RANGE);
        return true;
    }

    private static void stop() {
        send(PhysicsWandPayload.Action.STOP, new Vector3d());
        held = null;
    }

    private static void send(PhysicsWandPayload.Action action, Vector3d goal) {
        PacketDistributor.sendToServer(new PhysicsWandPayload(action, held.getUniqueId(), anchor, goal, turn));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        useWas &= mc.options.keyUse.isDown();
        attackWas &= mc.options.keyAttack.isDown();
        if (held == null)
            return;
        LocalPlayer player = mc.player;
        if (player == null || held.getLevel() != player.level() || held.isRemoved()) {
            held = null;
            return;
        }
        if (!PhysicsWand.holds(player)) {
            stop();
            return;
        }
        Vec3 look = player.getViewVector(1f).scale(distance);
        send(PhysicsWandPayload.Action.DRAG, new Vector3d(look.x, look.y, look.z));
        // The beam: a few sparks from below the eyes to the held point.
        Vec3 from = player.getEyePosition().add(0, -0.3, 0).add(player.getViewVector(1f));
        Vector3d to = held.logicalPose().transformPosition(new Vector3d(anchor));
        for (int i = 1; i <= 8; i++) {
            double t = (i - player.getRandom().nextDouble()) / 8;
            player.level().addParticle(ParticleTypes.ELECTRIC_SPARK, Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y),
                    Mth.lerp(t, from.z, to.z), 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (held == null || mc.screen != null || event.getScrollDeltaY() == 0)
            return;
        event.setCanceled(true);
        double speed = Mth.clamp(Math.sqrt(distance / 10), 1, 5) * (mc.options.keySprint.isDown() ? 4 : 1);
        distance = Mth.clamp(distance + event.getScrollDeltaY() * 0.6 * speed, 2, PhysicsWand.RANGE);
    }

    /** While the rotate key is held, what the mouse would turn the view by turns the body, and the view stays put. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || held == null || !ROTATE.isDown()) {
            yaw = Float.NaN;
            return;
        }
        if (Float.isNaN(yaw)) {
            yaw = player.getYRot();
            pitch = player.getXRot();
            return;
        }
        double dYaw = Math.toRadians(player.getYRot() - yaw), dPitch = Math.toRadians(player.getXRot() - pitch);
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
        turn.premul(new Quaterniond(new AxisAngle4d(dYaw, 0, 1, 0)));
        turn.premul(new Quaterniond(new AxisAngle4d(dPitch, right.x, right.y, right.z)));
    }
}
