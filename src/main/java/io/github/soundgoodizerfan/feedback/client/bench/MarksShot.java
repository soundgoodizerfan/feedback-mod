// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.gun.GunPreview;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Dev tool aid for calibrating the blueprint board's marks ({@code scripts/devtool.sh marks type=<id> [parts=all|a,b] [yaw=..] [pitch=..]}): a type's starter design drawn the way the
 * board draws a MODEL plan, with a cross and the socket's name on each mark and the model's axes from its origin, so a picture shows whether a mark sits
 * on its part. Reads the same marks the board does (including {@code run/blueprint_marks.json}).
 */
public final class MarksShot extends Screen {

    private final ExplodedPlan plan;
    private final float yaw, pitch;

    private MarksShot(ExplodedPlan plan, float yaw, float pitch) {
        super(Component.literal("marks"));
        this.plan = plan;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    /** The screen for a type's starter design with the optional {@code parts} added, or a reason it cannot be drawn. {@code yaw} and {@code pitch} NaN take the plan's own turn. */
    public static Screen of(String typeId, String parts, float yaw, float pitch) {
        GearData data = GearData.known();
        ResourceLocation id = ResourceLocation.parse(typeId.contains(":") ? typeId : "feedback:" + typeId);
        GearType type = data.types().get(id);
        if (type == null)
            throw new IllegalStateException("no modular type " + id);
        // The starter design plus every optional part that still bakes with it, so each mark has a part to sit on.
        java.util.Set<String> extras = new java.util.LinkedHashSet<>();
        var mats = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        Optional<GearBuild> design = PanelAudit.draw(id, type, ToolDesigns.counts(type, extras), data, mats);
        // parts: "all" (as many as bake together), a comma list, or none (the starter design).
        java.util.List<String> wanted = parts.equals("all") ? ToolDesigns.optionals(type) : parts.isEmpty() ? java.util.List.of() : java.util.List.of(parts.split(","));
        for (String o : wanted) {
            extras.add(o);
            Optional<GearBuild> more = PanelAudit.draw(id, type, ToolDesigns.counts(type, extras), data, mats);
            if (more.isPresent())
                design = more;
            else
                extras.remove(o);
        }
        if (design.isEmpty())
            throw new IllegalStateException(id + " has no starter design that bakes");
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.info("marks-info {} sockets={} optionals={} applied={}", id.getPath(), type.sockets().keySet(), ToolDesigns.optionals(type), extras);
        ExplodedPlan plan = ExplodedPlan.of(type, design.get());
        if (plan == null || plan.kind != ExplodedPlan.Kind.MODEL)
            throw new IllegalStateException(id + " has no 3D plan (schematic or flat)");
        return new MarksShot(plan, Float.isNaN(yaw) ? (Float.isNaN(plan.yaw) ? 90f : plan.yaw) : yaw, Float.isNaN(pitch) ? plan.pitch : pitch);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF202428);
        float cx = width / 2f, cy = height / 2f, side = height * 0.8f;
        GunPreview.drawStack(g, plan.stack, cx, cy, side * plan.scale, yaw, pitch, 200f);
        var proj = GunPreview.projector(plan.stack, cx, cy, side * plan.scale, yaw, pitch);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.drawString(font, plan.type + " yaw " + yaw + " pitch " + pitch, 4, 4, 0xFFFFFF);
        if (proj != null) {
            float[] o = proj.apply(new float[]{0, 0, 0});
            int[] colours = {0xFFFF4040, 0xFF40FF40, 0xFF4080FF};
            for (int a = 0; a < 3; a++) {
                float[] unit = {a == 0 ? 1 : 0, a == 1 ? 1 : 0, a == 2 ? 1 : 0};
                float[] e = proj.apply(unit);
                line(g, o[0], o[1], e[0], e[1], colours[a]);
            }
            int n = 0;
            for (var e : plan.spots.entrySet()) {
                float[] p = proj.apply(e.getValue());
                int x = Math.round(p[0]), y = Math.round(p[1]);
                g.fill(x - 4, y, x + 5, y + 1, 0xFFFFFF00);
                g.fill(x, y - 4, x + 1, y + 5, 0xFFFFFF00);
                g.drawString(font, e.getKey(), x + 5, y - 4 + (n++ % 3) * 9, 0xFFFFFF00);
            }
        }
        g.pose().popPose();
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, int colour) {
        int steps = (int) Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            float t = steps == 0 ? 0 : i / (float) steps;
            int x = Math.round(x0 + (x1 - x0) * t), y = Math.round(y0 + (y1 - y0) * t);
            g.fill(x, y, x + 1, y + 1, colour);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
