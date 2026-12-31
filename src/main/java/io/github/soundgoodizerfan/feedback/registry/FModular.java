// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularItem;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Modular tools, weapons and armour: the two components, the one recipe and one item per type
 *. An item has to exist before any datapack does, so the
 * list of types is here; what each is -- its roles, patterns and geometry -- is
 * {@code data/feedback/modular_type/<id>.json}, and the item's registry path is the type's id.
 */
public final class FModular {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Feedback.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Feedback.MOD_ID);

    /** What the item was put together as: its type and the part in each socket, nothing derived. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild>> BUILD =
            COMPONENTS.register("gear_build", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.STREAM_CODEC)
                    .build());

    /** What a part item is: one fill, its part, materials, shape and what was done to it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill>> FILL =
            COMPONENTS.register("gear_fill", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill.STREAM_CODEC)
                    .build());

    /** The other drafts pinned beside a blueprint's own build when it was printed (at most {@code BlueprintTableMenu.MAX_VARIANTS}); the Blueprint Table puts them back as pins. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild>>> VARIANTS =
            COMPONENTS.register("blueprint_variants", () -> DataComponentType.<java.util.List<io.github.soundgoodizerfan.feedback.modular.schema.GearBuild>>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.CODEC.listOf())
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    /** A blueprint's title and designer; an item made to a blueprint carries it too (see {@code BlueprintCredit}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit>> CREDIT =
            COMPONENTS.register("blueprint_credit", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit.STREAM_CODEC)
                    .build());

    /** How well the item fit when it was built: the fit figure and the durability head start, kept apart (see {@code ModularFit}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.type.ModularFit.Fit>> FIT =
            COMPONENTS.register("modular_fit", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.type.ModularFit.Fit>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.type.ModularFit.Fit.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.type.ModularFit.Fit.STREAM_CODEC)
                    .build());

    /** A thing built without its volume ({@code modular/treatise/Prototypes}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.modular.treatise.Prototype>> PROTOTYPE =
            COMPONENTS.register("prototype", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.modular.treatise.Prototype>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.treatise.Prototype.CODEC)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(io.github.soundgoodizerfan.feedback.modular.treatise.Prototype.CODEC))
                    .build());

    /** A die cut first by hand by a maker without its volume ({@code process/DieCutting}): the volume the Engineering Table writes up from it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DIE_PROOF = COMPONENTS.register("die_proof",
            () -> DataComponentType.<String>builder().persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8).build());

    /** The quality of a treatise's notes, 0 to 1, from how well its specimen was read; it adds start levels to what is assembled with the volume held. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> NOTES =
            COMPONENTS.register("treatise_notes", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.floatRange(0f, 1f)).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT).build());

    /** What an instrument read off the item and stamped on it: key to the figure as it was then ({@code Measured}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<String, Float>>> MEASURED =
            COMPONENTS.register("measured", () -> DataComponentType.<java.util.Map<String, Float>>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.modular.bench.Measured.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.modular.bench.Measured.STREAM_CODEC)
                    .build());

    /** What that design makes, baked once and again at each step of wear. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ModularFigures>> FIGURES =
            COMPONENTS.register("modular_figures", () -> DataComponentType.<ModularFigures>builder()
                    .persistent(ModularFigures.CODEC)
                    .networkSynchronized(ModularFigures.STREAM_CODEC)
                    .build());

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Feedback.MOD_ID);

    /** Makes whatever a loot table generates modular, if it was vanilla's. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.modular.item.ModularEvents.ConvertLoot>> CONVERT_LOOT =
            LOOT_MODIFIERS.register("convert_vanilla", () -> io.github.soundgoodizerfan.feedback.modular.item.ModularEvents.ConvertLoot.CODEC);
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.crop.SeedLoot>> CROP_SEEDS_LOOT =
            LOOT_MODIFIERS.register("crop_seeds", () -> io.github.soundgoodizerfan.feedback.crop.SeedLoot.CODEC);

    /** Adds a suit module plan to a chest. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints.Loot>> MODULE_PLAN_LOOT =
            LOOT_MODIFIERS.register("module_plan", () -> io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints.Loot.CODEC);

    /** Adds a starter-design blueprint to a village chest. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints.StarterLoot>> STARTER_BLUEPRINT_LOOT =
            LOOT_MODIFIERS.register("starter_blueprint", () -> io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints.StarterLoot.CODEC);
    public static final net.neoforged.neoforge.registries.DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.modular.prep.DishCardLoot>> DISH_CARD_LOOT =
            LOOT_MODIFIERS.register("dish_card", () -> io.github.soundgoodizerfan.feedback.modular.prep.DishCardLoot.CODEC);

    /** Adds a gun blueprint from the pool to a chest. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.Loot>> GUN_BLUEPRINT_LOOT =
            LOOT_MODIFIERS.register("gun_blueprint", () -> io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.Loot.CODEC);

    /** Adds an Apotheosis-affixed early gun to a chest (Apotheosis loaded only; the modifier's conditions say which chests and how often). */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicGuns.Cache>> AFFIXED_GUN_LOOT =
            LOOT_MODIFIERS.register("affixed_gun", () -> io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicGuns.Cache.CODEC);

    /**
     * One item per kind of shaped part, any material ({@code process/MadeOf}). Which part a type's
     * role takes, and the shape it is laid in, is the type's data; the item has to exist first.
     */
    public static final java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem>> PARTS = java.util.stream.Stream.of(
            "pickaxe_head", "axe_head", "shovel_head", "hoe_head", "sickle_head", "hammer_head",
            "blade",
            "respirator_face", "filter_cartridge", "air_cylinder", "objective_lens", "eyepiece_lens", "telescope_tube",
            "caster_tank", "caster_nozzle", "caster_receiver", "caster_valve", "caster_pump", "caster_pilot",
            "helmet_plate", "chestplate_plate", "leggings_plate", "boots_plate", "exo_helm_frame", "exo_chest_frame", "exo_legs_frame", "exo_boots_frame", "exo_gloves_frame", "armour_studs", "armour_lining", "armour_trim",
            "tool_tip", "tool_binding", "sword_guard", "shield_rim", "crossbow_prod", "bow_limbs", "shield_face",
            "gun_barrel", "gun_grip", "receiver", "slide", "bolt", "trigger_group", "cylinder", "magazine_tube",
            "thruster_nozzle", "jet_compressor", "jet_nozzle", "saw_blade", "file_head", "driver_bit", "drill_tip", "pry_head","thermo_leg", "thermo_wire", "shears_blade", "suppressor", "muzzle_brake", "eddy_sleeve", "thermal_sleeve", "counterweight", "resonance_weight", "bipod", "bayonet", "selector_switch", "relief_vent", "charge_fuse", "machine_bearing", "engine_block", "piston_set", "crankshaft", "cylinder_head", "spark_plug", "gear_set", "synchro_ring", "gearbox_case", "prop_hub", "prop_blades", "tool_pommel", "charge_casing", "charge_primer", "obturator", "hydraulic_buffer", "lit_reticle", "magnetic_sear", "barrel_shroud", "sight", "gun_stock", "foregrip", "belt_feed", "box_feed", "ceramic_bowl", "ceramic_plate", "wooden_skewer", "glove_body", "backpack_shell", "bed_mattress", "bed_frame", "metacarpal_plate", "vial_body", "spatula_blade", "spoon_bowl", "battery_plates", "machine_frame", "machine_winding", "machine_housing", "belt_band", "rack_frame", "rack_shelf", "module_casing", "module_wiring", "module_optic", "module_thermal", "module_plating", "module_actuator", "module_spring", "module_tread", "module_thruster", "module_coil", "module_dispenser", "module_heatpump", "module_mask", "module_winch", "module_blade", "module_mount", "module_program", "exo_pauldron", "exo_bracer_body", "sprung_plate", "blast_chamber", "line_launcher", "exo_toe_cap", "exo_faceplate", "exo_belt", "exo_crest", "exo_view", "spring_gun_barrel", "spring_gun_receiver", "launcher_seat", "vessel_shell", "exchanger_core", "tank_shell", "wheel_rim", "cell_anode", "lamp_filament", "pump_impeller", "compressor_rotor", "piston_cylinder", "piston_rod", "note_body", "noisemaker", "second_noisemaker", "burner_nozzle", "crank_arm", "magnet_core", "store_core", "crucible_shell", "centrifuge_rotor", "tray_deck", "coil_element", "motor_winding", "jar_glass", "pulse_seat", "heat_governor", "hold_trigger", "pump_charge", "shock_lead", "tether_lead", "heat_sink", "beam_lens", "zoom_coil", "heat_gauge", "flywheel_disc", "boiler_shell", "tube_envelope", "tube_cathode", "tube_grid", "tube_plate", "resonator_crystal", "resonator_electrode", "lattice_body", "lattice_frame", "robot_chassis", "robot_drive", "robot_head", "robot_sensor", "robot_loader", "robot_radio", "antenna_whip",
            "spellbook_cover", "spellbook_pages", "spellbook_clasp", "spellbook_ribbons", "spellbook_inlay", "staff_rod", "staff_focus", "staff_butt","waist_band", "belt_buckle", "bracer_shell", "backplate_slab", "cloak_cloth", "cowl_cloth", "overgarment_cloth", "scarf_cloth", "spectacle_frame", "quiver_case", "instrument_case", "instrument_dial", "pendant_setting", "circlet_band", "mask_shell", "ring_band", "bangle_band", "strand_clasp", "charm_body", "ornament_crest", "ornament_frame", "roll_body", "die_blank", "welding_die_blank", "lathe_blank", "drill_blank", "wheel_blank")
            .map(id -> ITEMS.registerItem(id, io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem::new))
            .toList();

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularShield> SHIELD = ITEMS.register("shield",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularShield(ModularStacks.properties()));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularBow> BOW = ITEMS.register("bow",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularBow(ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow> CROSSBOW = ITEMS.register("crossbow",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow(ModularStacks.properties()));
    /** A spring-piston air gun: a gas gun, not yet a {@code GunItem}. Cocked by hand, throws a metal pellet. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularCaster> CASTER = ITEMS.register("caster",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularCaster(ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun> ELECTRIC_GUN = ITEMS.register("electric_gun",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularElectricGun(ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularLauncher> LAUNCHER = ITEMS.register("launcher",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularLauncher(ModularStacks.properties()));
    /** A placed explosive made of a casing and its filler (guns spec 13.4a). Not a tool: no durability. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.weapon.ModularCharge> CHARGE = ITEMS.register("charge",
            () -> new io.github.soundgoodizerfan.feedback.weapon.ModularCharge(new Item.Properties().stacksTo(16)));

    /** A meal of foods laid by hand in a bowl or on a plate, soup included: modular, baked at each food laid, eaten as vanilla food. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> DISH = ITEMS.register("dish",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> SKEWER = ITEMS.register("skewer",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));
    /** A dish whose container is a baked flatbread, a food and not a shaped part. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> WRAP = ITEMS.register("wrap",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));

    /** A dish laid on a slice of bread, closed by a second one. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> SANDWICH = ITEMS.register("sandwich",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));

    /** A dish of a pastry crust, its filling and an optional pastry laid last to close it, baked whole. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> PIE = ITEMS.register("pie",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));

    /** A dish of a dough, whatever is worked into it and a shape, baked whole. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishItem> BREAD = ITEMS.register("bread",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishItem(new Item.Properties().stacksTo(io.github.soundgoodizerfan.feedback.modular.prep.ForeignDishes.MAX_STACK)));

    /** Every tool held by a haft (pick, axe, shovel, hoe, sword, spear, maul, sickle, cleaver, hammer, knife, file, screwdriver): one item, whose faces decide what it does. Item id and type id are one. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularHafted> HAFTED_TOOL = ITEMS.register("hafted_tool",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularHafted(ModularStacks.properties()));
    /** Vanilla's axe, hoe and shovel use code, registered so the registry freezes and used only by {@code ModularHafted.useOn}; never held, never listed. */
    public static final DeferredItem<Item> AXE_DELEGATE = ITEMS.register("axe_delegate",
            () -> new net.minecraft.world.item.AxeItem(io.github.soundgoodizerfan.feedback.modular.type.ModularTier.INSTANCE, new Item.Properties()));
    public static final DeferredItem<Item> HOE_DELEGATE = ITEMS.register("hoe_delegate",
            () -> new net.minecraft.world.item.HoeItem(io.github.soundgoodizerfan.feedback.modular.type.ModularTier.INSTANCE, new Item.Properties()));
    public static final DeferredItem<Item> SHOVEL_DELEGATE = ITEMS.register("shovel_delegate",
            () -> new net.minecraft.world.item.ShovelItem(io.github.soundgoodizerfan.feedback.modular.type.ModularTier.INSTANCE, new Item.Properties()));
    /** The replaceable heads of the machine-shop machines (family HEAD), one type each; the machine seats the one of its kind. */
    public static final java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead>> MACHINE_HEADS = java.util.stream.Stream.of(
            "roll", "wire_die", "welding_die", "lathe_bit", "drill_bit", "abrasive_wheel")
            .map(id -> ITEMS.register(id, () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead(ModularStacks.properties())))
            .toList();
    /** The pan tool: right-click flips the piece under the cursor. */
    public static final DeferredItem<ModularItem> SPATULA = ITEMS.register("spatula",
            () -> new ModularItem(ModularStacks.properties()));
    /** The pot tool: held aimed at a stockpot it stirs, a tap skims. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularSpoon> SPOON = ITEMS.register("spoon",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularSpoon(ModularStacks.properties()));
    /** The stonecutter's tool: a bare blade, no handle. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool> SAWBLADE = ITEMS.register("sawblade",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool(ModularStacks.properties()));

    /** A modular spellbook and casting staff: Iron's own kinds of item when Iron's is loaded, hidden without it ({@code compat/Interop}). */
    public static final DeferredItem<net.minecraft.world.item.Item> SPELLBOOK = ITEMS.register("spellbook",
            () -> io.github.soundgoodizerfan.feedback.compat.irons.IronsGear.caster("IronsBook", ModularStacks.properties()));
    public static final DeferredItem<net.minecraft.world.item.Item> STAFF = ITEMS.register("staff",
            () -> io.github.soundgoodizerfan.feedback.compat.irons.IronsGear.caster("IronsStaff", ModularStacks.properties()));

    /** A pack worn on the back: a shell for the slots, a strap for the load. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack> BACKPACK = ITEMS.register("backpack",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack(ModularStacks.properties()));

    /** A sleeping roll carried on a pack's lashing: skips the night where you stand, by its comfort. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBed> BED = ITEMS.register("bed",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBed(ModularStacks.properties()));

    /** A hand covering in the hands slot: a glove, which may carry a metacarpal plate. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularGlove> GLOVE = ITEMS.register("glove",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularGlove(ModularStacks.properties()));

    /** The suit's hands piece in the hands slot: an exo frame over an underglove, with upgrade slots for suit modules. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularGlove> EXO_GLOVES = ITEMS.register("exo_gloves",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularGlove(ModularStacks.properties()));

    /** The modular curios: one item per type, all one class; the type file says what its parts make. */
    public static final java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularCurio>> CURIOS = java.util.stream.Stream.of(
            "waist_belt", "bracer", "back_plate", "cloak", "cowl", "overgarment", "scarf", "spectacles", "quiver", "instrument", "pendant", "circlet", "mask", "ring", "bangle", "bead_strand", "charm", "head_ornament", "back_ornament", "exo_bracer")
            .map(id -> ITEMS.register(id, () -> id.equals("exo_bracer")
                    ? new io.github.soundgoodizerfan.feedback.modular.item.ModularExoBracer(ModularStacks.properties())
                    : new io.github.soundgoodizerfan.feedback.modular.item.ModularCurio(ModularStacks.properties())))
            .toList();

    /** The exo bracer: the curio that holds a battery and suit modules ({@code suit/Wrist}). */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularCurio> EXO_BRACER = CURIOS.getLast();

    /** The modular curio of the type {@code id}. */
    public static io.github.soundgoodizerfan.feedback.modular.item.ModularCurio curio(String id) {
        return CURIOS.stream().filter(c -> c.getId().getPath().equals(id)).findFirst().orElseThrow().get();
    }

    /** A mask worn in the Curios face slot: a filter (works down to a floor of thin air) or an air cylinder (carries air). */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator> RESPIRATOR = ITEMS.register("respirator",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularRespirator(ModularStacks.properties()));

    /** A held refracting telescope: an objective lens, an eyepiece lens and a tube; held in use it narrows and softens the view by the figures baked from them. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularTelescope> TELESCOPE = ITEMS.register("telescope",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularTelescope(ModularStacks.properties()));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularShears> SHEARS = ITEMS.register("shears",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularShears(ModularStacks.properties()));

    public static final DeferredRegister<net.minecraft.world.item.ArmorMaterial> ARMOUR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Feedback.MOD_ID);

    /** The armour layers whose textures a worn variant swaps for its own: shell, extras' sheet and the accent overlay of each. */
    public static final String ARMOUR_SHELL_LAYER = "modular", ARMOUR_SHEET_LAYER = "modular_sheet",
            ARMOUR_ACCENT_LAYER = "modular_accent", ARMOUR_ACCENT_SHEET_LAYER = "modular_accent_sheet";

    /**
     * The one armour material vanilla's armour class insists on. Everything it would say -- defence,
     * toughness, how it enchants -- is on the stack, so this says nothing; its six dyeable layers
     * are the variant's shell sheet, the sheet fitted extras are drawn in, the variant's own extras' sheet,
     * the stud overlay, and the accent overlays of the shell and of the variant's extras.
     */
    public static final DeferredHolder<net.minecraft.world.item.ArmorMaterial, net.minecraft.world.item.ArmorMaterial> ARMOUR_MATERIAL =
            ARMOUR_MATERIALS.register("modular", () -> new net.minecraft.world.item.ArmorMaterial(java.util.Map.of(), 1,
                    net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON, () -> net.minecraft.world.item.crafting.Ingredient.EMPTY,
                    java.util.List.of(new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id(ARMOUR_SHELL_LAYER), "", true),
                            new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id("modular_gear"), "", true),
                            new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id(ARMOUR_SHEET_LAYER), "", true),
                            new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id("modular_studs"), "", true),
                            new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id(ARMOUR_ACCENT_LAYER), "", true),
                            new net.minecraft.world.item.ArmorMaterial.Layer(Feedback.id(ARMOUR_ACCENT_SHEET_LAYER), "", true)), 0f, 0f));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> HELMET = ITEMS.register("helmet",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.HELMET, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> CHESTPLATE = ITEMS.register("chestplate",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> LEGGINGS = ITEMS.register("leggings",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> BOOTS = ITEMS.register("boots",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.BOOTS, ModularStacks.properties()));
    /** The exosuit: a powered, sealed frame, one item per slot (its type's id), made at the bench like any armour. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> EXO_HELM = ITEMS.register("exo_helm",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.HELMET, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> EXO_CHEST = ITEMS.register("exo_chest",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> EXO_LEGS = ITEMS.register("exo_legs",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.LEGGINGS, ModularStacks.properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularArmor> EXO_BOOTS = ITEMS.register("exo_boots",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularArmor(net.minecraft.world.item.ArmorItem.Type.BOOTS, ModularStacks.properties()));

    public static final DeferredItem<Item> BALANCE_SCALE = ITEMS.registerItem("balance_scale",
            io.github.soundgoodizerfan.feedback.item.BalanceScaleItem::new, new Item.Properties().stacksTo(1));
    /** A hand-held camera: hold to expose, let go to take a photograph; a telescope in the other hand is its lens. */
    public static final DeferredItem<Item> CAMERA = ITEMS.registerItem("camera",
            io.github.soundgoodizerfan.feedback.item.CameraItem::new, new Item.Properties().stacksTo(1));
    /** A photograph taken by a camera: use it to look at it. */
    public static final DeferredItem<Item> PHOTOGRAPH = ITEMS.registerItem("photograph",
            io.github.soundgoodizerfan.feedback.item.PhotographItem::new, new Item.Properties().stacksTo(1));
    /** A cam for the Mechanical Hammer, cut for one forged pattern (HammerCamRecipe). */
    public static final DeferredItem<Item> HAMMER_CAM = ITEMS.registerItem("hammer_cam",
            io.github.soundgoodizerfan.feedback.item.HammerCamItem::new, new Item.Properties().stacksTo(1));
    /** A hand-held radio set: band, antenna, push to talk (compat/voicechat carries the voice). */
    public static final DeferredItem<Item> RADIO_SET = ITEMS.registerItem("radio_set",
            io.github.soundgoodizerfan.feedback.item.RadioSetItem::new, new Item.Properties().stacksTo(1));
    /** Reads what a sample is made of, on tooltips, for whoever carries it. */
    public static final DeferredItem<Item> SPECTROMETER = ITEMS.registerItem("spectrometer",
            io.github.soundgoodizerfan.feedback.item.SpectrometerItem::new, new Item.Properties().stacksTo(1));
    /** Reads the draw and launch figures of a bow, a crossbow, a spring or a spring gun and stamps them on it. */
    public static final DeferredItem<Item> DRAW_GAUGE = ITEMS.registerItem("draw_gauge",
            io.github.soundgoodizerfan.feedback.item.DrawGaugeItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SURVEY_METER = ITEMS.registerItem("survey_meter",
            io.github.soundgoodizerfan.feedback.item.SurveyMeterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GEIGER_COUNTER = ITEMS.registerItem("geiger_counter",
            io.github.soundgoodizerfan.feedback.item.GeigerCounterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DOSIMETER = ITEMS.registerItem("dosimeter",
            io.github.soundgoodizerfan.feedback.item.DosimeterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> SCRATCH_FILES = ITEMS.registerItem("scratch_files",
            io.github.soundgoodizerfan.feedback.item.ScratchFilesItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> TEST_STRIP = ITEMS.registerItem("test_strip",
            io.github.soundgoodizerfan.feedback.item.TestStripItem::new, new Item.Properties().stacksTo(1));

    public static final net.neoforged.neoforge.registries.DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);

    /** A framed bed set down in the world: a vanilla bed that keeps the stack it was placed from. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlock> PLACED_BED =
            BLOCKS.register("placed_bed", () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOL).strength(0.2f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion().ignitedByLava()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** A backpack set down in the world, keeping the stack it was placed from. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlock> PLACED_PACK =
            BLOCKS.register("placed_pack", () -> new io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BROWN).strength(0.2f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOL).noOcclusion()
                            .lightLevel(s -> s.getValue(io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlock.LIT)
                                    ? io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.PACK_LAMP_LEVEL : 0)
                            .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** Where a modular item is drawn and its figures read before it is made (spec 6). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableBlock> BLUEPRINT_TABLE =
            BLOCKS.register("blueprint_table", () -> new io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(2.5f).noOcclusion()   // an open table model in a full-cell hitbox
                            .sound(net.minecraft.world.level.block.SoundType.WOOD)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> BLUEPRINT_TABLE_ITEM = ITEMS.registerSimpleBlockItem(BLUEPRINT_TABLE);

    /** A shelf for treatises; against a Blueprint Table, what it holds counts as held. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseShelfBlock> TREATISE_SHELF =
            BLOCKS.register("treatise_shelf", () -> new io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseShelfBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(2f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> TREATISE_SHELF_ITEM = ITEMS.registerSimpleBlockItem(TREATISE_SHELF);

    /** Where food is cut, kneaded and shaped and Recipe Cards are written: the part benches' code with a knife slot. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlock> PREP_TABLE =
            BLOCKS.register("prep_table", () -> new io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(2.5f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> PREP_TABLE_ITEM = ITEMS.registerSimpleBlockItem(PREP_TABLE);

    /** Where parts are put together, fitted, mended and written up (docs/dev/engineering.md). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlock> ENGINEERING_TABLE =
            BLOCKS.register("engineering_table", () -> new io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(3.5f)
                            .sound(net.minecraft.world.level.block.SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ENGINEERING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(ENGINEERING_TABLE);

    /** Where what is not yet known is found out: a treatise volume or an attunement, by ranking samples (docs/dev/engineering.md). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.research.ResearchTableBlock> RESEARCH_TABLE =
            BLOCKS.register("research_table", () -> new io.github.soundgoodizerfan.feedback.modular.research.ResearchTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(2.5f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> RESEARCH_TABLE_ITEM = ITEMS.registerSimpleBlockItem(RESEARCH_TABLE);

    /** The part-making benches: the part benches' code with a stock filter. The first two replace vanilla's smithing table and stonecutter. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.StationBlock> SMITHING_TABLE =
            BLOCKS.register("smithing_table", () -> new io.github.soundgoodizerfan.feedback.modular.bench.StationBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(2.5f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD),
                    io.github.soundgoodizerfan.feedback.modular.bench.Station.SMITHING));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> SMITHING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(SMITHING_TABLE);
    /** Replaces vanilla's anvil: the smithing table's upgrade, which also forges, and the only bench a Hearth heats. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.StationBlock> ANVIL =
            BLOCKS.register("anvil", () -> new io.github.soundgoodizerfan.feedback.modular.bench.AnvilStationBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(5.0f, 1200.0f)
                            .sound(net.minecraft.world.level.block.SoundType.ANVIL).noOcclusion()
                            .requiresCorrectToolForDrops()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ANVIL_ITEM = ITEMS.registerSimpleBlockItem(ANVIL);
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.StationBlock> WOODWORKING_TABLE =
            BLOCKS.register("woodworking_table", () -> new io.github.soundgoodizerfan.feedback.modular.bench.StationBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(2.5f)
                            .sound(net.minecraft.world.level.block.SoundType.WOOD),
                    io.github.soundgoodizerfan.feedback.modular.bench.Station.WOODWORKING));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> WOODWORKING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(WOODWORKING_TABLE);
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.StationBlock> STONECUTTER =
            BLOCKS.register("stonecutter", () -> new io.github.soundgoodizerfan.feedback.modular.bench.StationBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.STONE).strength(3.5f)
                            .sound(net.minecraft.world.level.block.SoundType.STONE).noOcclusion()
                            .requiresCorrectToolForDrops(),
                    io.github.soundgoodizerfan.feedback.modular.bench.Station.STONECUTTING));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> STONECUTTER_ITEM = ITEMS.registerSimpleBlockItem(STONECUTTER);
    /** The operator's part bench: any stock, no tool, no heat window, no treatise, forged shapes at once; one Cut tab for the saw's and the stonecutter's lists. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.bench.StationBlock> CREATIVE_TOOL_TABLE =
            BLOCKS.register("creative_tool_table", () -> new io.github.soundgoodizerfan.feedback.modular.bench.StationBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE).strength(2.5f)
                            .sound(net.minecraft.world.level.block.SoundType.STONE).noOcclusion(),
                    io.github.soundgoodizerfan.feedback.modular.bench.Station.CREATIVE));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CREATIVE_TOOL_TABLE_ITEM = ITEMS.registerSimpleBlockItem(CREATIVE_TOOL_TABLE);

    /** Replaces vanilla's enchanting table (docs/specs/feedback_enchanting_spec.md): parts are attuned here, not rolled. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.enchant.EnchantingTableBlock> ENCHANTING_TABLE =
            BLOCKS.register("enchanting_table", () -> new io.github.soundgoodizerfan.feedback.modular.enchant.EnchantingTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED).strength(5.0f, 1200.0f)
                            .sound(net.minecraft.world.level.block.SoundType.STONE).lightLevel(state -> 7)
                            .noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ENCHANTING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(ENCHANTING_TABLE);

    /** The Enchanting Table of the Raven: three dials instead of shelves for the room's stats; exists only with Apothic Enchanting (hidden by Interop otherwise). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.soundgoodizerfan.feedback.modular.enchant.RavenEnchantingTableBlock> RAVEN_ENCHANTING_TABLE =
            BLOCKS.register("raven_enchanting_table", () -> new io.github.soundgoodizerfan.feedback.modular.enchant.RavenEnchantingTableBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).strength(5.0f, 1200.0f)
                            .sound(net.minecraft.world.level.block.SoundType.STONE).lightLevel(state -> 7)
                            .noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> RAVEN_ENCHANTING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(RAVEN_ENCHANTING_TABLE);

    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlockEntity>> BED_ENTITY =
            BLOCK_ENTITIES.register("placed_bed", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlockEntity::new, PLACED_BED.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlockEntity>> PLACED_PACK_ENTITY =
            BLOCK_ENTITIES.register("placed_pack", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlockEntity::new, PLACED_PACK.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseShelfBlockEntity>> TREATISE_SHELF_ENTITY =
            BLOCK_ENTITIES.register("treatise_shelf", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseShelfBlockEntity::new, TREATISE_SHELF.get()).build(null));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.research.ResearchTableBlockEntity>> RESEARCH_TABLE_ENTITY =
            BLOCK_ENTITIES.register("research_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.research.ResearchTableBlockEntity::new, RESEARCH_TABLE.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlockEntity>> PREP_TABLE_ENTITY =
            BLOCK_ENTITIES.register("prep_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.prep.PrepTableBlockEntity::new, PREP_TABLE.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity>> ENGINEERING_TABLE_ENTITY =
            BLOCK_ENTITIES.register("engineering_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity::new, ENGINEERING_TABLE.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.bench.StationBlockEntity>> STATION_ENTITY =
            BLOCK_ENTITIES.register("station", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.bench.StationBlockEntity::new,
                            SMITHING_TABLE.get(), ANVIL.get(), WOODWORKING_TABLE.get(), STONECUTTER.get(), CREATIVE_TOOL_TABLE.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.soundgoodizerfan.feedback.modular.enchant.EnchantingTableBlockEntity>> ENCHANTING_TABLE_ENTITY =
            BLOCK_ENTITIES.register("enchanting_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.modular.enchant.EnchantingTableBlockEntity::new, ENCHANTING_TABLE.get(), RAVEN_ENCHANTING_TABLE.get()).build(null));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprintItem> BLUEPRINT = ITEMS.register("modular_blueprint",
            () -> new io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprintItem(new Item.Properties().stacksTo(16)));

    /** A recipe card: a blueprint for food in kinds, written from a dish or found in a village house. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.prep.DishCardItem> DISH_CARD = ITEMS.register("dish_card",
            () -> new io.github.soundgoodizerfan.feedback.modular.prep.DishCardItem(new Item.Properties().stacksTo(1)));

    /** The volumes of each {@link io.github.soundgoodizerfan.feedback.modular.treatise.School}'s treatise, in order: holding one lets the Blueprint Table draw the types that name that volume. */
    public static final java.util.Map<io.github.soundgoodizerfan.feedback.modular.treatise.School, java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseItem>>> TREATISES;

    static {
        java.util.Map<io.github.soundgoodizerfan.feedback.modular.treatise.School, java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseItem>>> map =
                new java.util.EnumMap<>(io.github.soundgoodizerfan.feedback.modular.treatise.School.class);
        for (io.github.soundgoodizerfan.feedback.modular.treatise.School school : io.github.soundgoodizerfan.feedback.modular.treatise.School.values()) {
            java.util.List<DeferredItem<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseItem>> volumes = new java.util.ArrayList<>();
            for (int v = 1; v <= school.volumes(); v++) {
                int volume = v;
                volumes.add(ITEMS.register(school.itemId(v),
                        () -> new io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseItem(school, volume, new Item.Properties().stacksTo(16))));
            }
            map.put(school, java.util.Collections.unmodifiableList(volumes));
        }
        TREATISES = java.util.Collections.unmodifiableMap(map);
    }

    /** Paper that becomes a school's treatise when a specimen of that school is taken apart onto it. */
    public static final DeferredItem<Item> BLANK_TREATISE = ITEMS.registerSimpleItem("blank_treatise", new Item.Properties().stacksTo(1));
    /** What is left of a proven explosive prototype: carries its mark, and is written up on the Engineering Table like any proven one. */
    public static final DeferredItem<Item> SPENT_PROTOTYPE = ITEMS.registerSimpleItem("spent_prototype", new Item.Properties().fireResistant());
    /** Paper that becomes a rite when an attunement is researched onto it at the Research Table. */
    public static final DeferredItem<Item> BLANK_RITE = ITEMS.registerSimpleItem("blank_rite", new Item.Properties().stacksTo(16));
    /** A rite: one attunement and the quality of its notes. Shelved in a chiseled bookshelf by an Enchanting Table; kept, never used up. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.attunement.RiteItem> RITE = ITEMS.register("rite",
            () -> new io.github.soundgoodizerfan.feedback.modular.attunement.RiteItem(new Item.Properties().stacksTo(1)));
    /** Every volume of every treatise at once, later ones included: operator tab only. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.treatise.CreativeTreatiseItem> CREATIVE_TREATISE = ITEMS.register("creative_treatise",
            () -> new io.github.soundgoodizerfan.feedback.modular.treatise.CreativeTreatiseItem(new Item.Properties().stacksTo(1)));
    /** A binder of treatises that works like a bundle. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseBinderItem> TREATISE_BINDER = ITEMS.register("treatise_binder",
            () -> new io.github.soundgoodizerfan.feedback.modular.treatise.TreatiseBinderItem(new Item.Properties().stacksTo(1)
                    .component(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, net.minecraft.world.item.component.BundleContents.EMPTY)));
    /** Adds a treatise to a chest. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>,
            com.mojang.serialization.MapCodec<io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.Loot>> TREATISE_LOOT =
            LOOT_MODIFIERS.register("treatise", () -> io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.Loot.CODEC);

    /** A suit upgrade module (family {@code suit_module}): built at the Engineering Table from a casing, wiring and a core, then held whole in an armour piece's upgrade role. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularItem> SUIT_MODULE = ITEMS.register("suit_module",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularItem(new Item.Properties().stacksTo(1)));

    /** A vacuum tube (family {@code tube}): an envelope, a cathode, a plate and any grids, evacuated and sealed in a vacuum dryer, then mounted on a circuit board as an element. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularTube> VACUUM_TUBE = ITEMS.register("vacuum_tube",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularTube(new Item.Properties().stacksTo(1)));

    /** A radio antenna (family {@code block}, no placed block): a whip cut to a length and an optional loading coil; fitted to a radio set by using it with the set in the other hand. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularAntenna> ANTENNA = ITEMS.register("antenna",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularAntenna(new Item.Properties().stacksTo(1)));

    /** An amethyst resonator and a sculk lattice (family {@code element}): circuit elements, mounted on a board; fixed figures from their parts. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularElement> RESONATOR = ITEMS.register("resonator",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularElement(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.item.ModularElement> LATTICE = ITEMS.register("lattice",
            () -> new io.github.soundgoodizerfan.feedback.modular.item.ModularElement(new Item.Properties().stacksTo(1)));

    /** A robot (family {@code robot}): built at the Engineering Table from a chassis, a drive and a tool head; placed from the hand as a {@code RobotEntity}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.robot.RobotItem> ROBOT = ITEMS.register("robot",
            () -> new io.github.soundgoodizerfan.feedback.robot.RobotItem(new Item.Properties().stacksTo(1)));

    /** A book of plan sheets that works like a bundle ({@link io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints}). */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintBookItem> BLUEPRINT_BOOK = ITEMS.register("blueprint_book",
            () -> new io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintBookItem(new Item.Properties().stacksTo(1)
                    .component(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, net.minecraft.world.item.component.BundleContents.EMPTY)));

    /** The crystal vial that holds experience (progression roadmap L2); its store is the {@code XP_STORE} component. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.XpContainerItem> XP_CONTAINER = ITEMS.register("xp_container",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.XpContainerItem(new Item.Properties().stacksTo(1)));

    /** The lead-acid battery (roadmap E4): an Engineering Table build that places as the {@code battery} block. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.BatteryItem> BATTERY = ITEMS.register("battery",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.BatteryItem(FBlocks.BATTERY.get(), new Item.Properties().stacksTo(1)));

    /** Fixed blocks made from parts ({@code BlockFigures}): each places as its block and carries the figures it was baked to. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> HEAT_EXCHANGER = ITEMS.register("heat_exchanger",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.HEAT_EXCHANGER.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> GAS_TANK = ITEMS.register("gas_tank",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.GAS_TANK.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> PALLET_RACK = ITEMS.register("pallet_rack",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FStore.RACK.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> WATER_WHEEL =ITEMS.register("water_wheel",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.WATER_WHEEL.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> GAS_CENTRIFUGE = ITEMS.register("gas_centrifuge",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.GAS_CENTRIFUGE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> TRAY = ITEMS.register("tray",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.TRAY.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> HEATING_COIL = ITEMS.register("heating_coil",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.HEATING_COIL.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> LINEAR_MOTOR = ITEMS.register("linear_motor",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.LINEAR_MOTOR.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> CRUCIBLE = ITEMS.register("crucible",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.CRUCIBLE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> THERMAL_STORE = ITEMS.register("thermal_store",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.THERMAL_STORE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> LEYDEN_JAR = ITEMS.register("leyden_jar",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.LEYDEN_JAR.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> PUMP = ITEMS.register("pump",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.PUMP.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> NOTE_BLOCK = ITEMS.register("note_block",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.NOTE_BLOCK.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> PISTON = ITEMS.register("piston",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.MODULAR_PISTON.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> COMPRESSOR = ITEMS.register("compressor",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.COMPRESSOR.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> BURNER = ITEMS.register("burner",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.BURNER.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> THRUSTER = ITEMS.register("thruster",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(io.github.soundgoodizerfan.feedback.registry.FVehicles.THRUSTER.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> JET = ITEMS.register("jet",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(io.github.soundgoodizerfan.feedback.registry.FVehicles.JET.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> HAND_CRANK = ITEMS.register("hand_crank",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.HAND_CRANK.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> ELECTROMAGNET = ITEMS.register("electromagnet",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.ELECTROMAGNET.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> GALVANIC_CELL = ITEMS.register("galvanic_cell",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.GALVANIC_CELL.get(), new Item.Properties().stacksTo(1)));
    /** Two thermocouple wires joined at a tip, a modular instrument. See {@code ThermocoupleProbeItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermocoupleProbeItem> THERMOCOUPLE_PROBE =
            ITEMS.register("thermocouple_probe", () -> new io.github.soundgoodizerfan.feedback.machine.thermoelectric.ThermocoupleProbeItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> THERMOELECTRIC_GENERATOR = ITEMS.register("thermoelectric_generator",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.THERMOELECTRIC_GENERATOR.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> LAMP = ITEMS.register("lamp",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.LAMP.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> BOILER = ITEMS.register("boiler",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.BOILER.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem> FLYWHEEL = ITEMS.register("flywheel",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.ModularBlockItem(FBlocks.FLYWHEEL.get(), new Item.Properties().stacksTo(1)));

    /** The pressure vessel: an Engineering Table build that places as the {@code pressure_vessel} block. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.PressureVesselItem> PRESSURE_VESSEL = ITEMS.register("pressure_vessel",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.PressureVesselItem(FBlocks.PRESSURE_VESSEL.get(), new Item.Properties().stacksTo(1)));

    /** The motor and dynamo (roadmap E5): an Engineering Table build that places as the {@code dynamotor} block. */
    /** A built Heating Coil or motor made up to mount on a machine's face (fitting/adapter); it carries the part's design and figures. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.fitting.adapter.CoilFittingItem> COIL_FITTING = ITEMS.register("coil_fitting",
            () -> new io.github.soundgoodizerfan.feedback.fitting.adapter.CoilFittingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.fitting.adapter.MotorFittingItem> MOTOR_FITTING = ITEMS.register("motor_fitting",
            () -> new io.github.soundgoodizerfan.feedback.fitting.adapter.MotorFittingItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.DynamotorItem> DYNAMOTOR = ITEMS.register("dynamotor",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.DynamotorItem(FBlocks.DYNAMOTOR.get(), new Item.Properties().stacksTo(1)));

    /** The conveyor belt: an Engineering Table build that places as the {@code conveyor_belt} block. See {@code logistics/belt}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.modular.part.BeltItem> CONVEYOR_BELT = ITEMS.register("conveyor_belt",
            () -> new io.github.soundgoodizerfan.feedback.modular.part.BeltItem(FLogistics.BELT.get(), new Item.Properties().stacksTo(16)));

    private FModular() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        SERIALIZERS.register(modBus);
        ARMOUR_MATERIALS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
    }

    /** Every item this registers but the parts, which mean nothing without a material: for the creative tab and the tint. */
    public static java.util.List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(DeferredHolder::get)
                .filter(i -> !(i instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem)
                        && i != AXE_DELEGATE.get() && i != HOE_DELEGATE.get() && i != SHOVEL_DELEGATE.get()).toList();
    }
}
