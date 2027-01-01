// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.HandlessBreak;
import io.github.soundgoodizerfan.feedback.core.hazard.Vapour;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.weapon.DemolitionChargeBlockEntity;
import io.github.soundgoodizerfan.feedback.weapon.GrenadeEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Chain Reaction: every explosive, charge, primed block, creeper, grenade and cloud of gas about the caster goes off, nearest first. Nothing carried
 * is used, and a placed one only where the caster could break it.
 */
final class ChainReaction {

    private ChainReaction() {
    }

    private static final int[] SET_OFF = new int[1];

    static boolean act(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 c = p.position().add(0, 1, 0);
        double reach = ShowTuning.CHAIN_REACH;
        SET_OFF[0] = 0;
        for (Entity e : lv.getEntities(p, new AABB(c, c).inflate(reach), e -> e.isAlive() && e.position().distanceToSqr(c) <= reach * reach)) {
            if (e instanceof PrimedTnt tnt)
                wave(p, e.position(), () -> tnt.setFuse(1));
            else if (e instanceof GrenadeEntity g)
                wave(p, e.position(), g::detonate);
            else if (e instanceof Creeper creeper)
                wave(p, e.position(), () -> burst(creeper));
            else if (e instanceof MinecartTNT cart && !cart.isPrimed() && lv.mayInteract(p, cart.blockPosition()))
                wave(p, e.position(), cart::primeFuse);
        }
        int r = (int) Math.ceil(reach);
        for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(c).offset(-r, -r, -r), BlockPos.containing(c).offset(r, r, r))) {
            if (at.getCenter().distanceToSqr(c) > reach * reach || !lv.isLoaded(at))
                continue;
            boolean charge = lv.getBlockEntity(at) instanceof DemolitionChargeBlockEntity be && !be.contents().isEmpty();
            boolean tnt = !charge && lv.getBlockState(at).getBlock() instanceof TntBlock;
            if (!charge && !tnt)
                continue;
            BlockPos pos = at.immutable();
            if (!lv.mayInteract(p, pos) || !HandlessBreak.allowed(lv, p, List.of(pos)))
                continue;
            wave(p, pos.getCenter(), () -> {
                if (lv.getBlockEntity(pos) instanceof DemolitionChargeBlockEntity be)
                    be.detonate();
                else if (lv.getBlockState(pos).getBlock() instanceof TntBlock)
                    light(p, lv, pos);
            });
        }
        for (BlockPos cell : Vapour.cells(lv, c, reach))
            wave(p, cell.getCenter(), () -> Vapour.spark(lv, cell));
        if (SET_OFF[0] == 0)
            return Casts.refuse(p, "chain_reaction");
        CastFx.pulse(lv, c, Vec3.ZERO, CastFx.EMBER, (float) reach, (int) (reach * ShowTuning.CHAIN_TICKS_PER_BLOCK));
        CastFx.sound(lv, c, FSounds.CAST_CRACK.get(), 1f, 0.8f);
        Feedback.LOGGER.info("[chain_reaction] {} sets off {}", p.getScoreboardName(), SET_OFF[0]);
        return true;
    }

    /** Sets one off when the wave gets to it. */
    private static void wave(ServerPlayer p, Vec3 at, Runnable then) {
        SET_OFF[0]++;
        Casts.later(p, 1 + (int) (at.distanceTo(p.position()) * ShowTuning.CHAIN_TICKS_PER_BLOCK), then);
    }

    private static void light(ServerPlayer p, ServerLevel lv, BlockPos pos) {
        var state = lv.getBlockState(pos);
        AABB round = new AABB(pos).inflate(1);
        var before = lv.getEntitiesOfClass(PrimedTnt.class, round);
        state.onCaughtFire(lv, pos, Direction.UP, p);
        var made = lv.getEntitiesOfClass(PrimedTnt.class, round, e -> !before.contains(e));
        if (made.isEmpty())
            return; // it does not go up (the world's rules): it stays
        lv.removeBlock(pos, false);
        made.forEach(e -> e.setFuse(1));
    }

    private static void burst(Creeper creeper) {
        if (!creeper.isAlive())
            return;
        CompoundTag tag = new CompoundTag();
        creeper.addAdditionalSaveData(tag);
        tag.putShort("Fuse", (short) 1);
        creeper.readAdditionalSaveData(tag);
        creeper.ignite();
    }
}
