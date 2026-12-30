// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.kick.Boot;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import net.minecraft.core.Direction;

/** The ground a shield rides and what it does to the ride, read alike by the server and the surfer's own client. */
public final class Surfing {

    private Surfing() {
    }

    /**
     * What is underfoot.
     *
     * @param friction what the shield meets, already slicker for ground that gives way
     * @param hard     whether it is ground that wears a shield and throws sparks
     * @param st       its hardness to what strikes it
     */
    public record Ground(BlockState state, BlockPos pos, float friction, boolean hard, St st) {
    }

    /** The hand the surf flag names. */
    public static InteractionHand hand(int flag) {
        return flag == 1 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    public static Ground under(LivingEntity who) {
        var level = who.level();
        // A thin cover at the feet (snow layers, a carpet) or what the feet are sunk in is the ground; else the block that holds them up.
        BlockPos pos = BlockPos.containing(who.getX(), who.getY() + 0.03, who.getZ());
        BlockState state = level.getBlockState(pos);
        VoxelShape shape = state.isAir() ? null : state.getShape(level, pos);
        if (shape == null || shape.isEmpty() || !state.is(FTags.LOOSE_GROUND) && shape.max(Direction.Axis.Y) > who.getY() - pos.getY() + 0.2) {
            pos = who.getBlockPosBelowThatAffectsMyMovement();
            state = level.getBlockState(pos);
        }
        float slip = state.getFriction(level, pos, who);
        float slipFriction = Mth.clamp((1f - slip) * DefenceTuning.SURF_SLIP_TO_FRICTION, 0f, 1f);
        Item item = state.getBlock().asItem();
        // Material lookups are memoised by item and dropped when the material table is replaced.
        float friction = item == Items.AIR ? slipFriction
                : MaterialIngredient.locate(item).map(m -> ModularBake.friction(m.material())).orElse(slipFriction);
        if (slip > DefenceTuning.SURF_SLIP)
            friction = Math.min(friction, slipFriction);
        boolean loose = state.is(FTags.LOOSE_GROUND);
        if (loose)
            friction *= DefenceTuning.SURF_LOOSE_SHARE;
        float st = state.isAir() ? 0f : Boot.struck(level, state, pos);
        boolean hard = !loose && friction > DefenceTuning.SURF_SLICK_FRICTION && st > 0f;
        return new Ground(state, pos, friction, hard, new St(st));
    }

    public static float faceFriction(ItemStack shield) {
        Material face = Boot.wearingMaterial(shield);
        return face == null ? (float) DefenceTuning.SURF_FACE_BASE : ModularBake.friction(face);
    }

    /** Blocks a tick the ride loses each tick on flat ground of {@code ground} friction with a face of {@code face} friction. */
    public static double drag(float ground, float face) {
        return DefenceTuning.SURF_DRAG_FLOOR + (DefenceTuning.SURF_FACE_BASE + face)
                * (DefenceTuning.SURF_DRAG_LINE * ground + DefenceTuning.SURF_DRAG_CUBE * ground * ground * ground);
    }

    /** {@code speed} after losing {@code drop} blocks of height (negative: climbing), never gaining past the top speed. */
    public static double slope(double speed, double drop) {
        double h = Mth.clamp(drop, -DefenceTuning.SURF_DROP_MOST, DefenceTuning.SURF_DROP_MOST);
        double after = Math.sqrt(Math.max(0, speed * speed + 2 * DefenceTuning.SURF_FALL * h));
        return h > 0 ? Math.min(after, Math.max(speed, DefenceTuning.SURF_TOP)) : after;
    }
}
