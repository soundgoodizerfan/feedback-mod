// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Worn modular armour on vanilla's own armour cubes (the same humanoid mesh, so it moves, sneaks and swings as vanilla's
 * does) with extra cubes for the plate's variant and for each fitted role. The extras are Blockbench geo files and the table a
 * JSON beside them ({@link GearGeo}); every extra rides vanilla parts, so nothing here animates by itself. The armour material
 * has four layers: vanilla's cubes in the plate sprite; the extras in the shared gear sheet, the variant's in the plate's
 * colour and each role's in its own material's colour; the variant's extras that have a sheet of their own, in that sheet;
 * and vanilla's cubes again in the stud overlay on a piece with studs. A bare variant has no shell, only its extras.
 */
public final class GearModels {

    private GearModels() {
    }

    /** The four armour layers, and every later pass (trim, glint), which covers cubes and extras alike. */
    private static final int PLATE_LAYER = 0, GEAR_LAYER = 1, SHEET_LAYER = 2, STUD_LAYER = 3, EVERY_CUBE = -1;

    /** The role whose material colours the stud overlay. */
    private static final String STUDS = "studs";

    /** Looks already written to the log, so each is said once. */
    private static final Set<String> logged = new HashSet<>();

    /** The armour model: vanilla's mesh plus the extras, set up per piece by the extension. */
    private static final class Gear extends HumanoidModel<LivingEntity> {
        private final Map<String, List<ModelPart>> extra = new HashMap<>();
        /** A variant drawn by its extras alone. */
        boolean bare;
        /** Extras of the plate's variant, in the plate's colour. */
        private List<String> on = List.of();
        /** Extras of fitted roles, each with its own material's colour. */
        private final Map<String, Integer> fitted = new LinkedHashMap<>();
        /** Part scales from the plate's axes, applied after the wearer's pose is copied over. */
        private final Map<ModelPart, float[]> scales = new HashMap<>();
        int pass = EVERY_CUBE;
        /** The stud material's colour, or 0 on a piece without studs. */
        int studs;

        final int generation = GearGeo.generation();

        Gear(ModelPart root) {
            super(root);
            for (GearGeo.Extra e : GearGeo.extras().values())
                extra.put(e.name(), e.hosts().keySet().stream().map(host -> host(host).getChild(e.name())).toList());
        }

        private ModelPart host(String name) {
            return switch (name) {
                case "head" -> head;
                case "body" -> body;
                case "right_arm" -> rightArm;
                case "left_arm" -> leftArm;
                case "right_leg" -> rightLeg;
                default -> leftLeg;
            };
        }

        /** The sheet the variant's own extras are drawn from, or null. */
        ResourceLocation sheet() {
            return on.stream().map(GearGeo::sheet).filter(Objects::nonNull).findFirst().orElse(null);
        }

        void set(ItemStack stack, EquipmentSlot slot) {
            String slotName = slotName(slot);
            ModularDesign design = ModularStacks.design(stack);
            ModularDesign.Part plate = design == null ? null : design.part("P");
            var type = design == null ? null : ModularTypes.known(design.type());
            on = GearGeo.wears(slotName, plate == null ? "" : plate.variant());
            scales.clear();
            fitted.clear();
            pass = EVERY_CUBE;
            studs = 0;
            bare = plate != null && GearGeo.bare(slotName, plate.variant());
            if (plate == null || type == null)
                return;
            fit(type, plate, slot);
            for (ModularDesign.Part part : design.parts()) {
                var role = type.roles().get(part.role());
                if (role == null)
                    continue;
                int colour = 0xFF000000 | MaterialColors.of(part.material());
                if (role.name().equals(STUDS) && !bare)
                    studs = colour;
                for (String name : GearGeo.fitted(slotName, role.name()))
                    fitted.put(name, colour);
            }
            String look = slotName + " variant=" + plate.variant() + " plate=" + on + " fitted=" + fitted.keySet()
                    + " studs=" + Integer.toHexString(studs)
                    + " scales=" + scales.values().stream().map(java.util.Arrays::toString).toList();
            if (logged.size() < 200 && logged.add(look))
                Feedback.LOGGER.info("Worn armour: {}", look);
        }

