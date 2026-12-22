// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.combat.cast.StateMoves;
import io.github.soundgoodizerfan.feedback.combat.cast.PointBlank;
import io.github.soundgoodizerfan.feedback.combat.cast.Disorder;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;


import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The skill riders that read a gun's own figures or a held item's heat: Point blank, Planted's cooler spread, Searing strike; and what counts as braced on terrain. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class GunFu {

    private GunFu() {
    }

    // --- terrain reads -------------------------------------------------------------------------

    /** Whether {@code p} is braced against terrain: crouched against a block, or in the air against a wall (a wall kick). */
    public static boolean braced(Player p) {
        if (p.horizontalCollision && (p.isCrouching() || !p.onGround()))
            return true;
        if (!p.isCrouching())
            return false;
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-6)
            return false;
        Vec3 at = p.position().add(look.normalize().scale(0.8)).add(0, 0.5, 0);
        return !p.level().getBlockState(BlockPos.containing(at)).getCollisionShape(p.level(), BlockPos.containing(at)).isEmpty();
    }

    /** The barrel heat fraction the spread reads: a Planted shooter who is braced keeps only a share of the bloom. */
    public static float bloomHeat(LivingEntity shooter, float heat) {
        return shooter instanceof Player p && Skills.unlocked(p, SkillKey.PLANTED) && FightStates.braced(p) ? heat * GunFuTuning.BRACED_HEAT_KEEP : heat;
    }

    // --- on a shot -------------------------------------------------------------------------------

    /** A bullet of {@code impulse} (kg m/s) from {@code shooter} has hurt {@code target}. */
    public static void bulletHit(ServerLevel level, LivingEntity shooter, Entity target, float impulse) {
        if (shooter instanceof ServerPlayer p && target instanceof LivingEntity living)
            PointBlank.hit(p, living, new Work(impulse * GunFuTuning.MUZZLE_JOULES_PER_IMPULSE));
    }

    /** Searing Strike: a held item above the burn line (a gun only through its Heat+ edge) sears what it lands on, and cools. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer p) || source.getDirectEntity() != p
                || !source.is(DamageTypes.PLAYER_ATTACK) || io.github.soundgoodizerfan.feedback.combat.DamageResolver.bullet() || event.getNewDamage() <= 0f
                || !Skills.unlocked(p, SkillKey.SEARING_STRIKE))
            return;
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty())
            return;
        Tu tu = ItemHeat.feltNoBarrel(held, p.level());
        if (tu == null)
            return;
        LivingEntity target = event.getEntity();
        target.invulnerableTime = 0; // the sear is its own blow
        if (HotContact.burn(target, tu)) {
            StateMoves.land(p, SkillKey.SEARING_STRIKE, target);
            Disorder.note(p, target, Disorder.Kind.BURNING);
            if (!(held.getItem() instanceof GunItem))
                ItemHeat.drain(held, p.level(), GunFuTuning.SEAR_COOL_TU);
        }
    }
}
