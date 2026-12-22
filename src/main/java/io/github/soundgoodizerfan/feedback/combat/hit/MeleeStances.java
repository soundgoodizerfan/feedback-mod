// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Combo;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;

import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Quick switch: the weapon swap that keeps a {@link Combo} going, and the throw that swaps for you. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MeleeStances {

    /** STAND-INS: how fast a called weapon comes back, and ticks one waits to be called. */
    private static final float RECALL = 0.6f;
    private static final int WAITS = 200;

    private MeleeStances() {
    }

    /** What was held, and the kind of blow it strikes. */
    private record Held(ItemStack stack, Combo.Kind kind) {
    }

    /** A thrown weapon and the body it struck. */
    private record Stuck(ThrownWeapon weapon, LivingEntity body) {
    }

    private static final Transient<Held> HELD = Transient.create();
    /** Set by a throw: the swap it makes gives the swing back and is not spent (once the tick after it has restarted the recharge). */
    private static final Transient<Boolean> THROWN = Transient.create(3);
    private static final Transient<Stuck> STUCK = Transient.create(WAITS);

    /**
     * While a combo runs, swapping to a weapon that strikes another kind of blow gives the swing back at once, where vanilla
     * would restart the recharge. Spent on the clock, so it is once in a while, not a way to double the swing rate.
     */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        if (Combo.count(p) == 0) { // only a running combo can be switched in
            HELD.remove(p.getUUID());
            return;
        }
        ItemStack now = p.getMainHandItem();
        Held prev = HELD.get(p.getUUID());
        if (prev != null && ItemStack.matches(prev.stack(), now))
            return;
        Combo.Kind kind = kind(p, now);
        if (THROWN.size() > 0 && THROWN.get(p.getUUID()) != null) {
            THROWN.remove(p.getUUID());
            ready(p);
        } else if (prev != null && kind != null && prev.kind() != null && kind != prev.kind() && Skills.unlocked(p, SkillKey.QUICK_SWITCH)
                && Rearms.ready(p, SkillKey.QUICK_SWITCH)) {
            ready(p);
            Rearms.spend(p, SkillKey.QUICK_SWITCH);
        }
        HELD.put(p.getUUID(), new Held(now.copy(), kind));
    }

    private static void ready(ServerPlayer p) {
        p.attackStrengthTicker = (int) Math.ceil(p.getCurrentItemAttackStrengthDelay());
    }

    /** What kind of blow {@code stack} strikes, or null for what is no weapon; a gun or a bow in hand shoots. */
    private static Combo.Kind kind(ServerPlayer p, ItemStack stack) {
        if (stack.getItem() instanceof GunItem || stack.getItem() instanceof ProjectileWeaponItem)
            return Combo.Kind.SHOT;
        return WeaponProfile.combat(stack) == null ? null : Combo.struck(p, stack);
    }

    /** {@code p} threw what was in the main hand: with a combo running the next weapon along the hotbar is in hand, ready to swing. */
    public static void thrown(ServerPlayer p) {
        if (Combo.count(p) == 0 || !Skills.unlocked(p, SkillKey.QUICK_SWITCH))
            return;
        Inventory inv = p.getInventory();
        for (int i = 1; i < Inventory.getSelectionSize(); i++) {
            int slot = (inv.selected + i) % Inventory.getSelectionSize();
            if (kind(p, inv.getItem(slot)) == null)
                continue;
            inv.selected = slot;
            p.connection.send(new ClientboundSetCarriedItemPacket(slot));
            THROWN.put(p.getUUID(), true);
            return;
        }
    }

    /** {@code p}'s thrown {@code weapon} struck {@code body} while a combo ran. */
    public static void stuck(ServerPlayer p, ThrownWeapon weapon, LivingEntity body) {
        if (Combo.count(p) > 0 && Skills.unlocked(p, SkillKey.QUICK_SWITCH))
            STUCK.put(p.getUUID(), new Stuck(weapon, body));
    }

    /** {@code p} landed another hit on {@code body}: a weapon thrown into it comes back. */
    public static void hit(ServerPlayer p, LivingEntity body) {
        Stuck s = STUCK.size() == 0 ? null : STUCK.get(p.getUUID());
        if (s == null || s.body() != body)
            return;
        STUCK.remove(p.getUUID());
        s.weapon().recall(RECALL);
    }
}
