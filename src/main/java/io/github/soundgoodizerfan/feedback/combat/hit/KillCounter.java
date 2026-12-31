// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import io.github.soundgoodizerfan.feedback.weapon.GrenadeEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Kill Counter: a held part (socket {@link #SOCKET}) that counts what its weapon kills in a player's hands. The number is on the
 * counter item itself ({@code feedback:kills}), so it goes wherever the counter goes. It names the weapon and changes nothing else.
 *
 * <p>The weapon credited is the one that sent the blow. A shot in flight names its gun through {@link #by}; a thrown weapon is its own
 * entity's stack; an arrow holds a copy of its bow, matched back to the real one; anything else is what the hand holds.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class KillCounter {

    /** The nest form of the counter and the socket it sits in. */
    public static final String FORM = "kill_counter", SOCKET = "counter";
    /** Kills at which the rank word changes; the words are {@code rank.feedback.kills.<n>}. */
    private static final int[] RANKS = {1, 10, 25, 50, 100, 200, 350, 500, 750, 1000, 2500, 5000, 10000};
    /** The count with a line of its own. */
    private static final int BIG_IRON = 20;

    private record Sent(LivingEntity owner, ItemStack weapon) {
    }

    /** Whose weapon the hurt calls on the stack now come from, or null when nobody said. Server thread only. */
    @Nullable
    private static Sent sent;

    private KillCounter() {
    }

    /** Runs {@code hurt} as the work of {@code owner}'s {@code weapon}; an empty one is a blow no weapon dealt (a kick). */
    public static void by(LivingEntity owner, ItemStack weapon, Runnable hurt) {
        Sent before = sent;
        sent = new Sent(owner, weapon);
        try {
            hurt.run();
        } finally {
            sent = before;
        }
    }

    /** The weapon {@link #by} names now, for an effect that hurts later (a bleed); empty when none is named. */
    public static ItemStack sending() {
        return sent == null ? ItemStack.EMPTY : sent.weapon();
    }

    /** A cancelled death (a second wind) is no kill, so this hears it last. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide || player == event.getEntity())
            return;
        ItemStack weapon = weapon(player, event.getSource());
        if (weapon.isEmpty() && sent != null && sent.owner() == player && SuitMounts.gripped(sent.weapon())) {
            // An exosuit mount fires a copy of its gun and writes that back: the copy counts, and so does the gun in its module.
            SuitMounts.tally(player, sent.weapon());
            tally(sent.weapon());
            return;
        }
        tally(weapon);
    }

    /** One more kill on {@code weapon}'s counter, if it has one. */
    public static void tally(ItemStack weapon) {
        int kills = count(weapon);
        if (kills < 0)
            return;
        GearBuild build = ModularStacks.build(weapon);
        GearBuild.Fill counter = build.fill(SOCKET);
        ItemStack held = counter.held().copy();
        held.set(FDataComponents.KILLS.get(), kills + 1);
        weapon.set(FModular.BUILD.get(), build.with(SOCKET, List.of(counter.withHeld(held))));
        Feedback.LOGGER.debug("[kills] {} now {}", weapon.getHoverName().getString(), kills + 1);
    }

    private static ItemStack weapon(Player player, DamageSource source) {
        if (sent != null)
            return sent.owner() == player ? live(player, sent.weapon()) : ItemStack.EMPTY;
        Entity direct = source.getDirectEntity();
        if (direct instanceof ThrownWeapon thrown)
            return thrown.getWeaponItem();
        if (direct instanceof Projectile shot && shot.getWeaponItem() != null)
            return live(player, shot.getWeaponItem());
        if (direct == player && !source.is(Tags.DamageTypes.IS_MAGIC)) {
            // In the Bare hands grip a fist strikes, whatever the hand holds.
            ItemStack held = Stances.bare(player) ? ItemStack.EMPTY : StrikeSource.weapon(player, source);
            return held.isEmpty() ? glove(player) : held;
        }
        if (direct instanceof GrenadeEntity)
            return ItemStack.EMPTY;
        // A spell or a blast is no blow of the sword in hand, but a staff is what casts.
        for (ItemStack held : List.of(player.getMainHandItem(), player.getOffhandItem()))
            if (behaviour(held).equals("staff"))
                return held;
        return ItemStack.EMPTY;
    }

    private static ItemStack glove(Player player) {
        for (ItemStack worn : CombatGear.worn(player))
            if (worn.getItem() instanceof ModularGlove)
                return worn;
        return ItemStack.EMPTY;
    }

    private static String behaviour(ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        GearType type = build == null ? null : GearData.known().types().get(build.type());
        return type == null ? "" : type.behaviour();
    }

    /** The stack {@code player} carries that {@code weapon} is, or is a copy of: the very stack, else the first of the same build, hands first. */
    private static ItemStack live(Player player, ItemStack weapon) {
        if (count(weapon) < 0)
            return ItemStack.EMPTY;
        Inventory pack = player.getInventory();
        for (int i = 0; i < pack.getContainerSize(); i++)
            if (pack.getItem(i) == weapon)
                return weapon;
        for (ItemStack held : List.of(player.getMainHandItem(), player.getOffhandItem()))
            if (same(held, weapon))
                return held;
        for (int i = 0; i < pack.getContainerSize(); i++)
            if (same(pack.getItem(i), weapon))
                return pack.getItem(i);
        for (ItemStack worn : CombatGear.worn(player))
            if (worn == weapon)
                return worn;
        return ItemStack.EMPTY;
    }

    /** Whether two weapons are one build, wear and the count apart. */
    public static boolean same(ItemStack a, ItemStack b) {
        return a.is(b.getItem()) && count(a) >= count(b) && bare(ModularStacks.build(a)).equals(bare(ModularStacks.build(b)));
    }

    private static GearBuild bare(GearBuild build) {
        GearBuild out = build.with(SOCKET, List.of());
        for (var e : build.sockets().entrySet())
            if (!e.getKey().equals(SOCKET) && e.getValue().stream().anyMatch(f -> !f.state().isEmpty()))
                out = out.with(e.getKey(), e.getValue().stream().map(f -> f.withState(java.util.Map.of())).toList());
        return out;
    }

    /** The kills on the counter {@code weapon} is fitted with, or -1 without one. */
    public static int count(ItemStack weapon) {
        GearBuild build = ModularStacks.build(weapon);
        GearBuild.Fill counter = build == null ? null : build.fill(SOCKET);
        return counter == null || counter.held().isEmpty() ? -1 : counter.held().getOrDefault(FDataComponents.KILLS.get(), 0);
    }

    /** {@code name} with the weapon's rank word before it, once it has one. */
    public static Component ranked(ItemStack weapon, Component name) {
        int kills = count(weapon), rank = 0;
        for (int at : RANKS)
            if (kills >= at)
                rank = at;
        return rank == 0 ? name : Component.translatable("item.feedback.ranked_name", Component.translatable("rank.feedback.kills." + rank), name);
    }

    /** The counter's drums, read off the weapon it is on. */
    public static void tooltip(ItemStack weapon, List<Component> tooltip) {
        int kills = count(weapon);
        if (kills >= 0)
            line(kills, tooltip);
    }

    static void line(int kills, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.feedback.kills", String.format(java.util.Locale.ROOT, "%,d", kills)).withStyle(ChatFormatting.GRAY));
        if (kills == BIG_IRON)
            tooltip.add(Component.translatable("tooltip.feedback.kills.twenty").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    /** The counter by itself: it shows its drums whether or not it is on a weapon. */
    public static final class CounterItem extends net.minecraft.world.item.Item {
        public CounterItem(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
            line(stack.getOrDefault(FDataComponents.KILLS.get(), 0), tooltip);
        }
    }
}
