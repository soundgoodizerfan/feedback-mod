// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.PointBlank;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The bow and crossbow side of the skills a gun also has (Planted, Point blank). A projectile weapon is any {@link ProjectileWeaponItem} (the arrow
 * remembers the weapon that loosed it), never an item id, and a hit is read off the arrow's own speed, which is the draw.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BowCraft {

    /** Arrow mass, kg (stand-in), and blocks a tick to m/s. */
    private static final float ARROW_MASS = 0.05f, MPS = 20f;

    private BowCraft() {
    }

    private static ServerPlayer shooter(AbstractArrow arrow) {
        return arrow.getOwner() instanceof ServerPlayer p && arrow.getWeaponItem() != null
                && arrow.getWeaponItem().getItem() instanceof ProjectileWeaponItem ? p : null;
    }

    /** Planted: loosed while braced, the arrow leaves exactly down the sight line. */
    @SubscribeEvent
    public static void onLoosed(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractArrow arrow) || arrow.tickCount > 0)
            return;
        ServerPlayer p = shooter(arrow);
        // Walking fire aims its own arrows
        if (p != null && !io.github.soundgoodizerfan.feedback.combat.cast.Casts.acting(p) && FightStates.braced(p) && Skills.unlocked(p, SkillKey.PLANTED))
            arrow.setDeltaMovement(p.getLookAngle().scale(arrow.getDeltaMovement().length()));
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || event.getNewDamage() <= 0f)
            return;
        ServerPlayer p = shooter(arrow);
        if (p == null)
            return;
        float v = (float) arrow.getDeltaMovement().length() * MPS;
        PointBlank.hit(p, event.getEntity(), new Work(0.5f * ARROW_MASS * v * v));
    }
}
