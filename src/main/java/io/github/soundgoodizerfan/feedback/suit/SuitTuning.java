// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

/**
 * Every figure the powered suit reads. All are invented placeholders, tuned in play. Draws are Eu of battery charge (per tick,
 * the unit {@code BatteryStack} counts in) as a share of the servo's drive, so a stronger winding draws harder for harder work. Heat is
 * {@code Tu} on the suit, fed by the waste share of what is drawn and shed to the world.
 */
public final class SuitTuning {

    private SuitTuning() {
    }

    // --- heat -----------------------------------------------------------------------------------
    /** Tu a waste Eu adds to the suit. */
    public static final float HEAT_PER_WASTE = 0.25f;
    /** Share of the gap to ambient shed each tick in still air; water, rain and cold multiply it. */
    /** Invented. The seal a frame needs to count as shutting its wearer in, and the share of the suit's heat shed a full seal takes away. */
    public static final float SEALED_MIN = 0.5f, SEAL_SHED_CUT = 0.6f;
    /**
     * Invented. A seated Nether star never stops: per tick it adds {@code REACTOR_EU} to the battery and {@code REACTOR_HEAT} Tu to the suit,
     * times the frame's reactor figure. Unsealed it settles about fifty Tu over the air; sealed it climbs toward the servo cut-out unless a
     * heat plate or coolant loop is fitted.
     */
    public static final float REACTOR_EU = 0.15f, REACTOR_HEAT = 0.1f;
    /** Invented. Ticks a seated star burns while the suit runs before it is spent: ten hours (roadmap 6.8, "decays very slowly"). */
    public static final int STAR_LIFE_TICKS = 720_000;
    /** Invented. Ticks a fuel rod seated in the star bay burns while the suit runs before it turns into a spent rod (a rod has a life of its own, shorter than a star's). */
    public static final int ROD_LIFE_TICKS = 480_000;
    /** Invented. Eu a tick the talon wall hold draws from a powered suit's battery. */
    public static final float TALON_HOLD_DRAW = 0.05f;
    public static final float COOL_RATE = 0.002f, COOL_WATER = 6f, COOL_RAIN = 2f, COOL_COLD = 1.5f;

    /**
     * A coolant carried in a fluid container runs through the heat plate's thin conductor: it carries off heat in proportion to its
     * specific heat ({@code COOLANT_GAIN} times it times the loop share, added to the plate's cooling multiplier), and every Tu of the
     * suit's heat it removes costs {@code COOLANT_MB_PER_WORK} mB divided by its specific heat. Only a fluid at or below
     * {@code COOLANT_MAX_FLUID_KELVIN} cools; lava and molten metal do not.
     */
    public static final float COOLANT_GAIN = 0.5f, COOLANT_MB_PER_WORK = 0.5f, COOLANT_MAX_FLUID_KELVIN = 400f,
            /** Water's specific heat (kJ/(kg K)) for a bucket of plain water, which has no material file. */
            WATER_SPECIFIC_HEAT = 4.2f;
    /** The suit cuts its servos out above this and comes back below the resume figure (a hysteresis, so it does not flicker). */
    public static final float LIMIT_TU = 110f, RESUME_TU = 80f;
    /** Ticks between wearing a servo while overheated and still asked to work. */
    public static final int OVERHEAT_WEAR_TICKS = 40;

    // --- draws (share of drive per tick) ----------------------------------------------------------
    public static final float STRENGTH_DRAW = 0.2f, JUMP_IDLE_DRAW = 0.02f, DASH_DRAW = 1.0f;
    /** Flat draws in amps for the helmet's sensors. */
    public static final float NIGHT_AMPS = 0.3f, THERMAL_AMPS = 0.8f;
    /** Eu a jump from the suit costs, flat. */
    public static final float JUMP_DRAW = 12f;

    // --- effects --------------------------------------------------------------------------------
    /** Strength: attack damage and break speed per amp of drive, the most each can give, and the carry the pack gains per amp. */
    public static final float STRENGTH_DAMAGE_PER_AMP = 0.15f, STRENGTH_DAMAGE_MAX = 6f;
    public static final float STRENGTH_BREAK_PER_AMP = 0.05f, STRENGTH_BREAK_MAX = 1f;
    public static final float STRENGTH_CARRY_PER_AMP = 0.1f, STRENGTH_CARRY_MAX = 2f;
    /** Jump: jump strength and safe fall per amp of leg and boot drive, and the most. */
    public static final float JUMP_PER_AMP = 0.03f, JUMP_MAX = 0.3f, FALL_PER_AMP = 0.5f, FALL_MAX = 8f;
    /** Dash thrust: acceleration (blocks per tick squared), top speed, the hop on lift-off. */
    public static final float DASH_ACCEL = 0.06f, DASH_TOP_SPEED = 0.9f, DASH_HOP = 0.25f;
    /** Air density that gives full thrust; thinner air gives less in proportion. */
    public static final float REF_AIR_DENSITY = 1.2f;
    /** Walls: a dash that stops against one at more than this speed wears the legs by one point. */
    public static final float DASH_WALL_SPEED = 0.5f;

