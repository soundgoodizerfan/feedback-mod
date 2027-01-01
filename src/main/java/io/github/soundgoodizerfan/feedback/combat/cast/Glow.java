// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;


import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** An outline on a body that only the players told of it see: its shared flags sent to them with the glow bit, and sent true again after. */
final class Glow {

    private static final int GLOWING = 0x40;

    private final Set<Integer> lit = new HashSet<>();

    /** Outlines {@code bodies} for {@code to}, and takes the outline off whatever was lit before and is not among them. */
    void show(List<ServerPlayer> to, List<? extends Entity> bodies) {
        Set<Integer> now = new HashSet<>();
        for (Entity e : bodies) {
            now.add(e.getId());
            send(to, e, true);
        }
        for (int id : new ArrayList<>(lit))
            if (!now.contains(id))
                for (ServerPlayer p : to) {
                    Entity e = p.serverLevel().getEntity(id);
                    if (e != null)
                        send(List.of(p), e, false);
                }
        lit.clear();
        lit.addAll(now);
    }

    private static void send(List<ServerPlayer> to, Entity e, boolean on) {
        byte flags = 0;
        var values = e.getEntityData().getNonDefaultValues();
        if (values != null)
            for (var v : values)
                if (v.id() == 0 && v.value() instanceof Byte b)
                    flags = b;
        var packet = new ClientboundSetEntityDataPacket(e.getId(), List.of(new SynchedEntityData.DataValue<>(0, EntityDataSerializers.BYTE,
                (byte) (on ? flags | GLOWING : flags))));
        for (ServerPlayer p : to)
            p.connection.send(packet);
    }
}
