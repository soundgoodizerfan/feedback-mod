// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.combat.cast.Bowling;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.Catching;
import io.github.soundgoodizerfan.feedback.combat.cast.HeavyTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.Style.Rearm;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Bodies a kick or a throw has launched, watched until they hit something. A launched body takes its impact when it
 * really meets a block or another creature, by its speed and mass there; a second creature it strikes takes
 * a share, is shoved on and is watched in turn. Wall Smash adds the struck body's armour to the stagger of a
 * wall impact. A body thrown from sticky hands stays on the wall it meets ({@link WallPins}); one thrown from
 * springy hands comes off it again. The floor is left to fall damage. Server only.
 *
 * <p>A mob's velocity is the server's own, read after each tick for the next. A player moves on their own
 * client, so their speed is what their position did, never more than it was the tick before.
 *
 * <p>Watching a kicked body each tick and hurting it where it truly collides, creatures included, follows
 * One Kick (LostPatrol, MIT, {@code KickManager.tickLiving}); no code is copied. Rejected: taking over the
 * body's movement and AI, flying without drag, breaking and passing through blocks, damage from speed alone
 * without mass.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Launches {

    private static final class Flight {
        final LivingEntity body;
        final ServerPlayer kicker;
        /** Every body this kick has already struck or launched, so one pair never collides twice. */
        final Set<UUID> struck;
        /** Whether it strikes the creatures it meets, or blocks alone. */
        final boolean bodies;
        /** Whether the body is the thrower's ally: the flight does not hurt it. */
        boolean ally;
        /** Whether the flight passes the thrower's allies and players they may not harm: an ally's, and those of all it knocks on. */
        boolean careful;
        /** Whether it was thrown or batted: what it wears comes down on it when it meets a wall. */
        boolean thrown;
        /** The share of its impacts' work that hurts: less for a body thrown or batted, and for all it knocks on. */
        float hurts = 1f;
        /** What the hands that threw it left on it: whether it stays on a wall, and whether it comes off one. */
        boolean sticky, springy;
        /** Walls it has bounced off. */
        int bounces;
        /** Horizontal blocks per tick the body is moving on the tick being judged. */
        Vec3 velocity;
        Vec3 last;
        int ticks;

        Flight(ServerPlayer kicker, LivingEntity body, Set<UUID> struck, boolean bodies) {
            this.kicker = kicker;
            this.body = body;
            this.struck = struck;
            this.bodies = bodies;
            this.velocity = body.getDeltaMovement().multiply(1, 0, 1);
            this.last = body.position();
            struck.add(body.getUUID());
        }
    }

    private static final Map<UUID, Flight> FLIGHTS = new LinkedHashMap<>();

    private Launches() {
    }

    /** Watches {@code body}, which {@code kicker} has just given its velocity; without {@code bodies} it strikes blocks alone. */
    public static void launch(ServerPlayer kicker, LivingEntity body, boolean bodies) {
        start(new Flight(kicker, body, new HashSet<>(List.of(kicker.getUUID())), bodies));
    }

    /** {@link #launch} for a body thrown or batted, which its own armour hurts when it lands against something. */
    public static void launchThrown(ServerPlayer thrower, LivingEntity body, boolean bodies) {
        launchThrown(thrower, body, bodies, false, false);
    }

    /** {@link #launchThrown} from hands that are {@code sticky} or {@code springy}, which decides what a wall does with the body. */
    public static void launchThrown(ServerPlayer thrower, LivingEntity body, boolean bodies, boolean sticky, boolean springy) {
        Flight f = thrown(thrower, body, bodies);
        f.sticky = sticky;
        f.springy = springy;
        start(f);
    }

    /** Watches {@code body}, which springy hands have just sent back the way it came. */
    public static void launchBack(ServerPlayer catcher, LivingEntity body) {
        Flight f = thrown(catcher, body, true);
        f.hurts *= KickTuning.SPRING_DAMAGE;
        start(f);
    }

    private static Flight thrown(ServerPlayer thrower, LivingEntity body, boolean bodies) {
        Flight f = new Flight(thrower, body, new HashSet<>(List.of(thrower.getUUID())), bodies);
        f.thrown = true;
        f.hurts = KickTuning.THROWN_DAMAGE;
        return f;
    }

    /** Whether something {@code sticky} and/or {@code springy} bounces what meets it at {@code speed} blocks per tick. */
    public static boolean bounces(boolean sticky, boolean springy, double speed) {
        return springy && (!sticky || speed >= KickTuning.CONTACT_BOUNCE_SPEED);
    }

    /** Watches {@code ally}, whom {@code thrower} has just thrown: what it meets is hurt by its whole mass, and it is not. */
    public static void launchAlly(ServerPlayer thrower, LivingEntity ally) {
        Flight f = new Flight(thrower, ally, new HashSet<>(List.of(thrower.getUUID())), true);
        f.ally = f.careful = true;
        f.hurts = KickTuning.THROWN_DAMAGE;
        start(f);
    }

    private static void start(Flight f) {
        WallPins.free(f.body);
        if (!f.body.isAlive() || f.velocity.length() < KickTuning.IMPACT_MIN_SPEED)
            return;
        FLIGHTS.put(f.body.getUUID(), f);
        Feedback.LOGGER.info("[kick] launch body={} speed={} mass={}", f.body.getScoreboardName(),
                f.velocity.length(), ParryTuning.standInMass(f.body));
        double speed = f.velocity.length();
        if (speed >= KickTuning.TUMBLE_MIN_SPEED)
            tumble(f.body, f.velocity.scale(1 / speed), (float) Mth.clamp(speed * KickTuning.TUMBLE_DEG_PER_SPEED,
                    KickTuning.TUMBLE_MIN_DEG, KickTuning.TUMBLE_MAX_DEG));
    }

    /** Tells everyone who sees {@code body} to draw it spinning as it flies along {@code dir}, or upright again at a {@code rate} of 0. */
    private static void tumble(LivingEntity body, Vec3 dir, float rate) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(body,
                new KickTumblePayload(body.getId(), (float) dir.x, (float) dir.z, rate));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (FLIGHTS.isEmpty())
            return;
        // A copy: a body struck by a flying one starts a flight of its own mid-loop.
        for (Flight f : new ArrayList<>(FLIGHTS.values()))
            if (FLIGHTS.get(f.body.getUUID()) == f && !tick(f))
                FLIGHTS.remove(f.body.getUUID(), f);
    }

    /** Judges one tick of a flight; false once it is over. */
    private static boolean tick(Flight f) {
        LivingEntity body = f.body;
        if (!body.isAlive() || body.isRemoved() || body.isPassenger() || body.isInWater() || body.onClimbable()
                || ++f.ticks > KickTuning.FLIGHT_MAX_TICKS || f.velocity.length() < KickTuning.IMPACT_MIN_SPEED)
            return false;
        Vec3 step = body.position().subtract(f.last).multiply(1, 0, 1);
        f.last = body.position();
        // A jump too long for one tick's flight is a teleport, not a collision course.
        if (step.length() > KickTuning.FLIGHT_MAX_STEP)
            return false;
        KickFx.trail((ServerLevel) body.level(), body, work(ParryTuning.standInMass(body), f.velocity.length()));
        LivingEntity other = f.bodies ? met(f, step) : null;
        if (other instanceof ServerPlayer catcher && Catching.take(catcher, body, f.velocity)) {
            if (FLIGHTS.get(body.getUUID()) == f) // not sent back on a flight of its own
                tumble(body, f.velocity.normalize(), 0f);
            return false;
        }
        if (other != null && collide(f, other))
            return f.velocity.length() >= KickTuning.IMPACT_MIN_SPEED;
        Vec3 blocked = blocked(body, f.velocity, KickTuning.IMPACT_STEP_OVER);
        if (blocked.length() >= KickTuning.IMPACT_MIN_SPEED) {
            if (f.ally)
                tumble(body, blocked.normalize(), 0f);
            else if (through(f, blocked))
                return f.velocity.length() >= KickTuning.IMPACT_MIN_SPEED;
            else if (f.springy && f.bounces < KickTuning.WALL_BOUNCES && bounces(f.sticky, true, blocked.length())) {
                wall(f, blocked, KickTuning.SPRING_DAMAGE);
                bounce(f, blocked);
                return true;
            } else {
                wall(f, blocked, 1f);
                if (f.sticky && !(f.springy && blocked.length() >= KickTuning.CONTACT_BOUNCE_SPEED)) {
                    WallPins.pin(f.kicker, body);
                    Bowling.stuck(f.kicker, body);
                }
            }
            return false;
        }
        // A glance off a side wall: that part of the motion is gone.
        Vec3 free = f.velocity.subtract(blocked);
        Vec3 next;
        if (body instanceof Player) {
            if (step.length() < KickTuning.FLIGHT_STILL_STEP)
                next = free.scale(KickTuning.FLIGHT_DRAG);
            else if (step.dot(free) <= 0)
                return false;
            else
                next = step.normalize().scale(Math.min(step.length(), free.length()));
        } else {
            next = body.getDeltaMovement().multiply(1, 0, 1);
            // Stopped by something too low to be a wall, its feet on a sill: Through It takes that too.
            if (next.dot(free) <= 0)
                return !f.ally && through(f, blocked(body, f.velocity, 0)) && f.velocity.length() >= KickTuning.IMPACT_MIN_SPEED;
        }
        f.velocity = next;
        return true;
    }

    /** The part of {@code velocity} that runs straight into a block {@code body} is against, what is lower than {@code over} above its feet aside. */
    private static Vec3 blocked(LivingEntity body, Vec3 velocity, double over) {
        AABB box = body.getBoundingBox();
        double lift = Math.max(1e-3, Math.min(over, box.getYsize() * 0.5));
        AABB probe = new AABB(box.minX, box.minY + lift, box.minZ, box.maxX, box.maxY, box.maxZ);
        double x = Math.abs(velocity.x) > 1e-3 && touches(body, probe.move(Math.signum(velocity.x) * KickTuning.IMPACT_TOUCH, 0, 0))
                ? velocity.x : 0;
        double z = Math.abs(velocity.z) > 1e-3 && touches(body, probe.move(0, 0, Math.signum(velocity.z) * KickTuning.IMPACT_TOUCH))
                ? velocity.z : 0;
        return new Vec3(x, 0, z);
    }

    private static boolean touches(LivingEntity body, AABB box) {
        return body.level().getBlockCollisions(body, box).iterator().hasNext();
    }

    /** The nearest creature ahead that the body's path over the last tick swept through, or null. */
    private static LivingEntity met(Flight f, Vec3 step) {
        LivingEntity body = f.body;
        AABB swept = body.getBoundingBox().expandTowards(step.scale(-1)).inflate(KickTuning.BODY_GRACE);
        Vec3 from = body.position().subtract(step);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : body.level().getEntitiesOfClass(LivingEntity.class, swept, e -> e != body && e.isAlive() && !e.isSpectator()
                && !(e instanceof ArmorStand stand && stand.isMarker()) && !f.struck.contains(e.getUUID()) && !(f.careful && (Allies.of(f.kicker, e) || e instanceof Player foe && !f.kicker.canHarmPlayer(foe))) && !e.isPassengerOfSameVehicle(body))) {
            Vec3 to = e.position().subtract(from);
            double dist = to.horizontalDistanceSqr();
            if (to.multiply(1, 0, 1).dot(f.velocity) > 0 && dist < bestDist) {
                bestDist = dist;
                best = e;
            }
        }
        return best;
    }

    /**
     * The flying body meets {@code other}: the energy lost between the two is split over both, they go on together at
     * their shared momentum, and the one struck is watched in turn. False if they were not closing fast enough to matter.
     */
    private static boolean collide(Flight f, LivingEntity other) {
        LivingEntity body = f.body;
        double speed = f.velocity.length();
        Vec3 dir = f.velocity.scale(1 / speed);
        // The server holds no real velocity for a player: a player struck is taken as standing.
        double theirs = other instanceof Player ? 0 : other.getDeltaMovement().multiply(1, 0, 1).dot(dir);
        double closing = speed - theirs;
        if (closing < KickTuning.IMPACT_MIN_SPEED)
            return false;
        float mine = ParryTuning.standInMass(body) + (f.ally ? BodyMass.worn(body) : 0f), their = ParryTuning.standInMass(other);
        float work = work(mine * their / (mine + their), closing);
        double together = Math.max(0, (mine * speed + their * theirs) / (mine + their));
        f.struck.add(other.getUUID());
        Vec3 on = dir.scale(together);
        Feedback.LOGGER.info("[kick] body hit body={} other={} closing={} work={} together={}", body.getScoreboardName(),
                other.getScoreboardName(), closing, work, together);
        body.setDeltaMovement(on.x, body.getDeltaMovement().y, on.z);
        body.hurtMarked = true;
        other.setDeltaMovement(on.x, Math.max(other.getDeltaMovement().y, KickTuning.BODY_POP), on.z);
        other.hurtMarked = true;
        // A burning thrown body lights whoever it strikes.
        if (f.thrown && body.isOnFire() && !Allies.of(f.kicker, other) && !(other instanceof Player foe && !f.kicker.canHarmPlayer(foe)))
            other.igniteForSeconds(GrabTuning.LIGHT_SECONDS);
        if (!f.ally)
            strike(f, body, work / 2, 0);
        // The bystander's loot and experience are the kicker's, as the kicked body's already are.
        other.setLastHurtByPlayer(f.kicker);
        strike(f, other, f.ally ? work : work / 2, 0);
        KickFx.ring((ServerLevel) body.level(), body.getBoundingBox().getCenter().lerp(other.getBoundingBox().getCenter(), 0.5),
                dir, work, null);
        cue(other, FSounds.FEEL_HEAVY.get(), 1f);
        f.velocity = on;
        Flight next = new Flight(f.kicker, other, f.struck, true);
        next.careful = f.careful;
        next.hurts = f.hurts;
        start(next);
        return true;
    }

    /**
     * Through It: the body goes on through what it meets if every block of it is one bare hands could break, the fighter may break it, and the flight has the
     * work to spare. That work is taken from the flight and hurts the body.
     */
    private static boolean through(Flight f, Vec3 blocked) {
        ServerPlayer p = f.kicker;
        LivingEntity body = f.body;
        ServerLevel level = (ServerLevel) body.level();
        if (!Skills.unlocked(p, SkillKey.THROUGH_IT) || !p.mayBuild())
            return false;
        AABB box = body.getBoundingBox();
        // The whole body, feet too: a block left at its feet would stop it in the hole it has just made.
        AABB probe = new AABB(box.minX, box.minY + 1e-3, box.minZ, box.maxX, box.maxY - 1e-3, box.maxZ)
                .expandTowards(Math.signum(blocked.x) * KickTuning.IMPACT_TOUCH, 0, Math.signum(blocked.z) * KickTuning.IMPACT_TOUCH);
        List<BlockPos> wall = new ArrayList<>();
        float hardness = 0f;
        for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(probe.minX, probe.minY, probe.minZ), BlockPos.containing(probe.maxX, probe.maxY, probe.maxZ))) {
            BlockState s = level.getBlockState(at);
            if (s.getCollisionShape(level, at).isEmpty())
                continue;
            float h = s.getDestroySpeed(level, at);
            if (h < 0 || h > HeavyTuning.THROUGH_HARDEST || s.requiresCorrectToolForDrops() || s.hasBlockEntity() || !level.mayInteract(p, at)) {
                Feedback.LOGGER.info("[kick] not through: {} at {} hardness={}", s, at, h);
                return false;
            }
            hardness += h;
            wall.add(at.immutable());
        }
        float work = work(ParryTuning.standInMass(body), f.velocity.length()), spent = hardness * HeavyTuning.THROUGH_WORK.value();
        Feedback.LOGGER.info("[kick] through? blocks={} speed={} work={} spent={}", wall.size(), f.velocity.length(), work, spent);
        if (wall.isEmpty() || spent >= work)
            return false;
        if (!HandlessBreak.allowed(level, p, wall)) // all of it, or none
            return false;
        for (BlockPos at : wall)
            level.destroyBlock(at, true, p);
        strike(f, body, spent, 0);
        f.velocity = f.velocity.scale(Math.sqrt(1 - spent / work));
        body.setDeltaMovement(f.velocity.x, Math.max(0, body.getDeltaMovement().y), f.velocity.z); // level: it must not drop onto the row below inside the hole
        body.hurtMarked = true;
        cue(body, FSounds.FEEL_HEAVY.get(), 0.8f);
        return true;
    }

    /** The flight goes on off the wall: the part of it that ran into the block comes back, slower. */
    private static void bounce(Flight f, Vec3 blocked) {
        LivingEntity body = f.body;
        f.bounces++;
        f.velocity = f.velocity.subtract(blocked).subtract(blocked.scale(KickTuning.WALL_BOUNCE_KEEP));
        body.setDeltaMovement(f.velocity.x, body.getDeltaMovement().y, f.velocity.z);
        body.hurtMarked = true;
        double speed = f.velocity.length();
        if (speed >= KickTuning.TUMBLE_MIN_SPEED)
            tumble(body, f.velocity.scale(1 / speed), KickTuning.TUMBLE_MIN_DEG);
        Bowling.bounced(f.kicker, body);
    }

    /** The flying body meets a block with {@code blocked} of its velocity: all of that energy goes into the body, {@code share} of it hurting. */
    private static void wall(Flight f, Vec3 blocked, float share) {
        LivingEntity body = f.body;
        float mass = ParryTuning.standInMass(body);
        float work = work(mass, blocked.length());
        float armour = BodyMass.worn(body) * KickTuning.WALL_JOULES_PER_ARMOUR_MU;
        Feedback.LOGGER.info("[kick] wall hit body={} speed={} work={}", body.getScoreboardName(), blocked.length(), work);
        Vec3 delta = body.getDeltaMovement();
        body.setDeltaMovement(blocked.x != 0 ? 0 : delta.x, delta.y, blocked.z != 0 ? 0 : delta.z);
        // The wall is the second hit, half again as hard; the armour the target carries goes into it with the body.
        float own = f.thrown ? 1f + BodyMass.worn(body) / mass : 1f; // squared: the armour already slowed the flight by its root
        strike(f, body, work * KickTuning.WALL_MULT * own * own * share, -1);
        Kicking.stagger(body, ParryTuning.staggerTicks(new Work(work + armour), mass), ParryTuning.STAGGER_SLOW);
        Rearms.on(f.kicker, Rearm.STAGGER);
        FeelTuning.HEAVY.fire(f.kicker, body.getBoundingBox().getCenter());
        Vec3 into = blocked.normalize();
        Vec3 at = body.getBoundingBox().getCenter().add(into.scale(body.getBbWidth() / 2));
        KickFx.ring((ServerLevel) body.level(), at, into, work + armour, body.level().getBlockState(BlockPos.containing(at.add(into.scale(0.15)))));
        cue(body, FSounds.CAST_SLAM.get(), 0.8f);
        // Whatever stops the flight stops the spin.
        tumble(body, into, 0f);
    }

    /** Work of a collision of {@code mass} Mu closing at {@code speed} blocks per tick. */
    private static float work(float mass, double speed) {
        return (float) (KickTuning.IMPACT_WORK_PER_MU_SPEED2 * mass * speed * speed);
    }

    /**
     * {@code work} of a collision put into {@code victim}: damage at the one Work-to-damage rate, by the flight's share, and a stagger if it is
     * large against the body's mass ({@code stagger} 0), or no stagger from here ({@code -1}).
     */
    private static void strike(Flight f, LivingEntity victim, float work, int stagger) {
        float damage = f.hurts * work * KickTuning.IMPACT_DAMAGE_EFFICIENCY / ParryTuning.WORK_PER_DAMAGE;
        float mass = ParryTuning.standInMass(victim);
        if (damage >= KickTuning.IMPACT_MIN_DAMAGE) {
            Vec3 keep = victim.getDeltaMovement();
            boolean marked = victim.hurtMarked;
            victim.invulnerableTime = 0;
            victim.hurt(victim.damageSources().flyIntoWall(), damage);
            victim.setDeltaMovement(keep);
            // A player moves on their own client: the hurt must not send them the server's stale speed.
            if (victim instanceof Player)
                victim.hurtMarked = marked;
        }
        if (stagger >= 0 && victim.isAlive() && ParryTuning.rawStaggerTicks(work, mass) >= KickTuning.STAGGER_MIN_RAW) {
            Kicking.stagger(victim, ParryTuning.staggerTicks(new Work(work), mass), ParryTuning.STAGGER_SLOW);
            Rearms.on(f.kicker, Rearm.STAGGER);
        }
    }

    private static void cue(LivingEntity at, SoundEvent sound, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, 1f, pitch);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        FLIGHTS.clear();
    }
}
