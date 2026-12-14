// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gun.GunPreview;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Dev tool aid for checking the blueprint board's marks: a design drawn by {@link ExplodedPlan#draw}, the very call the board makes, with a
 * cross and the socket's name on each mark, so a picture shows whether every mark sits on its part. Options (all optional) of
 * {@code scripts/devtool.sh marks type=<id>}: {@code parts=all|a,b} (optional sockets to fit), {@code variants=socket:variant,...},
 * {@code axes=socket.axis:value,...}, {@code seed=N} (a random build: optional sockets, shapes and axis values drawn from the seed), {@code yaw},
 * {@code pitch}. Any design the table can bake is drawn, not only the starter. {@code relic=<id>} in place of {@code type}
 * draws the authored build of that relic, unmarked and in its own materials, a tool also as it is held; it works without the relic's mod.
 */
public final class MarksShot extends Screen {

    private final ExplodedPlan plan;
    private final float yaw, pitch;
    private final GearType type;
    private final GearBuild design;
    /** The socket whose dimension lines are shown ({@code pick=}), or null. */
    private final String pick;
    private final DimLines dims = new DimLines();
    private boolean relic;

    private MarksShot(ExplodedPlan plan, float yaw, float pitch, GearType type, GearBuild design, String pick) {
        super(Component.literal("marks"));
        this.plan = plan;
        this.yaw = yaw;
        this.pitch = pitch;
        this.type = type;
        this.design = design;
        this.pick = pick;
    }

    private static Screen relic(Map<String, String> options) {
        GearData data = GearData.known();
        ResourceLocation id = Feedback.id(options.get("relic"));
        // The relics of absent mods are left out of the table; the dev client alone puts them back, to be drawn.
        var all = new java.util.TreeMap<>(io.github.soundgoodizerfan.feedback.process.ClientMaterials.get());
        io.github.soundgoodizerfan.feedback.process.MaterialTable.skippedRelics().forEach(all::putIfAbsent);
        io.github.soundgoodizerfan.feedback.process.ClientMaterials.set(all);
        if (!all.containsKey(id))
            throw new IllegalStateException("no relic " + id);
        var made = io.github.soundgoodizerfan.feedback.modular.item.RelicBuilds.make(id, all.get(id), data, all);
        GearBuild design = made.build().orElseThrow(() -> new IllegalStateException("relic " + id + " has no build: " + made.problems()));
        GearType type = data.types().get(design.type());
        ExplodedPlan plan = ExplodedPlan.of(type, design);
        if (plan == null)
            throw new IllegalStateException("relic " + id + " draws nothing");
        float yaw = options.containsKey("yaw") ? Float.parseFloat(options.get("yaw")) : Float.isNaN(plan.yaw) ? 90f : plan.yaw;
        MarksShot shot = new MarksShot(plan, yaw, options.containsKey("pitch") ? Float.parseFloat(options.get("pitch")) : plan.pitch, type, design, null);
        shot.relic = true;
        return shot;
    }

    public static Screen of(Map<String, String> options) {
        if (options.containsKey("relic"))
            return relic(options);
        GearData data = GearData.known();
        String typeId = options.get("type");
        ResourceLocation id = ResourceLocation.parse(typeId.contains(":") ? typeId : "feedback:" + typeId);
        GearType type = data.types().get(id);
        if (type == null)
            throw new IllegalStateException("no modular type " + id);
        var mats = io.github.soundgoodizerfan.feedback.process.ClientMaterials.get();
        String parts = options.getOrDefault("parts", "");
        Random random = options.containsKey("seed") ? new Random(Long.parseLong(options.get("seed"))) : null;
        Optional<GearBuild> design = Optional.empty();
        for (int attempt = 0; attempt < (random == null ? 1 : 40) && design.isEmpty(); attempt++) {
            Set<String> extras = new LinkedHashSet<>();
            List<String> wanted = random != null ? ToolDesigns.optionals(type).stream().filter(o -> random.nextBoolean()).toList()
                    : parts.equals("all") ? ToolDesigns.optionals(type) : parts.isEmpty() ? List.of() : List.of(parts.split(","));
            Optional<GearBuild> built = PanelAudit.draw(id, type, ToolDesigns.counts(type, extras), data, mats);
            for (String o : wanted) {
                extras.add(o);
                Optional<GearBuild> more = PanelAudit.draw(id, type, ToolDesigns.counts(type, extras), data, mats);
                if (more.isPresent())
                    built = more;
                else
                    extras.remove(o);
            }
            if (built.isEmpty())
                break;
            GearBuild d = built.get();
            for (String spec : options.getOrDefault("variants", "").isEmpty() ? new String[0] : options.get("variants").split(","))
                d = withVariant(d, type, data, mats, spec.split(":")[0], spec.split(":")[1]);
            if (random != null)
                for (String socket : d.sockets().keySet()) {
                    GearBuild.Fill f = d.fill(socket);
                    GearType.Socket s = type.sockets().get(socket);
                    List<io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.Option> shapes = ToolDesigns.shaped(s) ? ToolDesigns.shapes(s, data) : List.of();
                    if (!shapes.isEmpty())
                        d = withVariant(d, type, data, mats, socket, shapes.get(random.nextInt(shapes.size())).variant().name());
                    GearPart gp = data.parts().get(d.fill(socket).part());
                    if (gp != null)
                        for (var axis : gp.axes().entrySet())
                            if (axis.getValue().max() > axis.getValue().min() && random.nextInt(3) > 0)
                                d = d.with(socket, List.of(d.fill(socket).withAxis(axis.getKey(),
                                        axis.getValue().min() + random.nextFloat() * (axis.getValue().max() - axis.getValue().min()))));
                }
            for (String spec : options.getOrDefault("axes", "").isEmpty() ? new String[0] : options.get("axes").split(",")) {
                String[] k = spec.split(":")[0].split("\\.");
                if (d.fill(k[0]) != null)
                    d = d.with(k[0], List.of(d.fill(k[0]).withAxis(k[1], Float.parseFloat(spec.split(":")[1]))));
            }
            if (!GunPreview.stackOf(d).isEmpty())
                design = Optional.of(d);
        }
        if (design.isEmpty())
            throw new IllegalStateException(id + " has no design that bakes with these options");
        Feedback.LOGGER.info("marks-info {} sockets={} optionals={} design={}", id.getPath(), type.sockets().keySet(), ToolDesigns.optionals(type), design.get().sockets());
        ExplodedPlan plan = ExplodedPlan.of(type, design.get());
        if (plan == null || plan.kind != ExplodedPlan.Kind.MODEL && !options.containsKey("pick"))
            throw new IllegalStateException(id + " has no 3D plan (schematic or flat)");
        float yaw = options.containsKey("yaw") ? Float.parseFloat(options.get("yaw")) : Float.isNaN(plan.yaw) ? 90f : plan.yaw;
        float pitch = options.containsKey("pitch") ? Float.parseFloat(options.get("pitch")) : plan.pitch;
        return new MarksShot(plan, yaw, pitch, type, design.get(), options.get("pick"));
    }

