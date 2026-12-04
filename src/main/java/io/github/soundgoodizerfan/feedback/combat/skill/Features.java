// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunLayout;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * What a weapon skill needs the thing in hand to have: a physical feature read off the build, never a shape's name
 * standing for an ability. A tree node names one in {@code needs_feature}.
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
            case "blade" -> ModularFaces.shape(main) == ModularType.Family.BLADE && !ModularStacks.broken(main);
            case "shield" -> shield(main) || shield(who.getOffhandItem());
            case "staff" -> staff(main);
            default -> false;
        };
    }

    public static boolean staff(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        return type != null && type.family() == ModularType.Family.STAFF && !ModularStacks.broken(stack);
    }

    /** A staff with a focus head on it. */
    public static boolean focused(ItemStack stack) {
        if (!staff(stack))
            return false;
        ModularDesign d = ModularStacks.design(stack);
        return ModularTypes.known(d.type()).roles().entrySet().stream()
                .anyMatch(r -> r.getValue().name().equals("focus") && d.part(r.getKey()) != null);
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
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        return type != null && type.family() == ModularType.Family.SHIELD && !ModularStacks.broken(stack);
    }

    private static boolean face(ItemStack weapon, Predicate<ModularDesign.Part> test) {
        ModularDesign d = ModularStacks.design(weapon);
        return d != null && ModularFaces.hafted(d) && !ModularStacks.broken(weapon)
                && ModularFaces.faces(d).stream().anyMatch(p -> !ModularFaces.spent(p) && test.test(p));
    }
}
