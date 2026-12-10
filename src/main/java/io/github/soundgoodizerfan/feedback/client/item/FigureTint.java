// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

/**
 * Tints a modular block by the materials it was built from. A block model marks the faces of one part with a tint index;
 * {@link #ROLES} says which part role that index is for that block, and the colour is that part's material colour
 * ({@link MaterialColors}), read from the placed block entity's design ({@link FigureHolder}) or from the item's design component.
 * A block with no such part (a creative copy, an addon not fitted) takes {@link #FALLBACK}. To tint a block's model: give its
 * faces a {@code tintindex}, add a row here, and have its block entity implement {@link FigureHolder} and send its update tag.
 * Models draw tinted faces in grey so the colour multiplies cleanly.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FigureTint {

    /** The colour of a part the design lacks: the machines' old fixed metal. */
    private static final ResourceLocation FALLBACK = Feedback.id("copper");

    /** Tint index to the part role it takes its material from, per block. */
    private static Map<Block, String[]> roles() {
        return Map.ofEntries(
                Map.entry(io.github.soundgoodizerfan.feedback.registry.FStore.RACK.get(), new String[]{"rack_frame", "rack_shelf"}), // 0 the frame, 1 the shelves
                Map.entry(FBlocks.LEYDEN_JAR.get(), new String[]{"jar_glass", "foil"}),   // 0 the glass, 1 the foil
                Map.entry(FBlocks.ELECTROMAGNET.get(), new String[]{"magnet_core"}),     // 0 the core and winding metal
                Map.entry(FBlocks.LAMP.get(), new String[]{"lamp_filament"}),              // 0 the whole panel: the filament's colour
                Map.entry(FBlocks.MODULAR_PISTON.get(), PISTON),               // 0 the cylinder, 1 the rod
                Map.entry(FBlocks.GAS_TANK.get(), new String[]{"tank_shell"}),          // 0 the tank shell
                Map.entry(FBlocks.BOILER.get(), new String[]{"boiler_shell"}),            // 0 the boiler shell
                Map.entry(FBlocks.DYNAMOTOR.get(), new String[]{"frame", "machine_winding"}),     // 0 the frame, 1 the winding
                Map.entry(FBlocks.GALVANIC_CELL.get(), new String[]{"cell_anode:anode", "cell_anode:cathode"}), // 0 the anode can, 1 the cathode rod
                Map.entry(FBlocks.FLYWHEEL.get(), new String[]{"flywheel_disc:core", "flywheel_disc:surface"}), // 0 the wheel, 1 its running edge
                Map.entry(FBlocks.CRUCIBLE.get(), new String[]{"crucible_shell"}),          // 0 the crucible shell (the item; placed, CrucibleRenderer draws it)
                Map.entry(FBlocks.COMPRESSOR.get(), new String[]{"compressor_rotor"}),        // 0 the compressor casing, the rotor's metal
                Map.entry(FBlocks.BURNER.get(), new String[]{"burner_nozzle"}),            // 0 the burner casing, the nozzle's metal
                Map.entry(FBlocks.GAS_CENTRIFUGE.get(), new String[]{"centrifuge_rotor"}),    // 0 the centrifuge casing, the rotor's metal
                Map.entry(FBlocks.HEAT_EXCHANGER.get(), new String[]{"exchanger_core"}),    // 0 the exchanger core
                Map.entry(FBlocks.PUMP.get(), new String[]{"pump_impeller"}),              // 0 the impeller (the intake and outlet faces)
                Map.entry(FBlocks.HEATING_COIL.get(), new String[]{"coil_element"}),      // 0 the coil element's metal
                Map.entry(FBlocks.TRAY.get(), new String[]{"tray_deck"}),              // 0 the tray deck
                Map.entry(FBlocks.LINEAR_MOTOR.get(), new String[]{"motor_winding"}),      // 0 the motor winding's metal
                Map.entry(FBlocks.THERMOELECTRIC_GENERATOR.get(), THERMO_LEGS)); // 0 the positive leg, 1 the negative leg
    }

    /** The piston's tint roles: index 0 the cylinder's metal, index 1 the rod's (also the head plate and the rod blocks). */
    private static final String[] PISTON = {"piston_cylinder", "piston_rod"};

    /** The thermoelectric pair's tint roles: the two slots of the one leg or wire part. */
    private static final String[] THERMO_LEGS = {"thermo_leg:positive", "thermo_leg:negative"};

    private FigureTint() {
    }

    private static int colour(GearBuild design, String[] roles, int tintIndex, boolean glows) {
        String role = design == null || tintIndex < 0 || tintIndex >= roles.length ? null : roles[tintIndex];
        int colon = role == null ? -1 : role.indexOf(':');
        GearBuild.Fill part = role == null ? null : design.fill(colon < 0 ? role : role.substring(0, colon));
        GearData data = GearData.known();
        GearPart shape = part == null ? null : data.parts().get(part.part());
        // "thermo_leg:positive" is one material of the part: its own when the player picked one, else the part's main
        ResourceLocation material = part == null ? FALLBACK
                : colon < 0 || shape == null ? GearBake.main(part, data)
                : java.util.Objects.requireNonNullElse(GearBake.material(shape, part, role.substring(colon + 1)), GearBake.main(part, data));
        if (material == null)
            material = FALLBACK;
        int rgb = MaterialColors.of(material);
        if (glows) {
            // A light source is never dim: keep the hue, scale until the strongest channel is full (a tint only multiplies).
            int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF, max = Math.max(1, Math.max(r, Math.max(g, b)));
            rgb = (r * 255 / max) << 16 | (g * 255 / max) << 8 | b * 255 / max;
        }
        return 0xFF000000 | rgb;
    }

    /** The colour tint index {@code tintIndex} of {@code block} takes from {@code design}, for a renderer that colours its own parts. */
    public static int colour(Block block, GearBuild design, int tintIndex) {
        return colour(design, roles().get(block), tintIndex, false);
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        roles().forEach((block, roles) -> event.register((state, level, pos, tintIndex) -> {
            var entity = level != null && pos != null ? level.getBlockEntity(pos) : null;
            GearBuild design = entity instanceof FigureHolder holder ? holder.figures().design()
                    : entity instanceof io.github.soundgoodizerfan.feedback.machine.dynamo.DynamotorBlockEntity dynamotor ? dynamotor.design() : null;
            return colour(design, roles, tintIndex, block == FBlocks.LAMP.get());
        }, block));
        // The head and the rod blocks hold no design: they take the rod metal of the cylinder at the end of the line behind them.
        event.register((state, level, pos, tintIndex) -> {
            GearBuild design = null;
            if (level != null && pos != null) {
                var back = state.getValue(io.github.soundgoodizerfan.feedback.machine.piston.ModularPistonHeadBlock.FACING).getOpposite();
                var at = pos.relative(back);
                for (int i = 0; i < 64 && level.getBlockState(at).is(FBlocks.MODULAR_PISTON_HEAD.get()); i++)
                    at = at.relative(back);
                if (level.getBlockEntity(at) instanceof FigureHolder holder)
                    design = holder.figures().design();
            }
            return colour(design, PISTON, tintIndex, false);
        }, FBlocks.MODULAR_PISTON_HEAD.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        Map<Block, String[]> roles = roles();
        // The thermocouple is no block: 0 the positive wire, 1 the negative wire.
        event.register((stack, layer) -> colour(ModularStacks.build(stack), new String[] {"thermo_wire:positive", "thermo_wire:negative"}, layer, false),
                io.github.soundgoodizerfan.feedback.registry.FModular.THERMOCOUPLE_PROBE.get());
        for (Item item : BuiltInRegistries.ITEM)
            if (item instanceof BlockItem block && item instanceof Modular && roles.containsKey(block.getBlock())) {
                String[] r = roles.get(block.getBlock());
                event.register((stack, layer) -> colour(ModularStacks.build(stack), r, layer, block.getBlock() == FBlocks.LAMP.get()), item);
            }
    }
}
