// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * The program host: a module that runs a punch card on a {@link ControllerCore} the way a robot carries one, with the wearer's own
 * channels ({@link WearerChannel}). The card sits in the module's {@code program_card} role; the circuit in its {@code controller} role sets the
 * step speed and the program size as a Controller's does. One core per wearer lives in memory. A program fires only what the wearer
 * could: switches the suit can run, and the casts slotted on the five cast keys, through {@code Casts.fire} with every check a key press has.
 */
public final class SuitPrograms {

    private SuitPrograms() {
    }

    private static final class Host implements ControllerCore.Locals {
        final ServerPlayer player;
        final boolean[] on = new boolean[WearerChannel.values().length];
        final ControllerCore core;

        Host(ServerPlayer player) {
            this.player = player;
            this.core = new ControllerCore(() -> player.level(), () -> { }, this, () -> SuitServer.powered(player), s -> s.is(FTags.PUNCH_CARDS))
                    .withCircuitSlot(false);
        }

        @Override
        public boolean wearer() {
            return true;
        }

        @Override
        public float read(int channel, int argument) {
            WearerChannel c = WearerChannel.of(channel);
            return c == null ? 0f : SuitPrograms.read(player, c);
        }

        @Override
        public void write(int channel, boolean value) {
            WearerChannel c = WearerChannel.of(channel);
            if (c == null || !c.actuator())
                return;
            boolean was = on[channel];
            on[channel] = value;
            if (value == was)
                return;
            Ability a = c.ability();
            if (a != null) {
                SuitServer.setSwitch(player, a, value);
                return;
            }
            int key = c.castKey();
            if (key >= 0 && value)
                Casts.fire(player, key);
            else if (key >= 0)
                Casts.release(player, key);
        }
    }

    private static final Map<UUID, Host> HOSTS = new HashMap<>();

    /** One reading of the wearer for a sensor card. */
    static float read(ServerPlayer p, WearerChannel c) {
        Ability a = c.ability();
        if (a != null && !c.actuator())
            return SuitServer.switchOn(p, a) ? 1f : 0f;
        return switch (c) {
            case HEALTH -> p.getHealth() / Math.max(1f, p.getMaxHealth());
            case HUNGER -> p.getFoodData().getFoodLevel() / 20f;
            case STAMINA -> Stamina.get(p) / Math.max(1f, Stamina.max(p));
            case SUIT_HEAT -> SuitServer.heatOf(p);
            case SUIT_CHARGE -> ExoSuit.chargeShare(p.getItemBySlot(EquipmentSlot.CHEST));
            case FALL_SPEED -> (float) Math.max(0d, -p.getDeltaMovement().y);
            case IN_WATER -> p.isInWater() ? 1f : 0f;
            case ON_FIRE -> p.isOnFire() ? 1f : 0f;
            case SCAN_HOSTILES -> SuitScan.lastHostile(p);
            case SCAN_NEAREST -> SuitScan.lastNearest(p);
            default -> 0f;
        };
    }

    /** Steps a wearer's program one tick: seats the card and circuit the module holds, then lets the core run. */
    static void tick(ServerPlayer p, float[] m) {
        Host h = HOSTS.computeIfAbsent(p.getUUID(), id -> new Host(p));
        ItemStack card = held(p, "program_card");
        ControllerCore core = h.core;
        if (!ItemStack.matches(core.getItem(0), card))
            core.setItem(0, card.copy());
        ItemStack circuit = held(p, "controller");
        if (!ItemStack.matches(core.circuit(), circuit)) {
            if (circuit.isEmpty() && !core.circuit().isEmpty())
                core.takeCircuit();
            else if (core.canFitCircuit(circuit))
                core.fitCircuit(circuit.copy());
        }
        core.tickServer();
    }

    /** The stack held in role {@code roleName} of the first module worn on the chest that has one, or empty. */
    private static ItemStack held(ServerPlayer p, String roleName) {
        ItemStack piece = p.getItemBySlot(EquipmentSlot.CHEST);
        ModularDesign d = piece.isEmpty() ? null : ModularStacks.design(piece);
        ModularType t = d == null ? null : ModularTypes.known(d.type());
        if (t == null)
            return ItemStack.EMPTY;
        for (ModularDesign.Part slot : d.parts()) {
            var role = t.roles().get(slot.role());
            if (role == null || !role.name().startsWith("upgrade") || slot.sub().isEmpty() || ModularStacks.broken(slot.sub()))
                continue;
            ModularDesign md = ModularStacks.design(slot.sub());
            ModularType mt = md == null ? null : ModularTypes.known(md.type());
            if (mt == null)
                continue;
            for (ModularDesign.Part mp : md.parts())
                if (mt.roles().get(mp.role()).name().equals(roleName) && !mp.sub().isEmpty())
                    return mp.sub();
        }
        return ItemStack.EMPTY;
    }

    /** A program stops when the module goes: switches it held are let go and the core forgotten. */
    static void forget(ServerPlayer p) {
        Host h = HOSTS.remove(p.getUUID());
        if (h == null)
            return;
        for (WearerChannel c : WearerChannel.values())
            if (h.on[c.ordinal()])
                h.write(c.ordinal(), false);
    }
}
