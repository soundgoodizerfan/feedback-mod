// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.guide;

import guideme.GuideBuilder;
import guideme.compiler.TagCompiler;

/** What the Unified Theory guide adds on the client: its tags. The only class the guide's registration reaches into {@code client/}, and only on a client. */
public final class ClientGuide {

    private ClientGuide() {
    }

    public static void configure(GuideBuilder builder) {
        builder.extension(TagCompiler.EXTENSION_POINT, new RecipesTag());
    }
}
