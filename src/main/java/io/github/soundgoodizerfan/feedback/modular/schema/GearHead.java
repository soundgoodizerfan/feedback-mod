// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One fitted head of a hafted tool as the runtime reads it: what it digs, what kind of blow it gives, what it does on use. From the head part's
 * {@code carry.face} and its variant's {@code carry} (a variant's own {@code mines} or {@code actions} replace the face's).
 * shortcut: {@code carry.face} goes when the head parts carry these as their own keys.
 *
 * @param socket  the socket it sits in ({@code head}, {@code second_head}, {@code third_head}).
 * @param kind    the head part's id path ({@code pickaxe_head}, {@code blade}).
 * @param family  the blow it gives: {@code dig}, {@code blade}, {@code hammer}.
 * @param mines   the block tags it digs, each at a factor.
 * @param actions what it does on use ({@code till}, {@code strip}).
 * @param spent   worn out: it no longer digs or acts.
 */
public record GearHead(String socket, String kind, String family, List<Mine> mines, List<String> actions, boolean spent) {

    /** A fill's live state key: a head worn through. */
    public static final String SPENT = "spent";

    public record Mine(ResourceLocation tag, float factor) {
    }

    /** The heads of {@code build}, first head first; a head not fitted is left out. */
    public static List<GearHead> of(GearBuild build, GearData data) {
        GearType type = data.types().get(build.type());
        List<GearHead> out = new ArrayList<>();
        if (type == null)
            return out;
        for (String socket : type.heads()) {
            GearBuild.Fill fill = build.fill(socket);
            GearPart part = fill == null ? null : data.parts().get(fill.part());
            if (part == null)
                continue;
            JsonObject face = GearBake.carry(part.carry()).has("face") ? GearBake.carry(part.carry()).getAsJsonObject("face") : new JsonObject();
            JsonObject shape = GearBake.variant(part, fill.variant()).map(v -> GearBake.carry(v.carry())).orElse(new JsonObject());
            boolean spent = fill.state(SPENT, 0f) > 0f;
            List<Mine> mines = mines(shape.has("mines") ? shape.getAsJsonArray("mines") : face.has("mines") ? face.getAsJsonArray("mines") : new JsonArray());
            List<String> actions = strings(shape.has("actions") ? shape.getAsJsonArray("actions") : face.has("actions") ? face.getAsJsonArray("actions") : new JsonArray());
            out.add(new GearHead(socket, fill.part().getPath(), face.has("family") ? face.get("family").getAsString() : "dig",
                    spent ? List.of() : mines, spent ? List.of() : actions, spent));
        }
        return out;
    }

    /** Whether it digs {@code state}. */
    public boolean digs(BlockState state) {
        for (Mine m : mines)
            if (state.is(TagKey.create(Registries.BLOCK, m.tag())))
                return true;
        return false;
    }

    private static List<Mine> mines(JsonArray in) {
        List<Mine> out = new ArrayList<>();
        for (JsonElement e : in) {
            JsonObject o = e.getAsJsonObject();
            out.add(new Mine(ResourceLocation.parse(o.get("tag").getAsString()), o.has("factor") ? o.get("factor").getAsFloat() : 1f));
        }
        return out;
    }

    private static List<String> strings(JsonArray in) {
        List<String> out = new ArrayList<>();
        in.forEach(e -> out.add(e.getAsString()));
        return out;
    }

    /** The parameters of a head part's variant, for what the runtime reads off a face ({@code digs}, {@code deflect}). */
    public static Map<String, Float> params(GearBuild.Fill fill, GearData data) {
        GearPart part = data.parts().get(fill.part());
        return part == null ? Map.of() : GearBake.variant(part, fill.variant()).map(GearPart.Variant::params).orElse(Map.of());
    }
}
