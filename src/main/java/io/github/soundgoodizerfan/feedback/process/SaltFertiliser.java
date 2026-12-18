// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A salt dust whose ions are a crop's nutrients (a nitrate, a phosphate, a potassium salt: the {@code nutrient} tag in the ion files) feeds a
 * crop by those ions, like the ammonium fertiliser: one dose feeds, a second on a fed crop scorches it ({@link CropFeed}). The dust is not named
 * here; any salt of a nutrient ion, generated or authored (saltpetre), does it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SaltFertiliser {

    private SaltFertiliser() {}

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        var stack = event.getItemStack();
        BlockPos pos = event.getPos();
        if (!(event.getLevel().getBlockState(pos).getBlock() instanceof CropBlock))
            return;
        var pair = SaltItems.pairOf(stack.getItem());
        if (pair.isEmpty() || !(pair.get().cation().tags().contains("nutrient") || pair.get().anion().tags().contains("nutrient")))
            return;
        if (event.getLevel() instanceof ServerLevel server) {
            if (CropFeed.isFed(server, pos)) {
                CropFeed.forget(server, pos);
                server.destroyBlock(pos, false);
                server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
            } else {
                CropFeed.feed(server, pos);
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0);
            }
            stack.consume(1, event.getEntity());
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }
}
