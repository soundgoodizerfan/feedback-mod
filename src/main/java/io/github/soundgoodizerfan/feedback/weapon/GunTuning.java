// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/**
 * Tuning constants for the weapon code.
 * Every figure is a placeholder or invented unless its comment says it comes from the slice design.
 */
public final class GunTuning {

    private GunTuning() {
    }

    // --- Gun design (docs/specs/feedback_guns_spec.md sections 2 and 3, step 1) ----------------------------

    // Every figure here is a placeholder. Material figures are not here: they are
    // the material's own (material/*.json). Pressure is Pu and shares a scale with a material's
    // yield strength, which is what lets a chamber's rating be read straight off the metal.
    /** Peak chamber pressure of the propellant in a full case, in Pu. Black powder; the figure a propellant material takes over (spec 3.6). */
    public static final float GUN_PROPELLANT_PEAK_PU = 3f;

    /**
     * A powder's figures by what went in ({@link Powder}): the stock mix gives the powder material's own figures. The reference mix is the powder material's own {@code powder} block. A fuel's heat scales strength, its burn time the speed (to the
     * fourth root), a burn promoter's share (sulfur) speeds it; factors clamp to a band, figures snap to quarter steps so close mixes stack, and the
     * words call a figure fast or strong at 1.25 times stock, slow or weak at 0.85.
     */
    public static final float POWDER_PROMOTER_SPEED = 2f, POWDER_SPEED_EXPONENT = 0.25f,
            POWDER_FACTOR_MIN = 0.5f, POWDER_FACTOR_MAX = 2f, POWDER_STEP = 0.25f, POWDER_FAST = 1.25f, POWDER_SLOW = 0.85f;

    /** Work done on a projectile per Pu over one cubic metre. Anchors Pu to work: 3 Pu is about 100 MPa. */
    public static final float GUN_WORK_PER_PU_M3 = 3.3e7f;

    /** Most work a nominal charge of the reference propellant can give a round, however wide or long the barrel (a soft ceiling; scales with the charge's pressure). */
    public static final float GUN_WORK_PER_NOMINAL_CHARGE = 160f;

    /** How far past the nominal charge's work a long barrel can still gain (the soft ceiling's headroom), and how a gun's mass scales the hand work of a manual action (root of mass over the reference, clamped). */
    public static final float GUN_BUDGET_HEADROOM = 1.7f, GUN_MANUAL_MASS_MIN = 0.8f, GUN_MANUAL_MASS_MAX = 2.5f;

    /** Mean pressure behind the projectile over the barrel, as a fraction of the peak. */
    public static final float GUN_PRESSURE_FILL = 0.35f;

    /** Projectile length as a multiple of bore. */
    public static final float GUN_PROJECTILE_LENGTH_PER_BORE = 1.5f;

    /**
     * Shot (spec 12): a shell's projectile cut into pellets this wide (buckshot), at most this
     * many, thrown in a cone at least this wide whatever the barrel. Placeholder.
     */
    public static final float GUN_SHOT_PELLET_MM = 8f, GUN_SHOT_SPREAD_DEG = 4f;
    /** Placeholder. A smooth bore at least this wide (mm) reports as a shotgun's boom, not the rifled classes' crack; a narrower smooth bore or any rifled one does not. */
    public static final float GUN_SMOOTHBORE_BOOM_BORE_MM = 12f;

    public static final int GUN_SHOT_MAX_PELLETS = 12;

    /**
     * A barrel as the drill first pierces a turned rod (spec 12): a pilot bore, the rod's outside,
     * its full length. Cut until the wall or the length is under these minimums and it is swarf.
     */
    public static final float GUN_BARREL_PILOT_MM = 3f, GUN_BARREL_STOCK_MM = 30f, GUN_BARREL_STOCK_M = 0.6f;

    public static final float GUN_BARREL_MIN_WALL_MM = 0.5f, GUN_BARREL_MIN_M = 0.05f;

    /**
     * A round in a bore it does not exactly fit (spec 12): it will not chamber more than
     * {@link #GUN_BORE_FIT_MM} off. Looser leaks gas -- work falls per mm, to a floor, and spread
     * grows; tighter squeezes it, and the peak pressure rises per mm. Placeholder.
     */
    public static final float GUN_BORE_FIT_MM = 1f, GUN_BORE_LEAK_PER_MM = 0.6f, GUN_BORE_LEAK_FLOOR = 0.3f,
            GUN_BORE_SPREAD_DEG_PER_MM = 3f, GUN_BORE_SQUEEZE_PER_MM = 1.5f;

    /**
     * The powder is a mass too. Mu of one charge item: the gas it makes shares the push (a bullet takes {@code m / (m + GAS_LAGRANGE x charge)} of the
     * work, the Lagrange gas-mass factor, so a heavier bullet takes more of it) and leaves with the bullet at {@code GAS_SPEED} times its speed (the
     * recoil's gas share is that mass over the bullet's, not a fixed fraction of it).
     */
    public static final float GUN_CHARGE_MU = 0.0006f, GUN_GAS_LAGRANGE = 1f / 3f, GUN_GAS_SPEED = 1f;
    /** Bullet mass (Mu) at which air drag is as {@link #GUN_DRAG_PER_TICK} says: a heavier bullet of the same shape sheds less speed (sectional density goes as mass to the third), a lighter one more. */
    public static final float GUN_DRAG_REF_MASS_MU = 0.0097f;
    public static final float GUN_DRAG_MASS_MIN = 0.5f, GUN_DRAG_MASS_MAX = 2.5f;
    /** Momentum (kg m/s) at which a bullet pierces armour by its hardness alone: it pierces by hardness times momentum over this. */
    public static final float GUN_PIERCE_REF_MOMENTUM = 1.75f;
    /** Bore wear scales with the bullet's hardness over this, between the floor and the cap: a lead bullet barely scours steel, a tungsten one does. */
    public static final float GUN_WEAR_REF_HARDNESS = 10f, GUN_WEAR_HARDNESS_MIN = 0.25f, GUN_WEAR_HARDNESS_MAX = 4f;

