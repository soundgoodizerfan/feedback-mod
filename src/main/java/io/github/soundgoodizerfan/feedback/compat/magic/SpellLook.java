// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.net.SpellFxPayload;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * What a nuclear spell, or the body one leads to, looks like: the server names the look and where, {@code client/spell/NuclearFx} draws
 * it. Nothing here decides anything.
 */
public enum SpellLook {
    DART, SPRAY, LANCE, BEAM, NEUTRON, FLASH, CLOUD, CHAIN, MELT, BLAST, WARD, HALF_LIFE, TRANSFUSE, VENT, STEP, TRAIL, TAINT, HOT, RISE,
    SIGHT, SLAM, THUD;

    /**
     * Shows this look to those near.
     *
     * @param source the body it comes from, which its own beam never tints; may be null.
     * @param size   the radius it acts over, in blocks, where it has one.
     */
    public void show(ServerLevel level, @Nullable Entity source, Vec3 from, Vec3 to, double size) {
        SpellFxPayload.send(level, new SpellFxPayload((byte) ordinal(), source == null ? -1 : source.getId(), from, to, (float) size));
    }

    public void at(ServerLevel level, @Nullable Entity source, Vec3 at, double size) {
        show(level, source, at, at, size);
    }

    /** Plays one of {@link FSounds}' spell cues. */
    public static void cue(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, FSounds.SPELL.get(name).get(), SoundSource.PLAYERS, volume, pitch);
    }
}
