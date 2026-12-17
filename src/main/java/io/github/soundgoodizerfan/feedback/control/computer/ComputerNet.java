// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import io.github.soundgoodizerfan.feedback.control.endernet.Endernet;
import io.github.soundgoodizerfan.feedback.control.endernet.Packets;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

/** The Network blob's actions on a Computer: tuning, sending and the far switches, kept off the block entity. The state they act on stays there. */
final class ComputerNet {

    private ComputerNet() {
    }

    /** One Network blob action. Needs the Network disk and a live upgrade; every figure is checked and clamped here. */
    static void act(ComputerBlockEntity host, int op, int a, int b, int c, String text) {
        var core = host.core();
        if (!host.hasApp("network") || core.endernetPair() == null)
            return;
        switch (op) {
            case ComputerBlockEntity.NET_TUNE_CHANNEL -> core.tuneChannel(a);
            case ComputerBlockEntity.NET_TUNE_ADDRESS -> core.tuneAddress(a);
            case ComputerBlockEntity.NET_CLEAR_INBOX -> host.inbox().clear();
            case ComputerBlockEntity.NET_SEND_MESSAGE -> report(host, Packets.sendMessage(host, a, b, text));
            case ComputerBlockEntity.NET_SEND_FILE -> {
                var graph = ComputerDrives.copyable(host, c) ? host.bays().getItem(c).getOrDefault(FDataComponents.PROGRAM.get(), "") : null;
                report(host, Packets.sendFile(host, a, b, graph));
            }
            default -> { }
        }
        host.netChanged();
    }

    private static void report(ComputerBlockEntity host, Packets.Result r) {
        host.log(r.key(), "");
    }

    /**
     * The desktop flips the switch of the {@code index}th entry of the list this Computer last sent. The server holds the list and checks it
     * again (the entry must still be reachable through a live pair, and a switch): a player names a row, never a position.
     */
    static void flipFar(ComputerBlockEntity host, int key) {
        int index = key & 0xFF;
        var entries = host.net().entries();
        if (host.core().endernetPair() == null || !host.live() || index >= entries.size())
            return;
        var entry = entries.get(index);
        if (ComputerBlockEntity.farKey(index, entry.ref().pos()) != key)
            return;
        if (Endernet.flip(host, entry.ref())) {
            host.log("far_switch", entry.blockKey());
            host.netChanged();
        }
    }
}
