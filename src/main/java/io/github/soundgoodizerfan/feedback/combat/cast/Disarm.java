// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.WinchDrive;

import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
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
        float chance = foe.getEquipmentDropChance(EquipmentSlot.MAINHAND);
        ItemStack drop = held.copy();
        foe.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (foe.getRandom().nextFloat() >= chance) {
            foe.level().playSound(null, foe.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_BREAK, foe.getSoundSource(), 0.8f, 1f);
            return;
        }
        if (chance <= 1f && drop.isDamageableItem()) // worn as a dead creature's weapon is
            drop.setDamageValue(drop.getMaxDamage() - foe.getRandom().nextInt(1 + foe.getRandom().nextInt(Math.max(drop.getMaxDamage() - 3, 1))));
        Vec3 from = foe.getEyePosition().add(0, -0.3, 0), way = p.position().add(0, 0.5, 0).subtract(from);
        ItemEntity item = new ItemEntity(foe.level(), from.x, from.y, from.z, drop, way.x * 0.12, LineTuning.DISARM_FLY, way.z * 0.12);
        item.setPickUpDelay(10);
        foe.level().addFreshEntity(item);
    }

    /** The weapon goes to a free place in the pack; with none it stays where it is, and {@link #onTick} keeps the hand off it. */
    private static void pack(ServerPlayer other) {
        Inventory inv = other.getInventory();
        ItemStack held = inv.getSelected();
        for (int i = Inventory.getSelectionSize(); i < inv.items.size(); i++)
            if (inv.items.get(i).isEmpty()) {
                inv.items.set(i, held);
                inv.items.set(inv.selected, ItemStack.EMPTY);
                break;
            }
        TAKEN.put(other.getUUID(), held.copy());
        other.getCooldowns().addCooldown(held.getItem(), LineTuning.DISARM_TICKS);
        other.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.feedback.disarmed", held.getHoverName()), true);
        off(other, held);
    }

    /** Moves {@code other}'s hand to a place that does not hold {@code weapon}. */
    private static void off(Player other, ItemStack weapon) {
        Inventory inv = other.getInventory();
        for (int i = 0; i < Inventory.getSelectionSize() && ItemStack.isSameItemSameComponents(inv.getSelected(), weapon); i++)
            inv.selected = (inv.selected + 1) % Inventory.getSelectionSize();
        if (other instanceof ServerPlayer s)
            s.connection.send(new ClientboundSetCarriedItemPacket(inv.selected));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (TAKEN.size() == 0 || !(event.getEntity() instanceof ServerPlayer p))
            return;
        ItemStack weapon = TAKEN.get(p.getUUID());
        if (weapon != null && ItemStack.isSameItemSameComponents(p.getMainHandItem(), weapon))
            off(p, weapon);
    }
}
