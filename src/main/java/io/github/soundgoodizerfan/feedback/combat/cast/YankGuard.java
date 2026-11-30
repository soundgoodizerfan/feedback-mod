// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.ahead;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.stagger;

/**
 * Yank Guard: catch a shield or weapon behind its edge with a hooked one and drag it aside. A raised shield is disabled
 * and its bearer pulled in; anyone else holding something is dragged off balance.
 */
final class YankGuard {

    /** [OPEN] stand-ins: reach, ticks a shield is disabled, the pull, the stagger's work, wear. */
    private static final double REACH = 4;
    private static final int DISABLE = 160, WEAR = 2;
    private static final double PULL = 0.6;
    private static final float WORK = 60f;

    private YankGuard() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = ahead(p, REACH, 0.7);
        if (t == null || !t.isBlocking() && t.getMainHandItem().isEmpty() && t.getOffhandItem().isEmpty())
            return false;
        Vec3 toward = t.position().vectorTo(p.position()).multiply(1, 0, 1).normalize().scale(PULL);
        t.setDeltaMovement(t.getDeltaMovement().add(toward));
        t.hurtMarked = true;
        if (t.isBlocking() && t instanceof Player victim) {
            ItemStack shield = victim.getUseItem();
            victim.getCooldowns().addCooldown(shield.getItem(), DISABLE);
            victim.stopUsingItem();
            victim.level().broadcastEntityEvent(victim, (byte) 30);
        } else {
            t.stopUsingItem();
            stagger(p, t, new io.github.soundgoodizerfan.feedback.core.unit.Work(WORK));
        }
        CastFx.sound(p.serverLevel(), t.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.8f);
        ItemStack weapon = p.getMainHandItem();
        weapon.hurtAndBreak(ModularStacks.cap(weapon, WEAR), p, EquipmentSlot.MAINHAND);
        return true;
    }
}