        /**
         * The plate's drawn axes shape the worn piece: a taller crown, a wider chest, a longer leg stretch the host part
         * (its extras ride along), and a closed face opening or a high boot shaft adds the visor or the cuff. The lower
         * bounds keep the shell outside the wearer's skin, the upper ones keep legs out of the floor.
         */
        private void fit(ModularType type, ModularDesign.Part plate, EquipmentSlot slot) {
            var role = type.roles().get("P");
            if (role == null)
                return;
            switch (slot) {
                case HEAD -> {
                    float[] crown = {1f, scale(role, plate, "crown", 0.96f, 1.25f), 1f};
                    scales.put(head, crown);
                    scales.put(hat, crown);
                }
                case CHEST -> scales.put(body, new float[]{scale(role, plate, "width", 0.92f, 1.15f),
                        scale(role, plate, "torso_length", 0.85f, 1.25f), 1f});
                case LEGS -> {
                    float width = scale(role, plate, "width", 0.93f, 1.2f);
                    float[] leg = {width, scale(role, plate, "length", 0.85f, 1.04f), width};
                    scales.put(rightLeg, leg);
                    scales.put(leftLeg, leg);
                }
                default -> {
                }
            }
            // The fit rules add plates to a shell, which a bare variant does not have.
            for (GearGeo.Rule rule : bare ? List.<GearGeo.Rule>of() : GearGeo.rules()) {
                if (!rule.slot().equals(slotName(slot)))
                    continue;
                boolean in = band(role, plate, rule.axis()).equals(rule.band());
                if (in == rule.not())
                    continue;
                List<String> shown = new ArrayList<>(on);
                shown.removeAll(rule.remove());
                for (String n : rule.add())
                    if (!shown.contains(n))
                        shown.add(n);
                on = shown;
            }
        }

        void applyScales() {
            scales.forEach((part, k) -> {
                part.xScale *= k[0];
                part.yScale *= k[1];
                part.zScale *= k[2];
            });
        }

        private static String slotName(EquipmentSlot slot) {
            return switch (slot) {
                case HEAD -> "head";
                case CHEST -> "chest";
                case LEGS -> "legs";
                case FEET -> "feet";
                default -> "";
            };
        }

        private static float axisValue(ModularType.Role role, ModularDesign.Part plate, String name) {
            ModularType.Axis a = role.axes().get(name);
            return a == null ? 0f : plate.measures().axes().getOrDefault(name, a.def());
        }

        /** 1 at the axis's default, a little over or under at its ends, within the given bounds. */
        private static float scale(ModularType.Role role, ModularDesign.Part plate, String name, float least, float most) {
            ModularType.Axis a = role.axes().get(name);
            return a == null || a.def() <= 0f ? 1f : Mth.clamp(1f + 0.5f * (axisValue(role, plate, name) - a.def()) / a.def(), least, most);
        }

        private static String band(ModularType.Role role, ModularDesign.Part plate, String name) {
            ModularType.Axis a = role.axes().get(name);
            ModularType.Band b = a == null ? null : a.band(axisValue(role, plate, name));
            return b == null ? "" : b.name();
        }

