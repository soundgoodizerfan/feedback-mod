// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.ShowGear;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.Blast;
import io.github.soundgoodizerfan.feedback.weapon.GrenadeEntity;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Powder Keg: the explosive block in hand is lit and hurled. It goes up as that block does, under the world's rules. */
final class PowderKeg {

    private PowderKeg() {
    }

    private static boolean keg(ItemStack s) {
        return ShowGear.charge(s) || ShowGear.tnt(s);
    }

    static boolean act(ServerPlayer p) {
        InteractionHand hand = keg(p.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack stack = p.getItemInHand(hand);
        if (!keg(stack) || !p.mayBuild())
            return Casts.refuse(p, "powder_keg");
        ServerLevel lv = p.serverLevel();
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look.scale(0.8)).add(0, -0.4, 0);
        Vec3 v = look.scale(ShowTuning.KEG_SPEED * Casts.power(p)).add(0, ShowTuning.KEG_LIFT, 0);
        Entity flying;
        if (ShowGear.charge(stack)) {
            var packed = Blast.packed(stack).orElseThrow();
            GrenadeEntity keg = new GrenadeEntity(lv, p, false, packed.impact() ? GunTuning.DEMO_FUSE_TICKS : packed.fuseTicks());
            keg.setItem(stack.copyWithCount(1));
            keg.setPos(from);
            lv.addFreshEntity(keg);
            flying = keg;
        } else {
            flying = light(p, lv, (BlockItem) stack.getItem(), from);
            if (flying == null)
                return Casts.refuse(p, "powder_keg");
        }
        flying.setDeltaMovement(v);
        flying.hasImpulse = true;
        flying.hurtMarked = true;
        if (!p.hasInfiniteMaterials())
            stack.shrink(1);
        p.swing(hand, true);
        CastFx.sound(lv, p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.7f);
        Feedback.LOGGER.info("[powder_keg] {} hurls {}", p.getScoreboardName(), flying.getType().getDescriptionId());
        return true;
    }

    /** Lights the block as a flame would and takes what came of it, so a foreign explosive goes up its own way. */
    private static Entity light(ServerPlayer p, ServerLevel lv, BlockItem item, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        AABB round = new AABB(pos).inflate(1);
        Set<Entity> before = new HashSet<>(lv.getEntitiesOfClass(Entity.class, round));
        item.getBlock().defaultBlockState().onCaughtFire(lv, pos, Direction.UP, p);
        List<Entity> made = lv.getEntitiesOfClass(Entity.class, round, e -> !before.contains(e));
        if (made.isEmpty())
            return null;
        Entity e = made.get(0);
        e.setPos(at);
        return e;
    }
}
