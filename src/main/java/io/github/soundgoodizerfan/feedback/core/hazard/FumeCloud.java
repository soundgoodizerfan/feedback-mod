// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.hazard;

import io.github.soundgoodizerfan.feedback.core.FTuning;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A volatile toxic gas loose in the room (osmium tetroxide): a cloud that lingers where it was let go, whose strength is the
 * material's {@code toxic} perk. Unlike {@link Fumes}, which poisons at once, a cloud gives each living thing inside it an
 * <em>exposure</em> that builds a step a second and drains twice as fast outside: past the first threshold the eyes sting and
 * the head swims (nausea), past the second the sight goes (blindness), past the third the lungs burn (damage a second).
 * The damage stops with one heart left, so a cloud is slow, readable and walked out of, never an instant death. Exposure rides
 * the entity's persistent data with the game time it was last updated, so it drains without anything ticking the entity.
 * <p>
 * Released by a hot toxic material heated without its protective gas ({@code ThermalVesselCore}) and by a toxic gas a reactor
 * has nowhere to put ({@link #vent}). A sealed vessel with room in its tank releases nothing.
 * <p>
 * shortcut: held in memory, not saved (a reload clears clouds); the cloud does not drift or spread, it is a ball around a point;
 * upgrade if clouds must survive unloads or follow draughts.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class FumeCloud {

    private static final class Cloud {
        Vec3 at;
        int level;
        long until;
        /** Denser than air: it settled to the floor when let go. */
        final boolean heavy;

        Cloud(Vec3 at, int level, long until, boolean heavy) {
            this.at = at;
            this.level = level;
            this.until = until;
            this.heavy = heavy;
        }
    }

    /** The strongest cloud a sensor reaches: its strength and whether it is a heavy gas that settled. */
    public record Reading(int level, boolean heavy) {
    }

    /** The strongest cloud within {@code reach} blocks of {@code from}, or null if none. Server side; the membrane sensor's gas reading. */
    /** Removes the strongest cloud within {@code reach} of {@code from} and returns its strength, 0 when there is none. */
    public static int take(ServerLevel level, Vec3 from, float reach) {
        List<Cloud> clouds = CLOUDS.get(level);
        if (clouds == null)
            return 0;
        Cloud best = null;
        for (Cloud c : clouds)
            if (c.until > level.getGameTime() && c.at.distanceToSqr(from) <= reach * reach && (best == null || c.level > best.level))
                best = c;
        if (best == null)
            return 0;
        clouds.remove(best);
        return best.level;
    }

    public static Reading strongest(ServerLevel level, Vec3 from, float reach) {
        List<Cloud> clouds = CLOUDS.get(level);
        if (clouds == null)
            return null;
        Cloud best = null;
        for (Cloud c : clouds)
            if (c.until > level.getGameTime() && c.at.distanceToSqr(from) <= reach * reach && (best == null || c.level > best.level))
                best = c;
        return best == null ? null : new Reading(best.level, best.heavy);
    }

    private static final Map<ServerLevel, List<Cloud>> CLOUDS = new WeakHashMap<>();
    private static final String EXPOSURE = "FeedbackFume", AT = "FeedbackFumeAt";

    private FumeCloud() {
    }

    /** Drives the clouds {@code from} picks along by {@code by}. */
    public static void blow(ServerLevel level, java.util.function.Predicate<Vec3> from, Vec3 by) {
        for (Cloud c : CLOUDS.getOrDefault(level, List.of()))
            if (from.test(c.at))
                c.at = c.at.add(by);
    }

    /** Lets a cloud of strength {@code toxic} go at {@code at}; one already within a block grows to the stronger and lasts the longer. Server side. */
    public static void release(Level level, Vec3 at, int toxic) {
        release(level, at, toxic, false);
    }

    private static void release(Level level, Vec3 at, int toxic, boolean heavy) {
        if (toxic <= 0 || !(level instanceof ServerLevel server))
            return;
        long until = server.getGameTime() + (long) HazardTuning.FUME_CLOUD_TICKS_PER_LEVEL * toxic;
        List<Cloud> clouds = CLOUDS.computeIfAbsent(server, l -> new ArrayList<>());
        for (Cloud c : clouds)
            if (c.at.distanceToSqr(at) <= 1.0) {
                c.level = Math.max(c.level, toxic);
                c.until = Math.max(c.until, until);
                return;
            }
        clouds.add(new Cloud(at, toxic, until, heavy));
    }

    /** A toxic fluid with nowhere to go lets its cloud go: the strength is its material's {@code toxic} perk, 0 for a harmless one. */
    public static void vent(Level level, Vec3 at, FluidStack lost) {
        if (lost.isEmpty())
            return;
        Material m = io.github.soundgoodizerfan.feedback.core.fluid.Fluids.material(lost.getFluid());
        if (m == null)
            return;
        // A gas denser than air does not hang where it was let go: it sinks to the floor and settles there (chlorine, sulfur dioxide).
        Material air = MaterialTable.get().materials().get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "air"));
        boolean heavy = air != null && m.density().muPerMb() > air.density().muPerMb() * HazardTuning.HEAVY_GAS_DENSITY_RATIO;
        release(level, heavy ? settle(level, at) : at, Fumes.level(m), heavy);
    }

    /** Where a heavy gas let go at {@code at} comes to rest: straight down through open air to the first floor, at most {@link HazardTuning#HEAVY_GAS_SINK_BLOCKS}. */
    private static Vec3 settle(Level level, Vec3 at) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos(at.x, at.y, at.z);
        for (int i = 0; i < HazardTuning.HEAVY_GAS_SINK_BLOCKS; i++) {
            p.move(0, -1, 0);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || level.isOutsideBuildHeight(p))
                return new Vec3(at.x, p.getY() + 1.4, at.z);
        }
        return new Vec3(at.x, at.y - HazardTuning.HEAVY_GAS_SINK_BLOCKS, at.z);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % HazardTuning.FUME_CLOUD_INTERVAL_TICKS != 0)
            return;
        List<Cloud> clouds = CLOUDS.get(level);
        if (clouds == null)
            return;
        long now = level.getGameTime();
        clouds.removeIf(c -> c.until <= now);
        float r = HazardTuning.FUME_RADIUS_BLOCKS;
        for (Cloud c : clouds) {
            level.sendParticles(ParticleTypes.SMOKE, c.at.x, c.at.y, c.at.z, 6, r * 0.4, r * 0.3, r * 0.4, 0.005);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(c.at, c.at).inflate(r)))
                if (victim.position().distanceTo(c.at) <= r)
                    dose(level, victim, c.level, now);
        }
    }

    private static void dose(ServerLevel level, LivingEntity victim, int cloudLevel, long now) {
        CompoundTag data = victim.getPersistentData();
        float seconds = (now - data.getLong(AT)) / FTuning.TICKS_PER_SECOND;
        float before = Math.max(0f, data.getFloat(EXPOSURE) - seconds * HazardTuning.FUME_CLOUD_DECAY_PER_SECOND);
        float after = before + cloudLevel * HazardTuning.FUME_CLOUD_DOSE_PER_LEVEL * Skills.fumeShare(victim);
        data.putFloat(EXPOSURE, after);
        data.putLong(AT, now);
        if (after >= HazardTuning.FUME_CLOUD_NAUSEA)
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
        if (after >= HazardTuning.FUME_CLOUD_BLIND)
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        if (after >= HazardTuning.FUME_CLOUD_HURT && victim.getHealth() > HazardTuning.FUME_CLOUD_DAMAGE_FLOOR_HEALTH)
            victim.hurt(level.damageSources().magic(), HazardTuning.FUME_CLOUD_DAMAGE);
        if (victim instanceof ServerPlayer p) {
            int step = after >= HazardTuning.FUME_CLOUD_HURT ? 3 : after >= HazardTuning.FUME_CLOUD_BLIND ? 2 : after >= HazardTuning.FUME_CLOUD_NAUSEA ? 1 : 0;
            int was = before >= HazardTuning.FUME_CLOUD_HURT ? 3 : before >= HazardTuning.FUME_CLOUD_BLIND ? 2 : before >= HazardTuning.FUME_CLOUD_NAUSEA ? 1 : 0;
            if (step > 0)
                io.github.soundgoodizerfan.feedback.core.Awards.give(p, "progress/survival/cough");
            if (step > was)
                p.displayClientMessage(Component.translatable("feedback.fume_cloud." + step), true);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level)
            CLOUDS.remove(level);
    }
}
