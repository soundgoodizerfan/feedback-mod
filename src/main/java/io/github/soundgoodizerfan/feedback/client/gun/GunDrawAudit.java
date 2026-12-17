// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.util.Map;
import java.util.TreeMap;

import net.minecraft.world.item.ItemStack;

/**
 * Dev audit, called by {@code client/bench/GearInvariantAudit}: reads a gun stack through the real path ({@link GunView#of}) and answers one line, a
 * hash of everything {@link GunDraw} is given (roles, colours, variants, surfaces, woods, glow, magazine, optic). The drawing is a function of the
 * view alone, and {@code GunSheetDump} covers the drawing, so together a change that moves no pixel of any gun leaves every line as it was. It builds
 * no mesh, so it runs in the dedicated-server boot the audit uses.
 */
public final class GunDrawAudit {

    private GunDrawAudit() {
    }

    /** {@code GUNDRAW <label> hash=H view=...} for {@code stack} read cold and without a world, or an error line when it will not read. */
    public static String line(String label, ItemStack stack, java.util.Map<net.minecraft.resources.ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> mats) {
        try {
            GunView v = GunView.of(stack, null, 0f, mats, false);
            StringBuilder b = new StringBuilder();
            b.append(v.type()).append(" action=").append(v.action()).append(" slide=").append(v.slide()).append(" len=").append(v.len()).append(" r=").append(v.r())
                    .append(" bore=").append(v.bore()).append(" len2=").append(v.len2()).append(" r2=").append(v.r2()).append(" glow=").append(v.glow())
                    .append(" mag=").append(v.mag()).append(" rounds=").append(v.rounds()).append(" electric=").append(v.electric()).append(" pulse=").append(v.pulse())
                    .append(" cell=").append(v.cell()).append(" optic=").append(v.optic());
            b.append(" colours=").append(new TreeMap<>(v.colours())).append(" variants=").append(new TreeMap<>(v.variants()))
                    .append(" surfaces=").append(new TreeMap<>(v.surfaces())).append(" woods=").append(new TreeMap<>(v.woods()));
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return "GUNDRAW " + label + " hash=" + Long.toHexString(crc.getValue()) + " roles=" + String.join("", new TreeMap<>(v.colours()).keySet());
        } catch (RuntimeException e) {
            return "GUNDRAW " + label + " error=" + e;
        }
    }
}
