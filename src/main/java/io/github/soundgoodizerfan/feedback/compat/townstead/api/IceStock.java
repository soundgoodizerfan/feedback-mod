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
import io.github.soundgoodizerfan.feedback.machine.icebox.IceBoxBlockEntity;

import net.minecraft.world.item.ItemStack;

/**
 * A villager putting one piece of ice into an ice box that holds none, and the item condition that says what counts as ice (the box's own
 * rule: a solid that melts at or under 0 Tu). One piece only, so a box is never stuffed with the village's stock.
 *
 * <p>Taken from Townstead: the block action contract, as {@link StokeFirebox}. Rejected: {@code pheno:insert_item}, which fills one fixed slot.
 */
final class IceStock implements BlockActionType {

    private static final String KEY = "feedback:stock_ice_box";

    static void register() {
        BlockActionTypes.register(new IceStock());
        ItemConditions.register("feedback_coolant", json -> (level, stack) -> IceBoxBlockEntity.isCoolant(stack));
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
                if (!(ctx.level().getBlockEntity(ctx.pos()) instanceof IceBoxBlockEntity box) || !box.needsCoolant())
                    return false;
                ItemStack supplied = ctx.itemRole(role);
                return supplied.isEmpty() || IceBoxBlockEntity.isCoolant(supplied);
            }

            @Override
            public void run(BlockActionContext ctx) {
                ItemStack supplied = ctx.itemRole(role);
                if (!(ctx.level().getBlockEntity(ctx.pos()) instanceof IceBoxBlockEntity box) || supplied.isEmpty() || !box.needsCoolant()
                        || !box.insertCoolant(supplied)) {
                    ctx.fail();
                    return;
                }
                ctx.setItemRole(role, supplied);
                TownsteadCompat.applied("villagers stock ice boxes");
            }
        };
    }
}
