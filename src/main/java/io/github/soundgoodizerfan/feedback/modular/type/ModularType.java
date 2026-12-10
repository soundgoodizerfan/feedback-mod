// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.process.FormShape;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;
import io.github.soundgoodizerfan.feedback.modular.bake.BlockFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.CasterSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.LauncherSpec;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBed;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * One kind of modular item as data ({@code data/feedback/modular_type/<id>.json}): which roles it
 * has, what each accepts, the patterns that assemble it, and the numbers of its geometry. A new
 * type is a file and a lang line plus one registry line -- an item has to exist before any
 * datapack does. Tinkers' tool definitions and Silent Gear's gear types are the precedent; a
 * {@code parent} lets a type inherit another's file (see {@link ModularTypes}).
 *
 * <h2>The pattern is the type</h2>
 * Types are told apart by which roles are filled and how many of each, as the Tool Table reads them
 * ({@link #assemblies}): a pickaxe is a head over two handles, an axe is not. The count of a raw
 * role is its size -- two sticks are a longer handle than one -- so a longer handle is a different
 * pattern, not a slider. Where the letters sit in a pattern is only how the Blueprint Table draws it.
 *
 * @param family      which bake the type uses.
 * @param slot        where it is worn or held.
 * @param mines       block tags it digs, each at a share of the full dig speed.
 * @param strike      how well the head's shape turns a blow into damage on a body: an axe's
 *                    cleaving edge against a pick's point. Geometry, not a stat.
 * @param wearLitres  volume of the edge zone that wears, which sets durability. The edge, not the
 *                    whole head: a shovel and a pickaxe last the same.
 * @param wearRole    the role whose material wears (and sets the bite).
 * @param primary     the role a vanilla item's own material fills when it is converted.
 * @param roles       by the letter patterns use.
 * @param touches     pairs of role letters whose parts leak attunements into each other; when present it replaces what the patterns,
 *                    board joins and primary role say ({@code AttunementField}).
 * @param hideAbsent  an item sprite layer of a part the build leaves off is drawn clear ({@code hide_absent}), for a type whose layers
 *                    are each one optional piece (a spellbook's clasp).
 * @param patterns    rows of letters, a space for nothing; mirrored freely.
 * @param defaults    the material each other role takes in a converted vanilla item; a key {@code <vanilla form>:<role>} (e.g. {@code mace:S}) applies only when that vanilla form is converted.
 * @param vanilla     material form names that are this type in vanilla ({@code pickaxe},
 *                    {@code chainmail_helmet}) to the form the part is recorded as.
 * @param armourMax   armour points the piece gives when its plate is as good as plate gets.
 * @param combos      for a twin-headed type: the names of the pairs of heads that have one, keyed by
 *                    the two head kinds sorted and joined with {@code +} ({@code axe_head+pickaxe_head}
 *                    is a mattock). A pair with no name is called by its two heads. Naming only: what
 *                    a pair does comes from the heads.
 * @param trait       the signature behaviour of the whole type ({@link ModularTraits}), by id: the
 *                    spear's charge. A variant's own trait replaces it. Empty for none.
 * @param traitParams numbers the type's trait reads.
 * @param blueprint   whether making one takes a blueprint of it in the Tool Table's plan slot (spec 1: complicated
 *                    items are designed on paper first; simple ones are their parts).
 * @param fasteners   what an assembly at the Engineering Table spends in fasteners (count) and the quality it is built for (floor);
 *                    {@code fasteners} in the JSON, default two of quality 1 for a complex ({@code blueprint}) type and none otherwise.
 * @param minigame    the hand-work game an assembly at the Engineering Table plays ({@code feedback:fitting}), or empty for the default:
 *                    torque when the assembly spends fasteners, none otherwise.
 * @param fitOrder    role letters that seat first, in this order, in the fitting game, before the order derived from the roles' geometry
 *                    ({@link io.github.soundgoodizerfan.feedback.modular.engineering.FittingOrder}); an optional fallback for a type the
 *                    derivation orders badly (a gun's receiver before its barrel). Empty for none.
 * @param actions     for a face definition (a type with no patterns whose wearing part is a head kind): what the face does to a block it is
 *                    used on, by name ({@code strip}, {@code scrape}, {@code wax_off}, {@code till}, {@code flatten}, {@code shear}); the
 *                    hafted plan's item merges every live face's. Empty for none.
 * @param face        this type defines a face (a head kind: how its part is shaped, what it digs, its wear, its combat family) of the hafted
 *                    plan and is never an item, a blueprint or an assembly of its own ({@code "face": true}).
 * @param measures    which figures matter for the type, in order, and what the material swatches sort by ({@link Measures}).
 * @param tools       ids of the item abilities ({@code feedback:hammer}) an assembly at the Engineering Table wears a point of; default none.
 * @param ranges      for a raw-stock role whose size is the player's to choose, the fewest and most items it takes
 *                    ({@code [min, max]}; a minimum of 0 makes the role optional): a pattern then names the role once
 *                    and the type makes one form of every size, instead of a pattern for each. A charge's filler is
 *                    one to eight powders; writing seventy-two patterns for it would be the mistake.
 * @param bakes       for a dish: it is formed raw and cooked whole in a heated vessel ({@code Cooking#findCookable}), instead of
 *                    being served cooked through (a pie).
 * @param board       the Blueprint Table's layout beyond the patterns ({@link Board}).
 * @param shapes      things the type's bench shapes that fill no role as a part: a food laid from dough at the Prep
 *                    Table's Parts tab (flatbread dough, noodles), the food item itself and no {@code MadeOf}.
 */
public record ModularType(Family family, Slot slot, List<Mine> mines, float strike, float wearLitres,
                          String wearRole, String primary, Map<String, Role> roles,
                          List<List<String>> patterns, Map<String, ResourceLocation> defaults,
                          Map<String, String> vanilla, float armourMax, boolean blueprint,
                          Naming names, String trait, Map<String, Float> traitParams, Map<String, List<Integer>> ranges,
                          List<Shaping> shapes, boolean bakes, Board board, String school,
                          io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need fasteners, List<String> tools,
                          String minigame, List<String> fitOrder, List<String> actions, boolean face, List<String> required, Measures measures,
                          Optional<List<List<String>>> touches, boolean hideAbsent) {

    /**
     * Which figures matter for a type, in order: what the Blueprint Table's figure panel lists, what the material swatches can be
     * sorted by, and what a blueprint's tooltip prints. An id is a figure ({@link ModularFigures.Fig}, lower case: {@code impact}),
     * a number the type's bake gives beside the figures ({@code machine.frame}, {@code block.Capacity}: {@link ModularMeasures#USES})
     * or a part's as-built axis ({@code axis.bore}). All optional: a type with none lists every figure it bakes and every number its
     * family has, as before.
     *
     * @param show  the measures that matter, in the order they are listed.
     * @param sort  the measures the swatches may be sorted by; empty means every one of {@code show}.
     * @param roles per role letter, the measures that part moves, listed first while that part is the one picked and the only sort
     *              keys offered for it; a part with no entry moves them all.
     * @param addons   per role letter of an addon (an optional part), the measures it adds while it is fitted; they join the list and the sort keys.
     * @param variants per variant name, the measures a part of that shape adds while the drawing holds one; they join the list and the sort keys.
     */
    public record Measures(List<String> show, List<String> sort, Map<String, List<String>> roles, Map<String, List<String>> addons,
                           Map<String, List<String>> variants) {
        public static final Measures NONE = new Measures(List.of(), List.of(), Map.of(), Map.of(), Map.of());
        static final Codec<Measures> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.listOf().optionalFieldOf("show", List.of()).forGetter(Measures::show),
                Codec.STRING.listOf().optionalFieldOf("sort", List.of()).forGetter(Measures::sort),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("roles", Map.of()).forGetter(Measures::roles),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("addons", Map.of()).forGetter(Measures::addons),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("variants", Map.of()).forGetter(Measures::variants)
        ).apply(instance, Measures::new));
    }

    /**
     * How the Blueprint Table lays a type out beyond its patterns. All optional: a type with none is drawn from its patterns alone.
     *
     * @param layout where a part no pattern lays sits, by role letter, as {@code [column, row]} in the pattern's own cells
     *               (fractions allowed, negative to go above or left); parts without an entry go to the tray.
     * @param joins  pairs {@code [part, parent]} of role letters joined by a link although no pattern puts them side by side; a part
     *               not in a pattern that names a parent hangs off it as an attachment, fanned out when the parent is clicked.
     */
    public record Board(Map<String, List<Float>> layout, List<List<String>> joins) {
        public static final Board NONE = new Board(Map.of(), List.of());
        static final Codec<Board> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT.listOf()).optionalFieldOf("layout", Map.of()).forGetter(Board::layout),
                Codec.STRING.listOf().listOf().optionalFieldOf("joins", List.of()).forGetter(Board::joins)
        ).apply(instance, Board::new));
    }

    /**
     * The names a build gets. Naming only; what a build does comes from its parts.
     *
     * @param combos       for a twin-headed type: the names of the pairs of heads that have one, keyed by the two
     *                     head kinds sorted and joined with {@code +} ({@code axe_head+pickaxe_head} is a mattock).
     *                     A pair with no name is called by its two heads.
     * @param designations real-world designations, in order, the first that matches naming the build
     *                     ({@link Designation}; a gun's on the tooltip's class line, any other type's in its name, {@link BuildNames}).
     */
    public record Naming(Map<String, String> combos, List<Designation> designations) {
        static final Naming NONE = new Naming(Map.of(), List.of());
        static final Codec<Naming> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("combos", Map.of()).forGetter(Naming::combos),
                Designation.CODEC.listOf().optionalFieldOf("designations", List.of()).forGetter(Naming::designations)
        ).apply(instance, Naming::new));
    }

    /**
     * A real-world name for a build that a rule reads off its variant, its traits and a few named facts
     * (spec 8.4): a revolver is a handgun with a cylinder, a sawn-off a short double shotgun. Nothing in play
     * depends on it. Every condition that is written must hold; a value may list alternatives with {@code |}.
     *
     * @param name   lang key tail ({@code gun.feedback.designation.<name>}).
     * @param is     facts that must equal one alternative: {@code variant}, {@code action}, {@code feed},
     *               {@code sight}, {@code barrel} (short, medium, long) and {@code calibre} (the barrel's class), {@code bore} (mm) and {@code length} (barrel, whole cm).
     * @param traits trait ids the build must have.
     * @param without trait ids it must not have.
     */
    public record Designation(String name, Map<String, String> is, List<String> traits, List<String> without,
                              int cut, Map<String, List<String>> roles, List<String> adds, List<String> lacks,
                              Optional<String> cuisine, List<String> args, int model) {
        public static final Codec<Designation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Designation::name),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("is", Map.of()).forGetter(Designation::is),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Designation::traits),
                Codec.STRING.listOf().optionalFieldOf("without", List.of()).forGetter(Designation::without),
                // Food: the least cut; traits each named part carries (without applies to each part); traits some other part adds or none has;
                // the cuisine the parts vote for; the roles whose material names fill the name's %s slots; a sprite of its own (0 none).
                Codec.INT.optionalFieldOf("cut", 0).forGetter(Designation::cut),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("roles", Map.of()).forGetter(Designation::roles),
                Codec.STRING.listOf().optionalFieldOf("adds", List.of()).forGetter(Designation::adds),
                Codec.STRING.listOf().optionalFieldOf("lacks", List.of()).forGetter(Designation::lacks),
                Codec.STRING.optionalFieldOf("cuisine").forGetter(Designation::cuisine),
                Codec.STRING.listOf().optionalFieldOf("args", List.of()).forGetter(Designation::args),
                Codec.INT.optionalFieldOf("model", 0).forGetter(Designation::model)
        ).apply(instance, Designation::new));

        /** Whether every {@code is} condition holds of the facts (a value may list alternatives with {@code |}). */
        public boolean isHolds(Map<String, String> facts) {
            for (Map.Entry<String, String> e : is.entrySet())
                if (!java.util.Arrays.asList(e.getValue().split("\\|")).contains(facts.getOrDefault(e.getKey(), "")))
                    return false;
            return true;
        }

        /** {@link #isHolds}, and the build or food carries every trait of {@code traits} and none of {@code without}. */
        public boolean holds(Map<String, String> facts, java.util.Collection<String> have) {
            return have.containsAll(traits) && without.stream().noneMatch(have::contains) && isHolds(facts);
        }
    }

    /** For a twin-headed type: the names of the pairs of heads that have one. */
    public Map<String, String> combos() {
        return names.combos();
    }

    /** Which physics bakes it. */
    public enum Family implements StringRepresentable {
        DIG, BLADE, HAMMER, BOW, CROSSBOW, SHIELD, ARMOUR, SHEARS,
        /** The hafted plan: a haft with one to three faces (heads, blades, points). Its bake and combat class are those of its front face ({@link ModularFaces#view}); it is never a family a bake or a combat check sees. */
        HAFTED,
        /** A gun: its roles and blueprint gate are the core's, its bake is {@code GunDesign.bake} (spec 8). It has no patterns. */
        GUN,
        /** A placed explosive: its bake is {@code Blast} on its filler and casing. It has no wear and no tool figures. */
        CHARGE,
        /** A machine's striking head ({@code machine/HeadSlot}): its bake is the St a blow of it can carry. No wear bar of its own: its condition rides the stack. */
        HEAD,
        /** A dish: its roles are told apart by the food traits of their materials, its bake is {@code DishBake} (dish spec 2). It has no wear and no tool figures. */
        DISH,
        /** A tool worked by hand in a crafting grid or at a table (hand hammer, hand knife): its bake is the St of an ordinary blow. Wears like a tool, digs and fights as nothing. */
        HAND,
        /** A glove worn in the hands slot: its body decides what it keeps off the hand; an optional metacarpal plate adds barehanded damage, armour and a barehanded parry, and costs swing speed. */
        GLOVE,
        /** A respirator worn in the Curios face slot: a face piece and strap, and either a filter cartridge (works down to a floor of thin air, wears with use) or an air cylinder (carries air, works anywhere); its bake is the figures {@code BREATH_FLOOR}, {@code AIR_CAPACITY}, {@code FILTER_LIFE} and {@code BREATH_DRAG}. */
        RESPIRATOR,
        /** A held telescope: an objective lens, an eyepiece lens and a tube. Its bake is the figures {@code MAGNIFICATION} (objective focal length over eyepiece focal length) and {@code TELESCOPE_BLUR} (a tube that does not match the focal lengths, and lenses of low refractive index). */
        TELESCOPE,
        /** A pack worn on the back: the shell sets the slots, the strap sets the carry rating, the contents live on the stack. */
        BACKPACK,
        /** A sleeping roll: sheet, fill and shell; its bake is the comfort the fill and sheet give ({@link ModularBed}). */
        BED,
        /** A vessel that holds experience ({@code xp_container}): its bake is the ceiling its material's {@code xp_store} gives per cell of stock, written as an {@code XpStore} on the stack. A material that states no {@code xp_store} bakes nothing. No wear and no tool figures. */
        VESSEL,
        /** A rechargeable cell stack ({@code battery}): plates whose material states {@code electrical.secondary_cell}, in a case whose material insulates. Its bake is the {@link ModularBake#cell} spec the placed block runs on. */
        CELL,
        /** A placed dynamotor ({@code dynamotor}, the motor and dynamo): frame, winding, core and housing, whose bake is the {@link ModularBake#machine} spec the placed block runs on. */
        /** A conveyor belt cell ({@code conveyor_belt}): a band of flexible stock, optionally cleated; its bake is the {@link ModularBake#belt} spec the placed block runs on. */
        BELT,
        /** A piston engine ({@code engine}): block layout, pistons, crank and head, whose bake is the {@link ModularBake#engine} design the placed block runs on. */
        ENGINE,
        /** A gearbox ({@code transmission}): gears, synchronisers and case, whose bake is the {@link ModularBake#gearbox} design the placed block runs on. */
        GEARBOX,
        /** An aircraft propeller ({@code propeller}): hub and blades, whose bake is the {@link ModularBake#propeller} design the placed block runs on. */
        PROPELLER,
        /** A suit upgrade module ({@code suit_module}): casing, wiring and a core cut in the shape that names what it does. Made at the Tool Table, then held whole in an armour piece's upgrade role ({@link ModularNest}); its bake is {@link ModularBake#suitModule}. No wear bar of its own. */
        SUIT_MODULE,
        /** A spring-piston air gun ({@code spring_gun}): cocked by hand, it throws a metal pellet with a spring's stored energy. Not a {@link #GUN}: nothing in it ignites powder. Its bake is {@link LauncherSpec}. */
        AIR_GUN,
        /** A pulse gun ({@code electric_gun}): a pulse barrel and a battery seat fed from a swappable battery in the item (or worn, with a tether lead). Not a {@link #GUN}: nothing in it ignites powder. Its bake is {@link ElectricGunSpec}. */
        ELECTRIC_GUN,
        /** A fluid caster ({@code caster}): a tank, a nozzle and a valve in a receiver, optionally a pump drive; it throws a stream of whatever fluid is in the tank. Its bake is {@link CasterSpec}. */
        CASTER,
        /** A pressure vessel ({@code pressure_vessel}): a shell whose wall, shape and metal set the pressure it holds and the room inside; its bake is the {@link ModularBake#tank} spec the placed block runs on. */
        PRESSURE,
        /** A robot ({@code robot}): chassis, drive and tool head, placed from the hand as a {@code robot/RobotEntity}; its figures are read from the design by {@code robot/RobotSpec}. Carries a program medium and a swappable battery on the entity, not in the design. */
        ROBOT,
        /** A vacuum tube ({@code vacuum_tube}): envelope, cathode, plate and optional grids, evacuated and sealed by a vacuum dryer; its bake is {@link TubeDesign} and the sealed figures ride on the stack as a {@code Tube}. Mounted on a circuit board as an element. No wear and no tool figures. */
        TUBE,
        /** A circuit element of the amethyst or sculk line ({@code resonator}, {@code lattice}): its bake is {@link ElementDesign} and its fixed figures ride on the stack as an {@code Element}. Mounted on a circuit board. No wear and no tool figures. */
        ELEMENT,
        /** A fixed block made from parts (heat exchanger, gas tank, water wheel): its bake is {@link BlockFigures}, the named figures the placed block's {@link FigureStore} hands back. */
        BLOCK,
        MACHINE,
        /** A modular spellbook ({@code spellbook}): cover, pages and clasp. Only mass and wear are baked here; what a caster gets is read off the materials by {@code compat/irons/api}. */
        SPELLBOOK,
        /** A modular casting staff ({@code staff}): rod, focus and grip, read for casting by {@code compat/irons/api} as the spellbook is. */
        STAFF,
        /** A mundane modular curio (belt, bracer, back plate, cloak, scarf, spectacles, quiver, instrument): its bake reads figures by role name ({@code CurioBake}). */
        ACCESSORY,
        /** A modular jewel (pendant, circlet, mask, ring, bangle, bead strand, charm): what it does is its attunement. */
        JEWEL,
        /** A modular ornament (head, back): looks only. */
        ORNAMENT;

        /** The form a finished item of this family takes when held in another item's role, or empty if it cannot be held ({@link ModularNest}). A circuit is held too, as form {@code circuit}, though it is no modular family. */
        public String nestForm() {
            return switch (this) {
                case SUIT_MODULE -> "suit_module";
                case CELL -> "power_cell";
                case MACHINE -> "motor";
                case GUN, ELECTRIC_GUN, CASTER, AIR_GUN -> "mounted_gun";
                default -> "";
            };
        }

        static final Codec<Family> CODEC = StringRepresentable.fromEnum(Family::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Slot implements StringRepresentable {
        MAINHAND(EquipmentSlot.MAINHAND), OFFHAND(EquipmentSlot.OFFHAND), HEAD(EquipmentSlot.HEAD),
        CHEST(EquipmentSlot.CHEST), LEGS(EquipmentSlot.LEGS), FEET(EquipmentSlot.FEET);

        static final Codec<Slot> CODEC = StringRepresentable.fromEnum(Slot::values);

        private final EquipmentSlot slot;

        Slot(EquipmentSlot slot) {
            this.slot = slot;
        }

        public EquipmentSlot equipment() {
            return slot;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** A block tag a type digs and how fast, as a share of the full figure. */
    public record Mine(ResourceLocation tag, float factor) {
        static final Codec<Mine> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("tag").forGetter(Mine::tag),
                Codec.FLOAT.optionalFieldOf("factor", 1f).forGetter(Mine::factor)
        ).apply(instance, Mine::new));
    }

    /**
     * One place in the item a part goes.
     *
     * @param name   lang key tail, and what a tooltip calls it.
     * @param forms  forms of a material that fit: a form's own name, or {@code @long} for any form of that shape class.
     * @param traits needs the material must meet, all of them ({@link MaterialNeeds}): a stated trait, a ladder band or a composite.
     * @param litres volume of one cell of it.
     * @param length for a rod (handle, haft, shaft): how long one cell is. A rod's cells run from
     *               the hand outward and add up.
     * @param at     for anything else: how far from the hand it sits, in metres.
     * @param rides  whether {@code at} is measured from the far end of the rod instead (a head
     *               sits on top of its handle).
     * @param factor per form, how much of the volume does the work (mail covers less than plate).
     * @param layer  which sprite layer of the item model it tints. A role with no layer in the
     *               model (a binding) is not drawn. Also the order of the roles, which a synced
     *               map cannot be trusted to keep.
     * @param part   if the role takes a shaped part rather than raw stock: how that part is made.
     *               {@code forms} then names the part's item ({@code pickaxe_head}), and
     *               {@code litres} is still per cell of the stock that went into it.
     * @param stock  for a striking role that takes any of several head kinds ({@code forms} names
     *               them, the first is the default): the raw stock a head of any of them is made
     *               from, which is what mends it. A twin-headed tool's two heads are such roles.
     * @param set    a hard piece set into the wearing part rather than a part in its own right: a
     *               tip in a head or blade, studs in plate. It lends the wearing part its hardness
     *               and takes its toughness from the body ({@link ModularBake}).
     * @param axes   the as-built measures a part of this role carries, each with its range and unit
     *               ({@link Axis}); empty for a role whose part is only a material and a shape. A machine writes
     *               them ({@code Machining}), the bake reads them.
     * @param alt    for a second part of the same kind as another role (a double gun's second barrel): that
     *               role's letter. The two take the same parts by design, so the audit does not count their
     *               overlap, and which is which is settled by sorting, as a twin's heads are.
     * @param bulk   for a role no pattern lays (an optional part): how many items it takes when it is on.
     * @param after  a role not placed at the table's assembly: a minigame adds it to a finished design (a dish's finish).
     *               The type keeps it so the bake and the design can hold it; inference and labels skip it.
     * @param anyTraits observations of which the material must show at least one, besides all of {@code traits}; empty for none
     *               (a pie's filling is vegetal or protein).
     * @param seal   for a dish's container: 0 open, 1 covered (slows drying, migration and spill), 2 sealed (also stops rot).
     * @param trait  an addon's signature behaviour, by trait id ({@link ModularTraits}): it works when the role is filled, on top of
     *               whatever trait the part variants give the item (studs bite, a spring stores a blow). Empty for none.
     * @param params numbers that trait reads, by name.
     * @param mount  for an addon: the kind of mount it sits on ({@code muzzle}, {@code rail}, {@code grip}, {@code limb}); the Fit tab refuses it on an item
     *               no part of which offers one. Empty for a part that needs none (its place is its own).
     * @param offers the mount kinds this part gives the addons fitted to it.
     * @param cls    the role class ({@link Attunements#CLASSES}): {@code working_face}, {@code housing} or {@code mount}, or empty for a role in none.
     *               An attunement row keyed {@code class:<name>} acts on every role of that class, tool or machine.
     * @param school for an addon: the treatise volume ({@code robotics:1}, as a type's) the table must hold before it offers this role; empty for none.
     */
    public record Role(String name, List<String> forms, List<String> traits, float litres, float length,
                       float at, boolean rides, Map<String, Float> factor, int layer, Optional<Shaping> part,
                       List<String> stock, boolean set, Map<String, Axis> axes, String alt, int bulk, boolean after, int seal,
                       List<String> anyTraits, String trait, Map<String, Float> params, String mount, List<String> offers, String school, String cls) {
        static final Codec<Role> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Role::name),
                Codec.STRING.listOf().fieldOf("forms").forGetter(Role::forms),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Role::traits),
                Codec.FLOAT.fieldOf("litres").forGetter(Role::litres),
                Codec.FLOAT.optionalFieldOf("length", 0f).forGetter(Role::length),
                Codec.FLOAT.optionalFieldOf("at", 0f).forGetter(Role::at),
                Codec.BOOL.optionalFieldOf("rides", false).forGetter(Role::rides),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("factor", Map.of()).forGetter(Role::factor),
                Codec.INT.optionalFieldOf("layer", 9).forGetter(Role::layer),
                Shaping.CODEC.optionalFieldOf("part").forGetter(Role::part),
                Codec.STRING.listOf().optionalFieldOf("stock", List.of()).forGetter(Role::stock),
                Codec.BOOL.optionalFieldOf("set", false).forGetter(Role::set),
                Codec.unboundedMap(Codec.STRING, Axis.CODEC).optionalFieldOf("axes", Map.of()).forGetter(Role::axes),
                Codec.mapPair(Codec.STRING.optionalFieldOf("alt", ""), Codec.STRING.listOf().optionalFieldOf("any_traits", List.of()))
                        .forGetter(r -> com.mojang.datafixers.util.Pair.of(r.alt(), r.anyTraits())),
                Codec.INT.optionalFieldOf("bulk", 1).forGetter(Role::bulk),
                // A group holds sixteen fields, so these two share one.
                Codec.mapPair(Codec.mapPair(Codec.BOOL.optionalFieldOf("after", false), Codec.INT.optionalFieldOf("seal", 0)),
                        Codec.mapPair(Codec.STRING.optionalFieldOf("trait", ""), Codec.mapPair(
                                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()),
                                Codec.mapPair(Codec.STRING.optionalFieldOf("mount", ""), Codec.mapPair(Codec.STRING.listOf().optionalFieldOf("offers", List.of()),
                                        Codec.mapPair(Codec.STRING.optionalFieldOf("school", ""), Codec.STRING.optionalFieldOf("class", "")))))))
                        .forGetter(r -> com.mojang.datafixers.util.Pair.of(com.mojang.datafixers.util.Pair.of(r.after(), r.seal()),
                                com.mojang.datafixers.util.Pair.of(r.trait(), com.mojang.datafixers.util.Pair.of(r.params(),
                                        com.mojang.datafixers.util.Pair.of(r.mount(), com.mojang.datafixers.util.Pair.of(r.offers(), com.mojang.datafixers.util.Pair.of(r.school(), r.cls())))))))
        ).apply(instance, (name, forms, traits, litres, length, at, rides, factor, layer, part, stock, set, axes, alts, bulk, flags) ->
                new Role(name, forms, traits, litres, length, at, rides, factor, layer, part, stock, set, axes, alts.getFirst(), bulk,
                        flags.getFirst().getFirst(), flags.getFirst().getSecond(), alts.getSecond(),
                        flags.getSecond().getFirst(), flags.getSecond().getSecond().getFirst(),
                        flags.getSecond().getSecond().getSecond().getFirst(), flags.getSecond().getSecond().getSecond().getSecond().getFirst(),
                        flags.getSecond().getSecond().getSecond().getSecond().getSecond().getFirst(),
                        flags.getSecond().getSecond().getSecond().getSecond().getSecond().getSecond())));

        public boolean rod() {
            return length > 0;
        }

        /** This striking role as it is for a face of the kind whose own role is {@code def}: that kind's litres and place on the haft. */
        public Role withFace(Role def) {
            return new Role(name, forms, traits, def.litres, length, def.at, def.rides, factor, layer, part, stock, set, axes, alt, bulk,
                    after, seal, anyTraits, trait, params, mount, offers, school, cls);
        }

        /**
         * The measure {@code name} of {@code made}: what the machine left on it, else the shape's own nominal
         * (a barrel variant names its bore), else the role's default. Clamped to the role's range.
         */
        public float axis(ModularDesign.Part made, String name) {
            Axis d = axesFor(made).get(name);
            if (d == null)
                return made.axis(name, 0f);
            float nominal = variant(made).map(v -> v.nominal().containsKey(name) ? v.nominal().get(name) : v.params().get(name)).orElse(d.def());
            return d.snap(made.axis(name, nominal));
        }

        /** What an axis of {@code made} reads when the part sets none: its shape's own size, else the axis default. */
        private float unset(ModularDesign.Part made, String name, Axis a) {
            return variantOf(made).map(v -> v.nominal().get(name)).orElse(a.def());
        }

        public boolean accepts(Material.Located l) {
            return fits(forms, l.form()) && MaterialNeeds.hasAll(l.material(), traits) && anyFits(l);
        }

        private boolean anyFits(Material.Located l) {
            return anyTraits.isEmpty() || anyTraits.stream().anyMatch(n -> MaterialNeeds.has(l.material(), n));
        }

        /** Every trait that decides whether a material fits, all-of or any-of: two food roles with none in common never take one item. */
        public List<String> seen() {
            if (anyTraits.isEmpty())
                return traits;
            List<String> out = new ArrayList<>(traits);
            out.addAll(anyTraits);
            return out;
        }

        /**
         * Whether the role takes a finished component whose state is read off it (a circuit, a power cell, a motor) rather than
         * stock or a shaped part. A component is not drawn on a blueprint: the sheet pins what is shaped, and the component is whatever
         * the builder brings ({@link ModularNest}).
         */
        public boolean component() {
            return part.isEmpty() && stock.isEmpty() && forms.size() == 1 && ModularNest.COMPONENT_FORMS.contains(forms.get(0));
        }

        /** The raw stock the role is made of: the part's, if it takes a part, else what it takes. */
        public List<String> stockForms() {
            return part.map(Shaping::stock).orElse(stock.isEmpty() ? forms : stock);
        }

        /** Whether this is a head of whatever kind: one of the heads of a twin-headed tool ({@link ModularHeads}). */
        public boolean striker() {
            return !stock.isEmpty();
        }

        /** Whether {@code l} is the stock this role is made of -- what mends it. */
        public boolean acceptsStock(Material.Located l) {
            return fits(stockForms(), l.form()) && MaterialNeeds.hasAll(l.material(), traits) && anyFits(l);
        }

        public float factor(String form) {
            return factor.getOrDefault(form, 1f);
        }

        /** The variant {@code made} was shaped in, if it has one. */
        private Optional<Variant> variantOf(ModularDesign.Part made) {
            Optional<Shaping> shaping = striker() ? ModularHeads.of(ModularHeads.kindOf(made, this)).map(ModularHeads::shaping) : part;
            if (made.variant().isEmpty())
                return shaping.filter(s -> !s.base().isEmpty()).flatMap(s -> s.variant(s.base()));
            return shaping.flatMap(s -> s.variant(made.variant()));
        }

        /**
         * The axes {@code made} is measured by: this role's own, or for a head in a twin-headed tool's striking role the axes of the head
         * kind it is ({@link ModularHeads#axesOf}), so a big pickaxe head stays big in a twin tool.
         */
        public Map<String, Axis> axesFor(ModularDesign.Part made) {
            Map<String, Axis> all = striker() ? ModularHeads.axesOf(ModularHeads.kindOf(made, this)) : axes;
            return limited(forVariant(all, variantOf(made).map(Variant::name).orElse("")), made.material());
        }

        /** {@code all} with each axis whose most is read off the part's material ({@link Axis#maxBy}) ending there. */
        private static Map<String, Axis> limited(Map<String, Axis> all, ResourceLocation material) {
            for (Axis a : all.values())
                if (!a.maxBy().isEmpty()) {
                    Map<String, Axis> out = new java.util.LinkedHashMap<>(all);
                    out.replaceAll((name, x) -> x.limit(material));
                    return out;
                }
            return all;
        }

        /** The axes a part shaped in {@code variant} (empty for the standard shape) is measured by: this role's, less those that name other variants. */
        public Map<String, Axis> axesFor(String variant) {
            return forVariant(axes, variant.isEmpty() ? part.map(Shaping::base).orElse("") : variant);
        }

        private static Map<String, Axis> forVariant(Map<String, Axis> all, String variant) {
            for (Axis a : all.values())
                if (!a.variants().isEmpty()) {
                    Map<String, Axis> out = new java.util.LinkedHashMap<>(all);
                    out.values().removeIf(x -> !x.applies(variant));
                    return out;
                }
            return all;
        }

        /** {@code value / default} of the axis called {@code name} on {@code made}, clamped to the axis; 1 when the role declares no such axis. */
        private float ratio(ModularDesign.Part made, String name) {
            Axis a = axesFor(made).get(name);
            return a == null || a.def() <= 0f ? 1f : a.clamp(made.axis(name, unset(made, name, a))) / a.def();
        }

        /** Metres of {@code made}'s {@code length} axis beyond its default (0 when the role declares none, or it places the part by its whole length). */
        private float lengthOver(ModularDesign.Part made) {
            Axis a = axesFor(made).get("length");
            return a == null || a.reach() > 0f ? 0f
                    : (a.clamp(made.axis("length", unset(made, "length", a))) - a.def()) * ModularTuning.AXIS_LENGTH_M_PER_UNIT;
        }

        /** Metres a {@code length} axis that states {@code per} metres a unit puts a point of {@code made} up from the part's place (a blade's tip, its centre). */
        private float lengthAlong(ModularDesign.Part made, java.util.function.Function<Axis, Float> per) {
            Axis a = axesFor(made).get("length");
            return a == null ? 0f : a.clamp(made.axis("length", unset(made, "length", a))) * per.apply(a);
        }

        /**
         * Thickness of {@code made} against the standard shape, and as hammered ({@link ModularDesign.Part#built}); an axis named
         * {@code thickness} multiplies it by {@code value / default} (thin bites, thick resists chipping).
         */
        public float section(ModularDesign.Part made) {
            return variantOf(made).map(Variant::section).orElse(1f) * made.built() * ratio(made, "thickness");
        }

        /**
         * How well the shape of {@code made} turns a blow into damage, against the standard; an axis named {@code width} multiplies it by the
         * square root of {@code value / default}, kept within {@link ModularTuning#AXIS_WIDTH_STRIKE_MIN}..{@link ModularTuning#AXIS_WIDTH_STRIKE_MAX}.
         */
        public float strike(ModularDesign.Part made) {
            float width = ratio(made, "width");
            return variantOf(made).map(Variant::strike).orElse(1f)
                    * Math.min(ModularTuning.AXIS_WIDTH_STRIKE_MAX, Math.max(ModularTuning.AXIS_WIDTH_STRIKE_MIN, (float) Math.sqrt(width)));
        }

        /** Metres the shape of {@code made} moves its centre of mass from the hand; an axis named {@code length} moves it by a share of what it moves the tip. */
        public float centre(ModularDesign.Part made) {
            Axis weight = axesFor(made).get("weight");
            float heavier = weight == null ? 0f : weight.clamp(made.axis("weight", weight.def())) - weight.def();
            return variantOf(made).map(Variant::centre).orElse(0f) + lengthOver(made) * ModularTuning.AXIS_LENGTH_CENTRE_SHARE + lengthAlong(made, Axis::centre)
                    + heavier * ModularTuning.AXIS_WEIGHT_CENTRE_PER_UNIT;
        }

        /**
         * A figure the shape of {@code made} gives the bake, by name: the part's axis of that name if the role declares one (a count or a
         * size is an axis), else its variant's param, else {@code fallback}. One reader, so a ladder of variants can become an axis in data alone.
         */
        public float paramOf(ModularDesign.Part made, String name, float fallback) {
            if (axesFor(made).containsKey(name))
                return axis(made, name);
            return variantOf(made).map(v -> v.params().getOrDefault(name, fallback)).orElse(fallback);
        }

        /** The shaping of the part item {@code made} is: this role's, or for a hafted face the head kind's; empty for raw stock. */
        public Optional<Shaping> shapingOf(ModularDesign.Part made) {
            return (striker() ? ModularHeads.of(ModularHeads.kindOf(made, this)).map(ModularHeads::shaping) : part)
                    .map(s -> s.forVariant(made.variant()));
        }

        /** The variant {@code made} was shaped in, if it has one. */
        public Optional<Variant> variant(ModularDesign.Part made) {
            return variantOf(made);
        }

        /**
         * The volume of {@code made} in litres: a shaped part's size in cells (its variant's, else the standard shape's)
         * times the role's {@code litres} times what its scaling axes make of it; raw stock is its count of items.
         */
        public float volume(ModularDesign.Part made) {
            return litres * (cells(made) * volumeScale(made));
        }

        /** The size of {@code made} in cells of stock at its default axes: the shape's, for a part shaped from stock; else the count of items. */
        public float cells(ModularDesign.Part made) {
            if (made.kind().isEmpty())
                return made.count();
            Optional<Shaping> shaping = striker() ? ModularHeads.of(ModularHeads.kindOf(made, this)).map(ModularHeads::shaping) : part;
            if (shaping.isEmpty())
                return made.count();
            float own = variantOf(made).map(Variant::cells).orElse(0f);
            return own > 0f ? own : shaping.get().cells();
        }

        /** What the part's axes that scale volume make of it, against the default size: the product of {@code value / default}. */
        public float volumeScale(ModularDesign.Part made) {
            float scale = 1f;
            for (Map.Entry<String, Axis> a : axesFor(made).entrySet())
                if (a.getValue().scales() && a.getValue().def() > 0f)
                    scale *= a.getValue().scaleAt(made.axis(a.getKey(), unset(made, a.getKey(), a.getValue())));
            return scale;
        }

        /** The axes of a part shaped in {@code variant}, in a fixed order (by name): the order a bench's axis buttons and synced targets index them. */
        public List<Map.Entry<String, Axis>> sortedAxes(String variant) {
            return axesFor(variant).entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
        }

        /** As {@link #volumeScale}, for bare axis values by name (a bench's aim, before any part exists); a name left out reads the default. */
        public float volumeScaleOf(Map<String, Float> values, String variant) {
            float scale = 1f;
            for (Map.Entry<String, Axis> a : axesFor(variant).entrySet())
                if (a.getValue().scales() && a.getValue().def() > 0f)
                    scale *= a.getValue().scaleAt(values.getOrDefault(a.getKey(), part.flatMap(s -> s.variants().stream().filter(v -> v.name().equals(variant)).findFirst())
                            .map(v -> v.nominal().get(a.getKey())).orElse(a.getValue().def())));
            return scale;
        }

        /** The share of the stock {@code made}'s shape keeps, and as hammered ({@link ModularDesign.Part#built}). */
        public float kept(ModularDesign.Part made) {
            return variantOf(made).map(Variant::mass).orElse(1f) * made.built();
        }

        /** Metres the shape of {@code made} moves it from the hand; an axis named {@code length} adds its excess over the default, centimetres to metres. */
        public float reach(ModularDesign.Part made) {
            return variantOf(made).map(Variant::reach).orElse(0f) + lengthOver(made) + lengthAlong(made, Axis::reach);
        }
    }

    /**
     * This type as one build sees it: the family, mines, strike and wear of the build's front face, and the roles in {@code roles}
     * ({@link ModularFaces#view}). Everything else is the type's own.
     */
    public ModularType with(Family family, List<Mine> mines, float strike, float wearLitres, Map<String, Role> roles, String trait,
                            Map<String, Float> traitParams) {
        return new ModularType(family, slot, mines, strike, wearLitres, wearRole, primary, roles, patterns, defaults, vanilla, armourMax,
                blueprint, names, trait, traitParams, ranges, shapes, bakes, board, school, fasteners, tools, minigame, fitOrder, actions, face, required, measures, touches, hideAbsent);
    }

    /** This type with {@code measures} in place of its own: the hafted plan's as its faces say ({@link ModularFaces#measuresOf}). */
    public ModularType withMeasures(Measures measures) {
        return new ModularType(family, slot, mines, strike, wearLitres, wearRole, primary, roles, patterns, defaults, vanilla, armourMax,
                blueprint, names, trait, traitParams, ranges, shapes, bakes, board, school, fasteners, tools, minigame, fitOrder, actions, face, required, measures, touches, hideAbsent);
    }

    /** This type with {@code school} as its gate and, if it has one, as a complex type: the plan as a build of gated faces sees it. */
    public ModularType withGate(String school) {
        return new ModularType(family, slot, mines, strike, wearLitres, wearRole, primary, roles, patterns, defaults, vanilla, armourMax,
                blueprint || !school.isEmpty(), names, trait, traitParams, ranges, shapes, bakes, board, school, fasteners, tools, minigame,
                fitOrder, actions, face, required, measures, touches, hideAbsent);
    }

    /** Whether the part of role {@code key} has a mount to sit on among the parts {@code held}: it needs none, or some held part offers its kind. */
    public boolean mounted(String key, java.util.Collection<ModularDesign.Part> held) {
        Role role = roles.get(key);
        if (role == null || role.mount().isEmpty())
            return true;
        for (ModularDesign.Part p : held) {
            Role other = roles.get(p.role());
            if (other != null && !p.role().equals(key) && other.offers().contains(role.mount()))
                return true;
        }
        return false;
    }

    private static final Codec<List<String>> ROW = Codec.STRING.listOf();

    public static final Codec<ModularType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Family.CODEC.fieldOf("family").forGetter(ModularType::family),
            Slot.CODEC.optionalFieldOf("slot", Slot.MAINHAND).forGetter(ModularType::slot),
            Mine.CODEC.listOf().optionalFieldOf("mines", List.of()).forGetter(ModularType::mines),
            Codec.FLOAT.optionalFieldOf("strike", 1f).forGetter(ModularType::strike),
            Codec.FLOAT.optionalFieldOf("wear_litres", 0.375f).forGetter(ModularType::wearLitres),
            Codec.STRING.fieldOf("wear_role").forGetter(ModularType::wearRole),
            Codec.STRING.fieldOf("primary").forGetter(ModularType::primary),
            Codec.unboundedMap(Codec.STRING, Role.CODEC).fieldOf("roles").forGetter(ModularType::roles),
            ROW.listOf().fieldOf("patterns").forGetter(ModularType::patterns),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).optionalFieldOf("defaults", Map.of()).forGetter(ModularType::defaults),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("vanilla", Map.of()).forGetter(ModularType::vanilla),
            Codec.FLOAT.optionalFieldOf("armour_max", 0f).forGetter(ModularType::armourMax),
            // Two fields of the one object, paired only because a record codec group stops at sixteen.
            Codec.mapPair(Codec.BOOL.optionalFieldOf("blueprint", false),
                    Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()).optionalFieldOf("ranges", Map.of()))
                    .forGetter(t -> com.mojang.datafixers.util.Pair.of(t.blueprint(), t.ranges())),
            Codec.mapPair(Naming.CODEC.optionalFieldOf("names", Naming.NONE),
                    Codec.mapPair(io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need.CODEC.optionalFieldOf("fasteners"),
                            Codec.STRING.listOf().optionalFieldOf("tools", List.of())))
                    .forGetter(t -> com.mojang.datafixers.util.Pair.of(t.names(), com.mojang.datafixers.util.Pair.of(java.util.Optional.of(t.fasteners()), t.tools()))),
            Codec.mapPair(Codec.STRING.optionalFieldOf("trait", ""),
                    Codec.mapPair(Codec.BOOL.optionalFieldOf("bakes", false), Codec.mapPair(Codec.STRING.optionalFieldOf("school", ""),
                            Codec.STRING.listOf().optionalFieldOf("required", List.of()))))
                    .forGetter(t -> com.mojang.datafixers.util.Pair.of(t.trait(), com.mojang.datafixers.util.Pair.of(t.bakes(),
                            com.mojang.datafixers.util.Pair.of(t.school(), t.required())))),
            Codec.mapPair(Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("trait_params", Map.of()),
                    Codec.mapPair(Shaping.CODEC.listOf().optionalFieldOf("shapes", List.of()),
                            Codec.mapPair(Board.CODEC.optionalFieldOf("board", Board.NONE),
                                    Codec.mapPair(Codec.STRING.optionalFieldOf("minigame", ""),
                                            Codec.mapPair(Codec.STRING.listOf().optionalFieldOf("fit_order", List.of()),
                                                    Codec.mapPair(Codec.STRING.listOf().optionalFieldOf("actions", List.of()),
                                                            Codec.mapPair(Codec.BOOL.optionalFieldOf("face", false), Codec.mapPair(Measures.CODEC.optionalFieldOf("measures", Measures.NONE),
                                                                    Codec.mapPair(ROW.listOf().optionalFieldOf("touches"), Codec.BOOL.optionalFieldOf("hide_absent", false))))))))))
                    .forGetter(t -> com.mojang.datafixers.util.Pair.of(t.traitParams(), com.mojang.datafixers.util.Pair.of(t.shapes(),
                            com.mojang.datafixers.util.Pair.of(t.board(), com.mojang.datafixers.util.Pair.of(t.minigame(),
                                    com.mojang.datafixers.util.Pair.of(t.fitOrder(), com.mojang.datafixers.util.Pair.of(t.actions(),
                                            com.mojang.datafixers.util.Pair.of(t.face(), com.mojang.datafixers.util.Pair.of(t.measures(),
                                                    com.mojang.datafixers.util.Pair.of(t.touches(), t.hideAbsent()))))))))))
    ).apply(instance, (family, slot, mines, strike, wearLitres, wearRole, primary, roles, patterns, defaults, vanilla, armourMax,
                       gate, namesNeeds, traitBakes, tail) -> new ModularType(family, slot, mines, strike, wearLitres, wearRole, primary,
            roles, patterns, defaults, vanilla, armourMax, gate.getFirst(), namesNeeds.getFirst(), traitBakes.getFirst(), tail.getFirst(), gate.getSecond(), tail.getSecond().getFirst(), traitBakes.getSecond().getFirst(), tail.getSecond().getSecond().getFirst(), traitBakes.getSecond().getSecond().getFirst(),
            namesNeeds.getSecond().getFirst().orElse(gate.getFirst() ? io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need.DEFAULT
                    : new io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need(0, 1)), namesNeeds.getSecond().getSecond(),
            tail.getSecond().getSecond().getSecond().getFirst(), tail.getSecond().getSecond().getSecond().getSecond().getFirst(),
            tail.getSecond().getSecond().getSecond().getSecond().getSecond().getFirst(), tail.getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getFirst(),
            traitBakes.getSecond().getSecond().getSecond(), tail.getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getFirst(),
            tail.getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getFirst(),
            tail.getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond().getSecond())));

    public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ModularType> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /**
     * One as-built measure a part may carry ({@link ModularDesign.Part#measures}): the range a machine can leave it
     * in, the unit it is quoted in, and what a part nothing has cut reads as. A continuous figure has a place in
     * the core, so a type that wants one declares it per role instead of growing a field on the design.
     *
     * <p>Three names are bake hooks wherever a role declares them (only the ratio to {@code default} counts, except for length):
     * {@code thickness} multiplies {@link Role#section} by {@code value / default} (thin bites, thick resists chipping);
     * {@code length}, in centimetres, adds {@link ModularTuning#AXIS_LENGTH_M_PER_UNIT} metres per unit beyond the default to
     * {@link Role#reach} and {@link ModularTuning#AXIS_LENGTH_CENTRE_SHARE} of that to {@link Role#centre}; {@code width} multiplies
     * {@link Role#strike} by the square root of {@code value / default}, kept within 0.8..1.25. Volume, hence mass and swing,
     * follows any axis with {@code scales}.
     *
     * @param min  the least it can be.
     * @param max  the most.
     * @param unit lang key tail for the unit ({@code modular.feedback.unit.<unit>}), e.g. {@code mm}.
     * @param def  its value on a part no machine has touched.
     * @param step the grain the Blueprint Table moves it in; 0 for a fifth-of-the-range default.
     * @param when for a figure that exists only on some shapes: the shape param ({@code gears}) that must reach {@code atLeast}.
     * @param scales whether the part's volume (and so its stock, mass and cost) follows this axis in proportion to {@code value / default}.
     * @param variants the shapes of the part this axis belongs to (empty: every shape); one resolver, {@link Role#axesFor}, feeds the board, the bench and the bake.
     * @param reach   for a {@code length} that places the part by its whole length (a blade): metres a unit its tip sits up from the part's place.
     * @param centre  as {@code reach}, for its centre of mass.
     * @param inverse for a measure of spacing: the part's volume follows {@code default / value} instead, so closer is more (a stud plate's studs).
     * @param bands  named ranges of the value, ascending by {@code max} (the last may leave it out to run to the axis's end). A band is a label
     *               for a range, never a switch the player picks: it feeds names and tooltips, and may carry a trait and params where physics
     *               has no model ({@link Band}).
     * @param maxBy  for an axis whose most depends on the part's material: the name of that figure ({@code page_slots},
     *               {@link io.github.soundgoodizerfan.feedback.modular.bake.MagicGear#axisMost}); {@code max} is then the most any material gives.
     *               {@code default} stays the data's, so what {@code scales} multiplies does not move with the material. Empty for none.
     */
    public record Axis(float min, float max, String unit, float def, float step, String when, float atLeast, boolean scales, List<Band> bands,
                       List<String> variants, boolean inverse, float reach, float centre, String maxBy) {
        public static final Codec<Axis> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("min").forGetter(Axis::min),
                Codec.FLOAT.fieldOf("max").forGetter(Axis::max),
                Codec.STRING.optionalFieldOf("unit", "").forGetter(Axis::unit),
                Codec.FLOAT.fieldOf("default").forGetter(Axis::def),
                Codec.FLOAT.optionalFieldOf("step", 0f).forGetter(Axis::step),
                Codec.STRING.optionalFieldOf("when", "").forGetter(Axis::when),
                Codec.FLOAT.optionalFieldOf("at_least", 0f).forGetter(Axis::atLeast),
                Codec.BOOL.optionalFieldOf("scales", false).forGetter(Axis::scales),
                Band.CODEC.listOf().optionalFieldOf("bands", List.of()).forGetter(Axis::bands),
                Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(Axis::variants),
                Codec.BOOL.optionalFieldOf("inverse", false).forGetter(Axis::inverse),
                Codec.FLOAT.optionalFieldOf("reach", 0f).forGetter(Axis::reach),
                Codec.FLOAT.optionalFieldOf("centre", 0f).forGetter(Axis::centre),
                Codec.STRING.optionalFieldOf("max_by", "").forGetter(Axis::maxBy)
        ).apply(instance, Axis::new));

        /** This axis as a part of {@code material} has it: itself, unless its most is read off the material ({@link #maxBy}) and the material is known. */
        public Axis limit(ResourceLocation material) {
            if (maxBy.isEmpty() || material == null)
                return this;
            Map<ResourceLocation, Material> table = io.github.soundgoodizerfan.feedback.process.ClientMaterials.known();
            Material m = table.get(material);
            if (m == null)
                return this;
            float most = Math.max(min, Math.min(max, io.github.soundgoodizerfan.feedback.modular.bake.MagicGear.axisMost(maxBy, m, table)));
            return new Axis(min, most, unit, def, step, when, atLeast, scales, bands, variants, inverse, reach, centre, maxBy);
        }

        /** What a part's volume is multiplied by at {@code value}: {@code value / default}, or {@code default / value} for an inverse axis. */
        public float scaleAt(float value) {
            float v = clamp(value);
            return inverse ? def / Math.max(v, 1e-3f) : v / def;
        }

        /** Whether the axis belongs to a part shaped in {@code variant}. */
        public boolean applies(String variant) {
            return variants.isEmpty() || variants.contains(variant);
        }

        /** The band {@code value} falls in, or null for an axis with none. */
        public Band band(float value) {
            for (Band b : bands)
                if (b.max() <= 0f || value <= b.max())
                    return b;
            return bands.isEmpty() ? null : bands.get(bands.size() - 1);
        }

        /** The grain a stepper moves it in. */
        public float grain() {
            return step > 0 ? step : (max - min) / 20f;
        }

        public float clamp(float v) {
            return Math.min(max, Math.max(min, v));
        }

        /** {@code v} clamped and, for an axis with a {@code step}, snapped to it from {@code min} (a bore lands on a whole eighth of a texel). */
        public float snap(float v) {
            float c = clamp(v);
            return step > 0 ? clamp(min + Math.round((c - min) / step) * step) : c;
        }
    }

    /**
     * A named range of an axis (thin, normal, wide).
     *
     * @param name   lang key tail ({@code modular.feedback.band.<name>}) and the word designations match on.
     * @param max    the largest value in the band; 0 for the last band, which runs to the axis's end.
     * @param trait  a trait the band grants, by id ({@link ModularTraits}): where physics has no model of what the range does.
     * @param params numbers that trait reads.
     */
    public record Band(String name, float max, String trait, Map<String, Float> params) {
        static final Codec<Band> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Band::name),
                Codec.FLOAT.optionalFieldOf("max", 0f).forGetter(Band::max),
                Codec.STRING.optionalFieldOf("trait", "").forGetter(Band::trait),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()).forGetter(Band::params)
        ).apply(instance, Band::new));
    }

    /**
     * A figure the hand-laid shape of {@code made} (a dough's crust, {@link #shapes}) gives the bake, by name: its variant's param
     * (the base variant when none is recorded), else {@code fallback}. The shape-list twin of {@link Role#paramOf}.
     */
    public float shapeParam(ModularDesign.Part made, String name, float fallback) {
        for (Shaping shaping : shapes) {
            String wanted = made.variant().isEmpty() ? shaping.base() : made.variant();
            if (wanted.isEmpty())
                continue;
            Optional<Variant> v = shaping.variant(wanted);
            if (v.isPresent() && v.get().params().containsKey(name))
                return v.get().params().get(name);
        }
        return fallback;
    }

    /**
     * How a part is shaped from stock (step 1 of the parts pass): the stock laid in {@code shape}
     * at the Tool Table with a hand hammer ({@link PartBenchShaping}). One registered item
     * per part, the material on the stack ({@link io.github.soundgoodizerfan.feedback.process.MadeOf}).
     *
     * @param item  the part's item.
     * @param cells the part's size at its default axes, in cells of stock (an ingot is one): how much stock it
     *              takes and, times the role's {@code litres}, its volume. Continuous: 2.5 is a size.
     * @param stock forms of a material it can be shaped from, as a role's {@code forms}.
     * @param traits traits the stock's material must have, as a role's {@code traits}: a food shape takes
     *               only dough ({@code kneadable}), where any material in the form would otherwise do.
     * @param base  the name of the standard shape, when it has one (a receiver's standard shape is a
     *              {@code handgun}; a barrel's, the medium calibre): a part made in it records no variant, and
     *              the variant of that name in {@code variants} (which has no shape of its own) holds its
     *              traits and numbers. Empty when the standard shape is only the plain part.
     * @param kinds the kinds of material the part's main material may be (a beam lens: glass and crystals); empty for any.
     * @param slots the materials the part is composed of, in order; the first is the part's main material ({@code MadeOf.material}).
     *              Empty for a part of one material. Slots add no choice of shape; a slot may name the variants that have it
     *              ({@link #forVariant}), so read them off a shaping narrowed to the shape in hand.
     */
    public record Shaping(ResourceLocation item, float cells, List<String> stock, List<Variant> variants, String base,
                          List<String> traits, List<PartSlot> slots, List<Material.Kind> kinds) {
        static final Codec<Shaping> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Shaping::item),
                Codec.FLOAT.fieldOf("cells").forGetter(Shaping::cells),
                Codec.STRING.listOf().fieldOf("stock").forGetter(Shaping::stock),
                Variant.CODEC.listOf().optionalFieldOf("variants", List.of()).forGetter(Shaping::variants),
                Codec.STRING.optionalFieldOf("base", "").forGetter(Shaping::base),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Shaping::traits),
                PartSlot.CODEC.listOf().optionalFieldOf("slots", List.of()).forGetter(Shaping::slots),
                Material.Kind.CODEC.listOf().optionalFieldOf("kinds", List.of()).forGetter(Shaping::kinds)
        ).apply(instance, Shaping::new));

        /** The slot called {@code name}, if the part has one. */
        public Optional<PartSlot> slot(String name) {
            return slots.stream().filter(s -> s.name().equals(name)).findFirst();
        }

        /** This shaping with only the slots the variant called {@code name} has (empty: the standard shape's); itself when no slot is limited. */
        public Shaping forVariant(String name) {
            String shape = name.isEmpty() ? base : name;
            List<PartSlot> own = slots.stream().filter(s -> s.variants().isEmpty() || s.variants().contains(shape)).toList();
            return own.size() == slots.size() ? this : new Shaping(item, cells, stock, variants, base, traits, own, kinds);
        }

        /** The slots after the first that the player picks the material of, in order: one bench stock slot and one board stepper each. */
        public List<PartSlot> choices() {
            return slots.stream().skip(1).filter(PartSlot::chosen).toList();
        }

        /** The name of the main (first) slot, or empty for a part of one material. */
        public String mainSlot() {
            return slots.isEmpty() ? "" : slots.get(0).name();
        }

        /** The share of the part's cells slot {@code i} takes: its own, else an even split. */
        public float shareOf(int i) {
            float total = 0f;
            for (PartSlot s : slots)
                total += s.share() > 0f ? s.share() : 1f;
            PartSlot s = slots.get(i);
            return (s.share() > 0f ? s.share() : 1f) / total;
        }

        /** Every shape the part is made in from stock of its own size: the standard one first, then the variants that have a size. */
        public List<Variant> laid() {
            List<Variant> out = new ArrayList<>();
            // The base variant is the standard shape: it sets the standard's size, and is not listed again.
            float standard = variant(base).filter(v -> v.cells() > 0f).map(Variant::cells).orElse(cells);
            out.add(new Variant("", standard, 0f, 1f, "", 1f, 0f, 1f, "", Map.of(), false, "", List.of(), List.of(), Map.of(),
                    variant(base).map(Variant::takes).orElse(Takes.ANY)));
            variants.stream().filter(v -> (v.cells() > 0f || v.rhythm().isEmpty()) && !v.name().equals(base)).forEach(out::add);
            return out;
        }

        /** The variants a standard part is forged into by rhythm ({@code ForgeRhythm}): those with a pattern and no size of their own. */
        public List<Variant> forged() {
            return variants.stream().filter(v -> v.cells() <= 0f && !v.rhythm().isEmpty()).toList();
        }

        /** The variant called {@code name}; empty for the standard shape or a name the type does not have. */
        public Optional<Variant> variant(String name) {
            return variants.stream().filter(v -> v.name().equals(name)).findFirst();
        }

    }

    /**
     * One material a part is composed of (a scope's frame and lens, a blade's body and edge): fixed on the part kind, never a choice
     * of shape. It carries no trait and no variant; the bake reads it by name.
     *
     * @param name   what the bake calls it ({@code lens}, {@code edge}); lang {@code modular.feedback.slot.<name>}.
     * @param forms  the stock forms it takes; empty for the part's own {@link Shaping#stock}.
     * @param traits traits its material must show; empty for none.
     * @param share  its share of the part's cells, relative to the other slots; 0 for an even split.
     * @param standard for a slot that does not matter as a choice: the material every part is made with there. The part still requires the stock (its share
     *               of the cells is in the cost), but the player picks nothing for it.
     * @param kinds  the kinds of material it takes (a pin's bloom: flowers); empty for any. A slot with kinds has to be filled: the part's
     *               own material cannot stand in for it.
     * @param variants the part's variants that have this slot; empty for every one.
     */
    public record PartSlot(String name, List<String> forms, List<String> traits, float share, Optional<ResourceLocation> standard,
                           List<Material.Kind> kinds, List<String> variants) {
        static final Codec<PartSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(PartSlot::name),
                Codec.STRING.listOf().optionalFieldOf("forms", List.of()).forGetter(PartSlot::forms),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(PartSlot::traits),
                Codec.FLOAT.optionalFieldOf("share", 0f).forGetter(PartSlot::share),
                ResourceLocation.CODEC.optionalFieldOf("standard").forGetter(PartSlot::standard),
                Material.Kind.CODEC.listOf().optionalFieldOf("kinds", List.of()).forGetter(PartSlot::kinds),
                Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(PartSlot::variants)
        ).apply(instance, PartSlot::new));

        /** Whether the part cannot be made without stock of this slot's own: it takes kinds the part's material need not be. */
        public boolean required() {
            return chosen() && !kinds.isEmpty();
        }

        /** Whether the player picks this slot's material: a slot with a {@code standard} material is fixed in data, with no picker, no bench slot and no board stepper. */
        public boolean chosen() {
            return standard.isEmpty();
        }

        /** Whether {@code l} is stock this slot takes, given the part's own stock forms {@code partForms}. */
        public boolean accepts(Material.Located l, List<String> partForms) {
            return fits(forms.isEmpty() ? partForms : forms, l.form()) && MaterialNeeds.hasAll(l.material(), traits)
                    && (kinds.isEmpty() || l.material().kind().filter(kinds::contains).isPresent());
        }
    }

    /**
     * Another shape a part is made in: the same item, its own size in cells, and the geometry
     * that shape stands for (spec 3). The cells are the size, as everywhere (more cells, more mass);
     * the rest is what the shape does to the figures. Each variant has to be a trade, never a
     * strict upgrade -- a thin blade is lighter, reaches further and bites, and chips.
     *
     * @param name    lang key tail ({@code modular.feedback.variant.<name>}); empty is the standard shape.
     * @param cells   its size in cells of stock, as {@link Shaping#cells}; 0 for a forged variant, which is made from the standard shape's size.
     * @param reach   metres added to the part's distance from the hand.
     * @param section thickness against the standard: a thin edge bites more (square root) and a thick
     *                one resists chipping (linearly). Mass does not move with it: the cells hold the
     *                volume, and a drawn-out part is longer and thinner, not lighter.
     * @param strike  against the standard: how well this shape turns a blow into damage on a body (a
     *                rapier is a point and does little per swing; a machete hits hard). Geometry, as
     *                {@link ModularType#strike()} is; it does not touch what is dug.
     * @param centre  metres the part's centre of mass moves from the hand, as {@code reach} moves its
     *                tip. They differ because a blade can reach far with its mass kept near the
     *                hand (a rapier tapers to a point), and the swing slows with where the mass is,
     *                not where the tip is.
     * @param mass    the share of the stock kept: a blade ground thin loses the rest as swarf (not
     *                handed back yet), so a rapier is lighter than a machete from the same ingots.
     * @param trait   the signature behaviour of this archetype ({@link ModularTraits}), by id: how it
     *                fights, not what it measures. Empty for none.
     * @param params  numbers the trait reads, by name, so tuning it is data.
     * @param adjective whether the shape is a word beside the type's own in a build's automatic name ({@link BuildNames}: "curved iron
     *                sword") rather than a name for the whole thing ("iron pitchfork"). Armour variants always are.
     * @param school  the treatise volume ({@code robotics:1}, as a type's) the table must hold before it offers this variant; empty for none.
     * @param actions what a hafted face of this shape also does to a block it is used on, beside its kind's ({@code till} for a kama).
     * @param mines   block tags a single-head tool of this shape digs instead of its type's own, each at a share of the full dig speed (a serrated
     *                blade saws through foliage); empty keeps the type's. {@code params.digs} 0 still means it digs nothing.
     * @param rhythm  for a variant forged rather than laid: the pattern played on the anvil, one
     *                character per step ({@code t} a tap, {@code h} a heavy blow, {@code .} a rest).
     *                A forged variant has no shape, since it is made from a standard part.
     * @param takes   the materials this shape is limited to or opened to, where they differ from the part's: a cloth robe refuses metal.
     */
    public record Variant(String name, float cells, float reach, float section, String rhythm, float strike,
                          float centre, float mass, String trait, Map<String, Float> params, boolean adjective, String school,
                          List<String> actions, List<Mine> mines, Map<String, Float> nominal, Takes takes) {
        static final Codec<Variant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Variant::name),
                Codec.FLOAT.optionalFieldOf("cells", 0f).forGetter(Variant::cells),
                Codec.FLOAT.optionalFieldOf("reach", 0f).forGetter(Variant::reach),
                Codec.FLOAT.optionalFieldOf("section", 1f).forGetter(Variant::section),
                Codec.STRING.optionalFieldOf("rhythm", "").forGetter(Variant::rhythm),
                Codec.FLOAT.optionalFieldOf("strike", 1f).forGetter(Variant::strike),
                Codec.FLOAT.optionalFieldOf("centre", 0f).forGetter(Variant::centre),
                Codec.FLOAT.optionalFieldOf("mass", 1f).forGetter(Variant::mass),
                Codec.STRING.optionalFieldOf("trait", "").forGetter(Variant::trait),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()).forGetter(Variant::params),
                Codec.BOOL.optionalFieldOf("adjective", false).forGetter(Variant::adjective),
                Codec.STRING.optionalFieldOf("school", "").forGetter(Variant::school),
                Codec.STRING.listOf().optionalFieldOf("actions", List.of()).forGetter(Variant::actions),
                Mine.CODEC.listOf().optionalFieldOf("mines", List.of()).forGetter(Variant::mines),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("nominal", Map.of()).forGetter(Variant::nominal),
                Takes.CODEC.optionalFieldOf("takes", Takes.ANY).forGetter(Variant::takes)
        ).apply(instance, Variant::new));

    }

    /** What one shape takes where it differs from its part: {@code stock} forms in place of the part's (empty keeps them), and {@code traits} asked on top. */
    public record Takes(List<String> stock, List<String> traits) {
        public static final Takes ANY = new Takes(List.of(), List.of());
        static final Codec<Takes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.listOf().optionalFieldOf("stock", List.of()).forGetter(Takes::stock),
                Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(Takes::traits)
        ).apply(instance, Takes::new));
    }

    /** Whether {@code form} is one of {@code forms}: a form's own name, {@code @long} any form of that shape class ({@link FormShape}), {@code *} any form. */
    public static boolean fits(List<String> forms, String form) {
        for (String f : forms)
            if (FormShape.fits(f, form))
                return true;
        return false;
    }

    /** The letters of the striking roles in role order, or empty for a type with one fixed head. */
    public List<String> strikers() {
        return order().stream().filter(k -> roles.get(k).striker()).toList();
    }

    /** Whether it has an edge to grind: a melee head or a blade, as opposed to a bow, a shield or armour. */
    public boolean edged() {
        return switch (family) {
            case DIG, BLADE, HAMMER, SHEARS, HAFTED -> true;
            default -> false;
        };
    }

    /**
     * How many cells of stock each letter has in the first (canonical) pattern: a part's shape's
     * cells for a role that takes a part, since a part fills one cell of the pattern.
     */
    public Map<String, Integer> canonicalCounts() {
        return counts(0);
    }

    /** How many cells each letter has in pattern {@code index}: which parts it has, and how big. */
    private Map<String, Integer> counts(int index) {
        Map<String, Integer> out = letters(index);
        out.replaceAll((k, n) -> !roles.containsKey(k) ? n
                : roles.get(k).striker() ? ModularHeads.of(roles.get(k).forms().get(0)).map(ModularHeads::cells).orElse(n)
                : roles.get(k).part().map(sh -> (int) Math.ceil(sh.cells())).orElse(n));
        return out;
    }

    /** How many times each letter is written in pattern {@code index}: for a shaped part, one cell of the pattern is one part. */
    public Map<String, Integer> letters(int index) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String row : patterns.get(index))
            for (char c : row.toCharArray())
                if (c != ' ')
                    out.merge(String.valueOf(c), 1, Integer::sum);
        return out;
    }

    /**
     * One thing the Tool Table accepts: which pattern it extends and how many items each role has --
     * a shaped part counts one, raw stock as many as the stack holds.
     */
    public record Assembly(int pattern, Map<String, Integer> counts) {}

    /**
     * The roles no pattern lays -- a tip, a binding: they are put on, not laid -- so each is offered
     * with and without. In the order of {@link #order}.
     */
    public List<String> extras() {
        java.util.Set<String> laid = new java.util.HashSet<>();
        for (int i = 0; i < patterns.size(); i++)
            laid.addAll(letters(i).keySet());
        return order().stream().filter(k -> !laid.contains(k) && !roles.get(k).after()).toList();
    }

    /** The letters assembly places, in order: {@link #order} without the {@code after} roles. */
    public List<String> placed() {
        return order().stream().filter(k -> !roles.get(k).after()).toList();
    }

    /** The letter of the role a minigame adds to a finished design, or null. */
    public String afterRole() {
        return order().stream().filter(k -> roles.get(k).after()).findFirst().orElse(null);
    }

    /**
     * The ways to make this type before any {@link #extras} are added, one per pattern: how many
     * items each role has. A shaped part is one item however many cells of the pattern it spans (the
     * crossbow's prod); raw stock is as many as the stack holds. A pattern is how many of each role
     * there are, never where they sit.
     */
    public List<Map<String, Integer>> forms() {
        return FORMS.computeIfAbsent(this, t -> t.makeForms());
    }

    /** Forms by type instance, by identity (a record's hash walks every field); a datapack reload leaves the old entries behind, a few kilobytes each. */
    private static final Map<ModularType, List<Map<String, Integer>>> FORMS =
            java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());
    private static final Map<ModularType, List<Map<String, Integer>>> BASES =
            java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    /**
     * One entry per pattern, with a ranged role at the least it takes (left out when that is none): the
     * sheet draws these and keeps each ranged role's size beside them, so a part with a count is one part,
     * not a form for every size. {@link #forms} is the same list with every size written out, for the
     * Tool Table's matching.
     */
    public List<Map<String, Integer>> baseForms() {
        return BASES.computeIfAbsent(this, t -> {
            List<Map<String, Integer>> out = new ArrayList<>();
            for (int i = 0; i < t.patterns.size(); i++) {
                Map<String, Integer> counts = t.letters(i);
                counts.replaceAll((k, n) -> t.roles.get(k) != null && (t.roles.get(k).part().isPresent() || t.roles.get(k).striker()) ? 1 : n);
                t.ranges.forEach((k, r) -> {
                    if (counts.containsKey(k) && r.get(0) == 0)
                        counts.remove(k);
                    else if (counts.containsKey(k))
                        counts.put(k, r.get(0));
                });
                out.add(counts);
            }
            return out;
        });
    }

    /** Whether the role is raw stock whose size the player chooses. */
    public boolean ranged(String role) {
        return ranges.containsKey(role);
    }

    /** The required roles {@code held} lacks, in the type's order. */
    public List<String> missing(java.util.Collection<String> held) {
        return required.stream().filter(r -> !held.contains(r)).toList();
    }

    /** The parts the sheet can add or take off: the {@link #extras}, and each ranged role that may be none. */
    public List<String> optionals() {
        List<String> extras = extras();
        return order().stream().filter(k -> !roles.get(k).component() && (extras.contains(k) || (ranges.containsKey(k) && ranges.get(k).get(0) == 0))).toList();
    }

    private List<Map<String, Integer>> makeForms() {
        List<Map<String, Integer>> out = new ArrayList<>();
        for (int i = 0; i < patterns.size(); i++) {
            Map<String, Integer> counts = letters(i);
            counts.replaceAll((k, n) -> roles.get(k) != null && (roles.get(k).part().isPresent() || roles.get(k).striker()) ? 1 : n);
            sized(counts, counts.keySet().stream().filter(ranges::containsKey).toList(), 0, out);
        }
        return out;
    }

    /** {@code base} once for every combination of sizes the ranged roles {@code ranged} can take, from index {@code k}. */
    private void sized(Map<String, Integer> base, List<String> ranged, int k, List<Map<String, Integer>> out) {
        if (k == ranged.size()) {
            out.add(base);
            return;
        }
        List<Integer> range = ranges.get(ranged.get(k));
        for (int n = range.get(0); n <= range.get(1); n++) {
            Map<String, Integer> copy = new LinkedHashMap<>(base);
            if (n == 0)
                copy.remove(ranged.get(k));
            else
                copy.put(ranged.get(k), n);
            sized(copy, ranged, k + 1, out);
        }
    }

    /**
     * The role-to-count maps the Tool Table makes this type from that have exactly {@code roles} roles: each form
     * with every way of choosing the {@link #extras} that bring it to that size, one item of each. Built on demand
     * for one size, never all together: a type with many optional parts (a gun's fittings) has two to the power of
     * its extras' worth of combinations.
     */
    public List<Assembly> assemblies(int roles) {
        List<Assembly> out = new ArrayList<>();
        List<Map<String, Integer>> forms = forms();
        for (int i = 0; i < forms.size(); i++)
            withExtras(i, forms.get(i), roles - forms.get(i).size(), out);
        return out;
    }

    /** The assemblies with at most {@code maxExtras} optional parts on, none up to that many. */
    public List<Assembly> assembliesUpTo(int maxExtras) {
        List<Assembly> out = new ArrayList<>();
        List<Map<String, Integer>> forms = forms();
        for (int i = 0; i < forms.size(); i++)
            for (int k = 0; k <= maxExtras; k++)
                withExtras(i, forms.get(i), k, out);
        return out;
    }

    /** Every way of putting exactly {@code k} of the extras on {@code form}. */
    private void withExtras(int pattern, Map<String, Integer> form, int k, List<Assembly> out) {
        List<String> extras = extras();
        if (k < 0 || k > extras.size())
            return;
        choose(extras, k, 0, new ArrayList<>(), chosen -> {
            Map<String, Integer> counts = new LinkedHashMap<>(form);
            chosen.forEach(r -> counts.put(r, roles.get(r).bulk()));
            out.add(new Assembly(pattern, counts));
        });
    }

    private static void choose(List<String> from, int k, int at, List<String> chosen, java.util.function.Consumer<List<String>> done) {
        if (chosen.size() == k) {
            done.accept(chosen);
            return;
        }
        for (int i = at; i <= from.size() - (k - chosen.size()); i++) {
            chosen.add(from.get(i));
            choose(from, k, i + 1, chosen, done);
            chosen.remove(chosen.size() - 1);
        }
    }

    /** The role letters by sprite layer, then letter: the same on both sides of the wire. */
    public List<String> order() {
        List<String> out = new ArrayList<>(roles.keySet());
        out.sort(java.util.Comparator.<String>comparingInt(k -> roles.get(k).layer()).thenComparing(k -> k));
        return out;
    }
}
