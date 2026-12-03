// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Later;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.FloatTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** A block marked for a sensing spell: a small glowing copy of it, outlined through the walls, gone after a while and never kept in a save. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Sights {

    private static final String MARK = "feedback_sight";
    private static final float SIZE = 0.5f;

    private Sights() {
    }

    public static void show(ServerLevel level, BlockPos pos, int ticks) {
        Display.BlockDisplay mark = EntityType.BLOCK_DISPLAY.create(level);
        if (mark == null)
            return;
        CompoundTag tag = new CompoundTag();
        tag.put(Display.BlockDisplay.TAG_BLOCK_STATE, NbtUtils.writeBlockState(level.getBlockState(pos)));
        tag.putBoolean("Glowing", true);
        CompoundTag transformation = new CompoundTag();
        float inset = (1 - SIZE) / 2;
        transformation.put("translation", floats(inset, inset, inset));
        transformation.put("scale", floats(SIZE, SIZE, SIZE));
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", transformation);
        mark.load(tag);
        mark.setPos(pos.getX(), pos.getY(), pos.getZ());
        mark.setGlowingTag(true);
        mark.getPersistentData().putBoolean(MARK, true);
        level.addFreshEntity(mark);
        Later.in(ticks, mark::discard);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values)
            list.add(FloatTag.valueOf(v));
        return list;
    }

    /** One left in a save by a stopped server is dropped as it loads. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.loadedFromDisk() && entity.getPersistentData().getBoolean(MARK))
            event.setCanceled(true);
    }
}
