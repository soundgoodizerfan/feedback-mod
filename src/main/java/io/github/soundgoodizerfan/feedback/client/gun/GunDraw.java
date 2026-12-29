// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.client.gun.GunMesh.Tile;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.MagazineSize;

/**
 * The gun's shape, part by part ({@link GunView}): each fitted part is its own small shape in its
 * own material's colour, placed by the receiver type and sized by the part (barrel length and
 * diameter, magazine band). Internal parts nobody can see (sear, obturator) draw nothing. Moving
 * parts take their place from {@link GunMotion.Parts}.
 *
 * <p>Model pixels on a quarter-pixel grid, in Minecraft's proportions rather than to scale: long and
 * low, a pistol about 9 px, a rifle 25 to 30, receivers 1.5 to 2 px wide. Proportions read off
 * Scorched Guns' models (GPL-3.0, its {@code master} branch; numbers only, no model or texture used).
 */
final class GunDraw {

    private GunDraw() {
    }

    static void draw(GunMesh m, GunView v, GunMotion.Parts p) {
        m.layered = true; // parts nest and share planes: each role draws a hair larger than the one inside it
        if (v.tool()) {
            tool(m, v);
            if (m.patched && v.action().equals("launcher"))
                patchLauncher(m, v);
            return;
        }
        switch (v.type()) {
            case HANDGUN -> {
                if (v.electric())
                    electricHandgun(m, v, p);
                else
                    handgun(m, v, p);
            }
            case LONG_GUN -> longGun(m, v, p);
            case MACHINE_GUN -> machineGun(m, v, p);
        }
        if (v.electric()) {
            cellBay(m, v);
            seat(m, v);
            instruments(m, v);
        }
        // A break action's barrels and everything on them tip about the hinge under the breech.
        m.push();
        breakTurn(m, v, p);
        m.glowAt(v.glow()); // a hot barrel lights itself; its colour is already drawn toward the glow (GunView)
        barrels(m, v);
        if (v.electric()) {
            electricBarrel(m, v);
            barrelFittings(m, v);
        }
        muzzle(m, v);
        m.glowAt(0);
        if (m.patched)
            patchBarrel(m, v);
        underBarrel(m, v);
        m.pop();
        // The rear notch sits on the receiver, so it stays put while the barrels tip.
        if (v.longGun() && v.ironSights()) {
            m.part(v, "R");
            float z = v.rearSight();
            if (v.raisedSights())
                model(m, "sight_riser", v.top(), z, null, "height", v.mount() - v.top(), "length", 0.5f);
            modelAt(m, "rear_notch", 0, v.mount(), z, null);
        }
        if (m.patched)
            patchFrame(m, v);
        sides(m, v);
        sight(m, v); // last: its see-through panes and lens go through other buffers
    }

    /**
     * A launcher or a fluid caster, drawn from its own parts (the {@code feedback:launcher} and {@code feedback:caster} types), muzzle toward -z,
     * grip under the rear. A launcher: barrel along the bore, receiver behind it, the seat on top in its variant's shape, the piston's cocking rod out the back.
     * A caster: tank along the top, the nozzle in line with it in its variant's shape, a valve wheel on the tank, a hand pump under the body if it has one.
     */
    private static void tool(GunMesh m, GunView v) {
        if (v.action().equals("launcher"))
            launcher(m, v);
        else
            caster(m, v);
    }

    /** The grip both tools hold by, hung under the body at z 5.25 to 7.25 with a guard in front of it, in the receiver's material. */
    static void toolGrip(GunMesh m, GunView v, float bodyBottom) {
        m.part(v, "S");
        model(m, "tool_grip", 0, 0, null, "body", bodyBottom);
    }

    /**
     * An air launcher: a stout barrel with a flared muzzle, the seat as a fat tube behind it on the same line (the way an air rifle's
     * spring tube is), a trigger block and grip under, a shoulder stock behind, sights, the piston's cocking handle along the side.
     */
    private static void launcher(GunMesh m, GunView v) {
        GunSpec.draw(m, v, "launcher_body", "launcher_body", java.util.Map.of("vlen", v.len(), "vr", v.r(), "vbore", v.bore(), "line", v.sightLine()));
    }

    /**
     * A fluid caster, by its frame (the receiver's variant). A squirt frame: a short body with a grip, the tank on top. A lance frame: a long gun
     * frame with a stock, the tank slung under a long heat-shrouded pipe, a flamethrower's shape. A backpack frame: a short wand on a hose from
     * a tank behind it on a back plate. Each ends in the nozzle's variant at the pipe's tip.
     */
    private static void caster(GunMesh m, GunView v) {
        float tankLen = v.len2(), tankR = v.r2(), outR = v.r();
        float zTip = -v.len();
        String frame = v.variant("S");
        java.util.Map<String, Float> body = GunSpec.draw(m, v, frame, "squirt_frame", java.util.Map.of("tankLen", tankLen, "tankR", tankR));
        float py = body.get("py"), zBase = body.get("zBase"), zTankFront = body.get("zTankFront");
        m.part(v, "V");
        float zv = zTip + 3.5f; // the valve sits on the pipe behind the nozzle
        model(m, "valve", py, zv, null);
        m.part(v, "N");
        float zn = zTip + 3f; // the nozzle's base
        model(m, "pipe", py, Math.min(zn, zBase), null, "length", Math.abs(zBase - zn)); // the pipe
        GunSpec.draw(m, v, v.variant("N"), "jet", java.util.Map.of("py", py, "zn", zn, "zTip", zTip, "outR", outR));
        if (v.has("F")) {
            m.part(v, "F");
            // A pilot tube on the pipe's side, its orifice just short of the nozzle's tip; a torch is longer and stouter.
            GunSpec.draw(m, v, v.variant("F"), "pilot", java.util.Map.of("py", py, "zn", zn, "zTip", zTip));
        }
        if (v.has("D")) {
            m.part(v, "D");
            GunSpec.draw(m, v, v.variant("D"), "hand_pump", java.util.Map.of("lance", frame.equals("lance_frame") ? 1f : 0f,
                    "backpack", frame.equals("backpack_frame") ? 1f : 0f, "zTankFront", zTankFront, "zBase", zBase, "zTip", zTip));
        }
    }

    /** Where a break action hinges: under the barrels at the front of the frame (a revolver's front strap, a shotgun's breech face). */
    private static float[] breakHinge(GunView v) {
        return v.openFrame() ? new float[]{-1.5f, -3.25f} : new float[]{barrelsBottom(v), -0.5f};
    }

    /** Tips everything drawn after it about the break hinge: muzzle down, the rear of the barrels up and clear of the breech. */
    private static void breakTurn(GunMesh m, GunView v, GunMotion.Parts p) {
        if (p.breakOpen() > 0) {
            float[] h = breakHinge(v);
            m.turnX(-(v.openFrame() ? 30f : 38f) * p.breakOpen(), h[0], h[1]);
        }
    }

    // --- receivers ---------------------------------------------------------------------------------

    /** The cylinder on a long or machine gun: axis height, z span and radius, shared with the receiver's window. */
    private static final float CYL_Y = -0.25f, CYL_Z0 = -0.25f, CYL_Z1 = 1.75f, CYL_R = 0.875f;

