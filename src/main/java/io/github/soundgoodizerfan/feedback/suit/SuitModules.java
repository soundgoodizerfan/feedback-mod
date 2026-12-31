// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The suit's upgrade modules and the plain parts on its pieces. A module is a finished item held whole in an upgrade slot of an armour
 * piece, and holds <b>one mechanism</b> ({@link #OPTIC} and up). Which pieces a mechanism works on, and what it does there, is
 * {@link #function}: the module array a rig reads is indexed by <b>function</b> ({@link #LENS}, {@link #STRENGTH}, {@link #DASH} ...), so the
 * same actuator is strength on the chest and stride on the legs. Each function holds its power ({@code mod[f]}, 0.25 to 1.5), its tuned-axis
 * share ({@code mod[COUNT + f]}), how many modules give it ({@code mod[2 COUNT + f]}), the supports held ({@code mod[3 COUNT + f]}) and a second
 * figure ({@code mod[4 COUNT + f]}). Inside one piece forces add, senses take the best, and casts pool (their modules are charges).
 *
 * <p>The spring, tread, armour plate, heat plate and filter bed are not modules: they are addon roles on the piece, plain physics that works
 * unpowered, read from {@code pas} (ids {@link #SPRING} and up, power at {@code [id]}, axis share at {@code [PCOUNT + id]}).
 *
 * <p>Attribute effects are transient modifiers set when the fit or power changes ({@link #attributes}); per-tick ones run in {@link #tick}; damage
 * and landing ones are events here. Whatever they cost is Eu added to the battery's pending draw.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SuitModules {

    private SuitModules() {
    }

    // --- mechanisms: what a module holds (the figure a baked slot carries) ---------------------------
    public static final int OPTIC = 1, ACTUATOR = 2, THRUSTER = 3, COIL = 4, HEATPUMP = 5, MASK = 6, DISPENSER = 7, WINCH = 8, MOUNT = 9, PROGRAM = 10, BLADE = 11;
    /** Mechanism ids are 1-based; index 0 is none. The name is also the lang key suffix. */
    private static final String[] KEYS = {"", "optic", "actuator", "thruster", "coil", "heatpump", "mask", "dispenser", "winch", "mount", "program", "blade"};

    /** The name key of mechanism {@code id} (translate {@code modular.feedback.variant.<key>}), or empty for none. */
    public static String key(int id) {
        return id > 0 && id < KEYS.length ? KEYS[id] : "";
    }

    // --- pieces ---------------------------------------------------------------------------------------
    public static final int HEAD = 0, CHEST = 1, LEGS = 2, FEET = 3, HANDS = 4;
    /** The exo bracer's place ({@link Wrist}): not part of the suit's rig, so {@link ExoSuit} never reads it. */
    public static final int WRIST = 5;

    // --- functions: what a mechanism does on a piece ---------------------------------------------------
    public static final int LENS = 1, STRENGTH = 2, STRIDE = 3, DASH = 4, JET = 5, MAGNET = 6, MAGBOOT = 7, PUMP = 8, CLOAK = 9, DOSE = 10, REEL = 11, MOUNT_FN = 12, PROGRAM_FN = 13, PACK = 14, BLADE_FN = 15, GRIP_FN = 16;
    /** Functions are 1-based; a module array holds each function's power at {@code [f]} and the rest in blocks of {@link #COUNT}. */
    public static final int COUNT = 17;
    /** A module array's length: five blocks of figures, then the held circuit's gain, noise and heater. */
    static final int SLOTS = 5 * COUNT + 3;
    private static final int GAIN = 5 * COUNT, NOISE = 5 * COUNT + 1, HEATER = 5 * COUNT + 2;

    /** The function mechanism {@code mech} has on piece {@code piece} ({@link #HEAD} ..), 0 where the real mechanism would not work. */
    public static int function(int mech, int piece) {
        return switch (mech) {
            // on the wrist the optic is its scan alone: the lens switches are the suit's, and the bracer has none
            case OPTIC -> piece == HEAD || piece == WRIST ? LENS : 0;
            case ACTUATOR -> piece == CHEST ? STRENGTH : piece == LEGS ? STRIDE : piece == HANDS ? GRIP_FN : 0;
            case THRUSTER -> piece == CHEST ? PACK : piece == LEGS ? DASH : piece == FEET ? JET : 0;
            case COIL -> piece == CHEST ? MAGNET : piece == FEET ? MAGBOOT : 0;
            case HEATPUMP -> piece == CHEST ? PUMP : 0;
            case MASK -> piece == CHEST ? CLOAK : 0;
            case DISPENSER -> piece == CHEST || piece == WRIST ? DOSE : 0;
            case WINCH -> piece == CHEST || piece == WRIST ? REEL : 0;
            case PROGRAM -> piece == HEAD || piece == WRIST ? PROGRAM_FN : 0;
            // a blade slides along the forearm, so only the hands piece holds one
            case BLADE -> piece == HANDS ? BLADE_FN : 0;
            case MOUNT -> piece == CHEST || piece == LEGS || piece == HANDS ? MOUNT_FN : 0;
            default -> 0;
        };
    }

    /** Whether a function adds up inside one piece (a force); the others take the best (a sense) or just count (a cast's charge). */
    private static boolean force(int f) {
        return f == STRENGTH || f == STRIDE || f == DASH || f == JET || f == MAGNET || f == MAGBOOT || f == PUMP || f == DOSE || f == REEL || f == MOUNT_FN || f == PROGRAM_FN || f == PACK || f == GRIP_FN;
    }

    /** Adds one held module's figures to module array {@code m}: forces add (the axis weighted by power), senses take the best, every one counts. */
    static void add(float[] m, int f, float pow, float arg, int sup, float extra) {
        float had = m[f];
        if (force(f)) {
            m[f] = had + pow;
            m[COUNT + f] = (m[COUNT + f] * had + arg * pow) / Math.max(1e-4f, had + pow);
        } else if (pow > had) {
            m[f] = pow;
            m[COUNT + f] = arg;
        }
        m[2 * COUNT + f] += 1f;
        m[3 * COUNT + f] = (int) m[3 * COUNT + f] | sup;
        m[4 * COUNT + f] = Math.max(m[4 * COUNT + f], extra);
    }

    /** A powered grip actuator worked to the short end of its stroke digs faster with the bare hand. */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onBareDig(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        // read from the worn stacks, not the server's run: the client breaks blocks by its own count, so both sides must agree
        net.minecraft.world.entity.player.Player p = event.getEntity();
        if (!p.getMainHandItem().isEmpty())
            return;
        ExoSuit.Rig rig = ExoSuit.of(p);
        float[] m = rig.mod();
        if (!rig.worn() || m == null || m[GRIP_FN] <= 0f)
            return;
        net.minecraft.world.item.ItemStack chest = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        if (ExoSuit.chargeShare(chest) <= 0f || ExoSuit.state(chest).cut())
            return;
        event.setNewSpeed(event.getNewSpeed() * (1f + SuitTuning.GRIP_DIG * Math.min(1f, m[GRIP_FN]) * (1f - arg(m, GRIP_FN))));
    }

    // --- the plain parts on a piece (addons, not modules) -------------------------------------------------
    public static final int SPRING = 1, TREAD = 2, BED = 3, HEAT = 4, PLATE = 5;
    public static final int PCOUNT = 6;
    /** A passive array: powers at {@code [id]}, axis shares at {@code [PCOUNT + id]}, the plate's hardness bias at {@code [2 PCOUNT + PLATE]}, its mass at {@code [3 PCOUNT]}. */
    static final int PSLOTS = 3 * PCOUNT + 1;

    /** Adds one worn plain part: powers add (as armour pieces do), the axis share weighted by power. */
    static void addPassive(float[] pas, int id, float pow, float arg) {
        if (pow <= 0f)
            return;
        float had = pas[id];
        pas[id] = had + pow;
        pas[PCOUNT + id] = (pas[PCOUNT + id] * had + arg * pow) / (had + pow);
    }

    /** Reads the plain parts' figures of the four worn pieces (null when there are none). */
    static float[] passives(net.minecraft.world.item.ItemStack[] pieces, java.util.function.BiFunction<net.minecraft.world.item.ItemStack, Fig, Float> fig) {
        float[] pas = null;
        for (net.minecraft.world.item.ItemStack s : pieces) {
            Object[][] rows = {{SPRING, Fig.SPRING_POW, Fig.SPRING_ARG}, {TREAD, Fig.TREAD_POW, Fig.TREAD_ARG}, {BED, Fig.BED_POW, Fig.BED_ARG},
                    {HEAT, Fig.HEAT_POW, Fig.HEAT_ARG}, {PLATE, Fig.PLATE_POW, Fig.PLATE_ARG}};
            for (Object[] row : rows) {
                float pow = fig.apply(s, (Fig) row[1]);
                if (pow <= 0f)
                    continue;
                if (pas == null)
                    pas = new float[PSLOTS];
                int id = (int) row[0];
                addPassive(pas, id, pow, fig.apply(s, (Fig) row[2]));
                if (id == PLATE) {
                    pas[2 * PCOUNT + PLATE] = (pas[2 * PCOUNT + PLATE] * (pas[PLATE] - pow) + fig.apply(s, Fig.PLATE_BIAS) * pow) / pas[PLATE];
                    pas[3 * PCOUNT] += fig.apply(s, Fig.PLATE_MASS);
                }
            }
        }
        return pas;
    }

    private static float pp(float[] pas, int id) {
        return pas == null ? 0f : pas[id];
    }

    private static float pa(float[] pas, int id) {
        return pas == null ? 0f : pas[PCOUNT + id];
    }

    // --- the held circuit -------------------------------------------------------------------------------

    /** Writes the held circuit's figures into module array {@code m}. */
    static void circuit(float[] m, io.github.soundgoodizerfan.feedback.process.Circuit c) {
        if (m == null || !c.live())
            return;
        m[GAIN] = Math.max(0f, c.gain());
        m[NOISE] = Math.min(1f, Math.max(0f, c.noise()));
        m[HEATER] = c.heaterPower();
    }

    /** The multiplier on a reach (a scan's, the lens's) from the held circuit's gain: 1 with none, up to {@code 1 + CIRCUIT_REACH}. */
    static float reachGain(float[] m) {
        float g = m == null ? 0f : m[GAIN];
        return 1f + SuitTuning.CIRCUIT_REACH * g / (g + 1f);
    }

    /** Whether a live circuit is held in the module array. */
    static boolean hasCircuit(float[] m) {
        return m != null && (m[GAIN] > 0f || m[NOISE] > 0f || m[HEATER] > 0f);
    }

    /** The held circuit's noise, 0 to 1. */
    static float noise(float[] m) {
        return m == null ? 1f : m[NOISE];
    }

    /** Eu a tick the held tubed circuit's heater draws from the pack while the suit runs. */
    static float heater(float[] m) {
        return m == null ? 0f : m[HEATER];
    }

    /** The tuned-axis share (0 to 1) of function {@code f}. */
    static float arg(float[] m, int f) {
        return m == null ? 0f : m[COUNT + f];
    }

    /** How many fitted modules give function {@code f}: a cast's charges. */
    static int charges(float[] m, int f) {
        return m == null ? 0 : Math.round(m[2 * COUNT + f]);
    }

    /** The supports ({@code Fig.SUP_*} bits) held by the modules giving {@code f}. */
    static int supports(float[] m, int f) {
        return m == null ? 0 : (int) m[3 * COUNT + f];
    }

    /** The second figure of function {@code f}'s mechanism (a winch line's strength, a mount's kind). */
    static float extra(float[] m, int f) {
        return m == null ? 0f : m[4 * COUNT + f];
    }

    /**
     * The axis a mechanism is tuned by (the bake reads its share of range into the slot's arg), or empty for one with none. A mechanism is the kind
     * of mechanism (a lens, an actuator), not a named upgrade: what it does follows from the figures and the piece it sits on.
     */
    public static String argAxis(int mech) {
        return switch (mech) {
            case OPTIC -> "focal_length";
            case ACTUATOR -> "stroke";
            case THRUSTER -> "bore";
            case COIL -> "core";
            case HEATPUMP -> "flow";
            case DISPENSER -> "dose";
            case WINCH -> "drum";
            case BLADE -> "blade_length";
            default -> "";
        };
    }

    /** The tuned axis of a plain part {@code role} (the bake reads its share of range), or empty. */
    public static String passiveAxis(String role) {
        return switch (role) {
            case "module_spring" -> "stroke";
            case "module_tread" -> "span";
            case "module_plating", "module_thermal" -> "thickness";
            default -> "";
        };
    }

    // --- switches and casts a fitted function gives -------------------------------------------------------

    /** The switches ({@link Ability} bits) function {@code f} gives when it holds supports {@code sup}. */
    public static int gives(int f, int sup) {
        return switch (f) {
            case LENS -> Ability.LENS.bit() | Ability.NIGHT.bit();
            case STRIDE -> Ability.STRIDE.bit();
            case MAGNET -> Ability.MAGNET.bit();
            case MAGBOOT -> Ability.MAGBOOTS.bit();
            case CLOAK -> Ability.CLOAK.bit();
            // any thruster that lifts (the chest pack, the boot bells) is flown by holding jump with this switch on
            case PACK, JET -> Ability.PACK.bit();
            default -> 0;
        };
    }

    /** The casts ({@link SuitCast} bits) function {@code f} gives when it holds supports {@code sup}. */
    public static int casts(int f, int sup) {
        int controller = io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.SUP_CONTROLLER,
                cell = io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.SUP_CELL;
        return switch (f) {
            case LENS -> (sup & controller) != 0 ? SuitCast.SCAN.bit() : 0;
            case STRENGTH -> SuitCast.RAM.bit();
            case DASH -> SuitCast.DASH.bit();
            case JET -> SuitCast.BURST.bit();
            case MAGNET -> (sup & cell) != 0 ? SuitCast.EMP.bit() : 0;
            case PUMP -> SuitCast.VENT.bit();
            case DOSE -> SuitCast.HEAL.bit();
            case REEL -> SuitCast.REEL.bit();
            case BLADE_FN -> SuitCast.BLADE.bit();
            case MOUNT_FN -> SuitCast.VOLLEY.bit() | SuitCast.RIPPLE.bit();
            default -> 0;
        };
    }

    /** The switch that must be on for function {@code f} to work, 0 for one that is always on or only casts. */
    static int gates(int f) {
        return switch (f) {
            case LENS -> Ability.LENS.bit();
            case STRIDE -> Ability.STRIDE.bit();
            case MAGNET -> Ability.MAGNET.bit();
            case MAGBOOT -> Ability.MAGBOOTS.bit();
            case CLOAK -> Ability.CLOAK.bit();
            default -> 0;
        };
    }

    /** The function that sets how strongly cast {@code c} works. */
    static int functionOf(SuitCast c) {
        return switch (c) {
            case SCAN -> LENS;
            case RAM -> STRENGTH;
            case DASH -> DASH;
            case BURST -> JET;
            case EMP -> MAGNET;
            case VENT -> PUMP;
            case HEAL -> DOSE;
            case REEL -> REEL;
            case BLADE -> BLADE_FN;
            case VOLLEY, RIPPLE -> MOUNT_FN;
        };
    }

    /** How strongly cast {@code c} works in {@code m}, 0 when no fitted module gives it. */
    static float power(float[] m, SuitCast c) {
        int f = functionOf(c);
        if (m == null || m[f] <= 0f)
            return 0f;
        return switch (c) {
            // a scan's flash reaches as far as the lens is long-focus
            case SCAN -> m[f] * (SCAN_SHORT + SCAN_LONG * arg(m, f)) * reachGain(m);
            // a short stroke is speed, a long one force: the ram is force
            case RAM -> m[f] * (0.4f + 0.6f * arg(m, f));
            // thin fins vent best
            case VENT -> m[f] * (0.5f + 0.5f * arg(m, f));
            // a long core spreads the flux
            case EMP -> m[f] * (1f - 0.5f * arg(m, f));
            default -> m[f];
        };
    }

    // --- placeholder figures, tuned in play (the suit's own file is SuitTuning; these are per-module and live beside their code) ---
    private static final float OXYGEN = 3f, KB_PER_MASS = 0.04f,
            STRIDE_SPEED = 0.12f, STEP = 1f, WATER = 0.6f, FALL_CUT = 0.5f, EFFICIENCY = 0.7f, JUMP = 0.12f,
            SAFE_FALL = 5f;
    private static final float PLATE_CUT = 0.3f, PLATE_MAX = 0.6f, FIRE_CUT = 0.5f, LINING_MIN = 0.3f, SINK_GAIN = 3f, LENS_GAIN = 0.5f;
    /** Throat width against its widest, at the narrowest bore and at the middle one. */
    private static final float THROAT_MIN = 0.4f, THROAT_MID = 0.7f;
    private static final float STRIDE_AMPS = 0.3f, MAGNET_AMPS = 0.2f, FILTER_COST = 15f, STOMP_PER_BLOCK = 0.5f, STOMP_MAX = 12f, MAGNET_BASE = 3f, MAGNET_PER = 3f,
            MAGNET_SPEED = 0.25f, MAGBOOT_AMPS = 0.15f, MAGBOOT_PULL = 0.04f;
    /** A lens: the blocks a long-focus lens adds to reach; the share of its light a glass must turn back to keep glare out; the glass power that gives night sight; a scan flash's reach at the short and long end of the focal length. */
    private static final float LENS_REACH_BLOCK = 1.5f, LENS_REACH_ENTITY = 1f, GLARE_MIN = 0.35f, NIGHT_MIN = 0.4f, FILTER_MIN = 0.3f, SCAN_SHORT = 0.6f, SCAN_LONG = 0.8f;

    private static ResourceLocation id(String name) {
        return Feedback.id("suit_mod_" + name);
    }

    private static final ResourceLocation OXY = id("oxygen"), BR = id("block_reach"), ER = id("entity_reach"), KB = id("knockback"),
            MS = id("speed"), SH = id("step"), WE = id("water"), FM = id("fall_mult"), ME = id("efficiency"), JS = id("jump"), SF = id("safe_fall");

    private static float p(float[] m, int f) {
        return m == null ? 0f : m[f];
    }

    // --- what a function buys, as numbers: p is the power, a the tuned axis's share of its range. The module's own code and the Blueprint Table's readout both read these. ---

    /** Blocks of reach a long-focus lens adds. */
    public static float reach(float p, float a) {
        return LENS_REACH_BLOCK * p * a;
    }

    /** Multiplier on thermal sight's range from a long-focus lens. */
    public static float sight(float p, float a) {
        return 1f + LENS_GAIN * p * a;
    }

    /** The cosine a thing must be within of the look to be sensed: a short focal length sees all round (-1), a long one a narrow cone. */
    public static float fieldCos(float a) {
        return -1f + 1.8f * a;
    }

    /** Share of fall damage a long-travel spring takes off. */
    public static float fallCut(float p, float a) {
        return FALL_CUT * p * a;
    }

    /** Jump strength a stiff short spring adds. */
    public static float jump(float p, float a) {
        return JUMP * p * (1f - a);
    }

    /** Stomp damage a spring's landing gives back, per block fallen (before the cap). */
    public static float stomp(float p, float a) {
        return STOMP_PER_BLOCK * p * a;
    }

    /** Share of walking speed a short-stroke actuator adds on the legs. */
    public static float stride(float p, float a) {
        return STRIDE_SPEED * p * (1f - a);
    }

    /** Blocks of step height a long-stroke actuator adds. */
    public static float step(float p, float a) {
        return STEP * p * a;
    }

    /** Water movement a wide tread adds. */
    public static float waterSpeed(float p, float a) {
        return WATER * p * a;
    }

    /** Ground movement efficiency a narrow tread adds. */
    public static float groundGrip(float p, float a) {
        return EFFICIENCY * p * (1f - a);
    }

    /** Breath a thin filter bed adds (the oxygen bonus). */
    public static float breath(float p, float a) {
        return OXYGEN * p * (1f - a);
    }

    /** Whether a bed deep enough scrubs poison, nausea and hunger. */
    public static boolean scrubs(float p, float a) {
        return p * a >= FILTER_MIN;
    }

    /** Whether a lens that turns this much light back keeps blindness and darkness off. */
    public static boolean keepsGlare(float p) {
        return 1f - p >= GLARE_MIN;
    }

    /** Whether the glass is clear enough for night sight. */
    public static boolean nightSight(float p) {
        return p >= NIGHT_MIN;
    }

    /** Share of fire damage a thick heat plate takes off. */
    public static float fireCut(float p, float a) {
        return FIRE_CUT * p * a;
    }

    /** Multiplier on the rate the suit sheds heat from a thin plate. */
    public static float cooling(float p, float a) {
        return 1f + SINK_GAIN * p * (1f - a);
    }

    /** Whether a thick enough plate keeps frost off the skin. */
    public static boolean lines(float p, float a) {
        return p * a >= LINING_MIN;
    }

    /** Share of a projectile's damage a plate turns: its thickness, weighted by how hard its metal is against how tough. */
    public static float shotCut(float p, float a, float bias) {
        return Math.min(PLATE_MAX, PLATE_CUT * p * a * 2f * bias);
    }

    /** Share of a blast's damage a plate takes: its thickness, weighted by how tough its metal is against how hard. */
    public static float blastCut(float p, float a, float bias) {
        return Math.min(PLATE_MAX, PLATE_CUT * p * a * 2f * (1f - bias));
    }

    /** Knockback resistance a plate gives from its mass. */
    public static float knockResist(float mass) {
        return Math.min(1f, KB_PER_MASS * mass);
    }

    /** Blocks an electromagnet pulls from. */
    public static float magnetRadius(float p, float a) {
        return MAGNET_BASE + MAGNET_PER * p * a;
    }

    /** A nozzle's push and fuel burn against the mid-range throat, for a tuned share {@code a}. */
    public static float throatOf(float a) {
        float s = THROAT_MIN + (1f - THROAT_MIN) * a;
        return s * s / (THROAT_MID * THROAT_MID);
    }

    /** Multiplier on a heat pump's shed (and the coolant it uses) from its flow share. */
    public static float flow(float p, float a) {
        return 1f + SuitTuning.PUMP_GAIN * p * a;
    }

    /** Millilitres one heal dose draws, from the dispenser's dose share. */
    public static int doseMb(float a) {
        return Math.round(SuitTuning.DOSE_MIN_MB + (SuitTuning.DOSE_MAX_MB - SuitTuning.DOSE_MIN_MB) * a);
    }

    /** Eu a tick a function draws while it works (an actuator striding, a coil pulling); 0 for one that is passive or a cast. */
    public static float draw(int f, float p) {
        return f == STRIDE ? STRIDE_AMPS * p : f == MAGNET ? MAGNET_AMPS * 2f : f == MAGBOOT ? MAGBOOT_AMPS : 0f;
    }

    // --- physics of the plain parts and the bus (read whether or not the suit is powered) -----------------------

    /** Share of the heat plate that is a thin conductor (a coolant loop runs only with a pump). */
    static float loop(float[] m, float[] pas) {
        return p(m, PUMP) > 0f ? Math.max(0.2f, p(m, PUMP) * (0.5f + 0.5f * arg(m, PUMP))) : 0f;
    }

    /** Multiplier on the rate the suit sheds heat: a thin plate spreads its heat to the air, a pump with flow moves it. */
    static float cooling(float[] m, float[] pas) {
        return cooling(pp(pas, HEAT), pa(pas, HEAT)) - (pp(pas, HEAT) > 0f ? 0f : 0f);
    }

    /** Multiplier on thermal sight's reach. */
    static float lens(float[] m) {
        return sight(p(m, LENS), arg(m, LENS)) * (p(m, LENS) > 0f ? reachGain(m) : 1f);
    }

    /** A nozzle's push and the fuel it burns both go with its throat area, against the mid-range throat (as the thruster block's nozzle does); the best nozzle of the piece worn. */
    static float throat(float[] m, int f) {
        return throatOf(arg(m, f));
    }

    // --- attributes ------------------------------------------------------------------------------------------

    /** Sets (or, for nulls, takes off) every attribute modifier the modules and plain parts give. Called when the fit or the power changes. */
    static void attributes(ServerPlayer pl, float[] m, float[] pas) {
        // A filter bed trades breath against scrubbing: a thin bed passes the air easily and the breath lasts, a deep one cleans it.
        add(pl, Attributes.OXYGEN_BONUS, OXY, breath(pp(pas, BED), pa(pas, BED)), AttributeModifier.Operation.ADD_VALUE);
        // a long-focus lens reaches further (the switch gates the lens module itself)
        float lens = p(m, LENS), a = arg(m, LENS);
        add(pl, Attributes.BLOCK_INTERACTION_RANGE, BR, reach(lens, a), AttributeModifier.Operation.ADD_VALUE);
        add(pl, Attributes.ENTITY_INTERACTION_RANGE, ER, LENS_REACH_ENTITY * lens * a, AttributeModifier.Operation.ADD_VALUE);
        // a plate has the mass to take a blow without moving
        add(pl, Attributes.KNOCKBACK_RESISTANCE, KB, knockResist(pas == null ? 0f : pas[3 * PCOUNT]), AttributeModifier.Operation.ADD_VALUE);
        // An actuator's stroke on the legs trades cadence against reach: a short one strides fast, a long one lifts the foot over a step; jump strength and safe fall go with the drive.
        float act = p(m, STRIDE), reach = arg(m, STRIDE);
        add(pl, Attributes.MOVEMENT_SPEED, MS, stride(act, reach), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(pl, Attributes.STEP_HEIGHT, SH, step(act, reach), AttributeModifier.Operation.ADD_VALUE);
        // A tread's span trades grip against paddle: a narrow pad bites the ground, a wide one pushes water.
        float tread = pp(pas, TREAD), span = pa(pas, TREAD);
        add(pl, Attributes.WATER_MOVEMENT_EFFICIENCY, WE, waterSpeed(tread, span), AttributeModifier.Operation.ADD_VALUE);
        add(pl, Attributes.MOVEMENT_EFFICIENCY, ME, groundGrip(tread, span), AttributeModifier.Operation.ADD_VALUE);
        // A spring's stroke trades kick against cushion: a stiff short one throws the jump, a soft long one takes the landing.
        float spring = pp(pas, SPRING), travel = pa(pas, SPRING);
        add(pl, Attributes.FALL_DAMAGE_MULTIPLIER, FM, -fallCut(spring, travel), AttributeModifier.Operation.ADD_VALUE);
        add(pl, Attributes.JUMP_STRENGTH, JS, jump(spring, travel), AttributeModifier.Operation.ADD_VALUE);
        add(pl, Attributes.SAFE_FALL_DISTANCE, SF, SAFE_FALL * spring * travel, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void add(ServerPlayer pl, Holder<Attribute> attribute, ResourceLocation id, float value, AttributeModifier.Operation op) {
        SuitServer.mod(pl, attribute, id, value, op);
    }

    // --- per tick -----------------------------------------------------------------------------------------------

    /** Runs the modules that act each tick (the plain parts that clear the body included). Returns Eu to draw this tick. */
    static float tick(ServerPlayer pl, float[] m, float[] pas) {
        float draw = 0f;
        int t = pl.tickCount;
        if (stridingOn(m) && pl.onGround() && !pl.isShiftKeyDown()) {
            Vec3 v = pl.getDeltaMovement();
            if (v.x * v.x + v.z * v.z > 0.0025)
                draw += STRIDE_AMPS * p(m, STRIDE);
        }
        if (t % 10 == 0) {
            // a bed deep enough scrubs the blood: plain physics, it costs the suit nothing
            if (scrubs(pp(pas, BED), pa(pas, BED)))
                clear(pl, MobEffects.POISON, MobEffects.CONFUSION, MobEffects.HUNGER);
            // a glass that turns light back keeps glare out: the less it passes, the more it rejects
            if (p(m, LENS) > 0f && keepsGlare(p(m, LENS)))
                draw += clear(pl, MobEffects.BLINDNESS, MobEffects.DARKNESS) * FILTER_COST / FILTER_COST;
            // a thick plate keeps the cold off the skin
            if (lines(pp(pas, HEAT), pa(pas, HEAT)) && pl.getTicksFrozen() > 0)
                pl.setTicksFrozen(0);
        }
        float coil = p(m, MAGNET);
        if (coil > 0f && t % 2 == 0) {
            // an electromagnet: a long core reaches, a short one pulls hard; only what is magnetic is drawn
            double r = magnetRadius(coil, arg(m, MAGNET));
            double speed = MAGNET_SPEED * coil * (1.2f - arg(m, MAGNET));
            Vec3 to = pl.position().add(0, 0.5, 0);
            boolean any = false;
            for (ItemEntity e : pl.level().getEntitiesOfClass(ItemEntity.class, pl.getBoundingBox().inflate(r),
                    i -> !i.hasPickUpDelay() && io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlockEntity.isMagnetic(i.getItem()))) {
                Vec3 d = to.subtract(e.position());
                if (d.lengthSqr() > 0.25) {
                    e.setDeltaMovement(d.normalize().scale(Math.min(0.6, speed)));
                    any = true;
                }
            }
            if (any)
                draw += MAGNET_AMPS * 2f;
        }
        if (p(m, MAGBOOT) > 0f)
            draw += magBoots(pl, p(m, MAGBOOT), arg(m, MAGBOOT));
        return draw;
    }

    private static boolean stridingOn(float[] m) {
        return p(m, STRIDE) > 0f;
    }

    /**
     * Mag-boots: a coil in the boots holds the wearer to a block {@code ElectromagnetBlockEntity.isMagnetic} says is magnetic, whichever side it
     * is on (a floor, a wall, a ceiling). Held, the wearer does not fall or slide; pushing forward into a wall walks up it. A long core holds
     * across a gap, a short one holds hard. Returns Eu to draw (nothing while nothing magnetic is held).
     */
    private static float magBoots(ServerPlayer pl, float power, float core) {
        double gap = 0.2 + 0.5 * core;
        AABB box = pl.getBoundingBox().inflate(gap, gap, gap);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Vec3 pull = Vec3.ZERO;
        boolean held = false;
        for (int x = (int) Math.floor(box.minX); x <= (int) Math.floor(box.maxX); x++)
            for (int y = (int) Math.floor(box.minY); y <= (int) Math.floor(box.maxY); y++)
                for (int z = (int) Math.floor(box.minZ); z <= (int) Math.floor(box.maxZ); z++) {
                    pos.set(x, y, z);
                    var state = pl.level().getBlockState(pos);
                    if (state.isAir() || !state.isCollisionShapeFullBlock(pl.level(), pos)
                            || !io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlockEntity.isMagnetic(state.getBlock().asItem()))
                        continue;
                    held = true;
                    pull = pull.add(Vec3.atCenterOf(pos).subtract(pl.position().add(0, pl.getBbHeight() / 2, 0)));
                }
        if (!held)
            return 0f;
        Vec3 v = pl.getDeltaMovement();
        double hold = MAGBOOT_PULL * (1.2 - core) * power;
        Vec3 stick = pull.lengthSqr() > 1e-4 ? pull.normalize().scale(hold) : Vec3.ZERO;
        double vy = v.y;
        // no fall while held; a wall walks up when the wearer pushes forward; a jump keeps its upward speed
        if (vy < 0)
            vy = 0;
        if (pl.horizontalCollision && pl.zza > 0)
            vy = Math.max(vy, 0.15 * power);
        pl.setDeltaMovement(v.x + stick.x, vy + stick.y * 0.5, v.z + stick.z);
        pl.fallDistance = 0f;
        pl.hurtMarked = true;
        return MAGBOOT_AMPS;
    }

    @SafeVarargs
    private static float clear(ServerPlayer pl, Holder<net.minecraft.world.effect.MobEffect>... effects) {
        float cost = 0f;
        for (Holder<net.minecraft.world.effect.MobEffect> e : effects)
            if (pl.hasEffect(e)) {
                pl.removeEffect(e);
                cost += FILTER_COST;
            }
        return cost;
    }

    // --- events ------------------------------------------------------------------------------------------------------

    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer pl))
            return;
        float[] pas = SuitServer.passives(pl);
        if (pas == null)
            return;
        var src = event.getSource();
        float k = 1f;
        // the plate reads its material's hardness and toughness: a hard one turns a shot, a tough one soaks a blast; thicker stops both, and weighs
        float plate = pas[PLATE], thick = pas[PCOUNT + PLATE], bias = pas[2 * PCOUNT + PLATE];
        if (src.is(DamageTypeTags.IS_EXPLOSION))
            k -= blastCut(plate, thick, bias);
        if (src.is(DamageTypeTags.IS_PROJECTILE))
            k -= shotCut(plate, thick, bias);
        if (src.is(DamageTypeTags.IS_FIRE))
            k -= fireCut(pas[HEAT], pas[PCOUNT + HEAT]);
        if (k < 1f)
            event.setAmount(event.getAmount() * Math.max(0.1f, k));
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer pl))
            return;
        float[] pas = SuitServer.passives(pl);
        // the energy a spring takes up on a hard landing is the energy it gives back to the ground around it
        float rebound = pas == null ? 0f : pas[SPRING] * pas[PCOUNT + SPRING];
        if (rebound <= 0f || event.getDistance() < 3f)
            return;
        float dmg = Math.min(STOMP_MAX, STOMP_PER_BLOCK * rebound * event.getDistance());
        AABB box = pl.getBoundingBox().inflate(3, 1, 3);
        for (LivingEntity e : pl.level().getEntitiesOfClass(LivingEntity.class, box, x -> x.isAlive() && !Allies.of(pl, x)))
            e.hurt(pl.damageSources().playerAttack(pl), dmg);
    }

    /** Whether {@code stack}, a worn piece, carries a working {@code mechanism}. */
    public static boolean has(ItemStack stack, int mechanism) {
        var f = ModularStacks.figures(stack);
        if (f == null || ModularStacks.broken(stack))
            return false;
        for (int i = 0; i < Fig.ATTACHMENTS; i++)
            if (Math.round(f.get(Fig.att(i))) == mechanism && f.get(Fig.pow(i)) > 0f)
                return true;
        return false;
    }
}
