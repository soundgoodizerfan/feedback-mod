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
import io.github.soundgoodizerfan.feedback.compat.geckolib.GeoWorn;
import io.github.soundgoodizerfan.feedback.modular.item.HostLook;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FModular;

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
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;

/**
 * Worn modular armour on vanilla's own armour cubes (the same humanoid mesh, so it moves, sneaks and swings as vanilla's
 * does) with extra cubes for the plate's variant and for each fitted role. The extras are Blockbench geo files and the table a
 * JSON beside them ({@link GearGeo}); every extra rides vanilla parts, so nothing here animates by itself. The armour material
 * has six layers: vanilla's cubes in the variant's shell sheet; the extras drawn from the shared gear sheet, the variant's in
 * the plate's colour and each role's in its own material's colour; the variant's extras in the variant's sheet; vanilla's cubes
 * again in the stud overlay on a piece with studs; and, on a piece with an accent, the shell's and then the variant sheet's
 * accent overlay in the accent's colour. A bare variant has no shell, only its extras. An extra may ride a part the slot does
 * not armour (a coat's skirt on the legs): that part is shown for its extra alone. A plate that keeps another mod's look ({@link HostLook})
 * is drawn by that mod through {@link GeoWorn}, in the gear layer's pass, with the fitted roles' extras over it.
 */
public final class GearModels {

    private GearModels() {
    }

    /** The six armour layers, and every later pass (trim, glint), which covers cubes and extras alike. */
    private static final int PLATE_LAYER = 0, GEAR_LAYER = 1, SHEET_LAYER = 2, STUD_LAYER = 3, ACCENT_LAYER = 4, ACCENT_SHEET_LAYER = 5,
            EVERY_CUBE = -1;

    /** The roles whose material colours an overlay. */
    private static final String STUDS = "studs", ACCENT = "accent", UNDERLAYER = "underlayer";
    /** The extras of an exosuit frame that are the suit under the plate take the underlayer's colour (this dark when there is none). */
    private static final String SUIT = "exo_suit_", HOSE = "_hose", VAMBRACE = "_vambrace_", EXO_BRACER = "exo_bracer", VIEW = "view";

