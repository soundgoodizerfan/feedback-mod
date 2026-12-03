// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.world.item.ItemStack;

/** What a mounted instrument reads of the piece lying on a station ({@code WorkpieceHolder}). NaN where there is no figure for it. */
final class Station {

    private Station() {
    }

    private static ItemStack piece(Mount mount) {
        WorkpieceHolder holder = mount.find(WorkpieceHolder.class);
        return holder == null ? ItemStack.EMPTY : holder.getWorkpiece();
    }

    /** The work beaten into the piece: 0 for an empty station. */
    static float work(Mount mount) {
        return mount.find(WorkpieceHolder.class) == null ? Float.NaN : piece(mount).getOrDefault(FDataComponents.WORK.get(), 0);
    }

    /** The piece's mass in Mu: a made thing's baked mass, a stock form's density over its volume. 0 for an empty station. */
    static float mass(Mount mount) {
        ItemStack piece = piece(mount);
        if (piece.isEmpty())
            return 0f;
        ModularFigures figures = ModularStacks.figures(piece);
        if (figures != null)
            return figures.mass().value();
        var found = Material.find(MaterialIngredient.materialsNow(), piece).orElse(null);
        return found == null ? Float.NaN : found.material().density().muPerMb() * FormItems.volume(found.form()) * piece.getCount();
    }

    /** The hardness of what the piece is made of; NaN with nothing there. */
    static float hardness(Mount mount) {
        ItemStack piece = piece(mount);
        if (piece.isEmpty())
            return Float.NaN;
        ModularFigures figures = ModularStacks.figures(piece);
        if (figures != null)
            return figures.get(ModularFigures.Fig.HARDNESS);
        var found = Material.find(MaterialIngredient.materialsNow(), piece).orElse(null);
        return found == null ? Float.NaN : found.material().hardness().value();
    }
}
