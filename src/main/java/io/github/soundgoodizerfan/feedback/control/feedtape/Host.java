// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.List;

/**
 * What the Feedtape runtime asks of the block (or robot, or suit) running it: its clock, its devices, its own body.
 * The runtime knows nothing of the world; everything it touches goes through here, on the server thread, inside the
 * host's own tick.
 */
public interface Host {

    /** The host's clock in ticks: it stands still while the host is unpowered, so a {@code sleep} does too. */
    long now();

    /** A number in [0, 1). */
    double random();

    /**
     * A measured figure as text, no finer than {@code resolution} (the instrument's step; spec §11, through
     * {@code Instruments.format}), with its unit.
     */
    String format(double value, Dim dim, double resolution);

    /** The device this host's link of that name reaches, or null if no link has the name. */
    Values.Device link(String name);

    /** The devices this host's links reach whose channels match the filter's fields ({@code find{}}). */
    List<Values.Device> find(Values.Table filter);

    /**
     * Calls {@code method} on a device ({@code heater.temperature()}, {@code damper.on()}). Answers through
     * {@code out}; a lost device answers none. A method the device does not have throws a {@link Fault}.
     */
    void call(Values.Device device, String method, Args args, Out out);

    /** Calls {@code method} on {@code self}: the host's body channels or its own figures. */
    void self(String method, Args args, Out out);

    /**
     * {@code page(text)}: sends a line to the wrist of whoever wears the exo bracer paired with a linked Data Port. Whether it went; a host
     * with no links never sends.
     */
    default boolean page(String text) {
        return false;
    }

    /**
     * Starts history for a reading at a call site ({@code avg(sensor.temperature(), 10s)}): the host feeds
     * {@link Runtime#sample} from then on at the instrument's publish rate. Returns that rate in ticks, or -1 if the
     * device is lost now.
     */
    int history(int site, Values.Device device, String method);

    /** Arguments of a host call, read off the interpreter's stack. */
    interface Args {
        int count();

        double num(int i);

        Object tag(int i);

        double res(int i);
    }

    /** Where a host call puts its answer: a number with its dimension and resolution, or any other value. */
    interface Out {
        void number(double value, Dim dim, double resolution);

        void value(Object value);
    }

    /** A run-time error: a lang key tail under {@link Diag#PREFIX} and its argument. {@code fatal} stops the whole program. */
    final class Fault extends RuntimeException {
        public final String key, arg;
        public final boolean fatal;

        public Fault(String key, Object arg) {
            this(key, arg, false);
        }

        public Fault(String key, Object arg, boolean fatal) {
            super(key, null, false, false);
            this.key = key;
            this.arg = arg == null ? "" : arg.toString();
            this.fatal = fatal;
        }
    }
}
