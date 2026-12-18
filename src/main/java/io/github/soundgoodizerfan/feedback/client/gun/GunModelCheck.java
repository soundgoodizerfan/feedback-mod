// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Dev check, run offline by {@code scripts/check_gun_models.sh} (in {@code scripts/checks.txt}): resolves every gun model file
 * ({@link GunModelFile}) across a sweep of its measures (length, outer, bore, height, width) and fails when a cube has a side under a
 * quarter texel (0.125 px at the gun's two texels a pixel) that is not exactly zero (a plane), or a corner off the sixteenth-pixel grid.
 * Detail finer than that is a plane. The sweep keeps a barrel's wall at a quarter texel at least, as {@code GunView} does. Then
 * draws a sweep of guns through {@link GunDraw} (every part kind) and fails on any box that was placed by code and not drawn from a model file,
 * or whose side is that thin (a thin box is a plane). Files converted from spec geometry (bind jobs) are checked by that draw only.
 */
public final class GunModelCheck {

    private GunModelCheck() {
    }

    /** A quarter of a texel: a texel is half a pixel. */
    static final float MIN_SIDE = 0.125f;

    private static final Map<String, float[]> SWEEP = new java.util.HashMap<>();

    static {
        SWEEP.put("length", new float[]{1f, 1.5f, 4f, 8f, 14f, 16f, 26f});
        SWEEP.put("outer", new float[]{0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f});
        SWEEP.put("bore", new float[]{0.125f, 0.25f, 0.5f, 0.75f, 1f, 1.25f});
        SWEEP.put("height", new float[]{0.25f, 0.5f, 1f, 2f});
        SWEEP.put("width", new float[]{0.5f, 0.75f, 1f, 1.5f});
        SWEEP.put("span", new float[]{0.75f, 1.5f, 2.25f, 4f, 6f});
        SWEEP.put("top", new float[]{0.5f, 1f, 1.5f});
        SWEEP.put("bottom", new float[]{0.5f, 1f, 1.5f, 2f});
        SWEEP.put("front", new float[]{0.5f, 1.5f, 3.5f, 10f});
        SWEEP.put("back", new float[]{1f, 4f, 9f});
        SWEEP.put("down", new float[]{0.25f, 1f, 2f});
        SWEEP.put("at", new float[]{-3f, 0f, 4f});
        SWEEP.put("rearLen", new float[]{1.25f, 2f, 4f});
        SWEEP.put("end", new float[]{-4f, -2f, -1.25f});
        SWEEP.put("up", new float[]{0.5f, 1.625f, 3f});
        SWEEP.put("slide", new float[]{3f, 4f, 8f});
        SWEEP.put("depth", new float[]{1.5f, 1.75f, 2f, 3f});
        SWEEP.put("drop", new float[]{2f, 4f, 5f, 8f});
        SWEEP.put("half", new float[]{0.5f, 0.75f});
        SWEEP.put("run", new float[]{1f, 2f, 3f});
        SWEEP.put("body", new float[]{-4f, -2.5f, -1.5f});
    }

    public static void main(String[] args) {
        List<String> problems = new ArrayList<>();
        // Hand-authored files (named measures only): every cube across a sweep of its measures, sides and the sixteenth-pixel grid.
        for (String name : GunModelFile.all()) {
            GunModelFile f = GunModelFile.of(name);
            if (f.bound())
                continue; // converted from spec geometry: its measures are tied together by the spec, so only the real draws below can say
            List<String> ms = new ArrayList<>(f.measureNames());
            Map<String, float[]> values = new java.util.HashMap<>();
            for (String m : ms) {
                if (!SWEEP.containsKey(m))
                    throw new IllegalStateException("gun model " + name + " names measure '" + m + "' the check does not sweep");
                values.put(m, SWEEP.get(m));
            }
            walk(f, name, ms, values, 0, new java.util.HashMap<>(), problems);
        }
        realDraws(problems);
        for (String p : problems.stream().distinct().limit(200).toList())
            System.out.println("FAIL " + p);
        if (!problems.isEmpty()) {
            System.out.println(problems.size() + " problems in gun model files and gun boxes");
            System.exit(1);
        }
        System.out.println("gun model files ok: " + GunModelFile.all());
    }

    private static void cubes(GunModelFile f, String name, Map<String, Float> at, List<String> out) {
        for (GunModelFile.Cube c : f.at(at, 0, 0, 0)) {
            float[] side = {c.x1() - c.x0(), c.y1() - c.y0(), c.z1() - c.z0()};
            for (int k = 0; k < 3; k++)
                if (side[k] != 0 && side[k] < MIN_SIDE - 1e-4f)
                    out.add(name + " group '" + c.group() + "' cube '" + c.label() + "' side " + "xyz".charAt(k) + " = " + side[k] + " at " + at);
            // bound files carry measures the spec computes (a third of a height, a sine), so only the hand-authored ones are held to the grid
            if (!f.bound())
                for (float x : new float[]{c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1()})
                    if (Math.abs(x * 16 - Math.round(x * 16)) > 1e-3f)
                    out.add(name + " group '" + c.group() + "' cube '" + c.label() + "' corner " + x + " off the sixteenth grid at " + at);
        }
    }

    private static void walk(GunModelFile f, String name, List<String> ms, Map<String, float[]> sweep, int i, Map<String, Float> at, List<String> out) {
        if (i == ms.size()) {
            cubes(f, name, at, out);
            return;
        }
        String m = ms.get(i);
        float[] values = sweep.get(m);
        for (float v : values) {
            if (m.equals("bore") && at.containsKey("outer") && v > at.get("outer") - MIN_SIDE)
                continue;
            at.put(m, v);
            walk(f, name, ms, sweep, i + 1, at, out);
        }
        at.remove(m);
    }

    /**
     * Draws a sweep of guns through {@link GunDraw}, the parts of every kind in turn, and fails on any box that is not from a model file
     * (the geometry of a gun is files, never code) or has a side under a quarter texel that is not exactly zero (that is a plane).
     */
    private static void realDraws(List<String> out) {
        GunSpec.source(GunSpec.fromFiles());
        String all = "G,i,T,D,H,J,Q,N,M,Z,P,V,E,C,I,a,L,d,k,A,K,S,e,F";
        List<String> specs = new ArrayList<>();
        for (String action : new String[]{"bolt", "lever", "pump", "break", "self_loading", "automatic"})
            for (String type : new String[]{"long_gun", "machine_gun"})
                for (String mag : new String[]{"none", "standard", "drum"})
                    specs.add("type=" + type + " action=" + action + " len=14 r=0.75 bore=0.375 len2=10 r2=0.5 mag=" + mag + " parts=" + all);
        specs.add("type=handgun action=self_loading slide=1 len=4 r=0.625 bore=0.25 mag=standard parts=" + all);
        specs.add("type=handgun len=5 r=0.625 bore=0.25 parts=F,G,T,e,S");
        for (String r : new String[]{"0.5", "1.25"})
            for (String bore : new String[]{"0.125", "0.25"})
                specs.add("type=long_gun action=bolt len=26 r=" + r + " bore=" + bore + " len2=14 r2=" + r + " mag=standard parts=" + all);
        for (String grip : new String[]{"pistol_grip", "straight", "finger_groove", "palm_swell", "mount"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 mag=standard parts=" + all + " var.G=" + grip);
        for (String stock : new String[]{"fixed", "skeleton", "folding"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.i=" + stock);
        for (String sight : new String[]{"reflex", "scope", "rangefinder", "laser"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.S=" + sight);
        specs.add("sighted type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.S=scope"); // looking through it: the reticle
        specs.add("sighted type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all.replace(",e", "") + " var.S=scope");
        for (String thread : new String[]{"10", "50", "90"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.P=" + thread);
        String[] seats = {"cylinder", "flux_cycler", "capacitor_bank", "burst_bank", "core_breech", "flywheel", "recoil_dynamo", "thermopile", "backpack_tether"};
        for (String type : new String[]{"handgun", "long_gun", "machine_gun"})
            for (String seat : seats)
                for (String lit : new String[]{"0", "3", "6"})
                    specs.add("type=" + type + " electric=1 lit=" + lit + " heat=0.5 hot=1 len=10 r=0.75 bore=0.25 parts=G,i,T,s,S,p,l,k,g,h,u,z,t,j,V,N,M var.s=" + seat);
        for (String g : new String[]{"fire_rate_throttle", "forced_vent", "dead_man_cutoff", "surge_shunt"})
            specs.add("type=long_gun action=bolt electric=1 len=14 r=0.75 bore=0.375 heat=0.5 parts=G,s,g var.s=cylinder var.g=" + g);
        for (String l : new String[]{"beam_splitter", "arc_fork", "coherence_lens", "malefic_lens", "laser_rod"})
            for (String r : new String[]{"0.5", "1.25"})
                specs.add("type=long_gun action=bolt electric=1 len=14 r=" + r + " bore=0.25 parts=G,s,l var.s=cylinder var.l=" + l);
        for (String s : new String[]{"squirt_frame", "lance_frame", "backpack_frame"})
            for (String n : new String[]{"jet", "fan", "mist", "atomiser"})
                for (String d : new String[]{"hand_pump", "electric_pump"})
                    specs.add("type=long_gun action=caster len=8 r=0.5 bore=0.25 len2=6 r2=1 parts=S,N,D,F,G,i var.S=" + s + " var.N=" + n + " var.D=" + d + " var.F=torch var.G=pistol_grip var.i=fixed");
        for (String s : new String[]{"spring_seat", "reservoir_seat", "solenoid_seat", "steam_seat"})
            specs.add("type=long_gun action=launcher len=14 r=0.75 bore=0.5 parts=S,G,i var.S=" + s + " var.G=pistol_grip var.i=fixed");
        Map<String, Integer> code = new TreeMap<>();
        Map<String, Integer> thin = new TreeMap<>();
        for (String spec : specs) {
            GunMesh m = new GunMesh(new PoseStack(), image -> NOWHERE, 0xF000F0, 0, null);
            m.sighted = spec.startsWith("sighted ");
            m.recorder = (role, tile, x0, y0, z0, x1, y1, z1, fromModel) -> {
                String at = role + " " + tile + " " + x0 + "," + y0 + "," + z0 + " to " + x1 + "," + y1 + "," + z1;
                if (!fromModel)
                    code.merge(role + " " + tile.name() + " e.g. " + (x1 - x0) + "x" + (y1 - y0) + "x" + (z1 - z0) + " at " + x0 + "," + y0 + "," + z0, 1, Integer::sum);
                for (float side : new float[]{x1 - x0, y1 - y0, z1 - z0})
                    if (side != 0 && side < MIN_SIDE - 1e-4f && !m.fine)
                        thin.merge(at + " side " + side, 1, Integer::sum);
            };
            GunDraw.draw(m, GunSheetDump.parse(spec.replaceFirst("^sighted ", "")), new GunMotion.Parts(0, 0, 0, 0, 0, 0, 0, 0, 0, false, 0, 0, -1, -1, 0, -1, 0, -1));
        }
        Map<String, String> seen = new TreeMap<>();
        code.forEach((k, n) -> seen.putIfAbsent(k.substring(0, k.indexOf(" e.g. ")), k));
        seen.values().forEach(k -> out.add("box placed by code (draw it from a model file): " + k));
        thin.keySet().stream().limit(40).forEach(k -> out.add("box side under a quarter texel (make it a plane): " + k));
    }

    private static final VertexConsumer NOWHERE = new VertexConsumer() {
        public VertexConsumer addVertex(float x, float y, float z) { return this; }
        public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        public VertexConsumer setUv(float u, float v) { return this; }
        public VertexConsumer setUv1(int u, int v) { return this; }
        public VertexConsumer setUv2(int u, int v) { return this; }
        public VertexConsumer setNormal(float x, float y, float z) { return this; }
    };
}
