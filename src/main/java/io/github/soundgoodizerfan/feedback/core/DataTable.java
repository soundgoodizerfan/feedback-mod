// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A table of rows read from {@code data/<namespace>/<folder>/*.json}, with everything every table needs written once: the reload (files whose
 * {@code neoforge:conditions} fail are dropped, rows parse with registry-aware ops), the copy the client holds (one {@link Sync} payload for every table),
 * and a side-aware read: {@link #entries(Level)} answers from the server's rows on the server and from the synced copy on a client, so a screen or a card
 * cannot read the other side's table by picking the wrong accessor. A client-side class reads {@code entries(level)} only, never {@link #entries()}
 * (the checker {@code check_table_sides.py} flags it).
 * <p>
 * A table is a singleton subclass that gives its folder, its file codec and how a file becomes rows; {@link #loaded} lets it work out anything derived.
 * Add it to {@link #ALL} (through the constructor) and to {@code Feedback}'s reload listeners; it syncs when it was given a wire codec.
 */
public abstract class DataTable<T> extends SimpleJsonResourceReloadListener {

    /** Every table that syncs, in the order they were made; the sync payload names one by {@link #name}. */
    private static final Map<String, DataTable<?>> SYNCED = new java.util.LinkedHashMap<>();

    private final String name;
    private final Codec<List<T>> fileCodec;
    @SuppressWarnings("rawtypes")
    private final StreamCodec<RegistryFriendlyByteBuf, ? extends List> wire;
    private final boolean projecting;
    private final String label;

    private volatile List<T> server = List.of();
    private volatile List<ResourceLocation> ids = List.of();
    private volatile List<T> client = List.of();
    private volatile List<?> projected = List.of();

    /** A table whose file is one row. */
    protected DataTable(String folder, Codec<T> row, Codec<T> wire, String label) {
        this(folder, row.xmap(List::of, rows -> rows.get(0)), wire, label, true);
    }

    /** A table whose file holds several rows ({@code file} reads it and {@code flatten} lists them). */
    protected <F> DataTable(String folder, Codec<F> file, Function<F, List<T>> flatten, Codec<T> wire, String label) {
        this(folder, file.flatXmap(f -> DataResult.success(flatten.apply(f)), rows -> DataResult.error(() -> "tables are not written back")), wire, label, true);
    }

    private DataTable(String folder, Codec<List<T>> fileCodec, Codec<T> wire, String label, boolean marker) {
        this(folder, fileCodec, wire == null ? null : ByteBufCodecs.fromCodecWithRegistries(wire.listOf()), label, false, marker);
    }

    /**
     * A table whose client is sent something other than its rows: {@link #syncRows()} lists what is sent, {@code wire} writes one of them, and the client
     * reads them back with {@link #projected()}. For a table that is only a recipe browser's printout on the client, or whose server rows are derived.
     */
    protected <F, W> DataTable(String folder, Codec<F> file, Function<F, List<T>> flatten, StreamCodec<RegistryFriendlyByteBuf, W> wire, String label) {
        this(folder, file.flatXmap(f -> DataResult.success(flatten.apply(f)), rows -> DataResult.error(() -> "tables are not written back")),
                wire.apply(ByteBufCodecs.list()), label, true, true);
    }

    /** As the one-row-per-file projecting constructor. */
    protected <W> DataTable(String folder, Codec<T> row, StreamCodec<RegistryFriendlyByteBuf, W> wire, String label) {
        this(folder, row.xmap(List::of, rows -> rows.get(0)), wire.apply(ByteBufCodecs.list()), label, true, true);
    }

    @SuppressWarnings("rawtypes")
    private DataTable(String folder, Codec<List<T>> fileCodec, StreamCodec<RegistryFriendlyByteBuf, ? extends List> wire, String label, boolean projecting, boolean marker) {
        super(new GsonBuilder().create(), folder);
        this.name = folder;
        this.fileCodec = fileCodec;
        this.wire = wire;
        this.projecting = projecting;
        this.label = label;
        if (wire != null)
            SYNCED.put(name, this);
    }

    /** What a projecting table sends: by default its rows. */
    protected List<?> syncRows() {
        return entries();
    }

    /** What the client was sent by a projecting table. */
    @SuppressWarnings("unchecked")
    public <W> List<W> projected() {
        return (List<W>) projected;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> json, ResourceManager resources, ProfilerFiller profiler) {
        var ops = getRegistryLookup().createSerializationContext(JsonOps.INSTANCE);
        List<T> loaded = new ArrayList<>();
        List<ResourceLocation> from = new ArrayList<>();
        LoadConditions.filter(json).entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(me -> fileCodec.parse(ops, prepare(me.getKey(), me.getValue()))
                .resultOrPartial(error -> Feedback.LOGGER.error("Bad {} {}: {}", label, me.getKey(), error))
                .ifPresent(rows -> {
                    loaded.addAll(rows);
                    rows.forEach(r -> from.add(me.getKey()));
                }));
        if (order() != null) {
            loaded.sort(order());
            from.clear();
        }
        server = List.copyOf(loaded);
        ids = List.copyOf(from);
        loaded(server);
        Feedback.LOGGER.info("Loaded {} {}", server.size(), label);
    }

    /** A file before it is parsed: a table whose rows carry their own file id adds it here. */
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        return file;
    }

    /**
     * Whether the synced rows also replace the server's on the client. A table that shared logic reads without knowing its side (a skill check run on both
     * sides) is mirrored: the client's rows are the same rows, so {@link #entries()} serves both. The default keeps the two apart.
     */
    protected boolean mirrored() {
        return false;
    }

    /** The order the rows are kept in after loading, or null to keep file-id order (a table with an order has no {@link #ids()}). */
    protected java.util.Comparator<T> order() {
        return null;
    }

    /** Called after each reload with the rows: work out what is derived from them. */
    protected void loaded(List<T> rows) {
    }

    /** The file id each of the rows as loaded came from, in the same order (a file that flattens to several rows repeats). */
    protected List<ResourceLocation> ids() {
        return ids;
    }

    /** The rows as loaded, before a subclass's {@link #entries()} turns them into what the table serves. */
    protected List<T> raw() {
        return server;
    }

    /** The server's rows: for server code only. */
    public List<T> entries() {
        return server;
    }

    /** The rows this side of {@code level} has: the server's, or on a client the copy it was sent. */
    public List<T> entries(Level level) {
        return level != null && level.isClientSide ? client : entries();
    }

    /** The rows a client holds, for code that has no level in hand (a recipe browser reading on the client thread). */
    public List<T> clientEntries() {
        return client;
    }

    /** Every synced table's payload, for the datapack sync to send. */
    public static List<CustomPacketPayload> payloads() {
        return SYNCED.values().stream().<CustomPacketPayload>map(DataTable::payload).toList();
    }

    private Sync payload() {
        return new Sync(name, syncRows());
    }

    /** One payload for every table: the table's name, then its rows in its own wire codec. */
    public record Sync(String table, List<?> rows) implements CustomPacketPayload {

        public static final Type<Sync> TYPE = new Type<>(Feedback.id("table_sync"));

        @SuppressWarnings({"unchecked", "rawtypes"})
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> STREAM_CODEC = StreamCodec.of(
                (buf, sync) -> {
                    buf.writeUtf(sync.table());
                    DataTable table = SYNCED.get(sync.table());
                    table.wire.encode(buf, (List) sync.rows());
                },
                buf -> {
                    String name = buf.readUtf();
                    DataTable<?> table = SYNCED.get(name);
                    if (table == null)
                        throw new IllegalStateException("table_sync names table '" + name + "', which this side has not registered (known: " + SYNCED.keySet() + ")");
                    return new Sync(name, table.wire.decode(buf));
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void handle(Sync sync, IPayloadContext context) {
            context.enqueueWork(() -> {
                DataTable table = SYNCED.get(sync.table());
                if (table.projecting) {
                    table.projected = List.copyOf((List) sync.rows());
                    return;
                }
                table.client = List.copyOf((List) sync.rows());
                if (table.mirrored()) {
                    table.server = table.client;
                    table.loaded(table.server);
                }
            });
        }
    }
}