    /** Barrel bands, in metres (spec 3.3): short, medium, long. */
    public static final float GUN_BARREL_SHORT_M = 0.10f, GUN_BARREL_MEDIUM_M = 0.20f, GUN_BARREL_LONG_M = 0.40f;

    /** Chamber wall bands, in mm: thin, standard, thick. */
    public static final float GUN_WALL_THIN_MM = 1.5f, GUN_WALL_STANDARD_MM = 3f, GUN_WALL_THICK_MM = 5f;

    /**
     * The reference load's burn rate per metre of barrel (spec section 3.6): the fraction burned
     * by the muzzle is this times the barrel's length, capped at 1. The same figure as the
     * gunpowder material file, so the reference load is gunpowder's.
     */
    public static final float GUN_PROPELLANT_BURN_RATE_PER_M = 4.25f;

    /**
     * A case is drawn to scale with its bore, so its wall is this fraction of the bore's radius
     * and its rating is the metal's yield times it -- the same hoop-stress rule as a chamber, with
     * the bore cancelled. Brass's 5 then holds 3.75 Pu against gunpowder's nominal 3.
     */
    public static final float GUN_CASE_WALL_PER_RADIUS = 0.75f;

    /**
     * Overpressure ({@code docs/specs/feedback_guns_spec.md} section 3.2). Gun damage is the ratio over the
     * rating times this, summed, and the gun is spent at 1: copper's 1.1 is about fifty shots,
     * lead's 9 is the first. The shooter is hurt only past the onset ratio, a band read off the
     * spec sheet, by this many hp per unit over it, never more than the cap. Each event is
     * multiplied by 1 plus or minus the noise (the floor philosophy 10 keeps inside any band).
     */
    public static final float GUN_OVERPRESSURE_DAMAGE_PER_RATIO = 0.15f;

    public static final float GUN_HAZARD_SHOOTER_ONSET = 1.5f, GUN_HAZARD_SHOOTER_HP_PER_RATIO = 6f,
            GUN_HAZARD_SHOOTER_MAX_HP = 16f, GUN_HAZARD_NOISE = 0.25f;

    /** Charge items that make the propellant's nominal peak pressure, and the most a case will take. */
    public static final int GUN_CHARGE_NOMINAL = 4, GUN_CHARGE_MAX = 8;

    /** Bore (mm) at which {@link #GUN_CHARGE_NOMINAL} and {@link #GUN_CHARGE_MAX} hold; a case's room (and so its nominal charge) grows with the bore's area. */
    public static final float GUN_CHARGE_REF_BORE_MM = 9f;

    /** Case room grows as bore to this power (2 would be the area; less keeps a magnum from being sixteen rimfires). */
    public static final float GUN_CASE_ROOM_EXPONENT = 1.5f;

    /** Rounds each magazine band holds (spec 12); standard is what every magazine held before bands. Placeholder. */
    public static final int GUN_MAGAZINE_SMALL = 6, GUN_MAGAZINE_STANDARD = 10, GUN_MAGAZINE_EXTENDED = 20,
            GUN_MAGAZINE_DRUM = 50, GUN_MAGAZINE_BELT = 100;

    /** [OPEN] stand-ins: what fanning multiplies a round's spread, kick and heat by. */
    public static final float FAN_SPREAD = 2f, FAN_KICK = 1.3f, FAN_HEAT = 1.5f;

    /** Rounds a gun's own feed holds: a revolver's cylinder, and a tube by its barrel's length. */
    public static final int GUN_CYLINDER_ROUNDS = 6, GUN_TUBE_ROUNDS_SHORT = 4, GUN_TUBE_ROUNDS_MEDIUM = 6,
            GUN_TUBE_ROUNDS_LONG = 8;

    /** Wall-clock ms a magazine swap takes, during which the gun does not fire. */
    public static final int GUN_RELOAD_MS = 1400;

    /** Wall-clock ms to put one round into a gun's own feed, and a reload is that per round. */
    public static final int GUN_RELOAD_ROUND_MS = 450;

    /** Wall-clock ms per round into a break action's barrels: the barrels tip open, a shell goes into each and they are shut again. Placeholder. */
    public static final int GUN_RELOAD_BARREL_ROUND_MS = 500;

    /**
     * A gun can be held in one hand if its own metal weighs no more than this (a straight arm carries it)
     * and its recoil speed (impulse over mass) is no more than this (the wrist holds it). Placeholders. Units are metres per second, whatever the {@code _MS} in the name suggests.
     */
    public static final float GUN_ONE_HAND_MAX_MU = 4f, GUN_ONE_HAND_MAX_RECOIL_MS = 6f;

    /** Fired one-handed, spread and kick grow by up to this fraction of themselves, in proportion to how near the gun is to the recoil limit. */
    public static final float GUN_ONE_HAND_SPREAD = 0.6f, GUN_ONE_HAND_KICK = 0.6f;

    /** A reload takes this many times as long with a gun in each hand: the other one has to be held out of the way. */
    public static final float GUN_DUAL_RELOAD_MULT = 2.5f;


    // --- Heat, bloom, cook-off, wear (spec steps 4; sections 3.4 and 6). Placeholders. ---------

