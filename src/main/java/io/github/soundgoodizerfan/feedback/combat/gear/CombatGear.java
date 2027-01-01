// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.gear;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import top.theillusivec4.curios.api.CuriosApi;

/**
 * The one place the combat mechanics ask what an entity wears (implementation plan 2.8): the summed,
 * capped figures of its worn, whole modular curios, and the techniques they grant. The parry, the roll,
 * the stagger and the curio hazards call this; none of them reads Curios.
 *
 * <p>Read per use, never per tick: a parry press, a roll start, a stagger. The inventory walk is
 * a handful of slots.
 */
public final class CombatGear {

    /** What worn gear adds, already capped by {@link GearTuning} and {@code CurioTuning}. */
    public record Figures(float window, float joint, float rollDistance, float recoveryShave, float iFrames, float fist,
                          float heatKept, float fumeCut, float glareCut) {
        public static final Figures NONE = new Figures(0, 0, 0, 0, 0, 0, 0, 0, 0);

        /** Whole ticks added to the parry window. */
        public int windowTicks() {
            return Math.round(window);
        }

        /** Whole ticks off the roll's recovery; below nothing when gear snags. */
        public int recoveryTicks() {
            return Math.round(recoveryShave);
        }

        /** Whole ticks added to the roll's i-frames. */
        public int iFrameTicks() {
            return Math.round(iFrames);
        }
    }

    private CombatGear() {
    }

    /** Sum of every gear curio {@code who} wears, each figure capped. A broken piece gives nothing. */
    public static Figures of(LivingEntity who) {
        float window = 0, joint = 0, distance = 0, shave = 0, frames = 0, fist = 0, heat = 0, fume = 0, glare = 0;
        for (ItemStack stack : worn(who)) {
            fist += ModularGlove.fist(stack);
            ModularFigures f = stack.getItem() instanceof ModularCurio && !ModularStacks.broken(stack) ? ModularStacks.figures(stack) : null;
            if (f != null) {
                window += f.get(Fig.PARRY_WINDOW);
                joint += f.get(Fig.WEAPON_JOINT);
                distance += f.get(Fig.ROLL_DISTANCE);
                shave += f.get(Fig.ROLL_RECOVERY);
                frames += f.get(Fig.ROLL_DODGE);
                heat += f.get(Fig.HEAT_KEPT);
                // two scarves are no filter: the better one counts
                fume = Math.max(fume, f.get(Fig.FUME_CUT));
                glare = Math.max(glare, f.get(Fig.GLARE_CUT));
            }
        }
        glare = Math.max(glare, io.github.soundgoodizerfan.feedback.modular.trait.GlareBrim.cut(who));
        return new Figures(Math.min(window, GearTuning.MAX_WINDOW), Math.min(joint, GearTuning.MAX_JOINT),
                Math.min(distance, GearTuning.MAX_ROLL_DISTANCE),
                Math.max(-CurioTuning.MAX_RECOVERY_ADDED, Math.min(shave, GearTuning.MAX_RECOVERY_SHAVE)),
                Math.min(frames, GearTuning.MAX_I_FRAMES), Math.min(fist, GearTuning.MAX_FIST),
                Math.min(heat, CurioTuning.MAX_HEAT_KEPT), Math.min(fume, CurioTuning.MAX_FUME_CUT), Math.min(glare, 1f));
    }

    /** What {@code fig} adds up to over every whole curio {@code who} wears (no cap: the caller reads it as the one figure it is). */
    public static float sum(LivingEntity who, Fig fig) {
        float total = 0f;
        for (ItemStack stack : worn(who)) {
            ModularFigures f = stack.getItem() instanceof ModularCurio && !ModularStacks.broken(stack) ? ModularStacks.figures(stack) : null;
            if (f != null)
                total += f.get(fig);
        }
        return total;
    }

    /** Where an area effect of {@code who} is centred: the feet, or head height under a choker locket. */
    public static net.minecraft.world.phys.Vec3 areaCentre(LivingEntity who) {
        return sum(who, Fig.AREA_HEIGHT) > 0f ? who.getEyePosition() : who.position();
    }

