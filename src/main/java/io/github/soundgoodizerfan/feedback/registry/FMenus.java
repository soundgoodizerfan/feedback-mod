// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerMenu;
import io.github.soundgoodizerfan.feedback.machine.crucible.CrucibleMenu;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselMenu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One menu type, shared by all three {@code VesselKind}s -- the layout never varies with kind. */
public class FMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(BuiltInRegistries.MENU, Feedback.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ThermalVesselMenu>> THERMAL_VESSEL =
            MENUS.register("thermal_vessel",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new ThermalVesselMenu(id, inv, buf.readVarInt())));

    public static final DeferredHolder<MenuType<?>, MenuType<CrucibleMenu>> ARC_HEARTH =
            MENUS.register("arc_hearth", () -> new MenuType<>(CrucibleMenu::arcHearth, FeatureFlags.VANILLA_SET));
    /** The crucible's menu: its size (slots, tank) is read off the built block and sent with the open. */
    public static final DeferredHolder<MenuType<?>, MenuType<CrucibleMenu>> CRUCIBLE =
            MENUS.register("crucible", () -> IMenuTypeExtension.create((id, inv, buf) -> CrucibleMenu.sized(id, inv, buf.readVarInt(), buf.readVarInt())));

    /** The smeltery's menu: slot count and tank are read off the formed structure and sent with the open. */
    public static final DeferredHolder<MenuType<?>, MenuType<CrucibleMenu>> SMELTERY =
            MENUS.register("smeltery", () -> IMenuTypeExtension.create((id, inv, buf) -> CrucibleMenu.sizedSmeltery(id, inv, buf.readVarInt(), buf.readVarInt())));

    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.control.computer.ComputerMenu>> COMPUTER =
            MENUS.register("computer",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new io.github.soundgoodizerfan.feedback.control.computer.ComputerMenu(id, inv, buf.readBlockPos())));

    /** The Computer's physical drive way: bays, running slot and inventory (sneak-use); the desktop itself holds no slots. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.control.computer.ComputerDriveMenu>> COMPUTER_DRIVES =
            MENUS.register("computer_drives",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new io.github.soundgoodizerfan.feedback.control.computer.ComputerDriveMenu(id, inv, buf.readBlockPos())));

    /** Extended, not plain -- the client needs the Programmer's {@code BlockPos} to open at. */
    public static final DeferredHolder<MenuType<?>, MenuType<ProgrammerMenu>> PROGRAMMER =
            MENUS.register("programmer",
                    () -> IMenuTypeExtension.create((id, inv, buf) -> new ProgrammerMenu(id, inv, buf.readBlockPos())));

    /** Extended: as the Tool Table's. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.prep.PrepTableMenu>> PREP_TABLE =
            MENUS.register("prep_table",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.modular.prep.PrepTableMenu::new));

    /** Extended: the table's position rides in the open packet; what it holds is synced as slots. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu>> ENGINEERING_TABLE =
            MENUS.register("engineering_table",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableMenu::new));

    /** Extended: the table's position rides in the open packet. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.research.ResearchTableMenu>> RESEARCH_TABLE =
            MENUS.register("research_table",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.modular.research.ResearchTableMenu::new));

    /** Extended: as the Tool Table's; the block at the position says which bench it is. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.bench.StationMenu>> STATION =
            MENUS.register("station",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.modular.bench.StationMenu::new));

    /** Extended: the stand's position and its current design ride in the open packet. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.weapon.ReloadingPressMenu>> RELOADING_PRESS =
            MENUS.register("reloading_press",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.weapon.ReloadingPressMenu::new));


    /** Extended: the stand's position rides in the open packet; what it holds is synced as slots. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.potion.BrewingStandMenu>> BREWING_STAND =
            MENUS.register("brewing_stand",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.potion.BrewingStandMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.item.MaterialProbeMenu>> MATERIAL_PROBE =
            MENUS.register("material_probe",
                    () -> new MenuType<>(io.github.soundgoodizerfan.feedback.item.MaterialProbeMenu::new, FeatureFlags.VANILLA_SET));

    /** Plain: the table keeps nothing, so the client needs nothing to open it. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu>> BLUEPRINT_TABLE =
            MENUS.register("blueprint_table",
                    () -> new MenuType<>(io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu::new, FeatureFlags.VANILLA_SET));

    /** The pad slot is synced as a slot; the room (shelf power and the rites on them) is read when it opens and sent with it. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.enchant.EnchantMenu>> ENCHANT =
            MENUS.register("enchanting", () -> IMenuTypeExtension.create((id, inv, buf) -> new io.github.soundgoodizerfan.feedback.modular.enchant.EnchantMenu(id, inv,
                    io.github.soundgoodizerfan.feedback.modular.attunement.Rites.Library.STREAM_CODEC.decode(buf))));

    /** Plain: the basin's slots and pool are synced as slots and data. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinMenu>> CASTING_BASIN =
            MENUS.register("casting_basin",
                    () -> new MenuType<>(io.github.soundgoodizerfan.feedback.machine.basin.CastingBasinMenu::new, FeatureFlags.VANILLA_SET));

    /** Extended: the drum's position rides in the open packet; its slots are synced as slots, readings as data. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.machine.mixer.MixerMenu>> MIXER =
            MENUS.register("mixer",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.machine.mixer.MixerMenu::new));

    /** Extended: the worn pack's rows and the kind of each slot ride in the open packet; what it holds is synced as slots. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.modular.part.PackMenu>> PACK =
            MENUS.register("pack",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.modular.part.PackMenu::client));

    private FMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.village.VillagerMenu>> VILLAGER =
            MENUS.register("villager",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.village.VillagerMenu::new));

    /** Extended: the board's position rides in the open packet; what it shows is sent as a view. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.village.BoardMenu>> BOARD =
            MENUS.register("board",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.village.BoardMenu::new));

    /** Extended: the depot's position rides in the open packet; its shelves are synced as slots. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.village.DepotMenu>> DEPOT =
            MENUS.register("depot",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.village.DepotMenu::new));

    /** Extended: the Counter's side (buy or keeper) and position ride in the open packet; the shelf is synced as slots, prices as data. */
    public static final DeferredHolder<MenuType<?>, MenuType<io.github.soundgoodizerfan.feedback.village.CounterMenu>> COUNTER =
            MENUS.register("counter",
                    () -> IMenuTypeExtension.create(io.github.soundgoodizerfan.feedback.village.CounterMenu::new));
}
