// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The plate as a map (spec {@code prep_counter_spec.md} section 2): the fixed named cells a dish type's container has, read from the type's
 * {@code carry.zones}. A cell's index is the assembly slot a piece sits in, so a plated piece's place is where it lies, and a built dish's food
 * fill carries it as the {@link #ZONE} state. Each cell accepts some of the type's roles (sockets), and which cells touch which is authored
 * ({@code adjacent}), so water creeps and warmth is shared across a touching pair only. A container variant listed in {@code rolled} (a wrap
 * rolled up) folds every cell against every other. Shared by server and screen; the cell rectangles are in a 84 x 56 map box.
 */
public record DishZones(List<Cell> cells, List<int[]> adjacent, Set<String> rolled) {

    /** The state key of a food fill's cell; absent is a piece with no place (laying order stands in). */
    public static final String ZONE = "zone";
    /** The size of the map box the cells are drawn in. */
    public static final int MAP_W = 84, MAP_H = 56;

    /** One cell: its word, its rectangle in the map box, whether it is drawn round, and the roles (sockets) it takes. */
    public record Cell(String name, int x, int y, int w, int h, boolean round, List<String> roles) { }

    public static final DishZones NONE = new DishZones(List.of(), List.of(), Set.of());

    /** The zones of {@code type}, or {@link #NONE} for a type with none. */
    public static DishZones of(GearType type) {
        if (type == null || !type.carried().has("zones"))
            return NONE;
        JsonObject z = type.carried().getAsJsonObject("zones");
        List<Cell> cells = new ArrayList<>();
        for (JsonElement e : z.getAsJsonArray("cells")) {
            JsonObject c = e.getAsJsonObject();
            List<String> roles = new ArrayList<>();
            for (JsonElement r : c.getAsJsonArray("roles"))
                roles.add(r.getAsString());
            cells.add(new Cell(c.get("name").getAsString(), c.get("x").getAsInt(), c.get("y").getAsInt(), c.get("w").getAsInt(), c.get("h").getAsInt(),
                    c.has("round") && c.get("round").getAsBoolean(), List.copyOf(roles)));
        }
        List<int[]> pairs = new ArrayList<>();
        if (z.has("adjacent"))
            for (JsonElement e : z.getAsJsonArray("adjacent")) {
                JsonArray p = e.getAsJsonArray();
                int a = indexOf(cells, p.get(0).getAsString()), b = indexOf(cells, p.get(1).getAsString());
                if (a >= 0 && b >= 0)
                    pairs.add(new int[] {a, b});
            }
        Set<String> rolled = new java.util.HashSet<>();
        if (z.has("rolled"))
            for (JsonElement e : z.getAsJsonArray("rolled"))
                rolled.add(e.getAsString());
        return new DishZones(List.copyOf(cells), List.copyOf(pairs), Set.copyOf(rolled));
    }

    private static int indexOf(List<Cell> cells, String name) {
        for (int i = 0; i < cells.size(); i++)
            if (cells.get(i).name().equals(name))
                return i;
        return -1;
    }

    public boolean any() {
        return !cells.isEmpty();
    }

    public int count() {
        return cells.size();
    }

    /** Whether cell {@code a} touches cell {@code b}; every pair does when the container is {@code rolledUp}. */
    public boolean touches(int a, int b, boolean rolledUp) {
        if (a == b)
            return false;
        if (rolledUp)
            return true;
        for (int[] p : adjacent)
            if (p[0] == a && p[1] == b || p[0] == b && p[1] == a)
                return true;
        return false;
    }

    /** Whether a container of this variant folds the zones together. */
    public boolean rolledBy(String variant) {
        return rolled.contains(variant);
    }

    /** The cells touching {@code a}. */
    public List<Integer> neighbours(int a, boolean rolledUp) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < cells.size(); i++)
            if (touches(a, i, rolledUp))
                out.add(i);
        return out;
    }

    /** The cell at map-box point ({@code x}, {@code y}), or -1. */
    public int at(double x, double y) {
        for (int i = cells.size() - 1; i >= 0; i--) {
            Cell c = cells.get(i);
            if (x >= c.x() && x < c.x() + c.w() && y >= c.y() && y < c.y() + c.h())
                return i;
        }
        return -1;
    }

    /**
     * The touching pairs among food parts: {@code zone[i]} is the cell of part {@code i}, -1 for one with no cell, and {@code container[i]} marks a
     * dough container, which touches every part. Parts with no cell touch only a container.
     */
    public List<int[]> pairs(int[] zone, boolean[] container, boolean rolledUp) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < zone.length; i++)
            for (int j = i + 1; j < zone.length; j++)
                if (container[i] || container[j] || zone[i] >= 0 && zone[j] >= 0 && touches(zone[i], zone[j], rolledUp))
                    out.add(new int[] {i, j});
        return out;
    }

    /**
     * One step of exchange across {@code pairs}: {@code k} of the gap moves from the larger to the smaller, so the sum is conserved (water and
     * warmth share it). A part touching many shares its step, so the largest never overshoots.
     */
    public static float[] exchange(float[] values, List<int[]> pairs, float k) {
        float[] out = java.util.Arrays.copyOf(values, values.length);
        if (k <= 0f)
            return out;
        int[] degree = new int[values.length];
        for (int[] p : pairs) {
            degree[p[0]]++;
            degree[p[1]]++;
        }
        for (int[] p : pairs) {
            float share = Math.max(1, Math.max(degree[p[0]], degree[p[1]]) - 1);
            float t = k * (values[p[1]] - values[p[0]]) / (2f * share);
            out[p[0]] += t;
            out[p[1]] -= t;
        }
        return out;
    }
}
