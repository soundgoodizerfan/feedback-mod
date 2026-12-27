// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Witch's Cauldron asks the block below it for fire by class. Here the temperature that reaches it answers instead: it works over
 * anything that boils water, and it warms up and draws its souls faster the hotter that is ({@link ForeignHeat#boilRate}).
 *
 * <p>Taken from Goety (MIT part): the names {@code checkFire}, {@code tick}, {@code heatTime} and {@code drainSouls} as injection points. Rejected: its block class test.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.blocks.entities.BrewCauldronBlockEntity", remap = false)
public abstract class CauldronFireMixin extends BlockEntity {

    protected CauldronFireMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Steps of work this tick: none, one or two, spread so they add up to the boiling rate. */
    @Unique
    private int feedback$beats;

    @Inject(method = "checkFire", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$boils(CallbackInfoReturnable<Boolean> cir) {
        Level level = getLevel();
        if (level != null) {
            ForeignHeat.took("Goety Witch's Cauldron");
            feedback$beats = ForeignHeat.beats(level.getGameTime(), ForeignHeat.boilRate(level, getBlockPos()));
            cir.setReturnValue(ForeignHeat.boils(level, getBlockPos()));
        }
    }

    /** The read in {@code ++heatTime}: Goety adds its one after this, and is hot only at exactly 100, so it never passes that. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD",
            target = "Lcom/Polarice3/Goety/common/blocks/entities/BrewCauldronBlockEntity;heatTime:I", opcode = Opcodes.GETFIELD, ordinal = 0), require = 0)
    private int feedback$warms(int heatTime) {
        return Math.min(99, heatTime + feedback$beats - 1);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/blocks/entities/BrewCauldronBlockEntity;drainSouls()V"), require = 0)
    private void feedback$draws(@Coerce BlockEntity self, Operation<Void> original) {
        for (int i = 0; i < feedback$beats; i++)
            original.call(self);
    }
}
