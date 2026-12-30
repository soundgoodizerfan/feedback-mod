// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.Qu;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;

/**
 * Tuning constants for the item code.
 * Every figure is a placeholder or invented unless its comment says it comes from the slice design.
 */
public final class ItemTuning {

    private ItemTuning() {
    }
    /**
     * Invented. The one swing of a hand with a tool: it reaches bronze (hardness 10, so the first bronze plate and the first bench can be made by
     * hand) and the top of a bench charge. The playtest asked for a harder swing (2026-10-15); the swing choice itself is gone (2026-11-29).
     */
    public static final St HAND_SWING_ST = new St(10f);

    /** Invented. The same swing with the Strength effect on: over wrought iron's hardness of 10, under steel's 15. */
    public static final St HAND_SWING_STRENGTH_ST = new St(12f);

    /**
     * Invented. Food exhaustion per St of a hand swing; vanilla takes 4 exhaustion per hunger point
     * and 0.1 per melee attack. A heavy swing (5 St) costs 0.25, so sixteen of them are one point --
     * a working arm gets hungry, and harder work gets hungrier.
     */
    public static final float HAND_SWING_EXHAUSTION_PER_ST = 0.05f;

    /** Invented. Ticks between strokes of hand work held by use: a stroke every 8 ticks is two and a half a second, the pace of a worked arm. */
    public static final int HAND_STROKE_TICKS = 8;

    /**
     * Invented. The heat a charged rod (a blaze rod) carries when it is made: a small warmth over {@code ThermalTuning.WARM_TU}. Its slow
     * cooling (the rod's material {@code cooling_rate}) takes it to WARM_TU in about 24000 t (20 min), when it is a Spent Blaze Rod.
     */
    public static final Tu ROD_CHARGE_TU = new Tu(160f);

    /** The share of every hand-work stroke lost to a piece held in the other hand: none, hand work is as balanced. */
    public static final float HAND_WOBBLE = 0f;

    /**
     * Invented. The share a stroke gains when the piece is clamped in a vice instead of held in the hand: it cannot shift, so the blow all goes
     * in. The play in the vice's screw ({@code ThreadScrew.Screw#looseness}) takes some of it back.
     */
    public static final float VICE_HOLD_GAIN = 0.12f;

    /** Invented. What one stroke of a hand saw bears on the wood, before the blade's thickness scales it: the arm's own figure, as the file's. */
    public static final St HAND_SAW_ST = new St(7f);

    /** Invented. Work (Wu) a log or plank block takes to saw through; each stroke delivers the saw's St over the wood's hardness. */
    public static final float HAND_SAW_WORK = 6f;

    /** Invented. A test strip reads a food's toxin, in Qu/mB, in quarter steps of a full strength ({@link ProcessTuning#FOOD_QU_PER_STRENGTH}): four bands, never a figure it cannot stand behind. */
    public static final float TEST_STRIP_RESOLUTION_TOXIN = 0.25f * ProcessTuning.FOOD_QU_PER_STRENGTH;

    /**
     * SLICE: the crude thermometer resolves to 25 Tu.
     *
     * <h3>The number is chosen to be not quite enough</h3>
     * Steel's window is 60 Tu wide, so this splits it into two and a bit -- the player can tell
     * they are roughly in it and never exactly where. That is the point. An instrument that made
     * the window trivial would end the beat on purchase, and philosophy 10 is explicit that better
     * equipment narrows the distribution and never collapses it. A later thermometer buys
     * significant figures here and nothing else; it is one number.
     */
    public static final Tu THERMOMETER_RESOLUTION_TU = new Tu(25f);

    /**
     * A liquid thermometer's step is this over how much more the liquid expands than its glass (per Tu). Fixed so mercury in soda-lime glass
     * (6e-5 against 9e-6) reads 5 Tu: a few times finer than the metal-foil thermometer, so a fine column is worth building, and still coarse
     * enough that a window of 10 Tu is only two or three steps wide. Invented; the step is cut to the nearest half and never under a half.
     */
    public static final float LIQUID_THERMOMETER_K = 2.55e-4f;

    /** The cook probe's step, as a share (cook, char and water are fractions). Invented. */
    public static final float COOK_PROBE_RESOLUTION = 0.1f;

    /** The pyrometer's step: finer than the thermometer because a lens gathers the glow onto a sensor. Invented. */
    public static final Tu PYROMETER_RESOLUTION_TU = new Tu(10f);

    /** How far a pyrometer sees a hot vessel, in blocks. Invented. */
    public static final float PYROMETER_RANGE_BLOCKS = 24f;

    /**
     * Invented: the carried pressure gauge reads in half-Pu steps. The danger line is 5 Pu,
     * critical 7 and a boiler starts to seep at 3.5, so a half step lets the player see the
     * danger line coming without ever reading the exact figure.
     */
    public static final Pu PRESSURE_GAUGE_RESOLUTION_PU = new Pu(0.5f);

