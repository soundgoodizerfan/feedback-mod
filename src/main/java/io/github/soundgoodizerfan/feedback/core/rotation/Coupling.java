// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;

/**
 * What a belt, a splitter's output, a motor or an adapter does to the run it drives: a source with a torque, a target speed and the ratio of
 * the member it turns the run through, all in the run's own frame.
 *
 * <h2>One kind of outside source</h2>
 * A network treats a coupling exactly as it treats a source block: it asks for {@code target}, supplies {@code torque} while the run turns
 * slower than that, and shares the run with every other driver by the one rule in {@link RotationNetwork} (the fastest target leads, a
 * driver only pushes below its own target). It is written each tick by whatever owns it and forgotten after the tick, so a coupling
 * that stops being written (unlinked, broken, unloaded) stops driving at once.
 *
 * @param target the speed the coupling turns the run toward, in the run's frame, signed.
 * @param torque the most torque it can supply, in the run's frame.
 * @param ratio  the ratio of the member it turns the run through; the force of a linkage blow is measured against it, so a run driven
 *               only by a coupling has a real reference and not an arbitrary node.
 */
public record Coupling(Rpm target, Su torque, float ratio) {
}
