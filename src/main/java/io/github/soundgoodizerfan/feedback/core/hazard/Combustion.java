// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.hazard;

import io.github.soundgoodizerfan.feedback.core.multiblock.RoomAssembler;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a burn gives off, from what the fuel is made of; the flame figures stay authored in the material's {@code combustion} block. A fuel with
 * a {@code sulfur_content} gives sulfur dioxide (coal; coke and charcoal have none), and a fire starved of air ({@code smouldering}) gives carbon
 * monoxide and drops soot. Both go through the existing {@link FumeCloud} (their material's {@code toxic} perk sets the strength), and only when
 * the fire is in a closed room: a room with a gap to the sky or out of reach (a chimney, a door left open) clears it. Sulfur dioxide also
 * scorches crops near the fire.
 * <p>
 * shortcut: the room is a flood fill out to {@link RoomAssembler#ROOM_RADIUS} blocks (the cold room's), so a very large hall counts as open;
 * upgrade if fires need a real air volume.
 */
public final class Combustion {

    /** mB of sulfur dioxide one piece gives per unit of sulfur share (a fuel with 3% sulfur gives 60). */
    public static final float SO2_MB_PER_SHARE = 2000f;
    /** mB of carbon monoxide a piece burned short of air gives. */
    public static final int CO_MB = 100;
    /** Chance a piece burned short of air leaves a lump of soot. */
    public static final float SOOT_CHANCE = 0.5f;
    /** Blocks around a sulfur fire where crops can be scorched, and the chance per unit sulfur share per piece. */
    public static final int SCORCH_RADIUS = 4;
    public static final float SCORCH_PER_SHARE = 4f;

    private static final ResourceLocation SO2 = ResourceLocation.fromNamespaceAndPath("feedback", "sulfur_dioxide");
    private static final ResourceLocation CO = ResourceLocation.fromNamespaceAndPath("feedback", "carbon_monoxide");

    private Combustion() {}

    /** What a solid does in a burn that needs a partner: fuel (burns), oxidiser (gives oxygen, burns nothing). Chamber materials (powders) are neither. */
    public enum Role { FUEL, OXIDISER, NONE }

    /** The role of a material, from its combustion figures: one rule for the mixture table's powder rows and a powder's figures. */
    public static Role role(Material m) {
        var c = m.get(MaterialFacets.COMBUSTION);
        if (c.isEmpty() || c.get().chamber().isPresent() || m.kind().filter(k -> k == Material.Kind.FLUID).isPresent())
            return Role.NONE;
        if (c.get().oxygenBalance() > 0f && c.get().flameTemperature().isEmpty())
            return Role.OXIDISER;
        return c.get().flameTemperature().isPresent() && c.get().burnTicks().isPresent() ? Role.FUEL : Role.NONE;
    }

    /** A piece of {@code fuel} has just been lit at {@code at}; {@code shortOfAir} when it burns smouldering. Server side. */
    public static void lit(Level level, BlockPos at, ItemStack fuel, boolean shortOfAir) {
        if (level.isClientSide || fuel.isEmpty())
            return;
        var found = Material.find(MaterialTable.get().materials(), fuel.getItem());
        float sulfur = found.flatMap(l -> l.material().get(MaterialFacets.SULFUR_CONTENT)).orElse(0f);
        if (sulfur <= 0f && !shortOfAir)
            return;
        if (!closed(level, at))
            return;
        Vec3 up = Vec3.atCenterOf(at).add(0, 0.8, 0);
        if (sulfur > 0f) {
            FumeCloud.vent(level, up, new FluidStack(BuiltInRegistries.FLUID.get(SO2), Math.max(1, Math.round(sulfur * SO2_MB_PER_SHARE))));
            scorch(level, at, sulfur);
        }
        if (shortOfAir) {
            FumeCloud.vent(level, up, new FluidStack(BuiltInRegistries.FLUID.get(CO), CO_MB));
            if (level.random.nextFloat() < SOOT_CHANCE)
                Block.popResource(level, at.above(), new ItemStack(FItems.SOOT.get()));
        }
    }

    /** Whether the room around {@code origin} has no gap to the sky or beyond the cold room's reach. */
    private static boolean closed(Level level, BlockPos origin) {
        int r = RoomAssembler.ROOM_RADIUS;
        int[] gaps = {0};
        RoomAssembler.flood(level, origin, (lv, from, n) -> {
            if (Math.abs(n.getX() - origin.getX()) > r || Math.abs(n.getY() - origin.getY()) > r || Math.abs(n.getZ() - origin.getZ()) > r || !lv.isLoaded(n))
                return RoomAssembler.Face.OUT;
            BlockState state = lv.getBlockState(n);
            boolean wall = !state.isAir() && (state.isCollisionShapeFullBlock(lv, n)
                    || (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))
                    && state.hasProperty(BlockStateProperties.OPEN) && !state.getValue(BlockStateProperties.OPEN));
            if (wall)
                return RoomAssembler.Face.WALL;
            return lv.canSeeSky(n) ? RoomAssembler.Face.HOLE : RoomAssembler.Face.ROOM;
        }, (from, n, kind) -> {
            if (kind == RoomAssembler.Face.OUT || kind == RoomAssembler.Face.HOLE)
                gaps[0]++;
        });
        return gaps[0] == 0;
    }

    private static void scorch(Level level, BlockPos at, float sulfur) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-SCORCH_RADIUS, -1, -SCORCH_RADIUS), at.offset(SCORCH_RADIUS, 2, SCORCH_RADIUS)))
            if (level.getBlockState(p).getBlock() instanceof CropBlock && level.random.nextFloat() < sulfur * SCORCH_PER_SHARE)
                level.destroyBlock(p, false);
    }
}
