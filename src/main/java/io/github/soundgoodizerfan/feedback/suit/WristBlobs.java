// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.control.endernet.Packets;
import io.github.soundgoodizerfan.feedback.item.EndernetUpgradeItem;
import io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.net.WristPagePayload;
import io.github.soundgoodizerfan.feedback.net.WristSyncPayload;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The blobs an exo bracer runs from its disk bays, one instance per wearer's run in {@link Wrist}. A blob runs while its disk is seated and
 * switched on and the bracer is powered, and draws a little while it does. Targeting lets its wearer lay Mark and Fire, paying charge a
 * mark; Pager takes lines from a Data Port paired with the bracer; Deadman presses a cast key when health falls under a line; Breadcrumbs is
 * the client's own, and only its draw is here.
 */
public final class WristBlobs {

    /** The blob ids, the disks' {@code app} component. */
    public static final String TARGETING = "targeting", PAGER = "pager", BREADCRUMBS = "breadcrumbs", DEADMAN = "deadman";
    private static final int TARGETING_BIT = 1, PAGER_BIT = 2, BREADCRUMBS_BIT = 4, DEADMAN_BIT = 8;
    /** How often, in ticks, the live view is compared and sent. */
    private static final int SYNC_TICKS = 5;

    /** Who takes pages under each pair. */
    private static final Map<UUID, ServerPlayer> PAGERS = new HashMap<>();

    /** The blobs seated and switched on. */
    private int running;
    /** The pair of the bracer's Endernet upgrade, or null, and the one this wearer is listed under in {@link #PAGERS}. */
    @Nullable
    UUID pair;
    @Nullable
    private UUID listed;
    /** Whether health has been over Deadman's line since it last fired, and the cast key it holds down, -1 for none. */
    private boolean armed;
    private int pressed = -1;
    private long nextPage;

    /** Whether blob {@code id} runs on a bracer; any other disk seated in one does nothing. */
    public static boolean runs(@Nullable String id) {
        return TARGETING.equals(id) || PAGER.equals(id) || BREADCRUMBS.equals(id) || DEADMAN.equals(id);
    }

    /** Whether {@code design} has the disk of blob {@code id} in a bay. */
    public static boolean seats(GearBuild design, String id) {
        for (String socket : Wrist.DISKS) {
            GearBuild.Fill fill = design.fill(socket);
            if (fill != null && id.equals(ComputerApps.idOf(fill.held())))
                return true;
        }
        return false;
    }

    /** Reads which blobs run and the bracer's pair off its parts; nothing runs off a broken one ({@code design} null). */
    void read(@Nullable GearBuild design, WristState state) {
        running = 0;
        pair = null;
        if (design == null)
            return;
        for (int i = 0; i < Wrist.DISKS.length; i++) {
            GearBuild.Fill fill = design.fill(Wrist.DISKS[i]);
            String id = fill == null ? null : ComputerApps.idOf(fill.held());
            if (id != null && state.on(WristState.disk(i)))
                running |= switch (id) {
                    case TARGETING -> TARGETING_BIT;
                    case PAGER -> PAGER_BIT;
                    case BREADCRUMBS -> BREADCRUMBS_BIT;
                    case DEADMAN -> DEADMAN_BIT;
                    default -> 0;
                };
        }
        GearBuild.Fill endernet = design.fill("endernet");
        if (endernet != null && !endernet.held().isEmpty())
            pair = EndernetUpgradeItem.pairOf(endernet.held());
    }

    /** Eu a tick the running blobs draw. */
    float draw() {
        return ((running & TARGETING_BIT) != 0 ? SuitTuning.TARGETING_AMPS : 0f) + ((running & PAGER_BIT) != 0 ? SuitTuning.PAGER_AMPS : 0f)
                + ((running & BREADCRUMBS_BIT) != 0 ? SuitTuning.BREADCRUMB_AMPS : 0f) + ((running & DEADMAN_BIT) != 0 ? SuitTuning.DEADMAN_AMPS : 0f);
    }

    void tick(ServerPlayer p, WristState state, boolean powered) {
        UUID want = powered && (running & PAGER_BIT) != 0 ? pair : null;
        if (!Objects.equals(want, listed)) {
            unlist(p);
            listed = want;
        }
        // the first wearer on a pair keeps it; a respawn makes a new player object, which takes the old one's place
        if (want != null) {
            ServerPlayer now = PAGERS.get(want);
            if (now == null || now != p && now.isRemoved())
                PAGERS.put(want, p);
        }
        deadman(p, state, powered);
    }

