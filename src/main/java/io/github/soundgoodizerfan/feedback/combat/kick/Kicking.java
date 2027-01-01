// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.cast.Hook;
import io.github.soundgoodizerfan.feedback.combat.cast.Touch;
import io.github.soundgoodizerfan.feedback.combat.cast.Unmoved;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.Style.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import io.github.soundgoodizerfan.feedback.combat.cast.Combo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * The kick: a short, low, forward blow (implementation plan 0, "Kick"; ruled: both). Against a target
 * with a raised shield it breaks the guard and staggers; against anything else it shoves, and staggers
 * only if the shove is large against the target's mass. The same impact over mass reads both ways,
 * the same stand-in mass the parry's stagger uses, so a heavy target resists the kick as it resists
 * a blow. A few steps of a combo ({@link KickTuning#FLOOR_STEPS}) go into it and knock any body down for the longest stagger
 * there is. There is no sprint kick (user ruling). The plain kick is instant. Sticky boots draw the kicked
 * body back to the kicker instead of sending it away.
 * Server only; the client sends the press.
 */
public final class Kicking {

    private Kicking() {
    }

    /** Staggers {@code target}, for less time if it wears poleyns. */
    static void stagger(LivingEntity target, int ticks, double slow) {
        CombatTicker.stagger(target, Math.round(ticks * io.github.soundgoodizerfan.feedback.modular.trait.Poleyn.staggerMult(target)), slow);
    }

    /** Whether {@code player} may kick now: has the {@code kick} skill (bought, or granted by gear), is free to act, so not mid-parry, mid-roll, staggered or on cooldown, and not holding someone. */
    public static boolean canKick(Player player) {
        return Skills.unlocked(player, SkillKey.KICK) && free(player);
    }

    /** Whether {@code player} is free to begin a kick: neither mid-move, staggered or on cooldown, nor holding someone. */
    static boolean free(Player player) {
        return CombatState.of(player).ready() && !player.isPassenger() && !player.isSpectator() && !player.isSleeping()
                && !Grabbing.holding(player);
    }

    /** The nearest living thing a ray of {@code reach} blocks from {@code from} along {@code dir} touches, its box widened by {@link KickTuning#GRACE}; a player only where player fighting is on. */
    public static Optional<LivingEntity> pick(Player player, Vec3 from, Vec3 dir, double reach) {
        Vec3 end = from.add(dir.scale(reach));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : player.level().getEntities(player, new AABB(from, end).inflate(KickTuning.GRACE + 0.5),
                x -> x instanceof LivingEntity l && l.isAlive() && !l.isSpectator() && !(x instanceof Player other && !player.canHarmPlayer(other)))) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(KickTuning.GRACE).clip(from, end);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < bestDist) {
                bestDist = hit.get().distanceToSqr(from);
                best = (LivingEntity) e;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Runs a kick press for {@code player}: the verdict and the blow; the cast has taken its stamina. */
    public static void kick(ServerPlayer player) {
        if (!canKick(player)) {
            player.playNotifySound(FSounds.PRESS_DENIED.get(), SoundSource.PLAYERS, FeelTuning.DENY_VOLUME, FeelTuning.DENY_PITCH);
            return;
        }
        strike(player);
    }

    /** What a plain kick of {@code player}'s, in the boots they wear, hurts by. */
    public static float damage(ServerPlayer player) {
        return damage(Boot.of(player));
    }

    private static float damage(Boot boot) {
        return KickTuning.DAMAGE + boot.mass() * KickTuning.WORK_PER_BOOT_MU / ParryTuning.WORK_PER_DAMAGE
                * GearTuning.saturate(boot.hardness(), GearTuning.HARDNESS_HALF);
    }

    /** The blow itself, paid for already. */
    static void strike(ServerPlayer player) {
        CombatState.set(player, new CombatState(CombatPhase.KICK, KickTuning.SWING, KickTuning.COOLDOWN - KickTuning.SWING, CombatState.of(player).iFrames()));
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, player.getYRot()) : dir.normalize();
        Optional<LivingEntity> picked = pick(player, player.position().add(0, KickTuning.WAIST, 0), dir, KickTuning.REACH);
        // Show: a fast leg sweep in front of the hips.
        net.minecraft.server.level.ServerLevel lv = player.serverLevel();
        Vec3 leg = player.position().add(dir.x * 0.6, KickTuning.WAIST, dir.z * 0.6);
        io.github.soundgoodizerfan.feedback.net.CastShowPayload.send(lv, (byte) 3, -1, leg, leg, dir, 0xB8C4D6, 1.1f, 5);
        BlockHitResult wall = wall(player, dir);
        if (wall != null && (picked.isEmpty() || nearer(player, wall, picked.get()))) {
            kickWall(player, dir, wall);
            return;
        }
        if (picked.isEmpty()) {
            CombatCues.everyone(player, FSounds.ROLL_WHOOSH.get(), FeelTuning.ROLL_VOLUME, 1.4f);
            return;
        }
        LivingEntity target = picked.get();
        Vec3 struck = target.getBoundingBox().getCenter();
        lv.playSound(null, struck.x, struck.y, struck.z, FSounds.CAST_PUNCH.get(), SoundSource.PLAYERS, 1f, 0.9f);
        Boot boot = Boot.of(player);
        float impact = impact(player, boot);
        // Read before the guard drops: the foot meets the shield it breaks.
        float hardness = Boot.struck(target);
        float mass = ParryTuning.standInMass(target);
        boolean guard = target.isBlocking();
        boolean floor = Combo.spend(player, KickTuning.FLOOR_STEPS);
        if (guard)
            breakGuard(target, floor ? KickTuning.DISABLE_MAX : Mth.clamp(Math.round(impact / mass * KickTuning.DISABLE_PER_SPECIFIC_IMPACT), KickTuning.DISABLE_MIN, KickTuning.DISABLE_MAX));
        // A hard, heavy boot cuts as well as shoves: its mass carries the work, its hardness lets it bite.
        float damage = damage(boot);
        Feedback.LOGGER.info("[kick] hit target={} bootMass={} bootHardness={} struck={} impact={} damage={}",
                target.getScoreboardName(), boot.mass(), boot.hardness(), hardness, impact, damage);
        // the boot's kill, not the hand's weapon's
        io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.by(player, net.minecraft.world.item.ItemStack.EMPTY, () -> target.hurt(player.damageSources().playerAttack(player), damage));
        meet(player, boot, hardness, impact);
        AABB box = target.getBoundingBox();
        KickFx.ring(lv, new Vec3(struck.x - dir.x * target.getBbWidth() / 2, Mth.clamp(player.getY() + KickTuning.WAIST, box.minY, box.maxY),
                struck.z - dir.z * target.getBbWidth() / 2), dir, impact, null);
        float knock = Mth.clamp(impact / mass * KickTuning.KNOCK_PER_SPECIFIC_IMPACT, KickTuning.KNOCK_MIN,
                KickTuning.KNOCK_MAX);
        float ratio = (BodyMass.of(target) + BodyMass.worn(target)) / (BodyMass.of(player) + BodyMass.worn(player));
        Touch feet = Touch.feet(player);
        // A body too heavy to shove is too heavy to draw.
        boolean stuck = feet.sticky() && !Launches.bounces(true, feet.springy(), knock) && ratio < KickTuning.RECOIL_MASS_RATIO
                && !Unmoved.on(target) && !Allies.of(player, target) && !(target instanceof Player && Grabbing.justLetGo(target));
        if (!stuck)
            target.knockback(knock, -dir.x, -dir.z);
        else // the blow's own shove goes too
            target.setDeltaMovement(0, target.getDeltaMovement().y, 0);
        target.hurtMarked = true;
        int ticks = floor ? ParryTuning.STAGGER_MAX
                : guard ? Math.max(KickTuning.GUARD_STAGGER_MIN, ParryTuning.staggerTicks(new Work(impact), mass))
                : ParryTuning.rawStaggerTicks(impact, mass) >= KickTuning.STAGGER_MIN_RAW ? ParryTuning.staggerTicks(new Work(impact), mass) : 0;
        if (stuck)
            ticks = Math.max(ticks, KickTuning.STICK_KICK_STAGGER);
        if (ticks > 0)
            stagger(target, ticks, ParryTuning.STAGGER_SLOW);
        Rearms.on(player, Rearm.STAGGER);
        // Rowelled spurs cut what the heel meets.
        io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits.worn(player).stream().filter(w -> w.id().equals("rowel")).findFirst()
                .ifPresent(w -> io.github.soundgoodizerfan.feedback.modular.trait.Billhook.open(target, player,
                        w.params().get("bleed_seconds", 4f), w.params().get("bleed_damage", 1f)));
        if (stuck) {
            Hook.drag(player, target, KickTuning.STICK_KICK_GAP, KickTuning.STICK_KICK_PULL, KickTuning.STICK_KICK_TICKS);
            feet.spend(player);
        } else {
            // What the body hits on its way, it takes then.
            Launches.launch(player, target, true);
        }
        // A body much heavier than the kicker gives less than it takes: the rest goes back into the kicker.
        if (ratio >= KickTuning.RECOIL_MASS_RATIO)
            recoil(player, dir, ratio / (1 + ratio));
        (guard || floor ? FeelTuning.HEAVY : FeelTuning.LIGHT).fire(player, target.getBoundingBox().getCenter());
    }

    /** The block the foot's line meets within reach, or null. */
    private static BlockHitResult wall(ServerPlayer player, Vec3 dir) {
        Vec3 from = player.position().add(0, KickTuning.WAIST, 0);
        BlockHitResult hit = player.level().clip(new ClipContext(from, from.add(dir.scale(KickTuning.REACH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    /** Whether the foot meets {@code wall} before it meets {@code target}: nothing is kicked through a block. */
    private static boolean nearer(ServerPlayer player, BlockHitResult wall, LivingEntity target) {
        Vec3 from = player.position().add(0, KickTuning.WAIST, 0);
        AABB box = target.getBoundingBox().inflate(KickTuning.GRACE);
        return !box.contains(from) && box.clip(from, wall.getLocation()).isEmpty();
    }

    /** A kick into a block: it does not move, so the whole of the kick comes back. */
    private static void kickWall(ServerPlayer player, Vec3 dir, BlockHitResult wall) {
        Vec3 at = wall.getLocation();
        player.serverLevel().playSound(null, at.x, at.y, at.z, FSounds.CAST_PUNCH.get(), SoundSource.PLAYERS, 1f, 0.7f);
        Boot boot = Boot.of(player);
        BlockPos pos = wall.getBlockPos();
        float hardness = Boot.struck(player.level(), player.level().getBlockState(pos), pos);
        Feedback.LOGGER.info("[kick] wall kick bootMass={} bootHardness={} struck={}", boot.mass(), boot.hardness(), hardness);
        float impact = impact(player, boot);
        meet(player, boot, hardness, impact);
        KickFx.ring(player.serverLevel(), at, dir, impact, player.level().getBlockState(pos));
        recoil(player, dir, 1f);
        FeelTuning.LIGHT.fire(player, at);
    }

    /** The work a kick carries: the kicker's mass, the boot's at the end of the leg, and the drive of the foot. */
    private static float impact(ServerPlayer player, Boot boot) {
        return (ParryTuning.standInMass(player) * KickTuning.WORK_PER_KICKER_MU + boot.mass() * KickTuning.WORK_PER_BOOT_MU
                + KickTuning.DAMAGE * ParryTuning.WORK_PER_DAMAGE);
    }

    /**
     * The foot against something of {@code hardness}: what is harder than the boot hurts through it, the more the harder
     * and the greater the blow, and anything near its hardness or over wears it.
     */
    private static void meet(ServerPlayer player, Boot boot, float hardness, float impact) {
        if (hardness <= 0)
            return;
        if (hardness > boot.hardness()) {
            float harm = (1 - boot.hardness() / hardness) * impact / ParryTuning.WORK_PER_DAMAGE * KickTuning.FOOT_DAMAGE_SHARE;
            if (harm >= KickTuning.IMPACT_MIN_DAMAGE) {
                // The hurt must not send the server's idea of the player's speed over their own, or the recoil is lost.
                boolean marked = player.hurtMarked;
                player.hurt(player.damageSources().generic(), harm);
                player.hurtMarked = marked;
            }
        }
        int wear = (hardness >= boot.hardness() * KickTuning.BOOT_WEAR_FROM ? 1 : 0) + (hardness > boot.hardness() ? 1 : 0);
        ItemStack worn = player.getItemBySlot(EquipmentSlot.FEET);
        if (wear > 0 && !worn.isEmpty())
            worn.hurtAndBreak(wear, player, EquipmentSlot.FEET);
    }

    /**
     * Shoves the kicker back along the kick, on the ground or in the air, by {@code share} of the full recoil: the target's
     * part of the two masses, 1 against a wall, Their own client moves them,
     * so the speed is sent to it.
     *
     * <p>A kick that throws the kicker back off what they struck follows One Kick (LostPatrol, MIT,
     * {@code KickManager.applyBlockReaction} and {@code applyEntityReaction}); no code is copied. Rejected: a reaction along
     * the full look (kicking down to fly), an impulse from the kick's speed alone without the masses.
     */
    private static void recoil(ServerPlayer player, Vec3 dir, float share) {
        double speed = KickTuning.RECOIL_SPEED * share;
        Feedback.LOGGER.info("[kick] recoil player={} share={} speed={} airborne={}", player.getScoreboardName(), share, speed, !player.onGround());
        PacketDistributor.sendToPlayer(player, new KickRecoilPayload((float) (-dir.x * speed), (float) (-dir.z * speed),
                (float) (KickTuning.RECOIL_LIFT * share)));
    }

    /** Drops {@code target}'s guard and keeps it down for {@code ticks}: a player's shield goes on cooldown; a mob only lowers it. */
    /** Knocks down {@code target}'s raised guard; a player's shield is out for {@code ticks}. */
    public static void breakGuard(LivingEntity target, int ticks) {
        if (target instanceof Player p)
            p.getCooldowns().addCooldown(p.getUseItem().getItem(), ticks);
        target.stopUsingItem();
        target.level().broadcastEntityEvent(target, (byte) 30);
    }
}
