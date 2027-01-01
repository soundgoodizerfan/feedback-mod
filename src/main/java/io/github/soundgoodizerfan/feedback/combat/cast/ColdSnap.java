// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Weakness;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.suit.PumpDrive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Cold Snap: the heat pump draws the heat out of a body. It slows; a wet one freezes where it stands, and stays wet. The heat goes into the metal
 * weapon in the fighter's hand, hot enough then for {@link SteamBurst}, or into the suit when there is none.
 */
final class ColdSnap {

    private ColdSnap() {
    }

    static boolean act(ServerPlayer p) {
        PumpDrive d = Pumps.drive(p, SkillKey.COLD_SNAP);
        if (d == null)
            return false;
        LivingEntity t = Casts.ahead(p, PumpTuning.SNAP_REACH, PumpTuning.SNAP_AIM);
        if (t == null || !p.hasLineOfSight(t))
            return Casts.refuse(p, "pump_aim");
        if (Unmoved.on(t) || t.getType().is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES))
            return Casts.refuse(p, "pump_cold");
        d.run(p, PumpTuning.SNAP_EU);
        boolean wet = Weakness.wet(t);
        float k = Math.min(1f, d.power());
        int ticks = Math.max(1, Math.round(Disorder.lasts(p, Casts.span(p, !wet ? PumpTuning.SNAP_DRY : t instanceof Player ? PumpTuning.SNAP_PLAYER : PumpTuning.SNAP_WET)) * k));
        if (wet) {
            FightStates.put(t, FightState.PINNED, ticks, p);
            Hobble.put(t, ticks, 1);
            Casts.fling(t, 0, Math.min(0, t.getDeltaMovement().y), 0);
        } else
            Hobble.slow(t, ticks, PumpTuning.SNAP_SLOW);
        t.clearFire();
        t.setTicksFrozen(Math.max(t.getTicksFrozen(), t.getTicksRequiredToFreeze() - 1)); // the look of it, a tick short of the harm
        StateMoves.land(p, SkillKey.COLD_SNAP, t);
        boolean weapon = heat(p, d.power());
        if (!weapon)
            PumpDrive.store(p, new Tu(PumpTuning.SNAP_SUIT * k));

        Vec3 c = t.getBoundingBox().getCenter(), hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.4, 0);
        CastFx.streak(p.serverLevel(), c, hand, CastFx.EMBER, 0.06f, 10);
        CastFx.shards(p.serverLevel(), c, CastFx.ICE, wet ? 1.4f : 0.9f, 10);
        p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y, c.z, wet ? 30 : 14, t.getBbWidth() / 2, t.getBbHeight() / 3, t.getBbWidth() / 2, 0.02);
        CastFx.sound(p.serverLevel(), c, wet ? SoundEvents.GLASS_BREAK : SoundEvents.PLAYER_HURT_FREEZE, 0.9f, wet ? 0.7f : 1.1f);
        Feedback.LOGGER.info("[snap] {} on {}: wet {}, {} ticks, power {}, into the {}", p.getScoreboardName(), t.getName().getString(), wet, ticks, d.power(), weapon ? "weapon" : "suit");
        return true;
    }

    /** Puts what was drawn off in the weapon, if it is metal and not already hotter. */
    private static boolean heat(ServerPlayer p, float power) {
        ItemStack held = p.getMainHandItem();
        Material m = held.isEmpty() ? null : Coils.of(held);
        if (m == null || m.kind().filter(k -> k == Material.Kind.METAL).isEmpty() || held.getMaxStackSize() > 1)
            return false;
        float to = ItemHeat.warmLine(p.level()) + PumpTuning.SNAP_TU * power;
        if (ItemHeat.get(held, p.level()).value() >= to)
            return false;
        ItemHeat.set(held, new Tu(to), p.level());
        return true;
    }
}
