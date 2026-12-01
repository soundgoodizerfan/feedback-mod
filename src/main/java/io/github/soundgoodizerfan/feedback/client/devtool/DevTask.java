// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.devtool;

import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;

/**
 * One line of a request to {@link DevTool}, run on the client tick. A new kind of work is a class of this, made in {@link DevTool}'s
 * {@code task}; the server keeps the game, the world, the queue, the timeout and the answer.
 */
interface DevTask {

    /** Does a tick's worth of the work, adding what the caller should read to {@code answer}; true when there is nothing left. */
    boolean tick(Minecraft mc, List<String> answer) throws Exception;

    /** Ticks without finishing or {@link #alive} saying otherwise after which the task has failed. */
    default int timeout() {
        return 20 * 60;
    }

    /** True when the last tick made progress that should restart the timeout. */
    default boolean alive() {
        return false;
    }

    /** What a failure line calls this task. */
    static String name(Map<String, String> line) {
        return line.get("task") + " " + line.getOrDefault("out", "");
    }
}
