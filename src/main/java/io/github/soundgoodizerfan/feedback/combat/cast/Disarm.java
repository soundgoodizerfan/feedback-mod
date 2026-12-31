// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Disarm: the line takes the weapon out of the hands of whoever the fighter has just parried. A creature is without it for good, and it comes to the
 * fighter only as often as the creature would have dropped it, else it breaks on the way. A player keeps theirs, but it goes into the pack
 * and cannot be drawn for a while.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Disarm {

    /** The weapon each disarmed player cannot draw yet. */
    private static final Transient<ItemStack> TAKEN = Transient.create(LineTuning.DISARM_TICKS);

    private Disarm() {
    }

    static boolean act(ServerPlayer p) {
        WinchDrive w = Lines.drive(p, SkillKey.DISARM);
        if (w == null)
            return false;
        LivingEntity foe = Bind.parried(p);
        if (foe == null || !foe.isAlive() || foe.level() != p.level() || foe.distanceTo(p) > LineTuning.DISARM_REACH * w.line() || !p.hasLineOfSight(foe))
            return Casts.refuse(p, "disarm");
        if (Allies.of(p, foe) || foe instanceof Player other && !p.canHarmPlayer(other))
            return Casts.refuse(p, "disarm");
        ItemStack held = foe.getMainHandItem();
        if (held.isEmpty() || Unmoved.on(foe) || !(foe instanceof Mob) && !(foe instanceof ServerPlayer))
            return Casts.refuse(p, "disarm_bare");
        if (!WinchDrive.run(p, LineTuning.DISARM_WIND))
            return false;
        Lines.cut(p);
        Bind.forget(p);
        foe.stopUsingItem();
        if (foe instanceof ServerPlayer other)
            pack(other);
        else
            take(p, (Mob) foe, held);
        StateMoves.land(p, SkillKey.DISARM, foe);
        Vec3 hand = foe.getEyePosition().add(0, -0.4, 0);
        CastFx.streak(p.serverLevel(), hand, p.position().add(0, 1.1, 0), CastFx.STEEL, 0.08f, 8);
        CastFx.shards(p.serverLevel(), hand, CastFx.STEEL, 0.8f, 6);
        CastFx.sound(p.serverLevel(), hand, FSounds.CAST_GUARD.get(), 1f, 1.4f);
        return true;
    }

    private static void take(ServerPlayer p, Mob foe, ItemStack held) {
        // Over 1 is a weapon it picked up, which vanilla always gives back as it is.
        // A fox holds what it picked up in its mouth and always drops it, whatever its chance says.
        float chance = foe instanceof Fox ? 2f : foe.getEquipmentDropChance(EquipmentSlot.MAINHAND);
        ItemStack drop = held.copy();
        foe.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (foe.getRandom().nextFloat() >= chance) {
            foe.level().playSound(null, foe.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_BREAK, foe.getSoundSource(), 0.8f, 1f);
            return;
        }
        if (chance <= 1f && drop.isDamageableItem()) // worn as a dead creature's weapon is
            drop.setDamageValue(drop.getMaxDamage() - foe.getRandom().nextInt(1 + foe.getRandom().nextInt(Math.max(drop.getMaxDamage() - 3, 1))));
        Vec3 from = foe.getEyePosition().add(0, -0.3, 0), way = p.position().add(0, 0.5, 0).subtract(from);
        ItemEntity item = new ItemEntity(foe.level(), from.x, from.y, from.z, drop, way.x * LineTuning.DISARM_COME, LineTuning.DISARM_FLY, way.z * LineTuning.DISARM_COME);
        item.setPickUpDelay(10);
        foe.level().addFreshEntity(item);
    }

    /** The weapon goes to a free place in the pack; with none it stays where it is, and nothing can be done with it. */
    private static void pack(ServerPlayer other) {
        ItemStack held = other.getMainHandItem();
        TAKEN.put(other.getUUID(), held.copy());
        other.getCooldowns().addCooldown(held.getItem(), LineTuning.DISARM_TICKS);
        other.displayClientMessage(Component.translatable("message.feedback.disarmed", held.getHoverName()), true);
        stow(other, EquipmentSlot.MAINHAND);
        off(other);
    }

    /** Moves what is in {@code hand} to a free place in the pack, if there is one. */
    private static void stow(ServerPlayer who, EquipmentSlot hand) {
        Inventory inv = who.getInventory();
        for (int i = Inventory.getSelectionSize(); i < inv.items.size(); i++)
            if (inv.items.get(i).isEmpty()) {
                inv.items.set(i, who.getItemBySlot(hand));
                who.setItemSlot(hand, ItemStack.EMPTY);
                return;
            }
    }

    /** Moves {@code who}'s hand to a place that does not hold the weapon they lost. */
    private static void off(ServerPlayer who) {
        Inventory inv = who.getInventory();
        for (int i = 0; i < Inventory.getSelectionSize() && taken(who, inv.getSelected()); i++)
            inv.selected = (inv.selected + 1) % Inventory.getSelectionSize();
        who.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));
    }

    /** Whether {@code stack} is the weapon {@code who} has just lost: by what it is built of, since its charge, heat and wear go on changing. */
    private static boolean taken(Player who, ItemStack stack) {
        ItemStack lost = TAKEN.size() == 0 || stack.isEmpty() ? null : TAKEN.get(who.getUUID());
        if (lost == null || !ItemStack.isSameItem(lost, stack))
            return false;
        var build = ModularStacks.build(lost);
        return build == null || build.equals(ModularStacks.build(stack));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (TAKEN.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        if (taken(p, p.getMainHandItem()))
            off(p);
        if (taken(p, p.getOffhandItem()))
            stow(p, EquipmentSlot.OFFHAND);
    }

    // The hand is moved once a tick; these stop a blow or a use that comes before it, and one with nowhere to move to.

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (taken(event.getEntity(), event.getEntity().getMainHandItem()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (taken(event.getEntity(), event.getItemStack()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (taken(event.getEntity(), event.getItemStack()))
            event.setUseItem(TriState.FALSE);
    }

    @SubscribeEvent
    public static void onUseOn(PlayerInteractEvent.EntityInteract event) {
        if (taken(event.getEntity(), event.getItemStack()))
            event.setCanceled(true);
    }
}
