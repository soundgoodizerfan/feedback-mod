// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.SpellStats;
import com.hollingsworth.arsnouveau.api.spell.SpellTier;

import io.github.soundgoodizerfan.feedback.Feedback;

import org.jetbrains.annotations.NotNull;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

/** A Feedback effect glyph: its figures, its augments with their book lines, and one behaviour run on the server for a block or an entity. */
final class FGlyph extends AbstractEffect {

    private final int mana;
    private final SpellTier tier;
    private final SpellSchool school;
    private final String book;
    private final Map<AbstractAugment, String> augments;
    private final ArsInvert.Reverse behaviour;

    FGlyph(String id, String name, int mana, SpellTier tier, SpellSchool school, String book, LinkedHashMap<AbstractAugment, String> augments,
           ArsInvert.Reverse behaviour) {
        super(Feedback.id("glyph_" + id), name);
        this.mana = mana;
        this.tier = tier;
        this.school = school;
        this.book = book;
        this.augments = augments;
        this.behaviour = behaviour;
        // Ars files a part under its schools in the constructor above, before ours is set.
        if (school != null) {
            spellSchools.add(school);
            school.addSpellPart(this);
        }
    }

    /** Puts the augments on, once every glyph's own fields are set (Ars asks for them before then). */
    void offerAugments() {
        augments.forEach((augment, line) -> {
            compatibleAugments.add(augment);
            augmentDescriptions.put(augment, net.minecraft.network.chat.Component.translatable(
                    "ars_nouveau.augment_desc." + getRegistryName().getPath() + "_" + augment.getRegistryName().getPath()));
        });
    }

    Map<AbstractAugment, String> augmentLines() {
        return augments;
    }

    @Override
    public void onResolveBlock(BlockHitResult hit, Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (!world.isClientSide)
            behaviour.run(new ArsInvert.Cast(world, shooter, hit, stats, context, resolver));
    }

    @Override
    public void onResolveEntity(EntityHitResult hit, Level world, @NotNull LivingEntity shooter, SpellStats stats, SpellContext context, SpellResolver resolver) {
        if (!world.isClientSide)
            behaviour.run(new ArsInvert.Cast(world, shooter, hit, stats, context, resolver));
    }

    @Override
    public int getDefaultManaCost() {
        return mana;
    }

    @NotNull
    @Override
    public Set<AbstractAugment> getCompatibleAugments() {
        return augments == null ? Set.of() : augments.keySet();
    }

    @NotNull
    @Override
    public Set<SpellSchool> getSchools() {
        return school == null ? Set.of() : setOf(school);
    }

    @Override
    public SpellTier defaultTier() {
        return tier == null ? SpellTier.ONE : tier;
    }

    @Override
    public String getBookDescription() {
        return book;
    }
}
