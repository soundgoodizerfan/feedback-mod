// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;

/**
 * Worn modular curios drawn from geo files: {@code assets/feedback/models/curio/<extra>.geo.json} (the same Bedrock geometry
 * {@link GearGeo} reads) and the table {@code models/curio/worn.json}, which says per modular type which extra shows which part,
 * for which variants of the main part, and how that part's axes move its bones. Each extra is tinted by its part's material and
 * drawn from the type's greyscale sheet, {@code textures/models/curio/<type>.png}. A type with no line in the table is left to the
 * caller. Read at every resource reload (F3+T).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class CurioGeo {

    /** Head pieces grow by this about the middle of the head when a helmet is under them, so they clear its shell. */
    private static final float OVER_HELMET = 1.15f;

    /** Body pieces grow by these about the middle of the torso when a chestplate is on, so they clear its shell (it reaches z 3.0, x 5.0). */
    private static final float OVER_CHEST_X = 1.2f, OVER_CHEST_Z = 1.4f;

    /** Model pixels the draped scarf rises when a chestplate is on, so its slab (top y 24.5) clears the shoulder shell. */
    private static final float OVER_CHEST_DRAPE_RISE = 2f;

    /** Arm pieces grow this much about the middle of the arm when a chestplate is on, so they clear its sleeve. */
    private static final float OVER_ARM_X = 1.3f, OVER_ARM_Z = 1.35f;

    /** Arm pieces grow this much, and rise this many pixels, when the chestplate wears pauldrons, so they clear the plates. */
    private static final float OVER_PAULDRON_X = 1.65f, OVER_PAULDRON_Z = 1.65f, OVER_PAULDRON_RISE = 1.5f;

    /** Model pixels a head piece rises per centimetre of helmet crown over the default (14 cm). */
    private static final float CROWN_RISE = 0.25f;

    /** Model pixels a cloak stands out from the back when a backpack is worn under it. */
    private static final float OVER_PACK = 3f;

    /** Model pixels a cloak stands out from the back when an overgarment is worn under it, so its lining clears the back panel. */
    private static final float OVER_GARMENT = 0.5f;

    /** Head ornaments that stand clear of a worn cowl (the rest hide under it). */
    private static final java.util.Set<String> UNDER_HOOD_SHOWS = java.util.Set.of("crest_horns", "crest_antlers", "crest_ears", "crest_feathers", "crest_accent_horns", "crest_accent_antlers", "crest_accent_animal_ears", "crest_accent_feather_crest");

    /** The cloak's hood addon role, folded away (not drawn) while a cowl is worn. */
    private static final String CLOAK_HOOD = "cloak_hood";

    /** The worn helmet's crown in cm over the default, read off its design; 0 for none. */
    private static float crownRise(LivingEntity wearer) {
        var stack = wearer.getItemBySlot(EquipmentSlot.HEAD);
        GearBuild hd = stack.isEmpty() ? null : io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(stack);
        if (hd == null || !hd.type().getPath().equals("helmet"))
            return 0f;
        GearBuild.Fill plate = hd.fill("plate");
        var view = plate == null ? null : GearBake.View.of(plate, GearData.known());
        return view == null ? 0f : Math.max(0f, view.axis("crown") - 14f);
    }

    private static final Map<String, net.minecraft.world.item.Item> CURIO_ITEMS = new HashMap<>();

    /** Whether the wearer has the modular curio of type {@code id} in a curio slot, unbroken. */
    private static boolean wears(LivingEntity wearer, String id) {
        var item = CURIO_ITEMS.computeIfAbsent(id, io.github.soundgoodizerfan.feedback.registry.FModular::curio);
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(wearer)
                .map(inv -> inv.isEquipped(s -> s.getItem() == item && !io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.broken(s)))
                .orElse(false);
    }

    /** The bone a hung piece swings from, named as in the geo file. */
    private static final String DRAPE = "drape";

    /** The middle of the head below its pivot, in model pixels. */
    private static final float HEAD_MIDDLE = -4f;

    /**
     * The sockets the worn table's role letters stand for, per type: worn.json keeps the letters of the roles it was drawn against.
     * shortcut: the letters stay in the asset; fix when worn.json names sockets.
     */
    private static final Map<String, Map<String, String>> SOCKETS = Map.ofEntries(
            Map.entry("spectacles", Map.of("A", "spectacles_accent", "F", "spectacle_frame", "L", "spectacle_lens")),
            Map.entry("circlet", Map.of("A", "circlet_accent", "B", "circlet_band", "G", "circlet_stone")),
            Map.entry("mask", Map.of("A", "mask_accent", "M", "mask_shell", "P", "mask_paint", "T", "mask_tie")),
            Map.entry("head_ornament", Map.of("A", "head_ornament_accent", "M", "ornament_crest")),
            Map.entry("back_plate", Map.of("A", "back_plate_accent", "H", "backplate_harness", "P", "backplate_slab")),
            Map.entry("quiver", Map.of("A", "quiver_accent", "C", "quiver_case", "T", "quiver_strap")),
            Map.entry("back_ornament", Map.of("A", "back_ornament_accent", "C", "ornament_cover", "F", "ornament_frame")),
            Map.entry("scarf", Map.of("A", "scarf_accent", "C", "scarf_cloth")),
            Map.entry("pendant", Map.of("A", "pendant_accent", "C", "pendant_chain", "G", "pendant_stone", "S", "pendant_setting")),
            Map.entry("waist_belt", Map.of("A", "belt_accent", "B", "waist_band", "K", "waist_buckle")),
            Map.entry("charm", Map.of("A", "charm_accent", "B", "charm_body", "C", "charm_cord")),
            Map.entry("bracer", Map.of("A", "bracer_accent", "S", "bracer_shell", "T", "bracer_strap")),
            Map.entry("instrument", Map.of("B", "instrument_band", "C", "instrument_case", "D", "instrument_dial")),
            Map.entry("ring", Map.of("B", "ring_band", "G", "ring_stone")),
            Map.entry("bangle", Map.of("A", "bangle_accent", "B", "bangle_band", "G", "bangle_inlay")),
            Map.entry("bead_strand", Map.of("C", "strand_clasp", "R", "strand_cord", "V", "bead_1", "W", "bead_2", "X", "bead_3", "Y", "bead_4", "Z", "bead_5")),
            Map.entry("glove", Map.of("A", "glove_accent", "B", "body", "C", "cuff", "M", "metacarpal")),
            Map.entry("cloak", Map.of("A", "cloak_accent", "C", "cloak_cloth", "H", "cloak_hood", "K", "cloak_clasp", "L", "cloak_lining")),
            Map.entry("cowl", Map.of("A", "cowl_accent", "C", "cowl_cloth", "K", "cowl_clasp", "L", "cowl_lining")),
            Map.entry("overgarment", Map.of("A", "overgarment_accent", "B", "overgarment_belt", "C", "overgarment_cloth", "L", "overgarment_lining")),
            Map.entry("exo_gloves", Map.of("A", "glove_accent", "B", "underglove", "C", "wrist_cuff", "F", "finger_plates", "K", "knuckle_plates", "M", "frame", "O", "palm_boss", "S", "forearm_spike", "U", "upgrade", "V", "upgrade_2")));

    /** Types drawn from another type's greyscale sheet, their pieces being that type's. */
    private static final Map<String, String> SHEET_OF = Map.of("exo_bracer", "bracer");

    private static String socket(String type, String letter) {
        return SOCKETS.getOrDefault(type, Map.of()).getOrDefault(letter, letter);
    }

    /** One bone moved by one axis of a part: {@code from} at the axis's least, {@code to} at its most. */
    private record Op(List<String> path, String role, String axis, String kind, int dim, float from, float to) {}

    /**
     * An extra of a type: the part it shows (and the slot of it, or empty for its main material), the variants it is drawn for
     * (empty: every one; of the main part unless {@code variantOf} names another role), which of a pair of curios it is for
     * ({@code side} 0 the first, 1 the second, -1 either) and how it is placed.
     */
    private record Piece(String host, ModelPart root, List<ModelPart> bones, String role, String slot, List<String> variants, List<Op> ops, String around,
            float radius, Fade fade, boolean translucent, String variantOf, int side, String name, String holds) {}

    private record Fade(String role, String axis, float from, float to) {}

    private static Map<String, List<Piece>> types = Map.of();

    private CurioGeo() {
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) CurioGeo::load);
    }

    private static void load(ResourceManager rm) {
        Map<String, List<Piece>> found = new HashMap<>();
        try (Reader reader = rm.getResourceOrThrow(Feedback.id("models/curio/worn.json")).openAsReader()) {
            for (var type : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                List<Piece> pieces = new ArrayList<>();
                for (JsonElement el : type.getValue().getAsJsonArray()) {
                    JsonObject entry = el.getAsJsonObject();
                    try {
                        pieces.add(piece(rm, type.getKey(), entry));
                    } catch (Exception e) {
                        Feedback.LOGGER.error("Curio model {} did not load, leaving it out", entry.get("extra"), e);
                    }
                }
                found.put(type.getKey(), List.copyOf(pieces));
            }
        } catch (Exception e) {
            Feedback.LOGGER.error("Curio table models/curio/worn.json did not load", e);
        }
        types = found;
        found.forEach((type, pieces) -> Feedback.LOGGER.debug("Worn curio {}: {} pieces", type, pieces.size()));
    }

    private static Piece piece(ResourceManager rm, String kind, JsonObject entry) throws java.io.IOException {
        String name = entry.get("extra").getAsString(), role = socket(kind, entry.get("role").getAsString());
        GearGeo.Extra extra;
        try (Reader reader = rm.getResourceOrThrow(Feedback.id("models/curio/" + name + ".geo.json")).openAsReader()) {
            extra = GearGeo.parse(name, JsonParser.parseReader(reader).getAsJsonObject());
        }
        // an extra sits on one vanilla part: the first of its bones that is one
        String host = extra.hosts().keySet().iterator().next();
        GearGeo.Node head = extra.hosts().get(host);
        MeshDefinition mesh = new MeshDefinition();
        head.addTo(mesh.getRoot(), host, false, extra);
        ModelPart root = LayerDefinition.create(mesh, GearGeo.SHEET_WIDTH, GearGeo.SHEET_HEIGHT).bakeRoot().getChild(host);
        List<Op> ops = new ArrayList<>();
        List<ModelPart> bones = new ArrayList<>();
        if (entry.has("bones"))
            for (JsonElement el : entry.getAsJsonArray("bones")) {
                JsonObject o = el.getAsJsonObject();
                List<String> path = path(head, o.get("bone").getAsString());
                if (path == null)
                    throw new IllegalArgumentException("no bone " + o.get("bone"));
                ModelPart bone = root;
                for (String step : path)
                    bone = bone.getChild(step);
                bones.add(bone);
                ops.add(new Op(path, o.has("of") ? socket(kind, o.get("of").getAsString()) : role, o.get("axis").getAsString(),
                        o.get("op").getAsString(), o.get("dim").getAsInt(), o.get("from").getAsFloat(), o.get("to").getAsFloat()));
            }
        List<String> variants = new ArrayList<>();
        if (entry.has("variant"))
            for (JsonElement v : (JsonArray) entry.getAsJsonArray("variant"))
                variants.add(v.getAsString());
        JsonObject around = entry.has("around") ? entry.getAsJsonObject("around") : null;
        JsonObject fade = entry.has("fade") ? entry.getAsJsonObject("fade") : null;
        return new Piece(host, root, bones, role, entry.has("slot") ? entry.get("slot").getAsString() : "", variants, ops,around == null ? null : around.get("axis").getAsString(),
                around == null ? 0f : around.get("radius").getAsFloat(),
                fade == null ? null : new Fade(socket(kind, fade.get("of").getAsString()), fade.get("axis").getAsString(),
                        fade.get("from").getAsFloat(), fade.get("to").getAsFloat()),
                entry.has("translucent") && entry.get("translucent").getAsBoolean(),
                entry.has("variant_of") ? socket(kind, entry.get("variant_of").getAsString()) : "",
                !entry.has("side") ? -1 : entry.get("side").getAsString().equals("first") ? 0 : 1, name,
                entry.has("holds") ? entry.get("holds").getAsString() : "");
    }

    /** The child names leading from {@code from} down to the bone {@code name}, or null. */
    private static List<String> path(GearGeo.Node from, String name) {
        for (GearGeo.Node child : from.children()) {
            if (child.name().equals(name))
                return List.of(name);
            List<String> below = path(child, name);
            if (below != null) {
                List<String> out = new ArrayList<>();
                out.add(child.name());
                out.addAll(below);
                return out;
            }
        }
        return null;
    }

    /** Whether the table draws this type. */
    static boolean draws(ResourceLocation id) {
        return types.containsKey(id.getPath());
    }

    static void render(GearBuild design, GearType type, LivingEntity wearer, HumanoidModel<?> model, PoseStack pose,
            MultiBufferSource buffer, int light, float partialTick, boolean first) {
        render(design, type, wearer, model, pose, buffer, light, partialTick, first, 0f);
    }

    /**
     * As above, with {@code slide} (0 to 1) how far a held mechanism's moving part is out: a piece with {@code holds} shows only where its role
     * holds a module of that mechanism, and its {@code slide} ops scale a bone out along {@code dim} from its pivot: {@code from} at the module's
     * shortest tune, {@code to} at its longest, times {@code slide}; its {@code deploy} ops turn a bone from {@code from} degrees (in) to
     * {@code to} (out) with {@code slide}. A sliding piece with nothing out is not drawn (the mantis blades).
     */
    static void render(GearBuild design, GearType type, LivingEntity wearer, HumanoidModel<?> model, PoseStack pose,
            MultiBufferSource buffer, int light, float partialTick, boolean first, float slide) {
        List<Piece> pieces = types.get(design.type().getPath());
        GearBuild.Fill main = design.fill(type.primary());
        if (pieces == null || main == null)
            return;
        String path = design.type().getPath();
        ResourceLocation sheet = Feedback.id("textures/models/curio/" + SHEET_OF.getOrDefault(path, path) + ".png");
        boolean chest = wearer.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem;
        // gloves sit on the hand, below the plates, so they only clear the sleeve
        boolean pauldrons = chest && !design.type().getPath().equals("glove") && wearsPauldrons(wearer.getItemBySlot(EquipmentSlot.CHEST));
        float[] swing = null;
        String kind = design.type().getPath();
        boolean headWear = kind.equals("circlet") || kind.equals("head_ornament");
        float crown = headWear || kind.equals("cowl") ? crownRise(wearer) : 0f;
        // under a cowl only what sticks out of it shows, and a cloak's hood stays folded
        boolean cowled = (headWear || kind.equals("cloak")) && wears(wearer, "cowl");
        boolean packed = kind.equals("cloak") && wearer instanceof net.minecraft.world.entity.player.Player pl
                && !io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack.wornStack(pl).isEmpty();
        boolean overGarment = kind.equals("cloak") && !packed && wears(wearer, "overgarment");
        for (Piece p : pieces) {
            GearBuild.Fill part = design.fill(p.role());
            if (part == null || p.side() >= 0 && p.side() != (first ? 0 : 1))
                continue;
            float held = p.holds().isEmpty() ? 0f : heldShare(part, p.holds());
            if (Float.isNaN(held) || !p.holds().isEmpty() && slide < 0.02f && p.ops().stream().anyMatch(o -> o.kind().equals("slide")))
                continue;
            if (!p.variants().isEmpty() && !p.variants().contains(shapeOf(design, type, p.variantOf().isEmpty() ? type.primary() : p.variantOf())))
                continue;
            if (cowled && (headWear ? !UNDER_HOOD_SHOWS.contains(p.name()) : p.role().equals(CLOAK_HOOD)))
                continue;
            PartTrace.part(p.role());
            pose.pushPose();
            switch (p.host()) {
                case "head" -> {
                    model.head.translateAndRotate(pose);
                    if (wearer.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ArmorItem) {
                        pose.translate(0f, HEAD_MIDDLE / 16f, 0f);
                        pose.scale(OVER_HELMET, OVER_HELMET, OVER_HELMET);
                        pose.translate(0f, -HEAD_MIDDLE / 16f, 0f);
                    }
                    // a tall crown lifts what sits on it
                    if (crown > 0f)
                        pose.translate(0f, -crown * CROWN_RISE / 16f, 0f);
                }
                case "right_arm", "left_arm" -> {
                    boolean right = p.host().equals("right_arm");
                    (right ? model.rightArm : model.leftArm).translateAndRotate(pose);
                    if (chest) {
                        // about the middle of the arm, 1 pixel off its pivot, so the grown piece still clears the sleeve
                        float middle = (right ? -1f : 1f) / 16f;
                        pose.translate(middle, 0f, 0f);
                        if (pauldrons) {
                            pose.translate(0f, -OVER_PAULDRON_RISE / 16f, 0f);
                            pose.scale(OVER_PAULDRON_X, 1f, OVER_PAULDRON_Z);
                        } else
                            pose.scale(OVER_ARM_X, 1f, OVER_ARM_Z);
                        pose.translate(-middle, 0f, 0f);
                    }
                }
                default -> {
                    model.body.translateAndRotate(pose);
                    if (chest) {
                        pose.scale(OVER_CHEST_X, 1f, OVER_CHEST_Z);
                        // the draped scarf's shoulder slab sits under the chestplate's shoulder shell (it reaches y 25.8), so it rises above it
                        if (p.name().equals("sc_draped"))
                            pose.translate(0f, -OVER_CHEST_DRAPE_RISE / 16f, 0f);
                    }
                    if (packed)
                        pose.translate(0f, 0f, OVER_PACK / 16f);
                    else if (overGarment)
                        pose.translate(0f, 0f, OVER_GARMENT / 16f);
                    if (swing == null)
                        swing = swing(wearer, partialTick);
                }
            }
            pose(p, design, type, swing, held, slide);
            float alpha = p.fade() == null ? 1f
                    : lerp(design, type, p.fade().role(), p.fade().axis(), p.fade().from(), p.fade().to(), 1f);
            var filled = p.slot().isEmpty() ? null : part.materials().get(p.slot());
            int colour = Mth.floor(Mth.clamp(alpha, 0f, 1f) * 255f) << 24
                    | (filled == null ? MaterialColors.of(part) : MaterialColors.of(filled)) & 0xFFFFFF;
            // culled: a flat plane is a box of no depth, whose two faces would fight over the same pixels if both were drawn
            // a trim piece draws from the sheet stamped in its plate's pattern
            ResourceLocation tex = p.role().endsWith("accent") ? GearGeo.patterned(sheet, part.variant()) : sheet;
            var vc = buffer.getBuffer(p.translucent() ? RenderType.entityTranslucentCull(tex) : RenderType.entityCutout(tex));
            if (p.around() == null) {
                p.root().render(pose, vc, light, OverlayTexture.NO_OVERLAY, colour);
                pose.popPose();
                continue;
            }
            // repeated round the head's square: evenly along its perimeter, each turned to face out of the side it stands on
            var view = GearBake.View.of(part, GearData.known());
            int count = Math.max(1, Math.round(view == null ? 1f : view.axis(p.around())));
            float r = p.radius();
            for (int i = 0; i < count; i++) {
                float at = (i * 8f * r / count + r) % (8f * r);
                int side = (int) (at / (2f * r));
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(side * 90f));
                pose.translate((at % (2f * r) - r) / 16f, 0f, 0f);
                p.root().render(pose, vc, light, OverlayTexture.NO_OVERLAY, colour);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /** Whether a worn chestplate carries pauldron plates, which stand further out than its sleeve. */
    private static boolean wearsPauldrons(net.minecraft.world.item.ItemStack chest) {
        GearBuild d = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(chest);
        return d != null && d.fill("pauldron") != null;
    }

    /**
     * How far a hung piece swings off the body: x, y, z turns in degrees added to its drape bone. From vanilla
     * {@code CapeLayer.render}: the cape hangs back by how far the wearer has moved against its own lagging position
     * ({@code xCloak}, which only a player has), kicks with the step and leans when crouching. Anyone else hangs still but for the crouch.
     */
    private static float[] swing(LivingEntity wearer, float partialTick) {
        float lift = wearer.isCrouching() ? 25f : 0f, back = 0f;
        // a popout's stand-in wearer is not in the level, and its cloak fields do not follow it
        if (wearer instanceof AbstractClientPlayer player && wearer.level().getEntity(wearer.getId()) == wearer) {
            double dx = Mth.lerp(partialTick, player.xCloakO, player.xCloak) - Mth.lerp(partialTick, player.xo, player.getX());
            double dy = Mth.lerp(partialTick, player.yCloakO, player.yCloak) - Mth.lerp(partialTick, player.yo, player.getY());
            double dz = Mth.lerp(partialTick, player.zCloakO, player.zCloak) - Mth.lerp(partialTick, player.zo, player.getZ());
            float body = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            double sin = Mth.sin(body * Mth.DEG_TO_RAD), cos = -Mth.cos(body * Mth.DEG_TO_RAD);
            lift += Mth.clamp((float) dy * 10f, -6f, 32f)
                    + Mth.sin(Mth.lerp(partialTick, player.walkDistO, player.walkDist) * 6f) * 32f * Mth.lerp(partialTick, player.oBob, player.bob);
            back = Mth.clamp((float) (dx * sin + dz * cos) * 100f, 0f, 150f) / 2f;
        }
        float[] out = wearer.getData(io.github.soundgoodizerfan.feedback.registry.FCombat.TORO) ? new float[] {25f, 0f, 70f} // held out to one side
                : new float[] {back + lift, 0f, 0f};
        if (Feedback.LOGGER.isDebugEnabled())
            Feedback.LOGGER.debug("Cloak swing x {} y {} z {}", out[0], out[1], out[2]);
        return out;
    }

    /**
     * The tuned share (0 to 1) of the module of mechanism {@code key} the part holds (a suit module in an upgrade role), or NaN when it holds
     * none: read from the held module's baked figures, so a drawn glove shows exactly what it carries.
     */
    private static float heldShare(GearBuild.Fill part, String key) {
        var f = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.figures(part.held());
        if (part.held().isEmpty() || f == null)
            return Float.NaN;
        for (int i = 0; i < io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.ATTACHMENTS; i++)
            if (io.github.soundgoodizerfan.feedback.suit.SuitModules.key(Math.round(f.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.att(i)))).equals(key))
                return f.get(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.arg(i));
        return Float.NaN;
    }

    /** The name of the variant a role's part is, or the role's base shape with none chosen. */
    private static String shapeOf(GearBuild design, GearType type, String key) {
        GearBuild.Fill part = design.fill(key);
        GearPart def = part == null ? null : GearData.known().parts().get(part.part());
        if (def == null)
            return "";
        return GearBake.variant(def, part.variant()).map(GearPart.Variant::name).filter(n -> !n.isEmpty()).orElse("");
    }

    /** Sets a piece's bones to where this design's axes put them; the baked parts are shared, so each is reset first. */
    private static void pose(Piece p, GearBuild design, GearType type, float[] swing, float held, float slide) {
        for (ModelPart bone : p.bones()) {
            bone.resetPose();
            bone.xScale = bone.yScale = bone.zScale = 1f;
            if (swing != null && p.root().hasChild(DRAPE) && bone == p.root().getChild(DRAPE)) {
                bone.xRot += swing[0] * Mth.DEG_TO_RAD;
                bone.yRot += swing[1] * Mth.DEG_TO_RAD;
                bone.zRot += swing[2] * Mth.DEG_TO_RAD;
            }
        }
        for (int i = 0; i < p.ops().size(); i++) {
            Op op = p.ops().get(i);
            // a slide is as long as the held module is tuned, times how far it is out
            // a deploy turns from its folded angle to its working one as it comes out
            float v = op.kind().equals("slide") ? Mth.lerp(held, op.from(), op.to()) * slide
                    : op.kind().equals("deploy") ? Mth.lerp(slide, op.from(), op.to())
                    : lerp(design, type, op.role(), op.axis(), op.from(), op.to(), Float.NaN);
            if (Float.isNaN(v))
                continue;
            ModelPart bone = p.bones().get(i);
            switch (op.kind()) {
                case "scale", "slide" -> {
                    if (op.dim() == 0)
                        bone.xScale *= v;
                    else if (op.dim() == 1)
                        bone.yScale *= v;
                    else
                        bone.zScale *= v;
                }
                case "move" -> {
                    if (op.dim() == 0)
                        bone.x += v;
                    else if (op.dim() == 1)
                        bone.y += v;
                    else
                        bone.z += v;
                }
                default -> {
                    float turn = v * Mth.DEG_TO_RAD;
                    if (op.dim() == 0)
                        bone.xRot += turn;
                    else if (op.dim() == 1)
                        bone.yRot += turn;
                    else
                        bone.zRot += turn;
                }
            }
        }
    }

    /** {@code from..to} read at where the part's axis stands in its range, or {@code otherwise} with no such part or axis. */
    private static float lerp(GearBuild design, GearType type, String key, String name, float from, float to, float otherwise) {
        GearBuild.Fill part = design.fill(key);
        var role = part == null ? null : GearBake.View.of(part, GearData.known());
        if (role == null)
            return otherwise;
        GearAxis axis = role.axes().get(name);
        if (axis == null || axis.max() <= axis.min())
            return otherwise;
        return Mth.lerp(Mth.clamp((role.axis(name) - axis.min()) / (axis.max() - axis.min()), 0f, 1f), from, to);
    }
}
