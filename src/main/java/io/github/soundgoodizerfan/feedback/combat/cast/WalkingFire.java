// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.later;
import static io.github.soundgoodizerfan.feedback.combat.cast.Casts.near;

/** Walking fire, {@link Flurry} with a gun or a bow in hand: three quick shots, each laid on the next target in front, spending ammunition as usual. */
final class WalkingFire {

    /** STAND-INS: shots, ticks between them, the speed (blocks a tick) and spread a snapped arrow leaves with. */
    private static final int SHOTS = 3, EVERY = 4;
    private static final float ARROW_SPEED = 2.4f, ARROW_SPREAD = 1f;

    private WalkingFire() {
    }

    static boolean act(ServerPlayer p) {
        if (!loaded(p, p.getMainHandItem()))
            return false;
        int shots = Casts.span(p, SHOTS); // a round lands after the cast is over, so its power is more or fewer of them
        for (int i = 0; i < shots; i++) {
            int n = i;
            later(p, n * EVERY, () -> shoot(p, n));
        }
        return true;
    }

    private static boolean loaded(ServerPlayer p, ItemStack held) {
        return held.getItem() instanceof GunItem ? GunAmmo.count(held) > 0
                : held.getItem() instanceof ProjectileWeaponItem && !p.getProjectile(held).isEmpty();
    }

    private static void shoot(ServerPlayer p, int n) {
        ItemStack held = p.getMainHandItem();
        if (!p.isAlive() || !loaded(p, held))
            return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        List<LivingEntity> seen = near(p, eye.add(look.scale(8)), 9).stream()
                .filter(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.5)
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).toList();
        Vec3 muzzle = eye.add(look.scale(0.9)), end = seen.isEmpty() ? eye.add(look.scale(12)) : seen.get(n % seen.size()).getBoundingBox().getCenter();
        Vec3 d = end.subtract(eye);
        ServerLevel lv = p.serverLevel();
        // lock-on mark, then a tracer from the muzzle to it
        CastFx.gather(lv, end, CastFx.GOLD, 1.1f, 6);
        CastFx.streak(lv, muzzle, end, CastFx.GOLD, 0.035f, 5);
        CastFx.shards(lv, end, CastFx.GOLD, 0.8f, 6);
        CastFx.sound(lv, muzzle, FSounds.CAST_LOCK.get(), 0.7f, 1.0f + 0.12f * n);
        if (held.getItem() instanceof GunItem) {
            CastFx.shards(lv, muzzle, CastFx.EMBER, 0.6f, 4);
            float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
            GunShots.triggerHeard(lv, p, held, yaw, pitch, System.currentTimeMillis(), false, InteractionHand.MAIN_HAND);
            return;
        }
        ItemStack ammo = p.getProjectile(held);
        ArrowItem kind = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = kind.createArrow(lv, ammo.copyWithCount(1), p, held);
        // aimed up by what it will drop on the way
        double flight = d.length() / ARROW_SPEED;
        arrow.shoot(d.x, d.y + 0.5 * 0.05 * flight * flight, d.z, ARROW_SPEED, ARROW_SPREAD);
        int used = p.hasInfiniteMaterials() ? 0 : net.minecraft.world.item.enchantment.EnchantmentHelper.processAmmoUse(lv, held, ammo, 1); // 0 under Infinity
        if (used == 0)
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        else
            ammo.shrink(used);
        lv.addFreshEntity(arrow);
        held.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
        CastFx.sound(lv, muzzle, SoundEvents.ARROW_SHOOT, 1f, 1.1f + 0.1f * n);
    }
}
