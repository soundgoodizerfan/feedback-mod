// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import com.aetherianartificer.townstead.pheno.condition.block.BlockConditions;
import com.aetherianartificer.townstead.temperature.ComfortRange;
import com.aetherianartificer.townstead.temperature.RoomHeat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

/**
 * The block condition {@code feedback_room_comfort}, {@code "outside": "below" | "above"}: the room the block stands in has air colder than
 * the bottom, or hotter than the top, of the range villagers are comfortable in. A block in no known room is outside neither.
 *
 * <p>shortcut: the room's air is compared with the feels-like range without clothing, wet or work; upgrade when a villager's own thermal load
 * should decide.
 */
final class StokeRoom {

    private StokeRoom() {
    }

    static void register() {
        BlockConditions.register("feedback_room_comfort", json -> {
            String side = GsonHelper.getAsString(json, "outside", "");
            boolean below = side.equals("below");
            if (!below && !side.equals("above"))
                return null;
            return (level, pos) -> {
                if (!(level instanceof ServerLevel server))
                    return false;
                var air = RoomHeat.airAt(server, pos);
                if (air.isEmpty())
                    return false;
                ComfortRange range = ComfortRange.active();
                return below ? air.getAsDouble() < range.low() : air.getAsDouble() > range.high();
            };
        });
    }
}
