// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Haste;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * How a creature that knows its gun uses it: one piece, held one per shooter by {@link RangedGunGoal} (skeletons) and by the villager
 * guard behaviour in {@code compat/mca}. It owns what a person with a gun would do and a bare skeleton need not: the range worked out from
 * the muzzle speed and the drop, aiming high by the drop at the target's distance, facing the shot before the wind-up counts, a per-shot
 * aim error, loading a round a beat from whatever {@link Rounds} the shooter carries, and the rhythm of the shots. The rhythm is read from
 * the gun: an automatic action fires a burst (never past what the feed's jam chance allows, nor the barrel's hot edge), a bolt, pump,
 * lever, break or single-action gun fires single and waits its own cycle, and a barrel that has run hot rests until it is cool again, so
 * the shooter does not cook or jam its gun. A gun with a round lodged in the bore is not fired. Everything is in game ticks and lives in
 * this object (nothing static, nothing keyed on a UUID). The shot itself is the players' own, {@link GunShots#triggerMob}.
 *
 * <p>Design of the burst-then-pause rhythm and the loop of reload, rest and aim follows the idea in mcaxtacz (Mca x Tacz Compat, MIT per
 * CurseForge, see {@code THIRD-PARTY-LICENSES.md}); taken: bursts then a pause, reading the gun. Rejected: its tick-event driver, wall-clock
 * timers, static per-UUID maps, rotation snapping, a fixed range and a free magazine. No code or asset is copied.
 */
public final class GunUse {

    /** Where a shooter's loose rounds are kept. */
    public interface Rounds {
        int count();

        /** One round out of the carry, or null if there is none. */
        Cartridge take();
    }

    /** Whether a shot along this aim may leave: a lane check for friends in the path (null for none). */
    public interface Lane {
        boolean clear(float yaw, float pitch, double reach);
    }

    private final SoundSource source;
    private final String who;
    private long reloadDue = -1;
    private long windupStart = -1;
    private long nextShot;
    private int burstLeft;
    private boolean resting;
    private GunSpec rangedFor;
    private float range;

    /** A steady shooter keeps firing at its gun's pace once engaged, with no wind-up cue before each shot (nothing for a player to parry). */
    private final boolean steady;
    private long lastShot = Long.MIN_VALUE / 2;

    public GunUse(SoundSource source, String who) {
        this(source, who, false);
    }

    public GunUse(SoundSource source, String who, boolean steady) {
        this.source = source;
        this.who = who;
        this.steady = steady;
    }

    /** A gun that can be fired at all: a gun, not burst, nothing lodged in the bore. */
    public static boolean usable(ItemStack gun) {
        return GunSpec.of(gun).isPresent() && !GunHazard.isSpent(gun) && !GunHazard.lodged(gun);
    }

    public void reset() {
        reloadDue = -1;
        windupStart = -1;
        burstLeft = 0;
        lastShot = Long.MIN_VALUE / 2;
    }

    /**
     * How far a flat-fired round of these figures flies before it has dropped {@link GunTuning#SKELETON_GUN_DROP_BLOCKS},
     * stepped as {@code GunShots} steps a shot (drag, then gravity), or to the end of its life.
     */
    public static float range(GunFigures f) {
        return trace(f, Float.MAX_VALUE, GunTuning.SKELETON_GUN_DROP_BLOCKS)[0];
    }

    /** {x, drop}: how far the round has flown when it first drops {@code maxDrop}, or reaches {@code maxX}, or ends its life. */
    private static float[] trace(GunFigures f, float maxX, float maxDrop) {
        double vx = f.muzzleSpeed(), vy = 0, x = 0, y = 0;
        for (int t = 0; t < GunTuning.GUN_MAX_LIFE_TICKS && x < maxX && -y < maxDrop; t++) {
            x += vx;
            y += vy;
            vx *= 1 - GunTuning.GUN_DRAG_PER_TICK;
            vy = vy * (1 - GunTuning.GUN_DRAG_PER_TICK) - GunTuning.GUN_GRAVITY_PER_TICK;
        }
        return new float[]{(float) x, (float) -y};
    }

    /** The gun's effective range in blocks (cached for the design in hand). */
    public float range(GunSpec design) {
        if (!design.equals(rangedFor)) {
            rangedFor = design;
            range = design.bake(MaterialTable.get().materials()).map(GunUse::range).orElse(0f);
        }
        return range;
    }

