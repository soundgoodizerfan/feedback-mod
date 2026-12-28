// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.bench.Edge;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * One built item of the modular model, as its stack holds it: its type and what fills each socket. What {@link GearBake} reads.
 *
 * @param type    the {@link GearType} id.
 * @param sockets socket name to the parts in it, as many as the socket holds.
 * @param edge    how the wearing edge was finished at the bench.
 * @param colour  the colour the blueprint was drawn in.
 * @param fine    whether it was built in finespace.
 */
public record GearBuild(ResourceLocation type, Map<String, List<Fill>> sockets, Edge edge, int colour, boolean fine) {

    public static final int DEFAULT_COLOUR = 0x3F7FFF;

    public GearBuild {
        Map<String, List<Fill>> copy = new LinkedHashMap<>();
        sockets.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        sockets = java.util.Collections.unmodifiableMap(copy);
    }

    public GearBuild(ResourceLocation type, Map<String, List<Fill>> sockets) {
        this(type, sockets, Edge.STANDARD, DEFAULT_COLOUR, false);
    }

    /** The first fill of {@code socket}, or null when it is empty. */
    public Fill fill(String socket) {
        List<Fill> in = sockets.get(socket);
        return in == null || in.isEmpty() ? null : in.get(0);
    }

    /** This build with {@code socket} holding {@code fills} (none: emptied). */
    public GearBuild with(String socket, List<Fill> fills) {
        Map<String, List<Fill>> out = new LinkedHashMap<>(sockets);
        if (fills.isEmpty())
            out.remove(socket);
        else
            out.put(socket, fills);
        return new GearBuild(type, out, edge, colour, fine);
    }

    public GearBuild withEdge(Edge e) {
        return new GearBuild(type, sockets, e, colour, fine);
    }

    public GearBuild withColour(int c) {
        return new GearBuild(type, sockets, edge, c, fine);
    }

    public GearBuild withFine(boolean f) {
        return new GearBuild(type, sockets, edge, colour, f);
    }

    /** Every fill, socket by socket. */
    public List<Fill> fills() {
        return sockets.values().stream().flatMap(List::stream).toList();
    }

    /** The value a dye-able fill holds when undyed: the material's own colour. */
    public static final int UNDYED = -1;

