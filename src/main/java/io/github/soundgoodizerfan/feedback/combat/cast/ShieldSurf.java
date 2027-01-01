// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Shield Surf, held: with the key down a slide puts the fighter on their shield, and only the key keeps them there. The synced flag
 * {@link FCombat#SURF} says which hand's shield is ridden. The server starts and ends the ride, rams and wears the shield; the motion
 * runs on the surfer's own client ({@code client/combat/SurfRide}), which takes over any velocity the server sends. The server keeps the
 * surfer's velocity at the measured one, so whatever else sends it hands the ride its own speed back.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ShieldSurf {

    private ShieldSurf() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(0f, ShieldSurf::tick, ShieldSurf::letGo);

    private static final net.minecraft.resources.ResourceLocation STEP = Feedback.id("shield_surf");

    /** A held key, and the ride under way if the flag is set. */
    private static final class Ride {
        ServerLevel level;
        /**
         * Where the surfer stood, and whether on the ground, at the start of this tick: the client's own movement, before the server's tick
         * touches it. Null until the ride's first tick.
         */
        Vec3 at;
        boolean ground;
        /** A velocity something else sent this tick (a blow's knockback), as it was before the server's tick damped it. */
        Vec3 blown;
        Vec3 way = Vec3.ZERO;
        double speed, moved, distance, worn;
        /** Ticks ridden, the tick until which the speed just sent is believed over the measured one, and ticks spent too slow. */
        int age, trust, slow;
        final Set<UUID> met = new HashSet<>();
    }

    /** Everyone holding the key. */
    private static final Transient<Ride> HELD = Transient.create();

    static boolean act(ServerPlayer p) {
        Casts.armed();
        HELD.put(p.getUUID(), new Ride());
        if (CombatState.of(p).phase() == CombatPhase.SLIDE) {
            Vec3 moved = p.getKnownMovement().multiply(1, 0, 1);
            start(p, moved.lengthSqr() > 1e-4 ? moved.normalize() : Vec3.directionFromRotation(0, p.getYRot()));
        }
        return true;
    }

    /** A slide going {@code way} has just begun. @return whether a held surf took it over. */
    public static boolean slid(ServerPlayer p, Vec3 way) {
        return HELD.get(p.getUUID()) != null && start(p, way);
    }

    /** Whether {@code p} is surfing on what {@code hand} holds, which then neither strikes nor guards. */
    public static boolean holds(Player p, InteractionHand hand) {
        int flag = p.getData(FCombat.SURF);
        return flag != 0 && Surfing.hand(flag) == hand;
    }

    private static boolean start(ServerPlayer p, Vec3 way) {
        Ride r = HELD.get(p.getUUID());
        int flag = Features.shield(p.getOffhandItem()) ? 2 : Features.shield(p.getMainHandItem()) ? 1 : 0;
        if (r == null || flag == 0 || p.getData(FCombat.SURF) != 0 || barred(p) != null)
            return false;
        CombatState s = CombatState.of(p);
        double slide = Mth.lerp((double) s.ticksLeft() / DefenceTuning.SLIDE_TICKS, DefenceTuning.SLIDE_SLOW, DefenceTuning.SLIDE_FAST);
        double speed = Math.min(DefenceTuning.SURF_TOP, Math.max(slide, p.getKnownMovement().horizontalDistance()));
        if (s.phase() == CombatPhase.SLIDE)
            CombatState.set(p, new CombatState(CombatPhase.IDLE, 0, 0, s.iFrames()));
        r.level = p.serverLevel();
        r.at = null;
        r.blown = null;
        r.way = way;
        r.distance = r.worn = r.moved = 0;
        r.age = r.slow = 0;
        r.trust = lag(p);
        r.met.clear();
        p.setData(FCombat.SURF, flag);
        var step = p.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null)
            step.addOrUpdateTransientModifier(new AttributeModifier(STEP, DefenceTuning.SURF_STEP, AttributeModifier.Operation.ADD_VALUE));
        if (p.isUsingItem() && p.getUseItem().getUseAnimation() == UseAnim.BLOCK)
            p.stopUsingItem();
        send(p, r, speed);
        Feedback.LOGGER.info("[surf] {} on: hand {}, face friction {}, speed {}", p.getScoreboardName(), Surfing.hand(flag),
                Surfing.faceFriction(p.getItemInHand(Surfing.hand(flag))), speed);
        return true;
    }

    /** Ticks for a velocity sent to {@code p} to show in where they are. */
    private static int lag(ServerPlayer p) {
        return 2 + p.connection.latency() / 50;
    }

    /** Sets the ride's speed and tells the surfer's client. */
    private static void send(ServerPlayer p, Ride r, double speed) {
        r.speed = speed;
        r.trust = r.age + lag(p);
        // the height is the client's own: the server's copy is stale, and would cut a hop short
        p.setDeltaMovement(r.way.x * speed, p.getKnownMovement().y, r.way.z * speed);
        p.hurtMarked = true;
    }

    private static void keep(ServerPlayer p, Ride r) {
        p.setDeltaMovement(r.way.x * r.speed, p.getDeltaMovement().y, r.way.z * r.speed);
    }

    /** Whoever the ride has met may be met again. */
    static void forget(ServerPlayer p) {
        Ride r = HELD.get(p.getUUID());
        if (r != null)
            r.met.clear();
    }

    /** Why {@code p} cannot be on a shield now, or null. */
    private static String barred(ServerPlayer p) {
        CombatPhase phase = CombatState.of(p).phase();
        if (!p.isAlive() || p.isSpectator())
            return "dead";
        if (p.isPassenger())
            return "riding";
        if (p.getAbilities().flying || p.isFallFlying())
            return "flying";
        if (p.isInWater() || p.isInLava())
            return "fluid";
        if (phase == CombatPhase.STAGGER)
            return "staggered";
        if (phase == CombatPhase.ROLL || phase == CombatPhase.ROLL_RECOVERY)
            return "roll";
        return null;
    }

    private static boolean tick(ServerPlayer p) {
        if (p.isAlive())
            return true;
        letGo(p);
        return false;
    }

    private static void letGo(ServerPlayer p) {
        end(p, "key");
        HELD.remove(p.getUUID());
    }

    /** Steps {@code p} off, with the speed they have. Leaves the key held, so another slide rides again. */
    private static void end(ServerPlayer p, String why) {
        if (p.getData(FCombat.SURF) == 0)
            return;
        p.setData(FCombat.SURF, 0);
        var step = p.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null)
            step.removeModifier(STEP);
        Ride r = HELD.get(p.getUUID());
        Snowplow.end(p, r == null ? Vec3.ZERO : r.way);
        Feedback.LOGGER.info("[surf] {} off: {}, {} blocks", p.getScoreboardName(), why, r == null ? 0 : Math.round(r.distance));
    }

    @SubscribeEvent
    public static void onBeforeTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.getData(FCombat.SURF) == 0)
            return;
        Ride r = HELD.get(p.getUUID());
        if (r == null)
            return;
        r.blown = p.hurtMarked ? p.getDeltaMovement() : null;
        Vec3 step = r.at == null ? Vec3.ZERO : p.position().subtract(r.at).multiply(1, 0, 1);
        r.at = p.position();
        r.ground = p.onGround();
        r.moved = step.length();
        if (r.moved > 1e-3 && r.moved <= DefenceTuning.SURF_TELEPORT)
            r.way = step.scale(1 / r.moved);
    }

    @SubscribeEvent
    public static void onAfterTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.getData(FCombat.SURF) == 0 || Grind.riding(p))
            return;
        Ride r = HELD.get(p.getUUID());
        String off = r == null ? "gone" : p.serverLevel() != r.level ? "dimension" : r.moved > DefenceTuning.SURF_TELEPORT ? "teleport" : barred(p);
        ItemStack shield = p.getItemInHand(Surfing.hand(p.getData(FCombat.SURF)));
        if (off == null && !Features.shield(shield))
            off = "shield";
        if (off != null) {
            end(p, off);
            return;
        }
        if (r.at == null)
            return;
        if (r.blown != null)
            p.setDeltaMovement(r.blown);
        r.age++;
        r.distance += r.moved;
        if (r.age > r.trust) {
            // a quarter of the last step, not all of it: a tick may bring no movement packet, or two
            double was = r.speed;
            r.speed = (3 * r.speed + Math.min(r.moved, DefenceTuning.SURF_TOP)) / 4;
            if (r.moved < was / 2 && walled(p, r)) {
                end(p, "wall");
                return;
            }
        }
        r.slow = r.age > DefenceTuning.SURF_GRACE + lag(p) && r.speed < DefenceTuning.SURF_LEAST ? r.slow + 1 : 0;
        if (r.slow >= DefenceTuning.SURF_SLOW_TICKS) {
            end(p, "slow");
            return;
        }
        if (r.speed >= DefenceTuning.SURF_RAM_LEAST && ram(p, r))
            return;
        if (r.ground)
            wear(p, r, shield); // the last point breaks nothing: the next tick finds no shield and steps off
        if (r.blown == null)
            keep(p, r);
        Snowplow.tick(p, r.way, r.speed);
    }

    /** A face of blocks ahead that no step gets over. */
    private static boolean walled(ServerPlayer p, Ride r) {
        AABB ahead = p.getBoundingBox().move(r.at.subtract(p.position())).move(r.way.x * 0.1, 0.01, r.way.z * 0.1);
        return !p.level().noCollision(p, ahead) && !p.level().noCollision(p, ahead.move(0, p.maxUpStep(), 0));
    }

    /** A point of wear for so many blocks of hard ground, sooner on ground harder than the face. */
    private static void wear(ServerPlayer p, Ride r, ItemStack shield) {
        Surfing.Ground g = Surfing.under(p);
        if (!g.hard())
            return;
        var face = Boot.wearingMaterial(shield);
        St own = face == null ? g.st() : face.hardness();
        r.worn += r.moved * (1 + Mth.clamp(g.st().value() / Math.max(0.1f, own.value()) - 1, 0, DefenceTuning.SURF_WEAR_OVER_MOST));
        if (r.worn < DefenceTuning.SURF_WEAR_BLOCKS)
            return;
        r.worn -= DefenceTuning.SURF_WEAR_BLOCKS;
        shield.hurtAndBreak(ModularStacks.cap(shield, 1), p, p.getData(FCombat.SURF) == 1 ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
    }

    /** Every body newly met, thrown aside by your mass and speed; each costs speed by its weight. @return whether the ride ended on one. */
    private static boolean ram(ServerPlayer p, Ride r) {
        Vec3 way = r.way;
        double reach = DefenceTuning.SURF_RAM_REACH;
        // from where you were to what is ahead, so nothing is passed over at speed
        Vec3 mid = r.at.add(way.scale((reach - r.speed) / 2)).add(0, 0.6, 0);
        for (LivingEntity e : Casts.near(p, mid, (reach + r.speed) / 2 + 0.3)) {
            if (e == p.getVehicle() || e.getVehicle() == p || !r.met.add(e.getUUID()))
                continue;
            if (e instanceof ServerPlayer catcher && Catching.take(catcher, p, way.scale(r.speed))) {
                end(p, "caught");
                return true;
            }
            double speed = r.speed;
            float mine = BodyMass.of(p) + BodyMass.worn(p), theirs = BodyMass.of(e) + BodyMass.worn(e);
            boolean stops = Unmoved.on(e) || theirs > mine * DefenceTuning.SURF_RAM_STOP;
            boolean carried = !stops && Snowplow.takes(p, e);
            io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.by(p, p.getItemInHand(Surfing.hand(p.getData(FCombat.SURF))),
                    () -> strike(p, e, way, speed, mine, theirs, carried));
            double left = stops ? 0 : speed * mine / (mine + theirs * DefenceTuning.SURF_RAM_DRAG);
            send(p, r, left);
            Feedback.LOGGER.info("[surf] {} rams {}: {} Mu into {} Mu, speed {} to {}", p.getScoreboardName(), e.getName().getString(),
                    mine, theirs, speed, left);
            if (stops) {
                end(p, "stopped");
                return true;
            }
        }
        return false;
    }

    static void strike(ServerPlayer p, LivingEntity t, Vec3 way, double speed, float mine, float theirs, boolean carried) {
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p),
                (float) (DefenceTuning.SURF_RAM_DAMAGE * speed * Mth.clamp(mine / ParryTuning.PLAYER_MASS, 1f, 2f)));
        if (Casts.stagger(p, t, new Work((float) (mine * speed * FTuning.GRAVITY_BLOCKS_PER_S2))))
            StateMoves.land(p, "shield_surf", t);
        if (carried)
            return;
        // mostly off the line, to whichever side the body already is
        Vec3 aside = new Vec3(-way.z, 0, way.x);
        if (t.position().subtract(p.position()).dot(aside) < 0)
            aside = aside.scale(-1);
        Vec3 dir = aside.add(way.scale(0.4)).normalize();
        double v = Mth.clamp(speed * mine / Math.max(1f, theirs) + 0.2, 0.2, DefenceTuning.SURF_RAM_FLING);
        Casts.fling(t, dir.x * v, Math.min(0.35, v * 0.35), dir.z * v);
        ServerLevel lv = p.serverLevel();
        Vec3 c = t.getBoundingBox().getCenter();
        CastFx.shards(lv, c, CastFx.STEEL, 1f, 6);
        CastFx.sound(lv, c, FSounds.CAST_PUNCH.get(), 1f, 0.7f);
    }

    /** No guard while surfing. */
    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player p && p.getData(FCombat.SURF) != 0 && event.getItem().getUseAnimation() == UseAnim.BLOCK)
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStrike(AttackEntityEvent event) {
        if (holds(event.getEntity(), InteractionHand.MAIN_HAND))
            event.setCanceled(true);
    }
}
