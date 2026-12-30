// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** A body that cannot chase, jump or leap for a while (Hamstring, Hook, Bind): its legs are slowed by a share and hold no jump. Costs nothing while nobody is hobbled. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Hobble {

    /** What a player's hobble is of a creature's: no player is held for long. */
    private static final int PLAYER_SHARE = 4;
    private static final ResourceLocation ID = Feedback.id("hobble");

    record Held(LivingEntity body, long until, boolean jumpless) {
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();

    private Hobble() {
    }

    /** The ticks a hold of {@code ticks} lasts on {@code t}. */
    static int ticks(LivingEntity t, int ticks) {
        return t instanceof Player ? ticks / PLAYER_SHARE : ticks;
    }

    /** Pins {@code t} for {@code p}: {@code slow} of its speed and every jump are gone for {@link #ticks}. */
    static Held pin(ServerPlayer p, LivingEntity t, int ticks, double slow) {
        if (!t.isAlive() || Unmoved.on(t))
            return null;
        int n = ticks(t, Disorder.lasts(p, ticks));
        FightStates.put(t, FightState.PINNED, n, p);
        return put(t, n, slow);
    }

    /** @return this hold, for {@link #free(Held)} to end early. */
    static Held put(LivingEntity t, int ticks, double slow) {
        return put(t, ticks, slow, true);
    }

    private static Held put(LivingEntity t, int ticks, double slow, boolean jumpless) {
        free(HELD.get(t.getUUID()));
        t.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(new AttributeModifier(ID, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (jumpless)
            t.getAttribute(Attributes.JUMP_STRENGTH).addTransientModifier(new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Held h = new Held(t, t.level().getGameTime() + ticks, jumpless);
        HELD.put(t.getUUID(), h);
        return h;
    }

    /** Slows {@code t}, who may still jump, for {@code ticks}, unless something holds its legs. */
    static void slow(LivingEntity t, int ticks, double slow) {
        Held h = HELD.get(t.getUUID());
        if (h == null || !h.jumpless() || h.until() < t.level().getGameTime())
            put(t, ticks, slow, false);
    }

    /** {@code t} shakes off whatever holds its legs. @return whether anything did. */
    static boolean shake(LivingEntity t) {
        Held h = HELD.get(t.getUUID());
        if (h == null)
            return false;
        free(h);
        if (h.jumpless())
            FightStates.put(t, FightState.PINNED, 0, null);
        return true;
    }

    /** Ends {@code h} early, unless it is null, over, or a later hold took its place. */
    static void free(Held h) {
        if (h == null || HELD.get(h.body().getUUID()) != h)
            return;
        LivingEntity t = h.body();
        HELD.remove(t.getUUID());
        t.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(ID);
        t.getAttribute(Attributes.JUMP_STRENGTH).removeModifier(ID);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (HELD.isEmpty())
            return;
        for (Iterator<Held> it = HELD.values().iterator(); it.hasNext(); ) {
            Held h = it.next();
            LivingEntity b = h.body();
            if (b.isRemoved() || !b.isAlive() || b.level().getGameTime() >= h.until()) {
                it.remove();
                b.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(ID);
                b.getAttribute(Attributes.JUMP_STRENGTH).removeModifier(ID);
            } else if (h.jumpless() && b instanceof Mob m && !m.isInWater())
                // a leap sets the speed itself, past the attributes; the mob turns the flag back on every fifth tick, after its goals ran
                m.goalSelector.disableControlFlag(Goal.Flag.JUMP);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        HELD.clear();
    }
}
