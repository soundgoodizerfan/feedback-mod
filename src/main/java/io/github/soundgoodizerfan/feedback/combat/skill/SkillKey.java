// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

/**
 * Every skill id code asks about ({@code Skills.unlocked(who, SkillKey.BRACE)}): the {@code unlock} of a node in
 * {@code data/feedback/style/*.json}, or a move a worn item grants. A renamed skill used to fail silently; now the
 * constants are checked against the styles at every reload ({@link Styles}) and by {@code scripts/check_skill_ids.py}.
 * A move that is only ever granted by gear (no style teaches it) is listed in {@link #GEAR_ONLY}.
 */
public final class SkillKey {

    private SkillKey() {
    }

    public static final String AFTERBURNER = "afterburner";
    public static final String AFTERIMAGE = "afterimage";
    public static final String AIR_STEP = "air_step";
    public static final String ANSWER = "answer";
    public static final String BOWLING = "bowling";
    public static final String BRACE = "brace";
    public static final String BREAK_FREE = "break_free";
    public static final String CAN_OPENER = "can_opener";
    public static final String CATCH_FIELD = "catch_field";
    public static final String CLOUD = "cloud";
    public static final String COLD_BARREL = "cold_barrel";
    public static final String COLD_SNAP = "cold_snap";
    public static final String DRIP = "drip";
    public static final String HEAT_SINK = "heat_sink";
    public static final String MIST = "mist";
    public static final String NEEDLE = "needle";
    public static final String SLICK = "slick";
    public static final String CAUTERIZE = "cauterize";
    public static final String CHAIN_GANG = "chain_gang";
    public static final String CHALLENGE = "challenge";
    public static final String COIN_FLIP = "coin_flip";
    public static final String DISARM = "disarm";
    public static final String DISCHARGE = "discharge";
    public static final String DOUBLE_BOOKED = "double_booked";
    public static final String DOUBLE_DOWN = "double_down";
    public static final String EXECUTE = "execute";
    public static final String EXHAUST_SEAL = "exhaust_seal";
    public static final String EXPLOIT = "exploit";
    public static final String FIELD_DRESSING = "field_dressing";
    public static final String FLURRY = "flurry";
    public static final String FOLLOW_THROUGH = "follow_through";
    public static final String FRENZY = "frenzy";
    public static final String GRAB = "grab";
    public static final String GRIT_TEETH = "grit_teeth";
    public static final String GROUND_SHOCK = "ground_shock";
    public static final String HUMAN_SHIELD = "human_shield";
    public static final String JOLT = "jolt";
    public static final String KICK = "kick";
    public static final String LET_IT_RIDE = "let_it_ride";
    public static final String LODESTONE = "lodestone";
    public static final String NO_BREATHING_ROOM = "no_breathing_room";
    public static final String OPENING = "opening";
    public static final String PASS_IT_ON = "pass_it_on";
    public static final String PASSING_CUT = "passing_cut";
    public static final String PLANTED = "planted";
    public static final String POCKET_SAND = "pocket_sand";
    public static final String POINT_BLANK = "point_blank";
    public static final String QUAKE_LEAP = "quake_leap";
    public static final String QUICK_SWITCH = "quick_switch";
    public static final String QUIET_KILL = "quiet_kill";
    public static final String RAILCOIN = "railcoin";
    public static final String RAIL_RUN = "rail_run";
    public static final String RECKONING = "reckoning";
    public static final String REEL_IN = "reel_in";
    public static final String RESCUE_LINE = "rescue_line";
    public static final String RETURN_FIRE = "return_fire";
    public static final String RIPOSTE = "riposte";
    public static final String RISING_TEMPO = "rising_tempo";
    public static final String ROCKET_UPPERCUT = "rocket_uppercut";
    public static final String SCORCH = "scorch";
    public static final String SHADOW_STEP = "shadow_step";
    public static final String SHIELD_SURF = "shield_surf";
    public static final String SHIELD_WALL = "shield_wall";
    public static final String SIZE_UP = "size_up";
    public static final String SLAM = "slam";
    public static final String SLINGSHOT = "slingshot";
    public static final String SLIP = "slip";
    public static final String SLIP_THROUGH = "slip_through";
    public static final String SLOW_COOKER = "slow_cooker";
    public static final String SMOKE_STEP = "smoke_step";
    public static final String SPREAD = "spread";
    public static final String STAFF_GUARD = "staff_guard";
    public static final String STEAM_BURST = "steam_burst";
    public static final String STRING_UP = "string_up";
    public static final String TELL = "tell";
    public static final String THROUGH_IT = "through_it";
    public static final String THROW = "throw";
    public static final String THROWBACK = "throwback";
    public static final String UNMOVED = "unmoved";
    public static final String UPPERCUT = "uppercut";
    public static final String VANISH = "vanish";
    public static final String WALKING_FIRE = "walking_fire";
    public static final String DEAD_TO_RIGHTS = "dead_to_rights";
    public static final String WEAK_POINT = "weak_point";
    public static final String WALL_KICK = "wall_kick";
    public static final String BACK_TO_BACK = "back_to_back";
    public static final String BOUNCE_BACK = "bounce_back";
    public static final String NOT_TODAY = "not_today";
    public static final String SCAR_TISSUE = "scar_tissue";
    public static final String WALK_IT_OFF = "walk_it_off";
    public static final String WITH_ME = "with_me";

