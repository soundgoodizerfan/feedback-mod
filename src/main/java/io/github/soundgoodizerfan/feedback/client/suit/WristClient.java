// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import java.util.ArrayDeque;
import java.util.Deque;

import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;

/** The client's copy of the worn exo bracer's live view, and the last pages it received. Gone at logout. */
public final class WristClient {

    /** How many pages are kept. */
    public static final int PAGES = 8;

    private static WristSyncPayload view = WristSyncPayload.OFF;
    private static final Deque<String> PAGED = new ArrayDeque<>();

    private WristClient() {
    }

    public static void apply(WristSyncPayload payload) {
        view = payload;
    }

    public static WristSyncPayload view() {
        return view;
    }

    /** A page arrived. */
    public static void page(String line) {
        if (PAGED.size() == PAGES)
            PAGED.removeFirst();
        PAGED.addLast(line);
    }

    /** The pages kept, oldest first. */
    public static Deque<String> pages() {
        return PAGED;
    }

    public static void clear() {
        view = WristSyncPayload.OFF;
        PAGED.clear();
    }
}
