// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Dev tool, run once per migration step: draws a reference gun through {@link GunDraw} and writes the boxes each role placed as a model file
 * ({@link GunModelFile}) per role in the directory named by the first argument, every cube in one {@code fixed} group. That is where a part
 * starts: the file is then given its groups' jobs by hand (stretch, follow, radial) in Blockbench or a text editor and moved under
 * {@code assets/feedback/gun_models/}. Only roles {@link GunDraw} still places by code come out; a migrated part has its file already.
 * The second argument is a gun spec as {@link GunSheetDump} reads it (a long gun with every barrel-side role when absent).
 */
public final class GunModelExport {

    private GunModelExport() {
    }

    public static void main(String[] args) throws Exception {
        GunSpec.source(GunSpec.fromFiles());
        String spec = args.length > 1 ? args[1] : "type=long_gun action=bolt len=14 r=0.75 bore=0.375 len2=10 r2=0.5 parts=G,i,T,D,H,J,Q,N,M,Z,P,V,E,C,I,a,L,d,k";
        GunView v = GunSheetDump.parse(spec);
        GunMesh m = new GunMesh(new PoseStack(), image -> NOWHERE, 0xF000F0, 0, null);
        Map<String, StringBuilder> roles = new LinkedHashMap<>();
        m.recorder = (role, tile, x0, y0, z0, x1, y1, z1) -> {
            StringBuilder b = roles.computeIfAbsent(role, k -> new StringBuilder());
            b.append(String.format("    {\"name\": \"%s|%s\", \"from\": [%s, %s, %s], \"to\": [%s, %s, %s]},%n", role, tile, f(x0), f(y0), f(z0), f(x1), f(y1), f(z1)));
        };
        GunDraw.draw(m, v, new GunMotion.Parts(0, 0, 0, 0, 0, 0, 0, 0, 0, false, 0, 0, -1, -1, 0, -1, 0, -1));
        Path dir = Path.of(args.length > 0 ? args[0] : ".");
        Files.createDirectories(dir);
        for (var e : roles.entrySet()) {
            if (e.getKey().startsWith("#"))
                continue;
            String cubes = e.getValue().toString();
            int cut = cubes.lastIndexOf(",");
            int n = (int) cubes.chars().filter(c -> c == '\n').count();
            String idx = String.join(", ", java.util.stream.IntStream.range(0, n).mapToObj(Integer::toString).toList());
            Files.writeString(dir.resolve("role_" + e.getKey() + ".json"), "{\n  \"elements\": [\n" + cubes.substring(0, cut) + cubes.substring(cut + 1)
                    + "  ],\n  \"groups\": [{\"name\": \"fixed\", \"origin\": [0, 0, 0], \"children\": [" + idx + "]}]\n}\n");
        }
        System.out.println("wrote " + roles.keySet() + " to " + dir);
    }

    private static String f(float x) {
        return x == (int) x ? Integer.toString((int) x) : Float.toString(x);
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
