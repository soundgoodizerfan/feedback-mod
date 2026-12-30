// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.core.hazard.HotContact;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.potion.Smear;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import top.theillusivec4.curios.api.CuriosApi;

/**
 * What does the touching in a cast. The piece is the stack as worn or held, so what a cast spends or cools stays on it.
 *
 * @param piece   the stack that meets the body or the ground; empty for bare skin.
 * @param sticky  whether its surface holds what it touches.
 * @param springy whether its surface throws back what it touches.
 */
public record Touch(ItemStack piece, boolean sticky, boolean springy) {

    /** The glove worn in the Curios {@code hands} slot, else the bare hand. */
    public static Touch hands(Player player) {
        return of(glove(player));
    }

    /** The worn glove itself, empty for bare hands. */
    public static ItemStack glove(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof ModularGlove))
                .map(found -> found.stack()).orElse(ItemStack.EMPTY);
    }

    /** What the player strikes with. */
    public static Touch weapon(Player player) {
        return of(Features.struck(player));
    }

    /** The boots. */
    public static Touch feet(Player player) {
        return of(player.getItemBySlot(EquipmentSlot.FEET));
    }

    /** What a guard is held with: a shield, else the weapon. */
    public static Touch guard(Player player) {
        ItemStack shield = shield(player);
        return of(shield.isEmpty() ? Features.struck(player) : shield);
    }

    /** What a shoulder charge meets with: a shield, else the chestplate. */
    public static Touch body(Player player) {
        ItemStack shield = shield(player);
        return of(shield.isEmpty() ? player.getItemBySlot(EquipmentSlot.CHEST) : shield);
    }

    private static ItemStack shield(Player player) {
        for (InteractionHand hand : InteractionHand.values())
            if (Features.shield(player.getItemInHand(hand)))
                return player.getItemInHand(hand);
        return ItemStack.EMPTY;
    }

    /** A smear stands in for the piece's own material. */
    private static Touch of(ItemStack piece) {
        Smear smear = piece.get(FDataComponents.SMEAR.get());
        Material material = smear == null ? Boot.wearingMaterial(piece) : MaterialIngredient.materialsNow().get(smear.material());
        return new Touch(piece, Smear.sticky(material), Smear.springy(material));
    }

    /** The piece's temperature if it is hot to the touch, else null. */
    @Nullable
    public Tu heat(Level level) {
        return piece.isEmpty() ? null : ItemHeat.feltNoBarrel(piece, level);
    }

    /** What the piece's heat does to skin that meets it. */
    public HotContact.Band band(Level level) {
        Tu heat = heat(level);
        return heat == null ? HotContact.Band.NONE : HotContact.band(heat);
    }

    /** Spends one use of the smear, if there is one. Server side. */
    public void spend(Player player) {
        Smear smear = piece.get(FDataComponents.SMEAR.get());
        if (smear == null || player.level().isClientSide)
            return;
        if (smear.uses() <= 1)
            piece.remove(FDataComponents.SMEAR.get());
        else
            piece.set(FDataComponents.SMEAR.get(), new Smear(smear.material(), smear.uses() - 1));
    }

    /** Takes {@code amount} Tu out of the piece. Server side; a gun's barrel heat is left alone. */
    public void cool(Level level, float amount) {
        if (!level.isClientSide && !piece.isEmpty() && !(piece.getItem() instanceof GunItem))
            ItemHeat.drain(piece, level, amount);
    }
}
