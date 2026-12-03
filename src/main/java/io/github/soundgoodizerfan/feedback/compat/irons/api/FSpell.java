// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.Work;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.config.ServerConfigs;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * A spell Feedback gives Iron's: its figures here, what it does in {@code compat/magic}, everything else (mana, cooldown, cast type,
 * rarity, scrolls, inscription, the server's spell config) Iron's own.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): the
 * {@code AbstractSpell} contract and its griefing setting. Rejected: every spell, effect, figure and asset of its own.
 */
final class FSpell extends AbstractSpell {

    /** One spell's figures. Powers are the damage of the main blow at level 1 and per level above; mana for a channelled spell is per beat. */
    static final class Spec {
        private final String id;
        private final ResourceLocation school;
        private final CastType type;
        private SpellRarity rarity = SpellRarity.COMMON;
        private int maxLevel = 5, mana = 20, manaPerLevel = 2, power = 0, powerPerLevel = 0, castTime = 0;
        private double cooldown = 5;
        private boolean damages;

        Spec(String id, ResourceLocation school, CastType type) {
            this.id = id;
            this.school = school;
            this.type = type;
        }

        Spec rarity(SpellRarity value, int levels) {
            rarity = value;
            maxLevel = levels;
            return this;
        }

        Spec mana(int base, int perLevel) {
            mana = base;
            manaPerLevel = perLevel;
            return this;
        }

        Spec damage(int base, int perLevel) {
            power = base;
            powerPerLevel = perLevel;
            damages = true;
            return this;
        }

        Spec cooldown(double seconds) {
            cooldown = seconds;
            return this;
        }

        Spec castTime(int ticks) {
            castTime = ticks;
            return this;
        }
    }

    /** The share of a spell's strength each level above the first adds to what is not its damage (doses, work, reach). */
    private static final float POWER_PER_LEVEL = 0.15f;

    private final ResourceLocation id;
    private final CastType type;
    private final DefaultConfig config;
    private final boolean damages;
    private final BiConsumer<Work, Integer> behaviour;

    FSpell(Spec spec, BiConsumer<Work, Integer> behaviour) {
        this.id = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, spec.id);
        this.type = spec.type;
        this.damages = spec.damages;
        this.behaviour = behaviour;
        this.config = new DefaultConfig().setMinRarity(spec.rarity).setSchoolResource(spec.school).setMaxLevel(spec.maxLevel)
                .setCooldownSeconds(spec.cooldown).build();
        this.baseManaCost = spec.mana;
        this.manaCostPerLevel = spec.manaPerLevel;
        this.baseSpellPower = spec.power;
        this.spellPowerPerLevel = spec.powerPerLevel;
        this.castTime = spec.castTime;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return id;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return type;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> lines = new ArrayList<>();
        if (damages)
            lines.add(Component.translatable("ui.irons_spellbooks.damage", String.format("%.1f", getSpellPower(spellLevel, caster))));
        return lines;
    }

    Work work(ServerLevel level, int spellLevel, LivingEntity caster) {
        return new Work(level, caster, getSpellPower(spellLevel, caster),
                getEntityPowerMultiplier(caster) * (1 + POWER_PER_LEVEL * (spellLevel - 1)), getDamageSource(caster),
                ServerConfigs.SPELL_GREIFING.get());
    }

    @Override
    public void onCast(Level world, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (world instanceof ServerLevel level)
            behaviour.accept(work(level, spellLevel, entity), spellLevel);
        super.onCast(world, spellLevel, entity, castSource, playerMagicData);
    }
}
