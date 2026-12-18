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
 * draws a sweep of guns through {@link GunDraw} and fails on any box it places by code with such a side too (a thin box is a plane).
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
        for (String name : GunModelFile.all()) {
            GunModelFile f = GunModelFile.of(name);
            List<String> ms = new ArrayList<>(f.measureNames());
            walk(f, name, ms, 0, new java.util.HashMap<>(), problems);
        }
        for (String p : problems.stream().distinct().limit(60).toList())
            System.out.println("FAIL " + p);
        if (legacy() > 0)
            problems.add("boxes placed by code");
        if (!problems.isEmpty()) {
            System.out.println(problems.size() + " cube sides under a quarter texel or off the grid in gun model files");
            System.exit(1);
        }
        System.out.println("gun model files ok: " + GunModelFile.all());
    }

    private static void walk(GunModelFile f, String name, List<String> ms, int i, Map<String, Float> at, List<String> out) {
        if (i == ms.size()) {
            for (GunModelFile.Cube c : f.at(at, 0, 0, 0)) {
                float[] side = {c.x1() - c.x0(), c.y1() - c.y0(), c.z1() - c.z0()};
                for (int k = 0; k < 3; k++)
                    if (side[k] != 0 && side[k] < MIN_SIDE - 1e-4f)
                        out.add(name + " group '" + c.group() + "' cube '" + c.label() + "' side " + "xyz".charAt(k) + " = " + side[k] + " at " + at);
                for (float x : new float[]{c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1()})
                    if (Math.abs(x * 16 - Math.round(x * 16)) > 1e-3f)
                        out.add(name + " group '" + c.group() + "' cube '" + c.label() + "' corner " + x + " off the sixteenth grid at " + at);
            }
            return;
        }
        String m = ms.get(i);
        float[] values = SWEEP.get(m);
        if (values == null)
            throw new IllegalStateException("gun model " + name + " names measure '" + m + "' the check does not sweep");
        for (float v : values) {
            if (m.equals("bore") && at.containsKey("outer") && v > at.get("outer") - MIN_SIDE)
                continue;
            at.put(m, v);
            walk(f, name, ms, i + 1, at, out);
        }
        at.remove(m);
    }

    /** Boxes {@link GunDraw} places by code, with a side under a quarter texel: by role, how many and the thinnest. */
    private static int legacy() {
        GunSpec.source(GunSpec.fromFiles());
        String all = "G,i,T,D,H,J,Q,N,M,Z,P,V,E,C,I,a,L,d,k,A,K,S,e,F";
        List<String> specs = new ArrayList<>();
        for (String action : new String[]{"bolt", "lever", "pump", "break", "self_loading", "automatic"})
            for (String type : new String[]{"long_gun", "machine_gun"})
                specs.add("type=" + type + " action=" + action + " len=14 r=0.75 bore=0.375 len2=10 r2=0.5 mag=standard parts=" + all);
        specs.add("type=handgun action=self_loading slide=1 len=4 r=0.625 bore=0.25 mag=standard parts=" + all);
        specs.add("type=handgun len=5 r=0.625 bore=0.25 parts=F,G,T,e,S");
        for (String grip : new String[]{"pistol_grip", "straight", "finger_groove", "palm_swell"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 mag=standard parts=" + all + " var.G=" + grip);
        for (String stock : new String[]{"fixed", "skeleton", "folding"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.i=" + stock);
        for (String sight : new String[]{"reflex", "scope"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.S=" + sight);
        for (String thread : new String[]{"10", "50", "90"})
            specs.add("type=long_gun action=bolt len=14 r=0.75 bore=0.375 parts=" + all + " var.P=" + thread);
        for (String type : new String[]{"handgun", "long_gun", "machine_gun"})
            for (String seat : new String[]{"cylinder", "flux_cycler", "capacitor_bank", "burst_bank", "core_breech", "flywheel", "recoil_dynamo", "backpack_tether"})
                specs.add("type=" + type + " electric=1 len=10 r=0.75 bore=0.25 parts=G,i,T,s,S,p,l,k,g,h,u,z,t,j,V,N,M var.s=" + seat);
        Map<String, Integer> count = new TreeMap<>();
        Map<String, Float> thin = new TreeMap<>();
        Map<String, String> example = new TreeMap<>();
        for (String spec : specs) {
            GunMesh m = new GunMesh(new PoseStack(), image -> NOWHERE, 0xF000F0, 0, null);
            m.recorder = (role, tile, x0, y0, z0, x1, y1, z1) -> {
                float[] side = {x1 - x0, y1 - y0, z1 - z0};
                for (float s : side)
                    if (s != 0 && s < MIN_SIDE - 1e-4f) {
                        count.merge(role, 1, Integer::sum);
                        thin.merge(role, s, Math::min);
                        example.putIfAbsent(role + " " + tile + " " + (s == side[0] ? "x" : s == side[1] ? "y" : "z"), x0 + "," + y0 + "," + z0 + " to " + x1 + "," + y1 + "," + z1);
                    }
            };
            GunDraw.draw(m, GunSheetDump.parse(spec), new GunMotion.Parts(0, 0, 0, 0, 0, 0, 0, 0, 0, false, 0, 0, -1, -1, 0, -1, 0, -1));
        }
        System.out.println("boxes still placed by GunDraw with a side under a quarter texel (role: count, thinnest): " + count.keySet().stream()
                .map(r -> r + ": " + count.get(r) + ", " + thin.get(r)).toList());
        example.forEach((k, v) -> System.out.println("  " + k + ": " + v));
        return count.size();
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
