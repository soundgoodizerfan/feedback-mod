// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A Goety gravestone chooses the servant it trains from the blocks around it, and one of its tests is the vanilla anvil by identity
 * (inside a lambda). Every {@code BlockState.is(Block)} in those lambdas also accepts the block tag {@code feedback:ritual/anvils}
 * when the block asked for is the vanilla anvil.
 *
 * <p>Taken from Goety (MIT): the class name as a target. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.blocks.entities.GravestoneBlockEntity", remap = false)
public abstract class GravestoneAnvilMixin {

    @Redirect(method = "/lambda\\$.*/", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"), require = 0)
    private static boolean feedback$anvil(BlockState state, Block block) {
        return state.is(block) || block == Blocks.ANVIL
                && state.is(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "ritual/anvils")));
    }
}
