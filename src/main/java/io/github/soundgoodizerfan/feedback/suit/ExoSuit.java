// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.List;

import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The four worn armour pieces read as one suit. A piece is part of the suit by its fittings (a servo, a gauge, a sensor head, a battery
 * bay: {@link Fig#SUIT_DRIVE} and the rest), never by what it is called, so any modular armour with a fitting counts. Pure reads of the
 * stacks: nothing here ticks.
 */
public final class ExoSuit {

    private ExoSuit() {
    }

    /**
     * The worn pieces and what their fittings add up to. {@code bay} is true when the chestplate has a battery bay. {@code mod} is the module
     * array (by function, see {@link SuitModules}), {@code pas} the plain parts' (null for none), {@code available} the switches the modules
     * give ({@link Ability} bits), {@code casts} the casts they give ({@link SuitCast} bits). {@code loss} is each piece's waste share, in slot order.
     */
    public record Rig(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet, float sense, float[] loss,
                      float gauge, boolean bay, int available, int casts, float[] mod, float[] pas, float wiring) {

        /** A figure that changes whenever the modules fitted or their power change. */
        public int modSig() {
            return java.util.Arrays.hashCode(mod) * 31 + java.util.Arrays.hashCode(pas);
        }

        public boolean worn() {
            return bay;
        }

        /** Whether the suit has a thruster that lifts, a pack on the chest or bells on the boots. A leg thruster only dashes. */
        public boolean lifts() {
            return bay && mod != null && mod[SuitModules.PACK] + mod[SuitModules.JET] > 0f;
        }

        /** The share of walking speed the suit's own weight costs a wearer who feels {@code total} Mu of load: what its strength gives back. */
        public float slow(float total) {
            return io.github.soundgoodizerfan.feedback.combat.gear.WornLoad.slowOf(total, mass());
        }

        public float mass() {
            return ExoSuit.mass(head) + ExoSuit.mass(chest) + ExoSuit.mass(legs) + ExoSuit.mass(feet);
        }

        /** The waste share of piece {@code piece} ({@link SuitModules#HEAD} ..). */
        public float lossOf(int piece) {
            return loss[piece];
        }

        /** Amps of drive function {@code f} has: its power times what a unit of power drives. */
        public float drive(int f) {
            return mod == null ? 0f : mod[f] * SuitTuning.ACT_DRIVE;
        }

        /** This rig with each switch function whose switch is not in {@code on} zeroed, so everything downstream reads only what is switched on. */
        public Rig gated(int on) {
            if (mod == null)
                return this;
            float[] live = mod.clone();
            for (int f = 1; f < SuitModules.COUNT; f++) {
                int gate = SuitModules.gates(f);
                if (gate != 0 && (on & gate) == 0)
                    live[f] = 0f;
            }
            return new Rig(head, chest, legs, feet, sense, loss, gauge, bay, available, casts, live, pas, wiring);
        }

        public boolean can(Ability a) {
            return (available & a.bit()) != 0;
        }

        public boolean can(SuitCast c) {
            return (casts & c.bit()) != 0;
        }
    }

    private static ModularFigures figures(ItemStack stack) {
        return stack.isEmpty() || ModularStacks.broken(stack) ? null : ModularStacks.figures(stack);
    }

    static float fig(ItemStack stack, Fig fig) {
        ModularFigures f = figures(stack);
        return f == null ? 0f : f.get(fig);
    }

    static float mass(ItemStack stack) {
        return fig(stack, Fig.MASS);
    }

    private static float loss(ItemStack stack) {
        float l = fig(stack, Fig.SUIT_LOSS);
        return l > 0f ? l : io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SUIT_LOSS_FLOOR;
    }

    /** Whether the stack has a battery bay: the one cheap test that a chestplate is part of a suit. */
    public static boolean hasBay(ItemStack chest) {
        return fig(chest, Fig.SUIT_BAY) > 0f;
    }

    public static Rig of(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD), chest = player.getItemBySlot(EquipmentSlot.CHEST),
                legs = player.getItemBySlot(EquipmentSlot.LEGS), feet = player.getItemBySlot(EquipmentSlot.FEET);
        boolean bay = fig(chest, Fig.SUIT_BAY) > 0f;
        float sense = 0f;
        float gauge = 1f;
        boolean anyGauge = false;
        ItemStack[] pieces = {head, chest, legs, feet, SuitMounts.glove(player)};
        float[] loss = new float[5];
        for (int k = 0; k < 5; k++) {
            // a prototype's gauge reads nothing
            float g = io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(pieces[k]) ? 0f : fig(pieces[k], Fig.SUIT_GAUGE);
            if (g > 0f) {
                gauge = Math.min(gauge, g);
                anyGauge = true;
            }
            loss[k] = loss(pieces[k]);
        }
        float[] mod = null;
        float wiringSum = 0f;
        int held = 0, available = 0, casts = 0;
        for (int k = 0; k < 5; k++) {
            ItemStack s = pieces[k];
            for (int i = 0; i < Fig.ATTACHMENTS; i++) {
                int mech = Math.round(fig(s, Fig.att(i)));
                int f = mech > 0 ? SuitModules.function(mech, k) : 0;
                if (f <= 0)
                    continue;
                // a mount works only on the piece its kind sits on
                if (mech == SuitModules.MOUNT && SuitMounts.pieceOf(Math.round(fig(s, Fig.xtr(i)))) != k)
                    continue;
                if (mod == null)
                    mod = new float[SuitModules.SLOTS];
                SuitModules.add(mod, f, fig(s, Fig.pow(i)) * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(s),fig(s, Fig.arg(i)), Math.round(fig(s, Fig.sup(i))), fig(s, Fig.xtr(i)));
                wiringSum += fig(s, Fig.wir(i));
                held++;
            }
            if (mod != null && k == SuitModules.HEAD)
                sense = Math.max(sense, fig(s, Fig.SUIT_SENSE));
        }
        if (mod != null) {
            SuitModules.circuit(mod, controller(List.of(head, chest, legs, feet)));
            for (int f = 1; f < SuitModules.COUNT; f++)
                if (mod[f] > 0f) {
                    available |= SuitModules.gives(f, SuitModules.supports(mod, f));
                    casts |= SuitModules.casts(f, SuitModules.supports(mod, f));
                }
            if (mod[SuitModules.LENS] > 0f) {
                if (!SuitModules.nightSight(mod[SuitModules.LENS]))
                    available &= ~Ability.NIGHT.bit();
                if (sense > 0f)
                    available |= Ability.THERMAL.bit();
            }
        }
        if (!bay) {
            available = 0;
            casts = 0;
        }
        return new Rig(head, chest, legs, feet, sense, loss, anyGauge ? gauge : 0f, bay, available, casts, mod, SuitModules.passives(pieces, (st, fg) -> fig(st, fg)),
                held == 0 ? 1f : wiringSum / held);
    }

    /**
     * The best circuit held in a module of the worn pieces, read at its working figures (the pack pays a tubed one's heater, so it is as warm as
     * it is built to be, the robot brain's rule), or {@code Circuit.NONE}. Found by the role it sits in, never by an id.
     */
    static io.github.soundgoodizerfan.feedback.process.Circuit controller(List<ItemStack> pieces) {
        var best = io.github.soundgoodizerfan.feedback.process.Circuit.NONE;
        for (ItemStack piece : pieces) {
            var design = piece.isEmpty() ? null : ModularStacks.build(piece);
            if (design == null)
                continue;
            for (var socket : design.sockets().entrySet()) {
                if (!socket.getKey().startsWith("upgrade"))
                    continue;
                for (var slot : socket.getValue()) {
                    if (slot.held().isEmpty())
                        continue;
                    // the module is a nested item: its own build holds the circuit in its controller socket
                    var inner = ModularStacks.build(slot.held());
                    var part = inner == null ? null : inner.fill("controller");
                    if (part == null || part.held().isEmpty())
                        continue;
                    var c = io.github.soundgoodizerfan.feedback.process.Circuit.of(part.held());
                    if (c.live() && (!best.live() || c.gain() > best.gain()))
                        best = c;
                }
            }
        }
        return best;
    }

    // --- the battery in the bay ----------------------------------------------------------------------

    /** The battery stack in the chestplate's bay, or empty. The stack is the chestplate's own: copy before writing. */
    public static ItemStack battery(ItemStack chest) {
        ItemContainerContents c = chest.get(DataComponents.CONTAINER);
        if (c == null)
            return ItemStack.EMPTY;
        for (ItemStack s : c.nonEmptyItems())
            if (BatteryStack.is(s))
                return s;
        return ItemStack.EMPTY;
    }

    /** Replaces the bay's battery; a Nether star seated beside it stays. */
    public static void setBattery(ItemStack chest, ItemStack battery) {
        seat(chest, battery, star(chest));
    }

    /** Whether {@code stack} is something the star bay (a chest with a {@code reactor} figure; none until the nuclear core) burns: a Nether star, or a fission fuel rod. */
    public static boolean fuel(ItemStack stack) {
        return stack.is(Items.NETHER_STAR) || stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.FUEL_ROD.get())
                || stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.THORIUM_FUEL_ROD.get());
    }

    /** The fuel seated in the star bay (a Nether star, a fuel rod, or the spent rod one leaves), or empty. Like the star seat block, a star is never consumed. */
    public static ItemStack star(ItemStack chest) {
        ItemContainerContents c = chest.get(DataComponents.CONTAINER);
        if (c == null)
            return ItemStack.EMPTY;
        for (ItemStack s : c.nonEmptyItems())
            if (fuel(s) || s.is(io.github.soundgoodizerfan.feedback.registry.FItems.SPENT_FUEL_ROD.get()))
                return s;
        return ItemStack.EMPTY;
    }

    public static void setStar(ItemStack chest, ItemStack star) {
        seat(chest, battery(chest), star);
    }

    private static void seat(ItemStack chest, ItemStack battery, ItemStack star) {
        List<ItemStack> held = new java.util.ArrayList<>();
        if (!battery.isEmpty())
            held.add(battery);
        if (!star.isEmpty())
            held.add(star);
        if (held.isEmpty())
            chest.remove(DataComponents.CONTAINER);
        else
            chest.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(held));
    }

    private static final String AGE = "feedback_star_age", BURN = "Burn";

    /** Ticks the seated star has burned. */
    public static int starAge(ItemStack star) {
        var tag = star.get(DataComponents.CUSTOM_DATA);
        return tag == null ? 0 : tag.copyTag().getInt(AGE);
    }

    /** How burnt the seated fuel is, 0 to 1: a star by its age against its life, a rod by the {@code Burn} the fission machines keep. */
    public static float burnt(ItemStack fuel) {
        if (fuel.is(io.github.soundgoodizerfan.feedback.registry.FItems.SPENT_FUEL_ROD.get()))
            return 1f;
        if (fuel.is(Items.NETHER_STAR))
            return Math.min(1f, starAge(fuel) / (float) SuitTuning.STAR_LIFE_TICKS);
        var tag = fuel.get(DataComponents.CUSTOM_DATA);
        return tag == null ? 0f : tag.copyTag().getFloat(BURN);
    }

    /** Burns the seated fuel {@code ticks} more: a star is gone once it passes {@link SuitTuning#STAR_LIFE_TICKS}; a rod turns into a spent rod after {@link SuitTuning#ROD_LIFE_TICKS}. */
    public static void burnStar(ItemStack chest, int ticks) {
        ItemStack fuel = star(chest).copy();
        if (fuel.isEmpty() || ticks <= 0 || fuel.is(io.github.soundgoodizerfan.feedback.registry.FItems.SPENT_FUEL_ROD.get()))
            return;
        if (fuel.is(Items.NETHER_STAR)) {
            int age = starAge(fuel) + ticks;
            if (age >= SuitTuning.STAR_LIFE_TICKS) {
                setStar(chest, ItemStack.EMPTY);
                return;
            }
            net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, fuel, t -> t.putInt(AGE, age));
            setStar(chest, fuel);
            return;
        }
        float burn = burnt(fuel) + ticks / (float) SuitTuning.ROD_LIFE_TICKS;
        if (burn >= 1f) {
            ItemStack spent = new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.SPENT_FUEL_ROD.get());
            // stamped as the fission machines stamp a rod they discharge
            net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, spent, t -> t.putLong("Discharged", 0L));
            setStar(chest, spent);
            return;
        }
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, fuel, t -> t.putFloat(BURN, burn));
        setStar(chest, fuel);
    }

    /** Whether the chest frame is a reactor frame, whose bay can seat fuel. */
    public static boolean seats(ItemStack chest) {
        return fig(chest, Fig.REACTOR) > 0f;
    }

    /** The reactor's strength: the frame's reactor figure while live fuel is seated (a spent rod gives nothing), else 0. */
    public static float reactor(ItemStack chest) {
        ItemStack fuel = star(chest);
        return fig(chest, Fig.REACTOR) > 0f && !fuel.isEmpty() && !fuel.is(io.github.soundgoodizerfan.feedback.registry.FItems.SPENT_FUEL_ROD.get())
                ? fig(chest, Fig.REACTOR) : 0f;
    }

    /** Charge left in the bay's battery as a share of what it can hold now, 0 when there is none or it is dry. */
    public static float chargeShare(ItemStack chest) {
        CompoundTag t = BatteryStack.state(battery(chest));
        return t == null || !BatteryStack.ready(t) ? 0f : BatteryStack.stateOfCharge(t);
    }

    public static SuitState state(ItemStack chest) {
        SuitState s = chest.get(FDataComponents.SUIT.get());
        return s == null ? SuitState.NEW : s;
    }

    /** The pack's carry, scaled while the suit's strength is working (a stronger servo carries more). */
    public static float carryFactor(Player player) {
        return SuitServer.carryFactor(player);
    }
}
