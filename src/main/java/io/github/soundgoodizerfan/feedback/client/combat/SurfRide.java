// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.DefenceTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.ShieldSurf;
import io.github.soundgoodizerfan.feedback.combat.cast.Surfing;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.registry.FCombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Shield Surf's motion, run where the player's motion lives: their own client, so steering never waits for the server. The ride's
 * horizontal velocity is kept across ticks, since vanilla's friction and input would eat it, and put back before the player moves. A
 * velocity that is not the one left at the end of the last tick came from outside (the server's start or a rammed body, a blow) and is
 * taken over. Every watcher's client also draws the dust, the sparks and the scrape.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SurfRide {

    private static boolean riding;
    private static Vec3 ride = Vec3.ZERO, left = Vec3.ZERO, from = Vec3.ZERO;
    /** The height last ridden on the ground, which the slope is measured from. */
    private static double floor;

    private SurfRide() {
    }

    private static boolean mine(Player player) {
        return player == Minecraft.getInstance().player;
    }

    @SubscribeEvent
    public static void onBeforeMove(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || !mine(p))
            return;
        if (p.getData(FCombat.SURF) == 0) {
            riding = false;
            return;
        }
        Vec3 v = p.getDeltaMovement();
        if (!riding) {
            riding = true;
            ride = flat(v);
            floor = p.getY();
            if (p.isUsingItem() && p.getUseItem().getUseAnimation() == UseAnim.BLOCK)
                p.stopUsingItem();
        } else if (Math.abs(v.x - left.x) > 1e-3 || Math.abs(v.z - left.z) > 1e-3)
            ride = flat(v);
        ride = steer(ride, p.getYRot(), p.onGround() ? DefenceTuning.SURF_TURN : DefenceTuning.SURF_AIR_TURN);
        p.setDeltaMovement(ride.x, v.y, ride.z);
        from = p.position();
    }

    @SubscribeEvent
    public static void onAfterMove(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || !mine(p) || !riding || p.getData(FCombat.SURF) == 0)
            return;
        double speed = ride.length();
        Vec3 way = speed < 1e-6 ? Vec3.ZERO : ride.scale(1 / speed);
        Vec3 moved = flat(p.position().subtract(from));
        if (p.horizontalCollision)
            speed = 0; // a wall no step got over
        else if (moved.length() < speed / 2)
            speed = moved.length(); // held back by what it is in (a web)
        if (p.onGround()) {
            speed = Surfing.slope(speed, floor - p.getY());
            floor = p.getY();
            Surfing.Ground g = Surfing.under(p);
            speed = Math.max(0, speed - Surfing.drag(g.friction(), Surfing.faceFriction(p.getItemInHand(Surfing.hand(p.getData(FCombat.SURF))))));
        }
        ride = way.scale(Math.min(speed, DefenceTuning.SURF_TOP));
        left = new Vec3(ride.x, p.getDeltaMovement().y, ride.z);
        p.setDeltaMovement(left);
    }

    /** Walking and crouching add nothing to a ride; jump is left alone. */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        Player p = event.getEntity();
        if (p.getData(FCombat.SURF) == 0)
            return;
        var input = event.getInput();
        input.forwardImpulse = input.leftImpulse = 0f;
        input.up = input.down = input.left = input.right = input.shiftKeyDown = false;
        p.setSprinting(false); // or a hop would add a sprint jump's shove
    }

    /** The shield hand neither swings nor punches. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        var p = Minecraft.getInstance().player;
        if (p == null || p.getData(FCombat.SURF) == 0)
            return;
        if (event.isAttack() ? ShieldSurf.holds(p, InteractionHand.MAIN_HAND)
                : event.isUseItem() && Stances.bare(p) && ShieldSurf.holds(p, InteractionHand.OFF_HAND)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused())
            return;
        for (Player p : mc.level.players())
            if (p.getData(FCombat.SURF) != 0 && p.onGround())
                trail(p);
    }

    /** Dust of the ground behind, sparks off hard ground, and a scrape twice a second. */
    private static void trail(Player p) {
        Vec3 step = new Vec3(p.getX() - p.xo, 0, p.getZ() - p.zo);
        double speed = step.length();
        if (speed < DefenceTuning.SURF_LEAST || p.tickCount % 2 != 0)
            return;
        Surfing.Ground g = Surfing.under(p);
        if (g.state().isAir())
            return;
        var random = p.getRandom();
        Vec3 tail = p.position().subtract(step.scale(0.6 / speed));
        var dust = new BlockParticleOption(ParticleTypes.BLOCK, g.state()).setPos(g.pos());
        for (int i = 0; i < 1 + (int) (speed * 4); i++)
            p.level().addParticle(dust, tail.x + (random.nextDouble() - 0.5) * 0.6, tail.y + 0.1, tail.z + (random.nextDouble() - 0.5) * 0.6,
                    -step.x, 0.1, -step.z);
        if (g.hard())
            for (int i = 0; i < 1 + (int) (speed * 3); i++)
                p.level().addParticle(ParticleTypes.CRIT, tail.x + (random.nextDouble() - 0.5) * 0.5, tail.y + 0.05,
                        tail.z + (random.nextDouble() - 0.5) * 0.5, -step.x * 0.5, 0.15, -step.z * 0.5);
        if (p.tickCount % 10 == 0) {
            float loud = (float) Mth.clamp(speed, 0.2, 1);
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), g.hard() ? SoundEvents.GRINDSTONE_USE : g.state().getSoundType(p.level(), g.pos(), p).getStepSound(),
                    SoundSource.PLAYERS, g.hard() ? 0.25f * loud : loud, 0.8f + 0.4f * loud, false);
        }
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    /** {@code v} turned toward where the surfer looks, by at most {@code most} radians. */
    private static Vec3 steer(Vec3 v, float yaw, double most) {
        if (v.lengthSqr() < 1e-8)
            return v;
        Vec3 look = Vec3.directionFromRotation(0, yaw);
        double turn = Math.atan2(v.z * look.x - v.x * look.z, v.x * look.x + v.z * look.z);
        // yRot turns a vector's x toward its z for a negative angle
        return v.yRot((float) Mth.clamp(turn, -most, most));
    }
}