    /** The XP meter's step for a level: whole levels, so a finer reading needs a fitted circuit. [OPEN] until played */
    public static final float XP_METER_RESOLUTION_LEVEL = 1f;

    /** The XP meter's step for points held: fives. [OPEN] until played */
    public static final float XP_METER_RESOLUTION_POINTS = 5f;

    /**
     * SLICE: the crude calipers resolve a machine's condition to five per cent.
     *
     * <h3>Coarse on purpose, and coarser than the adjective in one place</h3>
     * The free bands are 2, 13, 20 and 35 points wide, so five per cent is finer than the eye
     * everywhere except the top -- a hammer reading 100% might be anywhere in the sound band. That
     * is the right failure: the figure is bought to tell a marked head from a battered one and to
     * watch the number move, not to detect the very first wasted blow. A later pair buys
     * significant figures here and nothing else.
     */
    public static final float CALIPERS_RESOLUTION_CONDITION = 0.05f;

    /** Calipers read a part's dimensions to this, in mm. */
    public static final float CALIPERS_RESOLUTION_MM = 0.1f;

    /** An interferometer reads a part's dimensions to this, in mm (a fringe count, a hundred times finer than calipers). */
    public static final float INTERFEROMETER_RESOLUTION_MM = 0.001f;

    /** The survey meter: reach in blocks, the step its ore count reads to, and the wait between uses. Placeholders. */
    public static final int SURVEY_RADIUS = 16, SURVEY_COOLDOWN_TICKS = 40;

    public static final float SURVEY_RESOLUTION = 8f;

    /** Invented. Oil reads as a block count would: this many per block that the nearest basin's circle reaches into the survey radius. */
    public static final float SURVEY_OIL_PER_BLOCK = 4f;

    /** Invented. Thaumaturge aura on the survey meter: the share of its base aura a chunk's vis must hold to read as an anomaly, and the wobble (width, centred) on that reading. */
    public static final float SURVEY_AURA_MIN_SHARE = 1.2f, SURVEY_AURA_WOBBLE = 0.3f;

    /**
     * Placeholder. What each electrical instrument can resolve (philosophy 10: tiers buy
     * significant figures, never access). The electroscope is coarse on purpose -- it says a wire
     * is live and roughly how hard, not how much is flowing.
     */
    public static final float GALVANOMETER_RESOLUTION_AMPS = 0.25f;

    /** Placeholder. A multimeter: its step and the faintest current it answers to, in amps. */
    public static final float MULTIMETER_RESOLUTION_AMPS = 0.05f, MULTIMETER_FLOOR_AMPS = 0.05f;

    /** Placeholder. A water manometer and a Bourdon standard: coarser and finer than the pressure gauge's step, in Pu. */
    public static final float MANOMETER_RESOLUTION_PU = 2f, BOURDON_STANDARD_RESOLUTION_PU = 0.1f;

    /** Placeholder. A bare photocell's step, in light levels: five bands of the scale. */
    public static final float PHOTOCELL_RESOLUTION = 3f;

    /** Placeholder. A photomultiplier's step in light levels, and the faintest light it answers to. */
    public static final float PHOTOMULTIPLIER_RESOLUTION = 0.1f, PHOTOMULTIPLIER_FLOOR = 0.05f;

    /** Placeholder. A leaf radiation detector and a scintillation counter: step and faintest field, in Ru. */
    public static final float LEAF_DETECTOR_RESOLUTION = 2f, LEAF_DETECTOR_FLOOR_RU = 1.5f, SCINTILLATION_RESOLUTION = 0.01f, SCINTILLATION_FLOOR_RU = 0.02f;

    /** Placeholder. An analytical balance's step, in Mu. */
    public static final float ANALYTICAL_BALANCE_RESOLUTION = 0.001f;

    /** Placeholder. An indenter's step in hardness; a hardness step this fine or finer is printed as a figure, not a file rung. */
    public static final float INDENTER_RESOLUTION = 0.1f;

    /** Placeholder. A fly-ball and a strobe tachometer's step, in RPM, and a torque arm's, in Su. */
    public static final float FLYBALL_TACHOMETER_RESOLUTION_RPM = 8f, STROBE_TACHOMETER_RESOLUTION_RPM = 0.1f, TORQUE_ARM_RESOLUTION_SU = 1f;

    /** How often a mounted calipers notes the condition of a machine standing still, and a mounted survey meter looks, ticks. */
    public static final int CALIPERS_MOUNTED_PERIOD_TICKS = 10, SURVEY_MOUNTED_PERIOD_TICKS = 100;

