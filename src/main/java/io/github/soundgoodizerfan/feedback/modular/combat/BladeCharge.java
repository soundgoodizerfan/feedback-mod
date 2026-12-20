// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.combat;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.modular.bake.SpringPart;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait.Params;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.core.FTuning;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.net.ChargeStagePayload;

import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The thrust every pointed build has (design from the Backported Spears port, CC0, written afresh; nothing is copied).
 *
 * <p><b>Jab</b>: an ordinary stab. A long weapon is clumsy point blank: inside {@code min_range} blocks the blow loses
 * damage, the more the longer its reach ({@link ModularTuning#CLOSE_PENALTY}).
 *
 * <p><b>Charge</b>: hold the use key (standing; sneak and hold throws a balanced build instead, and a guard or spring
 * on the weapon takes the key) and run at things. While held, every living thing in the point's line between
 * {@code min_range} and {@code charge_reach} that closes fast enough is struck once, its damage by the closing speed,
 * the weapon's mass and its stab fit ({@link ModularTuning#CHARGE_REFERENCE_FIT}). From {@code knockback_speed} the
 * target is knocked back; in the first stage a rider is dismounted. The client sends {@code ChargePayload} on every
 * change of the key and as a heartbeat while it is held.
 *
 * <p><b>Stages</b> by ticks held: engaged (damage, knockback, dismount), tired (damage, knockback), disengaged (damage
 * only), then it ends; each shortened by a loose joint, floored at a quarter.
 *
 * <p><b>Cost</b>: a point held out hits only at speed, a hit costs {@code 1 + relative speed / wear_speed} points of
 * wear, and the charge ends by itself.
 *
 * <p><b>Tines and barb</b> (axes of the spear head): more tines spread the thrust, so every stab is cut by
 * {@link #tineFactor} and lands in a wider cone, on up to {@code tines} things at once. A barb tears the wound, pulls the
 * target toward the wielder and holds the weapon up while it is worked free.
 *
 * <p>Animation: client-only ({@code client/ChargeClient}).
 * <b>[OPEN]</b>: hitbox inflation and attacking through non-solid blocks (both need client-side picking).
 */
public final class BladeCharge {

    /** The charge's numbers: placeholders. */
    private static final Params PARAMS = new Params(Map.of("min_range", 2f, "charge_reach", 4.5f, "min_speed", 4.6f, "knockback_speed", 5.1f,
            "damage_mult", 0.6f, "ref_mass", 2f, "engaged", 40f, "tired", 30f, "disengaged", 30f, "wear_speed", 6f));

    /** One wielder's charge: ticks held, who has been struck, and last tick's positions. */
    private static final class Charge {
        int ticks;
        int stage;
        long beat;
        Vec3 wielder;
        final Set<UUID> struck = new HashSet<>();
        Map<UUID, Vec3> seen = new HashMap<>();
    }

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();

    /** Wielders whose charge ran its course and who have not let go of the key since. */
    private static final Set<UUID> SPENT = new HashSet<>();

    /** True while the charge itself is hurting something, so the jab's close-range rule does not cancel it. */
    private static boolean charging;

    /** True while the jab's other tines are hurting their targets, so they do not fork in turn. */
    private static boolean tining;

    /** The jab's rules, on every stab that lands. */
    private static void jab(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon) {
        Params params = PARAMS;
        // A swung spear is a long blade: the close-range rule, the tines and the barb belong to the thrust.
        if (charging || tining || !Strike.stabs(attacker, weapon))
            return;
        LivingEntity target = event.getEntity();
        Vec3 eye = attacker.getEyePosition();
        float close = 1f - (float) closest(target.getBoundingBox(), eye).distanceTo(eye) / params.get("min_range", 2f);
        ModularFigures figures = ModularStacks.figures(weapon);
        if (close > 0f && figures != null)
            event.setAmount(event.getAmount()
                    * (1f - ModularTuning.CLOSE_PENALTY * close * Mth.clamp(figures.get(Fig.REACH) / ModularTuning.CLOSE_REFERENCE_REACH, 0f, 1f)));
        float tines = tines(weapon);
        float barb = barb(weapon);
        float blow = event.getAmount();
        event.setAmount(blow * tineFactor(tines, target) * (1f + ModularTuning.BARB_TEAR_PER_BARB * barb));
        barbed(attacker, weapon, target, barb);
        int extra = Math.round(tines) - 1;
        if (extra <= 0)
            return;
        Vec3 look = attacker.getLookAngle();
        float reach = params.get("charge_reach", 4.5f);
        List<LivingEntity> caught = attacker.level().getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(reach),
                e -> e != attacker && e != target && e.isAlive() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !attacker.isAlliedTo(e) && closest(e.getBoundingBox(), eye).distanceTo(eye) <= reach
                        && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > cone(tines));
        var source = StrikeSource.of(
                attacker instanceof Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker), attacker, weapon);
        tining = true;
        try {
            caught.stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(attacker))).limit(extra)
                    .forEach(e -> {
                        e.hurt(source, blow * tineFactor(tines, e) * (1f + ModularTuning.BARB_TEAR_PER_BARB * barb));
                        barbed(attacker, weapon, e, barb);
                    });
        } finally {
            tining = false;
        }
    }

    /** The spear head part of {@code weapon}, the front face of it that is one. */
    private static GearBuild.Fill head(ItemStack weapon) {
        GearBuild design = ModularStacks.build(weapon);
        var type = design == null ? null : GearData.known().types().get(design.type());
        if (type == null)
            return null;
        for (String socket : type.heads()) {
            GearBuild.Fill face = design.fill(socket);
            if (face != null && face.part().getPath().equals("blade"))
                return face;
        }
        return null;
    }

    /** The head's tine count (1 for a plain spear). */
    public static float tines(ItemStack weapon) {
        GearBuild.Fill head = head(weapon);
        return head == null ? 1f : Math.max(1f, head.axis("tines", 1f));
    }

    /** The head's barb, 0 for none. */
    public static float barb(ItemStack weapon) {
        GearBuild.Fill head = head(weapon);
        return head == null ? 0f : Math.max(0f, head.axis("barb", 0f));
    }

    /** Whether the build is thrown on release rather than charged: a spring on it, or balanced toward the middle of the haft. */
    public static boolean thrower(ItemStack weapon) {
        if (SpringPart.of(weapon).isPresent())
            return true;
        ModularFigures figures = ModularStacks.figures(weapon);
        return figures != null && figures.get(Fig.BALANCE) < ModularTuning.THROW_BALANCE;
    }

    /**
     * The share of a blow one target takes from a head of {@code tines}: every tine past the first costs a share of the thrust, and
     * the thinner section pierces armour less, by {@code 1 - 1 / sqrt(tines)} of what the target's armour would have stopped.
     */
    public static float tineFactor(float tines, LivingEntity target) {
        float drag = 1f / (1f + ModularTuning.TINE_DRAG * (tines - 1f));
        double armour = target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        float stopped = (float) (armour / (armour + ModularTuning.TINE_ARMOUR_HALF));
        return drag * (1f - (1f - 1f / (float) Math.sqrt(tines)) * stopped);
    }

    /** The look-line match a blow needs to land: dead-on for one tine, wider as tines spread. */
    public static float cone(float tines) {
        return Mth.lerp(Mth.clamp((tines - 1f) / 4f, 0f, 1f), ModularTuning.TINE_CONE_NARROW, ModularTuning.TINE_CONE_WIDE);
    }

    /** A barbed hit pulls the target toward the wielder and holds the weapon up while the barb is worked out. */
    private static void barbed(LivingEntity attacker, ItemStack weapon, LivingEntity target, float barb) {
        if (barb <= 0f)
            return;
        Vec3 toward = attacker.position().subtract(target.position());
        if (toward.lengthSqr() > 1.0E-4) {
            toward = toward.normalize().scale(ModularTuning.BARB_PULL_PER_BARB * barb);
            target.push(toward.x, 0.05, toward.z);
            target.hurtMarked = true;
        }
        if (attacker instanceof Player player)
            player.getCooldowns().addCooldown(weapon.getItem(), Math.round(ModularTuning.BARB_WITHDRAW_TICKS * barb));
    }

    /** Ticks a charge may go without a heartbeat from the client before the server ends it. */
    private static final int BEAT_TIMEOUT = 25;

    /** The stage lengths in ticks, cumulative: engaged, tired, end. Client and server both read them. */
    public static int[] stages(ItemStack weapon, Params params) {
        ModularFigures figures = ModularStacks.figures(weapon);
        float joint = figures == null ? 0f : figures.get(Fig.JOINT);
        float scale = joint <= 0f ? 1f : Mth.clamp(params.get("joint_ref", 0.5f) / joint, 0.25f, 1f);
        int engaged = Math.round(params.get("engaged", 40f) * scale);
        int tired = engaged + Math.round(params.get("tired", 30f) * scale);
        return new int[] {engaged, tired, tired + Math.round(params.get("disengaged", 30f) * scale)};
    }

    /**
     * The charge's numbers if holding use on {@code stack} charges: a point to charge with, and no guard or spring that
     * takes the key instead.
     */
    public static java.util.Optional<Params> of(ItemStack stack) {
        return Strike.pointed(stack) && !ModularStacks.broken(stack) && ModularTraits.useDuration(stack) == 0
                && SpringPart.of(stack).isEmpty() ? java.util.Optional.of(PARAMS) : java.util.Optional.empty();
    }

    /** Whether the style {@code who} strikes {@code stack} with charges on use. */
    private static boolean charges(LivingEntity who, ItemStack stack) {
        var chosen = Strike.of(who, stack);
        return chosen != null && chosen.style().use() == StrikeStyle.Use.CHARGE;
    }

    /** The client holds (or lets go of) the use key. Starts, refreshes or ends the sender's charge. */
    public static void hold(ServerPlayer player, boolean held) {
        if (!held) {
            SPENT.remove(player.getUUID());
            end(player);
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!player.isAlive() || player.isSpectator() || player.isShiftKeyDown() || of(weapon).isEmpty() || !charges(player, weapon)
                || SPENT.contains(player.getUUID()))
            return;
        Charge charge = CHARGES.get(player.getUUID());
        if (charge == null) {
            charge = new Charge();
            charge.wielder = player.position();
            CHARGES.put(player.getUUID(), charge);
            tellStage(player, charge, 1);
        }
        charge.beat = player.level().getGameTime();
    }

    private static void end(ServerPlayer player) {
        Charge charge = CHARGES.remove(player.getUUID());
        if (charge != null)
            tellStage(player, charge, 0);
    }

    private static void tellStage(ServerPlayer player, Charge charge, int stage) {
        if (charge.stage != stage) {
            charge.stage = stage;
            PacketDistributor.sendToPlayersTrackingEntity(player, new ChargeStagePayload(player.getId(), stage));
        }
    }

    private static void tick(ServerPlayer user, Charge charge) {
        ItemStack weapon = user.getMainHandItem();
        Params params = of(weapon).orElse(null);
        if (params == null || !charges(user, weapon) || !user.isAlive() || user.isSpectator() || ModularStacks.broken(weapon)
                || user.level().getGameTime() - charge.beat > BEAT_TIMEOUT) {
            end(user);
            return;
        }
        int[] stages = stages(weapon, params);
        int engaged = stages[0];
        int tired = stages[1];
        if (charge.ticks >= stages[2]) {
            SPENT.add(user.getUUID());
            end(user);
            return;
        }
        tellStage(user, charge, charge.ticks < engaged ? 1 : charge.ticks < tired ? 2 : 3);
        Level level = user.level();

        Vec3 look = user.getLookAngle();
        Vec3 eye = user.getEyePosition();
        float reach = params.get("charge_reach", 4.5f);
        float minRange = params.get("min_range", 2f);
        Vec3 wielderVelocity = user.position().subtract(charge.wielder);
        charge.wielder = user.position();

        Map<UUID, Vec3> now = new HashMap<>();
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(reach + 2),
                e -> e != user && e.isAlive() && !e.isPassengerOfSameVehicle(user));
        for (LivingEntity target : near) {
            Vec3 before = charge.seen.get(target.getUUID());
            now.put(target.getUUID(), target.position());
            if (before == null || charge.struck.contains(target.getUUID()))
                continue;
            Vec3 point = closest(target.getBoundingBox(), eye);
            double distance = point.distanceTo(eye);
            if (distance < minRange || distance > reach || point.subtract(eye).normalize().dot(look) < cone(tines(weapon)))
                continue;
            // blocks a second the two close along the look line; per-tick deltas are x20
            double speed = wielderVelocity.subtract(target.position().subtract(before)).dot(look) * FTuning.TICKS_PER_SECOND;
            if (speed < params.get("min_speed", 4.6f))
                continue;
            charge.struck.add(target.getUUID());
            strike(user, weapon, target, (float) speed, charge.ticks < engaged, charge.ticks < tired, params);
        }
        charge.seen = now;
        charge.ticks++;
    }

    private static void strike(LivingEntity user, ItemStack weapon, LivingEntity target, float speed,
                               boolean dismounts, boolean knocks, Params params) {
        float tines = tines(weapon);
        float barb = barb(weapon);
        float damage = damage(weapon, speed, params) * tineFactor(tines, target) * (1f + ModularTuning.BARB_TEAR_PER_BARB * barb);
        var source = user instanceof Player p ? user.damageSources().playerAttack(p) : user.damageSources().mobAttack(user);
        charging = true;
        try {
            Strike.thrust(() -> target.hurt(source, damage));
        } finally {
            charging = false;
        }
        io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(user instanceof Player pl ? pl : null, "progress/combat/spear_point");
        if (knocks && speed >= params.get("knockback_speed", 5.1f))
            target.knockback(0.4 + 0.05 * speed, Mth.sin(user.getYRot() * Mth.DEG_TO_RAD), -Mth.cos(user.getYRot() * Mth.DEG_TO_RAD));
        if (dismounts && target.isPassenger())
            target.stopRiding();
        barbed(user, weapon, target, barb);
        weapon.hurtAndBreak(ModularStacks.cap(weapon, 1 + (int) (speed / params.get("wear_speed", 6f))), user, EquipmentSlot.MAINHAND);
    }

    /** The charge's damage for a relative speed (blocks a second): the formula in the class javadoc. */
    private static float damage(ItemStack weapon, float speed, Params params) {
        GearBuild design = ModularStacks.build(weapon);
        var type = design == null ? null : GearData.known().types().get(design.type());
        ModularFigures figures = ModularStacks.figures(weapon);
        // The front head's own strike; a build with no head reads 1.
        var front = type == null || type.heads().isEmpty() ? null : design.fill(type.heads().get(0));
        var frontView = front == null ? null : GearBake.View.of(front, GearData.known());
        float strike = frontView == null ? 1f : frontView.strike();
        float mass = figures == null ? params.get("ref_mass", 2f) : figures.get(Fig.MASS);
        float fit = figures == null ? 0f : Mth.clamp(figures.get(StrikeStyle.key("thrust")) / ModularTuning.CHARGE_REFERENCE_FIT,
                ModularTuning.CHARGE_FIT_MIN, ModularTuning.CHARGE_FIT_MAX);
        return params.get("damage_mult", 0.6f) * strike * (float) Math.sqrt(mass / params.get("ref_mass", 2f)) * speed * fit;
    }

    private static Vec3 closest(AABB box, Vec3 p) {
        return new Vec3(Mth.clamp(p.x, box.minX, box.maxX), Mth.clamp(p.y, box.minY, box.maxY), Mth.clamp(p.z, box.minZ, box.maxZ));
    }

    /** The events a trait class cannot hold itself: a charge is dropped with its wielder, and a spear cannot crit. */
    @EventBusSubscriber(modid = Feedback.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            CHARGES.remove(event.getEntity().getUUID());
            SPENT.remove(event.getEntity().getUUID());
        }

        @SubscribeEvent
        public static void onTick(PlayerTickEvent.Post event) {
            if (!CHARGES.isEmpty() && event.getEntity() instanceof ServerPlayer player) {
                Charge charge = CHARGES.get(player.getUUID());
                if (charge != null)
                    tick(player, charge);
            }
        }

        @SubscribeEvent
        public static void onDeath(LivingDeathEvent event) {
            CHARGES.remove(event.getEntity().getUUID());
            SPENT.remove(event.getEntity().getUUID());
        }

        @SubscribeEvent
        public static void onCrit(CriticalHitEvent event) {
            if (Strike.stabs(event.getEntity(), event.getEntity().getMainHandItem()))
                event.setCriticalHit(false);
        }

        public static void onStab(LivingIncomingDamageEvent event) {
            if (!charging && !tining && event.getSource().getDirectEntity() instanceof LivingEntity attacker && !attacker.level().isClientSide) {
                ItemStack weapon = StrikeSource.weapon(attacker, event.getSource());
                if (Strike.stabs(attacker, weapon))
                    jab(event, attacker, weapon);
            }
        }
    }
}
