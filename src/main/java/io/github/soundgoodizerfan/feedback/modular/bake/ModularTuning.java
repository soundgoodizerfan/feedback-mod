// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import io.github.soundgoodizerfan.feedback.core.FTuning;


import io.github.soundgoodizerfan.feedback.core.unit.XPu;
import net.minecraft.core.Holder;
import net.minecraft.world.level.gameevent.GameEvent;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.Qu;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;

/**
 * Every constant the modular bake and its wear read.
 * Kept beside the bake rather than in {@code FTuning} so the figure and the reason it is that
 * figure sit together. All are placeholders, calibrated so that the canonical
 * vanilla designs come out near vanilla: an iron pickaxe digs near 6 and lasts near 250, a
 * diamond one near 8 and 1560. Nothing here is per material; a material's own figures do the
 * rest.
 */
public final class ModularTuning {

    private ModularTuning() {
    }

    // --- swing: how a wielder moves what they hold -------------------------------------------

    /** Swings per second at an inertia of one kg m^2. Set so a steel sword swings about 1.5 a second. */
    public static final float SWING_K = 1.58f;
    /**
     * Swing rate falls with the inertia to this power. The blow's impact goes as {@code mass * inertia^(-2 * exponent)}, so at 0.5 mass cancels out of impact
     * entirely and a heavier head only swung slower; at 0.3 a heavier head hits harder (impact rises as about mass^0.4) while a light, near-hand blade is
     * still clearly quicker than a heavy head. {@code scripts/check_gear_invariants.py} holds both.
     */
    public static final float SWING_EXPONENT = 0.25f;
    /** Each step of forging flaw takes this share of the edge's toughness. */
    public static final float FLAW_TOUGHNESS_LOSS = 0.15f;

    /** Each step of forging flaw takes this share of the edge's durability: a ruined part (three) starts at half. */
    public static final float FLAW_DURABILITY_LOSS = 1f / 6f;

    /** A thin section bites as the square root of its thinness: a thick one is the reverse. */
    public static final float SECTION_BITE_EXPONENT = 0.5f;

    /** A head-heavy tool is tiring to hold out, which slows it as if it were this much heavier per kg m of moment. */
    public static final float BALANCE_K = 0.3f;
    public static final float SWING_MIN = 0.4f;
    public static final float SWING_MAX = 4f;
    /** Share of a handle's mass that rides with the head in a blow. */
    public static final float ROD_STRIKE_SHARE = 0.3f;

    // --- what a blow does ---------------------------------------------------------------------

    /** Damage per unit of blow ({@code bite x sqrt(impact)}): a steel sword lands about 5.9, a diamond-tipped steel one about 6.7; the figures are held by {@code scripts/check_gear_invariants.py}, not by comment. */
    public static final float DAMAGE_K = 1.8f;
    /*
     * The fits of a pointed head (combat/hit/Strike), placeholders. Stab: the point (the section under which it is fully a
     * point, width cm times thickness mm), times lightness (the head mass that halves it), times the haft behind it (the share
     * with none, and the haft in metres that gives the rest), times shortness (the edge in cm that halves it). Swing: the share
     * of edge (the cm that gives half) times mass out front (the share at no balance), scaled.
     */
    public static final float STAB_SECTION = 15f, STAB_HEAD_MU = 1.5f, STAB_HAFT_FLOOR = 0.35f, STAB_HAFT_FULL = 1.05f,
            STAB_EDGE_CM = 60f, SWING_EDGE_CM = 30f, SWING_BALANCE_FLOOR = 0.5f, SWING_SCALE = 0.75f;
    /**
     * The other styles' fits (combat/hit/Strike), placeholders. Smash and pierce and chop: the head mass (Mu) that halves the fit.
     * Sweep: the bonus reach (blocks) that gives its whole reach half. Chop: the edge (cm) that halves the fit.
     */
    public static final float SMASH_FIT_HALF_MU = 1f, SWEEP_FIT_FULL_REACH = 1f, CHOP_EDGE_CM = 10f;
    /*
     * Hammer heads (modular/combat/Hammer), placeholders. A smash and a slam are scaled by the head's mass over the
     * reference, capped; each costs stamina by that scale. A slam's ring is the radius times the scale's root, nothing
     * under the minimum; it stretches the next swing and wears the tool.
     */
    public static final float SMASH_REFERENCE_MU = 18f, SMASH_MAX = 1.5f, SMASH_STAMINA = 30f;
    public static final float SLAM_RADIUS = 4f, SLAM_MIN_RADIUS = 1f, SLAM_STAMINA = 30f, SLAM_RECOVERY = 1f, SLAM_WEAR = 3f;
    /** Ticks of slow per Work of a hammer blow's impact, and the most it holds. */
    public static final float STAGGER_TICKS_PER_WORK = 2f;
    public static final int STAGGER_CAP_TICKS = 60;
    /** A face this small (cm2) pierces the full share, one this big none; the dent it leaves, seconds; a face with no size axis. */
    public static final float PIERCE_SHARE = 0.5f, PIERCE_FACE_FULL = 50f, PIERCE_FACE_NONE = 150f, FACE_DEFAULT_CM = 10f;
    public static final int PIERCE_DENT_SECONDS = 4;
    /*
     * The thrust (modular/combat/BladeCharge): a point-blank stab with a weapon of the reference reach or more loses this
     * share; a charge's damage is its stab fit over the reference, bounded.
     */
    public static final float CLOSE_PENALTY = 0.8f, CLOSE_REFERENCE_REACH = 0.6f;
    public static final float CHARGE_REFERENCE_FIT = 0.45f, CHARGE_FIT_MIN = 0.25f, CHARGE_FIT_MAX = 1.3f;
    /*
     * Bench work (placeholders): a blade is a knife in full to the first length (cm) and not at all past the second, a
     * long haft taking up to this share of it from the haft length (m) where it starts to the one where it stops; a hammer
     * works in full to the first head mass (Mu) and not at all past the second.
     */
    public static final float KNIFE_FULL_CM = 25f, KNIFE_NONE_CM = 60f, KNIFE_HAFT_FROM = 0.35f, KNIFE_HAFT_TO = 1.05f, KNIFE_HAFT_LOSS = 0.5f;
    public static final float BENCH_HAMMER_FULL_MU = 3f, BENCH_HAMMER_NONE_MU = 12f;
    /** The hand a head's art reads as: a plain blade this short is a socketed point, a plain hammer head this small draws small (cm; with the axes' defaults). */
    public static final float BLADE_ART_POINT = 35f, BLADE_ART_LENGTH = 90f, HAMMER_ART_SMALL = 10.5f, HAMMER_ART_SIZE = 14f;
    /** Cm of any head's length, edge or size to one texel step of its sprite, at the size a held tool is drawn: the one scale every head shows its measures at. */
    public static final float ART_STEP_CM = 7.5f;
    /**
     * How a blade's measures show: the length (cm) its cuts are drawn at, the rows of texels its face loses at the narrowest and gains at the
     * widest, and how deep (texels) it is at the thinnest and thickest (1 at the default) in what grain.
     */
    public static final float BLADE_ART_DRAWN = 67.5f, BLADE_DEPTH_THIN = 0.5f, BLADE_DEPTH_THICK = 2f, BLADE_DEPTH_GRAIN = 0.25f;
    public static final int BLADE_ROWS_NARROW = 2, BLADE_ROWS_WIDE = 3;
    /** A plain sickle head longer than this (cm; the top of its "normal" edge_length band) draws as a scythe, and the scythe art's edge steps count from here. */
    public static final float SICKLE_ART_SCYTHE = 31.25f;
    /** Shears draw short up to the first blade length (cm), long past the second and longest past the third: the length axis's own bands, the long one in two. */
    public static final float SHEARS_ART_SHORT = 8f, SHEARS_ART_LONG = 14f, SHEARS_ART_LONGEST = 19f;
    /** The hand hammer's head: its size and edge length, cm. */
    public static final float HAND_HEAD_SIZE = 8f, HAND_HEAD_LENGTH = 5f;
    /** A converted trident's blade (cm long, cm wide) and tines, its haft's sticks and its pommel's weight: slim, so it balances for the hand and throws. */
    public static final float TRIDENT_LENGTH = 16f, TRIDENT_WIDTH = 2.5f, TRIDENT_TINES = 3f, TRIDENT_WEIGHT = 3f;
    /** The bounds a face's own litres scale its wear by. */
    public static final float WEAR_VOLUME_MIN = 0.1f, WEAR_VOLUME_MAX = 2f;
    /** Blocks about a body the utility knife finds a hook's grip on it within. */
    public static final float CORD_REACH = 1.5f;
    /** The share of damage a blow delivered the way the build cannot do at all keeps. */
    public static final float STRIKE_FLOOR = 0.5f;

    /**
     * How much a grip over its limit ({@code Wielding.strain}) lowers style {@code id}'s fit: fit over {@code 1 + weight * strain}.
     * A wide arc levers the head furthest from the hand, a thrust the least.
     */
    public static float strainWeight(String id) {
        return switch (id) {
            case "sweep", "smash" -> 1f;
            case "chop" -> 0.75f;
            case "thrust" -> 0.25f;
            default -> 0.5f; // slash, hook, pierce, strike
        };
    }
    /** Placeholder [OPEN]. The baked damage a digging head's tool needs before it counts as a weapon the stance wheel governs (a war pick, a scythe; a hoe or a stripped shovel does not). */
    public static final float STANCE_DAMAGE_MIN = 3f;
    /** Invented. What each test rig can distinguish: the Impact Pendulum's step in toughness, the Strike Post's in work and in damage. */
    public static final float PENDULUM_STEP = 5f, POST_JOULE_STEP = 0.5f, POST_DAMAGE_STEP = 0.5f;

    /** Invented. The most a thermoelectric generator's pair of legs supplies at the reference section (amps of LV), before the leg shape scales it: a trickle, not a plant. */
    public static final float THERMO_LEG_AMPS = 2f;

    /** Invented. A specimen broken on the Impact Pendulum (sneak-use) is read this share of the ordinary step: breaking it shows the true toughness a pass of the bob only brackets. */
    public static final float PENDULUM_BREAK_STEP_SHARE = 0.2f;
    /** Dig speed per unit of blow. */
    public static final float DIG_K = 2f;
    /** Durability per (edge competence x litre of wearing edge). */
    public static final float DURABILITY_K = 96f;
    /** Bite is a log of the edge's competence, {@code sqrt(hardness x strength)}. */
    public static final float BITE_BASE = 0.35f;
    public static final float BITE_SLOPE = 0.22f;
    public static final float BITE_MIN = 0.3f;
    public static final float BITE_MAX = 1.7f;

    // --- tips and studs: a hard piece set in a tough body ------------------------------------

    /** Share of a tipped zone's toughness and wear that is the tip's; the rest is the body it is set in. */
    public static final float TIP_SHARE = 0.3f;
    /** A knife blade's reference lengths in cm (boning, chef, slicer) and the cut feel each gives: pull toward the grain and slide on fat. */
    public static final float[] KNIFE_LENGTH_CM = {12f, 20f, 30f}, KNIFE_GRAIN = {1.3f, 1f, 0.4f}, KNIFE_SLIDE = {0.2f, 1f, 1.6f};
    /** Ticks with the dough left alone (after the least samples) before the knead finishes itself. */
    public static final int KNEAD_IDLE_TICKS = 100;
    /** The blade metal's hardness (copper, bronze, steel, obsidian) and what it does to the cut: a soft blade drags in the grain and skids on fat, a hard one holds its edge. Multiplies the length's figures. */
    public static final float[] KNIFE_HARDNESS = {4f, 10f, 15f, 60f}, KNIFE_HARDNESS_GRAIN = {1.4f, 1f, 0.85f, 0.6f}, KNIFE_HARDNESS_SLIDE = {1.3f, 1f, 0.9f, 0.7f};
    /** The sliding friction a bearing's balls are read against (a bearing's drag scales by its balls' friction over this). */
    public static final float BEARING_REF_FRICTION = 0.4f;
    /** A tip thinner than the first draws as a needle, thicker than the second as a cap (the hafted sprites). */
    public static final float TIP_ART_NEEDLE_BELOW = 0.9f, TIP_ART_CAPPED_ABOVE = 1.15f;
    /** A flywheel disc's rim-mass axis (0 spoked, 1 solid, 2 rimmed) and the mass and rim strength it gives, read between these points. */
    public static final float[] FLYWHEEL_RIM_MASS_AT = {0f, 1f, 2f}, FLYWHEEL_MASS = {0.6f, 1f, 1.3f}, FLYWHEEL_RIM = {0.8f, 1f, 0.9f};
    /** What each unit of a shield rim's width beyond the first adds to the shield's capacity multiple (1.15 banded, 1.3 flanged). */
    public static final float RIM_CAPACITY_PER_WIDTH = 0.15f;
    /** The loss a servo's motor short of full rating adds. */
    public static final float SUIT_LOSS_PER_GRADE_SHORT = 0.3f;
    /** What each wrap beyond the first adds to a binding's joint multiple (1.3 at two wraps, 1.6 at three). */
    public static final float BINDING_JOINT_PER_WRAP = 0.3f;
    /** Share of its own strength a guard adds to a swung head's joint. */
    public static final float GUARD_JOINT_SHARE = 0.3f;
    /** Most life a binding adds to a hafted tool, approached as its holding strength grows. */
    public static final float BINDING_DURABILITY = 0.2f;
    /** Share of a crossbow's life its prod's metal decides; the lock's decides the rest. */
    public static final float PROD_DURABILITY_SHARE = 0.5f;
    /** Most life a frame adds to a bed, approached as its strength grows. */
    public static final float BED_FRAME_LIFE = 0.5f;
    /** A pommel's weight axis moves the part's centre of mass this many metres per unit beyond the default (a ball -0.03, a counterweight -0.07 of old). */
    public static final float AXIS_WEIGHT_CENTRE_PER_UNIT = -0.035f;
    /** A pack shell's reference sizes in cells (pouch, standard, pack) and the store slots and mounting points each gives. */
    public static final float[] PACK_REF_CELLS = {1f, 3f, 9f}, PACK_REF_SLOTS = {9f, 18f, 27f}, PACK_REF_POINTS = {1f, 2f, 4f};
    /** A dynamotor frame's reference sizes in cells of stock (small, medium, large) and what each gives: torque ceiling, thermal mass, wall area. */
    public static final float[] FRAME_CELLS = {2f, 4f, 8f},
            FRAME_SU = {FTuning.FRAME_SU_SMALL, FTuning.FRAME_SU_MEDIUM, FTuning.FRAME_SU_LARGE},
            FRAME_MASS = {FTuning.FRAME_MASS_SMALL.workPerTu(), FTuning.FRAME_MASS_MEDIUM.workPerTu(), FTuning.FRAME_MASS_LARGE.workPerTu()},
            FRAME_AREA = {ModularTuning.FRAME_AREA_SMALL, ModularTuning.FRAME_AREA_MEDIUM, ModularTuning.FRAME_AREA_LARGE}; // float literals: inlined, safe before their declaration
    /**
     * Placeholder. A winding's reference sizes in cells of wire (coarse, fine, dense, heavy dense), the band each puts on a line and the
     * RPM each is built for (a steam engine's 16 for the two light ones, a gas turbine's 240 for the two heavy). Nothing is rated Trunk.
     */
    public static final float[] WINDING_CELLS = {1f, 2f, 4f, 8f}, WINDING_RATED_RPM = {16f, 16f, 240f, 240f};
    public static final io.github.soundgoodizerfan.feedback.core.unit.VoltageBand[] WINDING_BAND = {
            io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.LV, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV,
            io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.UHV, io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.EHV};
    /** An engine head's torque at the lowest compression, and what each step of compression adds (0.95 low, 1.08 high). */
    public static final float ENGINE_HEAD_TORQUE_LOW = 0.95f, ENGINE_HEAD_TORQUE_PER_COMPRESSION = 0.065f;
    /** A propeller hub weighs this much more per blade beyond the reference count. */
    public static final float PROP_HUB_MASS_PER_BLADE = 0.2f, PROP_HUB_MASS_REF_BLADES = 3f;
    /** Share of an inlaid edge slot's hardness that the edge zone takes on (a katana's hard edge on a soft spine: it bites like the edge, rests on the body's strength). */
    public static final float EDGE_SLOT_HARDNESS_SHARE = 0.8f;
    /** Light a scope's lens loses when its material states no reflectivity. */
    public static final float LENS_DEFAULT_LOSS = 0.1f;
    /** Share of a piece of plate each set stud covers, and the most they cover. */
    public static final float STUD_SHARE = 0.1f;
    public static final float STUD_MAX = 0.5f;
    // --- addons that carry a trait of their own ---------------------------------------------------

    /** Placeholders [OPEN]. A spring's stored blow damage and its throw-speed gain per litre of spring times the stock's yield strength (iron 5): 0.1 L of iron stores 6 and throws 1.6 times as fast. */
    public static final float SPRING_STORED_PER_LS = 12f, SPRING_THROW_PER_LS = 1.2f;
    /** Placeholder [OPEN]. How far a cocked spring's release lunges a blade's wielder forward, in blocks per tick of speed. */
    public static final float SPRING_LUNGE = 0.6f;
    /** Ticks a spring-thrown weapon needs to be held before it goes, and to reach full effort. */
    public static final float SPRING_MIN_CHARGE_TICKS = 2f, SPRING_FULL_CHARGE_TICKS = 4f;
    /** Placeholder [OPEN]. Heat a cooling addon sheds, Work per tick per Tu, per litre of it times its material's conductivity. */
    public static final float COOLING_SHED_PER_LS = 120f;
    /** Placeholder [OPEN]. Litres of magazine that hold one bolt (a repeater's load is the magazine's volume over this). */
    public static final float MAGAZINE_LITRES_PER_BOLT = 0.04f;
    // --- the spring gun ({@link LauncherSpec}) ---------------------------------------------------