    /** One press as health falls under the line, let go the next tick; armed again only once health has been seen over the line. */
    private void deadman(ServerPlayer p, WristState state, boolean powered) {
        letGo(p);
        if (!powered || (running & DEADMAN_BIT) == 0 || !p.isAlive()) {
            armed = false;
            return;
        }
        if (p.getHealth() >= p.getMaxHealth() * state.line() / 100f)
            armed = true;
        else if (armed) {
            armed = false;
            pressed = state.key();
            Casts.fire(p, pressed);
        }
    }

    private void letGo(ServerPlayer p) {
        if (pressed < 0)
            return;
        Casts.release(p, pressed);
        pressed = -1;
    }

    private void unlist(ServerPlayer p) {
        if (listed != null)
            PAGERS.remove(listed, p);
    }

    /** The bracer is gone, or its wearer is. */
    void leave(ServerPlayer p) {
        letGo(p);
        unlist(p);
        listed = null;
    }

    /** Whether {@code p} has a powered bracer with Targeting running. */
    public static boolean targeting(ServerPlayer p) {
        WristBlobs b = Wrist.blobsOf(p);
        return b != null && (b.running & TARGETING_BIT) != 0 && Wrist.powered(p);
    }

    /** Pays for one mark laid through the Targeting blob; false when it is not running or the charge is not there. */
    public static boolean payMark(ServerPlayer p) {
        return targeting(p) && Wrist.draw(p, SuitTuning.TARGETING_MARK_COST);
    }

    /**
     * Sends {@code text} from {@code port} to whoever wears the bracer paired with it: Pager running, powered, in the port's dimension. The
     * port pays for each signal's worth of bytes, as a packet does. One page every {@link SuitTuning#PAGE_TICKS} ticks reaches a wearer.
     */
    public static boolean page(DataPortBlockEntity port, String text) {
        UUID pair = port.pairId();
        ServerPlayer p = pair == null || !port.live() ? null : PAGERS.get(pair);
        if (p == null || p.level() != port.getLevel())
            return false;
        WristBlobs b = Wrist.blobsOf(p);
        if (b == null || (b.running & PAGER_BIT) == 0 || !Wrist.powered(p))
            return false;
        long now = p.level().getGameTime();
        String line = cut(Packets.clean(text));
        if (now < b.nextPage || line.isEmpty())
            return false;
        b.nextPage = now + SuitTuning.PAGE_TICKS;
        int bytes = line.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        int signals = Math.max(1, (bytes + ControlTuning.PACKET_BYTES_PER_SIGNAL - 1) / ControlTuning.PACKET_BYTES_PER_SIGNAL);
        float blocks = (float) Math.sqrt(port.getBlockPos().distToCenterSqr(p.position()));
        for (int i = 0; i < signals; i++)
            if (!port.pay(blocks))
                return false;
        PacketDistributor.sendToPlayer(p, new WristPagePayload(line));
        return true;
    }

    private static String cut(String line) {
        return line.length() > WristPagePayload.LENGTH ? line.substring(0, WristPagePayload.LENGTH) : line;
    }

    /**
     * Sends the live view when it differs from {@code sent}: whether there is power and from where always, the draw and the program only
     * while the wrist screen is open. Nothing is made for a closed screen unless the power changed.
     *
     * @param module whether a program module is fitted and on, so a program the helm has taken reads as stopped
     * @return what the client has now
     */
    static WristSyncPayload sync(ServerPlayer p, WristSyncPayload sent, boolean powered, boolean suit, boolean watched, float draw, boolean module) {
        if (p.tickCount % SYNC_TICKS != 0 || !watched && sent.powered() == powered && sent.suit() == suit)
            return sent;
        int program = WristSyncPayload.NONE;
        List<Component> log = List.of();
        if (watched) {
            program = SuitPrograms.state(p, module);
            log = SuitPrograms.log(p);
        }
        WristSyncPayload now = new WristSyncPayload(powered, suit, watched ? draw : 0f, program, log);
        if (now.equals(sent))
            return sent;
        PacketDistributor.sendToPlayer(p, now);
        return now;
    }
}
