// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The three unlocks of the melee-and-tether tree, each checked through {@link Skills#unlocked} on the
 * server and each keyed on the main-hand weapon's baked family (never an item id), fired by a blow that
 * landed ({@code LivingDamageEvent.Post}, so a parried or dodged blow earns nothing):
 * <ul>
 * <li><b>blade_flourish</b>: a blade hit takes {@link MeleeTuning#FLOURISH_SHAVE} ticks off the cooldown
 * running on the fighter, so a strike flows into the next roll, parry or kick.</li>
 * <li><b>mace_quake</b>: a full-weight blow of any weapon (damage over {@link MeleeTuning#QUAKE_MIN_DAMAGE}) shakes the ground; every other body within
 * {@link MeleeTuning#QUAKE_RADIUS} is shoved and staggered by the blow's impact over its own stand-in mass,
 * the parry's formula, so a golem shrugs it off.</li>
 * <li><b>spear_vault</b>: a sprinting wielder whose thrust lands is carried up and over the target.</li>
 * </ul>
 * Off-hand strikes do not trigger these (they pay no melee points either).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MeleeMoves {

    /** Earliest game tick each player may vault again. */
    private static final io.github.soundgoodizerfan.feedback.core.Transient<Long> NEXT_VAULT = io.github.soundgoodizerfan.feedback.core.Transient.create(1200);

    private MeleeMoves() {
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK) || event.getNewDamage() <= 0f)
            return;
        LivingEntity target = event.getEntity();
        String shape = WeaponProfile.shape(player.getMainHandItem());
        if ("blade".equals(shape) && Skills.unlocked(player, SkillKey.BLADE_FLOURISH)) {
            CombatState s = CombatState.of(player);
            if (s.phase() == CombatPhase.IDLE && s.ticksLeft() > 0)
                CombatState.set(player, new CombatState(CombatPhase.IDLE, Math.max(0, s.ticksLeft() - MeleeTuning.FLOURISH_SHAVE), 0, s.iFrames()));
        }
        // Any blow that carries the energy, not a mace in particular: a maul, a greatsword, a gauntlet, a gun's butt.
        if (event.getNewDamage() >= MeleeTuning.QUAKE_MIN_DAMAGE && Skills.unlocked(player, SkillKey.MACE_QUAKE)) {
            float impact = event.getNewDamage() * ParryTuning.WORK_PER_DAMAGE;
            for (LivingEntity near : target.level().getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(MeleeTuning.QUAKE_RADIUS),
                    e -> e != player && e != target && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e))) {
                near.knockback(MeleeTuning.QUAKE_KNOCK, target.getX() - near.getX(), target.getZ() - near.getZ());
                CombatTicker.stagger(near, ParryTuning.staggerTicks(new Work(impact), ParryTuning.standInMass(near)), ParryTuning.STAGGER_SLOW);
                io.github.soundgoodizerfan.feedback.combat.cast.Combo.land(player, SkillKey.MACE_QUAKE, near);
                io.github.soundgoodizerfan.feedback.combat.skill.Rearms.on(player, io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Rearm.STAGGER);
            }
        }
        if (Strike.stabs(player, player.getMainHandItem()) && player.isSprinting() && player.onGround()
                && player.level().getGameTime() >= NEXT_VAULT.getOrDefault(player.getUUID(), 0L)
                && Skills.unlocked(player, SkillKey.SPEAR_VAULT)) {
            NEXT_VAULT.put(player.getUUID(), player.level().getGameTime() + MeleeTuning.VAULT_COOLDOWN);
            Vec3 fwd = player.getLookAngle().multiply(1, 0, 1).normalize();
            player.setDeltaMovement(fwd.x * MeleeTuning.VAULT_FORWARD, MeleeTuning.VAULT_UP, fwd.z * MeleeTuning.VAULT_FORWARD);
            player.hurtMarked = true;
        }
    }
}
