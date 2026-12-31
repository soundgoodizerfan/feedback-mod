// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.List;

import com.hollingsworth.arsnouveau.common.spell.augment.AugmentPierce;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentSensitive;

import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricMember;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud;
import io.github.soundgoodizerfan.feedback.core.hazard.Radiation;
import io.github.soundgoodizerfan.feedback.core.hazard.Shroud;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPort;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.electromagnet.Diamagnetism;
import io.github.soundgoodizerfan.feedback.machine.electromagnet.ElectromagnetBlockEntity;
import net.minecraft.world.entity.RelativeMovement;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.Deforming;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FFluids;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroCellBlockEntity;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MicroPlacer;
import io.github.soundgoodizerfan.feedback.vehicle.micro.MoteItem;
import io.github.soundgoodizerfan.feedback.vehicle.micro.Welds;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.potion.Ward;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/** What Feedback's own glyphs do. Spells conjure; the physics they conjure obeys the world's rules. All figures invented. */
final class ArsWorkings {

    private static final String SIPHON = "feedback_siphon";
    private static final String MIASMA = "feedback_miasma";

    private ArsWorkings() {
    }

    private static float scaled(ArsInvert.Cast c, float base) {
        return ArsTuning.scaled(c.stats().getAmpMultiplier(), base);
    }

    private static int wide(ArsInvert.Cast c) {
        return (int) Math.round(c.stats().getAoeMultiplier());
    }

    private static float duration(ArsInvert.Cast c) {
        return (float) Math.max(0.25, 1 + c.stats().getDurationMultiplier());
    }

    private static boolean fair(ArsInvert.Cast c, Entity victim) {
        return ArsInvert.fair(c.level(), c.shooter(), victim);
    }

    /** What the cast touches among the living: the struck one, and with AOE (or a struck block) those about it. */
    private static List<LivingEntity> victims(ArsInvert.Cast c) {
        List<LivingEntity> out = new ArrayList<>();
        if (c.living() != null)
            out.add(c.living());
        if (c.living() == null || wide(c) > 0)
            for (LivingEntity near : c.level().getEntitiesOfClass(LivingEntity.class, new AABB(c.at(), c.at()).inflate(1 + wide(c))))
                if (near != c.living() && near != c.shooter() && fair(c, near))
                    out.add(near);
        out.removeIf(v -> !fair(c, v));
        return out;
    }

    private static BlockPos struck(ArsInvert.Cast c) {
        return c.hit() instanceof BlockHitResult block ? block.getBlockPos() : null;
    }

