// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Warm Body: the mask turns you cold and leaves a warm copy. While it stands, whatever finds bodies by heat (a thermal sight) sees the copy and
 * not you, and creatures that would take you take it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WarmBody {

    /** What the copy reads at, a warm-blooded body's. */
    public static final float TU = 37f;

    private record Cold(Afterimage copy, long until) {
    }

    private static final Transient<Cold> COLD = Transient.create();

    private WarmBody() {
    }

    static boolean act(ServerPlayer p) {
        if (!SuitServer.live(p) || !SuitServer.draw(p, FightTuning.WARM_EU))
            return Casts.refuse(p, "power");
        Cold old = COLD.get(p.getUUID());
        if (old != null && !old.copy().isRemoved())
            old.copy().fade();
        int ticks = Casts.span(p, FightTuning.WARM_TICKS);
        Afterimage copy = Afterimage.leave(p, ticks, true);
        COLD.put(p.getUUID(), new Cold(copy, p.level().getGameTime() + ticks));
        int fooled = 0;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, copy.getBoundingBox().inflate(16), m -> m.getTarget() == copy)) {
            StateMoves.land(p, SkillKey.WARM_BODY, m);
            fooled++;
        }
        Feedback.LOGGER.info("[warm_body] {} leaves a warm copy, {} fooled", p.getScoreboardName(), fooled);
        return true;
    }

    /** Whether {@code e} gives off no heat now. */
    public static boolean cold(LivingEntity e) {
        Cold c = COLD.size() == 0 ? null : COLD.get(e.getUUID());
        return c != null && e.level().getGameTime() < c.until();
    }

    /** Whether {@code e} is a warm copy. */
    public static boolean warm(Entity e) {
        return e instanceof Afterimage a && a.warm();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (COLD.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        Cold c = COLD.get(p.getUUID());
        if (c == null)
            return;
        if (p.level() != c.copy().level() || c.copy().isRemoved() || p.level().getGameTime() >= c.until()
                || !SuitServer.live(p) || !SuitServer.draw(p, FightTuning.WARM_EU_TICK)) {
            COLD.remove(p.getUUID());
            if (!c.copy().isRemoved())
                c.copy().fade();
        }
    }

    /** After the creatures made to lose you, whose change is cancelled: any other that picks you picks the copy. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTarget(LivingChangeTargetEvent event) {
        if (COLD.size() == 0 || !(event.getNewAboutToBeSetTarget() instanceof ServerPlayer p))
            return;
        Cold c = COLD.get(p.getUUID());
        if (c != null && !c.copy().isRemoved() && event.getEntity().level() == c.copy().level())
            event.setNewAboutToBeSetTarget(c.copy());
    }
}
