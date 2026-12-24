// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.List;

import com.aetherianartificer.townstead.api.v1.TownsteadApiV1;
import com.aetherianartificer.townstead.api.v1.WorkApi;
import com.aetherianartificer.townstead.api.v1.model.OrderSnapshot;
import com.aetherianartificer.townstead.api.v1.model.VillageId;
import com.aetherianartificer.townstead.block.OrderSheetBlock;
import com.aetherianartificer.townstead.work.order.OrdersOpener;
import com.aetherianartificer.townstead.work.site.Worksite;
import io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlockEntity;
import io.github.soundgoodizerfan.feedback.compat.townstead.OrderReaderBlockEntity.Line;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** What the Order Reader sees: the lines of the order sheet set against it, with what the village's storage holds of each. */
final class OrderReading {

    private OrderReading() {
    }

    static void register() {
        OrderReaderBlockEntity.source = OrderReading::lines;
    }

    private static List<Line> lines(ServerLevel level, BlockPos pos) {
        List<Line> out = new ArrayList<>();
        WorkApi work = TownsteadApiV1.get().work();
        for (Direction side : Direction.values()) {
            BlockPos at = pos.relative(side);
            if (!(level.getBlockState(at).getBlock() instanceof OrderSheetBlock))
                continue;
            Worksite site = OrdersOpener.siteAt(level, at);
            if (site == null)
                continue;
            VillageId village = work.worksite(level.getServer(), site.id()).flatMap(w -> w.village()).orElse(null);
            for (OrderSnapshot order : work.orders(level.getServer(), site.id())) {
                var item = order.product().orElse(order.output());
                int stored = village == null ? 0 : work.countItem(level, village, item);
                String name = order.productName().isEmpty() ? item.getPath() : order.productName();
                out.add(new Line(name, order.target(), stored, order.paused()));
            }
        }
        return out;
    }
}