    /** Work to warm a gun by one Tu, per Mu of its own metal: a 3 Mu pistol is 36 Work/Tu. */
    public static final float GUN_THERMAL_MASS_PER_MU = 12f;

    /** Work a barrel sheds per tick per Tu above ambient, over its thermal mass: heavy barrels cool slowly. */
    public static final float GUN_COOLING_WORK_PER_TICK = 9f;

    /**
     * Heat dumped in the barrel per Work delivered to the bullet. Most of a charge's energy is not
     * the bullet's, but most of what is not leaves with the gas: was 2, which put about 28 Tu into
     * a pistol per shot and smoked it in nine. A real steel barrel warms a few degrees a shot.
     */
    public static final float GUN_HEAT_PER_WORK = 0.3f;

    /** Spread is this many times wider again at the ignition temperature than cold (a soft consequence, never a lockout). */
    public static final float GUN_BLOOM_AT_IGNITION = 1.5f;

    /** Bore erosion per Work delivered, times (1 + how hot the barrel is as a fraction of ignition). */
    public static final float GUN_WEAR_PER_WORK = 4.5e-7f;

    /**
     * Invented. A barrel of this hardness (iron's) wears at the round's own rate; a harder one wears less per shot and a softer one more,
     * by the ratio, within these bounds ({@code GunCondition.boreWearPerShot}).
     */
    public static final float GUN_BORE_REF_HARDNESS = 8f, GUN_BORE_HARD_MIN = 0.25f, GUN_BORE_HARD_MAX = 4f;

    /** A worn gun bottoms out here (philosophy 10: a worse gun, never an empty one). */
    public static final float GUN_CONDITION_FLOOR = 0.4f;

    /** At the floor a gun delivers this much less energy; spread opens by 1 / condition. */
    public static final float GUN_WEAR_ENERGY_LOSS = 0.3f;

    /** Damage a lever tube's chain-fired round does the gun, as a share of its life. Placeholder. */
    public static final float GUN_CHAIN_FIRE_GUN_DAMAGE = 0.1f;

    /** A cooked-off round hurts the shooter this much per nominal charge, capped. */
    public static final float GUN_COOKOFF_HP = 2f, GUN_COOKOFF_HP_MAX = 8f;


    // --- What a hit does (spec 3.5). Placeholders. ---------------------------------------------

    /**
     * A block shatters, and so a bullet can break it, when the plastic zone at a crack tip is under this many mm:
     * (toughness K_Ic / yield stress) squared, with 1 St toughness = 1 MPa sqrt(m) and 1 St yield = 20 MPa. A brittle
     * solid (glass 0.4, obsidian 0.3, stone 0.2, granite 0.1) fails before it yields; dirt, sand, snow, brick, clay
     * and wood (2.5 and up) give and crumble, and metals (tens of metres) bend. Cutoff sits between brick and glass.
     */
    public static final float GUN_SHATTER_ZONE_MM = 1f;

    /** Work a bullet gives up to break a block, per unit of the block's toughness. */
    public static final float GUN_BREAK_WORK_PER_TOUGHNESS = 40f;

    /**
     * Momentum a bullet needs to break a shattering block, per unit of its yield strength, in kg m/s
     * (spec 3.5, after Create Big Cannons: what breaks a block is a blow, so momentum, and what it
     * costs is work). A 9 mm lead pistol round carries about 2: it breaks glass (yield 2.5), a rifle
     * round (about 4) stone (5), granite (7.5) wants more.
     */
    public static final float GUN_BREAK_MOMENTUM_PER_YIELD = 0.5f;

    /**
     * A bullet softer than the block it meets glances off when it comes in shallower than this:
     * the cosine of the angle to the surface normal (about 70 degrees off it). It keeps
     * {@code GUN_RICOCHET_KEEP} of its energy, at most {@code GUN_RICOCHET_MAX} times.
     */
    public static final float GUN_RICOCHET_MAX_COS = 0.34f, GUN_RICOCHET_KEEP = 0.5f;

    public static final int GUN_RICOCHET_MAX = 2;

    /** The projectile's hardness when a shot names no material: lead's (0.5 St, real Vickers 0.04 GPa). */
    public static final float GUN_DEFAULT_PROJECTILE_HARDNESS = 0.5f;

    /**
     * A brittle slug (one whose toughness and yield would shatter it as a block, {@code GunShots.breakCost}) that
     * meets a face harder than itself breaks into this many fragments, thrown back off the face at this share of its
     * speed. Placeholders.
     */
    public static final int GUN_SHATTER_FRAGMENTS = 6;

    public static final float GUN_SHATTER_SPEED = 0.35f;

    /** Material of a body tagged {@code feedback:body_bone} or {@code feedback:body_metal}: its hardness is what a bullet meets with no armour on. */
    public static final net.minecraft.resources.ResourceLocation BODY_BONE = io.github.soundgoodizerfan.feedback.Feedback.id("bone"),
            BODY_METAL = io.github.soundgoodizerfan.feedback.Feedback.id("cast_iron");

    /** Anchor round: ticks and Slowness level that glue a body in place. Tether round: reel speed cap, blocks per tick. Bounce: launch per level of the payload's bounce perk, and how close the shooter must be. Placeholders. */
    public static final int GUN_ANCHOR_TICKS = 100, GUN_ANCHOR_AMPLIFIER = 7;

    public static final float GUN_TETHER_PULL = 0.9f, GUN_BOUNCE_LAUNCH = 0.9f, GUN_BOUNCE_REACH = 4f;

    /** A vial round's cloud against a thrown flask's reach, a share: a vial holds a mouthful. Placeholder. */
    public static final float GUN_VIAL_REACH_SCALE = 0.5f;

