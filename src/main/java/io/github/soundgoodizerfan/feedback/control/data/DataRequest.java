// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.data;

/**
 * The data blocks bound to a controller host, as its program sees them: each a {@link Candidate}, named by the host, never by
 * position.
 * <p>
 * Design from Super Factory Manager (MPL-2.0, design only): a program names a request and a separate binding resolves it. Rejected there:
 * free-text labels, position maps, capability probing, a silent unordered union of matches. See {@code THIRD-PARTY-LICENSES.md}.
 */
public final class DataRequest {

    /** No link color: any. */
    public static final int ANY = -1;

    private DataRequest() {
    }

    /** A node bound to a controller host, as the host sees it. */
    public record Candidate(DataNode node, DataNodeRef ref, int color, DataSpec spec) {
    }
}
