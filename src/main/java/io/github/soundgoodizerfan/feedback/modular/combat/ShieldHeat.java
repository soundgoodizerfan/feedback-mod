// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.combat;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.hazard.Grip;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularShield;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * A shield as a thermal sink: a blow it stops ends as heat in the face.
 *
 * <h2>Which model, and why</h2>
 * {@link ItemHeat}'s stamp and tick, not a {@code ThermalBody}: a shield is carried, so it cools in
 * a chest and off-world for nothing, as a gun barrel does ({@code GunCondition}). It is stamped
 * directly rather than through {@link ItemHeat#set}, which drops anything under the warm
 * threshold -- a sword blow's few Tu would otherwise never accumulate from cold. Its cooling rate
 * is its own ({@link #coolingRate}): a heavy face sheds slowly.
 *
 * <h2>Heat in</h2>
 * Blocked damage is the blow's Wu; {@code ModularTuning.SHIELD_WORK_PER_DAMAGE} turns a point of it into
 * Work and {@code SHIELD_HEAT_FRACTION} is the share that stays in the face. Over the thermal mass
 * (baked mass x {@code SHIELD_THERMAL_MASS_PER_MU}; no material file has a specific heat, and
 * adding one was declined) that is the rise, added to the present figure, so
 * blows stack and the gap between them matters. A blow from a fire (a damage-type tag in
 * {@link ShieldSources}) also pulls the face towards that source's temperature by the difference
 * law: it approaches the flame and never passes it.
 *
 * <h2>Softening</h2>
 * The figure that means a material "loses strength" is its {@code service_temperature} (mechanics
 * 5.6: a body of it softening when run too hot), else the point it burns at
 * ({@code oxidation_temperature}), as {@link Grip#stands} reads it. Capacity holds in full up to
 * {@code SHIELD_SOFTEN_ONSET} of the way from the room to that figure, then falls linearly to
 * {@code SHIELD_SOFTEN_FLOOR} at it. Past it a blow wears the shield {@code SHIELD_HOT_WEAR_MULT}
 * times as hard: misuse, never an instant break. A face with neither figure never softens.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ShieldHeat {

    private ShieldHeat() {
    }

    public static float thermalMass(ModularFigures f) {
        return Math.max(1f, f.get(ModularFigures.Fig.MASS) * ModularTuning.SHIELD_THERMAL_MASS_PER_MU);
    }

    /** Tu shed per tick: a fixed leak over the thermal mass, so a heavy face cools slowly. */
    public static TuRate coolingRate(ItemStack shield) {
        ModularFigures f = ModularStacks.figures(shield);
        return f == null ? ThermalTuning.ITEM_COOLING_TU_PER_TICK : new TuRate(ModularTuning.SHIELD_COOLING_WORK_PER_TICK / thermalMass(f));
    }

    public static void stamp(ItemStack shield, float tu, Level level) {
        shield.set(FDataComponents.TEMPERATURE.get(), tu);
        shield.set(FDataComponents.HEATED_AT.get(), level.getGameTime());
    }

    /** The material of the part in {@code role} of a designed shield, or null. */
    private static ResourceLocation partMaterial(ItemStack shield, boolean grip) {
        GearBuild design = ModularStacks.build(shield);
        GearType type = design == null ? null : GearData.known().types().get(design.type());
        if (type == null)
            return null;
        GearBuild.Fill part = grip ? design.fill("grip") : null;
        if (part == null)
            part = design.fill(type.primary());
        return part == null ? null : GearBake.main(part, GearData.known());
    }

    /** The temperature the face softens at, if its material says. */
    public static Optional<Float> stands(Level level, ItemStack shield) {
        ResourceLocation id = partMaterial(shield, false);
        Material face = id == null ? null : ClientMaterials.on(level).get(id);
        return face == null ? Optional.empty() : Grip.stands(face);
    }

    /** What a face's hardness does for it: how many times better than iron's it resists wear and heat softening (the square root of the ratio, kept near 1). */
    public static float resist(float hardness) {
        if (hardness <= 0f)
            return 1f;
        return Math.max(ModularTuning.SHIELD_RESIST_MIN, Math.min(ModularTuning.SHIELD_RESIST_MAX,
                (float) Math.sqrt(hardness / ModularTuning.SHIELD_REF_HARDNESS)));
    }

    /** The share of the way from the room to the softening point that a face of {@code hardness} holds full strength to: a hard face holds further. */
    public static float onset(float hardness) {
        return Math.min(ModularTuning.SHIELD_SOFTEN_ONSET_MAX, ModularTuning.SHIELD_SOFTEN_ONSET * resist(hardness));
    }

    /** The temperature a face of {@code hardness} softening at {@code stands} holds full strength up to, in a room at {@code ambient}. */
    public static float holdsFullTo(float ambient, float stands, float hardness) {
        return ambient + onset(hardness) * (stands - ambient);
    }

    /** The blocked damage a face of edge {@code toughness} takes without chipping. */
    public static float chipDamage(float toughness) {
        return Math.max(0.01f, toughness) * ModularTuning.SHIELD_CHIP_SLACK / ModularTuning.SHIELD_WORK_PER_DAMAGE;
    }

    /** The extra points of wear a blow of {@code blocked} damage chips off a face of edge {@code toughness}: none under {@link #chipDamage}. */
    public static int chip(float blocked, float toughness) {
        float limit = chipDamage(toughness);
        return blocked > limit ? Math.min(ModularTuning.CHIP_MAX, (int) (blocked / limit)) : 0;
    }

    private static float hardnessOf(ItemStack shield) {
        ModularFigures f = ModularStacks.figures(shield);
        return f == null ? 0f : f.get(ModularFigures.Fig.HARDNESS);
    }

    /** The share of its capacity the face holds at its present temperature, 1 when cool. */
    public static float hold(Level level, ItemStack shield) {
        Optional<Float> stands = stands(level, shield);
        float ambient = AmbientTable.at(level).value();
        if (stands.isEmpty() || stands.get() <= ambient)
            return 1f;
        float frac = (ItemHeat.get(shield, level).value() - ambient) / (stands.get() - ambient);
        float onset = onset(hardnessOf(shield));
        if (frac <= onset)
            return 1f;
        float t = Math.min(1f, (frac - onset) / (1f - onset));
        return 1f + (ModularTuning.SHIELD_SOFTEN_FLOOR - 1f) * t;
    }

    /**
     * The hottest face, in Tu, the hand may hold: through the grip's material if it has a grip
     * part, else through the face itself (a wood or ceramic face insulates its own holder), at
     * {@code SHIELD_GRIP_EXPOSURE}. A grip that does not insulate protects nothing.
     */
    public static float handlesUpToTu(Level level, ItemStack shield) {
        ResourceLocation id = partMaterial(shield, true);
        return id == null ? ThermalTuning.CONTACT_PAIN_TU.value() : Grip.safeUpTo(level, id, ModularTuning.SHIELD_GRIP_EXPOSURE);
    }

    /** {@code from} drawn towards {@code source} for {@code ticks}, never past it. */
    public static float approach(float from, float source, float mass, int ticks) {
        if (source <= from)
            return from;
        float k = ThermalTuning.FIRE_CONDUCTANCE.workPerTickPerTu() / mass;
        float keep = k >= 1f ? 0f : (float) Math.pow(1f - k, ticks);
        return source + (from - source) * keep;
    }

    private static ItemStack raised(LivingEntity entity) {
        ItemStack shield = entity.getUseItem();
        return shield.getItem() instanceof ModularShield && !ModularStacks.broken(shield) && ModularStacks.figures(shield) != null
                ? shield : ItemStack.EMPTY;
    }

    /** After every archetype has settled what was stopped, book the heat and the wear of it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        ItemStack shield = raised(blocker);
        if (blocker.level().isClientSide || shield.isEmpty() || !event.getBlocked())
            return;
        Level level = blocker.level();
        float mass = thermalMass(ModularStacks.figures(shield));
        float now = ItemHeat.get(shield, level).value();
        float t = now + event.getBlockedDamage() * ModularTuning.SHIELD_WORK_PER_DAMAGE * ModularTuning.SHIELD_HEAT_FRACTION / mass;
        float source = ShieldSources.get().tu(event.getDamageSource());
        t = approach(t, source, mass, ModularTuning.SHIELD_FIRE_TICKS);
        // A whole coat that would not melt in the source keeps part of the heat out of the face.
        t = now + (t - now) * (1f - ModularStacks.coatShield(shield, source));
        ModularFigures figures = ModularStacks.figures(shield);
        // A hard face takes less of the blow as wear; a brittle one chips under a heavy blow (a point a multiple, never the lot).
        float wear = event.shieldDamage() / resist(figures.get(ModularFigures.Fig.HARDNESS));
        if (stands(level, shield).map(s -> now > s).orElse(false))
            wear *= ModularTuning.SHIELD_HOT_WEAR_MULT;
        event.setShieldDamage(wear);
        int chipped = chip(event.getBlockedDamage(), figures.get(ModularFigures.Fig.EDGE_TOUGHNESS));
        if (chipped > 0)
            shield.hurtAndBreak(ModularStacks.cap(shield, chipped), blocker, LivingEntity.getSlotForHand(blocker.getUsedItemHand()));
        stamp(shield, t, level);
        ModularStacks.wetUse(shield, blocker);
    }

    /**
     * Fire that has no position (standing in it, lava, being alight) is never offered to a shield
     * by vanilla, so it does not reach {@link #onBlock}; a raised shield still sits in it, and its
     * face warms towards the source. It is not stopped: a shield is no fire screen.
     */
    @SubscribeEvent
    public static void onFire(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack shield = raised(entity);
        if (entity.level().isClientSide || shield.isEmpty() || event.getSource().getSourcePosition() != null)
            return;
        float source = ShieldSources.get().tu(event.getSource());
        if (source <= 0f)
            return;
        Level level = entity.level();
        float now = ItemHeat.get(shield, level).value();
        float t = approach(now, source, thermalMass(ModularStacks.figures(shield)), ModularTuning.SHIELD_FIRE_TICKS);
        stamp(shield, now + (t - now) * (1f - ModularStacks.coatShield(shield, source)), level);
    }
}
