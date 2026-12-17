// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.control.data.Signals;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.vehicle.FlightSensorItem;

/** What a Computer reads off the sensors linked to it, with no program running: the figures of every attached sensor and the Flight Sensors it reaches. Only a powered Computer reads. */
final class ComputerSensors {

    private ComputerSensors() {
    }

    /** The Flight Sensors the Computer reaches, whether mounted on it or connected by a data connector or link. */
    static List<DataNodeRef> flightSensors(ComputerBlockEntity host) {
        if (host.getLevel() == null || !host.powered())
            return List.of();
        List<DataNodeRef> out = new ArrayList<>();
        for (var hit : host.core().bindings())
            if (hit.node() instanceof Mount mount
                    && mount.instrument() instanceof FlightSensorItem)
                out.add(hit.ref());
        out.sort(Comparator.naturalOrder());
        return out;
    }

    /** Reads every sensor linked to this Computer, as the program's reads would (wire, noise); only a powered Computer reads. */
    static List<ComputerBlockEntity.Attached> attached(ComputerBlockEntity host) {
        if (host.getLevel() == null || !host.powered())
            return List.of();
        List<ComputerBlockEntity.Attached> out = new ArrayList<>();
        for (var hit : host.core().bindings()) {
            if (out.size() >= ControlTuning.ATTACHED_MAX)
                break;
            for (var signal : hit.spec().reads()) {
                var q = Signals.quantity(signal);
                if (q == null)
                    continue;
                int channel = hit.node() instanceof ChannelSource source ? source.defaultChannel() : 0;
                float value = host.core().readOne(hit.node(), signal, channel);
                if (!Float.isNaN(value))
                    out.add(new ComputerBlockEntity.Attached(hit.ref(), q, channel, value));
            }
        }
        out.sort(Comparator.comparing(ComputerBlockEntity.Attached::ref));
        return out;
    }
}