    /** Placeholder [OPEN]. Work a spring stores per litre of spring times its stock's yield strength (wrought iron 8: two 0.05 L wires store 120 J). */
    public static final float AIR_JOULES_PER_LS = 150f;
    /** Placeholder [OPEN]. Work per litre of receiver times its yield strength that the mount holds before the spring takes a set. */
    public static final float AIR_RATING_PER_LS = 150f;
    /** Placeholder [OPEN]. Work of spring a wielder of strength 1 cocks per tick: the cocking time is the stored energy over this. */
    public static final float AIR_COCK_J_PER_TICK = 5f;
    public static final float AIR_COCK_MIN_TICKS = 12f, AIR_COCK_MAX_TICKS = 200f;
    /** Placeholder [OPEN]. The share of its energy that the push can give the piston and pellet at best, before the barrel and bore take theirs. */
    public static final float AIR_ENVELOPE = 0.8f;
    /** Placeholder [OPEN]. A barrel this long (m) keeps half the push; a bore this wide (mm) wastes half of what reaches it. */
    public static final float AIR_LENGTH_HALF = 0.15f, AIR_BORE_HALF = 8f;
    /** Placeholder [OPEN]. The share of the piston's mass that moves with the pellet at the muzzle. */
    public static final float AIR_PISTON_SHARE = 0.3f;
    /** Placeholder [OPEN]. A pellet is a plug of its length in bores of the bore: its volume is this times the bore's disc area times the bore. */
    public static final float AIR_PELLET_LENGTHS = 1.5f;
    /** Placeholder [OPEN]. The share of a pellet's work that becomes damage (above 1: a pellet's own work is far too small to hurt at the shared rate, so its spring work wants raising and this lowering), and the fastest one leaves, in blocks per tick (a vanilla bow's arrow: 3). */
    public static final float AIR_DAMAGE_EFFICIENCY = 5f, AIR_SPEED_MAX = 4.5f, AIR_BOW_ARROW_SPEED = 3f;
    /** Placeholder [OPEN]. The reference pellet metal's density (iron, kg per litre) the baked velocity figure reads. */
    public static final float AIR_REF_DENSITY = 7.87f;
    /** Placeholder [OPEN]. Launcher seats other than the spring: work stored per litre-strength, the share of a reservoir's store one valve opening spends, a hand-pump stroke's share of full pressure, the pressure past which the walls weep and burst, a solenoid's efficiency from stored Eu to push, a steam seat's reference boiler Tu, the water share a shot boils off, and the Tu a shot cools the boiler by. */
    public static final float SEAT_RES_J_PER_LS = 150f, SEAT_RES_SPEND = 0.35f, SEAT_RES_PUMP = 0.12f, SEAT_RES_WEEP = 1f, SEAT_RES_BURST = 1.25f,
            SEAT_SOL_J_PER_LS = 120f, SEAT_SOL_EFF = 0.6f, SEAT_STEAM_J_PER_LS = 130f, SEAT_STEAM_REF_TU = 180f, SEAT_STEAM_WATER_PER_SHOT = 0.25f,
            SEAT_STEAM_COOL_TU = 25f, SEAT_BURST_HURT = 6f;
    /** Placeholder [OPEN]. The shot's inaccuracy at a barrel as long as {@link #AIR_LENGTH_HALF}; a longer barrel shoots truer. */
    public static final float AIR_SPREAD = 1.5f;
    /** Placeholder [OPEN]. Ticks between a shot and the next click, and the loudness of the release against a bow's. */
    public static final int AIR_SHOT_COOLDOWN = 6;
    public static final float AIR_VOLUME = 0.25f;

    // --- the pulse gun (ElectricGunSpec); every figure a placeholder [OPEN] -------------------------------

    /** Work a seat of ampacity 1 (copper) can expel in one pulse at most: the ceiling the three power tiers are fractions of. */
    public static final float EGUN_SEAT_CEIL_WORK = 400f;
    /** The share of that ceiling Light, Standard and Heavy take. */
    public static final float[] EGUN_TIER_FRACTION = {0.4f, 0.7f, 1.0f};
    /** Share of a pulse a barrel of ampacity 1 takes out of it (and turns to heat), and the most any barrel takes. */
    public static final float EGUN_BARREL_LOSS_PER_AMPACITY = 0.3f, EGUN_BARREL_LOSS_MAX = 0.8f;
    /** Extra heat per shot a conductive barrel leaves, per unit of the share it takes out of the pulse. */
    public static final float EGUN_BARREL_HEAT_PER_LOSS = 2f;
    /** How far the bore's width moves a pulse's damage (and its cone) across the bore axis's range: narrow is below 1, wide above. */
    public static final float EGUN_BORE_SPAN = 0.4f;
    /** Damage a work of pulse does, and the work one Eu of a cell's charge is worth. */
    /** The mass a pulse's recoil is read as having, Mu: a pulse of energy E kicks as a bullet this heavy would at E ({@code sqrt(2 E m)}, the powder gun's rule). A lead pistol round's. */
    public static final float EGUN_PULSE_MU = 0.0097f;
    /** The share of a pulse's work that becomes damage (a point is {@code ParryTuning.WORK_PER_DAMAGE}); and the work one Eu of a cell's charge is worth. */
    public static final float EGUN_DAMAGE_EFFICIENCY = 0.3f, EGUN_WORK_PER_EU = 0.5f;
    public static final float EGUN_DAMAGE_PER_WORK = EGUN_DAMAGE_EFFICIENCY / io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.WORK_PER_DAMAGE;
    /** The cell voltage a seat's refill rate is measured against, and the one the Blueprint Table assumes. */
    public static final io.github.soundgoodizerfan.feedback.core.unit.VoltageBand EGUN_REF_BAND = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV;
    /** Cutoff range in blocks: a base, and per metre of barrel; each power tier above Light adds this share. */
    public static final float EGUN_RANGE_BASE = 30f, EGUN_RANGE_PER_M = 100f, EGUN_RANGE_PER_TIER = 0.15f;
    /** Mobs a pulse goes through beyond the first, per power tier step (Light 1, Standard 2, Heavy 3 is {@code tier * this}). */
    public static final int EGUN_PIERCE_PER_TIER = 1;
    /** Degrees of cone a pulse has before a stock, a bore or a scope change it. */
    public static final float EGUN_SPREAD_BASE_DEG = 0.5f;

    /** Cylinder: chambers, and the refill in chambers a second at copper, two cells, the reference volts and a Standard pulse. */
    public static final int EGUN_CHAMBERS = 6;
    public static final float EGUN_CYL_REFILL_PER_S = 0.6f;
    /** Capacitor bank: seconds to recharge at Light, Standard and Heavy with a two-cell battery (more cells take longer); the shot is this many times a tier's pulse; each dielectric band adds this share to what it holds. */
    public static final float[] EGUN_BANK_RECHARGE_S = {8f, 12f, 16f};
    public static final float EGUN_CORE_MULT = 3f, EGUN_CORE_RANGE = 0.35f, EGUN_CORE_SPEED = 1.6f, EGUN_CORE_VENT_KEEP = 0.25f, EGUN_CORE_PARRY_RANGE = 3.5f,
            EGUN_CORE_PELLET_MU = 0.02f, EGUN_BANK_PER_LEVEL = 0.1f, EGUN_BANK_DIELECTRIC_STEP = 0.15f;
    /** Burst bank: ticks between the three shots of a burst. */
    public static final int EGUN_BURST_GAP_TICKS = 2;
    /** Flywheel: ticks of a held trigger to full spin (at the reference density), ticks to spin down, and the spin the first shot waits for. */
    public static final int EGUN_FLY_UP_TICKS = 20, EGUN_FLY_DECAY_TICKS = 30;
    public static final float EGUN_FLY_FIRST_SPIN = 0.6f;
    /** Flywheel: the density a wheel spins up at the reference rate; denser stores more and spins up slower. */
    public static final float EGUN_FLY_REF_DENSITY = 7.87f;
    /** Recoil dynamo: the share of a pulse's energy returned to the cells. */
    public static final float EGUN_DYNAMO_RETURN = 0.10f;

    /** Ticks between shots: a cylinder's floor, a flux cycler, dynamo or tether, a flywheel at full spin, a capacitor bank. */
    public static final int EGUN_COOLDOWN = 8, EGUN_FLUX_CYCLE = 4, EGUN_FLY_CYCLE = 3, EGUN_BANK_CYCLE = 10, EGUN_CORE_CYCLE = 10;

    /** Heat a Standard pulse leaves, falls by this share each second; the fraction of normal rate a throttle never goes below. */
    /** The barrel temperature (Tu) an electric gun's heat reads 1: its limit, where a governor acts and an ungoverned shot burns. */
    public static final float EGUN_LIMIT_TU = 200f;
    /** Tu one ordinary pulse of a standard tier puts in the barrel, and one pump of the pump charge: set by the shot and the barrel's conductor, never by what the barrel can take. */
    public static final float EGUN_HEAT_PER_SHOT = 14f, EGUN_THROTTLE_FLOOR = 0.4f;
    /** Damage to the wielder from a shot fired at the heat limit, and from a shock. */
    /** Bore wear (share of condition) a misuse books: a dry fire, a spring set (plus per share of the way to the snap), a snap, a cell over the band (per band over), an overheated shot. */
    public static final float GUN_WEAR_DRY_FIRE = 0.01f, GUN_WEAR_SPRING_SET = 0.02f, GUN_WEAR_SPRING_SET_SPAN = 0.05f, GUN_WEAR_SPRING_SNAP = 0.15f,
            GUN_WEAR_OVER_BAND = 0.02f, GUN_WEAR_OVERHEAT = 0.03f;
    public static final float EGUN_OVERHEAT_BURN = 2f, EGUN_SHOCK = 2f, EGUN_SHOCK_PER_EXCESS = 4f;
    /** Forced vent: lockout ticks at the limit exactly and when run a whole shot's heat over; the heat left after the vent. */
    public static final int EGUN_VENT_LOCK_MIN_TICKS = 30, EGUN_VENT_LOCK_MAX_TICKS = 80;
    public static final float EGUN_VENT_RESET_HEAT = 0.3f;
    /** Dead-man cutoff: the heat the barrel must cool below before fire resumes. */
    public static final float EGUN_CUTOFF_RESUME = 0.6f;
    /** Steam cloud: lifetime in ticks, ticks a body must stay in it before it scalds, the damage of a scald, and the cloud's half-width in blocks. */
    public static final int EGUN_STEAM_TICKS = 60, EGUN_STEAM_SCALD_TICKS = 20;
    public static final float EGUN_STEAM_DAMAGE = 3f, EGUN_STEAM_RADIUS = 1.2f;

