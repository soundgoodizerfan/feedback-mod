// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;

/** One side of an attunement element: the element itself, or its mirror. */
public record SpellSide(AttunementElement element, boolean mirror) {
}
