// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * One line holding a living thing: the abstract held state. A harpoon barb is the first source; grapple, grab, net and snare are the others. The tether
 * is data only -- the source runs the rope and the reel, {@link Tethers} keeps the list and answers
 * how much a held body suffers.
 *
 * @param sourceId      the thing that made it (the harpoon entity's uuid); one tether per source
 * @param anchor        what the line is fixed to; the held body is reeled toward it
 * @param ropeLength    the line's length in blocks
 * @param reelRate      blocks per tick the line draws the body in; 0 for none, {@link #TIE} for a tie, {@link #CARRY} for a carry
 * @param vulnerability damage-taken multiplier while held
 * @param release       when the source lets go on its own
 */
public record Tether(UUID sourceId, Anchor anchor, float ropeLength, float reelRate, float vulnerability, Release release) {

    /** The {@link #reelRate} of a tie: it keeps two bodies near each other and holds neither. */
    public static final float TIE = -1f;

    /** The {@link #reelRate} of a line that carries the body for its own good: nothing to break free of. */
    public static final float CARRY = -2f;

    /** The {@link #reelRate} of a line a body swings on by its own weight: carried, and held to its length by the swinger's own client. */
    public static final float SWING = -3f;

    /** Whether the line holds the body, rather than tying it to another or carrying it. */
    public boolean holds() {
        return reelRate >= 0f;
    }

    /** What the line is fixed to. */
    public sealed interface Anchor {
        record OnEntity(int entityId) implements Anchor {
        }

        record OnBlock(BlockPos pos) implements Anchor {
        }

        record AtPoint(Vec3 point) implements Anchor {
        }

        /** Strung between two points, neither of them on the body that carries the tether. */
        record Span(Vec3 from, Vec3 to) implements Anchor {
        }

        StreamCodec<ByteBuf, Anchor> STREAM_CODEC = StreamCodec.of(
                (buf, a) -> {
                    switch (a) {
                        case OnEntity e -> {
                            buf.writeByte(0);
                            ByteBufCodecs.VAR_INT.encode(buf, e.entityId());
                        }
                        case OnBlock b -> {
                            buf.writeByte(1);
                            BlockPos.STREAM_CODEC.encode(buf, b.pos());
                        }
                        case AtPoint p -> {
                            buf.writeByte(2);
                            buf.writeDouble(p.point().x).writeDouble(p.point().y).writeDouble(p.point().z);
                        }
                        case Span s -> {
                            buf.writeByte(3);
                            buf.writeDouble(s.from().x).writeDouble(s.from().y).writeDouble(s.from().z);
                            buf.writeDouble(s.to().x).writeDouble(s.to().y).writeDouble(s.to().z);
                        }
                    }
                },
                buf -> switch (buf.readByte()) {
                    case 0 -> new OnEntity(ByteBufCodecs.VAR_INT.decode(buf));
                    case 1 -> new OnBlock(BlockPos.STREAM_CODEC.decode(buf));
                    case 3 -> new Span(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                            new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                    default -> new AtPoint(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                });
    }

    /**
     * The source lets go when the body is within {@code stopDistance} of the anchor or the reel has
     * run {@code maxTicks}.
     */
    public record Release(double stopDistance, int maxTicks) {
        public static final StreamCodec<ByteBuf, Release> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Release::stopDistance,
                ByteBufCodecs.VAR_INT, Release::maxTicks,
                Release::new);
    }

    public static final StreamCodec<ByteBuf, Tether> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Tether::sourceId,
            Anchor.STREAM_CODEC, Tether::anchor,
            ByteBufCodecs.FLOAT, Tether::ropeLength,
            ByteBufCodecs.FLOAT, Tether::reelRate,
            ByteBufCodecs.FLOAT, Tether::vulnerability,
            Release.STREAM_CODEC, Tether::release,
            Tether::new);
}