    // --- sensors --------------------------------------------------------------------------------
    /** Thermal reach in blocks: base plus per cell of fibre, and the scan interval in ticks. */
    public static final float THERMAL_BASE_RANGE = 12f, THERMAL_RANGE_PER_CELL = 6f, THERMAL_MAX_RANGE = 24f;
    public static final int THERMAL_SCAN_TICKS = 5, THERMAL_MAX_ENTRIES = 256;

    // --- module abilities ---------------------------------------------------------------------------
    /** Thermal mask: amps a tick to hold the plate at the ambient. */
    public static final float CLOAK_AMPS = 1.2f;
    /** Jet: amps a tick to work the valve (the thrust itself is fuel burned), vertical acceleration (blocks per tick squared) at full power, the climb it tops out at, and the hold it gives against a fall. */
    public static final float JET_AMPS = 0.3f, JET_ACCEL = 0.08f, JET_TOP = 0.45f;
    /** The chest pack's steer: its push along the movement keys against its lift, and the horizontal speed it holds to (a sprint). */
    public static final float PACK_STEER = 0.5f, PACK_TOP = 0.3f;
    /** Pulses: Eu each costs, ticks before it can fire again, and its reach in blocks at full power. */
    public static final float BURST_MB = 30f, SHOCK_COST = 160f, SCAN_COST = 90f, EMP_COST = 220f, HEAL_COST = 60f, VENT_COST = 40f, BURST_COST = 120f;
    public static final int SHOCK_COOLDOWN = 100, SCAN_COOLDOWN = 60, EMP_COOLDOWN = 200, HEAL_COOLDOWN = 400, VENT_COOLDOWN = 300, BURST_COOLDOWN = 120;
    /** Vent: share of the suit's heat above ambient shed at full power. Burst: thrust along the look, and the lift. */
    public static final float VENT_SHARE = 0.7f, BURST_PUSH = 1.3f, BURST_LIFT = 0.3f;
    public static final float SHOCK_RADIUS = 4f, SHOCK_DAMAGE = 5f, SHOCK_PUSH = 1.4f, SCAN_RADIUS = 28f, EMP_RADIUS = 7f;
    /** Ticks a scanned thing glows and a jammed mob stays slowed and blind. */
    /** A carried charged jar baton dumped into an EMP pulse: Eu that doubles the pulse's power, and the most it adds. */
    public static final float EMP_JAR_REFERENCE_EU = 400f, EMP_JAR_MAX_BOOST = 1f;
    public static final int SCAN_GLOW_TICKS = 160, EMP_TICKS = 140;

    /**
     * The circuit held in an optic module (placeholders). Its gain widens a scan's reach and the thermal lens's range by up to {@code CIRCUIT_REACH}
     * (saturating, {@code gain / (gain + 1)}); its noise makes a scan miss each thing with chance {@code SCAN_MISS x noise} and smears the
     * distance a shared scan reports by {@code SCAN_JITTER x noise}. A scan shared over the endernet stays on the port for {@code SCAN_SHARE_TICKS}.
     */
    public static final float CIRCUIT_REACH = 0.8f, SCAN_MISS = 0.6f, SCAN_JITTER = 0.5f;
    public static final int SCAN_SHARE_TICKS = 1200;

