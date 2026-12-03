// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

import net.minecraft.world.level.Level;

/**
 * What the figure panel's numbers take from a running client: the level the table is open in and the player's number formats.
 * {@link PanelAudit} puts a headless one in its place, so a server auditing the panel never loads a client type.
 */
interface BenchHost {

    Level level();

    /** A figure as the player's instruments read it. */
    String figure(float value);

    /** A plain number, one decimal at most. */
    String number(float value);

    /** Alone in its class so that nothing client-side loads until it is asked for. */
    final class Holder {
        static BenchHost host;

        private Holder() {
        }
    }

    static BenchHost get() {
        if (Holder.host == null)
            Holder.host = new Client();
        return Holder.host;
    }

    final class Client implements BenchHost {
        @Override
        public Level level() {
            return net.minecraft.client.Minecraft.getInstance().level;
        }

        @Override
        public String figure(float value) {
            return Readout.figure(Quantity.FIGURE, value);
        }

        @Override
        public String number(float value) {
            return Readout.number(value);
        }
    }
}
