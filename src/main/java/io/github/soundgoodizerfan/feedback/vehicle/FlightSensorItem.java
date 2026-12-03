// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import java.util.ArrayList;
import java.util.List;

import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.net.AimPayloads;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramOpenPayload;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import org.joml.Vector3d;

/**
 * The flight sensor (vehicles spec, instruments): mounted on a casing or a controller aboard a vehicle, it reads its height, its
 * speed through the air or its tilt and feeds a Controller's Input card, so an autopilot is only cards. Its front is the way the
 * player faced when mounting it, which pitch, roll and heading are measured about. Sneaking with an empty hand steps the reading it
 * sends; an empty hand on a casing opens the Contraption Diagram of the body it sits on.
 */
public class FlightSensorItem extends MountedInstrumentItem {

    public enum Mode implements StringRepresentable {
        ALTITUDE("altitude", Quantity.ALTITUDE), AIRSPEED("airspeed", Quantity.AIRSPEED),
        PITCH("pitch", Quantity.ATTITUDE), ROLL("roll", Quantity.ATTITUDE),
        VERTICAL_SPEED("vertical_speed", Quantity.VERTICAL_SPEED), AIR_DENSITY("air_density", Quantity.AIR_DENSITY),
        HEADING("heading", Quantity.ATTITUDE),
        EAST("east", Quantity.POSITION), SOUTH("south", Quantity.POSITION);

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

    public FlightSensorItem(Properties properties) {
        super(properties);
    }

    public static Mode mode(ItemStack stack) {
        return Mode.values()[Math.floorMod(stack.getOrDefault(FDataComponents.INSTRUMENT_MODE.get(), 0), Mode.values().length)];
    }

    @Override
    public boolean canRead(Quantity quantity) {
        for (Mode mode : Mode.values())
            if (mode.quantity() == quantity)
                return true;
        return false;
    }

    @Override
    public float resolution(Quantity quantity) {
        return switch (quantity) {
            case ALTITUDE -> VehicleTuning.FLIGHT_ALTITUDE_RESOLUTION;
            case AIRSPEED -> VehicleTuning.FLIGHT_AIRSPEED_RESOLUTION;
            case VERTICAL_SPEED -> VehicleTuning.FLIGHT_CLIMB_RESOLUTION;
            case AIR_DENSITY -> VehicleTuning.FLIGHT_DENSITY_RESOLUTION;
            case POSITION -> VehicleTuning.FLIGHT_POSITION_RESOLUTION;
            case FORCE -> VehicleTuning.FLIGHT_FORCE_RESOLUTION;
            default -> VehicleTuning.FLIGHT_ATTITUDE_RESOLUTION;
        };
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
        return truth(mount, mode(mount.stack()));
    }

    private static float truth(Mount mount, Mode mode) {
        var level = mount.level();
        Direction facing = mount.front();
        Vector3d front = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vector3d up = new Vector3d(0, 1, 0);
        Vec3 at = Vec3.atCenterOf(mount.pos());
        Vector3d velocity = new Vector3d();
        if (SableCompanion.INSTANCE.getContaining(level, mount.pos()) instanceof ServerSubLevel body) {
            at = body.logicalPose().transformPosition(at);
            body.logicalPose().transformNormal(front);
            body.logicalPose().transformNormal(up);
            if (mode == Mode.AIRSPEED || mode == Mode.VERTICAL_SPEED)
                RigidBodyHandle.of(body).getLinearVelocity(velocity);
        }
        return switch (mode) {
            case ALTITUDE -> (float) (at.y - level.getMinBuildHeight());
            case AIRSPEED -> (float) velocity.length();
            case VERTICAL_SPEED -> (float) velocity.y;
            case AIR_DENSITY -> AirDensityTable.at(level, at.y);
            case PITCH -> (float) Math.toDegrees(Math.asin(Math.clamp(front.y, -1, 1)));
            case HEADING -> {
                if (front.x * front.x + front.z * front.z < 1e-6)
                    yield 0f;
                float deg = (float) Math.toDegrees(Math.atan2(-front.x, front.z));
                yield deg < 0f ? deg + 360f : deg;
            }
            case EAST -> (float) at.x;
            case SOUTH -> (float) at.z;
            // Roll: how far the sensor's up has tipped sideways of the vertical plane through its front.
            case ROLL -> {
                Vector3d side = front.cross(new Vector3d(0, 1, 0), new Vector3d());
                yield side.lengthSquared() < 1e-6 ? 0f : (float) Math.toDegrees(Math.asin(Math.clamp(up.dot(side.normalize()), -1, 1)));
            }
        };
    }

    @Override
    public Component figure(Mount mount, Quantity quantity, float shown) {
        return Component.translatable("feedback.flight_sensor.reading." + mode(mount.stack()).getSerializedName(),
                Instruments.format(shown, mount.self().resolution(quantity)));
    }

    /** Every reading at once, labelled and quantised, whatever the mode: the Contraption Diagram's panel. */
    public static List<Component> readings(Mount mount) {
        List<Component> out = new ArrayList<>();
        for (Mode m : Mode.values())
            out.add(Component.translatable("feedback.flight_sensor.reading." + m.getSerializedName(),
                    Instruments.format(truth(mount, m), mount.self().resolution(m.quantity()))));
        return out;
    }

    @Override
    public boolean cycleMode(Mount mount, Player player) {
        Mode next = Mode.values()[(mode(mount.stack()).ordinal() + 1) % Mode.values().length];
        mount.stack().set(FDataComponents.INSTRUMENT_MODE.get(), next.ordinal());
        AimPayloads.modes(player, mount.stack().getHoverName(),
                AimPayloads.keys("feedback.flight_sensor.", java.util.Arrays.stream(Mode.values()).map(Mode::getSerializedName).toArray(String[]::new)),
                next.ordinal(), Component.empty());
        return true;
    }

    @Override
    public boolean opens(Mount mount, Player player) {
        if (!(player instanceof ServerPlayer sp))
            return false;
        PacketDistributor.sendToPlayer(sp, new DiagramOpenPayload(mount.pos()));
        return true;
    }
}
