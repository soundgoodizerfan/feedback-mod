// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import java.util.ArrayDeque;
import java.util.Deque;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;

import net.minecraft.Util;
import net.minecraft.sounds.SoundEvents;

/** The client's copy of the worn exo bracer's live view, and the last pages it received. Gone at logout. */
public final class WristClient {

    /** How many pages are kept. */
    public static final int PAGES = 8;

    /** The disk sockets, in the order of their {@link io.github.soundgoodizerfan.feedback.suit.WristState#disk} bits. */
    private static final String[] DISKS = {"disk", "disk_2", "disk_3"};

    private static WristSyncPayload view = WristSyncPayload.OFF;
    private static final Deque<String> PAGED = new ArrayDeque<>();
    /** When the last page arrived ({@link Util#getMillis}), and a count of them that only climbs. */
    private static long pagedAt;
    private static int received;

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
        pagedAt = Util.getMillis();
        received++;
        GuiSkin.play(SoundEvents.NOTE_BLOCK_BIT.value(), 1.6f, 0.6f);
    }

    /** The pages kept, oldest first. */
    public static Deque<String> pages() {
        return PAGED;
    }

    /** Milliseconds since the last page arrived, or {@link Long#MAX_VALUE} with none. */
    static long pageAge() {
        return PAGED.isEmpty() ? Long.MAX_VALUE : Util.getMillis() - pagedAt;
    }

    /** A count that moves with every page. */
    static int received() {
        return received;
    }

    /** The id of the blob on the disk in bay {@code bay} (0 to 2) of a bracer's {@code design}, or null. */
    static String blob(GearBuild design, int bay) {
        GearBuild.Fill fill = design == null ? null : design.fill(DISKS[bay]);
        return fill == null ? null : ComputerApps.idOf(fill.held());
    }

    public static void clear() {
        view = WristSyncPayload.OFF;
        PAGED.clear();
    }
}