    /** Whether the wearer has a bracer curio on with its Curios render toggle on. */
    private static boolean bracerShown(LivingEntity wearer) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(wearer)
                .map(inv -> inv.findCurios(s -> s.is(FModular.curio("bracer"))).stream().anyMatch(r -> r.slotContext().visible()))
                .orElse(false);
    }
    static final int DEFAULT_SUIT = 0xFF2A3040;
    /** What a prototype exo piece is lashed together with ({@code prototype.*} in the looks table), in its own colours whatever the piece is made of. */
    private static final Map<String, Integer> LASHINGS = Map.of("prototype.wire", 0xFFD07A55, "prototype.tape", 0xFFCFC6A0, "prototype.plate", 0xFFC59C4A);
    /** Whether GeckoLib, which draws the armour of the mods whose look a converted piece keeps, is here ({@link GeoWorn}). */
    private static final boolean GECKOLIB = net.neoforged.fml.ModList.get().isLoaded("geckolib");
    /** One owner per zone: a chest's waist pieces cover the leggings', a knee cop covers the boot's cuff. */
    private static final Set<String> CHEST_WAIST = Set.of("breast_fauld", "brigandine_belt", "hauberk_belt", "lamellar_belt", "segmented_waist", "robe_sash");
    private static final Set<String> LEG_WAIST = Set.of("plain_belt", "chausse_belt", "trouser_sash", "skirt_band",
            "plain_hip_r", "plain_hip_l", "chausse_hip_r", "chausse_hip_l", "cuisse_r", "cuisse_l");
    private static final Set<String> KNEES = Set.of("knee_r", "knee_l", "poleyn_cop_r", "poleyn_cop_l");
    private static final Set<String> CUFFS = Set.of("cuff_r", "cuff_l");

    /** The variant a worn piece's plate draws as, empty for a stack that is no modular plate. */
    private static String variantOf(GearBuild.Fill plate) {
        if (plate == null)
            return "";
        // a plate made in its type's first shape records no variant: it wears the base variant's look
        return plate.variant().isEmpty() ? Gear.base(plate) : plate.variant();
    }

    /** The wearing socket's fill of a stack: "plate" on plain armour, "frame" on an exo piece. */
    private static GearBuild.Fill plateOf(GearBuild design) {
        var type = design == null ? null : GearData.known().types().get(design.type());
        return type == null ? null : design.fill(type.wearing());
    }

    /** The extras another worn slot draws from its variant and fitted roles. */
    private static Set<String> wornNames(LivingEntity wearer, EquipmentSlot slot) {
        GearBuild design = ModularStacks.build(wearer.getItemBySlot(slot));
        if (design == null)
            return Set.of();
        String slotName = Gear.slotName(slot);
        Set<String> names = new HashSet<>(GearGeo.wears(slotName, variantOf(plateOf(design))));
        for (String role : design.sockets().keySet())
            names.addAll(GearGeo.fitted(slotName, role));
        return names;
    }
    /** The tint of see-through glass: pale blue at a little under half opacity. */
    private static final int GLASS_TINT = 0x66A8D8F0;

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
        /** The socket each extra draws for ({@link PartTrace}), and the socket of the plate's own cubes. */
        private final Map<String, String> socketOf = new HashMap<>();
        private String wearing = "plate";
        /** Worn looks of the modules and plain parts an exo piece holds, each in its casing's or material's colour (drawn from {@link GearGeo#LOOKS}). */
        private final Map<String, Integer> looks = new LinkedHashMap<>();
        /** The looks that glow now, with their glow colour: drawn full bright. */
        private final Map<String, Integer> lit = new HashMap<>();
        /** Part scales from the plate's axes, applied after the wearer's pose is copied over. */
        private final Map<ModelPart, float[]> scales = new HashMap<>();
        int pass = EVERY_CUBE;
        /** The stud material's colour, or 0 on a piece without studs. */
        int studs;
        /** The accent material's colour, or 0 on a piece without one. */
        int accent;
        /** The accent's trim pattern (its plate's shape), or empty for a plain band. */
        String pattern = "";
        /** The colour of the suit's own cubes (the {@code exo_suit_} extras), the underlayer's material or a dark default; 0 when the variant has none. */
        int suit;
        /** The shell sheet of the plate's variant, or null. */
        private ResourceLocation shell;
        /** The sheet the glass is drawn from: the variant's own, the same the cutout pass draws the rest of its extras from. */
        private ResourceLocation glassSheet;
        /** The glass tint: the fitted pane's colour at a little under half opacity, else {@link #GLASS_TINT}. */
        private int glassTint = GLASS_TINT;

        final int generation = GearGeo.generation();

        // What the last set() was made from, so an unchanged piece is not set up again every frame. The model is one shared object per
        // layer: another wearer or piece changes the build or slot and so redoes it. A modular stack's component instance changes with any edit.
        private GearBuild lastDesign;
        private EquipmentSlot lastSlot;
        private int lastData = -1;
        /** Whether the last set() read the wearer's bracer toggle, and what it read. */
        private boolean bracerRead, bracerValue;
        /** Whether the last set() read the chest's suit state and charge (for the lit looks), and what it read. */
        private boolean litRead, litPowered, litCut;
        private boolean lastPrototype;
        private int litToggles;
        private int rebuilds;
        /** The other slot's build the last set() read for the one-owner-per-zone rules and the leggings' waist. */
        private GearBuild lastOther;

        private static GearBuild other(EquipmentSlot slot, LivingEntity wearer) {
            return switch (slot) {
                case LEGS -> ModularStacks.build(wearer.getItemBySlot(EquipmentSlot.CHEST));
                case FEET -> ModularStacks.build(wearer.getItemBySlot(EquipmentSlot.LEGS));
                default -> null;
            };
        }

        /** The other mod's piece this one is drawn as ({@link HostLook}), or empty; who wears it and how they move, for that mod's renderer. */
        private ItemStack host = ItemStack.EMPTY;
        private LivingEntity hostWearer;
        private EquipmentSlot hostSlot;
        GeoWorn.Motion motion = GeoWorn.Motion.STILL;

        private boolean bracer(LivingEntity wearer) {
            bracerRead = true;
            return bracerValue = bracerShown(wearer);
        }

        /** Whether what the last set() read off the wearer still reads the same. */
        private boolean wearerUnchanged(LivingEntity wearer) {
            if (bracerRead && bracerShown(wearer) != bracerValue)
                return false;
            if (litRead) {
                ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
                var state = io.github.soundgoodizerfan.feedback.suit.ExoSuit.state(chest);
                return state.toggles() == litToggles && state.cut() == litCut
                        && (!state.cut() && io.github.soundgoodizerfan.feedback.suit.ExoSuit.chargeShare(chest) > 0f) == litPowered;
            }
            return true;
        }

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

        void set(ItemStack stack, EquipmentSlot slot, LivingEntity wearer) {
            GearBuild design = ModularStacks.build(stack);
            hostWearer = wearer;
            hostSlot = slot;
            motion = GeoWorn.Motion.STILL;
            if (design != null && design == lastDesign && Prototypes.is(stack) == lastPrototype && slot == lastSlot && lastData == GearData.generation() && other(slot, wearer) == lastOther && wearerUnchanged(wearer)) {
                pass = EVERY_CUBE;
                return;
            }
            bracerRead = false;
            litRead = false;
            if (++rebuilds % 200 == 0)
                Feedback.LOGGER.debug("Worn armour model set up {} times ({})", rebuilds, slot);
            setUp(stack, slot, wearer, design);
            lastDesign = design;
            lastPrototype = Prototypes.is(stack);
            lastSlot = slot;
            lastOther = other(slot, wearer);
            lastData = GearData.generation();
        }

        private void setUp(ItemStack stack, EquipmentSlot slot, LivingEntity wearer, GearBuild design) {
            String slotName = slotName(slot);
            var type = design == null ? null : GearData.known().types().get(design.type());
            socketOf.clear();
            wearing = type == null ? "plate" : type.wearing();
            GearBuild.Fill plate = plateOf(design);
            String variant = variantOf(plate);
            on = GearGeo.wears(slotName, variant);
            on.forEach(n -> socketOf.put(n, wearing));
            // a fitted view's glass rides the profile's own sheet: one look per profile and shape (eyes on a full helm, a visor on a trapezoid)
            if (design != null && type != null)
                for (GearBuild.Fill part : design.sockets().getOrDefault(VIEW, List.of())) {
                    String shape = part.variant().isEmpty() ? base(part) : part.variant();
                    List<String> view = GearGeo.views(slotName, variant, shape);
                    if (!view.isEmpty()) {
                        on = new ArrayList<>(on);
                        on.addAll(view);
                        view.forEach(n -> socketOf.put(n, VIEW));
                    }
                }
            // a bracer worn with its render toggle on covers the forearm, so the chest's vambraces step aside (user 2026-12-08)
            if (slot == EquipmentSlot.CHEST && on.stream().anyMatch(n -> n.contains(VAMBRACE)) && bracer(wearer)) {
                on = on.stream().filter(n -> !n.contains(VAMBRACE)).toList();
                if (logged.size() < 400 && logged.add("vambraces hidden " + wearer.getStringUUID() + " " + variant))
                    Feedback.LOGGER.info("Worn armour: {} vambraces hidden under a shown bracer ({})", variant, wearer.getName().getString());
            }
            for (GearGeo.Stretch s : GearGeo.stretches())
                for (ModelPart part : extra.getOrDefault(s.extra(), List.of()))
                    if (part.hasChild(s.bone())) {
                        ModelPart bone = part.getChild(s.bone());
                        bone.xScale = bone.yScale = bone.zScale = 1f;
                    }
            scales.clear();
            fitted.clear();
            looks.clear();
            lit.clear();
            pass = EVERY_CUBE;
            studs = 0;
            accent = 0;
            pattern = "";
            suit = 0;
            glassTint = GLASS_TINT;
            shell = plate == null ? null : GearGeo.shell(slotName, variant);
            glassSheet = sheet();
            bare = plate != null && GearGeo.bare(slotName, variant);
            // A plate that keeps another mod's look has no cubes of its own: that mod draws it, and only what was fitted to it is drawn here.
            host = GECKOLIB ? HostLook.of(stack) : ItemStack.EMPTY;
            if (!host.isEmpty() && !GeoWorn.draws(wearer, host, slot, this))
                host = ItemStack.EMPTY;
            if (!host.isEmpty()) {
                on = List.of();
                shell = null;
                glassSheet = null;
                bare = true;
            }
            if (plate == null || type == null)
                return;
            int suitColour = DEFAULT_SUIT;
            fit(type, plate, slot);
            snug(slot, wearer);
            stretch(type, design, slotName);
            if (!host.isEmpty())
                scales.clear();
            for (var entry : design.sockets().entrySet()) for (GearBuild.Fill part : entry.getValue()) {
                String name = entry.getKey();
                int colour = 0xFF000000 | MaterialColors.of(part);
                if (name.equals(STUDS) && !bare)
                    studs = colour;
                if (name.equals(ACCENT)) {
                    accent = colour;
                    pattern = part.variant();
                }
                if (name.equals(UNDERLAYER))
                    suitColour = colour;
                if (name.equals(VIEW))
                    glassTint = (colour & 0xFFFFFF) | 0x66000000;
                // a chest's glass (the reactor core) shows the battery bay's metal, stronger than a pane so the colour reads (user 2026-12-08)
                if (name.equals("battery_bay") && slot == EquipmentSlot.CHEST)
                    glassTint = (colour & 0xFFFFFF) | 0xAA000000;
                for (String fit : GearGeo.fitted(slotName, name)) {
                    fitted.put(fit, colour);
                    socketOf.put(fit, name);
                }
            }
            if (slot == EquipmentSlot.LEGS && wornNames(wearer, EquipmentSlot.CHEST).stream().anyMatch(CHEST_WAIST::contains))
                on = on.stream().filter(n -> !LEG_WAIST.contains(n)).toList();
            if (slot == EquipmentSlot.FEET && wornNames(wearer, EquipmentSlot.LEGS).stream().anyMatch(KNEES::contains))
                on = on.stream().filter(n -> !CUFFS.contains(n)).toList();
            if (on.stream().anyMatch(n -> n.startsWith(SUIT)))
                suit = suitColour;
            if (design.type().getPath().startsWith("exo_"))
                looks(design, type, slotName, wearer, Prototypes.is(stack));
            if (logged.size() < 200) {
                String look = slotName + " variant=" + variant + " plate=" + on + " fitted=" + fitted.keySet()
                        + " suit=" + Integer.toHexString(suit) + " glass=" + on.stream().filter(GearGeo::glass).toList() + " studs=" + Integer.toHexString(studs) + " accent=" + Integer.toHexString(accent) + " shell=" + shell
                        + " host=" + (host.isEmpty() ? "none" : host.getItem()) + " scales=" + scales.values().stream().map(java.util.Arrays::toString).toList();
                if (logged.add(look))
                    Feedback.LOGGER.info("Worn armour: {}", look);
            }
        }

        /**
         * The worn looks of what an exo piece holds: each upgrade slot's module draws its mechanism (and, where the table has them, its
         * mount's kind and its other filled roles, a program's card) in its casing's colour, a second module of one mechanism its offset copy;
         * the piece's own plain parts and battery bay draw theirs in their material's. A prototype's lashings go over them. A glowing look is lit while its switch is on.
         */
        private void looks(GearBuild design, GearType type, String slotName, LivingEntity wearer, boolean prototype) {
            Map<String, Integer> seen = new HashMap<>();
            for (var entry : design.sockets().entrySet()) for (GearBuild.Fill part : entry.getValue()) {
                String roleName = entry.getKey();
                if (!roleName.startsWith("upgrade")) {
                    // an exo bracer steps aside under a shown bracer curio, as the frame's vambraces do
                    if (roleName.equals(EXO_BRACER) && bracer(wearer))
                        continue;
                    // a plain part or addon draws under its role, a shaped one also under its shape, a banded axis under its band (a crest's height)
                    int colour = 0xFF000000 | MaterialColors.of(part);
                    plainLook(slotName, roleName, colour, roleName);
                    // a part in its base shape records no variant: it draws as the base (a round pauldron)
                    String shape = part.variant().isEmpty() ? base(part) : part.variant();
                    if (!shape.isEmpty())
                        plainLook(slotName, roleName + "." + shape, colour, roleName);
                    var view = GearBake.View.of(part, GearData.known());
                    if (view != null)
                        for (var a : view.axes().entrySet()) {
                            GearAxis.Band band = a.getValue().band(view.axis(a.getKey()));
                            if (band != null)
                                plainLook(slotName, roleName + "." + band.name(), colour, roleName);
                        }
                    continue;
                }
                if (part.held().isEmpty())
                    continue;
                GearBuild md = ModularStacks.build(part.held());
                if (md == null)
                    continue;
                String mech = null;
                int casing = DEFAULT_SUIT;
                List<String> keys = new ArrayList<>();
                for (var mentry : md.sockets().entrySet()) for (GearBuild.Fill mp : mentry.getValue()) {
                    String mrName = mentry.getKey();
                    if (mrName.equals("module_casing"))
                        casing = 0xFF000000 | MaterialColors.of(mp);
                    else if (mrName.startsWith("module_") && !GearGeo.looks(slotName, mrName, false).isEmpty()) {
                        mech = mrName;
                        String shape = mp.variant().isEmpty() ? base(mp) : mp.variant();
                        if (!shape.isEmpty())
                            keys.add(mech + "." + shape);
                    } else if (!mrName.equals("wiring"))
                        keys.add("." + mrName);
                }
                if (mech == null)
                    continue;
                boolean second = seen.merge(mech, 1, Integer::sum) == 2;
                List<String> all = new ArrayList<>(List.of(mech));
                for (String k : keys)
                    all.add(k.startsWith(".") ? mech + k : k);
                for (String k : all)
                    for (String n : GearGeo.looks(slotName, k, second)) {
                        looks.put(n, casing);
                        socketOf.put(n, entry.getKey());
                    }
            }
            if (prototype)
                LASHINGS.forEach((key, colour) -> plainLook(slotName, key, colour, wearing));
            if (looks.isEmpty())
                return;
            ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
            var state = io.github.soundgoodizerfan.feedback.suit.ExoSuit.state(chest);
            boolean powered = !state.cut() && io.github.soundgoodizerfan.feedback.suit.ExoSuit.chargeShare(chest) > 0f;
            litRead = true;
            litToggles = state.toggles();
            litCut = state.cut();
            litPowered = powered;
            for (String n : looks.keySet()) {
                GearGeo.Glow g = GearGeo.glow(n);
                if (g == null || !powered)
                    continue;
                if (g.when() == null || state.on(g.when()))
                    lit.put(n, g.tint());
            }
            // debug (worn module looks): what each worn piece draws for its modules and parts, and what glows
            if (logged.size() < 400) {
                String line = slotName + " " + looks.keySet() + " lit=" + lit.keySet();
                if (logged.add(line))
                    Feedback.LOGGER.info("Worn looks: {}", line);
            }
        }

        /** The looks a slot draws for a plain part's key, in its material's colour, less an addon's copy of cubes its frame already draws. */
        private void plainLook(String slotName, String key, int colour, String socket) {
            for (String n : GearGeo.looks(slotName, key, false)) {
                String source = GearGeo.hiddenBy(n);
                if (source == null || !on.contains(source)) {
                    looks.put(n, colour);
                    socketOf.put(n, socket);
                }
            }
        }

        /**
         * The plate's drawn axes shape the worn piece: a taller crown, a wider chest, a longer leg stretch the host part
         * (its extras ride along), and a closed face opening or a high boot shaft adds the visor or the cuff. The bounds
         * keep the shell outside the wearer's skin, hips covered, and leggings inside boots.
         */
        private void fit(GearType type, GearBuild.Fill fill, EquipmentSlot slot) {
            var role = GearBake.View.of(fill, GearData.known());
            if (role == null)
                return;
            var plate = role;
            switch (slot) {
                case HEAD -> {
                    float[] crown = {1f, scale(role, plate, "crown", 0.96f, 1.25f), 1f};
                    scales.put(head, crown);
                    scales.put(hat, crown);
                }
                case CHEST -> scales.put(body, torso(role));
                case LEGS -> {
                    float width = scale(role, plate, "width", 0.97f, 1.06f);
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

        /** The torso scale a chest plate's axes ask for. */
        private static float[] torso(GearBake.View role) {
            return new float[]{scale(role, role, "width", 0.96f, 1.15f), scale(role, role, "torso_length", 0.95f, 1.08f), 1f};
        }

        /**
         * Draws the shell and its extras in toward the player's own shape instead of vanilla's armour padding (1 px, 0.5 on
         * leggings): girth only, so no gap opens between parts. The factors keep every layer outside the skin's second
         * layer and leggings &lt; chest and boots. Leggings' waist follows the worn chest's torso, the two sharing that body.
         */
        private void snug(EquipmentSlot slot, LivingEntity wearer) {
            switch (slot) {
                case HEAD -> {
                    // inside the skin's hat layer, which HatLayer hides under a helmet
                    girth(head, 0.88f, 0.88f);
                    girth(hat, 0.88f, 0.88f);
                }
                case CHEST -> {
                    girth(body, 0.90f, 0.82f);
                    girth(rightArm, 0.82f, 0.82f);
                    girth(leftArm, 0.82f, 0.82f);
                    // only the chest's own skirts draw on the legs
                    girth(rightLeg, 0.85f, 0.85f);
                    girth(leftLeg, 0.85f, 0.85f);
                }
                case LEGS -> {
                    girth(rightLeg, 0.95f, 0.95f);
                    girth(leftLeg, 0.95f, 0.95f);
                    var chest = plateOf(ModularStacks.build(wearer.getItemBySlot(EquipmentSlot.CHEST)));
                    var role = chest == null ? null : GearBake.View.of(chest, GearData.known());
                    if (role != null) {
                        scales.put(body, torso(role));
                        girth(body, 0.95f, 0.94f); // inside the chest's shell
                    }
                }
                case FEET -> {
                    girth(rightLeg, 0.87f, 0.87f);
                    girth(leftLeg, 0.87f, 0.87f);
                }
                default -> {
                }
            }
        }

        private void girth(ModelPart part, float x, float z) {
            float[] k = scales.getOrDefault(part, new float[]{1f, 1f, 1f});
            scales.put(part, new float[]{k[0] * x, k[1], k[2] * z});
        }

        /** The plate's axes stretch the bones of the extras it wears (a thicker sole), each along its own dimension. */
        private void stretch(GearType type, GearBuild design, String slotName) {
            for (GearGeo.Stretch s : GearGeo.stretches()) {
                // the axis is the plate's (a boot's sole), else another part's (a helm view's glass area)
                GearBake.View role = null;
                for (var entry : design.sockets().entrySet())
                    for (GearBuild.Fill p : entry.getValue()) {
                        var r = GearBake.View.of(p, GearData.known());
                        if (r != null && r.axes().containsKey(s.axis()) && (role == null || entry.getKey().equals(type.wearing())))
                            role = r;
                    }
                if (role == null)
                    continue;
                GearAxis a = role.axes().get(s.axis());
                if (!s.slot().equals(slotName) || !on.contains(s.extra()) || a == null || a.max() <= a.min())
                    continue;
                float k = Mth.lerp(Mth.clamp((axisValue(role, s.axis()) - a.min()) / (a.max() - a.min()), 0f, 1f), s.from(), s.to());
                for (ModelPart part : extra.getOrDefault(s.extra(), List.of()))
                    if (part.hasChild(s.bone())) {
                        ModelPart bone = part.getChild(s.bone());
                        switch (s.dim()) {
                            case 0 -> bone.xScale = k;
                            case 1 -> bone.yScale = k;
                            default -> bone.zScale = k;
                        }
                    }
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

        private static float axisValue(GearBake.View role, String name) {
            GearAxis a = role.axes().get(name);
            return a == null ? 0f : role.fill().axes().getOrDefault(name, a.def());
        }

        /** The name of the first (standard) shape of a part: what a part made in it, recording no variant, wears. */
        private static String base(GearBuild.Fill fill) {
            GearPart part = GearData.known().parts().get(fill.part());
            return part == null || part.variants().isEmpty() ? "" : part.variants().getFirst().name();
        }

        /** 1 at the axis's default, a little over or under at its ends, within the given bounds. */
        private static float scale(GearBake.View role, GearBake.View plate, String name, float least, float most) {
            GearAxis a = role.axes().get(name);
            return a == null || a.def() <= 0f ? 1f : Mth.clamp(1f + 0.5f * (axisValue(role, name) - a.def()) / a.def(), least, most);
        }

        private static String band(GearBake.View role, GearBake.View plate, String name) {
            GearAxis a = role.axes().get(name);
            GearAxis.Band b = a == null ? null : a.band(axisValue(role, name));
            return b == null ? "" : b.name();
        }

        /**
         * Extras are vanilla cubes in the armour layer's UV space, so every pass draws them with its own buffer: no second
         * buffer, nothing flushed mid-render. The plate, stud and accent layers draw vanilla's cubes alone; the others skip
         * them and draw extras. Trim and glint follow the layers and cover everything.
         */
        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            if (pass == PLATE_LAYER || pass == STUD_LAYER || pass == ACCENT_LAYER) {
                PartTrace.part(pass == STUD_LAYER ? STUDS : pass == ACCENT_LAYER ? ACCENT : wearing);
                show(List.of());
                super.renderToBuffer(pose, buffer, light, overlay, color);
                PartTrace.part(null);
                return;
            }
            if (pass == EVERY_CUBE) {
                Set<String> all = new HashSet<>(on);
                all.addAll(fitted.keySet());
                List<String> clear = glassSheet == null ? List.of() : on.stream().filter(n -> !fitted.containsKey(n) && GearGeo.glass(n)).toList();
                all.removeAll(clear);
                draw(all, bare, pose, buffer, light, overlay, color);
                glaze(clear, pose, light, overlay);
                PartTrace.part(null);
                return;
            }
            boolean own = pass != GEAR_LAYER;
            List<String> plain = on.stream().filter(n -> !fitted.containsKey(n) && (GearGeo.sheet(n) != null) == own).toList();
            // The suit's cubes take the underlayer's colour, and glass is drawn through a translucent buffer of its own.
            List<String> suited = own && suit != 0 ? plain.stream().filter(n -> n.startsWith(SUIT)).toList() : List.of();
            List<String> glazed = own ? plain.stream().filter(GearGeo::glass).toList() : List.of();
            List<String> opaque = plain.stream().filter(n -> !suited.contains(n) && !glazed.contains(n)).toList();
            if (!opaque.isEmpty())
                draw(opaque, true, pose, buffer, light, overlay, color);
            // Suit hoses take the trim's colour when there is a trim (user 2026-12-08), else the underlayer's like the rest of the suit.
            List<String> hosed = accent == 0 ? List.of() : suited.stream().filter(n -> n.endsWith(HOSE)).toList();
            List<String> unhosed = suited.stream().filter(n -> !hosed.contains(n)).toList();
            if (!unhosed.isEmpty())
                draw(unhosed, true, pose, buffer, light, overlay, suit);
            if (!hosed.isEmpty())
                draw(hosed, true, pose, buffer, light, overlay, accent);
            if (!glazed.isEmpty() && glassSheet != null)
                glaze(glazed, pose, light, overlay);
            if (!own)
                for (int tint : new HashSet<>(fitted.values()))
                    draw(fitted.keySet().stream().filter(n -> fitted.get(n) == tint).toList(), true, pose, buffer, light, overlay, tint);
            if (pass == GEAR_LAYER && !looks.isEmpty())
                drawLooks(pose, light, overlay);
            // last in its pass: the host's renderer takes buffers of its own, which spends this one
            if (pass == GEAR_LAYER && !host.isEmpty())
                GeoWorn.draw(hostWearer, host, hostSlot, this, pose, light, motion);
            // The last layer: the passes after it cover everything.
            if (pass == ACCENT_SHEET_LAYER)
                pass = EVERY_CUBE;
            // what the renderer draws next (the body, a name) belongs to no part
            PartTrace.part(null);
        }

        /**
         * Draws glass extras see-through, pale and under half opaque, through a translucent buffer of their own, flushed at once: the
         * armour layer's own buffer cannot blend, and a buffer left for the world's end flush never shows in a preview screen.
         */
        private void glaze(List<String> names, PoseStack pose, int light, int overlay) {
            if (names.isEmpty() || glassSheet == null)
                return;
            var source = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource();
            var type = net.minecraft.client.renderer.RenderType.entityTranslucent(glassSheet);
            draw(names, true, pose, PartTrace.source(source).getBuffer(type), light, overlay, glassTint);
            source.endBatch(type);
        }

        /**
         * Draws the worn looks from their own sheet through a buffer of their own, flushed at once (as {@link #glaze} does), so no trim or
         * accent pass covers them; a lit look is drawn full bright in its glow colour.
         */
        private void drawLooks(PoseStack pose, int light, int overlay) {
            var source = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource();
            var type = net.minecraft.client.renderer.RenderType.armorCutoutNoCull(GearGeo.LOOKS);
            VertexConsumer buffer = PartTrace.source(source).getBuffer(type);
            Map<Integer, List<String>> plain = new HashMap<>(), glowing = new HashMap<>();
            looks.forEach((n, c) -> (lit.containsKey(n) ? glowing.computeIfAbsent(lit.get(n), k -> new ArrayList<>()) : plain.computeIfAbsent(c, k -> new ArrayList<>())).add(n));
            plain.forEach((c, names) -> draw(names, true, pose, buffer, light, overlay, c));
            glowing.forEach((c, names) -> draw(names, true, pose, buffer, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, overlay, c));
            source.endBatch(type);
            // A trimmed look (a pauldron) takes the piece's trim over it: the looks sheet's accent overlay in the trim's pattern and colour.
            List<String> trimmed = accent == 0 ? List.of() : looks.keySet().stream().filter(GearGeo::trimmed).toList();
            if (!trimmed.isEmpty()) {
                var trim = net.minecraft.client.renderer.RenderType.armorCutoutNoCull(GearGeo.accent(GearGeo.LOOKS, pattern));
                draw(trimmed, true, pose, PartTrace.source(source).getBuffer(trim), light, overlay, accent);
                source.endBatch(trim);
            }
        }

        /** Draws the named extras, with or without vanilla's own cubes on the parts the slot shows. */
        private void draw(Collection<String> names, boolean extrasOnly, PoseStack pose, VertexConsumer buffer, int light,
                int overlay, int color) {
            if (!PartTrace.active()) {
                drawNow(names, extrasOnly, pose, buffer, light, overlay, color);
                return;
            }
            // Traced: the plate's own cubes, then the extras of each socket on their own, so each draws for its part.
            if (!extrasOnly) {
                PartTrace.part(wearing);
                drawNow(List.of(), false, pose, buffer, light, overlay, color);
            }
            Map<String, List<String>> bySocket = new LinkedHashMap<>();
            for (String n : names)
                bySocket.computeIfAbsent(socketOf.getOrDefault(n, wearing), k -> new ArrayList<>()).add(n);
            bySocket.forEach((socket, group) -> {
                PartTrace.part(socket);
                drawNow(group, true, pose, buffer, light, overlay, color);
            });
            PartTrace.part(null);
        }

        private void drawNow(Collection<String> names, boolean extrasOnly, PoseStack pose, VertexConsumer buffer, int light,
                int overlay, int color) {
            show(names);
            ModelPart[] hosts = {head, hat, body, rightArm, leftArm, rightLeg, leftLeg};
            Set<ModelPart> ridden = new HashSet<>();
            for (String name : names)
                for (ModelPart part : extra.getOrDefault(name, List.of()))
                    for (ModelPart host : hosts)
                        if (!host.visible && host.hasChild(name) && host.getChild(name) == part)
                            ridden.add(host);
            for (ModelPart p : hosts)
                p.skipDraw = extrasOnly || ridden.contains(p);
            ridden.forEach(p -> p.visible = true);
            super.renderToBuffer(pose, buffer, light, overlay, color);
            ridden.forEach(p -> p.visible = false);
            for (ModelPart p : hosts)
                p.skipDraw = false;
        }

        private void show(Collection<String> names) {
            extra.forEach((name, parts) -> parts.forEach(part -> part.visible = names.contains(name)));
        }
    }

    private static Gear outer, inner;

    /** The texture a worn stack's layer is drawn from, or null for the layer's own: the model was set up for that stack just before. */
    static ResourceLocation texture(ItemStack stack, String layer) {
        Gear gear = of(stack);
        if (gear == null)
            return null;
        ResourceLocation out;
        if (layer.contains("/" + FModular.ARMOUR_ACCENT_SHEET_LAYER + "_"))
            out = GearGeo.accent(gear.sheet(), gear.pattern);
        else if (layer.contains("/" + FModular.ARMOUR_ACCENT_LAYER + "_"))
            out = GearGeo.accent(gear.shell, gear.pattern);
        else if (layer.contains("/" + FModular.ARMOUR_SHEET_LAYER + "_"))
            out = gear.sheet();
        else
            out = layer.contains("/" + FModular.ARMOUR_SHELL_LAYER + "_layer_") ? gear.shell : null;
        return out;
    }

    private static Gear of(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armour && armour.getEquipmentSlot() == EquipmentSlot.LEGS ? inner : outer;
    }

    /** Our helmets sit closer than the skin's hat layer, so that layer is not drawn under one. */
    @net.neoforged.fml.common.EventBusSubscriber(modid = io.github.soundgoodizerfan.feedback.Feedback.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
    static final class HatLayer {
        /** PlayerRenderer resets part visibility before this event, every frame, so nothing needs restoring. */
        @net.neoforged.bus.api.SubscribeEvent
        static void hide(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
            if (ModularStacks.build(event.getEntity().getItemBySlot(EquipmentSlot.HEAD)) != null) {
                event.getRenderer().getModel().hat.visible = false;
            }
        }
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
            Gear gear = of(stack);
            int tint = IClientItemExtensions.super.getArmorLayerTintColor(stack, entity, layer, layerIdx, fallbackColor);
            if (gear == null)
                return layerIdx >= STUD_LAYER ? 0 : tint;
            int colour = switch (layerIdx) {
                case PLATE_LAYER -> gear.bare ? 0 : tint;
                case SHEET_LAYER -> gear.sheet() == null ? 0 : tint;
                case STUD_LAYER -> gear.studs;
                case ACCENT_LAYER -> gear.shell == null || gear.bare ? 0 : gear.accent;
                case ACCENT_SHEET_LAYER -> gear.sheet() == null ? 0 : gear.accent;
                default -> tint;
            };
            // A tint of 0 skips the layer, so the passes after a skipped last layer cover everything.
            gear.pass = colour == 0 ? EVERY_CUBE : layerIdx;
            return colour;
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
            gear.set(stack, slot, entity);
            return gear;
        }

        /** Vanilla asks this once the model is set up and before any layer is drawn. */
        @Override
        public void setupModelAnimations(LivingEntity entity, ItemStack stack, EquipmentSlot slot, Model model, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (model instanceof Gear gear)
                gear.motion = new GeoWorn.Motion(limbSwing, limbSwingAmount, partialTick, netHeadYaw, headPitch);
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