    /** An electric pistol: a plain frame the barrel screws into, a grip, a guard and a trigger; no slide, no hammer, no magazine. */
    private static void electricHandgun(GunMesh m, GunView v, GunMotion.Parts p) {
        m.part(v, "R");
        body(m, v, 0.75f, -1.75f, 1.0f, -3.5f, 1.25f);
        if (!(v.has("s") && v.variant("s").equals("flywheel")))
            model(m, "top_rail", 0, 0, null); // top rail
        grip(m, v, p, -1.75f, 1.25f, 3.25f, -28f, 1.75f, false);
        trigger(m, v, -1.75f, -2.75f, -0.25f);
        stock(m, v, 1.5f, -1f, 1f);
    }

    /** The receiver's bottom and top (y) on an electric gun: the extent its seat is built into. */
    private static float[] recvY(GunView v) {
        return switch (v.type()) {
            case HANDGUN -> new float[]{-1.75f, 1.0f};
            case LONG_GUN -> new float[]{-1f, 1f};
            case MACHINE_GUN -> new float[]{-1.25f, 1.5f};
        };
    }

    /** Where the seat sits along the receiver (z, front and back); the receiver is built round it. */
    private static float[] seatZ(GunView v) {
        return switch (v.type()) {
            case HANDGUN -> new float[]{-3f, -0.5f};
            case LONG_GUN -> new float[]{0.25f, 3.25f};
            case MACHINE_GUN -> new float[]{1f, 5.5f};
        };
    }

    /** The top of a flywheel seat's disc: its radius and height as {@code pulse_seat.json} draws them. */
    static float flywheelTop(GunView v) {
        float[] z = seatZ(v);
        float r = Math.min(1.75f, (z[1] - z[0]) / 2f - 0.125f);
        return recvY(v)[1] + r * 1.4f;
    }

    /** Where the dials and fittings sit on the receiver's flank (z), behind the seat. */
    private static float[] gaugeZ(GunView v) {
        return switch (v.type()) {
            case HANDGUN -> new float[]{-0.25f, 1.25f};
            case LONG_GUN -> new float[]{3.5f, 5.5f};
            case MACHINE_GUN -> new float[]{6f, 9f};
        };
    }

    /** The rear face of an electric receiver (z). */
    private static float recvBack(GunView v) {
        return v.type() == GunLayout.Type.HANDGUN ? 1.25f : v.back();
    }

    /** Whether the seat is cut through the receiver as a window the part sits in (rather than built on or into it another way). */
    private static boolean windowed(GunView v) {
        if (!v.electric() || !v.has("s"))
            return false;
        return switch (v.variant("s")) {
            case "flux_cycler", "burst_bank", "flywheel" -> false;
            default -> true;
        };
    }

    /** The window a seat cuts through the receiver: z front and back, y bottom and top. */
    private static float[] seatWindow(GunView v) {
        float[] z = seatZ(v), y = recvY(v);
        return new float[]{z[0], z[1], y[0] + 0.25f, y[1] - 0.25f};
    }

    /** The battery's well: z front and back, and its depth below the receiver. A magazine well is where a magazine would go. */
    private static float[] wellBox(GunView v) {
        return switch (v.type()) {
            case HANDGUN -> new float[]{-3.5f, -2.75f, 1.5f};
            case LONG_GUN -> new float[]{0.25f, 2f, 1.5f};
            case MACHINE_GUN -> new float[]{1f, 3f, 2f};
        };
    }

    /**
     * The battery's well, a magazine well under the receiver: a housing in the receiver's material, and a slot in each side where the
     * pack shows behind glass with a column of lamps that fill with its charge (an empty well is a dark slot).
     */
    private static void cellBay(GunMesh m, GunView v) {
        float[] w = wellBox(v);
        float wx = v.halfWidth() - 0.125f, y1 = recvY(v)[0], y0 = y1 - w[2], z0 = w[0], z1 = w[1];
        m.part(v, "R");
        model(m, "receiver_block", 0, 0, null, "width", wx, "bottom", -y0, "top", y1, "front", -z0, "back", z1);
        float margin = z1 - z0 > 1.2f ? 0.25f : 0.125f, sy0 = y0 + 0.25f, sy1 = y1 - 0.25f;
        for (int side = -1; side <= 1; side += 2) {
            float x = side * wx, o = side * 0.0625f;
            float xa = Math.min(x, x + o), xb = Math.max(x, x + o);
            if (v.cell() < 0f) {
                modelAt(m, "cell_window", x, sy0, z0 + margin, Tile.BORE, "o", o, "h", sy1 - sy0, "l", z1 - z0 - 2 * margin);
                continue;
            }
            m.colour(0xFF3A4048);
            modelAt(m, "cell_window", x, sy0, z0 + margin, Tile.GLASS, "o", o, "h", sy1 - sy0, "l", z1 - z0 - 2 * margin);
            // A lamp for each quarter of the charge, from the bottom: green while it is well filled, amber then red as it runs down.
            int lit = Math.round(v.cell() * 4f);
            int colour = v.cell() > 0.5f ? 0xFF40FF60 : v.cell() > 0.2f ? 0xFFFFB030 : 0xFFFF4030;
            float step = (sy1 - sy0) / 4f, zm = (z0 + z1) / 2f, half = (z1 - z0) / 2f - margin - 0.0625f;
            if (lit > 0)
                modelAt(m.colour(colour), "cell_lamp_lit", x, sy0, zm, null, "o", o, "step", step, "half", half, "ext", step * lit, "n", lit);
            if (lit < 4)
                modelAt(m.colour(0xFF202428), "cell_lamp_dark", x, sy0 + lit * step, zm, null, "o", o, "step", step, "half", half, "ext", step * (4 - lit), "n", 4 - lit);
        }
    }

    /** A colour from the beam's toward a hot orange as the barrel heats. */
    private static int heated(int beam, float heat) {
        int r = (beam >> 16) & 255, g = (beam >> 8) & 255, b = beam & 255;
        float t = Math.min(1f, heat);
        return 0xFF000000 | Math.round(r + (255 - r) * t) << 16 | Math.round(g + (110 - g) * t) << 8 | Math.round(b + (30 - b) * t);
    }

    /** The pulse barrel: the bore's tube and, at the muzzle, an emitter lamp in the beam's colour that goes toward orange as the barrel heats. */
    private static void electricBarrel(GunMesh m, GunView v) {
        float end = front(v), r = v.r();
        var pulse = v.pulse() == null ? GunView.Pulse.REST : v.pulse();
        m.part(v, "B");
        model(m, "sleeve", 0, breech(v) - 0.5f, null, "length", breech(v) - 0.5f - (end + 0.75f), "outer", r + 0.125f);
        modelAt(m.colour(heated(0xFF000000 | pulse.beam(), pulse.heat())), "emitter", 0, 0, end, null, "e", r + 0.25f);
    }

    /**
     * The seat, built into the receiver (see {@link #body}), each variant with its own look: a cylinder's drum of six chambers (lit where
     * charged, turning one place a shot) in a window; a flux cycler's two tubes hung down the side into the barrel; a capacitor bank's rod
     * in a long window with a strip of charge lamps; a burst bank's three tubes through the receiver, its charge along the top; a flywheel's
     * disc turning in a slot through the top; a dynamo's coil in a window; a tether's socket in the rear face and a cable out the back.
     */
    private static void seat(GunMesh m, GunView v) {
        if (!v.has("s"))
            return;
        var pulse = v.pulse() == null ? GunView.Pulse.REST : v.pulse();
        float hw = v.halfWidth();
        float[] sz = seatZ(v), ry = recvY(v);
        float z0 = sz[0], z1 = sz[1], zc = (z0 + z1) / 2f, span = z1 - z0;
        float wy0 = ry[0] + 0.25f, wy1 = ry[1] - 0.25f, yc = (wy0 + wy1) / 2f, hh = (wy1 - wy0) / 2f;
        java.util.Map<String, Float> env = new java.util.HashMap<>();
        env.put("hw", hw);
        env.put("z0", z0);
        env.put("z1", z1);
        env.put("zc", zc);
        env.put("span", span);
        env.put("ry0", ry[0]);
        env.put("ry1", ry[1]);
        env.put("wy0", wy0);
        env.put("wy1", wy1);
        env.put("yc", yc);
        env.put("hh", hh);
        env.put("gunr", v.r());
        env.put("bare", v.type() == GunLayout.Type.HANDGUN ? -3.5f : -exposed(v));
        env.put("front", front(v));
        env.put("angle", pulse.angle());
        env.put("lit", pulse.lit());
        env.put("hot", pulse.hot() ? 1f : 0f);
        env.put("top", v.type() == GunLayout.Type.HANDGUN ? 1.25f : v.top());
        GunSpec.draw(m, v, v.variant("s"), "cylinder", env);
    }

