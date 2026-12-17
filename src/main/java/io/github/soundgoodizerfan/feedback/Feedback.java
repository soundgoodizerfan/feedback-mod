// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FCapabilities;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FFluidTypes;
import io.github.soundgoodizerfan.feedback.registry.FFluids;
import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;

import com.mojang.logging.LogUtils;

import org.slf4j.Logger;

import io.github.soundgoodizerfan.feedback.control.data.DataLinkManager;
import io.github.soundgoodizerfan.feedback.machine.pulley.BeltLinkManager;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerCommitPayload;
import io.github.soundgoodizerfan.feedback.net.DeformationSyncPayload;
import io.github.soundgoodizerfan.feedback.net.MaterialSyncPayload;
import io.github.soundgoodizerfan.feedback.net.RemovalSyncPayload;
import io.github.soundgoodizerfan.feedback.net.AmbientSyncPayload;
import io.github.soundgoodizerfan.feedback.net.ThermalProcessSyncPayload;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.process.CastingTable;
import io.github.soundgoodizerfan.feedback.process.DeformationTable;
import io.github.soundgoodizerfan.feedback.process.FormTable;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.RemovalTable;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import io.github.soundgoodizerfan.feedback.net.ToolScrollPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Feedback.MOD_ID)
public class Feedback {

    public static final String MOD_ID = "feedback";

    public static final Logger LOGGER = LogUtils.getLogger();