    /** How far a hop round throws what it hits, blocks per level of the payload's blink perk. Placeholder. */
    public static final float GUN_HOP_BLOCKS_PER_LEVEL = 6f;

    /** Share of a jacketed bullet's volume that is its core (the rest is jacket). Placeholder. */
    public static final float GUN_CORE_FRACTION = 0.7f;

    /** A sabot's core meets armour this much harder than its metal, and flies on with this share of the drag. Placeholders. */
    public static final float GUN_SABOT_PIERCE = 1.2f, GUN_SABOT_DRAG = 0.6f;

    /** Least share of a core's bore wear a soft jacket lets through. Placeholder. */
    public static final float GUN_JACKET_WEAR_FLOOR = 0.3f;

    /** A bullet that has less than this share of its muzzle energy left drops where it is. */
    public static final float GUN_MIN_ENERGY_FRACTION = 0.03f;


    /** A load is light under this share of its case's pressure rating and heavy (+P) at or over the second; the powder count in the press sets it. */
    public static final float LOAD_LIGHT_SHARE = 0.5f, LOAD_HEAVY_SHARE = 0.85f;

    /** Placeholder [OPEN]. A round whose peak pressure is under this share of the chamber's rating cannot push its bullet out and lodges (a squib); a shot into a lodged bore is read as this many times the pressure it makes, and the rod that clears it costs this many ticks of the hand. */
    public static final float GUN_SQUIB_SHARE = 0.1f, GUN_SQUIB_OBSTRUCTED_FACTOR = 6f;
    public static final int GUN_CLEAR_TICKS = 60;

    /** A bipod: ticks its legs take to come down and carry the gun, ticks to stow them, and the share of the view's turn left while they are out. */
    public static final int BIPOD_DEPLOY_TICKS = 20, BIPOD_FOLD_TICKS = 10;
    public static final float BIPOD_TURN_SHARE = 0.6f;

    // --- Handling: aiming, stance, fire modes, recoil climb (spec 7). Placeholders. -------------

    /** Spread multiplier when aimed down the sights, and the kick that is left of it. */
    public static final float GUN_ADS_SPREAD = 0.4f, GUN_ADS_KICK = 0.65f;

    /** Spread multipliers by what the shooter is doing (spec 7.1: TacZ's five stances, as multipliers). */
    public static final float GUN_STANCE_CROUCH = 0.8f, GUN_STANCE_MOVING = 1.6f, GUN_STANCE_SPRINT = 2f,
            GUN_STANCE_AIRBORNE = 3f;

    /** Blocks per tick of horizontal travel past which a shooter is moving. */
    public static final double GUN_MOVING_SPEED = 0.05;

    /**
     * A hand's hold on a gun: shots add their kick (degrees) to a strain that drains at {@link #GUN_STRAIN_DRAIN_DEG_PER_S}; past the
     * limit (a view's worth, level to straight up) the gun is thrown from the hand, past twice that the shooter is hurt too, by
     * {@link #GUN_STRAIN_DAMAGE} hp per limit over, up to the max. An impulse grip is thrown back at {@link #GUN_STRAIN_THROW_SPEED}
     * blocks per tick per limit over instead. [OPEN] until played.
     */
    public static final float GUN_STRAIN_LIMIT_DEG = 90f, GUN_STRAIN_DRAIN_DEG_PER_S = 90f, GUN_STRAIN_DAMAGE = 4f,
            GUN_STRAIN_DAMAGE_MAX = 12f, GUN_STRAIN_THROW_SPEED = 0.8f;

    /** Plates a sight is built from at assembly: iron sights are cut in the slide, a reflex one, a scope two. */
    public static final int GUN_SIGHT_PLATES_IRON = 0, GUN_SIGHT_PLATES_REFLEX = 1, GUN_SIGHT_PLATES_SCOPE = 2;

    /** FOV multiplier aimed through each sight, and ms to come up to it. */
    public static final float GUN_SIGHT_FOV_IRON = 0.85f, GUN_SIGHT_FOV_REFLEX = 0.8f, GUN_SIGHT_FOV_SCOPE = 0.4f;

    public static final int GUN_SIGHT_MS_IRON = 120, GUN_SIGHT_MS_REFLEX = 150, GUN_SIGHT_MS_SCOPE = 300;

    /**
     * A scope's two measures (axes {@code tube_diameter} and {@code eye_relief}, mm). A tube of the reference diameter is drawn at
     * full model size, and the reference relief holds the eye at the reference distance behind the lens. The time to bring a scope
     * up runs from the narrow factor to the wide one across the two diameters, times {@code (reference relief / relief) ^ power}.
     */
    public static final float GUN_SCOPE_TUBE_REF_MM = 40f, GUN_SCOPE_TUBE_NARROW_MM = 20f, GUN_SCOPE_TUBE_WIDE_MM = 46f,
            GUN_SCOPE_RAISE_NARROW = 0.8f, GUN_SCOPE_RAISE_WIDE = 1.15f, GUN_SCOPE_RELIEF_REF_MM = 80f, GUN_SCOPE_RAISE_RELIEF_POWER = 0.75f;

    /**
     * A scope's light: the beam reaching the eye is tube diameter over zoom (mm), and the lens image dims by the share of the eye's
     * pupil it fails to fill, the pupil going from the day width to the dark one with the light round the wielder, never below the floor.
     */
    public static final float GUN_SCOPE_PUPIL_DAY_MM = 3f, GUN_SCOPE_PUPIL_DARK_MM = 7f, GUN_SCOPE_DIM_FLOOR = 0.25f;


