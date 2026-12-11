// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.controller;

import io.github.soundgoodizerfan.feedback.control.feedtape.Diag;
import io.github.soundgoodizerfan.feedback.control.feedtape.Runtime;

import net.minecraft.network.chat.Component;

/** A Feedtape program's message as the player reads it: a {@code print} line as written, a fault as its lang text with the line it happened on. */
public final class FeedtapeText {

    private FeedtapeText() {
    }

    public static Component line(Runtime.Line l) {
        if (l.key() == null || l.key().isEmpty())
            return Component.literal(l.text());
        Component said = Component.translatable(Diag.PREFIX + l.key(), l.text());
        return l.line() > 0 ? Component.translatable("feedback.feedtape.at_line", l.line(), said) : said;
    }
}
