// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.cable.CableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.client.render.GlowColours;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;

/**
 * Every material in a form is one greyscale sprite per form ({@code textures/item/form/<form>.png})
 * tinted by {@link MaterialColors}: generated forms, storage blocks, and the hand-registered items a
 * material's {@code forms} names (copper plate, steel ingot). Vanilla's own items (iron ingot) keep
 * vanilla's sprite; their models are not ours to change.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FormTint {

    /** The forms that have a sprite under {@code textures/item/form/}. A new form type needs a file and an entry here. */
    private static final Set<String> SPRITE_FORMS = Set.of("ingot", "ground_ingot", "nugget", "bullet", "round_ball", "flat_nose_bullet", "pointed_bullet", "hollow_point_bullet", "birdshot", "large_shot", "flechette", "case",
            "plate", "crystal_plate", "grip", "rod", "turned_rod", "rolled_thread_rod", "cut_thread_rod", "rolled_screw", "cut_screw", "rolled_machine_bolt", "cut_machine_bolt", "wire", "fine_wire", "foil", "coin", "scrap", "swarf", "drilled_plate", "raw", "lump", "string", "dust");

    /** The metal of the machines drawn on the shared tank, block and coil-less sprites (their models tint layer 0). */
    private static final ResourceLocation MACHINE_METAL = Feedback.id("copper");

    private static List<Block> machineBlocks() {
        return List.of(FBlocks.CHARGER.get(), FBlocks.ELECTROSTATIC_GENERATOR.get(),
                FBlocks.CONDENSER.get(), FBlocks.PRESSURE_VESSEL.get(), FBlocks.VALVE.get(), FBlocks.STEAM_ENGINE.get(), FBlocks.STEAM_TURBINE.get(),
                FBlocks.THERMOELECTRIC_GENERATOR.get(), FBlocks.CLUTCH.get(),
                FBlocks.OVERSPEED_TRIP.get(), FVehicles.LIFT.get());
    }

    /** The items whose material glows when hot, filled when the item colours register. */
    private static final Set<Item> GLOWING = new java.util.HashSet<>();

    /** Whether {@code stack} is stock that gives off light when hot (a metal or an incandescent material), so a screen may glow it. */
    public static boolean glowing(net.minecraft.world.item.ItemStack stack) {
        return GLOWING.contains(stack.getItem()) || foreignGlows(stack.getItem());
    }

    private static boolean tracked(net.minecraft.world.item.ItemStack stack) {
        var level = Minecraft.getInstance().level;
        return level != null && io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat.tracked(stack, level);
    }

    /** Another mod's (or vanilla's) item that is a glowing material in some form, by the material table: a hot iron ingot glows as ours does. */
    private static boolean foreignGlows(Item item) {
        return io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(item)
                .map(l -> io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.glows(l.material())).orElse(false);
    }

    /** The handler already registered for {@code item}, or null. ItemColors has no getter for it, so its private id map is read. */
    private static net.minecraft.client.color.item.ItemColor handlerOf(net.minecraft.client.color.item.ItemColors colors, Item item) {
        try {
            var field = net.minecraft.client.color.item.ItemColors.class.getDeclaredField("itemColors");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            var map = (Map<Item, net.minecraft.client.color.item.ItemColor>) field.get(colors);
            return map.get(item);
        } catch (ReflectiveOperationException e) {
            Feedback.LOGGER.warn("Cannot read the item colour handler of {}", item, e);
            return null;
        }
    }

    private FormTint() {
        // static only
    }

    static {
        MaterialColors.sampler = FormTint::sample;
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) rm -> MaterialColors.clear());
    }

    /**
     * Average colour of an item's texture, by the usual naming: {@code textures/item/<path>.png},
     * else {@code textures/block/<path>.png}. Transparent pixels do not count. A mod whose models
     * name their sprites otherwise gets the kind's grey until its material file gives a colour.
     */
    private static OptionalInt sample(ResourceLocation item) {
        for (String dir : new String[] { "item", "block" }) {
            ResourceLocation tex = item.withPath("textures/" + dir + "/" + item.getPath() + ".png");
            var res = Minecraft.getInstance().getResourceManager().getResource(tex);
            if (res.isEmpty())
                continue;
            try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                long r = 0, g = 0, b = 0, n = 0;
                for (int y = 0; y < img.getHeight(); y++)
                    for (int x = 0; x < img.getWidth(); x++) {
                        int px = img.getPixelRGBA(x, y); // ABGR
                        if ((px >>> 24) < 128)
                            continue;
                        r += px & 0xFF;
                        g += (px >> 8) & 0xFF;
                        b += (px >> 16) & 0xFF;
                        n++;
                    }
                if (n > 0)
                    return OptionalInt.of((int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
            } catch (Exception e) {
                // unreadable: try the next, then give up to the kind's grey
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Ore blocks and the material each is an ore of, from the material files' {@code ore} forms.
     * The ore model draws a grey overlay (tint index 0) on the host stone; the material's colour
     * is the overlay's tint. Layering idea from GregTech CEu Modern (see THIRD-PARTY-LICENSES.md).
     */
    /**
     * The colour (RGB) of the ore {@code state} is, or empty: a Feedback ore by the material it is an ore of, any other by the {@code c:ores/<name>}
     * tag it is in (the material of that name, so a modded ore answers by property, never by id).
     */
    public static OptionalInt oreColour(net.minecraft.world.level.block.state.BlockState state) {
        if (builtOres == null)
            builtOres = oreBlocks();
        ResourceLocation id = builtOres.get(state.getBlock());
        if (id == null)
            for (var tag : (Iterable<net.minecraft.tags.TagKey<Block>>) state.getTags()::iterator) {
                ResourceLocation loc = tag.location();
                if (loc.getNamespace().equals("c") && loc.getPath().startsWith("ores/")) {
                    ResourceLocation named = Feedback.id(loc.getPath().substring("ores/".length()));
                    if (FormItems.materials().containsKey(named)) {
                        id = named;
                        break;
                    }
                }
            }
        return id == null ? OptionalInt.empty() : OptionalInt.of(MaterialColors.of(id));
    }

    private static Map<Block, ResourceLocation> builtOres;

    private static Map<Block, ResourceLocation> oreBlocks() {
        Map<Block, ResourceLocation> ores = new HashMap<>();
        FormItems.materials().forEach((id, material) -> material.forms().forEach((form, item) -> {
            if (form.endsWith("ore") && item.getNamespace().equals(Feedback.MOD_ID))
                BuiltInRegistries.BLOCK.getOptional(item).ifPresent(b -> ores.put(b, id));
        }));
        for (FormItems.Generated g : FormItems.all())
            if (g.block() != null && io.github.soundgoodizerfan.feedback.process.FormType.overlaid(g.form()))
                ores.put(g.block().get(), g.material());
        return ores;
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Colours resolve per draw (cached in MaterialColors): textures are not readable yet.
        Map<Item, ResourceLocation> colors = new HashMap<>();
        for (FormItems.Generated g : FormItems.all())
            colors.put(g.item().get(), g.material());
        FormItems.materials().forEach((id, material) -> material.forms().forEach((form, item) -> {
            // A food's own item is painted in full colour, and a pot serving is tinted by what is in it (ModularClient): only a grey sprite is tinted here.
            boolean painted = form.equals("raw") && (material.get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.FOOD).isPresent()
                    || material.kind().orElse(null) == io.github.soundgoodizerfan.feedback.process.Material.Kind.DISH);
            if (!painted && SPRITE_FORMS.contains(form) && item.getNamespace().equals(Feedback.MOD_ID))
                BuiltInRegistries.ITEM.getOptional(item)
                        .ifPresent(i -> colors.put(i, id));
        }));
        for (Block b : machineBlocks())
            colors.put(b.asItem(), MACHINE_METAL);
        oreBlocks().forEach((b, id) -> colors.put(b.asItem(), id));
        colors.forEach((item, id) -> {
            var material = FormItems.materials().get(id);
            boolean glows = material != null && io.github.soundgoodizerfan.feedback.core.thermal.Incandescence.glows(material);
            if (glows)
                GLOWING.add(item);
            event.register((stack, layer) -> layer != 0 ? 0xFFFFFFFF
                    : 0xFF000000 | (glows ? GlowColours.heated(MaterialColors.of(id), stack) : MaterialColors.of(id)), item);
        });
        // Every other item (vanilla's iron ingot, another mod's brass plate) keeps its own sprite and takes only the heat: tags are not loaded
        // yet, so each stack asks the material table when it is drawn, and a stack with no temperature draws untouched.
        for (Item item : BuiltInRegistries.ITEM) {
            // Our own items carry their own tint (a modular piece's handler answers -1 for a blank stack, so the probe below cannot see it,
            // and a white handler here would blank every modular item): only foreign items get this one.
            if (colors.containsKey(item) || Feedback.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace()))
                continue;
            // The other mod's own handler stays: a blank stack can answer white (Thaumaturge's vis crystal does) and so looks untinted to a probe.
            net.minecraft.client.color.item.ItemColor prior = handlerOf(event.getItemColors(), item);
            event.register((stack, layer) -> {
                int base = prior == null ? 0xFFFFFFFF : prior.getColor(stack, layer);
                return layer != 0 || !tracked(stack) || !foreignGlows(stack.getItem())
                        ? base : 0xFF000000 | GlowColours.heated(base & 0xFFFFFF, stack);
            }, item);
        }
        // A cable's or metal mold's metal rides on the stack, so its tint cannot be fixed per item.
        event.register((stack, layer) -> {
            GearBuild.Fill made = stack.get(FModular.FILL.get());
            return layer == 0 && made != null ? 0xFF000000 | MaterialColors.of(made) : 0xFFFFFFFF;
        }, FItems.CABLE.get(), FItems.FENCE.get(), FItems.XP_WIRE.get(), FItems.LEVITATION_PLATE.get(), FItems.LEVITATION_SLEEVE.get(), FItems.COUPLING_SLEEVE.get(), FItems.CRUCIBLE_LID.get(), FItems.PYRO_PLATE.get(), FItems.METAL_MOLD.get());
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        for (FormItems.Generated g : FormItems.all())
            if (g.block() != null && !io.github.soundgoodizerfan.feedback.process.FormType.overlaid(g.form())) {
                event.register((state, level, pos, tintIndex) -> 0xFF000000 | MaterialColors.of(g.material()),
                        (Block) g.block().get());
            }
        event.register((state, level, pos, tintIndex) -> 0xFF000000 | MaterialColors.of(MACHINE_METAL),
                machineBlocks().toArray(Block[]::new));
        oreBlocks().forEach((b, id) -> event.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 ? 0xFF000000 | MaterialColors.of(id) : 0xFFFFFFFF, b));
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                && level.getBlockEntity(pos) instanceof CableBlockEntity cable && cable.material() != null
                ? 0xFF000000 | MaterialColors.of(cable.material()) : 0xFFFFFFFF, FBlocks.CABLE.get(), FBlocks.FENCE.get());
        // A placed bed: cover (tint 0) and frame (tint 1) take their materials' colours from the design it was built as.
        event.register((state, level, pos, tintIndex) -> {
            if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularBedBlockEntity bed))
                return 0xFFFFFFFF;
            var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(bed.bed());
            var part = design == null ? null : design.fill(tintIndex == 0
                    ? io.github.soundgoodizerfan.feedback.modular.part.ModularBed.MATTRESS : io.github.soundgoodizerfan.feedback.modular.part.ModularBed.FRAME);
            if (part == null)
                return 0xFFFFFFFF;
            int rgb = MaterialColors.of(part);
            // The cover keeps the dye a converted vanilla bed was: the colour is multiplied over the cloth.
            if (tintIndex == 0 && design.colour() != GearBuild.DEFAULT_COLOUR) {
                int d = design.colour();
                rgb = ((rgb >> 16 & 255) * (d >> 16 & 255) / 255 << 16) | ((rgb >> 8 & 255) * (d >> 8 & 255) / 255 << 8) | (rgb & 255) * (d & 255) / 255;
            }
            return 0xFF000000 | rgb;
        }, FModular.PLACED_BED.get());
        // A fuse's wire takes its metal's colour (tint 0 is the wire in the glass).
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                && level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.machine.breaker.FuseBlockEntity fuse
                && fuse.getWire() != null ? 0xFF000000 | MaterialColors.of(fuse.getWire()) : 0xFFFFFFFF, FBlocks.FUSE.get());
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                && level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.machine.xp.XpWireBlockEntity wire
                && wire.material() != null ? 0xFF000000 | MaterialColors.of(wire.material()) : 0xFFFFFFFF, FBlocks.XP_WIRE.get());
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                && level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.machine.levitation.LevitationPlateBlockEntity plate
                && plate.material() != null ? 0xFF000000 | MaterialColors.of(plate.material()) : 0xFFFFFFFF, FBlocks.LEVITATION_PLATE.get());
    }
}
