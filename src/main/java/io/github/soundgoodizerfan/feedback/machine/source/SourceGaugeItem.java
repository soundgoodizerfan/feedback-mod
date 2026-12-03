// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.source;

import io.github.soundgoodizerfan.feedback.compat.ars.SourceAccess;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.MountedInstrumentItem;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;


/**
 * The Source Gauge: a source gem probe reading how full the Source store it is on or against is (Ars Nouveau present; nothing
 * without). Channel 0 is the fill in eighths, channel 1 its trend (1 filling, 0 draining, a half steady).
 */
public class SourceGaugeItem extends MountedInstrumentItem {

    public SourceGaugeItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return false;
    }

    @Override
    public float resolution(Quantity quantity) {
        return 1f;
    }

    @Override
    public boolean channelled() {
        return true;
    }

    private static final int STEPS = 8;
    private static final int SAMPLE_TICKS = 10;

    @Override
    public int samplePeriod() {
        return SAMPLE_TICKS;
    }

    @Override
    public void sample(Mount mount) {
        Object store = store(mount);
        Trend last = mount.memory(Trend.class);
        if (store == null) {
            mount.remember(null);
            return;
        }
        int held = SourceAccess.stored(store);
        mount.remember(new Trend(held, last == null || held == last.held ? 0.5f : held > last.held ? 1f : 0f));
    }

    @Override
    public float channel(Mount mount, int channel) {
        if (channel == 1) {
            Trend trend = mount.memory(Trend.class);
            return trend == null ? 0.5f : trend.way;
        }
        Object store = channel <= 0 ? store(mount) : null;
        if (store == null)
            return 0f;
        int cap = SourceAccess.capacity(store);
        return cap <= 0 ? 0f : Math.round(Math.min(1f, (float) SourceAccess.stored(store) / cap) * STEPS) / (float) STEPS;
    }

    @Override
    protected boolean claims(Mount mount) {
        return SourceAccess.at(mount.level(), mount.subject(), mount.face()) != null;
    }

    private static Object store(Mount mount) {
        Object own = SourceAccess.at(mount.level(), mount.subject(), mount.face());
        return own != null ? own : SourceAccess.around(mount.level(), mount.subject());
    }

    private record Trend(int held, float way) {
    }
}
