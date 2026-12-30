// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.net.SuitPayload;
import io.github.soundgoodizerfan.feedback.net.SuitSyncPayload;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The powered suit's server half: one {@link Run} per wearing player, held in memory and written back to the chestplate every
 * {@link SuitTuning#WRITE_TICKS}, so the stack is not resent every tick. It does nothing for a player with no suit worn (one stack check a
 * tick). Wear comes only from misuse: asking a servo to work while the suit is cut out by heat, and a dash into a wall.
 *
 * <p>Each tick the worn abilities draw amps from the bay's battery as a share of their servo's drive; the waste share of that heats the
 * suit, which sheds toward the ambient air (faster in water, rain and cold). Past {@link SuitTuning#LIMIT_TU} the servos cut out until
 * it is under {@link SuitTuning#RESUME_TU}: the suit is then only its plate and its weight.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SuitServer {

    private SuitServer() {
    }

    private static final ResourceLocation SPEED = Feedback.id("suit_strength_speed"), DAMAGE = Feedback.id("suit_strength_damage"),
            BREAK = Feedback.id("suit_strength_break"), JUMP = Feedback.id("suit_jump"), FALL = Feedback.id("suit_fall");

    /** One wearer's live state. */
    private static final class Run {
        float heat, pending, draw, carry = 1f, coldMult = 1f, lastSpeed, owed, owedCoolant;
        /** A powered grip actuator's gains: St per hand-work stroke and stroke rate (multipliers), grip added to the glove's. */
        float handForce = 1f, handSpeed = 1f, handGrip;
        /** Ticks the seated star has burned since the chestplate was last written. */
        int starTicks;
        /** Where the wearer was a second ago, and the ground a prototype suit has carried them over toward its proof. */
        double lastX, lastZ, carried;
        boolean cut, dash, hopped, powered, striding, nv, asked, jet, cloak, reel, blade;
        /** The worn suit has a thruster that lifts ({@link ExoSuit.Rig#lifts}), powered or not. */
        boolean lifts;
        /** Charge and waste the lifting thrusters have run up since the last tick took them. */
        float liftDraw, liftWaste;
        /** The game time a climbing move last burned them ({@link #lift}): Jet flight stands off while it does. */
        long climbTick = -10;
        /** Ticks left before each cast may fire again, by {@link SuitCast} ordinal; how many of its pooled charges are spent; the game time of the last spend. */
        final int[] cool = new int[SuitCast.values().length], used = new int[SuitCast.values().length];
        final long[] usedAt = new long[SuitCast.values().length];
        /** What the winch holds a line to, if it is reeling: the body carrying the tether. */
        java.util.UUID reeling;
        int reelBody = -1;
        float[] mods, pas;
        int toggles, sinceWrite, fxSig = -1, stun;
        /** The wearer's movement keys while jump is held ({@link SuitPayload#FLY} bits past the first): what the pack steers by. */
        int steer;
        SuitSyncPayload sent;
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();

    /** Draws {@code eu} from a powered suit's battery for something worn that holds on (the talons); false when the suit is off, so the caller wears itself instead. */
    public static boolean draw(net.minecraft.world.entity.player.Player player, float eu) {
        Run r = RUNS.get(player.getUUID());
        if (r == null || !r.powered)
            return false;
        r.pending += eu;
        return true;
    }

    /** Whether switch {@code a} is on for the wearer. */
    static boolean switchOn(net.minecraft.world.entity.player.Player player, Ability a) {
        Run r = RUNS.get(player.getUUID());
        return r != null && (r.toggles & a.bit()) != 0;
    }

    /** The wearer's suit heat in Tu, 0 when it is not running. */
    static float heatOf(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? 0f : r.heat;
    }

    /** Sets switch {@code a} as a key on the diagnostic screen would, if the suit can run it (a program's actuator). */
    static void setSwitch(ServerPlayer p, Ability a, boolean on) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || !ExoSuit.of(p).can(a) || ((r.toggles & a.bit()) != 0) == on)
            return;
        r.toggles ^= a.bit();
        flush(p.getItemBySlot(EquipmentSlot.CHEST), r);
        r.fxSig = -1;
    }

    /** Adds {@code tu} of heat to a wearer's suit (a mounted barrel's heat); nothing if the suit is not running. */
    static void addHeat(net.minecraft.world.entity.player.Player player, float tu) {
        Run r = RUNS.get(player.getUUID());
        if (r != null)
            r.heat += tu;
    }

    /** A powered grip actuator's St multiplier on a hand-work stroke (1 with none). */
    public static float handForce(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? 1f : r.handForce;
    }

    /** A powered grip actuator's rate multiplier on hand-work strokes (1 with none). */
    public static float handSpeed(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? 1f : r.handSpeed;
    }

    /** Grip a powered grip actuator adds to the worn glove's (0 with none). */
    public static float handGrip(net.minecraft.world.entity.LivingEntity who) {
        Run r = RUNS.get(who.getUUID());
        return r == null ? 0f : r.handGrip;
    }

    static float carryFactor(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? 1f : r.carry;
    }

    /** Whether the wearer's thermal mask is on: they show to a thermal view at the ambient, not at their body heat. */
    static boolean cloaked(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r != null && r.cloak;
    }

    /** The wearer's module powers while the suit is powered, else null (index by {@link SuitModules} function). */
    static float[] mods(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? null : r.mods;
    }

    /** The wearer's plain parts (plates, springs, treads, beds): physics that works whether or not the suit is powered. */
    static float[] passives(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? null : r.pas;
    }

    /** Adds Eu to the battery's pending draw (an event's cost). */
    static void charge(net.minecraft.world.entity.player.Player player, float eu) {
        Run r = RUNS.get(player.getUUID());
        if (r != null)
            r.pending += eu;
    }

    /** Whether the wearer's suit is powered now (a mounted gun's fire casts and a program's actuators read it). */
    public static boolean powered(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r != null && r.powered;
    }

    /** Whether the wearer's suit has a thruster that lifts, powered or not ({@link ExoSuit.Rig#lifts}). */
    public static boolean lifts(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r != null && r.lifts;
    }

    private static Run run(ServerPlayer p, ExoSuit.Rig rig) {
        return RUNS.computeIfAbsent(p.getUUID(), id -> {
            Run r = new Run();
            SuitState st = ExoSuit.state(rig.chest());
            r.heat = st.heat();
            r.cut = st.cut();
            r.toggles = st.toggles();
            return r;
        });
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p)
            tick(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Run r = RUNS.remove(event.getEntity().getUUID());
        if (r != null)
            flush(event.getEntity().getItemBySlot(EquipmentSlot.CHEST), r);
        ThermalScan.forget(event.getEntity().getUUID());
    }

    private static void tick(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (r == null && (!(chest.getItem() instanceof Modular) || !ExoSuit.hasBay(chest)))
            return;
        ExoSuit.Rig rig = ExoSuit.of(p);
        if (!rig.worn()) {
            if (r != null)
                release(p, r);
            return;
        }
        if (r == null)
            r = run(p, rig);
        r.pas = rig.pas();
        r.lifts = rig.lifts();
        SuitMounts.tick(p);
        // a prototype suit runs no program: it is worked by hand only
        if (rig.mod() != null && rig.mod()[SuitModules.PROGRAM_FN] > 0f && !prototype(p))
            SuitPrograms.tick(p, rig.mod());
        else
            SuitPrograms.forget(p);

        CompoundTag bt = BatteryStack.state(ExoSuit.battery(chest));
        boolean ready = bt != null && BatteryStack.ready(bt);
        float left = ready ? BatteryStack.charge(bt) - r.pending : 0f;
        boolean powered = ready && left > 0f && !r.cut;
        int on = r.toggles & rig.available();
        ExoSuit.Rig full = rig;
        rig = rig.gated(on);
        float[] m = rig.mod();
        for (int i = 0; i < r.cool.length; i++) {
            if (r.cool[i] > 0)
                r.cool[i]--;
            // a part-spent pool left alone fills again
            if (r.used[i] > 0 && p.level().getGameTime() - r.usedAt[i] > SuitTuning.POOL_REFILL_TICKS)
                r.used[i] = 0;
        }
        // a held cast ends when the suit stops being able to carry it
        if (r.dash && (!powered || !rig.can(SuitCast.DASH)))
            r.dash = false;
        if (r.reel && (!powered || !rig.can(SuitCast.REEL)))
            stopReel(p, r);
        if (r.blade && (!powered || !rig.can(SuitCast.BLADE)))
            stopBlade(p, r);
        float drawn = 0f, waste = 0f;
        if (powered) {
            // an actuator in the chest is always working: it cancels the frame's weight, and takes what it draws for as long as the suit is powered
            if (m != null && m[SuitModules.STRENGTH] > 0f) {
                float d = SuitTuning.STRENGTH_DRAW * rig.drive(SuitModules.STRENGTH);
                drawn += d;
                waste += d * rig.lossOf(SuitModules.CHEST);
            }
            if (m != null && m[SuitModules.STRIDE] > 0f) {
                float d = SuitTuning.JUMP_IDLE_DRAW * rig.drive(SuitModules.STRIDE);
                drawn += d;
                waste += d * rig.lossOf(SuitModules.LEGS);
            }
            if (r.dash && m != null && m[SuitModules.DASH] > 0f) {
                float d = dash(p, r, m);
                drawn += d;
                waste += d * rig.lossOf(SuitModules.LEGS);
            }
            float sensor = ((on & Ability.NIGHT.bit()) != 0 ? SuitTuning.NIGHT_AMPS : 0f) + ((on & Ability.THERMAL.bit()) != 0 ? SuitTuning.THERMAL_AMPS : 0f);
            drawn += sensor;
            waste += sensor * rig.lossOf(SuitModules.HEAD);
            if ((on & Ability.THERMAL.bit()) != 0 && p.tickCount % SuitTuning.THERMAL_SCAN_TICKS == 0) {
                float[] fm = full.mod();
                float reachScale = SuitModules.lens(fm);
                ThermalScan.scan(p, Math.min(SuitTuning.THERMAL_MAX_RANGE * reachScale,
                        (SuitTuning.THERMAL_BASE_RANGE + SuitTuning.THERMAL_RANGE_PER_CELL * rig.sense()) * reachScale),
                        SuitModules.fieldCos(SuitModules.arg(fm, SuitModules.LENS)));
            }
            if (m != null && m[SuitModules.CLOAK] > 0f) {
                drawn += SuitTuning.CLOAK_AMPS;
                waste += SuitTuning.CLOAK_AMPS * rig.lossOf(SuitModules.CHEST);
            }
            // jump held in the air with the pack switch on flies on every lifting thruster: the boot bells and the chest pack pool their lift, the pack alone steers
            if (r.jet && (on & Ability.PACK.bit()) != 0 && m != null && m[SuitModules.JET] + m[SuitModules.PACK] > 0f && !p.onGround()
                    && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger() && p.level().getGameTime() - r.climbTick > 1) {
                Burn b = lifters(p, r, m);
                float thrust = SuitPulses.jet(p, b.lift(), b.packLift(), r.steer, air(p));
                if (thrust > 0f)
                    thrusting(p, r, rig, b, thrust);
            }
            if (r.reel) {
                drawn += SuitTuning.REEL_AMPS;
                waste += SuitTuning.REEL_AMPS * rig.lossOf(SuitModules.CHEST);
            }
            // a grip actuator holds its servos ready while the suit is powered
            if (m != null && m[SuitModules.GRIP_FN] > 0f) {
                float d = SuitTuning.GRIP_AMPS * Math.min(1f, m[SuitModules.GRIP_FN]);
                drawn += d;
                waste += d * rig.lossOf(SuitModules.HANDS);
            }
            // drawn blades are held out by the glove's motor
            if (r.blade) {
                drawn += SuitTuning.BLADE_AMPS;
                waste += SuitTuning.BLADE_AMPS * rig.lossOf(SuitModules.HANDS);
                SuitBlades.hold(p);
            }
            drawn += SuitModules.tick(p, m, r.pas) * rig.wiring();
            // a tubed circuit held in a module is kept at working warmth from the pack, as a robot's brain is
            float heater = SuitModules.heater(m);
            drawn += heater;
            waste += heater * rig.lossOf(SuitModules.CHEST);
        } else {
            r.dash = false;
            if (r.reel)
                stopReel(p, r);
            if (r.blade)
                stopBlade(p, r);
        }
        drawn += r.liftDraw;
        waste += r.liftWaste;
        r.liftDraw = r.liftWaste = 0f;
        if (p.tickCount % 20 == 0)
            prototypeSecond(p, r, chest, powered ? m : null);
        r.cloak = powered && m != null && m[SuitModules.CLOAK] > 0f;
        r.pending += drawn;
        r.draw = drawn;
        // a seated star never stops: it feeds the battery whether or not the servos run, and its heat goes into the suit below
        float star = ExoSuit.reactor(chest);
        if (star > 0f)
            r.starTicks++;
        if (star > 0f && bt != null && BatteryStack.ready(bt))
            r.pending = Math.max(r.pending - star * SuitTuning.REACTOR_EU, BatteryStack.charge(bt) - BatteryStack.effectiveCapacity(bt));

        // heat: waste in, the world takes it out
        float amb = AmbientTable.at(p.level(), p.blockPosition()).value();
        float heat = r.heat <= 0f ? amb : r.heat;
        heat += waste * SuitTuning.HEAT_PER_WASTE + star * SuitTuning.REACTOR_HEAT;
        if (p.tickCount % 20 == 0)
            r.coldMult = AmbientTable.freezing(p.level(), p.blockPosition()) ? SuitTuning.COOL_COLD : 1f;
        float mult = p.isInWater() ? SuitTuning.COOL_WATER : p.isInWaterOrRain() ? SuitTuning.COOL_RAIN : r.coldMult;
        // the coolant loop is the heat pump's: it needs the pump fitted and the suit powered
        float loop = powered ? SuitModules.loop(full.mod(), r.pas) : 0f;
        float coolantGain = loop > 0f && heat > amb ? coolant(p, r, loop, (heat - amb) * SuitTuning.COOL_RATE * mult) : 0f;
        if (coolantGain > 0f) {
            float pump = SuitTuning.PUMP_AMPS * loop;
            r.pending += pump;
            heat += pump * rig.lossOf(SuitModules.CHEST) * SuitTuning.HEAT_PER_WASTE;
        }
        heat -= (heat - amb) * SuitTuning.COOL_RATE * mult * (SuitModules.cooling(full.mod(), r.pas) + coolantGain) * (1f - SuitTuning.SEAL_SHED_CUT * Seal.mean(p));
        float limit = SuitTuning.LIMIT_TU;
        if (!r.cut && heat > limit)
            r.cut = true;
        else if (r.cut && heat < SuitTuning.RESUME_TU)
            r.cut = false;
        r.heat = heat;
        // the wearer keeps asking for thrust while the servos are cut out: that, and nothing idle, wears the chestplate
        if (r.cut && r.asked && p.tickCount % SuitTuning.OVERHEAT_WEAR_TICKS == 0)
            chest.hurtAndBreak(1, p, EquipmentSlot.CHEST);

        int sig = ((powered ? 1 : 0) | on << 1) + 31 * rig.modSig();
        if (sig != r.fxSig || p.tickCount % 40 == 0) {
            effects(p, r, rig, powered, on);
            if (sig != r.fxSig && m != null)
                Feedback.LOGGER.debug("[suit] {} powered {}: grip actuator {}, blade {}, mount {}", p.getScoreboardName(), powered,
                        m[SuitModules.GRIP_FN], m[SuitModules.BLADE_FN], m[SuitModules.MOUNT_FN]);
            r.fxSig = sig;
        }
        r.powered = powered;
        r.mods = powered ? m : null;
        boolean nv = powered && (on & Ability.NIGHT.bit()) != 0;
        if (nv && p.tickCount % 20 == 0)
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        else if (!nv && r.nv)
            dropNightSight(p);
        r.nv = nv;

        if (++r.sinceWrite >= SuitTuning.WRITE_TICKS) {
            flush(chest, r);
            r.sinceWrite = 0;
        }
        sync(p, r, rig, chest, bt, left, limit);
    }

    // --- prototypes -----------------------------------------------------------------------------------

    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static boolean prototype(ServerPlayer p) {
        for (EquipmentSlot slot : WORN)
            if (Prototypes.is(p.getItemBySlot(slot)))
                return true;
        return false;
    }

    /** A second of a prototype suit: its powered pieces spend it, and ground covered under its drive is what proves it. */
    private static void prototypeSecond(ServerPlayer p, Run r, ItemStack chest, float[] m) {
        double step = Math.hypot(p.getX() - r.lastX, p.getZ() - r.lastZ);
        r.lastX = p.getX();
        r.lastZ = p.getZ();
        if (m == null || !prototype(p))
            return;
        boolean drive = m[SuitModules.STRENGTH] > 0f || m[SuitModules.STRIDE] > 0f || r.dash || m[SuitModules.JET] + m[SuitModules.PACK] > 0f;
        // further than a suit goes in a second is a teleport, not carrying
        if (drive && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying() && step < SuitTuning.PROTOTYPE_CARRY_STEP) {
            r.carried += step;
            if (r.carried >= SuitTuning.PROTOTYPE_CARRY_BLOCKS) {
                r.carried = 0;
                for (EquipmentSlot slot : WORN)
                    Prototypes.prove(p.serverLevel(), p.blockPosition(), p.getItemBySlot(slot));
            }
        }
        ItemStack battery = ExoSuit.battery(chest).copy();
        for (EquipmentSlot slot : WORN)
            if (Prototypes.work(p.serverLevel(), p.blockPosition(), p.getItemBySlot(slot), 20) && slot == EquipmentSlot.CHEST && !battery.isEmpty())
                p.getInventory().placeItemBackInInventory(battery);
    }

    // --- casts ----------------------------------------------------------------------------------------

    /** Ticks before cast {@code c} may fire for {@code p}; 0 when it is ready (the cast bar's wait). */
    public static int wait(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r == null ? 0 : r.cool[c.ordinal()];
    }

    /** Whether the wearer's suit is holding {@code c} now (a held cast's tick asks this). */
    public static boolean holding(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        return r != null && switch (c) {
            case DASH -> r.dash;
            case REEL -> r.reel;
            case BLADE -> r.blade;
            default -> false;
        };
    }

    /** A held cast's key let go. */
    public static void letGo(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        if (r == null)
            return;
        switch (c) {
            case DASH -> {
                r.dash = false;
                r.asked = false;
            }
            case REEL -> stopReel(p, r);
            case BLADE -> stopBlade(p, r);
            default -> { }
        }
    }

    /**
     * A cast from wearing: the cast key pressed on a granted {@code suit_<cast>}. It fails costing nothing on an unpowered or cut-out suit,
     * on a cooldown, or where the suit lacks what the cast needs (fuel, a bottle, a target). It pays charge and heat from the suit, no stamina.
     */
    public static boolean cast(ServerPlayer p, SuitCast c) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || !r.powered || r.cut)
            return false;
        ExoSuit.Rig rig = ExoSuit.of(p);
        if (!rig.worn() || !rig.can(c) || r.cool[c.ordinal()] > 0)
            return false;
        float[] m = rig.mod();
        float power = SuitModules.power(m, c);
        if (power <= 0f)
            return false;
        switch (c) {
            case DASH -> {
                r.asked = r.cut;
                r.dash = true;
                return true;
            }
            case REEL -> {
                return startReel(p, r, m);
            }
            case BLADE -> {
                if (r.blade || !SuitBlades.extend(p))
                    return false;
                r.blade = true;
            }
            case VOLLEY, RIPPLE -> {
                if (!SuitMounts.fire(p, c == SuitCast.RIPPLE, m))
                    return false;
            }
            case HEAL -> {
                // the dispenser doses what the pack holds: no bottle, nothing fires and nothing is spent
                if (!SuitPulses.heal(p, SuitModules.doseMb(SuitModules.arg(m, SuitModules.DOSE))))
                    return false;
            }
            case BURST -> {
                // the burst is a lump of fuel burned at once; with none, or no air to burn it in, nothing fires and nothing is spent
                float throat = SuitModules.throat(m, SuitModules.JET);
                float flame = burn(p, r, SuitTuning.BURST_MB * throat);
                if (flame <= 0f)
                    return false;
                power *= flame * throat;
            }
            case VENT -> {
                float amb = AmbientTable.at(p.level(), p.blockPosition()).value();
                r.heat = amb + Math.max(0f, r.heat - amb) * (1f - Math.min(0.9f, SuitTuning.VENT_SHARE * power));
                if (r.cut && r.heat < SuitTuning.RESUME_TU)
                    r.cut = false;
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
                p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1f);
            }
            default -> SuitPulses.fire(p, c, power, m);
        }
        spend(p, r, rig, c);
        return true;
    }

    /** Pays a cast: its Eu through the wiring, its heat, and one charge of its pool (the cooldown starts when the last is gone). */
    private static void spend(ServerPlayer p, Run r, ExoSuit.Rig rig, SuitCast c) {
        float cost = SuitPulses.cost(c) * rig.wiring();
        r.pending += cost;
        r.heat += cost * rig.lossOf(SuitModules.CHEST) * SuitTuning.HEAT_PER_WASTE;
        int slot = c.ordinal(), n = Math.max(1, SuitModules.charges(rig.mod(), SuitModules.functionOf(c)));
        r.used[slot]++;
        r.usedAt[slot] = p.level().getGameTime();
        if (r.used[slot] >= n) {
            r.cool[slot] = SuitPulses.cooldown(c);
            r.used[slot] = 0;
        }
    }

    /**
     * The winch: finds what the wearer aims at (a body within range, else a block) and puts a line on it. A body lighter than the wearer comes to
     * them, a heavier one (or a block) brings the wearer to it; the speed is the drum's, the pull the drive against the mass moved.
     */
    private static boolean startReel(ServerPlayer p, Run r, float[] m) {
        float power = m[SuitModules.REEL], drum = SuitModules.arg(m, SuitModules.REEL), line = Math.max(0.1f, SuitModules.extra(m, SuitModules.REEL));
        double range = SuitTuning.REEL_RANGE * Math.min(1.5f, line);
        net.minecraft.world.phys.Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity target = null;
        double best = range * range;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, eye.add(look.scale(range))).inflate(2),
                e -> e != p && e.isAlive() && !e.isSpectator())) {
            net.minecraft.world.phys.Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.lengthSqr();
            if (d < best && to.normalize().dot(look) > 0.97) {
                best = d;
                target = e;
            }
        }
        float speed = SuitTuning.REEL_SPEED * power * (0.3f + drum), force = SuitTuning.REEL_PULL * power * (1.2f - drum);
        UUID src = p.getUUID();
        int maxTicks = 20 * 20;
        if (target != null) {
            float mt = io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.of(target) + io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.worn(target);
            float mp = io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.of(p) + io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.worn(p);
            float dist = (float) Math.sqrt(best);
            LivingEntity body = mt < mp ? target : p;
            LivingEntity anchor = body == p ? target : p;
            float rate = Math.min(speed, force / Math.max(1f, Math.min(mt, mp)));
            io.github.soundgoodizerfan.feedback.combat.tether.Tethers.add(body, new io.github.soundgoodizerfan.feedback.combat.tether.Tether(src,
                    new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Anchor.OnEntity(anchor.getId()), dist + 2f, rate, 1f,
                    new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Release(1.8, maxTicks)));
            r.reelBody = body.getId();
        } else {
            var hit = p.pick(range, 1f, false);
            if (!(hit instanceof net.minecraft.world.phys.BlockHitResult bh) || bh.getType() == net.minecraft.world.phys.HitResult.Type.MISS)
                return false;
            float mp = io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.of(p) + io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.worn(p);
            io.github.soundgoodizerfan.feedback.combat.tether.Tethers.add(p, new io.github.soundgoodizerfan.feedback.combat.tether.Tether(src,
                    new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Anchor.OnBlock(bh.getBlockPos()), (float) eye.distanceTo(bh.getLocation()) + 2f,
                    Math.min(speed, force / Math.max(1f, mp)), 1f, new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Release(1.8, maxTicks)));
            r.reelBody = p.getId();
        }
        r.reel = true;
        r.reeling = src;
        return true;
    }

    /** The blades go back into their housings. */
    private static void stopBlade(ServerPlayer p, Run r) {
        r.blade = false;
        SuitBlades.retract(p);
    }

    private static void stopReel(ServerPlayer p, Run r) {
        if (r.reeling != null && r.reelBody >= 0 && p.level().getEntity(r.reelBody) instanceof LivingEntity body)
            io.github.soundgoodizerfan.feedback.combat.tether.Tethers.remove(body, r.reeling);
        r.reel = false;
        r.reeling = null;
        r.reelBody = -1;
    }

    /**
     * What a carried coolant adds to the plate's cooling multiplier this tick: the first fluid container the wearer carries holding a fluid
     * cool enough to carry heat off and with a specific heat, paid for per Tu removed (drained from the container, as a thruster's fuel is).
     * 0 when none is carried or it is empty. {@code shed} is the suit's heat shed this tick without the coolant.
     */
    private static float coolant(ServerPlayer p, Run r, float loop, float shed) {
        for (ItemStack s : p.getInventory().items) {
            var h = s.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
            if (h == null || h.getTanks() == 0 || h.getFluidInTank(0).isEmpty())
                continue;
            var fluid = h.getFluidInTank(0);
            if (fluid.getFluidType().getTemperature(fluid) > SuitTuning.COOLANT_MAX_FLUID_KELVIN)
                continue;
            var m = io.github.soundgoodizerfan.feedback.core.fluid.Fluids.material(fluid.getFluid());
            // plain water has no material file; the water tag stands for it with its real figure
            float cp = m != null ? m.thermal().specificHeat().map(c -> c.workPerMuPerTu()).orElse(0f)
                    : fluid.is(net.minecraft.tags.FluidTags.WATER) ? SuitTuning.WATER_SPECIFIC_HEAT : 0f;
            if (cp <= 0f)
                continue;
            float gain = SuitTuning.COOLANT_GAIN * cp * loop;
            float mb = shed * gain * SuitTuning.COOLANT_MB_PER_WORK / cp;
            if (mb <= 0f)
                return 0f;
            r.owedCoolant += mb;
            int want = (int) r.owedCoolant;
            if (want > 0) {
                int got = h.drain(want, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount();
                if (got <= 0)
                    continue;
                r.owedCoolant -= got;
            }
            return gain;
        }
        return 0f;
    }

    /**
     * Burns {@code mb} of fuel for the thruster: drains it from the first fluid container the wearer carries whose fluid has a flame
     * temperature (a bucket of whatever burns, no name asked), as a thruster block's chamber does. The oxidiser is the air, or the oxygen the
     * fuel carries itself. Returns the flame's share of the reference flame (a hotter one pushes harder), 0 when nothing burned.
     */
    private static float burn(ServerPlayer p, Run r, float mb) {
        boolean air = AirDensityTable.oxygen(p.level()) && AirDensityTable.at(p.level(), p.getY()) >= io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning.THRUSTER_MIN_AIR_DENSITY;
        r.owed += mb;
        for (ItemStack s : p.getInventory().items) {
            var h = s.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
            if (h == null || h.getTanks() == 0 || h.getFluidInTank(0).isEmpty())
                continue;
            var m = io.github.soundgoodizerfan.feedback.core.fluid.Fluids.material(h.getFluidInTank(0).getFluid());
            var fire = m == null ? null : m.get(MaterialFacets.COMBUSTION).orElse(null);
            float flame = fire == null ? 0f : fire.flameTemperature().map(t -> t.value()).orElse(0f);
            if (flame <= 0f || !air && fire.oxygenBalance() <= 0f)
                continue;
            int want = (int) r.owed;
            if (want > 0) {
                int got = h.drain(want, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount();
                if (got <= 0)
                    continue;
                r.owed -= got;
            }
            return flame / FTuning.ENGINE_REFERENCE_FLAME_TU;
        }
        r.owed = 0f;
        return 0f;
    }

    /**
     * One tick of the lifting thrusters' burn: the boot bells and the chest pack pool their lift. {@code packLift} is the pack's part of it,
     * {@code bootShare} the boots' share of the work.
     */
    private record Burn(boolean boots, boolean pack, float lift, float packLift, float bootShare) {
    }

    private static Burn lifters(ServerPlayer p, Run r, float[] m) {
        float boot = m[SuitModules.JET] > 0f ? SuitModules.throat(m, SuitModules.JET) : 0f;
        float pack = m[SuitModules.PACK] > 0f ? SuitModules.throat(m, SuitModules.PACK) : 0f;
        float flame = burn(p, r, FTuning.THRUSTER_FUEL_MB_PER_TICK * (boot + pack));
        float booted = m[SuitModules.JET] * boot, packed = m[SuitModules.PACK] * pack;
        return new Burn(boot > 0f, pack > 0f, (booted + packed) * flame, packed * flame, booted / Math.max(1e-4f, booted + packed));
    }

    /** The charge and heat of {@code thrust} (a share of full) from burning lifters, and their flames. */
    private static void thrusting(ServerPlayer p, Run r, ExoSuit.Rig rig, Burn b, float thrust) {
        r.liftDraw += SuitTuning.JET_AMPS * thrust;
        r.liftWaste += SuitTuning.JET_AMPS * thrust
                * (b.bootShare() * rig.lossOf(SuitModules.FEET) + (1f - b.bootShare()) * rig.lossOf(SuitModules.CHEST));
        if (p.tickCount % 2 == 0)
            SuitPulses.bellFlames(p, b.boots(), b.pack());
    }

    /** The share of full thrust the air here gives. */
    private static float air(ServerPlayer p) {
        return Math.min(1f, AirDensityTable.at(p.level(), p.getY()) / SuitTuning.REF_AIR_DENSITY);
    }

    /** Whether the wearer's suit is powered and not cut out. */
    public static boolean live(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r != null && r.powered && !r.cut;
    }

    /** Whether a thruster would light now: something carried burns, and there is air to burn it in. Burns nothing. */
    public static boolean burns(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        return r != null && air(p) > 0.05f && burn(p, r, 0f) > 0f;
    }

    /**
     * One tick of thrust for a move that climbs on the lifting thrusters, whatever the flight switch says: burns their fuel, runs up their
     * charge and heat as Jet flight does, and holds Jet flight off meanwhile. @return the pooled lift, thinned by the air; 0 with no power or
     * nothing burning.
     */
    public static float lift(ServerPlayer p) {
        Run r = RUNS.get(p.getUUID());
        if (r == null || !live(p))
            return 0f;
        ExoSuit.Rig rig = ExoSuit.of(p);
        float density = air(p);
        if (!rig.lifts() || density <= 0.05f)
            return 0f;
        r.climbTick = p.level().getGameTime();
        Burn b = lifters(p, r, rig.mod());
        if (b.lift() <= 0f)
            return 0f;
        thrusting(p, r, rig, b, density);
        return b.lift() * density;
    }

    /** Held thrust: forward along the look, thinned by the air, with a short hop off the ground; the nozzle burns fuel. Returns the amps it draws. */
    private static float dash(ServerPlayer p, Run r, float[] m) {
        float power = m[SuitModules.DASH], throat = SuitModules.throat(m, SuitModules.DASH);
        float density = Math.min(1f, AirDensityTable.at(p.level(), p.getY()) / SuitTuning.REF_AIR_DENSITY);
        Vec3 v = p.getDeltaMovement();
        double speed = Math.hypot(v.x, v.z);
        float flame = burn(p, r, FTuning.THRUSTER_FUEL_MB_PER_TICK * throat);
        if (r.stun > 0) {
            r.stun--;
        } else if (p.horizontalCollision && r.lastSpeed > SuitTuning.DASH_WALL_SPEED) {
            p.getItemBySlot(EquipmentSlot.LEGS).hurtAndBreak(1, p, EquipmentSlot.LEGS);
            r.stun = 20;
        } else if (density > 0.05f && flame > 0f) {
            Vec3 look = p.getLookAngle();
            double hx = look.x, hz = look.z, hl = Math.hypot(hx, hz);
            if (hl > 1e-4) {
                double accel = SuitTuning.DASH_ACCEL * Math.min(1.5f, power * throat) * Math.min(1.5f, flame) * density;
                double top = SuitTuning.DASH_TOP_SPEED * density;
                double nx = v.x + hx / hl * accel, nz = v.z + hz / hl * accel, ns = Math.hypot(nx, nz);
                if (ns > Math.max(top, speed)) {
                    double k = Math.max(top, speed) / ns;
                    nx *= k;
                    nz *= k;
                }
                double ny = v.y;
                if (p.onGround() && !r.hopped) {
                    ny = Math.max(ny, SuitTuning.DASH_HOP * density);
                    r.hopped = true;
                }
                p.setDeltaMovement(nx, ny, nz);
                p.hurtMarked = true;
            }
        }
        if (p.onGround() && !r.dash)
            r.hopped = false;
        r.lastSpeed = (float) speed;
        return SuitTuning.DASH_DRAW * power * SuitTuning.ACT_DRIVE / 4f;
    }

    /** Puts the suit's effects on the wearer as transient modifiers, or takes them off. */
    private static void effects(ServerPlayer p, Run r, ExoSuit.Rig rig, boolean powered, int on) {
        float[] m = rig.mod();
        boolean str = powered && m != null && m[SuitModules.STRENGTH] > 0f, stride = powered && m != null && m[SuitModules.STRIDE] > 0f;
        float dc = rig.drive(SuitModules.STRENGTH), legs = rig.drive(SuitModules.STRIDE);
        // a short stroke is speed, a long one force and carry
        float quick = 1.2f - SuitModules.arg(m, SuitModules.STRENGTH), force = 0.2f + SuitModules.arg(m, SuitModules.STRENGTH);
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, str ? rig.slow(io.github.soundgoodizerfan.feedback.combat.gear.WornLoad.felt(p)) : 0f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, str ? Math.min(SuitTuning.STRENGTH_DAMAGE_MAX, SuitTuning.STRENGTH_DAMAGE_PER_AMP * dc * quick) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_BREAK_SPEED, BREAK, str ? Math.min(SuitTuning.STRENGTH_BREAK_MAX, SuitTuning.STRENGTH_BREAK_PER_AMP * dc * quick) : 0f,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.JUMP_STRENGTH, JUMP, stride ? Math.min(SuitTuning.JUMP_MAX, SuitTuning.JUMP_PER_AMP * legs) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, FALL, stride ? Math.min(SuitTuning.FALL_MAX, SuitTuning.FALL_PER_AMP * legs) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        r.carry = str ? 1f + Math.min(SuitTuning.STRENGTH_CARRY_MAX, SuitTuning.STRENGTH_CARRY_PER_AMP * dc * force) : 1f;
        // an actuator in the glove: a long stroke closes the hand hard (blows, grip, carry), a short one works it fast (strokes, digging)
        float grip = powered && m != null ? Math.min(1f, m[SuitModules.GRIP_FN]) : 0f, reachArm = SuitModules.arg(m, SuitModules.GRIP_FN);
        r.handForce = 1f + SuitTuning.GRIP_ST_GAIN * grip * reachArm;
        r.handGrip = SuitTuning.GRIP_HOLD * grip * reachArm;
        r.carry += SuitTuning.GRIP_CARRY * grip * reachArm;
        r.handSpeed = 1f + SuitTuning.GRIP_STROKE_SPEED * grip * (1f - reachArm);
        SuitModules.attributes(p, powered ? m : null, rig.pas());
        r.striding = stride;
    }

    static void mod(ServerPlayer p, Holder<Attribute> attribute, ResourceLocation id, float value, AttributeModifier.Operation op) {
        AttributeInstance a = p.getAttribute(attribute);
        if (a == null)
            return;
        if (value == 0f)
            a.removeModifier(id);
        else
            a.addOrUpdateTransientModifier(new AttributeModifier(id, value, op));
    }

    private static void clear(ServerPlayer p) {
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, 0f, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, 0f, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_BREAK_SPEED, BREAK, 0f, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.JUMP_STRENGTH, JUMP, 0f, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, FALL, 0f, AttributeModifier.Operation.ADD_VALUE);
        SuitModules.attributes(p, null, null);
    }

    /** Takes off the night-vision the suit lent, leaving a longer or visible one (a potion's) alone. */
    private static void dropNightSight(ServerPlayer p) {
        var inst = p.getEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
        if (inst != null && inst.isAmbient() && !inst.isVisible() && inst.getDuration() <= 260)
            p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
    }

    /** The suit came off (or lost its bay): the effects go and the client is told. */
    private static void release(ServerPlayer p, Run r) {
        clear(p);
        if (r.reel)
            stopReel(p, r);
        if (r.blade)
            stopBlade(p, r);
        flush(p.getItemBySlot(EquipmentSlot.CHEST), r);
        if (r.nv)
            dropNightSight(p);
        SuitMounts.forget(p.getUUID());
        SuitPrograms.forget(p);
        RUNS.remove(p.getUUID());
        PacketDistributor.sendToPlayer(p, SuitSyncPayload.OFF);
    }

    /** Writes the drawn charge off the battery and the state onto the chestplate. */
    private static void flush(ItemStack chest, Run r) {
        if (r.starTicks > 0) {
            ExoSuit.burnStar(chest, r.starTicks);
            r.starTicks = 0;
        }
        ItemStack bat = ExoSuit.battery(chest);
        CompoundTag t = BatteryStack.state(bat);
        if (t != null && r.pending != 0f) {
            ItemStack copy = bat.copy();
            CompoundTag next = t.copy();
            if (r.pending > 0f)
                BatteryStack.draw(next, r.pending);
            else
                BatteryStack.store(next, -r.pending);
            copy.set(FDataComponents.BATTERY.get(), next);
            ExoSuit.setBattery(chest, copy);
        }
        r.pending = 0f;
        SuitState now = ExoSuit.state(chest).withRun(r.heat, r.toggles, r.cut);
        if (!now.equals(chest.get(FDataComponents.SUIT.get())))
            chest.set(FDataComponents.SUIT.get(), now);
    }

    private static void sync(ServerPlayer p, Run r, ExoSuit.Rig rig, ItemStack chest, CompoundTag bt, float left, float limit) {
        float charge = bt == null || !BatteryStack.ready(bt) ? 0f : Math.max(0f, left) / Math.max(1e-3f, BatteryStack.effectiveCapacity(bt));
        SuitSyncPayload now = new SuitSyncPayload(true, rig.available(), r.toggles & rig.available(), Math.round(Math.min(1f, charge) * 64f) / 64f, bt != null,
                Math.round(r.heat), r.cut, p.getPersistentData().getBoolean("feedback_pack_over"), rig.gauge(), Math.round(rig.mass() * 10f) / 10f, Math.round(r.draw * 10f) / 10f, limit,
                rig.casts());
        if (!now.equals(r.sent)) {
            r.sent = now;
            PacketDistributor.sendToPlayer(p, now);
        }
    }

    // --- events -------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Run r = RUNS.get(p.getUUID());
        if (r != null && r.striding)
            r.pending += SuitTuning.JUMP_DRAW;
    }

    // --- requests ---------------------------------------------------------------------------------------

    public static void handle(ServerPlayer p, byte action, int arg) {
        ExoSuit.Rig rig = ExoSuit.of(p);
        if (!rig.worn())
            return;
        Run r = run(p, rig);
        ItemStack chest = rig.chest();
        switch (action) {
            case SuitPayload.TOGGLE -> {
                Ability a = Ability.of(arg);
                if (a != null && rig.can(a)) {
                    r.toggles ^= a.bit();
                    flush(chest, r);
                    r.fxSig = -1;
                }
            }
            case SuitPayload.FLY -> {
                // the client says when jump or a movement key changes; whether anything burns is decided each tick
                r.jet = (arg & 1) != 0;
                r.steer = (arg >> 1) & 0xF;
                return;
            }
            case SuitPayload.BAY_PUT -> {
                if (arg < 0 || arg >= p.getInventory().getContainerSize())
                    return;
                ItemStack from = p.getInventory().getItem(arg);
                if (ExoSuit.battery(chest).isEmpty() && BatteryStack.is(from) && from.getCount() == 1) {
                    ExoSuit.setBattery(chest, from.copy());
                    p.getInventory().setItem(arg, ItemStack.EMPTY);
                    r.pending = 0f;
                } else if (ExoSuit.star(chest).isEmpty() && ExoSuit.fuel(from) && ExoSuit.seats(chest)) {
                    ExoSuit.setStar(chest, from.copyWithCount(1));
                    from.shrink(1);
                }
            }
            case SuitPayload.BAY_TAKE -> {
                flush(chest, r);
                ItemStack bat = ExoSuit.battery(chest).copy();
                ItemStack out = bat;
                if (!bat.isEmpty())
                    ExoSuit.setBattery(chest, ItemStack.EMPTY);
                else {
                    out = ExoSuit.star(chest).copy();
                    if (!out.isEmpty())
                        ExoSuit.setStar(chest, ItemStack.EMPTY);
                }
                net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(p, out);
            }
            default -> { }
        }
        r.sent = null;
    }
}
