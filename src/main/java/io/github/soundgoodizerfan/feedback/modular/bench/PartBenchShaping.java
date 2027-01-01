// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.item.FormItem;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.WorkLedger;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRework;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.process.FormShape;

/**
 * Making a part at a part bench (the smithing table, woodworking table or stonecutter): the shapes it can make, and what stock makes each. This is what
 * {@code ModularPartRecipe} was, as plain functions of a list of stacks rather than a crafting grid
 * -- the rules are the same ones.
 *
 * <ul>
 *   <li><b>Every shape of every type is on the list</b>: a shaped role's standard shape, each
 *       variant of a part a socket of the table's types wants, laid or forged
 *       ({@link Option#forged}). The list is the player's choice; nothing infers it,
 *       because one stock makes any of several shapes.</li>
 *   <li><b>Stock is volume, and divides.</b> A cell is an ingot (144 mB, {@link ModularTuning#CELL_MB}); the pile
 *       must hold at least the shape's cells in volume, all of one material and one form the shape
 *       takes. The shape spends only what it needs and {@link #change} returns the rest as smaller items
 *       (a stone block, nine ingots' worth, gives a part and the ingots left over). A forged variant costs
 *       the standard shape's cells. A part is never made from a part.</li>
 *   <li><b>The hot-working window holds.</b> A material with a window must be inside it, judged on
 *       the coldest piece, and the part comes out at that heat -- hot wherever it goes (philosophy 9).
 *       Heat is whatever the stock items carry ({@link ItemHeat}); a Hearth beside the table
 *       reheats them in the cells ({@code machine.hearth.HearthBlockEntity}).</li>
 *   <li><b>A forged variant plays its rhythm</b> ({@link ForgeRhythm}) in the table's screen; the
 *       flaws it earns are on the part. Any other comes out as soon as the stock is in.</li>
 * </ul>
 */
public final class PartBenchShaping {

    private PartBenchShaping() {
    }

    /**
     * One entry in the shape list: a shape of a part of some type.
     *
     * @param type   a type that uses the part.
     * @param partId the part's id.
     * @param part   the part.
     * @param variant the shape, one of the part's variants.
     */
    public record Option(ResourceLocation type, ResourceLocation partId, GearPart part, GearPart.Variant variant) {

        /** The part item this makes: the part's {@code item}, in the mod's namespace when none is named. */
        public ResourceLocation item() {
            return part.item().contains(":") ? ResourceLocation.parse(part.item()) : io.github.soundgoodizerfan.feedback.Feedback.id(part.item());
        }

        /** The main slot of the part: the first named material. */
        public GearPart.Material main() {
            return part.materials().values().iterator().next();
        }

        /** The stock forms this shape is made from: the main slot's {@code takes}. */
        public List<String> stock() {
            return main().takes();
        }

        /** Whether {@code material} has every trait the part's main slot asks for. */
        public boolean admits(Material material) {
            return MaterialNeeds.hasAll(material, main().needs())
                    && (main().anyNeeds().isEmpty() || main().anyNeeds().stream().anyMatch(n -> MaterialNeeds.hasAll(material, List.of(n))));
        }

        /** The notes this variant is forged to, or empty for a shape made as soon as the stock is in. */
        public String rhythm() {
            var r = GearBake.carry(variant.carry());
            return r.has("rhythm") && r.get("rhythm").isJsonPrimitive() ? r.get("rhythm").getAsString() : "";
        }

        /** Whether it is played on the anvil rather than made as soon as the stock is in. */
        public boolean forged() {
            return variant.cells() <= 0f && GearBake.carry(variant.carry()).has("rhythm");
        }

        /** Its size in cells of stock at default axes: its own if it states one, else the part's. */
        public float size() {
            return variant.cells() > 0f ? variant.cells() : part.cells();
        }

        /** Whole cells of stock it takes at default axes, rounded up: what a part item records and a tooltip counts. */
        public int cells() {
            return (int) Math.ceil(size());
        }

        /** Millibuckets of stock it takes when its axes scale its volume by {@code scale}, up to the next nugget (the smallest stock there is). */
        public int stockMb(float scale) {
            int nuggets = (int) Math.ceil(size() * scale * ModularTuning.CELL_MB / ModularTuning.NUGGET_MB - 1e-3f);
            return Math.max(1, nuggets) * ModularTuning.NUGGET_MB;
        }

