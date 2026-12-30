// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

/**
 * Tags the mod tests against instead of naming an item, block or fluid -- §11's no identity
 * checks, and so that another mod's equivalent works by joining the tag.
 */
public final class FTags {

    /** What a Controller or Programmer accepts as its program card. */
    /** Media a Programmer can erase and print over (controller spec section 2): Floppy Disk and USB Drive. */
    /** Rods that arrive charged with heat from where they are made and become their spent form once they cool (a blaze rod). */
    public static final TagKey<Item> CHARGED_RODS = TagKey.create(Registries.ITEM, Feedback.id("charged_rods"));
    /** Rods that have given up their charge. */
    public static final TagKey<Item> SPENT_RODS = TagKey.create(Registries.ITEM, Feedback.id("spent_rods"));
    /** Wire a radio set's antenna can be wound from. */
    public static final TagKey<Item> RADIO_ANTENNA_WIRE = TagKey.create(Registries.ITEM, Feedback.id("radio_antenna_wire"));
    public static final TagKey<Item> SOFT_CARDS = TagKey.create(Registries.ITEM, Feedback.id("soft_cards"));
    /** The media a mechanical Controller and Programmer take: the Punch Card alone. Every other medium needs an electric host. */
    public static final TagKey<Item> MECHANICAL_CARDS = TagKey.create(Registries.ITEM, Feedback.id("mechanical_cards"));
    /** The media an electric Controller and Programmer take: the Memory Board and the Floppy Disk (not a Punch Card, not a USB Drive). */
    public static final TagKey<Item> ELECTRIC_CARDS = TagKey.create(Registries.ITEM, Feedback.id("electric_cards"));
    /** The media a Computer's bays take as built: the Floppy Disk. */
    public static final TagKey<Item> COMPUTER_CARDS = TagKey.create(Registries.ITEM, Feedback.id("computer_cards"));
    /** What a medium holds as files (a printed program or app counts one): one entry, four, eight. Capacity is read off these tags, never an item id. */
    public static final TagKey<Item> MEDIUM_FILES_1 = TagKey.create(Registries.ITEM, Feedback.id("medium_files_1")),
            MEDIUM_FILES_4 = TagKey.create(Registries.ITEM, Feedback.id("medium_files_4")),
            MEDIUM_FILES_8 = TagKey.create(Registries.ITEM, Feedback.id("medium_files_8"));
    /** The media a Computer takes only with a fitted USB port. */
    public static final TagKey<Item> PORT_CARDS = TagKey.create(Registries.ITEM, Feedback.id("port_cards"));
    public static final TagKey<Item> PUNCH_CARDS =TagKey.create(Registries.ITEM, Feedback.id("punch_cards"));
    /** What an Engine Stand prints a design onto: blank paper, or a blueprint to edit. */
    /** Lens parts (the telescope's glass, a spirit gauge's). */
    public static final TagKey<Item> LENSES = TagKey.create(Registries.ITEM, Feedback.id("lenses"));
    public static final TagKey<Item> BLUEPRINT_PAPER = TagKey.create(Registries.ITEM, Feedback.id("blueprint_paper"));
    /** Foods that are a slice as they come (a melon slice): a knife minces them, as it does a food it has sliced. */
    public static final TagKey<Item> FOOD_SLICES = TagKey.create(Registries.ITEM, Feedback.id("food_slices"));
    /** Held containers a stockpot can ladle a serving into. */
    public static final TagKey<Item> LADLE_CONTAINERS = TagKey.create(Registries.ITEM, Feedback.id("ladle_containers"));
    /** Held tools that flip a piece in a skillet and lift the pan off the fire. */
    public static final TagKey<Item> SPATULA = TagKey.create(Registries.ITEM, Feedback.id("spatula"));
    /** Held tools that stir (held) and skim (tap) a stockpot. */
    public static final TagKey<Item> SPOON = TagKey.create(Registries.ITEM, Feedback.id("spoon"));
    /** Blocks whose item inventory a heat source never warms (they take heat through {@code HeatSource.at} themselves). */
    /** Landmarks that wipe a robot's dead-reckoning error, and the pads and reels that charge one. */
    /** A bare carrier: an instrument mounted on it reads the cell in front, and world readers mount nowhere else. */
    public static final TagKey<Block> INSTRUMENT_CARRIERS = TagKey.create(Registries.BLOCK, Feedback.id("instrument_carriers"));
    public static final TagKey<Block> ROBOT_BEACONS = TagKey.create(Registries.BLOCK, Feedback.id("robot_beacons"));
    public static final TagKey<Block> ROBOT_DOCKS = TagKey.create(Registries.BLOCK, Feedback.id("robot_docks"));
    /** Job boards a fleet shares over radio. */
    public static final TagKey<Block> ROBOT_BOARDS = TagKey.create(Registries.BLOCK, Feedback.id("robot_boards"));
    /** What throws sparks and drowns a radio link, and what shields a mast from it. */
    public static final TagKey<Block> RADIO_NOISE = TagKey.create(Registries.BLOCK, Feedback.id("radio_noise"));
    public static final TagKey<Block> RADIO_SHIELDS = TagKey.create(Registries.BLOCK, Feedback.id("radio_shields"));
    public static final TagKey<Block> NO_HEAT_PUSH = TagKey.create(Registries.BLOCK, Feedback.id("no_heat_push"));
    /** Blocks that hurt whatever stands in or against them (a cactus's spines). Fire and lava are found by their own tags. */
    public static final TagKey<Block> HURTS_ON_CONTACT = TagKey.create(Registries.BLOCK, Feedback.id("hurts_on_contact"));
    /** Blocks that insulate a vessel they touch. */
    public static final TagKey<Block> INSULATION = TagKey.create(Registries.BLOCK, Feedback.id("insulation"));
    /** Blocks an edge can be ground at: shift-use with an edged modular tool in hand. */
    public static final TagKey<Block> GRINDSTONES = TagKey.create(Registries.BLOCK, Feedback.id("grindstones"));
    /** What a boiler makes and an engine runs on. Includes {@code #c:steam}, so other mods' steam works. */
    /** Held items hot enough to light a fuse: flint and steel, a fire charge. */
    public static final TagKey<net.minecraft.world.item.Item> IGNITERS = TagKey.create(Registries.ITEM, Feedback.id("igniters"));
    public static final TagKey<Fluid> STEAM = TagKey.create(Registries.FLUID, Feedback.id("steam"));

