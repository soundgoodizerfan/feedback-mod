// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The bank on a mark: a share of what a fighter deals the body they marked, kept until Exploit cashes it, Execute kills with it, or the mark is lost and it
 * with it. One body at a time holds a bank (two with Double Booked); others may be marked without one. Weak Point, Let It Ride and Pass It On live here too.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MarkBank {

    private static final class Bank {
        /** What it is worth, and what was put in. */
        float amount, put;
        /** The weak spot: its height as a share of the body's, and its bearing from the way the body faces, in degrees. */
        float height, bearing;
    }

    /** Owner, then marked body, oldest first. */
    private static final Map<UUID, LinkedHashMap<UUID, Bank>> BANKS = new HashMap<>();
    /** The bank an Exploit landing now cashes, and on whom. */
    private static LivingEntity cashOn;
    private static float cash;
    /** What an Execute landing now takes from the bank, and on whom. */
    private static UUID pricedBy;
    private static LivingEntity pricedOn;
    private static float price;

    private MarkBank() {
    }

    private static Bank of(ServerPlayer p, LivingEntity t) {
        var mine = BANKS.get(p.getUUID());
        return mine == null || !Weakness.marked(p, t.getUUID()) ? null : mine.get(t.getUUID());
    }

    /**
     * {@code p} has just marked {@code t}, whose mark was {@code live} already or not. A deliberate mark takes the oldest bank's place if there is no room; any
     * other goes without.
     */
    public static void open(ServerPlayer p, LivingEntity t, boolean live, boolean deliberate) {
        var mine = BANKS.computeIfAbsent(p.getUUID(), k -> new LinkedHashMap<>());
        if (live && mine.containsKey(t.getUUID()))
            return;
        mine.keySet().removeIf(id -> id.equals(t.getUUID()) || !Weakness.marked(p, id));
        int room = Skills.unlocked(p, SkillKey.DOUBLE_BOOKED) ? 2 : 1;
        if (mine.size() >= room && !deliberate)
            return;
        while (mine.size() >= room)
            mine.remove(mine.keySet().iterator().next());
        Bank b = new Bank();
        Vec3 to = p.position().subtract(t.position());
        float facing = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG); // the side {@code p} sees it from
        b.bearing = Mth.wrapDegrees(facing - t.yBodyRot + (p.getRandom().nextFloat() - 0.5f) * 90f);
        b.height = 0.3f + 0.55f * p.getRandom().nextFloat();
        mine.put(t.getUUID(), b);
    }

    /** What {@code p} has banked on {@code t}. */
    public static float amount(ServerPlayer p, LivingEntity t) {
        Bank b = of(p, t);
        return b == null ? 0f : b.amount;
    }

    /** Whether {@code t} holds one of {@code p}'s banks. */
    public static boolean holds(ServerPlayer p, LivingEntity t) {
        return of(p, t) != null;
    }

    /** The weak spot {@code p} sees on {@code t}, as height and bearing, or null without the skill. */
    public static float[] spot(ServerPlayer p, LivingEntity t) {
        Bank b = of(p, t);
        return b == null || !Skills.unlocked(p, SkillKey.WEAK_POINT) ? null : new float[] {b.height, b.bearing};
    }

    /** Where a spot is on a body {@code width} wide and {@code tall} high, standing at {@code feet} and facing {@code yaw}. Both sides ask this. */
    public static Vec3 at(Vec3 feet, float yaw, double width, double tall, float height, float bearing) {
        float a = (yaw + bearing) * Mth.DEG_TO_RAD;
        return feet.add(-Mth.sin(a) * width / 2, height * tall, Mth.cos(a) * width / 2);
    }

    /** Whether the blow {@code p} just landed on {@code t} went to its weak spot: the line of the shot or of the look passes it, on the side it is on. */
    private static boolean weak(ServerPlayer p, LivingEntity t, Bank b, net.minecraft.world.entity.Entity direct) {
        if (!Skills.unlocked(p, SkillKey.WEAK_POINT))
            return false;
        Vec3 spot = at(t.position(), t.yBodyRot, t.getBbWidth(), t.getBbHeight(), b.height, b.bearing), from = p.getEyePosition(), way = p.getLookAngle();
        if (direct instanceof Projectile shot && shot.getDeltaMovement().lengthSqr() > 1e-4) {
            way = shot.getDeltaMovement().normalize();
            from = shot.position().subtract(way.scale(2));
        }
        Vec3 to = spot.subtract(from), centre = t.position().add(0, spot.y - t.getY(), 0);
        double along = to.dot(way);
        return along > 0 && spot.subtract(centre).dot(from.subtract(centre)) > 0
                && to.subtract(way.scale(along)).length() <= FinisherTuning.WEAK_RADIUS + t.getBbWidth() * FinisherTuning.WEAK_PER_WIDTH;
    }

    private static void put(ServerPlayer p, Bank b, float amount) {
        b.amount += amount;
        b.put += amount;
    }

    /** What {@code p} caused {@code t} to suffer by someone else's hand goes in the bank too. */
    static void credit(ServerPlayer p, LivingEntity t, float amount) {
        Bank b = of(p, t);
        if (b != null)
            put(p, b, amount);
    }

    /** Exploit is landing on {@code t}: the whole bank comes out with the blow. */
    public static void cash(ServerPlayer p, LivingEntity t) {
        cashOn = t;
        cash = amount(p, t);
        close(p, t);
    }

    /** A new blow is being judged: nothing is owed from one that never landed. */
    public static void clearCash() {
        cashOn = null;
        cash = 0f;
    }

    /** What killing {@code t} takes out of {@code by}'s bank on it, while an Execute is landing; null for nobody. A body that lives through it costs nothing. */
    static void price(ServerPlayer by, LivingEntity t, float amount) {
        pricedBy = by == null ? null : by.getUUID();
        pricedOn = t;
        price = amount;
    }

    private static void close(ServerPlayer p, LivingEntity t) {
        var mine = BANKS.get(p.getUUID());
        if (mine != null)
            mine.remove(t.getUUID());
    }

    /** The bank was filled by damage that armour had already had its share of, so it is paid out past armour. */
    @SubscribeEvent
    public static void onCash(LivingDamageEvent.Pre event) {
        if (cashOn != event.getEntity() || cash <= 0f || event.getNewDamage() <= 0f)
            return;
        event.setNewDamage(event.getNewDamage() + cash);
        clearCash();
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity t = event.getEntity();
        if (BANKS.isEmpty() || event.getNewDamage() <= 0f || t.getHealth() <= 0f // the blow that kills banks nothing
                || !(event.getSource().getEntity() instanceof ServerPlayer p) || p == t)
            return;
        Bank b = of(p, t);
        if (b == null)
            return;
        boolean weak = weak(p, t, b, event.getSource().getDirectEntity());
        put(p, b, event.getNewDamage() * (FinisherTuning.BANK + Stats.of(p, Stat.BANK_SHARE)) * (weak ? FinisherTuning.WEAK_BANK : 1f));
        if (weak)
            CastFx.shards(p.serverLevel(), at(t.position(), t.yBodyRot, t.getBbWidth(), t.getBbHeight(), b.height, b.bearing), CastFx.GOLD, 0.6f, 5);
    }

    /** Let It Ride. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (BANKS.isEmpty() || event.getEntity().tickCount % 20 != 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        var mine = BANKS.get(p.getUUID());
        if (mine == null)
            return;
        mine.keySet().removeIf(id -> !Weakness.marked(p, id));
        if (mine.isEmpty())
            BANKS.remove(p.getUUID());
        else if (Skills.unlocked(p, SkillKey.LET_IT_RIDE))
            for (Bank b : mine.values())
                b.amount = Math.max(b.amount, Math.min(b.put * FinisherTuning.RIDE_MAX, b.amount + b.put * FinisherTuning.RIDE));
    }

    /** Pass It On: a marked body died with something still banked on it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (BANKS.isEmpty() || !(dead.level() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        for (UUID id : new ArrayList<>(BANKS.keySet())) {
            Bank b = BANKS.get(id).remove(dead.getUUID());
            if (b == null || !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || p == dead || !p.isAlive() || !Weakness.marked(p, dead.getUUID()))
                continue;
            float left = Math.max(0f, b.amount - (dead == pricedOn && id.equals(pricedBy) ? price : 0f)) * FinisherTuning.PASS_SHARE;
            if (left < 0.5f || !Skills.unlocked(p, SkillKey.PASS_IT_ON))
                continue;
            List<LivingEntity> near = Casts.near(p, dead.position(), FinisherTuning.PASS_REACH);
            near.removeIf(e -> e == dead || !(e instanceof Enemy || e instanceof Player || e instanceof Mob m && m.getTarget() == p || Weakness.marked(p, e.getUUID())));
            LivingEntity next = null;
            for (LivingEntity e : near)
                if (next == null || e.distanceToSqr(dead) < next.distanceToSqr(dead))
                    next = e;
            if (next == null)
                continue;
            Weakness.passMark(p, next);
            credit(p, next, left);
            CastFx.streak(level, dead.getBoundingBox().getCenter(), next.getBoundingBox().getCenter(), CastFx.GOLD, 0.05f, 10);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BANKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BANKS.clear();
        clearCash();
        price(null, null, 0f);
    }
}