    /** The colour of a seat's lit lamps: its own, or the hold or pump charge's state when one is fitted ({@link ChargeColour}). */
    private static int chargeColour(GunView.Pulse pulse, int plain) {
        return ChargeColour.of(pulse.charge(), plain);
    }

    /** How far in front of z = 0 the forend or handguard reaches (a long or machine gun): the barrel is bare beyond it. */
    private static float exposed(GunView v) {
        float len = v.len();
        return v.type() == GunLayout.Type.MACHINE_GUN ? GunView.snap(Math.min(Math.max(len * 0.5f, 3f), 9f), 0.25f)
                : GunView.snap(Math.min(Math.max(len * 0.55f + 1f, 3f), 10f), 0.25f);
    }

    /**
     * The dials and fittings a pulse gun carries: the heat governor's knob, vent or lamp, the heat gauge's dial with a needle that swings
     * with the barrel's heat, the hold-charge lever, the pump's slider, the beam lens (prongs for a splitter, a pair of tines for a fork)
     * and the zoom charge's coil.
     */
    private static void instruments(GunMesh m, GunView v) {
        var pulse = v.pulse() == null ? GunView.Pulse.REST : v.pulse();
        float hw = v.halfWidth(), ga = gaugeZ(v)[0], gb = gaugeZ(v)[1], ymid = (recvY(v)[0] + recvY(v)[1]) / 2f, yg = ymid - 0.5f;
        // The governor and the hold lever share the right flank (the gauge's dial has the left): the lever forward, the governor behind it.
        float gs = ga + 0.75f;
        if (v.has("g")) {
            m.part(v, "g");
            GunSpec.draw(m, v, v.variant("g"), "fire_rate_throttle", java.util.Map.of("hw", hw, "yg", yg, "gs", gs, "gb", gb));
        }
        if (v.has("u")) {
            // The heat gauge: a dial on the left flank, its needle swinging with the barrel's heat.
            m.part(v, "u");
            float zc = (ga + gb) / 2f, dr = Math.min(0.875f, (gb - ga) / 2f - 0.0625f), px = -hw - 0.125f;
            m.push();
            m.turnY(-90f, px, zc);
            modelAt(m, "dial", px, ymid, zc, null, "outer", dr);
            m.push();
            m.turnZ(-120f + 240f * Math.min(1f, pulse.heat()), px, ymid);
            modelAt(m.colour(0xFFFF4030), "needle", px, ymid, zc, null, "outer", dr);
            m.pop();
            m.pop();
        }
        if (v.has("h")) {
            m.part(v, "h");
            model(m, "governor_knob", ymid, ga, null, "width", hw);
        }
        if (v.has("z")) {
            m.part(v, "z");
            model(m, "coil", v.top() + 0.375f, ga, null, "length", Math.min(ga + 1.5f, gb) - ga);
        }
        if (v.has("t")) {
            // The tether lead: a socket let into the rear face and a cable that leaves backward and hangs.
            m.part(v, "t");
            float rb = recvBack(v), y = (recvY(v)[0] + recvY(v)[1]) / 2f;
            model(m, "tether", y, rb, null);
        }
        if (v.has("j")) {
            // The shock lead's reel: a drum of line low on the right flank, behind the governor.
            m.part(v, "j");
            float zr = Math.min(gs + 1f, gb - 0.5f);
            modelAt(m, "coil", hw + 0.375f, recvY(v)[0] + 0.5f, zr, null, "length", Math.min(gs + 1.5f, gb) - zr);
        }
    }

    /** The fittings on the barrel itself (the pump's slider, the beam lens): drawn inside the group a break action tips. */
    private static void barrelFittings(GunMesh m, GunView v) {
        float end = front(v);
        if (v.has("p")) {
            m.part(v, "p");
            model(m, "slider", -v.r() - 0.625f, end + 4f, null);
        }
        if (v.has("l")) {
            m.part(v, "l");
            GunSpec.draw(m, v, v.variant("l"), "beam_splitter", java.util.Map.of("r", v.r(), "end", end));
        }
    }

    private static void handgun(GunMesh m, GunView v, GunMotion.Parts p) {

        m.part(v, "R");
        if (!v.openFrame()) {
            float sf = v.slideFront();
            model(m, "pistol_frame", 0, 0, null, "slide", sf);
            // The slide runs back on the shot and stays back on the last round.
            m.push();
            m.move(0, 0, p.slide() * 1.5f);
            m.part(v, "A");
            model(m, "pistol_slide", 0, 0, null, "slide", sf);
            model(m, "ejection_port", 0, -3.25f, null, "width", 0.875f, "down", 0.25f, "up", 0.5f, "length", 1.75f);
            if (v.ironSights()) {
                model(m, "pistol_sights", 0, 0, null, "slide", sf);
                if (v.has("e"))
                    modelAt(m.colour(0xFF40FF60), "sight_lamp", 0, v.sightLine(), -sf + 0.8125f, null);
            }
            m.pop();
            grip(m, v, p, -1.75f, 0.5f, 3.5f, -18f, 2f, true);
            trigger(m, v, -1.75f, -3.75f, -1.25f);
            stock(m, v, 1.25f, -1f, 0.75f);
            return;
        }
        // Revolver or single-shot frame: the barrel screws into its front at z = -3.5.
        boolean cylinder = v.has("F");
        if (cylinder) {
            model(m, "revolver_lower", 0, 0, null);
            // The top strap, the front of the window and the ejector rod are hinged with the barrel on a top-break.
            m.push();
            breakTurn(m, v, p);
            model(m, "revolver_top", 0, 0, null);
            m.pop();
            cylinder(m, v, p, -0.5f, -3.0f, -0.25f, 1.0f, 0.6f);
            float[] carry = handgunSupport(v, p);
            // The rounds still in the hand: the handful taken from the pouch, one fewer once each has gone in.
            int inHand = p.grab() >= 0.5f && p.grab() < 1.5f || p.feed() >= 0f ? Math.round(p.feedOf() - p.fed() - (p.feed() > 0.5f ? 1 : 0)) : 0;
            for (int i = 0; carry != null && i < Math.min(inHand, 4); i++)
                modelAt(m.colour(0xFFD9A441), "round_in_hand", carry[1] + 0.45f * i, carry[2] + (i == 0 ? 0f : 0.25f), carry[3], null);
            model(m.part(v, "R"), "ejector_rod", 0, -3.5f, null, "length", Math.min(v.len(), 3f)); // ejector rod
        } else {
            model(m, "receiver_block", 0, 0, null, "width", 0.75f, "bottom", 1.75f, "top", 1.0f, "front", 3.5f, "back", 1.25f);
        }
        // The hammer: cocked back while the action works, down on the shot.
        // A self-loading or automatic action has no hammer trait, so none is drawn.
        if (!v.selfLoading()) {
            m.part(v, v.has("K") ? "K" : "R");
            m.push();
            m.turnX(-30f * p.hammer(), 0.5f, 1.25f);
            model(m, "hammer", 0, 0, null);
            m.pop();
        }
        grip(m, v, p, -1.75f, 1.25f, 3.25f, -28f, 1.75f, false);
        trigger(m, v, -1.75f, -2.75f, -0.25f);
        stock(m, v, 1.5f, -1f, 1f);
    }

