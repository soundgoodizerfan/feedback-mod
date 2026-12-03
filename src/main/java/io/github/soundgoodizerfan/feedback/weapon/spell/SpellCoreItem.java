// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A spell gun part: a finished item clipped into a weapon's one spell core role, so a weapon carries at most one. Each kind belongs to
 * one magic mod and holds that mod's spell the way the mod's own tools do; the bullet carries the spell to where it hits
 * ({@link SpellGuns}).
 */
public class SpellCoreItem extends Item {

    /** Which magic the part speaks. */
    public enum Kind {
        SOURCE("ars_nouveau"), FIELD("irons_spellbooks"), SOUL("goety");

        public final String mod;

        Kind(String mod) {
            this.mod = mod;
        }
    }

    private final Kind kind;

    public SpellCoreItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
