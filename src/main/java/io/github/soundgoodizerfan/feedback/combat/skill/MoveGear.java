// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.combat.cast.FollowTheBlade;
import io.github.soundgoodizerfan.feedback.combat.cast.Touch;
import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.suit.SuitModules;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** What the gear of {@code MoveCasts} has to have. {@link Features} asks here for what it does not know itself. */
public final class MoveGear {

    /** STAND-INS: the recoil, m/s of the gun, that counts as strong; the head size and blade width, cm, of a wide head; the hardness of a hard sole, St. */
    public static final float KICK_RECOIL = 3f, WIDE_HEAD = 17.5f, WIDE_BLADE = 5.5f, HARD_SOLE = 7f;

    private MoveGear() {
    }

    /** {@link Features#has}, on either side. */
    static boolean has(LivingEntity who, String feature) {
        return switch (feature) {
            case "rimmed_shield" -> rimmed(who.getMainHandItem()) || rimmed(who.getOffhandItem());
            case "cold_boots" -> cold(who);
            case "blast_sole" -> hardSole(who.getItemBySlot(EquipmentSlot.FEET));
            case "kicking_gun" -> kicking(who.getMainHandItem()) && GunAmmo.count(who.getMainHandItem()) > 0;
            case "long_haft" -> haft(Features.struck(who)) >= 2;
            case "claws" -> who instanceof Player p && claws(p);
            case "spring_boots" -> sprung(who.getItemBySlot(EquipmentSlot.FEET));
            case "ender_weapon" -> ender(Features.struck(who)) || FollowTheBlade.out(who) != null;
            case "drill" -> drill(who.getMainHandItem());
            case "broad_blade" -> broad(Features.struck(who));
            default -> false;
        };
    }

    /** {@link Features#carries}. */
    static boolean carries(ItemStack stack, String feature) {
        return switch (feature) {
            case "rimmed_shield" -> rimmed(stack);
            case "cold_boots" -> boots(stack) && chilling(stack);
            case "blast_sole" -> hardSole(stack);
            case "kicking_gun" -> kicking(stack);
            case "long_haft" -> haft(stack) >= 2;
            case "claws" -> clawed(stack);
            case "spring_boots" -> sprung(stack);
            case "ender_weapon" -> ender(stack);
            case "drill" -> drill(stack);
            case "broad_blade" -> broad(stack);
            default -> false;
        };
    }

    private static boolean any(ItemStack stack, Predicate<Material> test) {
        GearBuild d = ModularStacks.build(stack);
        if (d == null)
            return false;
        var materials = MaterialIngredient.materialsNow();
        return d.fills().stream().flatMap(f -> f.materials().values().stream()).map(materials::get)
                .anyMatch(m -> m != null && test.test(m));
    }

    /** A shield whose rim is metal. */
    public static boolean rimmed(ItemStack stack) {
        if (!Features.shield(stack))
            return false;
        GearBuild.Fill rim = ModularStacks.build(stack).fill("rim");
        Material m = rim == null ? null : MaterialIngredient.materialsNow().get(GearBake.main(rim, GearData.known()));
        return m != null && m.kind().orElse(null) == Material.Kind.METAL;
    }

    private static GearType type(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        return d == null || ModularStacks.broken(stack) ? null : GearData.known().types().get(d.type());
    }

    private static boolean boots(ItemStack stack) {
        GearType type = type(stack);
        return type != null && type.equip().equals("feet");
    }

    private static boolean chilling(ItemStack stack) {
        return any(stack, m -> m.get(MaterialFacets.PERKS).containsKey(Material.Perk.CHILL));
    }

    /** Boots colder than freezing, or with a material in them that is cold of itself. */
    private static boolean cold(LivingEntity who) {
        ItemStack stack = who.getItemBySlot(EquipmentSlot.FEET);
        return !stack.isEmpty() && !ModularStacks.broken(stack)
                && (chilling(stack) || ItemHeat.get(stack, who.level()).value() < AmbientTable.FREEZING_TU);
    }

