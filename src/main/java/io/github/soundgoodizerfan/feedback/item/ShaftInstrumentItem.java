// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

/**
 * An instrument put to anything on a shaft: a tachometer (fly-ball or strobe) reads how fast it turns, a torque arm what its network
 * is carrying. Reading only: neither takes anything from the shaft.
 */
public class ShaftInstrumentItem extends MountedInstrumentItem {

    private final Quantity quantity;
    private final float resolution;

    public ShaftInstrumentItem(Properties properties, Quantity quantity, float resolution) {
        super(properties);
        this.quantity = quantity;
        this.resolution = resolution;
    }

    @Override
    public boolean canRead(Quantity asked) {
        return asked == quantity;
    }

    @Override
    public float resolution(Quantity asked) {
        return resolution;
    }

    @Override
    protected boolean claims(Mount mount) {
        return port(mount) != null;
    }

    @Override
    public boolean reads(Mount mount, Quantity asked) {
        return claims(mount);
    }

    @Override
    public float truth(Mount mount, Quantity asked, int channel) {
        var port = port(mount);
        if (port == null)
            return Float.NaN;
        return asked == Quantity.SPEED ? Math.abs(port.getRpm().value()) : port.getNetworkLoadSu().value();
    }

    @org.jetbrains.annotations.Nullable
    private static io.github.soundgoodizerfan.feedback.core.rotation.RotationPort port(Mount mount) {
        var holder = mount.find(io.github.soundgoodizerfan.feedback.core.rotation.RotationHolder.class);
        return holder == null ? null : holder.rotationPort(io.github.soundgoodizerfan.feedback.core.rotation.PortAddress.WHOLE);
    }
}
