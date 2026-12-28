// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * The attuned effects ({@code data/<namespace>/attunement/*.json}, {@code docs/specs/feedback_enchanting_spec.md} 2): where
 * the polarization must land to take, and what the effect does on a part of each role. A role with no entry does
 * nothing. Keeps the client's copy ({@code AttunementSyncPayload}) beside the server's: the gauge and the
 * tooltip are drawn there, the bake runs on both.
 */
public final class Attunements extends io.github.soundgoodizerfan.feedback.core.DataTable<Attunements.Effect> {

    /** The key an attuned effect has in a part's {@code measures.attuned}: {@code attuned.<path of the effect id>}, the level as its value (negative when it took on the mirror side). */
    public static final String PREFIX = "attuned.";
    /** A row key naming a role class instead of a role: {@code class:working_face} acts on every socket whose part answers that word, tool or machine. */
    public static final String CLASS_KEY = "class:";
    /** The role classes: what a part does, whatever it is part of. Working face (blade, head, saw, impeller), housing (plate, lining, shell, casing), mount (grip, handle, shaft, bearing). */
    public static final java.util.List<String> CLASSES = java.util.List.of("working_face", "housing", "mount");

    /**
     * What an effect does on one role.
     *
     * @param kind what happens (handlers in {@link MaterialPerks}); one the code does not know does nothing.
     * @param flaw flaws it adds to the part per level when the tool is baked: positive makes it brittle, negative
     *             tougher. This is how keen costs toughness and ward's plate resists fracture.
     * @param reach how the word acts here ({@link Twist.Reach}), which decides the twists that mean anything on it.
     * @param resisted whether something can resist the word here, so there is something for Hedge to get past.
     */
    public record Behaviour(String kind, int flaw, Twist.Reach reach, boolean resisted) {
        static final Codec<Behaviour> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("kind", "").forGetter(Behaviour::kind),
                Codec.INT.optionalFieldOf("flaw", 0).forGetter(Behaviour::flaw),
                Twist.Reach.CODEC.optionalFieldOf("twist", Twist.Reach.NONE).forGetter(Behaviour::reach),
                Codec.BOOL.optionalFieldOf("resisted", false).forGetter(Behaviour::resisted)
        ).apply(i, Behaviour::new));
    }

    /**
     * Another enchantment this effect stands for, with the twists that make it the same phrase; in a file, a bare id is one with none.
     *
     * @param parts the sockets where the word does what the enchantment did, best first; empty leaves the part to {@link Rites#place}.
     * @param fallback for an item the enchantment's other word has no part on (shears have no haft): tried last, and never what its book becomes.
     */
    public record Book(ResourceLocation id, java.util.List<Twist> twists, java.util.List<String> parts, boolean fallback) {
        // Always written in full: a list that mixed ids and rows would not survive every format the row is synced in.
        static final Codec<Book> CODEC = Codec.withAlternative(RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(Book::id),
                Twist.CODEC.sizeLimitedListOf(Twist.MOST).optionalFieldOf("twists", java.util.List.of()).forGetter(Book::twists),
                Codec.STRING.listOf().optionalFieldOf("parts", java.util.List.of()).forGetter(Book::parts),
                Codec.BOOL.optionalFieldOf("fallback", false).forGetter(Book::fallback)
        ).apply(i, Book::new)), ResourceLocation.CODEC, id -> new Book(id, java.util.List.of(), java.util.List.of(), false));
    }

    /**
     * @param target where P must land, 0..1 of saturation.
     * @param band   half-width of the good zone; narrower for a stronger effect.
     * @param roles  by the role's {@code name} in the type file (head, blade, handle, plate...).
     * @param mirror what the effect does on each role when P lands in the band at {@code -target} instead: the same
     *               coupling reversed. Empty means no mirror, and a landing below zero is a miss.
     * @param starter needs no rite: it can be attuned to level 1 at any table ({@link Rites}).
     * @param books   the vanilla enchantments this effect stands for: an enchanted book of one is a rite of it, and a vanilla tool carrying one is converted to it.
     * @param mirrorBooks the enchantments that stand for the mirror side of this effect (icy thorns for a freezing plate): a converted tool carrying one gets the effect written reversed.
     * @param offering the material property research of this effect is about (hardness, toughness, yield, density, lightness, melting_point, conductivity or
     *                 specific_heat): an offering must rank at least {@code target} of the way up that property among materials ({@code Researching}).
     * @param stages  how many grids that game is, 1 to 3.
     * @param drawLevel the XP level a run must stand at for a placed machine's active kinds of this effect to draw from it (0: no minimum level, the draw still costs points);
     *                  below it the machine's attunement is quiet, not lost ({@link MachineKinds#draw}).
     * @param variantOf the effect this one is an offering variant of: never researched by name, the offering picks it ({@code Researching.variant}).
     * @param element which element a level of it loads a part with: + on its own side, - on the mirror ({@link AttunementField}).
     * @param reagent optional potion effect id: a bottle of that potion in the player's inventory is burned for the session and lowers its experience cost
     *                (potions spec 12.4, 14.9).
     */
    public record Effect(ResourceLocation id, float target, float band, Map<String, Behaviour> roles, Map<String, Behaviour> mirror,
            java.util.Optional<ResourceLocation> reagent, boolean starter, java.util.List<Book> books, java.util.List<Book> mirrorBooks, java.util.Optional<String> offering,
            int stages, float drawLevel, AttunementElement element,
            java.util.Optional<ResourceLocation> variantOf) {
        public static final Codec<Effect> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(Effect::id),
                Codec.floatRange(0.05f, 1f).fieldOf("target").forGetter(Effect::target),
                Codec.floatRange(0.02f, 0.5f).fieldOf("band").forGetter(Effect::band),
                Codec.unboundedMap(Codec.STRING, Behaviour.CODEC).optionalFieldOf("roles", Map.of()).forGetter(Effect::roles),
                Codec.unboundedMap(Codec.STRING, Behaviour.CODEC).optionalFieldOf("mirror", Map.of()).forGetter(Effect::mirror),
                ResourceLocation.CODEC.optionalFieldOf("reagent").forGetter(Effect::reagent),
                Codec.BOOL.optionalFieldOf("starter", false).forGetter(Effect::starter),
                Book.CODEC.listOf().optionalFieldOf("books", java.util.List.of()).forGetter(Effect::books),
                Book.CODEC.listOf().optionalFieldOf("mirror_books", java.util.List.of()).forGetter(Effect::mirrorBooks),
                Codec.STRING.optionalFieldOf("offering").forGetter(Effect::offering),
                Codec.intRange(1, 3).fieldOf("stages").forGetter(Effect::stages),
                Codec.floatRange(0f, 60f).optionalFieldOf("draw_level", 0f).forGetter(Effect::drawLevel),
                AttunementElement.CODEC.fieldOf("element").forGetter(Effect::element),
                ResourceLocation.CODEC.optionalFieldOf("variant_of").forGetter(Effect::variantOf)
        ).apply(i, Effect::new));

        public String key() {
            return PREFIX + id.getPath();
        }

        public boolean hasMirror() {
            return !mirror.isEmpty();
        }

        /** Whether the side does anything anywhere: a ward variant may have a mirror and nothing on its own side. */
        public boolean writes(boolean negative) {
            return !(negative ? mirror : roles).isEmpty();
        }

        /** What the effect does on {@code role}, on the mirror side when {@code negative}; null when it does nothing there. */
        public Behaviour on(String role, boolean negative) {
            Map<String, Behaviour> side = negative ? mirror : roles;
            // A glove's metacarpal plate is a blade's edge for the blow it lands bare-handed: it does what the effect does on a blade unless it names its own row.
            Behaviour b = side.get(role);
            return b == null && role.equals(METACARPAL) ? side.get("blade") : b;
        }

        /** The glove plate's role name in the type file. */
        private static final String METACARPAL = "metacarpal";

        /** As {@link #on(String, boolean)}, a row for the role's own name winning, else the row for its class ({@code class:<cls>}); {@code cls} empty for none. */
        public Behaviour on(String role, String cls, boolean negative) {
            Behaviour b = on(role, negative);
            return b != null || cls == null || cls.isEmpty() ? b : on(CLASS_KEY + cls, negative);
        }

        /** Whether {@code twist} means anything on this side of the effect on a role of this name and class. A lost Wager needs an opposite word to turn on its holder. */
        public boolean takes(Twist twist, String role, String cls, boolean negative) {
            Behaviour b = on(role, cls, negative);
            return b != null && (twist == Twist.HEDGE ? b.resisted() : b.reach().takes(twist))
                    && (twist != Twist.WAGER || on(role, cls, !negative) != null);
        }

        /** Whether the effect does anything (either side) on a role of this name and class. */
        public boolean acts(String role, String cls) {
            return on(role, cls, false) != null || on(role, cls, true) != null;
        }
    }

    private static final Attunements INSTANCE = new Attunements();

    private Map<ResourceLocation, Effect> byId = Map.of();

    private Attunements() {
        super("attunement", Effect.CODEC, Effect.CODEC, "attunement effects");
    }

    public static Attunements get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    /** The part table: who feels a word written on a part, by contact ({@code struck}, {@code holder}, {@code attacker}, {@code wearer}), each listing sockets. */
    private static final ResourceLocation PARTS = io.github.soundgoodizerfan.feedback.Feedback.id("attunement_parts.json");
    /** The part table as last read, for {@link #prepare}; only the server reads it, the synced rows carry its result. */
    private com.google.gson.JsonObject parts = new com.google.gson.JsonObject();

    @Override
    protected void apply(Map<ResourceLocation, com.google.gson.JsonElement> json, net.minecraft.server.packs.resources.ResourceManager resources,
            net.minecraft.util.profiling.ProfilerFiller profiler) {
        try (var in = resources.getResourceOrThrow(PARTS).openAsReader()) {
            parts = net.minecraft.util.GsonHelper.parse(in);
        } catch (java.io.IOException | com.google.gson.JsonParseException e) {
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.error("Bad attunement part table {}", PARTS, e);
        }
        super.apply(json, resources, profiler);
    }

    @Override
    protected com.google.gson.JsonElement prepare(ResourceLocation id, com.google.gson.JsonElement file) {
        if (file.isJsonObject()) {
            file.getAsJsonObject().addProperty("id", id.toString());
            spread(file.getAsJsonObject(), "contacts", "roles");
            spread(file.getAsJsonObject(), "mirror_contacts", "mirror");
        }
        return file;
    }

    /** Gives every socket the part table lists under a contact what the word does at that contact, unless the row names the socket itself. */
    private void spread(com.google.gson.JsonObject row, String contacts, String side) {
        if (!row.has(contacts))
            return;
        if (!row.has(side))
            row.add(side, new com.google.gson.JsonObject());
        com.google.gson.JsonObject roles = row.getAsJsonObject(side);
        row.getAsJsonObject(contacts).entrySet().forEach(contact -> {
            if (!parts.has(contact.getKey())) {
                io.github.soundgoodizerfan.feedback.Feedback.LOGGER.error("Attunement {} names contact '{}', which {} does not list", row.get("id"), contact.getKey(), PARTS);
                return;
            }
            for (com.google.gson.JsonElement socket : parts.getAsJsonArray(contact.getKey()))
                if (!roles.has(socket.getAsString()))
                    roles.add(socket.getAsString(), contact.getValue());
        });
    }

    @Override
    protected void loaded(java.util.List<Effect> rows) {
        Map<ResourceLocation, Effect> map = new TreeMap<>();
        rows.forEach(e -> map.put(e.id(), e));
        byId = java.util.Collections.unmodifiableMap(map);
        AttunementField.clear();
    }

    /** Whether a behaviour turns on whoever holds the part (the {@code _wielder} kinds): a converted enchantment lands on such a part only when its {@link Book} names it. */
    public static boolean onHolder(Behaviour b) {
        return onHolder(b.kind());
    }

    public static boolean onHolder(String kind) {
        return kind.endsWith("_wielder");
    }

    /** Every effect, by id, in id order. */
    public Map<ResourceLocation, Effect> effects() {
        return byId;
    }

    /** The effects this JVM knows: the server's rows on a server, the synced rows on a client (the table is mirrored). */
    public static Map<ResourceLocation, Effect> known() {
        return INSTANCE.byId;
    }

    /** The run level a machine kind must draw at: the {@code draw_level} of the effect that names {@code kind} on a role (the highest if several), 0 when none does. */
    public static float drawLevel(String kind) {
        float level = 0f;
        for (Effect e : known().values())
            if (e.drawLevel() > level && (e.roles().values().stream().anyMatch(b -> b.kind().equals(kind))
                    || e.mirror().values().stream().anyMatch(b -> b.kind().equals(kind))))
                level = e.drawLevel();
        return level;
    }

    /** The effect a {@code attunement.<path>} key names, or null. */
    public static Effect byKey(String key) {
        if (!key.startsWith(PREFIX))
            return null;
        for (Effect e : known().values())
            if (e.key().equals(key))
                return e;
        return null;
    }

    /**
     * Flaws the attunements acting on part {@code nth} (from 0) of {@code design}'s socket {@code socket}, acting as {@code role} ({@link GearType#roleOf}) and of class {@code cls}, add to it:
     * overload and each behaviour's own, from what the part holds and what leaks into it ({@link AttunementField}). Read at bake.
     */
    public static int flawShift(GearBuild design, String socket, String role, int nth, String cls) {
        int index = nth;
        for (Map.Entry<String, java.util.List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            if (e.getKey().equals(socket))
                return AttunementField.of(design).part(index).flaw(role, cls);
            index += e.getValue().size();
        }
        return 0;
    }

    /** The class of a part: the first of {@link #CLASSES} it answers to (a word, as parts answer to words), empty for none. */
    public static String classOf(GearPart part) {
        for (String c : CLASSES)
            if (part.answers().contains(c))
                return c;
        return "";
    }

    /**
     * Reheating past a part's attuning point erases the attunements in it (spec 6). Called wherever a heat stamp is
     * written ({@link io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat#set}), so a part in a furnace, crucible
     * or Hearth loses them the moment it is stamped hot. An assembled tool is handled part by part against each part's own material, then rebaked.
     */
    public static void eraseIfOverheated(net.minecraft.world.item.ItemStack stack,
            io.github.soundgoodizerfan.feedback.core.unit.Tu tu, net.minecraft.world.level.Level level) {
        GearBuild design = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get());
        if (design != null) {
            eraseInTool(stack, design, tu, level);
            return;
        }
        GearBuild.Fill made = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
        if (made == null || made.attuned().isEmpty())
            return;
        io.github.soundgoodizerfan.feedback.process.Material m =
                io.github.soundgoodizerfan.feedback.process.ClientMaterials.on(level).get(made.material());
        if (m == null || tu.value() <= m.attuning().temperature().value())
            return;
        stack.set(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get(), made.withAttuned(Map.of()));
    }

    /** The same erasure for an assembled tool: each part stamped past its own material's attuning point loses its attunements, and the tool is rebaked. */
    private static void eraseInTool(net.minecraft.world.item.ItemStack stack, GearBuild design,
            io.github.soundgoodizerfan.feedback.core.unit.Tu tu, net.minecraft.world.level.Level level) {
        Map<net.minecraft.resources.ResourceLocation, io.github.soundgoodizerfan.feedback.process.Material> materials =
                io.github.soundgoodizerfan.feedback.process.ClientMaterials.on(level);
        GearBuild out = design;
        GearData data = GearData.on(level);
        for (Map.Entry<String, java.util.List<GearBuild.Fill>> socket : design.sockets().entrySet()) {
            java.util.List<GearBuild.Fill> wiped = new java.util.ArrayList<>();
            boolean changed = false;
            for (GearBuild.Fill p : socket.getValue()) {
                io.github.soundgoodizerfan.feedback.process.Material m = p.attuned().isEmpty() ? null : materials.get(GearBake.main(p, data));
                if (m != null && tu.value() > m.attuning().temperature().value()) {
                    wiped.add(p.withAttuned(Map.of()));
                    changed = true;
                } else
                    wiped.add(p);
            }
            if (changed)
                out = out.with(socket.getKey(), wiped);
        }
        if (out != design)
            ModularStacks.assemble(stack, out, materials);
    }
}
