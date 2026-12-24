// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

/**
 * Rites: what an Enchanting Table can attune is what its shelves hold. A rite ({@link RiteItem}) names one attunement and carries the quality of
 * its notes; a chiseled bookshelf of rites standing where a bookshelf would around the table makes that attunement available, and the quality
 * sets the highest level that can be written (five bands, the words a treatise's notes use). The same room's enchanting power, the vanilla
 * count, takes experience off an attempt and widens the band the written word may miss by. The four starter effects need no rite and reach level 1.
 *
 * <p>Taken from vanilla: the table's ring of shelf positions and the enchantment-power block tags, so another mod's shelves count. A rite is never
 * used up. The mirror of this is {@link #fromBook}: a vanilla enchanted book is one rite.
 */
public final class Rites {

    private Rites() {
    }

    /** What a rite item carries: the attunement and the quality of its notes, 0 to 1. */
    public record Rite(ResourceLocation effect, float quality) {
        public static final Codec<Rite> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("effect").forGetter(Rite::effect),
                Codec.floatRange(0f, 1f).fieldOf("quality").forGetter(Rite::quality)
        ).apply(i, Rite::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rite> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Rite::effect, ByteBufCodecs.FLOAT, Rite::quality, Rite::new);
    }

    /** The quality at which the notes pass from guessed to rough to fair to clean to exact; the same words a treatise's notes use. */
    private static final float[] BANDS = {0.3f, 0.55f, 0.78f, 0.92f};

    /** The highest level a rite of this quality lets be written: 1 (guessed) to {@link ModularTuning#RITE_MAX_LEVEL} (exact). */
    public static int maxLevel(float quality) {
        int level = 1;
        for (float band : BANDS)
            if (quality >= band)
                level++;
        return Math.min(ModularTuning.RITE_MAX_LEVEL, level);
    }

    /** The lowest quality at which a rite lets {@code level} be written (the inverse of {@link #maxLevel}). */
    public static float qualityFor(int level) {
        return level <= 1 ? 0.1f : BANDS[Math.min(level - 2, BANDS.length - 1)];
    }

    /** A rite of {@code effect} at {@code quality}. */
    public static ItemStack of(ResourceLocation effect, float quality) {
        ItemStack stack = new ItemStack(FModular.RITE.get());
        stack.set(FDataComponents.RITE.get(), new Rite(effect, Math.max(0f, Math.min(1f, quality))));
        return stack;
    }

    /** What the stack is a rite of, or null when it is not a rite. */
    public static Rite of(ItemStack stack) {
        return stack.getItem() instanceof RiteItem ? stack.get(FDataComponents.RITE.get()) : null;
    }

    // --- the room ---------------------------------------------------------------------------------

    /** What stands around a table: its enchanting power and the best quality it holds of each effect. Read when the screen opens, never per tick. */
    public record Library(int power, Map<ResourceLocation, Float> rites, Room room) {

        public static final Library NONE = new Library(0, Map.of());

        public Library(int power, Map<ResourceLocation, Float> rites) {
            this(power, rites, Room.NONE);
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, Library> STREAM_CODEC = StreamCodec.of(
                (buf, l) -> {
                    buf.writeVarInt(l.power);
                    buf.writeVarInt(l.rites.size());
                    l.rites.forEach((id, q) -> {
                        buf.writeResourceLocation(id);
                        buf.writeFloat(q);
                    });
                    Room.STREAM_CODEC.encode(buf, l.room);
                },
                buf -> {
                    int power = buf.readVarInt(), n = buf.readVarInt();
                    Map<ResourceLocation, Float> rites = new HashMap<>();
                    for (int i = 0; i < n; i++)
                        rites.put(buf.readResourceLocation(), buf.readFloat());
                    return new Library(power, rites, Room.STREAM_CODEC.decode(buf));
                });

        /** The highest level that can be written of {@code effect} here: a shelved rite's, at least 1 for a starter, else 0 (none: it cannot be attempted, or a filtering shelf hides it). A room of high Eterna lets an exact rite go past the ordinary top. */
        public int top(Attunements.Effect effect) {
            // The infusion tab's word is always attemptable; what it needs is the recipe's, shown by the screen.
            if (effect.id().equals(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID))
                return 1;
            if (room.hidden().contains(effect.id()))
                return 0;
            Float quality = rites.get(effect.id());
            int level = quality == null ? 0 : maxLevel(quality);
            if (level >= ModularTuning.RITE_MAX_LEVEL)
                level += room.extraLevels();
            return effect.starter() ? Math.max(1, level) : level;
        }

        /** What the room adds to the write ceiling over an element's capacity (Arcana). */
        public int writeHeadroom() {
            return ModularTuning.ATTUNE_WRITE_OVER + room.arcana() * ModularTuning.ROOM_ARCANA_OVER / 100;
        }

        /** The room's power as a share of a fully fitted one, 0 to 1. */
        public float fitted() {
            return Math.min(1f, power / (float) ModularTuning.RITE_POWER_FULL);
        }

        /** What an attempt's experience is scaled by: less in a fitted room. */
        public float costFactor() {
            return 1f - ModularTuning.RITE_POWER_COST_CUT * fitted();
        }

        /** What an effect's band is scaled by: wider in a fitted room (and by Quanta), so the word may miss by more. */
        public float bandFactor() {
            return 1f + ModularTuning.RITE_POWER_BAND_GAIN * fitted() + ModularTuning.ROOM_QUANTA_BAND * room.quanta() / 100f;
        }
    }

    /**
     * The room's Apothic Enchanting stats, all zero without that mod (see {@code ApothicRoom}): Eterna (0-100; the first 30 are power), Quanta
     * (0-100, widens the judging band, no chance in it), Arcana (0-100, headroom over a part's capacity), Clues, and the effects a filtering shelf hides.
     */
    public record Room(int eterna, int quanta, int arcana, int clues, java.util.Set<ResourceLocation> hidden, boolean raven) {

        public static final Room NONE = new Room(0, 0, 0, 0, java.util.Set.of(), false);

        public Room(int eterna, int quanta, int arcana, int clues, java.util.Set<ResourceLocation> hidden) {
            this(eterna, quanta, arcana, clues, hidden, false);
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, Room> STREAM_CODEC = StreamCodec.of(
                (buf, r) -> {
                    buf.writeVarInt(r.eterna);
                    buf.writeVarInt(r.quanta);
                    buf.writeVarInt(r.arcana);
                    buf.writeVarInt(r.clues);
                    buf.writeVarInt(r.hidden.size());
                    r.hidden.forEach(buf::writeResourceLocation);
                    buf.writeBoolean(r.raven);
                },
                buf -> {
                    int eterna = buf.readVarInt(), quanta = buf.readVarInt(), arcana = buf.readVarInt(), clues = buf.readVarInt(), n = buf.readVarInt();
                    java.util.Set<ResourceLocation> hidden = new java.util.HashSet<>();
                    for (int i = 0; i < n; i++)
                        hidden.add(buf.readResourceLocation());
                    return new Room(eterna, quanta, arcana, clues, hidden, buf.readBoolean());
                });

        /** This room with {@code more} effects hidden as well. */
        public Room hiding(java.util.Set<ResourceLocation> more) {
            if (more.isEmpty())
                return this;
            java.util.Set<ResourceLocation> all = new java.util.HashSet<>(hidden);
            all.addAll(more);
            return new Room(eterna, quanta, arcana, clues, all, raven);
        }

        /** Levels past the ordinary top an exact rite reaches: one for every {@link ModularTuning#ROOM_ETERNA_PER_LEVEL} of Eterna above 30. */
        public int extraLevels() {
            return Math.max(0, (eterna - 30) / ModularTuning.ROOM_ETERNA_PER_LEVEL);
        }

        /** The highest level a write can reach in this room. */
        public int ceiling() {
            return ModularTuning.RITE_MAX_LEVEL + extraLevels();
        }
    }

    /** Reads the shelves around the table at {@code table}: the vanilla ring of positions (a transmitter block between), power from the block tags, rites from chiseled bookshelves. */
    public static Library scan(Level level, BlockPos table) {
        return scan(level, table, null);
    }

    /** As {@link #scan(Level, BlockPos)}, Eterna read for {@code player} (their attribute limits it); null reads the table's own. */
    public static Library scan(Level level, BlockPos table, net.minecraft.world.entity.player.Player player) {
        int power = 0;
        Map<ResourceLocation, Float> rites = new HashMap<>();
        java.util.Set<ResourceLocation> shelved = new java.util.HashSet<>();
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            BlockPos at = table.offset(offset);
            if (level.getBlockState(at).is(io.github.soundgoodizerfan.feedback.registry.FBlocks.DEBUG_SHELF.get())) {
                // The debug shelf is a perfect room by itself: full power, every effect exact.
                Map<ResourceLocation, Float> all = new HashMap<>();
                Attunements.known().keySet().forEach(id -> all.put(id, 1f));
                return new Library(ModularTuning.RITE_POWER_FULL, all, io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicRoom.perfect());
            }
            if (!level.getBlockState(table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2)).is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER))
                continue;
            power += Math.round(level.getBlockState(at).getEnchantPowerBonus(level, at));
            // An Apothic library standing in the ring is a shelf of rites, one per enchantment it holds.
            io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicRoom.libraryRites(level.getBlockEntity(at)).forEach((id, q) -> rites.merge(id, q, Math::max));
            if (level.getBlockEntity(at) instanceof ChiseledBookShelfBlockEntity shelf)
                for (int slot = 0; slot < ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE; slot++) {
                    Rite rite = of(shelf.getItem(slot));
                    // A filtering shelf (Apothic Enchanting) hides what it holds: its rites name the effects that are not offered, and supply nothing.
                    if (rite != null && io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicRoom.filtering(level.getBlockState(at)))
                        shelved.add(rite.effect());
                    else if (rite != null)
                        rites.merge(rite.effect(), rite.quality(), Math::max);
                }
        }
        Room room = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicRoom.read(level, table, player).hiding(shelved);
        if (level.getBlockState(table).getBlock() instanceof io.github.soundgoodizerfan.feedback.modular.enchant.RavenEnchantingTableBlock
                && level.getBlockEntity(table) instanceof io.github.soundgoodizerfan.feedback.modular.enchant.EnchantingTableBlockEntity raven)
            // The raven table's dials stand in for the shelves' stats.
            room = new Room(raven.dial(0), raven.dial(1), raven.dial(2), room.clues(), room.hidden(), true);
        if (room.eterna() > 0)
            power = Math.max(power, Math.min(ModularTuning.RITE_POWER_FULL, room.eterna() / 2));
        return new Library(power, rites, room);
    }

    // --- vanilla ----------------------------------------------------------------------------------

    /** Whether an attunement names the vanilla enchantment {@code id} in its {@code books}: the other mods' enchanting stations ask this before they will write it. */
    public static boolean named(ResourceLocation id) {
        return effectOf(id).isPresent();
    }

    /** The attunement a vanilla enchantment is named by, if one is. */
    public static Optional<Attunements.Effect> effectOf(ResourceLocation enchantment) {
        return phraseOf(enchantment).map(Phrase::effect);
    }

    /** A word as another mod's enchantment says it: the effect, whether it is the mirror side, and its twists. */
    public record Phrase(Attunements.Effect effect, boolean mirrored, List<Twist> twists) {
        /** The twists that mean anything on a part of this role and class; the rest are left off it. */
        public java.util.Set<Twist> on(String role, String cls) {
            return twists.stream().filter(t -> effect.takes(t, role, cls, mirrored)).collect(java.util.stream.Collectors.toSet());
        }
    }

    /** The phrase a vanilla enchantment stands for, if an attunement names it. */
    public static Optional<Phrase> phraseOf(ResourceLocation enchantment) {
        for (Attunements.Effect e : Attunements.known().values()) {
            for (Attunements.Book b : e.books())
                if (b.id().equals(enchantment))
                    return Optional.of(new Phrase(e, false, b.twists()));
            for (Attunements.Book b : e.mirrorBooks())
                if (b.id().equals(enchantment))
                    return Optional.of(new Phrase(e, true, b.twists()));
        }
        return Optional.empty();
    }

    /**
     * The one rite a vanilla enchanted book becomes: of the enchantments it holds that an attunement names, the rarest (lowest vanilla weight);
     * enchantments within {@link #CLOSE} of that rarity are counted as equal and the highest level wins. Middling quality, lifted a little by how
     * far up its own scale the level was. Empty when the book names nothing an attunement does.
     */
    public static Optional<ItemStack> fromBook(ItemStack book) {
        ItemEnchantments held = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        record Pick(Attunements.Effect effect, int weight, int level, int max) {
        }
        List<Pick> picks = new ArrayList<>();
        for (var entry : held.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            ResourceLocation id = holder.unwrapKey().map(k -> k.location()).orElse(null);
            Optional<Attunements.Effect> effect = id == null ? Optional.empty() : effectOf(id);
            if (effect.isPresent())
                picks.add(new Pick(effect.get(), holder.value().getWeight(), entry.getIntValue(), holder.value().getMaxLevel()));
        }
        if (picks.isEmpty())
            return Optional.empty();
        int rarest = picks.stream().mapToInt(Pick::weight).min().getAsInt();
        Pick best = picks.stream().filter(p -> p.weight() - rarest <= CLOSE).max(java.util.Comparator.comparingInt(Pick::level)).get();
        float spread = best.max() <= 1 ? 1f : (best.level() - 1f) / (best.max() - 1f);
        float quality = Math.min(ModularTuning.RITE_BOOK_QUALITY_CAP, ModularTuning.RITE_FOUND_QUALITY + ModularTuning.RITE_BOOK_QUALITY_SPREAD * spread);
        return Optional.of(of(best.effect().id(), quality));
    }

    /**
     * The rite a stored enchantment of {@code level} (out of {@code max}) stands for, as the effect and quality: the same middling quality an enchanted
     * book of it gives ({@link #fromBook}), empty when no attunement names it. Used for shelves that hold enchantments as numbers (Apothic's library).
     */
    public static Optional<Map.Entry<ResourceLocation, Float>> riteOf(ResourceLocation enchantment, int level, int max) {
        return effectOf(enchantment).map(e -> {
            float spread = max <= 1 ? 1f : (level - 1f) / (max - 1f);
            return Map.entry(e.id(), Math.min(ModularTuning.RITE_BOOK_QUALITY_CAP, ModularTuning.RITE_FOUND_QUALITY + ModularTuning.RITE_BOOK_QUALITY_SPREAD * spread));
        });
    }

    /** Vanilla weights within this of the rarest count as equally rare. */
    private static final int CLOSE = 2;

    /**
     * Whether {@code stack} is a rite standing for an enchanted book that holds {@code wanted}: its attunement is the one an asked enchantment
     * is named by, and its quality lets that level (up to the highest a rite carries) be written. Vanilla books cannot be had, so another
     * mod's ask for one (a research page wanting Silk Touch) takes the rite.
     */
    public static boolean standsForBook(ItemStack stack, ItemEnchantments wanted) {
        Rite rite = of(stack);
        if (rite == null)
            return false;
        for (var entry : wanted.entrySet()) {
            ResourceLocation id = entry.getKey().unwrapKey().map(k -> k.location()).orElse(null);
            Optional<Attunements.Effect> effect = id == null ? Optional.empty() : effectOf(id);
            if (effect.isPresent() && effect.get().id().equals(rite.effect())
                    && maxLevel(rite.quality()) >= Math.min(entry.getIntValue(), ModularTuning.RITE_MAX_LEVEL))
                return true;
        }
        return false;
    }

    /** Whether the stack is a vanilla enchanted book that converts to a rite. */
    public static boolean convertibleBook(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK);
    }

    /**
     * A vanilla enchanted tool's enchantments laid onto the parts of its converted design: each goes on the part whose role does the most good with
     * its effect (a row with the fewest flaws, a working face over any other, the first in the type's order), at the vanilla level up to five, while
     * level 1 fits within the part's capacity of its element,
     * lowered to what fits. An enchantment no attunement names, or no part fits, is dropped.
     */
    public static GearBuild attuneConverted(GearBuild build, GearType type, ItemEnchantments enchantments, Map<ResourceLocation, Material> materials) {
        GearData data = GearData.known();
        GearBuild out = build;
        List<Map.Entry<Phrase, Integer>> phrases = new ArrayList<>();
        enchantments.entrySet().forEach(entry -> entry.getKey().unwrapKey().flatMap(k -> phraseOf(k.location()))
                .ifPresent(p -> phrases.add(Map.entry(p, entry.getIntValue()))));
        // A part holds a word once, so of two that share one the plain comes before the twisted, then the higher level: Sharpness is never lost to Sweeping Edge.
        phrases.sort(java.util.Comparator.<Map.Entry<Phrase, Integer>>comparingInt(e -> e.getKey().twists().size()).thenComparing(e -> -e.getValue()));
        for (var entry : phrases) {
            Phrase phrase = entry.getKey();
            Attunements.Effect effect = phrase.effect();
            // An enchantment the effect stands for on its mirror side is written reversed, on the parts the mirror acts on.
            boolean mirrored = phrase.mirrored();
            String best = null;
            int bestIndex = -1, bestScore = Integer.MIN_VALUE;
            for (String socket : type.sockets().keySet()) {
                java.util.List<GearBuild.Fill> in = out.sockets().getOrDefault(socket, java.util.List.of());
                for (int i = 0; i < in.size(); i++) {
                    GearBuild.Fill p = in.get(i);
                    GearPart part = data.parts().get(p.part());
                    Material m = materials.get(GearBake.main(p, data));
                    if (part == null || m == null)
                        continue;
                    String cls = Attunements.classOf(part);
                    Attunements.Behaviour b = effect.on(socket, cls, mirrored);
                    if (b == null || Attunements.onHolder(b) || p.attuned().containsKey(effect.key())
                            || AttunementField.fit(Twist.write(phrase.on(socket, cls), p.attuned(), effect.key()), effect, mirrored ? -1 : 1, m, materials, 0) == 0)
                        continue;
                    int score = -10 * b.flaw() + ("working_face".equals(cls) || socket.equals(type.wearing()) ? 5 : 0);
                    if (score > bestScore) {
                        best = socket;
                        bestIndex = i;
                        bestScore = score;
                    }
                }
            }
            if (best != null) {
                java.util.List<GearBuild.Fill> in = new ArrayList<>(out.sockets().get(best));
                GearBuild.Fill p = in.get(bestIndex);
                p = p.withAttuned(Twist.write(phrase.on(best, Attunements.classOf(data.parts().get(p.part()))), p.attuned(), effect.key()));
                int level = AttunementField.fit(p.attuned(), effect, mirrored ? -entry.getValue() : entry.getValue(), materials.get(GearBake.main(p, data)), materials, 0);
                in.set(bestIndex, p.withAttuned(effect.key(), level));
                out = out.with(best, in);
            }
        }
        return out;
    }
}
