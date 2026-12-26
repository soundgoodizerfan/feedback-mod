// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.feast;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.item.SauceBottleItem;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.process.Canning;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.modular.prep.DishCard;
import io.github.soundgoodizerfan.feedback.modular.prep.Plating;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A dish set down: a bare container, a dish at any stage, or any food out of a lidded pot. Foods are laid on it and taken off by hand
 * ({@link Plating} does the arithmetic), and it is eaten a helping at a time. Helpings share the dish's hunger and saturation exactly, so
 * eating in place feeds as much as eating it in the hand; a helping's effects are the dish's own, so a helping of a risky dish is as risky
 * as the dish. Once a helping is gone it can only be eaten: what is left has no build. A hot dish burns the hand that touches it
 * ({@link HotContact}), as lifting it would. Nothing ticks, and it is sent to clients only when it changes.
 */
public class FeastBlockEntity extends BlockEntity {

    /** Most helpings a dish is eaten in; a smaller meal has as many as it has hunger points. */
    private static final int HELPINGS = 4;

    private ItemStack dish = ItemStack.EMPTY;
    /** Helpings left, and how many the whole dish had when it was set down (0 for a bare container). */
    private int left, of;

    public FeastBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.FEAST.get(), pos, state);
    }

    public ItemStack dish() {
        return dish;
    }

    /**
     * What a dish stands as: a pie, a flatbread laid flat or rolled, a loaf and a sandwich are eaten away with their container, a serving is a
     * pot's in its bowl. A food no dish is made in (a vanilla stew) is none, and lies flat.
     */
    public enum Vessel {
        NONE, BOWL, CROCK, PLATE, SKEWER, PIE, FLATBREAD, ROLL, LOAF, SANDWICH, SERVING
    }

    /** The container of {@link #dish}, worked out once for each: a bare one that is a plain item is looked up among the dish types. */
    private GearBuild.Fill container;
    private ItemStack containerOf;

    /** The container it is in, bare or with food in it, or null. */
    public GearBuild.Fill container() {
        if (containerOf != dish && level != null) {
            container = dish.isEmpty() ? null : Plating.containerIn(dish, level);
            containerOf = dish;
        }
        return container;
    }

    /** Which shape it stands as. */
    public Vessel vessel() {
        if (dish.is(FItems.MEAL.get()))
            return Vessel.SERVING;
        GearBuild.Fill container = container();
        if (container == null || !container.part().getNamespace().equals(Feedback.MOD_ID))
            return Vessel.NONE;
        return switch (container.part().getPath()) {
            case "ceramic_bowl" -> container.variant().equals("crock") ? Vessel.CROCK : Vessel.BOWL;
            case "ceramic_plate" -> Vessel.PLATE;
            case "wooden_skewer" -> Vessel.SKEWER;
            case "pastry_dough" -> Vessel.PIE;
            case "wrap_container", "flatbread_dough" -> container.variant().equals("roll") ? Vessel.ROLL : Vessel.FLATBREAD;
            case "dough" -> Vessel.LOAF;
            case "bread_slice" -> Vessel.SANDWICH;
            default -> Vessel.NONE;
        };
    }

    /** How many quarters of it are left, 4 for one nobody has eaten from: what a dish eaten with its container is drawn and touched by. */
    public int quarters() {
        return Math.clamp((int) Math.ceil(4 * share()), 1, 4);
    }

    /** Whether some of it is eaten. */
    public boolean begun() {
        return left < of;
    }

    /** Helpings left. */
    public int left() {
        return left;
    }

    /** Helpings the whole dish had. */
    public int helpings() {
        return of;
    }

    /** How much of the dish is left, 1 for one nobody has eaten from. */
    public float share() {
        return of == 0 ? 1f : left / (float) of;
    }

    /** Sets a dish or a bare container down whole. */
    public void set(ItemStack dish) {
        this.dish = dish.copyWithCount(1);
        FoodProperties whole = dish.get(DataComponents.FOOD);
        left = of = whole == null ? 0 : Math.clamp(whole.nutrition(), 1, HELPINGS);
        changed();
    }

    /** What breaking it gives back: all of it while nobody has eaten from it, else the container it was served in. */
    public ItemStack drop() {
        return level == null || dish.isEmpty() ? ItemStack.EMPTY : begun() ? Plating.leftBehind(dish, level) : dish;
    }

    private void changed() {
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    private void settle(ItemStack stack) {
        Cooking.settle(stack, level, AmbientTable.at(level, worldPosition).value());
    }

    private void sound(SoundEvent sound) {
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.7f, 1f);
    }

    private static void say(ServerPlayer player, Component text) {
        HudReadoutPayload.send(player, text, ProcessTuning.BITE_HUD_TICKS);
    }

    /** One of {@code held} laid on top. A refusal says why; the food stays in the hand either way. */
    public void lay(ServerPlayer player, ItemStack held) {
        if (begun()) {
            say(player, Component.translatable("plating.feedback.begun"));
            return;
        }
        settle(dish);
        settle(held);
        Plating.Laid laid = Plating.lay(dish, held, level);
        if (laid == null) {
            say(player, Component.translatable("plating.feedback.no"));
            return;
        }
        if (!laid.dish().isEmpty()) {
            ItemStack back = player.hasInfiniteMaterials() ? ItemStack.EMPTY : Plating.remainder(held);
            held.consume(1, player);
            if (!back.isEmpty())
                ItemHandlerHelper.giveItemToPlayer(player, back);
            sound(back.isEmpty() ? SoundEvents.ITEM_FRAME_ADD_ITEM : SoundEvents.BOTTLE_EMPTY);
            set(laid.dish());
        }
        Component missing = laid.dish().isEmpty() ? null : missing(player);
        Component said = laid.said();
        if (missing != null)
            said = said == null ? missing : said.copy().append(" ").append(missing);
        if (said != null)
            say(player, said);
    }

    /**
     * {@code share} of a serving of {@code sauce} poured over the dish. False when it was refused or there is nothing to pour on, and the player
     * is told, once a second at most: a held bottle asks again every step.
     */
    public boolean pour(ServerPlayer player, ItemStack sauce, float share) {
        if (begun()) {
            refuse(player, Component.translatable("plating.feedback.begun"));
            return false;
        }
        settle(dish);
        ItemStack settled = sauce.copy();
        settle(settled);
        Plating.Laid laid = Plating.pour(dish, settled, share, level);
        if (laid == null) {
            refuse(player, Component.translatable("plating.feedback.no"));
            return false;
        }
        if (laid.dish().isEmpty()) {
            refuse(player, laid.said());
            return false;
        }
        sound(SoundEvents.BOTTLE_EMPTY);
        set(laid.dish());
        if (laid.said() != null)
            refuse(player, laid.said());
        return true;
    }

    private long told;

    private void refuse(ServerPlayer player, Component text) {
        long now = level.getGameTime();
        if (now - told < 20L)
            return;
        told = now;
        say(player, text);
    }

    /** The sauce on a dish that holds nothing else drawn up into the empty bottle {@code held}, two servings at most; the rest stays. */
    public void draw(ServerPlayer player, InteractionHand hand, ItemStack held) {
        if (begun()) {
            say(player, Component.translatable("plating.feedback.begun"));
            return;
        }
        settle(dish);
        Plating.Drawn drawn = Plating.draw(dish, ModularTuning.SAUCE_BOTTLE_SERVINGS, level);
        if (drawn == null) {
            say(player, Component.translatable("feedback.sauce_bottle.nothing"));
            return;
        }
        if (SauceBottleItem.tooThick(drawn.sauce())) {
            say(player, Component.translatable("feedback.sauce_bottle.thick"));
            return;
        }
        sound(SoundEvents.BOTTLE_FILL);
        // The same click, still held, would pour it straight back.
        player.getCooldowns().addCooldown(held.getItem(), 10);
        SauceBottleItem.give(player, hand, held, drawn.sauce(), drawn.servings());
        set(drawn.dish());
    }

    /** A jar of sauce ({@link Canning#holdsSauce}) poured whole over the dish; the empty jar comes back. */
    public void pourJar(ServerPlayer player, InteractionHand hand, ItemStack jar) {
        if (pour(player, Canning.sauceIn(jar, level), 1f) && !player.hasInfiniteMaterials())
            player.setItemInHand(hand, new ItemStack(FItems.JAR.get()));
    }

    /** Whether a spoon beating here means something: a bowl with foods in it that nobody has eaten from. */
    public boolean beatable() {
        return level != null && !begun() && Plating.beatable(dish, level);
    }

    /** How hot the dish is, in Tu: what a hand on a spoon over it feels. */
    public float temperature() {
        return ItemHeat.get(dish, level).value();
    }

    /** One second of beating at {@code strength}. A refusal is said only on the {@code first} second of a hold, so a long hold does not repeat it. */
    public void beat(ServerPlayer player, float strength, boolean first) {
        if (begun()) {
            if (first)
                say(player, Component.translatable("plating.feedback.begun"));
            return;
        }
        settle(dish);
        Plating.Laid laid = Plating.beat(dish, strength, level);
        if (laid == null)
            return;
        if (laid.dish().isEmpty()) {
            if (first)
                say(player, laid.said());
            return;
        }
        sound(SoundEvents.PLAYER_SWIM);
        set(laid.dish());
        if (laid.said() != null)
            say(player, laid.said());
    }

    /** What the Recipe Card in the off hand still asks for, or null without one or with nothing missing. */
    private Component missing(ServerPlayer player) {
        DishCard card = player.getOffhandItem().get(FDataComponents.DISH_CARD.get());
        if (card == null)
            return null;
        List<Material.Kind> still = card.missing(Plating.kinds(dish, level));
        return Component.translatable(still.isEmpty() ? "plating.feedback.card.done" : "plating.feedback.card.missing",
                ComponentUtils.formatList(new ArrayList<>(still), k -> Component.translatable("feedback.jei.kind." + k.getSerializedName())));
    }

    /** The topmost piece lifted off with a knife. */
    void takeOff(ServerPlayer player) {
        if (begun()) {
            say(player, Component.translatable("plating.feedback.begun"));
            return;
        }
        if (Plating.rolled(dish, level)) {
            say(player, Component.translatable("plating.feedback.rolled"));
            return;
        }
        settle(dish);
        Plating.Taken taken = Plating.takeOff(dish, level);
        if (taken == null) {
            say(player, Component.translatable("plating.feedback.nothing_to_take"));
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, taken.piece());
        sound(SoundEvents.ITEM_FRAME_REMOVE_ITEM);
        set(taken.dish());
        if (dish.isEmpty())
            level.removeBlock(worldPosition, false);
    }

    /** Whether it is a flatbread with food on it that nobody has eaten from, rolled up or flat: a hand swept across it rolls or opens it. */
    public boolean rolls() {
        return !begun() && Plating.rolls(dish, level);
    }

    /** A flatbread rolled up over its filling, or laid flat again, by hand. */
    public void roll(ServerPlayer player) {
        if (!rolls())
            return;
        settle(dish);
        ItemStack rolled = Plating.roll(dish, level);
        if (rolled.isEmpty())
            return;
        HotContact.burn(player, ItemHeat.get(dish, level));
        sound(SoundEvents.WOOL_PLACE);
        set(rolled);
    }

    /** The dish lifted into the empty main hand; an overfull one spills as any carried dish does. */
    void pickUp(ServerPlayer player) {
        if (begun()) {
            say(player, Component.translatable("plating.feedback.begun"));
            return;
        }
        settle(dish);
        ItemStack up = dish;
        dish = ItemStack.EMPTY;
        level.removeBlock(worldPosition, false);
        DishBake.carry(up);
        HotContact.burn(player, ItemHeat.get(up, level));
        player.setItemInHand(InteractionHand.MAIN_HAND, up);
    }

    /** One helping for {@code player}; the last one leaves the bare container, or clears the block. A hot dish burns first and the helping is still served. */
    void serve(ServerPlayer player) {
        if (left <= 0)
            return;
        settle(dish);
        FoodProperties whole = dish.get(DataComponents.FOOD);
        if (whole == null || !player.canEat(whole.canAlwaysEat()))
            return;
        HotContact.burn(player, ItemHeat.get(dish, level));
        int eaten = of - left;
        ItemStack helping = dish.copyWithCount(1);
        FoodProperties part = new FoodProperties(whole.nutrition() * (eaten + 1) / of - whole.nutrition() * eaten / of, whole.saturation() / of,
                whole.canAlwaysEat(), whole.eatSeconds(), java.util.Optional.empty(), whole.effects());
        helping.set(DataComponents.FOOD, part);
        ItemStack finished = helping.copy();
        player.eat(level, helping, part);
        net.neoforged.neoforge.event.EventHooks.onItemUseFinish(player, finished, 0, helping);
        if (--left > 0) {
            changed();
            return;
        }
        ItemStack bare = Plating.leftBehind(dish, level);
        if (!bare.isEmpty()) {
            set(bare);
            return;
        }
        ItemStack back = DishBake.buildOf(dish) == null ? Plating.remainder(dish) : ItemStack.EMPTY;
        dish = ItemStack.EMPTY;
        level.removeBlock(worldPosition, false);
        if (!back.isEmpty())
            Block.popResource(level, worldPosition, back);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!dish.isEmpty())
            tag.put("dish", dish.save(registries));
        tag.putInt("left", left);
        tag.putInt("of", of);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dish = tag.contains("dish") ? ItemStack.parse(registries, tag.getCompound("dish")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        left = tag.getInt("left");
        of = tag.getInt("of");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