    /** Hold charge: ticks to full, the extra power and the extra mobs pierced at full. */
    public static final int EGUN_HOLD_MAX_TICKS = 10, EGUN_HOLD_PIERCE = 2;
    public static final float EGUN_HOLD_POWER = 0.5f;
    /** Pump charge: pumps to arm the blast, the extra power, heat, spread and (with a splitter) beams of each, and the blast's reach and damage to others and to the wielder. */
    /** The housing's share of the governor's reading even in a poor conductor; a spring's floor and the reference yield (steel) for hold power; how far a flexing lever wanders the release; a non-magnetic zoom core's share of the field. */
    public static final float EGUN_HOUSING_FLOOR = 0.6f, EGUN_HOLD_SPRING_FLOOR = 0.4f, EGUN_HOLD_SPRING_REF = 0.65f,
            EGUN_LEVER_FLEX_SPREAD = 0.3f, EGUN_ZOOM_NONMAGNETIC_CORE = 0.6f, EGUN_PUMP_LEVER_WEAR = 0.04f;
    public static final int EGUN_PUMP_MAX = 3;
    /** Ticks from the pump key to its click: the forend's throw (client {@code GunMotion.jerk}, 0.55 of the stroke) lands about then. */
    public static final int EGUN_PUMP_SOUND_TICKS = 4;
    public static final float EGUN_PUMP_POWER = 0.25f, EGUN_PUMP_HEAT = 18f, EGUN_PUMP_SPREAD = 0.5f, EGUN_PUMP_BEAMS = 0.6f,
            EGUN_PUMP_BLAST_RADIUS = 4f, EGUN_PUMP_BLAST_MULT = 1.5f, EGUN_PUMP_BLAST_SELF_CAP = 0.75f;
    /** Beam splitter: the energy of all the beams together against one pulse, and the cone's degrees per beam. */
    public static final float EGUN_SPLIT_TOTAL = 1.5f, EGUN_SPLIT_DEG_PER_BEAM = 1.2f;
    /** Arc fork: the reach of an arc from one target to the next, and the share of the pulse an arc carries. */
    public static final float EGUN_FORK_RANGE = 6f, EGUN_FORK_SHARE = 0.6f;
    /** A wet wielder's arc fork reaches this far for everything wet, with this share of the pulse. */
    public static final float EGUN_WET_FORK_RANGE = 8f, EGUN_WET_FORK_SHARE = 0.5f;
    /** Shock: the extra share of the hit a wet or metal-armoured target takes, and the ticks of stagger per work. */
    public static final float EGUN_SHOCK_BONUS = 0.5f, EGUN_STAGGER_TICKS_PER_WORK = 0.05f;
    /** Scope zoom charge: ticks of aiming to full, the extra cutoff range and the share the cone closes at full. */
    public static final int EGUN_ZOOM_TICKS = 40;
    public static final float EGUN_ZOOM_RANGE = 0.5f, EGUN_ZOOM_TIGHT = 0.5f;
    /** Zoom coil: the winding ampacity at which its field is half built, and the bounds on the multiple of range and tightening it gives (copper 1). */
    public static final float EGUN_ZOOM_AMP_HALF = 0.3f, EGUN_ZOOM_GAIN_MIN = 0.5f, EGUN_ZOOM_GAIN_MAX = 1.25f;
    /** Governor element: the thermal conductance at which it reads half the barrel's heat, and the least it reads. */
    public static final float EGUN_SENSE_HALF_K = 0.003f, EGUN_SENSE_MIN = 0.5f;
    /** A cylinder pulse redirected by a coin hits this many times as hard. */
    public static final float EGUN_COIN_CYLINDER = 1.5f;
    /**
     * Surge shunt: ticks of window with a contact metal that holds {@link #EGUN_SHUNT_REF_TU} (copper), the bounds on that multiple, the rate of fire
     * and the power inside the window, and the heat (a share of the limit) the barrel must be back under before the shunt can close again.
     */
    public static final int EGUN_SHUNT_WINDOW_TICKS = 60;
    public static final float EGUN_SHUNT_REF_TU = 300f, EGUN_SHUNT_WINDOW_MIN = 0.4f, EGUN_SHUNT_WINDOW_MAX = 2f, EGUN_SHUNT_RATE = 2f,
            EGUN_SHUNT_POWER = 1.25f, EGUN_SHUNT_RESUME = 0.6f;
    /**
     * Coherence lens: bounces a lining of reflectivity 1 holds, the bounces a held charge adds at full, the share of a pulse below which a beam
     * is spent, the blast of a projectile the beam crosses, and the reflectivity of a lining that states none. Mixed blocks keep what
     * {@code BlockReflectivity} says.
     */
    public static final int EGUN_COHERENCE_BOUNCES = 4, EGUN_COHERENCE_HOLD_BOUNCES = 2;
    /** Eu in one reference cell: a stock battery block's (BatteryBlockEntity), for the shots-per-battery figure. */
    public static final float EGUN_REF_CELL_EU = 48000f * io.github.soundgoodizerfan.feedback.core.FTuning.BATTERY_INGOTS_PER_CELL;
    /** A laser rod: the most it cuts the beam's spread (a clear rod at the reference length) and the rod length that reaches it, mm. */
    public static final float EGUN_LASER_MAX_SPREAD_CUT = 0.7f, EGUN_LASER_ROD_REF_MM = 100f;
    public static final float EGUN_COHERENCE_FLOOR = 0.08f, EGUN_COHERENCE_BLAST = 1.2f, EGUN_COHERENCE_DEFAULT_LINING = 0.5f;
    /** Mixed blocks: the reflectivity of dark stone, dirt, wood, wool, ice, tinted glass and anything else. */
    public static final float BLOCK_REFLECT_STONE = 0.12f, BLOCK_REFLECT_DIRT = 0.03f, BLOCK_REFLECT_WOOD = 0.08f, BLOCK_REFLECT_WOOL = 0.02f,
            BLOCK_REFLECT_ICE = 0.3f, BLOCK_REFLECT_TINTED = 0.45f, BLOCK_REFLECT_OTHER = 0.1f;
    /** Malefic lens: blast radius per square root of a pulse's work and its bounds, the hit against a plain pulse's, the explosion power per block of radius, and the cap on what the wielder takes. */
    public static final float EGUN_MALEFIC_RADIUS_PER_SQRT_WORK = 0.35f, EGUN_MALEFIC_RADIUS_MIN = 1.5f, EGUN_MALEFIC_RADIUS_MAX = 6f,
            EGUN_MALEFIC_DAMAGE_MULT = 1.6f, EGUN_MALEFIC_POWER_PER_RADIUS = 0.45f, EGUN_MALEFIC_SELF_CAP = 0.75f;
    /**
     * Shock lead: blocks of line a metre of reel holds, the work a line of ampacity 1 can carry, Eu a tick drawn while the plug is in, the
     * share of the draw that reaches the body, the hurt of a line shorted through the wielder's own water, and the most ticks a charge builds.
     */
    public static final float EGUN_LEAD_PER_M = 1f, EGUN_LEAD_CAP_WORK = 90f, EGUN_LEAD_EU_PER_TICK = 6f, EGUN_LEAD_EFFICIENCY = 0.7f, EGUN_LEAD_SHORT_DAMAGE = 3f;
    public static final int EGUN_LEAD_MAX_TICKS = 100;
    /** Extra share of a shot's energy a tether lead of copper (conductivity x ampacity 1) costs; the loss is this over conductivity x ampacity, kept between the floor and the ceiling. */
    public static final float EGUN_TETHER_LOSS = 0.1f, EGUN_TETHER_LOSS_MIN = 0.03f, EGUN_TETHER_LOSS_MAX = 0.75f;
    /**
     * Thermopile: the share of a shot's energy a pair of metals returns per microvolt a kelvin of Seebeck gap at the barrel's limit, the cap on that
     * return of a heavy-tier seat (lighter tiers take a share), the Seebeck a metal with no figure of its own is estimated at per unit of electrode
     * potential, the heat capacity (Wu per Tu, a kilogram of copper) at which a sink fills in {@link #EGUN_PILE_SOAK_SHOTS} returning shots, and the
     * ticks a full sink takes to give its heat up.
     */
    public static final float EGUN_PILE_RETURN_PER_UV = 0.01f, EGUN_PILE_CAP = 0.45f, EGUN_PILE_EST_UV_PER_POTENTIAL = 40f,
            EGUN_PILE_SINK_REF = 0.4f, EGUN_PILE_SOAK_SHOTS = 8f, EGUN_PILE_SOAK_DECAY_TICKS = 400f;
    public static final float EGUN_VOLUME = 0.6f;
    /** Placeholder [OPEN]. The fewest and most a wielder's strength scales the cocking time by. */
    public static final float AIR_PULL_MIN = 0.5f, AIR_PULL_MAX = 3f;
    /** What the vanilla item of a crystal (a diamond pick) is made of when converted: this metal, the crystal set in it. */
    public static final net.minecraft.resources.ResourceLocation CRYSTAL_BODY =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "steel");
    /** Millibuckets in a cell of a shaped part: one ingot of stock. A part's size is counted in cells, its stock in volume. */
    public static final int CELL_MB = 144;
    /** The smallest stock there is: a nugget, a ninth of a cell (one Qu of metal). A part's stock is rounded up to it. */
    public static final int NUGGET_MB = 16;
    /** A raised shield slows its bearer by this share per Mu of mass above {@link #SHIELD_SLOW_FREE_MASS}, to at most {@link #SHIELD_SLOW_MAX}. */
    public static final float SHIELD_SLOW_PER_MASS = 0.016f;
    /** The mass (Mu) a raised shield can have before it slows anyone: a light buckler is carried without notice. */
    public static final float SHIELD_SLOW_FREE_MASS = 6f;
    public static final float SHIELD_SLOW_MAX = 0.35f;
    /** The learning game: parts read per specimen at most, the fewest ticks an honest reading takes, and the start levels perfect notes give. */
    public static final int NOTES_MAX_PARTS = 6;
    public static final int NOTES_MIN_READ_TICKS = 16;
    /** Readings taken of a specimen with no parts of its own (a proven machine or die): it is measured this many ways. */
    public static final int NOTES_WHOLE_ROUNDS = 3;
    /** Research: experience points a trial run spends, the fewest ticks an honest play takes, and the ink a run starts with. */
    public static final int RESEARCH_XP = 40, RESEARCH_MIN_TICKS = 60, RESEARCH_BASE_INK = 7, RESEARCH_OFFER_INK = 4, RESEARCH_REAGENT_INK = 3;
    /** The rite game: how much of a grid's murk the best offering takes away. */
    public static final float RITE_OFFER_THIN = 0.7f;
    public static final float NOTES_MAX_LEVELS = 2f;
    /** The fix-the-design game ({@code DesignFix}): distinct parts of a prototype that count, the bodges on its sheet beside one a part, and the unknown parts of a wreck. */
    public static final int DESIGN_MAX_PARTS = 8, DESIGN_BASE_BODGES = 5, DESIGN_WRECK_PARTS = 3;
    /** The rows the bodges lie in at least (one more for every three bodges), and the share of them riveted down in the strongest stock. */
    public static final int DESIGN_BASE_ROWS = 4;
    public static final float DESIGN_RIVETED_SHARE = 0.35f;
    /** The pairs of fixes there are to use: so many and so many a bodge, within the most one play sends; and the fewest ticks an honest play takes a bodge. */
    public static final int DESIGN_BASE_PAIRS = 26, DESIGN_PAIRS_PER_BODGE = 3, DESIGN_MAX_PAIRS = 60, DESIGN_MIN_BODGE_TICKS = 8;
    /** A prototype's test notes: the ticks of a running job that count as one job, and the share of its life a blast costs. */
    public static final int PROTOTYPE_JOB_TICKS = 400;
    public static final float PROTOTYPE_BLAST_WEAR = 0.1f;
    /** Ticks a pair takes to fall a row in the lightest and heaviest stock, the least it quickens to, and the pairs that take a tick off. */
    public static final float DESIGN_FALL_LIGHT = 22f, DESIGN_FALL_HEAVY = 13f;
    public static final int DESIGN_FALL_LEAST = 8, DESIGN_QUICKEN_PAIRS = 20;
    /** Ticks a landed pair can still be slid, the most brittle and the toughest stock; the density (kg/L) that is half way from light to heavy. */
    public static final float DESIGN_SLIDE_BRITTLE = 14f, DESIGN_SLIDE_TOUGH = 28f, DESIGN_HEAVY_HALF = 6f;
    /** The share of the score that is for extra groups, and what each one is worth. */
    public static final float DESIGN_CHAIN_SHARE = 0.1f, DESIGN_CHAIN_SCORE = 0.04f;
    /** Filing: strokes a file takes before it wears one point (hand tools may always wear). */
    public static final int FILE_STROKES_PER_WEAR = 5;
    /** Invented. Shavings a log's worth of sawing sheds per unit of blade thickness (the default blade is 1): 2 for a plain saw. */
    public static final float SAW_SHAVINGS_PER_KERF = 2f;
    /** The share of swarf's volume lost when it melts back at the crucible (oxide and drag-out). */
    public static final float SWARF_REMELT_LOSS = 0.10f;
    /** The share of a whole part's volume lost when it melts back at the crucible: less than filings, which have more surface. */
    public static final float PART_REMELT_LOSS = 0.05f;
    /** Studs on a converted crystal armour piece: it was eight diamonds, now four set in steel. */
    public static final int CONVERT_STUDS = 4;
    /** Share of its hardness (and wear) a plated armour plate takes from a sound coat: a skin, not a stud. */
    public static final float COAT_SURFACE_SHARE = 0.1f;
    /** Placeholder. Share of a carbon coat (diamond by CVD) a body that takes carbon fully into solution (iron) swallows; scaled by its `carbon_solubility`. */
    public static final float CVD_DISSOLVED_SHARE = 0.5f;
    /** What a coat grown burnt or mixed still does of what a sound one does. */
    public static final float COAT_FAULTY_HOLD = 0.5f;
    /** Share of a brittle coat one hit chips off per multiple of the strain its material takes; the strain of a blow is its damage. */
    public static final float COAT_CHIP_SHARE = 0.04f;
    /** Strain an armour point of damage puts on a coat (a plate's damage is a quarter of the blow). */
    public static final float COAT_ARMOUR_STRAIN = 4f;
    /** Most a whole coat that does not melt cuts the heat a shield face takes in. */
    /** Invented. The power of a suit electromagnet whose core is not magnetic. */
    public static final float NONMAGNETIC_CORE = 0.3f;
    public static final float COAT_HEAT_SHIELD = 0.5f;
    /** Chance, per block mined, that a tool used wet gives up a point to rust, times the share of water it does not resist. */
    public static final float CORRODE_CHANCE = 0.05f;
    /** A coat of a material tougher than this share of its hardness is not brittle: it never chips. */
    public static final float FRACTURE_RATIO = 0.2f;
    /** Toughness over hardness at which a piece made whole keeps 63% of its competence (see {@code ModularBake.fracture}); well above it, all. */
    public static final float FRACTURE_SCALE = 0.2f;
    /** Damage a plate holds per point of its material toughness before a single hit cracks it: gem and cast plate (toughness 3) holds 6, steel (50) 100. */
    public static final float SHATTER_HOLD_PER_TOUGHNESS = 2f;
    /** The most of a plate's whole durability one cracking hit takes, at a hit twice what the plate holds, in a fully brittle plate. */
    public static final float SHATTER_CHUNK = 0.4f;
    /** Damage a worn piece's wear amount stands for: vanilla charges a piece one point per this much damage (Player.hurtArmor). */
    public static final float ARMOUR_DAMAGE_PER_WEAR = 4f;
    /** The least share of its toughness-set clean hardness a fully brittle edge keeps: a carbide still cuts soft blocks, it just chips on hard ones. */
    public static final float BRITTLE_CHIP_FLOOR = 0.5f;

    // --- the hard gate on what an edge can dig ------------------------------------------------

    /**
     * Hardness an edge needs for the three classes of block vanilla fences with a tier tag. Read
     * against the material's own hardness (the hammer's floor), not a tier name: stone's 30 passes
     * the iron class, which is why a stone head digs gold and diamond ore and chips doing it.
     */
    public static final float STONE_CLASS_HARDNESS = 3f;
    public static final float IRON_CLASS_HARDNESS = 6f;
    public static final float DIAMOND_CLASS_HARDNESS = 40f;
    /** Toughness the iron class also asks, unless diamond-hard: stone is hard and brittle, so a bronze edge out-reaches it. */
    public static final float IRON_CLASS_TOUGHNESS = 30f;
    /** Toughness the diamond class asks of an edge that is hard but not extremely so: stone and obsidian shatter on it. A gem harder than {@link #BRITTLE_PASS_HARDNESS} holds without it. */
    public static final float DIAMOND_CLASS_TOUGHNESS = 10f;
    public static final float BRITTLE_PASS_HARDNESS = 150f;

    /**
     * The harvest class of an edge: 0 digs nothing hard, 1 stone-class blocks, 2 iron class, 3 diamond class. The one rule {@code ModularStacks.tool},
     * {@code WeaponUses} and the invariant audit all read.
     */
    public static int harvestClass(float hardness, float toughness) {
        if (hardness < STONE_CLASS_HARDNESS)
            return 0;
        if (hardness < IRON_CLASS_HARDNESS || (toughness < IRON_CLASS_TOUGHNESS && hardness < DIAMOND_CLASS_HARDNESS))
            return 1;
        if (hardness < DIAMOND_CLASS_HARDNESS || (toughness < DIAMOND_CLASS_TOUGHNESS && hardness < BRITTLE_PASS_HARDNESS))
            return 2;
        return 3;
    }

    // --- misuse -------------------------------------------------------------------------------

    /** A block's destroy time times this is the strain it puts on an edge, read against the edge's toughness. */
    public static final float CHIP_STRAIN_PER_HARDNESS = 4f;
    /** Strain this many times the toughness before an edge chips at all. */
    public static final float CHIP_SLACK = 2f;
    public static final int CHIP_MAX = 3;

    /** Durability a regrind costs: metal comes off the edge. */
    public static final int GRIND_COST = 2;

    // --- the joint ----------------------------------------------------------------------------

    /** Load a joint of strength 1 carries, in kg m (head mass times its distance from the hand). */
    public static final float JOINT_K = 1.2f;
    /** [OPEN] Metres a part of a still item hangs from its joint: the lever of its weight against the joint's strength (a stand-in; the Blueprint Table's per-link figure). */
    public static final float JOINT_STATIC_LEVER = 1f;
    public static final float WRAPPED_SHARE = 0.8f;
    public static final float PINNED_SHARE = 1.5f;

    // --- mace and shield ----------------------------------------------------------------------

    /** The most damage a shield stops outright is this plus its face's competence. */
    public static final float SHIELD_BASE_CAPACITY = 6f;

    // --- pry bar and prospector's pick ---------------------------------------------------------

    /** Edge toughness a pry bar needs per point of the fastened block's hardness: iron (80) lifts up to hardness 8, a flint bar (1.5) lifts nothing. */
    public static final float PRY_TOUGHNESS_PER_HARDNESS = 10f;
    /** Load (toughness units) that costs the bar one point of wear. */
    public static final float PRY_LOAD_PER_WEAR = 20f;
    /** Glints a prospector's pick head throws per ingot a piece bears, and the most it throws for one metal. */
    public static final float PROSPECT_GLINTS_PER_INGOT = 6f;
    public static final int PROSPECT_MAX_GLINTS = 24;

    // --- bows ---------------------------------------------------------------------------------

    /** A string holds this many times its own strength before it is the limit; limbs beyond that strain it. */
    public static final float STRING_SHARE = 2f;
    /** The draw strength vanilla's bow is, and the ticks it takes. */
    public static final float DRAW_REFERENCE_STRENGTH = 2f;
    /** Placeholder [OPEN]. A limb that is heavier than a plain wood one moves more of itself with the string: speed falls as {@code sqrt((1 + share) / (1 + share x mass / ref))}. */
    public static final float LIMB_MASS_SHARE = 0.1f, LIMB_REF_MU = 0.13f;
    public static final float DRAW_REFERENCE_TICKS = 20f;
    public static final float DRAW_MIN_TICKS = 14f;
    public static final float DRAW_MAX_TICKS = 60f;
    public static final float VELOCITY_EXPONENT = 0.4f;
    public static final float VELOCITY_MIN = 0.6f;
    public static final float VELOCITY_MAX = 3f;

    // --- armour -------------------------------------------------------------------------------

    /** Placeholder [OPEN]. Plate points rise as thickness to this power (a thicker plate stops more, at the mass it costs). */
    public static final float ARMOUR_SECTION_EXPONENT = 0.3f;
    /** The share of the face an exo helm leaves bare with no view fitted: no armour or pierce there, and the helm cannot seal. */
    public static final float OPEN_FACE_SHARE = 0.15f;
    /**
     * A plate's share of its piece's top points: no ceiling, a logarithm of competence, so a harder plate always
     * stops more and a doubling of competence is worth the same everywhere. Leather (competence 1) stands at
     * {@link #ARMOUR_SHARE_BASE}, iron near 0.72, hardened steel 0.93, diamond a little over 1.
     */
    public static final float ARMOUR_SHARE_BASE = 0.5f, ARMOUR_SHARE_PER_E_FOLD = 0.1f;

    public static float armourShare(float competence) {
        return Math.max(0.05f, ARMOUR_SHARE_BASE + ARMOUR_SHARE_PER_E_FOLD * (float) Math.log(Math.max(competence, 1e-3f)));
    }

    /** Armour's durability reads the plate's competence plus this, so that leather is soft but not paper. */
    public static final float ARMOUR_DURABILITY_FLOOR = 1.5f;
    /** Share of a piece's points a lining adds, by how good the lining is. */
    public static final float LINING_SHARE = 0.1f;
    /** Placeholder. Competence a shear-thickening lining (slime) gains, about as much as a good foam's crush energy. */
    public static final float SHEAR_LINING_COMPETENCE = 1.2f;
    /** Invented. A lining's padding follows its {@code thickness} axis (against the default) to this power: thick pads more with diminishing return, and weighs in proportion. */
    public static final float LINING_THICKNESS_EXPONENT = 0.5f;
    /** Invented. Pierce resistance each set stud adds to armour: rivets deflect a point or a thrust. */
    public static final float STUD_PIERCE = 0.02f;

    /** Suit servo: waste share of the drain with a perfect conductor (friction in the joints), and the most it can reach. Invented. */
    public static final float SUIT_LOSS_FLOOR = 0.12f, SUIT_LOSS_MAX = 0.5f;
    /** The least and most an upgrade's material can make it work, as a share of full strength. */
    public static final float SUIT_POWER_MIN = 0.25f, SUIT_POWER_MAX = 1.5f;
    /** A module's draw multiplier runs from thin wire to heavy conductor: {@code WIRING_WORST} down to {@code WIRING_BEST}, the wiring's ampacity over cells half-saturating at {@code WIRING_HALF_AMPS}. */
    public static final float WIRING_WORST = 1.3f, WIRING_BEST = 0.7f, WIRING_HALF_AMPS = 12f;
    /** Amps of wiring (ampacity times cells) per attachment a module can feed, at least one. */
    /** Amps of wiring a mechanism wants to run at full power (an underfed module runs at the share the wiring carries, never below {@code WIRING_FED_FLOOR}), and what a winch line's strength is measured against. */
    public static final float MECHANISM_AMPS = 8f, WIRING_FED_FLOOR = 0.25f, SUIT_LINE_REFERENCE = 60f, BED_POROUS_REFERENCE = 0.4f;
    /** A suit module's support parts: the share of an upgrade's strength a worthless one still gives, and the capacity (Eu) and rating (amps) at which a cell or motor is half as good as it gets; placeholders. */
    public static final float SUPPORT_FLOOR = 0.5f, SUPPORT_CELL_HALF = 2000f, SUPPORT_MOTOR_HALF = 20f;
    /** The share of its strength an upgrade whose bore is cut far from the size it wants still has. */
    public static final float BORE_FLOOR = 0.5f;
    /** The grade a drawing assumes for a support it does not have: a middling one. */
    public static final float DRAWN_SUPPORT_GRADE = 0.5f;
    /**
     * A plate's armour toughness is its material toughness ({@link ModularBake#tough}) times its strength share (how far the plate's
     * saturation is past {@link #TOUGHNESS_FROM_SHARE}), times {@link #TOUGHNESS_MAX}: a soft metal folds whatever its toughness (gold, copper), a brittle
     * gem is hard but shatters (diamond), steel and the tempered alloys are both strong and tough. A piece is capped at {@link #TOUGHNESS_PIECE_MAX}, so a
     * full set cannot pass the attribute's 20.
     */
    public static final float TOUGHNESS_FROM_SHARE = 0.7f;
    public static final float TOUGHNESS_MAX = 7f;
    public static final float TOUGHNESS_PIECE_MAX = 5f;
    /** Density above 8 gives knockback resistance (mass is hard to push), to a cap. */
    /** Knockback resistance of a piece is {@code MAX x mass / (mass + HALF_MU)} (Mu of the whole piece) plus its grip: more worn mass, more ground held, and no density cliff. */
    public static final float KNOCKBACK_HALF_MU = 40f;
    public static final float KNOCKBACK_MAX = 0.25f;

    // --- fittings: the half-points of the curves a fitting's metal is read on (x / (x + half)); real figures sit on these scales ---
    /** Thermal conductivity (iron 0.02, copper 0.1) and ampacity (iron 0.31, copper 1). */
    public static final float FITTING_CONDUCTIVITY_HALF = 0.05f, FITTING_AMPACITY_HALF = 0.5f;
    /** Boots: knockback resistance a spur's hardness (it bites the ground) and a hobnail's friction (it grips) plant the foot with. */
    public static final float SPUR_GRIP = 0.02f, HOBNAIL_GRIP_PER_FRICTION = 0.03f;
    /**
     * Boots: knockback resistance a sound coat adds per unit its friction is over the plate's own (a grippier skin plants the foot, a slicker
     * one gives it up), times how well the coat holds. Small on purpose: most metals sit at 0.4 to 0.6, and hobnails give more.
     */
    public static final float COAT_GRIP_PER_FRICTION = 0.1f;
    /** Chest and helmet: pierce resistance a hard collar adds; armour toughness a tough pauldron adds; durability share a sound poleyn (knee) adds. */
    public static final float COLLAR_PIERCE = 0.1f, PAULDRON_TOUGHNESS = 0.5f, POLEYN_DURABILITY = 0.25f;
    /** Share of a piece's points a battery bay's plate adds, by its competence (as {@link #LINING_SHARE}). */
    public static final float BAY_ARMOUR_SHARE = 0.1f;
    /** The gauge's lens: the step it loses at most when the glass is soft and scratches. */
    public static final float GAUGE_SCRATCH_LOSS = 0.3f;
    /** The sensor head: a fibre's reach is its cells times this plus this per unit of saturated ampacity (a sheet of glass carries the base). */
    public static final float SENSE_BASE = 0.75f, SENSE_PER_AMPACITY = 0.5f;
    /** Shield: capacity share a rim's strength, and a strap's strength, add at best; durability share a boss takes by its competence. */
    public static final float RIM_STRENGTH_CAPACITY = 0.2f, STRAP_STRENGTH_CAPACITY = 0.15f, BOSS_DURABILITY = 0.3f;
    /** Bow and crossbow: the share the binding's strength takes off the joint's loading at best. */
    public static final float BINDING_JOINT_RELIEF = 0.3f;
    /** Crossbow magazine: draw ticks added per unit of the plate's friction (bolts drag through the feed). */
    public static final float MAGAZINE_DRAW_PER_FRICTION = 0.3f;
    /** Glove: armour share a lining adds by its competence (as {@link #LINING_SHARE}). */
    public static final float GLOVE_LINING_ARMOUR_SHARE = 0.25f;
    /** Exo glove addons, as shares of the plate's fist or armour at full hardness: knuckle plates and a forearm spike hit harder, finger plates and a palm boss cover. */
    public static final float KNUCKLE_PLATES_FIST = 0.3f, FOREARM_SPIKE_FIST = 0.15f, FINGER_PLATES_ARMOUR = 0.25f, PALM_BOSS_ARMOUR = 0.1f;
    /** Exo glove: share of grip finger plates take (they stiffen the hold). */
    public static final float FINGER_PLATES_GRIP_LOSS = 0.15f;
    /** Backpack: carry per unit of strength a rigid back pad spreads; share the buckle's weakness takes off the carry at worst; durability share a hard liner adds, and a hot lamp bracket takes. */
    public static final float PACK_PAD_CARRY = 1f, PACK_BUCKLE_SPAN = 0.2f, PACK_LINER_DURABILITY = 0.3f, PACK_BRACKET_HEAT = 0.2f;
    /** Backpack fire patch: the heat conductance (the patch's conductivity times its volume) at which half a scorch gets through. */
    public static final float PACK_PATCH_HALF_CONDUCT = 0.001f;
    /** Backpack battery fitting: durability share the plate's heat-shedding (conductivity) adds, a cell running cooler. */
    public static final float PACK_BATTERY_DURABILITY = 0.2f;
    /** Bed: comfort share lost when the frame sags (its strength low). */
    public static final float BED_FRAME_SAG = 0.2f;

    // --- backpack ---
    /** {@code Mu} of carry rating per unit of the strap material's strength. Invented. */
    public static final float PACK_CARRY_PER_STRENGTH = 8f;
    /** Share of base speed an overloaded wearer loses: a switch, not a dial. */
    public static final float PACK_OVERLOAD_SLOW = 0.3f;
    /** Wear points the strap takes each second spent over its rating. [OPEN] the rate. */
    public static final int PACK_OVERLOAD_WEAR = 1;
    /** {@code Mu} of a stack item in the tag {@code feedback:pack_mass/light}, and in {@code heavy}, and of any other item no material explains. */
    public static final float PACK_MASS_LIGHT = 0.05f, PACK_MASS_HEAVY = 3f, PACK_MASS_DEFAULT = 0.5f;

    /** Mounting points a frame adds. Invented. */
    public static final int PACK_FRAME_POINTS = 2;
    /** Mounting points each fitting takes (the crafting pad takes more); the frame takes none and gives {@link #PACK_FRAME_POINTS}. Invented. */
    public static final int PACK_FITTING_POINTS = 1, PACK_PAD_POINTS = 2;
    /** {@code Mu} of carry per unit of strength: a frame's rods (they never wear), a hip belt's band, a padded panel's softness times the strap's rating. Invented. */
    public static final float PACK_FRAME_CARRY = 3f, PACK_BELT_CARRY = 5f, PACK_PANEL_GAIN = 0.25f;
    /** Share of max health a night in a bedroll of comfort 1 gives back, and the wear it takes. Invented. */
    public static final float BED_HEAL = 0.5f;
    public static final int BED_WEAR = 1;
    /** Blocks around the sleeper that a hostile must be outside of, as for a bed. */
    public static final int BED_SAFE_RADIUS = 8;

    /** Invented. A bed's warmth: the conductivity (Conductance scale) at which a padding keeps half the heat in; and how much of a mattress's comfort a metre of frame lift adds (a cot lifts 0.6, a bedstead 1). */
    public static final float BED_WARM_HALF_CONDUCTIVITY = 1e-4f, BED_LIFT_COMFORT = 0.25f;
    /** Invented. The warmth at which a night in the bed also thaws powder-snow chill. */
    public static final float BED_THAWS_AT = 0.6f;
    /** Seconds between the fallback weighings of a worn pack (equip, unequip and every change of contents weigh at once). */
    public static final int PACK_FALLBACK_TICKS = 200;
    /** Load multiplier of a soaked cloth shell without a coat, wear a second a bare cloth shell takes while its wearer burns, ticks of freeze a warm liner takes off each second, and the light a lantern in the bracket gives. Invented. */
    public static final float PACK_WET_FACTOR = 1.5f;
    public static final int PACK_SCORCH_WEAR = 2, PACK_THAW_TICKS = 40, PACK_LAMP_LEVEL = 12, PACK_LIGHT_TICKS = 40;

    // --- instruments --------------------------------------------------------------------------

    /** A balance scale reads to this many Mu. */
    public static final float BALANCE_RESOLUTION = 0.1f;
    /** The spectrometer tells a share of a sample's makeup to this many percent. */
    public static final float SPECTROMETER_RESOLUTION_PERCENT = 5f;
    /** The hardness of each file in a set: a file bites anything softer than itself. */
    public static final float[] SCRATCH_FILES = {0.5f, 1f, 2f, 5f, 10f, 20f, 40f, 80f};

    // --- reach --------------------------------------------------------------------------------

    public static final float REACH_REFERENCE = 0.9f;
    public static final float REACH_PER_METRE = 2f;

    // --- wear in steps ------------------------------------------------------------------------

    /** Fractions worn at which the figures drop a step, and what is left of them after each. */
    public static final float[] WEAR_STEPS = {0.5f, 0.75f, 0.9f};
    /** How much sooner a pliant part climbs the wear ladder: its wear is read this many times over. */
    public static final float PLIANT_WEAR_SCALE = 1.5f;
    /** Ward levels, on the parts that work or are worn, from which wear no longer weakens a thing (Give: from which it bends and never breaks), and those parts. [OPEN] until played */
    public static final int TOUGH_LEVEL = 3;
    public static final java.util.Set<String> TOUGH_ROLES = java.util.Set.of("head", "second_head", "third_head", "blade", "tip", "plate", "studs", "lining", "underlayer", "pendant_stone");
    public static final float[] WEAR_FACTOR = {1f, 0.9f, 0.75f, 0.5f};

    // --- fallbacks ----------------------------------------------------------------------------

    /** Strength of a material that states neither a yield nor a toughness. */
    public static final float STRENGTH_FALLBACK = 1f;

    // --- throwing -----------------------------------------------------------------------------

    /**
     * Launch speed at full effort is {@code THROW_SPEED_K / sqrt(mass in Mu)}, clamped: one arm gives
     * a throw about the same energy whatever it throws, so a heavy thing leaves slower (a thrown
     * speed that read the mass was the fixed 2.0 the hatchet had, which a javelin did not share).
     */
    public static final float THROW_SPEED_K = 2.2f;
    /** Share of speed a thrown weapon loses per tick in air (vanilla arrow inertia 0.99). */
    public static final float THROW_AIR_DRAG = 0.01f;
    /** The most a thrown blow is cut to, or grown to, by the energy it arrives with against the reference throw. */
    public static final float THROW_SHARE_MIN = 0.1f, THROW_SHARE_MAX = 3f;
    public static final float THROW_SPEED_MIN = 0.9f;
    public static final float THROW_SPEED_MAX = 2.8f;
    /** Ticks held for a full-effort throw; an earlier release gives {@code THROW_EFFORT_FLOOR} up to 1 across the span. */
    public static final float THROW_FULL_CHARGE_TICKS = 20f;
    /** Effort of a throw let go as soon as it is allowed: speed and damage both scale with it. */
    public static final float THROW_EFFORT_FLOOR = 0.5f;
    /** Degrees a tumbling weapon turns per tick of flight. */
    public static final float THROW_SPIN_DEG = 48f;
    /** What a tumbling weapon deals when it lands side-on, as a share of a head-first blow. */
    public static final float TUMBLE_FLOOR = 0.4f;
    /** A thrown weapon in water: drag per tick for one that flies true, and for one that tumbles. */
    public static final float THROW_WATER_TRUE = 0.99f;
    public static final float THROW_WATER_TUMBLE = 0.6f;
    /** Vanilla's loyalty pull per level per tick, which the return rate multiplies. */
    public static final float RETURN_ACCEL = 0.05f;
    /** A roped weapon that struck nothing (a miss, or a block) comes back this many times as fast as one that did. */
    public static final float RETURN_UNATTACHED_MULT = 2.5f;
    /** A lighter piece comes back quicker: the return rate scales with {@code 1/sqrt(mass)} between these. */
    public static final float RETURN_MASS_MIN = 0.6f;
    public static final float RETURN_MASS_MAX = 1.6f;
    /** A roped weapon dragged back that is still not home after this long is caught on something, and drops. */
    public static final int ROPE_RETURN_MAX_TICKS = 120;
    /** A thrown weapon this close to its thrower, on the way back, is caught. */
    public static final double CATCH_DISTANCE = 1.3;
    /** Ticks a thrown weapon stands in a block before it falls out of the world as a dropped item. */
    public static final int THROW_STUCK_LIFE = 1200;
    /** Ticks it stands in a block before a returning one lets go and flies back. */
    public static final int THROW_STUCK_BEFORE_RETURN = 4;
    /** A reeled target is let go within this many blocks of the thrower, or after this many ticks. */
    public static final double REEL_STOP_DISTANCE = 2.5;
    public static final int REEL_MAX_TICKS = 100;
    /** Upward share of the reel, so a target on the ground slides over its own friction. */
    public static final float REEL_LIFT = 0.08f;
    /**
     * A barb held in a body is a wound held open: every blow on a target a harpoon is in lands this many
     * times as hard, from any source, while the barb stays (a blow worries the wound; it is not a curse).
     */
    public static final float HELD_WOUND_MULT = 1.25f;

    /** The most a spear head's {@code barb} axis reads: a target held by a barbed head at this barb takes the full {@link #HELD_WOUND_MULT}. */
    public static final float BARB_MAX = 3f;
    /** Placeholder. Share of a blow a barb tears out of the target, per point of barb: a pulled target is a wounded one. */
    public static final float BARB_TEAR_PER_BARB = 0.1f;
    /** Placeholder. Blocks a second of pull a barbed hit puts on the target toward the wielder, per point of barb. */
    public static final float BARB_PULL_PER_BARB = 0.25f;
    /** Placeholder. Ticks the weapon is held up working a barb out of the target, per point of barb. */
    public static final int BARB_WITHDRAW_TICKS = 8;
    /** Placeholder. A build whose baked {@code BALANCE} (share of swing moment in the head) is up to this is balanced for the hand and flies steady; above it a throw loses blow. */
    public static final float THROW_BALANCE = 0.45f;
    /** Placeholder. The share of its blow a throw keeps when all the swing moment is in the head. */
    public static final float THROW_HEAD_HEAVY_SHARE = 0.5f;
    /** Placeholder. Blocks a spear's pick grows a target's hitbox by each way: a long thin weapon forgives a little aim. Vanilla's own reach check allows a block's margin, so the server takes the blow. */
    public static final double SPEAR_PICK_MARGIN = 0.15;
    /** Placeholder. Each tine past the first costs this share of the thrust: every target takes {@code 1 / (1 + drag x (tines - 1))} of the blow. */
    public static final float TINE_DRAG = 0.1f;
    /** Placeholder. The look-line match a one-tine spear needs to land a blow (1 is dead centre). */
    public static final float TINE_CONE_NARROW = 0.9f;
    /** Placeholder. The same match at five tines: a fork covers a wider cone. */
    public static final float TINE_CONE_WIDE = 0.6f;
    /** Placeholder. Armour value at which a tine's thinner section has lost half of its bite: the blow is cut by {@code (1 - 1 / sqrt(tines))} times armour over (armour + this). */
    public static final float TINE_ARMOUR_HALF = 10f;


    // --- material perks (MaterialPerks): vanilla's own per-level figures, applied free -------------
    /** Damage per level of smite and of impaling, as the enchantments give. */
    public static final float PERK_DAMAGE_PER_LEVEL = 2.5f;
    /** Seconds a fire-aspect part sets a target alight, per level. */
    public static final int PERK_IGNITE_SECONDS_PER_LEVEL = 4;
    /** Ticks an echoing blow outlines its target. */
    public static final int PERK_ECHO_GLOW_TICKS = 60;
    /**
     * The vibration an echoing blow gives off at its target. Instrument play, not entity damage: the
     * blow's own damage already emits ENTITY_DAMAGE on every hit, so that would add nothing, whereas
     * the shard's ring is a sounded note and INSTRUMENT_PLAY is vanilla's sculk-sensor-frequency event
     * for exactly that (a goat horn), so sensors and wardens hear it only from echoing blows.
     */
    public static final Holder<GameEvent> PERK_ECHO_EVENT = GameEvent.INSTRUMENT_PLAY;
    /** Placeholder. Work per litre a lining's crushing absorbs that counts as one point of competence when it pads armour. */
    public static final float CRUSH_ENERGY_PER_COMPETENCE = 2f;
    /** Ticks a ringing blow slows its target, per level; the blocks around it within which hostile mobs are called to the striker. */
    public static final int PERK_RING_SLOW_TICKS_PER_LEVEL = 40;
    public static final double PERK_RING_CALL_BLOCKS = 12.0;
    /** Share of a featherlight part's mass the swing does not feel, per level (floored at {@link #PERK_FEATHER_FLOOR} felt). */
    public static final float PERK_FEATHER_PER_LEVEL = 0.4f;
    public static final float PERK_FEATHER_FLOOR = 0.2f;
    /** Freezing ticks a chilling blow adds per level (a freeze shows at 140). */
    public static final int PERK_CHILL_TICKS_PER_LEVEL = 70;
    /** Ticks of Poison per level of a toxic blow (poison I never kills). */
    public static final int PERK_TOXIC_TICKS_PER_LEVEL = 60;
    /** Upward speed a bouncing blow gives, per level, in blocks per tick. */
    public static final double PERK_BOUNCE_PER_LEVEL = 0.8;
    /** Ticks of Slowness per level of a clinging blow. */
    public static final int PERK_CLING_TICKS_PER_LEVEL = 60;
    /** Experience a siphoning kill adds, per level. */
    public static final int PERK_SIPHON_XP_PER_LEVEL = 3;
    /** Farthest a blinking kill carries the wielder, in blocks. */
    public static final double PERK_BLINK_MAX_BLOCKS = 6.0;

    // --- perks a material grants as traits (modular/trait/perk): one level, each a switch with its own size --------------------
    /** Damage a drenching blow does a water-shy target (blaze, enderman, snow golem). */
    public static final float PERK_DRENCH_DAMAGE = 3f;
    /** Share of the target's armour a blow with etch ignores. */
    public static final float PERK_ETCH_ARMOUR_SHARE = 0.4f;
    /** Ticks a struck mob forgets whoever placated it, and flees whoever dreaded it, and cannot shoot or cast when stifled. */
    public static final int PERK_PLACATE_TICKS = 100;
    public static final int PERK_DREAD_TICKS = 80;
    public static final int PERK_STIFLE_TICKS = 100;
    /** Ticks of Weakness, Blindness and Wither a hex, a dazzle and a wither blow give. */
    public static final int PERK_HEX_TICKS = 140;
    public static final int PERK_DAZZLE_TICKS = 60;
    public static final int PERK_WITHER_TICKS = 60;
    /** A bleed: damage per pulse, pulses, and ticks between them. */
    public static final float PERK_REND_DAMAGE = 1f;
    public static final int PERK_REND_PULSES = 4;
    public static final int PERK_REND_GAP_TICKS = 20;
    /** Blocks around a contagious target the effects spread within. */
    public static final double PERK_CONTAGION_BLOCKS = 3.0;
    /** Pull toward the wielder per point of the target's armour, in blocks per tick (capped), and the cap. */
    public static final double PERK_YANK_PER_ARMOUR = 0.04;
    public static final double PERK_YANK_MAX = 0.9;
    /** Share of the blow's damage a leeching blow heals the wielder, and the ticks before it can again. */
    public static final float PERK_LEECH_SHARE = 0.25f;
    public static final int PERK_LEECH_COOLDOWN_TICKS = 40;
    /** Farthest an exchange reaches, in blocks, and the ticks before it can again. */
    public static final double PERK_EXCHANGE_MAX_BLOCKS = 6.0;
    public static final int PERK_EXCHANGE_COOLDOWN_TICKS = 100;
    /** An arc: blocks it reaches from the target, creatures it hits, the share of the blow each takes and ticks before it can again. */
    public static final double PERK_ARC_BLOCKS = 4.0;
    public static final int PERK_ARC_TARGETS = 2;
    public static final float PERK_ARC_SHARE = 0.4f;
    public static final int PERK_ARC_COOLDOWN_TICKS = 40;
    /** Ticks of Resistance a brace gives (struck when worn), and the ticks before it can again. */
    public static final int PERK_BRACE_TICKS = 60;
    public static final int PERK_BRACE_COOLDOWN_TICKS = 80;
    /** Ticks of Speed a swift blow gives, and the ticks before it can again. */
    public static final int PERK_SWIFT_TICKS = 50;
    public static final int PERK_SWIFT_COOLDOWN_TICKS = 60;
    /** A ratchet: share of damage each earlier blow on the same target adds, the most it stacks, and ticks without a blow before it resets. */
    public static final float PERK_RATCHET_PER_STACK = 0.1f;
    public static final int PERK_RATCHET_MAX = 4;
    public static final int PERK_RATCHET_WINDOW_TICKS = 40;
    /** Blocks a shard burst reaches and the share of the victim's maximum health it deals. */
    public static final double PERK_SHARD_BLOCKS = 2.5;
    public static final float PERK_SHARD_HEALTH_SHARE = 0.25f;
    /** Insight's words: a target above the first share of its health is sound, under the second failing; armor from this many points is heavy. */
    public static final float PERK_INSIGHT_SOUND_HEALTH = 0.75f;
    public static final float PERK_INSIGHT_FAILING_HEALTH = 0.4f;
    public static final int PERK_INSIGHT_HEAVY_ARMOR = 8;
    /** Standing a rapport adds to a villager's price, as if the holder were that well known. */
    public static final int PERK_RAPPORT_STANDING = 40;
    /** Light level at or under which a shroud hides its wearer, and the share of sight left there. */
    public static final int PERK_SHROUD_LIGHT = 7;
    public static final double PERK_SHROUD_VISIBILITY = 0.4;
    /** Downward speed a glide holds the wearer to, in blocks per tick, and the fall it forgives. */
    public static final double PERK_GLIDE_FALL_SPEED = 0.08;

    // --- swept melee volume (combat/hit, plan 2.4 spike) --------------------------------------------
    /** Whether a melee swing also hits what its swept volume covers beyond vanilla's one picked target. The spike's one switch. */
    public static final boolean MELEE_SWEEP = true;
    /** Half-width of the swept volume, in blocks: a floor for a point-headed weapon, plus a share for a head-heavy one ({@code Fig.BALANCE}, 0 to 1). */
    public static final float SWEEP_HALF_WIDTH_MIN = 0.2f;
    public static final float SWEEP_HALF_WIDTH_BALANCE = 0.6f;
    /** Most living things one swing hits, the picked target included. */
    public static final int SWEEP_MAX_TARGETS = 6;
    /** Horizontal push on each extra target, before the swing's charge scales it (vanilla's attack uses 0.5). */
    public static final double SWEEP_KNOCKBACK = 0.5;

    /** A sweep style's swept half-width, times the ordinary one. */
    public static final float SWEEP_STYLE_WIDTH = 1.5f;
    /** Horizontal pull a hook style gives the target toward the wielder (vanilla's attack pushes with 0.5). */
    public static final double HOOK_PULL = 0.5;

    // --- the grapple (combat/tether/GrappleHook) -----------------------------------------------

    /** Hook flight speed, blocks per tick, leaving the hand. */
    public static final float GRAPPLE_SPEED = 2.2f;
    /** Hook fall per tick: a line is thrown, not fired, so a long cast arcs. */
    public static final double GRAPPLE_GRAVITY = 0.03;
    /** The bare grapple's line in blocks: how far a hook can fly and the tether's rope length. */
    public static final float GRAPPLE_ROPE = 16f;
    /** The line with the extra coil fitted. */
    public static final float GRAPPLE_ROPE_LONG = 28f;
    /** Blocks per tick the bare reel draws a body in (a harpoon's reel is its own figure). */
    public static final float GRAPPLE_REEL = 0.3f;
    /** Reel speed multiple with the winch fitted. */
    public static final float GRAPPLE_WINCH_MULT = 2f;
    /** A barbed hook drags a creature up to this many times the thrower's mass; a heavier one is a swing anchor. Over the thrower's own mass the pull slows by the ratio. */
    public static final float GRAPPLE_DRAG_MASS_RATIO = 3f;
    /** Share of speed kept and added on letting go of a line while moving at least {@link #GRAPPLE_RELEASE_MIN} (the swing's momentum thrown on). */
    public static final double GRAPPLE_RELEASE_BOOST = 1.2;
    /** Blocks per tick under which a release carries no boost. */
    public static final double GRAPPLE_RELEASE_MIN = 0.35;
    /** Most speed a release boost can reach, blocks per tick. */
    public static final double GRAPPLE_RELEASE_MAX = 1.9;
    /** Most blocks a tick of stretch is drawn back along a swinging line (a stand-in; past it the line stretches). */
    public static final double GRAPPLE_SWING_DRAW = 1.5;
    /** The reel lets go this close to the anchor. */
    public static final double GRAPPLE_STOP_DISTANCE = 1.8;
    /** The reel lets go after this long however far it is (10 s). */
    public static final int GRAPPLE_MAX_TICKS = 200;
    /** Ticks after the hook bites before sneaking lets go, so the sneak that cast it does not undo it. */
    public static final int GRAPPLE_SNEAK_GRACE = 6;
    /** Mu of load a line takes per St of its material's yield strength (string is wool's 3 St: 120 Mu, a little over a player's 78). Stand-in. */
    public static final float GRAPPLE_RATING_PER_ST = 40f;
    /** Invented. A line's weight: its material's density times the longest line it carries times this, added to the load it takes. */
    public static final float GRAPPLE_LINE_AREA = 0.15f;
    /** Invented. Share of its rating a fibrous line keeps wet (swimming or in rain). */
    public static final float GRAPPLE_WET_RATING = 0.75f;
    /** Invented. Chance each second that lightning finds a metal line and its holder out in a thunderstorm. */
    public static final float GRAPPLE_STRIKE_CHANCE = 0.03f;
    /** Yield strength assumed when the rope material has no figure. */
    public static final float GRAPPLE_FALLBACK_ST = 1f;
    /** A tick that closed less than this share of the reel's rate is a stall (caught on a corner, held by the ground). */
    public static final float GRAPPLE_STALL_FRACTION = 0.25f;
    /** Load multiple of a stalled line: the reel is now straining against something, not just moving a body. */
    public static final float GRAPPLE_STALL_LOAD = 3f;
    /** Strain gained per tick per unit of load over the rating; the line parts at 1, so overload frays before it snaps. */
    public static final float GRAPPLE_STRAIN_PER_TICK = 0.02f;
    /** Durability the grapple loses when its line parts (a cast costs 1). */
    public static final int GRAPPLE_BREAK_WEAR = 20;
    public static final int GRAPPLE_DURABILITY = 240;
    /** Most places a line bends round block edges (grapplemod's SegmentHandler idea, own algorithm). */
    public static final int GRAPPLE_MAX_BENDS = 8;
    /** How far outside a block edge a bend sits, blocks, so the line clears the block. */
    public static final double GRAPPLE_BEND_CLEARANCE = 0.05;
    /** Extra share of the load a line takes for every edge it is dragged over: a corner saws the line. */
    public static final float GRAPPLE_BEND_LOAD = 0.25f;
    /** Invented. Mu of load a bare hand holds on a line before it burns (a player is ~78 Mu, a stalled reel triples it), the share more a perfect glove grip adds, and the burn: damage per share of load over the hold, the most one burn deals, and ticks between burns. */
    public static final float GRAPPLE_HAND_HOLD = 120f, GRAPPLE_HAND_GRIP_GAIN = 2f, GRAPPLE_HAND_BURN = 2f, GRAPPLE_HAND_BURN_MAX = 4f;
    public static final int GRAPPLE_HAND_BURN_TICKS = 10;
    /** Invented. Ticks a weapon shot out of a bare hand cannot be picked up; a perfect glove grip leaves none (the hand closes on it as it falls). */
    public static final int DISARM_PICKUP_TICKS = 40;
    /** Invented. Share a perfect pad takes off the wobble of hold-use hand work (a bare hand has the full wobble). */
    public static final float PAD_STEADY = 0.5f;
    /** STAND-IN: Mu a block holds a hook per point of hardness (a player is ~78 Mu: dirt lets go, stone holds). */
    public static final float GRAPPLE_HOLD_PER_HARDNESS = 100f;
    /** STAND-IN: share of the holding figure a falling block (sand, gravel) keeps. */
    public static final float GRAPPLE_HOLD_LOOSE = 0.5f;
    /** STAND-IN: share a slick block (ice) keeps, and the block friction from which it counts as slick. */
    public static final float GRAPPLE_HOLD_SLICK = 0.3f;
    public static final float GRAPPLE_SLICK_FRICTION = 0.9f;
    /** STAND-IN: line strain per tick while fire or lava touches a line it can burn (20 ticks to part). */
    public static final float GRAPPLE_BURN_PER_TICK = 0.05f;
    /** STAND-IN: strain per (attack damage over rating) for a blade or arrow across the line. */
    public static final float GRAPPLE_CUT_PER_DAMAGE = 20f;
    /** STAND-IN: blocks from the line a weapon swing or arrow counts as touching it. */
    public static final double GRAPPLE_CUT_WIDTH = 0.6;
    public static final double GRAPPLE_CUT_REACH = 3.0;
    /** Blocks per tick squared a held direction adds while the line is taut and the player is airborne (pumping a swing). */
    public static final double GRAPPLE_AIR_ACCEL = 0.045;
    /** Horizontal speed a pumped swing stops gaining at, blocks per tick. */
    public static final double GRAPPLE_AIR_CAP = 0.9;
    /** Share of horizontal speed kept per tick on a line or just after it; vanilla air drag keeps 0.91. */
    public static final double GRAPPLE_AIR_KEEP = 0.985;
    /** Ticks after letting go that the better air keep lasts. */
    public static final int GRAPPLE_COAST_TICKS = 20;
    /** Upward speed a jump off a line adds when airborne, blocks per tick. */
    public static final double GRAPPLE_JUMP_IMPULSE = 0.45;
    /** Ticks of winching a drum takes to reach full reel speed. */
    public static final int GRAPPLE_SPIN_UP_TICKS = 10;
    /** Blocks from the pivot inside which a winched line drags speed down, so the drum does not slam the player into the anchor. */
    public static final double GRAPPLE_BRAKE_RADIUS = 3.0;
    /** Share of speed kept per tick inside the brake radius while winching. */
    public static final double GRAPPLE_BRAKE_KEEP = 0.8;
    /** Blocks per tick the line pays out while the pay-out key is held. */
    public static final float GRAPPLE_PAYOUT = 0.35f;
    /** Passes the client makes over two lines so both hold together (a joint constraint, not one line then the other). */
    public static final int GRAPPLE_JOINT_PASSES = 3;
    /** Impulse per Mu of the swinger a taut line fixed to a Sable body gives it each tick: the swinger's weight as a force (about 9.8 x 0.05 s). */
    public static final float GRAPPLE_TOW_IMPULSE_PER_MU = 0.49f;
    /** How far short of full rope, in blocks, a line counts as taut for towing. */
    public static final float GRAPPLE_TOW_SLACK = 0.1f;
    /** Blocks from a fixed line within which an airborne body takes hold of it. */
    public static final double FIXED_LINE_REACH = 0.9;
    /** Blocks per tick a body climbs along a fixed line while a forward or back key is held. */
    public static final double FIXED_LINE_SPEED = 0.14;
    /** Ticks after dropping off a fixed line (sneak) before it can be taken hold of again. */
    public static final int FIXED_LINE_REGRAB_TICKS = 15;
    /** Blocks of fixed line one point of the grapple's wear pays out. */
    public static final float FIXED_LINE_BLOCKS_PER_WEAR = 4f;
    /** Longest span between two pitons as a share of the grapple's longest line (the line hangs slack along the way). */
    public static final float FIXED_LINE_SPAN = 1f;
    /** Blocks from a hoist rope's hanging end within which an airborne player takes hold of it. */
    public static final double HOIST_REACH = 1.0;
    /** Blocks per tick the hoist runs when one side outweighs the other without limit. */
    public static final float HOIST_SPEED = 0.25f;
    /** Mass difference, in Mu, the sheave's friction holds without turning. */
    public static final float HOIST_FRICTION_MU = 8f;

    // --- attuning (EnchantGame, docs/specs/feedback_enchanting_spec.md): every figure [OPEN] until played ----
    /** Coercive field, loop width and lag (ticks) of a material with no {@code attuning} block. */
    public static final float ENCHANT_COERCIVE = 0.3f, ENCHANT_LOOP_WIDTH = 0.25f, ENCHANT_LAG_TICKS = 8f;
    /** Tu between a fallback material's attuning point and its lock temperature: the window, 160 ticks on the item curve. */
    public static final float ENCHANT_WINDOW_TU = 240f;
    /** Attuning point of a fallback material that is worked cold, which has no working window to borrow the cold end of. */
    public static final float ENCHANT_COLD_POINT_TU = 300f;
    /** A session is at most this many ticks (20 s). */
    public static final int ENCHANT_MAX_TICKS = 400;
    /** [OPEN] Letters of an effect's name written on the pad, at most. */
    public static final int ENCHANT_WORD_MAX = 7;
    /** [OPEN] Ticks the pen must be up for a letter to count as finished. */
    public static final int ENCHANT_LIFT_TICKS = 10;
    /** [OPEN] Ink a letter holds, as a multiple of the walk through its stars (cells), and spare ink per letter (cells). */
    public static final float ENCHANT_INK_FACTOR = 1.8f, ENCHANT_INK_SLACK = 2f;
    /** [OPEN] Reach of a mark to a star, in cells, before the material's loop width widens it. */
    public static final float ENCHANT_REACH_CELLS = 0.8f;
    /** [OPEN] Scale from word accuracy loss to the distance the effect's band is judged against. */
    public static final float ENCHANT_GRADE_SCALE = 0.5f;
    /** [OPEN] How much of the material's lag drags the pen behind the mouse. */
    public static final float ENCHANT_PEN_LAG_SCALE = 0.25f;
    /** [OPEN] Cells per tick the pen must move per unit of coercive field to leave a mark. */
    public static final float ENCHANT_BITE_CELLS = 0.5f;
    /** [OPEN] Hand tremor on the pen's target, in cells, at the middle of the window (0.5x at the lock end, 1.5x at the top). */
    public static final float ENCHANT_PEN_JITTER = 0.12f;
    /** Ticks a session's length or start heat may differ from the server's own, for Begin's trip over the network. */
    public static final int ENCHANT_TICK_SLACK = 40;
    /** Experience a session costs, spent whatever the outcome: drawn from a Creative XP source beside the table, else the player's own points. */
    public static final XPu ENCHANT_XP_COST = new XPu(30);
    /** Invented. The level an XP run beside the table must stand at before it pays a session; a trickle at a low level cannot push a sigil through. [OPEN] */
    public static final float ENCHANT_RUN_MIN_LEVEL = 5f;
    /** The share of {@link #ENCHANT_XP_COST} a part at its attuning point or hotter saves; a part at its lock saves none. [OPEN] */
    public static final float ENCHANT_HOT_DISCOUNT = 0.6f;
    /** The share of the experience cost a fresh potion burned as an attunement's reagent saves, times its potency. [OPEN] until played */
    public static final float ENCHANT_REAGENT_DISCOUNT = 0.5f;
    /** Load one level of an effect puts on its element's side of a part. */
    public static final int ATTUNE_LOAD_PER_LEVEL = 10;
    /** Share of the smaller load that comes off both sides where a part loads an element both ways, and the share its effects then act at. */
    public static final float ATTUNE_CANCEL_SHARE = 0.5f, ATTUNE_CANCEL_LEVEL = 0.75f;
    /** A flaw for each started this much load over capacity, and how far over capacity the table will write. */
    public static final int ATTUNE_OVER_PER_FLAW = 10, ATTUNE_WRITE_OVER = 20;
    /** Share of a written level that crosses to a touching part when both carry the element perfectly. */
    public static final float ATTUNE_LEAK_SHARE = 0.5f;
    /** The capacity a school draws on from a source it only half uses and the bottom of the offering scale, the most a side holds, and the capacity a part tooltip lists without Shift. */
    public static final int ATTUNE_DERIVED_MIN = 10, ATTUNE_DERIVED_MAX = 55, ATTUNE_LISTED = 35;
    /** What a side holds at the middle of its pair, and what a full lean toward it adds (a full lean away takes all the middle). */
    public static final float ATTUNE_CAP_MIDDLE = 25f, ATTUNE_CAP_SPAN = 30f;
    /** The grain at which a part acts a level higher (with it) or lower (against it) than written. */
    public static final float ATTUNE_GRAIN_WITH = 0.5f;
    /** What a full grain adds to or takes off the writing band and the experience a session costs, as shares; and the share of write headroom a full grain against takes. */
    public static final float ATTUNE_GRAIN_BAND = 0.5f, ATTUNE_GRAIN_COST = 0.25f, ATTUNE_HEADROOM_LOSS = 0.5f;
    /** Mana figures of a material that leans nowhere, and what leaning fully on every pair adds. */
    public static final float MANA_DERIVED_BASE = 10f, MANA_DERIVED_SPAN = 40f;
    /** The experience level a material wholly Thelema's stores to. */
    public static final float XP_TOP_AT_FULL = 40f;
    /** Resolved designs kept before the cache is dropped. */
    public static final int ATTUNE_CACHE_MAX = 4096;
    /** Derived capacities: each scale times a figure over its reference (the ratio held to 0..1). */
    /** Derived leans: the share of a full lean they can reach. Each side is a pair of figures; these are the values that count as full. */
    public static final float ATTUNE_DERIVED_LEAN = 0.75f;
    public static final float ATTUNE_EMBER_FLAME = 2000f, ATTUNE_EMBER_MARKED = 0.6f, ATTUNE_EMBER_FLASH = 600f, ATTUNE_EMBER_EASE = 0.4f, ATTUNE_EMBER_SPREAD = 0.2f;
    public static final float ATTUNE_STASIS_SPECIFIC_HEAT = 4.2f, ATTUNE_STASIS_LATENT_HEAT = 340f;
    public static final float ATTUNE_BRINE_THICK = 4f, ATTUNE_OLEUM_FLUID_SLIP = 0.8f;
    public static final float ATTUNE_LOAM_TOUGHNESS = 100f, ATTUNE_LOAM_YIELD = 15f, ATTUNE_LOAM_HARDNESS = 40f, ATTUNE_LOAM_DUCTILITY = 20f;
    public static final float ATTUNE_ZEPHYR_LIGHT = 8f, ATTUNE_ZEPHYR_GAS = 0.1f, ATTUNE_ZEPHYR_LIGHT_METAL = 3f;
    public static final float ATTUNE_DESMOS_CRYSTAL = 0.4f, ATTUNE_DESMOS_HARD = 0.4f, ATTUNE_DESMOS_HARDNESS = 100f;
    public static final float ATTUNE_OBEX_LV = 0.6f, ATTUNE_OBEX_PER_BAND = 0.1f, ATTUNE_OBEX_UNRATED = 0.4f;
    /** Plain life's share of a derived side; what stands in for wood's food figures. */
    public static final float ATTUNE_PLAIN_LIFE = 0.67f, ATTUNE_ANIMA_FOOD = 0.6f, ATTUNE_ANIMA_SAP = 0.4f, ATTUNE_ANIMA_GRAIN = 0.6f, ATTUNE_SOUL_KEPT = 0.7f;
    public static final float ATTUNE_MOROS_CORROSIVE = 7f, ATTUNE_MOROS_WEIGHTLESS = 0.3f, ATTUNE_MOROS_HEAVY = 10f;
    public static final float ATTUNE_THELEMA_DOSE = 1f, ATTUNE_THELEMA_WEIGHTLESS = 0.5f, ATTUNE_THELEMA_HEAVY = 20f, ATTUNE_THELEMA_CRYSTAL_INDEX = 1.5f,
            ATTUNE_THELEMA_INDEX_SPAN = 1.5f;
    /** What corrosion and open pores add to a store's leak, in experience levels. */
    public static final float XP_DECAY_CORRODES = 35f, XP_DECAY_POROUS = 8f;
    public static final float XP_CAPACITANCE_PER_THELEMA = 15f, XP_CONDUCTANCE_PER_FULGUR = 0.2f, XP_LEAK_PER_MOROS = 0.012f, XP_LEAK_MOST = 0.3f;
    /** Share of an emitter's thelema above the floor that willed magic (evocation) can draw on. */
    public static final float ATTUNE_EVOCATION_FROM_EMITTER = 0.5f;
    /** Worn protection: what one null-plated armour piece takes off a modded elemental spell, and the most the whole set does. */
    public static final float WARD_PER_PIECE = 0.075f, WARD_MOST = 0.3f;
    /** Written damage ward: share taken off per level, the most all levels take, and the capacity an offering needs to research one. */
    public static final float WRITTEN_WARD_PER_LEVEL = 0.05f, WRITTEN_WARD_MOST = 0.6f;
    public static final int WARD_OFFER_MIN = 40;
    /** What carries a leak: thermal conductivity of full carry (copper's), and glass's carry of Moros against a crystal's 1. */
    public static final float ATTUNE_CARRY_THERMAL = 0.1f, ATTUNE_CARRY_GLASS = 0.7f;
    /** Rites: the power count that is a fully fitted room (vanilla's best is 15), the share of the XP cost it takes off, how much wider it makes the word's band, and the quality a found or bought rite carries. */
    public static final int RITE_POWER_FULL = 15;
    /** Apothic Enchanting rooms: Eterna above 30 per extra rite level, the Quanta share of band gain at 100, the Arcana headroom at 100 (placeholders). */
    public static final int ROOM_ETERNA_PER_LEVEL = 14, ROOM_ARCANA_OVER = 10;
    public static final float ROOM_QUANTA_BAND = 0.5f;
    public static final float RITE_POWER_COST_CUT = 0.4f, RITE_POWER_BAND_GAIN = 0.5f, RITE_FOUND_QUALITY = 0.5f, RITE_BOOK_QUALITY_SPREAD = 0.3f, RITE_BOOK_QUALITY_CAP = 0.8f;
    /** The most a rite's quality lifts a level to (five bands, as treatise notes read). */
    public static final int RITE_MAX_LEVEL = 5;

    /** The highest level any write can hold: past {@link #RITE_MAX_LEVEL} only while Apotheosis' enchanting (Eterna above 30) is loaded. */
    public static int riteCeiling() {
        return io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicRoom.loaded() ? RITE_MAX_LEVEL + 5 : RITE_MAX_LEVEL;
    }
    /** Flame a handle burns the wielder at when its material has no flame temperature of its own, Tu. */
    public static final float ENCHANT_BURN_FALLBACK_TU = 500f;
    /** Placeholder [OPEN]. The spread of an as-built axis around its aim, as a share of the axis's range: a clean forging, a hand-laid part, and a forging far off its work. */
    public static final float AXIS_ERROR_GOOD = 0.04f, AXIS_ERROR_LAID = 0.04f, AXIS_ERROR_POOR = 0.25f;
    /** Placeholder [OPEN]. The spread of an as-built axis a bench work session earns: the best play (all three games well) and the sloppiest ({@code WorkSession#spread}). */
    public static final float AXIS_ERROR_BEST = 0.01f, AXIS_ERROR_SLOPPY = 0.10f;
    /** Placeholder [OPEN]. A piece laid along one axis at the bench: that axis's share of the spread, and every other axis's. */
    public static final float ALONG_SPREAD = 0.5f, ACROSS_SPREAD = 1.25f;
    /** Placeholder [OPEN]. The clamp at a bench work session: a loose hold shifts a share of each blow; a firm clamp holds it and wicks heat away, cooling the stock faster. */
    public static final float CLAMP_LOOSE_WOBBLE = 0.06f, CLAMP_FIRM_WOBBLE = 0.0f, CLAMP_FIRM_COOLING = 1.6f;
    /** Placeholder [OPEN]. An Auto bench session on stock overshoots the work by this share of what the form needs (the surplus runs into the next form). */
    public static final float AUTO_OVERSHOOT = 0.2f;
    /** Placeholder [OPEN]. How far the work ratio may stray from 1 before the spread is the poor one, and the spread each flaw adds (share of range). */
    public static final float AXIS_ERROR_RATIO_SPAN = 0.5f, AXIS_ERROR_PER_FLAW = 0.02f;
    /** Placeholder [OPEN]. A {@code length} axis (cm): metres of reach per unit beyond its default, and the share of that the centre of mass moves. */
    public static final float AXIS_LENGTH_M_PER_UNIT = 0.01f, AXIS_LENGTH_CENTRE_SHARE = 0.5f;
    /** Placeholder [OPEN]. A {@code width} axis scales strike by the square root of its ratio, kept within these. */
    public static final float AXIS_WIDTH_STRIKE_MIN = 0.8f, AXIS_WIDTH_STRIKE_MAX = 1.25f;
    /** Placeholder [OPEN]. Pierce resistance is {@code raw / (raw + this)} of the plate's share x cover x window, so more plate always turns more aside and none reaches all. */
    public static final float PIERCE_RESIST_HALF = 0.67f;
    /** Placeholder [OPEN]. How much of the whole pierce resistance each worn slot carries: chest, legs, head, feet (they sum to 1). */
    public static final float PIERCE_WEIGHT_CHEST = 0.4f, PIERCE_WEIGHT_LEGS = 0.3f, PIERCE_WEIGHT_HEAD = 0.2f, PIERCE_WEIGHT_FEET = 0.1f;
    /** Placeholder [OPEN]. Heat damage a second per point of fire conduction summed over the worn pieces, while the wearer burns or stands in lava. */
    public static final float FIRE_SOAK_PER_CONDUCT = 0.5f;
    /** Placeholder [OPEN]. Ticks between a burning wearer's armour soaking heat in (and hurting). */
    public static final int FIRE_SOAK_INTERVAL = 20;

    /** Pressure vessel: half the block's side in cm, the cube's volume in mB, and the wall (cm) the reference density is quoted at. */
    public static final float TANK_HALF_CM = 50f, TANK_CUBE_MB = 1000f, TANK_REF_WALL_CM = 5f;
    /**
     * Pu a shell holds per unit of yield strength times wall over inner radius, for a cylinder. Fitted so a 5 cm steel cylinder
     * danger line lands on the old fixed vessel's 5 Pu (steel's yield strength is 15).
     */
    public static final float TANK_PU_PER_STRESS = 3f;
    /** The critical pressure over the danger one: the old vessel's 7 over 5. */
    public static final float TANK_CRITICAL_OVER_DANGER = 1.4f;

    /** Heat exchanger: the tube area (percent of the wall) the fixed block's conductance was quoted at. */
    public static final float EXCHANGER_REF_AREA = 50f;
    /** Gas tank: cubes of gas a bottle holds, and mB of gas per Pu per cube (the old 16000 mB at 1500 mB per Pu). */
    public static final float GAS_TANK_ROOMS = 16f, GAS_TANK_MB_PER_ROOM_PU = 1.5f;
    /** Water wheel: the diameter (cm) and bucket count the fixed wheel stands for, its Su, RPM per flowing face and inertia, and the density the inertia is quoted at (wood, Mu per mB). */
    public static final float WHEEL_REF_CM = 200f, WHEEL_REF_BUCKETS = 8f, WHEEL_CAPACITY_SU = 256f, WHEEL_RPM_PER_FLOW = 4f,
            WHEEL_INERTIA = 400f, WHEEL_REF_DENSITY = 0.6f;

    /** Thermal store: the wall (cm) the fixed block stands for, its heat mass and leak, and the brick density and conductivity they were quoted at. */
    /** Crucible: heat mass of a two-slot, reference-wall brick crucible, the wall (mm) and volumetric heat (density times specific heat of brick) it is quoted at, and the tank each slot of a crucible holds. */
    public static final float CRUCIBLE_MASS = 25f, CRUCIBLE_REF_WALL_MM = 30f, CRUCIBLE_REF_VOLUMETRIC_HEAT = 1.9f * 0.84f;
    public static final float CRUCIBLE_TANK_MB_PER_SLOT = 648f;
    /** Gas centrifuge: the rotor radius (cm) the machine's quoted minimum speed and load are for. */
    public static final float CENTRIFUGE_REF_CM = 25f;
    /** Column tray: the hole (mm) and pitch (mm) the three decks' quoted efficiency, flow and fouling are for. A smaller hole holds back more and cokes faster; open area (hole over pitch, squared) sets the flow. */
    public static final float TRAY_REF_HOLE_MM = 15f, TRAY_REF_PITCH_MM = 40f;
    /** Heating coil: the wire gauge (percent) and turns a coil draws its quoted amps at, and the drop at which an element turns half its current to heat. */
    public static final float COIL_REF_GAUGE = 50f, COIL_REF_TURNS = 2f, COIL_DROP_HALF = 0.5f;
    /** Linear motor ring: the turns and gauge (percent) it draws its quoted amps at; its push over a magnetic capsule rises with the turns and the core's pull. */
    public static final float RING_REF_TURNS = 4f, RING_REF_GAUGE = 50f;
    /**
     * Placeholder. A burner's bore sets how hot a flame its nozzle holds, beside the fuel it burns (the bore squared): a flame's temperature
     * follows the bore to this power, held within {@code BURNER_BORE_FLAME_RANGE} of the plain nozzle's (a narrow bore quenches its flame against
     * the walls, a wide one keeps it).
     */
    public static final float BURNER_BORE_FLAME_EXP = 0.2f;
    public static final float[] BURNER_BORE_FLAME_RANGE = {0.8f, 1.2f};
    /**
     * Placeholder. A lamp filament's brightness follows its gauge to this power (a thicker filament carries more current and glows more, but
     * draws with the gauge squared, so a thin one gives more light per amp); a ring's push follows its gauge to {@code RING_PUSH_GAUGE_EXP}
     * (a thick wire pushes harder but draws with the gauge squared).
     */
    public static final float LAMP_LIGHT_EXP = 0.5f, RING_PUSH_GAUGE_EXP = 1f;
    public static final float STORE_REF_CM = 20f, STORE_MASS = 1800f, STORE_LEAK = 0.05f, STORE_REF_DENSITY = 1.9f, STORE_REF_CONDUCTIVITY = 0.000175f;
    /** Leyden jar: the plate area (percent) and glass wall (mm) the fixed jar stands for, and its capacitance, leak per tick and burst amps. */
    /** Invented. A radioactive glass ionises the air in a jar: its leak rises by this much per Ru the glass gives (uranium glass, 0.012 Ru, leaks about half as much again). */
    public static final float JAR_IONISATION_LEAK = 40f;
    public static final float JAR_REF_AREA = 50f, JAR_REF_WALL_MM = 4f, JAR_CAPACITY_PACKETS = 10f, JAR_LEAK = 0.002f, JAR_BURST_AMPS = 8f;

    /** Pressure shell addons: how much the bands raise the danger line at best, and the share of the room a relief valve vents per tick. */
    public static final float TANK_BANDS_GAIN = 0.6f, TANK_RELIEF_PER_ROOM = 0.004f;
    /** Heat exchanger fins: the share of a fin metal's conductivity that counts. */
    public static final float FIN_SHARE = 0.6f;
    /** Water wheel rim ring: inertia per unit of ring density. */
    public static final float RING_INERTIA = 120f;
    /** Thermal store: the salt fill's heat mass at the reference density, and the least a lagging can cut the leak to. */
    public static final float STORE_SALT_MASS = 900f, STORE_LAG_FLOOR = 0.2f;
    /** Thermal store salt fill: heat held per mB of fill (density times specific heat, rock salt's 2.16 x 0.88) the salt mass is quoted at, and the specific heat assumed for a fill that states none. */
    public static final float STORE_SALT_VOLUMETRIC_HEAT = 1.9f, STORE_SALT_SPECIFIC_HEAT = 0.5f;
    /** Leyden jar: the current the foil's ampacity is quoted at, and the share of leak an outer sleeve keeps. */
    public static final float JAR_REF_AMPACITY = 8f, JAR_SLEEVE_LEAK = 0.5f;
    /** Leyden jar outer sleeve: the share of leak kept at the lowest band the sleeve insulates (a top-band sleeve keeps {@code JAR_SLEEVE_LEAK}). */
    public static final float JAR_SLEEVE_LEAK_POOR = 1f;

    /** Block addons, by the property a real engineer would pick. Thermal conductivity a plate is judged against (copper's), for the intercooler's take and the regen jacket's saving. */
    public static final float ADDON_REF_CONDUCTIVITY = 0.1f;
    /** Compressor intercooler: the share of the charge's heat a copper plate takes out between stages. */
    public static final float INTERCOOLER_TAKE = 0.5f;
    /** Thruster regen jacket: the share of fuel a copper jacket saves by warming it first. */
    public static final float REGEN_SAVING = 0.25f;
    /** Burner flame holder: the flame temperature gain of a holder that holds {@code FLAME_HOLDER_REF_TU}, and that service temperature (Tu). */
    public static final float FLAME_HOLDER_GAIN = 0.1f, FLAME_HOLDER_REF_TU = 1000f;
    /** Pump volute: the flow gain of a frictionless wall, and the friction (a polished iron's 0.6 is the old 15 per cent) it is judged against. */
    public static final float VOLUTE_GAIN = 0.3f, VOLUTE_REF_FRICTION = 1f;
    /** Hand crank: the bare crank's inertia, what a plate of the reference density adds (capped at {@code CRANK_PLATE_DENSITY_CAP} times it), and that density (iron). */
    public static final float CRANK_BARE_INERTIA = 4f, CRANK_PLATE_INERTIA = 8f, CRANK_REF_DENSITY = 7.8f, CRANK_PLATE_DENSITY_CAP = 2f;
    /** Electromagnet yoke: the pull a lossless magnetic yoke adds, and the core loss at which it adds none. */
    public static final float YOKE_GAIN = 0.3f, YOKE_REF_CORE_LOSS = 0.2f;
    /** Galvanic cell cathode: the current a cathode one reference gap (volts of electrode potential, zinc to copper) above the anode adds, and the most gaps that count. */
    public static final float CATHODE_GAIN = 0.25f, CATHODE_REF_GAP = 1.1f, CATHODE_GAP_CAP = 1.5f;
    /** Lamp ballast: the surge margin a ballast of the reference heat capacity (Work per Tu per mB) adds. */
    public static final float BALLAST_GAIN = 0.3f, BALLAST_REF_HEAT_CAPACITY = 4f;
    /** Flywheel bearing: the drag left by a frictionless bearing, and what each unit of sliding friction adds. */
    public static final float BEARING_DRAG_FLOOR = 0.4f, BEARING_DRAG_PER_FRICTION = 0.5f;
    /** Pressure shell relief valve: the share of vent a valve seat of no corrosion resistance loses (it sticks and weeps). */
    public static final float VALVE_CORROSION_LOSS = 0.4f;
    /** Belt cleat: the friction a cleat grips with is judged against this (wood's 0.4 to iron's 0.6), within the lowest and highest share of the cleat's grip. */
    public static final float CLEAT_REF_FRICTION = 0.5f, CLEAT_GRIP_MIN = 0.5f, CLEAT_GRIP_MAX = 1.5f;
    /** Hand tools: a handle weaker than this yield strength (wood's) lowers the tool's life by the share per missing unit, and a stronger one raises it, within the span. */
    public static final float HANDLE_REF_YIELD = 2f, HANDLE_LIFE_SPAN = 0.2f;

    // --- fit: a blueprint is a specification, a part is judged against it --------------------

    /** Share of each axis's range a hand-fitted part (no blueprint) may be off its mate before the fit takes a flaw. */
    public static final float FIT_TOLERANCE_HAND = 0.20f;
    /** The same, for a part built to a blueprint. */
    public static final float FIT_TOLERANCE_BLUEPRINT = 0.05f;
    /** Overshoot past the tolerance, in shares of the axis range, that gives a part its full fit flaw: the flaw grows linearly to here and stops. */
    public static final float FIT_FLAW_FULL_OVERSHOOT = 0.30f;
    /** Share of joint strength a full fit flaw costs. */
    public static final float FIT_JOINT_LOSS_CAP = 0.30f;
    /** A material this far below a drawn material's yield strength, hardness or conductivity is still clean. */
    public static final float FIT_FLOOR_SLACK = 0.15f;
    /** A material within this share of the drawn material's density keeps the mass the drawing predicts. */
    public static final float FIT_DENSITY_BAND = 0.25f;
    /** A gun's spread grows by this per share of fit lost. */
    public static final float FIT_SPREAD_PER_LOSS = 2f;
    /** The least the fit figure and the durability head start fall to. */
    public static final float FIT_MIN = 0.5f, HEAD_MIN = 0.5f;
    /** Share of the durability head start lost when every axis is out of tolerance (scaled by the out share). */
    public static final float HEAD_OUT_LOSS = 0.25f;
    /** Start condition per fastener level above (or, negative, short of) the floor, for both figures. */
    public static final float START_PER_LEVEL = 0.05f;
    /** Fastener levels a blueprint's presence counts as. */
    public static final int START_BLUEPRINT_LEVELS = 1;
    /** Width of the start-condition swing a minigame score of 0 to 1 gives, centred on 0.5 (so a perfect play adds half of it). */
    public static final float START_MINIGAME_SPAN = 0.10f;
    /** A machine's start condition from a minigame score of 0 and of 1: poor play starts it a fifth worn, good play a fifth above new (a buffer that wear spends first). */
    public static final float START_MACHINE_LOW = 0.8f, START_MACHINE_HIGH = 1.2f;
    /** Start-condition levels lost when a hammer falls short of a recipe's {@code hammer_strength} by the most a craft allows (half of it); in between, in proportion. */
    public static final int START_HAMMER_SHORT_LEVELS = 2;
    /** The share of a recipe's {@code hammer_strength} a hammer may fall short by; past it the craft is physically impossible and refused. */
    public static final float HAMMER_SHORT_REFUSE = 0.5f;

    /** Torque minigame: the most pulls one assembly plays (one per fastener spent, so a long fastener list is capped). */
    public static final int TORQUE_MAX_PULLS = 8;
    /** Torque minigame: half the width of the green band (share of the gauge) for a quality-0 fastener, and what each quality level adds. */
    public static final float TORQUE_BAND_BASE = 0.045f, TORQUE_BAND_PER_QUALITY = 0.012f;
    /** Torque minigame: how far past the band the thread-strip zone runs (share of the gauge); held past it, the thread strips. */
    public static final float TORQUE_STRIP = 0.12f;
    /** Torque minigame: ticks of holding to wind the gauge from empty to full (about two seconds). */
    public static final int TORQUE_WIND_TICKS = 42;
    /** Ratchet: the torque (share of the gauge) a pawl of no strength slips at, and what a perfect one adds; past it the pawl clicks over and the torque stops climbing. */
    public static final float RATCHET_SLIP_BASE = 0.4f, RATCHET_SLIP_GAIN = 0.75f;
    /** Ratchet: the share of the band's drift between pulls a ratchet takes out (the steadier band), and the share of the last pull's torque it keeps for the next (no regrip). */
    public static final float RATCHET_STEADY = 0.6f, RATCHET_CARRY = 0.5f;
    /** Rivet (upset) minigame: the most strikes one assembly plays (one per rivet spent). */
    public static final int UPSET_MAX_STRIKES = 8;
    /** Rivet minigame: half the band width for a quality-0 rivet, and what each quality level adds. */
    public static final float UPSET_BAND_BASE = 0.05f, UPSET_BAND_PER_QUALITY = 0.012f;
    /** Rivet minigame: band width multiplier for the softest and the hardest metal. */
    public static final float UPSET_SOFT_MULT = 1.4f, UPSET_HARD_MULT = 0.7f;
    /** Rivet minigame: how much further up the gauge the band sits for the hardest metal. */
    public static final float UPSET_HARD_SHIFT = 0.12f;
    /** Rivet minigame: how far past the band the head splits (share of the gauge). */
    public static final float UPSET_SPLIT = 0.12f;
    /** Rivet minigame: ticks of holding to raise the hammer from empty to full. */
    public static final int UPSET_WIND_TICKS = 34;
    /** Rivet minigame: the fewest ticks one strike can honestly take. */
    public static final int UPSET_MIN_STRIKE_TICKS = 12;
    /** Torque minigame: the fewest ticks one pull can honestly take; a result sent sooner than pulls times this scores nothing. */
    public static final int TORQUE_MIN_PULL_TICKS = 14;

    /** Fitting minigame: the most pieces one assembly plays (the grid has nine slots). */
    public static final int FIT_MAX_PIECES = 9;
    /** Fitting minigame: the fewest ticks seating one piece can honestly take; a result sent sooner than pieces times this scores nothing. */
    public static final int FIT_MIN_SEAT_TICKS = 6;
    /** Fitting minigame: how much one mis-seat costs, in pieces: the score is pieces over pieces plus this times the mis-seats. */
    public static final float FIT_MISSEAT_WEIGHT = 1.5f;
    /**
     * Placeholder. St a machine head can land per Mu of head per unit of its edge competence (the square root of
     * hardness times strength, less what brittleness costs it): St of a blow is the head's, never the
     * machine's. An iron head of four ingots (about 3.9 Mu, competence about 6.9) comes to 24 St, the ceiling
     * the Hammer and the Press had before heads existed.
     */
    public static final float HEAD_ST_PER_MU_COMPETENCE = 0.88f;

    /**
     * Placeholder. How a machine head's wear per unit of misuse follows its figures against an iron head of the same shape
     * ({@link HeadWear}): the wear is scaled by (iron's over the head's) edge toughness to {@code HEAD_WEAR_TOUGHNESS_EXP}, durability to
     * {@code HEAD_WEAR_DURABILITY_EXP} and mass to {@code HEAD_WEAR_MASS_EXP} (a tougher, longer-lived, heavier head takes the same
     * misuse with less loss), and by one plus {@code HEAD_WEAR_CORROSION} of what it lacks of corrosion resistance (a pitted edge
     * gives way sooner), all held within {@code HEAD_WEAR_RANGE} (least, most) of iron's.
     */
    public static final float HEAD_WEAR_TOUGHNESS_EXP = 0.5f, HEAD_WEAR_DURABILITY_EXP = 0.5f, HEAD_WEAR_MASS_EXP = 0.25f, HEAD_WEAR_CORROSION = 0.5f;
    public static final float[] HEAD_WEAR_RANGE = {0.2f, 5f};
    /** The material a head is measured against for its wear. */
    public static final String HEAD_WEAR_REFERENCE = "feedback:iron";

    /**
     * Placeholder. The most St of an ordinary blow ({@code HandSwing.BLOW}) a hand tool's head can carry, per Mu of
     * tool times the head's competence. The arm sets the blow and the head only has to carry it
     * ({@code ModularHandTool}: the head's figure is a share of the ordinary blow, capped at 1), so a better head
     * never lifts a hand over the hard gate steel stands behind. Fitted so a cobblestone head of four cells on a
     * stick (about 1.35 Mu, competence 5.5) comes to 3.75 St, a quarter over the 3 an ordinary blow asks, and a light
     * or soft head (bone, copper) falls short of it and lands a smaller share of every swing.
     */
    public static final float HAND_ST_PER_MU_COMPETENCE = 0.5f;

    /** Placeholder. The most points of wear one act at the stonecutter costs a saw: stock this many times harder than the saw's edge (or more) wears it this much. */
    public static final int SAW_MAX_WEAR = 8;

    // --- construction options of hand tools and shears ----------------------------------------

    /** Invented. Shears: how a blade pair's length moves the clip. Coarse work (wool, leaves) goes as length to this power (a bigger bite per snap); fine work (cobweb, vines) goes as length to minus this power (control). */
    public static final float SHEARS_CLIP_EXPONENT = 0.5f;
    /** Invented. Shears: blocks of interaction range per whole length over the default blade. */
    public static final float SHEARS_REACH_PER_RATIO = 0.6f;
    /** Invented. Shears: share of its life a pivot pair keeps with no pin through it. */
    public static final float SHEARS_NO_PIN_HOLD = 0.4f;

    /** Invented. Screwdriver: fastener levels a tip shape gains or loses against the fastener it is set in (cross on a screw, hex on a bolt) and what a shaft a whole length over the default adds (it reaches the seat square). */
    public static final float DRIVER_SHAFT_LEVELS_PER_RATIO = 1.5f;
    /** Invented. Screwdriver: wear a craft costs per whole length of shaft over the default (a long shaft twists and tires). */
    public static final float DRIVER_SHAFT_WEAR_EXPONENT = 1.5f;

    /** Invented. File: tool marks (0 smooth to 1 gouged) a coarse stroke leaves and a smooth one burnishes away; the marks at which a part reads one flaw worse. */
    public static final float FILE_MARKS_FLAW_AT = 0.5f;

    /** Invented. Spoon: bowl depth's effect on scooping (skim and taste) against stirring: scoop goes as depth to this power, stir as depth to minus it. */
    public static final float SPOON_DEPTH_EXPONENT = 0.5f;
    /** Invented. A use released inside this many ticks is a tap (a skim); held longer it is a stir. */
    public static final int SPOON_TAP_TICKS = 6;

    /** Invented. The volume of the reference spoon (bowl and handle), mB: the spoon whose stir and skim figures are as written. A bigger bowl does proportionally more. */
    public static final float SPOON_REF_BOWL_MB = 155f;

    /** Invented. Ticks of stirring per point of spoon wear. */
    public static final int POT_STIR_WEAR_TICKS = 100;

    /** Invented. Share of a pot's excess heat that reaches the hand through a spoon handle, as {@link FTuning#TONGS_EXPOSURE} is for tongs. */
    public static final float SPOON_EXPOSURE = 0.5f;

    /** Invented. A dish on a warming container (blaze rod) is held at this heat, in Tu: warm, under the point a bare hand feels pain. */
    public static final Tu WARMING_HOLD_TU = new Tu(70f);

    /** Invented. A dish whose container has the featherlight perk (breeze rod) takes this share of the eating time. */
    public static final float DISH_FEATHER_EAT_SCALE = 0.6f;

    /**
     * Invented. The adjectives a dish earns from its figures (dish spec 5): blended water over soggy or under dry, fat share
     * over rich, hunger per litre of container over dense or under light, the strongest compound's concentration over bright
     * or under bland. Each is glossed on Shift from the constant that decides it.
     */
    public static final float DISH_SOGGY_MOISTURE = 0.8f;

    public static final float DISH_DRY_MOISTURE = 0.45f;

    public static final float DISH_RICH_FAT = 0.25f;

    public static final float DISH_DENSE_HUNGER_PER_LITRE = 16f;

    public static final float DISH_LIGHT_HUNGER_PER_LITRE = 8f;

    public static final float DISH_BRIGHT_COMPOUND = 0.25f;

    public static final float DISH_BLAND_COMPOUND = 0.05f;

    public static final float DISH_HUNGER_PER_LITRE = 20f;

    public static final float DISH_EAT_BASE_SECONDS = 0.6f;

    public static final float DISH_EAT_SECONDS_PER_LITRE = 1f;

    /** Invented. How much shorter a dish takes to eat per level of cut on its food parts (sliced 1, minced 2): small pieces go down quicker. */
    public static final float DISH_EAT_CUT_SCALE = 0.12f;

    /** Invented. The water in a pot serving poured into a dish (a ladle of broth or stew): wet, but not all water. */
    public static final float SERVING_MOISTURE = 0.9f;
    /** The bowl of stew a drawing's soup serving is read as (a ladled serving carries its own state, a drawing has none): hunger points and saturation, those of a bowl of mushroom stew. */
    public static final float SERVING_REF_HUNGER = 6f, SERVING_REF_SATURATION = 7.2f;

    /**
     * Invented. Moisture migration (dish spec 2.3): across each neighbouring pair of food parts this share of the gap in water
     * moves from the wetter to the drier (conserved: the dish's blend does not change), times the container's seal scale. A
     * part under {@link #DISH_DRY_MOISTURE} next to one over {@link #DISH_SOGGY_MOISTURE} is soaked and feeds {@link #SOAK_SCALE}
     * of its hunger and saturation.
     */
    public static final float MIGRATION = 0.5f;

    public static final float SOAK_SCALE = 0.85f;

    /** Invented. How much of a serving one coat of sauce is. */
    public static final float SAUCE_COAT = 0.5f;

    /** Invented. The most sauce a dish takes before it is drenched, in servings (four coats). */
    public static final float SAUCE_MAX_SHARE = 2f;

    /** Invented. The water a sauce lays on each food it touches (coats times its water share, less what its fat keeps out, over the foods it touches): a dry food is rescued from this on, bread or dough goes soggy from {@link #SAUCE_SOGGY_WET}. */
    public static final float SAUCE_RESCUE_WET = 0.15f, SAUCE_SOGGY_WET = 0.5f;

    /** Invented. A food coated in fat passes only the rest of its water to the foods it touches; it still counts as soaked by a wet one only while it passes more than this share. */
    public static final float SAUCE_SOAK_PASS = 0.5f;

    /** Invented. A sauce splits on a dish warmer than {@link #SAUCE_SPLIT_TU} when more than this share of its hold is emulsion. */
    public static final float SAUCE_SPLIT_BOUND = 0.5f;

    /** Invented. A sauce with more than this share of its mix as fat nothing holds has split. */
    public static final float SAUCE_SPLIT_LOOSE = 0.25f;

    /** Invented. Shares of fat one share of an emulsifier can hold. */
    public static final float SAUCE_BINDER_FAT = 2f;

    /** Invented. Shares of the mix a beating at strength 1 takes into emulsion in a second. */
    public static final float SAUCE_BEAT_PER_SECOND = 0.15f;

    /** Invented. A coat with less water than this share is oil. */
    public static final float SAUCE_OIL_WATER = 0.05f;

    /** Invented. Hold a share of emulsified fat gives the mix. */
    public static final float SAUCE_EMULSION_HOLD = 1.5f;

    /** Invented. Servings a sauce bottle holds. */
    public static final float SAUCE_BOTTLE_SERVINGS = 2f;

    /** Invented. A held bottle pours a quarter coat every this many ticks, so a second pours one coat. */
    public static final int SAUCE_POUR_TICKS = 5;

    public static final float SAUCE_POUR_STEP = SAUCE_COAT / 4f;

    /** Invented. Servings of sauce under which nothing is left to draw or pour. */
    public static final float SAUCE_LEAST = 0.001f;

    /** Invented. The heat in Tu over which an emulsion splits into fat and water. */
    public static final Tu SAUCE_SPLIT_TU = new Tu(70f);

    public static final float SPILL_SHARE = 0.34f;

    public static final float CUT_FIBRE_LOSS_PER_LEVEL = 0.25f;

    public static final float CUT_EVEN_CV = 0.15f;

    public static final float CUT_MIXED_CV = 0.4f;

    /** Invented. The knife's feel: grain lines every this many line units, how hard fibre pulls a stroke to the nearest one (at fibre 1), and how far fat lets it slide on. */
    public static final int CUT_GRAIN = 125;

    public static final float CUT_GRAIN_PULL = 0.8f;

    public static final float CUT_FAT_SLIDE = 60f;

    /** Invented. The most cut marks a knife pass can place on a piece. */
    public static final int CUT_MAX_MARKS = 5;

    /** Invented. Ticks a mark may be placed no faster than (the server refuses a result sent quicker than that), and the slack for the begin packet's travel. */
    public static final int CUT_TICKS_PER_MARK = 4;

    public static final int PREP_SLACK_TICKS = 10;

    /**
     * Invented. The knead ({@code docs/specs/feedback_food_spec.md} 6): one sample every {@link #KNEAD_STEP_TICKS} ticks of how hard
     * the dough is pressed, 0..100, at most {@link #KNEAD_MAX_SAMPLES} (the session length) and at least {@link #KNEAD_MIN_SAMPLES}.
     * Per sample at full press: gluten builds {@link #KNEAD_GLUTEN} (less the more water {@link #KNEAD_STICKY} and fat
     * {@link #KNEAD_FAT_GLUTEN} hold, and less the more tense the dough {@link #KNEAD_TENSE_RESIST}); tension builds
     * {@link #KNEAD_TENSION} by the square of the press (more with fibre {@link #KNEAD_FIBRE_TENSION}, less with fat
     * {@link #KNEAD_FAT_TENSION}) and rests away {@link #KNEAD_REST} by the slack of the press (slower with fibre
     * {@link #KNEAD_FIBRE_REST}). Tension past the tear limit ({@link #KNEAD_TEAR} scaled by {@link #KNEAD_TEAR_DRY} to
     * {@link #KNEAD_TEAR_WET} with moisture, so dry dough tears sooner) piles up overwork; {@link #KNEAD_TOUGH_OVER} of it is
     * tough. Otherwise gluten under {@link #KNEAD_GOOD_AT} is crumbly, over {@link #KNEAD_GLOSSY_AT} with the dough rested
     * back under {@link #KNEAD_RELAXED} is glossy, else good. The baked loaf's hunger and saturation scale by class; dough
     * nobody kneaded bakes at {@link FTuning#KNEAD_UNKNEADED_SCALE}, the unskilled floor.
     */
    public static final int KNEAD_STEP_TICKS = 2, KNEAD_MAX_SAMPLES = 300, KNEAD_MIN_SAMPLES = 10;

    public static final float KNEAD_GLUTEN = 0.02f, KNEAD_STICKY = 0.8f, KNEAD_FAT_GLUTEN = 0.5f, KNEAD_TENSE_RESIST = 0.6f;

    public static final float KNEAD_TENSION = 0.024f, KNEAD_FIBRE_TENSION = 1.0f, KNEAD_FAT_TENSION = 0.5f;

    public static final float KNEAD_REST = 0.03f, KNEAD_FIBRE_REST = 0.8f;

    public static final float KNEAD_TEAR = 1.0f, KNEAD_TEAR_DRY = 0.6f, KNEAD_TEAR_WET = 1.4f, KNEAD_TOUGH_OVER = 0.5f;

    public static final float KNEAD_GOOD_AT = 0.5f, KNEAD_GLOSSY_AT = 0.85f, KNEAD_RELAXED = 0.35f;

    /** Invented. The share of the samples' ticks the server insists have passed (the rest is allowance for a lagging server), so a knead cannot be sent faster than it could be played. */
    public static final float KNEAD_TIME_SHARE = 0.8f;

    /**
     * Invented. Shingling, the hand version of hammering a bloom into iron (docs/dev/modular.md, Shingling): a billet is a unit square
     * holding a few slag pockets per slag grade; one blow shifts a pocket by its landed force over the slag's viscosity, no further than
     * the footprint. A bloom is done when at most this share of its pockets is left; a heavy blow splits a bloom whose delivered work
     * per blow tops its density times the split figure, and each split loses a ninth of the metal.
     */
    public static final int SHINGLE_POCKETS_BASE = 3, SHINGLE_POCKETS_PER_SLAG = 3;

    public static final float SHINGLE_DONE_SHARE = 0.2f, SHINGLE_FOOTPRINT = 0.22f, SHINGLE_PUSH = 0.05f, SHINGLE_SPLIT_PER_DENSITY = 1.1f;

    /** Invented. Ticks a session may run past its slag's cool-down, and the longest one (a hearth holds the heat; this is the cap). */
    public static final int SHINGLE_MAX_TICKS = 600;

    /** Invented. Tu above the slag's melting point over which the pockets run at full speed; closer to it they creep. */
    public static final float SHINGLE_FLUID_RANGE_TU = 150f;

    /** Invented. Pockets leaked for each bloomery slag dropped. */
    public static final int SHINGLE_LEAK_PER_SLAG = 3;

    /** Invented. A bloom held above this Tu scales away: this many ticks of it in one session burn it to burnt iron. */
    public static final float SHINGLE_SCALE_TU = 1400f;

    public static final int SHINGLE_BURN_TICKS = 120;

    /** Invented. Each unfinished return costs this many sixteenths (nuggets) of the iron to scale; nine of them burn the bloom. */
    public static final int SHINGLE_SCALE_LIMIT = 9;

    /** Rounds in a burst. */
    public static final int GUN_BURST_ROUNDS = 3;

    /**
     * Placeholder. Hot-dip overrun: a coat total past {@link MachineTuning#PLATING_SPALLS_ABOVE_QU} is dwell the part should not have had.
     * Each this many Qu of overrun leaves the wear part one more forging flaw (a brittle intermetallic layer); past
     * {@link #HOT_DIP_DISSOLVE_ABOVE_QU} of overrun every further dip also eats {@link #HOT_DIP_DISSOLVE_WORK} of the part's
     * thickness (the {@code work} dimension, so it thins and lightens as an over-hammered part does) until it reaches
     * {@link #HOT_DIP_SCRAP_WORK} and is scrap.
     */
    public static final float HOT_DIP_FLAW_PER_QU = 0.5f;

    public static final float HOT_DIP_DISSOLVE_ABOVE_QU = 1.5f;

    public static final float HOT_DIP_DISSOLVE_WORK = 0.4f;

    public static final float HOT_DIP_SCRAP_WORK = 3f;

    /**
     * Placeholder. Wall area of the three frames, in blocks of housing: how much of a housing's conductivity each can shed
     * through. A frame's heat grows with its throughput, so its area grows with it.
     */
    public static final float FRAME_AREA_SMALL = 1f, FRAME_AREA_MEDIUM = 5f, FRAME_AREA_LARGE = 12f;

    /**
     * Placeholder. Conductance of the housing to air, Work/tick per Tu, per block of wall area per unit of the housing
     * material's {@code thermal.conductivity} (iron 0.02): a finned large iron frame sheds 10 Work a tick per Tu.
     */
    public static final float MACHINE_SHED_PER_CONDUCTIVITY = 42f;

    /** Placeholder. Length of conductor, in blocks of cable (the unit of a material's {@code electrical.drop}), per cell of wire in a winding: its loss is amps squared x drop x this. */
    public static final float WINDING_BLOCKS_PER_CELL = 0.5f;

    /** Invented. The share of a glove's exposure that is left when an insulating lining sits against the hand (a gauntlet's lining role). */
    public static final float GLOVE_LINING_SHARE = 0.5f;
    /** Invented. The conductivity ({@code workPerTickPerTu}) of the lining that leaves exactly {@link #GLOVE_LINING_SHARE} of a glove's exposure: wool's. A lining conducting twice as much leaves twice the share. */
    public static final float LINING_REF_CONDUCTIVITY = 1.25e-5f;

    /**
     * Invented. A shield as a thermal sink. A point of blocked damage
     * is this much Work ({@code SHIELD_WORK_PER_DAMAGE}); this share of it stays in the face
     * ({@code SHIELD_HEAT_FRACTION}); the face's thermal mass is its baked mass times
     * {@code SHIELD_THERMAL_MASS_PER_MU} (the gun's figure, for the same lack of a specific heat);
     * it sheds {@code SHIELD_COOLING_WORK_PER_TICK} of Work a tick over that mass, so a heavy face
     * cools slowly. Tuned so a six-point blow warms a steel-faced shield a couple of Tu and a thin
     * wooden one ten times that.
     */
    public static final float SHIELD_WORK_PER_DAMAGE = io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.WORK_PER_DAMAGE, SHIELD_HEAT_FRACTION = 0.5f,
            SHIELD_THERMAL_MASS_PER_MU = 3f, SHIELD_COOLING_WORK_PER_TICK = 2.25f;

    /**
     * Invented. Capacity holds in full up to this share of the way from the room to the face's
     * softening point, falls linearly to {@code SHIELD_SOFTEN_FLOOR} of itself at it, and past it a
     * blow wears the shield {@code SHIELD_HOT_WEAR_MULT} times as hard.
     */
    public static final float SHIELD_SOFTEN_ONSET = 0.5f, SHIELD_SOFTEN_FLOOR = 0.25f, SHIELD_HOT_WEAR_MULT = 2f;

    /**
     * Invented. What a face's hardness does for it ({@code ShieldHeat.resist}): the square root of its hardness over iron's
     * ({@code SHIELD_REF_HARDNESS}), kept within {@code SHIELD_RESIST_MIN..MAX}. A blow wears the shield by the inverse of it
     * (the work is the blow's, the hardness decides how much of it the face takes as wear), and the softening onset moves by it, up to
     * {@code SHIELD_SOFTEN_ONSET_MAX} of the way to the softening point. A blow of more than {@code SHIELD_CHIP_SLACK} Work per point of
     * the face's edge toughness also chips it, a point per multiple, to {@code CHIP_MAX}.
     */
    public static final float SHIELD_REF_HARDNESS = 8f, SHIELD_RESIST_MIN = 0.5f, SHIELD_RESIST_MAX = 2f, SHIELD_SOFTEN_ONSET_MAX = 0.9f,
            SHIELD_CHIP_SLACK = 20f;

    /** Invented. Ticks a fire's contact draws a face towards its temperature per blow or fire tick (fire damage lands about every 10). */
    public static final int SHIELD_FIRE_TICKS = 10;

    /** Invented. The share of a shield face's excess over the room the hand feels through its strap ({@link FTuning#GLOVE_EXPOSURE}'s way of saying it). */
    public static final float SHIELD_GRIP_EXPOSURE = 0.25f;

    /** Placeholder. Wither ticks a radiant strike gives per level, and glow ticks. */
    public static final int RADIANT_WITHER_TICKS_PER_LEVEL = 60, RADIANT_GLOW_TICKS = 100;

    /** Placeholder. A telescope: the base durability, the blur ceiling, and the power a lens holds sharp per unit of its refractive index above 1 (blur is power over this times that excess, so glass at 1.52 is 0.3 blur at about 11x). */
    public static final float TELESCOPE_BASE_DURABILITY = 200f, TELESCOPE_BLUR_MAX = 1f, TELESCOPE_SHARP_POWER_PER_BEND = 70f;

    /** Placeholder. A respirator's filter bed (cm) at which its floor is halfway down: depth over depth plus this. */
    public static final float RESPIRATOR_BED_HALF_CM = 4f;
    /** Placeholder. The thinnest air (a lung's share of sea level) the deepest possible bed reaches; a shallow bed works down to nearly the unaided threshold. */
    public static final float RESPIRATOR_FLOOR_MIN = 0.02f;
    /** Placeholder. Running ticks of thin air a filter bed lasts per cm of depth (1200 ticks is a minute). */
    public static final float RESPIRATOR_FILTER_TICKS_PER_CM = 3600f;
    /** Placeholder. Share of sprint speed a filter takes per cm of bed, to a ceiling. */
    public static final float RESPIRATOR_DRAG_PER_CM = 0.02f, RESPIRATOR_DRAG_MAX = 0.2f;
    /** Placeholder. A cylinder's wall (mm) times its metal's strength at which its rating is halfway to full. */
    public static final float RESPIRATOR_RATING_HALF = 6f;
    /** Placeholder. mB of air a cylinder at full rating holds. */
    public static final float RESPIRATOR_AIR_MB_MAX = 6000f;
    /** Placeholder. Wear points of a mask with no filter (the cylinder drains instead; the mask only wears from misuse). */
    public static final int RESPIRATOR_BASE_DURABILITY = 600;
    /** Placeholder. mB of air a tank mask draws each tick while the air outside is too thin. */
    public static final int RESPIRATOR_DRAW_MB_PER_TICK = 1;

    // --- shrink fits and bonded joins ----------------------------------------------------------

    /** Invented. The least interference strain at which a ring goes over a part: steel about 85 Tu above the room. */
    public static final float SHRINK_MIN_STRAIN = 0.001f;
    /** Invented. The interference at which a fit is as tight as it gets: steel about 500 Tu above the room. */
    public static final float SHRINK_FULL_STRAIN = 0.006f;
    /** Invented. Share a full hoop adds to a barrel's chamber rating. */
    public static final float SHRINK_CHAMBER_GAIN = 0.4f;
    /** Invented. Share a full hoop adds to a pressure shell's danger and critical lines. */
    public static final float SHRINK_LINES_GAIN = 0.35f;
    /** Invented. Litres of metal in a hoop, for what it adds to a gun's mass. */
    public static final float SHRINK_RING_LITRES = 0.15f;
    /** Invented. Share of a tool's wear a full collar turns away, and the share a wholly loose one adds. */
    public static final float COLLAR_WEAR_SAVED = 0.4f, COLLAR_LOOSE_WEAR = 0.5f;
    /** Invented. Tu over the haft's burning point per flaw a hot collar chars into it. */
    public static final float COLLAR_CHAR_TU_PER_FLAW = 200f;
    /** Invented. Share of a gun's condition a shot with a wholly loose hoop costs. */
    public static final float SHRINK_LOOSE_SHOT_WEAR = 0.002f;
    /** Invented. Share of the danger line above which a loose shell hoop works the shell, and the condition it costs a second there. */
    public static final float SHRINK_LOOSE_LOAD = 0.5f, SHRINK_LOOSE_WEAR_PER_SECOND = 0.001f;
    /** Invented. Strain a bonded join stands without harm: steel against aluminium about 200 Tu of swing. */
    public static final float BOND_FREE_STRAIN = 0.0022f;
    /** Invented. Share of condition lost per unit of strain past what a join stands: steel against aluminium over 600 Tu, about 3.5%. */
    public static final float BOND_WEAR_PER_STRAIN = 8f;
    /** Invented. How much faster a coat loses its share than a part its condition. */
    public static final float BOND_COAT_SHARE = 3f;
    /** Invented. Tu a join must fall from its peak before the next rise is a new swing. */
    public static final float BOND_CYCLE_RESET_TU = 50f;
    /** The condition a join's wear never takes an item under. */
    public static final float BOND_CONDITION_FLOOR = 0.1f;
}
