// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

/**
 * Snow plates (spec 9.6, exo boots addon): broad plates under the sole spread the wearer's weight so they stay on top of
 * powder snow. A marker trait: it has no tick of its own; {@code ModularArmor.canWalkOnPowderSnow} asks for it, which is the
 * hook vanilla's powder snow collision reads from the feet slot (as for leather boots).
 */
public final class SnowPlates implements ModularTrait {
}
