// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.village.VillageStanding;

import net.minecraft.world.entity.npc.Villager;

/**
 * MCA keeps a number of hearts per villager per player ({@code VillagerEntityMCA.getVillagerBrain().getMemories()}, each {@code Memories}
 * with {@code getHearts}). Taken: those calls, by reflection, read only. Rejected: writing hearts (Feedback's dealings are professional, hearts
 * are personal), MCA's own village reputation, its tracked data and any mirrored copy.
 */
final class McaHearts implements VillageStanding.Hearts {

    private Class<?> villager;
    private Method brain, memories, getHearts;
    private boolean broken;
    private boolean logged;

    private boolean ready(Villager v) {
        if (broken)
            return false;
        try {
            if (villager == null) {
                villager = Class.forName("net.conczin.mca.entity.VillagerEntityMCA");
                brain = villager.getMethod("getVillagerBrain");
                Class<?> b = Class.forName("net.conczin.mca.entity.ai.brain.VillagerBrain");
                memories = b.getMethod("getMemories");
                Class<?> m = Class.forName("net.conczin.mca.entity.ai.Memories");
                getHearts = m.getMethod("getHearts");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            broken = true;
            Feedback.LOGGER.warn("mca compat: hearts could not be read, standing stays gossip only: {}", e.toString());
            return false;
        }
        return villager.isInstance(v);
    }

    @Override
    public int read(Villager v, UUID player) {
        if (!ready(v))
            return 0;
        try {
            Object memory = ((Map<?, ?>) memories.invoke(brain.invoke(v))).get(player);
            int hearts = memory == null ? 0 : (int) getHearts.invoke(memory);
            if (!logged && hearts != 0) {
                logged = true;
                Feedback.LOGGER.info("mca compat: hearts read into standing ({} hearts)", hearts);
            }
            return hearts;
        } catch (ReflectiveOperationException e) {
            broken = true;
            Feedback.LOGGER.warn("mca compat: hearts read failed: {}", e.toString());
            return 0;
        }
    }
}
