// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

/** A hand game the counter plays on one board piece, over its board and container zone: the cut and the knead. */
interface PiecePanel extends WorkPanel {

    /** The cell being worked while the panel is up, else -1. */
    int piece();

    /** The play ends without Done (Esc, the screen closing, the piece gone): the server is told to let go of the cell. */
    void close();
}
