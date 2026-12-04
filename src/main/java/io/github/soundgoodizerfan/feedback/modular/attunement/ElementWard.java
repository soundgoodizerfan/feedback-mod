// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Resistance as worn armour gives it: a damage type tagged {@code feedback:element/<element>} (or {@code <element>_mirror}) is taken down
 * by each modular armour piece whose plate material holds the opposing side, or is null to the element.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ElementWard {

    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ElementWard() {
    }

    private static TagKey<DamageType> tag(AttunementElement element, boolean mirror) {
        return TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/" + element.getSerializedName() + (mirror ? "_mirror" : "")));
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide)
            return;
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                if (!event.getSource().is(tag(element, mirror)))
                    continue;
                float cut = cut(wearer, element, mirror);
                if (cut > 0f) {
                    Feedback.LOGGER.debug("element ward: {} {} against {} takes {} off {}", element.getSerializedName(), mirror ? "mirror" : "written",
                            wearer.getName().getString(), cut, event.getAmount());
                    event.setAmount(event.getAmount() * (1f - cut));
                }
                return;
            }
    }

    /** The share of a spell of that side the worn armour takes off. */
    public static float cut(LivingEntity wearer, AttunementElement element, boolean mirror) {
        Map<ResourceLocation, Material> materials = MaterialIngredient.materialsNow();
        float total = 0f;
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack stack = wearer.getItemBySlot(slot);
            ModularDesign design = ModularStacks.design(stack);
            ModularDesign.Part plate = design == null ? null : design.part("P");
            Material material = plate == null ? null : materials.get(plate.material());
            if (material != null)
                total += ModularTuning.WARD_PER_PIECE * strength(material, element, mirror, materials);
        }
        return Math.min(ModularTuning.WARD_MOST, total);
    }

    /** 0 to 1: a null material fully, else how far its opposing side stands above the least a material derives. */
    private static float strength(Material material, AttunementElement element, boolean mirror, Map<ResourceLocation, Material> materials) {
        if (material.nullElements().contains(element))
            return 1f;
        float over = AttunementField.capacity(material, element, !mirror, materials) - ModularTuning.ATTUNE_DERIVED_MIN;
        return Math.max(0f, Math.min(1f, over / (ModularTuning.ATTUNE_DERIVED_MAX - ModularTuning.ATTUNE_DERIVED_MIN)));
    }
}
