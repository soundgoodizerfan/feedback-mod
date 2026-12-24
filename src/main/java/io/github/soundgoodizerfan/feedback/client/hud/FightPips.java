// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

/**
 * Combo state pips (skill rework spec 3.3): one small icon per state, above a body's head for every watcher within {@link #RANGE} blocks and,
 * as the same pips, beside the owner's stamina bar and on the skill screen's chips. The set is the synced {@code fight_states} mask plus what
 * the client reads off the body itself ({@link FightStates#derived}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class FightPips {

    /** Side of a pip, in pixels. */
    public static final int SIZE = 8;
    private static final Map<FightState, ResourceLocation> ICONS = new EnumMap<>(FightState.class);
    static {
        for (FightState s : FightState.values())
            ICONS.put(s, ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "textures/gui/state/" + s.getSerializedName() + ".png"));
    }

    private static final double RANGE = 16;
    /** The states shown beside the owner's own stamina bar. */
    private static final int SELF = FightState.BRACED.bit() | FightState.AIRBORNE.bit() | FightState.STAGGERED.bit() | FightState.PINNED.bit()
            | FightState.HOT.bit();

    private FightPips() {
    }

    private static int mask(LivingEntity e) {
        return FightStates.synced(e) | FightStates.derived(e);
    }

    @SubscribeEvent
    public static void onLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (e.isInvisible() || e == mc.player && mc.options.getCameraType().isFirstPerson()
                || mc.getEntityRenderDispatcher().distanceToSqr(e) > RANGE * RANGE)
            return;
        int mask = mask(e);
        if (mask == 0)
            return;
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(0, e.getBbHeight() + 0.9f, 0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f); // as the vanilla name tag: a mirrored x turns the quads away and they are culled
        Matrix4f m = ps.last().pose();
        int x = -Integer.bitCount(mask) * 5 + 1;
        for (FightState s : FightState.values()) {
            if ((mask & s.bit()) == 0)
                continue;
            VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.textSeeThrough(ICONS.get(s)));
            corner(vc, m, x, 0, 0, 0);
            corner(vc, m, x, SIZE, 0, 1);
            corner(vc, m, x + SIZE, SIZE, 1, 1);
            corner(vc, m, x + SIZE, 0, 1, 0);
            x += SIZE + 2;
        }
        ps.popPose();
    }

    private static void corner(VertexConsumer vc, Matrix4f m, int x, int y, int u, int v) {
        vc.addVertex(m, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }

    /** One state's pip in a screen or the HUD, {@link #SIZE} px square. */
    public static void icon(GuiGraphics g, FightState s, int x, int y) {
        g.blit(ICONS.get(s), x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
    }

    /** The owner's own pips, a row from {@code x} (left edge, or right edge if {@code right}) at {@code y}. */
    static void hud(GuiGraphics g, Minecraft mc, int x, int y, boolean right) {
        int mask = mask(mc.player) & SELF;
        if (mask == 0)
            return;
        int x0 = right ? x - Integer.bitCount(mask) * (SIZE + 2) + 2 : x;
        for (FightState s : FightState.values()) {
            if ((mask & s.bit()) == 0)
                continue;
            icon(g, s, x0, y + 1);
            x0 += SIZE + 2;
        }
    }
}
