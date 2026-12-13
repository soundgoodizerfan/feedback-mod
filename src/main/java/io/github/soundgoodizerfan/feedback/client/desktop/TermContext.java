// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerMenu;

import org.jetbrains.annotations.Nullable;

/** The little a Terminal needs of whatever hosts it: the Desktop's window, or the bare terminal screen of a Computer without a Desktop. */
interface TermContext {

    ComputerMenu menu();

    @Nullable
    ComputerBlockEntity computer();
}
