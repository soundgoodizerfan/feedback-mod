// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Goety ritual structures over block tags, so the blocks Feedback replaced (furnaces, the enchanting table, the smithing table, the
 * anvil) still build a forge, magic or geoturgy ritual site. The counts are Goety's own: forge 1 lava cauldron, 2 furnaces and 1 anvil;
 * magic 16 enchanting power, 1 filled lectern and 1 table; geoturgy 8 amethyst, 1 smithing table and 16 full deepslate blocks. Tags: {@code feedback:ritual/furnaces}, {@code lava_cauldrons}, {@code anvils}, {@code enchanting_tables},
 * {@code smithing_tables}, {@code deepslate}.
 */
public final class GoetyRituals {

    private GoetyRituals() {
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "ritual/" + name));
    }

    private static final TagKey<Block> FURNACES = tag("furnaces");
    private static final TagKey<Block> LAVA_CAULDRONS = tag("lava_cauldrons");
    private static final TagKey<Block> ANVILS = tag("anvils");
    private static final TagKey<Block> TABLES = tag("enchanting_tables");
    private static final TagKey<Block> SMITHING = tag("smithing_tables");
    private static final TagKey<Block> DEEPSLATE = tag("deepslate");

    /** The answer for a craft type this class re-tests, or null to leave it to Goety. */
    public static Boolean structures(String craftType, Player player, BlockPos pos, Level level, int range) {
        return switch (craftType) {
            case "forge" -> forge(player, pos, level, range);
            case "magic" -> magic(player, pos, level, range);
            case "geoturgy" -> geoturgy(player, pos, level, range);
            default -> null;
        };
    }

    private static int count(Level level, BlockPos pos, int xz, int y, Predicate<BlockState> test, int needed) {
        int found = 0;
        for (int i = -xz; i <= xz; i++)
            for (int j = -y; j <= y; j++)
                for (int k = -xz; k <= xz; k++)
                    if (test.test(level.getBlockState(pos.offset(i, j, k))) && ++found >= needed)
                        return found;
        return found;
    }

    private static boolean has(Level level, BlockPos pos, int range, Predicate<BlockState> test, int needed) {
        return count(level, pos, range, range, test, needed) >= needed;
    }

    private static boolean missing(Player player, Block named) {
        if (player != null)
            player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noBlocks", named.getName()), true);
        return false;
    }

    private static boolean forge(Player player, BlockPos pos, Level level, int range) {
        if (!has(level, pos, range, s -> s.is(LAVA_CAULDRONS), 1))
            return missing(player, Blocks.LAVA_CAULDRON);
        if (!has(level, pos, range, s -> s.is(FURNACES), 2))
            return missing(player, Blocks.FURNACE);
        if (!has(level, pos, range, s -> s.is(ANVILS), 1))
            return missing(player, Blocks.ANVIL);
        return true;
    }

    private static boolean magic(Player player, BlockPos pos, Level level, int range) {
        int power = 0;
        for (int i = -range; i <= range && power < 16; i++)
            for (int j = -range; j <= range; j++)
                for (int k = -range; k <= range; k++) {
                    BlockPos at = pos.offset(i, j, k);
                    float bonus = level.getBlockState(at).getEnchantPowerBonus(level, at);
                    if (bonus > 0)
                        power += (int) bonus;
                }
        if (power < 16) {
            if (player != null)
                player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noEnchant"), true);
            return false;
        }
        boolean lectern = false;
        for (int i = -range; i <= range && !lectern; i++)
            for (int j = -range; j <= range && !lectern; j++)
                for (int k = -range; k <= range && !lectern; k++) {
                    BlockPos at = pos.offset(i, j, k);
                    lectern = level.getBlockState(at).getBlock() instanceof LecternBlock
                            && level.getBlockEntity(at) instanceof LecternBlockEntity book && !book.getBook().isEmpty();
                }
        if (!lectern) {
            if (player != null)
                player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noFill", Blocks.LECTERN.getName()), true);
            return false;
        }
        if (!has(level, pos, range, s -> s.is(TABLES), 1))
            return missing(player, Blocks.ENCHANTING_TABLE);
        return true;
    }

    private static boolean geoturgy(Player player, BlockPos pos, Level level, int range) {
        if (!has(level, pos, range, s -> s.getBlock() instanceof AmethystBlock, 8))
            return missing(player, Blocks.AMETHYST_BLOCK);
        if (!has(level, pos, range, s -> s.is(SMITHING), 1))
            return missing(player, Blocks.SMITHING_TABLE);
        // Goety counts 16 full deepslate blocks within the ritual range on every axis.
        int found = 0;
        for (int i = -range; i <= range && found < 16; i++)
            for (int j = -range; j <= range && found < 16; j++)
                for (int k = -range; k <= range && found < 16; k++) {
                    BlockPos at = pos.offset(i, j, k);
                    BlockState state = level.getBlockState(at);
                    if (state.is(DEEPSLATE) && state.isSolidRender(level, at))
                        found++;
                }
        if (found < 16) {
            if (player != null)
                player.displayClientMessage(Component.translatable("info.goety.ritual.structure.noFullBlocks", Blocks.DEEPSLATE.getName()), true);
            return false;
        }
        return true;
    }
}
