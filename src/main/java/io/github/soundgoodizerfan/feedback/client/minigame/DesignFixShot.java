// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Dev tool aid: the fix-the-design game over nothing, for a picture. {@code scripts/devtool.sh design_fix data=tough,heavy,notes,strength of each part... seed=N}
 * writes up what the player holds; {@code tkeys=} plays it.
 */
public final class DesignFixShot {

    private DesignFixShot() {
    }

    public static Screen of(Map<String, String> options) {
        return new DesignFixScreen(null, Minecraft.getInstance().player.getMainHandItem().copy(), new MinigameOpenPayload(MinigameScreens.PRACTICE, "", 1, 1,
                options.getOrDefault("data", "50,55,0,60,60,60,60,60"), Long.parseLong(options.getOrDefault("seed", "1")), 0f, 0f));
    }
}
