// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.worldgen;

import static io.github.soundgoodizerfan.feedback.worldgen.Provinces.mix;

import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Places the deposits in {@link OreVeinTable} (mechanics §9.3), GregTech style: ore exists only
 * inside a vein. The world is cut into regions of {@value #REGION_CHUNKS} by {@value #REGION_CHUNKS}
 * chunks; each region holds the dimension's {@link OreDimension#slots()} vein slots whose type, centre and height are drawn from
 * the world seed and the slot alone, so every chunk that a vein touches computes the same vein and
 * fills its own part of it. A slot draws its deposit by weight times the factors the biome and the
 * province at its centre put on it, then may add the deposit's companions beside it. A vein is a flat ellipsoid; each block in it becomes ore with the
 * deposit's density, thinning toward the rim, where the block is the deposit's host (stone hosts
 * give {@code ore}, deepslate hosts {@code deepslate_ore}). Nothing is placed outside a vein.
 * <p>
 * {@code origin} is the chunk's corner (the placed feature has no modifiers). A vein reaches at most
 * {@value OreVein#MAX_RADIUS} blocks from its centre, and a companion at most {@link #SLOT_REACH} from its slot's, less than a region,
 * so the 3 by 3 regions around the chunk's own cover every vein that can touch it.
 * <p>
 * Prior art, design only (nothing copied): TerraFirmaCraft's vein features (EUPL-1.2, 1.21.x, commit 8dbb10c7). Taken:
 * host rock as a gate on where ore may sit (here the {@code host} tag filter) and the depth gate on indicators. Rejected: per-chunk
 * 1/rarity selection with no budget (a slot budget is what lets abundance and provinces be relative), host maps keyed by
 * block id, biome allow-list tags, hand-written rarity per file, and surface/normal/montane copies of one ore.
 */
public class OreVeinFeature extends Feature<NoneFeatureConfiguration> {

    static final int REGION_CHUNKS = 3, REGION = REGION_CHUNKS * 16;
    /** Farthest from a slot's centre any block of it can lie: a companion's offset plus its widest radius (a fifth over). */
    static final int SLOT_REACH = OreVein.MAX_OFFSET + (int) Math.ceil(OreVein.MAX_RADIUS * 1.2);

    public OreVeinFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        var dimension = level.getLevel().dimension().location();
        OreDimension rules = OreDimensionTable.get().get(dimension);
        if (rules == null)
            return false;
        List<OreVein> veins = OreVeinTable.get().entries().stream().filter(v -> v.dimensions().contains(dimension)).toList();
        if (veins.isEmpty())
            return false;
        long seed = level.getSeed();
        int regionX = Math.floorDiv(origin.getX(), REGION), regionZ = Math.floorDiv(origin.getZ(), REGION);
        var generator = context.chunkGenerator();
        var sampler = level.getLevel().getChunkSource().randomState().sampler();
        double[] weights = new double[veins.size()];

        boolean placed = false;
        for (int rx = regionX - 1; rx <= regionX + 1; rx++)
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++)
                for (int slot = 0; slot < rules.slots(); slot++) {
                    Slot head = slot(seed, rx, rz, slot);
                    int cx = head.cx(), cz = head.cz();
                    if (cx + SLOT_REACH < origin.getX() || cx - SLOT_REACH > origin.getX() + 15
                            || cz + SLOT_REACH < origin.getZ() || cz - SLOT_REACH > origin.getZ() + 15)
                        continue;
                    OreVein vein = pick(veins, weights, head.roll(), seed, rules, generator.getBiomeSource().getNoiseBiome(
                            cx >> 2, level.getSeaLevel() >> 2, cz >> 2, sampler), cx, cz);
                    if (vein == null)
                        continue;
                    for (Member m : members(head, vein))
                        placed |= member(level, m.seed(), m.tag(), m.vein(), m.x(), m.y(), m.z(), m.scale(), origin);
                }
        return placed;
    }

    /** What a slot fixes before its deposit is drawn: its seed, its centre column, the roll for the deposit, and the stream after those draws. */
    record Slot(long seed, RandomSource random, int cx, int cz, double roll) {}

    /** One deposit of a slot (the slot's own, tag 0, or a companion) with the seed its radii and fill come from. */
    public record Member(long seed, int tag, OreVein vein, int x, int y, int z, double scale) {}

    /** The slot's opening draws, from the world seed and the slot alone. */
    static Slot slot(long seed, int rx, int rz, int slot) {
        long s = mix(seed ^ mix(rx * 341873128712L + rz * 132897987541L + slot * 0x9E3779B97F4A7C15L));
        RandomSource random = new XoroshiroRandomSource(s, mix(s));
        int cx = rx * REGION + random.nextInt(REGION), cz = rz * REGION + random.nextInt(REGION);
        // Every draw is made whether or not a chunk is reached, so every chunk agrees.
        return new Slot(s, random, cx, cz, random.nextDouble());
    }

    /** The slot's own deposit and its companions that come up, continuing the slot's stream (call once per slot). */
    static List<Member> members(Slot slot, OreVein vein) {
        RandomSource random = slot.random();
        int span = vein.maxY() - vein.minY() + 1;
        int cy = vein.minY() + (vein.triangle()
                ? (random.nextInt(span) + random.nextInt(span)) / 2
                : random.nextInt(span));
        List<Member> out = new java.util.ArrayList<>();
        out.add(new Member(slot.seed(), 0, vein, slot.cx(), cy, slot.cz(), 1.0));
        int index = 0;
        for (OreVein.Companion companion : vein.companions()) {
            index++;
            // Drawn for every companion, kept or not, so the stream never depends on the roll.
            double chance = random.nextDouble(), angle = random.nextDouble() * Math.PI * 2,
                    distance = random.nextDouble();
            int dy = random.nextInt(13) - 6;
            OreVein partner = OreVeinTable.get().byId(companion.vein());
            if (partner == null || chance >= companion.chance())
                continue;
            double d = companion.minOffset() + distance * Math.max(0, companion.maxOffset() - companion.minOffset());
            out.add(new Member(mix(slot.seed() + index * 0x9E3779B97F4A7C15L), index, partner,
                    (int) Math.round(slot.cx() + Math.cos(angle) * d), cy + dy,
                    (int) Math.round(slot.cz() + Math.sin(angle) * d), companion.sizeScale()));
        }
        return out;
    }

    /** Every deposit centre in the regions within {@code reach} of the region holding the block (x, z), nearest first. */
    public static List<Member> around(net.minecraft.server.level.ServerLevel level, int x, int z, int reach) {
        OreDimension rules = OreDimensionTable.get().get(level.dimension().location());
        if (rules == null)
            return List.of();
        List<OreVein> veins = OreVeinTable.get().entries().stream()
                .filter(v -> v.dimensions().contains(level.dimension().location())).toList();
        if (veins.isEmpty())
            return List.of();
        long seed = level.getSeed();
        var biomes = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        double[] weights = new double[veins.size()];
        int regionX = Math.floorDiv(x, REGION), regionZ = Math.floorDiv(z, REGION);
        List<Member> found = new java.util.ArrayList<>();
        for (int rx = regionX - reach; rx <= regionX + reach; rx++)
            for (int rz = regionZ - reach; rz <= regionZ + reach; rz++)
                for (int slot = 0; slot < rules.slots(); slot++) {
                    Slot head = slot(seed, rx, rz, slot);
                    OreVein vein = pick(veins, weights, head.roll(), seed, rules,
                            biomes.getNoiseBiome(head.cx() >> 2, level.getSeaLevel() >> 2, head.cz() >> 2, sampler), head.cx(), head.cz());
                    if (vein != null)
                        found.addAll(members(head, vein));
                }
        found.sort(java.util.Comparator.comparingDouble(m -> Math.pow(m.x() - x, 2) + Math.pow(m.z() - z, 2)));
        return found;
    }

    /**
     * One deposit of a slot, the slot's own or a companion's. Its radii come from a random seeded by the vein seed alone
     * (never from the slot's stream, which a chunk may or may not reach), and so does its outcrop.
     */
    private static boolean member(WorldGenLevel level, long veinSeed, int tag, OreVein vein, int cx, int cy, int cz,
                                  double scale, BlockPos origin) {
        RandomSource own = new XoroshiroRandomSource(mix(veinSeed ^ 0x2545F4914F6CDD1DL), mix(veinSeed + tag));
        double radiusX = vein.radius() * scale * (0.8 + 0.4 * own.nextDouble());
        double radiusZ = vein.radius() * scale * (0.8 + 0.4 * own.nextDouble());
        if (cx + radiusX < origin.getX() || cx - radiusX > origin.getX() + 15
                || cz + radiusZ < origin.getZ() || cz - radiusZ > origin.getZ() + 15)
            return false;
        BlockPos centre = new BlockPos(cx, cy, cz);
        boolean placed = fill(level, veinSeed, vein, centre, radiusX, radiusZ, origin);
        if (!vein.indicators().isEmpty())
            outcrop(level, own, vein, centre, origin);
        return placed;
    }

    private record Stratum(BlockState ore, BlockState deepslateOre, float density) {}

    private static Stratum stratum(net.minecraft.resources.ResourceLocation ore, net.minecraft.resources.ResourceLocation deepslateOre,
                                   float density) {
        if (!BuiltInRegistries.BLOCK.containsKey(ore) || !BuiltInRegistries.BLOCK.containsKey(deepslateOre))
            return null;
        return new Stratum(BuiltInRegistries.BLOCK.get(ore).defaultBlockState(),
                BuiltInRegistries.BLOCK.get(deepslateOre).defaultBlockState(), density);
    }

    /**
     * The deposit a slot draws, by weight times what its biome and province do to it at the slot's centre; null when
     * every deposit is shut out. The province factor is worked once per province name.
     */
    private static OreVein pick(List<OreVein> veins, double[] weights, double roll, long seed, OreDimension rules,
                                Holder<Biome> biome, int cx, int cz) {
        java.util.Map<String, Double> provinceFactors = null;
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            OreVein vein = veins.get(i);
            double w = vein.weight();
            boolean listed = false;
            for (OreVein.BiomeWeight bw : vein.biomeWeights())
                if (biome.is(bw.biome())) {
                    w *= bw.factor();
                    listed = true;
                }
            if (!listed && !vein.biomeWeights().isEmpty())
                w *= vein.biomeDefault();
            if (w > 0 && vein.province().isPresent()) {
                if (provinceFactors == null)
                    provinceFactors = new java.util.HashMap<>();
                final java.util.Map<String, Double> factors = provinceFactors;
                w *= factors.computeIfAbsent(vein.province().get(),
                        name -> Provinces.factor(seed, name, cx, cz, rules.provinceScale()));
            }
            weights[i] = w;
            total += w;
        }
        if (total <= 0)
            return null;
        double target = roll * total;
        for (int i = 0; i < weights.length; i++) {
            target -= weights[i];
            if (target < 0)
                return veins.get(i);
        }
        return veins.get(veins.size() - 1);
    }

    /** This chunk's share of one vein; every block's fate is a hash of the vein and the position, never the feature's random. */
    private static boolean fill(WorldGenLevel level, long veinSeed, OreVein vein, BlockPos centre, double radiusX,
                                double radiusZ, BlockPos origin) {
        Stratum core = stratum(vein.ore(), vein.deepslateOre(), vein.density());
        if (core == null)
            return false;
        Stratum cap = vein.layers().cap().map(z -> stratum(z.ore(), z.deepslateOre(), z.density())).orElse(core);
        Stratum rim = vein.layers().rim().map(z -> stratum(z.ore(), z.deepslateOre(), z.density())).orElse(core);
        List<Stratum> scatter = vein.layers().scatter().stream().map(z -> stratum(z.ore(), z.deepslateOre(), z.density()))
                .filter(java.util.Objects::nonNull).toList();
        if (cap == null) cap = core;
        if (rim == null) rim = core;
        int x0 = Math.max(origin.getX(), (int) Math.floor(centre.getX() - radiusX)),
                x1 = Math.min(origin.getX() + 15, (int) Math.ceil(centre.getX() + radiusX)),
                z0 = Math.max(origin.getZ(), (int) Math.floor(centre.getZ() - radiusZ)),
                z1 = Math.min(origin.getZ() + 15, (int) Math.ceil(centre.getZ() + radiusZ));
        double thickness = vein.thickness();
        boolean placed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = centre.getY() - vein.thickness(); y <= centre.getY() + vein.thickness(); y++) {
                    double dx = (x - centre.getX()) / radiusX, dz = (z - centre.getZ()) / radiusZ,
                            dy = (y - centre.getY()) / thickness;
                    double dist = dx * dx + dy * dy + dz * dz;
                    if (dist > 1.0)
                        continue;
                    pos.set(x, y, z);
                    if (!level.ensureCanWrite(pos))
                        continue;
                    BlockState existing = level.getBlockState(pos);
                    boolean stone = existing.is(vein.host());
                    if (!stone && !existing.is(vein.deepslateHost()))
                        continue;
                    long h = mix(veinSeed ^ pos.asLong());
                    Stratum layer = dy > 0.35 ? cap : dist > 0.55 ? rim : core;
                    double fade = 1.0 - 0.5 * dist;
                    BlockState state = null;
                    if ((h >>> 40) / (double) (1 << 24) < layer.density * fade)
                        state = stone ? layer.ore : layer.deepslateOre;
                    for (int i = 0; state == null && i < scatter.size(); i++)
                        if ((mix(h + i + 1) >>> 40) / (double) (1 << 24) < scatter.get(i).density * fade)
                            state = stone ? scatter.get(i).ore : scatter.get(i).deepslateOre;
                    if (state == null)
                        continue;
                    if (vein.airDiscard() > 0f && (h & 0xFFFFFF) / (double) (1 << 24) < vein.airDiscard()
                            && touchesAir(level, pos))
                        continue;
                    placed |= level.setBlock(pos, state, 2);
                }
        return placed;
    }

    /** Blocks that stain the ground itself where a vein lies near: they replace the dirt rather than stand on it. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> STAINS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "ore_stains"));

    /**
     * Up to three signs over a vein that comes near enough to the surface, scattered over its footprint; each
     * spot draws one of the deposit's indicators. A loose rock is a single heap; a small flower is planted in
     * a patch round the spot where it can stand; a stain (a block in {@code feedback:ore_stains}) replaces the
     * dirt in a wider patch. Every draw from the vein's own random is made whether or not it is used, and the
     * patch cells come from a hash of the spot, so every chunk agrees on the spots and places those in its own
     * columns.
     */
    private static void outcrop(WorldGenLevel level, RandomSource random, OreVein vein, BlockPos centre, BlockPos origin) {
        for (int i = 0; i < 3; i++) {
            int x = centre.getX() + random.nextInt(2 * vein.radius() + 1) - vein.radius(),
                    z = centre.getZ() + random.nextInt(2 * vein.radius() + 1) - vein.radius();
            var id = vein.indicators().get(random.nextInt(vein.indicators().size()));
            long patch = random.nextLong();
            var indicator = BuiltInRegistries.BLOCK.getOptional(id);
            if (indicator.isEmpty())
                continue;
            BlockState state = indicator.get().defaultBlockState();
            boolean stain = state.is(STAINS), flower = state.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS);
            int reach = stain || flower ? 2 : 0;
            int filled = stain ? 180 : 90; // of 256 cells, a stain being the denser
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++)
                    if (reach == 0 || dx * dx + dz * dz <= 5 && (mix(patch ^ (dx * 31L + dz * 131L + 4096)) & 255) < filled)
                        lay(level, vein, centre, origin, state, stain, flower, x + dx, z + dz);
        }
    }

    private static void lay(WorldGenLevel level, OreVein vein, BlockPos centre, BlockPos origin, BlockState state,
                            boolean stain, boolean flower, int x, int z) {
        if (x < origin.getX() || x > origin.getX() + 15 || z < origin.getZ() || z > origin.getZ() + 15)
            return;
        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        if (level.dimensionType().hasCeiling()) {
            // The Nether's heightmap is its bedrock roof: take the first cavern floor above the vein instead.
            top = Integer.MAX_VALUE;
            for (int y = centre.getY(); y <= centre.getY() + vein.indicatorDepth(); y++)
                if (level.getBlockState(new BlockPos(x, y, z)).is(vein.host()) && level.getBlockState(new BlockPos(x, y + 1, z)).isAir()) {
                    top = y;
                    break;
                }
        }
        if (top - centre.getY() > vein.indicatorDepth())
            return;
        BlockPos ground = new BlockPos(x, top, z), at = ground.above();
        BlockState below = level.getBlockState(ground), here = level.getBlockState(at);
        if (stain) {
            if (level.ensureCanWrite(ground) && below.is(net.minecraft.tags.BlockTags.DIRT))
                level.setBlock(ground, state, 2);
            return;
        }
        // The rock is a heap, not a block: it sits on the surface, in the air cell above the dirt or stone.
        boolean footing = flower ? state.canSurvive(level, at)
                : below.is(net.minecraft.tags.BlockTags.DIRT) || below.is(vein.host())
                        || below.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || below.is(net.minecraft.tags.BlockTags.SAND);
        if (level.ensureCanWrite(at) && (here.isAir() || here.canBeReplaced() && here.getFluidState().isEmpty()) && footing)
            level.setBlock(at, state, 2);
    }

    private static boolean touchesAir(WorldGenLevel level, BlockPos pos) {
        for (Direction direction : Direction.values())
            if (level.getBlockState(pos.relative(direction)).isAir())
                return true;
        return false;
    }
}
