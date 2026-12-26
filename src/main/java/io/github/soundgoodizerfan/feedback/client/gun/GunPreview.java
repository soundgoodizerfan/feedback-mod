// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * A gun drawn in a screen, bare (no hands), turning slowly; drag with the left button to turn it by hand, scroll to zoom, drag with the right button to move the camera. The
 * Blueprint Table holds one beside its panel to show the design on the canvas.
 */
public final class GunPreview {

    private GearBuild shown;
    private ItemStack stack = ItemStack.EMPTY;
    private float yaw = 90f, pitch = 10f;
    private boolean dragging;
    private long last = System.currentTimeMillis();

    private static final int TAB_W = 14, TAB_H = 44, DRAWER_W = 150, DRAWER_H = 150;

    private boolean open, paused;
    private static final int PAUSE = 12;
    /** Drawer and tab boxes, set each frame by {@link #draw}; zero width when not shown. */
    private int bx, by, bw, bh, tx, ty, tw;

    /** The camera: pan in screen pixels, zoom as a multiple of the fitted size. Rotation is separate ({@link #yaw}). */
    private float zoom = 1f, panX, panY;
    private boolean panning;

    private boolean inDrawer(double mx, double my) {
        return open && bw > 0 && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
    }

    private boolean inButton(double mx, double my, int slot) {
        int x = bx + 6 + slot * (PAUSE + 4);
        return open && bw > 0 && mx >= x && mx < x + PAUSE && my >= by + bh - 6 - PAUSE && my < by + bh - 6;
    }

    /** Handles a click: the tab toggles the drawer, the buttons pause and reset the camera, left in the drawer turns the gun, right moves the camera. True if it took the click. */
    public boolean click(double mx, double my, int button) {
        if (button == 0 && tw > 0 && mx >= tx && mx < tx + tw && my >= ty && my < ty + TAB_H) {
            open = !open;
            return true;
        }
        if (button == 0 && inButton(mx, my, 0)) {
            paused = !paused;
            return true;
        }
        if (button == 0 && inButton(mx, my, 1)) {
            zoom = 1f;
            panX = panY = 0f;
            return true;
        }
        if (!inDrawer(mx, my))
            return false;
        dragging = button == 0;
        panning = button == 1;
        return dragging || panning;
    }

    public boolean drag(double dx, double dy) {
        if (panning) {
            panX += (float) dx;
            panY += (float) dy;
            return true;
        }
        if (!dragging)
            return false;
        yaw += (float) dx * 0.7f;
        pitch = Mth.clamp(pitch + (float) dy * 0.7f, -89f, 89f);
        return true;
    }

    /** Scroll over the drawer zooms; true if it did. */
    public boolean scroll(double mx, double my, double dy) {
        if (!inDrawer(mx, my))
            return false;
        zoom = Mth.clamp(zoom * (float) Math.pow(1.15, dy), 0.3f, 6f);
        return true;
    }

    /** The hint for the button under the cursor, drawn on top of everything else the screen drew. */
    public void tooltip(GuiGraphics g, int mx, int my) {
        if (tw == 0)
            return;
        String key = inButton(mx, my, 0) ? paused ? "play" : "pause" : inButton(mx, my, 1) ? "reset" : null;
        if (key != null)
            g.renderTooltip(net.minecraft.client.Minecraft.getInstance().font,
                    net.minecraft.network.chat.Component.translatable("tooltip.feedback.preview." + key), mx, my);
    }

    public void release() {
        dragging = false;
        panning = false;
    }