    /**
     * A pistol grip hung below {@code y} with its back at {@code z}, raked by {@code rake} degrees,
     * {@code length} long and {@code depth} front to back. A magazine rides inside it when {@code well}.
     */
    private static void grip(GunMesh m, GunView v, GunMotion.Parts p, float y, float z, float length, float rake,
                             float depth, boolean well) {
        String shape = v.has("G") ? v.variant("G") : "pistol_grip";
        boolean straight = shape.equals("straight");
        m.push();
        m.turnX(straight ? 0f : rake, y, z); // a straight grip hangs plumb
        m.part(v, v.has("G") ? "G" : "R");
        float f = z - depth;
        // Runs up into the frame: the rake swings the grip's front edge down, which would leave a wedge of daylight.
        model(m, "grip_block", y, z, null, "length", length, "depth", depth);
        if (v.has("Gw")) {
            // The wrap: a sleeve over the hand's part of the grip, in its own material.
            m.part(v, "Gw");
            model(m, "grip_wrap", y, z, null, "length", length, "depth", depth);
            m.part(v, "G");
        } // without a wrap the grip block's painted sides carry the checkering
        GunSpec.draw(m, v, shape, "pistol_grip", java.util.Map.of("y", y, "length", length, "f", f, "z", z));
        if (m.patched)
            model(m.colour(TAPE), "patch_tape", y, z, null);
        if (well && (v.boxMagazine() || p.magDrop() > 0) && !p.magOut()) {
            float ext = v.magLength();
            m.push();
            m.move(0, -p.magDrop() * 4.5f, 0);
            m.colour(magColour());
            if (v.mag() == MagazineSize.DRUM) {
                m.push();
                m.move(0, y - length - 1.25f, f + depth / 2);
                m.pose.mulPose(Axis.YP.rotationDegrees(90));
                model(m, "drum", 0, 0, null, "outer", 1.25f, "half", 0.5f);
                m.pop();
            }
            // The body rides inside the grip, seen as it drops out or where an extended one hangs below.
            model(m, "grip_magazine", y, z, null, "drop", length + ext, "depth", depth);
            m.pop();
        }
        m.pop();
    }

    /** What prototypes are lashed up with, whatever the gun itself is made of. */
    private static final int WIRE = 0xFFD07A55, CLAMP = 0xFFA4AFBF, BRASS = 0xFFC59C4A, TAPE = 0xFFCFC6A0, OFFCUT = 0xFFB28F5B;

    /** A prototype's barrel: wire wound over the middle of it and a hose clamp nearer the muzzle. Drawn with the barrel, so it tips with a break action. */
    private static void patchBarrel(GunMesh m, GunView v) {
        float start = breech(v), len = start - front(v), outer = v.r() + 0.25f;
        if (len < 2f)
            return;
        model(m.colour(WIRE), "patch_wire", 0, start - 0.5f, null, "outer", outer, "span", GunView.snap(len * 0.3f, 0.5f));
        model(m.colour(CLAMP), "patch_clamp", 0, start - GunView.snap(len * 0.7f, 0.5f), null, "outer", outer);
    }

    /** A prototype handgun's frame: a brass plate over the receiver, the hinge a bent bracket; a pulse gun's leads hang bare along the side. */
    private static void patchFrame(GunMesh m, GunView v) {
        if (v.type() != GunLayout.Type.HANDGUN)
            return;
        if (v.electric()) {
            model(m.colour(WIRE), "patch_leads", 0, 0, null);
            return;
        }
        model(m.colour(BRASS), "patch_plate", 0, 0, null);
        if (v.action().equals("break"))
            model(m.colour(CLAMP), "patch_bracket", 0, 0, null);
    }

    /** A prototype launcher: its pipe laid on a wood offcut and lashed down, the stock taped. */
    private static void patchLauncher(GunMesh m, GunView v) {
        model(m.colour(OFFCUT), "patch_block", 0, 0, null, "vlen", v.len());
        model(m.colour(WIRE), "patch_lashing", 0, 0, null, "r", v.r(), "vlen", v.len());
        model(m.colour(TAPE), "patch_stock", 0, 0, null);
    }

    /** Magazines are drawn in blued steel: the gun knows the magazine's size, not its material. */
    private static int magColour() {
        return 0xFF5A5E66;
    }

    /** The guard and blade under {@code y}, from {@code z0} (front) to {@code z1}. */
    private static void trigger(GunMesh m, GunView v, float y, float z0, float z1) {
        m.part(v, v.has("T") ? "T" : "R");
        model(m, "trigger_guard", y, z0 + Math.max(0f, (z1 - z0 - 3f) / 2), null, "length", z1 - z0); // the 3 px loop centred on the blade
        float tz = z0 + (z1 - z0) * 0.5f;
        m.push();
        m.turnX(-12f, y, tz);
        model(m, "trigger_blade", y, tz, null);
        m.pop();
    }

    /** A revolving cylinder on axis (0, y) from z0 to z1; it swings out to the left to load. */
    private static void cylinder(GunMesh m, GunView v, GunMotion.Parts p, float y, float z0, float z1, float r,
                                 float mouth) {
        m.push();
        m.part(v, "F");
        m.move(-1.25f * p.cylinderOut(), 0, 0);
        m.turnZ(p.cylinderTurn(), 0, y);
        model(m, "cylinder_drum", y, z1, null, "outer", r, "length", z1 - z0);
        for (int i = 0; i < 6; i++) {
            m.push();
            m.turnZ(i * 60f, 0, y);
            modelAt(m, "chamber_mouth", 0, y + r * mouth, z0 - 0.0625f, null);
            // A round standing in the chamber, seen from the open side: the ones already in, and the one just pushed home.
            if ((p.cylinderOut() > 0 || p.breakOpen() > 0) && p.feedOf() > 0 && i < v.rounds() + p.fed() + (p.feed() > 0.5f ? 1 : 0))
                modelAt(m.colour(0xFFD9A441), "round_in_chamber", 0, y + r * mouth, z1, null);
            m.pop();
        }
        m.pop();
    }

    /** The receiver block; with a cylinder it is a frame round the cylinder's open window, so the cylinder sits in a cut-out. */
    private static void body(GunMesh m, GunView v, float hw, float lo, float hi, float z0, float back) {
        if (windowed(v)) {
            float[] w = seatWindow(v);
            framed(m, hw, lo, hi, z0, back, w[0], w[1], w[2], w[3]);
            return;
        }
        if (v.electric() && v.has("s") && v.variant("s").equals("flywheel")) {
            // A slot through the top for the disc: the receiver in two halves along the seat, the disc turning between them.
            float[] z = seatZ(v);
            model(m, "flywheel_receiver", 0, 0, null, "hw", hw, "lo", lo, "hi", hi, "z0", z0, "back", back, "za", z[0], "zb", z[1]);
            return;
        }
        if (!v.has("F")) {
            model(m, "receiver_block", 0, 0, null, "width", hw, "bottom", -lo, "top", hi, "front", -z0, "back", back);
            return;
        }
        // A margin keeps the frame's faces off the cylinder's, which would z-fight.
        float g = 0.125f;
        framed(m, hw, lo, hi, z0, back, CYL_Z0 - g, CYL_Z1 + g, CYL_Y - CYL_R - g, CYL_Y + CYL_R + g);
    }

