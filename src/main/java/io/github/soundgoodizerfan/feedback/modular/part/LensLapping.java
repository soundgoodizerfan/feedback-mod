// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Lapping;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Lapping a lens by hand: the lens in one hand, abrasive grit in the other, a use opens the circular-stroke screen
 * ({@code client/minigame/LapScreen}); the server keeps a session from the use to the finish packet and grades the dwell samples
 * through {@link Lapping}. Polish rides on the lens part as {@code Measures.state("polish")}; the telescope's bake reads it. Grit is consumed
 * by the work (abrasive grit is the one consumable by nature).
 */
public final class LensLapping {

    /** When a lapping began, in which hand the lens is, what the grit bites and the lens's polish at the start. */
    private record Session(long time, InteractionHand hand, float bite) {}

    // shortcut: sessions live in server memory, not on the stack; a restart mid-lapping discards it. Upgrade if lapping must survive a relog.
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private LensLapping() {
    }

    /** The lens's polish: what a hand made of it, else the ground-to-shape figure. */
    public static float polish(ItemStack lens) {
        MadeOf made = lens.get(FDataComponents.MADE_OF.get());
        return made == null ? Lapping.RAW_POLISH : made.measures().state().getOrDefault("polish", Lapping.RAW_POLISH);
    }

    private static Map<ResourceLocation, Material> table(Level level) {
        return level.isClientSide ? ClientMaterials.on(level) : MaterialTable.get().materials();
    }

    /** The grit in the other hand's bite on this lens, or empty with no lens material or no abrasive in that hand. */
    public static Optional<Float> bite(Level level, ItemStack lens, ItemStack grit) {
        MadeOf made = lens.get(FDataComponents.MADE_OF.get());
        if (made == null || grit.isEmpty())
            return Optional.empty();
        Material lensMaterial = table(level).get(made.material());
        Optional<Material.Located> found = Material.find(table(level), grit);
        if (lensMaterial == null || found.isEmpty() || !Lapping.abrades(found.get().material()))
            return Optional.empty();
        return Optional.of(Lapping.bite(lensMaterial, found.get().material()));
    }

    /** A use of the lens: opens the screen on the client, starts the session on the server. */
    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack lens) {
        ItemStack grit = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        Optional<Float> bite = bite(level, lens, grit);
        if (bite.isEmpty()) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable("feedback.lap.no_grit"), true);
            return InteractionResultHolder.pass(lens);
        }
        if (level.isClientSide)
            io.github.soundgoodizerfan.feedback.client.minigame.LapScreen.open(bite.get(), polish(lens));
        else
            SESSIONS.put(player.getUUID(), new Session(level.getGameTime(), hand, bite.get()));
        return InteractionResultHolder.sidedSuccess(lens, level.isClientSide);
    }

    /**
     * Grade a finished lapping (server). Rejects silently, consuming nothing, a lapping with no session, the wrong sample count, a negative
     * or over-long sample, more dwell than the ticks since the screen opened, or a lens or grit no longer in the hands.
     */
    public static void finish(ServerPlayer player, List<Integer> sectors) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null || sectors.size() != Lapping.SECTORS)
            return;
        ItemStack lens = player.getItemInHand(session.hand());
        ItemStack grit = player.getItemInHand(session.hand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        Level level = player.level();
        if (!lens.is(io.github.soundgoodizerfan.feedback.registry.FTags.LENSES) || bite(level, lens, grit).isEmpty())
            return;
        int[] dwell = new int[Lapping.SECTORS];
        long total = 0;
        for (int i = 0; i < dwell.length; i++) {
            dwell[i] = sectors.get(i);
            if (dwell[i] < 0 || dwell[i] > Lapping.MAX_TICKS)
                return;
            total += dwell[i];
        }
        if (total > Lapping.MAX_TICKS || total > level.getGameTime() - session.time() + 5)
            return;
        // The server reads the bite again, never the screen's.
        float bite = bite(level, lens, grit).get();
        float after = Lapping.polish(polish(lens), dwell, bite);
        ItemStack one = lens.split(1);
        MadeOf made = one.get(FDataComponents.MADE_OF.get());
        one.set(FDataComponents.MADE_OF.get(), new MadeOf(made.material(), made.stock(), made.cells(), made.variant(), made.flaw(),
                made.measures().withState("polish", after)));
        if (!player.getAbilities().instabuild)
            grit.shrink(1);
        if (lens.isEmpty())
            player.setItemInHand(session.hand(), one);
        else if (!player.getInventory().add(one))
            player.drop(one, false);
        int band = Math.min(3, (int) (after * 4f));
        player.displayClientMessage(Component.translatable("feedback.lap.result." + band), true);
    }
}
