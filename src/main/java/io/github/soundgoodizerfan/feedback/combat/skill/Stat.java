// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Locale;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A plain figure a style's level raises ({@code "stat": id, "amount": n}), read through {@link Stats}. One with an {@link #attribute} is that
 * vanilla attribute, kept on the player by {@link Stats#refresh}; the rest are asked for where the figure is used.
 */
public enum Stat implements StringRepresentable {
    KNOCKBACK_RESISTANCE(Attributes.KNOCKBACK_RESISTANCE, Operation.ADD_VALUE), HEALTH(Attributes.MAX_HEALTH, Operation.ADD_VALUE),
    /** Mu of worn gear carried on top of what a body carries free. */
    CARRY,
    SAFE_FALL(Attributes.SAFE_FALL_DISTANCE, Operation.ADD_VALUE),
    /** The top share of speed a straight sprint builds to. */
    SPRINT,
    /** The share of its reach a listener loses to your steps. */
    QUIET,
    /** Ticks on a weapon's or shield's parry window. */
    PARRY_WINDOW,
    /** The share of a parry's wear that is spared. */
    GUARD_WEAR,
    /** Stamina a landed parry gives. */
    PARRY_STAMINA,
    /** The share a cast's or a ground shock's stagger is stronger by. */
    STAGGER,
    /** Blocks on the reach of what travels through the ground. */
    GROUND_REACH,
    /** The share a thrown body flies faster by. */
    THROW_POWER,
    /** Ticks a combo outlives a hit by, on top of its own. */
    COMBO_TIME,
    SWING(Attributes.ATTACK_SPEED, Operation.ADD_MULTIPLIED_BASE),
    /** The share of a cast's cost spared while a combo runs. */
    COMBO_COST,
    /** The share a blow on a marked body is harder by. */
    MARKED_DAMAGE,
    /** Ticks a mark holds longer. */
    MARK_TIME,
    /** Blocks on how far a coin's rebound looks for a body. */
    REBOUND,
    /** The share of a stagger's ticks that is shaken off. */
    FOOTING,
    /** The share a roll comes back sooner by. */
    ROLL_REST,
    /** The share a parry's stagger is longer by. */
    PARRY_STAGGER,
    /** The share of Field Dressing's stamina spared. */
    BANDAGING,
    /** The share healing on you is stronger by, and healing you give another. */
    HEALING_TAKEN, HEALING_GIVEN,
    /** Ticks lost health can still be won back for longer. */
    LOOSE_TIME,
    /** The share more weapon the hands hold before they strain. */
    GRIP,
    /** The share sooner a cast on the clock rearms. */
    RECOVERY,
    /** The share stamina comes back faster while a combo runs. */
    COMBO_STAMINA,
    /** The share of the damage dealt a marked body that is banked on the mark. */
    BANK_SHARE,
    /** The share longer what a cast leaves on a body lasts. */
    AFFLICTION_TIME,
    /** The share further a cast that goes off round you reaches. */
    CAST_REACH,
    /** Stamina for each body a cast staggers or disorders. */
    AFFLICTION_STAMINA;

    public final Holder<Attribute> attribute;
    public final Operation operation;

    Stat() {
        this(null, null);
    }

    Stat(Holder<Attribute> attribute, Operation operation) {
        this.attribute = attribute;
        this.operation = operation;
    }

    /** {@code amount} of this stat as its description and the skill screen print it: seconds for a time, a bare count, or a share in percent. */
    public String figure(float amount) {
        return switch (this) {
            case MARK_TIME, COMBO_TIME, LOOSE_TIME -> trim(amount / 20f);
            case HEALTH, CARRY, SAFE_FALL, PARRY_WINDOW, PARRY_STAMINA, GROUND_REACH, REBOUND, AFFLICTION_STAMINA -> trim(amount);
            default -> trim(amount * 100f) + "%";
        };
    }

    /** At most one decimal, and none on a whole number. */
    private static String trim(float f) {
        float one = Math.round(f * 10f) / 10f;
        return one == Math.round(one) ? Integer.toString(Math.round(one)) : Float.toString(one);
    }

    public static final Codec<Stat> CODEC = StringRepresentable.fromEnum(Stat::values);
    public static final StreamCodec<ByteBuf, Stat> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Stat::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
