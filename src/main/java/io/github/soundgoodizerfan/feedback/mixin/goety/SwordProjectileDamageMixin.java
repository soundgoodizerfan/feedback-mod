// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import net.minecraft.world.entity.projectile.ItemSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Sword Focus's thrown sword hits for what a sword's item class says, else a flat figure. Here a modular sword hits for its build's own
 * damage, less the bare hand's 1, as Goety counts any other sword.
 *
 * <p>Taken from Goety (MIT part): the class, {@code onHitEntity} and its default figure as an injection point (3.2.4; {@code require = 0} so
 * a change only loses the hook). Rejected: that figure.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.projectiles.SwordProjectile", remap = false)
public abstract class SwordProjectileDamageMixin {

    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "CONSTANT", args = "floatValue=6.0"), require = 0)
    private float feedback$buildDamage(float original) {
        ModularFigures figures = ModularStacks.figures(((ItemSupplier) this).getItem());
        return figures == null ? original : figures.get(Fig.DAMAGE) - 1f;
    }
}
