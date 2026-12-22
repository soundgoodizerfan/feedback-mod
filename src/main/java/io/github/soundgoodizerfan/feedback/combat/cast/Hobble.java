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

    private record Held(LivingEntity body, long until) {
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();

    private Hobble() {
    }

    /** The ticks a hold of {@code ticks} lasts on {@code t}. */
    static int ticks(LivingEntity t, int ticks) {
        return t instanceof Player ? ticks / PLAYER_SHARE : ticks;
    }

    /** Pins {@code t} for {@code p}: {@code slow} of its speed and every jump are gone for {@link #ticks}. */
    static void pin(ServerPlayer p, LivingEntity t, int ticks, double slow) {
        if (!t.isAlive() || Unmoved.on(t))
            return;
        int n = ticks(t, ticks);
        put(t, n, slow);
        FightStates.put(t, FightState.PINNED, n, p);
    }

    static void put(LivingEntity t, int ticks, double slow) {
        free(t);
        t.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(new AttributeModifier(ID, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        t.getAttribute(Attributes.JUMP_STRENGTH).addTransientModifier(new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        HELD.put(t.getUUID(), new Held(t, t.level().getGameTime() + ticks));
    }

    static void free(LivingEntity t) {
        if (HELD.remove(t.getUUID()) == null)
            return;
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
            } else if (b instanceof Mob m && !m.isInWater())
                // a leap sets the speed itself, past the attributes; the mob turns the flag back on every fifth tick, after its goals ran
                m.goalSelector.disableControlFlag(Goal.Flag.JUMP);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        HELD.clear();
    }
}
