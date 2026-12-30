// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.CastTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.cast.AfflictTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.RallyTuning;
import io.github.soundgoodizerfan.feedback.combat.gear.WornLoad;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Modifiers: which a fighter owns, which sit in the three sockets of {@link CastState}, and the rules they add outside the casts (what a pressed
 * cast key does with Wind-up, Reflex or Neighbours on is in {@link Casts}). {@link #equipped} only reads the socket; a node lost to a
 * respec empties its socket within a second (the sweep in {@link #onTick}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Modifiers {

    private static final ResourceLocation SLOW_ID = Feedback.id("footing");

    /** Stamina points banked since each Banked fighter's last cast. */
    private static final Transient<float[]> BANK = Transient.create();

    private Modifiers() {
    }

    @Nullable
    public static Modifier byId(String id) {
        for (Modifier m : Modifier.values())
            if (m.getSerializedName().equals(id))
                return m;
        return null;
    }

    /** Whether {@code p} has bought a node whose effect is {@code m}. */
    public static boolean owned(Player p, Modifier m) {
        SkillPools pools = SkillPools.of(p);
        for (Style s : Styles.get().styles())
            for (int n = pools.level(s); n > 0; n--)
                if (s.level(n).modifier().filter(m::equals).isPresent())
                    return true;
        return false;
    }

    /** Whether {@code m} sits in its socket. */
    public static boolean equipped(Player p, Modifier m) {
        return CastState.of(p).modifier(m.slot).equals(m.getSerializedName());
    }

    /** The client's equip request: {@code slot} is a {@link Modifier.Slot} ordinal, {@code id} empty to clear. */
    public static void equip(ServerPlayer p, int slot, String id) {
        if (slot < 0 || slot >= Modifier.Slot.values().length)
            return;
        Modifier m = byId(id);
        if (!id.isEmpty() && m == null)
            return;
        equip(p, Modifier.Slot.values()[slot], m);
    }

    /** Puts {@code m} (null: empty) in socket {@code slot}: it must be owned and fit the slot, and no fight may be on. @return whether the socket changed. */
    public static boolean equip(ServerPlayer p, Modifier.Slot slot, @Nullable Modifier m) {
        if (m != null && (m.slot != slot || !owned(p, m)))
            return false;
        String id = m == null ? "" : m.getSerializedName();
        CastState s = CastState.of(p);
        if (s.modifier(slot).equals(id))
            return false;
        if (Rearms.inFight(p)) {
            p.displayClientMessage(Component.translatable("message.feedback.modifier_fight"), true);
            return false;
        }
        CastState.set(p, s.withModifier(slot, id));
        refresh(p);
        return true;
    }

    /** What a socket changes on the body: the slower walk of Ironfoot or Low guard, and Mailed's bar. Run on equip, login and respawn. */
    private static void refresh(ServerPlayer p) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean on = equipped(p, Modifier.IRONFOOT) || equipped(p, Modifier.LOW_GUARD);
        if (on != speed.hasModifier(SLOW_ID)) {
            if (on)
                speed.addTransientModifier(new AttributeModifier(SLOW_ID, -CastTuning.FOOTING_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            else
                speed.removeModifier(SLOW_ID);
        }
        mail(p);
    }

    /** Whether the cast {@code move} carries its fighter and Ironfoot is on: it refuses to slot or fire. */
    public static boolean refuses(Player p, String move) {
        if (!equipped(p, Modifier.IRONFOOT))
            return false;
        for (Styles.Unlocker u : Styles.get().unlockers(move))
            if (u.skill().movesYou())
                return true;
        return false;
    }

    // --- Lifeline -----------------------------------------------------------------------------

    /** A shared heal must not be shared back. */
    private static boolean sharing;

    /** After everything that may stop or change the heal: what never arrives is not shared. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
    public static void onHeal(net.neoforged.neoforge.event.entity.living.LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.getHealth() < p.getMaxHealth())
            event.setAmount(lifeline(p, event.getAmount()));
    }

    /** What Lifeline leaves {@code p} of a heal of {@code amount}: more of it, half of which goes to the nearest hurt ally and is lost with none near. */
    private static float lifeline(ServerPlayer p, float amount) {
        if (sharing || amount <= 0f || !equipped(p, Modifier.LIFELINE))
            return amount;
        float share = amount * RallyTuning.LINE_POWER * RallyTuning.LINE_SHARE;
        LivingEntity ally = null;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RallyTuning.LINE_REACH),
                e -> e != p && e.isAlive() && e.getHealth() < e.getMaxHealth() && Allies.of(p, e)))
            if (ally == null || e.distanceToSqr(p) < ally.distanceToSqr(p))
                ally = e;
        if (ally != null) {
            sharing = true;
            try {
                ally.heal(share * (1 + Stats.of(p, Stat.HEALING_GIVEN)));
            } finally {
                sharing = false;
            }
        }
        return amount * RallyTuning.LINE_POWER - share;
    }

    // --- Banked -------------------------------------------------------------------------------

    /** Stamina points banked, for the blow multiplier. */
    private static float bank(ServerPlayer p) {
        float[] b = BANK.get(p.getUUID());
        return b == null ? 0f : b[0];
    }

    /** {@code regained} stamina came back to {@code p} (Stamina's regen calls this). */
    public static void regained(ServerPlayer p, float regained) {
        if (regained > 0f && equipped(p, Modifier.BANKED))
            addBank(p, regained);
    }

    private static void addBank(ServerPlayer p, float amount) {
        float[] b = BANK.computeIfAbsent(p.getUUID(), k -> new float[1]);
        b[0] = Math.min(Stamina.max(p), b[0] + amount);
    }

    /** A cast fired or a blow landed: the bank is spent. */
    public static void emptyBank(ServerPlayer p) {
        float[] b = BANK.get(p.getUUID());
        if (b != null)
            b[0] = 0f;
    }

    /** The share Banked adds to {@code p}'s next blow or cast: half the bank's part of the bar. */
    public static float bankShare(ServerPlayer p) {
        return equipped(p, Modifier.BANKED) ? bank(p) / Stamina.max(p) * CastTuning.BANK_POWER : 0f;
    }

    /** {@code DamageResolver} BLOW, attacker's multipliers: the cast's power, then what the sockets make of a blow, shot or cast of the player's own. */
    public static void onBlow(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getEntity() == p)
            return;
        float power = Casts.power(p);
        if (power != 1f)
            event.setAmount(event.getAmount() * power);
        boolean cast = Casts.acting(p), melee = cast || event.getSource().is(DamageTypes.PLAYER_ATTACK);
        if (cast)
            DamageResolver.add(event, Casts.bank(p)); // what was banked when it was pressed, for every beat of it
        else if (melee && equipped(p, Modifier.BANKED)) {
            DamageResolver.add(event, bankShare(p));
            emptyBank(p);
        }
        if (melee || DamageResolver.bullet() || event.getSource().getDirectEntity() instanceof Projectile) {
            if (equipped(p, Modifier.LOW_GUARD) && p.isCrouching())
                DamageResolver.add(event, CastTuning.LOW_GUARD_POWER);
            else if (equipped(p, Modifier.HIGH_GROUND))
                DamageResolver.add(event, Mth.clamp((float) (p.getY() - event.getEntity().getY()) * CastTuning.HEIGHT_POWER, -CastTuning.HEIGHT_MAX, CastTuning.HEIGHT_MAX));
            else if (equipped(p, Modifier.DRIFTER))
                DamageResolver.add(event, CastTuning.DRIFT_POWER * (2f * Math.min(1f, pace(p) / CastTuning.DRIFT_FULL) - 1f));
            if (!cast && equipped(p, Modifier.HANDS_OFF))
                DamageResolver.add(event, -AfflictTuning.HANDS_LOSS);
            if (equipped(p, Modifier.DUELIST))
                DamageResolver.add(event, duel(p, event.getEntity()) - 1f);
        }
    }

    // --- Drifter ------------------------------------------------------------------------------

    /** Where each Drifter was last tick (x, z) and how fast they have been going, blocks a tick, smoothed over the gaps between their packets. */
    private static final Transient<double[]> PACE = Transient.create();

    private static float pace(ServerPlayer p) {
        double[] at = PACE.get(p.getUUID());
        return at == null ? 0f : (float) at[2];
    }

    private static void step(ServerPlayer p) {
        double[] at = PACE.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getZ(), 0});
        double went = Math.min(1, Math.hypot(p.getX() - at[0], p.getZ() - at[1])); // a teleport is no run
        at[0] = p.getX();
        at[1] = p.getZ();
        at[2] += (went - at[2]) * 0.2;
    }

    // --- Duelist ------------------------------------------------------------------------------

    private record Met(int blows, long at) {
    }

    /** Per Duelist: how many blows running each body has had from them, and when the last was. */
    private static final Transient<Map<UUID, Met>> MET = Transient.create();

    /** The first blow on a fresh body is big, each after it weaker; a body left alone for a while is fresh again. All blows of one tick count as one. */
    private static float duel(ServerPlayer p, LivingEntity t) {
        long now = p.level().getGameTime();
        Map<UUID, Met> mine = MET.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        mine.values().removeIf(m -> now - m.at() > CastTuning.DUEL_FRESH_TICKS);
        Met m = mine.get(t.getUUID());
        int blows = m == null ? 0 : m.at() == now ? m.blows() : m.blows() + 1;
        mine.put(t.getUUID(), new Met(blows, now));
        return blows == 0 ? CastTuning.DUEL_FIRST : Math.max(CastTuning.DUEL_LEAST, 1f - blows * CastTuning.DUEL_DECAY);
    }

    // --- Mailed -------------------------------------------------------------------------------

    /** The stamina each Mailed fighter's armour adds to the bar, weighed once a second. */
    private static final Transient<Integer> MAIL = Transient.create();

    /** The stamina the armour on {@code p} adds to the bar: one a Mu, to a cap. Weighs every piece, so keep the answer. */
    public static int weighMail(Player p) {
        return equipped(p, Modifier.MAILED) ? Math.min(CastTuning.MAIL_MAX, Math.round(WornLoad.mass(p))) : 0;
    }

    /** {@link #weighMail} as of the last second. */
    public static int mailed(ServerPlayer p) {
        return MAIL.getOrDefault(p.getUUID(), 0);
    }

    private static void mail(ServerPlayer p) {
        int now = weighMail(p);
        if (now == mailed(p))
            return;
        MAIL.put(p.getUUID(), now);
        Stamina.clampToMax(p);
    }

    /** What the Flow socket makes of stamina coming back. */
    public static float regenFactor(ServerPlayer p) {
        return equipped(p, Modifier.MAILED) ? CastTuning.MAIL_REGEN : 1f;
    }

    // --- Reflex -------------------------------------------------------------------------------

    /** Per Reflex fighter: the tick their answer window closes, and the tick the next may open. */
    private static final Transient<long[]> ANSWER = Transient.create();

    /** {@code p} was struck or parried: with Reflex on, one cast may answer it. */
    public static void provoked(ServerPlayer p) {
        long now = p.level().getGameTime();
        long[] a = ANSWER.computeIfAbsent(p.getUUID(), k -> new long[2]);
        if (!equipped(p, Modifier.REFLEX) || now < a[1])
            return;
        a[0] = now + CastTuning.REFLEX_TICKS;
        a[1] = now + CastTuning.REFLEX_EVERY;
        p.playNotifySound(FSounds.CAST_LOCK.get(), SoundSource.PLAYERS, 0.6f, 1.6f);
    }

    /** Whether a Reflex cast may fire now. */
    public static boolean answering(ServerPlayer p) {
        long[] a = ANSWER.get(p.getUUID());
        return a != null && p.level().getGameTime() < a[0];
    }

    /** The answer was given: no other until the next blow. */
    public static void answered(ServerPlayer p) {
        long[] a = ANSWER.get(p.getUUID());
        if (a != null)
            a[0] = 0;
    }

    // --- Neighbours ---------------------------------------------------------------------------

    /** How long a timed rearm of {@code who} takes: longer with Neighbours, which readies casts its own way. */
    static int rearmTicks(LivingEntity who, int base) {
        float ticks = base * (1f - Stats.of(who, Stat.RECOVERY));
        return Math.round(who instanceof ServerPlayer p && equipped(p, Modifier.NEIGHBOURS) ? ticks * CastTuning.NEIGHBOUR_REARM : ticks);
    }

    /** {@code cast} fired and is spent: with Neighbours on, the next cast along the wheel is ready again. The last readies none, or a full wheel would never wait. */
    public static void readyNext(ServerPlayer p, String cast) {
        if (!equipped(p, Modifier.NEIGHBOURS))
            return;
        List<String> slots = CastState.of(p).slots();
        int at = slots.indexOf(cast);
        for (int i = at + 1; at >= 0 && i < slots.size(); i++) {
            String next = slots.get(i);
            if (!next.isEmpty()) {
                Rearms.clear(p, next);
                return;
            }
        }
    }

    // --- Fade, Cull ---------------------------------------------------------------------------

    private record Foe(LivingEntity body, long at) {
    }

    /** Per fighter: the body they last traded blows with up close (Fade), and the one they last struck (Cull). */
    private static final Transient<Foe> CLOSE = Transient.create(), STRUCK = Transient.create();

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0f || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity())
            return;
        LivingEntity hurt = event.getEntity();
        if (by instanceof ServerPlayer p) {
            if (equipped(p, Modifier.CULL))
                STRUCK.put(p.getUUID(), new Foe(hurt, p.level().getGameTime()));
            if (hurt instanceof Player || hurt instanceof Mob m && m.getTarget() == p) // backing off from a cow is no escape
                close(p, hurt);
        }
        if (hurt instanceof ServerPlayer p) {
            provoked(p);
            close(p, by);
        }
    }

    private static void close(ServerPlayer p, LivingEntity foe) {
        if (equipped(p, Modifier.FADE) && p.distanceTo(foe) <= CastTuning.FADE_NEAR)
            CLOSE.put(p.getUUID(), new Foe(foe, p.level().getGameTime()));
    }

    /** Once a second: Fade's and Cull's hand on the clocks. */
    private static void clocks(ServerPlayer p) {
        long now = p.level().getGameTime();
        if (equipped(p, Modifier.FADE)) {
            Foe f = CLOSE.get(p.getUUID());
            if (f != null && (!f.body().isAlive() || now - f.at() > CastTuning.FOE_TICKS))
                CLOSE.remove(p.getUUID());
            else if (f != null && p.distanceTo(f.body()) < CastTuning.FADE_FAR)
                Rearms.shift(p, CastTuning.CLOCK_SLOW);
            else if (f != null) {
                CLOSE.remove(p.getUUID());
                Rearms.clearAll(p);
                p.playNotifySound(FSounds.CAST_VEIL.get(), SoundSource.PLAYERS, 0.6f, 1.5f);
            }
        } else if (equipped(p, Modifier.CULL)) {
            Foe f = STRUCK.get(p.getUUID());
            if (f != null && (!f.body().isAlive() || now - f.at() > CastTuning.FOE_TICKS))
                STRUCK.remove(p.getUUID());
            else if (f != null)
                Rearms.shift(p, f.body().getHealth() < f.body().getMaxHealth() / 2 ? -CastTuning.CLOCK_FAST : CastTuning.CLOCK_SLOW);
        }
    }

    // --- Ironfoot -----------------------------------------------------------------------------

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && equipped(p, Modifier.IRONFOOT) && event.getStrength() < CastTuning.IRONFOOT_SHRUG_KNOCK)
            event.setCanceled(true);
    }

    /** Whether a stagger of {@code ticks} on {@code who} is shrugged off (CombatTicker asks). */
    public static boolean shrugs(net.minecraft.world.entity.LivingEntity who, int ticks) {
        return who instanceof ServerPlayer p && ticks < CastTuning.IRONFOOT_SHRUG_TICKS && equipped(p, Modifier.IRONFOOT);
    }

    // --- upkeep -------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (equipped(p, Modifier.DRIFTER))
            step(p);
        if (p.tickCount % 20 != 0)
            return;
        clocks(p);
        mail(p);
        Stats.refresh(p);
        CastState s = CastState.of(p);
        for (Modifier.Slot slot : Modifier.Slot.values()) {
            Modifier m = byId(s.modifier(slot));
            if (m != null && !owned(p, m)) { // a respec took the level: the socket empties, fight or not
                s = s.withModifier(slot, "");
                CastState.set(p, s);
                refresh(p);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            refresh(p);
            Stats.refresh(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        refresh(p);
        Stats.refresh(p);
        if (!event.isEndConquered())
            p.setHealth(p.getMaxHealth());
    }
}
