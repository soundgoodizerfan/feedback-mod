// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.devtool;

import java.io.File;
import java.util.List;

import io.github.soundgoodizerfan.feedback.compat.jei.WikiExport;

import net.minecraft.client.Minecraft;

/** {@code wiki out=<folder>[;lint=1]}: JEI's recipes and ingredient pictures for the web wiki ({@code compat/jei/WikiExport}), with {@code lint} also naming cards that draw outside themselves or under a slot. */
final class WikiTask implements DevTask {

    private final File out;
    private final boolean lint;
    private boolean started, progressed;
    private int waited;

    WikiTask(File out, boolean lint) {
        this.out = out;
        this.lint = lint;
    }

    @Override
    public boolean tick(Minecraft mc, List<String> answer) throws Exception {
        if (!started) {
            // JEI starts after the world does; wait for it rather than fail the first request.
            started = WikiExport.start(out, lint);
            if (!started && ++waited > 20 * 60)
                throw new IllegalStateException("JEI did not start");
            return false;
        }
        List<String> report = WikiExport.step();
        progressed = true;
        if (report == null)
            return false;
        answer.addAll(report);
        return true;
    }

    @Override
    public boolean alive() {
        return progressed;
    }
}
