// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The winch a wearer has under power, for casts that run a line of their own: the suit's chest winch first, else the exo bracer's. Read with
 * the same figures as {@link Winch}, whose Reel it cuts short, since there is one drum.
 *
 * @param speed blocks a tick the drum winds
 * @param force the pull, against the mass moved
 * @param line  how long a line it holds, as a share of a full one
 */
public record WinchDrive(float speed, float force, float line) {

    /** The winch {@code p} could use now, or null: none fitted, no charge, or cut out by heat. */
    @Nullable
    public static WinchDrive of(ServerPlayer p) {
        float[] m = SuitServer.winch(p);
        if (m == null)
            m = Wrist.winch(p);
        if (m == null)
            return null;
        float power = m[SuitModules.REEL], drum = SuitModules.arg(m, SuitModules.REEL);
        return new WinchDrive(SuitTuning.REEL_SPEED * power * (0.3f + drum), SuitTuning.REEL_PULL * power * (1.2f - drum),
                Math.clamp(SuitModules.extra(m, SuitModules.REEL), 0.1f, 1f));
    }

    /** Whether {@code p} wears a winch, powered or not. Both sides. */
    public static boolean fitted(Player p) {
        if (p instanceof ServerPlayer s)
            return SuitServer.gives(s, SuitCast.REEL) || Wrist.gives(s, SuitCast.REEL);
        ExoSuit.Rig rig = ExoSuit.of(p);
        return rig.worn() && rig.can(SuitCast.REEL) || Wrist.winched(p);
    }

    /** Pays {@code ticks} ticks of winding, charge and heat, and lets go of a Reel in progress. @return false when nothing can pay. */
    public static boolean run(ServerPlayer p, int ticks) {
        SuitServer.letGo(p, SuitCast.REEL);
        Wrist.letGo(p, SuitCast.REEL);
        float eu = SuitTuning.REEL_AMPS * ticks;
        return SuitServer.winch(p) != null ? SuitServer.wind(p, eu) : Wrist.winch(p) != null && Wrist.draw(p, eu);
    }
}