    /** Relays that count as a switching element when mounted on a board (basic electronics phase 4). */
    /** Instruments a live circuit can be fitted to, narrowing their step. */
    public static final TagKey<Item> CIRCUIT_FITTABLE = TagKey.create(Registries.ITEM, Feedback.id("circuit_fittable"));
    public static final TagKey<Item> CIRCUIT_RELAYS = TagKey.create(Registries.ITEM, Feedback.id("circuit_relays"));
    /** Ground a road is made of: worldgen stands traffic cameras beside it far more often than anywhere else. */
    public static final TagKey<net.minecraft.world.level.block.Block> CAMERA_ROADS =
            TagKey.create(Registries.BLOCK, Feedback.id("camera_roads"));
    /** Coherers that count as a switching element when mounted on a board. */
    public static final TagKey<Item> CIRCUIT_COHERERS = TagKey.create(Registries.ITEM, Feedback.id("circuit_coherers"));

    /** Column parts by role, so a pack's own tray, reboiler or condenser block joins a column (spec 6.2). */
    public static final TagKey<Block> COLUMN_REBOILER = TagKey.create(Registries.BLOCK, Feedback.id("column/reboiler"));
    public static final TagKey<Block> COLUMN_TRAY = TagKey.create(Registries.BLOCK, Feedback.id("column/tray"));
    public static final TagKey<Block> COLUMN_CONDENSER = TagKey.create(Registries.BLOCK, Feedback.id("column/condenser"));

    /** Reactor shell and lattice roles, so a pack's own trip, reflector or coolant channel works in a core. */
    /** Magnet coils: joined round a fusion chamber they hold its plasma. */
    public static final TagKey<Block> FIELD_COILS = TagKey.create(Registries.BLOCK, Feedback.id("field_coils"));
    public static final TagKey<Block> REACTOR_SCRAM_TRIP = TagKey.create(Registries.BLOCK, Feedback.id("reactor/scram_trip"));
    public static final TagKey<Block> REACTOR_REFLECTOR = TagKey.create(Registries.BLOCK, Feedback.id("reactor/reflector"));
    public static final TagKey<Block> REACTOR_COOLANT_CHANNEL = TagKey.create(Registries.BLOCK, Feedback.id("reactor/coolant_channel"));

    /** Fluids a hydrogen user takes (a furnace tuyere, a fusion chamber, a hydride bed). */
    public static final TagKey<Fluid> HYDROGEN_GASES = TagKey.create(Registries.FLUID, Feedback.id("hydrogen_gases"));

    /** Ores a shaft furnace takes (items of an iron-bearing material), and what a hearth burns for heat is read from the fuel's own combustion figure. */
    public static final TagKey<Item> IRON_BEARERS = TagKey.create(Registries.ITEM, Feedback.id("iron_bearers"));

    /** Spent reactor rods a reprocessing column takes, and the acid it dissolves them in. */
    public static final TagKey<Item> SPENT_FUEL = TagKey.create(Registries.ITEM, Feedback.id("spent_fuel"));
    public static final TagKey<Fluid> REPROCESSING_ACID = TagKey.create(Registries.FLUID, Feedback.id("reprocessing_acid"));

    /** Ground that gives way under what slides over it: a surfed shield runs slicker on it and takes no wear. */
    public static final TagKey<Block> LOOSE_GROUND = TagKey.create(Registries.BLOCK, Feedback.id("loose_ground"));
    /** Blocks that give under a foot: a kick into one never hurts. */
    public static final TagKey<Block> SOFT_TO_KICK = TagKey.create(Registries.BLOCK, Feedback.id("soft_to_kick"));
    /** Mobs whose own code asks which item they hold, to choose how they fight: what they spawn with is not converted, or they would stop fighting that way. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> KEEPS_OWN_GEAR =
            TagKey.create(Registries.ENTITY_TYPE, Feedback.id("keeps_own_gear"));

    /** Creatures whose own body is hard to the foot (metal or stone), armor or none. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> HARD_BODIED =
            TagKey.create(Registries.ENTITY_TYPE, Feedback.id("hard_bodied"));

    private FTags() {
    }
}