    // --- Blends, payloads (spec 3.6). Placeholders. ---------------------------

    /** A charge that is mostly fuel still gives this much of its pressure: a fizzle, not a nothing. */
    public static final float GUN_FIZZLE_FLOOR = 0.1f;

    /**
     * Demolition charge (guns spec 13.4a). Power goes as the square root of the blend's burned
     * potential: sixteen gunpowder bare is about a block of TNT, tempered steel round it nearly
     * twice that. Casing confinement is yield strength times this, to a cap; a charge that burns
     * under this fraction throws fire; one under the minimum power only smokes.
     */
    public static final int DEMO_FILLER_MAX = 16, DEMO_FUSE_TICKS = 60;

    /** An explosive round carries one item's worth of filler per 9 mm bore volume, scaled by this; it arms after this many ticks of flight (point blank is a dud). */
    public static final float DEMO_ROUND_SCALE = 0.6f;

    /** Thrown charge (placeholders): launch speed, fragment damage per point of casing hardness, its cap, and reach per unit of blast power. */
    public static final float GRENADE_THROW_SPEED = 1.0f, GRENADE_FRAG_DAMAGE_PER_HARDNESS = 0.8f, GRENADE_FRAG_DAMAGE_MAX = 14f,
            GRENADE_FRAG_REACH_PER_POWER = 3f,
            /** Speed (blocks per tick) a level of blast_shove adds to what a charge's blast reaches, nearest first. */
            BLAST_SHOVE_PER_LEVEL = 0.35f,
            /** Share of a charge's power a level of blast_hold (the casing held tight) adds. */
            BLAST_HOLD_PER_LEVEL = 0.08f,
            GRENADE_PAYLOAD_FRAG = 0.12f, GRENADE_FLASH_REACH = 6f,
            /** A casing with no scoring confines the gas {@code CASING_CONFINE_UNSCORED} times; fully scored loses {@code CASING_CONFINE_LOSS} of it. */
            CASING_CONFINE_UNSCORED = 1.4f, CASING_CONFINE_LOSS = 0.7f,
            /** Fragment multiple of an unscored casing, and what full scoring adds. */
            CASING_FRAG_UNSCORED = 0.3f, CASING_FRAG_GAIN = 1.5f,
            /** A shaped charge placed against a block bores this many blocks per point of power, through blocks up to this hardness per point; what spills out is a blast of this share of the power that breaks nothing. */
            SHAPED_BORE_PER_POWER = 1f, SHAPED_HARDNESS_PER_POWER = 1.5f, SHAPED_SPILL = 0.5f;

    public static final int GRENADE_FLASH_TICKS = 100;

    public static final int DEMO_ROUND_ARM_TICKS = 2;

    /** Seconds a target burns from an incendiary hit. */
    public static final int GUN_INCENDIARY_SECONDS = 5;

    /**
     * Metal in each part off the barrel, in mB: receiver, slide (or bolt), trigger group and grip,
     * each in its own material (spec 2, "a gun is parts"). They were one 0.3 mB frame in the
     * barrel's metal, and still add up to it.
     */
    /**
     * Balance: metres from the grip to the receiver's front, where a barrel begins; the centre of mass within this many metres ahead of the grip is
     * balanced, and each {@code GUN_NOSE_REF_M} past that is one unit of nose-heaviness (capped), which adds this much spread and kick per unit, and
     * sinks the view this many degrees a second.
     */
    public static final float GUN_BARREL_ROOT_M = 0.08f, GUN_NOSE_FREE_M = 0.06f, GUN_NOSE_REF_M = 0.2f, GUN_NOSE_MAX = 3f,
            GUN_NOSE_SPREAD = 0.6f, GUN_NOSE_KICK = 0.5f, GUN_NOSE_DRIFT_DEG_PER_S = 2.5f;

    /**
     * Chamber rating whatever holds the breech gives, per St of yield, at the reference bore: a receiver (a bolt or break action) and a slide (a slide
     * pistol, whose slide carries it). A wider bore puts more force on it (the pressure times the area), so the rating falls with the bore's area against
     * the reference's. And the wear a shot adds per Tu the barrel runs over the receiver's service temperature.
     */
    public static final float GUN_RECEIVER_RATING_PER_ST = 0.5f, GUN_SLIDE_RATING_PER_ST = 1.2f, GUN_RECEIVER_SOFT_WEAR_PER_TU = 0.0005f;



    // --- Fittings are data: data/feedback/gun_option/*.json (spec 2, 11 step 7). Placeholders. ---

    /**
     * The report is muzzle blast (gas: the gun's, a muzzle device acts on it) and the projectile's
     * crack (its speed against sound: the round's, nothing on the gun touches it). The crack is this
     * share of a supersonic shot's report and ramps in across a tenth either side of the speed of sound.
     */
    public static final float GUN_CRACK_SHARE = 0.4f, SOUND_MS = 343f, GUN_CRACK_RAMP = 0.1f;

    /**
     * Eddy sleeve: a bullet that is not magnetic couples to the sleeve's field this much; no sleeve
     * drains more than this share of the muzzle energy; the drained energy is this many times itself in extra heat.
     */
    public static final float GUN_EDDY_NONMAGNETIC_COUPLING = 0.1f, GUN_EDDY_MAX_DRAIN = 0.75f, GUN_EDDY_HEAT = 1.5f;

