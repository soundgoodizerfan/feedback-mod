// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.client.card.cards.*;
import io.github.soundgoodizerfan.feedback.process.ClientDeformations;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.ClientRemovals;
import io.github.soundgoodizerfan.feedback.process.ClientTable;

/**
 * Every kind of card the in-game guide can show, by the category id the wiki's recipe blocks use ({@code item@feedback:fuel}). A kind's
 * cards are made when asked for, from the client's copy of the data tables, so a guide page opened before a world has none.
 */
public final class CardKinds {

    private static final Map<String, Supplier<List<? extends CardView>>> KINDS = Map.ofEntries(
            Map.entry(FuelCard.KIND, () -> FuelCard.cards(ClientMaterials.get())),
            Map.entry(EngineeringCard.KIND, CardKinds::engineering),
            Map.entry("feedback:thermal_process", () -> wrap(CardSources.thermalCards(), ThermalProcessCard::new)),
            Map.entry("feedback:material_removal", () -> wrap(CardSources.withCuts(ClientRemovals.get()), RemovalCard::new)),
            Map.entry("feedback:mechanical_deformation", () -> wrap(java.util.stream.Stream.concat(ClientDeformations.get().stream(),
                    io.github.soundgoodizerfan.feedback.item.RecordStamperItem.cards(ClientMaterials.get()).stream()).toList(), DeformationCard::new)),
            Map.entry("feedback:soldering", () -> SolderingCard.cards(ClientMaterials.get())),
            Map.entry("feedback:circuit_chain", () -> CircuitChainCard.cards(ClientMaterials.get())),
            Map.entry("feedback:material_stats", () -> MaterialStatsCard.cards(ClientMaterials.get())),
            Map.entry("feedback:material_stats_thermal", () -> MaterialStatsCard.cards(ClientMaterials.get(), MaterialStatsCard.Domain.THERMAL)),
            Map.entry("feedback:material_stats_chemical", () -> MaterialStatsCard.cards(ClientMaterials.get(), MaterialStatsCard.Domain.CHEMICAL)),
            Map.entry("feedback:material_stats_electrical", () -> MaterialStatsCard.cards(ClientMaterials.get(), MaterialStatsCard.Domain.ELECTRICAL)),
            Map.entry("feedback:weapon_stats", () -> WeaponCard.cards(ClientMaterials.get())),
            Map.entry("feedback:magic_stats", () -> MagicStatsCard.cards(ClientMaterials.get())),
            Map.entry("feedback:brewing_ingredient", () -> BrewingIngredientCard.cards(ClientMaterials.get())),
            Map.entry("feedback:separation", () -> SeparationCard.plain(ClientMaterials.get())),
            Map.entry("feedback:separation_ore", () -> SeparationCard.ores(ClientMaterials.get())),
            Map.entry("feedback:mined", () -> MinedCard.cards(ClientMaterials.get())),
            Map.entry("feedback:ore_processing", () -> OreProcessingCard.cards(ClientMaterials.get())),
            Map.entry("feedback:potion_shape", () -> PotionShapeCard.cards(ClientMaterials.get())),
            Map.entry("feedback:reloading_press", () -> CardSources.pressCards(ClientMaterials.get())),
            Map.entry("feedback:mixture", () -> wrap(io.github.soundgoodizerfan.feedback.process.MixtureTable.get().clientEntries(), MixtureCard::new)),
            Map.entry("feedback:villager_trade", CardKinds::villagerTrades),
            Map.entry("feedback:gun_option", () -> wrap(io.github.soundgoodizerfan.feedback.weapon.GunOptions.get().clientEntries(), GunOptionCard::new)),
            Map.entry("feedback:gun_blueprint_pool", () -> new java.util.ArrayList<CardView>(GunBlueprintPoolCard.cards(io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.get().clientEntries()))),
            Map.entry("feedback:research", () -> ResearchCard.cards(io.github.soundgoodizerfan.feedback.modular.research.ResearchPlans.get().projected(),
                    io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.get().effects())),
            Map.entry("feedback:ore_vein", () -> wrap(io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get().clientEntries(), OreVeinCard::new)),
            Map.entry("feedback:basin", () -> wrap(io.github.soundgoodizerfan.feedback.geology.BasinTable.get().clientEntries(), BasinCard::new)),
            Map.entry("feedback:tool_table_part", () -> wrap(io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.options(
                    io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().all()), PartBenchPartCard::new)),
            Map.entry("feedback:tool_table_tool", CardKinds::tools));

    private static <T> List<CardView> wrap(List<T> data, java.util.function.Function<T, ? extends CardView> card) {
        List<CardView> out = new java.util.ArrayList<>();
        for (T t : data)
            out.add(card.apply(t));
        return out;
    }

    /** Both sides of a trade: what villagers sell, then what they buy. */
    public static List<CardView> villagerTrades() {
        List<CardView> out = wrap(io.github.soundgoodizerfan.feedback.village.GoodsTable.get().clientEntries(), GoodsCard::new);
        out.addAll(wrap(io.github.soundgoodizerfan.feedback.village.BuysTable.get().clientEntries(), BuysCard::new));
        return out;
    }

    /** One tool card per pattern of each modular type. */
    private static List<CardView> tools() {
        List<CardView> out = new java.util.ArrayList<>();
        io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().all().keySet().forEach(id -> out.add(new PartBenchToolCard(id)));
        return out;
    }

    /** Every engineering recipe the client holds, then a default build of each complex modular type. */
    private static List<EngineeringCard> engineering() {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        List<EngineeringCard> out = new java.util.ArrayList<>();
        if (level != null)
            for (var holder : level.getRecipeManager().getAllRecipesFor(io.github.soundgoodizerfan.feedback.registry.FEngineering.TYPE.get()))
                out.add(EngineeringCard.of(holder.id(), holder.value()));
        List<EngineeringCard> recipes = List.copyOf(out);
        out.addAll(EngineeringCard.generated(io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types()));
        out.addAll(EngineeringCard.prototypes(io.github.soundgoodizerfan.feedback.modular.treatise.ProofTable.get().clientEntries(),
                io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types(), recipes));
        return out;
    }

    private CardKinds() {
    }

    /** The cards of a kind, or empty for an id no kind answers to. */
    public static List<? extends CardView> of(String kind) {
        var supplier = KINDS.get(kind);
        if (supplier == null)
            return List.of();
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != cachedFor) {
            cache.clear();
            cachedFor = level;
        }
        return cache.computeIfAbsent(kind, k -> supplier.get());
    }

    /** Cards are made once per world: a kind's cards depend on the tables the client holds, which change only on joining. */
    private static final Map<String, List<? extends CardView>> cache = new java.util.HashMap<>();
    private static Object cachedFor;

    public static boolean known(String kind) {
        return KINDS.containsKey(kind);
    }

    public static Iterable<String> ids() {
        return KINDS.keySet();
    }
}