    /** Multiplier on the reach of an area effect of {@code who}: a long locket chain widens it. */
    public static double areaReach(LivingEntity who) {
        return 1d + Math.min(CurioTuning.LOCKET_REACH, sum(who, Fig.AREA_REACH));
    }

    /** A use of what {@code fig} gives: the first worn whole curio that gives it takes a point of wear. */
    public static void wear(LivingEntity who, Fig fig) {
        if (who.level().isClientSide)
            return;
        for (ItemStack stack : worn(who)) {
            if (!(stack.getItem() instanceof ModularCurio) || ModularStacks.broken(stack))
                continue;
            ModularFigures f = ModularStacks.figures(stack);
            if (f != null && f.get(fig) > 0f) {
                stack.hurtAndBreak(ModularStacks.cap(stack, 1), (ServerLevel) who.level(), who, item -> { });
                return;
            }
        }
    }

    /** {@code who} used the cast {@code move}: if only a worn piece's part lends it, that piece takes the wear. */
    public static void wearLender(net.minecraft.server.level.ServerPlayer who, String move) {
        ItemStack stack = io.github.soundgoodizerfan.feedback.combat.skill.Skills.lender(who, move);
        if (!stack.isEmpty())
            stack.hurtAndBreak(ModularStacks.cap(stack, GearTuning.LENT_WEAR), who.serverLevel(), who, item -> { });
    }

    /** Every technique id any worn curio grants (its {@code feedback:grants} component). */
    public static Set<ResourceLocation> grants(LivingEntity who) {
        Set<ResourceLocation> out = new HashSet<>();
        for (ItemStack stack : worn(who)) {
            List<ResourceLocation> g = stack.get(FDataComponents.GRANTS.get());
            if (g != null)
                out.addAll(g);
        }
        return out;
    }

    public static boolean grants(LivingEntity who, ResourceLocation technique) {
        return grants(who).contains(technique);
    }

    /**
     * The worn curio that grants {@code technique} and is still whole (a gauntlet worn down to its last point
     * stops granting but is never destroyed), or empty.
     */
    public static ItemStack granting(LivingEntity who, ResourceLocation technique) {
        for (ItemStack stack : worn(who)) {
            List<ResourceLocation> g = stack.get(FDataComponents.GRANTS.get());
            boolean whole = !(stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1);
            if (whole && g != null && g.contains(technique))
                return stack;
        }
        return ItemStack.EMPTY;
    }

    /** The worn plated glove that is still whole, or empty: what a bare hand parries melee with. Never turns a projectile. */
    public static ItemStack platedGlove(LivingEntity who) {
        for (ItemStack stack : worn(who))
            if (ModularGlove.plated(stack) && !(stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1))
                return stack;
        return ItemStack.EMPTY;
    }

    /** A figure of the glove {@code who} wears (plated or not) as it stands now: 0 for no glove or a broken one. */
    public static float glove(LivingEntity who, Fig fig) {
        for (ItemStack stack : worn(who))
            if (stack.getItem() instanceof ModularGlove && !ModularStacks.broken(stack)) {
                ModularFigures f = ModularStacks.figures(stack);
                return f == null ? 0f : f.get(fig);
            }
        return 0f;
    }

    /** How well {@code who}'s hand holds on, 0 bare to 1 perfect: the glove's grip plus a powered grip actuator's. */
    public static float grip(LivingEntity who) {
        return Math.min(1f, glove(who, Fig.GRIP) + io.github.soundgoodizerfan.feedback.suit.SuitServer.handGrip(who));
    }

    public static List<ItemStack> worn(LivingEntity who) {
        List<ItemStack> out = new ArrayList<>(4);
        CuriosApi.getCuriosInventory(who).ifPresent(inv ->
                inv.findCurios(s -> s.has(FDataComponents.GRANTS.get()) || s.getItem() instanceof ModularGlove
                        || s.getItem() instanceof ModularCurio)
                        .forEach(r -> out.add(r.stack())));
        // worn armour grants what it grants too: an exo piece's modules give the suit's casts
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            if (slot.getType() != net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR)
                continue;
            ItemStack worn = who.getItemBySlot(slot);
            if (worn.has(FDataComponents.GRANTS.get()))
                out.add(worn);
        }
        return out;
    }
}