    /**
     * Fitting physics ({@link FittingPhysics}). A baffle or fin pulls heat out of the gas as fast as its metal conducts, so
     * {@code K_HALF} is the conductivity (copper 0.1) at which a fitting does half of what its shape allows, and {@code MU_HALF}
     * the mass (kg) it holds half the heat it could: both saturate. The suppressor's best cut of the report, the heat it keeps
     * per unit cut, the shroud's best extra shedding, the brake's best cut of the gas recoil and how loud it makes the report.
     */
    public static final float FIT_K_HALF = 0.015f, FIT_MU_HALF = 0.3f,
            /** A thermal sleeve of a poor conductor lags the barrel's heat down to this share; a resonance weight is judged against iron's density, and its window stays within the two bounds. */
            SLEEVE_LAG_FLOOR = 0.5f, RES_REF_DENSITY = 7.8f, RES_WINDOW_MIN = 0.6f, RES_WINDOW_MAX = 1.5f,
            SUPP_MAX_CUT = 0.95f, SUPP_HEAT_PER_CUT = 2.0f, SHROUD_MAX_GAIN = 2.5f, BRAKE_MAX_CUT = 0.8f, BRAKE_LOUD = 0.9f;

    /**
     * A fitting is worked past what its metal can take: a port or seat of hardness under {@code FIT_HARD_MATCH} is cut by the gas
     * (mismatch 0 at that hardness, 1 at none). The worst mismatch wears the gun by {@code FIT_WEAR_WORST} a shot (spent in about
     * 300 shots); a matched fitting still ages by {@code FIT_WEAR_FLOOR}. A vent opens at {@code VENT_OPEN_AT_EQUAL} of the chamber's
     * rating when it is as strong as the barrel (stronger is capped at {@code VENT_OPEN_MAX}, weaker opens sooner, never under
     * {@code VENT_OPEN_MIN}), and leaks {@code VENT_LEAK} of a shot, less the harder its seat.
     */
    public static final float FIT_HARD_MATCH = 8f, FIT_WEAR_WORST = 1f / 180f, FIT_WEAR_FLOOR = 2e-6f,
            VENT_OPEN_AT_EQUAL = 0.9f, VENT_OPEN_MAX = 0.98f, VENT_OPEN_MIN = 0.3f, VENT_LEAK = 0.1f, VENT_SEAT_HARD_HALF = 6f;

    /**
     * Handling fittings ({@link HandlingPhysics}). A stiff part holds what it is set against: {@code HAND_YIELD_HALF} is the yield
     * strength at which a leg, a stock's core or a grip's frame is half as rigid as it could be (steel 15, lead 0.5). A pad
     * cushions by being soft and tough ({@code HAND_PAD_SOFT_HALF} hardness, {@code HAND_PAD_TOUGH_HALF} toughness). A hand's grip
     * is its friction over {@code HAND_FRICTION_HALF}. The best cut of kick and spread a bipod, stock and foregrip give at full
     * stiffness and length, then the counterweight's recoil gain per share of the gun's mass it adds, and how much it slows the cycle.
     */
    public static final float HAND_YIELD_HALF = 8f, HAND_PAD_SOFT_HALF = 2f, HAND_PAD_TOUGH_HALF = 15f, HAND_FRICTION_HALF = 0.5f,
            BIPOD_MAX_KICK_CUT = 0.6f, BIPOD_MAX_SPREAD_CUT = 0.7f, STOCK_MAX_KICK_CUT = 0.45f, STOCK_MAX_SPREAD_CUT = 0.5f,
            FOREGRIP_MAX_KICK_CUT = 0.3f, FOREGRIP_MAX_SPREAD_CUT = 0.35f,
            CW_KICK_GAIN = 0.4f, CW_CYCLE_GAIN = 0.5f, CW_BRITTLE_TOUGH_HALF = 40f, CW_SLAP_BRITTLE = 0.5f,
            FEED_REF_FRICTION = 0.6f, FEED_JAM_MAX = 0.2f, FEED_JAM_TOUGH_HALF = 30f, FEED_JAM_IMPULSE_HALF = 6f;

    /** A report below this is a quiet vibration, heard by sculk at a short range. */
    public static final float GUN_QUIET_REPORT = 0.5f;

    /** Placeholder. A report at or above this is thunderous: sculk hears it from twice as far as a loud one. */
    public static final float GUN_THUNDEROUS_REPORT = 0.95f;

    /** Cycle time: a fixed action plus time per unit of impulse (kg m/s), in ms. */
    public static final int GUN_CYCLE_BASE_MS = 90;

    /**
     * Time a hand spends working a manual action between shots, in ms (spec 12): a break action
     * is the least (the next barrel is already loaded), a bolt the most. Placeholder.
     */
    /** Ticks of a flintlock's reprime and cock between shots, ms, and the share of pulls whose priming flashes in the pan without firing the charge. */
    public static final int GUN_CYCLE_MANUAL_MS_FLINTLOCK = 2200;

    public static final int GUN_CYCLE_MANUAL_MS_BREAK = 150, GUN_CYCLE_MANUAL_MS_LEVER = 450,
            GUN_CYCLE_MANUAL_MS_PUMP = 550, GUN_CYCLE_MANUAL_MS_BOLT = 800,
            /** A single-action revolver's thumb cocks the hammer between shots; a double-action one is cocked by the trigger. */
            GUN_CYCLE_MANUAL_MS_SINGLE_ACTION = 350;

    /**
     * Was 30, which made a big-bore automatic cycle at about 450 ms (130 rounds a minute). An
     * action's rate is mostly its own mechanism; impulse only slows it a little.
     */
    public static final float GUN_CYCLE_MS_PER_IMPULSE = 6f;

    /** Spread at a 0.2 m barrel, in degrees, scaling inversely with length down to a floor that is never zero (philosophy 10). */
    public static final float GUN_SPREAD_AT_MEDIUM_DEG = 2f, GUN_SPREAD_FLOOR_DEG = 0.25f;

