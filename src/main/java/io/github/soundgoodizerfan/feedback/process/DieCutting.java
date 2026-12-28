// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Hand-cutting the first die of a family: a die-stock ingot clamped in the vice is marked with the family the player picks
 * ({@link FDataComponents#DIE_CUT}, the family-pick screen), and a hard enough file then cuts it into that family's die in the ingot's metal,
 * through the form steps {@code form/ingot_to_<family>_die_cut.json} (operation {@code file}, die {@code cut_<family>}), the same removal as any
 * file work: the tool must out-harden the stock, each stroke is {@code St} over hardness. Knowing how is Machine Shop Treatise I, which makes the first cut and so proves II; II is
 * ({@link #TREATISE}), held as {@link Treatises} counts it; later dies of a family are sunk from a master at the Engineering Table
 * ({@code EngineeringRecipe.sinksDie}), which the same volume opens.
 */
public final class DieCutting {

    /** The treatise volume that opens hand-cutting and die sinking. */
    public static final School SCHOOL = School.MACHINE_SHOP;
    public static final int VOLUME = 2;

    /** The die string of a cutting step ({@code cut_bullet}); no die family ever has this prefix, so a seated die never selects one. */
    public static final String PREFIX = "cut_";

    private DieCutting() {
    }

    /** Whether {@code family} (a form such as {@code bullet}) has a die form. */
    public static boolean family(String family) {
        return family != null && !family.isEmpty() && FormItems.types().containsKey(family + "_die")
                && !FormItems.dieFamily(family + "_die").isEmpty();
    }

    /** Every family that can be cut, sorted. */
    public static List<String> families() {
        List<String> out = new ArrayList<>();
        for (String form : FormItems.types().keySet())
            if (form.endsWith("_die") && !FormItems.dieFamily(form).isEmpty() && !form.equals("swage_block"))
                out.add(form.substring(0, form.length() - 4));
        out.sort(String::compareTo);
        return out;
    }

    /** Whether {@code stack} is an ingot of a metal that holds an edge, which a die can be cut in. */
    public static boolean stock(ItemStack stack, Level level) {
        if (stack.isEmpty())
            return false;
        var found = Material.find(ClientMaterials.on(level), stack.getItem());
        return found.isPresent() && found.get().form().equals("ingot") && found.get().material().traits().contains(Material.Trait.DIE_STOCK);
    }

    /** The family {@code stack} is marked for, or empty. */
    public static String marked(ItemStack stack) {
        return stack.getOrDefault(FDataComponents.DIE_CUT.get(), "");
    }

    /** The die string a file stroke on {@code stack} answers to: {@code cut_<family>} when it is marked, else empty. */
    public static String die(ItemStack stack) {
        String family = marked(stack);
        return family.isEmpty() ? "" : PREFIX + family;
    }

    /**
     * Whether the player holds Machine Shop II, or I: cutting the first die by hand is how II is proven. Held in the inventory, a binder, or
     * a shelf touching the vice at {@code pos}.
     */
    public static boolean known(Player player, Level level, BlockPos pos) {
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        return Treatises.has(player, access, SCHOOL, VOLUME) || Treatises.has(player, access, SCHOOL, VOLUME - 1);
    }

    /**
     * {@code die} has just been cut by hand at {@code pos}. When the cutter lacks Machine Shop II it is marked as their proof of it
     * ({@link FModular#DIE_PROOF}), which the Engineering Table writes up; the die stays a working die.
     */
    public static void proven(ServerLevel level, Player player, BlockPos pos, ItemStack die) {
        if (Treatises.has(player, ContainerLevelAccess.create(level, pos), SCHOOL, VOLUME))
            return;
        String volume = SCHOOL.id() + ":" + VOLUME;
        die.set(FModular.DIE_PROOF.get(), volume);
        Prototypes.announce(level, pos, "message.feedback.prototype.die_proven", volume);
    }

    /** The ingot of {@code stack}'s metal as the die of {@code family} it would be cut into, or empty. */
    public static ItemStack dieOf(ItemStack stack, String family, Level level) {
        var found = Material.find(ClientMaterials.on(level), stack.getItem());
        if (found.isEmpty())
            return ItemStack.EMPTY;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(FormItems.itemId(found.get().id(), family + "_die"))
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }
}