    /**
     * A tab on the panel's left edge ({@code panelLeft}) pops a blueprint-skinned drawer out to its left holding the
     * gun. {@code design} null, or no room beside the panel, draws nothing.
     */
    public void draw(GuiGraphics g, io.github.soundgoodizerfan.feedback.client.gui.GuiSkin skin, GearBuild design, int panelLeft, int panelTop) {
        int dw = Math.min(DRAWER_W, panelLeft - TAB_W);
        tw = bw = 0;
        if (design == null || dw < 60) {
            release();
            return;
        }
        tw = TAB_W;
        tx = panelLeft - TAB_W;
        ty = panelTop + 24;
        var font = net.minecraft.client.Minecraft.getInstance().font;
        if (open) {
            bx = tx - dw;
            by = panelTop + 16;
            bw = dw;
            bh = DRAWER_H;
            skin.panel(g, bx, by, bw, bh);
        }
        skin.panel(g, tx, ty, tw, TAB_H);
        g.drawCenteredString(font, open ? ">" : "<", tx + tw / 2, ty + (TAB_H - 8) / 2, skin.ink());
        if (!open)
            return;
        int x = bx + 6, y = by + 6, w = bw - 12, h = bh - 12 - PAUSE - 4;
        skin.inset(g, x, y, w, h);
        // Too small for a panel's border, so an inset with the glyph filled in by hand.
        int px = bx + 6, py = by + bh - 6 - PAUSE, ink = 0xFF000000 | skin.ink();
        skin.inset(g, px, py, PAUSE, PAUSE);
        if (paused) {
            for (int i = 0; i < 3; i++)
                g.fill(px + 4 + i * 2, py + 3 + i, px + 6 + i * 2, py + 9 - i, ink);
        } else {
            g.fill(px + 3, py + 3, px + 5, py + 9, ink);
            g.fill(px + 7, py + 3, px + 9, py + 9, ink);
        }
        int rx = px + PAUSE + 4;
        skin.inset(g, rx, py, PAUSE, PAUSE);
        g.fill(rx + 5, py + 2, rx + 7, py + 10, ink); // a crosshair: the camera's centre
        g.fill(rx + 2, py + 5, rx + 10, py + 7, ink);
        if (!design.equals(shown)) {
            shown = design;
            stack = stackOf(design);
        }
        long now = System.currentTimeMillis();
        if (!dragging && !paused)
            yaw += (now - last) * 0.03f;
        last = now;
        g.enableScissor(x, y, x + w, y + h);
        drawStack(g, stack, x + w / 2f + panX, y + h / 2f + panY, Math.min(w, h) * zoom, yaw, pitch, 400f);
        g.disableScissor();
    }

    private static final java.util.Map<GearBuild, ItemStack> BUILT = new java.util.HashMap<>();

    /** The item {@code design} bakes to, kept: a tooltip asks every frame. Empty if the table cannot bake it. */
    public static ItemStack stackOf(GearBuild design) {
        if (BUILT.size() > 8)
            BUILT.clear();
        return BUILT.computeIfAbsent(design, d -> {
            ItemStack s = ModularStacks.blank(d.type()).orElse(ItemStack.EMPTY);
            return !s.isEmpty() && ModularStacks.assemble(s, d, ClientMaterials.get()) ? s : ItemStack.EMPTY;
        });
    }

