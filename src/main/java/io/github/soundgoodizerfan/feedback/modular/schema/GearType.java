// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/**
 * A type of the new modular model ({@code data/<ns>/modular/type/<id>.json}): a verb. It says what it wants (its sockets, each asking
 * for a word), which quantities it reads from whatever fills them, and how those become its stats. It never names a part id or reads
 * a material: that is the part's business ({@link GearPart}). Similar types share the exact same parts (one barrel for the powder and
 * the pulse gun; each reads only the quantities it cares about).
 *
 * @param behaviour what the item does in hand ({@code ranged}, {@code swung}, {@code worn}, {@code placed}...), the Java that brings
 *                  aiming, rendering and input. Shortcut: the old family name until behaviours are written, then the behaviour.
 * @param equip     the equipment slot it is worn in; empty for held.
 * @param school    the treatise volume ({@code domain:tier}) that gates it; empty for none.
 * @param sockets   its sockets by name, in order; the one with no {@link Socket#on} is the root.
 * @param stats     stats worked out in data, by name: curves over read quantities added onto the behaviour's base.
 * @param carry     keys of the old model not yet placed in this one; shortcut: emptied as each reader is ported, then removed.
 */
public record GearType(String behaviour, String equip, String school, Map<String, Socket> sockets, Map<String, Stat> stats,
                       Optional<JsonElement> carry) {

    /** The behaviour of a dish: made at the Prep Table, baked by {@code DishBake}, kept apart from gear ({@link GearData#dishes}). */
    public static final String DISH = "dish";

    public static final Codec<GearType> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("behaviour").forGetter(GearType::behaviour),
            Codec.STRING.optionalFieldOf("equip", "").forGetter(GearType::equip),
            Codec.STRING.optionalFieldOf("school", "").forGetter(GearType::school),
            Codec.unboundedMap(Codec.STRING, Socket.CODEC).fieldOf("sockets").forGetter(GearType::sockets),
            Codec.unboundedMap(Codec.STRING, Stat.CODEC).optionalFieldOf("stats", Map.of()).forGetter(GearType::stats),
            ExtraCodecs.JSON.optionalFieldOf("carry").forGetter(GearType::carry)
    ).apply(i, GearType::new));

    /** The keys of the old model the type still carries, as an object (empty for none). */
    public com.google.gson.JsonObject carried() {
        return GearBake.carry(carry);
    }

    /** Whether the type is drawn on a blueprint before it is built: {@code carry.blueprint}, or a school gate. */
    public boolean needsBlueprint() {
        com.google.gson.JsonObject c = carried();
        return !school.isEmpty() || c.has("blueprint") && c.get("blueprint").getAsBoolean();
    }

    /** What an assembly spends in fasteners: {@code carry.fasteners}, else two of quality 1 for a blueprint type and none otherwise. */
    public io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need fasteners() {
        com.google.gson.JsonObject c = carried();
        if (c.has("fasteners"))
            return io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need.CODEC
                    .parse(com.mojang.serialization.JsonOps.INSTANCE, c.get("fasteners")).result().orElse(io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need.DEFAULT);
        return needsBlueprint() ? io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need.DEFAULT
                : new io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners.Need(0, 1);
    }

    /** The hand-work game the Engineering Table plays for it ({@code carry.minigame}), or empty for the default. */
    public String minigame() {
        com.google.gson.JsonObject c = carried();
        return c.has("minigame") ? c.get("minigame").getAsString() : "";
    }

    /** The sockets that seat before all others when it is fitted ({@code carry.fit_order}). */
    public List<String> fitOrder() {
        com.google.gson.JsonObject c = carried();
        List<String> out = new java.util.ArrayList<>();
        if (c.has("fit_order"))
            c.getAsJsonArray("fit_order").forEach(x -> out.add(x.getAsString()));
        return out;
    }

    /** The socket the type is named by and shown as (its main part): {@code carry.primary}, else the wearing socket, else the first. */
    public String primary() {
        com.google.gson.JsonObject c = carried();
        return c.has("primary") ? c.get("primary").getAsString() : wearing();
    }

    /** The socket that wears (the edge, the plate), else the first socket. */
    public String wearing() {
        return sockets.entrySet().stream().filter(e -> e.getValue().wears()).map(Map.Entry::getKey).findFirst()
                .orElse(sockets.isEmpty() ? "" : sockets.keySet().iterator().next());
    }

    /** The equipment slot it is worn in or held in ({@code equip}; main hand when none). */
    public net.minecraft.world.entity.EquipmentSlot slot() {
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values())
            if (s.getName().equals(equip))
                return s;
        return net.minecraft.world.entity.EquipmentSlot.MAINHAND;
    }

    /** Whether it has an edge to grind: a swung tool or shears. */
    public boolean edged() {
        return behaviour.equals("swung") || behaviour.equals("shears");
    }

    /**
     * Whether socket {@code name} exists in a build whose first fill per socket {@code fillOf} gives: always, or for one with a
     * {@link Socket#when}, only while the part in its parent answers that word (its own or its variant's). The one reading of {@code when}.
     */
    public boolean exists(String name, java.util.function.Function<String, GearBuild.Fill> fillOf, Map<net.minecraft.resources.ResourceLocation, GearPart> parts) {
        Socket s = sockets.get(name);
        if (s == null)
            return false;
        if (s.when().isEmpty())
            return true;
        GearBuild.Fill parent = fillOf.apply(s.on());
        GearPart part = parent == null ? null : parts.get(parent.part());
        return part != null && (part.answers().contains(s.when())
                || part.variant(parent.variant()).map(v -> v.answers().contains(s.when())).orElse(false));
    }

    /**
     * Whether the part in socket {@code name}'s parent cannot do without it: it answers {@code needs_<name>} (a mask and its controller), where
     * another part leaves the same socket to choice (an optic, which only scans with one).
     */
    public boolean needed(String name, java.util.function.Function<String, GearBuild.Fill> fillOf, Map<net.minecraft.resources.ResourceLocation, GearPart> parts) {
        Socket s = sockets.get(name);
        GearBuild.Fill parent = s == null || s.on().isEmpty() ? null : fillOf.apply(s.on());
        GearPart part = parent == null ? null : parts.get(parent.part());
        return part != null && part.answers().contains("needs_" + name);
    }

    /** The sockets that take a head (a hafted tool's faces), first head first. */
    public List<String> heads() {
        return sockets.entrySet().stream().filter(e -> "head".equals(e.getValue().wants().word())).map(Map.Entry::getKey).toList();
    }

    /**
     * The socket whose work {@code part} does in {@code socket}: the socket itself, or for a part standing in there ({@link Want#also})
     * the socket made for it, so a word written on a part does the same wherever the part sits.
     */
    public String roleOf(String socket, GearPart part) {
        Socket s = sockets.get(socket);
        if (s == null || part == null || s.wants().names(part) || !s.wants().answeredBy(part))
            return socket;
        return sockets.entrySet().stream().filter(e -> e.getValue().wants().names(part)).map(Map.Entry::getKey).findFirst().orElse(socket);
    }

    /**
     * What a socket asks for: a word parts answer to, or a held finished item. Written as the word, {@code {"item": ...}}, or
     * {@code {"word": ..., "also": [...]}} for a socket that takes other parts too.
     *
     * @param word a word ({@link GearPart#answers}); empty when an item is wanted.
     * @param also words of other parts it takes as well (a staff's bottom end takes a second focus). The part {@code word} names is the
     *             socket's own: it is drawn there first and laid there first.
     * @param item the held item: a nest form ({@code circuit}, {@code suit_module}) or an item tag ({@code #ns:path}); empty for a word.
     */
    public record Want(String word, List<String> also, String item) {
        /** Whether a part fills the socket: it answers the word (its own id is among its answers) or one of the others the socket takes. */
        public boolean answeredBy(GearPart part) {
            return names(part) || also.stream().anyMatch(part.answers()::contains);
        }

        /** Whether the socket is the one made for {@code part}: it answers the socket's own word. */
        public boolean names(GearPart part) {
            return !word.isEmpty() && part.answers().contains(word);
        }

        private static final Codec<String> ITEM = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("item").forGetter(s -> s)).apply(i, s -> s));

        private static final Codec<Want> WORDS = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("word").forGetter(Want::word),
                Codec.STRING.listOf().fieldOf("also").forGetter(Want::also)).apply(i, (word, also) -> new Want(word, also, "")));

        public static final Codec<Want> CODEC = Codec.either(Codec.STRING, Codec.either(ITEM, WORDS)).xmap(
                e -> e.map(w -> new Want(w, List.of(), ""), o -> o.map(it -> new Want("", List.of(), it), w -> w)),
                w -> !w.item.isEmpty() ? Either.right(Either.left(w.item)) : w.also.isEmpty() ? Either.left(w.word) : Either.right(Either.right(w)));

        public boolean held() {
            return !item.isEmpty();
        }
    }

    /**
     * A place in the item.
     *
     * @param wants        what fills it.
     * @param on           the socket it hangs on; empty for the root. A child cannot exist without its parent.
     * @param optional     whether the item is whole without it.
     * @param min          the fewest it takes when present.
     * @param max          the most it takes.
     * @param wears        whether this socket's part sets the item's wear.
     * @param school       the treatise volume that gates it; empty for none.
     * @param when         a word: the socket exists only when its parent's part answers to it, required or optional as {@code optional}
     *                     says (a motor on a mechanism that answers {@code needs_motor}; a second barrel on a {@code break_action}); empty for always.
     * @param reads        the quantities the type reads from what fills it, each with the value a part lacking it gives.
     * @param variants     the shapes of the filling part this socket allows; empty for all.
     * @param carry        keys of the old model not yet placed; shortcut: emptied as each reader is ported, then removed.
     */
    public record Socket(Want wants, String on, boolean optional, int min, int max, boolean wears, String school, String when,
                         Map<String, Float> reads, List<String> variants, Optional<JsonElement> carry) {
        private static final Codec<List<Integer>> COUNT = Codec.either(Codec.INT, Codec.INT.listOf()).xmap(
                e -> e.map(n -> List.of(n, n), l -> l.size() == 1 ? List.of(l.get(0), l.get(0)) : l),
                l -> l.get(0).equals(l.get(1)) ? Either.left(l.get(0)) : Either.right(l));

        public static final Codec<Socket> CODEC = RecordCodecBuilder.create(i -> i.group(
                Want.CODEC.fieldOf("wants").forGetter(Socket::wants),
                Codec.STRING.optionalFieldOf("on", "").forGetter(Socket::on),
                Codec.BOOL.optionalFieldOf("optional", false).forGetter(Socket::optional),
                COUNT.optionalFieldOf("count", List.of(1, 1)).forGetter(s -> List.of(s.min, s.max)),
                Codec.BOOL.optionalFieldOf("wears", false).forGetter(Socket::wears),
                Codec.STRING.optionalFieldOf("school", "").forGetter(Socket::school),
                Codec.STRING.optionalFieldOf("when", "").forGetter(Socket::when),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("reads", Map.of()).forGetter(Socket::reads),
                Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(Socket::variants),
                ExtraCodecs.JSON.optionalFieldOf("carry").forGetter(Socket::carry)
        ).apply(i, (wants, on, optional, count, wears, school, when, reads, variants, carry) ->
                new Socket(wants, on, optional, count.get(0), count.get(count.size() - 1), wears, school, when, reads, variants, carry)));
    }

    /**
     * A stat worked out in data.
     *
     * @param fn  the named Java function that gives its base; empty for 0.
     * @param add curves over read quantities ({@code <socket>.<quantity>}) added onto the base.
     */
    public record Stat(String fn, List<GearPart.Curve> add) {
        public static final Codec<Stat> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("fn", "").forGetter(Stat::fn),
                GearPart.Curve.CODEC.listOf().optionalFieldOf("add", List.of()).forGetter(Stat::add)
        ).apply(i, Stat::new));
    }
}
