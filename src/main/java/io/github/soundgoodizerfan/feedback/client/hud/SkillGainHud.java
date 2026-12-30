// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.client.screen.StyleScreen;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillPools;
import io.github.soundgoodizerfan.feedback.combat.skill.StyleHue;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.joml.Vector3f;

/**
 * How progress toward the next level shows: a faint gold glow around the crosshair that swells toward the level and flares on a gain, fading a few seconds after the last one, nothing in the world per hit. A level earned says so under the crosshair, with a sound. The gain is read off the synced {@link SkillPools}, so no
 * packet is needed for it. A kill that paid sends one wisp ({@code SkillWispPayload}) that drifts from the fallen to the
 * player; {@link ClientSettings#gainWisp()} turns it off live.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SkillGainHud {

    private static final int SHOW_TICKS = 70, WISP_TICKS = 14, FADE_TICKS = 20, PULSE_TICKS = 6, GLOW_R = 8;

    /** The levels earned (-1 for none seen yet) and the progress to the next one last tick, to tell a gain. */
    private static int seen = -1, seenProgress;
    /** The ticks left of the line that says a level was earned. */
    private static int levelTicks;
    /** The ticks left on show. */
    private static int shownTicks;
    private static float shownFill;

    private record Wisp(Vec3 from, int rgb, int[] age) {
    }

    private static final List<Wisp> WISPS = new ArrayList<>();

    private SkillGainHud() {
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("skill_gain"), SkillGainHud::render);
    }

    /** A kill that paid {@code rgb}: one wisp from where the creature fell. */
    public static void wisp(int rgb, double x, double y, double z) {
        if (ClientSettings.gainWisp() && !ClientSettings.reduceMotion() && WISPS.size() < 8)
            WISPS.add(new Wisp(new Vec3(x, y, z), rgb, new int[1]));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            seen = -1;
            levelTicks = 0;
            WISPS.clear();
            shownTicks = 0;
            return;
        }
        SkillPools pools = SkillPools.of(mc.player);
        int now = pools.earned();
        if (levelTicks > 0)
            levelTicks--;
        if (seen >= 0 && now > seen) {
            levelTicks = SHOW_TICKS;
            GuiSkin.play(FSounds.UI_STAMP.get(), 1.3f);
        }
        if (seen >= 0 && (now > seen || now == seen && pools.progress() > seenProgress))
            shownTicks = SHOW_TICKS;
        else if (shownTicks > 0)
            shownTicks--;
        seen = now;
        seenProgress = pools.progress();
        tickWisps(mc);
    }

    private static void tickWisps(Minecraft mc) {
        var it = WISPS.iterator();
        while (it.hasNext()) {
            Wisp w = it.next();
            if (++w.age()[0] > WISP_TICKS) {
                it.remove();
                continue;
            }
            double t = w.age()[0] / (double) WISP_TICKS;
            t = t * t * (3 - 2 * t); // eased: lingers, then drifts in
            Vec3 to = mc.player.position().add(0, mc.player.getBbHeight() * 0.6, 0);
            Vec3 at = w.from().lerp(to, t).add(0, Math.sin(t * Math.PI) * 0.4, 0);
            int rgb = w.rgb();
            var colour = new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
            mc.level.addParticle(new DustParticleOptions(colour, 0.6f), at.x, at.y, at.z, 0, 0, 0);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (shownTicks <= 0 || mc.player == null || mc.options.hideGui || mc.screen != null)
            return;
        if (levelTicks > 0) {
            var says = net.minecraft.network.chat.Component.translatable("hud.feedback.level_earned", StyleScreen.KEY.getTranslatedKeyMessage());
            int alpha = (int) (255 * Math.min(1f, levelTicks / (float) FADE_TICKS));
            if (alpha > 8) // the font draws a nearly clear colour solid
                g.drawCenteredString(mc.font, says, g.guiWidth() / 2, g.guiHeight() / 2 + 18, alpha << 24 | StyleHue.POINTS);
        }
        float target = SkillPools.of(mc.player).toNext();
        shownFill += (target - shownFill) * 0.2f; // the arc glides up to its value
        float fade = Math.min(1f, shownTicks / (float) FADE_TICKS);
        float pulse = ClientSettings.reduceMotion() ? 0f : Math.max(0, shownTicks - (SHOW_TICKS - PULSE_TICKS)) / (float) PULSE_TICKS;
        int rgb = StyleHue.POINTS, cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        // soft disc of 2 px cells: it swells toward the next level and flares on a gain, faint at rest
        double r = GLOW_R + 6 * shownFill + 3 * pulse;
        float peak = fade * (0.12f + 0.12f * shownFill + 0.14f * pulse);
        int n = (int) Math.ceil(r / 2);
        for (int j = -n; j <= n; j++)
            for (int i = -n; i <= n; i++) {
                double d = Math.sqrt(i * i + j * j) * 2 / r;
                if (d >= 1)
                    continue;
                int alpha = (int) (255 * peak * (1 - d) * (1 - d));
                if (alpha > 0)
                    g.fill(cx + i * 2 - 1, cy + j * 2 - 1, cx + i * 2 + 1, cy + j * 2 + 1, alpha << 24 | rgb);
            }
    }
}
