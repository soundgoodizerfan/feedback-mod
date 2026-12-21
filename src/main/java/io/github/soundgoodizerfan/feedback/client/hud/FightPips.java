// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

/**
 * Combo state pips (skill rework spec 3.3): a small coloured square with one letter per state, above a body's head for every watcher within
 * {@link #RANGE} blocks and, as the same pips, beside the owner's stamina bar. STAND-IN art: a letter on a colour, per state. The set is the
 * synced {@code fight_states} mask plus what the client reads off the body itself ({@link FightStates#derived}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class FightPips {

    private static final double RANGE = 16;
    private static final char[] LETTER = {'S', 'P', 'A', 'M', 'U', 'B', 'H', 'D'};
    private static final int[] COLOUR = {0xE0A020, 0x8B5E3C, 0x4FB6E8, 0xD81B60, 0x4CAF50, 0x3F6FB5, 0xE8431F, 0x8E44AD};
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
        Font font = mc.font;
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(0, e.getBbHeight() + 0.9f, 0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(-0.025f, -0.025f, 0.025f);
        Matrix4f m = ps.last().pose();
        int n = Integer.bitCount(mask), x = -n * 6;
        for (FightState s : FightState.values()) {
            if ((mask & s.bit()) == 0)
                continue;
            font.drawInBatch(String.valueOf(LETTER[s.ordinal()]), (float) (x + 2), 0f, 0xFFFFFFFF, false, m, event.getMultiBufferSource(),
                    Font.DisplayMode.SEE_THROUGH, 0xFF000000 | COLOUR[s.ordinal()], 0xF000F0);
            x += 12;
        }
        ps.popPose();
    }

    /** The owner's own pips, a row from {@code x} (left edge, or right edge if {@code right}) at {@code y}. */
    static void hud(GuiGraphics g, Minecraft mc, int x, int y, boolean right) {
        int mask = mask(mc.player) & SELF;
        if (mask == 0)
            return;
        int x0 = right ? x - Integer.bitCount(mask) * 11 + 1 : x;
        for (FightState s : FightState.values()) {
            if ((mask & s.bit()) == 0)
                continue;
            g.fill(x0, y, x0 + 10, y + 10, 0xFF000000 | COLOUR[s.ordinal()]);
            g.drawCenteredString(mc.font, String.valueOf(LETTER[s.ordinal()]), x0 + 5, y + 1, 0xFFFFFFFF);
            x0 += 11;
        }
    }
}