    /** {@code d} with the part of {@code socket} remade in the shape named {@code variant}, in the same material. */
    private static GearBuild withVariant(GearBuild d, GearType type, GearData data, Map<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> mats,
            String socket, String variant) {
        GearBuild.Fill was = d.fill(socket);
        GearType.Socket s = type.sockets().get(socket);
        if (was == null || s == null || !ToolDesigns.shaped(s))
            return d;
        for (var shape : ToolDesigns.shapes(s, data))
            if (shape.variant().name().equals(variant)) {
                var located = ToolDesigns.located(s, shape, GearBake.main(was, data), mats);
                if (located.isPresent())
                    return d.with(socket, List.of(ToolDesigns.part(socket, s, located.get(), shape, 1)));
            }
        return d;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF202428);
        float cx = width / 2f, cy = height / 2f, side = height * 0.8f;
        if (relic) {
            relic(g, cx, cy, side);
            return;
        }
        if (plan.kind == ExplodedPlan.Kind.FLAT) {
            g.pose().pushPose();
            g.pose().translate(cx - side / 2, cy - side / 2, 0);
            g.pose().scale(side / 16f, side / 16f, 1);
            g.renderItem(plan.stack, 0, 0);
            g.pose().popPose();
        } else
            plan.draw(g, cx, cy, side, yaw, pitch);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (pick != null)
            dimensions(g, cx, cy, side);
        if (plan.kind == ExplodedPlan.Kind.FLAT) {
            g.pose().popPose();
            return;
        }
        g.drawString(font, plan.type + " yaw " + yaw + " pitch " + pitch + " drawn " + plan.trace.drawn(), 4, 4, 0xFFFFFF);
        int n = 0;
        for (String socket : plan.sockets) {
            float[] m = plan.markOf(socket);
            if (m == null) {
                g.drawString(font, socket + " (draws nothing)", 4, 16 + n++ * 9, 0xFFFF6060);
                continue;
            }
            int x = Math.round(m[0]), y = Math.round(m[1]);
            g.fill(x - 4, y, x + 5, y + 1, 0xFFFFFF00);
            g.fill(x, y - 4, x + 1, y + 5, 0xFFFFFF00);
            g.drawString(font, socket, x + 5, y - 4 + (n++ % 3) * 9, 0xFFFFFF00);
        }
        g.pose().popPose();
    }

    /** A relic alone: its model, or for a flat tool its icon on the left and the item as a hand holds it on the right. */
    private void relic(GuiGraphics g, float cx, float cy, float side) {
        if (plan.kind != ExplodedPlan.Kind.FLAT) {
            plan.draw(g, cx, cy, side, yaw, pitch);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx - side, cy - side / 2, 0);
        g.pose().scale(side / 16f, side / 16f, 1);
        g.renderItem(plan.stack, 0, 0);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(cx + side / 2, cy, 200);
        g.pose().scale(side * 0.6f, -side * 0.6f, side * 0.6f);
        g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
        g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(plan.stack,
                net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, 0xF000F0,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource(), null, 0);
        g.flush();
        g.pose().popPose();
    }

    /** The picked socket's dimension lines, as the board draws them: the probes need a few frames, so the shot is taken after they settle. */
    private void dimensions(GuiGraphics g, float cx, float cy, float side) {
        GearBuild.Fill fill = design.fill(pick);
        if (fill == null)
            return;
        GearData data = GearData.known();
        var view = GearBake.View.of(fill, data);
        List<Map.Entry<String, io.github.soundgoodizerfan.feedback.modular.schema.GearAxis>> axes = view.axes().entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList();
        dims.update(g, type, plan, pick, axes, (role, axis, v) -> Optional.of(design.with(role, List.of(design.fill(role).withAxis(axis, v)))), null,
                (name, ax) -> view.axis(name), cx, cy, side, yaw, pitch, false);
        for (DimLines.Line l : dims.lines())
            l.label = l.axis + " " + String.format(java.util.Locale.ROOT, "%.2f", l.value);
        dims.placeLabels(font, List.of(), new int[]{0, 0, width, height});
        dims.draw(g, font, io.github.soundgoodizerfan.feedback.client.gui.GuiSkin.values()[0], null);
        g.drawString(font, "pick " + pick + " lines " + dims.lines().size() + " of axes " + axes.stream().map(Map.Entry::getKey).toList(), 4, height - 12, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
