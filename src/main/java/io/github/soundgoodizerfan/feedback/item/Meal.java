// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a ladled serving is called, whether anything live is left in it, and what its buffs are
 * (food spec 7): compound strengths as concentrations, and the fat and fibre that slow them. {@code ingredients} is material path to share of the pot (0..1), for naming. Its
 * hunger, saturation and hazards are its {@code food} component, baked at the ladle. A sauce also carries its {@link Sauce} figures, and a stew thick
 * enough to lie on food the same figures as {@code thick}: it is still a stew, with chunks no bottle takes.
 */
public record Meal(String dish, float pathogen, Map<String, Float> compounds, float fat, float fibre, Map<String, Float> ingredients, Optional<Sauce> sauce, Optional<Sauce> thick) {

    /**
     * What makes a serving a sauce: {@code water} is the share of it that is water (free and the foods' own, 0..1), {@code hold} how well it clings
     * (0 runny, 1 solid), {@code bound} the share of that hold only an egg or garlic emulsion gives (it splits when hot), {@code salt} how salted it is (0..1),
     * {@code loose} the share of the whole that is fat nothing holds, {@code binder} how much more fat, as a share of the whole, its egg or garlic could take up,
     * {@code cook} how cooked what is in it is and {@code smoke} how smoked (both 0..1).
     */
    public record Sauce(float water, float hold, float bound, float salt, float loose, float binder, float cook, float smoke) {

        public static final Codec<Sauce> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("water").forGetter(Sauce::water),
                Codec.FLOAT.fieldOf("hold").forGetter(Sauce::hold),
                Codec.FLOAT.optionalFieldOf("bound", 0f).forGetter(Sauce::bound),
                Codec.FLOAT.optionalFieldOf("salt", 0f).forGetter(Sauce::salt),
                Codec.FLOAT.optionalFieldOf("loose", 0f).forGetter(Sauce::loose),
                Codec.FLOAT.optionalFieldOf("binder", 0f).forGetter(Sauce::binder),
                Codec.FLOAT.optionalFieldOf("cook", 0f).forGetter(Sauce::cook),
                Codec.FLOAT.optionalFieldOf("smoke", 0f).forGetter(Sauce::smoke)
        ).apply(instance, Sauce::new));

        // Hand-written: the composite helper stops at six fields.
        public static final StreamCodec<RegistryFriendlyByteBuf, Sauce> STREAM_CODEC = StreamCodec.of(
                (buf, s) -> {
                    for (float v : new float[] {s.water, s.hold, s.bound, s.salt, s.loose, s.binder, s.cook, s.smoke})
                        buf.writeFloat(v);
                },
                buf -> new Sauce(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
    }

    /** A serving with no sauce figures. */
    public Meal(String dish, float pathogen, Map<String, Float> compounds, float fat, float fibre, Map<String, Float> ingredients) {
        this(dish, pathogen, compounds, fat, fibre, ingredients, Optional.empty());
    }

    public Meal(String dish, float pathogen, Map<String, Float> compounds, float fat, float fibre, Map<String, Float> ingredients, Optional<Sauce> sauce) {
        this(dish, pathogen, compounds, fat, fibre, ingredients, sauce, Optional.empty());
    }

    /** What it coats food with, a sauce or a thick stew; empty for a serving that runs off. */
    public Optional<Sauce> coating() {
        return sauce.or(() -> thick);
    }

    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dish").forGetter(Meal::dish),
            Codec.FLOAT.fieldOf("pathogen").forGetter(Meal::pathogen),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("compounds", Map.of()).forGetter(Meal::compounds),
            Codec.FLOAT.optionalFieldOf("fat", 0f).forGetter(Meal::fat),
            Codec.FLOAT.optionalFieldOf("fibre", 0f).forGetter(Meal::fibre),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("ingredients", Map.of()).forGetter(Meal::ingredients),
            Sauce.CODEC.optionalFieldOf("sauce").forGetter(Meal::sauce),
            Sauce.CODEC.optionalFieldOf("thick").forGetter(Meal::thick)
    ).apply(instance, Meal::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Float>> FLOATS = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT);
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<Sauce>> SAUCE = ByteBufCodecs.optional(Sauce.STREAM_CODEC);

    // Hand-written: the composite helper stops at six fields.
    public static final StreamCodec<RegistryFriendlyByteBuf, Meal> STREAM_CODEC = StreamCodec.of(
            (buf, meal) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, meal.dish());
                buf.writeFloat(meal.pathogen());
                FLOATS.encode(buf, meal.compounds());
                buf.writeFloat(meal.fat());
                buf.writeFloat(meal.fibre());
                FLOATS.encode(buf, meal.ingredients());
                SAUCE.encode(buf, meal.sauce());
                SAUCE.encode(buf, meal.thick());
            },
            buf -> new Meal(ByteBufCodecs.STRING_UTF8.decode(buf), buf.readFloat(), FLOATS.decode(buf), buf.readFloat(), buf.readFloat(), FLOATS.decode(buf), SAUCE.decode(buf), SAUCE.decode(buf)));
}
