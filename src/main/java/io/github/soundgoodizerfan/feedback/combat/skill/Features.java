// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * What a weapon skill needs the thing in hand to have: a physical feature read off the build, never a shape's name
 * standing for an ability. A style's skill names one in {@code needs_feature}.
 */
public final class Features {

    private Features() {
    }

    /** Whether {@code who} holds something with {@code feature} (a shield in either hand, the rest in the main hand). */
    public static boolean has(LivingEntity who, String feature) {
        ItemStack main = who.getMainHandItem();
        return switch (feature) {
            case "revolver" -> revolver(main);
            case "hook" -> hook(main);
            case "blade" -> "blade".equals(io.github.soundgoodizerfan.feedback.combat.hit.WeaponProfile.shape(main)) && !ModularStacks.broken(main);
            case "shield" -> shield(main) || shield(who.getOffhandItem());
            case "staff" -> staff(main);
            default -> false;
        };
    }

    public static boolean staff(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && type.behaviour().equals("staff") && !ModularStacks.broken(stack);
    }

    /** A staff with a focus at either end. */
    public static boolean focused(ItemStack stack) {
        if (!staff(stack))
            return false;
        return io.github.soundgoodizerfan.feedback.modular.bake.MagicGear.focused(ModularStacks.build(stack), GearData.known());
    }

    /** A hammer and a cylinder: what can be fanned. */
    public static boolean revolver(ItemStack gun) {
        return gun.getItem() instanceof GunItem
                && GunSpec.of(gun).map(s -> s.layout().feed() == GunLayout.Feed.CYLINDER).orElse(false);
    }

    /** Anything that catches behind an edge: a bearded axe, a war pick's beak, a barbed point. */
    public static boolean hook(ItemStack weapon) {
        return face(weapon, p -> p.variant().equals("bearded") || p.variant().equals("war_pick") || p.axis("barb", 0f) >= 1f);
    }

    public static boolean shield(ItemStack stack) {
        GearBuild d = ModularStacks.build(stack);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && type.behaviour().equals("shield") && !ModularStacks.broken(stack);
    }

    private static boolean face(ItemStack weapon, Predicate<GearBuild.Fill> test) {
        GearBuild d = ModularStacks.build(weapon);
        GearType type = d == null ? null : GearData.known().types().get(d.type());
        return type != null && !type.heads().isEmpty() && !ModularStacks.broken(weapon)
                && type.heads().stream().map(d::fill).anyMatch(p -> p != null && p.state(GearHead.SPENT, 0f) <= 0f && test.test(p));
    }
}