    /** A receiver block with a window cut through its width (z wz0 to wz1, y wy0 to wy1): a frame of four boxes. */
    private static void framed(GunMesh m, float hw, float lo, float hi, float z0, float back, float wz0, float wz1, float wy0, float wy1) {
        model(m, "framed_receiver", 0, 0, null, "hw", hw, "lo", lo, "hi", hi, "z0", z0, "back", back, "wz0", wz0, "wz1", wz1, "wy0", wy0, "wy1", wy1);
    }

    private static void longGun(GunMesh m, GunView v, GunMotion.Parts p) {
        // The receiver hangs a pixel below the barrel: three pixels tall, room for its painted flank.
        float hw = v.halfWidth(), lo = -2f, hi = v.top(), back = v.back();
        if (v.slide())
            hi = 1f; // the carrier cover rides above
        int receiver = v.colour("R");
        m.part(v, "R");
        body(m, v, hw, lo, hi, -0.5f, back);
        if (!v.has("F") && !v.electric())
            model(m, "ejection_port", 0, 0.75f, null, "width", hw, "down", 0.25f, "up", 0.5f, "length", 2f); // ejection port

        // Furniture: the forend under the barrel is in the stock's material.
        String furniture = v.has("i") ? "i" : v.has("G") ? "G" : "R";
        float under = barrelsBottom(v);
        float fe = GunView.snap(Math.min(Math.max(v.len() * 0.55f + 1f, 3f), 10f), 0.25f);
        if (v.action().equals("pump")) {
            m.push();
            m.move(0, 0, p.pump() * FOREND_TRAVEL);
            m.part(v, "K");
            model(m, "pump_forend", under, 0, null, "front", fe, "end", -GunView.snap(fe * 0.4f, 0.25f));
            m.pop();
            model(m.part(v, "R"), "action_bar", under, 0, null, "rearLen", GunView.snap(fe * 0.4f, 0.25f)); // action bar
        } else {
            // The forend hangs on the barrels, so it tips with them on a break action.
            m.push();
            breakTurn(m, v, p);
            // A pulse gun's pump charge works the forend back and forth.
            m.move(0, 0, v.electric() ? p.pump() * FOREND_TRAVEL : 0f);
            model(m.part(v, furniture), "forend", under, 0, null, "front", fe);
            m.pop();
        }

        stock(m, v, back, lo, hi);
        foregrip(m, v, under - 0.75f, -fe * 0.75f);

        action(m, v, p, hw, hi, back);
        grip(m, v, p, lo, back - 0.75f, 3.25f, -15f, 1.75f, false);
        trigger(m, v, lo, back * 0.45f, back * 0.45f + 2.25f);
        feed(m, v, p, lo, 0.25f, 2f);
    }

    /** The foregrip, if the gun has one: hung from the forend's underside at {@code y}, at {@code z}, by its variant. */
    private static void foregrip(GunMesh m, GunView v, float y, float z) {
        if (!v.has("W") || !v.longGun())
            return;
        m.part(v, "W");
        GunSpec.draw(m, v, v.variant("W"), "vertical_grip", java.util.Map.of("y", y, "z", z));
    }

    /** The stock part, if the gun has one: fixed (furniture), skeleton (bare rods) or folding (a hinged tube), from {@code back} behind the receiver. */
    private static void stock(GunMesh m, GunView v, float back, float lo, float hi) {
        if (!v.has("i"))
            return;
        m.part(v, "i");
        // A raked grip is the wrist (the stock starts right behind it); a straight grip leaves the stock its own.
        boolean gripIsWrist = v.longGun() && v.has("G") && !v.variant("G").equals("straight");
        GunSpec.draw(m, v, v.variant("i"), "fixed", java.util.Map.of("back", back, "lo", lo, "hi", hi, "wrist", gripIsWrist ? 1f : 0f, "iw", v.has("iw") ? 1f : 0f));
    }

    private static void machineGun(GunMesh m, GunView v, GunMotion.Parts p) {
        int receiver = v.colour("R");
        float hw = v.halfWidth(), back = v.back();
        m.part(v, "R");
        body(m, v, hw, -1.25f, 1.5f, -1f, back);
        if (!v.has("F") && !v.electric())
            model(m, "ejection_port", 0, 0.5f, null, "width", hw, "down", 0.5f, "up", 0.5f, "length", 3f);
        // Top cover, hinged at the back; it lifts to lay a belt.
        m.push();
        m.turnX(-55f * p.cover(), 1.5f, 6f);
        model(m, "top_cover", 0, 0, null, "width", hw);
        m.pop();
        stock(m, v, back, -1.25f, 1.5f);
        // Ventilated handguard round the barrel's root.
        float under = barrelsBottom(v);
        float fe = GunView.snap(Math.min(Math.max(v.len() * 0.5f, 3f), 9f), 0.25f);
        model(m.part(v, v.has("G") ? "G" : "R"), "handguard", under, 0, null, "front", fe, "up", 0.875f - under);
        foregrip(m, v, under - 0.5f, -fe * 0.75f);

        action(m, v, p, hw, 1.5f, back);
        grip(m, v, p, -1.25f, back - 0.75f, 3.25f, -15f, 1.75f, false);
        trigger(m, v, -1.25f, back - 4.5f, back - 2.5f);
        feed(m, v, p, -1.25f, 1f, 3f);
    }

    /** The action's visible bits on a long gun: a bolt handle, a lever loop, a charging handle, a top lever. */
    private static void action(GunMesh m, GunView v, GunMotion.Parts p, float hw, float hi, float back) {
        m.part(v, v.has("A") ? "A" : "K");
        java.util.Map<String, Float> env = new java.util.HashMap<>();
        env.put("hw", hw);
        env.put("hi", hi);
        env.put("back", back);
        env.put("machine", v.type() == GunLayout.Type.MACHINE_GUN ? 1f : 0f);
        env.put("hasA", v.has("A") ? 1f : 0f);
        env.put("boltBack", p.boltBack());
        env.put("boltLift", p.boltLift());
        env.put("lever", p.lever());
        env.put("slide", p.slide());
        // A bolt lifts a quarter turn about the bore then draws back; a lever swings its loop; a break action has its top lever; a self-loader's slide works.
        GunSpec.draw(m, v, v.action(), null, env);
    }

    /** What feeds the gun below or beside the receiver: a box magazine, a fixed box, a belt and its can. */
    private static void feed(GunMesh m, GunView v, GunMotion.Parts p, float lo, float z0, float z1) {
        if (v.has("b")) {
            model(m.part(v, "b"), "feed_box", lo, z0, null, "length", z1 + 0.5f - z0);
            return;
        }
        if (v.has("Y") || v.mag() == MagazineSize.BELT) {
            float hw = v.halfWidth();
            if (v.has("Y"))
                m.part(v, "Y");
            else
                m.colour(magColour());
            model(m, "belt_can", lo, z0, null, "width", hw, "length", z1 + 1f - z0, "run", z1 - z0);
            return;
        }
        if (v.has("F")) {
            cylinder(m, v, p, CYL_Y, CYL_Z0, CYL_Z1, CYL_R, 0.55f);
            return;
        }
        if (!(v.boxMagazine() || p.magDrop() > 0) || p.magOut())
            return;
        float len = v.magLength();
        m.push();
        m.turnX(10f, lo, (z0 + z1) / 2);
        m.move(0, -p.magDrop() * 5f, 0);
        m.colour(magColour());
        if (v.mag() == MagazineSize.DRUM) {
            m.push();
            m.move(0, lo - 2f, (z0 + z1) / 2);
            m.pose.mulPose(Axis.YP.rotationDegrees(90));
            model(m, "drum", 0, 0, null, "outer", 1.5f, "half", 0.75f);
            m.pop();
            model(m, "drum_neck", lo, z0, null, "depth", z1 - z0);
        } else
            model(m, "magazine", lo, z0, null, "drop", len, "depth", z1 - z0);
        m.pop();
    }

