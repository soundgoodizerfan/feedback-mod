// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.weapon.spell.ImpactCast;
import io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGunTuning;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellImpact;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellLoad;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide;

import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.network.SyncManaPacket;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Mystic Field Manipulator: a weapon with it has one imbue slot, filled with a scroll at the Arcane Anvil as Iron's imbues a ring or a
 * blade, and only its rounds cast what is in it. The spell is cast where the round hits: the shooter is stood there for the instant; a
 * spell that acts on its caster (tag {@code feedback:gun_self}) is cast as the body struck; a channelled one runs a short burst from a
 * stand-in left there; a moving one ({@code feedback:gun_movement}) leaves the shooter where the impact put them. Mana, level, cooldown
 * (the spell's own plus its cast time) and the pre-cast event are Iron's.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence):
 * {@code ISpellContainer}, {@code AbstractSpell}'s level, mana, cooldown, cast-condition and cast methods, {@code MagicData},
 * {@code SyncManaPacket}, {@code SpellPreCastEvent} and the spell power attribute. Rejected: its casting states, projectiles, imbued
 * right-click cast on these weapons, and all assets.
 */
final class IronsSpellGun {

    private IronsSpellGun() {
    }

    private static final ResourceLocation STRENGTH = Feedback.id("spell_gun_strength");
    private static final String STAND_IN = "feedback_spell_stand_in";

    private static final TagKey<AbstractSpell> SELF = tag("gun_self"), MOVEMENT = tag("gun_movement");

    private static TagKey<AbstractSpell> tag(String path) {
        return TagKey.create(SpellRegistry.SPELL_REGISTRY_KEY, Feedback.id(path));
    }

    private static boolean tagged(AbstractSpell spell, TagKey<AbstractSpell> tag) {
        return SpellRegistry.REGISTRY.wrapAsHolder(spell).is(tag);
    }

    static void init() {
        SpellGuns.host(SpellCoreItem.Kind.FIELD, IronsSpellGun::read);
        NeoForge.EVENT_BUS.addListener(IronsSpellGun::noHandCast);
        NeoForge.EVENT_BUS.addListener(IronsSpellGun::credit);
    }

    /** Gives a build with the manipulator its one imbue slot, and takes an unused slot back from a build that lost it. */
    static void slot(ItemStack stack) {
        boolean wanted = SpellGuns.has(stack, SpellCoreItem.Kind.FIELD);
        if (wanted) {
            if (!ISpellContainer.isSpellContainer(stack))
                ISpellContainer.set(stack, ISpellContainer.create(1, false, false));
        } else if (ISpellContainer.isSpellContainer(stack) && stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.GunItem)
            stack.remove(io.redspace.ironsspellbooks.registries.ComponentRegistry.SPELL_CONTAINER.get());
    }

    /** The held weapon never casts what is imbued into it: the bullet carries it. */
    private static void noHandCast(SpellPreCastEvent event) {
        if (event.getCastSource() == CastSource.SWORD && SpellGuns.has(event.getEntity().getMainHandItem(), SpellCoreItem.Kind.FIELD))
            event.setCanceled(true);
    }

    private static Optional<SpellLoad> read(ServerPlayer shooter, ItemStack gun) {
        if (!ISpellContainer.isSpellContainer(gun))
            return Optional.empty();
        SpellData data = ISpellContainer.get(gun).getSpellAtIndex(0);
        if (data == null || data.getSpell() == null || data.getSpell() == SpellRegistry.none())
            return Optional.empty();
        return Optional.of(new Load(shooter, data.getSpell(), data.getSpell().getLevelFor(data.getLevel(), shooter)));
    }

    private record Load(ServerPlayer shooter, AbstractSpell spell, int level) implements SpellLoad {

        @Override
        public Component name() {
            return spell.getDisplayName(shooter);
        }

        @Override
        public List<SpellSide> sides() {
            return List.of(SchoolElements.of(spell.getSchoolType().getId().toString()));
        }

        @Override
        public float capPerPoint() {
            return SpellGunTuning.CAP_MANA_PER_POINT;
        }

        /** A channelled spell is paid for the whole burst. */
        @Override
        public float cost(int at) {
            int beats = spell.getCastType() == CastType.CONTINUOUS ? SpellGunTuning.CHANNEL_TICKS / SpellGunTuning.CHANNEL_STEP : 1;
            return spell.getManaCost(at) * beats;
        }

        @Override
        public float have(ServerPlayer player) {
            return MagicData.getPlayerMagicData(player).getMana();
        }

        @Override
        public void spend(ServerPlayer player, float amount) {
            MagicData data = MagicData.getPlayerMagicData(player);
            data.setMana(Math.max(0f, data.getMana() - amount));
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(data));
        }

        @Override
        public boolean cooling(ServerPlayer player) {
            return !player.isCreative() && MagicData.getPlayerMagicData(player).getPlayerCooldowns().isOnCooldown(spell);
        }

