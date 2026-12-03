// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * The survey meter (mechanics §9.5): use it and it reports the ore around you within {@link
 * ItemTuning#SURVEY_RADIUS} blocks, by kind, with a bearing to where the most of each lies. Read-only,
 * powered by nothing, and no key: it unlocks no ore, it only saves digging blind.
 *
 * <p>It reads the count of ore blocks to a resolution of {@link ItemTuning#SURVEY_RESOLUTION}, with a
 * wobble of up to half a step on each reading (the noise floor, philosophy 10): a lean vein under one
 * step reads as nothing some of the time, a fat one never reads the same twice. A finer meter would
 * only narrow both.
 */
public class SurveyMeterItem extends Item implements Mountable {

    public SurveyMeterItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.ORE;
    }

    @Override
    public float resolution(Quantity quantity) {
        return ItemTuning.SURVEY_RESOLUTION;
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.survey_meter");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this))
            return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) {
            player.getCooldowns().addCooldown(this, ItemTuning.SURVEY_COOLDOWN_TICKS);
            report(level, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void report(Level level, Player player) {
        int r = ItemTuning.SURVEY_RADIUS;
        BlockPos centre = player.blockPosition();
        // Per kind of ore (deepslate and stone are one kind): how many, and where their centre lies.
        Map<String, long[]> found = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
                    var state = level.getBlockState(pos);
                    if (!state.is(Tags.Blocks.ORES))
                        continue;
                    String key = state.getBlock().getDescriptionId().replace("deepslate_", "");
                    long[] sum = found.computeIfAbsent(key, k -> new long[4]);
                    sum[0]++;
                    sum[1] += dx;
                    sum[2] += dy;
                    sum[3] += dz;
                }
        // An oil basin is not blocks (petrochemistry spec 2.5): it reads from how near the nearest one's
        // circle lies, to the same resolution and wobble, with a bearing to its centre.
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            long[] best = null;
            String bestKey = "feedback.survey.oil";
            for (var site : io.github.soundgoodizerfan.feedback.geology.BasinFeature.sitesNear(server.getSeed(),
                    level.dimension().location(), centre.getX(), centre.getZ())) {
                int dx = site.centre().getX() - centre.getX(), dz = site.centre().getZ() - centre.getZ();
                long n = Math.round((site.radius() + r - Math.hypot(dx, dz)) * ItemTuning.SURVEY_OIL_PER_BLOCK);
                if (n > 0 && (best == null || n > best[0])) {
                    best = new long[]{n, dx * n, (site.centre().getY() - centre.getY()) * n, dz * n};
                    bestKey = switch (site.basin().fluid().getPath()) {
                        case "soul_oil" -> "feedback.survey.soul_oil";
                        case "echo_crude" -> "feedback.survey.echo_crude";
                        default -> "feedback.survey.oil";
                    };
                }
            }
            if (best != null)
                found.put(bestKey, best);
        }
        // What a map mod may pin: each line the meter reads, at the place most of it lies, coarsened to the meter's own step.
        var pins = new java.util.ArrayList<io.github.soundgoodizerfan.feedback.net.SurveyPinPayload.Pin>();
        var lines = found.entrySet().stream()
                .map(e -> Map.entry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong((Map.Entry<String, long[]> e) -> -e.getValue()[0]))
                .limit(4)
                .map(e -> {
                    long[] s = e.getValue();
                    float wobble = (level.random.nextFloat() - 0.5f) * ItemTuning.SURVEY_RESOLUTION;
                    float reading = Instruments.quantise(s[0] + wobble, ItemTuning.SURVEY_RESOLUTION);
                    if (reading > 0)
                        pins.add(new io.github.soundgoodizerfan.feedback.net.SurveyPinPayload.Pin(e.getKey(), pinAt(centre, s)));
                    return reading <= 0 ? null : Component.translatable("feedback.survey.line",
                            Component.translatable(e.getKey()),
                            Instruments.format(reading, ItemTuning.SURVEY_RESOLUTION), bearing(s));
                })
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        // A node concentrates aura and aura bends the field a survey reads, so the chunk holding the most reads as an anomaly,
        // like an ore body: with a bearing and no figure. Only where Thaumaturge keeps aura, and never a constant signal.
        var anomaly = auraAnomaly(level, centre);
        if (anomaly != null) {
            lines.add(Component.translatable("feedback.survey.aura", bearing(anomaly)));
            pins.add(new io.github.soundgoodizerfan.feedback.net.SurveyPinPayload.Pin("feedback.survey.aura_pin", pinAt(centre, anomaly)));
        }
        // Every reading replaces the last set of pins (an empty reading clears them), so only what the meter just read is on the map.
        if (player instanceof net.minecraft.server.level.ServerPlayer sp)
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new io.github.soundgoodizerfan.feedback.net.SurveyPinPayload(pins));
        if (lines.isEmpty()) {
            player.displayClientMessage(Instruments.signed(this, Component.translatable("feedback.survey.none")), true);
            return;
        }
        for (var line : lines)
            player.sendSystemMessage(Instruments.signed(this, line));
    }

    /** Where most of a kind lies, from the holder, rounded to {@link ItemTuning#SURVEY_RESOLUTION} blocks: the pin is the reading, not the block. */
    private static BlockPos pinAt(BlockPos centre, long[] s) {
        int step = Math.max(1, Math.round(ItemTuning.SURVEY_RESOLUTION));
        return new BlockPos(
                centre.getX() + Math.round((float) (s[1] / (double) s[0]) / step) * step,
                centre.getY() + Math.round((float) (s[2] / (double) s[0]) / step) * step,
                centre.getZ() + Math.round((float) (s[3] / (double) s[0]) / step) * step);
    }

    /**
     * The chunk within the survey radius whose vis is the highest share of its base aura, as a {@code bearing} sum for one block
     * at its centre; null with no Thaumaturge, no chunk over {@link ItemTuning#SURVEY_AURA_MIN_SHARE}, or when the reading's own
     * wobble drops a marginal chunk below it.
     */
    private static long[] auraAnomaly(Level level, BlockPos centre) {
        if (!io.github.soundgoodizerfan.feedback.compat.thaumaturge.ThaumaturgeFlux.present())
            return null;
        int r = ItemTuning.SURVEY_RADIUS;
        float best = 0f;
        BlockPos at = null;
        for (int cx = Math.floorDiv(centre.getX() - r, 16); cx <= Math.floorDiv(centre.getX() + r, 16); cx++)
            for (int cz = Math.floorDiv(centre.getZ() - r, 16); cz <= Math.floorDiv(centre.getZ() + r, 16); cz++) {
                BlockPos mid = new BlockPos(cx * 16 + 8, centre.getY(), cz * 16 + 8);
                if (!level.hasChunkAt(mid))
                    continue;
                float share = io.github.soundgoodizerfan.feedback.compat.thaumaturge.ThaumaturgeFlux.visShare(level, mid);
                if (share > best) {
                    best = share;
                    at = mid;
                }
            }
        float wobble = (level.random.nextFloat() - 0.5f) * ItemTuning.SURVEY_AURA_WOBBLE;
        if (at == null || best + wobble < ItemTuning.SURVEY_AURA_MIN_SHARE)
            return null;
        return new long[] {1, at.getX() - centre.getX(), 0, at.getZ() - centre.getZ()};
    }

    /** Where the mean of the ore lies from the holder: nearest of eight horizontal points, and above or below. */
    private static Component bearing(long[] s) {
        double x = s[1] / (double) s[0], y = s[2] / (double) s[0], z = s[3] / (double) s[0];
        Direction side = Direction.fromYRot(Math.toDegrees(Math.atan2(-x, z)));
        boolean near = Math.hypot(x, z) < 3;
        Component horizontal = near ? Component.translatable("feedback.survey.here")
                : Component.translatable("feedback.survey.dir." + side.getName());
        if (Math.abs(y) < 3)
            return horizontal;
        return Component.translatable("feedback.survey.vertical", horizontal,
                Component.translatable(y > 0 ? "feedback.survey.above" : "feedback.survey.below"));
    }

    // --- mounted --------------------------------------------------------------------------------

    /** A survey looks through tens of thousands of blocks, so a mounted one looks only this often. */
    @Override
    public int samplePeriod() {
        return ItemTuning.SURVEY_MOUNTED_PERIOD_TICKS;
    }

    /** The ore blocks within reach of the mount, wobbling as the needle does. */
    @Override
    public void sample(Mount mount) {
        var level = mount.level();
        int r = ItemTuning.SURVEY_RADIUS;
        BlockPos centre = mount.pos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int found = 0;
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
                    if (level.isLoaded(pos) && level.getBlockState(pos).is(Tags.Blocks.ORES))
                        found++;
                }
        mount.remember(Math.max(0f, found + (level.random.nextFloat() - 0.5f) * ItemTuning.SURVEY_RESOLUTION));
    }

    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        Float found = mount.memory(Float.class);
        return found == null ? Float.NaN : found;
    }
}
