// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Running start: a straight sprint builds speed. One transient speed modifier, rewritten only when its rounded value changes. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Pace {

    private static final ResourceLocation ID = Feedback.id("pace");

    /** STAND-INS: the top gain, ticks to reach it, the turn (degrees a tick) that breaks it, a spurred start's ticks of speed and the ticks before the next. */
    private static final float RUN_MAX = 0.25f, TURN_DEG = 12f;
    private static final int RUN_RAMP = 60, SPUR_BOOST = 60, SPUR_COOLDOWN = 200;

    private static final class State {
        float yaw, applied;
        boolean runner;
        int run;
        long spurAfter;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Pace() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        long now = p.level().getGameTime();
        if ((now + p.getId()) % 20 == 0) // the skill lookup walks every tree: once a second is plenty
            s.runner = Skills.unlocked(p, SkillKey.RUNNING_START);
        if (!s.runner && s.applied == 0f)
            return;
        boolean running = s.runner && p.isSprinting() && !p.isPassenger();
        // Spurred heels give a practised runner a kick off the mark.
        if (running && s.run == 0 && now >= s.spurAfter && ModularTraits.worn(p).stream().anyMatch(w -> w.id().equals("rowel"))) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPUR_BOOST));
            s.spurAfter = now + SPUR_COOLDOWN;
        }
        s.run = !running || Math.abs(Mth.wrapDegrees(p.getYRot() - s.yaw)) > TURN_DEG ? 0 : Math.min(RUN_RAMP, s.run + 1);
        s.yaw = p.getYRot();
        float want = Math.round(RUN_MAX * s.run / RUN_RAMP * 100f) / 100f;
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (want != s.applied || speed.hasModifier(ID) != (want != 0f)) {
            speed.removeModifier(ID);
            if (want != 0f)
                speed.addTransientModifier(new AttributeModifier(ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            s.applied = want;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