    public static final String CATCH = "catch";
    public static final String EMPTY_COAT = "empty_coat";
    public static final String DISCUS = "discus";
    public static final String FRIENDLY_FIRE = "friendly_fire";
    public static final String PASS_ALONG = "pass_along";
    public static final String PICK_ON_ME = "pick_on_me";
    public static final String SLIDE = "slide";
    public static final String SNOWPLOW = "snowplow";
    public static final String STARE_DOWN = "stare_down";
    public static final String TORO = "toro";
    public static final String SUN_FLASH = "sun_flash";
    public static final String WRECKING_BALL = "wrecking_ball";

    /** Ids that only worn gear grants, so no style teaches them. */
    public static final java.util.Set<String> GEAR_ONLY = java.util.Set.of();

    // Casts gear opens: MoveCasts, FightCasts, ShowCasts, TeamCasts.
    public static final String BACKBLAST = "backblast";
    public static final String BANK_SHOT = "bank_shot";
    public static final String BLAST_JUMP = "blast_jump";
    public static final String BROADSIDE = "broadside";
    public static final String BURROW = "burrow";
    public static final String CHAIN_REACTION = "chain_reaction";
    public static final String CLING = "cling";
    public static final String CLOUD_NINE = "cloud_nine";
    public static final String CROSSFIRE = "crossfire";
    public static final String DOGFIGHT = "dogfight";
    public static final String EMPLACEMENT = "emplacement";
    public static final String EVERYTHING_MUST_GO = "everything_must_go";
    public static final String FAN = "fan";
    public static final String FOLLOW_THE_BLADE = "follow_the_blade";
    public static final String FUNGO = "fungo";
    public static final String GRAVE = "grave";
    public static final String GRIND = "grind";
    public static final String HARPOON = "harpoon";
    public static final String ICE_LINE = "ice_line";
    public static final String JUMP_LEAD = "jump_lead";
    public static final String KICKBACK = "kickback";
    public static final String KITE = "kite";
    public static final String LIGHTNING_ROD = "lightning_rod";
    public static final String LISTEN = "listen";
    public static final String LONG_BALL = "long_ball";
    public static final String METEOR = "meteor";
    public static final String MINCER = "mincer";
    public static final String MUSTER = "muster";
    public static final String OVERDRIVE = "overdrive";
    public static final String PENDULUM = "pendulum";
    public static final String PINBALL = "pinball";
    public static final String POGO = "pogo";
    public static final String POLE_VAULT = "pole_vault";
    public static final String POWDER_KEG = "powder_keg";
    public static final String REAPER = "reaper";
    public static final String RESUPPLY = "resupply";
    public static final String RETURN_SALVO = "return_salvo";
    public static final String RODEO = "rodeo";
    public static final String ROTOR = "rotor";
    public static final String SCISSOR = "scissor";
    public static final String SKEWER = "skewer";
    public static final String SKIM = "skim";
    public static final String SPILL = "spill";
    public static final String SPLIT_FIRE = "split_fire";
    public static final String SPOTLIGHT = "spotlight";
    public static final String SPRING_HEEL = "spring_heel";
    public static final String SPRINGBOARD = "springboard";
    public static final String THROUGH_THE_FLOOR = "through_the_floor";
    public static final String TOBOGGAN = "toboggan";
    public static final String TOLL = "toll";
    public static final String TOW = "tow";
    public static final String TRIPLINE = "tripline";
    public static final String UPDRAFT = "updraft";
    public static final String WARM_BODY = "warm_body";
    public static final String ZIPLINE = "zipline";
}
