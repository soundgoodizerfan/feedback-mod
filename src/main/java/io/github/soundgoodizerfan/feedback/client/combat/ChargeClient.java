// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.combat.BladeCharge;
import io.github.soundgoodizerfan.feedback.net.ChargePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The client half of the spear's charge ({@link BladeCharge}): reads the use key, tells the server on
 * each change and every {@link #BEAT} ticks while held, and keeps the stage the pose draws from.
 * The local wielder's stage is counted here from the same stage lengths the server uses; other
 * players' arrive in {@code ChargeStagePayload}. Stages: 0 none, 1 engaged, 2 tired, 3 disengaged.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class ChargeClient {

    private static final int BEAT = 10;
    /** Longest a remote stage is believed without news, so a wielder who left tracking mid-charge does not stay posed. */
    private static final int REMOTE_LIFE = 200;

    /** Held ticks of the local charge, -1 when not charging. */
    private static int ticks = -1;
    private static int stage;
    private static int beat;
    /** The server believes the key is down. */
    private static boolean sent;
    /** The charge ran its course; no more is sent until the key is let go. */
    private static boolean spent;
    /** The local charge's cumulative stage ends in ticks, from the held spear. */
    private static int[] stageEnds = {40, 70, 100};
    /** What a remote wielder's stages are assumed to last, in ticks, until the next news. */
    private static final float REMOTE_STAGE = 30f;
    /** Entity id to {stage, game time it was told}. */
    private static final Map<Integer, long[]> REMOTE = new HashMap<>();

    private ChargeClient() {
    }

    public static void setStage(int entity, int stage) {
        var level = Minecraft.getInstance().level;
        if (stage == 0 || level == null)
            REMOTE.remove(entity);
        else
            REMOTE.put(entity, new long[] {stage, level.getGameTime()});
    }

    /** The stage {@code entity} is drawn in. */
    public static int stage(Entity entity) {
        var mc = Minecraft.getInstance();
        if (entity == mc.player)
            return stage;
        long[] told = REMOTE.get(entity.getId());
        return told == null || entity.level().getGameTime() - told[1] > REMOTE_LIFE ? 0 : (int) told[0];
    }

    /**
     * Where the charge is, for the pose: {raise, tired, fade}, each 0 to 1. The raise brings the spear up to level in
     * the first few ticks; tired grows through the second stage (the arm droops and wobbles); fade grows through the
     * third (the spear falls and trembles) until the charge ends.
     */
    public static float[] phase(Entity entity, float partial) {
        int s = stage(entity);
        if (s == 0)
            return new float[] {0, 0, 0};
        if (entity == Minecraft.getInstance().player) {
            float t = ticks + partial;
            return new float[] {Mth.clamp(t / 6f, 0f, 1f), Mth.clamp((t - stageEnds[0]) / (stageEnds[1] - stageEnds[0]), 0f, 1f),
                    Mth.clamp((t - stageEnds[1]) / (stageEnds[2] - stageEnds[1]), 0f, 1f)};
        }
        long[] told = REMOTE.get(entity.getId());
        float in = told == null ? 0 : entity.level().getGameTime() - told[1] + partial;
        return new float[] {s == 1 ? Mth.clamp(in / 6f, 0f, 1f) : 1f, s == 2 ? Mth.clamp(in / REMOTE_STAGE, 0f, 1f) : s == 3 ? 1f : 0f,
                s == 3 ? Mth.clamp(in / REMOTE_STAGE, 0f, 1f) : 0f};
    }

    /** Whether the style {@code who} strikes {@code stack} with charges on use: the server's own gate. */
    static boolean charges(LivingEntity who, ItemStack stack) {
        return BladeCharge.charges(who, stack);
    }

    /** Vanilla's first-person wind-up of a trident, for a guarded blade whose own use animation is the block. */
    private static void drawnBack(PoseStack pose, int side, float drawn, float equip) {
        float back = Mth.clamp(drawn, 0f, 1f);
        pose.translate(side * 0.06f, 0.18f - 0.6f * equip, -0.62f);
        pose.mulPose(Axis.XP.rotationDegrees(-55f));
        pose.mulPose(Axis.YP.rotationDegrees(side * 35.3f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * -9.785f));
        pose.translate(0f, 0f, back * 0.2f);
        pose.scale(1f, 1f, 1f + back * 0.2f);
        pose.mulPose(Axis.YN.rotationDegrees(side * 45f));
    }

    /** The backport's stab, a thrust along the look and a short return, for a swing of progress {@code swing}. */
    static void stab(PoseStack pose, float swing) {
        float g = -(Mth.cos(Mth.PI * Mth.clamp(swing / 0.05f, 0f, 1f)) - 1f) / 2f;
        float h = Mth.clamp((swing - 0.05f) / 0.15f, 0f, 1f);
        h *= h;
        float j = Mth.clamp((swing - 0.4f) / 0.6f, 0f, 1f);
        j = j < 0.5f ? (j == 0f ? 0f : (float) Math.pow(2, 20 * j - 10) / 2f) : (j == 1f ? 1f : (float) (2 - Math.pow(2, -20 * j + 10)) / 2f);
        pose.translate(j * 0.1f * (g - h), -0.075f * (g - j), 0.65f * (g - h));
        pose.mulPose(Axis.XP.rotationDegrees(-70f * (g - j)));
        pose.translate(0, 0, -0.25f * (j - h));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ItemStack weapon = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        var params = BladeCharge.of(weapon);
        boolean want = params.isPresent() && mc.screen == null && mc.mouseHandler.isMouseGrabbed()
                && mc.options.keyUse.isDown() && player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && !player.isShiftKeyDown() && !OffhandStrikeClient.takesUseClick(mc)
                && !ModularStacks.broken(weapon);
        if (!want) {
            if (sent)
                PacketDistributor.sendToServer(new ChargePayload(false));
            sent = false;
            spent = false;
            ticks = -1;
            stage = 0;
            return;
        }
        if (spent)
            return;
        if (!sent || ++beat >= BEAT) {
            PacketDistributor.sendToServer(new ChargePayload(true));
            sent = true;
            beat = 0;
        }
        ticks++;
        int[] stages = BladeCharge.stages(weapon, params.get());
        stageEnds = stages;
        if (ticks >= stages[2]) {
            spent = true;
            ticks = -1;
            stage = 0;
        } else {
            stage = ticks < stages[0] ? 1 : ticks < stages[1] ? 2 : 3;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        REMOTE.clear();
        ticks = -1;
        stage = 0;
        sent = false;
        spent = false;
    }

    /** The spear's client item extension: the pose in both views. */
    public static final class Extension implements IClientItemExtensions {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            if (entity.isUsingItem() && entity.getUsedItemHand() == hand && stack.getUseAnimation() == UseAnim.BLOCK)
                return io.github.soundgoodizerfan.feedback.combat.hit.Strike.throwing(entity, stack) ? HumanoidModel.ArmPose.THROW_SPEAR
                        : HumanoidModel.ArmPose.valueOf("FEEDBACK_BLADE_BLOCK");
            if (!charges(entity, stack) && stage(entity) == 0)
                return null;
            return hand == InteractionHand.MAIN_HAND && stage(entity) > 0 ? HumanoidModel.ArmPose.valueOf("FEEDBACK_SPEAR") : null;
        }

        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                               float partialTick, float equip, float swing) {
            // A raised blade (a blocking crossguard) lies across the body, as the sword-block of old versions did; vanilla's
            // first-person BLOCK is only the shield's own model pose. Values from Fuzss/sword-blocking-mechanics (MPL-2.0,
            // snapshot 15w33b's pose), see THIRD-PARTY-LICENSES.md. Equip is held at zero so starting to block does not dip the
            // item; the swing is layered on top so a blow can be struck while the blade is up.
            if (player.isUsingItem() && player.getUseItem() == stack && stack.getUseAnimation() == UseAnim.BLOCK) {
                int d = arm == HumanoidArm.RIGHT ? 1 : -1;
                if (io.github.soundgoodizerfan.feedback.combat.hit.Strike.throwing(player, stack)) {
                    drawnBack(pose, d, (stack.getUseDuration(player) - player.getUseItemRemainingTicks() + partialTick) / 10f, equip);
                    return true;
                }
                pose.translate(d * 0.56f, -0.52f, -0.72f);
                if (swing > 0) {
                    float f = Mth.sin(swing * swing * Mth.PI);
                    pose.mulPose(Axis.YP.rotationDegrees(d * (45f + f * -20f)));
                    float g = Mth.sin(Mth.sqrt(swing) * Mth.PI);
                    pose.mulPose(Axis.ZP.rotationDegrees(d * g * -20f));
                    pose.mulPose(Axis.XP.rotationDegrees(g * -80f));
                    pose.mulPose(Axis.YP.rotationDegrees(d * -45f));
                }
                pose.translate(d * -0.14142136f, 0.08f, 0.14142136f);
                pose.mulPose(Axis.XP.rotationDegrees(-102.25f));
                pose.mulPose(Axis.YP.rotationDegrees(d * 13.365f));
                pose.mulPose(Axis.ZP.rotationDegrees(d * 78.05f));
                return true;
            }
            // Only a spear's face stabs and braces; the one hafted item is every other tool too.
            if (!charges(player, stack) && stage(player) == 0)
                return false;
            int s = stage(player);
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            if (s == 0) {
                // A swing is a stab, not vanilla's arc: the spear goes out along the look and comes back.
                if (swing <= 0)
                    return false;
                pose.translate(side * 0.56f, -0.52f - 0.6f * equip, -0.72f);
                stab(pose, swing);
                return true;
            }
            float[] ph = phase(player, partialTick);
            float t = player.tickCount + partialTick;
            float raise = ph[0] * ph[0] * (3 - 2 * ph[0]), tired = ph[1], fade = ph[2];
            // Braced low at the hip and level while engaged; the arm tires (droops, wobbles), then gives out (falls, shakes).
            float x = 0.5f, y = -0.5f - 0.35f * (1 - raise) - 0.12f * tired - 0.3f * fade, z = -0.85f + 0.2f * fade;
            float wobble = 0.01f + 0.03f * tired + 0.05f * fade;
            x += Mth.sin(t * 1.7f) * wobble;
            y += Mth.sin(t * 2.3f) * wobble + Mth.sin(t * 4.1f) * 0.03f * fade;
            pose.translate(side * x, y - 0.6f * equip, z);
            // The handheld sprite stands tip-up; bracing tips it forward to point along the look, drooping as the arm tires.
            pose.mulPose(Axis.XP.rotationDegrees(30f * (1 - raise) - 75f * raise + 10f * tired + 25f * fade));
            pose.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(t * 3.1f) * (1f + 5f * tired + 8f * fade)));
            return true;
        }
    }
}
