// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Unmoved (Tank's last skill): for {@link #TICKS} nothing moves or staggers you (knockback and blasts by the two resistance attributes, a stagger by
 * {@code CombatTicker}, a reel by {@code GrappleHook}), and whoever strikes you up close is staggered by your mass over theirs. The damage still lands.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Unmoved {

    /** STAND-INS: how long it holds, how near an attacker must be (squared), and the fall height your mass counts as when they hit it. */
    private static final int TICKS = 80;
    private static final double CLOSE_SQR = 36;
    private static final float FALL = 1.5f;

    private static final ResourceLocation ID = Feedback.id("unmoved");
    private static final Transient<Long> UNTIL = Transient.create();

    private Unmoved() {
    }

    /** Whether {@code who} is unmoved now (server side). */
    public static boolean on(LivingEntity who) {
        return UNTIL.size() > 0 && UNTIL.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime();
    }

    static boolean act(ServerPlayer p) {
        UNTIL.put(p.getUUID(), p.level().getGameTime() + TICKS);
        root(p, true);
        Vec3 feet = p.position().add(0, 0.1, 0);
        CastFx.pulse(p.serverLevel(), feet, Vec3.ZERO, CastFx.STEEL, 2.4f, 10);
        CastFx.column(p.serverLevel(), p.position(), CastFx.STEEL, 2.2f, 12);
        CastFx.debris(p.serverLevel(), feet, 16, 0.5);
        CastFx.sound(p.serverLevel(), feet, FSounds.CAST_SLAM.get(), 1f, 0.6f);
        CastFx.sound(p.serverLevel(), feet, FSounds.CAST_GUARD.get(), 1f, 0.6f);
        return true;
    }

    private static void root(ServerPlayer p, boolean on) {
        for (var a : java.util.List.of(Attributes.KNOCKBACK_RESISTANCE, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE)) {
            var it = p.getAttribute(a);
            it.removeModifier(ID);
            if (on)
                it.addTransientModifier(new AttributeModifier(ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** Run by {@code DamageResolver}, in its phase: a blow struck by hand rings off the body and into the striker. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !on(p) || !(event.getSource().getDirectEntity() instanceof LivingEntity foe)
                || foe != event.getSource().getEntity() || foe == p || foe.distanceToSqr(p) > CLOSE_SQR)
            return;
        float mine = BodyMass.of(p) + BodyMass.worn(p);
        if (Casts.stagger(p, foe, new Work(mine * FTuning.GRAVITY_BLOCKS_PER_S2 * FALL)))
            StateMoves.land(p, "unmoved", foe);
        CastFx.shards(p.serverLevel(), p.position().add(0, 1.2, 0), CastFx.STEEL, 1.2f, 6);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_GUARD.get(), 0.9f, 0.7f);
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
            root(p, false);
        } else if (now % 10 == 0)
            CastFx.pulse(p.serverLevel(), p.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.STEEL, 1.2f, 8);
    }
}
