// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.guide;

import java.util.Arrays;
import java.util.Collection;

import io.github.soundgoodizerfan.feedback.Feedback;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.neoforged.fml.ModList;

import guideme.compiler.ParsedGuidePage;
import guideme.navigation.NavigationTree;

/**
 * GuideME (LGPL-3.0) has no mod condition on a page's navigation entry, so the Unified Theory's pages about an absent mod
 * (frontmatter {@code feedback_mods}, written by scripts/guide_export.py) are dropped before its sidebar tree is built.
 * The pages stay loaded, so links to them resolve.
 */
@Mixin(value = NavigationTree.class, remap = false)
public abstract class NavigationTreeMixin {

    @ModifyVariable(method = "build", at = @At("HEAD"), argsOnly = true, require = 0)
    private static Collection<ParsedGuidePage> feedback$hideAbsentMods(Collection<ParsedGuidePage> pages) {
        var shown = pages.stream().filter(page -> {
            if (!(page.getFrontmatter().additionalProperties().get("feedback_mods") instanceof String mods))
                return true;
            return Arrays.stream(mods.split(",")).anyMatch(ModList.get()::isLoaded);
        }).toList();
        if (shown.size() != pages.size())
            Feedback.LOGGER.debug("Guide sidebar: {} pages of absent mods hidden", pages.size() - shown.size());
        return shown;
    }
}
