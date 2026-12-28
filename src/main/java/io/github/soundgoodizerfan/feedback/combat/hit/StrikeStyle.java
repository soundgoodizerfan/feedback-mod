// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * One way a head can strike: data on a head kind or variant ({@code carry.face.styles}, a variant's {@code carry.styles}), or on a type
 * with no heads (a staff). Its fit is baked as {@code style.<id>} and the head that delivers it as {@code style_head.<id>}.
 *
 * @param id       {@code slash}, {@code thrust}, {@code smash}, {@code sweep}, {@code pierce}, {@code chop}, {@code hook}, {@code strike}, {@code throw}.
 * @param delivery the swept volume: a wide arc, a thin line, or a narrow overhead drop.
 * @param blow     the class of blow ({@code Mail}).
 * @param effect   a code id, or empty for none.
 * @param clipOne  Better Combat clip in one hand, without a side suffix.
 * @param clipTwo  the same in two hands.
 * @param windup   {@code light}, {@code heavy}, {@code spear} or {@code slam}.
 * @param sound    the swing's sound id.
 * @param use      what holding the use key does under this style.
 * @param auto     whether Auto may pick it.
 * @param needs    figure floors under which the build does not offer it.
 */
public record StrikeStyle(String id, Delivery delivery, Blow blow, String effect, String clipOne, String clipTwo,
                          String windup, String sound, Use use, boolean auto, Map<String, Float> needs) {

    public enum Delivery {
        ARC, LINE, OVERHEAD, NONE
    }

    public enum Blow {
        SLASH, PIERCE, BLUNT
    }

    public enum Use {
        NONE, CHARGE, THROW
    }

    /** The style code adds to a build that can be thrown: holding use throws it. No delivery of its own, never picked by Auto. */
    public static final StrikeStyle THROW = new StrikeStyle("throw", Delivery.NONE, Blow.PIERCE, "", "", "", "", "", Use.THROW, false, Map.of());

    /** The baked fit of style {@code id}: absent when the build does not offer it. */
    public static String key(String id) {
        return "style." + id;
    }

    /** The baked index of the head that delivers style {@code id}. */
    public static String headKey(String id) {
        return "style_head." + id;
    }

    /** The lang key of a style's name: {@code stance.feedback.style.smash}. */
    public static String langKey(String id) {
        return "stance.feedback.style." + id;
    }

    /** The styles an array of data entries names; an entry with no id is left out. */
    public static List<StrikeStyle> parse(JsonArray in) {
        List<StrikeStyle> out = new ArrayList<>();
        for (JsonElement e : in) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("id"))
                continue;
            JsonObject clips = o.has("clips") ? o.getAsJsonObject("clips") : new JsonObject();
            Map<String, Float> needs = new HashMap<>();
            if (o.has("needs"))
                o.getAsJsonObject("needs").entrySet().forEach(n -> needs.put(n.getKey(), n.getValue().getAsFloat()));
            out.add(new StrikeStyle(o.get("id").getAsString(), enumOf(Delivery.class, o, "delivery", Delivery.ARC),
                    enumOf(Blow.class, o, "blow", Blow.SLASH), string(o, "effect"), string(clips, "one"), string(clips, "two"),
                    string(clips, "windup"), string(clips, "sound"), enumOf(Use.class, o, "use", Use.NONE),
                    !o.has("auto") || o.get("auto").getAsBoolean(), Map.copyOf(needs)));
        }
        return List.copyOf(out);
    }

    /** The {@code face_cm2} of the entry named {@code id}: the face a point has when its head has none of its own; 0 when absent. */
    public static float faceCm2(JsonArray in, String id) {
        for (JsonElement e : in) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("id") && id.equals(o.get("id").getAsString()) && o.has("face_cm2"))
                return o.get("face_cm2").getAsFloat();
        }
        return 0f;
    }

    private static String string(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsString() : "";
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, JsonObject o, String key, E fallback) {
        return o.has(key) ? Enum.valueOf(type, o.get(key).getAsString().toUpperCase(Locale.ROOT)) : fallback;
    }
}