    /** Boots with a sole plate or plating, or whose own plate is hard. */
    private static boolean hardSole(ItemStack stack) {
        if (!boots(stack))
            return false;
        GearBuild d = ModularStacks.build(stack);
        if (d.fill("sole_plate") != null || d.fill("module_plating") != null)
            return true;
        Material plate = Boot.wearingMaterial(stack);
        return plate != null && plate.hardness().value() >= HARD_SOLE;
    }

    private static boolean sprung(ItemStack stack) {
        return boots(stack) && (ModularStacks.build(stack).fill("module_spring") != null || SuitModules.has(stack, SuitModules.SPRING));
    }

    private static boolean kicking(ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem) || ModularStacks.broken(stack) || ModularStacks.figures(stack) == null)
            return false;
        GunFigures f = GunItem.figures(stack);
        return f != null && f.recoilSpeed() >= KICK_RECOIL;
    }

    /** How many pieces of haft {@code stack} is built with; a staff's rod is long of itself. */
    public static int haft(ItemStack stack) {
        GearType type = type(stack);
        if (type == null)
            return 0;
        if (type.behaviour().equals("staff"))
            return 2;
        if (!type.behaviour().equals("swung"))
            return 0;
        return ModularStacks.build(stack).sockets().getOrDefault("haft", java.util.List.of()).size();
    }

    private static boolean feature(ItemStack stack, String feature) {
        if (type(stack) == null)
            return false;
        GearData data = GearData.known();
        for (GearBuild.Fill fill : ModularStacks.build(stack).fills()) {
            var part = data.parts().get(fill.part());
            if (part != null && (part.features().contains(feature)
                    || GearBake.variant(part, fill.variant()).map(v -> v.features().contains(feature)).orElse(false)))
                return true;
        }
        return false;
    }

    /** Talons, clawed gloves, or an ice axe's head. */
    private static boolean clawed(ItemStack stack) {
        GearType type = type(stack);
        return type != null && (feature(stack, "talons") || feature(stack, "ice_axe")
                || ModularStacks.build(stack).fills().stream().anyMatch(f -> f.variant().equals("claws")));
    }

    private static boolean claws(Player p) {
        return clawed(p.getItemBySlot(EquipmentSlot.FEET)) || clawed(Touch.glove(p))
                || clawed(p.getItemInHand(InteractionHand.MAIN_HAND)) || clawed(p.getItemInHand(InteractionHand.OFF_HAND));
    }

    /** A melee weapon with a spatial material in it, or one that steps a body elsewhere, as ender pearl does. */
    public static boolean ender(ItemStack stack) {
        GearType type = type(stack);
        return type != null && (type.behaviour().equals("swung") || type.behaviour().equals("staff"))
                && any(stack, m -> m.traits().contains(Material.Trait.SPATIAL) || m.get(MaterialFacets.PERKS).containsKey(Material.Perk.BLINK));
    }

    /** A hand drill that also has a head that digs. */
    private static boolean drill(ItemStack stack) {
        if (type(stack) == null)
            return false;
        var heads = GearHead.of(ModularStacks.build(stack), GearData.known());
        return heads.stream().anyMatch(h -> !h.spent() && h.kind().equals("drill_tip"))
                && heads.stream().flatMap(h -> h.mines().stream()).anyMatch(m -> m.tag().equals(BlockTags.MINEABLE_WITH_SHOVEL.location())
                        || m.tag().equals(BlockTags.MINEABLE_WITH_PICKAXE.location()));
    }

    /** A shovel, a wide blade, or a large head of an axe, a hoe or a hammer. */
    private static boolean broad(ItemStack stack) {
        if (ModularStacks.broken(stack))
            return false;
        if (type(stack) == null)
            return stack.is(ItemTags.SHOVELS);
        GearBuild d = ModularStacks.build(stack);
        for (GearHead h : GearHead.of(d, GearData.known())) {
            GearBuild.Fill fill = d.fill(h.socket());
            if (h.spent() || fill == null)
                continue;
            if (switch (h.kind()) {
                case "shovel_head" -> true;
                case "blade" -> fill.axes().getOrDefault("width", 0f) > WIDE_BLADE;
                case "axe_head", "hoe_head", "hammer_head" -> fill.axes().getOrDefault("head_size", 0f) > WIDE_HEAD;
                default -> false;
            })
                return true;
        }
        return false;
    }
}
