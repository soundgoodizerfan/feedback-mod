// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FFluidTypes;
import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.client.bench.BenchScreen;
import io.github.soundgoodizerfan.feedback.client.bench.BlueprintTableScreen;
import io.github.soundgoodizerfan.feedback.client.bench.EngineeringTableScreen;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.client.combat.GrappleHookRenderer;
import io.github.soundgoodizerfan.feedback.client.combat.GrappleSwing;
import io.github.soundgoodizerfan.feedback.client.combat.OffhandStrikeClient;
import io.github.soundgoodizerfan.feedback.client.desktop.ComputerScreen;
import io.github.soundgoodizerfan.feedback.client.gun.GunClient;
import io.github.soundgoodizerfan.feedback.client.gun.GunHud;
import io.github.soundgoodizerfan.feedback.client.hud.AimHud;
import io.github.soundgoodizerfan.feedback.client.hud.CastHud;
import io.github.soundgoodizerfan.feedback.client.hud.FeelClient;
import io.github.soundgoodizerfan.feedback.client.hud.HudReadouts;
import io.github.soundgoodizerfan.feedback.client.hud.ItemInfoHud;
import io.github.soundgoodizerfan.feedback.client.hud.OffhandHud;
import io.github.soundgoodizerfan.feedback.client.hud.ParryHud;
import io.github.soundgoodizerfan.feedback.client.hud.RollReadyHud;
import io.github.soundgoodizerfan.feedback.client.hud.SizeUpHud;
import io.github.soundgoodizerfan.feedback.client.hud.LooseHud;
import io.github.soundgoodizerfan.feedback.client.hud.SkillGainHud;
import io.github.soundgoodizerfan.feedback.client.hud.StoredHud;
import io.github.soundgoodizerfan.feedback.client.item.ThrownWeaponRenderer;
import io.github.soundgoodizerfan.feedback.client.minigame.EnchantScreen;
import io.github.soundgoodizerfan.feedback.client.minigame.StandScreen;
import io.github.soundgoodizerfan.feedback.client.render.BeltHeadRenderer;
import io.github.soundgoodizerfan.feedback.client.render.BeltModuleRenderer;
import io.github.soundgoodizerfan.feedback.client.render.GlowRenderer;
import io.github.soundgoodizerfan.feedback.client.render.MechanicalHammerRenderer;
import io.github.soundgoodizerfan.feedback.client.render.PivotMastRenderer;
import io.github.soundgoodizerfan.feedback.client.render.PulleyRenderer;
import io.github.soundgoodizerfan.feedback.client.render.RotatingRenderer;
import io.github.soundgoodizerfan.feedback.client.render.RotatingVisual;
import io.github.soundgoodizerfan.feedback.client.render.SkilletRenderer;
import io.github.soundgoodizerfan.feedback.client.render.SpinningParts;
import io.github.soundgoodizerfan.feedback.client.render.SteamCloudRenderer;
import io.github.soundgoodizerfan.feedback.client.render.StockpotRenderer;
import io.github.soundgoodizerfan.feedback.client.render.WorkpieceRenderer;
import io.github.soundgoodizerfan.feedback.client.screen.BoardScreen;
import io.github.soundgoodizerfan.feedback.client.screen.CastingBasinScreen;
import io.github.soundgoodizerfan.feedback.client.screen.CounterScreen;
import io.github.soundgoodizerfan.feedback.client.screen.CrucibleScreen;
import io.github.soundgoodizerfan.feedback.client.screen.DepotScreen;
import io.github.soundgoodizerfan.feedback.client.screen.MaterialProbeScreen;
import io.github.soundgoodizerfan.feedback.client.screen.MixerScreen;
import io.github.soundgoodizerfan.feedback.client.screen.PackKey;
import io.github.soundgoodizerfan.feedback.client.screen.ProgrammerScreen;
import io.github.soundgoodizerfan.feedback.client.screen.ReloadingPressScreen;
import io.github.soundgoodizerfan.feedback.client.screen.StyleScreen;
import io.github.soundgoodizerfan.feedback.client.screen.ThermalVesselScreen;
import io.github.soundgoodizerfan.feedback.client.screen.VillagerScreen;
import io.github.soundgoodizerfan.feedback.client.suit.SuitHud;
import io.github.soundgoodizerfan.feedback.client.suit.SuitKeys;
import io.github.soundgoodizerfan.feedback.client.suit.ThermalOverlay;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Client registration. The whole class is {@link Dist#CLIENT}, and has to be: Flywheel is a
 * client-only mod, so a dedicated server that so much as resolved these class references would
 * fail to start.
 *
 * <p>Every spinning block is named twice here — once for a visualizer, once for the fallback
 * renderer — and a third time on the block itself, as a {@code RenderShape} that keeps it out of
 * the chunk mesh. All three are required together. Two of them and the block is drawn twice, or
 * not at all.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FClientSetup {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FModular.PLACED_PACK_ENTITY.get(),
                io.github.soundgoodizerfan.feedback.client.render.PlacedPackRenderer::new);
        // Fittable holders with no renderer of their own draw their fittings through the shared one; a shaft, a vessel and a crucible
        // call FittingRenderer.draw from theirs.
        event.registerBlockEntityRenderer(FBlockEntities.CABLE.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        // Shaft machines with nothing else to draw: registered so a motor or coil fitted to one is drawn (AdapterRenderMixin).
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.FREEWHEEL.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.DIFFERENTIAL.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.GEAR_CUTTER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.CREATIVE_CONTROLLER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.CREATIVE_ROTATION.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.DERRICK_BASE.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.GAS_CENTRIFUGE.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.MAGMA_HEAD.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.WELLHEAD.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.REBOILER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.REACTOR.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.GAS_TURBINE.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.THRESHER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.VACUUM_DRYER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FBlockEntities.VACUUM_PUMP.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FAutomation.CRUSH_HEAD_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FAutomation.STOKER_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FAutomation.KILN_ZONE_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FVehicles.JET_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.VALVE.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.BOILER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.COMPRESSOR.get(), io.github.soundgoodizerfan.feedback.client.render.MachinePartsRenderer.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.SPRING_MOUNT.get(), io.github.soundgoodizerfan.feedback.client.render.SpringRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.DRIVE_JOINT.get(), io.github.soundgoodizerfan.feedback.client.render.DriveShaftRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ROTARY_BEARING.get(), io.github.soundgoodizerfan.feedback.client.render.BearingCaps.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.CONTROLLER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ELECTRIC_CONTROLLER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.COMPUTER.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FVehicles.ENGINE_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FVehicles.TRANSMISSION_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.FittingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.MECHANICAL_HAMMER.get(), MechanicalHammerRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.CRANK_LINKAGE.get(), io.github.soundgoodizerfan.feedback.client.render.CrankLinkageRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FVehicles.THRUSTER_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.ThrusterRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.BELLOWS.get(), io.github.soundgoodizerfan.feedback.client.render.BellowsRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.HAND_BELLOWS.get(), io.github.soundgoodizerfan.feedback.client.render.HandBellowsRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.OSCILLOSCOPE.get(), io.github.soundgoodizerfan.feedback.client.render.OscilloscopeTraceRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.PHOSPHOR_DISPLAY.get(), io.github.soundgoodizerfan.feedback.client.render.PhosphorDisplayRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.PLANTED_PICK.get(), io.github.soundgoodizerfan.feedback.client.combat.PlantedPickRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.PLANTED_SHIELD.get(),
                io.github.soundgoodizerfan.feedback.client.combat.PlantedShieldRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.PITON.get(), io.github.soundgoodizerfan.feedback.client.combat.LineRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.FEAST.get(), io.github.soundgoodizerfan.feedback.client.render.FeastRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.SHEAVE.get(), io.github.soundgoodizerfan.feedback.client.combat.HoistRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.WINCH.get(), io.github.soundgoodizerfan.feedback.client.combat.LineRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.DISCUS.get(), io.github.soundgoodizerfan.feedback.client.combat.DiscusRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.EMPTY_COAT.get(), io.github.soundgoodizerfan.feedback.client.item.EmptyCoatRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.THROWN_WEAPON.get(),
                ThrownWeaponRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.GRAPPLE_HOOK.get(),
                GrappleHookRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.POTION_BOTTLE.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.NUCLEAR_CORE.get(),
                io.github.soundgoodizerfan.feedback.client.render.NuclearCoreRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.GRENADE.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);

        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.STEAM_CLOUD.get(), SteamCloudRenderer::new);
        event.registerEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FEntities.ROBOT.get(),
                io.github.soundgoodizerfan.feedback.client.robot.RobotRenderer::new);

        event.registerBlockEntityRenderer(FBlockEntities.SHAFT.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.COG.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.HAND_CRANK.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.WATER_WHEEL.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FAutomation.FISH_WHEEL_ENTITY.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.CLUTCH.get(), io.github.soundgoodizerfan.feedback.client.render.ClutchRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FWeapons.MIXER_ENTITY.get(), io.github.soundgoodizerfan.feedback.client.render.MixerRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.OVERSPEED_TRIP.get(), RotatingRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.STEAM_ENGINE.get(), io.github.soundgoodizerfan.feedback.client.render.MachinePartsRenderer.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.STEAM_TURBINE.get(), io.github.soundgoodizerfan.feedback.client.render.MachinePartsRenderer.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.PUMP.get(), io.github.soundgoodizerfan.feedback.client.render.MachinePartsRenderer.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.GEARBOX.get(), SpinningParts.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ROTATION_ADAPTER.get(), SpinningParts.Renderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ROBOT_ARM.get(),
                io.github.soundgoodizerfan.feedback.client.render.RobotArmRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ELECTROSTATIC_GENERATOR.get(),
                io.github.soundgoodizerfan.feedback.client.render.ElectrostaticGeneratorRenderer::new);

        event.registerBlockEntityRenderer(FBlockEntities.PULLEY.get(), PulleyRenderer::new);

        event.registerBlockEntityRenderer(FBlockEntities.MECHANICAL_PRESS.get(), WorkpieceRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.ROLLING_MILL.get(), io.github.soundgoodizerfan.feedback.client.render.ShapedPartsRenderer.Mill::new);
        event.registerBlockEntityRenderer(FBlockEntities.WIRE_DRAWER.get(), io.github.soundgoodizerfan.feedback.client.render.ShapedPartsRenderer.Drawer::new);
        event.registerBlockEntityRenderer(FBlockEntities.DYNAMOTOR.get(), io.github.soundgoodizerfan.feedback.client.render.ShapedPartsRenderer.Armature::new);
        event.registerBlockEntityRenderer(FBlockEntities.LATHE.get(), WorkpieceRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.VICE.get(), io.github.soundgoodizerfan.feedback.client.render.ViceRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.SOLAR_MIRROR.get(), io.github.soundgoodizerfan.feedback.client.render.SolarMirrorRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.FIREBOX.get(), io.github.soundgoodizerfan.feedback.client.render.FireboxRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.DRILL_PRESS.get(), WorkpieceRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.GRINDING_WHEEL.get(), WorkpieceRenderer::new);

        event.registerBlockEntityRenderer(FBlockEntities.SKILLET.get(), SkilletRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.STOCKPOT.get(), StockpotRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.CRUCIBLE.get(), io.github.soundgoodizerfan.feedback.client.render.CrucibleRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.THERMAL_VESSEL.get(), GlowRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.SMELTERY.get(), io.github.soundgoodizerfan.feedback.client.render.SmelteryRenderer::new);
        event.registerBlockEntityRenderer(FBlockEntities.CASTING_BASIN.get(), io.github.soundgoodizerfan.feedback.client.render.CastingRenderer.Basin::new);
        event.registerBlockEntityRenderer(FBlockEntities.CASTING_TABLE.get(), io.github.soundgoodizerfan.feedback.client.render.CastingRenderer.Table::new);
        event.registerBlockEntityRenderer(FBlockEntities.SMELTERY_FAUCET.get(), io.github.soundgoodizerfan.feedback.client.render.SmelteryFaucetRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FLogistics.BELT_ENTITY.get(), BeltModuleRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FLogistics.HEAD_ENTITY.get(), BeltHeadRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FAutomation.PIVOT_ENTITY.get(), PivotMastRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FStore.RACK_ENTITY.get(),
                io.github.soundgoodizerfan.feedback.client.store.RackRenderer::new);
        event.registerBlockEntityRenderer(io.github.soundgoodizerfan.feedback.registry.FStore.DOCK_ENTITY.get(),
                io.github.soundgoodizerfan.feedback.client.store.DockRenderer::new);
    }

    /**
     * Visualizers go in during client setup rather than alongside the renderers, because Flywheel's
     * registry is a plain map keyed by block entity type and has no registration event of its own.
     */
    @SubscribeEvent
    public static void registerVisualizers(FMLClientSetupEvent event) {
        rotatingVisual(FBlockEntities.SHAFT.get());
        rotatingVisual(FBlockEntities.COG.get());
        rotatingVisual(FBlockEntities.HAND_CRANK.get());
        rotatingVisual(FBlockEntities.WATER_WHEEL.get());
        rotatingVisual(io.github.soundgoodizerfan.feedback.registry.FAutomation.FISH_WHEEL_ENTITY.get());
        rotatingVisual(FBlockEntities.OVERSPEED_TRIP.get());
        rotatingVisual(FBlockEntities.PULLEY.get());
    }

    @SubscribeEvent
    public static void registerGuiLayers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
        GunHud.register(event);
        io.github.soundgoodizerfan.feedback.client.gun.SightHud.register(event);
        io.github.soundgoodizerfan.feedback.client.gun.FireControlHud.register(event);
        HudReadouts.register(event);
        io.github.soundgoodizerfan.feedback.client.hud.SpaceFade.register(event);
        AimHud.register(event);
        ItemInfoHud.register(event);
        FeelClient.register(event);
        io.github.soundgoodizerfan.feedback.client.combat.CastVisuals.register(event);
        io.github.soundgoodizerfan.feedback.client.spell.NuclearFx.register(event);
        ParryHud.register(event);
        RollReadyHud.register(event);
        OffhandHud.register(event);
        CastHud.register(event);
        SkillGainHud.register(event);
        LooseHud.register(event);
        SuitHud.register(event);
        ThermalOverlay.register(event);
        StoredHud.register(event);
        SizeUpHud.register(event);
        io.github.soundgoodizerfan.feedback.client.hud.CombatDebugHud.register(event);
        io.github.soundgoodizerfan.feedback.client.hud.ComboPips.register(event);
        io.github.soundgoodizerfan.feedback.client.hud.MarkHud.register(event);
    }

    @SubscribeEvent
    public static void registerKeys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(GunClient.RELOAD);
        event.register(GunClient.UNLOAD);
        event.register(io.github.soundgoodizerfan.feedback.client.radio.RadioKeys.TALK);
        event.register(GunClient.OPTION);
        event.register(OffhandStrikeClient.KEY);
        event.register(OffhandStrikeClient.STANCE);
        event.register(PackKey.KEY);
        event.register(SuitKeys.SCREEN);
        event.register(io.github.soundgoodizerfan.feedback.client.combat.MarkKeys.LEFT);
        event.register(io.github.soundgoodizerfan.feedback.client.combat.MarkKeys.RIGHT);
        event.register(io.github.soundgoodizerfan.feedback.client.combat.MarkKeys.UP);
        event.register(io.github.soundgoodizerfan.feedback.client.combat.MarkKeys.DOWN);
        event.register(CombatKeys.PARRY);
        event.register(CombatKeys.ROLL);
        for (var k : CombatKeys.CAST)
            event.register(k);
        event.register(CombatKeys.RADIAL);
        event.register(CombatKeys.SHOVE);
        event.register(GrappleSwing.PAY_OUT);
        event.register(io.github.soundgoodizerfan.feedback.client.combat.WhipClient.WHIP);
        event.register(ItemInfoHud.TOGGLE);
        event.register(StyleScreen.KEY);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(FMenus.THERMAL_VESSEL.get(), ThermalVesselScreen::new);
        event.register(FMenus.CRUCIBLE.get(), CrucibleScreen::new);
        event.register(FMenus.ARC_HEARTH.get(), CrucibleScreen::new);
        event.register(FMenus.SMELTERY.get(), CrucibleScreen::new);
        event.register(FMenus.MIXER.get(), MixerScreen::new);
        event.register(FMenus.BREWING_STAND.get(), StandScreen::new);
        event.register(FMenus.PROGRAMMER.get(), ProgrammerScreen::new);
        event.register(FMenus.COMPUTER.get(), ComputerScreen::open);
        event.register(FMenus.COMPUTER_DRIVES.get(), io.github.soundgoodizerfan.feedback.client.desktop.ComputerDriveScreen::new);
        event.register(FMenus.CASTING_BASIN.get(), CastingBasinScreen::new);
        event.register(FMenus.RELOADING_PRESS.get(), ReloadingPressScreen::new);
        event.register(FMenus.PREP_TABLE.get(), io.github.soundgoodizerfan.feedback.client.bench.PrepCounterScreen::new);
        event.register(FMenus.STATION.get(), BenchScreen::new);
        event.register(FMenus.ENGINEERING_TABLE.get(), EngineeringTableScreen::new);
        event.register(FMenus.RESEARCH_TABLE.get(), io.github.soundgoodizerfan.feedback.client.bench.ResearchTableScreen::new);
        event.register(FMenus.MATERIAL_PROBE.get(), MaterialProbeScreen::new);
        event.register(FMenus.BLUEPRINT_TABLE.get(), BlueprintTableScreen::new);
        event.register(FMenus.ENCHANT.get(), EnchantScreen::new);
        event.register(FMenus.VILLAGER.get(), VillagerScreen::new);
        event.register(FMenus.COUNTER.get(), CounterScreen::new);
        event.register(FMenus.BOARD.get(), BoardScreen::new);
        event.register(FMenus.DEPOT.get(), DepotScreen::new);
        event.<io.github.soundgoodizerfan.feedback.logistics.store.DockMenu, io.github.soundgoodizerfan.feedback.client.store.StoreScreen<io.github.soundgoodizerfan.feedback.logistics.store.DockMenu>>register(
                io.github.soundgoodizerfan.feedback.registry.FStore.DOCK_MENU.get(), io.github.soundgoodizerfan.feedback.client.store.StoreScreen::dock);
        event.<io.github.soundgoodizerfan.feedback.logistics.store.DeskMenu, io.github.soundgoodizerfan.feedback.client.store.StoreScreen<io.github.soundgoodizerfan.feedback.logistics.store.DeskMenu>>register(
                io.github.soundgoodizerfan.feedback.registry.FStore.DESK_MENU.get(), io.github.soundgoodizerfan.feedback.client.store.StoreScreen::desk);
    }

    /**
     * Placeholder art for every molten metal: one greyscale molten sprite, tinted per metal.
     * Malcolm Riley's fluid_molten, greyscaled -- see {@code THIRD-PARTY-LICENSES.md}.
     */
    @SubscribeEvent
    public static void registerFluidRendering(RegisterClientExtensionsEvent event) {
        // The Haste potion carries a vanilla Haste with showIcon off; the inventory screen ignores that flag, so it listed Haste twice.
        event.registerMobEffect(new net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions() {
            @Override
            public boolean isVisibleInInventory(net.minecraft.world.effect.MobEffectInstance instance) {
                return instance.showIcon();
            }
        }, net.minecraft.world.effect.MobEffects.DIG_SPEED);
        event.registerFluidType(moltenFluid(0xFFE0E0E0), FFluidTypes.type("molten_wrought_iron").get());
        event.registerFluidType(moltenFluid(0xFF3A2F3F), FFluidTypes.type("molten_cast_netherite").get());
        event.registerFluidType(moltenFluid(0xFF6E5A4A), FFluidTypes.type("molten_slag").get());
        event.registerFluidType(moltenFluid(0xFF8A8A92), FFluidTypes.type("molten_cast_iron").get());
        event.registerFluidType(moltenFluid(0xFFCD8A4D), FFluidTypes.type("molten_bronze").get());
        event.registerFluidType(moltenFluid(0xFFE8C464), FFluidTypes.type("molten_brass").get());
        event.registerFluidType(moltenFluid(0xFFA9B2C4), FFluidTypes.type("molten_solder_leaded").get());
        event.registerFluidType(moltenFluid(0xFFD2DADF), FFluidTypes.type("molten_solder_free").get());
        event.registerFluidType(moltenFluid(0xFFB9E4D8), FFluidTypes.type("molten_glass").get());
        event.registerFluidType(moltenFluid(0xFFE2F2F5), FFluidTypes.type("molten_quartz_glass").get());
        io.github.soundgoodizerfan.feedback.registry.MoltenMetals.types().forEach((id, type) ->
                event.registerFluidType(moltenFluid(io.github.soundgoodizerfan.feedback.registry.MoltenMetals.tint(id)), type.get()));
        event.registerFluidType(steamFluid(), FFluidTypes.type("steam").get());
        // Petrochemistry: vanilla water sprites tinted by hand (fluid materials carry no colour field).
        event.registerFluidType(potionTinted(), FFluidTypes.type("potion").get());
        event.registerFluidType(waterTinted(0xFF1A1410), FFluidTypes.type("crude_oil").get());
        event.registerFluidType(waterTinted(0xFF0E0B09), FFluidTypes.type("heavy_oil").get());
        event.registerFluidType(waterTinted(0xFFE8D9A0), FFluidTypes.type("naphtha").get());
        event.registerFluidType(waterTinted(0xFFD9C27A), FFluidTypes.type("kerosene").get());
        event.registerFluidType(waterTinted(0xFFB8924A), FFluidTypes.type("diesel").get());
        event.registerFluidType(waterTinted(0x99E8D9A0), FFluidTypes.type("naphtha_vapour").get());
        event.registerFluidType(waterTinted(0x99D9C27A), FFluidTypes.type("kerosene_vapour").get());
        event.registerFluidType(waterTinted(0x99B8924A), FFluidTypes.type("diesel_vapour").get());
        event.registerFluidType(waterTinted(0xFF2A1A3A), FFluidTypes.type("soul_oil").get());
        event.registerFluidType(waterTinted(0xFF123238), FFluidTypes.type("echo_crude").get());
        event.registerFluidType(waterTinted(0xFFE6E6D8), FFluidTypes.type("polyethylene_melt").get());
        event.registerFluidType(waterTinted(0xFF4A9A9A), FFluidTypes.type("soul_resin_melt").get());
        event.registerFluidType(waterTinted(0x66DDE8EE), FFluidTypes.type("ethylene").get());
        event.registerFluidType(waterTinted(0x55E8E4DC), FFluidTypes.type("propylene").get());
        event.registerFluidType(waterTinted(0x55E4DCC4), FFluidTypes.type("butadiene").get());
        event.registerFluidType(waterTinted(0x66DCE8D4), FFluidTypes.type("vinyl_chloride").get());
        event.registerFluidType(waterTinted(0xFFE4E8EA), FFluidTypes.type("polypropylene_melt").get());
        event.registerFluidType(waterTinted(0xFFD8D4C4), FFluidTypes.type("pvc_melt").get());
        event.registerFluidType(waterTinted(0xFF4A443E), FFluidTypes.type("synthetic_rubber_melt").get());
        event.registerFluidType(waterTinted(0xFF17130F), FFluidTypes.type("bitumen_melt").get());
        event.registerFluidType(waterTinted(0xFFEAEAD0), FFluidTypes.type("xylene").get());
        event.registerFluidType(waterTinted(0xFFF0EEE6), FFluidTypes.type("terephthalic_acid").get());
        event.registerFluidType(waterTinted(0x44E8F0F4), FFluidTypes.type("ethylene_oxide").get());
        event.registerFluidType(waterTinted(0xFFE0ECEE), FFluidTypes.type("ethylene_glycol").get());
        event.registerFluidType(waterTinted(0xFFDDE6E8), FFluidTypes.type("polyester_melt").get());
        event.registerFluidType(waterTinted(0x44F0E8D0), FFluidTypes.type("acetaldehyde").get());
        event.registerFluidType(waterTinted(0xFFE8E4D4), FFluidTypes.type("acetic_acid").get());
        event.registerFluidType(waterTinted(0x33C8C8D0), FFluidTypes.type("carbon_monoxide").get());
        event.registerFluidType(waterTinted(0xFFE6DFC8), FFluidTypes.type("ester").get());
        event.registerFluidType(waterTinted(0xFFEFE9D6), FFluidTypes.type("stearic_acid").get());
        event.registerFluidType(waterTinted(0x8869E0E0), FFluidTypes.type("wisp_gas").get());
        event.registerFluidType(waterTinted(0x33DDEEFF), FFluidTypes.type("air").get());
        event.registerFluidType(waterTinted(0x44AADDFF), FFluidTypes.type("oxygen").get());
        event.registerFluidType(waterTinted(0x33FFFFFF), FFluidTypes.type("hydrogen").get());
        event.registerFluidType(waterTinted(0xFFB4C4CE), FFluidTypes.type("brine").get());
        event.registerFluidType(waterTinted(0xFFE8E4D8), FFluidTypes.type("lye").get());
        event.registerFluidType(waterTinted(0xFFD9E0C8), FFluidTypes.type("battery_carbonate").get());
        event.registerFluidType(waterTinted(0xFFD8E8A8), FFluidTypes.type("hydrochloric_acid").get());
        event.registerFluidType(waterTinted(0xFFE8D8A0), FFluidTypes.type("nitric_acid").get());
        event.registerFluidType(waterTinted(0xFF5FA85A), FFluidTypes.type("creeper_oil").get());
        event.registerFluidType(waterTinted(0xFFE8D27A), FFluidTypes.type("soybean_oil").get());
        event.registerFluidType(waterTinted(0xFFC8B878), FFluidTypes.type("sulfuric_acid").get());
        event.registerFluidType(waterTinted(0x33FFE8C8), FFluidTypes.type("methane").get());
        event.registerFluidType(waterTinted(0xFFE8F0E8), FFluidTypes.type("chloroform").get());
        event.registerFluidType(waterTinted(0x44E0F0F0), FFluidTypes.type("chlorodifluoromethane").get());
        event.registerFluidType(waterTinted(0xFFE0F0D0), FFluidTypes.type("hydrofluoric_acid").get());
        event.registerFluidType(waterTinted(0x66EEF2F4), FFluidTypes.type("tetrafluoroethylene").get());
        event.registerFluidType(waterTinted(0xFFD0E070), FFluidTypes.type("hypochlorite").get());
        event.registerFluidType(waterTinted(0x88C8E060), FFluidTypes.type("chlorine").get());
        event.registerFluidType(waterTinted(0x66E8E8D0), FFluidTypes.type("sulfur_dioxide").get());
        event.registerFluidType(waterTinted(0x66D8E0A0), FFluidTypes.type("hydrogen_sulfide").get());
        event.registerFluidType(waterTinted(0x44E8F0FF), FFluidTypes.type("ammonia").get());
        event.registerFluidType(waterTinted(0x33CCDDEE), FFluidTypes.type("nitrogen").get());
        event.registerFluidType(waterTinted(0x33DDCCEE), FFluidTypes.type("argon").get());
        event.registerFluidType(waterTinted(0xCCCFE6F2), FFluidTypes.type("liquid_air").get());
        event.registerFluidType(waterTinted(0xCCBFD8F0), FFluidTypes.type("liquid_oxygen").get());
        event.registerFluidType(moltenFluid(0xFFFFD8A0), FFluidTypes.type("cryolite_bath").get());
        event.registerFluidType(waterTinted(0xFFB070E8), FFluidTypes.type("teleportant").get());
        event.registerFluidType(waterTinted(0x88C9A0F0), FFluidTypes.type("unstable_solvent_vapour").get());
        event.registerFluidType(waterTinted(0x99DFE9EE), FFluidTypes.type("ethanol").get());
        event.registerFluidType(waterTinted(0x88E6EEF2), FFluidTypes.type("acetone").get());
        event.registerFluidType(waterTinted(0xCCE8E4D0), FFluidTypes.type("glycerol").get());
        event.registerFluidType(waterTinted(0xDDEFE9C8), FFluidTypes.type("nitroglycerin").get());
        event.registerFluidType(waterTinted(0xFFE8E0A0), FFluidTypes.type("osmium_tetroxide").get());
        event.registerFluidType(waterTinted(0x33F0E8FF), FFluidTypes.type("helium").get());
        event.registerFluidType(waterTinted(0xCC69E0E0), FFluidTypes.type("liquid_wisp_gas").get());
        event.registerFluidType(moltenFluid(0xFFD9541E), FFluidTypes.type("magma_melt").get());
        event.registerFluidType(moltenFluid(0xFFF2902C), FFluidTypes.type("magma_melt_rich").get());
        io.github.soundgoodizerfan.feedback.registry.Liquors.types().forEach((id, type) ->
                event.registerFluidType(id.equals("solution") ? solutionFluid() : liquorFluid(io.github.soundgoodizerfan.feedback.registry.Liquors.tint(id)), type.get()));
        io.github.soundgoodizerfan.feedback.registry.DyeFluids.types().forEach((color, type) ->
                event.registerFluidType(waterTinted(0xFF000000 | color.getTextureDiffuseColor()), type.get()));
    }

    /** A mixed solution: the liquor sprite, tinted by the ledger's cations on each stack. */
    private static IClientFluidTypeExtensions solutionFluid() {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Feedback.id("block/liquor");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return Feedback.id("block/liquor");
            }

            @Override
            public int getTintColor(net.neoforged.neoforge.fluids.FluidStack stack) {
                var ledger = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SOLUTION.get());
                return 0xFF000000 | io.github.soundgoodizerfan.feedback.process.IonGrid.colour(io.github.soundgoodizerfan.feedback.process.IonTable.get(),
                        ledger == null ? io.github.soundgoodizerfan.feedback.process.IonLedger.EMPTY : ledger);
            }

            @Override
            public int getTintColor() {
                return 0xFFDDE8F0;
            }
        };
    }

    /** A leach liquor: the animated grey liquor sprite, tinted by the material's colour. */
    private static IClientFluidTypeExtensions liquorFluid(int tint) {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Feedback.id("block/liquor");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return Feedback.id("block/liquor");
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    private static IClientFluidTypeExtensions moltenFluid(int tint) {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Feedback.id("block/molten_metal");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return Feedback.id("block/molten_metal");
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    /** A potion fluid: the water sprite tinted by the potion the stack carries. */
    private static IClientFluidTypeExtensions potionTinted() {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public int getTintColor() {
                return 0xFFB0C8E8;
            }

            @Override
            public int getTintColor(net.neoforged.neoforge.fluids.FluidStack stack) {
                return 0xFF000000 | io.github.soundgoodizerfan.feedback.potion.PotionSpray.colour(stack);
            }
        };
    }

    private static IClientFluidTypeExtensions waterTinted(int tint) {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    /** Vanilla water's own textures, pale and near-opaque -- placeholder art, same rule as
     * every molten metal above. */
    private static IClientFluidTypeExtensions steamFluid() {
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public int getTintColor() {
                return 0xFFEEEEEE;
            }
        };
    }

    private static <T extends RotationNode> void rotatingVisual(BlockEntityType<T> type) {
        SimpleBlockEntityVisualizer.builder(type)
                .factory(RotatingVisual.factory())
                .apply();
    }
}