    // --- along the barrel ----------------------------------------------------------------------------

    /** Where the barrel starts: inside a pistol slide, at a revolver frame's front, inside a long gun's receiver. */
    private static float breech(GunView v) {
        if (v.type() == GunLayout.Type.HANDGUN)
            return v.openFrame() ? -3.5f : 0f;
        return -0.5f;
    }

    /** The barrel's front face. */
    private static float front(GunView v) {
        return breech(v) - (v.type() == GunLayout.Type.HANDGUN && v.openFrame() ? v.len() : v.type() == GunLayout.Type.HANDGUN
                ? Math.max(v.len(), v.slideFront()) : v.len());
    }

    /** Lowest point of the barrel or barrels. */
    /** How far a pumped forend slides back, pixels. */
    static final float FOREND_TRAVEL = 3f;

    // --- where the hands go ----------------------------------------------------------------------------

    /** 0 to 1, smoothed: how far a hand has reached for a part that has moved by {@code x} of its travel. */
    private static float reach(float x) {
        float t = Math.max(0f, Math.min(1f, x * 3f));
        return t * t * (3 - 2 * t);
    }

    /** A point (y, z) turned {@code deg} about X around (py, pz), as {@link GunMesh#turnX} turns the parts. */
    private static float[] turned(float y, float z, float py, float pz, float deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        float dy = y - py, dz = z - pz;
        return new float[]{(float) (py + dy * c - dz * s), (float) (pz + dy * s + dz * c)};
    }

    private static float smooth(float x) {
        float t = Math.max(0f, Math.min(1f, x));
        return t * t * (3 - 2 * t);
    }

    private static float[] lerp3(float[] a, float[] b, float w) {
        return new float[]{a[0] + (b[0] - a[0]) * w, a[1] + (b[1] - a[1]) * w, a[2] + (b[2] - a[2]) * w};
    }

    private static float[] between(float[] from, float w, float x, float y, float z) {
        return new float[]{from[0] + (x - from[0]) * w, from[1] + (y - from[1]) * w, from[2] + (z - from[2]) * w};
    }

    /**
     * Where the shooting hand leaves the grip to work the action, in gun space: weight 0 to 1, then x, y, z; null when it stays on the grip.
     * A bolt rifle's hand follows the bolt knob up and back, a lever gun's the lever loop.
     */
    static float[] shootTarget(GunView v, GunMotion.Parts p) {
        if (!v.longGun())
            return null;
        switch (v.action()) {
            case "bolt" -> {
                float w = reach(Math.max(p.boltLift(), p.boltBack()));
                if (w <= 0f)
                    return null;
                double a = Math.toRadians(-65f * p.boltLift());
                float r = v.halfWidth() + 1f;
                return new float[]{w, (float) (r * Math.cos(a)), (float) (r * Math.sin(a)), v.back() - 1.4f + p.boltBack() * 2.5f};
            }
            case "lever" -> {
                float w = reach(p.lever());
                if (w <= 0f)
                    return null;
                float z0 = v.back() * 0.45f;
                float[] at = turned(-2.4f, z0 + 1.5f, -1f, z0, 45f * p.lever());
                return new float[]{w, 0f, at[0], at[1]};
            }
            default -> {
                return null;
            }
        }
    }

    /**
     * How the support arm is turned from its usual pose, degrees (yaw, pitch, roll; pitch positive brings the forearm up from below,
     * negative down from above): a core breech vent swings it up over the barrels, down onto them, away, round to underneath, and up with the forend.
     */
    static float[] supportTurn(GunView v, GunMotion.Parts p) {
        float t = p.vent();
        if (t < 0f || v.type() != GunLayout.Type.LONG_GUN)
            return new float[3];
        float pitch, roll = 0f;
        if (t < 0.14f)
            pitch = -75f * smooth(t / 0.14f);
        else if (t < 0.19f)
            pitch = -75f + 55f * ((t - 0.14f) / 0.05f) * ((t - 0.14f) / 0.05f);
        else if (t < 0.26f)
            pitch = -20f;
        else if (t < 0.4f)
            pitch = -20f - 55f * smooth((t - 0.26f) / 0.14f);
        else if (t < 0.55f) {
            float k = smooth((t - 0.4f) / 0.15f);
            pitch = -75f + 100f * k;
            roll = 35f * k;
        } else if (t < 0.72f) {
            float k = (t - 0.55f) / 0.17f;
            pitch = 25f + 20f * k;
            roll = 35f;
        } else {
            float k = smooth((t - 0.72f) / 0.23f);
            pitch = 45f * (1 - k);
            roll = 35f * (1 - k);
        }
        return new float[]{0f, pitch, roll};
    }

    /** Where the free hand waits, off the gun, before it comes in to work a handgun's reload (gun space). */
    static final float[] HAND_WAITS_AT = {-40f, -16f, 0f};

