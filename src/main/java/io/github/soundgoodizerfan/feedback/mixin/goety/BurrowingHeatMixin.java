// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.Optional;

/**
 * A burning Burrowing spell swaps drops by smelting recipe. Here the drops come out at the spell's heat, changed if the thermal rows
 * change them there.
 *
 * <p>Taken from Goety (MIT part): the class and method names, its drop and recipe lookups as injection points, and the order of
 * {@code breakBlocks}'s arguments. Rejected: the recipe swap.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.magic.spells.geomancy.BurrowingSpell", remap = false)
public abstract class BurrowingHeatMixin {

    @Redirect(method = "breakBlocks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"),
            require = 0)
    private List<ItemStack> feedback$hotDrops(BlockState broken, ServerLevel level, BlockPos pos, BlockEntity be, Entity by, ItemStack tool,
            BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, Player player, SoundType sound, int silk, int fortune,
            int burning, int miningLevel) {
        List<ItemStack> drops = Block.getDrops(broken, level, pos, be, by, tool);
        if (burning <= 0)
            return drops;
        ForeignHeat.took("Goety Burrowing");
        return drops.stream().map(drop -> LooseCooking.instant(level, drop, ForeignHeatTuning.BURROW_TU)).toList();
    }

    @Redirect(method = "breakBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"), require = 0)
    private Optional<?> feedback$noSwap(RecipeManager recipes, RecipeType<?> type, RecipeInput input, Level level) {
        return Optional.empty();
    }
}
