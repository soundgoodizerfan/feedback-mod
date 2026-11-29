// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import java.util.List;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * The quads of a model that carry one tint index (-1 the untinted ones). A drawer that takes one colour for a whole model, as a
 * Flywheel instance does, draws a modular part once per index to give each its own material's colour.
 */
final class TintSlice extends BakedModelWrapper<BakedModel> {

    private final int index;

    TintSlice(BakedModel model, int index) {
        super(model);
        this.index = index;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return only(originalModel.getQuads(state, side, random));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data,
                                    @Nullable RenderType type) {
        return only(originalModel.getQuads(state, side, random, data, type));
    }

    private List<BakedQuad> only(List<BakedQuad> quads) {
        return quads.stream().filter(quad -> quad.getTintIndex() == index).toList();
    }
}
