// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.MarkBank;
import io.github.soundgoodizerfan.feedback.combat.cast.Tell;
import io.github.soundgoodizerfan.feedback.combat.cast.StateMoves;
import io.github.soundgoodizerfan.feedback.combat.cast.SteamBurst;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.EventTrigger;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.net.SizeUpPayload;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What a target gives away, and the Finisher skills that read it, whatever the weapon: Size up shows it, Opening adds a share to every blow for each
 * {@link Setup} on the target, Exploit spends the mark on one huge blow. A setup that has been spent does not count.
 * STAND-IN figures, to tune in play.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Weakness {

    /** A thing a target gives away and the share it adds to a blow, in bit order for {@link SizeUpPayload}. */
    public enum Setup {
        FACING_AWAY(0.25f), UNAWARE(0.25f), BURNING(0.2f), WET(0.1f), STAGGERED(0.3f), BLINDED(0.2f), NEARLY_DEAD(0.2f), PINNED(0.2f), MARKED(0.1f);

        final float share;

        Setup(float share) {
            this.share = share;
        }

        public boolean in(int mask) {
            return (mask >> ordinal() & 1) != 0;
        }
    }

    private static final Setup[] SETUPS = Setup.values();

    private static final int READ_TICKS = 300, ARMED_TICKS = 60, SOAK_TICKS = 200;
    private static final double REACH = 24, HUD_RANGE = 64;
    /** Shares: the most Opening adds, and Exploit's own; and the health share that is nearly dead. */
    private static final float OPENING_CAP = 0.8f, EXPLOIT = 1.5f, WOUNDED = 0.3f;
    /** STAND-INS: the part of Exploit's share any weapon gets, and what a perfectly precise one adds. A plain sword, at half, gets it all. */
    private static final float EXACT_LEAST = 0.75f, EXACT_MORE = 0.5f;
    /** Hardness stand-ins: an unknown weapon, a bare hand, and a vanilla piece's hardness per point of defence. */
    private static final float WEAPON_DEFAULT = 4.5f, WEAPON_BARE = 1f, PIECE_PER_DEFENCE = 0.75f;

    /** An Exploit waiting for its hit: {@code share} is what it adds, by the power it was cast at. */
    private record Armed(UUID target, long until, float share) {
    }

    private static final Map<UUID, Map<UUID, Long>> READ = new HashMap<>();
    private static final Set<UUID> SENT = new HashSet<>();
    private static final Transient<Armed> ARMED = Transient.create();
    /** Bodies soaked by a water bottle, and the tick they are dry. */
    private static final Transient<Long> SOAKED = Transient.create();
    /** The blow resolving now: its victim, the share it gained for coming from behind, and what that comes to as a multiplier. */
    private static UUID behindVictim;
    private static float unseen, behind = 1f;

    private Weakness() {
    }

    // --- what a target gives away ------------------------------------------------------------

    /** Whether {@code t} has not noticed anyone: asleep, or a mob with nothing targeted. */
    public static boolean unaware(LivingEntity t) {
        return t.isSleeping() || t instanceof Mob m && m.getTarget() == null;
    }

    /** Whether {@code t} faces away from {@code p}. */
    public static boolean backTurned(ServerPlayer p, LivingEntity t) {
        return t.getLookAngle().dot(p.position().subtract(t.position())) < 0;
    }

    /** Wets {@code t} for a while and puts it out. */
    public static void soak(LivingEntity t) {
        SOAKED.put(t.getUUID(), t.level().getGameTime() + SOAK_TICKS);
        t.clearFire();
    }

    /** The water a bottle left on {@code t} is gone. */
    public static void dry(LivingEntity t) {
        SOAKED.remove(t.getUUID());
    }

    /** Whether {@code t} has little health left. */
    public static boolean nearlyDead(LivingEntity t) {
        return t.getHealth() < t.getMaxHealth() * WOUNDED;
    }

    public static boolean wet(LivingEntity t) {
        return t.isInWaterOrRain() || SOAKED.size() > 0 && SOAKED.getOrDefault(t.getUUID(), 0L) > t.level().getGameTime();
    }

    /** The setups on {@code t} for {@code p} right now, as a bit set. */
    private static int setups(ServerPlayer p, LivingEntity t) {
        int mask = 0;
        for (Setup s : SETUPS)
            if (switch (s) {
                case FACING_AWAY -> backTurned(p, t);
                case UNAWARE -> FightStates.has(t, FightState.UNAWARE);
                case BURNING -> FightStates.has(t, FightState.HOT);
                case WET -> wet(t);
                case STAGGERED -> FightStates.has(t, FightState.STAGGERED);
                case BLINDED -> t.hasEffect(MobEffects.BLINDNESS);
                case NEARLY_DEAD -> nearlyDead(t);
                case PINNED -> FightStates.has(t, FightState.PINNED);
                case MARKED -> FightStates.has(t, FightState.MARKED);
            })
                mask |= 1 << s.ordinal();
        return mask;
    }

    private static float share(int mask) {
        float sum = 0f;
        for (Setup s : SETUPS)
            if (s.in(mask))
                sum += s.share;
        return sum;
    }

    /** What the blow landing on {@code victim} now was multiplied by for coming from behind or unseen (1 for none): a collar gives a share of it back. */
    public static float behind(LivingEntity victim) {
        return victim.getUUID().equals(behindVictim) ? behind : 1f;
    }

    /** {@code DamageResolver} has added up every {@code bonus} share of the blow: now the part from behind can be told from the rest. */
    public static void settle(float bonus) {
        if (behindVictim != null)
            behind = (1f + bonus) / (1f + bonus - unseen);
    }

    // --- the wrong tool ------------------------------------------------------------------------

    private static float pieceHardness(ItemStack piece, EquipmentSlot slot) {
        ModularFigures f = ModularStacks.figures(piece);
        if (f != null && f.get(ModularFigures.Fig.HARDNESS) > 0f)
            return f.get(ModularFigures.Fig.HARDNESS);
        float[] defence = {0f};
        piece.forEachModifier(slot, (attr, mod) -> {
            if (attr.equals(Attributes.ARMOR))
                defence[0] += (float) mod.amount();
        });
        return defence[0] * PIECE_PER_DEFENCE;
    }

    /** Whether what {@code p} holds is softer than the mean of the armour {@code t} wears. */
    private static boolean wrongTool(ServerPlayer p, LivingEntity t) {
        float sum = 0;
        int n = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack piece = slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR ? t.getItemBySlot(slot) : ItemStack.EMPTY;
            if (!piece.isEmpty()) {
                sum += pieceHardness(piece, slot);
                n++;
            }
        }
        if (n == 0)
            return false;
        ItemStack held = p.getMainHandItem();
        ModularFigures f = ModularStacks.figures(held);
        float mine = held.isEmpty() ? WEAPON_BARE : f != null && f.get(ModularFigures.Fig.HARDNESS) > 0f ? f.get(ModularFigures.Fig.HARDNESS) : WEAPON_DEFAULT;
        return mine < sum / n;
    }

    // --- casts -----------------------------------------------------------------------------------

    /** The nearest living thing under {@code p}'s crosshair, in sight. */
    public static LivingEntity look(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double bestD = REACH * REACH;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(REACH), e -> e != p && e.isAlive())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.lengthSqr();
            if (d < bestD && to.normalize().dot(look) > 0.97 && p.hasLineOfSight(e)) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    /** Size up: read the creature under the crosshair and say what it gives away. */
    public static boolean sizeUp(ServerPlayer p) {
        LivingEntity t = look(p);
        if (t == null)
            return false;
        int ticks = Math.round((READ_TICKS + Stats.of(p, Stat.MARK_TIME)) * Casts.power(p));
        mark(p, t, ticks, true);
        EventTrigger.fire(p, "progress/combat/size_up");
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8f, 1.3f);
        level.sendParticles(ParticleTypes.ENCHANT, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 14, 0.3, 0.4, 0.3, 0.6);
        return true;
    }

    /** The mark a coin's rebound leaves on the body it was sent to: as long as Size Up's. */
    public static void coinMark(ServerPlayer p, LivingEntity t) {
        mark(p, t, Math.round(READ_TICKS + Stats.of(p, Stat.MARK_TIME)), false);
    }

    /** The mark a bank takes with it to the next body (Pass It On). */
    public static void passMark(ServerPlayer p, LivingEntity t) {
        mark(p, t, Math.round(READ_TICKS + Stats.of(p, Stat.MARK_TIME)), false);
    }

    /** Whether the body {@code id} carries a mark of {@code p}'s own. */
    public static boolean marked(ServerPlayer p, UUID id) {
        Map<UUID, Long> mine = READ.get(p.getUUID());
        Long until = mine == null ? null : mine.get(id);
        return until != null && until > p.level().getGameTime();
    }

    private static void mark(ServerPlayer p, LivingEntity t, int ticks, boolean deliberate) {
        boolean live = marked(p, t.getUUID());
        READ.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(t.getUUID(), p.level().getGameTime() + ticks);
        FightStates.put(t, FightState.MARKED, ticks, p);
        MarkBank.open(p, t, live, deliberate);
        push(p);
    }

    /** Exploit: the next hit within three seconds on the marked creature under the crosshair spends the mark and lands far harder. */
    public static boolean exploit(ServerPlayer p) {
        LivingEntity t = look(p);
        if (t == null || !StateMoves.ready(p, SkillKey.EXPLOIT, t))
            return false;
        ARMED.put(p.getUUID(), new Armed(t.getUUID(), p.level().getGameTime() + ARMED_TICKS, EXPLOIT * Casts.power(p)));
        p.serverLevel().playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.7f, 1.6f);
        push(p);
        return true;
    }

    /** Tell {@code p}'s HUD every creature still read, nearest first, eight at most; an empty list once when the last is gone. */
    private static void push(ServerPlayer p) {
        Map<UUID, Long> mine = READ.get(p.getUUID());
        long now = p.level().getGameTime();
        List<LivingEntity> live = new ArrayList<>();
        if (mine != null) {
            mine.values().removeIf(u -> u <= now);
            for (UUID id : mine.keySet())
                if (p.serverLevel().getEntity(id) instanceof LivingEntity t && t.isAlive() && t.distanceTo(p) <= HUD_RANGE)
                    live.add(t);
            if (mine.isEmpty())
                READ.remove(p.getUUID());
        }
        if (live.isEmpty() && !SENT.remove(p.getUUID()))
            return;
        live.sort(Comparator.comparingDouble(t -> t.distanceToSqr(p)));
        Armed armed = ARMED.get(p.getUUID());
        List<SizeUpPayload.Entry> out = new ArrayList<>();
        boolean tells = Skills.unlocked(p, SkillKey.TELL);
        for (LivingEntity t : live.subList(0, Math.min(8, live.size()))) {
            float[] spot = MarkBank.spot(p, t);
            out.add(new SizeUpPayload.Entry(t.getId(), (int) Math.max(0, mine.get(t.getUUID()) - now), setups(p, t),
                    armed != null && armed.until() > now && armed.target().equals(t.getUUID()),
                    MarkBank.holds(p, t) ? MarkBank.amount(p, t) : -1f, spot == null ? -1f : spot[0], spot == null ? 0f : spot[1], tells && Tell.striking(t)));
        }
        if (!out.isEmpty())
            SENT.add(p.getUUID());
        SizeUpPayload.send(p, out);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && (READ.containsKey(p.getUUID()) || SENT.contains(p.getUUID()))
                && (p.tickCount % 5 == 0 || p.tickCount % 2 == 0 && Skills.unlocked(p, SkillKey.TELL))) // a warning is no use late
            push(p);
    }

    @SubscribeEvent
    static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        READ.remove(event.getEntity().getUUID());
        SENT.remove(event.getEntity().getUUID());
    }

    // --- riders ----------------------------------------------------------------------------------------

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity t = event.getEntity();
        behindVictim = null;
        MarkBank.clearCash();
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || p == t
                || event.getSource().getDirectEntity() != p && !(event.getSource().getDirectEntity() instanceof Projectile))
            return;
        if (wrongTool(p, t))
            EventTrigger.fire(p, "progress/combat/wrong_tool");
        Armed armed = ARMED.get(p.getUUID());
        boolean exploit = armed != null && !io.github.soundgoodizerfan.feedback.combat.cast.Finishers.striking() && armed.until() > p.level().getGameTime() && armed.target().equals(t.getUUID());
        boolean opening = Skills.unlocked(p, SkillKey.OPENING);
        SteamBurst.struck(p, t);
        float bonus = exploit ? armed.share() * (EXACT_LEAST + EXACT_MORE * precision(p, event.getSource())) : 0f;
        if (FightStates.has(t, FightState.MARKED))
            bonus += Stats.of(p, Stat.MARKED_DAMAGE);
        if (opening) {
            int mask = setups(p, t);
            float sum = share(mask), capped = Math.min(OPENING_CAP, sum);
            bonus += capped;
            float hidden = share(mask & (1 << Setup.FACING_AWAY.ordinal() | 1 << Setup.UNAWARE.ordinal()));
            if (hidden > 0f) {
                behindVictim = t.getUUID();
                unseen = hidden * capped / sum;
            }
        }
        if (exploit)
            spendMark(p, t);
        io.github.soundgoodizerfan.feedback.combat.DamageResolver.add(event, bonus);
    }

    /** How exact the weapon that dealt {@code source} is: the one thrown or shot, else that of the hand that struck. One without figures is as a plain sword. */
    private static float precision(ServerPlayer p, DamageSource source) {
        ItemStack sent = source.getDirectEntity() instanceof Projectile shot ? shot.getWeaponItem() : null;
        WeaponProfile w = sent != null && !sent.isEmpty() ? WeaponProfile.of(sent)
                : StrikeSource.hand(source) == InteractionHand.OFF_HAND && !Stances.bare(p) ? WeaponProfile.of(p.getOffhandItem()) : WeaponProfile.of(p);
        return w == WeaponProfile.NONE ? 0.5f : w.precision();
    }

    /** Exploit lands: the mark is used up, and nothing else. */
    private static void spendMark(ServerPlayer p, LivingEntity t) {
        ARMED.remove(p.getUUID());
        MarkBank.cash(p, t);
        StateMoves.land(p, SkillKey.EXPLOIT, t);
        Map<UUID, Long> mine = READ.get(p.getUUID());
        if (mine != null)
            mine.remove(t.getUUID());
        EventTrigger.fire(p, "progress/combat/exploit");
        p.serverLevel().sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 18, 0.3, 0.4, 0.3, 0.5);
    }
}