        /** The slots of the part's materials after the main one that the builder picks (not fixed, not the first), in order. */
        public List<Map.Entry<String, GearPart.Material>> choices() {
            List<Map.Entry<String, GearPart.Material>> out = new ArrayList<>();
            boolean first = true;
            for (Map.Entry<String, GearPart.Material> e : part.materials().entrySet()) {
                if (!first && e.getValue().fixed().isEmpty() && (e.getValue().variants().isEmpty() || e.getValue().variants().contains(variant.name())))
                    out.add(e);
                first = false;
            }
            return out;
        }

        /** The share of the part's stock that slot {@code name} takes. */
        public float shareOf(String name) {
            float total = 0f;
            for (GearPart.Material m : part.materials().values())
                total += m.share();
            GearPart.Material m = part.materials().get(name);
            return total <= 0f || m == null ? 0f : m.share() / total;
        }

        /** The name the list shows: the part, and the shape if it is not the standard one. */
        public Component label() {
            ResourceLocation item = item();
            Component name = Component.translatable("item." + item.getNamespace() + "." + item.getPath());
            return variant.name().isEmpty() || variant.equals(part.variants().isEmpty() ? null : part.variants().get(0))
                    ? name : Component.translatable("modular.feedback.variant." + variant.name());
        }
    }

    /** Every shape the types can make, in type order, each part once: the standard, then the laid and forged variants. */
    public static List<Option> options(GearData data) {
        return options(data.types());
    }

    // The scan is types x sockets x parts; the JEI plugin's template tools ask for it per socket, which took minutes on a server join.
    private static Map<ResourceLocation, GearType> optionsFor;
    private static GearData optionsData;
    private static int optionsGeneration = -1;
    private static List<Option> optionsKept = List.of();

    public static synchronized List<Option> options(Map<ResourceLocation, GearType> types) {
        GearData data = GearData.known();
        if (optionsFor != types || optionsData != data || optionsGeneration != GearData.generation()) {
            optionsKept = List.copyOf(scan(types, data));
            optionsFor = types;
            optionsData = data;
            optionsGeneration = GearData.generation();
        }
        return optionsKept;
    }

