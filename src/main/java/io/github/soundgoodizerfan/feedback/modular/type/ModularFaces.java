// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign.Part;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.Measures;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The hafted plan (spec 2): a haft with one to three <b>faces</b> (heads, blades, points: {@link ModularHeads}) on its front, back and top
 * mounts. The plan has no dig table, strike figure, combat class or name of its own; each comes from the faces it carries, and nothing
 * is authored per combination. {@link #view} is the seam: for one design it returns the plan's type as the build sees it, with the
 * front face's family, mines, strike and wear and each face's own litres, place and layer, so every bake and trait path that reads
 * a type works unchanged.
 *
 * <p>Each face wears on its own: its share spent is kept in its part's {@link Measures#state} ({@link #WORN}), the bar shows the most
 * worn face, a face past its life is {@linkplain #spent spent} and digs and cuts nothing, and the tool is {@linkplain
 * ModularStacks#broken broken} only when every face is.
 */
public final class ModularFaces {

    private ModularFaces() {
    }

    /** The one hafted item and type. */
    public static final ResourceLocation PLAN = Feedback.id("hafted_tool");
    /** The head kinds in the order the item model's {@code feedback:face} overrides list them: the property is 1 plus a kind's place here. */
    public static final List<String> KINDS = List.of("pickaxe_head", "axe_head", "shovel_head", "hoe_head", "hammer_head", "sickle_head",
            "blade", "file_head", "driver_bit", "drill_tip", "pry_head");
    /** The face letters, front first: the grid's reading order seats the first face here. */
    public static final List<String> LETTERS = List.of("H", "J", "K");
    /** State key on a face's part: the share of its life spent, 0 new to 1 spent. */
    public static final String WORN = "worn";
    /** State key on a face's part: 1 once its life is spent. */
    public static final String SPENT = "spent";

    /** The face a swing or a dig is wearing right now: set around the vanilla call that charges the durability, then cleared. */
    private static final ThreadLocal<Integer> ACTIVE = ThreadLocal.withInitial(() -> 0);

    public static boolean hafted(ModularDesign design) {
        return design != null && design.type().equals(PLAN);
    }

    public static boolean spent(Part face) {
        return face != null && face.measures().state(SPENT, 0f) > 0f;
    }

    /** The faces of {@code design}, front first, as parts (a face not fitted is left out). */
    public static List<Part> faces(ModularDesign design) {
        List<Part> out = new ArrayList<>(3);
        for (String letter : LETTERS) {
            Part p = design.part(letter);
            if (p != null)
                out.add(p);
        }
        return out;
    }

    /** The definition of the head kind a face part is. */
    public static Optional<ModularHeads> kind(Part face, ModularType type) {
        ModularType.Role role = type.roles().get(face.role());
        return role == null ? Optional.empty() : ModularHeads.of(ModularHeads.kindOf(face, role));
    }

    /** Whether every face of {@code design} is spent (and there is at least one). */
    public static boolean allSpent(ModularDesign design) {
        boolean any = false;
        for (String letter : LETTERS) {
            Part p = design.part(letter);
            if (p == null)
                continue;
            any = true;
            if (!spent(p))
                return false;
        }
        return any;
    }

    /**
     * {@code type} as {@code design} builds it. A type that is not the hafted plan is returned as it is. For the plan: the first face that
     * is not spent gives the family, mines, strike and wear; each face's role takes its kind's litres, place on the haft and layer.
     */
    public static ModularType view(ModularType type, ModularDesign design) {
        if (type.family() != ModularType.Family.HAFTED)
            return type;
        Map<String, ModularType.Role> roles = new LinkedHashMap<>(type.roles());
        ModularHeads front = null;
        for (String letter : LETTERS) {
            Part p = design.part(letter);
            ModularType.Role role = type.roles().get(letter);
            if (p == null || role == null)
                continue;
            Optional<ModularHeads> kind = ModularHeads.of(ModularHeads.kindOf(p, role));
            if (kind.isEmpty())
                continue;
            roles.put(letter, role.withFace(kind.get().role()));
            if (front == null && !spent(p))
                front = kind.get();
        }
        ModularType.Measures measures = measuresOf(type, design);
        if (front == null)
            return type.with(ModularType.Family.DIG, List.of(), type.strike(), type.wearLitres(), roles, type.trait(), type.traitParams()).withMeasures(measures);
        return type.with(front.combat(), front.mines(), front.strike(), front.wearLitres(), roles, front.trait(), front.traitParams()).withMeasures(measures);
    }

    /**
     * What matters for {@code design} of the hafted plan: the plan's {@code measures} with each live face's own laid over them. A face
     * definition's {@code show} (and {@code sort}) join in the order the faces sit, its {@code roles} replace the plan's list for that
     * role letter (a letter two faces name gets both lists), its {@code variants} add to the plan's; so a sword lists no dig speed, a
     * file no damage, and a head variant can name what it adds. A second or third face's addon figures ({@code dig_speed_off}...)
     * are kept only while that face lists the figure ({@code dig_speed}) at all. A plan without live faces keeps its own list.
     */
    public static ModularType.Measures measuresOf(ModularType type, ModularDesign design) {
        ModularType.Measures plan = type.measures();
        if (type.family() != ModularType.Family.HAFTED || design == null)
            return plan;
        Set<String> show = new LinkedHashSet<>(), sort = new LinkedHashSet<>();
        Map<String, Set<String>> roles = new LinkedHashMap<>(), variants = new LinkedHashMap<>();
        Map<String, List<String>> addons = new LinkedHashMap<>(plan.addons());
        Map<String, List<String>> planRoles = new LinkedHashMap<>(plan.roles());
        boolean any = false;
        for (String letter : LETTERS) {
            Part p = design.part(letter);
            ModularType.Role role = type.roles().get(letter);
            if (p == null || role == null || spent(p))
                continue;
            ModularType.Measures own = ModularHeads.measuresOf(ModularHeads.kindOf(p, role));
            if (own.show().isEmpty())
                continue;
            any = true;
            show.addAll(own.show());
            sort.addAll(own.sort());
            own.roles().forEach((k, v) -> roles.computeIfAbsent(k, x -> new LinkedHashSet<>()).addAll(v));
            own.variants().forEach((k, v) -> variants.computeIfAbsent(k, x -> new LinkedHashSet<>()).addAll(v));
            // A second or third face's addon figures are the figures of its own kind: drop those it does not list.
            if (!letter.equals("H")) {
                addons.computeIfPresent(letter, (k, v) -> v.stream().filter(id -> own.show().contains(addonBase(id))).toList());
                planRoles.computeIfPresent(letter, (k, v) -> v.stream().filter(id -> own.show().contains(addonBase(id))).toList());
            }
        }
        if (!any)
            return plan;
        Map<String, List<String>> outRoles = new LinkedHashMap<>(planRoles);
        roles.forEach((k, v) -> outRoles.put(k, List.copyOf(v)));
        Map<String, List<String>> outVariants = new LinkedHashMap<>(plan.variants());
        variants.forEach((k, v) -> outVariants.merge(k, List.copyOf(v), (a, b) -> {
            Set<String> both = new LinkedHashSet<>(a);
            both.addAll(b);
            return List.copyOf(both);
        }));
        return new ModularType.Measures(List.copyOf(show), sort.isEmpty() ? plan.sort() : List.copyOf(sort), outRoles, addons, outVariants);
    }

    /** The figure a second or third face's addon figure is the twin of: {@code dig_speed_off} is {@code dig_speed}, {@code durability_b} is {@code durability}. */
    private static String addonBase(String id) {
        for (String suffix : List.of("_off", "_third", "_b", "_c"))
            if (id.endsWith(suffix))
                return id.substring(0, id.length() - suffix.length());
        return id;
    }

    /** The family a swing of {@code stack} is judged as, from its front live face: the base for any item that is not hafted. */
    public static ModularType.Family combat(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        return type == null ? null : combat(d, type);
    }

    /** As {@link #combat(ItemStack)} for a design and its type. */
    public static ModularType.Family combat(ModularDesign d, ModularType type) {
        if (type.family() != ModularType.Family.HAFTED)
            return type.family();
        for (String letter : LETTERS) {
            Part p = d.part(letter);
            if (p == null || spent(p))
                continue;
            ModularType.Role role = type.roles().get(letter);
            return role == null ? ModularType.Family.DIG
                    : ModularHeads.of(ModularHeads.kindOf(p, role)).map(ModularHeads::combat).orElse(ModularType.Family.DIG);
        }
        return ModularType.Family.DIG;
    }

    /**
     * The family a build is handled as in a fight: {@link #combat}, except that a dig face that strips (an axe, the first
     * weapon before any bench) swings and parries as a blade.
     */
    public static ModularType.Family shape(ModularDesign d, ModularType type) {
        ModularType.Family family = combat(d, type);
        return family == ModularType.Family.DIG && actions(d, type).contains("strip") ? ModularType.Family.BLADE : family;
    }

    /** As {@link #shape(ModularDesign, ModularType)} for a stack; null if it is not a modular item. */
    public static ModularType.Family shape(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        return type == null ? null : shape(d, type);
    }

    /** What the live faces of {@code stack} do to a block they are used on, merged: strip, scrape, till and the rest. */
    public static Set<String> actions(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        return type == null ? new LinkedHashSet<>() : actions(d, type);
    }

    /** As {@link #actions(ItemStack)} for a design and its type. */
    public static Set<String> actions(ModularDesign d, ModularType type) {
        Set<String> out = new LinkedHashSet<>();
        if (type.family() != ModularType.Family.HAFTED)
            return out;
        for (Part p : faces(d))
            if (!spent(p)) {
                kind(p, type).ifPresent(h -> out.addAll(h.actions()));
                ModularType.Role role = type.roles().get(p.role());
                if (role != null)
                    role.variant(p).ifPresent(v -> out.addAll(v.actions()));
            }
        return out;
    }

    /** The treatise a build of {@code design} needs: the first gated face's school, or empty. A build holding a gated face is complex. */
    public static String school(ModularDesign design, ModularType type) {
        for (Part p : faces(design)) {
            ModularType.Role role = type.roles().get(p.role());
            // A shape may be gated where its kind is not (a mace among hammer heads).
            String school = java.util.Optional.ofNullable(role).flatMap(r -> r.variant(p)).map(ModularType.Variant::school).filter(s -> !s.isEmpty())
                    .orElseGet(() -> kind(p, type).map(ModularHeads::school).orElse(""));
            if (!school.isEmpty())
                return school;
        }
        return "";
    }

    /** The live faces of {@code stack}'s kinds, front first (empty for an item that is not hafted). */
    private static List<ModularHeads> liveKinds(ItemStack stack) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        if (type == null || type.family() != ModularType.Family.HAFTED)
            return List.of();
        List<ModularHeads> out = new ArrayList<>(3);
        for (Part p : faces(d))
            if (!spent(p))
                kind(p, type).ifPresent(out::add);
        return out;
    }

    /** Whether a live face of {@code stack} is the head kind {@code kind} ({@code sickle_head}). */
    public static boolean has(ItemStack stack, String kind) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        if (type == null || type.family() != ModularType.Family.HAFTED)
            return false;
        for (Part p : faces(d))
            if (!spent(p) && type.roles().containsKey(p.role()) && ModularHeads.kindOf(p, type.roles().get(p.role())).equals(kind))
                return true;
        return false;
    }

    /** Whether a live face digs {@code mineable/<tool>} ({@code pickaxe}, {@code axe}, {@code shovel}, {@code hoe}). */
    public static boolean digs(ItemStack stack, String tool) {
        for (ModularHeads h : liveKinds(stack))
            for (ModularType.Mine m : h.mines())
                if (m.tag().getPath().equals("mineable/" + tool))
                    return true;
        return false;
    }

    /**
     * Whether a live face is a bench tool's: a file or driver bit, or a hammer or blade small enough to work with (the
     * baked bench fits): the item is also a hand tool.
     */
    public static boolean hand(ItemStack stack) {
        for (ModularHeads h : liveKinds(stack))
            if (h.combat() == ModularType.Family.HAND)
                return true;
        return handStrikes(stack) || benchKnife(stack);
    }

    /** Whether the build is a hammer that can be worked with at a bench. */
    public static boolean handStrikes(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.BENCH_HAMMER) > 0f && has(stack, "hammer_head");
    }

    /** Whether the build is a blade that can be worked with as a knife. */
    public static boolean benchKnife(ItemStack stack) {
        ModularFigures f = ModularStacks.figures(stack);
        return f != null && f.get(Fig.BENCH_KNIFE) > 0f && has(stack, "blade");
    }

    /** The Engineering Table's tool abilities a live face gives: a hammer face is the hammer, a file head the file, a driver bit the driver. */
    public static boolean toolAbility(ItemStack stack, net.neoforged.neoforge.common.ItemAbility ability) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        if (type == null || type.family() != ModularType.Family.HAFTED)
            return false;
        for (Part p : faces(d)) {
            if (spent(p) || !type.roles().containsKey(p.role()))
                continue;
            net.neoforged.neoforge.common.ItemAbility has = io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.forFace(
                    ModularHeads.kindOf(p, type.roles().get(p.role())));
            if (has != null && has.equals(ability))
                return true;
        }
        return false;
    }

    /** The hafted plan's letter for a role of a face definition: its face, haft, binding, tip, guard, pommel, spring, lanyard or edge guard. */
    public static String haftRole(ModularType.Role r) {
        return switch (r.name()) {
            case "head", "blade", "bit" -> "H";
            case "handle", "grip" -> "S";
            case "binding" -> "B";
            case "tip" -> "T";
            case "guard" -> "G";
            case "pommel" -> "P";
            case "spring" -> "R";
            case "lanyard" -> "Y";
            default -> "Z";
        };
    }

    /** {@code design} of a face definition's type ({@code def}) as the hafted plan holds it: the same parts in the plan's letters. */
    public static ModularDesign toPlan(ModularDesign design, ModularType def) {
        List<Part> mapped = new ArrayList<>();
        for (Part p : design.parts()) {
            ModularType.Role r = def.roles().get(p.role());
            mapped.add(new Part(r == null ? p.role() : haftRole(r), p.material(), p.form(), p.count(), p.kind(), p.variant(), p.flaw(), p.measures()));
        }
        return new ModularDesign(PLAN, mapped, design.edge());
    }

    /**
     * {@code design} as an order for the face-definition type {@code orderType} sees it (a commission for a sword, a pickaxe, a cleaver): the
     * same parts in that type's letters, if the front face is that type's head kind (and of {@code variant}, when the order names a shape); else the design itself when it is of that type, else null.
     */
    public static ModularDesign forOrder(ModularDesign design, ResourceLocation orderType, String variant) {
        if (design == null)
            return null;
        if (!hafted(design))
            return design.type().equals(orderType) ? design : null;
        ModularType def = ModularTypes.known(orderType);
        ModularType plan = ModularTypes.known(PLAN);
        if (def == null || !def.face() || plan == null)
            return null;
        ModularType.Role wear = def.roles().get(def.wearRole());
        if (wear == null || wear.part().isEmpty())
            return null;
        for (Part p : faces(design)) {
            if (spent(p))
                continue;
            if (!ModularHeads.kindOf(p, plan.roles().get(p.role())).equals(wear.part().get().item().getPath())
                    || !variant.isEmpty() && !p.variant().equals(variant))
                return null;
            List<Part> mapped = new ArrayList<>();
            for (Part q : design.parts()) {
                String letter = q.role();
                for (Map.Entry<String, ModularType.Role> e : def.roles().entrySet())
                    if (haftRole(e.getValue()).equals(q.role()) && !LETTERS.contains(q.role())) {
                        letter = e.getKey();
                        break;
                    }
                if (LETTERS.contains(q.role()))
                    letter = q == p ? def.wearRole() : letter;
                mapped.add(new Part(letter, q.material(), q.form(), q.count(), q.kind(), q.variant(), q.flaw(), q.measures()));
            }
            return new ModularDesign(orderType, mapped, design.edge());
        }
        return null;
    }

    /**
     * Mending a hafted tool: stock of a face's own material puts that face's life back, a cell of it giving back its share of the
     * part's cells. The most worn face that takes the stock is the one mended; a face that was spent works again once it has life.
     * Empty when nothing is worn or no face is made of the stock.
     */
    public static Optional<ItemStack> mend(ItemStack tool, List<ItemStack> stock, io.github.soundgoodizerfan.feedback.process.Material.Located what,
                                           ModularType type) {
        ModularDesign d = ModularStacks.design(tool);
        if (d == null)
            return Optional.empty();
        Part best = null;
        float bestWorn = 0f;
        for (Part p : faces(d)) {
            ModularType.Role role = type.roles().get(p.role());
            float worn = p.measures().state(WORN, 0f);
            if (role != null && p.material().equals(what.id()) && role.acceptsStock(what) && worn > bestWorn) {
                best = p;
                bestWorn = worn;
            }
        }
        if (best == null)
            return Optional.empty();
        float cells = 0;
        for (ItemStack o : stock)
            cells += o.getCount() * (float) io.github.soundgoodizerfan.feedback.registry.FormItems.volume(what.form()) / ModularTuning.CELL_MB;
        float back = cells / Math.max(1, best.count());
        float worn = Math.max(0f, bestWorn - back);
        Measures m = best.measures().withState(WORN, worn).withState(SPENT, 0f);
        ItemStack out = tool.copy();
        out.setCount(1);
        ModularDesign next = d.withPart(new Part(best.role(), best.material(), best.form(), best.count(), best.kind(), best.variant(), best.flaw(), m));
        out.set(FModular.DESIGN.get(), next);
        float worst = 0f;
        for (Part p : faces(next))
            worst = Math.max(worst, spent(p) ? 1f : p.measures().state(WORN, 0f));
        int max = Math.max(1, out.getMaxDamage());
        out.setDamageValue(allSpent(next) ? max - 1 : Math.min(max - 2, Math.round(worst * max)));
        ModularStacks.rebake(out);
        return Optional.of(out);
    }

    // --- wear, face by face ---------------------------------------------------------------------

    /** Names the face the next durability point lands on: the first live face that digs {@code state}, else the front one. */
    public static void use(ItemStack stack, BlockState state) {
        ModularDesign d = ModularStacks.design(stack);
        ModularType type = d == null ? null : ModularTypes.known(d.type());
        int chosen = 0;
        if (type != null && type.family() == ModularType.Family.HAFTED && state != null) {
            List<Part> faces = faces(d);
            for (int i = 0; i < faces.size(); i++) {
                Part p = faces.get(i);
                if (!spent(p) && kind(p, type).filter(h -> h.digs(state)).isPresent()) {
                    chosen = i;
                    break;
                }
            }
        }
        ACTIVE.set(chosen);
    }

    /** The face the next point lands on is the front one again. */
    public static void done() {
        ACTIVE.set(0);
    }

    /**
     * Charges {@code amount} points to the face in use: its share of its own life (figure {@link Fig#DURABILITY} for the front face,
     * {@link Fig#DURABILITY_B} and {@link Fig#DURABILITY_C} for the others) goes up, the bar shows the most worn live face, and a face
     * that passes its life is spent and the tool rebaked without it. Returns the points the vanilla call should add: none, the bar is set here.
     */
    public static int wear(ItemStack stack, int amount) {
        ModularDesign d = ModularStacks.design(stack);
        ModularFigures f = ModularStacks.figures(stack);
        if (d == null || f == null || amount <= 0)
            return 0;
        List<Part> faces = faces(d);
        if (faces.isEmpty())
            return 0;
        int index = Math.min(ACTIVE.get(), faces.size() - 1);
        // A spent face is not worn further: the point lands on the next face that still lives.
        if (spent(faces.get(index)))
            for (int i = 0; i < faces.size(); i++)
                if (!spent(faces.get(i))) {
                    index = i;
                    break;
                }
        Part face = faces.get(index);
        if (spent(face))
            return 0;
        float life = Math.max(1f, f.get(index == 0 ? Fig.DURABILITY : index == 1 ? Fig.DURABILITY_B : Fig.DURABILITY_C));
        float worn = Math.min(1f, face.measures().state(WORN, 0f) + ModularStacks.soak(stack, amount) / life);
        boolean wasSpent = worn >= 1f;
        Measures m = face.measures().withState(WORN, worn);
        if (wasSpent)
            m = m.withState(SPENT, 1f);
        ModularDesign next = d.withPart(new Part(face.role(), face.material(), face.form(), face.count(), face.kind(), face.variant(), face.flaw(), m));
        stack.set(FModular.DESIGN.get(), next);
        float worst = 0f;
        for (Part p : faces(next))
            worst = Math.max(worst, spent(p) ? 1f : p.measures().state(WORN, 0f));
        int max = Math.max(1, stack.getMaxDamage());
        stack.setDamageValue(allSpent(next) ? max - 1 : Math.min(max - 2, Math.round(worst * max)));
        if (wasSpent || ModularStacks.stepOf(stack) != f.step())
            ModularStacks.rebake(stack);
        return 0;
    }
}
