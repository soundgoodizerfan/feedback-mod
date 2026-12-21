// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.CastTuning;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;
import io.github.soundgoodizerfan.feedback.core.Transient;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Modifiers (skill rework spec 5): which a fighter owns, which sit in the three sockets of {@link CastState}, and the rules Ironfoot and Banked
 * add outside the casts (Wind-up lives in {@link Casts}, where a cast key is pressed). {@link #equipped} only reads the socket; a node lost to a
 * respec empties its socket within a second (the sweep in {@link #onTick}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Modifiers {

    private static final ResourceLocation IRONFOOT_ID = Feedback.id("ironfoot");

    /** Stamina points banked since each Banked fighter's last cast. */
    private static final Transient<float[]> BANK = Transient.create();

    private Modifiers() {
    }

    @Nullable
    public static Modifier byId(String id) {
        for (Modifier m : Modifier.values())
            if (m.getSerializedName().equals(id))
                return m;
        return null;
    }

    /** Whether {@code p} has bought a node whose effect is {@code m}. */
    public static boolean owned(Player p, Modifier m) {
        SkillPools pools = SkillPools.of(p);
        for (SkillTree t : SkillTrees.get().trees())
            for (SkillTree.Node n : t.nodes())
                if (n.effect().modifier().filter(m::equals).isPresent() && pools.has(t.tree(), n.id()))
                    return true;
        return false;
    }

    /** Whether {@code m} sits in its socket. */
    public static boolean equipped(Player p, Modifier m) {
        return CastState.of(p).modifier(m.slot).equals(m.getSerializedName());
    }

    /** The client's equip request: {@code slot} is a {@link Modifier.Slot} ordinal, {@code id} empty to clear. */
    public static void equip(ServerPlayer p, int slot, String id) {
        if (slot < 0 || slot >= Modifier.Slot.values().length)
            return;
        Modifier m = byId(id);
        if (!id.isEmpty() && m == null)
            return;
        equip(p, Modifier.Slot.values()[slot], m);
    }

    /** Puts {@code m} (null: empty) in socket {@code slot}: it must be owned and fit the slot, and no fight may be on. @return whether the socket changed. */
    public static boolean equip(ServerPlayer p, Modifier.Slot slot, @Nullable Modifier m) {
        if (m != null && (m.slot != slot || !owned(p, m)))
            return false;
        String id = m == null ? "" : m.getSerializedName();
        CastState s = CastState.of(p);
        if (s.modifier(slot).equals(id))
            return false;
        if (Rearms.inFight(p)) {
            p.displayClientMessage(Component.translatable("message.feedback.modifier_fight"), true);
            return false;
        }
        CastState.set(p, s.withModifier(slot, id));
        refresh(p);
        return true;
    }

    /** Ironfoot's slower walk, on exactly while it is equipped; touched on equip, login and respawn, never per tick. */
    private static void refresh(ServerPlayer p) {
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean on = equipped(p, Modifier.IRONFOOT);
        if (on == speed.hasModifier(IRONFOOT_ID))
            return;
        if (on)
            speed.addTransientModifier(new AttributeModifier(IRONFOOT_ID, -CastTuning.IRONFOOT_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else
            speed.removeModifier(IRONFOOT_ID);
    }

    /** Whether the cast {@code move} carries its fighter and Ironfoot is on: it refuses to slot or fire. */
    public static boolean refuses(Player p, String move) {
        if (!equipped(p, Modifier.IRONFOOT))
            return false;
        for (SkillTrees.Unlocker u : SkillTrees.get().unlockers(move))
            if (u.node().movesYou())
                return true;
        return false;
    }

    // --- Banked -------------------------------------------------------------------------------

    /** Stamina points banked, for the blow multiplier. */
    private static float bank(ServerPlayer p) {
        float[] b = BANK.get(p.getUUID());
        return b == null ? 0f : b[0];
    }

    /** {@code regained} stamina came back to {@code p} (Stamina's regen calls this). */
    public static void regained(ServerPlayer p, float regained) {
        if (regained > 0f && equipped(p, Modifier.BANKED))
            addBank(p, regained);
    }

    private static void addBank(ServerPlayer p, float amount) {
        float[] b = BANK.computeIfAbsent(p.getUUID(), k -> new float[1]);
        b[0] = Math.min(Stamina.max(p), b[0] + amount);
    }

    /** A cast fired: the bank is spent. */
    public static void emptyBank(ServerPlayer p) {
        float[] b = BANK.get(p.getUUID());
        if (b != null)
            b[0] = 0f;
    }

    /** The multiplier Banked gives a blow of {@code p}: 1 plus half the bank's share of the bar. */
    private static float bankFactor(ServerPlayer p) {
        return 1f + bank(p) / Stamina.max(p) * CastTuning.BANK_POWER;
    }

    /** {@code DamageResolver} BLOW, attacker's multipliers: the cast's power, and Banked's factor on a melee blow or a cast's. */
    public static void onBlow(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p))
            return;
        float k = Casts.power(p);
        if (equipped(p, Modifier.BANKED) && (Casts.acting(p) || event.getSource().is(DamageTypes.PLAYER_ATTACK)))
            k *= bankFactor(p);
        if (k != 1f)
            event.setAmount(event.getAmount() * k);
    }

    // --- Ironfoot -----------------------------------------------------------------------------

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && equipped(p, Modifier.IRONFOOT) && event.getStrength() < CastTuning.IRONFOOT_SHRUG_KNOCK)
            event.setCanceled(true);
    }

    /** Whether a stagger of {@code ticks} on {@code who} is shrugged off (CombatTicker asks). */
    public static boolean shrugs(net.minecraft.world.entity.LivingEntity who, int ticks) {
        return who instanceof ServerPlayer p && ticks < CastTuning.IRONFOOT_SHRUG_TICKS && equipped(p, Modifier.IRONFOOT);
    }

    // --- upkeep -------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0)
            return;
        CastState s = CastState.of(p);
        for (Modifier.Slot slot : Modifier.Slot.values()) {
            Modifier m = byId(s.modifier(slot));
            if (m != null && !owned(p, m)) { // a respec took the node: the socket empties, fight or not
                s = s.withModifier(slot, "");
                CastState.set(p, s);
                refresh(p);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            refresh(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            refresh(p);
    }
}
