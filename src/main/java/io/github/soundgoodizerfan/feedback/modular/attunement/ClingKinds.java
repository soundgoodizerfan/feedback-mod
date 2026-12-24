// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import static io.github.soundgoodizerfan.feedback.modular.attunement.AttunementKinds.onStrike;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of the Cling effect (friction), every figure from the
 * part material's friction. Weapon: {@code stick}, a landed blow slows the target, longer for a grippier material;
 * {@code slick} (the mirror), the target is knocked further, more for a slipperier one. A plate does the same to
 * whoever strikes the wearer ({@code stick_attacker}, {@code slick_attacker}); on boots a sticky plate brakes a slide on slippery ground when
 * the wearer is not pushing, and a slick one lets them skate faster on any ground and brakes poorly. A grip with {@code stick_wielder}
 * cannot leave the hand; one with {@code slick_wielder} may slip out of it on a blow ({@link HoldKinds}). Nothing wears. Not built: keeping speed uphill (grip).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ClingKinds {

    /** Friction assumed for a material that states none. [OPEN] until played */
    private static final float DEFAULT_FRICTION = 0.5f;
    /** Slow: ticks per friction per level, cap, and the Slowness amplifier. [OPEN] until played */
    private static final int SLOW_TICKS = 60, SLOW_CAP = 200, SLOW_AMP = 1;
    /** Slick: knockback per level, times (SLICK_REF - friction), floored at zero. [OPEN] until played */
    private static final float SLICK_KNOCKBACK = 0.6f, SLICK_REF = 1.5f;
    /** Ground friction above which a block is slippery (ice is 0.98, stone 0.6). */
    private static final float SLIPPERY = 0.7f;
    /** Grip: share of a slide braked per update, per friction per level, cap. [OPEN] until played */
    private static final float BRAKE = 0.15f, BRAKE_CAP = 0.6f;
    /** Slick soles: speed gain per update per level, horizontal speed it stops at, and the coast gain when not pushing. [OPEN] until played */
    private static final double SKATE_GAIN = 0.05, SKATE_CAP = 0.45, COAST_GAIN = 1.3;
    /** Ticks between boot updates. */
    private static final int PERIOD = 2;

    private ClingKinds() {
    }

    private static float friction(io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.Attunement a) {
        return a.material().mechanical().friction().orElse(DEFAULT_FRICTION);
    }

    public static void register() {
        onStrike("stick", (event, a) -> slow(event.getEntity(), a));
        AttunementKinds.onStruck("stick_attacker", ClingKinds::slow);
        // A blow skids off a slick plate and carries whoever dealt it back the way they came.
        AttunementKinds.onStruck("slick_attacker", (attacker, a) -> {
            float kb = SLICK_KNOCKBACK * a.level() * Math.max(0f, SLICK_REF - friction(a));
            if (kb > 0)
                attacker.knockback(kb, attacker.getLookAngle().x, attacker.getLookAngle().z);
        });
        onStrike("slick", (event, a) -> {
            float kb = SLICK_KNOCKBACK * a.level() * Math.max(0f, SLICK_REF - friction(a));
            var attacker = event.getSource().getEntity();
            LivingEntity victim = event.getEntity();
            if (kb > 0 && attacker != null)
                victim.knockback(kb, attacker.getX() - victim.getX(), attacker.getZ() - victim.getZ());
        });
    }

    private static void slow(LivingEntity target, io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.Attunement a) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(SLOW_CAP, (int) (SLOW_TICKS * friction(a) * a.level())), SLOW_AMP));
    }

    /** Walking speed a slick boot adds on a soul block at one level and what each more adds (vanilla Soul Speed's). */
    private static final double SOUL = 0.0405, SOUL_PER_LEVEL = 0.0105;
    private static final net.minecraft.resources.ResourceLocation SOUL_ID = Feedback.id("cling_soul");

    /** Nothing in soul sand gets a hold on a slick boot: it does not slow the wearer, who runs faster there. */
    private static void soul(Player p) {
        int level = TideKinds.level(p.getItemBySlot(EquipmentSlot.FEET), "slick_attacker", p);
        // In the air what the last step gave lasts, but not once the boots are off.
        if (level > 0 && !p.onGround())
            return;
        if (!p.level().getBlockState(p.getBlockPosBelowThatAffectsMyMovement()).is(net.minecraft.tags.BlockTags.SOUL_SPEED_BLOCKS))
            level = 0;
        TideKinds.sync(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, SOUL_ID, level > 0 ? SOUL + SOUL_PER_LEVEL * (level - 1) : 0);
        TideKinds.sync(p, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_EFFICIENCY, SOUL_ID, level > 0 ? 1 : 0);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!p.level().isClientSide && p.tickCount % PERIOD == 0)
            soul(p);
        if (p.level().isClientSide || p.tickCount % PERIOD != 0 || !p.onGround() || p.getItemBySlot(EquipmentSlot.FEET).isEmpty())
            return;
        boolean pushing = p.zza != 0 || p.xxa != 0;
        var d = p.getDeltaMovement();
        double speed = d.horizontalDistance();
        for (var a : io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.attunements(p.getItemBySlot(EquipmentSlot.FEET), p)) {
            double k = 1;
            if (a.kind().equals("stick_attacker") && !pushing && speed > 0.02
                    && p.level().getBlockState(p.getBlockPosBelowThatAffectsMyMovement()).getFriction(p.level(), p.getBlockPosBelowThatAffectsMyMovement(), p) > SLIPPERY)
                k = 1 - Math.min(BRAKE_CAP, BRAKE * friction(a) * a.level());
            else if (a.kind().equals("slick_attacker"))
                k = pushing ? (speed < SKATE_CAP ? 1 + SKATE_GAIN * a.level() : 1) : (speed > 0.02 ? COAST_GAIN : 1);
            if (k != 1) {
                p.setDeltaMovement(d.x * k, d.y, d.z * k);
                p.hurtMarked = true;
                return;
            }
        }
    }
}