    public Feedback(IEventBus modBus, ModContainer container) {
        io.github.soundgoodizerfan.feedback.process.MaterialFacets.init();
        io.github.soundgoodizerfan.feedback.core.EventTrigger.register(modBus);
        io.github.soundgoodizerfan.feedback.robot.RobotChannel.declareSignals();
        io.github.soundgoodizerfan.feedback.suit.WearerChannel.declareSignals();
        FFluidTypes.register(modBus);
        FFluids.register(modBus);
        io.github.soundgoodizerfan.feedback.compat.lso.LsoCompat.init(modBus);
        io.github.soundgoodizerfan.feedback.registry.FCrops.init();
        FBlocks.register(modBus);
        modBus.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap::onExtendPoi);
        modBus.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap::onAddBlocks);
        FItems.register(modBus);
        FVehicles.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FLogistics.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FStore.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FAutomation.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FWeapons.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FSounds.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FEffects.register(modBus);
        io.github.soundgoodizerfan.feedback.compat.magic.MagicBlocks.register(modBus);
        FBlockEntities.register(modBus);
        FMenus.register(modBus);
        FCreativeTabs.register(modBus);
        FDataComponents.register(modBus);
        io.github.soundgoodizerfan.feedback.potion.PotionAttachments.register(modBus);
        io.github.soundgoodizerfan.feedback.modular.attunement.ReservoirKinds.registerAttachments(modBus);
        io.github.soundgoodizerfan.feedback.modular.attunement.GrudgeKinds.registerAttachments(modBus);
        FCapabilities.register(modBus);
        FRecipes.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FEngineering.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FModular.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FEntities.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FCombat.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FWorldgen.register(modBus);
        io.github.soundgoodizerfan.feedback.registry.FVillage.register(modBus);
        io.github.soundgoodizerfan.feedback.guide.UnifiedTheory.register(modBus);
        // Thaumaturge's wand parts in Feedback's materials: reached by reflection, only when it is loaded (compat/thaumaturge/api is compile-only against its API).
        if (net.neoforged.fml.ModList.get().isLoaded("thaumaturge")) {
            try {
                Class.forName("io.github.soundgoodizerfan.feedback.compat.thaumaturge.api.ThaumaturgeWands").getMethod("init", IEventBus.class).invoke(null, modBus);
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Thaumaturge is present but its wand parts could not be registered: {}", e.toString());
            }
        }

        // Ars Nouveau's glyph, spell receiver capability and guide entries: reached by reflection, only when it is loaded (compat/ars/api is compile-only against its jar).
        if (net.neoforged.fml.ModList.get().isLoaded("ars_nouveau")) {
            try {
                Class.forName("io.github.soundgoodizerfan.feedback.compat.ars.api.ArsApi").getMethod("init", IEventBus.class).invoke(null, modBus);
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Ars Nouveau is present but its compat could not be registered: {}", e.toString());
            }
        }

        // Iron's Spells: stagger breaks casts, mana linings and the ward gauge's reading (compat/irons/api is compile-only against its jar).
        if (net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks"))
            io.github.soundgoodizerfan.feedback.compat.irons.IronsCompat.init(modBus);

        // Goety's events and soul interface: by class name and method handle, so nothing of it is linked (compat/goety).
        io.github.soundgoodizerfan.feedback.compat.goety.GoetyRegistry.register(modBus);
        io.github.soundgoodizerfan.feedback.compat.malum.MalumRegistry.register(modBus);
        if (net.neoforged.fml.ModList.get().isLoaded("goety")) {
            io.github.soundgoodizerfan.feedback.compat.goety.GoetyHooks.init();
            // The foci and the soul channeler need Goety's types: compile-only, so left out of a build made without its jar.
            try {
                Class.forName("io.github.soundgoodizerfan.feedback.compat.goety.api.GoetyApi").getMethod("init", IEventBus.class).invoke(null, modBus);
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Goety is present but its spells could not be registered: {}", e.toString());
            }
        }

        if (net.neoforged.fml.ModList.get().isLoaded("malum"))
            io.github.soundgoodizerfan.feedback.compat.malum.MalumCompat.initCommon();
        // Malum's codex entries (client only; the one class that names Malum is compat/malum/MalumCompat).
        if (net.neoforged.fml.ModList.get().isLoaded("malum") && net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            io.github.soundgoodizerfan.feedback.compat.malum.MalumCompat.initClient();

        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, io.github.soundgoodizerfan.feedback.robot.RobotConfig.SPEC);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, io.github.soundgoodizerfan.feedback.core.NuclearConfig.SPEC, "feedback-nuclear.toml");
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, io.github.soundgoodizerfan.feedback.combat.cast.JewelConfig.SPEC, "feedback-jewels.toml");
        modBus.addListener(io.github.soundgoodizerfan.feedback.robot.RobotTickets::register);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) ->
        {
            io.github.soundgoodizerfan.feedback.robot.RobotTickets.reset();
            io.github.soundgoodizerfan.feedback.robot.RobotCaps.reset();
        });
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,
                    io.github.soundgoodizerfan.feedback.client.ClientSettings.SPEC);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                    net.neoforged.neoforge.client.gui.ConfigurationScreen::new);

        NeoForge.EVENT_BUS.addListener(Feedback::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.process.CropClimate::onGrow);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.modular.item.ModularEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.modular.item.ModularEvents::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.combat.tether.Tethers::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.modular.item.ModularEvents::onShieldBlock);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.modular.item.ModularEvents::onGrindstone);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.modular.item.ModularEvents::onSpectacleReach);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.VillageEvents::onInteract);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.MarketDay::onLevelTick);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.Freight::onLevelTick);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.VillagePieces::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.RaidEvents::onJoin);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.village.RaidEvents::onDrops);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.machine.blockcamera.BlockCameraWatch::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons::onDrops);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVeinStrip::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap::onBlockPlaced);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.worldgen.VanillaVesselSwap::onServerTick);
        NeoForge.EVENT_BUS.addListener(Feedback::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(Feedback::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.core.hazard.HazardEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.core.hazard.HazardEvents::onDeath);
        NeoForge.EVENT_BUS.addListener(io.github.soundgoodizerfan.feedback.core.hazard.HazardEvents::onRightClickBlock);
        modBus.addListener(Feedback::registerPayloads);
        modBus.addListener(io.github.soundgoodizerfan.feedback.data.FeedbackData::gather);
    }

    /** Drops a half-made data link rather than let it outlive the session. */
    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        DataLinkManager.get().clear(event.getEntity());
        BeltLinkManager.get().clear(event.getEntity());
    }

    /**
     * The process tables are datapack data, so they reload with the server rather than with
     * resources. Three of them -- deformation, removal and thermal process -- are also sent to the
     * client (see {@link #onDatapackSync}), but only so JEI can print requirements; nothing on the
     * client computes with them.
     */
    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(AmbientTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.fitting.FittingLooks.Models.get());
        event.addListener(io.github.soundgoodizerfan.feedback.fitting.FittingLooks.Anchors.get());
        event.addListener(io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.core.hazard.AmbientRadiation.get());
        event.addListener(io.github.soundgoodizerfan.feedback.modular.combat.ShieldSources.get());
        event.addListener(io.github.soundgoodizerfan.feedback.suit.MobHeat.get());
        event.addListener(MaterialTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.Ages.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.CompoundTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.potion.PotionMap.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.FoodPerk.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.FoodNames.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.CropClimate.get());
        event.addListener(FormTable.get());
        event.addListener(ThermalProcessTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.Machining.get());
        event.addListener(io.github.soundgoodizerfan.feedback.process.MixtureTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.village.CommissionTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.village.GoodsTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.village.BuysTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.worldgen.OreDimensionTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.geology.BasinTable.get());
        event.addListener(io.github.soundgoodizerfan.feedback.modular.schema.GearData.get());
        event.addListener(io.github.soundgoodizerfan.feedback.weapon.GunOptions.get());
        event.addListener(io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.get());
        event.addListener(io.github.soundgoodizerfan.feedback.modular.research.ResearchPlans.get());
        event.addListener(io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.get());
        event.addListener(io.github.soundgoodizerfan.feedback.combat.skill.SkillTrees.get());
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        io.github.soundgoodizerfan.feedback.net.AimPayloads.register(event.registrar("3"));
        event.registrar("3")
                .playToClient(io.github.soundgoodizerfan.feedback.net.DataSelectionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.DataSelectionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.DataSelectionPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.InstrumentSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.InstrumentSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.InstrumentSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.DataLinksPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.DataLinksPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.DataLinksPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.PingPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PingPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PingPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SkillWispPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SkillWispPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SkillWispPayload::handle)
                .playToClient(AmbientSyncPayload.TYPE, AmbientSyncPayload.STREAM_CODEC,
                        AmbientSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.FittingLookSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.FittingLookSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.FittingLookSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SurveyPinPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SurveyPinPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SurveyPinPayload::handle)
                .playToClient(MaterialSyncPayload.TYPE, MaterialSyncPayload.STREAM_CODEC,
                        MaterialSyncPayload::handle)
                .playToClient(DeformationSyncPayload.TYPE, DeformationSyncPayload.STREAM_CODEC,
                        DeformationSyncPayload::handle)
                .playToClient(RemovalSyncPayload.TYPE, RemovalSyncPayload.STREAM_CODEC,
                        RemovalSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GoodsSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GoodsSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GoodsSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunBlueprintPoolSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunBlueprintPoolSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunBlueprintPoolSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.AgeSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.AgeSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.AgeSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.BuysSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.BuysSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.BuysSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.ResearchSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ResearchSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ResearchSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.VillagerStatePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.VillagerStatePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.VillagerStatePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.BoardStatePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.BoardStatePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.BoardStatePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PhysicsWandPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PhysicsWandPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PhysicsWandPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.DieCutOpenPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.DieCutOpenPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.DieCutOpenPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.DieCutPickPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.DieCutPickPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.DieCutPickPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.VillagerActionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.VillagerActionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.VillagerActionPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.MixtureSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MixtureSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MixtureSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.WorldgenSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.WorldgenSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.WorldgenSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.PotionEffectSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PotionEffectSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PotionEffectSyncPayload::handle)
                .playToClient(ThermalProcessSyncPayload.TYPE, ThermalProcessSyncPayload.STREAM_CODEC,
                        ThermalProcessSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunOptionSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunOptionSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunOptionSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.AttunementSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.AttunementSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.AttunementSyncPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.EnchantBeginPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.EnchantBeginPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.EnchantBeginPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.RavenDialPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.RavenDialPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.RavenDialPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.EnchantFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.EnchantFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.EnchantFinishPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GearDataSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GearDataSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GearDataSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.StoreViewPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StoreViewPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StoreViewPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.DockNamePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.DockNamePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.DockNamePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.BenchNamePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.BenchNamePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.BenchNamePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.StoreRequestPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StoreRequestPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StoreRequestPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.StoreWatchPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StoreWatchPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StoreWatchPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.BeltRunPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.BeltRunPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.BeltRunPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PhotoPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PhotoPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PhotoPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.RadioKeyPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.RadioKeyPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.RadioKeyPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.SightingPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SightingPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SightingPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Request.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Request.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Request::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Tile.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Tile.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GapMapPayloads.Tile::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SpaceFadePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SpaceFadePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SpaceFadePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.HudReadoutPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.FoodClockPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.FoodClockPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.FoodClockPayload::handle)
                .playToServer(ProgrammerCommitPayload.TYPE, ProgrammerCommitPayload.STREAM_CODEC,
                        ProgrammerCommitPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.LinkRenamePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerSettingsPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerSettingsPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerSettingsPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerFileActionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerFileActionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerFileActionPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload.Listing.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload.Listing.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload.Listing::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Open.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Open.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Open::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Saved.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Saved.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload.Saved::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload.Completed.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload.Completed.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload.Completed::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.control.computer.ComputerNetPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerNetPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.control.computer.ComputerNetPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.MortarPutPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MortarPutPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MortarPutPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.MortarTakePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MortarTakePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MortarTakePayload::handle)
                .playToServer(ToolScrollPayload.TYPE, ToolScrollPayload.STREAM_CODEC,
                        ToolScrollPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.SwingStartPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SwingStartPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SwingStartPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SwingPlayPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SwingPlayPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SwingPlayPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.AimPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.AimPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.AimPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.AimPlayPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.AimPlayPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.AimPlayPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.MeleeSweepPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MeleeSweepPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MeleeSweepPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.OffhandStrikePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.OffhandStrikePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.OffhandStrikePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GrappleReleasePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GrappleReleasePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GrappleReleasePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.StancePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StancePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StancePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.StanceSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StanceSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StanceSyncPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ChargePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ChargePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ChargePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.ChargeStagePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ChargeStagePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ChargeStagePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.CreativeSourcePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.CreativeSourcePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.CreativeSourcePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ModularBlueprintPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ModularBlueprintPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ModularBlueprintPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PrepRecipeWritePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PrepRecipeWritePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PrepRecipeWritePayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PressPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PressPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PressPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunReloadPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunReloadPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunReloadPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunPumpPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunPumpPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunPumpPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PulseTriggerPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PulseTriggerPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PulseTriggerPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunOptionPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunOptionPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunOptionPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunUnloadPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunUnloadPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunUnloadPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunFirePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunFirePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunFirePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SizeUpPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SizeUpPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SizeUpPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunImpactPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunImpactPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunImpactPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SpellFxPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SpellFxPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SpellFxPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.EnergyBeamPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.EnergyBeamPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.EnergyBeamPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.CoinFlipPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.CoinFlipPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.CasterStreamPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.CasterStreamPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.CasterStreamPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.CastShowPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.CastShowPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.CastShowPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.kick.KickRecoilPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.kick.KickRecoilPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.kick.KickRecoilPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.kick.KickTumblePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.kick.KickTumblePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.kick.KickTumblePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunTracerPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunTracerPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunTracerPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunHitMarkPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunHitMarkPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunHitMarkPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.GunKickPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunKickPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunKickPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GunSwingPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GunSwingPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GunSwingPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramOpenPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramOpenPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramOpenPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramDataPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramDataPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramDataPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramRequestPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramRequestPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.vehicle.diagram.DiagramRequestPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.vehicle.seat.SeatKeyPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.vehicle.seat.SeatKeyPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.vehicle.seat.SeatKeyPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ForgeBeginPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ForgeBeginPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ForgeBeginPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ForgeFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ForgeFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ForgeFinishPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.WorkBeginPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.WorkBeginPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.WorkBeginPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.WorkFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.WorkFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.WorkFinishPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ShingleBeginPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ShingleBeginPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ShingleBeginPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ShingleFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ShingleFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ShingleFinishPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.ScopeTracePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ScopeTracePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ScopeTracePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MinigameOpenPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.ResearchOpenPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ResearchOpenPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ResearchOpenPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.ResearchResultPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ResearchResultPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ResearchResultPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.MinigameSamplesPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.MinigameSamplesPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.MinigameSamplesPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.GearCutterPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.GearCutterPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.GearCutterPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.SolderFinishPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SolderFinishPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SolderFinishPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.StandInputPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StandInputPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StandInputPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.CompoundSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.CompoundSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.CompoundSyncPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.StandStatePayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.StandStatePayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.StandStatePayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.feel.FeelPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.feel.FeelPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.feel.FeelPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.ThermalFeedPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.ThermalFeedPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.ThermalFeedPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.net.SuitPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SuitPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SuitPayload::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.net.SuitSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.net.SuitSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.net.SuitSyncPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.modular.part.PackPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.modular.part.PackPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.modular.part.PackPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.parry.ParryPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.parry.ParryPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.parry.ParryPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.roll.RollPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.roll.RollPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.roll.RollPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.whip.WhipPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.whip.WhipPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.whip.WhipPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.punch.PunchPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.punch.PunchPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.punch.PunchPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.roll.WallKickPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.roll.WallKickPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.roll.WallKickPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Fire.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Fire.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Fire::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Release.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Release.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Release::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Slot.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Slot.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Slot::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.skill.SkillTreeSyncPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.skill.SkillTreeSyncPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.skill.SkillTreeSyncPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.skill.SkillBuyPayload.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.skill.SkillBuyPayload.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.skill.SkillBuyPayload::handle)
                .playToServer(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkInput.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkInput.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkInput::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkState.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkState.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.MarkState::handle)
                .playToClient(io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Turn.TYPE,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Turn.STREAM_CODEC,
                        io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads.Turn::handle);
    }

    /**
     * Hand the client the deformation, removal and thermal-process tables whenever the server's
     * copy could have changed.
     * <p>
     * The client needs it only to display requirements, which philosophy 10 gives away for free.
     * A null player means this was a {@code /reload} rather than a login, so everybody gets it.
     */
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        send(event, new AmbientSyncPayload(AmbientTable.get().entries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.FittingLookSyncPayload(
                io.github.soundgoodizerfan.feedback.fitting.FittingLooks.models(), io.github.soundgoodizerfan.feedback.fitting.FittingLooks.anchors()));
        send(event, new MaterialSyncPayload(MaterialTable.get().materials()));
        send(event, new DeformationSyncPayload(DeformationTable.get().entries()));
        send(event, new RemovalSyncPayload(RemovalTable.get().entries()));
        send(event, new ThermalProcessSyncPayload(ThermalProcessTable.get().syncEntries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.GunOptionSyncPayload(
                io.github.soundgoodizerfan.feedback.weapon.GunOptions.get().options()));
        send(event, new io.github.soundgoodizerfan.feedback.net.CompoundSyncPayload(
                io.github.soundgoodizerfan.feedback.process.CompoundTable.get().all()));
        send(event, new io.github.soundgoodizerfan.feedback.net.AttunementSyncPayload(
                io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.get().effects()));
        send(event, new io.github.soundgoodizerfan.feedback.net.GearDataSyncPayload(
                io.github.soundgoodizerfan.feedback.modular.schema.GearData.get().raw()));
        send(event, new io.github.soundgoodizerfan.feedback.net.MixtureSyncPayload(io.github.soundgoodizerfan.feedback.process.MixtureTable.get().entries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.GoodsSyncPayload(io.github.soundgoodizerfan.feedback.village.GoodsTable.get().entries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.GunBlueprintPoolSyncPayload(io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.get().listings()));
        send(event, new io.github.soundgoodizerfan.feedback.net.AgeSyncPayload(io.github.soundgoodizerfan.feedback.process.Ages.get().all()));
        send(event, new io.github.soundgoodizerfan.feedback.net.BuysSyncPayload(io.github.soundgoodizerfan.feedback.village.BuysTable.get().entries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.ResearchSyncPayload(
                io.github.soundgoodizerfan.feedback.modular.research.ResearchPlans.get().appSubjects()));
        send(event, new io.github.soundgoodizerfan.feedback.net.WorldgenSyncPayload(
                io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable.get().entries(),
                io.github.soundgoodizerfan.feedback.geology.BasinTable.get().entries()));
        send(event, new io.github.soundgoodizerfan.feedback.net.PotionEffectSyncPayload(
                io.github.soundgoodizerfan.feedback.potion.PotionMap.get().effects()));
        send(event, new io.github.soundgoodizerfan.feedback.combat.skill.SkillTreeSyncPayload(
                io.github.soundgoodizerfan.feedback.combat.skill.SkillTrees.get().trees()));
    }

    private static void send(OnDatapackSyncEvent event,
                             net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        if (event.getPlayer() != null)
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
        else
            PacketDistributor.sendToAllPlayers(payload);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
