// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.HashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

/**
 * The flame test: a salt dust lying in a fire burns in the colour of its cation ({@link Ion#flame}: sodium yellow, copper green, potassium lilac).
 * The colour is the only thing it gives, so it names the metal without a spectrometer; the salt is not used up.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FlameTest {

    /** Ticks between puffs of colour from one item. */
    private static final int PERIOD = 6;

    private FlameTest() {}

    /** The colour an item burns with: a salt dust by its cation, a container of solution by the strongest coloured cation dissolved in it. */
    private static Integer colour(net.minecraft.world.item.ItemStack stack) {
        var pair = SaltItems.pairOf(stack.getItem());
        if (pair.isPresent())
            return pair.get().cation().flame().orElse(null);
        var ledger = net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(stack)
                .map(f -> f.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SOLUTION.get())).orElse(null);
        if (ledger == null)
            return null;
        Integer best = null;
        int most = 0;
        for (var e : ledger.ions().entrySet()) {
            var ion = IonTable.get().find(e.getKey());
            if (ion.isPresent() && ion.get().isCation() && ion.get().flame().isPresent() && e.getValue() > most) {
                most = e.getValue();
                best = ion.get().flame().get();
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level) || (item.tickCount + item.getId()) % PERIOD != 0)
            return;
        Integer colour = colour(item.getItem());
        if (colour == null || !onFire(level, item.blockPosition()))
            return;
        Vector3f rgb = new Vector3f((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f);
        level.sendParticles(new DustParticleOptions(rgb, 1.2f), item.getX(), item.getY() + 0.3, item.getZ(), 4, 0.15, 0.2, 0.15, 0.01);
    }

    private static boolean onFire(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BaseFireBlock || state.is(BlockTags.CAMPFIRES) && state.hasProperty(CampfireBlock.LIT) && state.getValue(CampfireBlock.LIT)
                || level.getFluidState(pos).is(FluidTags.LAVA);
    }
}
