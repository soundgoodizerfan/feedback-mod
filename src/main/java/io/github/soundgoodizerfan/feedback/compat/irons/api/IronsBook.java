// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;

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
 * Feedback's modular spellbook as an Iron's spellbook: bound from a cover, a block of pages and, if wanted, a clasp. The leaves set the
 * spell slots (a fat book casts a touch slower), the cover's capacity of each element its schools' power and the mana it holds, its
 * density the ward against radiation, and the clasp's conductivity the mana's return.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): its
 * {@code SpellBook} class as the item's base, the spell container and the Curios attribute hook. Rejected: its books' figures and art.
 */
public final class IronsBook extends SpellBook implements Modular {

    private static final String LEAVES = "leaves";
    private static final float DEFAULT_LEAVES = 100f;

    private static final double MANA_BASE = 25, MANA_PER_POINT = 2, RESIST_PER_DENSITY = 0.01, CAST_PER_LEAF = 0.0005, REGEN_PER_CLASP = 0.12;

    public IronsBook(Item.Properties properties) {
        super(slots(DEFAULT_LEAVES), properties);
    }

    private static int slots(float leaves) {
        return Math.max(4, Math.min(12, 4 + (int) ((leaves - 40) / 20)));
    }

    private static float leaves(ModularDesign design) {
        var pages = IronsFigures.role(design, "pages");
        return pages == null ? DEFAULT_LEAVES : pages.part().measures().axes().getOrDefault(LEAVES, DEFAULT_LEAVES);
    }

    /** Gives a written book the slots its leaves make. */
    static void fit(ItemStack stack, ModularDesign design) {
        int slots = slots(leaves(design));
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
        if (design == null || !context.identifier().equals("spellbook") || ModularStacks.broken(stack))
            return out.build();
        Map<Holder<Attribute>, Double> shares = new LinkedHashMap<>();
        Map<Holder<Attribute>, Double> flat = new LinkedHashMap<>();
        var cover = IronsFigures.role(design, "cover");
        if (cover != null) {
            IronsFigures.schools(cover.material(), 1, shares);
            var materials = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
            var side = io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements.of("irons_spellbooks:eldritch");
            int arcane = io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField.capacity(cover.material(), side.element(), side.mirror(), materials);
            IronsFigures.add(flat, "irons_spellbooks", "max_mana", MANA_BASE + MANA_PER_POINT * arcane);
            IronsFigures.add(shares, "feedback", "nuclear_magic_resist", cover.material().density().muPerMb() * RESIST_PER_DENSITY);
        }
        IronsFigures.add(shares, "irons_spellbooks", "cast_time_reduction", -(leaves(design) - DEFAULT_LEAVES) * CAST_PER_LEAF);
        var clasp = IronsFigures.role(design, "clasp");
        if (clasp != null)
            IronsFigures.add(shares, "irons_spellbooks", "mana_regen",
                    clasp.material().electrical().conductivity().orElse(0f) * REGEN_PER_CLASP);
        String slot = id.getPath().replace('/', '_');
        IronsFigures.each(shares, (attribute, amount) -> out.put(attribute, new AttributeModifier(Feedback.id("book_" + slot), amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE)));
        IronsFigures.each(flat, (attribute, amount) -> out.put(attribute, new AttributeModifier(Feedback.id("book_" + slot), amount,
                AttributeModifier.Operation.ADD_VALUE)));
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
