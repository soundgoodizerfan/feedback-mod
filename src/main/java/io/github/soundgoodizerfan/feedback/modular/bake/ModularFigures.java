// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bake;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.unit.Mu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a design makes, baked once by {@link ModularBake} and kept on the stack -- the gun's
 * {@code GunFigures} pattern. Every figure is derived from the parts' materials; none is read from
 * a per-material stat table. The client reads these for the tooltip and nothing else, since the
 * vanilla components the bake also writes ({@code TOOL}, attributes, max damage) are what the game
 * itself reads.
 *
 * <p>A fixed-order list of floats indexed by {@link Fig}, not a record of twenty fields: not every
 * type has every figure, a codec group tops out at sixteen, and a new figure is one enum line.
 *
 * @param step how worn the item was last baked: the figures degrade in steps on the way down
 *             ({@link ModularBake#wearStep}), so a worn tool is visibly worse before it stops.
 */
public record ModularFigures(Map<String, Float> stats, int step) {

    public ModularFigures {
        stats = Map.copyOf(stats);
    }

    /** One figure. Units noted where there is one; the rest are ratios or plain counts. */
    public enum Fig {
        /** {@code Mu}. */
        MASS,
        /** Share of the swing's moment that sits in the head: near 1 is head-heavy. */
        BALANCE,
        /** Swings per second a wielder can manage. */
        SWING,
        /** Work a blow carries. */
        IMPACT,
        /** How readily the edge cuts: hardness and strength, as the edge is ground. */
        BITE,
        /** Extra interaction range, in blocks. */
        REACH,
        DAMAGE,
        ATTACK_SPEED,
        DIG_SPEED,
        DURABILITY,
        /** The leverage the head puts on the joint over what the joint can carry. Over 1 it works loose. */
        JOINT,
        /** The edge's hardness, which gates what it can dig. */
        HARDNESS,
        /** The edge's toughness, which decides what it chips on. */
        EDGE_TOUGHNESS,
        ARMOUR,
        ARMOUR_TOUGHNESS,
        KNOCKBACK_RESISTANCE,
        /** Fraction of walking speed the wearer gives up to carry it. */
        SLOW,
        /** The most damage a shield stops outright. */
        CAPACITY,
        /** Ticks to draw. */
        DRAW,
        /** Launch speed over the vanilla bow's. */
        VELOCITY,
        /** 0 to 1: how well it survives water, the wearing part's own and any coat's together. */
        CORROSION,
        /** A twin-headed tool's second head: its dig speed, edge hardness and edge toughness, as the first head's are above. */
        DIG_SPEED_OFF,
        HARDNESS_OFF,
        EDGE_TOUGHNESS_OFF,
        /** The hafted plan's third face: its dig speed, edge hardness and edge toughness. */
        DIG_SPEED_THIRD,
        HARDNESS_THIRD,
        EDGE_TOUGHNESS_THIRD,
        /** The hafted plan's second and third faces' own durability, as {@link #DURABILITY} is the front face's. */
        DURABILITY_B,
        DURABILITY_C,
        // --- a gun's (family GUN), baked at the reference load; a pick leaves them at zero as a gun leaves the pick's ---
        /** {@code Pu}: what the charge makes in the case. */
        PEAK_PRESSURE,
        /** {@code Pu}: the most the chamber holds. */
        CHAMBER_RATING,
        /** Blocks per tick. */
        MUZZLE_SPEED,
        /** Work delivered to the projectile at the muzzle. */
        MUZZLE_ENERGY,
        /** {@code Mu}: the projectile. */
        BULLET_MASS,
        /** Momentum of projectile and gas: what recoil and kick are made from. */
        IMPULSE,
        /** Milliseconds between shots. */
        CYCLE,
        /** Cone half-angle at the muzzle, degrees; never zero. */
        SPREAD,
        /** Camera kick per shot, degrees. */
        KICK,
        /** How loud a shot is against an open muzzle. */
        REPORT,
        /** Heat a shot leaves in the gun against an open muzzle's. */
        HEAT_FACTOR,
        /** How fast the gun sheds heat against a bare barrel's. */
        SHED_FACTOR,
        /** Peak pressure over the chamber's rating; above 1 the force goes into the gun. */
        OVERPRESSURE,
        /** Share of the gun's life a shot wears off through its fittings (a brake's ports cut by the gas, a vent's seat). */
        FITTING_WEAR,
        /** {@code Tu}: the hottest a barrel can run before the weakest fitting softens (its metal's service temperature). */
        FITTING_LIMIT,
        /** Kick and spread left, as a share, when the shooter is braced (crouched and still) on a stock or a bipod: 1 is no cut. */
        BRACE_KICK,
        BRACE_SPREAD,
        /** The same cut with a bipod folded: the stock alone. */
        FOLDED_BRACE_KICK,
        FOLDED_BRACE_SPREAD,
        // --- a charge's (family CHARGE) ---
        /** Explosion power: the blend's burned potential and the casing's confinement. */
        BLAST,
        /** Fraction of the filler that burns; under the fire line the rest goes up as fire. */
        BURNED,
        /** Items of filler packed. */
        PACKED,
        // --- a machine head's (family HEAD) ---
        /** {@code St}: the most a blow of this head carries, before wear. */
        STRIKE_ST,
        // --- a dish's (family DISH), the baked meal ---
        /** Hunger points the parts give, capped by the container. */
        HUNGER,
        SATURATION,
        /** Live-organism load of the worst part: any raw part taints the whole. */
        PATHOGEN,
        /** Stable-toxin concentration over the dish's mixture. */
        TOXIN,
        /** 0 to 1: how burnt the worst part is. */
        CHARRED,
        FAT,
        FIBRE,
        /** Litres the container holds, which caps the meal. */
        LITRES,
        // --- a glove's (family GLOVE) ---
        /** Damage added to a barehanded swing, before wear. */
        FIST,
        /** Share of attack speed a metacarpal plate's weight takes off the wearer's swing, 0 to 1. */
        SWING_DRAG,
        // --- a respirator's (family RESPIRATOR) ---
        /** The thinnest air (a lung's share of sea-level oxygen, 0 to 1) a filter still gives breathable air in; 0 for a mask with no filter (a cylinder needs no floor). */
        BREATH_FLOOR,
        /** mB of air the cylinder holds; 0 for a mask with no cylinder. */
        AIR_CAPACITY,
        /** Ticks of thin air a filter works through before it is spent; 0 for a mask with no filter. */
        FILTER_LIFE,
        /** Share of sprint speed the mask's breathing resistance takes off the wearer, 0 to 1. */
        BREATH_DRAG,
        // --- a telescope's (family TELESCOPE) ---
        /** How many times larger a distant thing looks: the objective's power, 1 or more. */
        MAGNIFICATION,
        /** 0 to 1: how much the image is softened. Power against how strongly the objective's material bends light: more power blurs more. */
        TELESCOPE_BLUR,
        // --- a dish's profile as it is judged (DishProfile): live state, then composition. Baked to zero; read off the stack when a dish is judged or tasted. ---
        /** 0 to 1: how cooked through the dish is now. */
        DISH_COOK,
        /** The dish's water now. */
        DISH_MOISTURE,
        /** 0 to 1: salt in the blend. */
        DISH_SALT,
        /** 0 to 1: smoke coat. */
        DISH_SMOKE,
        /** 0 to 1: how fresh it is now (one minus rot). */
        DISH_FRESH,
        /** {@code Tu}: how warm the dish is now. */
        DISH_WARMTH,
        /** Volume share of animal parts (meat). */
        SHARE_MEAT,
        /** Volume share of seafood parts. */
        SHARE_SEAFOOD,
        /** Volume share of vegetable, fruit and fungus parts. */
        SHARE_PLANT,
        /** Volume share of grain and dough parts. */
        SHARE_STARCH,
        /** Share of the parts that vote for each cuisine ({@link io.github.soundgoodizerfan.feedback.process.Material.Trait}). */
        CUISINE_ITALIAN,
        CUISINE_EAST_ASIAN,
        CUISINE_MEXICAN,
        CUISINE_EASTERN_EUROPEAN,
        // --- a backpack's (family BACKPACK) ---
        /** {@code Mu}: the load the strap carries before the wearer is slowed; the strap's strength times the wear left. */
        CARRY,
        /** Item slots of the bag, fixed by the shell's shape. */
        SLOTS,
        /** Mounting points of the shell and frame left once the fittings are on; a fitting that does not fit refuses the bake. */
        POINTS,
        /** Extra typed slots the fittings add beside the fixed ones (holster, bottle loops, bedroll lashing, bandolier). */
        STORES,
        /** A bedroll's comfort: how soft its fill and sheet are; the share of health a night in it gives back. */
        COMFORT,
        // --- a powered suit piece's (family ARMOUR), zero where no module or fitting is on ---
        /** 0 to 1: the share of a held actuator's drain that leaves as waste heat (the motor held in the module falls short of its rating). */
        SUIT_LOSS,
        /** The step factor of the gauge lens on the piece (0.65 clearest, 1 none): how finely the suit's gauges read. 0 when there is no gauge. */
        SUIT_GAUGE,
        /** Cells of fibre in a held optic's thermal sensor; 0 without one. Longer bundles see further. */
        SUIT_SENSE,
        /** 1 when the piece has a battery bay (the plate that holds it), else 0. */
        SUIT_BAY,
        /** The mechanism id (see {@code suit/SuitModules}) of the module in each upgrade slot of the piece, 0 for an empty slot. */
        SUIT_ATT_1, SUIT_ATT_2, SUIT_ATT_3, SUIT_ATT_4,
        /** How strongly each slot's mechanism works, from its material and what its wiring can feed (0.25 to 1.5), in slot order. */
        SUIT_POW_1, SUIT_POW_2, SUIT_POW_3, SUIT_POW_4,
        /** Where each slot's tuned axis sits in its range, 0 to 1 (a lens's focal length, a stroke); 0 for a mechanism with none. */
        SUIT_ARG_1, SUIT_ARG_2, SUIT_ARG_3, SUIT_ARG_4,
        /** The support parts each slot's module holds, as bits of {@code SUP_CONTROLLER}, {@code SUP_CELL}, {@code SUP_MOTOR}: what lets its mechanism act. */
        SUIT_SUP_1, SUIT_SUP_2, SUIT_SUP_3, SUIT_SUP_4,
        /** Each slot's draw multiplier from its wiring: heavy conductor runs cooler (below 1), thin wire wastes more (above 1). */
        SUIT_WIR_1, SUIT_WIR_2, SUIT_WIR_3, SUIT_WIR_4,
        /** A second figure of each slot's mechanism: a winch line's strength, a mount's kind (see {@code SuitModules.extra}). */
        SUIT_XTR_1, SUIT_XTR_2, SUIT_XTR_3, SUIT_XTR_4,
        /** How many upgrade slots the piece's frame gives (its {@code upgrades} param); 0 for a piece with none. */
        SUIT_SLOTS,
        // --- a worn plate or spring on an exo piece (an addon, not a module): power and tuned-axis share of each ---
        PLATE_POW, PLATE_ARG, PLATE_BIAS, PLATE_MASS, HEAT_POW, HEAT_ARG, SPRING_POW, SPRING_ARG, TREAD_POW, TREAD_ARG, BED_POW, BED_ARG,
        // --- an armour piece's, from the plate's axes ---
        /** 0 to {@code PIERCE_RESIST_MAX}: the share of pierce (projectile) damage the piece turns aside; worn pieces add by slot weight. */
        PIERCE_RESIST,
        /** The plate material's thermal conductivity times the plate's volume: how readily it carries fire's heat to the wearer. 0 for cloth and leather. */
        FIRE_CONDUCT,
        /** 0 to 1: how well the piece's frame is sealed against gas, smoke and water (an exosuit variant's own; 0 for open armour). */
        SEAL,
        /** 0 or more: how strongly a chest frame's bay holds a Nether star as a reactor (an exosuit variant's own; 0 for any other armour). */
        REACTOR,
        // --- a spring gun's (family AIR_GUN) ---
        /** Work the cocked spring stores, before any set. */
        SPRING_ENERGY,
        /** 0 to 1: the share of the spring's energy that reaches the pellet, from the barrel's length and bore. */
        AIR_EFFICIENCY,
        // --- an electric gun's (family ELECTRIC_GUN) ---
        /** Work a shot takes from the battery at full draw. */
        SHOT_ENERGY,
        // --- a fluid caster's (family CASTER) ---
        /** mB the tank holds. */
        CASTER_CAPACITY,
        /** {@code Pu}: what the tank's walls hold before they weep. */
        CASTER_RATING,
        /** Blocks a stream reaches at the pressure the walls hold (a pump's head). */
        CASTER_REACH,
        /** mB a tick the nozzle passes at that pressure. */
        CASTER_FLOW,
        /** {@code Pu}: the steady head the stream is made at (a pump's, or what the walls hold). */
        CASTER_HEAD,
        /** The weakest corrosion resistance among tank, valve and nozzle, 0 to 1: what an aggressive fluid eats first. */
        CASTER_RESIST,
        /** {@code Tu}: the hottest fluid the tank walls hold before they soften. */
        CASTER_SERVICE,
        /** Share of the pump's own head the walls allow, over 1 meaning the pump is held back; 0 without a pump. */
        CASTER_PUMP_LOAD,
        /** What drives the stream: 0 the tank's own air, 1 a hand pump, 2 a motor. */
        CASTER_DRIVE,
        // --- shears (family SHEARS) ---
        /** The speed multiple of coarse clipping (wool, leaves): the blade pair's snap and the bite of its length. */
        CLIP,
        /** The speed multiple of fine clipping (cobweb, vines): the same snap, held back by a long blade's lack of control. */
        CLIP_FINE,
        // --- a bed's (family BED) ---
        /** A bed's warmth: how well its padding keeps the sleeper's heat in, 0 to 1. */
        WARMTH,
        // --- how a melee build is best used ---
        /** {@code Mu} of the front head alone. */
        HEAD_MASS,
        /** A hammer head's striking face, square centimetres: small pierces. 0 for anything else. */
        FACE_AREA,
        /** How well a blade works as a knife at a bench, 0 to 1. */
        BENCH_KNIFE,
        /** How well a hammer works at a bench, 0 to 1. */
        BENCH_HAMMER,
        /** A worn bracer's ticks of parry window. */
        PARRY_WINDOW,
        /** Share of a parried blow taken off the weapon's joint. */
        WEAPON_JOINT,
        /** Share added to a roll's speed. */
        ROLL_DISTANCE,
        /** Ticks off a roll's recovery; below nothing for gear that snags. */
        ROLL_RECOVERY,
        /** Ticks added to a roll's untouchable part. */
        ROLL_DODGE,
        /** {@code Mu} a worn back plate adds to the body's mass for stagger. */
        CARRIED_MASS,
        /** Share of fire and freezing damage a worn piece stops. */
        HEAT_KEPT,
        /** Share of fall damage a worn cloak takes off. */
        FALL_SOFTEN,
        /** Share of a fume's poison a scarf stops. */
        FUME_CUT,
        /** Stacks of arrows or bolts a quiver holds. */
        QUIVER_SLOTS,
        /** Share of sneaking speed a hanging tail costs. */
        SNEAK_SLOW,
        /** Share a dark lens takes off how long a blinding lasts. */
        GLARE_CUT,
        /** Share of swimming speed a wide back plate costs: it drags in water. */
        WATER_DRAG,
        /** Share of walking speed a cloak that takes up water costs while its wearer is wet (rain or water). */
        WET_WEIGHT,
        /** 1 where the cloak's cloth burns: a wearer on fire wears it and burns longer. */
        FLAME_RISK,
        /** Share of a thrown or lingering potion's harmful effects a mask's coverage keeps off the wearer. */
        SPLASH_GUARD,
        /** Share of bow and crossbow draw ticks a small quiver case saves. */
        QUIVER_DRAW,
        /** Share a locket's long chain adds to the reach of area effects the wearer carries. */
        AREA_REACH,
        /** 1 for a locket on a choker: area effects act at head height. */
        AREA_HEIGHT,
        /** A glove's hold on what it grips, 0 to 1: its body's and lining's friction. A line held under load and a weapon shot loose both read it. */
        GRIP,
        /** A glove's padding, 0 to 1: a soft lining steadies hold-use hand work; a heavy plate takes it back. */
        PAD,
        /** Share of a blow's attunement and perks a glove's plate carries into a bare-handed hit, 0 to 1. */
        ATTUNE,
        /** Share a glove's body adds to the heat that reaches the hand (1 is a standard glove; a fingerless one is above, a cuffed one below). */
        HEAT_LEAK,
        /** A sprung plate: the impulse it punches back within. */
        PUNCH_RATING,
        /** A sprung plate: a punched projectile's speed over its incoming speed. */
        PUNCH_RETURN,
        /** A sprung plate: ticks of recovery after its parry. */
        PUNCH_RECOVERY,
        /** A blast chamber: the powder pressure it holds without harm, Pu. */
        CHAMBER_PRESSURE,
        /** A blast chamber: the shockwave's radius on stock powder, blocks. */
        SHOCK_RADIUS,
        /** A blast chamber: powder charges a shockwave burns. */
        SHOCK_CHARGES,
        /** A line launcher: the line it carries, blocks. */
        LINE_REACH;

        /** Most upgrade slots one piece carries (the harness chest). */
        public static final int ATTACHMENTS = 4;

        /** The wiring figure of slot {@code i}. */
        public static Fig wir(int i) {
            return values()[SUIT_WIR_1.ordinal() + i];
        }

        /** The second figure of slot {@code i}. */
        public static Fig xtr(int i) {
            return values()[SUIT_XTR_1.ordinal() + i];
        }

        /** The mechanism figure of upgrade slot {@code i}, 0 to {@link #ATTACHMENTS} - 1. */
        public static Fig att(int i) {
            return values()[SUIT_ATT_1.ordinal() + i];
        }

        /** The power figure of attachment {@code i}. */
        public static Fig pow(int i) {
            return values()[SUIT_POW_1.ordinal() + i];
        }

        /** The tuned-axis figure of attachment {@code i}. */
        public static Fig arg(int i) {
            return values()[SUIT_ARG_1.ordinal() + i];
        }

        /** The held-support bits of attachment {@code i}. */
        public static Fig sup(int i) {
            return values()[SUIT_SUP_1.ordinal() + i];
        }

        /** Bits of {@link #sup}: a circuit, a power cell and a motor held in the module. */
        public static final int SUP_CONTROLLER = 1, SUP_CELL = 2, SUP_MOTOR = 4;
    }

    public static final Codec<ModularFigures> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("stats").forGetter(ModularFigures::stats),
            Codec.INT.optionalFieldOf("step", 0).forGetter(ModularFigures::step)
    ).apply(instance, ModularFigures::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ModularFigures> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT), r -> new java.util.HashMap<>(r.stats()),
            ByteBufCodecs.VAR_INT, ModularFigures::step,
            ModularFigures::new);

    /** The stat a {@link Fig} names: its name in lower case. */
    public static String key(Fig fig) {
        return fig.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static ModularFigures of(Map<Fig, Float> figures, int step) {
        Map<String, Float> out = new java.util.HashMap<>();
        figures.forEach((f, v) -> out.put(key(f), v));
        return new ModularFigures(out, step);
    }

    public float get(Fig fig) {
        return stats.getOrDefault(key(fig), 0f);
    }

    /** The stat {@code name}, 0 when the build has none. */
    public float get(String name) {
        return stats.getOrDefault(name, 0f);
    }

    public Mu mass() {
        return new Mu(get(Fig.MASS));
    }

    public Map<Fig, Float> map() {
        Map<Fig, Float> out = new EnumMap<>(Fig.class);
        for (Fig f : Fig.values())
            out.put(f, get(f));
        return out;
    }
}
