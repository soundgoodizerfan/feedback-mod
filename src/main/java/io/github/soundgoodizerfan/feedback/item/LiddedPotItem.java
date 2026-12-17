// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodClock;
import io.github.soundgoodizerfan.feedback.process.FoodState;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * A pot with a waxed lid that carries one dish. Use it with a food in the other hand to seal it in: the dish's spoilage stops while it is
 * shut (the clock it carries is moved on by the time it spent inside when the lid comes off). Sneak-use takes the dish out; use it on a
 * block to set the dish down there as a {@link FeastBlockEntity feast}, and the pot comes away empty.
 */
public class LiddedPotItem extends Item {

    public LiddedPotItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pot = player.getItemInHand(hand);
        LiddedDish held = pot.get(FDataComponents.LIDDED.get());
        if (held != null) {
            if (!player.isShiftKeyDown())
                return InteractionResultHolder.pass(pot);
            if (!level.isClientSide) {
                give(player, unseal(held, level));
                pot.remove(FDataComponents.LIDDED.get());
            }
            return InteractionResultHolder.sidedSuccess(pot, level.isClientSide);
        }
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (other.isEmpty() || !other.has(DataComponents.FOOD) || other.getItem() instanceof LiddedPotItem)
            return InteractionResultHolder.pass(pot);
        if (!level.isClientSide) {
            Cooking.settle(other, level, io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level).value());
            pot.set(FDataComponents.LIDDED.get(), new LiddedDish(other.copyWithCount(1), FoodClock.now(level)));
            other.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(pot, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack pot = context.getItemInHand();
        LiddedDish held = pot.get(FDataComponents.LIDDED.get());
        Level level = context.getLevel();
        if (held == null || context.getPlayer() == null)
            return InteractionResult.PASS;
        BlockPos at = level.getBlockState(context.getClickedPos()).canBeReplaced() ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace());
        BlockState feast = FBlocks.FEAST.get().defaultBlockState();
        if (!level.getBlockState(at).canBeReplaced() || !feast.canSurvive(level, at))
            return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(at, feast);
            if (level.getBlockEntity(at) instanceof FeastBlockEntity be)
                be.set(unseal(held, level));
            pot.remove(FDataComponents.LIDDED.get());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The dish with its spoilage clock moved on by the time it spent shut in. */
    private static ItemStack unseal(LiddedDish held, Level level) {
        ItemStack dish = held.dish().copy();
        FoodState s = dish.get(FDataComponents.FOOD_STATE.get());
        if (s != null && s.stamp() > 0L)
            dish.set(FDataComponents.FOOD_STATE.get(), new FoodState(s.cook(), s.moisture(), s.pathogen(), s.toxin(), s.charred(), s.rot(),
                    s.stamp() + Math.max(0L, FoodClock.now(level) - held.sealed()), s.tempTu(), s.smoke(), s.salt()));
        return dish;
    }

    private static void give(Player player, ItemStack stack) {
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        LiddedDish held = stack.get(FDataComponents.LIDDED.get());
        tooltip.add(held == null ? Component.translatable("item.feedback.lidded_pot.empty")
                : Component.translatable("item.feedback.lidded_pot.holding", held.dish().getHoverName()));
    }

    /** The dish in the pot and the food clock when the lid went on. */
    public record LiddedDish(ItemStack dish, long sealed) {
        public static final com.mojang.serialization.Codec<LiddedDish> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.fieldOf("dish").forGetter(LiddedDish::dish),
                com.mojang.serialization.Codec.LONG.fieldOf("sealed").forGetter(LiddedDish::sealed)).apply(i, LiddedDish::new));
        public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, LiddedDish> STREAM_CODEC =
                net.minecraft.network.codec.StreamCodec.composite(ItemStack.STREAM_CODEC, LiddedDish::dish,
                        net.minecraft.network.codec.ByteBufCodecs.VAR_LONG, LiddedDish::sealed, LiddedDish::new);
    }
}
