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

    /** The worn pieces and what their fittings add up to. {@code bay} is true when the chestplate has a battery bay. */
    public record Rig(ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet,
                      float driveChest, float driveLegs, float driveFeet, float sense, float lossChest, float lossLegs, float lossFeet,
                      float gauge, boolean bay, int available, float[] mod, float wiring) {

        /** A figure that changes whenever the upgrades fitted or their power change. */
        public int modSig() {
            return mod == null ? 0 : java.util.Arrays.hashCode(mod);
        }

        public boolean worn() {
            return bay;
        }

        public float slow() {
            return ExoSuit.slow(head) + ExoSuit.slow(chest) + ExoSuit.slow(legs) + ExoSuit.slow(feet);
        }

        public float mass() {
            return ExoSuit.mass(head) + ExoSuit.mass(chest) + ExoSuit.mass(legs) + ExoSuit.mass(feet);
        }

        /** This rig with each switch module whose segment is not in {@code on} zeroed, so everything downstream reads only what is switched on. */
        public Rig gated(int on) {
            if (mod == null)
                return this;
            float[] live = mod.clone();
            for (int id = 1; id < SuitModules.COUNT; id++) {
                int gate = SuitModules.gates(id);
                if (gate != 0 && (on & gate) == 0)
                    live[id] = 0f;
            }
            return new Rig(head, chest, legs, feet, driveChest, driveLegs, driveFeet, sense, lossChest, lossLegs, lossFeet, gauge, bay, available, live, wiring);
        }

        public boolean can(Ability a) {
            return (available & a.bit()) != 0;
        }
    }

    private static ModularFigures figures(ItemStack stack) {
        return stack.isEmpty() || ModularStacks.broken(stack) ? null : ModularStacks.figures(stack);
    }

    private static float fig(ItemStack stack, Fig fig) {
        ModularFigures f = figures(stack);
        return f == null ? 0f : f.get(fig);
    }

    static float slow(ItemStack stack) {
        return fig(stack, Fig.SLOW);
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
        float dc = fig(chest, Fig.SUIT_DRIVE), dl = fig(legs, Fig.SUIT_DRIVE), df = fig(feet, Fig.SUIT_DRIVE), sense = fig(head, Fig.SUIT_SENSE);
        float gauge = 1f;
        boolean anyGauge = false;
        for (ItemStack s : List.of(head, chest, legs, feet)) {
            float g = fig(s, Fig.SUIT_GAUGE);
            if (g > 0f) {
                gauge = Math.min(gauge, g);
                anyGauge = true;
            }
        }
        int mask = 0;
        if (bay) {
            if (dc > 0f)
                mask |= Ability.STRENGTH.bit() | Ability.PLATING.bit();
            if (dl > 0f || df > 0f)
                mask |= Ability.JUMP_DASH.bit();
            if (sense > 0f)
                mask |= Ability.NIGHT.bit() | Ability.THERMAL.bit();
        }
        float[] mod = null;
        int[] sup = null;
        for (ItemStack s : List.of(head, chest, legs, feet)) {
            for (int i = 0; i < Fig.ATTACHMENTS; i++) {
                int id = Math.round(fig(s, Fig.att(i)));
                if (id > 0 && id < SuitModules.COUNT) {
                    if (mod == null) {
                        mod = new float[SuitModules.SLOTS];
                        sup = new int[SuitModules.COUNT];
                    }
                    float pow = fig(s, Fig.pow(i));
                    if (pow > mod[id])
                        mod[SuitModules.COUNT + id] = fig(s, Fig.arg(i));
                    mod[id] = Math.max(mod[id], pow);
                    sup[id] |= Math.round(fig(s, Fig.sup(i)));
                }
            }
        }
        if (mod != null)
            SuitModules.circuit(mod, controller(List.of(head, chest, legs, feet)));
        float wiring = 0f;
        int held = 0;
        for (ItemStack s : List.of(head, chest, legs, feet)) {
            float w = fig(s, Fig.SUIT_WIRING);
            if (w > 0f && Math.round(fig(s, Fig.SUIT_ATT_1)) > 0) {
                wiring += w;
                held++;
            }
        }
        if (bay && mod != null)
            for (int id = 1; id < SuitModules.COUNT; id++)
                if (mod[id] > 0f)
                    mask |= SuitModules.gives(id, sup[id]);
        return new Rig(head, chest, legs, feet, dc, dl, df, sense, loss(chest), loss(legs), loss(feet), anyGauge ? gauge : 0f, bay, mask, mod,
                held == 0 ? 1f : wiring / held);
    }

    /**
     * The best circuit held in a module of the worn pieces, read at its working figures (the pack pays a tubed one's heater, so it is as warm as
     * it is built to be, the robot brain's rule), or {@code Circuit.NONE}. Found by the role it sits in, never by an id.
     */
    static io.github.soundgoodizerfan.feedback.process.Circuit controller(List<ItemStack> pieces) {
        var best = io.github.soundgoodizerfan.feedback.process.Circuit.NONE;
        for (ItemStack piece : pieces) {
            var design = piece.isEmpty() ? null : ModularStacks.design(piece);
            var type = design == null ? null : io.github.soundgoodizerfan.feedback.modular.type.ModularTypes.known(design.type());
            if (type == null)
                continue;
            for (var part : design.parts()) {
                var role = type.roles().get(part.role());
                if (role == null || !role.name().equals("controller") || part.sub().isEmpty())
                    continue;
                var c = io.github.soundgoodizerfan.feedback.process.Circuit.of(part.sub());
                if (c.live() && (!best.live() || c.gain() > best.gain()))
                    best = c;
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

    /** The Nether star seated in a reactor chest's bay, or empty. Like the star seat block, it is never consumed. */
    public static ItemStack star(ItemStack chest) {
        ItemContainerContents c = chest.get(DataComponents.CONTAINER);
        if (c == null)
            return ItemStack.EMPTY;
        for (ItemStack s : c.nonEmptyItems())
            if (s.is(Items.NETHER_STAR))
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

    private static final String AGE = "feedback_star_age";

    /** Ticks the seated star has burned. */
    public static int starAge(ItemStack star) {
        var tag = star.get(DataComponents.CUSTOM_DATA);
        return tag == null ? 0 : tag.copyTag().getInt(AGE);
    }

    /** Burns the seated star {@code ticks} more; the star is gone once it passes {@link SuitTuning#STAR_LIFE_TICKS}. */
    public static void burnStar(ItemStack chest, int ticks) {
        ItemStack star = star(chest).copy();
        if (star.isEmpty() || ticks <= 0)
            return;
        int age = starAge(star) + ticks;
        if (age >= SuitTuning.STAR_LIFE_TICKS) {
            setStar(chest, ItemStack.EMPTY);
            return;
        }
        net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, star, t -> t.putInt(AGE, age));
        setStar(chest, star);
    }

    /** Whether the chest frame is a reactor frame, whose bay can seat a star. */
    public static boolean seats(ItemStack chest) {
        return fig(chest, Fig.REACTOR) > 0f;
    }

    /** The reactor's strength: the frame's reactor figure while a star is seated, else 0. */
    public static float reactor(ItemStack chest) {
        return fig(chest, Fig.REACTOR) > 0f && !star(chest).isEmpty() ? fig(chest, Fig.REACTOR) : 0f;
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
