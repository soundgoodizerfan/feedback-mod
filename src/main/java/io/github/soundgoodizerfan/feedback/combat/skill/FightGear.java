// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.suit.SuitBlades;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What the gear of {@code FightCasts} has to have. {@link Features} asks here for what it does not know itself. */
final class FightGear {

    /** STAND-INS: the least copper and tin by share that make a bronze or bell metal, which rings. */
    private static final float RING_COPPER = 0.6f, RING_TIN = 0.05f, RING_BOTH = 0.9f;
    private static final ResourceLocation COPPER = ResourceLocation.fromNamespaceAndPath("feedback", "copper"),
            TIN = ResourceLocation.fromNamespaceAndPath("feedback", "tin");

    private FightGear() {
    }

    /** {@link Features#has}, on either side. */
    static boolean has(LivingEntity who, String feature) {
        if (!(who instanceof Player p))
            return false;
        return switch (feature) {
            case "gun_mount" -> SuitMounts.armed(p);
            case "suit_blades" -> SuitBlades.fitted(SuitMounts.glove(p));
            case "spring_legs" -> spring(p.getItemBySlot(EquipmentSlot.FEET)) || spring(p.getItemBySlot(EquipmentSlot.LEGS));
            case "suit_mask" -> mask(p.getItemBySlot(EquipmentSlot.CHEST));
            case "spurs" -> spurs(p.getItemBySlot(EquipmentSlot.FEET));
            case "bandolier" -> bandolier(ModularBackpack.wornStack(p));
            case "ringing_guard" -> rings(Features.struck(p)) || ringingShield(p.getMainHandItem()) || ringingShield(p.getOffhandItem());
            default -> false;
        };
    }

    /** {@link Features#carries}. */
    static boolean carries(ItemStack stack, String feature) {
        return switch (feature) {
            case "gun_mount" -> SuitMounts.holdsGun(stack);
            case "suit_blades" -> SuitBlades.fitted(stack) || module(stack, SuitModules.BLADE);
            case "spring_legs" -> spring(stack);
            case "suit_mask" -> mask(stack) || module(stack, SuitModules.MASK);
            case "spurs" -> spurs(stack);
            case "bandolier" -> bandolier(stack);
            case "ringing_guard" -> rings(stack) || ringingShield(stack);
            default -> false;
        };
    }

    private static ModularFigures figures(ItemStack stack) {
        return stack.isEmpty() || ModularStacks.broken(stack) ? null : ModularStacks.figures(stack);
    }

    private static boolean spring(ItemStack piece) {
        ModularFigures f = figures(piece);
        return f != null && f.get(Fig.SPRING_POW) > 0f;
    }

    private static boolean mask(ItemStack chest) {
        ModularFigures f = figures(chest);
        GearBuild d = f == null ? null : ModularStacks.build(chest);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        if (type == null || !type.equip().equals("chest"))
            return false;
        for (int i = 0; i < Fig.ATTACHMENTS; i++)
            if (Math.round(f.get(Fig.att(i))) == SuitModules.MASK && f.get(Fig.pow(i)) > 0f)
                return true;
        return false;
    }

    /** A loose module of {@code mechanism}. */
    private static boolean module(ItemStack stack, int mechanism) {
        ModularFigures f = figures(stack);
        GearBuild d = f == null ? null : ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && type.behaviour().equals("held_module") && Math.round(f.get(Fig.SUIT_ATT_1)) == mechanism;
    }

    private static boolean spurs(ItemStack boots) {
        GearBuild d = ModularStacks.build(boots);
        return d != null && d.fill("spurs") != null && !ModularStacks.broken(boots);
    }

    private static boolean bandolier(ItemStack pack) {
        return !pack.isEmpty() && !ModularStacks.broken(pack) && ModularBackpack.fitted(pack, ModularBackpack.BANDOLIER);
    }

    /** A weapon whose guard is of a metal that rings. */
    private static boolean rings(ItemStack weapon) {
        GearBuild d = ModularStacks.build(weapon);
        GearBuild.Fill guard = d == null ? null : d.fill("guard");
        return guard != null && !ModularStacks.broken(weapon)
                && rings(MaterialIngredient.materialsNow().get(GearBake.main(guard, GearData.known())));
    }

    private static boolean ringingShield(ItemStack shield) {
        return Features.shield(shield) && rings(Boot.wearingMaterial(shield));
    }

    /** An alloy of copper and tin, by what it is made of. */
    private static boolean rings(Material m) {
        if (m == null)
            return false;
        var made = m.get(MaterialFacets.COMPOSITION);
        float copper = made.getOrDefault(COPPER, 0f), tin = made.getOrDefault(TIN, 0f);
        return copper >= RING_COPPER && tin >= RING_TIN && copper + tin >= RING_BOTH;
    }
}
