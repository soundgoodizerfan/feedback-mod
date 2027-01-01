// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import io.github.soundgoodizerfan.feedback.net.WristPayload;
import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioCanUnequipEvent;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * The exo bracer's server half: one {@link Run} per wearer, in memory. Its modules run on the battery held in the bracer, and when that is
 * flat on a worn suit's ({@link SuitServer#draw}). It has no heat of its own: the waste is lost to the arm. A wearer is noticed when the
 * bracer goes into the slot ({@link CurioChangeEvent}), so a player without one costs a map lookup a tick and nothing else.
 *
 * <p>Charge drawn is owed in memory and written off the battery every {@link SuitTuning#WRITE_TICKS}, and at once before the bracer can
 * leave the slot (a click that would take it, death, logout, server stop) or its battery is handled.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Wrist {

    private Wrist() {
    }

    private static final String SLOT = "bracer";
    /** The disk sockets, in the order {@link #blobs} lists them. */
    static final String[] DISKS = {"disk", "disk_2", "disk_3"};

    /** One wearer's live state. */
    private static final class Run {
        /** The index of the bracer's slot among the wearer's bracer slots. */
        int slot;
        /** Eu owed to the bracer's own battery. */
        float pending;
        int sinceWrite;
        boolean powered, reel;
        /** Whether the wearer has the wrist screen open. */
        boolean watched;
        /** The view last sent. */
        WristSyncPayload sent = WristSyncPayload.OFF;
        Winch.Line line;
        /** The figures {@link #mod}, {@link #casts} and {@link #wiring} come from; null on a broken bracer. */
        ModularFigures figures;
        /** What they were read from, kept to see a change: the stack's figures, its {@link WristState} switches and its damage. */
        ModularFigures baked;
        int off, damage = -1;
        /** The parts the blobs were read from. */
        GearBuild design;
        final WristBlobs blobs = new WristBlobs();
        float[] mod;
        int casts;
        float wiring = 1f;
        final int[] cool = new int[SuitCast.values().length], used = new int[SuitCast.values().length];
        final long[] usedAt = new long[SuitCast.values().length];
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    /** What a bracer taken off still had to wait for: putting it back on is no way round a cooldown. Gone at logout. */
    private record Rest(int[] cool, int[] used, long[] usedAt, long since) {
    }

    private static final Map<UUID, Rest> RESTS = new HashMap<>();

    // --- reads ----------------------------------------------------------------------------------------

    private static boolean isBracer(ItemStack stack) {
        return stack.is(FModular.EXO_BRACER.get());
    }

    private static ICurioStacksHandler handler(Player p) {
        var inventory = CuriosApi.getCuriosInventory(p);
        return inventory.isEmpty() ? null : inventory.get().getCurios().get(SLOT);
    }

    private static ItemStack stackIn(Player p, int slot) {
        ICurioStacksHandler h = handler(p);
        return h == null || slot >= h.getSlots() ? ItemStack.EMPTY : h.getStacks().getStackInSlot(slot);
    }

    /** The exo bracer {@code p} wears, or empty. The stack is the worn one itself. */
    public static ItemStack worn(Player p) {
        ICurioStacksHandler h = handler(p);
        if (h != null)
            for (int i = 0; i < h.getSlots(); i++)
                if (isBracer(h.getStacks().getStackInSlot(i)))
                    return h.getStacks().getStackInSlot(i);
        return ItemStack.EMPTY;
    }

    /** Whether the wearer's bracer has a supply now, its own battery or the suit's. Server side. */
    public static boolean powered(Player p) {
        Run r = RUNS.get(p.getUUID());
        return r != null && r.powered;
    }

    /** The blobs of the bracer {@code p} wears, or null with none worn. */
    static WristBlobs blobsOf(Player p) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? null : r.blobs;
    }

    /** Draws {@code eu} for something on the bracer; false, with nothing taken, when neither battery can pay. */
    public static boolean draw(ServerPlayer p, float eu) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || !r.powered)
            return false;
        ItemStack stack = stackIn(p, r.slot);
        return isBracer(stack) && pay(p, r, stack, eu);
    }

    /** Charge in the worn bracer's own battery as a share of what it can hold now, 0 with none. */
    public static float chargeShare(Player p) {
        CompoundTag t = BatteryStack.state(ExoSuit.battery(worn(p)));
        if (t == null || !BatteryStack.ready(t))
            return 0f;
        Run r = p.level().isClientSide ? null : RUNS.get(p.getUUID());
        float left = BatteryStack.charge(t) - (r == null ? 0f : r.pending);
        return Math.max(0f, Math.min(1f, left / Math.max(1e-3f, BatteryStack.effectiveCapacity(t))));
    }

    /** The ids of the blobs on the disks seated in {@code bracer}, in socket order. */
    public static List<String> blobs(ItemStack bracer) {
        List<String> out = new ArrayList<>();
        GearBuild design = bracer.isEmpty() ? null : ModularStacks.build(bracer);
        if (design == null)
            return out;
        for (String socket : DISKS) {
            GearBuild.Fill fill = design.fill(socket);
            String id = fill == null ? null : ComputerApps.idOf(fill.held());
            if (id != null)
                out.add(id);
        }
        return out;
    }

    // --- power ----------------------------------------------------------------------------------------

    /** Eu the bracer's own battery still holds after what it is owed. */
    private static float ownLeft(ItemStack stack, Run r) {
        CompoundTag t = BatteryStack.state(ExoSuit.battery(stack));
        return t == null || !BatteryStack.ready(t) ? 0f : BatteryStack.charge(t) - r.pending;
    }

    private static boolean pay(ServerPlayer p, Run r, ItemStack stack, float eu) {
        if (ownLeft(stack, r) >= eu) {
            r.pending += eu;
            return true;
        }
        return SuitServer.draw(p, eu);
    }

    /** Writes what is owed off the battery held in {@code stack}. */
    private static void write(ItemStack stack, Run r) {
        r.sinceWrite = 0;
        if (r.pending <= 0f)
            return;
        ItemStack battery = ExoSuit.battery(stack);
        CompoundTag t = BatteryStack.state(battery);
        if (t != null) {
            ItemStack copy = battery.copy();
            CompoundTag next = t.copy();
            BatteryStack.draw(next, r.pending);
            copy.set(FDataComponents.BATTERY.get(), next);
            ExoSuit.setBattery(stack, copy);
        }
        r.pending = 0f;
    }

    /** Settles the battery of {@code stack} if it is the bracer {@code p} wears: before its battery or the bracer itself is moved. */
    public static void flush(ServerPlayer p, ItemStack stack) {
        Run r = RUNS.get(p.getUUID());
        if (r != null && stackIn(p, r.slot) == stack)
            write(stack, r);
    }

    // --- the loop -------------------------------------------------------------------------------------

    /** Reads the modules' figures again when the bracer's bake has changed. */
    private static void refresh(Run r, ItemStack stack) {
        ModularFigures baked = ModularStacks.figures(stack);
        GearBuild parts = ModularStacks.build(stack);
        WristState state = WristState.of(stack);
        int off = state.off(), damage = stack.getDamageValue();
        if (baked == r.baked && parts == r.design && off == r.off && damage == r.damage)
            return;
        r.baked = baked;
        r.design = parts;
        r.off = off;
        r.damage = damage;
        boolean whole = !ModularStacks.broken(stack);
        ModularFigures f = whole ? baked : null;
        r.figures = f;
        r.blobs.read(whole ? parts : null, state);
        r.mod = null;
        r.casts = 0;
        r.wiring = 1f;
        if (f == null)
            return;
        float output = Prototypes.output(stack), wiring = 0f;
        int held = 0;
        for (int i = 0; i < Fig.ATTACHMENTS; i++) {
            int mech = Math.round(f.get(Fig.att(i)));
            int function = mech > 0 ? SuitModules.function(mech, SuitModules.WRIST) : 0;
            if (function <= 0 || (off & WristState.module(i)) != 0)
                continue;
            if (r.mod == null)
                r.mod = new float[SuitModules.SLOTS];
            SuitModules.add(r.mod, function, f.get(Fig.pow(i)) * output, f.get(Fig.arg(i)), Math.round(f.get(Fig.sup(i))), f.get(Fig.xtr(i)));
            wiring += f.get(Fig.wir(i));
            held++;
        }
        if (r.mod == null)
            return;
        r.wiring = wiring / held;
        SuitModules.circuit(r.mod, ExoSuit.controller(List.of(stack)));
        for (int fn = 1; fn < SuitModules.COUNT; fn++)
            if (r.mod[fn] > 0f)
                r.casts |= SuitModules.casts(fn, SuitModules.supports(r.mod, fn));
    }

    private static void tick(ServerPlayer p, Run r) {
        ItemStack stack = stackIn(p, r.slot);
        if (!isBracer(stack)) {
            detach(p);
            return;
        }
        refresh(r, stack);
        for (int i = 0; i < r.cool.length; i++) {
            if (r.cool[i] > 0)
                r.cool[i]--;
            // a part-spent pool left alone fills again
            if (r.used[i] > 0 && p.level().getGameTime() - r.usedAt[i] > SuitTuning.POOL_REFILL_TICKS)
                r.used[i] = 0;
        }
        boolean powered = r.figures != null && (ownLeft(stack, r) > 0f || SuitServer.powered(p));
        if (powered != r.powered)
            Feedback.LOGGER.debug("[wrist] {} powered {}: own {} Eu, suit {}", p.getScoreboardName(), powered, ownLeft(stack, r), SuitServer.powered(p));
        r.powered = powered;
        if (r.reel && (!powered || (r.casts & SuitCast.REEL.bit()) == 0 || !Winch.pull(p, r.line)))
            stopReel(p, r);
        float drawn = powered ? (r.reel ? SuitTuning.REEL_AMPS : 0f) + SuitModules.heater(r.mod) + r.blobs.draw() : 0f;
        boolean suit = powered && SuitServer.powered(p) && (ownLeft(stack, r) <= 0f || ownLeft(stack, r) < drawn);
        // the last of the bracer's own charge goes when neither battery can pay a whole tick
        if (drawn > 0f && !pay(p, r, stack, drawn))
            r.pending += Math.max(0f, ownLeft(stack, r));
        r.blobs.tick(p, WristState.of(stack), powered);
        if (r.mod != null && r.mod[SuitModules.PROGRAM_FN] > 0f && !Prototypes.is(stack))
            SuitPrograms.tick(p, SuitPrograms.Seat.WRIST, stack);
        else
            SuitPrograms.forget(p, SuitPrograms.Seat.WRIST);
        r.sent = WristBlobs.sync(p, r.sent, powered, suit, r.watched, drawn,
                r.mod != null && r.mod[SuitModules.PROGRAM_FN] > 0f);
        if (++r.sinceWrite >= SuitTuning.WRITE_TICKS)
            write(stack, r);
    }

    private static void attach(ServerPlayer p, int slot) {
        Run r = RUNS.get(p.getUUID());
        if (r == null) {
            r = new Run();
            RUNS.put(p.getUUID(), r);
            Rest rest = RESTS.remove(p.getUUID());
            if (rest != null) {
                long gone = p.level().getGameTime() - rest.since();
                for (int i = 0; i < r.cool.length; i++) {
                    r.cool[i] = (int) Math.max(0L, rest.cool()[i] - gone);
                    r.used[i] = rest.used()[i];
                    r.usedAt[i] = rest.usedAt()[i];
                }
            }
            Feedback.LOGGER.debug("[wrist] {} put on an exo bracer", p.getScoreboardName());
        }
        r.slot = slot;
    }

    /** Looks for a bracer already on a wearer who has just arrived. */
    private static void find(ServerPlayer p) {
        ICurioStacksHandler h = handler(p);
        if (h != null)
            for (int i = 0; i < h.getSlots(); i++)
                if (isBracer(h.getStacks().getStackInSlot(i)))
                    attach(p, i);
    }

    private static void detach(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        if (r == null)
            return;
        ItemStack stack = stackIn(p, r.slot);
        if (isBracer(stack))
            write(stack, r);
        stopReel(p, r);
        r.blobs.leave(p);
        SuitPrograms.forget(p, SuitPrograms.Seat.WRIST);
        RUNS.remove(p.getUUID());
        RESTS.put(p.getUUID(), new Rest(r.cool, r.used, r.usedAt, p.level().getGameTime()));
        PacketDistributor.sendToPlayer(p, WristSyncPayload.OFF);
        Feedback.LOGGER.debug("[wrist] {} no longer runs an exo bracer", p.getScoreboardName());
    }

    /** The wearer's wrist screen asked for something ({@link io.github.soundgoodizerfan.feedback.net.WristPayload}). */
    public static void handle(ServerPlayer p, byte action, int arg) {
        Run r = RUNS.get(p.getUUID());
        ItemStack stack = r == null ? ItemStack.EMPTY : stackIn(p, r.slot);
        if (!isBracer(stack))
            return;
        WristState s = WristState.of(stack), next = switch (action) {
            case WristPayload.SWITCH -> arg > 0 && arg < 1 << WristState.DISKS + WristState.MODULES && Integer.bitCount(arg) == 1 ? s.flip(arg) : s;
            case WristPayload.LINE -> s.withLine(arg);
            case WristPayload.KEY -> s.withKey(arg);
            default -> s;
        };
        if (action == WristPayload.WATCH)
            r.watched = arg == 1;
        if (!next.equals(s))
            stack.set(FDataComponents.WRIST.get(), next);
    }

    // --- casts ----------------------------------------------------------------------------------------

    static boolean gives(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r != null && (r.casts & c.bit()) != 0;
    }

    static int wait(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? 0 : r.cool[c.ordinal()];
    }

    static boolean holding(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r != null && c == SuitCast.REEL && r.reel;
    }

    static void letGo(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        if (r != null && c == SuitCast.REEL)
            stopReel(p, r);
    }

    /** The module figures of the bracer's winch under power, or null. */
    static float[] winch(ServerPlayer p) {
        return running(p, SuitCast.REEL);
    }

    /** The module figures of the bracer while it is under power and gives {@code c}, or null. */
    static float[] running(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r == null || !r.powered || (r.casts & c.bit()) == 0 || r.mod == null ? null : r.mod;
    }

    /** Whether {@code p} wears a bracer with a winch, from the stack itself: a client has no run. */
    static boolean winched(Player p) {
        return SuitModules.has(worn(p), SuitModules.WINCH);
    }

    /** A cast from the bracer's modules; it fails costing nothing with no supply, on a cooldown, or with no bottle or target. */
    static boolean cast(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || !r.powered || (r.casts & c.bit()) == 0 || r.cool[c.ordinal()] > 0)
            return false;
        ItemStack stack = stackIn(p, r.slot);
        float cost = SuitPulses.cost(c) * r.wiring, power = SuitModules.power(r.mod, c);
        if (!isBracer(stack) || power <= 0f || ownLeft(stack, r) < cost && !SuitServer.powered(p))
            return false;
        switch (c) {
            case REEL -> {
                Winch.Line line = Winch.start(p, r.mod);
                if (line == null)
                    return false;
                r.line = line;
                r.reel = true;
                return true;
            }
            case HEAL -> {
                if (!SuitPulses.heal(p, SuitModules.doseMb(SuitModules.arg(r.mod, SuitModules.DOSE))))
                    return false;
            }
            case SCAN -> SuitScan.fire(p, power, r.mod, r.blobs.pair);
            default -> {
                return false;
            }
        }
        pay(p, r, stack, cost);
        int i = c.ordinal(), charges = Math.max(1, SuitModules.charges(r.mod, SuitModules.functionOf(c)));
        r.used[i]++;
        r.usedAt[i] = p.level().getGameTime();
        if (r.used[i] >= charges) {
            r.cool[i] = SuitPulses.cooldown(c);
            r.used[i] = 0;
        }
        return true;
    }

    private static void stopReel(ServerPlayer p, Run r) {
        Winch.stop(p, r.line);
        r.reel = false;
        r.line = null;
    }

    // --- events ---------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Run r = RUNS.get(p.getUUID());
            if (r != null)
                tick(p, r);
        }
    }

    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getIdentifier().equals(SLOT))
            return;
        if (isBracer(event.getTo()))
            attach(p, event.getSlotIndex());
        else {
            Run r = RUNS.get(p.getUUID());
            if (r != null && r.slot == event.getSlotIndex())
                detach(p);
        }
    }

    /** Asked before a click takes a curio out of its slot: what the bracer owes is written while it is still there. */
    @SubscribeEvent
    public static void onUnequip(CurioCanUnequipEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isBracer(event.getStack()))
            flush(p, event.getStack());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            find(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            find(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            detach(p);
            RESTS.remove(p.getUUID());
        }
    }

    /** Settled before the drops are made. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            detach(p);
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers())
            detach(p);
        RUNS.clear();
        RESTS.clear();
    }
}
