// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.world.entity.projectile.Projectile;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.combat.tether.Tethers;
import io.github.soundgoodizerfan.feedback.combat.tether.Tether;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/** Brace, always on once owned (a stance, not a cast): while crouched, knockback cannot move you and every blow from in front is held by your mass (armour counts) against the attacker's; the held share goes into the attacker as stagger and the held weapon wears for it. A springy guard also throws whoever strikes it by hand back off it, and staggers them less. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Brace {

    private Brace() {
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onBraced(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !braced(p)
                || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == p || foe.distanceToSqr(p) > 36
                || Vec3.directionFromRotation(0, p.getYRot()).dot(foe.position().subtract(p.position())) < 0) // from behind
            return;
        float mine = BodyMass.of(p) + BodyMass.worn(p), theirs = BodyMass.of(foe) + BodyMass.worn(foe);
        float with = BackToBack.support(p);
        mine += with;
        float held = event.getAmount() * Mth.clamp(mine / (mine + theirs), 0.3f, with > 0f ? RallyTuning.BACKED_HOLD : 0.6f);
        event.setAmount(event.getAmount() - held);
        Touch guard = event.getSource().getDirectEntity() == foe && !Allies.of(p, foe) ? Touch.guard(p) : null;
        boolean sprung = guard != null && guard.springy();
        stagger(p, foe, new Work(held * ParryTuning.WORK_PER_DAMAGE * (sprung ? DefenceTuning.BRACE_BOUNCE_STAGGER : 1f)));
        if (sprung) {
            bounce(p, foe, Math.min(1f, mine / theirs));
            guard.spend(p);
        }
        ItemStack weapon = p.getMainHandItem();
        if (weapon.isDamageableItem())
            weapon.hurtAndBreak(Math.max(1, (int) (held / 4)), p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        ServerLevel lv = p.serverLevel();
        Vec3 clash = p.position().add(0, 1.2, 0).add(foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.8));
        CastFx.shards(lv, clash, 0xFFFFFF, 1.1f, 6);
        CastFx.pulse(lv, clash, foe.position().subtract(p.position()).multiply(1, 0, 1), CastFx.STEEL, 1.2f, 7);
        CastFx.sound(lv, clash, FSounds.CAST_GUARD.get(), 1f, 0.8f);
    }

    /** Throws {@code foe} off along the line between the two, the faster they came the harder, the heavier they are the less. */
    private static void bounce(ServerPlayer p, LivingEntity foe, float mass) {
        Vec3 away = foe.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        double closing = Math.max(0, -foe.getDeltaMovement().dot(away));
        double v = Mth.clamp(closing * DefenceTuning.BRACE_BOUNCE_OF_CLOSING, DefenceTuning.BRACE_BOUNCE_MIN, DefenceTuning.BRACE_BOUNCE_MAX) * mass;
        // A tick on: the attacker's own blow slows them after this one is judged.
        Casts.later(p, 1, () -> Casts.fling(foe, away.x * v, DefenceTuning.BRACE_BOUNCE_LIFT * mass, away.z * v));
    }

    /** Braced is crouching with the skill: the player's own stance, so there is no window or key. */
    public static boolean braced(net.minecraft.world.entity.player.Player p) {
        return p.isShiftKeyDown() && Skills.unlocked(p, SkillKey.BRACE);
    }

    /** A braced fighter cannot be shoved. */
    @SubscribeEvent
    public static void onKnockback(net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && braced(p))
            event.setCanceled(true);
    }

    /** STAND-IN: the jolt that breaks a hold, a kick's worth. */
    private static final Work BREAK_WORK = new Work(300f);

    private static final Set<UUID> CROUCHED = new HashSet<>();

    /** Break free: the tick a fighter crouches into a Brace throws off what holds them. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (!p.isShiftKeyDown())
            CROUCHED.remove(p.getUUID());
        else if (CROUCHED.add(p.getUUID()) && p.hasData(FCombat.TETHERS) && Skills.unlocked(p, SkillKey.BREAK_FREE) && free(p, p)) {
            Vec3 at = p.position().add(0, 1, 0);
            CastFx.shards(p.serverLevel(), at, 0xFFFFFF, 1.2f, 6);
            CastFx.pulse(p.serverLevel(), at, Vec3.ZERO, CastFx.STEEL, 1.1f, 7);
            CastFx.sound(p.serverLevel(), at, FSounds.CAST_WHOOSH.get(), 0.9f, 1.2f);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CROUCHED.remove(event.getEntity().getUUID());
    }

    /** The ropes on {@code body} but that of their own grapple. */
    private static java.util.List<Tether> ropes(LivingEntity body) {
        return body.getData(FCombat.TETHERS).all().stream()
                .filter(t -> t.reelRate() != Tether.CARRY && t.reelRate() != Tether.SWING && !(((ServerLevel) body.level()).getEntity(t.sourceId()) instanceof Projectile own && own.getOwner() == body)).toList();
    }

    /** Whether anything but their own grapple holds {@code body}. */
    static boolean roped(LivingEntity body) {
        return !ropes(body).isEmpty();
    }

    /** {@code helper} drops every rope on {@code body} but that of their own grapple, jolting whoever held one, unless that is an ally. False if nothing held them. */
    static boolean free(ServerPlayer helper, LivingEntity body) {
        var ropes = ropes(body);
        for (Tether t : ropes) {
            if (t.anchor() instanceof Tether.Anchor.OnEntity on && body.level().getEntity(on.entityId()) instanceof LivingEntity holder) {
                if (holder instanceof ServerPlayer grabber && Grabbing.held(grabber) == body)
                    Grabbing.drop(grabber);
                if (!Allies.of(helper, holder))
                    stagger(helper, holder, BREAK_WORK);
            }
            Tethers.remove(body, t.sourceId());
        }
        return !ropes.isEmpty();
    }
}
