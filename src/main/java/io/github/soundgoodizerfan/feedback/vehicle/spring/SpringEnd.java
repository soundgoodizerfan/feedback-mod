// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintHandle;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.bearing.Joint;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One end of a suspension spring, wherever it sits: a Spring Mount block, or one voxel of a micro cell. Ends know each
 * other by an id of their own, not a position, so a spring survives either end being carried into a body, turned or put
 * back. The end clicked first (the owner) holds the spring.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SpringEnd {

    /** What carries the end: where it is, where the spring meets it, and how it saves. */
    public interface Host {
        Level level();

        /** The block the end is in; a body is looked up by it. */
        BlockPos pos();

        /** Where the spring ends, in the host block's own space. */
        Vector3d anchor();

        boolean removed();

        /** The end changed: save it and tell the clients. */
        void sync();
    }

    /** Loaded ends by id, per side; refreshed every tick, so a moved end is found where it is now. */
    private static final Map<UUID, SpringEnd> SERVER = new ConcurrentHashMap<>(), CLIENT = new ConcurrentHashMap<>();

    private final Host host;
    private UUID id = UUID.randomUUID();
    /** The other end, on the owner; the owner, on the other end; null when free. */
    @Nullable
    private UUID partner;
    /** The fitted spring; empty on a free end and on the far end. */
    private ItemStack spring = ItemStack.EMPTY;
    private double rest, fitted;
    /** The owner's live hold between the two ends, and the bodies it was made between; made again when either changes. */
    @Nullable
    private GenericConstraintHandle hold;
    @Nullable
    private UUID holdA, holdB;
    @Nullable
    private Runnable onUnload;

    public SpringEnd(Host host) {
        this.host = host;
    }

    public Host host() {
        return host;
    }

    public boolean free() {
        return partner == null;
    }

    public ItemStack spring() {
        return spring;
    }

    /** The other end, if it is loaded and still names this one. */
    @Nullable
    public SpringEnd other() {
        if (partner == null || host.level() == null)
            return null;
        SpringEnd o = (host.level().isClientSide ? CLIENT : SERVER).get(partner);
        return o != null && !o.host.removed() && o.host.level() == host.level() && id.equals(o.partner) ? o : null;
    }

    /** The anchor where it is in the world now. */
    private Vector3d worldAnchor(@Nullable ServerSubLevel body) {
        return body == null ? host.anchor() : body.logicalPose().transformPosition(host.anchor());
    }

    /** The anchor where it is on the owner's side: through the body it is in, if any. */
    public Vector3d worldAnchor(ServerLevel level) {
        return worldAnchor(Joint.parentOf(level, host.pos()));
    }

    private record Metal(float modulus, float loss, float yield, int ductility) {
    }

    /** The metal {@code stack} is a coil spring of, if its file has the figures a spring needs; else null. */
    @Nullable
    public static ResourceLocation metalOf(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!key.getPath().endsWith("_coil_spring"))
            return null;
        ResourceLocation metal = ResourceLocation.fromNamespaceAndPath(key.getNamespace(),
                key.getPath().substring(0, key.getPath().length() - "_coil_spring".length()));
        return figures(metal) == null ? null : metal;
    }

    @Nullable
    private static Metal figures(@Nullable ResourceLocation metal) {
        var material = metal == null ? null : MaterialTable.get().materials().get(metal);
        if (material == null)
            return null;
        var m = material.mechanical();
        if (m.elasticModulus().isEmpty() || m.yieldStrength().isEmpty())
            return null;
        return new Metal(m.elasticModulus().get(), m.lossFactor().orElse(0.1f), m.yieldStrength().get().value(), m.ductility().orElse(0));
    }

    /** Hangs {@code coil} between this end and {@code far}, at rest at the length it spans now. */
    public void fit(SpringEnd far, ItemStack coil, double length) {
        partner = far.id;
        far.partner = id;
        spring = coil.copyWithCount(1);
        rest = fitted = length;
        SERVER.put(id, this);
        SERVER.put(far.id, far);
        host.sync();
        far.host.sync();
    }

    /** Takes the spring off from either end and returns it (empty if none could be reached). */
    public ItemStack unfit() {
        SpringEnd o = other();
        SpringEnd owner = spring.isEmpty() ? o : this;
        if (owner == null) {
            partner = null;
            host.sync();
            return ItemStack.EMPTY;
        }
        SpringEnd far = owner == this ? o : this;
        ItemStack out = owner.spring;
        owner.clear();
        if (far != null)
            far.clear();
        return out;
    }

    private void clear() {
        partner = null;
        spring = ItemStack.EMPTY;
        release();
        host.sync();
    }

    /** Each tick of the host: remember where this end is, and the owner pays out what an overload did. */
    public void tick() {
        Level level = host.level();
        (level.isClientSide ? CLIENT : SERVER).put(id, this);
        if (!level.isClientSide)
            settle((ServerLevel) level);
    }

    /** Pays out what an overload did: a ductile metal takes a set until it has taken all it can, a brittle one breaks. */
    private void settle(ServerLevel level) {
        SpringEnd far = spring.isEmpty() ? null : other();
        Metal metal = far == null ? null : figures(metalOf(spring));
        if (metal == null)
            return;
        double length = worldAnchor(level).distance(far.worldAnchor(level));
        double now = SpringRules.setRest(rest, length, SpringRules.travel(metal.yield, metal.modulus, metal.ductility));
        if (now == rest)
            return;
        if (SpringRules.brittle(metal.ductility) || Math.abs(now - fitted) > fitted * SpringRules.SET_PER_DUCTILITY * metal.ductility) {
            ResourceLocation key = metalOf(spring);
            var scrap = BuiltInRegistries.ITEM.getOptional(key.withSuffix("_scrap"));
            scrap.ifPresent(item -> Block.popResource(level, host.pos(), new ItemStack(item)));
            level.playSound(null, host.pos(), SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
            unfit();
            return;
        }
        rest = now;
        host.sync();
    }

    @SubscribeEvent
    public static void onPhysicsTick(ForgeSablePrePhysicsTickEvent event) {
        ServerLevel level = event.getPhysicsSystem().getLevel();
        for (SpringEnd end : SERVER.values())
            if (end.host.level() == level && !end.host.removed() && !end.spring.isEmpty())
                end.drive(event.getPhysicsSystem());
    }

    /**
     * Keeps a six-axis hold between the two ends, each axis a sprung motor the solver works out implicitly: along the
     * coil toward its rest length, softer sideways and against bending. All axes give, so a hinged arm still swings.
     */
    private void drive(SubLevelPhysicsSystem physics) {
        ServerLevel level = physics.getLevel();
        SpringEnd far = other();
        Metal metal = far == null ? null : figures(metalOf(spring));
        if (metal == null || !level.isLoaded(host.pos()) || !level.isLoaded(far.host.pos())) {
            release();
            return;
        }
        ServerSubLevel a = Joint.parentOf(level, host.pos()), b = Joint.parentOf(level, far.host.pos());
        if (a == b || a != null && a.isRemoved() || b != null && b.isRemoved()) {
            release();
            return;
        }
        // The world, if it is one end, goes first.
        SpringEnd first = this, second = far;
        if (b == null) {
            first = far;
            second = this;
            b = a;
            a = null;
        }
        UUID idA = a == null ? null : a.getUniqueId(), idB = b.getUniqueId();
        if (hold == null || !hold.isValid() || !Objects.equals(idA, holdA) || !idB.equals(holdB)) {
            release();
            Vector3d along = second.worldAnchor(b).sub(first.worldAnchor(a));
            if (along.lengthSquared() < 1e-6)
                return;
            // The frame whose x runs along the coil as it stands now, said in each end's own space.
            // shortcut: a reload takes the pose it finds as straight; save the two frames if a bent spring creeps.
            Quaterniond line = new Quaterniond().rotationTo(new Vector3d(1, 0, 0), along.normalize());
            Quaterniond qa = a == null ? new Quaterniond() : new Quaterniond(a.logicalPose().orientation()).conjugate();
            Quaterniond qb = new Quaterniond(b.logicalPose().orientation()).conjugate();
            var pipeline = physics.getPipeline();
            hold = (GenericConstraintHandle) pipeline.addConstraint(a, b, new GenericConstraintConfiguration(first.host.anchor(), second.host.anchor(),
                    qa.mul(line, new Quaterniond()), qb.mul(line, new Quaterniond()), EnumSet.noneOf(ConstraintJointAxis.class)));
            holdA = idA;
            holdB = idB;
            if (a != null)
                pipeline.wakeUp(a);
            pipeline.wakeUp(b);
        }
        double mb = b.getMassTracker().getMass(), ma = a == null ? 0 : a.getMassTracker().getMass();
        double mass = ma <= 0 ? mb : ma * mb / (ma + mb);
        double k = SpringRules.stiffness(metal.modulus);
        for (ConstraintJointAxis axis : ConstraintJointAxis.values()) {
            boolean coil = axis == ConstraintJointAxis.LINEAR_X;
            boolean linear = coil || axis == ConstraintJointAxis.LINEAR_Y || axis == ConstraintJointAxis.LINEAR_Z;
            double stiff = k * (coil ? 1 : linear ? SpringRules.SIDEWAYS_SHARE : SpringRules.BEND_SHARE);
            double damp = 2 * (coil ? metal.loss : Math.max(metal.loss, 0.5f)) * Math.sqrt(stiff * mass);
            hold.setMotor(axis, coil ? rest : 0, stiff, damp, false, 0);
        }
    }

    private void release() {
        if (hold != null && hold.isValid())
            hold.remove();
        hold = null;
    }

    /** The host went from the world (unloaded or broken): forget it here and let the hold go. */
    public void unload() {
        (host.level() != null && host.level().isClientSide ? CLIENT : SERVER).remove(id, this);
        release();
        if (onUnload != null) {
            onUnload.run();
            onUnload = null;
        }
    }

    /** Something the host world must undo when this end goes (a drive shaft's rotation link); run once, by {@link #unload}. */
    public void onUnload(@Nullable Runnable undo) {
        onUnload = undo;
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putUUID("Id", id);
        if (partner != null)
            tag.putUUID("Partner", partner);
        if (!spring.isEmpty())
            tag.put("Spring", spring.save(registries));
        tag.putDouble("Rest", rest);
        tag.putDouble("Fitted", fitted);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.hasUUID("Id"))
            id = tag.getUUID("Id");
        partner = tag.hasUUID("Partner") ? tag.getUUID("Partner") : null;
        spring = ItemStack.parseOptional(registries, tag.getCompound("Spring"));
        rest = tag.getDouble("Rest");
        fitted = tag.getDouble("Fitted");
    }
}
