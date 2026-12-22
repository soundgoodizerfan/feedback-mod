// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;

/** Passing Cut: a run through the line ahead, cutting two bodies once each, and one more for each step of the {@link Combo} it spends. */
final class PassingCut {

    /** [OPEN] stand-ins: ticks of the run, blocks a tick, the cut's reach to each side, its share of attack damage, wear. */
    private static final int TICKS = 6;
    private static final double SPEED = 0.95, WIDTH = 1.4;
    private static final float SHARE = 1.2f;
    private static final int WEAR = 2;
    /** Bodies cut without a combo; each step of one spent is another. */
    private static final int BODIES = 2;

    private PassingCut() {
    }

    static boolean act(ServerPlayer p) {
        if (p.isPassenger() || !Casts.melee(p))
            return false;
        Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize();
        float damage = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * SHARE;
        ItemStack weapon = p.getMainHandItem();
        ServerLevel level = p.serverLevel();
        CastFx.trail(level, p, new Vec3(0, 0.9, 0), CastFx.STEEL, 0.14f, TICKS);
        CastFx.sound(level, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.3f);
        int most = BODIES + Combo.count(p); // fixed now: the cuts build a combo of their own
        Set<UUID> cut = new HashSet<>();
        for (int i = 0; i < TICKS; i++)
            later(p, i, () -> {
                if (!p.isAlive() || p.getMainHandItem() != weapon)
                    return;
                p.setDeltaMovement(way.x * SPEED, p.getDeltaMovement().y, way.z * SPEED);
                p.hurtMarked = true;
                for (LivingEntity e : near(p, p.position().add(0, 1, 0), WIDTH)) {
                    if (cut.contains(e.getUUID()))
                        continue;
                    if (cut.size() >= most || cut.size() >= BODIES && !Combo.spend(p, 1))
                        return;
                    cut.add(e.getUUID());
                    e.hurt(p.damageSources().playerAttack(p), damage);
                }
            });
        weapon.hurtAndBreak(ModularStacks.cap(weapon, WEAR), p, EquipmentSlot.MAINHAND);
        return true;
    }
}
