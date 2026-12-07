// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.net.SuitPayload;
import io.github.soundgoodizerfan.feedback.net.SuitSyncPayload;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
            BREAK = Feedback.id("suit_strength_break"), JUMP = Feedback.id("suit_jump"), FALL = Feedback.id("suit_fall"),
            ARMOUR = Feedback.id("suit_plating"), TOUGH = Feedback.id("suit_plating_toughness");

    /** One wearer's live state. */
    private static final class Run {
        float heat, pending, draw, carry = 1f, coldMult = 1f, lastSpeed, owed, owedCoolant;
        /** Ticks the seated star has burned since the chestplate was last written. */
        int starTicks;
        boolean cut, dash, hopped, powered, plating, jumpOn, nv, asked, jet, cloak;
        /** Ticks left before each pulse ability may fire again, by ability ordinal. */
        final int[] cool = new int[Ability.values().length];
        float[] mods;
        int toggles, sinceWrite, fxSig = -1, stun;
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

    static float carryFactor(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? 1f : r.carry;
    }

    /** Whether the wearer's thermal mask is on: they show to a thermal view at the ambient, not at their body heat. */
    static boolean cloaked(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r != null && r.cloak;
    }

    /** The wearer's upgrade powers while the suit is powered, else null (index by {@link SuitModules} id). */
    static float[] mods(net.minecraft.world.entity.player.Player player) {
        Run r = RUNS.get(player.getUUID());
        return r == null ? null : r.mods;
    }

    /** Adds Eu to the battery's pending draw (an event's cost). */
    static void charge(net.minecraft.world.entity.player.Player player, float eu) {
        Run r = RUNS.get(player.getUUID());
        if (r != null)
            r.pending += eu;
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

        CompoundTag bt = BatteryStack.state(ExoSuit.battery(chest));
        boolean ready = bt != null && BatteryStack.ready(bt);
        float left = ready ? BatteryStack.charge(bt) - r.pending : 0f;
        boolean powered = ready && left > 0f && !r.cut;
        int on = r.toggles & rig.available();
        rig = rig.gated(on);
        for (int i = 0; i < r.cool.length; i++)
            if (r.cool[i] > 0)
                r.cool[i]--;

        if ((on & Ability.JUMP_DASH.bit()) == 0)
            r.dash = false;
        if ((on & Ability.JET.bit()) == 0)
            r.jet = false;
        float drawn = 0f, waste = 0f;
        if (powered) {
            if ((on & Ability.STRENGTH.bit()) != 0) {
                float d = SuitTuning.STRENGTH_DRAW * rig.driveChest();
                drawn += d;
                waste += d * rig.lossChest();
            }
            if ((on & Ability.JUMP_DASH.bit()) != 0) {
                float drive = rig.driveLegs() + rig.driveFeet();
                float d = SuitTuning.JUMP_IDLE_DRAW * drive;
                if (r.dash)
                    d += dash(p, r, drive, rig.driveLegs() > 0f, rig.mod());
                drawn += d;
                waste += d * rig.lossLegs();
            }
            float sensor = ((on & Ability.NIGHT.bit()) != 0 ? SuitTuning.NIGHT_AMPS : 0f) + ((on & Ability.THERMAL.bit()) != 0 ? SuitTuning.THERMAL_AMPS : 0f);
            drawn += sensor;
            waste += sensor * rig.lossChest();
            if ((on & Ability.THERMAL.bit()) != 0 && p.tickCount % SuitTuning.THERMAL_SCAN_TICKS == 0)
                ThermalScan.scan(p, Math.min(SuitTuning.THERMAL_MAX_RANGE * SuitModules.lens(rig.mod()),
                        (SuitTuning.THERMAL_BASE_RANGE + SuitTuning.THERMAL_RANGE_PER_CELL * rig.sense()) * SuitModules.lens(rig.mod())));
            if ((on & Ability.CLOAK.bit()) != 0) {
                drawn += SuitTuning.CLOAK_AMPS;
                waste += SuitTuning.CLOAK_AMPS * rig.lossChest();
            }
            if (r.jet && (on & Ability.JET.bit()) != 0) {
                float thrust = SuitPulses.jet(p, power(rig, Ability.JET) * SuitModules.throat(rig.mod()) * burn(p, r, FTuning.THRUSTER_FUEL_MB_PER_TICK * SuitModules.throat(rig.mod())),
                        Math.min(1f, AirDensityTable.at(p.level(), p.getY()) / SuitTuning.REF_AIR_DENSITY));
                drawn += SuitTuning.JET_AMPS * thrust;
                waste += SuitTuning.JET_AMPS * thrust * rig.lossChest();
            }
            drawn += SuitModules.tick(p, rig.mod()) * rig.wiring();
            // a tubed circuit held in a module is kept at working warmth from the pack, as a robot's brain is
            float heater = SuitModules.heater(rig.mod());
            drawn += heater;
            waste += heater * rig.lossChest();
        } else {
            r.dash = false;
            r.jet = false;
        }
        r.cloak = powered && (on & Ability.CLOAK.bit()) != 0;
        r.pending += drawn;
        r.draw = drawn;
        // a seated star never stops: it feeds the battery whether or not the servos run, and its heat goes into the suit below
        float star = ExoSuit.reactor(chest);
        if (star > 0f)
            r.starTicks++;
        if (star > 0f && bt != null && BatteryStack.ready(bt))
            r.pending = Math.max(r.pending - star * SuitTuning.REACTOR_EU, BatteryStack.charge(bt) - BatteryStack.effectiveCapacity(bt));

        // heat: waste in, the world takes it out
        float amb = AmbientTable.at(p.level()).value();
        float heat = r.heat <= 0f ? amb : r.heat;
        heat += waste * SuitTuning.HEAT_PER_WASTE + star * SuitTuning.REACTOR_HEAT;
        if (p.tickCount % 20 == 0)
            r.coldMult = p.level().getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition()) ? SuitTuning.COOL_COLD : 1f;
        float mult = p.isInWater() ? SuitTuning.COOL_WATER : p.isInWaterOrRain() ? SuitTuning.COOL_RAIN : r.coldMult;
        float loop = SuitModules.loop(rig.mod());
        float coolantGain = loop > 0f && heat > amb ? coolant(p, r, loop, (heat - amb) * SuitTuning.COOL_RATE * mult) : 0f;
        heat -= (heat - amb) * SuitTuning.COOL_RATE * mult * (SuitModules.cooling(rig.mod()) + coolantGain) * (1f - SuitTuning.SEAL_SHED_CUT * Seal.mean(p));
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
            r.fxSig = sig;
        }
        r.powered = powered;
        r.mods = powered ? rig.mod() : SuitModules.passive(rig.mod());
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

    /** How strongly the module that gives {@code a} works (0.25 to 1.5), or 0 when none is fitted. */
    private static float power(ExoSuit.Rig rig, Ability a) {
        return SuitModules.power(rig.mod(), a);
    }

    /** Fires a pulse ability if the suit is powered and it has cooled; the cost is drawn and a share of it heats the suit. */
    private static void pulse(ServerPlayer p, Run r, ExoSuit.Rig rig, Ability a) {
        float power = power(rig, a);
        if (!r.powered || power <= 0f || r.cool[a.ordinal()] > 0)
            return;
        if (a == Ability.HEAL) {
            // the dispenser doses what the pack holds: no bottle, nothing fires and nothing is spent
            if (!SuitPulses.dose(p, power * (0.4f + 1.2f * SuitModules.arg(rig.mod(), SuitModules.DISPENSER))))
                return;
        } else if (a == Ability.BURST) {
            // the burst is a lump of fuel burned at once; with none, or no air to burn it in, nothing fires and nothing is spent
            float flame = burn(p, r, SuitTuning.BURST_MB * SuitModules.throat(rig.mod()));
            if (flame <= 0f)
                return;
            power *= flame * SuitModules.throat(rig.mod());
        }
        float cost = SuitPulses.cost(a) * rig.wiring();
        if (a == Ability.HEAL) {
            // dosed above
        } else if (a == Ability.VENT) {
            float amb = AmbientTable.at(p.level()).value();
            r.heat = amb + Math.max(0f, r.heat - amb) * (1f - Math.min(0.9f, SuitTuning.VENT_SHARE * power));
            if (r.cut && r.heat < SuitTuning.RESUME_TU)
                r.cut = false;
            p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
            p.serverLevel().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1f);
        } else {
            SuitPulses.fire(p, a, power, rig.mod());
        }
        r.cool[a.ordinal()] = SuitPulses.cooldown(a);
        r.pending += cost;
        r.heat += cost * rig.lossChest() * SuitTuning.HEAT_PER_WASTE;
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
            var m = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials()
                    .get(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid.getFluid()));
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
            var m = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials()
                    .get(net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(h.getFluidInTank(0).getFluid()));
            var fire = m == null ? null : m.combustion().orElse(null);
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

    /** Held thrust: forward along the look, thinned by the air, with a short hop off the ground. Returns the amps it draws. */
    private static float dash(ServerPlayer p, Run r, float drive, boolean legs, float[] mod) {
        float density = Math.min(1f, AirDensityTable.at(p.level(), p.getY()) / SuitTuning.REF_AIR_DENSITY);
        Vec3 v = p.getDeltaMovement();
        double speed = Math.hypot(v.x, v.z);
        if (r.stun > 0) {
            r.stun--;
        } else if (p.horizontalCollision && r.lastSpeed > SuitTuning.DASH_WALL_SPEED) {
            EquipmentSlot driver = legs ? EquipmentSlot.LEGS : EquipmentSlot.FEET;
            p.getItemBySlot(driver).hurtAndBreak(1, p, driver);
            r.stun = 20;
        } else if (density > 0.05f) {
            Vec3 look = p.getLookAngle();
            double hx = look.x, hz = look.z, hl = Math.hypot(hx, hz);
            if (hl > 1e-4) {
                double accel = SuitTuning.DASH_ACCEL * Math.min(1f, drive / SuitTuning.DASH_REF_AMPS) * density;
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
        return SuitTuning.DASH_DRAW * drive;
    }

    /** Puts the suit's effects on the wearer as transient modifiers, or takes them off. */
    private static void effects(ServerPlayer p, Run r, ExoSuit.Rig rig, boolean powered, int on) {
        boolean str = powered && (on & Ability.STRENGTH.bit()) != 0, jump = powered && (on & Ability.JUMP_DASH.bit()) != 0,
                plate = powered && (on & Ability.PLATING.bit()) != 0;
        float dc = rig.driveChest(), legs = rig.driveLegs() + rig.driveFeet();
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, str ? rig.slow() : 0f, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, str ? Math.min(SuitTuning.STRENGTH_DAMAGE_MAX, SuitTuning.STRENGTH_DAMAGE_PER_AMP * dc) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_BREAK_SPEED, BREAK, str ? Math.min(SuitTuning.STRENGTH_BREAK_MAX, SuitTuning.STRENGTH_BREAK_PER_AMP * dc) : 0f,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.JUMP_STRENGTH, JUMP, jump ? Math.min(SuitTuning.JUMP_MAX, SuitTuning.JUMP_PER_AMP * legs) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, FALL, jump ? Math.min(SuitTuning.FALL_MAX, SuitTuning.FALL_PER_AMP * legs) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR, ARMOUR, plate ? Math.min(SuitTuning.PLATING_ARMOUR_MAX, SuitTuning.PLATING_ARMOUR_PER_AMP * dc) : 0f,
                AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH, plate ? SuitTuning.PLATING_TOUGHNESS : 0f, AttributeModifier.Operation.ADD_VALUE);
        r.carry = (str ? 1f + Math.min(SuitTuning.STRENGTH_CARRY_MAX, SuitTuning.STRENGTH_CARRY_PER_AMP * dc) : 1f) + (powered ? SuitModules.carry(rig.mod()) : 0f);
        SuitModules.attributes(p, powered ? rig.mod() : SuitModules.passive(rig.mod()));
        r.plating = plate;
        r.jumpOn = jump;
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
        mod(p, Attributes.ARMOR, ARMOUR, 0f, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.ARMOR_TOUGHNESS, TOUGH, 0f, AttributeModifier.Operation.ADD_VALUE);
        SuitModules.attributes(p, null);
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
        flush(p.getItemBySlot(EquipmentSlot.CHEST), r);
        if (r.nv)
            dropNightSight(p);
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
                Math.round(r.heat), r.cut, p.getPersistentData().getBoolean("feedback_pack_over"), rig.gauge(), Math.round(rig.mass() * 10f) / 10f, Math.round(r.draw * 10f) / 10f, limit);
        if (!now.equals(r.sent)) {
            r.sent = now;
            PacketDistributor.sendToPlayer(p, now);
        }
    }

    // --- events -------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Run r = RUNS.get(p.getUUID());
        if (r == null || !r.plating)
            return;
        float amount = event.getNewDamage() * SuitTuning.PLATING_PER_DAMAGE;
        r.pending += amount;
        r.heat += event.getNewDamage() * SuitTuning.PLATING_WASTE * SuitTuning.HEAT_PER_WASTE;
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        Run r = RUNS.get(p.getUUID());
        if (r != null && r.jumpOn)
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
                if (a != null && rig.can(a) && a.pulse()) {
                    pulse(p, r, rig, a);
                } else if (a != null && rig.can(a)) {
                    r.toggles ^= a.bit();
                    flush(chest, r);
                    r.fxSig = -1;
                }
            }
            case SuitPayload.DASH -> {
                r.asked = arg == 1 && r.cut;
                r.dash = arg == 1 && r.powered && (r.toggles & Ability.JUMP_DASH.bit()) != 0 && rig.can(Ability.JUMP_DASH);
            }
            case SuitPayload.JET -> r.jet = arg == 1 && r.powered && (r.toggles & Ability.JET.bit()) != 0 && rig.can(Ability.JET);
            case SuitPayload.BAY_PUT -> {
                if (arg < 0 || arg >= p.getInventory().getContainerSize())
                    return;
                ItemStack from = p.getInventory().getItem(arg);
                if (ExoSuit.battery(chest).isEmpty() && BatteryStack.is(from) && from.getCount() == 1) {
                    ExoSuit.setBattery(chest, from.copy());
                    p.getInventory().setItem(arg, ItemStack.EMPTY);
                    r.pending = 0f;
                } else if (ExoSuit.star(chest).isEmpty() && from.is(net.minecraft.world.item.Items.NETHER_STAR)
                        && ExoSuit.seats(chest)) {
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
                if (!out.isEmpty() && !p.getInventory().add(out))
                    p.drop(out, false);
            }
            default -> { }
        }
        r.sent = null;
    }
}
