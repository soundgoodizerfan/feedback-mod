// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;
import io.github.soundgoodizerfan.feedback.process.Board;
import io.github.soundgoodizerfan.feedback.process.Circuit;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.ProcessTuning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Example prototypes for the recipe browser: a {@link PrototypeDesign} built in real materials, so its page shows the parts at the very
 * shapes and sizes the Engineering Table takes. {@link #audit} proves that it does take them.
 */
public final class PrototypeSamples {

    /** One example: the stacks laid on the grid, the socket each is for, and the marked prototype they make. */
    public record Sample(List<ItemStack> cells, List<String> sockets, ItemStack output) {
    }

    private PrototypeSamples() {
    }

    /** A fresh mark on {@code made}, as the table would leave it but for the stacks spent. */
    public static ItemStack mark(ItemStack made, String volume) {
        return Prototypes.stamp(made.copy(), volume, List.of());
    }

    /** {@code stack} as a prototype of {@code volume} takes it: a thing of the same volume can only be a prototype itself. */
    public static ItemStack ingredient(ItemStack stack, String volume) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return ProofTable.get().clientEntries().stream().anyMatch(p -> p.volume().equals(volume) && p.parts().contains(id)) ? mark(stack, volume) : stack;
    }

    /**
     * Up to {@code most} examples of {@code type}'s design in step: the first in its default materials, then one per material that fits any of
     * its sockets, the other sockets keeping their defaults. All have the same number of cells.
     */
    public static List<Sample> of(ProofTable.Proof proof, ResourceLocation type, GearData data, Map<ResourceLocation, Material> materials, int most) {
        List<Sample> out = new ArrayList<>();
        GearType gear = data.types().get(type);
        PrototypeDesign design = proof.designs().get(type);
        if (gear == null || design == null)
            return out;
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        ids.add(null);
        design.sockets().forEach((socket, slot) -> {
            GearType.Socket s = gear.sockets().get(socket);
            if (s != null && !slot.held() && most > 1)
                ToolDesigns.materials(gear, socket, option(s, slot, data), materials).forEach(l -> ids.add(l.id()));
        });
        for (ResourceLocation material : ids) {
            if (out.size() >= most)
                break;
            Optional<Sample> sample = build(proof, type, gear, design, material, data, materials);
            if (sample.isPresent() && (out.isEmpty() || out.get(0).cells().size() == sample.get().cells().size()))
                out.add(sample.get());
        }
        return out;
    }

    /** Whether the slot's part is laid as raw stock (a grip, a lining): it has no item of its own, whatever shaped part the socket would also take. */
    private static boolean stock(PrototypeDesign.Slot slot, GearData data) {
        return slot.part().map(data.parts()::get).map(p -> p.item().isEmpty()).orElse(true);
    }

    /** The shape the slot asks for, or null for raw stock. */
    private static io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.Option option(GearType.Socket socket, PrototypeDesign.Slot slot, GearData data) {
        if (stock(slot, data))
            return null;
        return ToolDesigns.shapes(socket, data).stream().filter(o -> slot.part().filter(o.partId()::equals).isPresent()
                && (slot.variant().isEmpty() || slot.variant().equals(o.variant().name()))).findFirst().orElse(null);
    }

    private static Optional<Sample> build(ProofTable.Proof proof, ResourceLocation id, GearType type, PrototypeDesign design, ResourceLocation material,
                                          GearData data, Map<ResourceLocation, Material> materials) {
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        List<ItemStack> cells = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, PrototypeDesign.Slot> e : design.sockets().entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            PrototypeDesign.Slot slot = e.getValue();
            if (socket == null)
                return Optional.empty();
            GearBuild.Fill fill;
            if (slot.held()) {
                ItemStack held = held(proof, id, socket.wants().item(), data, materials);
                Material.Located what = held.isEmpty() ? null : ModularNest.locate(materials, held).orElse(null);
                fill = what == null ? null : io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly.fillFor(socket, data, held, what, false, false, new int[1]);
            } else {
                var shape = option(socket, slot, data);
                if (shape == null && !stock(slot, data))
                    return Optional.empty();
                var choices = ToolDesigns.materials(type, e.getKey(), shape, materials);
                Material.Located what = ToolDesigns.choose(type, e.getKey(), socket, shape, choices, material).orElse(null);
                fill = what == null ? null : ToolDesigns.part(e.getKey(), socket, what, shape, slot.count());
                if (fill != null)
                    for (Map.Entry<String, Float> axis : slot.axes().entrySet())
                        fill = fill.withAxis(axis.getKey(), axis.getValue());
            }
            if (fill == null)
                return Optional.empty();
            sockets.put(e.getKey(), List.of(fill));
            for (ItemStack s : ToolDesigns.items(fill, materials, fill.count())) {
                cells.add(s);
                names.add(e.getKey());
            }
        }
        return ToolDesigns.build(new GearBuild(id, sockets), data, materials)
                .map(made -> new Sample(cells, names, mark(made, proof.volume())));
    }

    /** An item for a socket that holds a finished one: a live circuit, or something of a type that nests as {@code want}. */
    private static ItemStack held(ProofTable.Proof proof, ResourceLocation holder, String want, GearData data, Map<ResourceLocation, Material> materials) {
        if (want.equals("circuit")) {
            ItemStack circuit = new ItemStack(FItems.CIRCUIT.get());
            circuit.set(FDataComponents.CIRCUIT.get(), new Circuit(1, 1f, ProcessTuning.CIRCUIT_NOISE_FLOOR, Board.Joint.GOOD, 0f, 0f, 0f, 0f, 0f, 0f, Circuit.clockRateOf(1f)));
            return circuit;
        }
        for (ResourceLocation id : data.types().keySet().stream().sorted().toList()) {
            if (id.equals(holder) || !ModularNest.nestForm(data.types().get(id)).equals(want))
                continue;
            // one of the same volume can only be a prototype too
            Optional<ItemStack> made = proof.designs().containsKey(id) ? of(proof, id, data, materials, 1).stream().map(Sample::output).findFirst()
                    : ToolDesigns.starter(id, data, materials).flatMap(b -> ToolDesigns.build(b, data, materials));
            if (made.isPresent())
                return made.get();
        }
        return ItemStack.EMPTY;
    }

    /** Every design the table would not build as its own prototype: its page would be blank or wrong. */
    public static List<String> audit(GearData data, Map<ResourceLocation, Material> materials) {
        List<String> out = new ArrayList<>();
        for (ProofTable.Proof proof : ProofTable.get().entries())
            for (Map.Entry<ResourceLocation, PrototypeDesign> e : proof.designs().entrySet()) {
                List<Sample> samples = of(proof, e.getKey(), data, materials, 1);
                GearBuild build = samples.isEmpty() ? null : ModularStacks.build(samples.get(0).output());
                if (build == null)
                    out.add(e.getKey() + "'s prototype design cannot be built by the Engineering Table in any default material");
                else if (!e.getValue().matches(build, data))
                    out.add(e.getKey() + "'s prototype page shows a build that is not its design: " + build);
                else if (samples.get(0).cells().size() > 9)
                    out.add(e.getKey() + "'s prototype design does not fit the grid");
            }
        return out;
    }
}
