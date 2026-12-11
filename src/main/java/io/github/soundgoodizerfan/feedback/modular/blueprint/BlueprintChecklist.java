// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A blueprint read as a recipe card: one row per part to make, what it is (material, role or shape, number, axis values), and whether
 * something now held would be that part. A blueprint never blocks a missing material; the card only lists it. Reads the design the stack
 * already carries, so it asks nothing of the server.
 */
public final class BlueprintChecklist {

    private BlueprintChecklist() {
    }

    /** One part of the drawing and whether {@code held} has it. */
    public record Row(GearBuild.Fill want, Component text, boolean held) {}

    public static List<Row> rows(GearBuild drawn, List<ItemStack> held, Map<ResourceLocation, Material> materials, GearData data) {
        GearType type = data.types().get(drawn.type());
        List<Row> out = new ArrayList<>();
        if (type == null)
            return out;
        for (Map.Entry<String, List<GearBuild.Fill>> e : drawn.sockets().entrySet())
            for (GearBuild.Fill want : e.getValue()) {
                if (!want.held().isEmpty() || !type.sockets().containsKey(e.getKey()))
                    continue;
                // A fine drawing wants a quarter of each part (up to one): that is what is on the bench and what it is ticked against.
                GearBuild.Fill cost = drawn.fine() ? want.withCount(Math.max(1, (want.count() + 3) / 4)) : want;
                out.add(new Row(want, describe(cost, e.getKey(), drawn, type), has(cost, held, materials, data)));
            }
        return out;
    }

    /** Whether some stack in {@code held} is the part {@code want}: the same predicate a blueprint's credit is matched by. */
    private static boolean has(GearBuild.Fill want, List<ItemStack> held, Map<ResourceLocation, Material> materials, GearData data) {
        ResourceLocation wanted = GearBake.main(want, data);
        for (ItemStack s : held) {
            if (s.isEmpty())
                continue;
            GearBuild.Fill f = s.get(FModular.FILL.get());
            if (f != null) {
                if (f.part().equals(want.part()) && f.variant().equals(want.variant()) && java.util.Objects.equals(GearBake.main(f, data), wanted) && f.count() == want.count())
                    return true;
                continue;
            }
            Optional<Material.Located> located = Material.find(materials, s);
            if (located.isPresent() && located.get().id().equals(wanted) && located.get().form().equals(want.form()) && s.getCount() == want.count())
                return true;
        }
        return false;
    }

    /** "Iron head x2, Width 0.80": the material and socket (or shape), the number, and each axis value the drawing chose. */
    public static MutableComponent describe(GearBuild.Fill p, String socket, GearBuild design, GearType type) {
        MutableComponent out = ModularTooltip.parts(List.of(p), new GearBuild(design.type(), Map.of(socket, List.of(p))), type);
        if (p.count() > 1)
            out.append(" x" + p.count());
        p.axes().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> out.append(", ")
                .append(Component.translatable("modular.feedback.axis." + e.getKey()))
                .append(" " + String.format(Locale.ROOT, "%.2f", e.getValue())));
        return out;
    }
}
