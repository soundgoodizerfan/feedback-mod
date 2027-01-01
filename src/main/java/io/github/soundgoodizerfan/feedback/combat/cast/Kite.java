// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** Kite, held: a slow fall on the cloak, gliding the way the fighter looks. Both hands are on the cloak, so nothing strikes or shoots. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Kite {

    static final Casts.Hold HOLD = new Casts.Hold(0f, Kite::tick, p -> end(p, "key"));

    private static final class Glide {
        Vec3 way;
        double speed;
        net.minecraft.server.level.ServerLevel level;
    }

    private static final Transient<Glide> HELD = Transient.create();

    private Kite() {
    }

    /** Whether {@code who} is gliding, and so cannot attack. */
    public static boolean holds(net.minecraft.world.entity.Entity who) {
        return HELD.size() > 0 && who instanceof ServerPlayer && HELD.get(who.getUUID()) != null;
    }

    static boolean act(ServerPlayer p) {
        if (Moves.barred(p))
            return Casts.refuse(p, "move_barred");
        if (p.onGround() || p.isInWater() || p.isInLava())
            return Casts.refuse(p, "kite_ground");
        Glide g = new Glide();
        g.way = Moves.way(p);
        g.speed = Mth.clamp(Moves.speed(p), MoveTuning.KITE_LEAST, MoveTuning.KITE_MOST);
        g.level = p.serverLevel();
        HELD.put(p.getUUID(), g);
        p.stopUsingItem();
        CastFx.sound(g.level, p.position(), FSounds.CAST_VEIL.get(), 0.8f, 1.1f);
        Feedback.LOGGER.info("[kite] {} glides, speed {}", p.getScoreboardName(), g.speed);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Glide g = HELD.get(p.getUUID());
        if (g == null)
            return false;
        if (Moves.barred(p) || p.serverLevel() != g.level || p.onGround() || p.isInWater() || p.isInLava() || !Features.has(p, "cloak")) {
            end(p, "broken off");
            return false;
        }
        g.way = Moves.steer(g.way, p, MoveTuning.KITE_TURN);
        g.speed = Math.max(MoveTuning.KITE_LEAST, g.speed * MoveTuning.KITE_KEEP);
        // a rise brought into the glide runs out before it settles to the slow fall
        double y = p.getKnownMovement().y;
        Moves.go(p, new Vec3(g.way.x * g.speed, Math.max(-MoveTuning.KITE_SINK, y - 0.08), g.way.z * g.speed));
        if (p.tickCount % 4 == 0)
            CastFx.trail(p.serverLevel(), p, new Vec3(0, 1.2, 0), CastFx.SHADOW, 0.12f, 8);
        return true;
    }

    private static void end(ServerPlayer p, String why) {
        if (HELD.get(p.getUUID()) == null)
            return;
        HELD.remove(p.getUUID());
        Feedback.LOGGER.info("[kite] {} down: {}", p.getScoreboardName(), why);
    }

    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        if (holds(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player p && event.getItem().getItem() instanceof ProjectileWeaponItem && holds(p))
            event.setCanceled(true);
    }
}
