// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** The dispenser a wearer has under power, for casts that dose: the suit's first, else the exo bracer's. What it doses with is {@code Vials}' and the cast's own. */
public final class DoserDrive {

    private DoserDrive() {
    }

    /** Whether {@code p} wears a dispenser, powered or not. Both sides. */
    public static boolean fitted(Player p) {
        if (p instanceof ServerPlayer s)
            return SuitServer.gives(s, SuitCast.HEAL) || Wrist.gives(s, SuitCast.HEAL);
        ExoSuit.Rig rig = ExoSuit.of(p);
        return rig.worn() && rig.can(SuitCast.HEAL) || SuitModules.has(Wrist.worn(p), SuitModules.DISPENSER);
    }

    /** Whether {@code p}'s dispenser could run now. */
    public static boolean ready(ServerPlayer p) {
        return SuitServer.running(p, SuitCast.HEAL, SuitModules.DOSE) != null || Wrist.running(p, SuitCast.HEAL) != null;
    }

    /** Pays {@code eu} of dosing. @return false when nothing can pay */
    public static boolean run(ServerPlayer p, float eu) {
        if (SuitServer.running(p, SuitCast.HEAL, SuitModules.DOSE) != null)
            return SuitServer.wind(p, eu);
        return Wrist.running(p, SuitCast.HEAL) != null && Wrist.draw(p, eu);
    }
}