    /** One beat: a round a beat into an internal feed, a swap's time for a box. */
    private int beatTicks(LivingEntity shooter, ItemStack gun, GunSpec design) {
        long ms = design.internalCapacity().isPresent() ? GunAmmo.roundMs(design) : GunAmmo.reloadMs(gun);
        return (int) Math.max(1, Haste.time(ms, shooter) / 50);
    }

    /**
     * The reload step: true while the shooter is loading or has an empty gun and the tick is spent on that, false when the gun holds a
     * round and the caller may aim. With nothing in the gun and nothing carried it returns true and does nothing (the caller's own
     * activation decides what to do then).
     */
    public boolean reload(ServerLevel level, LivingEntity shooter, ItemStack gun, GunSpec design, long now, Rounds rounds) {
        if (reloadDue >= 0) {
            if (now >= reloadDue) {
                Cartridge spare = rounds.take();
                reloadDue = -1;
                if (spare != null) {
                    gun.set(FWeapons.MAGAZINE.get(), GunAmmo.magazine(gun).push(spare));
                    GunAmmo.feed(gun);
                    level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), source, 0.5f, 1.6f);
                    Feedback.LOGGER.debug("gun use: {} loaded a round, gun holds {}", who, GunAmmo.count(gun));
                    // Keep loading to the gun's capacity while rounds last; it shoots again once it is full or out.
                    if (GunAmmo.count(gun) < GunAmmo.capacity(gun) && rounds.count() > 0)
                        reloadDue = now + beatTicks(shooter, gun, design);
                }
            }
            return true;
        }
        if (GunAmmo.count(gun) == 0) {
            if (rounds.count() > 0)
                reloadDue = now + beatTicks(shooter, gun, design);
            return true;
        }
        return false;
    }

    /** How many rounds one burst of this gun runs: an automatic action's, held under what the feed's jam chance and the rounds in the gun allow. */
    private int burstSize(GunSpec design, ItemStack gun) {
        var modes = design.layout().action().modes();
        if (!modes.contains(FireMode.BURST) && !modes.contains(FireMode.AUTO))
            return 1;
        int cap = Math.min(GunTuning.GUN_BURST_MAX, Math.max(1, GunAmmo.count(gun)));
        var feed = design.layout().feed();
        if (feed == GunLayout.Feed.BOX || feed == GunLayout.Feed.BELT) {
            var materials = MaterialTable.get().materials();
            float jam = design.bake(materials).map(f -> HandlingPhysics.jamChance(design.parts().feed().map(materials::get).orElse(null), f.impulse())).orElse(0f);
            if (jam > 0f)
                cap = Math.min(cap, Math.max(1, (int) (GunTuning.GUN_BURST_JAM_BUDGET / jam)));
        }
        return cap;
    }

    /** The barrel's heat as a share of its way to cook-off, by the round it holds next. */
    private static float heat(ServerLevel level, ItemStack gun) {
        var materials = MaterialTable.get().materials();
        return GunAmmo.next(gun).flatMap(r -> r.load(materials)).map(l -> GunCondition.heatFraction(gun, level, l.ignitionTu())).orElse(0f);
    }

    /**
     * Aim and fire: face the target, wind up, and shoot, as one burst or a single shot by the gun's action, resting a hot barrel.
     * Call each tick after {@link #reload} returned false.
     *
     * @param lane a check that no friend stands in the shot's path (null: none)
     * @return whether a shot left the muzzle this tick
     */
    public boolean aimFire(ServerLevel level, LivingEntity shooter, LivingEntity target, ItemStack gun, GunSpec design, long now,
                           boolean sees, double flat, Lane lane) {
        if (!sees || flat > range(design) || now < nextShot || !usable(gun)) {
            windupStart = -1;
            return false;
        }
        float heat = heat(level, gun);
        if (heat >= GunCondition.FEEL_EDGES[1] && !resting) {
            resting = true;
            Feedback.LOGGER.debug("gun use: {} lets a hot barrel rest ({} of the way to cook-off)", who, heat);
        } else if (resting && heat < GunCondition.FEEL_EDGES[0]) {
            resting = false;
        }
        if (resting) {
            windupStart = -1;
            burstLeft = 0;
            return false;
        }
        // Aim high by what the round will have dropped by the target's distance.
        var aim = target.getBoundingBox().getCenter();
        double dy = aim.y - shooter.getEyeY();
        float drop = design.bake(MaterialTable.get().materials()).map(f -> trace(f, (float) flat, Float.MAX_VALUE)[1]).orElse(0f);
        float yaw = (float) (Mth.atan2(aim.z - shooter.getZ(), aim.x - shooter.getX()) * 180 / Math.PI) - 90f;
        float pitch = (float) -(Mth.atan2(dy + drop, flat) * 180 / Math.PI);
        // Must be facing the shot before the wind-up counts; the body turns at the look control's pace.
        if (Math.abs(Mth.wrapDegrees(yaw - shooter.getYHeadRot())) > GunTuning.SKELETON_GUN_FACING_DEG) {
            windupStart = -1;
            return false;
        }
        if (lane != null && !lane.clear(yaw, pitch, flat + 1)) {
            windupStart = -1;
            burstLeft = 0;
            return false;
        }
        // A steady shooter already firing needs no new wind-up.
        if (burstLeft == 0 && steady && now - lastShot <= GunTuning.STEADY_GUN_WINDOW_TICKS)
            burstLeft = burstSize(design, gun);
        // The first shot of a burst is announced by a wind-up (a parry's cue); the rest follow the gun's own cycle.
        if (burstLeft == 0) {
            if (windupStart < 0) {
                windupStart = now;
                level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(), source, 1f, 0.8f);
            }
            if ((now - windupStart) % 4 == 0) {
                var muzzle = shooter.getEyePosition().add(shooter.getLookAngle().scale(0.8));
                level.sendParticles(ParticleTypes.CRIT, muzzle.x, muzzle.y - 0.2, muzzle.z, 2, 0.05, 0.05, 0.05, 0.02);
            }
            if (now - windupStart < GunTuning.SKELETON_GUN_WINDUP_TICKS)
                return false;
            burstLeft = burstSize(design, gun);
        }
        windupStart = -1;
        float err = GunTuning.SKELETON_GUN_AIM_ERROR_DEG * Mth.sqrt(level.random.nextFloat());
        float theta = level.random.nextFloat() * Mth.TWO_PI;
        yaw += err * Mth.cos(theta);
        pitch = Mth.clamp(pitch + err * Mth.sin(theta), -90f, 90f);
        if (lane != null && !lane.clear(yaw, pitch, flat + 1)) {
            nextShot = now + 5;
            burstLeft = 0;
            return false;
        }
        if (!GunShots.triggerMob(level, shooter, gun, now, yaw, pitch))
            return false;
        shooter.swing(InteractionHand.MAIN_HAND);
        int cycle = (int) Math.max(1, (Haste.time(design.bake(MaterialTable.get().materials()).map(GunFigures::cycleMs).orElse(0), shooter) + 49) / 50);
        burstLeft--;
        lastShot = now;
        if (burstLeft > 0 && GunAmmo.count(gun) > 0 && heat(level, gun) < GunCondition.FEEL_EDGES[1]) {
            nextShot = now + cycle;
        } else {
            burstLeft = 0;
            nextShot = now + Math.max(steady ? GunTuning.STEADY_GUN_MIN_INTERVAL_TICKS : GunTuning.SKELETON_GUN_MIN_INTERVAL_TICKS, cycle);
        }
        return true;
    }

    /**
     * A lane free of friends: no player, villager, iron golem or tamed animal whose body the shot's swept line, from the eye along
     * {@code yaw}/{@code pitch} for {@code reach} blocks, passes through (the target itself and the shooter do not count).
     */
    public static Lane friendlyLane(ServerLevel level, LivingEntity shooter, LivingEntity target) {
        return (yaw, pitch, reach) -> {
            Vec3 from = shooter.getEyePosition();
            Vec3 to = from.add(Vec3.directionFromRotation(pitch, yaw).scale(reach));
            for (var e : level.getEntities(shooter, new net.minecraft.world.phys.AABB(from, to).inflate(1.0),
                    x -> x != target && x.isAlive() && !x.isSpectator() && isFriend(x))) {
                if (e.getBoundingBox().inflate(GunTuning.GUN_BLUDGEON_HALF_WIDTH).clip(from, to).isPresent()) {
                    Feedback.LOGGER.debug("gun use: {} holds fire, {} is in the lane", shooter.getName().getString(), e.getName().getString());
                    return false;
                }
            }
            return true;
        };
    }

    private static boolean isFriend(net.minecraft.world.entity.Entity e) {
        return e instanceof Player || e instanceof AbstractVillager || e instanceof IronGolem
                || e instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }
}
