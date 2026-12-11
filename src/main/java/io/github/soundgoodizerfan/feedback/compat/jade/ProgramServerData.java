// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jade;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerHost;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;

/** A controller's program messages (its last {@code print} lines and why code stopped; Feedtape spec §12), fetched for the one block looked at. */
public class ProgramServerData implements IServerDataProvider<BlockAccessor> {

    public static final ProgramServerData INSTANCE = new ProgramServerData();

    static final String LINES = "ProgramLines";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof ControllerHost host))
            return;
        ListTag list = new ListTag();
        for (var l : host.core().lines()) {
            CompoundTag c = new CompoundTag();
            c.putString("K", l.key() == null ? "" : l.key());
            c.putString("X", l.text());
            c.putInt("L", l.line());
            list.add(c);
        }
        data.put(LINES, list);
    }

    @Override
    public ResourceLocation getUid() {
        return Feedback.id("program");
    }
}