    private static List<Option> scan(Map<ResourceLocation, GearType> types, GearData data) {
        List<Option> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map.Entry<ResourceLocation, GearType> e : types.entrySet())
            for (GearType.Socket socket : e.getValue().sockets().values())
                for (Map.Entry<ResourceLocation, GearPart> p : data.parts().entrySet()) {
                    if (p.getValue().item().isEmpty() || p.getValue().materials().isEmpty() || !socket.wants().answeredBy(p.getValue()))
                        continue;
                    // a part with no variants is made one way: the plain shape, named ""
                    List<GearPart.Variant> variants = p.getValue().variants().isEmpty()
                            ? List.of(new GearPart.Variant("", 0f, List.of(), List.of(), "", Map.of(), Optional.empty(), List.of())) : p.getValue().variants();
                    for (GearPart.Variant v : variants)
                        if (seen.add(p.getKey() + "/" + v.name()))
                            out.add(new Option(e.getKey(), p.getKey(), p.getValue(), v));
                }
        return out;
    }

    /** Whether a shape is laid food (a dough, noodles, pastry), which the Prep Table makes; a dish's bowl, plate or skewer is a part like any other. */
    public static boolean foodShape(Option option) {
        return GearData.known().dishes().containsKey(option.type()) && !(BuiltInRegistries.ITEM.get(option.item()) instanceof ModularPartItem);
    }

    /** The key a shape goes by in {@link #drawable}: its part and variant. */
    public static String key(Option option) {
        return option.partId() + "/" + option.variant().name();
    }

    /**
     * The shapes {@code mask} (the treatise volumes held, {@link io.github.soundgoodizerfan.feedback.modular.treatise.Treatises#mask})
     * lets a player make: every shape of every type they may draw, so a plate a gun also uses stays on the list while the gun's own
     * parts wait for its treatise.
     */
    public static Set<String> drawable(Map<ResourceLocation, GearType> types, int mask) {
        Set<String> out = new HashSet<>();
        for (Option o : options(types))
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Treatises.draws(mask, types.get(o.type())))
                out.add(key(o));
        return out;
    }

    /** The words a search matches against: the label, the part, the type, the variant and the base shape, lower case. */
    public static String words(Option option) {
        return (option.label().getString() + ' ' + option.item().getPath() + ' ' + option.type().getPath() + ' '
                + option.variant().name()).replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Whether stock of {@code what}, in any amount, could make {@code option} at {@code station}: the bench works that
     * kind of stuff, the form is one the shape takes, and the material has the traits it asks for. What the bench's list
     * shows once a material is in the cells.
     */
    public static boolean takes(Station station, Option option, Material.Located what) {
        return (!option.forged() || station.forges()) && station.accepts(what.material())
                && FormShape.fitsAny(option.stock(), what.form())
                && option.admits(what.material())
                && (option.main().kinds().isEmpty() || what.material().kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT)).filter(option.main().kinds()::contains).isPresent())
                && holdsExperience(option, what)
                && (!(BuiltInRegistries.ITEM.get(option.item()) instanceof FormItem f) || what.material().item(what.id(), f.form()).isPresent());
    }

    /** A vial body of a material that holds no experience bakes into nothing, so the bench does not offer it. */
    private static boolean holdsExperience(Option option, Material.Located what) {
        GearData data = GearData.known();
        GearType type = data.types().get(option.type());
        if (type == null)
            return true;
        String b = type.behaviour();
        if (b.equals("cell"))
            return ModularBake.isElectrode(what.material());
        if (b.equals("vessel"))
            return what.material().xpStore().isPresent();
        if (!java.util.Set.of("belt", "machine", "engine", "gearbox", "pressure", "block", "propeller", "tube", "element").contains(b))
            return true;
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            if (e.getValue().wants().answeredBy(option.part()) && !ModularBake.suits(type, e.getKey(), what.material()))
                return false;
        }
        return true;
    }

    /**
     * What a valid pile of stock is: the stuff, how many pieces, and the coldest piece's heat. {@code what} is the part's main slot;
     * {@code more} are the other slots filled from stock of their own (a lens, an edge), each spending its own pile.
     */
    public record Stock(Material.Located what, int cells, int spent, float coldest, int mb, List<Extra> more, float work) {

        public Stock(Material.Located what, int cells, int spent, float coldest, int mb) {
            this(what, cells, spent, coldest, mb, List.of(), 1f);
        }

        public Stock(Material.Located what, int cells, int spent, float coldest, int mb, float work) {
            this(what, cells, spent, coldest, mb, List.of(), work);
        }

        /** One extra slot's pile: the slot's name and its stock slot beside the centre (0 for the first), its stuff, what the shape spends of it and its coldest piece's heat. */
        public record Extra(String slot, int index, Material.Located what, int spent, float coldest, int mb) {
            public int left() {
                return mb - spent;
            }
        }

        /** Millibuckets of the pile the shape leaves. */
        public int left() {
            return mb - spent();
        }
    }

    /**
     * Whether {@code contents} is exactly the stock {@code option} takes. Empty cells are ignored.
     * A piece that is already a part, an unknown item, a second material or form, the wrong number,
     * or a material outside its hot-working window all refuse.
     */
    public static Optional<Stock> check(Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level) {
        return check(Station.TOOL, option, contents, materials, level);
    }

    /** As {@link #check(Option, List, Map, Level)}, at a bench that takes only the stock it works ({@link Station}). */
    public static Optional<Stock> check(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level) {
        return check(station, option, contents, materials, level, false, 1f);
    }

    /** As above, for a part aimed at axes that scale its volume by {@code scale} . */
    public static Optional<Stock> check(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level,
                                        float scale) {
        return check(station, option, contents, materials, level, false, scale);
    }

    /** The socket of {@code option}'s type made for the part this option makes, if it has one. */
    public static Optional<String> socketOf(Option option) {
        GearType type = GearData.known().any(option.type());
        if (type == null)
            return Optional.empty();
        return type.sockets().entrySet().stream().filter(e -> e.getValue().wants().names(option.part())).map(Map.Entry::getKey).findFirst();
    }

    /** The axes the bench lets the player aim for {@code option}'s part, in the order the menu indexes them; empty for a part that declares none. */
    public static List<Map.Entry<String, GearAxis>> aimable(Option option) {
        List<Map.Entry<String, GearAxis>> out = new ArrayList<>();
        for (Map.Entry<String, GearAxis> a : option.part().axes().entrySet())
            if (a.getValue().applies(option.variant().name()))
                out.add(a);
        return out;
    }

    /**
     * The spread of an as-built axis around its aim, as a share of the axis's range: a laid part's flat
     * {@link ModularTuning#AXIS_ERROR_LAID}; a forged one's from {@link ModularTuning#AXIS_ERROR_GOOD} at a work ratio of 1
     * to {@link ModularTuning#AXIS_ERROR_POOR} as the ratio strays {@link ModularTuning#AXIS_ERROR_RATIO_SPAN}, and each flaw adds more.
     */
    public static float spread(Option option, float workRatio, int flaw) {
        if (!option.forged())
            return ModularTuning.AXIS_ERROR_LAID;
        float off = Math.min(1f, Math.abs(workRatio - 1f) / ModularTuning.AXIS_ERROR_RATIO_SPAN);
        return ModularTuning.AXIS_ERROR_GOOD + (ModularTuning.AXIS_ERROR_POOR - ModularTuning.AXIS_ERROR_GOOD) * off
                + flaw * ModularTuning.AXIS_ERROR_PER_FLAW;
    }

    /**
     * What the part is built to: each axis the role declares, its aim (default if unaimed) plus symmetric noise of
     * {@code spread} of the range, never exactly zero, clamped to the axis. Axes the role does not declare are dropped.
     */
    public static Map<String, Float> asBuilt(Option option, Map<String, Float> aim, float spread, net.minecraft.util.RandomSource random) {
        return asBuilt(option, aim, spread, -1, random);
    }

    /**
     * As above, with the piece laid along axis {@code along} ({@link #aimable} order, or negative for none): that axis takes
     * {@link ModularTuning#ALONG_SPREAD} of the spread, every other {@link ModularTuning#ACROSS_SPREAD} of it.
     */
    public static Map<String, Float> asBuilt(Option option, Map<String, Float> aim, float spread, int along, net.minecraft.util.RandomSource random) {
        Map<String, Float> out = new java.util.HashMap<>();
        int i = 0;
        for (Map.Entry<String, GearAxis> a : aimable(option)) {
            GearAxis ax = a.getValue();
            float bias = along < 0 ? 1f : i == along ? ModularTuning.ALONG_SPREAD : ModularTuning.ACROSS_SPREAD;
            i++;
            float noise = (random.nextFloat() * 2f - 1f) * spread * bias * (ax.max() - ax.min());
            float floor = ax.grain() * 0.25f;
            if (Math.abs(noise) < floor)
                noise = noise < 0f || (noise == 0f && random.nextBoolean()) ? -floor : floor;
            out.put(a.getKey(), ax.clamp(aim.getOrDefault(a.getKey(), ax.def()) + noise));
        }
        return out;
    }

    /** As above; {@code exact} refuses a pile bigger than the shape (a food shape reshapes the whole pile). */
    private static Optional<Stock> check(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level,
                                         boolean exact, float scale) {
        return check(station, option, contents, List.of(), materials, level, exact, scale);
    }

    /**
     * As above for a part of several slots: {@code extras} are the piles for the slots after the first, in order. A slot left empty is made of
     * the first slot's material, drawn from its pile; a filled one takes its share of the stock from its own pile, of one material and one form
     * the slot accepts ({@link GearPart.Material}), inside its hot-working window.
     */
    public static Optional<Stock> check(Station station, Option option, List<ItemStack> contents, List<ItemStack> extras,
                                        Map<ResourceLocation, Material> materials, Level level, float scale) {
        return check(station, option, contents, extras, materials, level, false, scale);
    }

    private static Optional<Stock> check(Station station, Option option, List<ItemStack> contents, List<ItemStack> extras,
                                         Map<ResourceLocation, Material> materials, Level level, boolean exact, float scale) {
        if (option.forged() && !station.forges())
            return Optional.empty();
        List<Stock.Extra> more = new ArrayList<>();
        int need = option.stockMb(scale);
        int mainNeed = need;
        List<Map.Entry<String, GearPart.Material>> choices = option.choices();
        for (int j = 0; j < choices.size() && j < extras.size(); j++) {
            GearPart.Material slot = choices.get(j).getValue();
            ItemStack s = extras.get(j);
            if (s.isEmpty())
                continue;
            if (s.has(FModular.FILL.get()))
                return Optional.empty();
            Optional<Material.Located> l = Material.find(materials, s);
            int share = Math.max(1, (int) Math.ceil(need * option.shareOf(choices.get(j).getKey()) / ModularTuning.NUGGET_MB - 1e-3f)) * ModularTuning.NUGGET_MB;
            int mb = s.getCount() * (l.isEmpty() ? 0 : FormItems.volume(l.get().form()));
            if (l.isEmpty() || !station.accepts(l.get().material()) || !accepts(slot, l.get()) || mb < share)
                return Optional.empty();
            float heat = ItemHeat.get(s, level).value();
            Material em = l.get().material();
            if (!station.coldWork() && em.minTemperature().value() > 0 && (heat <em.minTemperature().value() || heat > em.maxTemperature().value()))
                return Optional.empty();
            more.add(new Stock.Extra(choices.get(j).getKey(), j, l.get(), share, heat, mb));
            mainNeed -= share;
        }
        if (mainNeed < ModularTuning.NUGGET_MB)
            return Optional.empty();
        Optional<Stock> main = checkMain(station, option, contents, materials, level, exact, mainNeed);
        return main.map(m -> more.isEmpty() ? m : new Stock(m.what(), m.cells(), m.spent(), m.coldest(), m.mb(), more, m.work()));
    }

    /** Whether a slot of a part takes this stuff in this form: a form it is cut from, the traits it needs, the kind it is limited to. */
    public static boolean accepts(GearPart.Material slot, Material.Located l) {
        return FormShape.fitsAny(slot.takes(), l.form()) && MaterialNeeds.hasAll(l.material(), slot.needs())
                && (slot.anyNeeds().isEmpty() || slot.anyNeeds().stream().anyMatch(n -> MaterialNeeds.hasAll(l.material(), List.of(n))))
                && (slot.kinds().isEmpty() || l.material().kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT)).filter(slot.kinds()::contains).isPresent());
    }

    /** The stock form minced raw meat counts as: a shape that packs it (a sausage) takes this and no whole piece. */
    public static final String MINCED = "minced";

    /** What a pile of stock is made of: {@link Material#find}, and raw food minced fine as its material in the form {@link #MINCED}. */
    public static Optional<Material.Located> located(Map<ResourceLocation, Material> materials, ItemStack stack) {
        return FoodCut.levelOf(stack) != FoodCut.MINCED ? Material.find(materials, stack)
                : Material.find(materials, FoodCut.whole(stack)).filter(l -> l.form().equals("raw")).map(l -> new Material.Located(l.id(), l.material(), MINCED));
    }

    /** Millibuckets in {@code count} of {@code stack}, stock in {@code form}: a slice or a pinch of mince is its share of the whole. */
    public static int mb(ItemStack stack, int count, String form) {
        FoodCut cut = FoodCut.of(stack);
        return count * FormItems.volume(form) / (cut == null ? 1 : cut.pieces());
    }

    /** How many of {@code stack}, stock in {@code form}, make up {@code mb} millibuckets. */
    public static int items(ItemStack stack, int mb, String form) {
        FoodCut cut = FoodCut.of(stack);
        int volume = FormItems.volume(form);
        return (mb * (cut == null ? 1 : cut.pieces()) + volume - 1) / volume;
    }

    private static Optional<Stock> checkMain(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level,
                                             boolean exact, int need) {
        if (option.forged() && !station.forges())
            return Optional.empty();
        Material.Located what = null;
        int mb = 0;
        float coldest = Float.MAX_VALUE, ledger = 0f;
        int pieces = 0;
        for (ItemStack s : contents) {
            if (s.isEmpty())
                continue;
            ledger += WorkLedger.of(s) * s.getCount();
            pieces += s.getCount();
            if (s.has(FModular.FILL.get()))
                return Optional.empty();
            Optional<Material.Located> l = located(materials, s);
            if (l.isEmpty() || (what != null && (!what.id().equals(l.get().id()) || !what.form().equals(l.get().form()))))
                return Optional.empty();
            what = l.get();
            mb += mb(s, s.getCount(), l.get().form());
            coldest = Math.min(coldest, ItemHeat.get(s, level).value());
        }
        if (what == null || !takes(station, option, what) || (exact ? mb != need : mb < need))
            return Optional.empty();
        Material m = what.material();
        if (!station.coldWork() && m.minTemperature().value() > 0 && (coldest <m.minTemperature().value() || coldest > m.maxTemperature().value()))
            return Optional.empty();
        return Optional.of(new Stock(what, option.cells(), need, coldest, mb, pieces == 0 ? 1f : ledger / pieces));
    }

    /**
     * Why {@link #check} refuses {@code contents} for {@code option}, as a key under {@code gui.feedback.tool_table.status}: the
     * stock is too cold or too hot for its material, there is too little of it, or it is not the stock the shape takes.
     */
    /** Whether some blow of {@code strikes} lands on {@code material}: the hammer can move the metal, forged shape or not. */
    public static boolean moves(ForgeRhythm.Strikes strikes, Material material) {
        return io.github.soundgoodizerfan.feedback.process.Deformation.landed(strikes.tap(), material.hardness()) > 0
                || io.github.soundgoodizerfan.feedback.process.Deformation.landed(strikes.heavy(), material.hardness()) > 0;
    }

    /** Whether the hammer at a metal bench can shape {@code stock}: a shape made without a rhythm still takes a blow that lands. */
    public static boolean strongEnough(Station station, Option option, Stock stock, ForgeRhythm.Strikes strikes) {
        return !station.smiths() || option.forged() || moves(strikes, stock.what().material());
    }

    public static String refusal(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level, float scale,
                                 ForgeRhythm.Strikes strikes) {
        if (option.forged() && !station.forges())
            return "no_forge";
        Material.Located what = null;
        int mb = 0;
        float coldest = Float.MAX_VALUE, hottest = -Float.MAX_VALUE;
        for (ItemStack s : contents) {
            if (s.isEmpty())
                continue;
            Optional<Material.Located> l = s.has(FModular.FILL.get()) ? Optional.empty() : located(materials, s);
            if (l.isEmpty() || (what != null && (!what.id().equals(l.get().id()) || !what.form().equals(l.get().form()))))
                return "wrong_stock";
            what = l.get();
            mb += mb(s, s.getCount(), l.get().form());
            float heat = ItemHeat.get(s, level).value();
            coldest = Math.min(coldest, heat);
            hottest = Math.max(hottest, heat);
        }
        if (what == null || !takes(station, option, what))
            return "wrong_stock";
        if (mb < option.stockMb(scale))
            return "short";
        Material m = what.material();
        if (!station.coldWork() && m.minTemperature().value() > 0) {
            if (coldest < m.minTemperature().value())
                return "cold";
            if (hottest > m.maxTemperature().value())
                return "hot";
        }
        if (station.smiths() && !moves(strikes, m))
            return "weak";
        return "wrong_stock";
    }

    /** The part {@code stock} makes in {@code option}, with {@code flaw} flaws, at the stock's heat; empty if the part item is gone. */
    public static Optional<ItemStack> part(Option option, Stock stock, int flaw, Level level) {
        return part(option, stock, flaw, 1f, level);
    }

    /**
     * As {@link #part(Option, Stock, int, Level)}, and with the work the forge did against the work it asked
     * ({@link ForgeRhythm.Work#ratio}) kept on the part, which the bake reads as thickness and mass.
     * Exactly 1 leaves nothing on it, so a part made without a forge is the drawing.
     */
    public static Optional<ItemStack> part(Option option, Stock stock, int flaw, float work, Level level) {
        return part(option, stock, flaw, work, Map.of(), level);
    }

    /** As above, with the as-built {@code axes} ({@link #asBuilt}) on the part. */
    public static Optional<ItemStack> part(Option option, Stock stock, int flaw, float workDone, Map<String, Float> axes, Level level) {
        // shortcut: the axes' noise (spread) still reads the forge's ratio alone, not the stock's ledger; widen it if a pressed plate should come out rougher.
        float fromStock = stock.work();
        // a slot of its own kind (a pin's bloom) has no stand-in: no part until its pile is in
        if (option.choices().stream().anyMatch(s -> !s.getValue().optional() && stock.more().stream().noneMatch(e -> e.slot().equals(s.getKey()))))
            return Optional.empty();
        return BuiltInRegistries.ITEM.getOptional(option.item()).map(item -> {
            float work = Math.max(ForgeRhythm.MIN_WORK, Math.min(ForgeRhythm.MAX_WORK, workDone * fromStock));
            ItemStack out = new ItemStack(item);
            Map<String, ResourceLocation> materials = new java.util.LinkedHashMap<>();
            for (String name : option.part().materials().keySet())
                materials.put(name, stock.what().id());
            for (Stock.Extra e : stock.more())
                materials.put(e.slot(), e.what().id());
            Map<String, Float> aimedAxes = axes.isEmpty() ? Map.of() : axes;
            out.set(FModular.FILL.get(), new GearBuild.Fill(option.partId(), option.variant().name(), materials, stock.what().form(), stock.cells(),
                    aimedAxes, work, flaw));
            if (stock.coldest() > 0 && stock.what().material().minTemperature().value() > 0)
                ItemHeat.set(out, new Tu(stock.coldest()), level);
            return out;
        });
    }

    /**
     * A food shape (a dough part, noodles): the stock reshaped, one food per piece, so volume and the food's state
     * (its {@code FoodState}, knead, heat) carry over -- dough rolled thin is the same dough, not a fresh one.
     */
    private static ItemStack food(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level) {
        Stock stock = check(station, option, contents, List.of(), materials, level, true, 1f).orElse(null);
        if (stock == null)
            return ItemStack.EMPTY;
        // shortcut: the first piece's state stands for the pile; pieces of differing age would want the worst kept.
        ItemStack first = contents.stream().filter(s -> !s.isEmpty()).findFirst().orElseThrow();
        if (BuiltInRegistries.ITEM.get(option.item()) instanceof FormItem form)
            return packed(first, stock.what(), form.form(), stock.mb() / FormItems.volume(form.form()), level);
        int count = contents.stream().mapToInt(ItemStack::getCount).sum();
        ItemStack out = first.transmuteCopy(BuiltInRegistries.ITEM.get(option.item()), count);
        // A named shape (loaf, flat, roll) rides the dough as a choice, not as another item: the dish reads it as the fill's variant.
        int at = option.part().variants().indexOf(option.variant());
        if (option.variant().name().isEmpty())
            out.remove(FDataComponents.FOOD_SHAPE.get());
        else
            out.set(FDataComponents.FOOD_SHAPE.get(), option.variant().name());
        // Each laid shape draws its own model: the item's custom_model_data is the variant's place among the part's (the first, the standard, has none).
        if (at > 0)
            out.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(at + 1));
        else
            out.remove(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        return out;
    }

    /** Mince packed into {@code count} of its own material's {@code form} (a sausage): whole food again, as old, as salted and as warm as the mince was. */
    private static ItemStack packed(ItemStack mince, Material.Located what, String form, int count, Level level) {
        Item item = what.material().item(what.id(), form).orElse(null);
        if (item == null || count <= 0)
            return ItemStack.EMPTY;
        ItemStack out = mince.transmuteCopy(item, count);
        out.remove(FDataComponents.FOOD_CUT.get());
        out.remove(DataComponents.FOOD);
        out.remove(DataComponents.ITEM_NAME);
        out.remove(DataComponents.CUSTOM_MODEL_DATA);
        Cooking.find(level, out).ifPresent(entry -> Cooking.apply(out, entry, Cooking.state(out, entry)));
        return out;
    }

    /** The part {@code contents} makes in a shape that is not forged: no flaws, out as soon as the stock is in. */
    public static ItemStack make(Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level) {
        return make(Station.TOOL, option, contents, materials, level);
    }

    public static ItemStack make(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level) {
        return make(station, option, contents, materials, level, 1f, Map.of());
    }

    /** As above, for a part aimed at axes: stock for {@code scale}, the part carrying the as-built {@code axes}. */
    public static ItemStack make(Station station, Option option, List<ItemStack> contents, Map<ResourceLocation, Material> materials, Level level,
                                 float scale, Map<String, Float> axes) {
        return make(station, option, contents, List.of(), materials, level, scale, axes);
    }

    /** As above for a part of several slots: {@code extras} are the piles of the slots after the first ({@link #check}). */
    public static ItemStack make(Station station, Option option, List<ItemStack> contents, List<ItemStack> extras, Map<ResourceLocation, Material> materials,
                                 Level level, float scale, Map<String, Float> axes) {
        if (option.forged() && !station.instant())
            return ItemStack.EMPTY;
        if (!(BuiltInRegistries.ITEM.get(option.item()) instanceof ModularPartItem))
            return food(station, option, contents, materials, level);
        return check(station, option, contents, extras, materials, level, scale).flatMap(s -> part(option, s, 0, 1f, axes, level).map(p -> {
                    // A coat rolled onto the plate (roll cladding) rides onto the part.
                    contents.stream().map(c -> c.get(FDataComponents.PLATING.get())).filter(java.util.Objects::nonNull).findFirst()
                            .ifPresent(c -> p.set(FDataComponents.PLATING.get(), c));
                    return finished(option, s, p, materials, level);
                }))
                .orElse(ItemStack.EMPTY);
    }

    /**
     * What the bench hands over for {@code part}: the part itself, except a piece of armour's plate, which is the armour, and
     * a vessel's vial body, which is the XP container, and a glove's body, which is the glove -- a tool whose design holds that one part ({@code ['P']} is one of its
     * patterns), finished as it comes out. Lining and studs are
     * fitted to it afterwards ({@link ModularRework}). Heat and flaws ride over from the part.
     */
    public static ItemStack finished(Option option, Stock stock, ItemStack part, Map<ResourceLocation, Material> materials, Level level) {
        GearData data = GearData.on(level);
        GearType type = data.types().get(option.type());
        if (type == null || !(type.behaviour().equals("armour") || type.behaviour().equals("vessel") || type.behaviour().equals("glove"))
                || !type.sockets().get(type.primary()).wants().answeredBy(option.part()))
            return part;
        GearBuild design = new GearBuild(option.type(), Map.of(type.primary(), List.of(part.get(FModular.FILL.get()))));
        ItemStack tool = ModularStacks.blank(option.type()).orElse(ItemStack.EMPTY);
        if (tool.isEmpty())
            return part;
        if (part.has(FDataComponents.PLATING.get()))
            tool.set(FDataComponents.PLATING.get(), part.get(FDataComponents.PLATING.get()));
        if (!ModularStacks.assemble(tool, design, materials))
            return part;
        if (stock.coldest() > 0 && stock.what().material().minTemperature().value() > 0)
            ItemHeat.set(tool, new Tu(stock.coldest()), level);
        return tool;
    }

    /** Forms leftover stock comes back as, largest first: an ingot of metal or stone, then a nugget. */
    private static final List<String> CHANGE = List.of("ingot", "nugget");

    /**
     * {@code mb} of {@code what} as items smaller than the form it came in: what the bench hands back when a shape spends
     * part of a block. Largest form first, so a block less one part comes back as ingots.
     * A remainder no form of the material holds is lost.
     */
    public static List<ItemStack> change(Material.Located what, int mb) {
        List<ItemStack> out = new ArrayList<>();
        int own = FormItems.volume(what.form());
        for (String form : CHANGE) {
            int v = FormItems.volume(form);
            Optional<net.minecraft.world.item.Item> item = what.material().item(what.id(), form);
            // Only smaller than the stock's own form: a leftover is never the thing that was put in.
            if (mb < v || v >= own || item.isEmpty())
                continue;
            int n = mb / v;
            mb -= n * v;
            for (int max = item.get().getDefaultMaxStackSize(); n > 0; n -= Math.min(n, max))
                out.add(new ItemStack(item.get(), Math.min(n, max)));
        }
        return out;
    }
}
