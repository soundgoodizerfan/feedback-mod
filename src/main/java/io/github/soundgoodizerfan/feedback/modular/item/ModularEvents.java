// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where vanilla's tools, weapons and armour arrive in the world, and each is made modular
 * ({@link ModularConvert}): loot (below, a global loot modifier), what a mob spawns holding, what a
 * -- for anything that got past those -- what a player finds in a pocket,
 * looked at once a second.
 */
public final class ModularEvents {

    private ModularEvents() {
    }

    /** Spectacles' lenses reach: block interaction range grows with the magnification the lens figure carries. */
    public static void onSpectacleReach(top.theillusivec4.curios.api.event.CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(io.github.soundgoodizerfan.feedback.registry.FModular.curio("spectacles")) || ModularStacks.broken(stack))
            return;
        ModularFigures f = ModularStacks.figures(stack);
        float extra = f == null ? 0f : Math.max(0f, f.get(ModularFigures.Fig.MAGNIFICATION) - 1f) * io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning.SPECTACLE_REACH;
        if (extra <= 0f)
            return;
        event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        io.github.soundgoodizerfan.feedback.Feedback.id("spectacles_" + event.getSlotContext().identifier() + "_" + event.getSlotContext().index()),
                        extra, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
    }

    /** Once a second is plenty: a stack this rarely sits unconverted long enough to be used. */
    private static final int INVENTORY_INTERVAL_TICKS = 20;

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % INVENTORY_INTERVAL_TICKS != 0)
            return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (ModularConvert.convertible(stack))
                inv.setItem(i, ModularConvert.convert(stack, player.getUUID().hashCode() * 41L + i));
            else
                ForeignDishes.convert(inv, i);
        }
    }

    /** A mob's gear, as it enters the world: spawned with it, or loaded holding it. */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob)
                || mob.getType().is(io.github.soundgoodizerfan.feedback.registry.FTags.KEEPS_OWN_GEAR))
            return;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack held = mob.getItemBySlot(slot);
            if (ModularConvert.convertible(held))
                mob.setItemSlot(slot, ModularConvert.convert(held, mob.getUUID().hashCode() * 41L + slot.ordinal()));
            else {
                // A hand holds one stack: more than fits it stays what it was.
                List<ItemStack> dishes = ForeignDishes.convert(held);
                if (dishes.size() == 1 && dishes.get(0) != held)
                    mob.setItemSlot(slot, dishes.get(0));
            }
        }
    }

    /**
     * An edge is ground at a grindstone (a block in {@code #feedback:grindstones}): shift-use with
     * an edged modular tool in hand sets the next edge and costs a little of the tool. It was
     * sneak-scroll anywhere, which made regrinding free and instant -- a keen edge for the dig and
     * a blunt one for the walk home with nothing to pay.
     */
    public static void onGrindstone(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                || !event.getLevel().getBlockState(event.getPos()).is(io.github.soundgoodizerfan.feedback.registry.FTags.GRINDSTONES)
                || !ModularStacks.edged(stack))
            return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel().isClientSide)
            return;
        Edge edge = ModularStacks.grind(stack, player);
        if (edge == null)
            return;
        event.getLevel().playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.GRINDSTONE_USE,
                net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp)
            io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.send(sp, net.minecraft.network.chat.Component.translatable("message.feedback.modular.edge",
                    net.minecraft.network.chat.Component.translatable("tooltip.feedback.modular.edge." + edge.getSerializedName())), 50);
    }

    /** A shield stops a blow up to what its face can take, and only that much of a harder one. */
    public static void onShieldBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        ItemStack shield = event.getEntity().getUseItem();
        // A guarded blade drawn back to be thrown is not held up to block.
        if (io.github.soundgoodizerfan.feedback.combat.hit.Strike.throwing(event.getEntity(), shield)) {
            event.setBlocked(false);
            return;
        }
        ModularFigures f = ModularStacks.figures(shield);
        if (!(shield.getItem() instanceof ModularShield))
            return;
        if (f == null || ModularStacks.broken(shield))
            return;
        event.setBlockedDamage(Math.min(event.getBlockedDamage(), RangedDispatch.capacity(event.getEntity(), shield)));
    }

    /** Converts what a loot table generated. */
    public static class ConvertLoot extends LootModifier {

        public static final MapCodec<ConvertLoot> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, ConvertLoot::new));

        public ConvertLoot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            ObjectArrayList<ItemStack> out = new ObjectArrayList<>();
            loot.forEach(s -> out.addAll(ForeignDishes.convert(ModularConvert.convert(s, context.getRandom().nextLong()))));
            return out;
        }

        @Override
        public MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}
