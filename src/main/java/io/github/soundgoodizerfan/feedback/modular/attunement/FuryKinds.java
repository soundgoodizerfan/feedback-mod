// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import net.minecraft.world.entity.LivingEntity;

/** The Fury and Temper twists: what a word that acts costs or gives whoever holds or wears it. Never lethal; a machine pays in wear instead ({@link MachineAura}). */
@net.neoforged.fml.common.EventBusSubscriber(modid = io.github.soundgoodizerfan.feedback.Feedback.MOD_ID)
public final class FuryKinds {

    /** Twist: health a level Fury takes and Temper gives each time the word acts, and the ticks between for a word that is always on. [OPEN] until played. */
    private static final float TWIST_HEALTH = 0.5f;
    private static final int TWIST_TICKS = 100;

    /** What a word acting at {@code level} with {@code twists} costs or gives {@code who}; the cost never takes the last of their health. */
    static void settle(LivingEntity who, java.util.Set<Twist> twists, int level) {
        if (twists.contains(Twist.FURY) && who.getHealth() > 1f
                && !(who instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().invulnerable))
            who.setHealth(Math.max(1f, who.getHealth() - level * TWIST_HEALTH));
        if (twists.contains(Twist.TEMPER))
            who.heal(level * TWIST_HEALTH);
    }

    /** Words in hand or worn that act all the time settle every few seconds, for as long as they act. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % TWIST_TICKS != 0 || player.isSpectator())
            return;
        var stacks = new java.util.ArrayList<>(GearKinds.worn(player));
        player.getHandSlots().forEach(stacks::add);
        for (var stack : stacks)
            for (var a : io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.twisted(stack)) {
                var now = a.reach() == Twist.Reach.ALWAYS ? Twist.resolve(a, player) : null;
                if (now != null)
                    settle(player, now.twists(), now.level());
            }
    }

    private FuryKinds() {
    }
}
