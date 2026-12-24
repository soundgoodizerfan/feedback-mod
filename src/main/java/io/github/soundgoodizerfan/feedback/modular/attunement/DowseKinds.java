// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The dowsing needle: a Scatter or Lode tip held in the main hand leans toward ({@code needle}) or away from ({@code needle_away}) the
 * nearest block that shares the property its own material is strongest in, against iron, copper and lead: magnetic, conductive or dense, or
 * flammable for what burns ({@link #property(Material)}). It shows in the action bar as an arrow relative to where the holder faces, and
 * reads and does nothing else: no distance, no unlock. It reads the <em>nearest</em> such block, so a vein behind a wall of the same property
 * reads as the wall. A magnetic needle stops pointing once the stack is heated past its material's Curie point. A machine part's needle
 * shows in Jade.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class DowseKinds {

    /** Reach in blocks and ticks between readings. [OPEN] until played */
    private static final int RANGE = 12, INTERVAL_TICKS = 20;
    /** Blocks of reach each level of the {@code dowse_reach} perk of the needle's part adds (a crystal that rings with the thing sought). [OPEN] until played */
    private static final int REACH_PER_LEVEL = 6;
    /** Density (Mu/mB) above which a block is dense: over iron's, so the heavy seams, not the common metal. [OPEN] until played */
    private static final float DENSE_MIN = 8f;
    /** A reading outlives the next one by half a second, so the needle holds steady between them. */
    private static final int NEEDLE_TICKS = INTERVAL_TICKS + 10;

    private static final Map<String, Predicate<Material>> PROPERTIES = Map.of(
            "magnetic", m -> m.separation().magnetic(),
            "dense", m -> m.density().muPerMb() >= DENSE_MIN,
            "conductive", m -> m.electrical().conductivity().isPresent(),
            "flammable", m -> m.traits().contains(Material.Trait.FLAMMABLE));

    /** What each property found per block, so a reading does not look every block up in the material table; dropped when the table reloads. */
    private static final Map<String, Map<Block, Boolean>> CACHE = new HashMap<>();
    private static Object cachedFor;

    private DowseKinds() {
    }

    /** Whether {@code kind} is a needle's, of either side. */
    public static boolean needle(String kind) {
        return kind.equals("needle") || kind.equals("needle_away");
    }

    /** Magnetism of iron and density (Mu/mB) of lead, the marks a material is measured against (copper's conductivity is 1). */
    private static final float IRON_MAGNETISM = 0.75f, LEAD_DENSITY = 11.3f;

    /** What a needle of {@code m} seeks: the property it is strongest in, or null when it has none. */
    public static String property(Material m) {
        String best = null;
        float most = 0f;
        for (String p : new String[] {"magnetic", "conductive", "dense", "flammable"}) {
            float n = !PROPERTIES.get(p).test(m) ? 0f : switch (p) {
                case "magnetic" -> m.separation().magnetism() / IRON_MAGNETISM;
                case "conductive" -> m.electrical().conductivity().orElse(0f);
                case "dense" -> m.density().muPerMb() / LEAD_DENSITY;
                default -> 1f;
            };
            if (n > most) {
                most = n;
                best = p;
            }
        }
        return best;
    }

    private static boolean has(String property, Block block) {
        var materials = MaterialTable.get().materials();
        if (cachedFor != materials) {
            CACHE.clear();
            cachedFor = materials;
        }
        return CACHE.computeIfAbsent(property, p -> new HashMap<>()).computeIfAbsent(block, b -> {
            var found = Material.find(materials, b.asItem());
            return found.isPresent() && PROPERTIES.get(property).test(found.get().material());
        });
    }

    /** Whether the material of {@code stack}'s item has {@code property} (magnetic, dense, conductive, flammable). */
    public static boolean hasItem(String property, net.minecraft.world.item.ItemStack stack) {
        if (!PROPERTIES.containsKey(property))
            return false;
        var found = Material.find(MaterialTable.get().materials(), stack.getItem());
        return found.isPresent() && PROPERTIES.get(property).test(found.get().material());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % INTERVAL_TICKS != 0)
            return;
        read(player, player.getMainHandItem());
    }

    /** Shows {@code stack}'s needle, if it has one. */
    private static void read(Player player, ItemStack stack) {
        if (stack.isEmpty())
            return;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack)) {
            if (!needle(a.kind()))
                continue;
            String property = property(a.material());
            if (property == null) {
                io.github.soundgoodizerfan.feedback.net.AimPayloads.bearing(player, false, 0, 0, Component.translatable("feedback.dowse.nothing"), NEEDLE_TICKS);
                return;
            }
            if (property.equals("magnetic") && a.material().separation().curieTemperature()
                    .map(c -> ItemHeat.get(stack, player.level()).value() > c.value()).orElse(false)) {
                io.github.soundgoodizerfan.feedback.net.AimPayloads.bearing(player, false, 0, 0, Component.translatable("feedback.dowse.dead"), NEEDLE_TICKS);
                return;
            }
            BlockPos near = nearest(player.level(), player.blockPosition(), property, RANGE + REACH_PER_LEVEL * a.material().get(MaterialFacets.PERKS).getOrDefault(Material.Perk.DOWSE_REACH, 0));
            if (near == null) {
                io.github.soundgoodizerfan.feedback.net.AimPayloads.bearing(player, false, 0, 0, Component.translatable("feedback.dowse.none"), NEEDLE_TICKS);
                return;
            }
            double dx = near.getX() + 0.5 - player.getX(), dz = near.getZ() + 0.5 - player.getZ();
            // Bearing from the way the holder faces: yaw 0 is south (+z), and the arrow's up is straight ahead.
            // World bearing in Minecraft's yaw; the client turns it against the holder's facing and snaps it to an eighth.
            double bearing = Math.toDegrees(Math.atan2(-dx, dz));
            if (a.kind().equals("needle_away"))
                bearing += 180;
            // Directly over or under it, there is nothing to lean toward.
            boolean here = dx * dx + dz * dz < 1.5;
            io.github.soundgoodizerfan.feedback.net.AimPayloads.bearing(player, !here, (float) bearing, 45, here ? Component.translatable("feedback.dowse.here") : Component.empty(), NEEDLE_TICKS);
            return;
        }
    }

    /** The nearest block with {@code property} within reach of {@code centre}, or null. A machine's needle reads it the same way a held one does. */
    public static BlockPos nearest(Level level, BlockPos centre, String property) {
        return nearest(level, centre, property, RANGE);
    }

    /** As {@link #nearest(Level, BlockPos, String)} with a reach of {@code range} blocks. */
    public static BlockPos nearest(Level level, BlockPos centre, String property, int range) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-range, -range, -range), centre.offset(range, range, range))) {
            double d = pos.distSqr(centre);
            if (d >= bestDist || d > (double) range * range || !level.isLoaded(pos))
                continue;
            if (has(property, level.getBlockState(pos).getBlock())) {
                best = pos.immutable();
                bestDist = d;
            }
        }
        return best;
    }
}
