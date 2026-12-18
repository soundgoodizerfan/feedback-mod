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
    private static Map<Item, Integer> colours = null;
    private static int builtFor = -1;

    private FlameTest() {}

    /** Dust item of each salt of a cation that burns coloured, to that colour; rebuilt when the ion table reloads. */
    private static Map<Item, Integer> colours() {
        IonTable table = IonTable.get();
        int stamp = System.identityHashCode(table.cations());
        if (colours == null || stamp != builtFor) {
            Map<Item, Integer> out = new HashMap<>();
            for (var pair : table.pairs()) {
                if (pair.cation().flame().isEmpty())
                    continue;
                BuiltInRegistries.ITEM.getOptional(FormItems.itemId(pair.salt(), "dust")).ifPresent(i -> out.put(i, pair.cation().flame().get()));
                var solid = pair.cation().solidWith().get(pair.anion().id());
                if (solid != null)
                    BuiltInRegistries.ITEM.getOptional(FormItems.itemId(solid, "dust")).ifPresent(i -> out.put(i, pair.cation().flame().get()));
            }
            colours = out;
            builtFor = stamp;
        }
        return colours;
    }

    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level) || (item.tickCount + item.getId()) % PERIOD != 0)
            return;
        Integer colour = colours().get(item.getItem().getItem());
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
