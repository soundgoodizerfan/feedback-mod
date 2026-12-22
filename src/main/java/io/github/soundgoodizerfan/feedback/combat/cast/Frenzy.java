// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Frenzy: the whole {@link Combo} spent on fast hands, a second for each step. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Frenzy {

    /** STAND-INS: the speed it adds and the ticks each step buys. */
    private static final double SPEED = 0.8;
    private static final int TICKS_PER_STEP = 20;

    private static final ResourceLocation FAST = Feedback.id("frenzy");

    /** Per fighter: the game tick the frenzy ends. */
    private static final Transient<Long> UNTIL = Transient.create();

    private Frenzy() {
    }

    static boolean act(ServerPlayer p) {
        int steps = Combo.spend(p);
        if (steps == 0)
            return false;
        int ticks = steps * TICKS_PER_STEP;
        var speed = p.getAttribute(Attributes.ATTACK_SPEED);
        speed.removeModifier(FAST);
        speed.addTransientModifier(new AttributeModifier(FAST, SPEED, Operation.ADD_MULTIPLIED_TOTAL));
        UNTIL.put(p.getUUID(), p.level().getGameTime() + ticks);
        CastFx.pulse(p.serverLevel(), p.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.CRIMSON, 3.0f, 9);
        CastFx.column(p.serverLevel(), p.position(), CastFx.CRIMSON, 3.0f, 12);
        CastFx.shards(p.serverLevel(), p.position().add(0, 1, 0), CastFx.CRIMSON, 1.8f, 8);
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 1.0, 0), CastFx.CRIMSON, 0.14f, ticks);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 1f, 1.0f);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (UNTIL.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Long until = UNTIL.get(p.getUUID());
        if (until == null)
            return;
        long now = p.level().getGameTime();
        if (now >= until) {
            UNTIL.remove(p.getUUID());
            p.getAttribute(Attributes.ATTACK_SPEED).removeModifier(FAST);
        } else if (now % 6 == 0) { // the hands crackle
            Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.5, 0);
            var r = p.getRandom();
            CastFx.bolt(p.serverLevel(), hand, hand.add(r.nextGaussian() * 0.5, r.nextGaussian() * 0.4, r.nextGaussian() * 0.5), CastFx.CRIMSON, 0.012f, 3);
        }
    }
}
