// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.MarkAndFire;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText;
import io.github.soundgoodizerfan.feedback.control.feedtape.Runtime;
import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.network.chat.Component;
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

    /** Which worn thing holds the program module. A wearer runs one program: the helm's when both hold one. */
    enum Seat {
        HELM, WRIST
    }

    private static final class Host implements ControllerCore.Locals {
        final ServerPlayer player;
        final Seat seat;
        final boolean[] on = new boolean[WearerChannel.values().length];
        final ControllerCore core;

        Host(ServerPlayer player, Seat seat) {
            this.player = player;
            this.seat = seat;
            this.core = new ControllerCore(() -> player.level(), () -> { }, this,
                    seat == Seat.HELM ? () -> SuitServer.powered(player) : () -> Wrist.powered(player), s -> s.is(FTags.PUNCH_CARDS))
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
            else if (value)
                mark(player, c);
        }
    }

    private static final Map<UUID, Host> HOSTS = new HashMap<>();

    /** A program working Mark and Fire; {@link MarkAndFire} refuses a wearer with neither the skill nor a Targeting blob. */
    private static void mark(ServerPlayer p, WearerChannel c) {
        switch (c) {
            case MARK_PREV -> MarkAndFire.programPick(p, -1);
            case MARK_NEXT -> MarkAndFire.programPick(p, 1);
            case MARK_HEAD -> MarkAndFire.programPart(p, 0);
            case MARK_CHEST -> MarkAndFire.programPart(p, 1);
            case MARK_LEGS -> MarkAndFire.programPart(p, 2);
            case MARK_FEET -> MarkAndFire.programPart(p, 3);
            case MARK_LAY -> MarkAndFire.programLay(p);
            case MARK_FIRE -> MarkAndFire.programFire(p);
            default -> {
            }
        }
    }

    /** What the bracer's program is doing, as {@link WristSyncPayload} numbers it; {@code module} says a program module is on it. */
    static int state(ServerPlayer p, boolean module) {
        Host h = HOSTS.get(p.getUUID());
        if (h == null || h.seat != Seat.WRIST)
            return module ? WristSyncPayload.STOPPED : WristSyncPayload.NONE;
        Runtime r = h.core.runtime();
        if (r != null)
            return r.stopped() ? WristSyncPayload.FAILED : r.finished() ? WristSyncPayload.STOPPED : WristSyncPayload.RUNNING;
        if (h.core.program() == null)
            return WristSyncPayload.NONE;
        return h.core.program().runnable() ? WristSyncPayload.STOPPED : WristSyncPayload.FAILED;
    }

    /** The bracer's program's last messages, oldest first: what it printed, and why it failed. */
    static List<Component> log(ServerPlayer p) {
        Host h = HOSTS.get(p.getUUID());
        if (h == null || h.seat != Seat.WRIST)
            return List.of();
        List<Runtime.Line> lines = h.core.lines();
        List<Component> out = new ArrayList<>();
        for (Runtime.Line line : lines.subList(Math.max(0, lines.size() - WristSyncPayload.LOG_LINES), lines.size()))
            out.add(FeedtapeText.line(line.text().length() <= WristSyncPayload.LINE_LENGTH ? line
                    : new Runtime.Line(line.key(), line.text().substring(0, WristSyncPayload.LINE_LENGTH), line.line())));
        return out;
    }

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
            case MARK_PICKED -> MarkAndFire.picked(p) ? 1f : 0f;
            case MARK_DISTANCE -> MarkAndFire.pickDistance(p);
            case MARK_CHANCE -> MarkAndFire.pickChance(p);
            case MARK_COUNT -> MarkAndFire.marked(p);
            case BRACER_CHARGE -> Wrist.chargeShare(p);
            default -> 0f;
        };
    }

    /**
     * Steps a wearer's program one tick from the module on {@code piece} (the helm or the exo bracer, as {@code seat} says): seats the card
     * and circuit the module holds, then lets the core run. The helm takes the program from the bracer; the bracer waits while the helm has it.
     */
    static void tick(ServerPlayer p, Seat seat, ItemStack piece) {
        Host h = HOSTS.get(p.getUUID());
        // the wearer is a new player object after a relog or a respawn: the program starts again on it
        if (h != null && h.player != p) {
            forget(p, h.seat);
            h = null;
        }
        if (h != null && h.seat != seat) {
            if (seat == Seat.WRIST)
                return;
            forget(p, h.seat);
            h = null;
        }
        if (h == null) {
            h = new Host(p, seat);
            HOSTS.put(p.getUUID(), h);
        }
        ItemStack card = held(piece, "program_card");
        ControllerCore core = h.core;
        if (!ItemStack.matches(core.getItem(0), card))
            core.setItem(0, card.copy());
        ItemStack circuit = held(piece, "controller");
        if (!ItemStack.matches(core.circuit(), circuit)) {
            if (circuit.isEmpty() && !core.circuit().isEmpty())
                core.takeCircuit();
            else if (core.canFitCircuit(circuit))
                core.fitCircuit(circuit.copy());
        }
        core.tickServer();
    }

    /** The stack held in role {@code roleName} of the first module in {@code piece} that has one, or empty. */
    private static ItemStack held(ItemStack piece, String roleName) {
        GearBuild d = piece.isEmpty() ? null : ModularStacks.build(piece);
        if (d == null)
            return ItemStack.EMPTY;
        for (var socket : d.sockets().entrySet()) {
            if (!socket.getKey().startsWith("upgrade"))
                continue;
            for (GearBuild.Fill slot : socket.getValue()) {
                if (slot.held().isEmpty() || ModularStacks.broken(slot.held()))
                    continue;
                GearBuild md = ModularStacks.build(slot.held());
                GearBuild.Fill mp = md == null ? null : md.fill(roleName);
                if (mp != null && !mp.held().isEmpty())
                    return mp.held();
            }
        }
        return ItemStack.EMPTY;
    }

    /** A program stops when the module goes: switches it held are let go and the core forgotten. */
    static void forget(ServerPlayer p, Seat seat) {
        Host h = HOSTS.get(p.getUUID());
        if (h == null || h.seat != seat)
            return;
        HOSTS.remove(p.getUUID());
        for (WearerChannel c : WearerChannel.values())
            if (h.on[c.ordinal()])
                h.write(c.ordinal(), false);
    }
}
