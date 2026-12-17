// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.DataTable;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The one pool of gun blueprints, from
 * {@code data/<namespace>/gun_blueprint_pool/*.json}: each file is one {@link GearBuild}, the
 * same thing a held blueprint carries. A chest draws from all of it ({@link Loot}); a skeleton draws
 * from the entries that {@link #early} passes, so the line between them is a read of the design and
 * never a list of ids. An entry that is not a gun the Engineering Table can assemble is logged and dropped.
 */
public final class GunBlueprintPool extends DataTable<GunBlueprintPool.Entry> {

    public static final String DIRECTORY = "gun_blueprint_pool";

    /**
     * One pool entry. {@code early} is whether a skeleton may carry it; {@code round} is the round it is given, worked out on the server when the file
     * loads (a client holds the design and the flag, all a recipe browser needs, and an empty round).
     */
    public record Entry(ResourceLocation id, GearBuild design, boolean early, Optional<Cartridge> round) {
    }

    /** A file as the loader hands it over: its id beside the one {@link GearBuild} it holds. */
    private record File(ResourceLocation id, GearBuild design) {
        static final Codec<File> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(File::id),
                GearBuild.CODEC.fieldOf("design").forGetter(File::design)).apply(i, File::new));
    }

    /** A build that is not a gun the Engineering Table assembles is dropped (the error is logged by the table). */
    private static final Codec<Entry> ROW = File.CODEC.flatXmap(GunBlueprintPool::entry, e -> DataResult.error(() -> "tables are not written back"));

    /** What crosses the wire: the id, the design and the early flag. */
    private static final Codec<Entry> WIRE = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Entry::id),
            GearBuild.CODEC.fieldOf("design").forGetter(Entry::design),
            Codec.BOOL.fieldOf("early").forGetter(Entry::early)).apply(i, (id, design, early) -> new Entry(id, design, early, Optional.empty())));

    private static final GunBlueprintPool INSTANCE = new GunBlueprintPool();

    private GunBlueprintPool() {
        super(DIRECTORY, ROW, WIRE, "gun blueprints");
    }

    public static GunBlueprintPool get() {
        return INSTANCE;
    }

    private static DataResult<Entry> entry(File file) {
        var types = io.github.soundgoodizerfan.feedback.modular.schema.GearData.known();
        var materials = MaterialTable.get().materials();
        GearBuild design = file.design();
        Optional<GunSpec> spec = GunSpec.of(design, types.types().get(design.type()), materials);
        if (spec.isEmpty() || ToolDesigns.make(design, types, materials).isEmpty())
            return DataResult.error(() -> "not a gun the Engineering Table assembles");
        Optional<Cartridge> round = early(spec.get(), materials);
        return DataResult.success(new Entry(file.id(), design, round.isPresent(), round));
    }

    /** A file is one build; the loader gives it its id. */
    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        JsonObject wrapped = new JsonObject();
        wrapped.addProperty("id", id.toString());
        wrapped.add("design", file);
        return wrapped;
    }

    /**
     * The round a skeleton may carry for {@code spec}, if it is an early gun: single-shot, or worked by a
     * lever or a bolt, and its figures with the nominal black-powder round (the bore's own) peak no higher
     * than black powder's pressure. Read from the design and the material table.
     */
    public static Optional<Cartridge> early(GunSpec spec, Map<ResourceLocation, Material> materials) {
        GunLayout.Action action = spec.layout().action();
        boolean manual = action == GunLayout.Action.BOLT || action == GunLayout.Action.LEVER;
        if (!manual && spec.internalCapacity().orElse(0) != 1)
            return Optional.empty();
        Material powder = materials.get(Feedback.id("gunpowder"));
        if (powder == null || powder.propellant().isEmpty())
            return Optional.empty();
        float ceiling = powder.propellant().get().peakPressure().value();
        Cartridge round = Cartridge.reference(spec.boreMm());
        return spec.bake(materials, round)
                .filter(f -> f.peakPressure().value() <= ceiling * 1.001f)
                .map(f -> round);
    }

    /** The design of the pool entry called {@code id}, if there is one. */
    public Optional<GearBuild> design(ResourceLocation id) {
        return entries().stream().filter(e -> e.id().equals(id)).map(Entry::design).findFirst();
    }

    /** A random blueprint from the whole pool, or empty if the pool is. */
    public Optional<ItemStack> draw(RandomSource random) {
        return entries().isEmpty() ? Optional.empty() : Optional.of(blueprint(entries().get(random.nextInt(entries().size())).design()));
    }

    /** A random entry a skeleton may carry, or empty if none is. */
    public Optional<Entry> drawEarly(RandomSource random) {
        List<Entry> early = entries().stream().filter(Entry::early).toList();
        return early.isEmpty() ? Optional.empty() : Optional.of(early.get(random.nextInt(early.size())));
    }

    /** The early entries' ids, for a command to suggest. */
    public List<ResourceLocation> earlyIds() {
        return entries().stream().filter(e -> e.early()).map(Entry::id).toList();
    }

    /** The early entry called {@code id}, if there is one. */
    public Optional<Entry> early(ResourceLocation id) {
        return entries().stream().filter(e -> e.early() && e.id().equals(id)).findFirst();
    }

    public static ItemStack blueprint(GearBuild design) {
        ItemStack stack = new ItemStack(FModular.BLUEPRINT.get());
        stack.set(FModular.BUILD.get(), design);
        return stack;
    }

    /** Adds one blueprint from the pool to a chest's loot; the chest tables and the chance are the modifier's conditions. */
    public static class Loot extends LootModifier {

        public static final MapCodec<Loot> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, Loot::new));

        public Loot(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            INSTANCE.draw(context.getRandom()).ifPresent(loot::add);
            return loot;
        }

        @Override
        public MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}
