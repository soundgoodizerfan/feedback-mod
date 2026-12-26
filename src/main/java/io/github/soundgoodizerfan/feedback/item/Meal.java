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
 * hunger, saturation and hazards are its {@code food} component, baked at the ladle. A sauce also carries its {@link Sauce} figures.
 */
public record Meal(String dish, float pathogen, Map<String, Float> compounds, float fat, float fibre, Map<String, Float> ingredients, Optional<Sauce> sauce) {

    /**
     * What makes a serving a sauce: {@code water} is the share of it that is water (free and the foods' own, 0..1), {@code hold} how well it clings
     * (0 runny, 1 solid), {@code bound} the share of that hold only an egg or garlic emulsion gives (it splits when hot), {@code salt} how salted it is (0..1),
     * {@code loose} the share of the whole that is fat nothing holds, and {@code binder} how much more fat, as a share of the whole, its egg or garlic could take up.
     */
    public record Sauce(float water, float hold, float bound, float salt, float loose, float binder) {

        /** A sauce with no loose fat and nothing left to bind any. */
        public Sauce(float water, float hold, float bound, float salt) {
            this(water, hold, bound, salt, 0f, 0f);
        }

        public static final Codec<Sauce> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.fieldOf("water").forGetter(Sauce::water),
                Codec.FLOAT.fieldOf("hold").forGetter(Sauce::hold),
                Codec.FLOAT.optionalFieldOf("bound", 0f).forGetter(Sauce::bound),
                Codec.FLOAT.optionalFieldOf("salt", 0f).forGetter(Sauce::salt),
                Codec.FLOAT.optionalFieldOf("loose", 0f).forGetter(Sauce::loose),
                Codec.FLOAT.optionalFieldOf("binder", 0f).forGetter(Sauce::binder)
        ).apply(instance, Sauce::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, Sauce> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Sauce::water,
                ByteBufCodecs.FLOAT, Sauce::hold,
                ByteBufCodecs.FLOAT, Sauce::bound,
                ByteBufCodecs.FLOAT, Sauce::salt,
                ByteBufCodecs.FLOAT, Sauce::loose,
                ByteBufCodecs.FLOAT, Sauce::binder,
                Sauce::new);
    }

    /** A serving with no sauce figures. */
    public Meal(String dish, float pathogen, Map<String, Float> compounds, float fat, float fibre, Map<String, Float> ingredients) {
        this(dish, pathogen, compounds, fat, fibre, ingredients, Optional.empty());
    }

    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dish").forGetter(Meal::dish),
            Codec.FLOAT.fieldOf("pathogen").forGetter(Meal::pathogen),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("compounds", Map.of()).forGetter(Meal::compounds),
            Codec.FLOAT.optionalFieldOf("fat", 0f).forGetter(Meal::fat),
            Codec.FLOAT.optionalFieldOf("fibre", 0f).forGetter(Meal::fibre),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("ingredients", Map.of()).forGetter(Meal::ingredients),
            Sauce.CODEC.optionalFieldOf("sauce").forGetter(Meal::sauce)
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
            },
            buf -> new Meal(ByteBufCodecs.STRING_UTF8.decode(buf), buf.readFloat(), FLOATS.decode(buf), buf.readFloat(), buf.readFloat(), FLOATS.decode(buf), SAUCE.decode(buf)));
}