        @Override
        public void startCooldown(ServerPlayer player, int at) {
            if (player.isCreative())
                return;
            var cooldowns = MagicData.getPlayerMagicData(player).getPlayerCooldowns();
            cooldowns.addCooldown(spell, MagicManager.getEffectiveSpellCooldown(spell, player, CastSource.SPELLBOOK)
                    + spell.getEffectiveCastTime(at, player));
            cooldowns.syncToPlayer(player);
        }

        @Override
        public boolean allowed(ServerPlayer player, int at) {
            return !NeoForge.EVENT_BUS.post(new SpellPreCastEvent(player, spell.getSpellId(), at, spell.getSchoolType(), CastSource.SCROLL)).isCanceled();
        }

        @Override
        public void land(ServerPlayer player, SpellImpact impact, int at, float power) {
            Feedback.LOGGER.debug("irons spell gun: {} {} at {}", spell.getSpellId(), at, impact.at());
            if (tagged(spell, SELF)) {
                if (impact.entity() instanceof LivingEntity struck)
                    boosted(struck, power, () -> cast(struck, spell, at));
            } else if (spell.getCastType() == CastType.CONTINUOUS)
                burst(player, impact, spell, at, power);
            else
                ImpactCast.run(player, impact, tagged(spell, MOVEMENT), () -> boosted(player, power, () -> cast(player, spell, at)));
        }
    }

    /** Runs {@code cast} with the caster's spell power multiplied by the bullet's. */
    private static void boosted(LivingEntity caster, float power, Runnable cast) {
        AttributeInstance spellPower = caster.getAttribute(AttributeRegistry.SPELL_POWER);
        if (spellPower != null)
            spellPower.addOrUpdateTransientModifier(new AttributeModifier(STRENGTH, power - 1f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        try {
            cast.run();
        } finally {
            if (spellPower != null)
                spellPower.removeModifier(STRENGTH);
        }
    }

    /** One whole cast as Iron's would run it, without its mana, which the shot has paid. */
    private static void cast(LivingEntity caster, AbstractSpell spell, int level) {
        MagicData data = caster instanceof ServerPlayer player ? MagicData.getPlayerMagicData(player) : new MagicData(true);
        if (data.isCasting())
            return;
        data.resetAdditionalCastData();
        if (!spell.checkPreCastConditions(caster.level(), level, caster, data))
            return;
        spell.onServerPreCast(caster.level(), level, caster, data);
        spell.onCast(caster.level(), level, caster, CastSource.SCROLL, data);
        spell.onServerCastComplete(caster.level(), level, caster, data, false);
    }

    /** A channelled spell where the round hit: a stand-in nobody sees casts a short burst there, and its blows are credited to the shooter. */
    private static void burst(ServerPlayer shooter, SpellImpact impact, AbstractSpell spell, int level, float power) {
        ArmorStand stand = EntityType.ARMOR_STAND.create(impact.level());
        if (stand == null)
            return;
        Vec3 at = ImpactCast.stance(impact, stand.getEyeHeight());
        stand.moveTo(at.x, at.y, at.z, ImpactCast.yaw(impact.direction()), ImpactCast.pitch(impact.direction()));
        stand.setYHeadRot(ImpactCast.yaw(impact.direction()));
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.getPersistentData().putUUID(STAND_IN, shooter.getUUID());
        AttributeInstance general = stand.getAttribute(AttributeRegistry.SPELL_POWER);
        if (general != null)
            general.setBaseValue(shooter.getAttributeValue(AttributeRegistry.SPELL_POWER) * power);
        // The school's own power attribute, by the id every school names its own by.
        ResourceLocation school = spell.getSchoolType().getId();
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(school.getNamespace(), school.getPath() + "_spell_power"))
                .ifPresent(attribute -> {
                    AttributeInstance mine = stand.getAttribute(attribute);
                    if (mine != null)
                        mine.setBaseValue(shooter.getAttributeValue(attribute));
                });
        MagicData data = new MagicData(true);
        if (!spell.checkPreCastConditions(impact.level(), level, stand, data))
            return;
        data.initiateCast(spell, level, SpellGunTuning.CHANNEL_TICKS, CastSource.SCROLL, "");
        spell.onServerPreCast(impact.level(), level, stand, data);
        beat(stand, spell, level, data, 0);
    }

    private static void beat(ArmorStand stand, AbstractSpell spell, int level, MagicData data, int tick) {
        if (tick >= SpellGunTuning.CHANNEL_TICKS) {
            spell.onServerCastComplete(stand.level(), level, stand, data, false);
            return;
        }
        if (tick % SpellGunTuning.CHANNEL_STEP == 0)
            spell.onCast(stand.level(), level, stand, CastSource.SCROLL, data);
        spell.onServerCastTick(stand.level(), level, stand, data);
        Later.in(1, () -> beat(stand, spell, level, data, tick + 1));
    }

    private static void credit(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof ArmorStand stand && stand.getPersistentData().hasUUID(STAND_IN)
                && stand.level().getPlayerByUUID(stand.getPersistentData().getUUID(STAND_IN)) instanceof ServerPlayer shooter)
            event.getEntity().setLastHurtByPlayer(shooter);
    }
}
