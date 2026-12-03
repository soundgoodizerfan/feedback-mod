// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.List;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MagicGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.SpellBook;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Feedback's modular spellbook as an Iron's spellbook: bound from a cover and a block of pages, with an optional clasp, ribbon markers and
 * spine inlay. What it is worth is {@link MagicGear#book}: the pages' axis binds the slots, and the general power of slots given up counts
 * the slots the written book really holds.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): its
 * {@code SpellBook} class as the item's base, the spell container and the Curios attribute hook. Rejected: its books' figures.
 */
public final class IronsBook extends SpellBook implements Modular {

    /** The slots of a book with nothing drawn on it: the pages axis's default. */
    private static final int BLANK_SLOTS = 6;

    public IronsBook(Item.Properties properties) {
        super(BLANK_SLOTS, properties);
    }

    /** Gives a written book the slots its pages are bound with. */
    static void fit(ItemStack stack, ModularDesign design) {
        ModularType type = ModularTypes.known(design.type());
        if (type == null)
            return;
        int slots = MagicGear.slots(design, type, ClientMaterials.known());
        if (!ISpellContainer.isSpellContainer(stack)) {
            ISpellContainer.set(stack, ISpellContainer.create(slots, true, true));
            return;
        }
        ISpellContainer held = ISpellContainer.get(stack);
        if (held.getMaxSpellCount() != slots) {
            var changed = held.mutableCopy();
            // Iron's cuts the slot array at the new size: never below the highest slot that holds a spell.
            int used = 0;
            for (var slot : held.getActiveSpells())
                used = Math.max(used, slot.index() + 1);
            changed.setMaxSpellCount(Math.max(slots, used));
            ISpellContainer.set(stack, changed.toImmutable());
        }
    }

    @Override
    public void initializeSpellContainer(ItemStack stack) {
        ModularDesign design = ModularStacks.design(stack);
        if (design != null && !ISpellContainer.isSpellContainer(stack))
            fit(stack, design);
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext context, ResourceLocation id, ItemStack stack) {
        ImmutableMultimap.Builder<Holder<Attribute>, AttributeModifier> out = ImmutableMultimap.builder();
        ModularDesign design = ModularStacks.design(stack);
        ModularType type = design == null ? null : ModularTypes.known(design.type());
        if (type == null || !context.identifier().equals("spellbook") || ModularStacks.broken(stack))
            return out.build();
        int held = ISpellContainer.isSpellContainer(stack) ? ISpellContainer.get(stack).getMaxSpellCount() : 0;
        MagicGear.Stats stats = MagicGear.book(design, type, ClientMaterials.known(), held);
        ResourceLocation modifier = Feedback.id("book_" + id.getPath().replace('/', '_'));
        IronsFigures.each(stats.shares(), (attribute, amount) -> out.put(attribute,
                new AttributeModifier(modifier, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));
        if (stats.mana() != 0)
            IronsFigures.attribute(MagicGear.MAX_MANA).ifPresent(attribute -> out.put(attribute,
                    new AttributeModifier(modifier, stats.mana(), AttributeModifier.Operation.ADD_VALUE)));
        return out.build();
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularStacks.name(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ModularTooltip.add(stack, lines);
        super.appendHoverText(stack, context, lines, flag);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        ModularStacks.tick(stack, level);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 1;
    }
}
