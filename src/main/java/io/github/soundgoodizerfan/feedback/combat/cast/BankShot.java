// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.CoinShot;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bank Shot: the next shot or throw is skipped off the shield at the first marked body in sight, and what it does there goes on to up to three
 * more, each seen from the one before.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BankShot {

    private static final class Bank {
        final ServerPlayer p;
        final long until;
        /** Set once the shot has turned: the body it went for. */
        LivingEntity first;
        float damage;

        Bank(ServerPlayer p) {
            this.p = p;
            this.until = p.level().getGameTime() + ShowTuning.BANK_TICKS;
        }
    }

    private static final Map<UUID, Bank> BANKS = new HashMap<>();

    private BankShot() {
    }

    static boolean act(ServerPlayer p) {
        var main = p.getMainHandItem();
        if (!Features.shield(main) && !Features.shield(p.getOffhandItem()))
            return Casts.refuse(p, "bank_shot");
        if (!(main.getItem() instanceof GunItem) && !(p.getOffhandItem().getItem() instanceof GunItem) && main.isEmpty())
            return Casts.refuse(p, "bank_shot_bare");
        if (next(p, p.getEyePosition(), p, List.of()) == null)
            return Casts.refuse(p, "bank_shot_nobody");
        BANKS.put(p.getUUID(), new Bank(p));
        CastFx.shards(p.serverLevel(), shield(p), CastFx.STEEL, 0.6f, 5);
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.SHIELD_BLOCK, 0.6f, 1.8f);
        return true;
    }

    /** Whether any shot is waited on at all. */
    public static boolean any() {
        return !BANKS.isEmpty();
    }

    private static Vec3 shield(ServerPlayer p) {
        return p.getEyePosition().add(p.getLookAngle().scale(0.7)).add(0, -0.35, 0);
    }

    /** The nearest marked body not yet {@code done} that {@code from} sees, as {@code seer}'s own sight line. */
    private static LivingEntity next(ServerPlayer p, Vec3 from, LivingEntity seer, List<LivingEntity> done) {
        LivingEntity best = null;
        for (LivingEntity e : Casts.near(p, from, ShowTuning.BANK_REACH))
            if (!done.contains(e) && FightStates.has(e, FightState.MARKED) && seer.hasLineOfSight(e)
                    && (best == null || e.distanceToSqr(from) < best.distanceToSqr(from)))
                best = e;
        return best;
    }

    /** What the shield does to a shot of {@code shooter}'s, or null when none is waited on: asked by {@link CoinShot#resolve}. */
    public static CoinShot.Result turn(ServerLevel level, LivingEntity shooter) {
        Bank b = BANKS.get(shooter.getUUID());
        if (b == null || b.first != null || b.p != shooter || b.p.level() != level || level.getGameTime() > b.until)
            return null;
        LivingEntity t = next(b.p, b.p.getEyePosition(), b.p, List.of());
        if (t == null)
            return null;
        b.first = t;
        Vec3 at = shield(b.p);
        CastFx.sound(level, at, SoundEvents.SHIELD_BLOCK, 1f, 1.6f);
        return new CoinShot.Result(at, t.getBoundingBox().getCenter().subtract(at).normalize(), 1f);
    }

    /** What the turned shot does to its first body is gathered over that tick and then sent on. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (BANKS.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer p))
            return;
        Bank b = BANKS.get(p.getUUID());
        if (b == null || b.first != event.getEntity())
            return;
        boolean fresh = b.damage == 0f;
        b.damage += event.getOriginalDamage();
        if (fresh)
            Casts.later(p, 1, () -> {
                BANKS.remove(p.getUUID(), b);
                StateMoves.land(p, SkillKey.BANK_SHOT, b.first);
                hop(p, new ArrayList<>(List.of(b.first)), b.damage);
                Feedback.LOGGER.info("[bank_shot] {} banks {}", p.getScoreboardName(), b.damage);
            });
    }

    private static void hop(ServerPlayer p, List<LivingEntity> done, float damage) {
        if (done.size() >= ShowTuning.BANK_BODIES)
            return;
        LivingEntity from = done.get(done.size() - 1);
        Vec3 at = from.getBoundingBox().getCenter();
        LivingEntity t = next(p, at, from, done);
        if (t == null)
            return;
        done.add(t);
        Casts.later(p, ShowTuning.BANK_HOP, () -> {
            if (!t.isAlive() || t.level() != p.level())
                return;
            Vec3 to = t.getBoundingBox().getCenter();
            CastFx.streak(p.serverLevel(), at, to, CastFx.GOLD, 0.05f, 6);
            CastFx.sound(p.serverLevel(), to, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.2f + 0.2f * done.size());
            Casts.commit(p, t, damage);
            StateMoves.land(p, SkillKey.BANK_SHOT, t);
            hop(p, done, damage);
        });
    }

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        if (!BANKS.isEmpty())
            BANKS.values().removeIf(b -> b.p.isRemoved() || b.p.level().getGameTime() > b.until + 20);
    }

    @SubscribeEvent
    public static void onStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        BANKS.clear();
    }
}
