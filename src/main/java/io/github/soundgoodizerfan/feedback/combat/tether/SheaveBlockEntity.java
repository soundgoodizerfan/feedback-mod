// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A sheave with a rope laid over it, both ends hanging free: a counterweight hoist. The rope's two legs hang straight down either side of
 * the wheel; {@code drop} is the length of leg A, so leg B is {@code rope - drop}. Players who take hold of a leg's free end are its mass
 * ({@link BodyMass}); the heavier side descends and lifts the lighter one, unless the difference is within the wheel's friction
 * ({@link ModularTuning#HOIST_FRICTION_MU}). The rope carries {@code 2 m1 m2 / (m1 + m2)} (the tension of an ideal pulley) and strains and
 * parts over its rating like a fixed line; the sheave itself is a fixed point and holds anything. A leg stops where its end meets a solid
 * block. No tick of its own runs without a rope.
 */
public class SheaveBlockEntity extends BlockEntity {

    /** Half the distance between the legs, in blocks. */
    public static final double LEG_OFFSET = 0.3;

    private float rope;
    private float drop;
    private float strain;
    private ResourceLocation line = Feedback.id("wool");
    /** Who is holding which leg (0 = A, 1 = B). Not saved. */
    private final Map<UUID, Integer> holders = new HashMap<>();
    private final Map<UUID, Long> dropped = new HashMap<>();

    public SheaveBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SHEAVE.get(), pos, state);
    }

    public float rope() {
        return rope;
    }

    public float drop() {
        return drop;
    }

    public ResourceLocation line() {
        return line;
    }

    /** The free end of leg {@code leg} (0 = A, 1 = B). */
    public Vec3 end(int leg) {
        double x = worldPosition.getX() + 0.5 + (leg == 0 ? -LEG_OFFSET : LEG_OFFSET);
        double y = worldPosition.getY() + 0.5 - (leg == 0 ? drop : rope - drop);
        return new Vec3(x, y, worldPosition.getZ() + 0.5);
    }

    /** Lays {@code length} blocks of {@code material} over the wheel, hanging evenly. */
    public void lay(float length, ResourceLocation material) {
        rope = length;
        drop = length / 2f;
        strain = 0f;
        line = material;
        holders.clear();
        changed();
    }

    /** Takes the rope off the wheel. */
    public void cut() {
        rope = 0f;
        drop = 0f;
        strain = 0f;
        holders.clear();
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SheaveBlockEntity sheave) {
        if (sheave.rope > 0f && level instanceof ServerLevel server)
            sheave.run(server);
    }

    private void run(ServerLevel level) {
        double reach = ModularTuning.HOIST_REACH;
        AABB box = new AABB(worldPosition).inflate(reach + 1).expandTowards(0, -rope, 0);
        float[] mass = new float[2];
        holders.keySet().forEach(id -> {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer q && q.isShiftKeyDown())
                dropped.put(id, level.getGameTime());
        });
        holders.keySet().removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !p.isAlive() || p.isShiftKeyDown()
                || p.getAbilities().flying || p.isPassenger() || p.isFallFlying()
                || p.position().add(0, p.getBbHeight() * 0.6, 0).distanceTo(end(holders.get(id))) > reach * 1.5);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (holders.containsKey(p.getUUID()) || p.onGround() || p.isShiftKeyDown() || p.isSpectator() || p.isPassenger()
                    || level.getGameTime() - dropped.getOrDefault(p.getUUID(), -1000L) < ModularTuning.FIXED_LINE_REGRAB_TICKS)
                continue;
            Vec3 body = p.position().add(0, p.getBbHeight() * 0.6, 0);
            for (int leg = 0; leg < 2; leg++)
                if (body.distanceTo(end(leg)) <= reach) {
                    holders.put(p.getUUID(), leg);
                    Feedback.LOGGER.debug("Hoist {}: {} took leg {} (mass {})", worldPosition, p.getName().getString(), leg, BodyMass.of(p));
                    level.playSound(null, p.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.8f, 1.1f);
                    break;
                }
        }
        for (Map.Entry<UUID, Integer> e : holders.entrySet())
            if (level.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)
                mass[e.getValue()] += BodyMass.of(p);

        float diff = mass[0] - mass[1];
        float total = mass[0] + mass[1];
        float step = 0f;
        if (total > 0f && Math.abs(diff) > ModularTuning.HOIST_FRICTION_MU)
            step = Math.signum(diff) * Math.min(1f, (Math.abs(diff) - ModularTuning.HOIST_FRICTION_MU) / total) * ModularTuning.HOIST_SPEED;
        float before = drop;
        float next = Math.max(0f, Math.min(rope, drop + step));
        // The descending end stops where it would meet a solid block.
        int down = step > 0f ? 0 : 1;
        float wanted = down == 0 ? next : rope - next;
        Vec3 foot = new Vec3(worldPosition.getX() + 0.5 + (down == 0 ? -LEG_OFFSET : LEG_OFFSET), worldPosition.getY() + 0.5 - wanted - 1.8,
                worldPosition.getZ() + 0.5);
        if (step != 0f && !level.getBlockState(BlockPos.containing(foot)).getCollisionShape(level, BlockPos.containing(foot)).isEmpty())
            next = before;
        drop = next;
        for (Map.Entry<UUID, Integer> e : holders.entrySet())
            if (level.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) {
                Vec3 body = p.position().add(0, p.getBbHeight() * 0.6, 0);
                double vy = (drop - before) * (e.getValue() == 0 ? -1 : 1);
                p.setDeltaMovement(end(e.getValue()).subtract(body).scale(0.5).add(0, vy, 0));
                p.fallDistance = 0f;
                p.hurtMarked = true;
            }
        if (drop != before) {
            changed();
            Feedback.LOGGER.debug("Hoist {}: legs {}/{} masses {}/{} step {}", worldPosition, drop, rope - drop, mass[0], mass[1], step);
        }
        if (total <= 0f)
            return;
        // An ideal pulley's rope carries 2 m1 m2 / (m1 + m2); one side alone is a free fall, not a load on the rope.
        float tension = mass[0] > 0f && mass[1] > 0f ? 2f * mass[0] * mass[1] / total : Math.max(mass[0], mass[1]);
        float rating = GrappleHook.lineRating(line, level.isRainingAt(worldPosition.above()));
        if (tension > rating) {
            strain += (tension / rating - 1f) * ModularTuning.GRAPPLE_STRAIN_PER_TICK;
            if (strain >= 1f) {
                level.playSound(null, worldPosition, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 1f, 1f);
                cut();
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("rope", rope);
        tag.putFloat("drop", drop);
        tag.putFloat("strain", strain);
        tag.putString("line", line.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rope = tag.getFloat("rope");
        drop = tag.getFloat("drop");
        strain = tag.getFloat("strain");
        if (tag.contains("line"))
            line = ResourceLocation.parse(tag.getString("line"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The legs hang below the wheel, so the box the renderer is culled by reaches down the rope. */
    public AABB legBounds() {
        return new AABB(worldPosition).inflate(1).expandTowards(0, -Math.max(rope, 1f), 0);
    }
}
