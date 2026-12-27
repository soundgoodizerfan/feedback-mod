// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import java.util.function.Predicate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignTools;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Sword Focus throws a sword it knows by item class or tag, which no modular tool is. Here a build that cuts as a sword counts too.
 *
 * <p>Taken from Goety (MIT part): the class, {@code conditionsMet}, {@code SpellResult} and their predicate call as injection points (3.2.4;
 * {@code require = 0} so a rename only loses the hook). Rejected: its item tests.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.magic.spells.SwordSpell", remap = false)
public abstract class SwordFocusMixin {

    @WrapOperation(method = {"conditionsMet", "SpellResult"},
            at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"), require = 0)
    private boolean feedback$sword(Predicate<Object> test, Object stack, Operation<Boolean> original) {
        return original.call(test, stack) || stack instanceof ItemStack s && ForeignTools.sword(s, "Goety Sword Focus");
    }
}