    /**
     * One part in a socket, or a part item on its own.
     *
     * @param part      the {@link GearPart} id.
     * @param variant   the variant it was shaped in, by name; empty for a part with none.
     * @param materials material name to the material it was made of; a material left out is its {@code fixed}, else the first one's.
     * @param form      the stock form its first material came as (mail and plate weigh differently in one socket).
     * @param count     how many it is: 1 for a made part, the item count for a part plain stock fills.
     * @param axes      its measured axes; an axis left out reads its variant's nominal, else the axis default.
     * @param aimed     what the maker set the axes to by hand: a person remembers what they cut it to, never how it came out.
     * @param work      the work its forging delivered over the work the drawing asked; 1 for a part not forged by hand.
     * @param flaw      forging flaws.
     * @param attuned   attunement effects on it, by key, the level as the value.
     * @param state     live state of a food or workpiece part (doneness, shares, cut, a bloom's scale, a polish).
     * @param dye       the RGB the part was dyed or painted, any part, metal too; {@link #UNDYED} for its material's own colour.
     * @param held      a finished item the socket holds whole (a suit's upgrade module, a circuit, a cell); empty for a made part.
     * @param look      the other mod's armour piece this plate was converted from and is still drawn as ({@code HostLook}); empty for a plate with a look of its own.
     */
    public record Fill(ResourceLocation part, String variant, Map<String, ResourceLocation> materials, String form, int count, Map<String, Float> axes,
                       Map<String, Float> aimed, float work, int flaw, Map<String, Float> attuned, Map<String, Float> state, int dye, ItemStack held, ItemStack look) {

        public Fill {
            materials = Map.copyOf(materials);
            axes = Map.copyOf(axes);
            aimed = Map.copyOf(aimed);
            attuned = Map.copyOf(attuned);
            state = Map.copyOf(state);
            held = held.copy();
            look = look.copy();
        }

        /** A plain part: one, as drawn, nothing on it. */
        public Fill(ResourceLocation part, String variant, Map<String, ResourceLocation> materials, String form, int count, Map<String, Float> axes,
                    float work, int flaw) {
            this(part, variant, materials, form, count, axes, Map.of(), work, flaw, Map.of(), Map.of(), UNDYED, ItemStack.EMPTY, ItemStack.EMPTY);
        }

        /** One material in a shape, no part data: a skillet's plate, a mold's ingot, part stock. The part id is {@code feedback:<stock>}, the material sits in {@code body}. */
        public static Fill stock(ResourceLocation material, String stock, int count) {
            return stock(material, stock, count, "", 0);
        }

        public static Fill stock(ResourceLocation material, String stock, int count, String variant, int flaw) {
            return new Fill(io.github.soundgoodizerfan.feedback.Feedback.id(stock), variant, Map.of("body", material), stock, count, Map.of(), 1f, flaw);
        }

        /** The first material without the part data: exact for one-material stock; a gear part reads {@link GearBake#main} instead. */
        public ResourceLocation material() {
            return materials.isEmpty() ? null : materials.values().iterator().next();
        }

        /** The old stock name: the part id's path. */
        public String stock() {
            return part.getPath();
        }

        /** Thickness and mass against the drawing: short work is thick and heavy, overrun thin and light. */
        public float built() {
            return 1f / work;
        }

        public float axis(String name, float fallback) {
            return axes.getOrDefault(name, fallback);
        }

        /** The flaws the part reads with: what forging left, and one more for coarse file marks nobody burnished away (they are stress risers). */
        public int flawed() {
            return flaw + (state(io.github.soundgoodizerfan.feedback.modular.bench.Filing.MARKS, 0f)
                    >= io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.FILE_MARKS_FLAW_AT ? 1 : 0);
        }

        public float state(String name, float fallback) {
            return state.getOrDefault(name, fallback);
        }

        public Fill withCount(int n) {
            return new Fill(part, variant, materials, form, n, axes, aimed, work, flaw, attuned, state, dye, held, look);
        }

        public Fill withAxes(Map<String, Float> a) {
            return new Fill(part, variant, materials, form, count, a, aimed, work, flaw, attuned, state, dye, held, look);
        }

        public Fill withAxis(String name, float value) {
            return withAxes(put(axes, name, value));
        }

        public Fill withAimed(Map<String, Float> a) {
            return new Fill(part, variant, materials, form, count, axes, a, work, flaw, attuned, state, dye, held, look);
        }

        public Fill withWork(float w) {
            return new Fill(part, variant, materials, form, count, axes, aimed, w, flaw, attuned, state, dye, held, look);
        }

        public Fill withFlaw(int f) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, f, attuned, state, dye, held, look);
        }

        public Fill withAttuned(Map<String, Float> a) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, flaw, a, state, dye, held, look);
        }

        public Fill withAttuned(String key, float level) {
            return withAttuned(put(attuned, key, level));
        }

        public Fill withState(Map<String, Float> s) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, flaw, attuned, s, dye, held, look);
        }

        public Fill withState(String key, float value) {
            return withState(put(state, key, value));
        }

        public Fill withDye(int rgb) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, flaw, attuned, state, rgb, held, look);
        }

        public Fill withMaterials(Map<String, ResourceLocation> m) {
            return new Fill(part, variant, m, form, count, axes, aimed, work, flaw, attuned, state, dye, held, look);
        }

        public Fill withHeld(ItemStack h) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, flaw, attuned, state, dye, h, look);
        }

        public Fill withLook(ItemStack l) {
            return new Fill(part, variant, materials, form, count, axes, aimed, work, flaw, attuned, state, dye, held, l);
        }

        private static Map<String, Float> put(Map<String, Float> in, String key, float value) {
            Map<String, Float> out = new HashMap<>(in);
            out.put(key, value);
            return out;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Fill f && part.equals(f.part) && variant.equals(f.variant) && materials.equals(f.materials) && form.equals(f.form)
                    && count == f.count && axes.equals(f.axes) && aimed.equals(f.aimed) && work == f.work && flaw == f.flaw
                    && attuned.equals(f.attuned) && state.equals(f.state) && dye == f.dye && ItemStack.matches(held, f.held)
                    && ItemStack.matches(look, f.look);
        }

        @Override
        public int hashCode() {
            return Objects.hash(part, variant, materials, form, count, axes, aimed, work, flaw, attuned, state, dye, ItemStack.hashItemAndComponents(held),
                    ItemStack.hashItemAndComponents(look));
        }

        private static final Codec<Map<String, Float>> FLOATS = Codec.unboundedMap(Codec.STRING, Codec.FLOAT);

        public static final Codec<Fill> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("part").forGetter(Fill::part),
                Codec.STRING.optionalFieldOf("variant", "").forGetter(Fill::variant),
                Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).optionalFieldOf("materials", Map.of()).forGetter(Fill::materials),
                Codec.STRING.optionalFieldOf("form", "").forGetter(Fill::form),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Fill::count),
                FLOATS.optionalFieldOf("axes", Map.of()).forGetter(Fill::axes),
                FLOATS.optionalFieldOf("aimed", Map.of()).forGetter(Fill::aimed),
                Codec.FLOAT.optionalFieldOf("work", 1f).forGetter(Fill::work),
                Codec.INT.optionalFieldOf("flaw", 0).forGetter(Fill::flaw),
                FLOATS.optionalFieldOf("attuned", Map.of()).forGetter(Fill::attuned),
                FLOATS.optionalFieldOf("state", Map.of()).forGetter(Fill::state),
                Codec.INT.optionalFieldOf("dye", UNDYED).forGetter(Fill::dye),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("held", ItemStack.EMPTY).forGetter(Fill::held),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("look", ItemStack.EMPTY).forGetter(Fill::look)
        ).apply(i, Fill::new));

        private static final StreamCodec<io.netty.buffer.ByteBuf, Map<String, Float>> FLOATS_STREAM =
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT);

        /** Fourteen fields, more than {@code StreamCodec.composite} takes. */
        public static final StreamCodec<RegistryFriendlyByteBuf, Fill> STREAM_CODEC = StreamCodec.of(
                (buf, f) -> {
                    ResourceLocation.STREAM_CODEC.encode(buf, f.part());
                    ByteBufCodecs.STRING_UTF8.encode(buf, f.variant());
                    ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ResourceLocation.STREAM_CODEC).encode(buf, new HashMap<>(f.materials()));
                    ByteBufCodecs.STRING_UTF8.encode(buf, f.form());
                    ByteBufCodecs.VAR_INT.encode(buf, f.count());
                    FLOATS_STREAM.encode(buf, new HashMap<>(f.axes()));
                    FLOATS_STREAM.encode(buf, new HashMap<>(f.aimed()));
                    ByteBufCodecs.FLOAT.encode(buf, f.work());
                    ByteBufCodecs.VAR_INT.encode(buf, f.flaw());
                    FLOATS_STREAM.encode(buf, new HashMap<>(f.attuned()));
                    FLOATS_STREAM.encode(buf, new HashMap<>(f.state()));
                    ByteBufCodecs.INT.encode(buf, f.dye());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, f.held());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, f.look());
                },
                buf -> new Fill(ResourceLocation.STREAM_CODEC.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ResourceLocation.STREAM_CODEC).decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), FLOATS_STREAM.decode(buf), FLOATS_STREAM.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), FLOATS_STREAM.decode(buf), FLOATS_STREAM.decode(buf),
                        ByteBufCodecs.INT.decode(buf), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));
    }

    public static final Codec<GearBuild> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(GearBuild::type),
            Codec.unboundedMap(Codec.STRING, Fill.CODEC.listOf()).fieldOf("sockets").forGetter(GearBuild::sockets),
            Edge.CODEC.optionalFieldOf("edge", Edge.STANDARD).forGetter(GearBuild::edge),
            Codec.INT.optionalFieldOf("colour", DEFAULT_COLOUR).forGetter(GearBuild::colour),
            Codec.BOOL.optionalFieldOf("fine", false).forGetter(GearBuild::fine)
    ).apply(i, GearBuild::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GearBuild> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, GearBuild::type,
            ByteBufCodecs.<RegistryFriendlyByteBuf, String, List<Fill>, Map<String, List<Fill>>>map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8,
                    Fill.STREAM_CODEC.apply(ByteBufCodecs.list())), GearBuild::sockets,
            ByteBufCodecs.idMapper(i -> Edge.values()[i], Edge::ordinal), GearBuild::edge,
            ByteBufCodecs.VAR_INT, GearBuild::colour,
            ByteBufCodecs.BOOL, GearBuild::fine,
            GearBuild::new);
}
