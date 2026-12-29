// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import com.mojang.blaze3d.audio.Channel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The OpenAL source of a channel, so that {@code PuzzleMusic} can start the parts of a tune on the same sample. */
@Mixin(Channel.class)
public interface ChannelAccessor {

    @Accessor("source")
    int feedback$source();
}
