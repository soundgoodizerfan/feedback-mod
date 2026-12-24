// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import net.minecraft.world.entity.LivingEntity;

/**
 * {@code temper} is its mirror: each blow lands softer and heals the holder a little.
 * {@code fury} (Berserker's Fury, which spent health for strength): a blow struck with the part lands harder, and the wielder pays for it in
 * health. The cost is a flat share per level, never lethal (the wielder is left at least one point). The part is made brittle by the
 * row's flaw, the trade the effect stands for. On a machine head the same pull shows as a deeper cut that loads the machine more
 * ({@link MachineKinds}).
 */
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

    /** Extra damage and the wielder's health cost per level (placeholders, invented). */
    private static final float DAMAGE_PER_LEVEL = 2f, COST_PER_LEVEL = 0.5f;
    /** Temper, the flip: damage each level takes off a blow (never below a quarter of it), and the health it gives the holder back. */
    private static final float SOFTEN_PER_LEVEL = 2f, SOFTEN_FLOOR = 0.25f, MEND_PER_LEVEL = 0.5f;

    private FuryKinds() {
    }

    public static void register() {
        onStrike("fury", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof LivingEntity wielder))
                return;
            event.setAmount(event.getAmount() + a.level() * DAMAGE_PER_LEVEL);
            float cost = a.level() * COST_PER_LEVEL;
            if (wielder.getHealth() > 1f)
                wielder.setHealth(Math.max(1f, wielder.getHealth() - cost));
        });
        // Temper: the exact flip. Each blow lands softer and the holder is the better for it.
        onStrike("temper", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof LivingEntity wielder))
                return;
            event.setAmount(Math.max(event.getAmount() * SOFTEN_FLOOR, event.getAmount() - a.level() * SOFTEN_PER_LEVEL));
            if (wielder.getHealth() < wielder.getMaxHealth())
                wielder.heal(a.level() * MEND_PER_LEVEL);
        });
    }
}
