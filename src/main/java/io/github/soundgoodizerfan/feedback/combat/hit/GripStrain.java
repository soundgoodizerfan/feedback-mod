// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;

/**
 * The price of {@link Wielding#strain} on the main hand: the slower swing as a transient attribute modifier (the
 * attribute syncs to the client by itself, as {@link DualWieldBoost}'s does) and the stamina each blow costs. The off
 * hand pays in {@code OffhandStrike}; the parry in {@code ParryStats}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class GripStrain {

    private static final ResourceLocation ID = Feedback.id("grip_strain");

    private GripStrain() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        var speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null)
            return;
        double amount = Wielding.speedFactor(player, player.getMainHandItem()) - 1.0;
        var has = speed.getModifier(ID);
        if (amount == 0.0) {
            if (has != null)
                speed.removeModifier(ID);
        } else if (has == null || Math.abs(has.amount() - amount) > 1.0E-4) {
            speed.removeModifier(ID);
            speed.addTransientModifier(new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            Feedback.LOGGER.debug("[grip] {} load {} grip {} speed x{}", player.getGameProfile().getName(),
                    Wielding.load(player.getMainHandItem()), Wielding.grip(player, player.getMainHandItem()), 1.0 + amount);
        }
    }

    /** The swings a second of {@code player}'s fists: its attack speed without what a weapon stowed in the main hand does to it. */
    public static double bareSwings(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null)
            return 4;
        Set<ResourceLocation> stowed = new HashSet<>();
        stowed.add(ID);
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, m) -> {
            if (attribute.is(Attributes.ATTACK_SPEED))
                stowed.add(m.id());
        });
        double base = speed.getBaseValue(), share = 1, total = 1;
        for (AttributeModifier m : speed.getModifiers()) {
            if (stowed.contains(m.id()))
                continue;
            switch (m.operation()) {
                case ADD_VALUE -> base += m.amount();
                case ADD_MULTIPLIED_BASE -> share += m.amount();
                case ADD_MULTIPLIED_TOTAL -> total *= 1 + m.amount();
            }
        }
        return base * share * total;
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            pay(player, Wielding.strain(player, player.getMainHandItem()));
    }

    /** A strained blow's stamina: what there is, up to the price. */
    static void pay(ServerPlayer player, float strain) {
        if (strain > 0f)
            Stamina.spend(player, Math.min(Wielding.STRAIN_STAMINA * strain, Stamina.get(player)));
    }
}