    /** Camera kick per unit of impulse, in degrees, and how long it takes to land. */
    public static final float GUN_KICK_DEG_PER_IMPULSE = 1.6f;

    /**
     * Kick is read against a reference gun: {@link #GUN_KICK_DEG_PER_IMPULSE} is what a gun this
     * heavy with a grip this grippy kicks per impulse (a steel 9 mm, medium barrel, standard wall
     * weighs about 2.6 Mu; steel's friction is 0.6), and kick goes as reference over actual for both.
     */
    public static final float GUN_KICK_REFERENCE_MU = 2.6f, GUN_KICK_REFERENCE_FRICTION = 0.6f;
    /**
     * A flexing trigger group or receiver wanders the aim: spread grows by this share of how far each falls short of a stiff metal
     * ({@link HandlingPhysics#rigidity}); the action's moving mass, against the reference slide of iron, slows or quickens the cycle by this
     * share per unit of difference, kept within the bounds.
     */
    public static final float GUN_TRIGGER_FLEX_SPREAD = 0.2f, GUN_FRAME_FLEX_SPREAD = 0.2f, GUN_ACTION_CYCLE_PER_MASS = 0.25f,
            GUN_FEED_CYCLE_PER_FRICTION = 0.25f, GUN_ACTION_CYCLE_MIN = 0.75f, GUN_ACTION_CYCLE_MAX = 1.5f, GUN_ACTION_REF_DENSITY = 7.8f;

    /** The share of a round's work that becomes damage; a point of damage is {@code ParryTuning.WORK_PER_DAMAGE}, one rate everywhere. */
    public static final float GUN_DAMAGE_EFFICIENCY = 0.41f;
    public static final float GUN_DAMAGE_PER_WORK = GUN_DAMAGE_EFFICIENCY / io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.WORK_PER_DAMAGE;

    /** Air drag fraction of speed lost per tick, and in a fluid; gravity in blocks per tick squared (9.8 m/s² over 400). */
    public static final float GUN_DRAG_PER_TICK = 0.005f, GUN_FLUID_DRAG_PER_TICK = 0.35f, GUN_GRAVITY_PER_TICK = 0.0245f;

    /** A shot that has not hit anything by now is gone. */
    public static final int GUN_MAX_LIFE_TICKS = 80;
    /** Placeholder [OPEN]. Rocket and fuse figures: kilograms of grain a motor item holds, burn ticks a grain adds (divided by the grain's burn rate), the exhaust speed (blocks per tick) of a nominal-potential grain, the speed a rocket is pushed out of its tube at, a proximity fuse's sensing radius and look-ahead (blocks), and the speed a cluster's pellets leave a burst at (blocks per tick). */
    public static final float GUN_ROCKET_GRAIN_KG = 0.0005f, GUN_ROCKET_BURN_PER_GRAIN = 10f, GUN_ROCKET_EXHAUST = 3f, GUN_ROCKET_EJECT_SPEED = 0.6f,
            GUN_PROXIMITY_RADIUS = 2.5f, GUN_PROXIMITY_REACH = 1.5f, GUN_CLUSTER_SPEED = 1.2f;

    /** Invented. Eu a second a thermal scope draws from the gun's sight cell (the rangefinder is 2, the laser 5). */
    public static final float THERMAL_SCOPE_DRAW_EU = 3f;
    /**
     * Fire control and the smart fuse (placeholders, tuned in play). A fire-control circuit cuts spread by {@code FIRE_CONTROL_CUT x (1 - noise)}, the stick
     * machines' pattern ({@code CIRCUIT_ACCURACY_CUT}); its rangefinder reaches {@code FIRE_CONTROL_REACH} blocks, longer by {@code 1 + FIRE_CONTROL_GAIN x gain/(gain + 1)}
     * ({@code FIRE_CONTROL_GAIN} the most a great gain adds); the readout steps in metres of {@code 1 + FIRE_CONTROL_STEP x noise}. A smart fuse's proximity radius is the
     * round's own, times {@code 1 + FUSE_GAIN x gain/(gain + 1)}, jittered by {@code FUSE_JITTER x noise}; its timed modes count {@code FUSE_STEPS} (short) or
     * {@code FUSE_STEPS_LONG} steps of the circuit's own clock, never under {@code FUSE_MIN_TICKS} nor over {@code FUSE_MAX_TICKS}.
     */
    public static final float FIRE_CONTROL_CUT = 0.45f, FIRE_CONTROL_REACH = 64f, FIRE_CONTROL_GAIN = 1.5f, FIRE_CONTROL_STEP = 6f,
            FUSE_GAIN = 1.2f, FUSE_JITTER = 0.5f, FUSE_STEPS = 6f, FUSE_STEPS_LONG = 24f;
    public static final int FUSE_MIN_TICKS = 6, FUSE_MAX_TICKS = 160;

    /** How early the server accepts a shot against the cycle, for network jitter. Timestamp sync replaces this (spec 7.1). */
    public static final int GUN_FIRE_TOLERANCE_MS = 100;

    /**
     * Armed skeletons. Chance a newly spawned skeleton holds a gun; rounds it
     * carries beyond what is loaded; the multiplier on a gun's spread for a mob's untrained hands (never a perfect
     * aim); the drop in blocks of a flat-fired round past which a skeleton will not take the shot (its effective
     * range is worked out from the gun's muzzle speed, not set). Placeholders.
     */
    public static final float SKELETON_GUN_CHANCE = 0.03f;

    /** Chance a newly spawned wither skeleton holds a gun (same early pool; the Nether's ambient heat is the difference). Placeholder. */
    public static final float WITHER_SKELETON_GUN_CHANCE = 0.06f;