    /**
     * The free hand on a one-handed gun, in gun space: weight 0 to 1 for how far it has come in from {@link #HAND_WAITS_AT}, then x, y, z.
     * Null when nothing is being worked. A revolver's hand takes the cylinder out to the left or pushes a top-break's barrel down; a pistol's
     * takes the magazine from the grip's foot and seats the fresh one.
     */
    static float[] handgunSupport(GunView v, GunMotion.Parts p) {
        if (v.type() != GunLayout.Type.HANDGUN)
            return null;
        float w = 0f;
        float[] at = null;
        if (p.fan() >= 0f) {
            // Fanning: the hand comes down on the hammer and lifts off again every cycle, and leaves when the shooting stops.
            float f = p.fan(), c = f % 1f;
            float[] hit = {0f, 1.8f, 0.2f}, up = {-5f, 5.5f, -0.6f};
            // Held up, wound up a touch, then struck in a frame or two (the in-betweens skipped), held on the hammer a beat, and lifted off.
            float[] wind = {up[0] - 1f, up[1] + 1.5f, up[2] + 0.5f};
            float[] now = c < 0.25f ? lerp3(up, wind, smooth(c / 0.25f)) : c < 0.3f ? lerp3(wind, hit, (c - 0.25f) / 0.05f)
                    : c < 0.5f ? new float[]{hit[0], hit[1] - 0.3f * smooth((c - 0.3f) / 0.05f), hit[2] - 0.3f * smooth((c - 0.3f) / 0.05f)}
                    : lerp3(hit, up, smooth((c - 0.5f) / 0.5f));
            return new float[]{f < 1f ? 1f : 1f - smooth((f - 1f) / 2f), now[0], now[1], now[2]};
        }
        // A top-break's barrel is pushed down by this hand (at the start, and again to shut it).
        float[] tip = null;
        if (v.openFrame() && p.breakOpen() > 0) {
            float[] h = breakHinge(v);
            float[] t = turned(0.8f, -3.5f - Math.min(v.len(), 3f), h[0], h[1], -30f * p.breakOpen());
            tip = new float[]{0f, t[0], t[1]};
        }
        if (v.openFrame() && v.has("F") && (p.cylinderOut() > 0 || tip != null)) {
            // The cylinder is out: the hand waits (on the barrel if it is a top-break, else at its pouch), then a round at a time takes one
            // from the pouch to the open chamber, pushes it in from behind, and goes back; the first round starts and the last ends on the barrel.
            float[] pouch = {-12f, -6f, 1.5f};
            w = reach(Math.max(p.cylinderOut(), p.breakOpen()));
            at = tip != null ? tip : pouch;
            if (p.grab() >= 0f || p.feed() >= 0f) {
                float cx = -1.25f * p.cylinderOut() - 0.3f;
                // The handful is held just clear of the cylinder (above a top-break's open frame, behind a swing-out's rear face), and each round is
                // pushed in from there.
                float[] hold = tip != null ? new float[]{cx, 5f, -1.6f} : new float[]{cx, 1.6f, 3.2f};
                float[] seat = tip != null ? new float[]{cx, 0.9f, -1.6f} : new float[]{cx, 0.1f, -0.2f};
                if (p.grab() >= 0f && p.grab() < 1f) {
                    // Over to the pouch (from the barrel it has just pushed open), a beat to take up every round, back to the cylinder.
                    float g = p.grab();
                    at = g < 0.4f ? lerp3(at, pouch, smooth(g / 0.4f)) : g < 0.6f ? pouch : lerp3(pouch, hold, smooth((g - 0.6f) / 0.4f));
                } else if (p.feed() >= 0f) {
                    float f = p.feed();
                    // Pushed in hard, held a beat, drawn back; the next round is already in the hand.
                    at = f < 0.45f ? lerp3(hold, seat, (f / 0.45f) * (f / 0.45f)) : f < 0.6f ? seat : lerp3(seat, hold, smooth((f - 0.6f) / 0.4f));
                } else if (p.grab() >= 1f) {
                    at = lerp3(hold, tip != null ? tip : pouch, smooth(p.grab() - 1f));
                }
                w = 1f;
            }
        } else if (tip != null) {
            at = tip;
            w = reach(p.breakOpen());
        }
        if (!v.openFrame() && p.magDrop() > 0) {
            w = reach(p.magDrop());
            at = new float[]{0f, -5.5f - p.magDrop() * 4.5f, 0.2f};
        }
        return at == null || w <= 0.01f ? null : new float[]{w, at[0], at[1], at[2]};
    }

    /**
     * Where the support hand is on a long gun, in gun space (x, y, z): on the forend, riding it back on a pump and down on a break action,
     * or off at the cylinder, the belt cover or the magazine while those work.
     */
    static float[] supportTarget(GunView v, GunMotion.Parts p) {
        float[] f = forend(v);
        float y = f[0], z = f[1];
        if (v.type() == GunLayout.Type.LONG_GUN)
            z += p.pump() * FOREND_TRAVEL;
        if (p.breakOpen() > 0 && v.type() == GunLayout.Type.LONG_GUN) { // a break action, or a core breech venting
            float[] h = breakHinge(v);
            float[] at = turned(y, z, h[0], h[1], -(v.openFrame() ? 30f : 38f) * p.breakOpen());
            y = at[0];
            z = at[1];
        }
        float[] out = {0f, y, z};
        if (p.vent() >= 0f && v.type() == GunLayout.Type.LONG_GUN) {
            // A core breech vent: up over the barrels, down on them, off again, under to the forend, and up with it.
            float[] h = breakHinge(v);
            float zm = -v.len() * 0.5f, top = v.r() + 0.25f, ang = -38f * p.breakOpen();
            float[] on = turned(top, zm, h[0], h[1], ang);
            float[] closedFore = forend(v);
            float t = p.vent();
            float[] above = {0f, top + 3f, zm};
            if (t < 0.14f)
                out = lerp3(new float[]{0f, closedFore[0], closedFore[1]}, above, smooth(t / 0.14f));
            else if (t < 0.19f) {
                float w = (t - 0.14f) / 0.05f;
                out = lerp3(above, new float[]{0f, top, zm}, w * w);
            } else if (t < 0.26f)
                out = new float[]{0f, on[0], on[1]};
            else if (t < 0.4f)
                out = lerp3(new float[]{0f, on[0], on[1]}, above, smooth((t - 0.26f) / 0.14f));
            else if (t < 0.55f)
                out = lerp3(above, new float[]{0f, y, z}, smooth((t - 0.4f) / 0.15f));
        } else if (v.has("F") && p.cylinderOut() > 0)
            out = between(out, reach(p.cylinderOut()), -1.25f * p.cylinderOut() - 0.5f, CYL_Y, (CYL_Z0 + CYL_Z1) / 2f);
        if (v.type() == GunLayout.Type.MACHINE_GUN && p.cover() > 0) {
            float[] at = turned(1.75f, 0.5f, 1.5f, 6f, -55f * p.cover());
            out = between(out, reach(p.cover()), 0f, at[0] + 1f, at[1]);
        }
        if (p.magDrop() > 0 && !v.has("F") && !v.has("Y") && !v.has("b") && v.mag() != MagazineSize.BELT)
            out = between(out, reach(p.magDrop()), 0f, recvY(v)[0] - v.magLength() * 0.5f - p.magDrop() * 5f,
                    v.type() == GunLayout.Type.MACHINE_GUN ? 2f : 1.125f);
        return out;
    }

    /** Where the support hand takes a long gun: under the barrels, midway along the forend (y, z). */
    static float[] forend(GunView v) {
        float fe = GunView.snap(Math.min(Math.max(v.len() * 0.55f + 1f, 3f), 10f), 0.25f);
        return new float[]{barrelsBottom(v) - 0.5f, -fe * 0.6f};
    }

    static float barrelsBottom(GunView v) {
        return v.has("D") ? -v.r() - 2 * v.r2() : -v.r();
    }

    /** The model file {@code name} drawn at these measures, its origin at (0, oy, oz), in the mesh's current role. */
    private static void model(GunMesh m, String name, float oy, float oz, Tile tile, Object... measures) {
        modelAt(m, name, 0, oy, oz, tile, measures);
    }

    /** As {@link #model} with the origin moved across as well. */
    private static void modelAt(GunMesh m, String name, float ox, float oy, float oz, Tile tile, Object... measures) {
        java.util.Map<String, Float> map = new java.util.HashMap<>();
        for (int i = 0; i < measures.length; i += 2)
            map.put((String) measures[i], ((Number) measures[i + 1]).floatValue());
        GunModelFile.draw(m, name, map, ox, oy, oz, tile);
    }

