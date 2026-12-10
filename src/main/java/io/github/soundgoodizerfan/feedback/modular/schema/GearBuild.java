// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.List;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;

/**
 * One built item in the new modular model: its type and what fills each socket. What {@link GearBake} reads.
 * shortcut: no codec yet; the stack still stores the old {@code ModularDesign}, translated where the new bake is tried. Add one when the stack data moves.
 *
 * @param type    the {@link GearType} id.
 * @param sockets socket name to the parts in it, as many as the socket holds.
 */
public record GearBuild(ResourceLocation type, Map<String, List<Fill>> sockets) {

    /**
     * One part in a socket.
     *
     * @param part      the {@link GearPart} id.
     * @param variant   the variant it was shaped in, by name; empty for a part with none.
     * @param materials material name to the material it was made of; a material left out is its {@code fixed}, else the first one's.
     * @param form      the stock form its first material came as (mail and plate weigh differently in one socket).
     * @param count     how many it is: 1 for a made part, the item count for a part plain stock fills.
     * @param axes      its measured axes; an axis left out reads its variant's nominal, else the axis default.
     * @param built     thickness and mass against the drawing from hand forging; 1 for the drawing.
     * @param flaw      forging flaws.
     */
    public record Fill(ResourceLocation part, String variant, Map<String, ResourceLocation> materials, String form, int count, Map<String, Float> axes,
                       float built, int flaw) {
    }
}