    /** The socket each role letter of a gun's drawing stands for: the part's own letter, and the layers a part's slot draws (a barrel's jacket, a grip's wrap, a stock's pad, a beam lens's housing). */
    private static java.util.Map<String, String> socketLetters(GearBuild design, GearType type) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        for (var entry : design.sockets().entrySet())
            for (GearBuild.Fill p : entry.getValue())
                out.put(GunView.letter(design, type, entry.getKey(), p), entry.getKey());
        out.put("J", "barrel");
        out.put("Gw", "grip");
        out.put("iw", "stock");
        out.put("lh", "beam_lens");
        return out;
    }

    private static net.minecraft.client.player.RemotePlayer mannequin;

    /**
     * How the camera frames the mannequin: the height up the body it centres on, in blocks, the entity's scale as a share of
     * the box, and whether it starts turned to show the back.
     */
    private record Framing(float height, float scale, boolean behind) {
        static final Framing WHOLE = new Framing(0.9f, 0.5f, false);

        static Framing of(String slot) {
            return switch (slot) {
                case "head", "face" -> new Framing(1.65f, 1.1f, false);
                case "necklace" -> new Framing(1.3f, 0.95f, false);
                case "back" -> new Framing(1.15f, 0.7f, true);
                case "body" -> new Framing(0.9f, 0.55f, true);
                default -> new Framing(0.85f, 0.85f, false); // belt, bracer, bracelet, hands, ring, charm
            };
        }
    }

    /** The stack the mannequin was last dressed in as a curio, so each change of dress is logged once. */
    private static ItemStack loggedCurio = ItemStack.EMPTY;

    /**
     * Puts {@code stack} on the mannequin (the player's own skin, nothing else worn) as armour or in a curio slot it fits, so it
     * draws as it looks worn; null if it has no worn model or there is no world to hold a mannequin.
     */
    private static Framing dress(ItemStack stack, GearType type) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
            return null;
        boolean armour = type.behaviour().equals("armour");
        if (!armour && top.theillusivec4.curios.api.client.CuriosRendererRegistry.getRenderer(stack.getItem()).isEmpty())
            return null;
        if (mannequin == null || mannequin.level() != mc.level)
            mannequin = new net.minecraft.client.player.RemotePlayer(mc.level, mc.player.getGameProfile());
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values())
            mannequin.setItemSlot(s, armour && s == type.slot() ? stack : ItemStack.EMPTY);
        var curios = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(mannequin).orElse(null);
        String slot = armour || curios == null ? null
                : top.theillusivec4.curios.api.CuriosApi.getItemStackSlots(stack, mannequin).keySet().stream()
                        .filter(curios.getCurios()::containsKey).sorted().findFirst().orElse(null);
        if (curios != null)
            curios.getCurios().forEach((id, handler) -> {
                for (int i = 0; i < handler.getStacks().getSlots(); i++) {
                    ItemStack worn = id.equals(slot) && i == 0 ? stack : ItemStack.EMPTY;
                    if (handler.getStacks().getStackInSlot(i) != worn)
                        handler.getStacks().setStackInSlot(i, worn);
                }
            });
        if (armour)
            return Framing.WHOLE;
        if (loggedCurio != stack) {
            loggedCurio = stack;
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("preview mannequin: {} in curio slot {} (inventory {})",
                    stack.getItem(), slot, curios != null);
        }
        return slot == null ? null : Framing.of(slot);
    }

    /**
     * {@code stack} drawn centred on (cx, cy) filling about {@code size} pixels, turned by yaw and pitch, at depth z. A gun
     * is its own mesh, bare of hands; armour and anything with a worn curio model is shown worn on a mannequin; anything else
     * goes through the item renderer (a slab of tinted layers).
     */
    public static void drawStack(GuiGraphics g, ItemStack stack, float cx, float cy, float size, float yaw, float pitch, float z) {
        drawStack(g, stack, cx, cy, size, yaw, pitch, z, null);
    }

    /**
     * As {@link #drawStack(GuiGraphics, ItemStack, float, float, float, float, float, float)}, recording where each part draws into {@code trace}
     * ({@link io.github.soundgoodizerfan.feedback.client.item.PartTrace}); null records nothing.
     */
    public static void drawStack(GuiGraphics g, ItemStack stack, float cx, float cy, float size, float yaw, float pitch, float z,
            io.github.soundgoodizerfan.feedback.client.item.PartTrace.Trace trace) {
        drawStack(g, stack, cx, cy, size, yaw, pitch, z, trace, false);
    }

    /** As the traced draw; {@code silent} records the geometry and draws nothing (a probe). */
    public static void drawStack(GuiGraphics g, ItemStack stack, float cx, float cy, float size, float yaw, float pitch, float z,
            io.github.soundgoodizerfan.feedback.client.item.PartTrace.Trace trace, boolean silent) {
        GuiGraphics traced = io.github.soundgoodizerfan.feedback.client.item.PartTrace.begin(g, trace, silent);
        try {
            draw(traced, stack, cx, cy, size, yaw, pitch, z);
        } finally {
            io.github.soundgoodizerfan.feedback.client.item.PartTrace.end();
        }
    }

    private static void draw(GuiGraphics g, ItemStack stack, float cx, float cy, float size, float yaw, float pitch, float z) {
        if (stack.isEmpty())
            return;
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        Framing framing = type == null ? null : dress(stack, type);
        lastFraming = framing;
        if (framing != null) {
            var turn = turnOf(yaw, pitch);
            // A body turned 180 faces the viewer (the inventory's own convention); one at 0 shows its back.
            float facing = framing.behind() ? 0f : 180f;
            mannequin.yBodyRot = mannequin.yBodyRotO = mannequin.yHeadRot = mannequin.yHeadRotO = facing;
            mannequin.setYRot(facing);
            mannequin.yRotO = facing;
            // The vanilla call places the entity's feet at (cx, cy) moved by this vector: undoing the turned height pivots on the framed spot.
            var offset = turn.transform(new org.joml.Vector3f(0f, framing.height(), 0f)).negate();
            // The vanilla call scales its translate vector by the entity scale, so depth goes in the pose (it adds 50 itself).
            g.pose().pushPose();
            g.pose().translate(0f, 0f, z - 50f);
            if (io.github.soundgoodizerfan.feedback.client.item.PartTrace.active()) {
                // the entity's own frame the vanilla call sets up: feet at the origin, blocks, y up
                var m = new org.joml.Matrix4f(g.pose().last().pose()).translate(cx, cy, 50f).scale(size * framing.scale(), size * framing.scale(), -size * framing.scale())
                        .translate(offset).rotate(turn);
                io.github.soundgoodizerfan.feedback.client.item.PartTrace.frame(m);
            }
            // The mannequin draws no name tag: vanilla shows names unless the GUI is hidden, and the tag is no part of the piece.
            var options = net.minecraft.client.Minecraft.getInstance().options;
            boolean hidden = options.hideGui;
            options.hideGui = true;
            try {
                net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(g, cx, cy, size * framing.scale(),
                        offset, turn, null, mannequin);
            } finally {
                options.hideGui = hidden;
            }
            g.flush();
            g.pose().popPose();
            return;
        }
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, z);
        if (type != null && type.behaviour().equals("ranged")) {
            GunView view = GunView.of(stack);
            if (view.pulse() != null) {
                // The table's rig shows the seat working: the cylinder indexes a chamber about twice a second and refills, the flywheel spins.
                double t = System.currentTimeMillis() / 1000.0;
                boolean wheel = view.variant("s").equals("flywheel");
                float step = (float) (t * 1.6), eased = (int) step + (float) Math.min(1.0, (step - (int) step) * 4.0);
                view = view.with(new GunView.Pulse(wheel ? (float) (t * 540.0 % 360.0) : eased * 60f % 360f,
                        wheel ? 6f : (float) (3.0 + 3.0 * Math.sin(t * 1.6)), 0.5f + 0.5f * (float) Math.sin(t), view.pulse().beam(),
                        view.pulse().charge() < 0f ? -1f : (float) (t * 0.5 % 1.0), t % 4.0 < 2.0));
            }
            float front = -(view.muzzle() + view.muzzleReach()), back = view.rear();
            float top = view.top() + (view.has("S") ? 1.75f : 0.5f), bottom = view.bottom();
            // Fit the longest turn of the gun inside the box.
            float s = size * 0.9f / Math.max(back - front, top - bottom);
            pose.scale(s, -s, s);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0f, -(top + bottom) / 2f, -(front + back) / 2f);
            Lighting.setupForFlatItems();
            if (io.github.soundgoodizerfan.feedback.client.item.PartTrace.active()) {
                io.github.soundgoodizerfan.feedback.client.item.PartTrace.frame(pose);
                io.github.soundgoodizerfan.feedback.client.item.PartTrace.letters(socketLetters(design, type));
            }
            GunView shown = view;
            io.github.soundgoodizerfan.feedback.client.render.AttunedGlint.pass(g.bufferSource(), stack.hasFoil(),
                    source -> GunDraw.draw(new GunMesh(pose, GunRenderer.outputs(source), 0xF000F0,
                            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY), shown, GunMotion.Parts.REST));
        } else {
            var mc = net.minecraft.client.Minecraft.getInstance();
            var model = mc.getItemRenderer().getModel(stack, mc.level, null, 0);
            float s = size * 0.85f;
            pose.scale(s, -s, s);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            if (io.github.soundgoodizerfan.feedback.client.item.PartTrace.active()) {
                io.github.soundgoodizerfan.feedback.client.item.PartTrace.frame(pose);
                if (type != null)
                    io.github.soundgoodizerfan.feedback.client.item.PartTrace.tints(List.copyOf(type.sockets().keySet()));
            }
            if (model.usesBlockLight())
                Lighting.setupFor3DItems();
            else
                Lighting.setupForFlatItems();
            mc.getItemRenderer().render(stack, net.minecraft.world.item.ItemDisplayContext.NONE, false, pose,
                    g.bufferSource(), 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, model);
        }
        g.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    /** How the last {@link #drawStack} dressed its stack (null when it was not worn). */
    private static Framing lastFraming;

    /** The mannequin's turn: spun about its own height, then tipped towards the eye, so a pitch reads the same from every side. */
    private static org.joml.Quaternionf turnOf(float yaw, float pitch) {
        return new org.joml.Quaternionf().rotationZ((float) Math.PI).rotateX((float) Math.toRadians(-pitch))
                .rotateY((float) Math.toRadians(yaw - 90f));
    }
}