    private static void barrels(GunMesh m, GunView v) {
        float start = breech(v), end = front(v), r = v.r(), len = start - end;
        m.part(v, "B");
        model(m, "barrel", 0, start, null, "length", len, "outer", r, "bore", v.bore());
        if (v.has("D")) {
            float y = -r - v.r2(), len2 = Math.max(v.len2(), 1f);
            m.part(v, "D");
            model(m, "barrel", y, start, null, "length", len2, "outer", v.r2(), "bore", Math.max(0.125f, v.r2() - 0.25f));
        }
        // Iron sights: a front sight that ends on the line of sight, so it stands level in the rear notch when aimed.
        if (v.longGun() && v.ironSights())
            model(m.part(v, "B"), "front_sight_post", 0, start, null, "length", len, "outer", r, "height", v.sightLine() - r);
        if (v.openFrame() && v.ironSights())
            model(m.part(v, "B"), "front_sight_blade", 0, start, null, "length", len, "outer", r, "height", v.sightLine() - r);
        if (v.has("H"))
            model(m.part(v, "H"), "sleeve", 0, start, Tile.JACKET_SIDE, "length", Math.max(1f, len * 0.7f), "outer", r + 0.25f);
        if (v.has("Z")) {
            float stop = start - Math.min(len - 0.5f, 6f);
            m.part(v, "Z");
            model(m, "rings", 0, start - 0.25f, null, "outer", r + 0.25f, "span", start - 0.25f - stop);
        }
        if (v.has("J"))
            model(m.part(v, "J"), "sleeve", 0, start - len * 0.3f, Tile.PANEL, "length", len * 0.35f, "outer", r + 0.25f);
        if (v.has("k")) {
            // The heat sink: a finned block clamped under the barrel.
            float span = Math.min(len - 0.5f, 5f) - 0.5f;
            m.part(v, "k");
            model(m, "heat_sink", 0, start - 0.5f, null, "outer", r, "span", Math.max(span, 0.75f));
        }
        if (v.has("Q"))
            model(m.part(v, "Q"), "sleeve", 0, end + Math.min(2.5f, len * 0.4f), null, "length", Math.min(2.5f, len * 0.4f), "outer", r + 0.25f);
        if (v.has("P")) {
            float f = v.variant("P").isEmpty() ? 0.5f : Integer.parseInt(v.variant("P")) / 100f;
            float z = GunView.snap(start - len * f, 0.25f);
            model(m.part(v, "P"), "sleeve", 0, z + 0.375f, Tile.KNURL, "length", 0.75f, "outer", r + 0.25f);
        }
        if (v.has("V")) {
            int count = Math.min(3, (int) Math.ceil((len - 1f) / 0.75f - 1e-4f));
            if (count > 0)
                model(m.part(v, "V"), "vent", 0, end + 0.375f, null, "outer", r, "span", 0.75f * count);
        }
    }

    /** Devices on the muzzle, front to front: a brake, then a can; the bore's mouth on the last. */
    private static void muzzle(GunMesh m, GunView v) {
        float z = front(v), r = v.r(), b = v.bore();
        if (v.has("N")) {
            model(m.part(v, "N"), "muzzle_brake", 0, z, null, "outer", r + 0.125f, "bore", b);
            z -= 1.5f;
        }
        if (v.has("M"))
            model(m.part(v, "M"), "suppressor", 0, z, null, "outer", Math.max(0.875f, r + 0.375f), "bore", b);
    }

    /** Hung under the barrel: a tube magazine, a counterweight, a bipod, a bayonet. */
    private static void underBarrel(GunMesh m, GunView v) {
        float start = breech(v), end = front(v), len = start - end, under = barrelsBottom(v);
        float y = under - 0.375f;
        if (v.has("E")) {
            float stop = start - Math.max(Math.min(len * 0.85f, len - 0.5f), 2f);
            m.part(v, "E");
            model(m, "tube_magazine", y, start, null, "length", start - stop);
            y -= 0.75f;
        }
        if (v.has("C"))
            model(m.part(v, "C"), "counterweight", y, start, null, "length", len);
        if (v.has("I")) {
            float zc = GunView.snap(end + len * 0.25f, 0.25f);
            m.part(v, "I");
            model(m, "sleeve", 0, zc + 0.25f, Tile.KNURL, "length", 0.5f, "outer", v.r() + 0.125f);
            for (float side : new float[]{-1f, 1f}) {
                m.push();
                m.turnX(8f, under, zc);
                modelAt(m, "bipod_leg", side * 0.25f, under, zc, null);
                m.pop();
            }
        }
        if (v.has("a")) {
            m.part(v, "a");
            model(m, "sleeve", 0, end + 0.75f, Tile.METAL, "length", 0.75f, "outer", v.r() + 0.125f);
            model(m, "bayonet_blade", under, start, null, "length", len);
            m.push();
            m.turnX(-25f, under - 0.25f, end - 5.5f);
            model(m, "bayonet_tip", under, start, null, "length", len);
            m.pop();
        }
    }

    /** The colour an illuminated reticle shines. */
    static int lamp(GunView v) {
        return switch (v.variant("e")) {
            case "ring_reticle" -> 0xFFFFA030;
            case "cross_reticle" -> 0xFF40FF60;
            default -> 0xFFFF3030;
        };
    }

    /** An optic on the top, or a lit dot on it. */
    private static void sight(GunMesh m, GunView v) {
        if (!v.has("S"))
            return;
        float top = v.mount();
        float z0 = v.opticZ();
        if (v.raisedSights() && !v.ironSights()) {
            float span = v.variant("S").equals("scope") ? v.scopeLength() : 2f;
            m.part(v, "R");
            model(m, "sight_riser", v.top(), z0, null, "height", top - GunView.RISER_CAP - v.top(), "length", span);
            model(m, "sight_riser_cap", top - GunView.RISER_CAP, z0, null, "length", span);
        }
        m.part(v, "S");
        java.util.Map<String, Float> env = new java.util.HashMap<>();
        env.put("top", top);
        env.put("z0", z0);
        env.put("slen", v.scopeLength());
        env.put("axis", v.scopeAxis());
        env.put("line", v.sightLine());
        env.put("size", v.scopeSize());
        env.put("sighted", m.sighted ? 1f : 0f);
        env.put("zc", GunView.snap((breech(v) + front(v)) / 2, 0.25f));
        env.put("under", barrelsBottom(v));
        env.put("hasE", v.has("e") ? 1f : 0f);
        GunSpec.draw(m, v, v.variant("S"), "reflex", env);
    }

    /**
     * Looking through a scope: the lens window (the lens image, {@link GunLens}) fills the eyepiece tube,
     * with the reticle across it; round the tube the world shows at the ordinary field of view. Until the
     * first lens frame is ready the window is dark.
     */
    static void scopeView(GunMesh m, GunView v, float y, int lamp) {
        float h = v.lensHalf(), zl = v.lensZ();
        if (GunLens.ready())
            m.lens(-h, y - h, h, y + h, zl, GunLens.shade());
        else {
            modelAt(m.colour(0xFF121212), "reticle_back", 0, y, zl + 0.03125f, null, "h", h);
        }
        // Fine hairlines on the lens, lit when the scope has an illuminated reticle.
        float zr = zl + 0.09375f + 0.015625f, t = 0.015625f * h / 0.75f;
        if (v.has("e"))
            modelAt(m.colour(lamp), "reticle_lit", 0, y, zr, null, "h", h, "t", t);
        else
            modelAt(m.colour(0xFF101010), "reticle_dark", 0, y, zr, null, "h", h, "t", t);
    }

    /** On the sides: a selector, a hydraulic buffer. */
    private static void sides(GunMesh m, GunView v) {
        float hw = v.halfWidth();
        float at = switch (v.type()) {
            case HANDGUN -> -0.5f;
            case LONG_GUN -> 3.5f;
            case MACHINE_GUN -> 6.5f;
        };
        float base = v.type() == GunLayout.Type.HANDGUN ? -1.25f : -0.5f;
        if (v.has("L"))
            model(m.part(v, "L"), "selector", base, at, null, "width", hw);
        if (v.has("d"))
            model(m.part(v, "d"), "buffer", base, at, null, "width", hw);
    }

    static int darken(int argb) {
        int r = (argb >> 16 & 0xFF) * 6 / 10, g = (argb >> 8 & 0xFF) * 6 / 10, b = (argb & 0xFF) * 6 / 10;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
