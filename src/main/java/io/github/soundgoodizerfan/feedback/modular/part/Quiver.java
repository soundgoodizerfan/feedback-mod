// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * The modular quiver's store: a row of arrow slots, as many as its case bakes ({@code Fig.QUIVER_SLOTS}), held on
 * the stack and opened by using the quiver in the hand. A worn quiver is drawn from first by anything that shoots
 * arrows. It takes what a backpack's bandolier takes.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Quiver {

    private static final int ROW = 9;

    private Quiver() {
    }

    public static boolean is(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        return d != null && d.type().equals(FModular.curio("quiver").builtInRegistryHolder().key().location());
    }

    private static int slots(ItemStack quiver) {
        ModularFigures f = ModularStacks.figures(quiver);
        return f == null ? 0 : Math.min(ROW, Math.round(f.get(Fig.QUIVER_SLOTS)));
    }

    private static List<ItemStack> held(ItemStack quiver) {
        List<ItemStack> out = new ArrayList<>(quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
        while (out.size() < ROW)
            out.add(ItemStack.EMPTY);
        return out;
    }

    /** Opens the quiver {@code player} holds. */
    public static void open(ServerPlayer player, ItemStack quiver) {
        int slots = slots(quiver);
        if (slots <= 0 || ModularStacks.broken(quiver))
            return;
        int bandolier = ModularBackpack.STORE_ROLES.indexOf(ModularBackpack.BANDOLIER) + 1;
        int[] kinds = new int[ROW];
        for (int i = 0; i < ROW; i++)
            kinds[i] = i < slots ? bandolier : -1;
        SimpleContainer row = new SimpleContainer(ROW) {
            @Override
            public boolean stillValid(Player who) {
                return who == player && (player.getMainHandItem() == quiver || player.getOffhandItem() == quiver);
            }
        };
        List<ItemStack> now = held(quiver);
        for (int i = 0; i < ROW; i++)
            row.setItem(i, now.get(i).copy());
        row.addListener(c -> {
            List<ItemStack> after = new ArrayList<>(ROW);
            for (int i = 0; i < ROW; i++)
                after.add(row.getItem(i).copy());
            quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(after));
        });
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PackMenu(id, inv, row, 1, kinds), quiver.getHoverName()),
                buf -> PackMenu.write(buf, 1, kinds));
    }

    /** The arrows handed to a weapon from a worn quiver, to be counted back once the weapon has taken its share. */
    private record Drawn(ItemStack quiver, int slot, ItemStack handed, int count) {}

    private static final Map<Player, Drawn> DRAWN = new WeakHashMap<>();

    @SubscribeEvent
    public static void onProjectile(LivingGetProjectileEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getProjectileWeaponItemStack().getItem() instanceof ProjectileWeaponItem weapon))
            return;
        if (!player.level().isClientSide)
            settle(player);
        var supported = weapon.getAllSupportedProjectiles(event.getProjectileWeaponItemStack());
        CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(s -> is(s) && !ModularStacks.broken(s))).ifPresent(found -> {
            ItemStack quiver = found.stack();
            List<ItemStack> in = held(quiver);
            for (int i = 0; i < slots(quiver); i++) {
                if (in.get(i).isEmpty() || !supported.test(in.get(i)))
                    continue;
                ItemStack handed = in.get(i).copy();
                if (!player.level().isClientSide)
                    DRAWN.put(player, new Drawn(quiver, i, handed, handed.getCount()));
                event.setProjectileItemStack(handed);
                return;
            }
        });
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide && DRAWN.containsKey(event.getEntity()))
            settle(event.getEntity());
    }

    /** Takes out of the quiver whatever a weapon split off the stack it was handed. */
    private static void settle(Player player) {
        Drawn d = DRAWN.remove(player);
        if (d == null)
            return;
        int taken = d.count() - d.handed().getCount();
        if (taken <= 0)
            return;
        List<ItemStack> in = held(d.quiver());
        in.get(d.slot()).shrink(taken);
        d.quiver().set(DataComponents.CONTAINER, ItemContainerContents.fromItems(in));
        ModularStacks.cap(d.quiver(), 0);
    }
}