    static void irradiate(ArsInvert.Cast c) {
        dose(c, victims(c), scaled(c, 1f));
        if (c.stats().getDurationMultiplier() > 0) {
            Vec3 spot = c.at();
            for (int i = 1; i <= 5 * duration(c); i++)
                Later.in(20 * i, () -> dose(c, c.level().getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(2 + wide(c))), scaled(c, 0.2f)));
        }
    }

    private static void dose(ArsInvert.Cast c, List<LivingEntity> victims, float strength) {
        var materials = MaterialTable.get().materials();
        for (LivingEntity victim : victims) {
            if (!victim.isAlive() || !fair(c, victim) || victim instanceof Player p && (p.isCreative() || p.isSpectator()))
                continue;
            float passes = (float) Math.pow(Radiation.shield(victim, materials), 1.0 / (1 + c.stats().getBuffCount(AugmentPierce.INSTANCE)));
            if (victim instanceof Player player) {
                passes *= Ward.passes(player, Ward.Hazard.RADIATION);
                player.setData(FCombat.RADIATION_DOSE, player.getData(FCombat.RADIATION_DOSE) + HazardTuning.RAD_SICK_DOSE * 0.4f * strength * passes);
            } else {
                victim.hurt(c.level().damageSources().magic(), 4f * strength * passes);
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.round(60 * strength * passes)));
            }
        }
    }

    /** A heat store a siphon can name: a thermal body, lava (a fixed fire), a dropped stack or a living body. */
    static void siphon(ArsInvert.Cast c) {
        CompoundTag memory = c.shooter().getPersistentData();
        CompoundTag here = new CompoundTag();
        if (struck(c) != null)
            here.put("pos", NbtUtils.writeBlockPos(struck(c)));
        else if (c.entity() != null)
            here.putUUID("entity", c.entity().getUUID());
        here.putString("dim", c.level().dimension().location().toString());
        here.putLong("until", c.level().getGameTime() + 600);
        CompoundTag marked = memory.getCompound(SIPHON);
        if (marked.isEmpty() || marked.getLong("until") < c.level().getGameTime() || !marked.getString("dim").equals(here.getString("dim"))) {
            memory.put(SIPHON, here);
            say(c, "feedback.ars.siphon.marked");
            return;
        }
        memory.remove(SIPHON);
        boolean back = InvertAugment.on(c.stats());
        CompoundTag from = back ? here : marked, to = back ? marked : here;
        float budget = scaled(c, ArsTuning.HEAT_WORK);
        Float source = read(c, from), sink = read(c, to);
        if (source == null || sink == null || source <= sink) {
            say(c, "feedback.ars.siphon.nothing");
            return;
        }
        // Heat only runs downhill, and no further than level.
        float give = mass(c, from), take = mass(c, to);
        float work = Math.min(budget, (source - sink) / (1f / give + 1f / take));
        write(c, from, source - work / give);
        write(c, to, sink + work / take);
    }

    private static BlockPos posOf(CompoundTag tag) {
        return NbtUtils.readBlockPos(tag, "pos").orElse(null);
    }

    private static Entity entityOf(ArsInvert.Cast c, CompoundTag tag) {
        return tag.hasUUID("entity") && c.level() instanceof ServerLevel server ? server.getEntity(tag.getUUID("entity")) : null;
    }

    private static Float read(ArsInvert.Cast c, CompoundTag tag) {
        BlockPos pos = posOf(tag);
        if (pos != null) {
            if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(c.level().getBlockEntity(pos)) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body)
                return body.getTemperature().value();
            return c.level().getFluidState(pos).is(net.minecraft.tags.FluidTags.LAVA) ? ArsTuning.LAVA_TU.value() : null;
        }
        Entity entity = entityOf(c, tag);
        if (entity instanceof ItemEntity drop)
            return ItemHeat.get(drop.getItem(), c.level()).value();
        return entity instanceof LivingEntity living && fair(c, living) ? AmbientTable.at(c.level(), living.blockPosition()).value() + (living.isOnFire() ? 600f : 20f) : null;
    }

    private static float mass(ArsInvert.Cast c, CompoundTag tag) {
        BlockPos pos = posOf(tag);
        if (pos != null)
            return io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(c.level().getBlockEntity(pos)) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body ? Math.max(1f, body.getThermalMass().workPerTu()) : 100000f;
        return entityOf(c, tag) instanceof ItemEntity drop
                ? ArsTuning.LOOSE_MASS + ArsTuning.LOOSE_MASS_PER_ITEM * drop.getItem().getCount() : 10f;
    }

    private static void write(ArsInvert.Cast c, CompoundTag tag, float tu) {
        BlockPos pos = posOf(tag);
        if (pos != null) {
            if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(c.level().getBlockEntity(pos)) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body) {
                body.setTemperature(new Tu(tu));
                c.level().getBlockEntity(pos).setChanged();
            }
            return;
        }
        Entity entity = entityOf(c, tag);
        if (entity instanceof ItemEntity drop) {
            ItemStack stack = drop.getItem().copy();
            ItemHeat.set(stack, new Tu(tu), c.level());
            drop.setItem(stack);
        } else if (entity instanceof LivingEntity living) {
            if (tu > ArsTuning.BURNS_TU.value())
                living.igniteForSeconds(5);
            else {
                living.clearFire();
                living.setTicksFrozen(living.getTicksRequiredToFreeze());
            }
        }
    }

    private static void say(ArsInvert.Cast c, String key) {
        if (c.shooter() instanceof ServerPlayer player)
            player.displayClientMessage(Component.translatable(key), true);
    }

    /** Ars's Lightning on wiring: the strike arrives as one packet, a band higher for each amplification. */
    static void surge(ArsInvert.Cast c) {
        BlockPos pos = struck(c);
        if (pos == null || !c.allowed(pos))
            return;
        VoltageBand band = VoltageBand.values()[(int) Math.max(0, Math.min(VoltageBand.EHV.ordinal(), Math.round(c.stats().getAmpMultiplier())))];
        if (io.github.soundgoodizerfan.feedback.core.electric.ElectricPorts.at(c.level(), pos) instanceof ElectricMember member && member.role() != ElectricMember.Role.SOURCE)
            member.onResolved(band, ElectricRules.packetEu(band), 1f, 1f, false);
    }

    static void strike(ArsInvert.Cast c) {
        int blows = 1 + Math.max(0, Math.round(c.stats().getAccMultiplier()));
        St strength = new St(scaled(c, 6f) / blows * (blows > 1 ? 1.2f : 1f));
        for (LivingEntity victim : victims(c))
            victim.hurt(c.level().damageSources().mobAttack(c.shooter()), scaled(c, 3f));
        for (ItemEntity drop : c.level().getEntitiesOfClass(ItemEntity.class, new AABB(c.at(), c.at()).inflate(0.8 + wide(c)))) {
            ItemStack piece = drop.getItem().copyWithCount(1);
            ItemStack worked = hit(c, piece, strength, blows);
            if (worked == piece)
                continue;
            ItemStack rest = drop.getItem().copy();
            rest.shrink(1);
            if (rest.isEmpty())
                drop.setItem(worked);
            else {
                drop.setItem(rest);
                c.level().addFreshEntity(new ItemEntity(c.level(), drop.getX(), drop.getY(), drop.getZ(), worked));
            }
        }
        BlockPos pos = struck(c);
        if (pos == null || !(c.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null) instanceof IItemHandlerModifiable items) || !c.allowed(pos))
            return;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack held = items.getStackInSlot(slot);
            if (held.getCount() != 1)
                continue;
            ItemStack worked = hit(c, held, strength, blows);
            if (worked != held && items.isItemValid(slot, worked)) {
                items.setStackInSlot(slot, worked);
                return;
            }
        }
    }

    /** {@code blows} blows on one piece; the same stack back when none landed. What they drive out is dropped at the spot. */
    private static ItemStack hit(ArsInvert.Cast c, ItemStack piece, St strength, int blows) {
        ItemStack now = piece;
        for (int i = 0; i < blows; i++) {
            var blow = Deforming.strike(now, strength, c.level());
            if (!blow.landed())
                break;
            now = blow.result();
            if (!blow.byproduct().isEmpty())
                Block.popResource(c.level(), BlockPos.containing(c.at()).above(), blow.byproduct());
        }
        return now;
    }

    /** Turns a struck creature about its own axis over half a second. */
    private static void spin(ArsInvert.Cast c) {
        float turn = scaled(c, 120f) * (InvertAugment.on(c.stats()) ? -1f : 1f) / 10f;
        for (LivingEntity victim : victims(c))
            for (int i = 0; i < 10; i++)
                Later.in(i + 1, () -> {
                    if (!victim.isAlive())
                        return;
                    if (victim instanceof ServerPlayer player)
                        // All relative: only the yaw changes, and the player's own motion and aim pitch are kept.
                        player.connection.teleport(0, 0, 0, turn, 0, RelativeMovement.ALL);
                    else {
                        victim.setYRot(victim.getYRot() + turn);
                        victim.setYBodyRot(victim.yBodyRot + turn);
                        victim.setYHeadRot(victim.getYHeadRot() + turn);
                    }
                });
    }

    static void torque(ArsInvert.Cast c) {
        if (struck(c) == null) {
            spin(c);
            return;
        }
        float kick = scaled(c, 48f);
        boolean brake = InvertAugment.on(c.stats());
        var kicked = new java.util.HashSet<>();
        for (BlockPos pos : c.blocks())
            if (io.github.soundgoodizerfan.feedback.core.rotation.RotationPorts.at(c.level(), pos) instanceof RotationPort member && member.getNetwork() != null && kicked.add(member.getNetwork())) {
                float rpm = member.getNetwork().getCurrentRpm().value();
                float way = rpm < 0 ? -1f : 1f;
                float next = brake ? way * Math.max(0f, Math.abs(rpm) - kick) : rpm + way * kick;
                // An impulse through the outside-pull rule, never a set speed: sized so an unbounded push moves the run by exactly the kick this tick,
                // and held to the spell's torque so a heavy run only gives a little.
                var run = member.getNetwork();
                run.pull(next, 2f * run.getInertia().suTicksPerRpm() / io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning.INERTIA_RESPONSE,
                        new io.github.soundgoodizerfan.feedback.core.unit.Su(scaled(c, ArsTuning.TORQUE_KICK_BOUND_SU)));
            }
    }

    static void pressurize(ArsInvert.Cast c) {
        BlockPos pos = struck(c);
        if (pos == null || !c.allowed(pos))
            return;
        IFluidHandler tank = c.level().getCapability(Capabilities.FluidHandler.BLOCK, pos, ((BlockHitResult) c.hit()).getDirection());
        if (tank == null)
            return;
        int mb = Math.round(scaled(c, 500f));
        if (InvertAugment.on(c.stats()))
            tank.drain(mb, IFluidHandler.FluidAction.EXECUTE);
        else
            tank.fill(new FluidStack(FFluids.source("air").get(), mb), IFluidHandler.FluidAction.EXECUTE);
    }

    static void miasma(ArsInvert.Cast c) {
        if (!(c.level() instanceof ServerLevel level))
            return;
        Vec3 at = c.at().add(0, 0.5, 0);
        int there = FumeCloud.take(level, at, 3f + wide(c));
        if (InvertAugment.on(c.stats()))
            return;
        CompoundTag memory = c.shooter().getPersistentData();
        if (there > 0) {
            memory.putInt(MIASMA, there);
            return;
        }
        int held = memory.getInt(MIASMA);
        memory.remove(MIASMA);
        int toxic = held > 0 ? held : Math.max(1, 2 + (int) Math.round(c.stats().getAmpMultiplier()));
        if (c.stats().getDurationMultiplier() > 0)
            toxic += (int) Math.ceil(c.stats().getDurationMultiplier());
        int spread = wide(c);
        FumeCloud.release(level, at, Math.max(1, toxic - spread));
        if (spread > 0)
            for (Direction side : Direction.Plane.HORIZONTAL)
                FumeCloud.release(level, at.add(side.getStepX() * 2.0 * spread, 0, side.getStepZ() * 2.0 * spread), Math.max(1, toxic - spread));
    }

    static void weather(ArsInvert.Cast c) {
        boolean strip = InvertAugment.on(c.stats());
        int years = 1 + Math.max(0, (int) Math.round(c.stats().getAmpMultiplier()));
        for (BlockPos pos : c.blocks()) {
            BlockState state = c.level().getBlockState(pos);
            for (int i = 0; i < years; i++) {
                var next = strip ? WeatheringCopper.getPrevious(state) : state.getBlock() instanceof WeatheringCopper copper ? copper.getNext(state)
                        : java.util.Optional.<BlockState>empty();
                if (next.isEmpty())
                    break;
                state = next.get();
            }
            if (state != c.level().getBlockState(pos) && c.allowed(pos))
                c.level().setBlockAndUpdate(pos, state);
        }
        if (strip || struck(c) != null)
            return;
        for (LivingEntity victim : victims(c)) {
            float wet = victim.isInWaterRainOrBubble() ? 2f : 1f;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack worn = victim.getItemBySlot(slot);
                if (worn.isDamageableItem() && magnetism(c, worn) > 0f)
                    worn.hurtAndBreak(Math.round(6 * years * wet), victim, slot);
            }
        }
    }

    static void hop(ArsInvert.Cast c) {
        float range = scaled(c, 8f);
        List<Entity> thrown = new ArrayList<>(victims(c));
        thrown.addAll(c.level().getEntitiesOfClass(ItemEntity.class, new AABB(c.at(), c.at()).inflate(1 + wide(c))));
        var random = c.level().getRandom();
        for (Entity entity : thrown)
            for (int attempt = 0; attempt < 12; attempt++) {
                double x = entity.getX() + (random.nextDouble() - 0.5) * 2 * range;
                double y = entity.getY() + (random.nextDouble() - 0.5) * range * 0.5;
                double z = entity.getZ() + (random.nextDouble() - 0.5) * 2 * range;
                if (entity instanceof LivingEntity living ? living.randomTeleport(x, y, z, true)
                        : c.level().noCollision(entity, entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ()))) {
                    if (!(entity instanceof LivingEntity))
                        entity.teleportTo(x, y, z);
                    c.level().playSound(null, x, y, z, net.minecraft.sounds.SoundEvents.CHORUS_FRUIT_TELEPORT, net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 1f);
                    break;
                }
            }
    }

    static void threshold(ArsInvert.Cast c) {
        Float truth = null;
        if (struck(c) != null && io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(c.level().getBlockEntity(struck(c))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body)
            truth = body.getTemperature().value();
        else if (c.entity() instanceof ItemEntity drop)
            truth = ItemHeat.get(drop.getItem(), c.level()).value();
        double amp = c.stats().getAmpMultiplier();
        float mark = amp >= 0 ? 200f + 200f * (float) amp : Math.max(50f, 200f + 100f * (float) amp);
        Instrument instrument = c.shooter() instanceof ServerPlayer player ? Instruments.best(player, Quantity.TEMPERATURE, truth == null ? Float.NaN : truth) : null;
        boolean pass = false;
        if (truth != null && instrument != null) {
            // Sensitive halves the step by reading halfway between the instrument's figure and the truth.
            float shown = instrument.shown(Quantity.TEMPERATURE, truth);
            if (c.stats().getBuffCount(AugmentSensitive.INSTANCE) > 0)
                shown = (shown + truth) * 0.5f;
            pass = InvertAugment.on(c.stats()) ? shown < mark : shown >= mark;
        } else
            say(c, truth == null ? "feedback.ars.gauge.nothing" : "feedback.ars.threshold.blind");
        if (!pass)
            c.context().setCanceled(true);
    }

    /** 0 to 1: how strongly a field takes this stack as it is now: its materials' magnetism by their share, none past the Curie point. */
    private static float magnetism(ArsInvert.Cast c, ItemStack stack) {
        if (stack.isEmpty())
            return 0f;
        var materials = MaterialTable.get().materials();
        float tu = ItemHeat.get(stack, c.level()).value();
        var design = ModularStacks.build(stack);
        if (design == null) {
            var found = Material.find(materials, stack);
            if (found.isPresent() && past(found.get().material(), tu))
                return 0f;
            return ElectromagnetBlockEntity.magnetismOf(stack);
        }
        float sum = 0f;
        int count = 0;
        for (var part : design.fills()) {
            if (!part.held().isEmpty())
                continue; // a whole item it carries is not its metal
            Material material = materials.get(GearBake.main(part, GearData.known()));
            count += Math.max(1, part.count());
            if (material != null && !past(material, tu))
                sum += material.separation().magnetism() * Math.max(1, part.count());
        }
        return count == 0 ? 0f : sum / count;
    }

    /** 0 to 1 of bismuth: how strongly any field, whichever its pole, pushes this stack away. */
    private static float diamagnetism(ItemStack stack) {
        if (stack.isEmpty())
            return 0f;
        var design = ModularStacks.build(stack);
        if (design == null)
            return Diamagnetism.of(stack);
        var materials = MaterialTable.get().materials();
        float sum = 0f;
        int count = 0;
        for (var part : design.fills()) {
            if (!part.held().isEmpty())
                continue; // a whole item it carries is not its metal
            count += Math.max(1, part.count());
            sum += Diamagnetism.of(materials.get(GearBake.main(part, GearData.known()))) * Math.max(1, part.count());
        }
        return count == 0 ? 0f : sum / count;
    }

    private static boolean past(Material material, float tu) {
        return material.separation().curieTemperature().filter(curie -> tu > curie.value()).isPresent();
    }

    /** How much of a body a field has hold of: 1 for a full suit of iron. Worn and held only, never the pack. */
    private static float pull(ArsInvert.Cast c, LivingEntity body) {
        if (body instanceof IronGolem)
            return 1f;
        return Math.min(1.2f, worn(body, stack -> magnetism(c, stack)));
    }

    /** A per-stack figure summed over what a body wears and holds, weighted by slot: 1 for a full suit of figure 1. */
    private static float worn(LivingEntity body, java.util.function.ToDoubleFunction<ItemStack> figure) {
        float sum = 0f;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            float weight = switch (slot) {
                case HEAD -> 5f;
                case CHEST, BODY -> 8f;
                case LEGS -> 7f;
                case FEET -> 4f;
                default -> 2f;
            };
            sum += weight * (float) figure.applyAsDouble(body.getItemBySlot(slot));
        }
        return sum / 24f;
    }

    static void magnetize(ArsInvert.Cast c) {
        field(c, c.at());
        if (c.stats().getDurationMultiplier() > 0) {
            Vec3 spot = c.at();
            for (int i = 1; i <= 10 * duration(c); i++)
                Later.in(5 * i, () -> field(c, spot));
        }
    }

    private static void field(ArsInvert.Cast c, Vec3 at) {
        boolean repel = InvertAugment.on(c.stats());
        boolean sensitive = c.stats().getBuffCount(AugmentSensitive.INSTANCE) > 0;
        boolean disarms = c.stats().getAmpMultiplier() >= 2;
        // A repelling field throws far harder than it drags: it has the whole of the target to push away from.
        float strength = scaled(c, repel ? 2.0f : 0.8f);
        double radius = 4 + 2.0 * wide(c);
        for (Entity entity : c.level().getEntities((Entity) null, new AABB(at, at).inflate(radius), Entity::isAlive)) {
            float hold, shove;
            if (entity instanceof ItemEntity drop) {
                hold = magnetism(c, drop.getItem());
                shove = diamagnetism(drop.getItem());
            } else if (entity instanceof LivingEntity living && fair(c, living)) {
                if (disarms && living != c.shooter())
                    disarm(c, living, at, repel);
                hold = sensitive ? 0f : pull(c, living);
                shove = sensitive ? 0f : worn(living, ArsWorkings::diamagnetism);
            } else
                continue;
            if (hold <= 0f && shove <= 0f)
                continue;
            Vec3 away = entity.getBoundingBox().getCenter().subtract(at);
            Vec3 way = away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize();
            double pulled = repel ? 1 : away.lengthSqr() < 0.5 ? 0 : -1;
            // A diamagnet is pushed away by either pole, far more weakly than iron is taken.
            double force = pulled * strength * hold + scaled(c, ArsTuning.DIAMAGNET_PUSH) * shove;
            if (force != 0)
                ArsInvert.push(entity, way.scale(force));
        }
    }

    private static void disarm(ArsInvert.Cast c, LivingEntity body, Vec3 at, boolean repel) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack held = body.getItemBySlot(slot);
            if (magnetism(c, held) <= 0f || io.github.soundgoodizerfan.feedback.modular.attunement.HoldKinds.fast(held, body))
                continue;
            ItemEntity drop = new ItemEntity(c.level(), body.getX(), body.getEyeY() - 0.3, body.getZ(), held.copy());
            Vec3 way = at.subtract(drop.position()).normalize().scale(repel ? -0.8 : 0.5);
            drop.setDeltaMovement(way.add(0, 0.2, 0));
            drop.setPickUpDelay(io.github.soundgoodizerfan.feedback.modular.attunement.HoldKinds.disarmTicks(body));
            body.setItemSlot(slot, ItemStack.EMPTY);
            c.level().addFreshEntity(drop);
        }
    }

    static void shroud(ArsInvert.Cast c) {
        if (c.level() instanceof ServerLevel level)
            Shroud.raise(level, c.at(), 2f + wide(c), Math.round(200 * duration(c)), InvertAugment.on(c.stats()), victim -> fair(c, victim));
    }

    static void carve(ArsInvert.Cast c) {
        if (!(c.hit() instanceof BlockHitResult block) || !(c.shooter() instanceof Player player))
            return;
        if (InvertAugment.on(c.stats())) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack mote = inventory.getItem(i);
                BlockState made = MoteItem.state(mote);
                if (made == null)
                    continue;
                BlockPos v = MicroPlacer.voxelInFront(block.getLocation(), block.getDirection());
                MicroPlacer.place(player, mote, made, v.getX(), v.getY(), v.getZ(), block.getDirection());
                return;
            }
            return;
        }
        BlockPos centre = MicroPlacer.voxelInFront(block.getLocation(), block.getDirection().getOpposite());
        int r = wide(c);
        for (BlockPos mutable : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (c.stats().isRandomized() && c.level().getRandom().nextBoolean())
                continue;
            cut(c, mutable.immutable());
        }
    }

    /** Cuts the mote at voxel {@code v}; a whole block that can be cut becomes a full cell first. */
    private static void cut(ArsInvert.Cast c, BlockPos v) {
        BlockPos cell = MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ());
        BlockState whole = c.level().getBlockState(cell);
        if (!(c.level().getBlockEntity(cell) instanceof MicroCellBlockEntity)) {
            // A part with figures of its own (a shaft, a hub) is not unmade into plain motes.
            if (whole.isAir() || !MoteItem.eligible(whole) || whole.hasBlockEntity() || MoteItem.part(whole.getBlock()) || !c.allowed(cell))
                return;
            c.level().setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
            for (int x = 0; x < 4; x++)
                for (int y = 0; y < 4; y++)
                    for (int z = 0; z < 4; z++)
                        MicroPlacer.put(c.level(), cell.getX() * 4 + x, cell.getY() * 4 + y, cell.getZ() * 4 + z, whole);
        }
        if (c.allowed(cell) && c.shooter() instanceof Player player)
            MicroPlacer.carve(player, v.getX(), v.getY(), v.getZ());
    }

    static void weld(ArsInvert.Cast c) {
        if (!(c.hit() instanceof BlockHitResult block) || !(c.level() instanceof ServerLevel level) || !c.allowed(block.getBlockPos()))
            return;
        BlockPos pos = block.getBlockPos();
        if (InvertAugment.on(c.stats())) {
            Welds.cutAt(level, MicroPlacer.voxelInFront(block.getLocation(), block.getDirection().getOpposite()));
            return;
        }
        BlockPos behind = pos.relative(block.getDirection().getOpposite());
        BlockPos lo = BlockPos.min(pos, behind), hi = BlockPos.max(pos, behind);
        int r = wide(c);
        Direction.Axis through = block.getDirection().getAxis();
        lo = lo.offset(through == Direction.Axis.X ? 0 : -r, through == Direction.Axis.Y ? 0 : -r, through == Direction.Axis.Z ? 0 : -r);
        hi = hi.offset(through == Direction.Axis.X ? 0 : r, through == Direction.Axis.Y ? 0 : r, through == Direction.Axis.Z ? 0 : r);
        Welds.weld(level, lo.multiply(4), hi.multiply(4).offset(3, 3, 3));
    }
}
