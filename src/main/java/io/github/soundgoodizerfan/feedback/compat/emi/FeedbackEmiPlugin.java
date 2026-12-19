// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Motes are one stack per cuttable block, hundreds of them: under a search by mod (@feedback) they would fill the list. EMI's index gets
 * them again filed under a mod of their own, "motes", so {@code @feedback} skips them and the word "mote" finds them.
 */
@EmiEntrypoint
public class FeedbackEmiPlugin implements EmiPlugin {

    /** A mote in the index: the plain item stack in every way but its id, which is in the {@code motes} namespace. */
    private static final class MoteStack extends EmiStack {
        private final EmiStack inner;

        MoteStack(EmiStack inner) {
            this.inner = inner;
            this.amount = inner.getAmount();
            this.chance = inner.getChance();
        }

        @Override
        public EmiStack copy() {
            return new MoteStack(inner.copy());
        }

        @Override
        public boolean isEmpty() {
            return inner.isEmpty();
        }

        @Override
        public DataComponentPatch getComponentChanges() {
            return inner.getComponentChanges();
        }

        @Override
        public Object getKey() {
            return inner.getKey();
        }

        @Override
        public ResourceLocation getId() {
            return ResourceLocation.fromNamespaceAndPath("motes", inner.getId().getPath());
        }

        @Override
        public ItemStack getItemStack() {
            return inner.getItemStack();
        }

        @Override
        public List<Component> getTooltipText() {
            return inner.getTooltipText();
        }

        @Override
        public List<ClientTooltipComponent> getTooltip() {
            return inner.getTooltip();
        }

        @Override
        public Component getName() {
            return inner.getName();
        }

        @Override
        public void render(GuiGraphics graphics, int x, int y, float delta, int flags) {
            inner.render(graphics, x, y, delta, flags);
        }
    }

    @Override
    public void register(EmiRegistry registry) {
        var found = new ArrayList<EmiStack>();
        registry.removeEmiStacks(stack -> {
            if (!stack.getItemStack().is(FItems.MOTE.get()))
                return false;
            found.add(stack);
            return true;
        });
        found.forEach(stack -> registry.addEmiStack(new MoteStack(stack)));
    }
}
