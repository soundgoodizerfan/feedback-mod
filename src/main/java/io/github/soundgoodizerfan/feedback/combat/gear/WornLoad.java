// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.gear;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import top.theillusivec4.curios.api.CuriosApi;

/**
 * What a body carries: the real mass of everything worn (armour, and every curio from a back plate to a ring), summed from each piece's
 * baked mass, and the one rule that turns it into a slower walk. Momentum, the parry's stagger, an elytra's load and a suit's winch
 * read {@link #mass}; the walking speed reads {@link #slow}. Gear on the arm and hand also costs attack speed, through its own lever
 * (see {@code GearMass#arm}), and is not counted here.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class WornLoad {

    private static final ResourceLocation LOAD = Feedback.id("worn_load");

    private WornLoad() {
    }

    /** Mu {@code who} wears: every armour piece and curio by its baked mass; vanilla armour by its plate part in its material; only a mob with no armour items (it has the attribute, no inventory figure) by the stand-in. */
    public static float mass(LivingEntity who) {
        float total = 0f;
        boolean items = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR)
                continue;
            ItemStack stack = who.getItemBySlot(slot);
            if (stack.isEmpty())
                continue;
            items = true;
            total += of(stack);
        }
        if (!items && !(who instanceof Player))
            total = BodyMass.standIn(who);
        float[] curios = {0f};
        CuriosApi.getCuriosInventory(who).ifPresent(inv -> inv.findCurios(s -> !s.isEmpty()).forEach(r -> curios[0] += figure(r.stack())));
        return total + curios[0];
    }

    /** Mu of one worn piece: its baked mass; a vanilla armour piece weighs its defence at the stand-in rate. */
    public static float of(ItemStack stack) {
        float m = figure(stack);
        if (m > 0f)
            return m;
        if (!(stack.getItem() instanceof ArmorItem a))
            return 0f;
        float real = vanilla(a);
        return real > 0f ? real : a.getDefense() * BodyMass.ARMOUR_MU_PER_POINT;
    }

    /** How much of a plate a chain form holds (chain is rings: a share). */
    private static final float CHAIN_FORM_SHARE = 0.75f;

    /**
     * Mu of a vanilla armour piece, by the same figure a modular piece weighs by: the slot's plate part (its litres times cells) in the material that lists
     * the item as one of its forms (the same item to material lookup the rest of the mod uses). 0 for an item no material claims, which then weighs by its
     * defence ({@link BodyMass#ARMOUR_MU_PER_POINT}).
     */
    private static float vanilla(ArmorItem a) {
        ResourceLocation key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(a);
        io.github.soundgoodizerfan.feedback.process.Material m = null;
        String form = null;
        for (java.util.Map.Entry<ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> e
                : io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().entrySet())
            for (java.util.Map.Entry<String, ResourceLocation> f : e.getValue().forms().entrySet())
                if (f.getValue().equals(key)) {
                    m = e.getValue();
                    form = f.getKey();
                }
        if (m == null)
            return 0f;
        String part = switch (a.getType()) {
            case HELMET -> "helmet_plate";
            case CHESTPLATE -> "chestplate_plate";
            case LEGGINGS -> "leggings_plate";
            case BOOTS -> "boots_plate";
            default -> null;
        };
        io.github.soundgoodizerfan.feedback.modular.schema.GearPart plate = part == null ? null
                : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().parts().get(Feedback.id(part));
        if (plate == null)
            return 0f;
        return plate.litres() * plate.cells() * m.density().muPerMb() * (form.startsWith("chainmail_") ? CHAIN_FORM_SHARE : 1f);
    }

    private static float figure(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f == null ? 0f : f.get(Fig.MASS);
    }

    /** Share of walking speed a body gives up to carry {@code mu} of worn gear: nothing within what it carries free, then a share per Mu. */
    public static float slow(float mu) {
        return Math.min(GearTuning.LOAD_SLOW_MAX, Math.max(0f, mu - GearTuning.LOAD_FREE_MU) * GearTuning.LOAD_SLOW_PER_MU);
    }

    /** The slow {@code who} has now. */
    public static float slow(LivingEntity who) {
        return slow(felt(who));
    }

    /** The worn mass that counts toward the slow: all of it, less what Pack mule carries. */
    public static float felt(LivingEntity who) {
        return mass(who) - io.github.soundgoodizerfan.feedback.combat.skill.Stats.of(who, io.github.soundgoodizerfan.feedback.combat.skill.Stat.CARRY);
    }

    /** The slow {@code piece}'s mass adds to a wearer carrying {@code total}: what taking it off would give back. */
    public static float slowOf(float total, float piece) {
        return slow(total) - slow(Math.max(0f, total - piece));
    }

    /** Puts the load on the walking speed, one modifier for the whole body however many pieces make it. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % 10 != 0)
            return;
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null)
            return;
        float slow = slow(p);
        AttributeModifier now = speed.getModifier(LOAD);
        if (slow <= 0f) {
            if (now != null)
                speed.removeModifier(LOAD);
        } else if (now == null || Math.abs(now.amount() + slow) > 1e-5) {
            speed.removeModifier(LOAD);
            speed.addTransientModifier(new AttributeModifier(LOAD, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
