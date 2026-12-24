// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The moments a placed machine or bed gives the Reactive word; Ars Nouveau's side fills these in, and they do nothing without it. */
public final class ReactiveHooks {

    public interface Shell {
        void worn(ServerLevel level, BlockPos pos, int attuned);
    }

    public interface Bed {
        void used(ServerLevel level, BlockPos pos, ItemStack bed, LivingEntity sleeper, int attuned);
    }

    public static Shell shell = (level, pos, attuned) -> { };
    public static Bed bed = (level, pos, bed, sleeper, attuned) -> { };

    private ReactiveHooks() {
    }
}
