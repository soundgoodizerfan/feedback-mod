// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import java.util.List;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.space.EndRoute;
import io.github.soundgoodizerfan.feedback.space.SpaceTravel;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3d;

/**
 * The bearing sensor (docs/specs/feedback_space_spec.md 4.5): mounted on a casing or a controller aboard a craft, it reads how far
 * off the End its front points and how far away it is, and feeds a Controller's Input card. The gas giant in the sky marks the way by
 * eye; this makes it reliable. Its front is the way the player faced when mounting it; sneaking with an empty hand steps the reading
 * (yaw, pitch, distance).
 */
public class BearingSensorItem extends MountedInstrumentItem {

    public enum Mode implements StringRepresentable {
        YAW("yaw", Quantity.ATTITUDE),
        PITCH("pitch", Quantity.ATTITUDE),
        DISTANCE("distance", Quantity.POSITION);

        private final String key;
        private final Quantity quantity;

        Mode(String key, Quantity quantity) {
            this.key = key;
            this.quantity = quantity;
        }

        @Override
        public String getSerializedName() {
            return key;
        }

        public Quantity quantity() {
            return quantity;
        }
    }

    public BearingSensorItem(Properties properties) {
        super(properties);
    }

    public static Mode mode(ItemStack stack) {
        return Mode.values()[Math.floorMod(stack.getOrDefault(FDataComponents.INSTRUMENT_MODE.get(), 0), Mode.values().length)];
    }

    private static double heading(Vector3d v) {
        return Math.toDegrees(Math.atan2(-v.x, v.z));
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.ATTITUDE || quantity == Quantity.POSITION;
    }

    @Override
    public float resolution(Quantity quantity) {
        return quantity == Quantity.POSITION ? VehicleTuning.FLIGHT_POSITION_RESOLUTION : VehicleTuning.FLIGHT_ATTITUDE_RESOLUTION;
    }

    @Override
    public boolean worldReader() {
        return true;
    }

    @Override
    public List<Quantity> offers(Mount mount) {
        return List.of(mode(mount.stack()).quantity());
    }

    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        if (!mount.level().dimension().equals(SpaceTravel.GAP))
            return 0f;
        Direction facing = mount.front();
        Vector3d front = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 at = Vec3.atCenterOf(mount.pos());
        if (SableCompanion.INSTANCE.getContaining(mount.level(), mount.pos()) instanceof ServerSubLevel body) {
            at = body.logicalPose().transformPosition(at);
            body.logicalPose().transformNormal(front);
        }
        Vector3d want = EndRoute.planet().sub(at.x, at.y, at.z);
        double distance = want.length();
        if (distance < 1e-6)
            return 0f;
        return switch (mode(mount.stack())) {
            case DISTANCE -> (float) distance;
            case PITCH -> (float) Math.toDegrees(Math.asin(Math.clamp(want.y / distance, -1, 1))
                    - Math.asin(Math.clamp(front.y, -1, 1)));
            // The turn to the right is the heading dropping: heading is measured clockwise from above, so a larger heading is to the right.
            case YAW -> {
                if (front.x * front.x + front.z * front.z < 1e-6)
                    yield 0f;
                double d = heading(want) - heading(front);
                yield (float) (d - 360 * Math.floor((d + 180) / 360));
            }
        };
    }

    @Override
    public Component figure(Mount mount, Quantity quantity, float shown) {
        return Component.translatable("feedback.bearing_sensor.reading." + mode(mount.stack()).getSerializedName(),
                Instruments.format(shown, mount.self().resolution(quantity)));
    }

    @Override
    public boolean cycleMode(Mount mount, Player player) {
        Mode next = Mode.values()[(mode(mount.stack()).ordinal() + 1) % Mode.values().length];
        mount.stack().set(FDataComponents.INSTRUMENT_MODE.get(), next.ordinal());
        AimPayloads.modes(player, mount.stack().getHoverName(),
                AimPayloads.keys("feedback.bearing_sensor.", "yaw", "pitch", "distance"), next.ordinal(), Component.empty());
        return true;
    }
}
