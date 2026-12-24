// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The runtime kinds of the Wager effect, a gimmick with no mirror.
 * {@code gamble} on a head, blade or tip: a coin flip per blow, double damage or the target is healed for the blow
 * instead. {@code gamble_ward} on a plate or studs: a coin flip per hit taken (once, however many parts carry it),
 * double damage or nothing. Level does not move the odds. No wear of its own.
 */
public final class WagerKinds {

    /** Chance the coin lands in the wearer's or wielder's favour for a blow (double) and for a hit taken (nullified). [OPEN] until played. */
    private static final float WIN_BLOW = 0.5f, WIN_HIT = 0.5f;
    /** Damage multiplier on a win for the wielder, and on a loss for the wearer. [OPEN] until played. */
    private static final float DOUBLE = 2f;

    private WagerKinds() {
    }

    /** The small sure share Hedge adds per level to a blow or a stroke, takes off a hit, or adds to a night's rest. [OPEN] until played */
    public static final float HEDGE_PER_LEVEL = 0.1f, HEDGE_CUT_CAP = 0.5f;

    public static void register() {
        // Hedge: no coin, each blow does a small sure extra.
        AttunementKinds.onStrike("hedge", (event, a) -> event.setAmount(event.getAmount() * (1f + HEDGE_PER_LEVEL * a.level())));
        AttunementKinds.onStrike("gamble", (event, a) -> {
            if (event.getEntity().level().random.nextFloat() < WIN_BLOW) {
                event.setAmount(event.getAmount() * DOUBLE);
            } else {
                event.getEntity().heal(event.getAmount());
                event.setCanceled(true);
            }
        });
    }

    /** Ticks a worn or held word keeps the side its coin fell on. [OPEN] until played */
    private static final long HOLD_TICKS = 200;

    /** Whether the coin of {@code holder}'s wagered {@code kind} lies in their favour now: one toss each few seconds, the same however often it is asked. */
    static boolean holds(LivingEntity holder, String kind) {
        return new java.util.SplittableRandom(holder.getUUID().getLeastSignificantBits() ^ kind.hashCode()
                ^ holder.level().getGameTime() / HOLD_TICKS * 0x9E3779B97F4A7C15L).nextBoolean();
    }

    /** A machine head's coin: double the stroke, or a stroke that does nothing; 1 with no {@code gamble}. */
    public static float strokeCoin(net.minecraft.world.item.ItemStack head, net.minecraft.util.RandomSource random) {
        if (TideKinds.level(head, "hedge") > 0)
            return 1f + HEDGE_PER_LEVEL * TideKinds.level(head, "hedge");
        if (TideKinds.level(head, "gamble") == 0)
            return 1f;
        return random.nextFloat() < WIN_BLOW ? DOUBLE : 0f;
    }

    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || event.getAmount() <= 0f)
            return;
        int hedge = 0;
        for (ItemStack stack : GearKinds.worn(wearer))
            hedge += TideKinds.level(stack, "hedge_ward");
        if (hedge > 0)
            event.setAmount(event.getAmount() * (1f - Math.min(HEDGE_CUT_CAP, HEDGE_PER_LEVEL * hedge)));
        for (ItemStack stack : GearKinds.worn(wearer))
            if (TideKinds.level(stack, "gamble_ward") > 0) {
                if (wearer.getRandom().nextFloat() < WIN_HIT)
                    event.setCanceled(true);
                else
                    event.setAmount(event.getAmount() * DOUBLE);
                return;
            }
    }
}
