// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.process.Casting;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import io.github.soundgoodizerfan.feedback.process.Impression;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.MoltenVessel;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.ChatFormatting;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A casting vessel with a cavity the player made: empty, then filled, then a solid result once it has cooled enough to give up. There is
 * one item per <em>material of the mold</em>, not one per shape: the shape is the {@link Impression} on the stack, pressed from a pattern
 * into a clay blank at the casting table ({@code CastingTableBlockEntity}) or set round a pattern in metal.
 *
 * <h2>Clay and metal</h2>
 * A clay mold breaks on every pour. A metal mold carries its metal ({@link GearBuild.Fill}) and lasts while its own melting point is above the
 * melt's; poured with a melt as hot or hotter it melts into the pour and is lost, never refused ({@link #fill}).
 *
 * <h2>It is a workpiece, not a second heat system</h2>
 * A filled mold's temperature is {@link ItemHeat}, the same component and the same cooling every other loose item already has.
 */
public class MoldItem extends Item {

    private final boolean metal;

    public MoldItem(Properties properties, boolean metal) {
        super(properties);
        this.metal = metal;
    }

    public boolean isMetal() {
        return metal;
    }

    public static SimpleFluidContent contentOf(ItemStack stack) {
        return stack.getOrDefault(FDataComponents.MOLTEN_CONTENT.get(), SimpleFluidContent.EMPTY);
    }

    public static Optional<Impression> impressionOf(ItemStack stack) {
        return Optional.ofNullable(stack.get(FDataComponents.MOLD_IMPRESSION.get()));
    }

    /** How much melt a mold's cavity takes, in mB; zero for one with no impression. */
    public static int capacity(ItemStack mold) {
        return impressionOf(mold).map(Impression::volume).orElse(0);
    }

    /** What the mold's contents make, if the mold is full of a melt its impression can be cast in. */
    public static Optional<Casting> casting(ItemStack mold) {
        Optional<Impression> impression = impressionOf(mold);
        FluidStack held = contentOf(mold).copy();
        if (impression.isEmpty() || held.isEmpty())
            return Optional.empty();
        return CastingTable.get().find(held, impression.get());
    }

    /** Whether the mold is full and its contents have set: it can be turned out. */
    public static boolean isSet(ItemStack mold, Level level) {
        Optional<Impression> impression = impressionOf(mold);
        if (impression.isEmpty() || contentOf(mold).getAmount() < capacity(mold))
            return false;
        if (impression.get().forming())
            return CastingTable.get().melt(contentOf(mold).copy()).map(m -> ItemHeat.get(mold, level).value() <= m.freezing().value()).orElse(false);
        return casting(mold).map(c -> c.isSolidAt(ItemHeat.get(mold, level))).orElse(false);
    }

    /** Whether the mold's own metal outlasts a melt: its melting point is above where the melt sets. A clay mold never does. */
    public static boolean outlasts(ItemStack mold, CastingTable.Melt melt) {
        if (!(mold.getItem() instanceof MoldItem item) || !item.metal)
            return false;
        GearBuild.Fill made = mold.get(FModular.FILL.get());
        if (made == null)
            return false;
        var own = MaterialTable.get().materials().get(made.material());
        return own != null && own.thermal().meltingPoint().map(mp -> mp.value() > melt.freezing().value()).orElse(false);
    }

    /** The result of a pour: what {@link #fill} did. {@code fused} means the mold melted into the pour and is gone. */
    public record Fill(int added, boolean fused) {
        public static final Fill NONE = new Fill(0, false);
    }

    /**
     * Pours {@code offered} into the mold, up to its cavity; the pour sets the mold's temperature as a mix by volume (no latent heat). A metal
     * mold the melt is as hot as or hotter than melts into it: the amount poured is spent and the mold is gone ({@code fused}). A metal mold
     * being formed round its own pattern takes its own metal and never fuses.
     */
    public static Fill fill(ItemStack mold, FluidStack offered, Tu pourTu, Level level) {
        Optional<Impression> impression = impressionOf(mold);
        if (impression.isEmpty() || offered.isEmpty())
            return Fill.NONE;
        FluidStack held = contentOf(mold).copy();
        if (!held.isEmpty() && !FluidStack.isSameFluidSameComponents(held, offered))
            return Fill.NONE;
        int room = capacity(mold) - held.getAmount();
        int added = Math.min(room, offered.getAmount());
        if (added <= 0)
            return Fill.NONE;
        Optional<CastingTable.Melt> melt = CastingTable.get().melt(offered);
        if (melt.isEmpty())
            return Fill.NONE;
        if (mold.getItem() instanceof MoldItem item && item.metal && !impression.get().forming() && !outlasts(mold, melt.get()))
            return new Fill(added, true);
        if (!impression.get().forming() && CastingTable.get().find(offered, impression.get()).isEmpty())
            return Fill.NONE;
        float before = held.isEmpty() ? pourTu.value() : ItemHeat.get(mold, level).value();
        int total = held.getAmount() + added;
        mold.set(FDataComponents.MOLTEN_CONTENT.get(), SimpleFluidContent.copyOf(offered.copyWithAmount(total)));
        ItemHeat.set(mold, new Tu((before * held.getAmount() + pourTu.value() * added) / total), level);
        return new Fill(added, false);
    }

