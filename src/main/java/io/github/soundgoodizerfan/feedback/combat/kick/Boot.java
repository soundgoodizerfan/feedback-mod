// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularConvert;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the foot is shod in, and what it meets: the two hardnesses that decide whether a kick hurts the kicker, and
 * the mass that rides at the end of the leg. Both come from materials: a modular piece's baked mass and its plate's
 * hardness; a vanilla piece is read as the modular piece it converts to.
 *
 * @param mass     {@code Mu} on the foot, 0 bare
 * @param hardness {@code St} between the foot and what it strikes
 */
public record Boot(float mass, float hardness) {

    static Boot of(LivingEntity wearer) {
        ItemStack stack = wearer.getItemBySlot(EquipmentSlot.FEET);
        if (!(stack.getItem() instanceof ArmorItem armour))
            return new Boot(0f, KickTuning.FOOT_HARDNESS);
        ItemStack read = modular(stack);
        ModularFigures figures = ModularStacks.figures(read);
        float mass = figures != null ? figures.get(ModularFigures.Fig.MASS)
                : io.github.soundgoodizerfan.feedback.combat.gear.WornLoad.of(stack);
        // A spent boot still weighs what it did, and keeps the foot off nothing.
        return new Boot(mass, ModularStacks.broken(stack) ? KickTuning.FOOT_HARDNESS
                : Math.max(KickTuning.FOOT_HARDNESS, plate(read)));
    }

    /** {@code stack} as a modular piece: itself, or what a convertible vanilla piece becomes. */
    private static ItemStack modular(ItemStack stack) {
        return ModularStacks.build(stack) != null ? stack : ModularConvert.convert(stack.copy(), 0L, false);
    }

    /**
     * The hardness of the material of the part of {@code stack} that takes the blows, in {@code St}; for a piece with no
     * design, the stand-in by its armour points; 0 for anything else.
     */
    private static float plate(ItemStack stack) {
        Material material = wearingMaterial(stack);
        if (material != null)
            return material.hardness().value();
        return stack.getItem() instanceof ArmorItem armour ? armour.getDefense() * KickTuning.UNKNOWN_HARDNESS_PER_ARMOUR : 0f;
    }

    /** The main material of the part of the modular {@code stack} that takes the blows, or null for one with no design. */
    public static Material wearingMaterial(ItemStack stack) {
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        GearBuild design = ModularStacks.build(stack);
        GearType type = design == null ? null : data.types().get(design.type());
        GearBuild.Fill part = type == null ? null : design.fill(type.wearing());
        return part == null ? null : MaterialIngredient.materialsNow().get(io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(part, data));
    }

    /** How hard {@code target} is where a kick lands: its raised shield, else its leg and chest armour, else its own body. */
    public static float struck(LivingEntity target) {
        float hardness = target.getType().is(FTags.HARD_BODIED) ? KickTuning.HARD_BODY_HARDNESS : 0f;
        if (target.isBlocking())
            return Math.max(hardness, plate(modular(target.getUseItem())));
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS}) {
            ItemStack worn = target.getItemBySlot(slot);
            if (worn.getItem() instanceof ArmorItem)
                hardness = Math.max(hardness, plate(modular(worn)));
        }
        return hardness;
    }

    /** How hard a block is to the foot, from its breaking hardness; the soft ones are nothing to it. */
    public static float struck(Level level, BlockState state, BlockPos pos) {
        if (state.is(FTags.SOFT_TO_KICK))
            return 0f;
        float breaking = state.getDestroySpeed(level, pos);
        return breaking < 0 ? KickTuning.BLOCK_HARDNESS_MAX
                : Math.min(KickTuning.BLOCK_HARDNESS_MAX, breaking * KickTuning.ST_PER_BLOCK_HARDNESS);
    }
}
