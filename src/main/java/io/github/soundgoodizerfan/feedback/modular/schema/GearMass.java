// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The one figure of how much a built thing weighs and where the weight sits: every part's real mass (volume times density, wherever
 * it is mounted) and its lever, the distance in metres from the point the thing is held or worn by. Swing inertia, balance, a gun's
 * kick, one-hand limit and nose weight, the load a wearer carries and the torque gear on the arm puts on a swing all read this and
 * nothing else; no subsystem keeps its own idea of mass.
 *
 * <p>The lever comes from the type's geometry and is the same word everywhere: a hand-held thing (a tool, a gun) measures from the hand
 * along its axis, positive toward the business end ({@link #hand}); worn gear measures from the trunk out to where the part hangs, and a
 * part on the arm or hand has a lever that costs attack speed ({@link #worn}).
 */
public final class GearMass {

    /**
     * One part's weight and where it sits. {@code felt} is what the hand feels of it (a featherlight metal counts for less; the mass is
     * still real). {@code lever} is the distance of its centre from the hold, signed; {@code length} is the length of a rod (a haft) the
     * mass is spread along, 0 for a lump.
     */
    public record Part(String name, float mass, float felt, float lever, float length) {

        /** Moment of inertia about the hold: lump at its lever, a rod about its own centre too. */
        public float inertia() {
            return felt * (lever * lever + length * length / 12f);
        }
    }

    private final List<Part> parts;
    private final float rod, reach;

    private GearMass(List<Part> parts, float rod, float reach) {
        this.parts = List.copyOf(parts);
        this.rod = rod;
        this.reach = reach;
    }

    /** A figure from parts already measured (a gun's barrel, which weighs its tube and not its stock). */
    public static GearMass of(List<Part> parts) {
        return new GearMass(parts, 0f, 0f);
    }

    /** This figure with {@code extra} parts added. */
    public GearMass with(List<Part> extra) {
        List<Part> all = new ArrayList<>(parts);
        all.addAll(extra);
        return new GearMass(all, rod, reach);
    }

    public List<Part> parts() {
        return parts;
    }

    /** Mu: what the whole thing weighs. */
    public float total() {
        float t = 0f;
        for (Part p : parts)
            t += p.mass();
        return t;
    }

    /** Mu the hand feels. */
    public float felt() {
        float t = 0f;
        for (Part p : parts)
            t += p.felt();
        return t;
    }

    /** Mu m: the mass-weighted lever, signed (behind the hold is negative). What the wrist holds against while it is still. */
    public float moment() {
        float t = 0f;
        for (Part p : parts)
            t += p.felt() * p.lever();
        return t;
    }

    /** Mu m: the mass-weighted lever with every part counted as a cost, on whichever side of the hold it sits. What a swing pays in effort. */
    public float lift() {
        float t = 0f;
        for (Part p : parts)
            t += p.felt() * Math.abs(p.lever());
        return t;
    }

    /** Mu m2: moment of inertia about the hold. */
    public float inertia() {
        float t = 0f;
        for (Part p : parts)
            t += p.inertia();
        return t;
    }

    /** Metres from the hold to the centre of mass, signed; 0 for nothing. */
    public float centre() {
        float felt = felt();
        return felt <= 0f ? 0f : moment() / felt;
    }

    /** Metres of haft the parts sit on: 0 for a thing with none. */
    public float rod() {
        return rod;
    }

    /** Metres from the hold to the farthest point any part reaches. */
    public float reach() {
        return reach;
    }

    /** Mass of the parts whose names {@code in} accepts. */
    public float total(Predicate<String> in) {
        float t = 0f;
        for (Part p : parts)
            if (in.test(p.name()))
                t += p.mass();
        return t;
    }

    // --- building from a type's geometry -------------------------------------------------------------------------------------------

    /**
     * A hand-held build: each part at its socket's {@code at} (metres from the hold, along the axis) plus where its shape puts its
     * centre; a socket that {@code rides} sits on the end of the haft, one that wants a {@code head} where the head says it is seated,
     * a part with a {@code length} is the haft itself, spread along it. {@code counted} says which parts are in the figure.
     */
    public static GearMass hand(List<Placed> placed, Map<ResourceLocation, Material> table, Predicate<Placed> counted) {
        return hand(placed, table, counted, 0f);
    }

    /**
     * A gun: every part but its barrels (a barrel weighs its tube, which the caller adds from the barrel's real shape), each at its
     * socket's {@code at} metres from the grip, and a part that sits {@code ahead} of the receiver along the barrel (a muzzle device,
     * a sleeve, a foregrip) that share of the barrel's length farther out.
     */
    public static GearMass gun(List<Placed> placed, Map<ResourceLocation, Material> table) {
        float barrel = 0f;
        for (Placed p : placed)
            if (p.name().equals("barrel"))
                barrel = p.view().axis("length");
        return hand(placed, table, p -> !p.name().equals("barrel") && !p.name().equals("second_barrel"), barrel);
    }

    private static GearMass hand(List<Placed> placed, Map<ResourceLocation, Material> table, Predicate<Placed> counted, float barrelLength) {
        float rodLength = 0f;
        for (Placed p : placed) {
            if (!counted.test(p))
                continue;
            rodLength += GearBake.number(p.carry(), "length", 0f) * p.view().fill().count() + (rod(p) ? p.view().reach() : 0f);
        }
        List<Part> out = new ArrayList<>();
        float reach = rodLength;
        for (Placed p : placed) {
            if (!counted.test(p))
                continue;
            float m = p.view().mass(p.socket(), table);
            float felt = m * MaterialPerks.heft(p.view().body(table));
            if (rod(p)) {
                out.add(new Part(p.name(), m, felt, rodLength / 2f, rodLength));
                continue;
            }
            float at = "head".equals(p.word()) ? p.read("seat", 0f, table) : GearBake.number(p.carry(), "at", 0f);
            at += GearBake.number(GearBake.carry(p.view().part().carry()), "at", 0f) + GearBake.number(p.carry(), "ahead", 0f) * barrelLength;
            boolean rides = p.carry().has("rides") && p.carry().get("rides").getAsBoolean();
            float d = at + p.view().centre() + (rides ? rodLength : 0f);
            out.add(new Part(p.name(), m, felt, d, 0f));
            reach = Math.max(reach, at + p.view().reach() + (rides ? rodLength : 0f));
        }
        return new GearMass(out, rodLength, reach);
    }

    /** Whether the part is swung as a rod about the hand: the haft, which has a length. */
    private static boolean rod(Placed p) {
        return GearBake.number(p.carry(), "length", 0f) > 0f;
    }

    /**
     * A worn build: each part's lever is the distance in metres from the trunk to where it hangs, from its socket's {@code lever}, else
     * the type's, else 0 (on the trunk or the legs, where it costs no swing). Weight is real wherever it sits.
     */
    public static GearMass worn(List<Placed> placed, JsonObject typeCarry, Map<ResourceLocation, Material> table) {
        float typeLever = GearBake.number(typeCarry, "lever", 0f);
        List<Part> out = new ArrayList<>();
        for (Placed p : placed) {
            float m = p.view().mass(p.socket(), table);
            out.add(new Part(p.name(), m, m, GearBake.number(p.carry(), "lever", typeLever), 0f));
        }
        return new GearMass(out, 0f, 0f);
    }

    /** Mu m of worn mass on the arm and hand: what a swing of that arm pays for (mass times its lever, each part counted at its own). */
    public float arm() {
        float t = 0f;
        for (Part p : parts)
            t += p.mass() * Math.max(0f, p.lever());
        return t;
    }
}
