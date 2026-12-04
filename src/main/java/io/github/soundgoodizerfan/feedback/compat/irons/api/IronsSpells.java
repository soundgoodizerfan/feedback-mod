// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.function.BiConsumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.Aim;
import io.github.soundgoodizerfan.feedback.compat.magic.MagicTuning;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.UtilityWorks;
import io.github.soundgoodizerfan.feedback.compat.magic.Work;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The thirteen nuclear spells and the thirteen utility spells, one or two to a school. All figures invented. */
final class IronsSpells {

    private IronsSpells() {
    }

    private static final DeferredRegister<AbstractSpell> SPELLS = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, Feedback.MOD_ID);

    private static void add(FSpell.Spec spec, String id, BiConsumer<Work, Integer> behaviour) {
        SPELLS.register(id, () -> new FSpell(spec, behaviour));
    }

    static FSpell.Spec spec(String id, ResourceLocation school, CastType type) {
        return new FSpell.Spec(id, school, type);
    }

    private static void nuclear(String id, CastType type, java.util.function.UnaryOperator<FSpell.Spec> figures, BiConsumer<Work, Integer> behaviour) {
        add(figures.apply(spec(id, IronsSchool.ID, type)), id, behaviour);
    }

    private static void utility(String id, ResourceLocation school, CastType type, java.util.function.UnaryOperator<FSpell.Spec> figures,
                                BiConsumer<Work, Integer> behaviour) {
        add(figures.apply(spec(id, school, type)), id, behaviour);
    }

    /** How much further each level above the first throws Gamma Lance. */
    private static final float RANGE_PER_LEVEL = 0.1f;

    /** Decay Ward's body: an ally looked at, else the caster. */
    private static LivingEntity warded(Work w) {
        LivingEntity seen = Aim.living(w.caster(), MagicTuning.BOLT_RANGE);
        return seen != null && (seen instanceof Player || w.caster().isAlliedTo(seen)
                || seen instanceof OwnableEntity pet && w.caster().getUUID().equals(pet.getOwnerUUID())
                || seen instanceof IMagicSummon summon && summon.getSummoner() == w.caster()) ? seen : w.caster();
    }

    static {
        nuclear("alpha_dart", CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 10).mana(10, 2).damage(4, 1).cooldown(1),
                (w, level) -> NuclearWorks.alphaDart(w));
        nuclear("beta_spray", CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 8).mana(22, 3).damage(4, 1).cooldown(4),
                (w, level) -> NuclearWorks.betaSpray(w));
        nuclear("gamma_lance", CastType.LONG, s -> s.rarity(SpellRarity.RARE, 6).mana(55, 10).damage(10, 2).cooldown(12).castTime(20),
                (w, level) -> NuclearWorks.gammaLance(w.scaled(1f + RANGE_PER_LEVEL * (level - 1), 1f, 1f), w.caster().getLookAngle(), w.damage(),
                        MagicTuning.LANCE_DOSE));
        nuclear("neutron_bolt", CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 8).mana(30, 5).damage(9, 2).cooldown(8),
                (w, level) -> NuclearWorks.neutronBolt(w));
        nuclear("criticality_flash", CastType.INSTANT, s -> s.rarity(SpellRarity.EPIC, 5).mana(80, 15).damage(10, 2).cooldown(30),
                (w, level) -> NuclearWorks.criticalityFlash(w));
        nuclear("chain_reaction", CastType.INSTANT, s -> s.rarity(SpellRarity.RARE, 8).mana(45, 8).damage(5, 1).cooldown(15),
                (w, level) -> NuclearWorks.chainReaction(w));
        SPELLS.register("fission_bomb", () -> new FissionSpell(
                spec("fission_bomb", IronsSchool.ID, CastType.LONG).rarity(SpellRarity.LEGENDARY, 4).mana(150, 25).damage(28, 6).cooldown(60).castTime(30)));
        nuclear("decay_ward", CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 5).mana(40, 8).cooldown(30),
                (w, level) -> NuclearWorks.decayWard(w, warded(w)));
        SPELLS.register("irradiated_ghoul", () -> new GhoulSpell(
                spec("irradiated_ghoul", IronsSchool.ID, CastType.LONG).rarity(SpellRarity.RARE, 6).mana(60, 10).damage(4, 1).cooldown(90).castTime(30)));
        nuclear("cherenkov_step", CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 5).mana(25, 4).cooldown(8),
                (w, level) -> NuclearWorks.cherenkovStep(w));
        nuclear("geiger_sight", CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 3).mana(25, 5).cooldown(20),
                (w, level) -> UtilityWorks.geigerSight(w));

        utility("kiln_hand", SchoolRegistry.FIRE_RESOURCE, CastType.CONTINUOUS, s -> s.rarity(SpellRarity.COMMON, 5).mana(4, 1).cooldown(4).castTime(100),
                (w, level) -> UtilityWorks.kilnHand(w));
        utility("quench", SchoolRegistry.ICE_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 5).mana(20, 3).cooldown(4),
                (w, level) -> UtilityWorks.quench(w));
        utility("spark_charge", SchoolRegistry.LIGHTNING_RESOURCE, CastType.CONTINUOUS, s -> s.rarity(SpellRarity.COMMON, 8).mana(6, 2).cooldown(4).castTime(100),
                (w, level) -> UtilityWorks.sparkCharge(w));
        utility("lodestone_pull", SchoolRegistry.LIGHTNING_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 5).mana(15, 3).cooldown(6),
                (w, level) -> UtilityWorks.lodestonePull(w));
        utility("lustration", SchoolRegistry.HOLY_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 5).mana(40, 6).cooldown(20),
                (w, level) -> UtilityWorks.lustration(w, w.caster()));
        utility("fold_parcel", SchoolRegistry.ENDER_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 5).mana(25, 4).cooldown(8),
                (w, level) -> UtilityWorks.foldParcel(w));
        utility("blood_assay", SchoolRegistry.BLOOD_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 1).mana(10, 0).cooldown(2),
                (w, level) -> UtilityWorks.bloodAssay(w));
        utility("phantom_rungs", SchoolRegistry.EVOCATION_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.COMMON, 5).mana(20, 3).cooldown(6),
                (w, level) -> UtilityWorks.phantomRungs(w));
        utility("phantom_smith", SchoolRegistry.EVOCATION_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 8).mana(15, 2).cooldown(1.5),
                (w, level) -> UtilityWorks.phantomSmith(w));
        utility("dowsing_root", SchoolRegistry.NATURE_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 3).mana(40, 8).cooldown(30),
                (w, level) -> UtilityWorks.dowse(w));
        utility("quickening", SchoolRegistry.NATURE_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.UNCOMMON, 5).mana(35, 6).cooldown(15),
                (w, level) -> UtilityWorks.quickening(w));
        utility("anatomy_of_matter", SchoolRegistry.ELDRITCH_RESOURCE, CastType.INSTANT, s -> s.rarity(SpellRarity.LEGENDARY, 1).mana(25, 0).cooldown(5),
                (w, level) -> UtilityWorks.anatomy(w));
    }

    static void register(IEventBus modBus) {
        SPELLS.register(modBus);
    }
}
