// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Forget and Mark: attention slides off the part, or sticks to it. {@code mark} and {@code mark_attacker}: the target or the
 * striker glows, and the next blow on it from anyone does extra; {@code mark_wielder}: whoever holds or wears it stays marked, and
 * hostile mobs near turn on them. {@code forget} and {@code forget_attacker}: the creature loses track of its foe; {@code forget_wielder}: monsters
 * notice the holder only from close by (both in {@link BaitKinds}, which holds what a creature minds). Mark state lives on the target's persistent data.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MarkKinds {

    /** Ticks a mark lasts. [OPEN] until played. */
    private static final int MARK_TICKS = 200;
    /** Extra damage share the next blow does, per level, and the most that can be. [OPEN] until played. */
    private static final float MARK_BONUS_PER_LEVEL = 0.15f, MARK_BONUS_CAP = 0.6f;
    /** Taunt: blocks around the wearer mobs are pulled from, base and per level; and ticks between pulls. [OPEN] until played. */
    private static final double TAUNT_RADIUS_BASE = 4.0, TAUNT_RADIUS_PER_LEVEL = 2.0, TAUNT_RADIUS_CAP = 14.0;
    private static final int TAUNT_PERIOD = 20;

    private static final String UNTIL = "feedback_mark_until", SET = "feedback_mark_set", BONUS = "feedback_mark_bonus";

    private MarkKinds() {
    }

    public static void register() {
        onStrike("mark", (event, a) -> mark(event.getEntity(), a.level()));
        AttunementKinds.onStruck("mark_attacker", (attacker, a) -> mark(attacker, a.level()));
        onStrike("forget", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity foe)
                BaitKinds.forget(event.getEntity(), foe, a.level(), a.sure());
        });
        AttunementKinds.onAnswer("forget_attacker", (attacker, wearer, a) -> BaitKinds.forget(attacker, wearer, a.level(), a.sure()));
    }

    /** Turns the hostile mobs within a taunt's reach for {@code level} onto {@code p}. */
    private static void pull(net.minecraft.world.entity.player.Player p, int level) {
        double r = Math.min(TAUNT_RADIUS_CAP, TAUNT_RADIUS_BASE + TAUNT_RADIUS_PER_LEVEL * level) * io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaReach(p);
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().move(io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaCentre(p).subtract(p.position())).inflate(r),
                m -> m instanceof Enemy && m.getTarget() != p && m.canAttack(p)))
            m.setTarget(p);
    }

    /** Marks {@code victim}: it glows, and the next blow on it, from anyone, does extra. A machine's marking face does this to what stands near it. */
    public static void mark(LivingEntity victim, int level) {
        {
            CompoundTag data = victim.getPersistentData();
            long now = victim.level().getGameTime();
            // Several marking parts on one blow add up; a fresh blow replaces an old mark.
            float have = data.getLong(SET) == now ? data.getFloat(BONUS) : 0f;
            data.putLong(UNTIL, now + MARK_TICKS);
            data.putLong(SET, now);
            data.putFloat(BONUS, Math.min(MARK_BONUS_CAP, have + level * MARK_BONUS_PER_LEVEL));
            victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK_TICKS, 0, false, false));
        }
    }

    /** The next blow on a marked target, from anyone, does extra and spends the mark. */
    public static void onMarked(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide)
            return;
        CompoundTag data = victim.getPersistentData();
        if (!data.contains(UNTIL))
            return;
        long now = victim.level().getGameTime();
        if (now <= data.getLong(SET))
            return; // the marking blow itself
        float bonus = now <= data.getLong(UNTIL) ? data.getFloat(BONUS) : 0f;
        data.remove(UNTIL);
        data.remove(SET);
        data.remove(BONUS);
        if (bonus > 0f) {
            event.setAmount(event.getAmount() * (1f + bonus));
            victim.removeEffect(MobEffects.GLOWING);
        }
    }

    /** Whoever holds or wears a mark draws the hostile mobs in range. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % TAUNT_PERIOD != 0
                || p.isCreative() || p.isSpectator())
            return;
        int level = TideKinds.carried(p, "mark_wielder");
        if (level == 0)
            return;
        // The mark is the holder's own state: it stands again a moment after a blow has spent it.
        if (p.getPersistentData().getLong(UNTIL) <= p.level().getGameTime() + TAUNT_PERIOD)
            mark(p, level);
        pull(p, level);
    }
}
