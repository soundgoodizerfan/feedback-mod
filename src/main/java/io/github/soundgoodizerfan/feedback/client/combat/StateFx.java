// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.HashSet;
import java.util.Set;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * What a fight state looks like on the body that has it, beside its letter pip: stars round a staggered head, a swirl over disordered eyes and a
 * head that wobbles, wind under an airborne body, scuffed ground round a pinned one, a puff as one braces, embers on one that is hot but no longer
 * burning. A mark is drawn by {@code SizeUpHud}, for whoever read it only. Unaware shows nothing: it would give the sneaking player away.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class StateFx {

    /** How far off the effects are drawn, squared, and how far an Unmoved body sinks, in blocks. */
    private static final double RANGE_SQR = 24 * 24;
    private static final float SUNK = 0.15f;

    /** The bodies braced at the last look, to see one begin. */
    private static Set<Integer> braced = new HashSet<>();

    /** The body whose head is turned now, and the angles to give back. */
    private static LivingEntity wobbling;
    private static float headWas, headWasO;

    private StateFx() {
    }

    private static boolean has(int mask, FightState s) {
        return (mask & s.bit()) != 0;
    }

    private static int mask(LivingEntity e) {
        return FightStates.synced(e) | FightStates.derived(e);
    }

    /** Last, so a listener that cancels the drawing has done so before the head is turned. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (CastVisuals.rooted(e.getId()) && e.onGround())
            event.getPoseStack().translate(0, -SUNK, 0); // the dispatcher's own push undoes it
        if (has(mask(e), FightState.DISORDERED)) {
            wobbling = e;
            headWas = e.yHeadRot;
            headWasO = e.yHeadRotO;
            float turn = Mth.sin((e.tickCount + event.getPartialTick()) * 0.5f) * 14f;
            e.yHeadRot += turn;
            e.yHeadRotO += turn;
        }
    }

    @SubscribeEvent
    public static void onRendered(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (wobbling == e) {
            e.yHeadRot = headWas;
            e.yHeadRotO = headWasO;
            wobbling = null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (e.isInvisible() || !e.isAlive() || e == mc.player && mc.options.getCameraType().isFirstPerson()
                || mc.getEntityRenderDispatcher().distanceToSqr(e) > RANGE_SQR)
            return;
        int mask = mask(e);
        boolean stars = has(mask, FightState.STAGGERED), swirl = has(mask, FightState.DISORDERED), wind = has(mask, FightState.AIRBORNE);
        if (!stars && !swirl && !wind)
            return;
        Matrix4f m = event.getPoseStack().last().pose();
        VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.debugQuads());
        Quaternionf cam = mc.getEntityRenderDispatcher().cameraOrientation();
        Vec3 right = new Vec3(cam.transform(new Vector3f(1, 0, 0))), up = new Vec3(cam.transform(new Vector3f(0, 1, 0)));
        float age = e.tickCount + event.getPartialTick(), w = e.getBbWidth();
        if (stars)
            for (int i = 0; i < 4; i++) {
                double a = age * 0.2 + i * Math.PI / 2, r = w * 0.55;
                star(m, vc, new Vec3(Math.cos(a) * r, e.getBbHeight() + 0.15 + Math.sin(age * 0.3 + i) * 0.04, Math.sin(a) * r), right, up);
            }
        if (swirl)
            swirl(m, vc, new Vec3(0, e.getEyeHeight(), 0).add(right.cross(up).scale(w * 0.75)), right, up, age, w * 0.4);
        if (wind)
            for (int i = 0; i < 5; i++) {
                double a = i * 2.4 + e.getId(), k = (age * 0.12 + i * 0.37) % 1;
                Vec3 top = new Vec3(Math.cos(a) * w * 0.5, -0.1 - k * 0.8, Math.sin(a) * w * 0.5), side = right.scale(0.02);
                CastMarks.quad(m, vc, top.subtract(side), top.add(side), top.add(side).add(0, -0.6, 0), top.subtract(side).add(0, -0.6, 0), 0xFFFFFF,
                        (float) (0.6 * (1 - k)), 0f);
            }
    }

    /** A small four-pointed star, facing the camera. */
    private static void star(Matrix4f m, VertexConsumer vc, Vec3 c, Vec3 right, Vec3 up) {
        for (int i = 0; i < 2; i++) {
            Vec3 along = (i == 0 ? right : up).scale(0.1), across = (i == 0 ? up : right).scale(0.03);
            CastMarks.quad(m, vc, c.subtract(along), c.subtract(across), c.add(along), c.add(across), 0xFFE066, 1f, 1f);
        }
    }

    /** A turning spiral, facing the camera. */
    private static void swirl(Matrix4f m, VertexConsumer vc, Vec3 c, Vec3 right, Vec3 up, float age, double size) {
        int n = 20;
        for (int i = 0; i < n; i++) {
            Vec3 a = coil(right, up, age, i / (double) n), b = coil(right, up, age, (i + 1) / (double) n);
            CastMarks.quad(m, vc, c.add(a.scale(size)), c.add(b.scale(size)), c.add(b.scale(size * 0.78)), c.add(a.scale(size * 0.78)), 0xD9C2FF, 0.85f, 0.85f);
        }
    }

    private static Vec3 coil(Vec3 right, Vec3 up, float age, double k) {
        double a = k * Math.PI * 4 - age * 0.35;
        return right.scale(Math.cos(a) * k).add(up.scale(Math.sin(a) * k));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            braced.clear();
            return;
        }
        if (mc.isPaused() || mc.level.getGameTime() % 2 != 0)
            return;
        Set<Integer> now = new HashSet<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity e) || e.distanceToSqr(mc.player) > RANGE_SQR || !e.isAlive() || e.isInvisible())
                continue;
            int mask = mask(e);
            if (has(mask, FightState.PINNED))
                dust(e, 1, 0.05);
            if (has(mask, FightState.BRACED)) {
                now.add(e.getId());
                if (!braced.contains(e.getId()))
                    dust(e, 10, 0.15);
            }
            if (has(mask, FightState.HOT) && !e.isOnFire() && e.getRandom().nextInt(2) == 0)
                mc.level.addParticle(ParticleTypes.SMALL_FLAME, e.getRandomX(0.5), e.getRandomY(), e.getRandomZ(0.5), 0, 0.02, 0);
        }
        braced = now;
    }

    /** Chips of the block underfoot, kicked out from the feet. */
    private static void dust(LivingEntity e, int n, double speed) {
        if (!e.onGround() || e.getBlockStateOn().isAir())
            return;
        for (int i = 0; i < n; i++) {
            double a = e.getRandom().nextDouble() * Math.PI * 2, r = e.getBbWidth() * 0.6;
            e.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, e.getBlockStateOn()), e.getX() + Math.cos(a) * r, e.getY() + 0.1,
                    e.getZ() + Math.sin(a) * r, Math.cos(a) * speed, 0.05, Math.sin(a) * speed);
        }
    }
}