        /**
         * Extras are vanilla cubes in the armour layer's UV space, so every pass draws them with its own buffer: no second
         * buffer, nothing flushed mid-render. The plate and stud layers draw vanilla's cubes alone; the gear and sheet layers
         * skip them and draw extras. Trim and glint follow the layers and cover everything.
         */
        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            if (pass == PLATE_LAYER || pass == STUD_LAYER) {
                show(List.of());
                super.renderToBuffer(pose, buffer, light, overlay, color);
                if (pass == STUD_LAYER)
                    pass = EVERY_CUBE;
                return;
            }
            ModelPart[] hosts = {head, hat, body, rightArm, leftArm, rightLeg, leftLeg};
            for (ModelPart p : hosts)
                p.skipDraw = pass != EVERY_CUBE || bare;
            if (pass == EVERY_CUBE) {
                Set<String> all = new HashSet<>(on);
                all.addAll(fitted.keySet());
                show(all);
                super.renderToBuffer(pose, buffer, light, overlay, color);
            } else {
                boolean own = pass == SHEET_LAYER;
                List<String> plain = on.stream().filter(n -> !fitted.containsKey(n) && (GearGeo.sheet(n) != null) == own).toList();
                if (!plain.isEmpty()) {
                    show(plain);
                    super.renderToBuffer(pose, buffer, light, overlay, color);
                }
                if (!own)
                    for (int tint : new HashSet<>(fitted.values())) {
                        show(fitted.keySet().stream().filter(n -> fitted.get(n) == tint).toList());
                        super.renderToBuffer(pose, buffer, light, overlay, tint);
                    }
            }
            for (ModelPart p : hosts)
                p.skipDraw = false;
        }

        private void show(Collection<String> names) {
            extra.forEach((name, parts) -> parts.forEach(part -> part.visible = names.contains(name)));
        }
    }

    private static Gear outer, inner;

    /** The sheet the sheet layer draws a worn stack from: the model was set up for that stack just before. */
    static ResourceLocation sheet(ItemStack stack) {
        Gear gear = stack.getItem() instanceof ArmorItem armour && armour.getEquipmentSlot() == EquipmentSlot.LEGS ? inner : outer;
        return gear == null ? null : gear.sheet();
    }

    /** Lets a modular armour piece draw as vanilla armour plus its extras. */
    public static final class Extension implements IClientItemExtensions {
        /** The plate's colour: vanilla only reads the dye component off items tagged dyeable, which a modular piece is not. */
        @Override
        public int getDefaultDyeColor(ItemStack stack) {
            var dyed = stack.get(DataComponents.DYED_COLOR);
            return dyed == null ? 0xFFFFFFFF : 0xFF000000 | dyed.rgb();
        }

        /** Vanilla asks this just before it draws each layer, which is how the model learns which cubes the pass wants. */
        @Override
        public int getArmorLayerTintColor(ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer, int layerIdx, int fallbackColor) {
            Gear gear = stack.getItem() instanceof ArmorItem armour && armour.getEquipmentSlot() == EquipmentSlot.LEGS ? inner : outer;
            int tint = IClientItemExtensions.super.getArmorLayerTintColor(stack, entity, layer, layerIdx, fallbackColor);
            if (gear == null)
                return layerIdx == STUD_LAYER ? 0 : tint;
            if (layerIdx == STUD_LAYER) {
                // A tint of 0 skips the layer, so the passes after it start from here.
                gear.pass = gear.studs == 0 ? EVERY_CUBE : STUD_LAYER;
                return gear.studs;
            }
            gear.pass = layerIdx;
            if (layerIdx == PLATE_LAYER && gear.bare || layerIdx == SHEET_LAYER && gear.sheet() == null)
                return 0;
            return tint;
        }

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            boolean legs = slot == EquipmentSlot.LEGS;
            if (GearGeo.root(legs) == null)
                return original;
            if (legs ? inner == null || inner.generation != GearGeo.generation() : outer == null || outer.generation != GearGeo.generation()) {
                Gear g = new Gear(GearGeo.root(legs));
                if (legs)
                    inner = g;
                else
                    outer = g;
            }
            Gear gear = legs ? inner : outer;
            gear.set(stack, slot);
            return gear;
        }

        /** The default copies the wearer's parts, scales included, over the model; the plate's own scales go on after. */
        @Override
        public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            Model model = IClientItemExtensions.super.getGenericArmorModel(entity, stack, slot, original);
            if (model instanceof Gear gear)
                gear.applyScales();
            return model;
        }
    }
}
