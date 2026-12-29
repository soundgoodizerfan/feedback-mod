// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

/**
 * The one design a modular type may be built to without its volume: what fills each socket. Materials are the maker's choice, and so is the
 * item in a {@code held} socket (a motor, a circuit). A socket it does not name stays empty.
 */
public record PrototypeDesign(Map<String, Slot> sockets) {

    /**
     * What one socket holds: any finished item ({@code held}), or {@code count} of {@code part} in {@code variant} (empty for the part's
     * first) at {@code axes}; an axis left out is not checked.
     */
    public record Slot(boolean held, Optional<ResourceLocation> part, String variant, int count, Map<String, Float> axes) {

        static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("held", false).forGetter(Slot::held),
                ResourceLocation.CODEC.optionalFieldOf("part").forGetter(Slot::part),
                Codec.STRING.optionalFieldOf("variant", "").forGetter(Slot::variant),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Slot::count),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("axes", Map.of()).forGetter(Slot::axes)).apply(i, Slot::new));
    }

    public static final Codec<PrototypeDesign> CODEC = Codec.unboundedMap(Codec.STRING, Slot.CODEC).xmap(PrototypeDesign::new, PrototypeDesign::sockets);

    /** The shape {@code option} offers for {@code socket} is the one this design wants there. */
    public boolean shape(String socket, GearPart part, ResourceLocation id, String variant) {
        Slot want = sockets.get(socket);
        return want != null && want.part().filter(id::equals).isPresent() && shape(part, want.variant()).equals(shape(part, variant));
    }

    /** The design in words, a line a socket: what goes in it, its shape, how many and at what sizes. */
    public Component describe(GearData data) {
        MutableComponent out = Component.translatable("feedback.jei.info.prototype.design");
        sockets.keySet().forEach(socket -> out.append("\n- ").append(describe(socket, data)));
        return out;
    }

    /** One socket of the design in words: what goes in it, its shape, how many and at what sizes. */
    public Component describe(String socket, GearData data) {
        Slot slot = sockets.get(socket);
        MutableComponent line = Component.translatable("modular.feedback.role." + socket);
        if (slot.held())
            line.append(": ").append(Component.translatable("feedback.jei.info.prototype.any"));
        else if (!slot.variant().isEmpty() && !slot.variant().equals("standard"))
            line.append(": ").append(Component.translatable("modular.feedback.variant." + slot.variant()));
        if (slot.count() > 1)
            line.append(" x" + slot.count());
        GearPart part = slot.part().map(data.parts()::get).orElse(null);
        slot.axes().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            GearAxis axis = part == null ? null : part.axes().get(e.getKey());
            String unit = axis == null || axis.unit().isEmpty() ? "" : " " + axis.unit();
            String value = e.getValue() == Math.rint(e.getValue()) ? String.valueOf(Math.round(e.getValue())) : String.valueOf(e.getValue());
            line.append(", ").append(Component.translatable("modular.feedback.axis." + e.getKey())).append(" " + value + unit);
        });
        return line;
    }

    /** Whether {@code build} is this design, whatever it is made of. */
    public boolean matches(GearBuild build, GearData data) {
        return matches(build, data, false);
    }

    /** As {@link #matches(GearBuild, GearData)}; a {@code drawing} names no finished items, so its held sockets are empty. */
    public boolean matches(GearBuild build, GearData data, boolean drawing) {
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet())
            if (!e.getValue().isEmpty() && !sockets.containsKey(e.getKey()))
                return false;
        for (Map.Entry<String, Slot> e : sockets.entrySet()) {
            List<GearBuild.Fill> fills = build.sockets().getOrDefault(e.getKey(), List.of());
            if (drawing && e.getValue().held() && fills.isEmpty())
                continue;
            if (fills.isEmpty() || !filled(e.getValue(), fills, data))
                return false;
        }
        return true;
    }

    private static boolean filled(Slot want, List<GearBuild.Fill> fills, GearData data) {
        if (want.held())
            return fills.stream().noneMatch(f -> f.held().isEmpty());
        int count = 0;
        for (GearBuild.Fill f : fills) {
            GearPart part = data.parts().get(f.part());
            if (part == null || !f.held().isEmpty() || !want.part().filter(f.part()::equals).isPresent()
                    || !shape(part, want.variant()).equals(shape(part, f.variant())) || !sized(want, f, data))
                return false;
            count += f.count();
        }
        return count == want.count();
    }

    /** A part's shape by name, its first when none is named. */
    private static String shape(GearPart part, String variant) {
        return !variant.isEmpty() || part.variants().isEmpty() ? variant : part.variants().get(0).name();
    }

    /** Whether the named sizes are right: by what the maker aimed for when the part remembers it, else as built, within a drawing's tolerance. */
    private static boolean sized(Slot want, GearBuild.Fill fill, GearData data) {
        GearBake.View view = GearBake.View.of(fill, data);
        if (view == null)
            return want.axes().isEmpty();
        for (Map.Entry<String, Float> e : want.axes().entrySet()) {
            GearAxis axis = view.axes().get(e.getKey());
            if (axis == null)
                continue;
            float is = fill.aimed().getOrDefault(e.getKey(), view.axis(e.getKey()));
            // half a step, so a count is exact; a fine size gets the blueprint's own tolerance
            if (Math.abs(is - e.getValue()) >= Math.max(axis.step() / 2f, ModularTuning.FIT_TOLERANCE_BLUEPRINT * (axis.max() - axis.min())))
                return false;
        }
        return true;
    }
}
