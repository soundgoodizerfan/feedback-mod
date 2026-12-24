// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.command;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Twist;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.Option;
import io.github.soundgoodizerfan.feedback.modular.bench.Station;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.process.FormShape;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * {@code /feedback give part <part> <material> [key=value ...]}: any part a bench can shape, with everything a part can carry set by name.
 * It goes through {@link PartBenchShaping} at {@link Station#CREATIVE}, so a material the part cannot be made of is refused here as there.
 *
 * <pre>
 * variant=&lt;shape&gt;  form=&lt;stock form&gt;  work=&lt;ratio&gt;  flaw=&lt;0..3&gt;  dye=#RRGGBB  count=&lt;n&gt;  attune.&lt;effect&gt;=&lt;level&gt;
 * &lt;axis&gt;=&lt;number&gt;          a measurement of the part (length, bore)
 * &lt;slot&gt;=&lt;material&gt;        a material after the main one (edge, jacket)
 * </pre>
 * An axis and a slot may share a name ({@code cell_anode}'s {@code anode}): a number is the axis, anything else the slot.
 */
final class PartCommand {

    private static final String ATTUNE = "attune.", TWIST = "twist.";
    private static final List<String> TWISTS = Twist.ALL.stream().map(Twist::id).toList();
    private static final int MAX_COUNT = 64;

    private PartCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("part").then(Commands.argument("part", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(shapes(c).keySet(), b))
                .then(Commands.argument("material", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                materials(shapes(c).getOrDefault(StringArgumentType.getString(c, "part"), List.of())), b))
                        .executes(c -> give(c, ""))
                        .then(Commands.argument("options", StringArgumentType.greedyString())
                                .suggests(PartCommand::suggest)
                                .executes(c -> give(c, StringArgumentType.getString(c, "options"))))));
    }

    /** Every part made as a part item, by its id's path, with its shapes: the standard one first. */
    private static Map<String, List<Option>> shapes(CommandContext<CommandSourceStack> c) {
        Map<String, List<Option>> out = new LinkedHashMap<>();
        for (Option o : PartBenchShaping.options(GearData.on(c.getSource().getLevel()).types()))
            if (BuiltInRegistries.ITEM.get(o.item()) instanceof ModularPartItem)
                out.computeIfAbsent(o.partId().getPath(), k -> new ArrayList<>()).add(o);
        return out;
    }

    /** The materials some shape of the part can be made of. */
    private static List<ResourceLocation> materials(List<Option> shapes) {
        return MaterialTable.get().materials().entrySet().stream()
                .filter(e -> shapes.stream().anyMatch(o -> main(o, e.getKey(), "").isPresent())).map(Map.Entry::getKey).toList();
    }

    /** The stock of {@code id} that makes {@code o}, in {@code form} (empty: the first form the part takes that the material has). */
    private static Optional<Material.Located> main(Option o, ResourceLocation id, String form) {
        return stock(o.main(), id, form).filter(l -> PartBenchShaping.takes(Station.CREATIVE, o, l));
    }

    private static Optional<Material.Located> stock(GearPart.Material slot, ResourceLocation id, String form) {
        Material m = MaterialTable.get().materials().get(id);
        if (m == null)
            return Optional.empty();
        return forms(slot, id, m).stream().filter(f -> form.isEmpty() || f.equals(form)).findFirst()
                .map(f -> new Material.Located(id, m, f)).filter(l -> PartBenchShaping.accepts(slot, l));
    }

    /** The forms of {@code m} that {@code slot} is cut from, in the order the slot lists them. */
    private static List<String> forms(GearPart.Material slot, ResourceLocation id, Material m) {
        List<String> out = new ArrayList<>();
        for (String take : slot.takes())
            if (!take.startsWith("@") && !take.equals("*")) {
                if (m.item(id, take).isPresent() && !out.contains(take))
                    out.add(take);
            } else {
                java.util.Set<String> all = new java.util.TreeSet<>(m.forms().keySet());
                all.addAll(m.generated(FormItems.types()));
                for (String f : all)
                    if (FormShape.fits(take, f) && !out.contains(f) && m.item(id, f).isPresent())
                        out.add(f);
            }
        return out;
    }

    /** The measurements {@code o} has when made of {@code main}. */
    private static Map<String, GearAxis> axes(Option o, ResourceLocation main) {
        var fill = new GearBuild.Fill(o.partId(), o.variant().name(), Map.of(o.part().materials().keySet().iterator().next(), main), "", 1, Map.of(), 1f, 0);
        return GearBake.axes(o.part(), GearBake.variant(o.part(), o.variant().name()), fill);
    }

    // --- giving ---

    private static int give(CommandContext<CommandSourceStack> c, String options) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        List<Option> shapes = shapes(c).get(StringArgumentType.getString(c, "part"));
        if (shapes == null)
            throw FCommands.error("part.unknown", StringArgumentType.getString(c, "part"));
        ResourceLocation id = material(ResourceLocationArgument.getId(c, "material").toString());

        Map<String, String> set = new LinkedHashMap<>();
        for (String token : options.trim().split("\\s+")) {
            if (token.isEmpty())
                continue;
            int eq = token.indexOf('=');
            if (eq <= 0 || eq == token.length() - 1)
                throw FCommands.error("part.not_pair", token);
            set.merge(token.substring(0, eq), token.substring(eq + 1), (a, b) -> a + "\n" + b); // a name given twice is an axis and a slot
        }

        String variant = set.remove("variant");
        Option o = variant == null ? shapes.stream().filter(s -> main(s, id, "").isPresent()).findFirst().orElse(shapes.get(0))
                : shapes.stream().filter(s -> s.variant().name().equals(variant)).findFirst().orElse(null);
        if (o == null)
            throw FCommands.error("part.no_variant", variant, names(shapes));
        String form = set.containsKey("form") ? set.remove("form") : "";
        Material.Located main = main(o, id, form).orElseThrow(() -> FCommands.error("part.wrong_material", id.toString(), String.join(", ", o.stock()),
                String.join(", ", o.main().needs())));

        float work = set.containsKey("work") ? number("work", set.remove("work"), ForgeRhythm.MIN_WORK, ForgeRhythm.MAX_WORK) : 1f;
        int flaw = set.containsKey("flaw") ? whole("flaw", set.remove("flaw"), 0, ForgeRhythm.MAX_FLAW) : 0;
        int count = set.containsKey("count") ? whole("count", set.remove("count"), 1, MAX_COUNT) : 1;
        int dye = set.containsKey("dye") ? colour(set.remove("dye")) : GearBuild.UNDYED;

        Map<String, GearAxis> axes = axes(o, id);
        Map<String, Float> measured = new HashMap<>(), attuned = new HashMap<>();
        Map<String, ResourceLocation> slots = new HashMap<>();
        List<String> choices = o.choices().stream().map(Map.Entry::getKey).toList();
        for (var e : set.entrySet())
            for (String value : e.getValue().split("\n")) {
                String key = e.getKey();
                if (key.startsWith(ATTUNE)) {
                    var effect = effect(key.substring(ATTUNE.length()));
                    int level = whole(key, value, -ModularTuning.riteCeiling(), ModularTuning.riteCeiling());
                    if (level == 0 || !effect.writes(level < 0))
                        throw FCommands.error("part.no_side", key, value);
                    attuned.put(effect.key(), (float) level);
                } else if (key.startsWith(TWIST)) {
                    var effect = effect(key.substring(TWIST.length()));
                    if (!TWISTS.contains(value))
                        throw FCommands.error("part.unknown_key", value, String.join(", ", TWISTS));
                    var twists = Twist.valueOf(value.toUpperCase(java.util.Locale.ROOT)).toggle(Twist.of(attuned, effect.key()));
                    attuned = Twist.write(twists, attuned, effect.key());
                } else if (axes.containsKey(key) && (isNumber(value) || !choices.contains(key)))
                    measured.put(key, number(key, value, axes.get(key).min(), axes.get(key).max()));
                else if (choices.contains(key))
                    slots.put(key, material(value));
                else
                    throw FCommands.error("part.unknown_key", key, String.join(", ", keys(o, axes)));
            }

        List<PartBenchShaping.Stock.Extra> more = new ArrayList<>();
        for (int i = 0; i < o.choices().size(); i++) {
            String name = o.choices().get(i).getKey();
            GearPart.Material slot = o.choices().get(i).getValue();
            ResourceLocation wanted = slots.get(name);
            if (wanted == null && slot.optional())
                continue; // cut from the main material
            Material.Located l = (wanted != null ? stock(slot, wanted, "") : ordinary(slot))
                    .orElseThrow(() -> FCommands.error("part.wrong_slot", name, wanted == null ? "-" : wanted.toString(),
                            String.join(", ", slot.takes()), String.join(", ", slot.needs())));
            more.add(new PartBenchShaping.Stock.Extra(name, i, l, 0, 0f, 0));
        }

        var stock = new PartBenchShaping.Stock(main, o.cells(), o.stockMb(1f), 0f, 0, more, 1f);
        ItemStack part = PartBenchShaping.part(o, stock, flaw, work, measured, c.getSource().getLevel())
                .orElseThrow(() -> FCommands.error("part.unknown", o.partId().toString()));
        part.set(FModular.FILL.get(), part.get(FModular.FILL.get()).withDye(dye).withAttuned(attuned));
        // As the bench hands it over: a chestplate's plate is already the chestplate.
        ItemStack out = PartBenchShaping.finished(o, stock, part, MaterialTable.get().materials(), c.getSource().getLevel());
        for (int left = count; left > 0; left -= out.getMaxStackSize())
            GunAmmo.give(player, out.copyWithCount(Math.min(left, out.getMaxStackSize())));
        return FCommands.say(c, "part", count, out.getHoverName());
    }

    /** What an unnamed slot that must be filled is made of: its ordinary material, else the first that fits. */
    private static Optional<Material.Located> ordinary(GearPart.Material slot) {
        Optional<Material.Located> usual = slot.defaultMaterial().isEmpty() ? Optional.empty() : stock(slot, ResourceLocation.parse(slot.defaultMaterial()), "");
        return usual.isPresent() ? usual
                : MaterialTable.get().materials().keySet().stream().sorted().map(id -> stock(slot, id, "")).flatMap(Optional::stream).findFirst();
    }

    private static ResourceLocation material(String value) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocation.tryParse(value.contains(":") ? value : Feedback.MOD_ID + ":" + value);
        if (id == null || !MaterialTable.get().materials().containsKey(id))
            throw FCommands.error("part.no_such_material", value);
        return id;
    }

    private static Attunements.Effect effect(String name) throws CommandSyntaxException {
        return Attunements.get().effects().values().stream().filter(e -> e.id().getPath().equals(name)).findFirst()
                .orElseThrow(() -> FCommands.error("no_such", name));
    }

    private static boolean isNumber(String value) {
        try {
            return Float.isFinite(Float.parseFloat(value));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static float number(String key, String value, float min, float max) throws CommandSyntaxException {
        if (!isNumber(value) || Float.parseFloat(value) < min || Float.parseFloat(value) > max)
            throw FCommands.error("part.out_of_range", key, value, min, max);
        return Float.parseFloat(value);
    }

    private static int whole(String key, String value, int min, int max) throws CommandSyntaxException {
        float f = number(key, value, min, max);
        if (f != (int) f)
            throw FCommands.error("part.out_of_range", key, value, min, max);
        return (int) f;
    }

    private static int colour(String value) throws CommandSyntaxException {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (!hex.matches("[0-9a-fA-F]{6}"))
            throw FCommands.error("part.no_colour", value);
        return Integer.parseInt(hex, 16);
    }

    private static String names(List<Option> shapes) {
        return String.join(", ", shapes.stream().map(s -> s.variant().name()).filter(n -> !n.isEmpty()).toList());
    }

    private static List<String> keys(Option o, Map<String, GearAxis> axes) {
        List<String> out = new ArrayList<>(List.of("variant", "form", "work", "flaw", "dye", "count", ATTUNE + "<effect>", TWIST + "<effect>"));
        out.addAll(axes.keySet());
        o.choices().forEach(e -> out.add(e.getKey()));
        return out;
    }

    // --- suggesting ---

    /** Completes the last word of the options: a name not yet set, or the values of the name being typed. */
    private static CompletableFuture<Suggestions> suggest(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
        List<Option> shapes = shapes(c).get(StringArgumentType.getString(c, "part"));
        ResourceLocation id = ResourceLocationArgument.getId(c, "material");
        if (shapes == null || !MaterialTable.get().materials().containsKey(id))
            return Suggestions.empty();
        String typed = b.getRemaining();
        int at = typed.lastIndexOf(' ') + 1;
        SuggestionsBuilder word = b.createOffset(b.getStart() + at);
        String token = typed.substring(at);
        List<String> before = List.of(typed.substring(0, at).trim().split("\\s+"));
        Option o = before.stream().filter(t -> t.startsWith("variant=")).map(t -> t.substring("variant=".length()))
                .flatMap(v -> shapes.stream().filter(s -> s.variant().name().equals(v))).findFirst()
                .orElseGet(() -> shapes.stream().filter(s -> main(s, id, "").isPresent()).findFirst().orElse(shapes.get(0)));
        Map<String, GearAxis> axes = axes(o, id);

        int eq = token.indexOf('=');
        List<String> offers = new ArrayList<>();
        if (eq < 0) {
            offers.addAll(List.of("form=", "work=", "flaw=", "dye=", "count="));
            if (shapes.size() > 1)
                offers.add("variant=");
            axes.keySet().forEach(a -> offers.add(a + "="));
            o.choices().forEach(e -> offers.add(e.getKey() + "="));
            Attunements.get().effects().values().forEach(e -> {
                offers.add(ATTUNE + e.id().getPath() + "=");
                offers.add(TWIST + e.id().getPath() + "=");
            });
            offers.removeIf(k -> before.stream().anyMatch(t -> t.startsWith(k)));
        } else {
            String key = token.substring(0, eq);
            for (String value : values(shapes, o, axes, id, key))
                offers.add(key + "=" + value);
        }
        String start = token.toLowerCase(java.util.Locale.ROOT);
        for (String offer : offers)
            if (offer.startsWith(start) || eq >= 0 && offer.substring(eq + 1).contains(":" + start.substring(eq + 1)))
                word.suggest(offer);
        return word.buildFuture();
    }

    private static List<String> values(List<Option> shapes, Option o, Map<String, GearAxis> axes, ResourceLocation id, String key) {
        List<String> out = new ArrayList<>();
        switch (key) {
            case "variant" -> shapes.stream().filter(s -> main(s, id, "").isPresent()).forEach(s -> out.add(s.variant().name()));
            case "form" -> out.addAll(forms(o.main(), id, MaterialTable.get().materials().get(id)));
            case "work" -> out.addAll(List.of(String.valueOf(ForgeRhythm.MIN_WORK), "1.0", String.valueOf(ForgeRhythm.MAX_WORK)));
            case "flaw" -> out.addAll(List.of("0", "1", "2", String.valueOf(ForgeRhythm.MAX_FLAW)));
            case "dye" -> out.addAll(List.of("#ff0000", "#00ff00", "#0000ff"));
            case "count" -> out.addAll(List.of("1", "16", "64"));
            default -> {
                if (key.startsWith(ATTUNE))
                    for (int level = 1; level <= ModularTuning.riteCeiling(); level++)
                        out.addAll(List.of(String.valueOf(level), String.valueOf(-level)));
                if (key.startsWith(TWIST))
                    out.addAll(TWISTS);
                GearAxis axis = axes.get(key);
                if (axis != null)
                    for (float v : new float[] {axis.min(), axis.clamp(axis.def()), axis.max()})
                        out.add(String.valueOf(v));
                o.choices().stream().filter(e -> e.getKey().equals(key)).findFirst().ifPresent(e -> MaterialTable.get().materials().keySet().stream()
                        .filter(m -> stock(e.getValue(), m, "").isPresent()).map(ResourceLocation::toString).sorted().forEach(out::add));
            }
        }
        return out.stream().distinct().toList();
    }
}
