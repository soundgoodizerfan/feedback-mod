// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitBlades;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Scissor: the suit's blades close on the weapon you just parried, hold it as a {@link Bind} does, and wear whichever of the two is softer. */
final class Scissor {

    /** STAND-INS: how far off the foe may be, and the hardness of a weapon that states none. */
    private static final double REACH = 4;
    private static final float WEAPON_HARDNESS = 4.5f;

    private Scissor() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity foe = Bind.parried(p);
        if (foe == null || !foe.isAlive() || foe.level() != p.level() || foe.distanceTo(p) > REACH)
            return Casts.refuse(p, "scissor");
        if (!SuitServer.live(p) || !SuitServer.draw(p, FightTuning.BLADE_EU))
            return Casts.refuse(p, "power");
        Bind.forget(p);
        ItemStack glove = SuitMounts.glove(p), theirs = foe.getMainHandItem();
        boolean held = !theirs.isEmpty();
        if (Casts.stagger(p, foe, new Work((FightTuning.BLADE_BASE + SuitBlades.damage(glove)) * ParryTuning.WORK_PER_DAMAGE)))
            StateMoves.land(p, SkillKey.SCISSOR, foe);
        if (held && !Unmoved.on(foe)) {
            int ticks = foe instanceof Player ? FightTuning.SCISSOR_PLAYER_TICKS : Casts.span(p, FightTuning.SCISSOR_TICKS);
            Bind.lock(p, foe, ticks, foe instanceof Player ? ticks : Disorder.lasts(p, ticks), p.level().getGameTime());
            wear(p, glove, foe, theirs);
        }
        Vec3 mid = p.getEyePosition().add(foe.getEyePosition()).scale(0.5), side = p.getLookAngle().cross(new Vec3(0, 1, 0)).normalize().scale(0.7);
        CastFx.streak(p.serverLevel(), mid.add(side).add(0, 0.4, 0), mid.subtract(side).add(0, -0.4, 0), CastFx.STEEL, 0.05f, 5);
        CastFx.streak(p.serverLevel(), mid.subtract(side).add(0, 0.4, 0), mid.add(side).add(0, -0.4, 0), CastFx.STEEL, 0.05f, 5);
        CastFx.sound(p.serverLevel(), mid, FSounds.CAST_GUARD.get(), 1f, 1.5f);
        Feedback.LOGGER.info("[scissor] {} {} {}", p.getScoreboardName(), held ? "locks" : "staggers", foe.getScoreboardName());
        return true;
    }

    /** Their weapon wears by the blades' hardness against its own, and the glove too where theirs is the harder. */
    private static void wear(ServerPlayer p, ItemStack glove, LivingEntity foe, ItemStack theirs) {
        ModularFigures f = ModularStacks.figures(theirs);
        float mine = SuitBlades.hardness(glove);
        float its = f != null && f.get(ModularFigures.Fig.HARDNESS) > 0f ? f.get(ModularFigures.Fig.HARDNESS) : WEAPON_HARDNESS;
        if (theirs.isDamageableItem())
            theirs.hurtAndBreak(ModularStacks.cap(theirs, points(mine / its)), foe, EquipmentSlot.MAINHAND);
        if (its > mine && glove.isDamageableItem())
            glove.hurtAndBreak(ModularStacks.cap(glove, points(its / Math.max(0.1f, mine))), p.serverLevel(), p, item -> { });
    }

    private static int points(float ratio) {
        return Math.max(1, Math.round(FightTuning.SCISSOR_WEAR * Mth.clamp(ratio, 0.1f, 3f)));
    }
}