    /** Placeholder. The faintest current a galvanometer reads with no circuit fitted, in amps, and the faintest radiation rate a Geiger counter reads, in Ru: fainter is no reading (a fitted circuit's gain lowers both). */
    public static final float GALVANOMETER_FLOOR_AMPS = 0.2f, GEIGER_FLOOR_RU = 0.3f;

    /** A light meter's step, in light levels: a photocell tells a lit room from a lamp, not level 7 from level 8. Invented. */
    public static final float LIGHT_METER_RESOLUTION = 2f;

    public static final float ELECTROSCOPE_RESOLUTION_BANDS = 1f;

    /** Placeholder. Noise floor, in steps: even a sound probe reads a little off (philosophy 10). */
    public static final float MASS_PROBE_NOISE_STEPS = 0.4f;

    /** Placeholder. Extra noise, in steps, for a probe cracked to its floor. */
    public static final float MASS_PROBE_CRACKED_NOISE_STEPS = 6f;

    /** Hydrometer: state of charge it reads to, as a share. */
    public static final float HYDROMETER_RESOLUTION = 0.05f;


    // --- the jar baton (wiki/Jar_Baton.md) -------------------------------------------------------

    /** Placeholder. The band a baton's handle is rated for; a jar of a higher band, or a wet holder, shocks the holder. */
    public static final io.github.soundgoodizerfan.feedback.core.unit.VoltageBand BATON_RATING_BAND = io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.HV;

    /** Placeholder. Stagger ticks per packet's worth of Eu discharged, capped at {@link #BATON_STAGGER_MAX_TICKS}. */
    public static final float BATON_STAGGER_TICKS_PER_PACKET = 5f;

    public static final int BATON_STAGGER_MAX_TICKS = 60;

    /** Placeholder. Fraction of speed a discharged-into target loses while staggered. */
    public static final double BATON_STAGGER_SLOW = 0.5;

    /** Placeholder. Hand iron: slowest cooling rate (Tu/t) of the iron, heat each held tick draws into the joint, hottest a fire may leave it. */
    public static final TuRate IRON_COOLING_TU_PER_TICK = new TuRate(0.3f);

    public static final float IRON_MAX_TU = 450f;

    public static final int SOLDER_PAD_MAX_DWELL_TICKS = 200;

    public static final int SOLDER_LEAVE_LINGER_TICKS = 40;

    /** Placeholder. Parts one wick lifts before it is spent (a count; a wick is a braid of copper wire that soaks solder as it is used). */
    public static final int WICK_LIFTS = 8;

    /** Placeholder. Component tester: finest step it tells apart on a 0-1 figure (response, condition). */
    public static final float TESTER_RESOLUTION = 0.05f;


    // --- basic electronics phase 4: every figure below is a placeholder ------------

    /** Placeholder. Circuit: parts one board carries; a piezo plate rings as a clock only at or above this coupling. */
    public static final int CIRCUIT_MAX_PARTS = 4;

    /** Placeholder. The step a dosimeter prints dose to (Ru x s). */
    public static final float DOSIMETER_RESOLUTION = 10f;

    /** Placeholder. A Geiger counter: clicks per second with nothing near, and per Ru; the resolution it prints to. */
    public static final float GEIGER_BACKGROUND_CPS = 0.4f, GEIGER_CPS_PER_RU = 2f, GEIGER_RESOLUTION = 0.1f;

    /** Placeholder. Charge one weld of the hand arc welder draws from a battery, in Eu (about the 40 ticks of the hold). */
    public static final float WELDER_CHARGE_PER_WELD = 2000f;

    /** Placeholder. Ticks the player holds the welder on a modular item in the other hand for one weld. */
    public static final int WELDER_USE_TICKS = 40;

    /** Placeholder. How far each weld lowers a part's maximum condition: a repaired part is never as good as new. */
    public static final float WELDER_MAX_STEP = 0.1f;

    /** Placeholder. The lowest maximum condition repeated welding can leave a part at. */
    public static final float WELDER_MAX_FLOOR = 0.5f;

    /** Placeholder. Condition the welder's own electrode loses per weld (it keeps working at {@link #WELDER_ELECTRODE_FLOOR}). */
    public static final float WELDER_ELECTRODE_WEAR = 0.01f;

    /** Placeholder. The worst a welder's electrode gets: it welds on, only worn. */
    public static final float WELDER_ELECTRODE_FLOOR = 0.25f;

    /** Placeholder. Filler metal for a part whose material cannot be told (a machine with no housing material): plain iron. */
    public static final net.minecraft.resources.ResourceLocation WELDER_DEFAULT_FILLER = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "iron");

    /** The flux meter's step, as a fraction of full power. [OPEN] until played */
    public static final float FLUX_METER_RESOLUTION = 0.05f;

    /** Placeholder. Discs a sound record stamper presses before its groove is worn flat; a rough one starts at half. */
    public static final int RECORD_STAMPER_PRESSINGS = 64;
}
