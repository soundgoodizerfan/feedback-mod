// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.trait.GrantPerks;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Material.Perk;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.effect.ImmolateEffect;
import io.redspace.ironsspellbooks.entity.spells.thrown_spear.ThrownSpear;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * Iron's Spells relic builds act through Iron's own code: a part whose material carries a spell perk gives the stack Iron's spell container
 * (so its mana, cooldown, casting and settings are Iron's), the gale throws Iron's spear, and a chest piece with {@code immolate} adds
 * Iron's immolate stacks. Spells have no machine reading.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): spell
 * ids and the levels its own weapons hold them at, {@code SpellRegistry.getSpell}, {@code ISpellContainer.createImbuedContainer}/{@code set},
 * {@code ThrownSpear}, {@code ImmolateEffect.addImmolateStack} and the fire magic damage type. Rejected: re-implementing any spell or
 * effect, and all code, assets and figures.
 */
public final class IronsRelics {

    private record Held(ResourceLocation spell, int level) {
    }

    private static final Map<Perk, Held> SPELLS = new LinkedHashMap<>();
    static {
        SPELLS.put(Perk.HELLFIRE, new Held(ResourceLocation.parse("irons_spellbooks:raise_hell"), 3));
        SPELLS.put(Perk.SKULLFIRE, new Held(ResourceLocation.parse("irons_spellbooks:wither_skull"), 8));
        SPELLS.put(Perk.RIME, new Held(ResourceLocation.parse("irons_spellbooks:frostbite"), 3));
        SPELLS.put(Perk.VOLT, new Held(ResourceLocation.parse("irons_spellbooks:volt_strike"), 5));
    }

    private static final ResourceLocation FIRE_MAGIC = ResourceLocation.parse("irons_spellbooks:fire_magic");

    private IronsRelics() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(IronsRelics::burn);
    }

    /** A build holding a spell part gets that spell if its stack has no container yet. A found item's own container stays. */
    public static void imbue(ItemStack stack, GearBuild build) {
        if (ISpellContainer.isSpellContainer(stack))
            return;
        GearData data = GearData.known();
        for (GearBuild.Fill part : build.fills()) {
            Material m = MaterialTable.get().materials().get(GearBake.main(part, data));
            if (m == null)
                continue;
            for (var e : SPELLS.entrySet()) {
                if (!m.get(MaterialFacets.PERKS).containsKey(e.getKey()))
                    continue;
                AbstractSpell spell = SpellRegistry.getSpell(e.getValue().spell());
                ISpellContainer.set(stack, ISpellContainer.createImbuedContainer(spell, e.getValue().level(), stack));
                Feedback.LOGGER.debug("irons: gave a build the spell {}", e.getValue().spell());
                return;
            }
        }
    }

    public static void throwSpear(ServerPlayer player, ItemStack weapon) {
        ThrownSpear thrown = new ThrownSpear(player.level(), weapon.copyWithCount(1), player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        thrown.setOwner(player);
        thrown.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 2.5f, 0.5f);
        thrown.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        player.level().addFreshEntity(thrown);
    }

    private static void burn(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity wearer) || wearer == event.getEntity()
                || !event.getSource().typeHolder().unwrapKey().map(k -> k.location().equals(FIRE_MAGIC)).orElse(false)
                || GrantPerks.level(wearer.getItemBySlot(EquipmentSlot.CHEST), Perk.IMMOLATE) <= 0)
            return;
        ImmolateEffect.addImmolateStack(event.getEntity(), wearer);
    }
}
