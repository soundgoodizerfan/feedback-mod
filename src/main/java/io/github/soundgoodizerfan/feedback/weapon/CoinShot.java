// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.minecraft.world.entity.projectile.AbstractArrow;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The coin shot (skill {@code coin_flip}, spec 14.6a): the skill is the move, the coin is the stock.
 * A flip spends one coin (any item whose material form is {@code coin}, never an item id) and puts a
 * virtual one in the air on a computed arc; there is no coin entity. A bullet, arrow or thrown weapon of the flipper's that is swept
 * past the arc's point in the coin's few ticks of flight strikes it, and what the coin does is the metal's:
 * <ul>
 * <li>A coin softer than the round is punched through and flattened; the round goes on, a little slower.</li>
 * <li>A harder coin rebounds it. It keeps more of its momentum the lighter the coin (density over the round's
 * mass), and the rebound is aimed at another coin in the air, else the nearest marked body in range with a
 * clear line, else the nearest body.</li>
 * </ul>
 * A coin not struck falls back into the flipper's hands. The key can be pressed twice, the second
 * press while the first coin is still in the air. Flipping is spent until the flipper lands a blow
 * (rearm {@code strike}), so the shot is a move inside a fight and not a gun mode.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class CoinShot {

    /** {@code hang} stretches the arc in time (the flip's {@link Casts#power}): the same height, reached and left slower. */
    private record Coin(int id, int rgb, UUID owner, Vec3 origin, long born, float hang, float hardness, float massMu, ItemStack stack) {
        Vec3 at(long now) {
            double t = (now - born) / hang;
            return origin.add(0, GunFuTuning.COIN_UP * t - 0.5 * GunFuTuning.COIN_GRAVITY * t * t, 0);
        }
    }

    /** What a struck coin did to the round: where, which way it goes (null: unchanged), and the share of speed it keeps. */
    public record Result(Vec3 point, Vec3 direction, float keep) {
    }

    private static final Map<UUID, List<Coin>> COINS = new HashMap<>();
    private static int NEXT_ID = 1;

    private CoinShot() {
    }

    /** Whether a flip now would be the second press of a pair: one coin is up. */
    public static boolean followUp(ServerPlayer p) {
        List<Coin> up = COINS.get(p.getUUID());
        return up != null && up.size() == 1;
    }

    /**
     * A parry press: any of the parrier's coins within reach
     * and in front is knocked back up from where it hangs, its arc and its few ticks of flight starting over.
     */
    public static void punch(ServerPlayer p) {
        List<Coin> up = COINS.get(p.getUUID());
        if (up == null)
            return;
        long now = p.level().getGameTime();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (int i = 0; i < up.size(); i++) {
            Coin c = up.get(i);
            Vec3 to = c.at(now).subtract(eye);
            if (to.length() > 3.5 || to.normalize().dot(look) < 0.3)
                continue;
            up.set(i, new Coin(c.id(), c.rgb(), c.owner(), c.at(now), now, c.hang(), c.hardness(), c.massMu(), c.stack()));
            ServerLevel level = p.serverLevel();
            Vec3 at = c.at(now);
            io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.send(level, c.id(), false, at, now, c.hang(), c.rgb());
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.3);
            cue(level, at, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1f, 1.8f);
        }
    }

    /** Any of {@code p}'s coins hanging within {@code radius} of {@code point} (a whip's spear passing) is knocked back up from where it is, its arc starting over. */
    public static void touch(ServerPlayer p, Vec3 point, double radius) {
        List<Coin> up = COINS.get(p.getUUID());
        if (up == null)
            return;
        long now = p.level().getGameTime();
        for (int i = 0; i < up.size(); i++) {
            Coin c = up.get(i);
            if (c.at(now).distanceTo(point) > radius)
                continue;
            up.set(i, new Coin(c.id(), c.rgb(), c.owner(), c.at(now), now, c.hang(), c.hardness(), c.massMu(), c.stack()));
            ServerLevel level = p.serverLevel();
            Vec3 at = c.at(now);
            io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.send(level, c.id(), false, at, now, c.hang(), c.rgb());
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.3);
            cue(level, at, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1f, 1.8f);
        }
    }

    /** A coin taken out of a pack: one of the stack, its metal, and the colour it is drawn in. */
    public record Taken(ItemStack stack, Material material, int rgb) {
    }

    /** Takes the first coin of a metal {@code wanted} takes from {@code p}'s pack: any item whose material form is {@code coin}. Null with none. */
    public static Taken take(ServerPlayer p, java.util.function.Predicate<Material> wanted) {
        var materials = MaterialTable.get().materials();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            var found = stack.isEmpty() ? java.util.Optional.<Material.Located>empty() : Material.find(materials, stack);
            if (found.isEmpty() || !found.get().form().equals("coin") || !wanted.test(found.get().material()))
                continue;
            ItemStack one = stack.copyWithCount(1);
            stack.shrink(1);
            return new Taken(one, found.get().material(), 0xFF000000 | io.github.soundgoodizerfan.feedback.modular.type.MaterialColors.of(found.get().id()));
        }
        return null;
    }

    /**
     * A flip press: needs the skill and a coin to hand; the rearm is the caller's. Two coins at most are up at a time
     * (the second press, while the first is still in the air).
     */
    public static boolean flip(ServerPlayer p) {
        List<Coin> up = COINS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        boolean ok = !p.isSpectator() && Skills.unlocked(p, SkillKey.COIN_FLIP) && (up.isEmpty() || followUp(p));
        Taken taken = ok ? take(p, any -> true) : null;
        if (taken != null) {
            Material m = taken.material();
            ItemStack one = taken.stack();
            Vec3 look = p.getLookAngle().multiply(1, 0, 1);
            Vec3 fwd = look.lengthSqr() < 1e-6 ? Vec3.ZERO : look.normalize();
            Vec3 right = fwd.cross(new Vec3(0, 1, 0));
            // The second coin goes up beside the first and a little higher, so one can be shot into the other.
            Vec3 origin = p.getEyePosition().add(fwd.scale(0.6)).add(0, -0.3 + 0.3 * up.size(), 0).add(right.scale(0.35 * up.size()));
            int rgb = taken.rgb();
            Coin made = new Coin(NEXT_ID++, rgb, p.getUUID(), origin, p.level().getGameTime(), Casts.power(p), m.hardness().value(),
                    m.density().muPerMb() * GunFuTuning.COIN_MB, one);
            up.add(made);
            io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.send(p.serverLevel(), made.id(), false, origin, made.born(), made.hang(), rgb);
            CombatCues.everyone(p, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, up.size() == 1 ? 1.9f : 2f);
            return true;
        }
        if (up.isEmpty())
            COINS.remove(p.getUUID());
        return false;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (COINS.isEmpty())
            return;
        COINS.entrySet().removeIf(entry -> {
            ServerPlayer p = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (p == null)
                return true;
            ServerLevel level = p.serverLevel();
            long now = level.getGameTime();
            entry.getValue().removeIf(c -> {
                if (now - c.born() > GunFuTuning.COIN_TICKS * c.hang()) {
                    GunAmmo.give(p, c.stack()); // not struck: it falls back into the hand
                    io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.send(level, c.id(), true, c.at(now), c.born(), c.hang(), c.rgb());
                    cue(level, c.at(now), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), 1f, 1.2f);
                    return true;
                }
                Vec3 at = c.at(now);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 2, 0.02, 0.02, 0.02, 0);
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                return false;
            });
            return entry.getValue().isEmpty();
        });
    }

    /**
     * Whether the swept round {@code from} to {@code to} of {@code shooter} strikes one of their coins (the first along
     * the segment), and if so what the coin does. A struck coin is spent.
     */
    public static Result resolve(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 to, float roundMassMu, float roundHardness) {
        if (io.github.soundgoodizerfan.feedback.combat.cast.BankShot.any()
                && io.github.soundgoodizerfan.feedback.combat.cast.BankShot.turn(level, shooter) instanceof Result banked)
            return banked;
        List<Coin> coins = COINS.get(shooter.getUUID());
        if (coins == null)
            return null;
        Vec3 seg = to.subtract(from);
        double len2 = seg.lengthSqr();
        Coin c = null;
        Vec3 near = null;
        double bestU = 2;
        for (Coin each : coins) {
            Vec3 at = each.at(level.getGameTime());
            double u = len2 < 1e-9 ? 0 : Mth.clamp(at.subtract(from).dot(seg) / len2, 0, 1);
            Vec3 point = from.add(seg.scale(u));
            double miss = point.distanceTo(at);
            if (miss <= GunFuTuning.COIN_RADIUS) {
                if (u < bestU) {
                    bestU = u;
                    c = each;
                    near = point;
                }
            } else if (miss < GunFuTuning.COIN_RADIUS * 3) // close, but not a hit
                cue(level, at, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_SNARE.value(), 1f, 0.7f);
        }
        if (c == null)
            return null;
        coins.remove(c);
        io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.send(level, c.id(), true, near, c.born(), c.hang(), c.rgb());
        if (coins.isEmpty())
            COINS.remove(shooter.getUUID());
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, c.stack()), near.x, near.y, near.z, 6, 0.05, 0.05, 0.05, 0.1);
        level.sendParticles(ParticleTypes.CRIT, near.x, near.y, near.z, 6, 0.05, 0.05, 0.05, 0.3);
        level.playSound(null, near.x, near.y, near.z, FSounds.FEEL_HEAVY.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 2f);
        // Softer than the round: punched through and flattened, the round slowed.
        if (c.hardness() < roundHardness) {
            cue(level, near, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), 1f, 0.6f); // low: punched through
            return new Result(near, null, GunFuTuning.COIN_PUNCH_KEEP);
        }
        float keep = Mth.clamp(roundMassMu / (roundMassMu + c.massMu() * GunFuTuning.COIN_MOMENTUM), GunFuTuning.COIN_KEEP_MIN, 1f);
        Vec3 dir = seg.normalize();
        Vec3 aimed = aim(level, shooter, coins, near, dir);
        // High double chime: the rebound found something to go to. A single dull ping: nothing in range.
        cue(level, near, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, aimed != null ? 1.6f : 0.9f);
        if (aimed != null)
            cue(level, near, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 2f);
        if (aimed == null) {
            // Nothing to send it to: a hard coin still turns the round, a glancing ping off its face, never straight on.
            double yaw = Math.toRadians((20 + level.random.nextInt(25)) * (level.random.nextBoolean() ? 1 : -1));
            double cos = Math.cos(yaw), sin = Math.sin(yaw);
            aimed = new Vec3(dir.x * cos - dir.z * sin, dir.y + 0.15, dir.x * sin + dir.z * cos).normalize();
        }
        return new Result(near, aimed, keep);
    }

    /** STAND-INS: an arrow's mass (Mu), and the ticks a rebounded one flies flat so it reaches what it was sent to. */
    private static final float ARROW_MASS = 0.05f;
    private static final int FLAT_TICKS = 20;
    private static final Map<AbstractArrow, Integer> FLAT = new java.util.WeakHashMap<>();

    /** An arrow or thrown weapon meets a coin the way a round does: before it moves, the step it is about to take is swept past its owner's coins. */
    @SubscribeEvent
    public static void onArrowTick(EntityTickEvent.Pre event) {
        if (COINS.isEmpty() && FLAT.isEmpty() && !io.github.soundgoodizerfan.feedback.combat.cast.BankShot.any() || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level))
            return;
        Integer flat = FLAT.get(arrow);
        if (flat != null && arrow.tickCount >= flat) {
            FLAT.remove(arrow);
            arrow.setNoGravity(false);
        }
        // one stuck in a block keeps its last velocity, so ask the block, as vanilla does
        if (!(arrow.getOwner() instanceof ServerPlayer p) || !COINS.containsKey(p.getUUID()) && !io.github.soundgoodizerfan.feedback.combat.cast.BankShot.any() || !level.noCollision(arrow.getBoundingBox().inflate(0.06)))
            return;
        var figures = arrow instanceof ThrownWeapon ? ModularStacks.figures(arrow.getWeaponItem()) : null;
        float mass = figures == null ? ARROW_MASS : Math.max(ARROW_MASS, figures.get(ModularFigures.Fig.MASS));
        float hard = figures == null || figures.get(ModularFigures.Fig.HARDNESS) <= 0f ? ModularTuning.IRON_CLASS_HARDNESS : figures.get(ModularFigures.Fig.HARDNESS);
        Vec3 from = arrow.position(), v = arrow.getDeltaMovement();
        Result coin = resolve(level, p, from, from.add(v), mass, hard);
        if (coin == null)
            return;
        ring(level, coin.point());
        arrow.setPos(coin.point());
        arrow.setDeltaMovement((coin.direction() == null ? v.normalize() : coin.direction()).scale(v.length() * coin.keep()));
        if (coin.direction() != null && !arrow.isNoGravity()) {
            arrow.setNoGravity(true);
            FLAT.put(arrow, arrow.tickCount + FLAT_TICKS);
        }
        arrow.hasImpulse = true; // sent this tick, not at the next interval
    }

    /** The ring a struck coin gives while the shot holds in it: a bright note that carries, and a lower one under it. */
    public static void ring(ServerLevel level, Vec3 at) {
        cue(level, at, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 1.5f);
        cue(level, at, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 0.8f);
    }

    /** A diagnostic cue: each way a coin can end has its own sound, so a shot that does nothing can be told from one that nearly did. */
    private static void cue(ServerLevel level, Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, net.minecraft.sounds.SoundSource.PLAYERS, volume, pitch);
    }

    private static boolean clear(ServerLevel level, Vec3 a, Vec3 b) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
                .getType() == HitResult.Type.MISS;
    }

    /**
     * The rebound's direction, or null if the coin finds nothing to send it to. Another coin of the flipper's still in the
     * air comes first (a coin shot into a coin), then the nearest marked body, then the nearest living thing within range with a clear line
     * from the coin, whether or not the flipper can see it and however the round was heading.
     */
    private static Vec3 aim(ServerLevel level, LivingEntity shooter, List<Coin> others, Vec3 point, Vec3 dir) {
        long now = level.getGameTime();
        for (Coin o : others) {
            Vec3 to = o.at(now).subtract(point);
            if (to.lengthSqr() > 1e-4 && clear(level, point, o.at(now)))
                return to.normalize();
        }
        double range = GunFuTuning.COIN_RANGE_BLOCKS + Stats.of(shooter, Stat.REBOUND);
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(point, point).inflate(range),
                e -> e != shooter && e.isAlive() && !e.isSpectator() && !Allies.of(shooter, e)));
        found.sort(Comparator.<LivingEntity, Boolean>comparing(e -> !FightStates.has(e, FightState.MARKED)).thenComparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(point)));
        for (LivingEntity e : found) {
            Vec3 centre = e.getBoundingBox().getCenter();
            Vec3 to = centre.subtract(point);
            if (to.lengthSqr() < 1e-6 || to.length() > range || !clear(level, point, centre))
                continue;
            // a body already marked gets no new mark, or a coin would pay for one Exploit after another
            if (shooter instanceof ServerPlayer && !FightStates.has(e, FightState.MARKED))
                SENT.put(shooter.getUUID(), new Sent(e.getUUID(), now + SENT_TICKS));
            else
                SENT.remove(shooter.getUUID());
            return to.normalize();
        }
        return null;
    }

    /** The unmarked body a rebound was sent to, and the tick by which it must arrive. */
    private record Sent(UUID body, long until) {
    }

    /** STAND-IN: the longest a rebound flies. */
    private static final int SENT_TICKS = 40;
    private static final io.github.soundgoodizerfan.feedback.core.Transient<Sent> SENT = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /** A rebound that lands marks the body it was sent to. */
    @SubscribeEvent
    public static void onLanded(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getNewDamage() <= 0f)
            return;
        Sent sent = SENT.get(p.getUUID());
        if (sent == null || !sent.body().equals(event.getEntity().getUUID()))
            return;
        SENT.remove(p.getUUID());
        if (event.getEntity().isAlive() && p.level().getGameTime() <= sent.until())
            io.github.soundgoodizerfan.feedback.combat.skill.Weakness.coinMark(p, event.getEntity());
    }
}
