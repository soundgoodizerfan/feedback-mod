// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.devtool;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Dev tool only: a hand knife for the player ({@code knife=1} in a shot), since a built hafted tool cannot be made with {@code /give}. It is the
 * hafted tool's starter with its head swapped for the first blade shape and a short edge, which is what {@code GearFaces.benchKnife} asks for.
 */
final class DevKnife {

    private DevKnife() { }

    static void give(ServerPlayer player, String head) {
        var data = GearData.get();
        // table-side-ok: runs for a ServerPlayer, on the server
        var materials = MaterialTable.get().materials();
        ResourceLocation id = Feedback.id("hafted_tool");
        var starter = ToolDesigns.starter(id, data, materials);
        var type = data.any(id);
        if (starter.isEmpty() || type == null) {
            Feedback.LOGGER.warn("devtool knife: no hafted tool starter");
            return;
        }
        var socket = type.sockets().get("head");
        var shape = ToolDesigns.shapes(socket, data.all()).stream().filter(o -> o.partId().getPath().equals(head)).findFirst().orElse(null);
        if (shape == null) {
            Feedback.LOGGER.warn("devtool knife: no shape {}", head);
            return;
        }
        GearBuild.Fill old = starter.get().fill("head");
        var choices = ToolDesigns.materials(socket, shape, materials);
        var what = choices.stream().filter(l -> old != null && old.materials().containsValue(l.id())).findFirst().or(() -> choices.stream().findFirst());
        if (what.isEmpty()) {
            Feedback.LOGGER.warn("devtool knife: no blade material");
            return;
        }
        GearBuild.Fill blade = ToolDesigns.part("head", socket, what.get(), shape, 1);
        if (head.equals("blade"))
            blade = blade.withAxis("length", 12f);
        GearBuild design = starter.get().with("head", List.of(blade));
        ItemStack stack = ToolDesigns.build(design, data, materials).orElse(ItemStack.EMPTY);
        Feedback.LOGGER.info("devtool knife: {}", stack.isEmpty() ? "not built" : "given");
        if (!stack.isEmpty())
            player.getInventory().add(stack);
    }
}
