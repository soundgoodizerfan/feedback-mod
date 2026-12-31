// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.BeltItem;
import io.github.soundgoodizerfan.feedback.item.CalipersItem;
import io.github.soundgoodizerfan.feedback.item.ElectroscopeItem;
import io.github.soundgoodizerfan.feedback.item.GalvanometerItem;
import io.github.soundgoodizerfan.feedback.item.DataConnectorItem;
import io.github.soundgoodizerfan.feedback.item.DebugHelmetItem;
import io.github.soundgoodizerfan.feedback.item.TongsItem;
import io.github.soundgoodizerfan.feedback.item.MoldItem;
import io.github.soundgoodizerfan.feedback.item.RefractoryLiningItem;
import io.github.soundgoodizerfan.feedback.item.ReliefValveItem;
import io.github.soundgoodizerfan.feedback.item.ThermometerItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);

    public static final DeferredItem<BlockItem> SHAFT = ITEMS.registerSimpleBlockItem(FBlocks.SHAFT);
    public static final DeferredItem<BlockItem> BEARING = ITEMS.registerSimpleBlockItem(FBlocks.BEARING);
    public static final DeferredItem<BlockItem> SMALL_COG = ITEMS.registerSimpleBlockItem(FBlocks.SMALL_COG);
    public static final DeferredItem<BlockItem> LARGE_COG = ITEMS.registerSimpleBlockItem(FBlocks.LARGE_COG);
    public static final DeferredItem<BlockItem> GEARBOX = ITEMS.registerSimpleBlockItem(FBlocks.GEARBOX);
    public static final DeferredItem<BlockItem> FREEWHEEL = ITEMS.registerSimpleBlockItem(FBlocks.FREEWHEEL);
    public static final DeferredItem<BlockItem> DIFFERENTIAL = ITEMS.registerSimpleBlockItem(FBlocks.DIFFERENTIAL);
    public static final DeferredItem<BlockItem> ROTATION_ADAPTER = ITEMS.registerSimpleBlockItem(FBlocks.ROTATION_ADAPTER);
    public static final DeferredItem<BlockItem> ROTARY_BEARING = ITEMS.registerSimpleBlockItem(FBlocks.ROTARY_BEARING);
    public static final DeferredItem<BlockItem> RING_GEAR = ITEMS.registerSimpleBlockItem(FBlocks.RING_GEAR);
    public static final DeferredItem<BlockItem> LARGE_RING_GEAR = ITEMS.registerSimpleBlockItem(FBlocks.LARGE_RING_GEAR);
    public static final DeferredItem<BlockItem> MICRO_WEDGE = ITEMS.registerSimpleBlockItem(FBlocks.MICRO_WEDGE);
    public static final DeferredItem<BlockItem> TIRE_RUBBER = ITEMS.registerSimpleBlockItem(FBlocks.TIRE_RUBBER);
    public static final DeferredItem<BlockItem> BALL_JOINT = ITEMS.registerSimpleBlockItem(FBlocks.BALL_JOINT);
    public static final DeferredItem<BlockItem> LOCKED_JOINT = ITEMS.registerSimpleBlockItem(FBlocks.LOCKED_JOINT);
    public static final DeferredItem<BlockItem> SLIDER_JOINT = ITEMS.register("slider_joint",
            () -> new io.github.soundgoodizerfan.feedback.machine.bearing.SliderJointItem(FBlocks.SLIDER_JOINT.get(), new net.minecraft.world.item.Item.Properties()));
    public static final DeferredItem<BlockItem> PISTON_JOINT = ITEMS.registerSimpleBlockItem(FBlocks.PISTON_JOINT);
    public static final DeferredItem<BlockItem> CAMPFIRE = ITEMS.registerSimpleBlockItem(FBlocks.CAMPFIRE);
    /** A fitting a dispenser takes: its released spring uses the item in the first slot on the block in front, instead of throwing it. */
    public static final DeferredItem<Item> DISPENSER_ACTUATOR = ITEMS.registerSimpleItem("dispenser_actuator");
    public static final DeferredItem<BlockItem> DROPPER = ITEMS.registerSimpleBlockItem(FBlocks.DROPPER);
    public static final DeferredItem<BlockItem> DISPENSER = ITEMS.registerSimpleBlockItem(FBlocks.DISPENSER);
    public static final DeferredItem<BlockItem> HOPPER = ITEMS.registerSimpleBlockItem(FBlocks.HOPPER);
    public static final DeferredItem<BlockItem> SOUL_CAMPFIRE = ITEMS.registerSimpleBlockItem(FBlocks.SOUL_CAMPFIRE);

    public static final DeferredItem<BlockItem> CRANK_LINKAGE = ITEMS.registerSimpleBlockItem(FBlocks.CRANK_LINKAGE);
    public static final DeferredItem<BlockItem> MECHANICAL_HAMMER = ITEMS.registerSimpleBlockItem(FBlocks.MECHANICAL_HAMMER);
    public static final DeferredItem<BlockItem> TILT_HAMMER = ITEMS.registerSimpleBlockItem(FBlocks.TILT_HAMMER);

    public static final DeferredItem<BlockItem> WIRE_DRAWER = ITEMS.registerSimpleBlockItem(FBlocks.WIRE_DRAWER);
    public static final DeferredItem<BlockItem> ROLLING_MILL = ITEMS.registerSimpleBlockItem(FBlocks.ROLLING_MILL);
    public static final DeferredItem<BlockItem> MECHANICAL_PRESS = ITEMS.registerSimpleBlockItem(FBlocks.MECHANICAL_PRESS);

    public static final DeferredItem<BlockItem> DRILL_PRESS = ITEMS.registerSimpleBlockItem(FBlocks.DRILL_PRESS);
    public static final DeferredItem<BlockItem> GEAR_CUTTER = ITEMS.registerSimpleBlockItem(FBlocks.GEAR_CUTTER);

    public static final DeferredItem<BlockItem> LATHE = ITEMS.registerSimpleBlockItem(FBlocks.LATHE);
    public static final DeferredItem<BlockItem> VICE = ITEMS.registerSimpleBlockItem(FBlocks.VICE);

    public static final DeferredItem<BlockItem> GRINDING_WHEEL = ITEMS.registerSimpleBlockItem(FBlocks.GRINDING_WHEEL);

    /** The one route through hardened tool steel -- see {@code removal/hardened_steel.json}. */
    public static final DeferredItem<Item> GROUND_HARDENED_STEEL = ITEMS.registerSimpleItem("ground_hardened_steel");

    public static final DeferredItem<BlockItem> SMALL_PULLEY = ITEMS.registerSimpleBlockItem(FBlocks.SMALL_PULLEY);
    public static final DeferredItem<BlockItem> LARGE_PULLEY = ITEMS.registerSimpleBlockItem(FBlocks.LARGE_PULLEY);

    /** Links two pulleys -- see {@code BeltItem}/{@code BeltLinkManager}. A reusable tool, not
     * consumed per link, the same standing as the Data Connector. */
    public static final DeferredItem<Item> BELT = ITEMS.register("belt",
            () -> new BeltItem(new Item.Properties().stacksTo(1)));

    /** Ties two bodies at a joint voxel -- see {@code JointLinkItem}/{@code MicroLinks}. A reusable tool, like the Belt. */
    public static final DeferredItem<Item> JOINT_LINK = ITEMS.register("joint_link",
            () -> new io.github.soundgoodizerfan.feedback.vehicle.micro.JointLinkItem(new Item.Properties().stacksTo(1)));

    /** Welds a box of voxels and blocks into one piece a joint moves -- see {@code Welds}. */
    public static final DeferredItem<Item> WELD_TOOL = ITEMS.register("weld_tool",
            () -> new io.github.soundgoodizerfan.feedback.vehicle.micro.WeldToolItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> SPRING_MOUNT = ITEMS.registerSimpleBlockItem(FBlocks.SPRING_MOUNT);
    public static final DeferredItem<BlockItem> DRIVE_JOINT = ITEMS.registerSimpleBlockItem(FBlocks.DRIVE_JOINT);

    /** Creative only: carries, turns and freezes physics bodies -- see {@code PhysicsWand}. */
    public static final DeferredItem<Item> PHYSICS_WAND = ITEMS.register("physics_wand",
            () -> new io.github.soundgoodizerfan.feedback.vehicle.PhysicsWand.WandItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> CLUTCH = ITEMS.registerSimpleBlockItem(FBlocks.CLUTCH);
    public static final DeferredItem<BlockItem> OVERSPEED_TRIP = ITEMS.registerSimpleBlockItem(FBlocks.OVERSPEED_TRIP);

    // Machine shop intermediates. Rod is a Rolling Mill output (Operation.ROLL); wire is a Wire
    // Drawer output (Operation.DRAW), drawn from rod. See data/feedback/deformation/.

    public static final DeferredItem<BlockItem> TIMER = ITEMS.registerSimpleBlockItem(FBlocks.TIMER);
    public static final DeferredItem<BlockItem> CONTROLLER = ITEMS.registerSimpleBlockItem(FBlocks.CONTROLLER);
    public static final DeferredItem<BlockItem> PROGRAMMER = ITEMS.registerSimpleBlockItem(FBlocks.PROGRAMMER);
    public static final DeferredItem<BlockItem> ELECTRIC_CONTROLLER = ITEMS.registerSimpleBlockItem(FBlocks.ELECTRIC_CONTROLLER);
    public static final DeferredItem<BlockItem> ELECTRIC_PROGRAMMER = ITEMS.registerSimpleBlockItem(FBlocks.ELECTRIC_PROGRAMMER);
    public static final DeferredItem<BlockItem> COMPUTER = ITEMS.registerSimpleBlockItem(FBlocks.COMPUTER);

    /**
     * Blank until printed by a Programmer: no {@code PROGRAM} component. Every read site uses
     * {@code ItemStack#getOrDefault(..., "")}, so an absent component reads as a blank card.
     */
    public static final DeferredItem<Item> PUNCH_CARD =
            ITEMS.registerItem("punch_card", Item::new, new Item.Properties());
    /** Mid medium: a board of remanent traces, erased and written again by the Programmer; an electric host takes it. */
    public static final DeferredItem<Item> MEMORY_BOARD =
            ITEMS.registerItem("memory_board", Item::new, new Item.Properties());
    /** Late medium: a floppy disk, erased and written again by the Programmer. */
    public static final DeferredItem<Item> FLOPPY_DISK =
            ITEMS.registerItem("floppy_disk", Item::new, new Item.Properties());
    /** A geared counter fitted to a weapon; it keeps the weapon's kills. */
    public static final DeferredItem<Item> KILL_COUNTER =
            ITEMS.registerItem("kill_counter", io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.CounterItem::new, new Item.Properties());
    /** End medium: a USB drive, erased and written again by the Programmer. */
    public static final DeferredItem<Item> USB_DRIVE =
            ITEMS.registerItem("usb_drive", Item::new, new Item.Properties());
    /** Music discs of the minigames' tunes at full length; the songs are {@code data/feedback/jukebox_song}. */
    public static final DeferredItem<Item> MUSIC_DISC_FIXIT = musicDisc("fixit");
    public static final DeferredItem<Item> MUSIC_DISC_HACK = musicDisc("hack");
    /** A disc with no groove yet: PVC's {@code music_disc} form, turned round on the lathe. */
    public static final DeferredItem<Item> BLANK_MUSIC_DISC =
            ITEMS.registerItem("blank_music_disc", Item::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.RecordStamperItem> RECORD_STAMPER =
            ITEMS.registerItem("record_stamper", io.github.soundgoodizerfan.feedback.item.RecordStamperItem::new,
                    new Item.Properties().durability(io.github.soundgoodizerfan.feedback.item.ItemTuning.RECORD_STAMPER_PRESSINGS));

    private static DeferredItem<Item> musicDisc(String song) {
        return ITEMS.registerItem("music_disc_" + song, Item::new, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)
                .jukeboxPlayable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.JUKEBOX_SONG, Feedback.id(song))));
    }

    /** A saved selection of cards: stamped into a Programmer's working copy as plain cards. Carries a program graph, never runs. */
    public static final DeferredItem<Item> FUNCTION_CARD =
            ITEMS.registerItem("function_card", Item::new, new Item.Properties().stacksTo(1));

    /**
     * Tongs, made of two rods and a grip by {@code TongsRecipe}; the component says which. A
     * bare entry (creative tab, /give) is a default iron-and-wood pair, so it protects as the recipe's does.
     */
    public static final DeferredItem<TongsItem> TONGS =
            ITEMS.registerItem("tongs", props -> new TongsItem(props.component(FDataComponents.TONGS.get(),
                    new io.github.soundgoodizerfan.feedback.item.Tongs(Feedback.id("wrought_iron"), Feedback.id("wood")))),
                    new Item.Properties());

    /**
     * The slice's first instrument. Registered here with the blocks rather than off in a tools
     * section, because §7 insists an instrument is a yield technology and not a tier -- it sits
     * alongside the machinery it improves, not above it.
     */
    /** Respec consumable for the combat skill trees. */
    public static final DeferredItem<Item> UNLEARNING_TOKEN =
            ITEMS.registerItem("unlearning_token", io.github.soundgoodizerfan.feedback.item.UnlearningTokenItem::new, new Item.Properties().stacksTo(16));

    /** Turns a placed block a quarter turn about the face clicked. */
    public static final DeferredItem<Item> WRENCH =
            ITEMS.registerItem("wrench", io.github.soundgoodizerfan.feedback.item.WrenchItem::new, new Item.Properties().stacksTo(1));

    /** Carries instruments, and its contents read as if loose in the pack. */
    public static final DeferredItem<Item> INSTRUMENT_BAG =
            ITEMS.registerItem("instrument_bag", io.github.soundgoodizerfan.feedback.item.InstrumentBagItem::new,
                    new Item.Properties().stacksTo(1));

    /** A hook on a string line: the second tether source, reels the lighter body. */
    public static final DeferredItem<Item> GRAPPLE =
            ITEMS.registerItem("grapple", io.github.soundgoodizerfan.feedback.item.GrappleItem::new,
                    new Item.Properties().stacksTo(1).durability(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.GRAPPLE_DURABILITY));

    /** A drum, crank and frame: the grapple's winch fitting (a faster reel). */
    public static final DeferredItem<Item> GRAPPLE_WINCH = ITEMS.registerSimpleItem("grapple_winch");

    /** Arcane cloth quilted over lead foil: the nuclear caster's lining ({@code material/radiation_lined_cloth}). Hidden without Iron's. */
    public static final DeferredItem<Item> RADIATION_LINED_CLOTH = ITEMS.registerSimpleItem("radiation_lined_cloth");
    /** Leather's cord form: a third of a piece, cut with a knife at the woodworking table (`form_type/strip.json`). */
    public static final DeferredItem<Item> LEATHER_STRIP = ITEMS.registerSimpleItem("leather_strip");
    /** Rotten flesh dried past jerky: an inedible leathery strip that tans into leather. */
    public static final DeferredItem<Item> HIDE_STRIP = ITEMS.registerSimpleItem("hide_strip");

    /** Crystal plate on a metal backing, hung in the electrolytic cell to read the deposit. */
    public static final DeferredItem<Item> MASS_PROBE = ITEMS.register("mass_probe",
            () -> new io.github.soundgoodizerfan.feedback.item.MassProbeItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> CALIPERS =
            ITEMS.registerItem("calipers", CalipersItem::new, new Item.Properties().stacksTo(1));

    /** A fine-wire coil on a steel core; with Thaumaturge present its recipes give it a vis capacity (the {@code thaumaturge:rechargeable} component) set by the wire. */
    public static final DeferredItem<Item> VIS_COIL =
            ITEMS.registerItem("vis_coil", Item::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> CLEANING_ROD =
            ITEMS.registerItem("cleaning_rod", io.github.soundgoodizerfan.feedback.item.CleaningRodItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> INTERFEROMETER =
            ITEMS.registerItem("interferometer", io.github.soundgoodizerfan.feedback.item.InterferometerItem::new, new Item.Properties().stacksTo(1));

    // Beat 1's overrun chain. Every step is a real item, and only the last one is a mistake:
    // foil is a genuine sidegrade that beat 2's thermometer needs. See slice 1, "Overrun".

    // --- beat 2: heat -----------------------------------------------------------------------

    /** The in-game guide (GuideME): wiki/ as pages, with live recipe cards. Given once on first join; crafted if lost. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.guide.UnifiedTheoryItem> UNIFIED_THEORY = ITEMS.register("unified_theory",
            () -> new io.github.soundgoodizerfan.feedback.guide.UnifiedTheoryItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> FIREBOX = ITEMS.registerSimpleBlockItem(FBlocks.FIREBOX);
    public static final DeferredItem<BlockItem> ICE_BOX = ITEMS.registerSimpleBlockItem(FBlocks.ICE_BOX);
    public static final DeferredItem<BlockItem> REFRIGERATION_UNIT = ITEMS.registerSimpleBlockItem(FBlocks.REFRIGERATION_UNIT);
    public static final DeferredItem<BlockItem> CRYOCOOLER = ITEMS.registerSimpleBlockItem(FBlocks.CRYOCOOLER);
    public static final DeferredItem<BlockItem> DRYING_RACK = ITEMS.registerSimpleBlockItem(FBlocks.DRYING_RACK);
    public static final DeferredItem<BlockItem> CHURN = ITEMS.registerSimpleBlockItem(FBlocks.CHURN);
    /**
     * Churned from milk; the fat of milk, a food and a cooking fat (kind dairy). Eaten by the stick it is rich and filling (80 % fat: few points of hunger, a long
     * saturation), and a stick of plain fat sits badly: a one-in-three chance of nausea.
     */
    public static final DeferredItem<net.minecraft.world.item.Item> BUTTER = ITEMS.registerSimpleItem("butter",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationModifier(1.2f)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 200), 0.33f).build()));
    /** The fat skimmed off a boiling pot of meat (kind organic); a cooking fat that lies in a dish as butter does. */
    public static final DeferredItem<net.minecraft.world.item.Item> TALLOW = ITEMS.registerSimpleItem("tallow", new Item.Properties());
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotItem> STOCKPOT = ITEMS.register("stockpot",
            () -> new io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotItem(FBlocks.STOCKPOT.get(), new Item.Properties()));
    /** The brewing stand (replaces vanilla's, VanillaVesselSwap): a pot of water, a map to steer a marker over, bottles out. */
    public static final DeferredItem<BlockItem> BREWING_STAND = ITEMS.registerSimpleBlockItem(FBlocks.BREWING_STAND);
    /** A bottle of potion, or a dud draught; replaces vanilla's potion items. Its state is the {@code potion_state} component. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.potion.PotionItem> POTION = ITEMS.register("potion",
            () -> new io.github.soundgoodizerfan.feedback.potion.PotionItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    /** Crystals of a dried potion; same {@code potion_state} component, never fades. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.potion.PotionSaltItem> POTION_SALTS = ITEMS.register("potion_salts",
            () -> new io.github.soundgoodizerfan.feedback.potion.PotionSaltItem(new net.minecraft.world.item.Item.Properties()));
    public static final DeferredItem<BlockItem> VACUUM_DRYER = ITEMS.registerSimpleBlockItem(FBlocks.VACUUM_DRYER);
    public static final DeferredItem<BlockItem> THRESHER = ITEMS.registerSimpleBlockItem(FBlocks.THRESHER);
    /** A ladled serving; its figures, its name and the bowl it came in are baked on the stack (food spec 5). */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.MealItem> MEAL = ITEMS.register("meal",
            () -> new io.github.soundgoodizerfan.feedback.item.MealItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build())));
    /** Left in a stockpot boiled dry by the sea; salts food (food spec 8). */
    /** One bucket for any fluid: copper, 1000 mB, contents in a component. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.CopperBucketItem> COPPER_BUCKET = ITEMS.register("copper_bucket",
            () -> new io.github.soundgoodizerfan.feedback.item.CopperBucketItem(new net.minecraft.world.item.Item.Properties()));
    /** The same bucket in fired brick: any fluid, 1000 mB; ceramic, so it is the early bucket before copper. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.CopperBucketItem> BRICK_BUCKET = ITEMS.register("brick_bucket",
            () -> new io.github.soundgoodizerfan.feedback.item.CopperBucketItem(new net.minecraft.world.item.Item.Properties()));
    /** What a thresher leaves of a grain plant: the stem and the husk (materials {@code straw} and {@code chaff}). */
    public static final DeferredItem<Item> STRAW = ITEMS.registerSimpleItem("straw");
    public static final DeferredItem<Item> CHAFF = ITEMS.registerSimpleItem("chaff");
    public static final DeferredItem<net.minecraft.world.item.Item> SALT = ITEMS.registerSimpleItem("salt");
    public static final DeferredItem<net.minecraft.world.item.Item> ALUMINA = ITEMS.registerSimpleItem("alumina");
    public static final DeferredItem<net.minecraft.world.item.Item> SILICATE_SLAG = ITEMS.registerSimpleItem("silicate_slag");
    /** The iron-stained waste of the Bayer leach of bauxite (the {@code red_mud} material's raw form). */
    public static final DeferredItem<net.minecraft.world.item.Item> RED_MUD = ITEMS.registerSimpleItem("red_mud");
    /** What is left of monazite after its thorium is leached out (the {@code rare_earth_residue} material's raw form). */
    public static final DeferredItem<net.minecraft.world.item.Item> RARE_EARTH_RESIDUE = ITEMS.registerSimpleItem("rare_earth_residue");
    public static final DeferredItem<net.minecraft.world.item.Item> FERTILISER = ITEMS.register("fertiliser", () -> new io.github.soundgoodizerfan.feedback.item.FertiliserItem(new net.minecraft.world.item.Item.Properties()));
    /** Wheat and water (food spec 6): kneaded at the Prep Table, baked into a loaf. Raw dough is barely food. */
    public static final DeferredItem<net.minecraft.world.item.Item> DOUGH = ITEMS.registerSimpleItem("dough",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).build()));
    /** Dough baked: vanilla bread's figures (5 hunger, 6.0 saturation), scaled by the knead (Cooking#apply). */
    public static final DeferredItem<net.minecraft.world.item.Item> LOAF = ITEMS.registerSimpleItem("loaf",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationModifier(0.6f).build()));
    /** Dough rolled thin (food spec 6): baked, it is the wrap's container. */
    public static final DeferredItem<net.minecraft.world.item.Item> FLATBREAD_DOUGH = ITEMS.registerSimpleItem("flatbread_dough",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    /** Rich dough (dough and egg) for a pie's shell and lid; baked with the pie it is in, or alone as a shell. */
    public static final DeferredItem<net.minecraft.world.item.Item> PASTRY_DOUGH = ITEMS.registerSimpleItem("pastry_dough",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> PASTRY_SHELL = ITEMS.registerSimpleItem("pastry_shell",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.5f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> FLATBREAD = ITEMS.registerSimpleItem("flatbread",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).build()));
    /** Dough laid in a row at the Prep Table and cut to strands: a starchy base, drier than dough, so it keeps and cooks quick. */
    public static final DeferredItem<net.minecraft.world.item.Item> NOODLES = ITEMS.registerSimpleItem("noodles",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_NOODLES = ITEMS.registerSimpleItem("cooked_noodles",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.5f).build()));
    // Croptopia-sourced crop foods (modular foods spec 4): items only until the crop blocks land.
    public static final DeferredItem<net.minecraft.world.item.Item> TOMATO = ITEMS.registerSimpleItem("tomato",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> ONION = ITEMS.registerSimpleItem("onion",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> GARLIC = ITEMS.registerSimpleItem("garlic",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> CABBAGE = ITEMS.registerSimpleItem("cabbage",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> CORN = ITEMS.registerSimpleItem("corn",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> RICE = ITEMS.registerSimpleItem("rice",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> STEAMED_RICE = ITEMS.registerSimpleItem("steamed_rice",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.5f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> SOYBEAN = ITEMS.registerSimpleItem("soybean",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> CHILE_PEPPER = ITEMS.registerSimpleItem("chile_pepper",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> GINGER = ITEMS.registerSimpleItem("ginger",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> PEPPER = ITEMS.registerSimpleItem("pepper",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> CUCUMBER = ITEMS.registerSimpleItem("cucumber",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> MINT = ITEMS.registerSimpleItem("mint",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> TURNIP =ITEMS.registerSimpleItem("turnip",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    /** An egg cooked through (modular foods spec): a vanilla egg is thrown, not eaten, so only its cooked form feeds. */
    public static final DeferredItem<net.minecraft.world.item.Item> ROASTED_PUMPKIN = ITEMS.registerSimpleItem("roasted_pumpkin",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.5f).build()));
    public static final DeferredItem<net.minecraft.world.item.Item> FRIED_EGG = ITEMS.registerSimpleItem("fried_egg",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).build()));
    /** A piece of any food, cut at the Prep Table; which food, and into how many, is its {@code food_cut} component. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.FoodSliceItem> FOOD_SLICE = ITEMS.register("food_slice",
            () -> new io.github.soundgoodizerfan.feedback.item.FoodSliceItem(new Item.Properties()));
    /** An empty glass jar; filled with a food at the crafting table, sterilised in the Pressure Vessel (food spec 8). */
    public static final DeferredItem<net.minecraft.world.item.Item> JAR = ITEMS.registerSimpleItem("jar");
    /** A jar with one food in it; the food, and how far canning has taken it, are on the stack. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.JarredFoodItem> JARRED_FOOD = ITEMS.register("jarred_food",
            () -> new io.github.soundgoodizerfan.feedback.item.JarredFoodItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build())));
    /** A glass bottle with a reed spout that holds sauce: filled from the pot or a bowl, poured by holding use over a placed dish. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.SauceBottleItem> SAUCE_BOTTLE = ITEMS.register("sauce_bottle",
            () -> new io.github.soundgoodizerfan.feedback.item.SauceBottleItem(new net.minecraft.world.item.Item.Properties().stacksTo(16)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.skillet.SkilletItem> SKILLET = ITEMS.register("skillet",
            () -> new io.github.soundgoodizerfan.feedback.machine.skillet.SkilletItem(FBlocks.SKILLET.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> HEARTH = ITEMS.registerSimpleBlockItem(FBlocks.HEARTH);
    public static final DeferredItem<BlockItem> ARC_HEARTH = ITEMS.registerSimpleBlockItem(FBlocks.ARC_HEARTH);
    public static final DeferredItem<BlockItem> ARC_HEAD = ITEMS.registerSimpleBlockItem(FBlocks.ARC_HEAD);
    public static final DeferredItem<BlockItem> STAR_BURNER = ITEMS.registerSimpleBlockItem(FBlocks.STAR_BURNER);
    public static final DeferredItem<BlockItem> FUSION_CHAMBER = ITEMS.registerSimpleBlockItem(FBlocks.FUSION_CHAMBER);
    public static final DeferredItem<BlockItem> FISSION_DEVICE = ITEMS.registerSimpleBlockItem(FBlocks.FISSION_DEVICE);
    /** A rod of a conducting material that carries the arc; consumed by nature. See {@code ElectrodeItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.arc.ElectrodeItem> ARC_ELECTRODE = ITEMS.register("arc_electrode",
            () -> new io.github.soundgoodizerfan.feedback.machine.arc.ElectrodeItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    /** A coherer's clapper: a small electromagnet and rod that taps the grains loose after a spark (seat it on the coherer). */
    public static final DeferredItem<net.minecraft.world.item.Item> COHERER_CLAPPER = ITEMS.registerSimpleItem("coherer_clapper");
    public static final DeferredItem<BlockItem> POWER_CUTTER = ITEMS.registerSimpleBlockItem(FBlocks.POWER_CUTTER);
    public static final DeferredItem<BlockItem> AUTO_ENGINEER = ITEMS.registerSimpleBlockItem(FBlocks.AUTO_ENGINEER);
    /** The cutting element of a Power Cutter, of a material stamped on it. See {@code CutterHeadItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem> SAW_HEAD = ITEMS.register("saw_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem(io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.Type.SAW,
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem> PLASMA_HEAD = ITEMS.register("plasma_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem(io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.Type.PLASMA,
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    /** A waterjet nozzle for a Power Cutter: cuts cold stock and any plate with abrasive grit loaded into it, no current. See {@code CutterHeadItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem> WATERJET_HEAD = ITEMS.register("waterjet_head",
            () -> new io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem(io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.Type.WATERJET,
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    /** Records one hand-bench cut and plays it back in a powered machine. See {@code DataStickItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.DataStickItem> DATA_STICK = ITEMS.register("data_stick",
            () -> new io.github.soundgoodizerfan.feedback.item.DataStickItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> INSULATION = ITEMS.registerSimpleBlockItem(FBlocks.INSULATION);
    public static final DeferredItem<BlockItem> GRAPHITE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.GRAPHITE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_GRAPHITE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_GRAPHITE_ORE);
    public static final DeferredItem<BlockItem> SALTPETRE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.SALTPETRE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SALTPETRE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_SALTPETRE_ORE);
    public static final DeferredItem<BlockItem> SULFUR_ORE = ITEMS.registerSimpleBlockItem(FBlocks.SULFUR_ORE);
    public static final DeferredItem<BlockItem> COAL_ORE = ITEMS.registerSimpleBlockItem(FBlocks.COAL_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_COAL_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_COAL_ORE);
    public static final DeferredItem<BlockItem> IRON_ORE = ITEMS.registerSimpleBlockItem(FBlocks.IRON_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_IRON_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_IRON_ORE);
    public static final DeferredItem<BlockItem> COPPER_ORE = ITEMS.registerSimpleBlockItem(FBlocks.COPPER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_COPPER_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_COPPER_ORE);
    public static final DeferredItem<BlockItem> GOLD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.GOLD_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_GOLD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_GOLD_ORE);
    public static final DeferredItem<BlockItem> LAPIS_ORE = ITEMS.registerSimpleBlockItem(FBlocks.LAPIS_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_LAPIS_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_LAPIS_ORE);
    public static final DeferredItem<BlockItem> REDSTONE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.REDSTONE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_REDSTONE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_REDSTONE_ORE);
    public static final DeferredItem<BlockItem> DIAMOND_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DIAMOND_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_DIAMOND_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_DIAMOND_ORE);
    public static final DeferredItem<BlockItem> EMERALD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.EMERALD_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_EMERALD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_EMERALD_ORE);
    public static final DeferredItem<BlockItem> NETHER_GOLD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.NETHER_GOLD_ORE);
    public static final DeferredItem<BlockItem> NETHER_QUARTZ_ORE = ITEMS.registerSimpleBlockItem(FBlocks.NETHER_QUARTZ_ORE);
    public static final DeferredItem<BlockItem> SOLAR_MIRROR = ITEMS.registerSimpleBlockItem(FBlocks.SOLAR_MIRROR);
    public static final DeferredItem<BlockItem> DAMPER =ITEMS.registerSimpleBlockItem(FBlocks.DAMPER);
    public static final DeferredItem<BlockItem> VALVE = ITEMS.registerSimpleBlockItem(FBlocks.VALVE);
    public static final DeferredItem<BlockItem> THERMAL_VALVE = ITEMS.registerSimpleBlockItem(FBlocks.THERMAL_VALVE);
    public static final DeferredItem<BlockItem> REDSTONE_EMITTER = ITEMS.registerSimpleBlockItem(FBlocks.REDSTONE_EMITTER);
    public static final DeferredItem<BlockItem> REDSTONE_RECEIVER = ITEMS.registerSimpleBlockItem(FBlocks.REDSTONE_RECEIVER);
    /** The sided redstone fitting (an item fitted on a face), see {@code fitting/RedstoneAnalogFitting}. */
    public static final DeferredItem<Item> ANALOG_ADAPTER = ITEMS.register("analog_adapter",
            () -> new io.github.soundgoodizerfan.feedback.item.AnalogAdapterItem(new Item.Properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.cable.CableItem> CABLE = ITEMS.register("cable",
            () -> new io.github.soundgoodizerfan.feedback.machine.cable.CableItem(FBlocks.CABLE.get(), new Item.Properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.cable.CableItem> FENCE = ITEMS.register("fence",
            () -> new io.github.soundgoodizerfan.feedback.machine.cable.CableItem(FBlocks.FENCE.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> INDUCTION_COIL = ITEMS.registerSimpleBlockItem(FBlocks.INDUCTION_COIL);
    public static final DeferredItem<BlockItem> INDUCTION_STOVE = ITEMS.registerSimpleBlockItem(FBlocks.INDUCTION_STOVE);
    public static final DeferredItem<BlockItem> PREHEAT_COIL = ITEMS.registerSimpleBlockItem(FBlocks.PREHEAT_COIL);
    public static final DeferredItem<BlockItem> BREAKER = ITEMS.register("breaker",
            () -> new io.github.soundgoodizerfan.feedback.machine.breaker.BreakerItem(FBlocks.BREAKER.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> FUSE = ITEMS.registerSimpleBlockItem(FBlocks.FUSE);
    public static final DeferredItem<BlockItem> COHERER = ITEMS.registerSimpleBlockItem(FBlocks.COHERER);
    public static final DeferredItem<BlockItem> REFLOW_OVEN = ITEMS.registerSimpleBlockItem(FBlocks.REFLOW_OVEN);
    public static final DeferredItem<BlockItem> PHOSPHOR_DISPLAY = ITEMS.registerSimpleBlockItem(FBlocks.PHOSPHOR_DISPLAY);
    public static final DeferredItem<BlockItem> OSCILLOSCOPE = ITEMS.registerSimpleBlockItem(FBlocks.OSCILLOSCOPE);
    /** A substrate with traces and, once pasted, solder. See {@code process/Board}. */
    public static final DeferredItem<Item> TRACE_BOARD = ITEMS.registerItem("trace_board",
            io.github.soundgoodizerfan.feedback.item.BoardItem::new, new Item.Properties());
    /** A soldered board of mounted parts, carrying its properties. See {@code process/Circuit}. */
    public static final DeferredItem<Item> CIRCUIT = ITEMS.registerItem("electronic_circuit",
            io.github.soundgoodizerfan.feedback.item.CircuitItem::new, new Item.Properties());
    /** Held on a pasted board for a joint; heated at any fire. */
    public static final DeferredItem<Item> SOLDERING_IRON = ITEMS.registerItem("soldering_iron",
            io.github.soundgoodizerfan.feedback.item.SolderingIronItem::new, new Item.Properties());
    /** A braid of copper wire that soaks molten solder off a joint, so the soldering iron can lift a part off a finished circuit. It is used up as it soaks. */
    public static final DeferredItem<Item> WICK = ITEMS.registerItem("wick", Item::new,
            new Item.Properties().durability(io.github.soundgoodizerfan.feedback.item.ItemTuning.WICK_LIFTS));
    /** Says how a placed part responds, at its own resolution. */
    public static final DeferredItem<Item> COMPONENT_TESTER = ITEMS.registerItem("component_tester",
            io.github.soundgoodizerfan.feedback.item.ComponentTesterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> WHISKER = ITEMS.registerSimpleBlockItem(FBlocks.WHISKER);
    public static final DeferredItem<BlockItem> RELAY = ITEMS.registerSimpleBlockItem(FBlocks.RELAY);
    /** Rectifying crystals; no deposit yet, creative tab only. */
    public static final DeferredItem<Item> GALENA = ITEMS.registerSimpleItem("galena");
    public static final DeferredItem<Item> PYRITE = ITEMS.registerSimpleItem("pyrite");
    public static final DeferredItem<BlockItem> ELECTROLYTIC_CELL =
            ITEMS.registerSimpleBlockItem(FBlocks.ELECTROLYTIC_CELL);
    public static final DeferredItem<BlockItem> CHARGER = ITEMS.registerSimpleBlockItem(FBlocks.CHARGER);
    public static final DeferredItem<BlockItem> ENERGY_FITTING = ITEMS.registerSimpleBlockItem(FBlocks.ENERGY_FITTING);
    public static final DeferredItem<BlockItem> VIS_TAP = ITEMS.registerSimpleBlockItem(FBlocks.VIS_TAP);
    public static final DeferredItem<BlockItem> ESSENTIA_ADAPTER = ITEMS.registerSimpleBlockItem(FBlocks.ESSENTIA_ADAPTER);
    public static final DeferredItem<BlockItem> ROBOT_DOCK = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_DOCK);
    public static final DeferredItem<BlockItem> LOUDSPEAKER = ITEMS.registerSimpleBlockItem(FBlocks.LOUDSPEAKER);
    public static final DeferredItem<BlockItem> ROBOT_MAST = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_MAST);
    public static final DeferredItem<BlockItem> ROBOT_BOARD = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_BOARD);
    public static final DeferredItem<BlockItem> ROBOT_ARM = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_ARM);
    public static final DeferredItem<BlockItem> ROBOT_BEACON = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_BEACON);
    public static final DeferredItem<BlockItem> ROBOT_REEL = ITEMS.registerSimpleBlockItem(FBlocks.ROBOT_REEL);
    /** The cable between a tether reel and a robot; see {@code robot/TetherCableItem}. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.robot.TetherCableItem> ROBOT_TETHER = ITEMS.register("robot_tether",
            () -> new io.github.soundgoodizerfan.feedback.robot.TetherCableItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> CHARGING_GANTRY = ITEMS.registerSimpleBlockItem(FBlocks.CHARGING_GANTRY);
    public static final DeferredItem<BlockItem> RECTIFIER = ITEMS.registerSimpleBlockItem(FBlocks.RECTIFIER);
    public static final DeferredItem<BlockItem> CONVERTER = ITEMS.registerSimpleBlockItem(FBlocks.CONVERTER);
    public static final DeferredItem<BlockItem> CONVERTER_TAP = ITEMS.registerSimpleBlockItem(FBlocks.CONVERTER_TAP);
    public static final DeferredItem<BlockItem> HEATSINK = ITEMS.registerSimpleBlockItem(FBlocks.HEATSINK);
    public static final DeferredItem<BlockItem> ELECTROSTATIC_GENERATOR =
            ITEMS.registerSimpleBlockItem(FBlocks.ELECTROSTATIC_GENERATOR);
    public static final DeferredItem<BlockItem> BELLOWS = ITEMS.registerSimpleBlockItem(FBlocks.BELLOWS);
    public static final DeferredItem<BlockItem> HAND_BELLOWS = ITEMS.registerSimpleBlockItem(FBlocks.HAND_BELLOWS);
    public static final DeferredItem<BlockItem> BIMETALLIC_STRIP = ITEMS.registerSimpleBlockItem(FBlocks.BIMETALLIC_STRIP);

    public static final DeferredItem<BlockItem> STEAM_ENGINE = ITEMS.registerSimpleBlockItem(FBlocks.STEAM_ENGINE);
    public static final DeferredItem<BlockItem> STEAM_TURBINE = ITEMS.registerSimpleBlockItem(FBlocks.STEAM_TURBINE);
    public static final DeferredItem<BlockItem> TURBINE_STAGE = ITEMS.registerSimpleBlockItem(FBlocks.TURBINE_STAGE);
    public static final DeferredItem<BlockItem> CONDENSER = ITEMS.registerSimpleBlockItem(FBlocks.CONDENSER);
    public static final DeferredItem<BlockItem> CRYSTAL_HOLDER = ITEMS.registerSimpleBlockItem(FBlocks.CRYSTAL_HOLDER);
    public static final DeferredItem<BlockItem> CRYSTAL_BANK = ITEMS.registerSimpleBlockItem(FBlocks.CRYSTAL_BANK);
    public static final DeferredItem<BlockItem> ELECTROLYSER = ITEMS.registerSimpleBlockItem(FBlocks.ELECTROLYSER);
    /** The warden's two drops, and the four sculk-culture blocks (roadmap 6.8). */
    public static final DeferredItem<Item> CULTURE_SEED = ITEMS.registerSimpleItem("culture_seed");
    /** The creeper farm (roadmap 6.6): the pen, the sac a shear takes from it, and the charge cut from the sac. */
    public static final DeferredItem<BlockItem> CREEPER_PEN = ITEMS.registerSimpleBlockItem(FBlocks.CREEPER_PEN);
    public static final DeferredItem<Item> CREEPER_SAC = ITEMS.register("creeper_sac",
            () -> new io.github.soundgoodizerfan.feedback.machine.creeper.CreeperSacItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CREEPER_CHARGE = ITEMS.registerSimpleItem("creeper_charge");
    public static final DeferredItem<Item> RELAY_ORGAN = ITEMS.registerSimpleItem("relay_organ");
    public static final DeferredItem<BlockItem> CULTURE_DISH = ITEMS.registerSimpleBlockItem(FBlocks.CULTURE_DISH);
    public static final DeferredItem<BlockItem> SCULK_GROWER = ITEMS.registerSimpleBlockItem(FBlocks.SCULK_GROWER);
    public static final DeferredItem<BlockItem> CATALYST_TAP = ITEMS.registerSimpleBlockItem(FBlocks.CATALYST_TAP);
    public static final DeferredItem<BlockItem> ORB_ABSORBER = ITEMS.registerSimpleBlockItem(FBlocks.ORB_ABSORBER);
    public static final DeferredItem<BlockItem> ORE_TAP = ITEMS.registerSimpleBlockItem(FBlocks.ORE_TAP);
    /** The sensing parts of the four XP taps: each is the one thing that tells its tap what to draw from. */
    public static final DeferredItem<Item> ORE_PICKUP = ITEMS.registerSimpleItem("ore_pickup");
    public static final DeferredItem<Item> TOKEN_READER = ITEMS.registerSimpleItem("token_reader");
    public static final DeferredItem<Item> CHARGE_CELL = ITEMS.registerSimpleItem("charge_cell");
    public static final DeferredItem<Item> VESSEL_PORT = ITEMS.registerSimpleItem("vessel_port");
    public static final DeferredItem<BlockItem> TRADE_TAP = ITEMS.registerSimpleBlockItem(FBlocks.TRADE_TAP);
    public static final DeferredItem<BlockItem> SMELTER_TAP = ITEMS.registerSimpleBlockItem(FBlocks.SMELTER_TAP);
    public static final DeferredItem<BlockItem> DISENCHANT_STONE = ITEMS.registerSimpleBlockItem(FBlocks.DISENCHANT_STONE);
    public static final DeferredItem<BlockItem> SCULK_RELAY = ITEMS.registerSimpleBlockItem(FBlocks.SCULK_RELAY);
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.sculk.DataSensorItem> DATA_SENSOR =
            ITEMS.register("data_sensor", () -> new io.github.soundgoodizerfan.feedback.machine.sculk.DataSensorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.glow.AuraSensorItem> AURA_SENSOR =
            ITEMS.register("aura_sensor", () -> new io.github.soundgoodizerfan.feedback.machine.glow.AuraSensorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.ward.WardGaugeItem> WARD_GAUGE =
            ITEMS.register("ward_gauge", () -> new io.github.soundgoodizerfan.feedback.machine.ward.WardGaugeItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.source.SourceGaugeItem> SOURCE_GAUGE =
            ITEMS.register("source_gauge", () -> new io.github.soundgoodizerfan.feedback.machine.source.SourceGaugeItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> SPELL_RECEIVER = ITEMS.registerSimpleBlockItem(FBlocks.SPELL_RECEIVER);
    public static final DeferredItem<BlockItem> ORDER_READER = ITEMS.registerSimpleBlockItem(FBlocks.ORDER_READER);
    public static final DeferredItem<BlockItem> SOURCE_HEARTH = ITEMS.registerSimpleBlockItem(FBlocks.SOURCE_HEARTH);
    public static final DeferredItem<BlockItem> BINDING_BRAZIER = ITEMS.registerSimpleBlockItem(FBlocks.BINDING_BRAZIER);
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.glow.MatrixTallyItem> MATRIX_TALLY =
            ITEMS.register("matrix_tally", () -> new io.github.soundgoodizerfan.feedback.machine.glow.MatrixTallyItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.mana.ManaGaugeItem> MANA_GAUGE =
            ITEMS.register("mana_gauge", () -> new io.github.soundgoodizerfan.feedback.machine.mana.ManaGaugeItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> AMPERELLIA = ITEMS.registerSimpleBlockItem(FBlocks.AMPERELLIA);
    public static final DeferredItem<BlockItem> AMPERELLIA_COLLECTOR = ITEMS.registerSimpleBlockItem(FBlocks.AMPERELLIA_COLLECTOR);
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.membrane.MembraneSensorItem> MEMBRANE_SENSOR =
            ITEMS.register("membrane_sensor", () -> new io.github.soundgoodizerfan.feedback.machine.membrane.MembraneSensorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.xp.XpWireItem> XP_WIRE = ITEMS.register("xp_wire",
            () -> new io.github.soundgoodizerfan.feedback.machine.xp.XpWireItem(FBlocks.XP_WIRE.get(), new Item.Properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateItem> LEVITATION_PLATE = ITEMS.register("levitation_plate",
            () -> new io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateItem(FBlocks.LEVITATION_PLATE.get(), new Item.Properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.levitation.LevitationSleeveItem> LEVITATION_SLEEVE = ITEMS.register("levitation_sleeve",
            () -> new io.github.soundgoodizerfan.feedback.machine.levitation.LevitationSleeveItem(new Item.Properties()));
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.bearing.CouplingSleeveItem> COUPLING_SLEEVE = ITEMS.register("coupling_sleeve",
            () -> new io.github.soundgoodizerfan.feedback.machine.bearing.CouplingSleeveItem(new Item.Properties()));
    /** A plate lid for a placed crucible: shut it keeps air from the charge. Its material rides on the stack. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleLidItem> CRUCIBLE_LID = ITEMS.register("crucible_lid",
            () -> new io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleLidItem(new Item.Properties()));
    /** A pyroelectric plate in any crystal that has the coupling: the heating rate of what it is mounted on. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.pyro.PyroPlateItem> PYRO_PLATE =
            ITEMS.register("pyro_plate", () -> new io.github.soundgoodizerfan.feedback.machine.pyro.PyroPlateItem(new Item.Properties()));

    public static final DeferredItem<BlockItem> HYDRIDE_BED = ITEMS.registerSimpleBlockItem(FBlocks.HYDRIDE_BED);
    public static final DeferredItem<BlockItem> DERRICK_BASE = ITEMS.registerSimpleBlockItem(FBlocks.DERRICK_BASE);
    public static final DeferredItem<BlockItem> DERRICK_CASING = ITEMS.registerSimpleBlockItem(FBlocks.DERRICK_CASING);
    public static final DeferredItem<BlockItem> EXTRACTION_FEED = ITEMS.registerSimpleBlockItem(FBlocks.EXTRACTION_FEED);
    public static final DeferredItem<BlockItem> EXTRACTION_STAGE = ITEMS.registerSimpleBlockItem(FBlocks.EXTRACTION_STAGE);
    public static final DeferredItem<BlockItem> FURNACE_HEARTH = ITEMS.registerSimpleBlockItem(FBlocks.FURNACE_HEARTH);
    public static final DeferredItem<BlockItem> FURNACE_BOSH = ITEMS.registerSimpleBlockItem(FBlocks.FURNACE_BOSH);
    public static final DeferredItem<BlockItem> FURNACE_SHAFT = ITEMS.registerSimpleBlockItem(FBlocks.FURNACE_SHAFT);
    public static final DeferredItem<BlockItem> TUYERE = ITEMS.registerSimpleBlockItem(FBlocks.TUYERE);
    public static final DeferredItem<BlockItem> COOLING_TOWER = ITEMS.registerSimpleBlockItem(FBlocks.COOLING_TOWER);
    public static final DeferredItem<BlockItem> FIELD_COIL = ITEMS.registerSimpleBlockItem(FBlocks.FIELD_COIL);
    public static final DeferredItem<BlockItem> TURBINE_HOUSE = ITEMS.registerSimpleBlockItem(FBlocks.TURBINE_HOUSE);
    public static final DeferredItem<BlockItem> PENSTOCK = ITEMS.registerSimpleBlockItem(FBlocks.PENSTOCK);
    public static final DeferredItem<BlockItem> DAM_INTAKE = ITEMS.registerSimpleBlockItem(FBlocks.DAM_INTAKE);
    public static final DeferredItem<BlockItem> WELLHEAD = ITEMS.registerSimpleBlockItem(FBlocks.WELLHEAD);
    public static final DeferredItem<Item> GHAST_BLADDER = ITEMS.registerSimpleItem("ghast_bladder");
    /** Netherite as it comes from the mould: soft until it is soul-tempered. */
    public static final DeferredItem<Item> CAST_NETHERITE_INGOT = ITEMS.registerSimpleItem("cast_netherite_ingot");
    /** Netherite synthesis: the blended powder of cermet, tungsten and cobalt, and the pressed compact that is sintered. */
    public static final DeferredItem<Item> NETHERITE_POWDER = ITEMS.registerSimpleItem("netherite_powder");
    public static final DeferredItem<Item> NETHERITE_GREEN_COMPACT = ITEMS.registerSimpleItem("netherite_green_compact");
    public static final DeferredItem<Item> WORN_NETHERITE_BITS = ITEMS.registerSimpleItem("worn_netherite_bits");
    public static final DeferredItem<BlockItem> REACTOR_CORE = ITEMS.registerSimpleBlockItem(FBlocks.REACTOR_CORE);
    public static final DeferredItem<BlockItem> FUEL_CHANNEL = ITEMS.registerSimpleBlockItem(FBlocks.FUEL_CHANNEL);
    public static final DeferredItem<BlockItem> CONTROL_ASSEMBLY = ITEMS.registerSimpleBlockItem(FBlocks.CONTROL_ASSEMBLY);
    public static final DeferredItem<BlockItem> SCRAM_TRIP = ITEMS.registerSimpleBlockItem(FBlocks.SCRAM_TRIP);
    public static final DeferredItem<BlockItem> SPENT_FUEL_POOL = ITEMS.registerSimpleBlockItem(FBlocks.SPENT_FUEL_POOL);
    public static final DeferredItem<BlockItem> COOLANT_PORT = ITEMS.registerSimpleBlockItem(FBlocks.COOLANT_PORT);
    public static final DeferredItem<BlockItem> COOLANT_CHANNEL = ITEMS.registerSimpleBlockItem(FBlocks.COOLANT_CHANNEL);
    public static final DeferredItem<BlockItem> NEUTRON_REFLECTOR = ITEMS.registerSimpleBlockItem(FBlocks.NEUTRON_REFLECTOR);
    public static final DeferredItem<BlockItem> STAR_SEAT = ITEMS.registerSimpleBlockItem(FBlocks.STAR_SEAT);
    /** Reads a reactor core's neutron flux. */
    public static final DeferredItem<Item> FLUX_METER =
            ITEMS.registerItem("flux_meter", io.github.soundgoodizerfan.feedback.item.FluxMeterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> GRAPHITE_MODERATOR = ITEMS.registerSimpleBlockItem(FBlocks.GRAPHITE_MODERATOR);
    public static final DeferredItem<BlockItem> IMPACT_PENDULUM = ITEMS.registerSimpleBlockItem(FBlocks.IMPACT_PENDULUM);
    public static final DeferredItem<BlockItem> STRIKE_POST = ITEMS.registerSimpleBlockItem(FBlocks.STRIKE_POST);
    public static final DeferredItem<BlockItem> SHEAVE = ITEMS.registerSimpleBlockItem(FBlocks.SHEAVE);
    public static final DeferredItem<BlockItem> PITON = ITEMS.registerSimpleBlockItem(FBlocks.PITON);
    public static final DeferredItem<BlockItem> WINCH = ITEMS.registerSimpleBlockItem(FBlocks.WINCH);
    public static final DeferredItem<BlockItem> SHOCK_CAPSULE = ITEMS.registerSimpleBlockItem(FBlocks.SHOCK_CAPSULE);
    /** Nanodiamond from a shock capsule: too small to cut, enough to seed a growth. */
    /** The refined-redstone superconductor chain (process/WorkHardening, thermal_process/superconductor_*): purified dust, the blend, the calcined powder, the silver-sheathed billet it is drawn from. */
    public static final DeferredItem<Item> PURIFIED_REDSTONE = ITEMS.registerSimpleItem("purified_redstone");
    public static final DeferredItem<Item> SUPERCONDUCTOR_BLEND = ITEMS.registerSimpleItem("superconductor_blend");
    public static final DeferredItem<Item> CALCINED_BLEND = ITEMS.registerSimpleItem("calcined_blend");
    public static final DeferredItem<Item> SHEATHED_BILLET = ITEMS.registerSimpleItem("sheathed_billet");
    public static final DeferredItem<Item> DIAMOND_GRIT = ITEMS.registerSimpleItem("diamond_grit");
    /** A chip of diamond a crystal grows on, in a Reactor (high pressure or vapour). */
    public static final DeferredItem<Item> DIAMOND_SEED = ITEMS.registerSimpleItem("diamond_seed");
    public static final DeferredItem<BlockItem> CORE_SLAG = ITEMS.registerSimpleBlockItem(FBlocks.CORE_SLAG);
    public static final DeferredItem<BlockItem> DEMON_CORE = ITEMS.registerSimpleBlockItem(FBlocks.DEMON_CORE);
    public static final DeferredItem<BlockItem> SLAG = ITEMS.registerSimpleBlockItem(FBlocks.SLAG);
    public static final DeferredItem<BlockItem> SMELTERY_BRICKS = ITEMS.registerSimpleBlockItem(FBlocks.SMELTERY_BRICKS);
    public static final DeferredItem<net.minecraft.world.item.Item> SMELTERY_BRICK = ITEMS.registerSimpleItem("smeltery_brick");
    public static final DeferredItem<BlockItem> SMELTERY_CONTROLLER = ITEMS.registerSimpleBlockItem(FBlocks.SMELTERY_CONTROLLER);
    public static final DeferredItem<BlockItem> SMELTERY_FAUCET = ITEMS.registerSimpleBlockItem(FBlocks.SMELTERY_FAUCET);
    public static final DeferredItem<Item> FUEL_ROD = ITEMS.registerSimpleItem("fuel_rod");
    public static final DeferredItem<Item> THORIUM_FUEL_ROD = ITEMS.registerSimpleItem("thorium_fuel_rod");
    public static final DeferredItem<Item> ENRICHED_FUEL_ROD = ITEMS.registerSimpleItem("enriched_fuel_rod");
    public static final DeferredItem<Item> PLUTONIUM_FUEL_ROD = ITEMS.registerSimpleItem("plutonium_fuel_rod");
    public static final DeferredItem<Item> BREEDER_ROD = ITEMS.registerSimpleItem("breeder_rod");
    public static final DeferredItem<Item> SPENT_FUEL_ROD = ITEMS.registerSimpleItem("spent_fuel_rod");
    /** A blaze rod that has given up its charge; a hot rod is the vanilla one. Never a percentage, two states. */
    public static final DeferredItem<Item> SPENT_BLAZE_ROD = ITEMS.registerSimpleItem("spent_blaze_rod");
    /** What a spent rod grinds to: powder with nothing left to burn. */
    public static final DeferredItem<Item> INERT_BLAZE_DUST = ITEMS.registerSimpleItem("inert_blaze_dust");
    public static final DeferredItem<BlockItem> MAGMA_HEAD = ITEMS.registerSimpleBlockItem(FBlocks.MAGMA_HEAD);
    public static final DeferredItem<BlockItem> SEEP = ITEMS.registerSimpleBlockItem(FBlocks.SEEP);
    public static final DeferredItem<BlockItem> SOUL_SEEP = ITEMS.registerSimpleBlockItem(FBlocks.SOUL_SEEP);
    public static final DeferredItem<BlockItem> ECHO_SEEP = ITEMS.registerSimpleBlockItem(FBlocks.ECHO_SEEP);
    public static final DeferredItem<BlockItem> CASTING_BASIN = ITEMS.registerSimpleBlockItem(FBlocks.CASTING_BASIN);
    public static final DeferredItem<BlockItem> CASTING_TABLE = ITEMS.registerSimpleBlockItem(FBlocks.CASTING_TABLE);
    public static final DeferredItem<BlockItem> SMELTERY_DRAIN = ITEMS.registerSimpleBlockItem(FBlocks.SMELTERY_DRAIN);
    public static final DeferredItem<BlockItem> COKE_OVEN_CONTROLLER = ITEMS.registerSimpleBlockItem(FBlocks.COKE_OVEN_CONTROLLER);
    public static final DeferredItem<BlockItem> COKE_OVEN_HATCH = ITEMS.registerSimpleBlockItem(FBlocks.COKE_OVEN_HATCH);
    public static final DeferredItem<BlockItem> COKE_OVEN_TAP = ITEMS.registerSimpleBlockItem(FBlocks.COKE_OVEN_TAP);
    /** Bone charred with no air: a porous black carbon in bone mineral ({@code material/bone_char.json}). */
    public static final DeferredItem<net.minecraft.world.item.Item> BONE_CHAR = ITEMS.registerSimpleItem("bone_char");
    /** Logs charred past charcoal's band: a harder, denser charcoal that burns between charcoal and coke ({@code material/hard_charcoal.json}). */
    public static final DeferredItem<net.minecraft.world.item.Item> HARD_CHARCOAL = ITEMS.registerSimpleItem("hard_charcoal");
    /** Baked coal: the coke oven's product, a hotter and longer fuel than coal and the carbon of later steel ({@code material/coke.json}). */
    public static final DeferredItem<net.minecraft.world.item.Item> COKE = ITEMS.registerSimpleItem("coke");
    /** Its material (and so its hardness) is stamped on it, as on any tool head. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBitItem> DERRICK_BIT = ITEMS.register("derrick_bit",
            () -> new io.github.soundgoodizerfan.feedback.machine.derrick.DerrickBitItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> REBOILER = ITEMS.registerSimpleBlockItem(FBlocks.REBOILER);
    public static final DeferredItem<BlockItem> REACTOR = ITEMS.registerSimpleBlockItem(FBlocks.REACTOR);
    public static final DeferredItem<BlockItem> GAS_TURBINE = ITEMS.registerSimpleBlockItem(FBlocks.GAS_TURBINE);
    public static final DeferredItem<BlockItem> FLARE = ITEMS.registerSimpleBlockItem(FBlocks.FLARE);
    /** Found in the world, not made: only the operator tab holds them. */
    public static final DeferredItem<BlockItem> BLOCK_CAMERA = ITEMS.registerSimpleBlockItem(FBlocks.BLOCK_CAMERA);
    public static final DeferredItem<BlockItem> CAMERA_POLE = ITEMS.registerSimpleBlockItem(FBlocks.CAMERA_POLE);
    /** What is left of soul sand after the retort: the carbon-poor residue, sand-like (petrochemistry spec 10.1). */
    public static final DeferredItem<net.minecraft.world.item.Item> HUSK_SAND = ITEMS.registerSimpleItem("husk_sand");

    /**
     * The slice's second instrument, and the one that reveals rather than refines.
     * <p>
     * Copper foil is in it, which is why beat 1's first overrun had to be a sidegrade: the mistake
     * the hammer makes on the way past a plate is the material this is built out of.
     */
    public static final DeferredItem<Item> THERMOMETER =
            ITEMS.registerItem("thermometer", ThermometerItem::new, new Item.Properties().stacksTo(1));

    /** A thermometer whose column is a chosen liquid in a chosen glass; see {@code LiquidThermometerItem}. */
    public static final DeferredItem<Item> LIQUID_THERMOMETER =
            ITEMS.registerItem("liquid_thermometer", io.github.soundgoodizerfan.feedback.item.LiquidThermometerItem::new, new Item.Properties().stacksTo(1));

    /** A thermometer that reads at a distance through a lens; see {@code PyrometerItem}. */
    public static final DeferredItem<Item> PYROMETER =
            ITEMS.registerItem("pyrometer", io.github.soundgoodizerfan.feedback.item.PyrometerItem::new,
                    new Item.Properties().stacksTo(1));

    /** Reads a boiler's or pressure vessel's pressure; the thermometer's sibling. */
    /** Reads the level and points of an XP container, holder, wire run, player or villager. */
    public static final DeferredItem<Item> XP_METER =
            ITEMS.registerItem("xp_meter", io.github.soundgoodizerfan.feedback.item.XpMeterItem::new,
                    new Item.Properties().stacksTo(1));

    /** A notebook that records the named dishes its carrier has eaten. See {@code DishCodexItem}. */
    public static final DeferredItem<Item> DISH_CODEX =
            ITEMS.registerItem("dish_codex", io.github.soundgoodizerfan.feedback.item.DishCodexItem::new,
                    new Item.Properties().stacksTo(1));

    /** A waxed pot that seals one dish against spoilage and sets it down as a placed dish. See {@code LiddedPotItem}. */
    public static final DeferredItem<Item> LIDDED_POT =
            ITEMS.registerItem("lidded_pot", io.github.soundgoodizerfan.feedback.item.LiddedPotItem::new,
                    new Item.Properties().stacksTo(1));

    /** A spike that reads a food's cook, char and water. See {@code CookProbeItem}. */
    public static final DeferredItem<Item> COOK_PROBE =
            ITEMS.registerItem("cook_probe", io.github.soundgoodizerfan.feedback.item.CookProbeItem::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> HYDROMETER =
            ITEMS.registerItem("hydrometer", io.github.soundgoodizerfan.feedback.item.HydrometerItem::new,
                    new Item.Properties().stacksTo(1));

    /** Links a machine so the recipe browser sets its reach beside what a recipe asks for. See {@code ReachProbeItem}. */
    public static final DeferredItem<Item> REACH_PROBE =
            ITEMS.registerItem("reach_probe", io.github.soundgoodizerfan.feedback.item.ReachProbeItem::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> LIGHT_METER =
            ITEMS.registerItem("light_meter", io.github.soundgoodizerfan.feedback.item.LightMeterItem::new,
                    new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> PRESSURE_GAUGE =
            ITEMS.registerItem("pressure_gauge", io.github.soundgoodizerfan.feedback.item.PressureGaugeItem::new,
                    new Item.Properties().stacksTo(1));

    // Beat 2's materials. Burnt Iron is the overrun and it is a dead end on purpose -- the
    // thermal chain's first mistake is a loss, where the mechanical chain's first mistake was
    // foil. One of the two beats has to teach that overrun is sometimes simply bad.
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
    public static final DeferredItem<Item> SCRAP_METAL = ITEMS.registerSimpleItem("scrap_metal");
    public static final DeferredItem<Item> CHARRED_REMAINS = ITEMS.registerSimpleItem("charred_remains");
    public static final DeferredItem<Item> CRACKED_CERAMIC = ITEMS.registerSimpleItem("cracked_ceramic");
    public static final DeferredItem<Item> POROUS_SINTER = ITEMS.registerSimpleItem("porous_sinter");
    public static final DeferredItem<Item> CERMET_POWDER = ITEMS.registerSimpleItem("cermet_powder");
    public static final DeferredItem<Item> PTFE_POWDER = ITEMS.registerSimpleItem("ptfe_powder");
    public static final DeferredItem<Item> CERMET_GREEN_COMPACT = ITEMS.registerSimpleItem("cermet_green_compact");
    /** The notebook a first planet sighting hands over; its tooltip lists the planets its owner has resolved and what was seen of each. */
    public static final DeferredItem<Item> SKY_NOTEBOOK = ITEMS.registerSimpleItem("sky_notebook", new Item.Properties().stacksTo(1));
    /** Alumina powder die-pressed to a tile shape, before it is sintered. */
    public static final DeferredItem<Item> ALUMINA_GREEN_COMPACT = ITEMS.registerSimpleItem("alumina_green_compact");
    /** A sintered alumina tile: the hard ceramic face of ceramic-steel armour. */
    public static final DeferredItem<Item> ALUMINA_TILE = ITEMS.registerSimpleItem("alumina_tile");
    public static final DeferredItem<Item> TUNGSTEN_CARBIDE_POWDER = ITEMS.registerSimpleItem("tungsten_carbide_powder");
    public static final DeferredItem<Item> TUNGSTEN_CARBIDE_GREEN_COMPACT = ITEMS.registerSimpleItem("tungsten_carbide_green_compact");
    /** What end stone leaves after its trapped hydrogen is driven off: a porous, very light insulating rock (the {@code porous_aggregate} material's raw form). */
    public static final DeferredItem<Item> POROUS_AGGREGATE = ITEMS.registerSimpleItem("porous_aggregate");
    /** Pressed from silica, a redstone-chromium phase and teleportant: a pearl in every use. */
    public static final DeferredItem<Item> SYNTHETIC_PEARL = ITEMS.registerSimpleItem("synthetic_pearl");
    /** A pearl tuned to a bonded pair: points at the other end. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.TunedEyeItem> TUNED_EYE = ITEMS.register("tuned_eye",
            () -> new io.github.soundgoodizerfan.feedback.item.TunedEyeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> RARE_EARTH_MAGNET_POWDER = ITEMS.registerSimpleItem("rare_earth_magnet_powder");
    public static final DeferredItem<Item> RARE_EARTH_MAGNET_GREEN_COMPACT = ITEMS.registerSimpleItem("rare_earth_magnet_green_compact");
    /** Sintered but not yet a magnet: a strong electromagnet turns it into a rare-earth magnet ingot. */
    public static final DeferredItem<Item> RARE_EARTH_MAGNET_BLANK = ITEMS.registerSimpleItem("rare_earth_magnet_blank");
    /** Osmium from the tetroxide's reduction, its pressable powder, the pressed compact and the sintered slug that is the vanilla Heavy Core (material {@code heavy_core}, form {@code slug}). */
    public static final DeferredItem<Item> OSMIUM_SPONGE = ITEMS.registerSimpleItem("osmium_sponge");
    public static final DeferredItem<Item> OSMIUM_POWDER = ITEMS.registerSimpleItem("osmium_powder");
    public static final DeferredItem<Item> OSMIUM_GREEN_COMPACT = ITEMS.registerSimpleItem("osmium_green_compact");
    /** Iridium left behind when osmiridium gives up its osmium as tetroxide, and rhenium from the roast of molybdenite; each is reduced, pressed and sintered to a slug like osmium. */
    public static final DeferredItem<Item> IRIDIUM_RESIDUE = ITEMS.registerSimpleItem("iridium_residue");
    public static final DeferredItem<Item> IRIDIUM_SPONGE = ITEMS.registerSimpleItem("iridium_sponge");
    public static final DeferredItem<Item> IRIDIUM_POWDER = ITEMS.registerSimpleItem("iridium_powder");
    public static final DeferredItem<Item> IRIDIUM_GREEN_COMPACT = ITEMS.registerSimpleItem("iridium_green_compact");
    public static final DeferredItem<Item> MOLYBDENUM_CALCINE = ITEMS.registerSimpleItem("molybdenum_calcine");
    public static final DeferredItem<Item> RHENIUM_OXIDE = ITEMS.registerSimpleItem("rhenium_oxide");
    public static final DeferredItem<Item> RHENIUM_SPONGE = ITEMS.registerSimpleItem("rhenium_sponge");
    public static final DeferredItem<Item> RHENIUM_POWDER = ITEMS.registerSimpleItem("rhenium_powder");
    public static final DeferredItem<Item> RHENIUM_GREEN_COMPACT = ITEMS.registerSimpleItem("rhenium_green_compact");
    /** Gold concentrate wetted with mercury (material {@code gold_amalgam}, form {@code dust}); a retort drives the mercury off and leaves the gold. */
    public static final DeferredItem<Item> GOLD_AMALGAM = ITEMS.registerSimpleItem("gold_amalgam");
    public static final DeferredItem<Item> BURNT_IRON = ITEMS.registerSimpleItem("burnt_iron");
    /** The bloomery's spongy iron, slag in it as {@code MadeOf.flaw}; shingled at the anvil or the Mechanical Hammer into wrought iron. */
    public static final DeferredItem<Item> IRON_BLOOM = ITEMS.registerItem("iron_bloom", io.github.soundgoodizerfan.feedback.item.BloomItem::new);
    /** What a bloom gives up when it is worked: iron-rich slag, re-crushable and meltable for the iron it still holds. */
    public static final DeferredItem<Item> BLOOMERY_SLAG = ITEMS.registerSimpleItem("bloomery_slag");
    public static final DeferredItem<Item> HARDENED_STEEL = ITEMS.registerSimpleItem("hardened_steel");
    /** Tempering's result -- brittle no longer. See {@code data/feedback/thermal_process/tempered_steel.json}. */
    public static final DeferredItem<Item> TEMPERED_STEEL = ITEMS.registerSimpleItem("tempered_steel");

    // Tin and zinc ingots: plain items the ore lines (ore_vein tin, zinc, zinc_blende) smelt into,
    // and what bronze and brass's alloy chemistry names.
    public static final DeferredItem<Item> TIN_INGOT = ITEMS.registerSimpleItem("tin_ingot");
    public static final DeferredItem<Item> ZINC_INGOT = ITEMS.registerSimpleItem("zinc_ingot");

    /** Copper's two alloys. See {@code data/feedback/mixture/} for the composition windows and
     * {@link io.github.soundgoodizerfan.feedback.process.AlloyMix} for how a crucible mixes them. */
    public static final DeferredItem<Item> BRONZE_INGOT = ITEMS.registerSimpleItem("bronze_ingot");
    public static final DeferredItem<Item> BRASS_INGOT = ITEMS.registerSimpleItem("brass_ingot");

    /** Melts and casts exactly like a metal -- see {@code data/feedback/thermal_process/
     * molten_glass.json} and {@code casting/glass_ingot.json}. Deliberately not TFC's glassblowing
     * minigame; that stays a bigger, separate feature if it's ever wanted. */
    public static final DeferredItem<Item> GLASS_INGOT = ITEMS.registerSimpleItem("glass_ingot");

    /** Fired, not melted -- a vessel taken too hot vitrifies the batch into nothing rather than
     * producing a liquid to cast. See {@code data/feedback/thermal_process/ceramic.json}. */
    public static final DeferredItem<Item> CERAMIC = ITEMS.registerSimpleItem("ceramic");

    /** Dipped, not fired a second time -- a real ceramic glaze is a glass coating, so this is
     * {@link #CERAMIC} dipped in a vessel holding molten glass. See {@code
     * data/feedback/dip/glazed_ceramic.json} and {@code machine/dip/Dipping.java}. */
    public static final DeferredItem<Item> GLAZED_CERAMIC = ITEMS.registerSimpleItem("glazed_ceramic");
    /** A pot of glaze brushed onto one placed block so taint and flux cannot eat it. See {@code core/hazard/Coats}. */
    public static final DeferredItem<Item> TAINT_GLAZE = ITEMS.register("taint_glaze",
            () -> new io.github.soundgoodizerfan.feedback.item.TaintGlazeItem(new Item.Properties().stacksTo(16)));

    // Firebrick's own raw material, distinct from ordinary pottery clay -- no ore, no worldgen
    // yet, same call as tin/zinc.
    public static final DeferredItem<Item> KAOLINITE = ITEMS.registerSimpleItem("kaolinite");
    public static final DeferredItem<Item> FIREBRICK = ITEMS.registerSimpleItem("firebrick");

    /** Real graphitization is solid-state -- carbon recrystallizes under extreme heat, it never
     * passes through a liquid phase -- so this is a {@code ThermalProcess} like steel, not a melt.
     * {@code data/feedback/thermal_process/graphite.json}'s band (2200-2600 Tu) is well above
     * anything the mod's current fuels reach; that is a deliberate, honest hard gate (§7 -- the
     * recipe was never locked, no fire is hot enough yet) rather than a mistake to fix. */
    public static final DeferredItem<Item> GRAPHITE = ITEMS.registerSimpleItem("graphite");
    public static final DeferredItem<Item> SALTPETRE = ITEMS.registerSimpleItem("saltpetre");
    /** The sodium salt of a fatty acid (hydrolysing a fat with lye, {@code OrganicRules}). */
    /** What a fire starved of air leaves: unburnt carbon ({@code Combustion}). */
    public static final DeferredItem<Item> SOOT = ITEMS.registerSimpleItem("soot");
    public static final DeferredItem<Item> SOAP = ITEMS.registerSimpleItem("soap");
    public static final DeferredItem<Item> SULFUR = ITEMS.registerSimpleItem("sulfur");

    /** A full metal, same shape as copper/iron/gold/tin/zinc -- melt, cast, nothing speculative. */
    public static final DeferredItem<Item> LEAD_INGOT = ITEMS.registerSimpleItem("lead_ingot");

    public static final DeferredItem<BlockItem> TIN_ORE = ITEMS.registerSimpleBlockItem(FBlocks.TIN_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TIN_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_TIN_ORE);
    public static final DeferredItem<BlockItem> ZINC_ORE = ITEMS.registerSimpleBlockItem(FBlocks.ZINC_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_ZINC_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_ZINC_ORE);
    public static final DeferredItem<BlockItem> LEAD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.LEAD_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_LEAD_ORE = ITEMS.registerSimpleBlockItem(FBlocks.DEEPSLATE_LEAD_ORE);
    public static final DeferredItem<BlockItem> GALENA_ORE = ITEMS.registerSimpleBlockItem(FBlocks.GALENA_ORE);
    public static final DeferredItem<BlockItem> PYRITE_ORE = ITEMS.registerSimpleBlockItem(FBlocks.PYRITE_ORE);
    public static final DeferredItem<BlockItem> KAOLINITE_DEPOSIT = ITEMS.registerSimpleBlockItem(FBlocks.KAOLINITE_DEPOSIT);
    public static final DeferredItem<BlockItem> REGOLITH = ITEMS.registerSimpleBlockItem(FBlocks.REGOLITH);
    public static final DeferredItem<BlockItem> BLEACHED_ROCK = ITEMS.registerSimpleBlockItem(FBlocks.BLEACHED_ROCK);
    public static final DeferredItem<BlockItem> RUST_STAINED_ROCK = ITEMS.registerSimpleBlockItem(FBlocks.RUST_STAINED_ROCK);
    public static final DeferredItem<BlockItem> MINT_CRYSTAL = ITEMS.registerSimpleBlockItem(FBlocks.MINT_CRYSTAL);
    public static final DeferredItem<BlockItem> ROSE_CRYSTAL = ITEMS.registerSimpleBlockItem(FBlocks.ROSE_CRYSTAL);
    public static final DeferredItem<BlockItem> MINT_CRYSTAL_CLUSTER = ITEMS.registerSimpleBlockItem(FBlocks.MINT_CRYSTAL_CLUSTER);
    public static final DeferredItem<BlockItem> ROSE_CRYSTAL_CLUSTER = ITEMS.registerSimpleBlockItem(FBlocks.ROSE_CRYSTAL_CLUSTER);
    public static final DeferredItem<BlockItem> CRYSTAL_ROCK = ITEMS.registerSimpleBlockItem(FBlocks.CRYSTAL_ROCK);
    public static final DeferredItem<BlockItem> NITROGEN_SEEP = ITEMS.registerSimpleBlockItem(FBlocks.NITROGEN_SEEP);
    public static final DeferredItem<BlockItem> NITROGEN_ICE = ITEMS.registerSimpleBlockItem(FBlocks.NITROGEN_ICE);
    public static final DeferredItem<BlockItem> SALT_DEPOSIT = ITEMS.registerSimpleBlockItem(FBlocks.SALT_DEPOSIT);
    public static final DeferredItem<BlockItem> COPPER_FLOWER = ITEMS.registerSimpleBlockItem(FBlocks.COPPER_FLOWER);
    public static final DeferredItem<BlockItem> ZINC_VIOLET = ITEMS.registerSimpleBlockItem(FBlocks.ZINC_VIOLET);
    public static final DeferredItem<BlockItem> RUSTY_SOIL = ITEMS.registerSimpleBlockItem(FBlocks.RUSTY_SOIL);
    public static final DeferredItem<BlockItem> BLEACHED_SOIL = ITEMS.registerSimpleBlockItem(FBlocks.BLEACHED_SOIL);
    public static final DeferredItem<BlockItem> SOOTY_SOIL = ITEMS.registerSimpleBlockItem(FBlocks.SOOTY_SOIL);
    public static final DeferredItem<BlockItem> BLADDER_CAMPION = ITEMS.registerSimpleBlockItem(FBlocks.BLADDER_CAMPION);
    public static final DeferredItem<BlockItem> BLACK_SAND = ITEMS.registerSimpleBlockItem(FBlocks.BLACK_SAND);
    public static final DeferredItem<BlockItem> GOSSAN_RUBBLE = ITEMS.registerSimpleBlockItem(FBlocks.GOSSAN_RUBBLE);
    public static final DeferredItem<BlockItem> TARNISHED_SOIL = ITEMS.registerSimpleBlockItem(FBlocks.TARNISHED_SOIL);
    public static final DeferredItem<BlockItem> LEAD_CHEST = ITEMS.registerSimpleBlockItem(FBlocks.LEAD_CHEST);
    public static final DeferredItem<BlockItem> AMMO_CRATE = ITEMS.registerSimpleBlockItem(FBlocks.AMMO_CRATE);

    /** What tin, zinc and lead ore drop: ore as dug, before smelting (vanilla has raw_iron, raw_copper, raw_gold). */
    public static final DeferredItem<Item> RAW_TIN = ITEMS.registerSimpleItem("raw_tin");
    public static final DeferredItem<Item> RAW_ZINC = ITEMS.registerSimpleItem("raw_zinc");
    public static final DeferredItem<Item> RAW_LEAD = ITEMS.registerSimpleItem("raw_lead");

    /** A raw ingot like tin and zinc: no ore or melt yet, there for its material's smite. */
    public static final DeferredItem<Item> SILVER_INGOT = ITEMS.registerSimpleItem("silver_ingot");

    /** A shaped good, not a new thermal process -- ordinary crafting from {@code feedback:copper_plate}.
     * See {@code recipe/copper_tubing.json}. */
    public static final DeferredItem<Item> COPPER_TUBING = ITEMS.registerSimpleItem("copper_tubing");

    /** Cast in the tube mold from molten glass. See {@code casting/glass_tubing.json}. */
    public static final DeferredItem<Item> GLASS_TUBING = ITEMS.registerSimpleItem("glass_tubing");

    /** Nether quartz's own melt, real vitreous silica ("fused quartz" / "quartz glass" is the
     * genuine term, not an invented one) -- higher purity than sand and a higher softening point
     * to match, rather than the same {@link #GLASS_INGOT} at a hotter number. Sand glass carries
     * whatever else was in the sand; quartz doesn't. See {@code thermal_process/
     * molten_quartz_glass.json}. */
    public static final DeferredItem<Item> QUARTZ_GLASS_INGOT = ITEMS.registerSimpleItem("quartz_glass_ingot");

    /**
     * Perfect instrumentation, and deliberately absent from {@link FCreativeTabs#MAIN} --
     * lives in vanilla's Operator Utilities tab instead, alongside the command block.
     * <p>
     * It is a development cheat, not the top of the instrument ladder -- see
     * {@link DebugHelmetItem}. Anything reachable from the mod's own tab reads as content.
     */
    public static final DeferredItem<DebugHelmetItem> DEBUG_HELMET = ITEMS.register("debug_helmet",
            () -> new DebugHelmetItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.FURNACE);
    public static final DeferredItem<BlockItem> SMOKER = ITEMS.registerSimpleBlockItem(FBlocks.SMOKER);
    public static final DeferredItem<BlockItem> BLAST_FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.BLAST_FURNACE);
    public static final DeferredItem<BlockItem> IMPROVED_FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.IMPROVED_FURNACE);
    public static final DeferredItem<BlockItem> IMPROVED_BLAST_FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.IMPROVED_BLAST_FURNACE);
    public static final DeferredItem<BlockItem> KILN = ITEMS.registerSimpleBlockItem(FBlocks.KILN);
    public static final DeferredItem<BlockItem> ANNEALING_FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.ANNEALING_FURNACE);
    public static final DeferredItem<BlockItem> PUDDLING_FURNACE = ITEMS.registerSimpleBlockItem(FBlocks.PUDDLING_FURNACE);

    /** Clay worked flat, ready to be pressed with a pattern at a casting table: it becomes a {@link MoldItem} holding that shape. */
    public static final DeferredItem<Item> CLAY_BLANK =
            ITEMS.register("clay_blank", () -> new Item(new Item.Properties()));

    /** A blank pressed with a pattern: it carries the pattern's shape ({@code MOLD_IMPRESSION}) and breaks on every pour. */
    public static final DeferredItem<MoldItem> PRESSED_MOLD =
            ITEMS.register("pressed_mold", () -> new MoldItem(new Item.Properties().stacksTo(1), false));

    /** Metal set round a pattern at a casting table: the same impression, in a mold that lasts while its metal outlasts the melt. */
    public static final DeferredItem<MoldItem> METAL_MOLD =
            ITEMS.register("metal_mold", () -> new MoldItem(new Item.Properties().stacksTo(1), true));

    // --- fitting / data link tech demo --------------------------------------------------------

    /** The fine current meter, which also tells the band. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.GalvanometerItem> MULTIMETER =
            ITEMS.register("multimeter", () -> new io.github.soundgoodizerfan.feedback.item.GalvanometerItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.MULTIMETER_RESOLUTION_AMPS, io.github.soundgoodizerfan.feedback.item.ItemTuning.MULTIMETER_FLOOR_AMPS, true, "multimeter"));

    /** The crude pressure instrument: a column of water in a bent glass tube. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.PressureGaugeItem> MANOMETER =
            ITEMS.register("manometer", () -> new io.github.soundgoodizerfan.feedback.item.PressureGaugeItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.MANOMETER_RESOLUTION_PU, "manometer"));

    /** The fine pressure instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.PressureGaugeItem> BOURDON_STANDARD =
            ITEMS.register("bourdon_standard", () -> new io.github.soundgoodizerfan.feedback.item.PressureGaugeItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.BOURDON_STANDARD_RESOLUTION_PU, "bourdon_standard"));

    /** The crude light instrument, and a part of several optical recipes. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.LightMeterItem> PHOTOCELL =
            ITEMS.register("photocell", () -> new io.github.soundgoodizerfan.feedback.item.LightMeterItem(new Item.Properties().stacksTo(64), io.github.soundgoodizerfan.feedback.item.ItemTuning.PHOTOCELL_RESOLUTION, 0f, "photocell"));

    /** The fine light instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.LightMeterItem> PHOTOMULTIPLIER =
            ITEMS.register("photomultiplier", () -> new io.github.soundgoodizerfan.feedback.item.LightMeterItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.PHOTOMULTIPLIER_RESOLUTION, io.github.soundgoodizerfan.feedback.item.ItemTuning.PHOTOMULTIPLIER_FLOOR, "photomultiplier"));

    /** The crude radiation instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.LeafDetectorItem> LEAF_DETECTOR =
            ITEMS.register("leaf_detector", () -> new io.github.soundgoodizerfan.feedback.item.LeafDetectorItem(new Item.Properties().stacksTo(1)));

    /** The fine radiation instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.GeigerCounterItem> SCINTILLATION_COUNTER =
            ITEMS.register("scintillation_counter", () -> new io.github.soundgoodizerfan.feedback.item.GeigerCounterItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.SCINTILLATION_RESOLUTION, io.github.soundgoodizerfan.feedback.item.ItemTuning.SCINTILLATION_FLOOR_RU, "scintillation_counter"));

    /** The fine mass instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.BalanceScaleItem> ANALYTICAL_BALANCE =
            ITEMS.register("analytical_balance", () -> new io.github.soundgoodizerfan.feedback.item.BalanceScaleItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.ANALYTICAL_BALANCE_RESOLUTION, "analytical_balance"));

    /** The fine hardness instrument: a figure where the files give a rung. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.ScratchFilesItem> INDENTER =
            ITEMS.register("indenter", () -> new io.github.soundgoodizerfan.feedback.item.ScratchFilesItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.item.ItemTuning.INDENTER_RESOLUTION, "indenter"));

    /** The crude speed instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem> FLYBALL_TACHOMETER =
            ITEMS.register("flyball_tachometer", () -> new io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.instrument.Quantity.SPEED, io.github.soundgoodizerfan.feedback.item.ItemTuning.FLYBALL_TACHOMETER_RESOLUTION_RPM));

    /** The fine speed instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem> STROBE_TACHOMETER =
            ITEMS.register("strobe_tachometer", () -> new io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.instrument.Quantity.SPEED, io.github.soundgoodizerfan.feedback.item.ItemTuning.STROBE_TACHOMETER_RESOLUTION_RPM));

    /** The load instrument. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem> TORQUE_ARM =
            ITEMS.register("torque_arm", () -> new io.github.soundgoodizerfan.feedback.item.ShaftInstrumentItem(new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.instrument.Quantity.LOAD, io.github.soundgoodizerfan.feedback.item.ItemTuning.TORQUE_ARM_RESOLUTION_SU));

    /** Slice 4's instruments: carried, and a fitting on a wire. */
    public static final DeferredItem<Item> GALVANOMETER =
            ITEMS.register("galvanometer", () -> new GalvanometerItem(new Item.Properties().stacksTo(1)));
    /** A Leyden jar on a handle: draws a jar's charge, spends it on one hit. See {@code JarBatonItem}. */
    public static final DeferredItem<Item> JAR_BATON =
            ITEMS.register("jar_baton", () -> new io.github.soundgoodizerfan.feedback.item.JarBatonItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ELECTROSCOPE =
            ITEMS.register("electroscope", () -> new ElectroscopeItem(new Item.Properties().stacksTo(1)));

    /** The first {@code UpgradeFitting}. See {@code fitting.upgrade.RefractoryLiningFitting}. */
    public static final DeferredItem<Item> REFRACTORY_LINING =
            ITEMS.register("refractory_lining", () -> new RefractoryLiningItem(new Item.Properties().stacksTo(16)));

    /** The boiler's relief valve. See {@code fitting.upgrade.ReliefValveFitting}. */
    public static final DeferredItem<Item> RELIEF_VALVE =
            ITEMS.register("relief_valve", () -> new ReliefValveItem(new Item.Properties().stacksTo(16)));

    /** An engine's electric starter. See {@code fitting.StarterFitting}. */
    public static final DeferredItem<Item> STARTER =
            ITEMS.register("starter", () -> new io.github.soundgoodizerfan.feedback.item.StarterItem(new Item.Properties().stacksTo(16)));

    /** An engine's radiator. See {@code fitting.RadiatorFitting}. */
    public static final DeferredItem<Item> RADIATOR =
            ITEMS.register("radiator", () -> new io.github.soundgoodizerfan.feedback.item.RadiatorItem(new Item.Properties().stacksTo(16)));

    /** The gas compressor's air intake. See {@code fitting.upgrade.AirIntakeFitting}. */
    public static final DeferredItem<BlockItem> AIR_VALVE = ITEMS.registerSimpleBlockItem(FBlocks.AIR_VALVE);
    public static final DeferredItem<BlockItem> RADIATOR_PANEL = ITEMS.registerSimpleBlockItem(FBlocks.RADIATOR_PANEL);
    public static final DeferredItem<Item> AIR_INTAKE =
            ITEMS.register("air_intake", () -> new io.github.soundgoodizerfan.feedback.item.AirIntakeItem(new Item.Properties().stacksTo(16)));

    /** Controller upgrades. See {@code fitting.upgrade.MemoryDrumFitting}, {@code CardRackFitting}, {@code EscapementFitting}. */
    public static final DeferredItem<Item> MEMORY_DRUM =
            ITEMS.register("memory_drum", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.MemoryDrumFitting::new));
    public static final DeferredItem<Item> CARD_RACK =
            ITEMS.register("card_rack", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.CardRackFitting::new));
    /** Holds Function Cards for a controller and its linked controllers. See {@code fitting.upgrade.LibraryRackFitting}. */
    public static final DeferredItem<Item> LIBRARY_RACK =
            ITEMS.register("library_rack", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.LibraryRackFitting::new));
    /** One finespace voxel of a block, cut from it. See {@code vehicle.micro.MoteItem}. */
    public static final DeferredItem<Item> MOTE =
            ITEMS.register("mote", () -> new io.github.soundgoodizerfan.feedback.vehicle.micro.MoteItem(new Item.Properties()));
    /** A socket for USB Drives, fitted to a Computer. See {@code fitting.upgrade.UsbPortFitting}. */
    public static final DeferredItem<Item> USB_PORT =
            ITEMS.register("usb_port", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.UsbPortFitting::new));
    /** A colour screen for a Computer's Desktop. See {@code fitting.upgrade.ColourScreenFitting}. */
    public static final DeferredItem<Item> COLOUR_SCREEN =
            ITEMS.register("colour_screen", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.ColourScreenFitting::new));
    public static final DeferredItem<Item> ESCAPEMENT =
            ITEMS.register("escapement", () -> new io.github.soundgoodizerfan.feedback.item.ControllerUpgradeItem(
                    new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.fitting.upgrade.EscapementFitting::new));

    /** The hand arc welder: mends a worn part from a battery in the pack. See {@code item.ArcWelderItem}. */
    public static final DeferredItem<Item> ARC_WELDER =
            ITEMS.register("arc_welder", () -> new io.github.soundgoodizerfan.feedback.item.ArcWelderItem(new Item.Properties().stacksTo(1)));

    /** The heart of the Brewing Stand's grinding bowl: only a crafting ingredient of the stand. */
    public static final DeferredItem<Item> MORTAR =
            ITEMS.register("mortar", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> DATA_CONNECTOR =
            ITEMS.register("data_connector", () -> new DataConnectorItem(new Item.Properties().stacksTo(1)));

    /**
     * A development cheat, like {@link DebugHelmetItem} -- deliberately absent from
     * {@link FCreativeTabs#MAIN}; see that class for where it actually lives.
     */
    public static final DeferredItem<BlockItem> CREATIVE_FLUID = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_FLUID);
    public static final DeferredItem<BlockItem> HEAT_PROBE = ITEMS.registerSimpleBlockItem(FBlocks.HEAT_PROBE);
    public static final DeferredItem<BlockItem> CREATIVE_HEAT = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_HEAT);
    public static final DeferredItem<BlockItem> CREATIVE_ROTATION = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_ROTATION);
    public static final DeferredItem<BlockItem> CREATIVE_XP = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_XP);
    public static final DeferredItem<BlockItem> CREATIVE_ELECTRIC = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_ELECTRIC);
    public static final DeferredItem<BlockItem> DEBUG_SHELF = ITEMS.registerSimpleBlockItem(FBlocks.DEBUG_SHELF);
    public static final DeferredItem<BlockItem> CREATIVE_CONTROLLER = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_CONTROLLER);

    /** A development cheat, like {@link DebugHelmetItem}: prints an item's material file. */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.item.MaterialProbeItem> MATERIAL_PROBE =
            ITEMS.register("material_probe",
                    () -> new io.github.soundgoodizerfan.feedback.item.MaterialProbeItem(new Item.Properties().stacksTo(1)));

    private FItems() {
    }

    // --- pneumatic tubes, pods, ender ports ---------------------------------------------------------
    public static final DeferredItem<BlockItem> TUBE = ITEMS.registerSimpleBlockItem(FBlocks.TUBE);
    public static final DeferredItem<BlockItem> LINED_TUBE = ITEMS.registerSimpleBlockItem(FBlocks.LINED_TUBE);
    public static final DeferredItem<BlockItem> WIDE_TUBE = ITEMS.registerSimpleBlockItem(FBlocks.WIDE_TUBE);
    public static final DeferredItem<BlockItem> EVACUATED_TUBE = ITEMS.registerSimpleBlockItem(FBlocks.EVACUATED_TUBE);
    public static final DeferredItem<BlockItem> TUBE_JUNCTION = ITEMS.registerSimpleBlockItem(FBlocks.TUBE_JUNCTION);
    public static final DeferredItem<BlockItem> PROGRAMMED_JUNCTION = ITEMS.registerSimpleBlockItem(FBlocks.PROGRAMMED_JUNCTION);
    public static final DeferredItem<BlockItem> TUBE_STATION = ITEMS.registerSimpleBlockItem(FBlocks.TUBE_STATION);
    public static final DeferredItem<BlockItem> SORTING_STATION = ITEMS.registerSimpleBlockItem(FBlocks.SORTING_STATION);
    /** Steps a tube station through its sort bands. */
    public static final DeferredItem<Item> SORT_GAUGE = ITEMS.register("sort_gauge", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> VACUUM_PUMP = ITEMS.registerSimpleBlockItem(FBlocks.VACUUM_PUMP);
    public static final DeferredItem<BlockItem> CREATIVE_AIR = ITEMS.registerSimpleBlockItem(FBlocks.CREATIVE_AIR);
    public static final DeferredItem<BlockItem> ENDER_PORT = ITEMS.registerSimpleBlockItem(FBlocks.ENDER_PORT);
    /** One end of an entangled data pair (endernet layer 1). */
    public static final DeferredItem<BlockItem> DATA_PORT = ITEMS.registerSimpleBlockItem(FBlocks.DATA_PORT);
    public static final DeferredItem<BlockItem> OPTICAL_TERMINAL = ITEMS.registerSimpleBlockItem(FBlocks.OPTICAL_TERMINAL);
    public static final DeferredItem<BlockItem> LASER = ITEMS.registerSimpleBlockItem(FBlocks.LASER);
    public static final DeferredItem<BlockItem> SCRUBBING_BED = ITEMS.registerSimpleBlockItem(FBlocks.SCRUBBING_BED);
    public static final DeferredItem<BlockItem> ESSENTIA_VENT = ITEMS.registerSimpleBlockItem(FBlocks.ESSENTIA_VENT);
    public static final DeferredItem<BlockItem> RUB_GENERATOR = ITEMS.registerSimpleBlockItem(FBlocks.RUB_GENERATOR);
    /** An endernet upgrade for an Electric Controller or Computer, bonded under the pair id it carries. See {@code fitting.upgrade.EndernetFitting}. */
    public static final DeferredItem<Item> ENDERNET_UPGRADE =
            ITEMS.register("endernet_upgrade", () -> new io.github.soundgoodizerfan.feedback.item.EndernetUpgradeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ENDER_ANCHOR = ITEMS.register("ender_anchor", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> CARRIER = ITEMS.register("carrier", () -> new io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem(
            new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem.Kind.CAPSULE));
    public static final DeferredItem<Item> MAGNETIC_CARRIER = ITEMS.register("magnetic_carrier", () -> new io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem(
            new Item.Properties().stacksTo(16), io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem.Kind.MAGNETIC));
    public static final DeferredItem<Item> POD = ITEMS.register("pod", () -> new io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem(
            new Item.Properties().stacksTo(1), io.github.soundgoodizerfan.feedback.machine.tube.CarrierItem.Kind.POD));

    public static void register(IEventBus modBus) {
        FormItems.registerAll(FBlocks.BLOCKS, ITEMS);
        ITEMS.register(modBus);
    }
}
