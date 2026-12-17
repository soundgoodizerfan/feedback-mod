// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Staff guard, held: the staff is spun in front of you and every blow it meets is parried ({@link Parrying#guarded}), each at a
 * price in stamina by its force. You walk slowly and cannot strike while it turns. The synced flag {@link FCombat#STAFF_GUARD}
 * is the whole of its state, so every watcher draws the spin ({@code client/combat/StaffSpin}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class StaffGuard {

    static final Casts.Hold HOLD = new Casts.Hold(CastTuning.GUARD_DRAIN, StaffGuard::tick, StaffGuard::drop);

    private StaffGuard() {
    }

    static boolean act(ServerPlayer p) {
        if (!Features.has(p, "staff") || CombatState.of(p).phase() != CombatPhase.IDLE)
            return false;
        p.setData(FCombat.STAFF_GUARD, true);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.addOrUpdateTransientModifier(new AttributeModifier(Feedback.id("staff_guard"), -CastTuning.GUARD_SLOW,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        CombatCues.everyone(p, FSounds.PARRY_RAISE.get(), FeelTuning.RAISE_VOLUME, 0.8f);
        Feedback.LOGGER.info("[staff] guard up: {}", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        CombatPhase phase = CombatState.of(p).phase();
        if (!p.getData(FCombat.STAFF_GUARD) || !p.isAlive() || p.isPassenger() || !Features.has(p, "staff")
                || phase == CombatPhase.STAGGER || phase == CombatPhase.ROLL) {
            drop(p);
            return false;
        }
        if (p.level().getGameTime() % CastTuning.GUARD_WHOOSH_TICKS == 0)
            CastFx.sound(p.serverLevel(), p.position().add(0, 1, 0), FSounds.STAFF_SPIN.get(), 0.7f,
                    0.95f + p.getRandom().nextFloat() * 0.15f);
        return true;
    }

    private static void drop(ServerPlayer p) {
        if (!p.getData(FCombat.STAFF_GUARD))
            return;
        p.setData(FCombat.STAFF_GUARD, false);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null)
            speed.removeModifier(Feedback.id("staff_guard"));
        Feedback.LOGGER.info("[staff] guard down: {}", p.getScoreboardName());
    }

    /** Ahead of anything that reads the hurt; no timed parry can be open while the guard is up ({@code Parrying.begin}). */
    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled() || !p.getData(FCombat.STAFF_GUARD)
                || !Features.has(p, "staff"))
            return;
        float amount = event.getAmount();
        boolean stopped = Parrying.guarded(event, p, Features.focused(p.getMainHandItem()),
                blow -> Stamina.spend(p, CastTuning.GUARD_BLOW + blow * CastTuning.GUARD_PER_DAMAGE));
        Feedback.LOGGER.info("[staff] guard met {} ({}): {}", event.getSource().getMsgId(), amount, stopped ? "stopped" : "through");
    }

    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        if (event.getEntity().getData(FCombat.STAFF_GUARD))
            event.setCanceled(true);
    }
}