    // --- the module rework ----------------------------------------------------------------------------
    /** Amps of drive a unit of an actuator's power gives (the strength and stride it works at). */
    public static final float ACT_DRIVE = 40f;
    /** A heat pump's extra shed per unit power and flow share; the millilitres a heal draws at the smallest and largest dose. */
    public static final float PUMP_AMPS = 0.4f, PUMP_GAIN = 2f, DOSE_MIN_MB = 50f, DOSE_MAX_MB = 500f;
    /** Ticks a part-spent pool of casts (two modules giving the same cast) waits before it is full again. */
    public static final int POOL_REFILL_TICKS = 200;
    /** The winch: amps a tick while reeling, the reel speed (blocks a tick) at full power of a large drum, the pull (Mu of body moved at that speed) a small drum gives. */
    public static final float REEL_AMPS = 0.8f, REEL_SPEED = 0.6f, REEL_PULL = 400f, REEL_RANGE = 24f;
    // --- grip actuator (an actuator on the hands) ---
    /**
     * At full grip power ({@code min(1, power)}), all the way to the long (force) end of the stroke: St a hand-work stroke gains, grip added to the
     * glove's, carry added to the suit's; all the way to the short (speed) end: how much faster hand-work strokes land and bare-hand digging goes.
     * Amps drawn at full power. Invented: half a good glove's grip again, a quarter of the chest actuator's carry.
     */
    public static final float GRIP_ST_GAIN = 0.75f, GRIP_HOLD = 0.5f, GRIP_CARRY = 0.5f, GRIP_STROKE_SPEED = 0.75f, GRIP_DIG = 1f, GRIP_AMPS = 0.1f;
    // --- mantis blades ---
    /**
     * Blades: Eu the latch and slide draw to put them out (paid like any cast); amps the motor draws to hold them out; ticks after the last charge
     * before they may be drawn again (a second blade module is a spare charge). Invented: a drawing is cheap, the hold cheaper.
     */
    public static final float BLADE_COST = 50f, BLADE_AMPS = 0.3f;
    public static final int BLADE_COOLDOWN = 20;
    /**
     * A blow with the blades out on an empty hand: damage added from the short end of the length axis to the long, times the edge's factor
     * ({@code BLADE_EDGE_SOFT} for a soft edge up to {@code BLADE_EDGE_HARD} at the hardest, against iron-class hardness as the half point);
     * the reach they add; the share of swing speed the long end costs. Short ones are about an iron sword's stab, long ones above a diamond sword.
     */
    public static final float BLADE_DAMAGE_SHORT = 3f, BLADE_DAMAGE_LONG = 7f, BLADE_EDGE_SOFT = 0.6f, BLADE_EDGE_HARD = 1.2f,
            BLADE_REACH_SHORT = 0.5f, BLADE_REACH_LONG = 1.5f, BLADE_SWING_LOSS = 0.3f;
    /** Glove points a blade hit costs, and the extra per point of hardness the struck armour has over the edge. */
    public static final float BLADE_WEAR = 1f, BLADE_WEAR_PER_HARDNESS = 0.5f;
    // --- sync -----------------------------------------------------------------------------------
    /** Ticks between writing the battery's drain and the suit's state back to the stacks (every change would resend the slot). */
    public static final int WRITE_TICKS = 20;

    // --- gun mounts ---
    /** Ticks a mount group rests after a volley or a ripple. */
    public static final int MOUNT_COOLDOWN = 10;
    /** Ticks between mounts in a ripple. */
    public static final int RIPPLE_GAP = 4;
    /** Eu a mount's folding motor draws to present the gun, per shot. */
    public static final float MOUNT_FIRE_COST = 0.5f;

    /** Invented. Blocks a prototype suit must carry its wearer under power to prove itself, and the most a second's step counts as carrying. */
    public static final int PROTOTYPE_CARRY_BLOCKS = 100, PROTOTYPE_CARRY_STEP = 30;
    /** Share of a mounted barrel's heat that goes into the suit's heat. */
    public static final float MOUNT_HEAT_SHARE = 1f;
    /** Blocks a circuit's gain adds to a mount's acquisition range, as {@code gain/(gain+1)} of this. */
    public static final float MOUNT_AIM_RANGE = 48f;
    /** Base blocks a circuit-aimed mount acquires a target at with no gain. */
    public static final float MOUNT_AIM_BASE = 16f;
    /** Degrees of aim error a circuit's noise adds. */
    public static final float MOUNT_AIM_NOISE_DEG = 6f;
    /** Palm boss (exo glove addon): share of a circuit's aim error, and of the barrel heat passed into the suit, left on a palm mount. */
    public static final float PALM_BOSS_STEADY = 0.5f, PALM_BOSS_HEAT = 0.6f;

    /** Invented. What each blob switched on in an exo bracer draws, Eu a tick. */
    public static final float TARGETING_AMPS = 0.3f, PAGER_AMPS = 0.1f, BREADCRUMB_AMPS = 0.1f, DEADMAN_AMPS = 0.1f;
    /** Invented. Eu the bracer pays for each mark laid by someone who has Mark and Fire only from its Targeting blob. */
    public static final float TARGETING_MARK_COST = 30f;
    /** Ticks between pages one wearer can be sent. */
    public static final int PAGE_TICKS = 40;
}
