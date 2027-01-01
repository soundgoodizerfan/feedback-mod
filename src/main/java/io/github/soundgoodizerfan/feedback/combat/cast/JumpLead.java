// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.ExoSuit;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;
import io.github.soundgoodizerfan.feedback.suit.Wrist;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Jump Lead, held: charge from your suit's battery into an ally's suit, bracer or charged piece, as hard as the slower side's cells can be pushed for a moment. */
final class JumpLead {

    static final Casts.Hold HOLD = new Casts.Hold(TeamTuning.LEAD_DRAIN, JumpLead::tick, p -> JumpLead.LEADS.remove(p.getUUID()));

    private static final class Lead {
        final LivingEntity to;
        int ticks;

        Lead(LivingEntity to) {
            this.to = to;
        }
    }

    private static final Transient<Lead> LEADS = Transient.create();

    private JumpLead() {
    }

    static boolean act(ServerPlayer p) {
        if (SuitServer.spare(p) <= 0f)
            return Casts.refuse(p, "power");
        LivingEntity t = Casts.friend(p, TeamTuning.LEAD_REACH, e -> Allies.of(p, e) && hungry(e) != null);
        if (t == null)
            return Casts.refuse(p, "jump_lead");
        LEADS.put(p.getUUID(), new Lead(t));
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_SURGE.get(), 0.6f, 1.6f);
        Feedback.LOGGER.info("[jump_lead] {} to {}", p.getScoreboardName(), t.getScoreboardName());
        return true;
    }

    /** The first thing {@code e} wears or holds whose battery has room, or null. */
    private static ItemStack hungry(LivingEntity e) {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(e.getItemBySlot(EquipmentSlot.CHEST));
        if (e instanceof Player who)
            stacks.add(Wrist.worn(who));
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            stacks.add(e.getItemBySlot(slot));
        for (ItemStack s : stacks) {
            CompoundTag t = state(s);
            if (t != null && BatteryStack.ready(t) && !BatteryStack.full(t))
                return s;
        }
        return null;
    }

    /** The state of the battery that {@code piece} is or holds, or null. */
    private static CompoundTag state(ItemStack piece) {
        // a stack of several shares one state, so charging it would multiply the charge
        if (piece.getCount() != 1)
            return null;
        if (BatteryStack.is(piece))
            return BatteryStack.state(piece);
        return piece.getItem() instanceof Modular ? BatteryStack.state(ExoSuit.battery(piece)) : null;
    }

    /** Writes {@code next} as the state of the battery that {@code piece} is or holds; whatever else it holds stays where it was. */
    private static void write(ItemStack piece, CompoundTag next) {
        if (BatteryStack.is(piece)) {
            piece.set(FDataComponents.BATTERY.get(), next);
            return;
        }
        List<ItemStack> held = new ArrayList<>(piece.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
        for (ItemStack s : held)
            if (BatteryStack.is(s)) {
                s.set(FDataComponents.BATTERY.get(), next);
                break;
            }
        piece.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(held));
    }

    private static boolean tick(ServerPlayer p) {
        Lead lead = LEADS.get(p.getUUID());
        if (lead == null || !lead.to.isAlive() || lead.to.level() != p.level() || p.distanceTo(lead.to) > TeamTuning.LEAD_REACH + 1
                || !p.hasLineOfSight(lead.to) || !Allies.of(p, lead.to)
                || p.getLookAngle().dot(lead.to.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize()) < 0.8) {
            LEADS.remove(p.getUUID());
            return false;
        }
        Vec3 from = p.position().add(0, 1, 0), to = lead.to.getBoundingBox().getCenter();
        if (lead.ticks % 4 == 0)
            CastFx.streak(p.serverLevel(), from, to, CastFx.ICE, 0.03f, 4);
        if (++lead.ticks % TeamTuning.LEAD_EVERY != 0)
            return true;
        ItemStack piece = hungry(lead.to);
        CompoundTag theirs = piece == null ? null : state(piece);
        CompoundTag mine = BatteryStack.state(ExoSuit.battery(p.getItemBySlot(EquipmentSlot.CHEST)));
        float spare = SuitServer.spare(p);
        if (theirs == null || mine == null || spare <= 0f) {
            LEADS.remove(p.getUUID());
            return false;
        }
        float room = BatteryStack.effectiveCapacity(theirs) - BatteryStack.charge(theirs);
        float sent = Math.min(Math.min(BatteryStack.outRate(mine), BatteryStack.inRate(theirs)) * TeamTuning.LEAD_SURGE * TeamTuning.LEAD_EVERY,
                Math.min(spare, room / (1f - TeamTuning.LEAD_LOSS)));
        CompoundTag next = theirs.copy();
        BatteryStack.store(next, sent * (1f - TeamTuning.LEAD_LOSS));
        write(piece, next);
        SuitServer.lend(p, sent, sent * TeamTuning.LEAD_LOSS);
        return true;
    }
}
