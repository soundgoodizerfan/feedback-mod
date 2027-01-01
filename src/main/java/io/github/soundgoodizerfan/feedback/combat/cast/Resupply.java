// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.modular.part.Quiver;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunItem;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Resupply: for a while allies close by who have no ammunition of their own take matching rounds and arrows from your belt (hotbar, bandolier and
 * quiver), a gun's as they reload and a bow's as they shoot. Your items go down; nothing is made.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Resupply {

    /** The tick each giver's cast is over. */
    private static final Transient<Long> GIVING = Transient.create();

    /** One place of a giver's belt. {@code read} hands the very stack in the hotbar, and a copy from a pack; {@code write} puts a pack's back. */
    private record Pocket(ServerPlayer giver, Supplier<ItemStack> read, java.util.function.Consumer<ItemStack> write) {
    }

    /** Arrows lent to a shooter from a pack, to be counted back once the weapon has taken its share. */
    private record Lent(Pocket from, ItemStack handed, int count) {
    }

    private static final Transient<Lent> LENT = Transient.create(1200);

    private Resupply() {
    }

    static boolean act(ServerPlayer p) {
        GIVING.put(p.getUUID(), p.level().getGameTime() + Casts.span(p, TeamTuning.RESUPPLY_TICKS));
        CastFx.pulse(p.serverLevel(), p.position().add(0, 0.2, 0), net.minecraft.world.phys.Vec3.ZERO, CastFx.GOLD, (float) TeamTuning.RESUPPLY_REACH, 10);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_LOCK.get(), 0.8f, 0.9f);
        Feedback.LOGGER.info("[resupply] {} opens their belt", p.getScoreboardName());
        return true;
    }

    /** Every place of every belt open to {@code taker} now. */
    private static List<Pocket> open(Player taker) {
        List<Pocket> out = new ArrayList<>();
        if (GIVING.size() == 0 || !(taker instanceof ServerPlayer t))
            return out;
        for (ServerPlayer g : t.serverLevel().players()) {
            Long until = g == t ? null : GIVING.get(g.getUUID());
            if (until == null || g.level().getGameTime() >= until || !g.isAlive() || g.isSpectator() || g.distanceTo(t) > TeamTuning.RESUPPLY_REACH
                    || !Allies.of(g, t))
                continue;
            for (int i = 0; i < 9; i++) {
                int slot = i;
                out.add(new Pocket(g, () -> g.getInventory().getItem(slot), s -> { }));
            }
            ItemStack bag = ModularBackpack.wornStack(g);
            if (!bag.isEmpty()) {
                int[] extra = ModularBackpack.extraRow(bag);
                var f = ModularStacks.figures(bag);
                int first = f == null ? 0 : Math.min(3, Math.round(f.get(Fig.SLOTS)) / 9) * 9;
                for (int i = 0; i < extra.length; i++)
                    if (extra[i] == ModularBackpack.STORE_ROLES.indexOf(ModularBackpack.BANDOLIER) + 1)
                        out.add(packed(g, bag, first + i));
            }
            CuriosApi.getCuriosInventory(g).flatMap(inv -> inv.findFirstCurio(s -> Quiver.is(s) && !ModularStacks.broken(s))).ifPresent(found -> {
                int size = contents(found.stack()).size();
                for (int i = 0; i < size; i++)
                    out.add(packed(g, found.stack(), i));
            });
        }
        return out;
    }

    private static List<ItemStack> contents(ItemStack pack) {
        return new ArrayList<>(pack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
    }

    private static Pocket packed(ServerPlayer giver, ItemStack pack, int slot) {
        return new Pocket(giver, () -> {
            List<ItemStack> in = contents(pack);
            return slot < in.size() ? in.get(slot).copy() : ItemStack.EMPTY;
        }, s -> {
            List<ItemStack> in = contents(pack);
            if (slot >= in.size())
                return;
            in.set(slot, s);
            pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(in));
        });
    }

    /** As {@code taker} reaches to reload: rounds of the bore of a held gun with room and none of their own for it pass to them. */
    public static void lend(Player taker) {
        if (GIVING.size() == 0 || taker.level().isClientSide)
            return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack gun = taker.getItemInHand(hand);
            GunSpec design = gun.getItem() instanceof GunItem ? GunSpec.of(gun).orElse(null) : null;
            // a magazine gun takes magazines, not rounds
            if (design == null || design.internalCapacity().isEmpty() || !GunAmmo.loadable(taker.getInventory(), gun, design).isEmpty())
                continue;
            int room = design.internalCapacity().getAsInt() - GunAmmo.count(gun);
            for (Pocket pocket : open(taker)) {
                if (room <= 0)
                    break;
                ItemStack s = pocket.read().get();
                Cartridge round = s.get(FWeapons.CARTRIDGE.get());
                if (!s.is(FWeapons.CARTRIDGE_ITEM.get()) || round == null || round.boreMm() != design.boreMm())
                    continue;
                ItemStack taken = s.split(Math.min(room, s.getCount()));
                pocket.write().accept(s);
                room -= taken.getCount();
                Feedback.LOGGER.info("[resupply] {} rounds from {} to {}", taken.getCount(), pocket.giver().getScoreboardName(), taker.getScoreboardName());
                ItemHandlerHelper.giveItemToPlayer(taker, taken);
            }
        }
    }

    /** A bow or crossbow with no arrow of its holder's own. After the worn quiver has had its say. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onProjectile(LivingGetProjectileEvent event) {
        if (GIVING.size() == 0 && LENT.size() == 0 || !(event.getEntity() instanceof ServerPlayer p)
                || !(event.getProjectileWeaponItemStack().getItem() instanceof ProjectileWeaponItem weapon))
            return;
        settle(p);
        if (!event.getProjectileItemStack().isEmpty())
            return;
        Predicate<ItemStack> fits = weapon.getAllSupportedProjectiles(event.getProjectileWeaponItemStack());
        for (Pocket pocket : open(p)) {
            ItemStack s = pocket.read().get();
            if (s.isEmpty() || !s.is(ItemTags.ARROWS) || !fits.test(s))
                continue;
            LENT.put(p.getUUID(), new Lent(pocket, s, s.getCount()));
            event.setProjectileItemStack(s);
            return;
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (LENT.size() > 0 && event.getEntity() instanceof ServerPlayer p)
            settle(p);
    }

    /** Takes from the pack whatever a weapon split off the stack it was lent (the hotbar's own stack needs nothing). */
    private static void settle(ServerPlayer p) {
        Lent l = LENT.get(p.getUUID());
        if (l == null)
            return;
        LENT.remove(p.getUUID());
        if (l.count() > l.handed().getCount()) {
            l.from().write().accept(l.handed());
            Feedback.LOGGER.info("[resupply] {} arrows from {} to {}", l.count() - l.handed().getCount(), l.from().giver().getScoreboardName(), p.getScoreboardName());
        }
    }
}
