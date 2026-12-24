// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;


import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Edge and Blunt ({@code extra_damage}, {@code pad}) in mining: a held head digs hard blocks faster and soft ones slower, or the reverse, by how
 * far the block's hardness lies from a pivot.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class StandKinds {

    /** Block hardness at which an edged and a blunt head dig at the plain rate (stone), and the share of speed a level moves per point of hardness away from it, and the bounds on the whole. [OPEN] until played */
    private static final float PIVOT = 1.5f, SPEED_PER_LEVEL_POINT = 0.2f, SPEED_LEAST = 0.25f, SPEED_MOST = 3f;

    private StandKinds() {
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack held = event.getEntity().getMainHandItem();
        int bore = TideKinds.level(held, "extra_damage", event.getEntity()) - TideKinds.level(held, "pad", event.getEntity());
        if (bore == 0)
            return;
        float hardness = event.getState().getDestroySpeed(event.getEntity().level(), event.getPosition().orElse(net.minecraft.core.BlockPos.ZERO));
        if (hardness < 0f)
            return;
        float factor = 1f + bore * SPEED_PER_LEVEL_POINT * (hardness - PIVOT);
        event.setNewSpeed(event.getNewSpeed() * Math.max(SPEED_LEAST, Math.min(SPEED_MOST, factor)));
    }
}
