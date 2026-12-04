// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety.api;

import java.util.List;
import java.util.function.BiConsumer;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.items.handler.SoulUsingItemHandler;
import com.Polarice3.Goety.common.magic.Spell;
import com.Polarice3.Goety.common.magic.SpellStat;

import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.Work;
import io.github.soundgoodizerfan.feedback.core.hazard.Hazards;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameRules;

/**
 * A spell Feedback gives a Goety focus: its figures here, what it does in {@code compat/magic}, the casting (wand, souls, cooldown,
 * robes and crowns by its type) Goety's own. {@link Charged} is one held down.
 *
 * <p>Taken from Goety (Polarice3; MIT, {@code com/Polarice3/**} only): the {@code Spell}, {@code ISpell} and {@code IChargingSpell}
 * contracts. Rejected: its spells, figures and art; the Vivideru additions were not read.
 */
class GoetyFocusSpell extends Spell {

    /** What one cast does: the work, and the focus it was cast from, which a marking spell writes on. */
    interface Behaviour {
        void cast(Work work, ItemStack focus);
    }

    /** How much of a cast's strength each point of Goety potency above the spell's own adds. */
    private static final float POWER_PER_POTENCY = 0.15f;

    private final SpellType type;
    private final int soulCost, castTicks, cooldown;
    private final float damage;
    private final Behaviour behaviour;
    private List<ResourceKey<Enchantment>> enchantments = List.of();

    /** How much of a cast's reach, width and lasting each step of Goety's Range, Radius and Duration adds. */
    private static final float PER_RANGE = 0.15f, PER_RADIUS = 0.2f, PER_DURATION = 0.3f;

    /** The focus enchantments this spell reads. */
    GoetyFocusSpell accepting(List<ResourceKey<Enchantment>> accepted) {
        enchantments = accepted;
        return this;
    }

    GoetyFocusSpell(SpellType type, int soulCost, int castTicks, int cooldown, float damage, Behaviour behaviour) {
        this.type = type;
        this.soulCost = soulCost;
        this.castTicks = castTicks;
        this.cooldown = cooldown;
        this.damage = damage;
        this.behaviour = behaviour;
    }

    @Override
    public int defaultSoulCost() {
        return soulCost;
    }

    @Override
    public int defaultCastDuration() {
        return castTicks;
    }

    @Override
    public int defaultSpellCooldown() {
        return cooldown;
    }

    @Override
    public SpellType getSpellType() {
        return type;
    }

    @Override
    public SoundEvent CastingSound() {
        return SoundEvents.EVOKER_PREPARE_ATTACK;
    }

    @Override
    public List<ResourceKey<Enchantment>> acceptedEnchantments() {
        return enchantments;
    }

    @Override
    public void SpellResult(ServerLevel level, LivingEntity caster, ItemStack staff, SpellStat stat) {
        int potency = Math.max(0, stat.potency - defaultStats().potency);
        Work work = new Work(level, caster, damage + potency, 1 + POWER_PER_POTENCY * potency,
                Hazards.source(level, NuclearWorks.MAGIC, caster), level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))
                .scaled(scale(PER_RANGE, stat.range - defaultStats().range), scale(PER_RADIUS, stat.radius - defaultStats().radius),
                        scale(PER_DURATION, stat.duration - defaultStats().duration));
        // The focus is in the wand, or on a spell gun; what the spell writes on it must stay there.
        boolean gun = SpellGuns.holds(staff);
        ItemStack focus = gun ? SpellGuns.focus(staff) : staff.getItem() instanceof IWand ? IWand.getFocus(staff) : staff;
        behaviour.cast(work, focus);
        if (gun)
            SpellGuns.setFocus(staff, focus);
        else if (staff.getItem() instanceof IWand)
            // A wand hands out a copy of its focus: put it back.
            SoulUsingItemHandler.get(staff).setStackInSlot(0, focus);
    }

    private static float scale(float each, double steps) {
        return (float) Math.max(0.25, 1 + each * steps);
    }

    /** A focus held down, acting every few ticks for as long as the souls last. */
    static final class Charged extends GoetyFocusSpell implements com.Polarice3.Goety.api.magic.IChargingSpell {

        static final int BEAT = 10;

        Charged(SpellType type, int soulCost, int cooldown, float damage, Behaviour behaviour) {
            super(type, soulCost, 72000, cooldown, damage, behaviour);
        }

        @Override
        public int Cooldown() {
            return BEAT;
        }

        @Override
        public boolean everCharge() {
            return true;
        }
    }
}
