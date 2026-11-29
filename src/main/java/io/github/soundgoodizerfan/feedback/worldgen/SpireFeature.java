// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.worldgen;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Standing columns on a planet's ground. {@code pointed} is a crystal: a straight prism drawn to a point, with {@code shards - 1} shorter ones
 * leaning out round its foot. Otherwise it is acid-eaten rock: a ragged column waisted below a wider head. {@code cap} replaces the block in
 * the top quarter; {@code bud} (a cluster block) grows on the column's faces and on the ground round it.
 */
public class SpireFeature extends Feature<SpireFeature.Config> {

    public record Config(BlockState block, Optional<BlockState> cap, Optional<BlockState> bud, int minHeight, int maxHeight, float radius,
            int shards, boolean pointed) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockState.CODEC.fieldOf("block").forGetter(Config::block),
                BlockState.CODEC.optionalFieldOf("cap").forGetter(Config::cap),
                BlockState.CODEC.optionalFieldOf("bud").forGetter(Config::bud),
                Codec.intRange(1, 32).fieldOf("min_height").forGetter(Config::minHeight),
                Codec.intRange(1, 32).fieldOf("max_height").forGetter(Config::maxHeight),
                Codec.floatRange(0.5f, 5f).fieldOf("radius").forGetter(Config::radius),
                Codec.intRange(1, 8).fieldOf("shards").forGetter(Config::shards),
                Codec.BOOL.fieldOf("pointed").forGetter(Config::pointed)).apply(i, Config::new));
    }

    /** How far a column reaches into the ground, so it does not hang over a slope. */
    private static final int ROOT = 3;

    public SpireFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        RandomSource r = context.random();
        Config c = context.config();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isFaceSturdy(level, origin.below(), Direction.UP))
            return false;
        int height = c.minHeight + r.nextInt(Math.max(1, c.maxHeight - c.minHeight + 1));
        for (int s = 0; s < c.shards; s++) {
            float angle = r.nextFloat() * (float) (Math.PI * 2);
            float lean = s == 0 ? r.nextFloat() * 0.15f : 0.3f + r.nextFloat() * 0.35f;
            float out = s == 0 ? 0f : c.radius * 0.8f;
            int h = s == 0 ? height : Math.max(2, Math.round(height * (0.25f + r.nextFloat() * 0.35f)));
            float radius = s == 0 ? c.radius : c.radius * 0.6f;
            column(level, r, c, origin, (float) Math.cos(angle), (float) Math.sin(angle), out, lean, h, radius);
        }
        c.bud.ifPresent(bud -> scatter(level, r, origin, bud, c.radius + 4f));
        return true;
    }

    private void column(WorldGenLevel level, RandomSource r, Config c, BlockPos origin, float dx, float dz, float out, float lean, int h,
            float radius) {
        for (int y = -ROOT; y < h; y++) {
            float t = Math.max(0f, y / (float) h);
            float rad = c.pointed ? radius * Math.min(1f, (1f - t) / 0.35f)
                    : radius * (t > 0.75f ? 1.05f : 1f - 0.65f * t) + (r.nextFloat() - 0.5f) * 0.6f;
            int cx = Math.round(dx * (out + lean * Math.max(0, y))), cz = Math.round(dz * (out + lean * Math.max(0, y)));
            int reach = (int) Math.ceil(rad);
            for (int x = -reach; x <= reach; x++)
                for (int z = -reach; z <= reach; z++) {
                    // An eight-sided cross section; the centre block always, so the tip comes to a point.
                    float d = Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) * 0.72f);
                    if (d > Math.max(0.1f, rad))
                        continue;
                    BlockPos p = origin.offset(cx + x, y, cz + z);
                    if (!level.getBlockState(p).canBeReplaced())
                        continue;
                    setBlock(level, p, y >= h * 3 / 4 ? c.cap.orElse(c.block) : c.block);
                    if (c.bud.isPresent() && y > 0 && d > rad - 1f && r.nextInt(14) == 0) {
                        Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                        BlockPos side = p.relative(face);
                        if (level.isEmptyBlock(side))
                            setBlock(level, side, c.bud.get().setValue(AmethystClusterBlock.FACING, face));
                    }
                }
        }
    }

    private void scatter(WorldGenLevel level, RandomSource r, BlockPos origin, BlockState bud, float spread) {
        BlockState up = bud.setValue(AmethystClusterBlock.FACING, Direction.UP);
        for (int i = 0; i < 10; i++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG,
                    origin.offset(Math.round((r.nextFloat() - 0.5f) * 2f * spread), 0, Math.round((r.nextFloat() - 0.5f) * 2f * spread)));
            if (level.isEmptyBlock(at) && up.canSurvive(level, at))
                setBlock(level, at, up);
        }
    }
}