    public static final int SKELETON_GUN_SPARE = 6;

    /** With Apotheosis loaded, the chance a skeleton's gun carries affixes (their own gear conversion in loot is 35%; a gun is a find). Placeholder. */
    public static final float SKELETON_GUN_AFFIX_CHANCE = 0.3f;

    public static final float SKELETON_GUN_STANCE = 2.5f;

    public static final float SKELETON_GUN_DROP_BLOCKS = 3f;

    /**
     * Wind-up before each shot, announced by a sound and sparks at the muzzle so a player can parry (20 t, 1 s);
     * the least gap between one shot and the next wind-up, whatever the gun's own cycle (40 t, 2 s); how far off
     * the aim the head may point and still count as aiming. Placeholders.
     */
    public static final int SKELETON_GUN_WINDUP_TICKS = 20;

    public static final int SKELETON_GUN_MIN_INTERVAL_TICKS = 40;

    /**
     * A steady shooter (an MCA guard: nobody parries its shots): no wind-up while the last shot is no older than the window (60 t, 3 s),
     * and the least gap between single shots (8 t, 0.4 s), the gun's own cycle if longer. Placeholders.
     */
    public static final int STEADY_GUN_WINDOW_TICKS = 60, STEADY_GUN_MIN_INTERVAL_TICKS = 8;

    public static final float SKELETON_GUN_FACING_DEG = 10f;

    /**
     * Aim error of a skeleton's shot, in degrees: each shot is aimed off the target by up to this much in a
     * random direction, on top of the gun's spread, so a target standing still is missed often (about half
     * the time at 10 blocks) and more at range. Placeholder.
     */
    public static final float SKELETON_GUN_AIM_ERROR_DEG = 3f;

    /**
     * How a mob that knows its gun works it ({@link GunUse}): the most rounds of one burst of an automatic action (a bolt or
     * single-shot action fires one); the share of a jam chance a burst may risk (a box or belt feed that jams often is fired in
     * shorter bursts); the most a village guard's bash wears its gun. A burst also ends, and the gun rests, by the barrel's own
     * feel ({@link GunCondition#FEEL_EDGES}): it stops at the hot edge and takes up again below the cool one. Placeholders.
     */
    public static final int GUN_BURST_MAX = 5;

    public static final float GUN_BURST_JAM_BUDGET = 0.15f;

    /** How close a target must be, in blocks, before a guard turns its gun round and bashes (gun-bash). */
    public static final float GUN_BASH_REACH = 2.5f;

    /**
     * The gun-fu melee stance (combat plan section 0, "Gun-fu first move"): a gun swung as a bludgeon. Damage is
     * {@code BASE + PER_MU x gunMass} capped at MAX, so a heavy gun hits harder and nothing is keyed on a
     * gun's identity. The cooldown is {@code TICKS_PER_MU x gunMass} between MIN and MAX ticks: a heavy gun
     * is slow to bring round again. Knockback is {@code BASE + PER_MU x gunMass}. A gun at or over
     * HEAVY_MU lands with the strong attack sound, a lighter one with the weak. Placeholders, to be tuned in play.
     */
    public static final float GUN_BLUDGEON_DAMAGE_BASE = 1f, GUN_BLUDGEON_DAMAGE_PER_MU = 1f, GUN_BLUDGEON_DAMAGE_MAX = 10f;

    public static final float GUN_BLUDGEON_TICKS_PER_MU = 4f;

    public static final int GUN_BLUDGEON_TICKS_MIN = 8, GUN_BLUDGEON_TICKS_MAX = 30;

    public static final float GUN_BLUDGEON_KNOCKBACK_BASE = 0.3f, GUN_BLUDGEON_KNOCKBACK_PER_MU = 0.08f, GUN_BLUDGEON_HEAVY_MU = 4f;

    /**
     * A bludgeon hit staggers when its impact ({@code damage x ParryTuning.WORK_PER_DAMAGE}) over the target's
     * stand-in mass gives at least this many raw stagger ticks (the parry's formula, unclamped); the target is
     * staggered for that many ticks, bounded as the parry's, and the gun then fires one free shot at it.
     * A 3 Mu gun (4 damage, 40 J) on a zombie (about 84 Mu) gives 8 ticks, so it staggers; a 1 Mu gun
     * (2 damage) gives 4 and does not. Placeholder.
     */
    public static final float GUN_BLUDGEON_STAGGER_MIN_TICKS = 6f;

    /** Half-width of the bludgeon's swing line, blocks: a gun is a narrow head. */
    public static final float GUN_BLUDGEON_HALF_WIDTH = 0.3f;

    /** Gun-fu spin (skill unlock): a sneaking swing hits every body within this many blocks, and the longer cooldown it costs (multiplier). Placeholder. */
    public static final double GUN_SPIN_RADIUS = 2.0;

    public static final float GUN_SPIN_COOLDOWN_MULT = 1.5f;

    /** Muzzle energy that reads as full power for sound pitch and volume. */
    public static final float GUN_SOUND_REFERENCE_WORK = 1000f;


    // --- synthetic diamond: invented ------------------------------------------------------------

    /** Invented. A Shock Capsule makes grit only when the blast that reaches it has a radius in this window (vanilla: creeper 3, TNT 4, respawn anchor 5, charged creeper and end crystal 6); weaker leaves it whole, stronger vaporises the carbon back to graphite. */
    public static final float SHOCK_MIN_RADIUS = 2.5f, SHOCK_MAX_RADIUS = 5.5f;

    /** Invented. Grit one capsule yields. */
    public static final int SHOCK_GRIT = 4;
}
