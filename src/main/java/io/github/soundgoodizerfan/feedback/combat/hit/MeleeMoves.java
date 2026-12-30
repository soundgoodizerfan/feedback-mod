// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.StateMoves;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Style.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import io.github.soundgoodizerfan.feedback.combat.skill.Stat;
import io.github.soundgoodizerfan.feedback.combat.skill.Stats;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Ground shock: a blow heavy enough to carry the energy, from a heavy weapon in either hand, shakes the ground; every other body near the struck one is
 * shoved and staggered by the blow's impact over its own mass, so a golem shrugs it off.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MeleeMoves {

    /** STAND-INS: the damage a blow needs, the blocks around the struck body it shakes and how hard it shoves. */
    private static final float MIN_DAMAGE = 5f, KNOCK = 0.4f;
    private static final double RADIUS = 2.5;
    /** STAND-IN: ticks before the ground shakes again. */
    private static final int EVERY = 60;

    private MeleeMoves() {
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        var source = event.getSource();
        if (event.getNewDamage() < MIN_DAMAGE || !(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK) || io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() || !Skills.owned(player, SkillKey.GROUND_SHOCK)
                || !Features.heavy(Stances.bare(player) ? ItemStack.EMPTY : StrikeSource.weapon(player, source)) // the hand that struck, not the main one
                || !Rearms.ready(player, SkillKey.GROUND_SHOCK))
            return;
        LivingEntity target = event.getEntity();
        Work impact = new Work(event.getNewDamage() * ParryTuning.WORK_PER_DAMAGE * (1f + Stats.of(player, Stat.STAGGER)));
        for (LivingEntity near : target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(RADIUS + Stats.of(player, Stat.GROUND_REACH)),
                e -> e != player && e != target && e.isAlive() && !e.isSpectator() && !Allies.of(player, e)
                        && !(e instanceof Player other && !player.canHarmPlayer(other)))) {
            Rearms.spendFor(player, SkillKey.GROUND_SHOCK, EVERY); // only a shock that reached somebody is spent
            near.knockback(KNOCK, target.getX() - near.getX(), target.getZ() - near.getZ());
            int ticks = ParryTuning.staggerTicks(impact, ParryTuning.standInMass(near));
            if (ticks <= 0)
                continue;
            CombatTicker.stagger(near, ticks, ParryTuning.STAGGER_SLOW);
            StateMoves.land(player, SkillKey.GROUND_SHOCK, near);
            Rearms.on(player, Rearm.STAGGER);
        }
    }
}
