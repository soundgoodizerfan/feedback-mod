// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.MagazineSize;

/**
 * Dev tool, run offline by {@code scripts/gun_sheet.py}: reads gun specs from stdin, one per line, draws each through
 * {@link GunDraw} with a {@link GunMesh.Probe}, and prints every face so the script can paint any view of it.
 *
 * <p>A spec is space-separated {@code key=value}: {@code type} (handgun, long_gun, machine_gun), {@code action}, {@code slide} (0/1),
 * {@code electric} (0/1), {@code len}, {@code r}, {@code bore}, {@code len2}, {@code r2} (a second barrel), {@code mag}
 * (none, small, standard, extended, drum, belt), {@code rounds}, {@code cell} (battery charge 0 to 1, -1 none), {@code lit} (chambers
 * or bank charge 0 to 6), {@code heat}, {@code charge} (hold or pump charge 0 to 1, -1 none), {@code parts} (comma-separated roles fitted besides R), {@code open} (a break or core-breech pose, 0 to 1), {@code var.X=name} (role X's variant).
 * Output per gun: {@code gun N}, then {@code role tile level nx ny nz x y z x y z x y z x y z} per face (model pixels, bore along -z).
 */
public final class GunSheetDump {

    private GunSheetDump() {
    }

    public static void main(String[] args) throws Exception {
        GunSpec.source(GunSpec.fromFiles());
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        StringBuilder out = new StringBuilder();
        boolean quads = args.length > 0 && args[0].equals("--quads");
        int n = 0;
        for (String line; (line = in.readLine()) != null; ) {
            if (line.isBlank())
                continue;
            out.append("gun ").append(n++).append('\n');
            GunView v = parse(line);
            if (quads)
                v = looks(v);
            String[] texture = {"sheet"};
            Recording rec = new Recording(out, texture);
            GunMesh m = new GunMesh(new PoseStack(), image -> {
                texture[0] = image == null ? "sheet" : image == GunMesh.GLASS ? "glass" : "image";
                return quads ? rec : NOWHERE;
            }, 0xF000F0, 0, null);
            m.patched = line.contains("prototype=1");
            if (quads) {
                java.util.regex.Matcher open = java.util.regex.Pattern.compile("\\bopen=([0-9.]+)").matcher(line);
                GunDraw.draw(m, v, new GunMotion.Parts(0, 0, 0, 0, 0, open.find() ? Float.parseFloat(open.group(1)) : 0f, 0, 0, 0, false, 0, 0, -1, -1, 0, -1, 0, -1));
                rec.flush();
                continue;
            }
            m.probe = (box, level, role, tile, nm, c) -> {
                out.append(role.isEmpty() ? "-" : role).append(' ').append(tile).append(' ').append(level);
                for (float f : nm)
                    out.append(' ').append(f);
                for (float[] p : c)
                    out.append(' ').append(p[0]).append(' ').append(p[1]).append(' ').append(p[2]);
                out.append('\n');
            };
            java.util.regex.Matcher open = java.util.regex.Pattern.compile("\\bopen=([0-9.]+)").matcher(line);
            float o = open.find() ? Float.parseFloat(open.group(1)) : 0f; // a break pose, 0 to 1
            GunDraw.draw(m, v, new GunMotion.Parts(0, 0, 0, 0, 0, o, 0, 0, 0, false, 0, 0, -1, -1, 0, -1, 0, -1));
        }
        System.out.print(out);
    }

    static GunView parse(String line) {
        Map<String, String> kv = new HashMap<>();
        Map<String, String> variants = new HashMap<>();
        for (String tok : line.trim().split("\\s+")) {
            int eq = tok.indexOf('=');
            if (tok.startsWith("var."))
                variants.put(tok.substring(4, eq), tok.substring(eq + 1));
            else
                kv.put(tok.substring(0, eq), tok.substring(eq + 1));
        }
        GunLayout.Type type = GunLayout.Type.valueOf(kv.getOrDefault("type", "long_gun").toUpperCase());
        boolean electric = kv.getOrDefault("electric", "0").equals("1");
        boolean slide = kv.getOrDefault("slide", "0").equals("1");
        Map<String, Integer> colours = new HashMap<>();
        colours.put("R", 0xFF808080);
        colours.put("B", 0xFF707070);
        String parts = kv.getOrDefault("parts", "");
        for (String r : parts.isEmpty() ? new String[0] : parts.split(","))
            colours.put(r, 0xFF909090);
        String mag = kv.getOrDefault("mag", "none");
        MagazineSize size = mag.equals("none") ? null : MagazineSize.valueOf(mag.toUpperCase());
        GunView.Pulse pulse = electric ? new GunView.Pulse(Float.parseFloat(kv.getOrDefault("angle", "0")), Float.parseFloat(kv.getOrDefault("lit", "6")),
                Float.parseFloat(kv.getOrDefault("heat", "0")), 0x3F7FFF, Float.parseFloat(kv.getOrDefault("charge", "-1")), kv.getOrDefault("hot", "0").equals("1")) : null;
        return new GunView(type, kv.getOrDefault("action", "none"), slide, f(kv, "len", 14f), f(kv, "r", 0.75f), f(kv, "bore", 0.375f),
                f(kv, "len2", 0f), f(kv, "r2", 0f), colours, variants, Map.of(), Map.of(), 0, size, Integer.parseInt(kv.getOrDefault("rounds", "5")),
                electric, pulse, f(kv, "cell", electric ? 0.6f : -1f));
    }

    /** The view in typical materials for the textured sheet: steel metal, walnut furniture and grip, so painted faces read as in game. */
    private static GunView looks(GunView v) {
        Map<String, Integer> colours = new HashMap<>(v.colours());
        colours.replaceAll((role, c) -> 0xFF9DA3AB);
        colours.put("R", 0xFF7E848C);
        Map<String, GunView.Surface> surfaces = new HashMap<>();
        for (String wood : new String[]{"i", "G"})
            if (colours.containsKey(wood)) {
                colours.put(wood, wood.equals("i") ? 0xFF8A5A33 : 0xFF6E4526);
                surfaces.put(wood, GunView.Surface.WOOD);
            }
        return new GunView(v.type(), v.action(), v.slide(), v.len(), v.r(), v.bore(), v.len2(), v.r2(), colours, v.variants(), surfaces, Map.of(), 0,
                v.mag(), v.rounds(), v.electric(), v.pulse(), v.cell());
    }

    /**
     * Prints every vertex the mesh emits, for the textured sheet: {@code q x y z u v argb texture}, four to a quad, texture {@code sheet}
     * (coordinates on the gun sheet, 0 to 1), {@code glass} or {@code image} (a wood image).
     */
    private static final class Recording implements VertexConsumer {
        private final StringBuilder out;
        private final String[] texture;
        private float x, y, z, u, v;
        private int argb = -1;
        private boolean pending;

        Recording(StringBuilder out, String[] texture) {
            this.out = out;
            this.texture = texture;
        }

        void flush() {
            if (pending)
                out.append("q ").append(x).append(' ').append(y).append(' ').append(z).append(' ').append(u).append(' ').append(v).append(' ')
                        .append(Integer.toUnsignedString(argb, 16)).append(' ').append(texture[0]).append('\n');
            pending = false;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            flush();
            this.x = x;
            this.y = y;
            this.z = z;
            pending = true;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            argb = a << 24 | r << 16 | g << 8 | b;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    private static float f(Map<String, String> kv, String k, float d) {
        return kv.containsKey(k) ? Float.parseFloat(kv.get(k)) : d;
    }

    private static final VertexConsumer NOWHERE = new VertexConsumer() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };
}