    /**
     * Turns a set mold out: returns what it made and leaves the mold empty (a clay mold breaks and is gone, a metal mold stays; a mold that
     * was forming round its pattern is the thing made). Call only when {@link #isSet}.
     */
    public static ItemStack turnOut(ItemStack mold) {
        Impression impression = impressionOf(mold).orElseThrow();
        ItemStack made;
        if (impression.forming()) {
            made = mold.copy();
            made.set(FDataComponents.MOLD_IMPRESSION.get(), impression.forming(false));
            made.remove(FDataComponents.MOLTEN_CONTENT.get());
            ItemHeat.clear(made);
            mold.setCount(0);
            return made;
        }
        made = casting(mold).orElseThrow().result().copy();
        mold.remove(FDataComponents.MOLTEN_CONTENT.get());
        ItemHeat.clear(mold);
        if (!(mold.getItem() instanceof MoldItem item) || !item.metal)
            mold.setCount(0);
        return made;
    }

    /** What is pressed in the mold, what is in it, what it will make and whether it has set. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Optional<Impression> impression = impressionOf(stack);
        if (impression.isEmpty())
            return;
        tooltip.add(Component.translatable("tooltip.feedback.mold.cavity", impression.get().pattern().getHoverName(), capacity(stack))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(metal ? "tooltip.feedback.mold.lasts" : "tooltip.feedback.mold.breaks").withStyle(ChatFormatting.DARK_GRAY));
        SimpleFluidContent content = contentOf(stack);
        if (content.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.feedback.mold.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        FluidStack melt = content.copy();
        tooltip.add(Component.translatable("tooltip.feedback.mold.holds", melt.getHoverName(), melt.getAmount()).withStyle(ChatFormatting.GRAY));
        if (impression.get().forming()) {
            tooltip.add(Component.translatable("tooltip.feedback.mold.forming").withStyle(ChatFormatting.GRAY));
        } else {
            Optional<Casting> casting = casting(stack);
            if (casting.isEmpty()) {
                tooltip.add(Component.translatable("tooltip.feedback.mold.nothing").withStyle(ChatFormatting.RED));
                return;
            }
            ItemStack result = casting.get().result();
            tooltip.add(Component.translatable("tooltip.feedback.mold.makes", result.getCount(), result.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        if (context.level() != null)
            tooltip.add(Component.translatable(isSet(stack, context.level())
                    ? "tooltip.feedback.mold.set" : "tooltip.feedback.mold.molten").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Component getName(ItemStack stack) {
        Optional<Impression> impression = impressionOf(stack);
        if (impression.isEmpty())
            return super.getName(stack);
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (metal && made != null)
            return Component.translatable("item.feedback.metal_mold.named",
                    Component.translatable("material." + made.material().getNamespace() + "." + made.material().getPath()),
                    impression.get().pattern().getHoverName());
        return Component.translatable("item.feedback.pressed_mold.named", impression.get().pattern().getHoverName());
    }

    /** Filling: an empty mold pressed against a vessel holding a melt takes what it can. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null)
            return InteractionResult.PASS;
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof MoltenVessel vessel))
            return InteractionResult.PASS;
        if (!contentOf(stack).isEmpty() || impressionOf(stack).isEmpty())
            return InteractionResult.PASS;
        // Consume the click on the client too, or use() fires on the same click and casts.
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        // Only a full mold's worth: a part-filled mold could neither cast nor be topped up.
        FluidTank tank = vessel.getTank();
        int capacity = capacity(stack);
        FluidStack drawn = tank.drain(capacity, IFluidHandler.FluidAction.SIMULATE);
        if (drawn.getAmount() < capacity)
            return InteractionResult.FAIL;
        Fill fill = fill(stack, drawn, vessel.getTemperature(), level);
        if (fill.added() <= 0)
            return InteractionResult.FAIL;
        tank.drain(fill.added(), IFluidHandler.FluidAction.EXECUTE);
        vessel.onDrained(drawn.copyWithAmount(fill.added()));
        if (fill.fused()) {
            // The mold melted into the pour: gone, the cast spoiled.
            level.playSound(null, context.getClickedPos(), net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 0.8f);
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(false);
    }

    /** Casting: a filled, cooled mold gives up its contents when used in the air. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (contentOf(stack).isEmpty())
            return InteractionResultHolder.pass(stack);
        if (!isSet(stack, level))
            return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            ItemStack result = turnOut(stack);
            if (!player.getInventory().add(result))
                player.drop(result, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
