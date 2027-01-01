// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.joml.Vector3f;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.fluid.Fluids;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.potion.PotionSpray;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.registry.FluidPhase;
import io.github.soundgoodizerfan.feedback.suit.DoserDrive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Slick: for a few seconds the dispenser lets a liquid out behind the fighter, in patches on the ground. A potion doses whoever else steps in it
 * until the bottle is used up. Oil, which is any liquid that burns and is thick, takes their feet from under them, and a flame that reaches it runs
 * along the trail and burns anybody. One trail a fighter; nothing is placed in the world.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Slick {

    private static final class Patch {
        final Vec3 at;
        final long until;
        /** When it burns out, or 0 while it is not lit. */
        long lit;

        Patch(Vec3 at, long until) {
            this.at = at;
            this.until = until;
        }
    }

    private static final class Trail {
        /** Who lays it, as they were: one who has died and come back lays no more. */
        final ServerPlayer layer;
        final ServerLevel level;
        final FluidStack fluid;
        final boolean oil;
        final int most;
        final long laying;
        final List<Patch> patches = new ArrayList<>();
        final Map<Integer, Long> slipped = new HashMap<>();
        int mb;

        Trail(ServerPlayer layer, FluidStack fluid, boolean oil, int most) {
            this(layer, fluid, oil, most, DoserTuning.SLICK_LAY);
        }

        Trail(ServerPlayer layer, FluidStack fluid, boolean oil, int most, int lays) {
            this.layer = layer;
            this.level = layer.serverLevel();
            this.fluid = fluid;
            this.oil = oil;
            this.most = most;
            this.mb = fluid.getAmount();
            this.laying = level.getGameTime() + lays;
        }
    }

    private static final Map<UUID, Trail> TRAILS = new HashMap<>();

    private Slick() {
    }

    static boolean act(ServerPlayer p) {
        if (!Dosers.ready(p, SkillKey.SLICK))
            return false;
        // whichever comes first in the pack, the off hand before it
        ItemStack first = first(p);
        boolean oil = !first.isEmpty() && !Vials.live(p.serverLevel(), first);
        if (first.isEmpty() && !Vials.has(p))
            return Casts.refuse(p, "doser_slick");
        if (!DoserDrive.run(p, DoserTuning.BOTTLE_EU))
            return false;
        FluidStack fluid = oil ? pour(p, first) : Vials.whole(p);
        int most = oil ? Math.max(1, DoserTuning.SLICK_PATCHES * Math.min(fluid.getAmount(), DoserTuning.SLICK_OIL_MB) / DoserTuning.SLICK_OIL_MB) : DoserTuning.SLICK_PATCHES;
        TRAILS.put(p.getUUID(), new Trail(p, fluid, oil, most));
        CastFx.sound(p.serverLevel(), p.position(), SoundEvents.BOTTLE_EMPTY, 1f, 0.7f);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_VEIL.get(), 0.5f, 1.4f);
        return true;
    }

    /** Pools {@code fluid}, an oil, in a ring round the fighter: a trail already laid, that lasts, slips and burns as one. */
    static void ring(ServerPlayer p, FluidStack fluid, double radius) {
        Trail t = new Trail(p, fluid, true, 0, 0);
        long until = t.level.getGameTime() + DoserTuning.SLICK_TICKS;
        int patches = (int) Math.ceil(2 * Math.PI * radius / DoserTuning.SLICK_APART);
        for (int i = 0; i < patches; i++) {
            double a = 2 * Math.PI * i / patches;
            Vec3 high = p.position().add(Math.cos(a) * radius, 1.5, Math.sin(a) * radius);
            var ground = t.level.clip(new net.minecraft.world.level.ClipContext(high, high.add(0, -4, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (ground.getType() != net.minecraft.world.phys.HitResult.Type.MISS)
                t.patches.add(new Patch(ground.getLocation(), until));
        }
        TRAILS.put(p.getUUID(), t);
    }

    private static ItemStack first(ServerPlayer p) {
        if (usable(p, p.getOffhandItem()))
            return p.getOffhandItem();
        for (ItemStack s : p.getInventory().items)
            if (usable(p, s))
                return s;
        return ItemStack.EMPTY;
    }

    private static boolean usable(ServerPlayer p, ItemStack s) {
        return !s.isEmpty() && (Vials.live(p.serverLevel(), s) || oily(s));
    }

    /** Whether {@code s} holds a liquid that is slippery and burns: thick, and slow to burn, which an explosive is not. */
    static boolean oily(ItemStack s) {
        IFluidHandler h = s.copyWithCount(1).getCapability(Capabilities.FluidHandler.ITEM);
        if (h == null || h.getTanks() == 0 || h.getFluidInTank(0).isEmpty())
            return false;
        FluidStack in = h.getFluidInTank(0);
        Material m = Fluids.material(in);
        if (m == null || Fluids.phase(in.getFluid()) != FluidPhase.LIQUID)
            return false;
        var fire = m.get(MaterialFacets.COMBUSTION).orElse(null);
        return fire != null && fire.flameTemperature().isPresent() && fire.burnTicks().orElse(0) >= DoserTuning.SLICK_SLOW
                && m.molten().viscosity().orElse(1f) >= DoserTuning.SLICK_THICK
                && in.getFluidType().getTemperature(in) < HOT_KELVIN;
    }

    /** A liquid this hot is no oil on the ground. */
    private static final int HOT_KELVIN = 400;

    /** Takes a trail's worth out of {@code from}; a vessel that only pours whole, a bucket, is emptied. */
    private static FluidStack pour(ServerPlayer p, ItemStack from) {
        ItemStack one = from.copyWithCount(1);
        var h = one.getCapability(Capabilities.FluidHandler.ITEM);
        FluidStack got = h.drain(DoserTuning.SLICK_OIL_MB, IFluidHandler.FluidAction.EXECUTE);
        if (got.isEmpty())
            got = h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        if (!p.getAbilities().instabuild) {
            ItemStack left = h.getContainer();
            if (from.getCount() == 1 && from == p.getOffhandItem())
                p.getInventory().offhand.set(0, left);
            else if (from.getCount() == 1)
                p.getInventory().setItem(p.getInventory().items.indexOf(from), left);
            else {
                from.shrink(1);
                net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(p, left);
            }
        }
        return got;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (TRAILS.isEmpty())
            return;
        TRAILS.entrySet().removeIf(en -> {
            Trail t = en.getValue();
            long now = t.level.getGameTime();
            ServerPlayer p = t.level.getPlayerByUUID(en.getKey()) instanceof ServerPlayer here ? here : null;
            if (now < t.laying && p == t.layer && p.isAlive())
                lay(p, t, now);
            if (now % DoserTuning.SLICK_EVERY == 0)
                look(p, t, now);
            return now >= t.laying && t.patches.isEmpty() || !t.oil && t.mb <= 0;
        });
    }

    private static void lay(ServerPlayer p, Trail t, long now) {
        if (!p.onGround() || p.isInWater() || t.patches.size() >= t.most)
            return;
        Vec3 at = p.position();
        if (!t.patches.isEmpty() && t.patches.get(t.patches.size() - 1).at.distanceToSqr(at) < DoserTuning.SLICK_APART * DoserTuning.SLICK_APART)
            return;
        t.patches.add(new Patch(at, now + DoserTuning.SLICK_TICKS));
    }

    /** One look at a trail: what has dried or burned out goes, flame spreads, and each body standing in it gets what is in it. */
    private static void look(ServerPlayer p, Trail t, long now) {
        t.patches.removeIf(c -> c.lit > 0 ? now >= c.lit : now >= c.until);
        if (t.patches.isEmpty())
            return;
        AABB all = null;
        for (Patch c : t.patches) {
            AABB box = new AABB(c.at, c.at).inflate(DoserTuning.SLICK_WIDE, 0.5, DoserTuning.SLICK_WIDE);
            all = all == null ? box : all.minmax(box);
        }
        if (t.oil)
            for (int i = 0; i < DoserTuning.SLICK_RUN; i++)
                spread(t, now);
        for (Entity e : t.level.getEntities((Entity) null, all, x -> x.isAlive() && !x.isSpectator())) {
            Patch on = under(t, e);
            if (on == null)
                continue;
            if (t.oil && on.lit == 0 && e.isOnFire())
                light(t, on, now);
            if (!(e instanceof LivingEntity body))
                continue;
            if (on.lit > 0)
                body.igniteForSeconds(DoserTuning.SLICK_FIRE);
            if (body == p)
                continue;
            if (t.oil)
                slip(p, t, body, now);
            else if (t.mb > 0) {
                PotionSpray.body(t.level, p, body, t.fluid, Math.min(t.mb, DoserTuning.SLICK_DOSE_MB));
                PotionSpray.landing(t.level, p, on.at, t.fluid, Math.min(t.mb, DoserTuning.SLICK_DOSE_MB));
                t.mb -= DoserTuning.SLICK_DOSE_MB;
                Feedback.LOGGER.info("[slick] {} doused, {} mB left", body.getName().getString(), t.mb);
            }
        }
        var wet = new DustParticleOptions(colour(t), 1.3f);
        for (Patch c : t.patches)
            if (c.lit > 0)
                t.level.sendParticles(ParticleTypes.FLAME, c.at.x, c.at.y + 0.1, c.at.z, 6, 0.35, 0.05, 0.35, 0.02);
            else
                t.level.sendParticles(wet, c.at.x, c.at.y + 0.05, c.at.z, 4, 0.35, 0.01, 0.35, 0.0);
    }

    private static Vector3f colour(Trail t) {
        int rgb = t.oil ? OIL : PotionSpray.colour(t.fluid);
        return new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
    }

    private static final int OIL = 0x2A2018;

    /** The patch {@code e}'s feet are in, or null. */
    private static Patch under(Trail t, Entity e) {
        double r = DoserTuning.SLICK_WIDE + e.getBbWidth() / 2;
        for (Patch c : t.patches) {
            double dx = e.getX() - c.at.x, dz = e.getZ() - c.at.z;
            if (Math.abs(e.getY() - c.at.y) < 0.5 && dx * dx + dz * dz <= r * r)
                return c;
        }
        return null;
    }

    private static void light(Trail t, Patch c, long now) {
        c.lit = now + DoserTuning.SLICK_BURN;
        CastFx.sound(t.level, c.at, SoundEvents.FIRECHARGE_USE, 0.5f, 1f);
    }

    /** A fire beside a patch lights it, and a burning patch lights the ones it touches. */
    private static void spread(Trail t, long now) {
        List<Patch> burning = new ArrayList<>();
        for (Patch c : t.patches)
            if (c.lit > 0 || t.level.getBlockState(BlockPos.containing(c.at.x, c.at.y + 0.1, c.at.z)).is(BlockTags.FIRE))
                burning.add(c);
        double near = 2 * DoserTuning.SLICK_WIDE;
        for (Patch b : burning)
            for (Patch c : t.patches)
                if (c.lit == 0 && c.at.distanceToSqr(b.at) <= near * near)
                    light(t, c, now);
    }

    /** {@code body} loses its footing if it was on the move, and goes on the way it went. Only one the fighter may act against. */
    private static void slip(ServerPlayer p, Trail t, LivingEntity body, long now) {
        if (p == null || Allies.of(p, body) || body instanceof Player other && !p.canHarmPlayer(other) || !body.onGround() || Unmoved.on(body)
                || now < t.slipped.getOrDefault(body.getId(), 0L))
            return;
        Vec3 v = body.getKnownMovement();
        double speed = v.horizontalDistance();
        if (speed < DoserTuning.SLIP_SPEED)
            return;
        t.slipped.put(body.getId(), now + DoserTuning.SLIP_AGAIN);
        Casts.stagger(p, body, new Work(DoserTuning.SLIP_WORK));
        Casts.fling(body, v.x / speed * DoserTuning.SLIP_PUSH, 0.1, v.z / speed * DoserTuning.SLIP_PUSH);
        StateMoves.land(p, SkillKey.SLICK, body);
        CastFx.sound(t.level, body.position(), SoundEvents.SLIME_BLOCK_FALL, 0.8f, 0.8f);
        Feedback.LOGGER.info("[slick] {} slips at {}", body.getName().getString(), speed);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        TRAILS.clear();
    }
}
