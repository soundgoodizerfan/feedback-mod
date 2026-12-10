// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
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
 * What a null material does unwritten: a magic damage type tagged {@code feedback:element/<element>} (or {@code <element>_mirror}) is
 * taken down by each modular armour piece whose plate material is null to the element. Types also tagged {@code feedback:element/mundane}
 * (fire, frost, lightning and the like of the plain world) are left alone.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ElementWard {

    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ElementWard() {
    }

    private static TagKey<DamageType> tag(AttunementElement element, boolean mirror) {
        return TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/" + element.getSerializedName() + (mirror ? "_mirror" : "")));
    }

    private static final TagKey<DamageType> MUNDANE = TagKey.create(Registries.DAMAGE_TYPE, Feedback.id("element/mundane"));

    /**
     * The element side a magic damage source belongs to: its tagged side, Thelema (Moros' mirror) when magic carries no element tag,
     * empty for the mundane fire, frost and lightning of the plain world.
     */
    public static java.util.Optional<io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide> sideOf(net.minecraft.world.damagesource.DamageSource source) {
        if (source.is(MUNDANE))
            return java.util.Optional.empty();
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true})
                if (source.is(tag(element, mirror)))
                    return java.util.Optional.of(new io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide(element, mirror,
                            io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide.Source.ANY));
        return java.util.Optional.of(new io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide(AttunementElement.MOROS, true,
                io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide.Source.ANY));
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || event.getSource().is(MUNDANE))
            return;
        for (AttunementElement element : AttunementElement.values())
            for (boolean mirror : new boolean[] {false, true}) {
                if (!event.getSource().is(tag(element, mirror)))
                    continue;
                float cut = cut(wearer, element);
                if (cut > 0f) {
                    Feedback.LOGGER.debug("element ward: {} {} against {} takes {} off {}", element.getSerializedName(), mirror ? "mirror" : "written",
                            wearer.getName().getString(), cut, event.getAmount());
                    event.setAmount(event.getAmount() * (1f - cut));
                }
                return;
            }
    }

    /** The share of a spell of either side of {@code element} the worn armour takes off. */
    public static float cut(LivingEntity wearer, AttunementElement element) {
        Map<ResourceLocation, Material> materials = MaterialIngredient.materialsNow();
        float total = 0f;
        for (EquipmentSlot slot : ARMOUR) {
            ItemStack stack = wearer.getItemBySlot(slot);
            GearBuild design = ModularStacks.build(stack);
            GearBuild.Fill plate = design == null ? null : design.fill("plate");
            Material material = plate == null ? null : materials.get(GearBake.main(plate, GearData.known()));
            if (material != null && AttunementField.isNull(material, element, materials))
                total += ModularTuning.WARD_PER_PIECE;
        }
        // a worn jewel whose main part is null to the element wards at half a piece of armour: jewellery is no second set
        for (ItemStack jewel : GearKinds.jewels(wearer)) {
            GearBuild design = ModularStacks.build(jewel);
            GearType type = design == null ? null : GearData.known().types().get(design.type());
            GearBuild.Fill main = type == null ? null : design.fill(type.primary());
            Material material = main == null ? null : materials.get(GearBake.main(main, GearData.known()));
            if (material != null && AttunementField.isNull(material, element, materials))
                total += ModularTuning.WARD_PER_PIECE / 2f;
        }
        return Math.min(ModularTuning.WARD_MOST, total);
    }
}
