// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Punch Cards: blank ones stack (author, 2026-10-11), and the recipe that makes four loads.
 */
@GameTestHolder(Feedback.MOD_ID)
@PrefixGameTestTemplate(false)
public class ControlGameTests {

    @GameTest(template = "empty")
    public static void blankPunchCardsStack(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(FItems.PUNCH_CARD.get()).getMaxStackSize() > 1, "blank cards stack");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Feedback.id("punch_card")).isPresent(),
                "the four-card recipe loads now cards can stack");
        helper.succeed();
    }

}
