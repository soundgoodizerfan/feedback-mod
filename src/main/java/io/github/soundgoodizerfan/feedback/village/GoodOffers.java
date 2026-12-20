// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.village;

import java.util.Optional;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * The goods table as vanilla offers, added on top of whatever vanilla and other mods already gave the merchant. Vanilla then owns uses, restock,
 * trade XP, level-up, demand and gossip prices for them, exactly as for any other offer.
 */
public final class GoodOffers {

    private GoodOffers() {
    }

    /** The offer a line becomes for {@code m}, or null when the line is not sold to this merchant (its type or guild tier). */
    static MerchantOffer offer(Good g, AbstractVillager m, RandomSource rnd) {
        if (m instanceof Villager v) {
            Guilds.Guild guild = Guilds.of(v);
            if (g.guildTier() > (guild == null ? 0 : guild.tier()) || !g.types().isEmpty() && !g.types().contains(VillageEconomy.villagerType(m)))
                return null;
        }
        ItemStack stack = VillageEconomy.stackFor(g, rnd);
        if (stack.isEmpty())
            return null;
        return new MerchantOffer(new ItemCost(Items.EMERALD, g.price()), Optional.empty(), stack, g.stock(), VillageTuning.BUY_XP, 0.05f);
    }

    /** Called when a villager's trades roll for its current level (first job, each level-up): adds every line of its profession at that level. */
    public static void addFor(Villager v) {
        var offers = v.getOffers();
        int level = VillageEconomy.level(v);
        for (Good g : GoodsTable.get().forProfession(VillageEconomy.profession(v)))
            if (g.level() == level) {
                MerchantOffer o = offer(g, v, v.getRandom());
                if (o != null)
                    offers.add(o);
            }
    }

    /** The regional wanderer carries all of its own table on top of vanilla's pick. */
    static void addRegional(net.minecraft.world.entity.npc.WanderingTrader t) {
        var offers = t.getOffers();
        for (Good g : GoodsTable.get().forProfession(MarketDay.REGIONAL_PROFESSION)) {
            MerchantOffer o = offer(g, t, t.getRandom());
            if (o != null)
                offers.add(o);
        }
    }

    /** The wanderer's table joins vanilla's generic pool, so it carries a few of them at random as it always has. */
    public static void onWanderer(WandererTradesEvent event) {
        for (Good g : GoodsTable.get().forProfession(VillageEconomy.WANDERER))
            event.getGenericTrades().add((trader, rnd) -> trader instanceof AbstractVillager m ? offer(g, m, rnd) : null);
    }
}
