// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Filing a made part down at the Part Bench: a file takes one grain off one of the part's axes, and the metal that came off
 * is swarf (the swarf form of the part's own material, if it has one). A part can only be filed down, never up: one already at
 * its axis's minimum is remelted instead. Pure; the bench decides who holds the file and what it wears.
 *
 * <p>Volume is conserved: what the axes lose is exactly the swarf that falls (in whole items of
 * {@link io.github.soundgoodizerfan.feedback.registry.FormItems#volume}, the remainder kept on the part as {@code filed_mb}), and the
 * crucible takes its loss when the swarf is melted ({@link ModularTuning#SWARF_REMELT_LOSS}).
 */
public final class Filing {

    private Filing() {
    }

    /** State key: swarf volume (mB) filed off but not yet a whole swarf item. */
    public static final String FILED_MB = "filed_mb";
    /** State key: strokes the part has had, so a file wears one point per {@link ModularTuning#FILE_STROKES_PER_WEAR}. */
    public static final String STROKES = "strokes";

    /** What one stroke did: the filed part, the swarf it shed, whether the file wears a point, or why nothing happened. */
    public record Stroke(ItemStack part, ItemStack swarf, boolean wear, String refusal) {
        public boolean ok() {
            return refusal.isEmpty();
        }
    }

    /** The axes of {@code part} a file can work, in the order the bench indexes them; empty for a part that declares none. */
    public static List<Map.Entry<String, GearAxis>> axes(ItemStack part, GearData data) {
        GearBuild.Fill made = part.get(FModular.FILL.get());
        if (!(part.getItem() instanceof ModularPartItem) || made == null || made.axes().isEmpty())
            return List.of();
        GearPart gp = data.parts().get(made.part());
        if (gp == null)
            return List.of();
        List<Map.Entry<String, GearAxis>> out = new java.util.ArrayList<>();
        for (Map.Entry<String, GearAxis> a : gp.axes().entrySet())
            if (a.getValue().applies(made.variant()))
                out.add(a);
        return out;
    }

    /** The as-built value of an axis of {@code part}. */
    public static float value(ItemStack part, Map.Entry<String, GearAxis> axis) {
        GearBuild.Fill made = part.get(FModular.FILL.get());
        return made == null ? axis.getValue().def() : made.axis(axis.getKey(), axis.getValue().def());
    }

    /** The volume of stock {@code part} holds, in mB: its cells of stock scaled by its volume-scaling axes. */
    public static float volumeMb(ItemStack part, GearData data) {
        GearBuild.Fill made = part.get(FModular.FILL.get());
        GearBake.View view = made == null ? null : GearBake.View.of(made, data);
        return view == null ? 0f : view.cells() * ModularTuning.CELL_MB * view.volumeScale();
    }

    /** State key: tool marks a coarse file left on the part, 0 smooth to 1 gouged; a smooth file burnishes them away, and enough of them is a flaw ({@link ModularTuning#FILE_MARKS_FLAW_AT}). */
    public static final String MARKS = "marks";
    /** State key: a grain of cut a slow file has built up but not yet taken. */
    public static final String CUT = "cut";

    /**
     * One stroke of {@code file} on axis number {@code index} of the single part in {@code part}. The file's cut sets how many grains a stroke
     * takes (a bastard two, a smooth file half a grain a stroke) and what it leaves behind or polishes off ({@link #MARKS}); a longer file takes
     * more per stroke and wanders more.
     */
    public static Stroke stroke(ItemStack part, int index, GearData types,
                                Map<ResourceLocation, Material> materials, ItemStack file) {
        List<Map.Entry<String, GearAxis>> axes = axes(part, types);
        GearBuild.Fill made = part.get(FModular.FILL.get());
        if (made == null || index < 0 || index >= axes.size())
            return refuse(part, "nothing");
        if (part.getCount() != 1)
            return refuse(part, "one_part");
        Map.Entry<String, GearAxis> axis = axes.get(index);
        float now = value(part, axis);
        if (now <= axis.getValue().min() + 1e-4f)
            return refuse(part, "at_minimum");
        io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.Face cut =
                io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.face(file, "file_head");
        float reach = cut == null ? 1f : cut.ratio("length");
        float grains = (cut == null ? 1f : cut.param("grains", 1f)) * reach;
        float marksNow = made.state(MARKS, 0f);
        float marks = Math.max(0f, Math.min(1f, marksNow + (cut == null ? 0.15f : cut.param("marks", 0.15f) * (cut != null && cut.param("marks", 0f) > 0f ? reach : 1f))));
        float owed = made.state(CUT, 0f) + grains;
        int whole = (int) owed;
        float next = Math.max(axis.getValue().min(), now - whole * axis.getValue().grain());
        Map<String, Float> to = new HashMap<>(made.axes());
        to.put(axis.getKey(), next);
        GearBake.View before = GearBake.View.of(made, types);
        GearBake.View after = GearBake.View.of(made.withAxes(to), types);
        float removed = before == null || after == null ? 0f : before.cells() * ModularTuning.CELL_MB * Math.max(0f, before.volumeScale() - after.volumeScale());
        ResourceLocation stuff = made.material();
        Optional<net.minecraft.world.item.Item> swarf = stuff == null || materials.get(stuff) == null ? Optional.empty() : materials.get(stuff).item(stuff, "swarf");
        float held = made.state(FILED_MB, 0f) + (swarf.isPresent() ? removed : 0f);
        int each = io.github.soundgoodizerfan.feedback.registry.FormItems.volume("swarf");
        int items = each > 0 && swarf.isPresent() ? (int) (held / each) : 0;
        if (items > 0)
            held -= items * each;
        float strokes = made.state(STROKES, 0f) + 1f;
        boolean wear = strokes % ModularTuning.FILE_STROKES_PER_WEAR == 0f;
        Map<String, Float> state = new HashMap<>(made.state());
        state.put(FILED_MB, swarf.isPresent() ? held : 0f);
        state.put(STROKES, strokes);
        state.put(MARKS, marks);
        state.put(CUT, owed - whole);
        ItemStack out = part.copy();
        out.set(FModular.FILL.get(), made.withAxes(to).withState(state));
        return new Stroke(out, items > 0 ? new ItemStack(swarf.get(), items) : ItemStack.EMPTY, wear, "");
    }

    private static Stroke refuse(ItemStack part, String why) {
        return new Stroke(part, ItemStack.EMPTY, false, why);
    }
}
