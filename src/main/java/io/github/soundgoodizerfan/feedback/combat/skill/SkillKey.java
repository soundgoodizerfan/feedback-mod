// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

/**
 * Every skill id code asks about ({@code Skills.unlocked(who, SkillKey.SHIELD_BASH)}): the {@code unlock} of a node in
 * {@code data/feedback/skill_tree/*.json}, or a move a worn item grants. A renamed skill used to fail silently; now the
 * constants are checked against the trees at every reload ({@link SkillTrees}) and by {@code scripts/check_skill_ids.py}.
 * A move that is only ever granted by gear (no node unlocks it) is listed in {@link #GEAR_ONLY}.
 */
public final class SkillKey {

    private SkillKey() {
    }

    public static final String AMBUSH = "ambush";
    public static final String ANSWER = "answer";
    public static final String BACKSTAB = "backstab";
    public static final String BARBED_SHAFT = "barbed_shaft";
    public static final String BLADE_FLOURISH = "blade_flourish";
    public static final String BLOOD_UP = "blood_up";
    public static final String BOWLING = "bowling";
    public static final String BRACE = "brace";
    public static final String BRACED_DRAW = "braced_draw";
    public static final String BREACH_KICK = "breach_kick";
    public static final String BREAK_FREE = "break_free";
    public static final String BREATHER = "breather";
    public static final String BURNING_GROUND = "burning_ground";
    public static final String CALLED_DRAW = "called_draw";
    public static final String CALLUSED_HANDS = "callused_hands";
    public static final String CASE_FILE = "case_file";
    public static final String CLAWHOLD = "clawhold";
    public static final String CLOSE_WORK = "close_work";
    public static final String COIN_FLIP = "coin_flip";
    public static final String CONCEALED_CARRY = "concealed_carry";
    public static final String CONCUSSIVE = "concussive";
    public static final String CONDUCTOR = "conductor";
    public static final String CRUSH = "crush";
    public static final String CULLING = "culling";
    public static final String DAZZLE = "dazzle";
    public static final String DEAD_EYE = "dead_eye";
    public static final String DRAW_SWITCH = "draw_switch";
    public static final String DULL_EDGE = "dull_edge";
    public static final String EDGE = "edge";
    public static final String EXPLOIT = "exploit";
    public static final String FAR_END = "far_end";
    public static final String FAR_SIGHT = "far_sight";
    public static final String FEINT = "feint";
    public static final String FIST_CHOP = "fist_chop";
    public static final String FIST_JAB = "fist_jab";
    public static final String FIST_LUNGE = "fist_lunge";
    public static final String FIST_SWEEP = "fist_sweep";
    public static final String FOLLOW_THROUGH = "follow_through";
    public static final String GOUGE = "gouge";
    public static final String GRAB = "grab";
    public static final String GRIT = "grit";
    public static final String GRIT_TEETH = "grit_teeth";
    public static final String GUN_FU_BAYONET = "gun_fu_bayonet";
    public static final String GUN_FU_BRACED_FIRE = "gun_fu_braced_fire";
    public static final String GUN_FU_BRAND = "gun_fu_brand";
    public static final String GUN_FU_CHAMBER = "gun_fu_chamber";
    public static final String GUN_FU_DODGE_CHARGE = "gun_fu_dodge_charge";
    public static final String GUN_FU_DUAL = "gun_fu_dual";
    public static final String GUN_FU_HEAVY_BUTT = "gun_fu_heavy_butt";
    public static final String GUN_FU_HOT_CLEAR = "gun_fu_hot_clear";
    public static final String GUN_FU_MUZZLE_STAGGER = "gun_fu_muzzle_stagger";
    public static final String GUN_FU_PISTOL_WHIP = "gun_fu_pistol_whip";
    public static final String GUN_FU_POWDER_BURN = "gun_fu_powder_burn";
    public static final String GUN_FU_RETURN_FIRE = "gun_fu_return_fire";
    public static final String GUN_FU_ROLL_WITH_KICK = "gun_fu_roll_with_kick";
    public static final String GUN_FU_SPENT_CASE_DRAW = "gun_fu_spent_case_draw";
    public static final String GUN_FU_SPIN = "gun_fu_spin";
    public static final String HARDNESS_GAP = "hardness_gap";
    public static final String HELD_DRAW = "held_draw";
    public static final String HERD_READ = "herd_read";
    public static final String HUSH_THE_KILL = "hush_the_kill";
    public static final String IMMOVABLE = "immovable";
    public static final String KICK = "kick";
    public static final String LAST_STAND = "last_stand";
    public static final String LONG_SHADOW = "long_shadow";
    public static final String MACE_QUAKE = "mace_quake";
    public static final String OPENING = "opening";
    public static final String OPENING_CUT = "opening_cut";
    public static final String PATTERN = "pattern";
    public static final String PHALANX = "phalanx";
    public static final String PIN_DOWN = "pin_down";
    public static final String PLATE_UP = "plate_up";
    public static final String POINT_BLANK_DRAW = "point_blank_draw";
    public static final String PRESSURE_POINT = "pressure_point";
    public static final String PRY_OPEN = "pry_open";
    public static final String PUMMEL_PIN = "pummel_pin";
    public static final String QUARRY_BREATH = "quarry_breath";
    public static final String QUARRY_MARK = "quarry_mark";
    public static final String QUENCH = "quench";
    public static final String READ_THE_DRAW = "read_the_draw";
    public static final String READ_THE_ROOM = "read_the_room";
    public static final String REBUKE = "rebuke";
    public static final String RECKONING = "reckoning";
    public static final String RENDING_HEEL = "rending_heel";
    public static final String REPRISAL = "reprisal";
    public static final String RIGHT_TOOL = "right_tool";
    public static final String RIPOSTE = "riposte";
    public static final String RISING_TEMPO = "rising_tempo";
    public static final String RISING_UPPERCUT = "rising_uppercut";
    public static final String ROLL_WITH_IT = "roll_with_it";
    public static final String ROUND_THE_CORNER = "round_the_corner";
    public static final String RUNNING_START = "running_start";
    public static final String SCORCH = "scorch";
    public static final String SEAR_SHUT = "sear_shut";
    public static final String SEARING_STRIKE = "searing_strike";
    public static final String SECOND_MARK = "second_mark";
    public static final String SLIP = "slip";
    public static final String SNAP_SHOT = "snap_shot";
    public static final String SOFT_SPOT = "soft_spot";
    public static final String SPEAR_VAULT = "spear_vault";
    public static final String SPOOR = "spoor";
    public static final String TAINTED_WOUND = "tainted_wound";
    public static final String TEAR_STRAPS = "tear_straps";
    public static final String TELL = "tell";
    public static final String THICK_SMOKE = "thick_smoke";
    public static final String THREAD_THE_GAP = "thread_the_gap";
    public static final String THROW = "throw";
    public static final String THROWBACK = "throwback";
    public static final String TIPPING_POINT = "tipping_point";
    public static final String WALL_KICK = "wall_kick";
    public static final String WALL_REBOUND = "wall_rebound";
    public static final String WALL_SMASH = "wall_smash";
    public static final String WIND_BACK = "wind_back";

    /** Ids that only worn gear grants, so no tree node names them. */
    public static final java.util.Set<String> GEAR_ONLY = java.util.Set.of();
}
