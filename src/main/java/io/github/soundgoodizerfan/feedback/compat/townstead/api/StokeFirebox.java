// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import com.aetherianartificer.townstead.pheno.action.block.BlockAction;
import com.aetherianartificer.townstead.pheno.action.block.BlockActionContext;
import com.aetherianartificer.townstead.pheno.action.block.BlockActionType;
import com.aetherianartificer.townstead.pheno.action.block.BlockActionTypes;
import com.aetherianartificer.townstead.pheno.condition.item.ItemConditions;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.machine.firebox.FireboxBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Fuel;

import net.minecraft.world.item.ItemStack;

/**
 * A villager feeding one piece of fuel to a firebox, as a hand at the fuel slot does, and the item condition that says what counts as fuel.
 * Whether the box is bare, burned out and the room cold is decided by the job file's conditions, not here.
 *
 * <p>Taken from Townstead: the block action contract ({@code pheno:insert_item} is the nearest of its own; the firebox is no container, so it
 * cannot be used). Rejected: giving the firebox an item handler, which would also open it to hoppers.
 */
final class StokeFirebox implements BlockActionType {

    private static final String KEY = "feedback:stoke_firebox";

    static void register() {
        BlockActionTypes.register(new StokeFirebox());
        // What burns is the material's say, never vanilla's burn time.
        ItemConditions.register("feedback_fuel", json -> (level, stack) -> Fuel.find(stack).isPresent());
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public BlockAction parse(JsonObject json) {
        String role = json.has("item") ? json.get("item").getAsString() : "item";
        return new BlockAction() {
            @Override
            public boolean canRun(BlockActionContext ctx) {
                if (!(ctx.level().getBlockEntity(ctx.pos()) instanceof FireboxBlockEntity box) || !box.bareAndBurnedOut())
                    return false;
                ItemStack supplied = ctx.itemRole(role);
                // Discovery asks before an item is fetched, with none in hand.
                return supplied.isEmpty() || box.canTakeFuel(supplied);
            }

            @Override
            public void run(BlockActionContext ctx) {
                ItemStack supplied = ctx.itemRole(role);
                if (!(ctx.level().getBlockEntity(ctx.pos()) instanceof FireboxBlockEntity box) || supplied.isEmpty() || !box.bareAndBurnedOut()
                        || !box.insertFuel(supplied)) {
                    ctx.fail();
                    return;
                }
                ctx.setItemRole(role, supplied);
                TownsteadCompat.applied("villagers stoke fireboxes");
            }
        };
    }
}
