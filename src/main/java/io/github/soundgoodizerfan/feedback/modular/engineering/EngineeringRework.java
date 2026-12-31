// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.engineering;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.combat.gear.GearTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.treatise.DesignFix;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRework;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the Engineering Table's Fit, Repair and Treatise tabs do, on the server. Each action reads the table's container, decides, and either
 * changes it whole or leaves it alone and answers with a refusal {@code note}. The work itself is {@link ModularRework}; this adds what the
 * table owns: the hammer in the tool row (a point of wear per action, as a hand tool wears), the treatise gate for fitting a new part of a
 * gated type, and where the pieces go.
 */
public final class EngineeringRework {

    /** The notes an action leaves for the screen ({@code gui.feedback.engineering.note.*}). */
    public static final int NONE = 0, NO_TOOL = 1, BROKEN_TOOL = 2, NOT_MODULAR = 3, NOTHING = 4, REPAIRED = 5, SWAPPED = 6, TAKEN_APART = 7,
            FITTED = 8, DOES_NOT_FIT = 9, SCHOOL = 10, NO_SCHOOL = 11, NO_BLANK = 12, NO_SPECIMEN = 13, WRITTEN = 14, DISH = 15,
            PROTOTYPE = 16, UNPROVEN = 17;

    /** The most stock pieces one action will try. */
    private static final int MAX_PIECES = 64;

    /** An action's note and, for {@link #SCHOOL}, the volume the item's type needs ({@code (School ordinal + 1) * 8 + volume}), else 0. */
    public record Outcome(int note, int volume) {
        static Outcome of(int note) {
            return new Outcome(note, 0);
        }
    }

    private EngineeringRework() {
    }

    // --- the hammer ---------------------------------------------------------------------------

    /** 0 when the tool row holds a hammer that works, else {@link #NO_TOOL} or {@link #BROKEN_TOOL}. */
    private static int hammer(Container table) {
        int i = ToolAbilities.find(tools(table), ToolAbilities.HAMMER);
        if (i < 0)
            return NO_TOOL;
        return ModularStacks.broken(table.getItem(EngineeringTableBlockEntity.TOOLS + i)) ? BROKEN_TOOL : 0;
    }

    private static List<ItemStack> tools(Container table) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < 4; i++)
            out.add(table.getItem(EngineeringTableBlockEntity.TOOLS + i));
        return out;
    }

    /** A point off the hammer: the hand tool's accepted wear. */
    private static void wear(Container table) {
        int i = ToolAbilities.find(tools(table), ToolAbilities.HAMMER);
        if (i >= 0)
            ToolAbilities.wear(table.getItem(EngineeringTableBlockEntity.TOOLS + i), 1);
        table.setChanged();
    }

    private static GearType typeOf(ItemStack item, Level level) {
        // A rack with stock or fittings still on it is not worked on: taking it apart would lose them.
        if (item.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.RACK_STOCK.get()))
            return null;
        GearBuild design = ModularStacks.build(item);
        GearType type = design == null ? null : EngineeringAssembly.types(level).get(design.type());
        // A hafted build holding a gated face is gated by that face's school.
        if (type != null && type.behaviour().equals("swung")) {
            String school = EngineeringAssembly.gateOf(design, type, GearData.on(level));
            return school.isEmpty() ? type : new GearType(type.behaviour(), type.equip(), school, type.sockets(), type.stats(), type.carry());
        }
        return type;
    }

    // --- Repair tab ---------------------------------------------------------------------------

    /**
     * Repair ({@link ModularRework.Mode#MEND}) or part swap ({@link ModularRework.Mode#SWAP}) of the item in the Repair slot from the stock
     * grid. Repair takes as many pieces as it needs, a swap the fewest that make a part. A swap takes the old part off and gives it back
     * (the wearing part short by its wear). Neither needs a treatise: you are copying what is in front of you.
     */
    public static Outcome repair(Container table, ServerPlayer server, ModularRework.Mode mode) {
        Level level = server.level();
        ItemStack item = table.getItem(EngineeringTableBlockEntity.REPAIR_ITEM);
        if (mode == ModularRework.Mode.MEND && typeOf(item, level) == null)
            return refit(table, server, item);
        GearBuild design = ModularStacks.build(item);
        GearType type = typeOf(item, level);
        if (type == null)
            return Outcome.of(NOT_MODULAR);
        if (PartBenchMenu.isDish(item))
            return Outcome.of(DISH);
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        List<ItemStack> pieces = new ArrayList<>();
        List<Integer> owner = new ArrayList<>();
        for (int i = 0; i < 9 && pieces.size() < MAX_PIECES; i++) {
            ItemStack s = table.getItem(EngineeringTableBlockEntity.REPAIR_STOCK + i);
            for (int k = 0; k < s.getCount() && pieces.size() < MAX_PIECES; k++) {
                pieces.add(s.copyWithCount(1));
                owner.add(i);
            }
        }
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        Optional<ItemStack> best = Optional.empty();
        int used = 0;
        for (int n = 1; n <= pieces.size(); n++) {
            Optional<ItemStack> r = ModularRework.rework(item, pieces.subList(0, n), materials, EngineeringAssembly.types(level), mode);
            if (r.isEmpty()) {
                if (best.isPresent())
                    break;
                continue;
            }
            best = r;
            used = n;
            if (mode != ModularRework.Mode.MEND || r.get().getDamageValue() == 0 && io.github.soundgoodizerfan.feedback.weapon.GunCondition.wear(r.get()) <= 0f)
                break;
        }
        if (best.isEmpty())
            return Outcome.of(NOTHING);
        // The part a swap takes off goes back to the player.
        GearBuild now = ModularStacks.build(best.get());
        if (mode == ModularRework.Mode.SWAP && now != null)
            for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
                GearType.Socket socket = type.sockets().get(e.getKey());
                if (socket == null)
                    continue;
                for (GearBuild.Fill old : e.getValue()) {
                    if (now.sockets().getOrDefault(e.getKey(), List.of()).contains(old))
                        continue;
                    int count = e.getKey().equals(type.wearing()) ? (int) Math.floor(old.count() * ModularRework.kept(item, 0f)) : old.count();
                    var back = ToolDesigns.items(old, socket, materials, count);
                    io.github.soundgoodizerfan.feedback.weapon.GunHazard.leaveWith(item, e.getKey(), type, back);
                    back.forEach(i -> server.getInventory().placeItemBackInInventory(i));
                }
            }
        for (int n = 0; n < used; n++) {
            int slot = EngineeringTableBlockEntity.REPAIR_STOCK + owner.get(n);
            ItemStack s = table.getItem(slot);
            s.shrink(1);
            table.setItem(slot, s.isEmpty() ? ItemStack.EMPTY : s);
        }
        table.setItem(EngineeringTableBlockEntity.REPAIR_ITEM, best.get());
        wear(table);
        return Outcome.of(mode == ModularRework.Mode.SWAP ? SWAPPED : REPAIRED);
    }

    /**
     * Replaces a dead circuit built into the Repair slot's machine with a live one from the stock grid; the dead one goes to the player.
     * A machine whose circuit still lives is left alone ({@link #NOTHING}), so a good circuit is never swapped away by mistake.
     */
    private static Outcome refit(Container table, ServerPlayer server, ItemStack item) {
        var component = io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT_STACK.get();
        ItemStack built = io.github.soundgoodizerfan.feedback.process.BuiltCircuit.stackOf(item.get(component));
        if (built == null || built.isEmpty())
            return Outcome.of(NOT_MODULAR);
        if (io.github.soundgoodizerfan.feedback.process.Circuit.of(built).live())
            return Outcome.of(NOTHING);
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        for (int i = 0; i < 9; i++) {
            int slot = EngineeringTableBlockEntity.REPAIR_STOCK + i;
            ItemStack s = table.getItem(slot);
            if (!(s.getItem() instanceof io.github.soundgoodizerfan.feedback.item.CircuitItem)
                    || !io.github.soundgoodizerfan.feedback.process.Circuit.of(s).live())
                continue;
            item.set(component, new io.github.soundgoodizerfan.feedback.process.BuiltCircuit(s.copyWithCount(1)));
            s.shrink(1);
            table.setItem(slot, s.isEmpty() ? ItemStack.EMPTY : s);
            server.getInventory().placeItemBackInInventory(built.copy());
            wear(table);
            return Outcome.of(REPAIRED);
        }
        return Outcome.of(NOTHING);
    }

    /** Hands over what {@code item} carries besides its parts before it is taken apart: a gun's rounds, a stored battery or cargo, a robot's load. */
    private static void unload(ServerPlayer server, ItemStack item) {
        io.github.soundgoodizerfan.feedback.weapon.GunAmmo.eject(server, item);
        var held = item.remove(net.minecraft.core.component.DataComponents.CONTAINER);
        if (held != null)
            held.nonEmptyItemsCopy().forEach(s -> server.getInventory().placeItemBackInInventory(s));
        io.github.soundgoodizerfan.feedback.robot.RobotEntity.unload(item, server.registryAccess())
                .forEach(s -> server.getInventory().placeItemBackInInventory(s));
    }

    /** Takes the Repair slot's item apart: its parts go to the player (a worn wearing part short by its wear, a held item whole). */
    public static Outcome takeApart(Container table, ServerPlayer server) {
        Level level = server.level();
        ItemStack item = table.getItem(EngineeringTableBlockEntity.REPAIR_ITEM);
        ItemStack built = io.github.soundgoodizerfan.feedback.process.BuiltCircuit.stackOf(item.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT_STACK.get()));
        if (built != null && !built.isEmpty() && typeOf(item, level) == null) {
            // a machine with a circuit built in: only the circuit comes back, the rest is lost in the taking apart
            int tool = hammer(table);
            if (tool != 0)
                return Outcome.of(tool);
            table.setItem(EngineeringTableBlockEntity.REPAIR_ITEM, ItemStack.EMPTY);
            server.getInventory().placeItemBackInInventory(built.copy());
            wear(table);
            return Outcome.of(TAKEN_APART);
        }
        GearType type = typeOf(item, level);
        if (type == null)
            return Outcome.of(NOT_MODULAR);
        if (PartBenchMenu.isDish(item))
            return Outcome.of(DISH);
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        List<ItemStack> parts = ModularRework.dismantle(item, ClientMaterials.on(level), EngineeringAssembly.types(level), 0f);
        unload(server, item);
        table.setItem(EngineeringTableBlockEntity.REPAIR_ITEM, ItemStack.EMPTY);
        parts.forEach(p -> server.getInventory().placeItemBackInInventory(p));
        wear(table);
        return Outcome.of(TAKEN_APART);
    }

    // --- Fit tab ------------------------------------------------------------------------------

    /**
     * Fits every attachment in the grid to the Fit slot's item at once ({@link ModularRework#addAll}), all or nothing. A type with a school
     * needs its volume held ({@code mask}: the maker's inventory and shelf plus the binder) before a new part goes on.
     */
    public static Outcome fit(Container table, ServerPlayer server, int mask) {
        Level level = server.level();
        ItemStack item = table.getItem(EngineeringTableBlockEntity.FIT_ITEM);
        GearType type = typeOf(item, level);
        if (type == null)
            return Outcome.of(NOT_MODULAR);
        if (PartBenchMenu.isDish(item))
            return Outcome.of(DISH);
        List<List<ItemStack>> groups = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            ItemStack s = table.getItem(EngineeringTableBlockEntity.ATTACHMENTS + i);
            if (s.isEmpty())
                continue;
            List<ItemStack> pieces = new ArrayList<>();
            for (int k = 0; k < s.getCount(); k++)
                pieces.add(s.copyWithCount(1));
            groups.add(pieces);
            slots.add(i);
        }
        if (groups.isEmpty())
            return Outcome.of(NOTHING);
        if (!Treatises.draws(mask, type)) {
            School.Need lacking = School.missing(mask, type.school());
            return new Outcome(SCHOOL, (lacking.school().ordinal() + 1) * 8 + lacking.volume());
        }
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        ModularRework.Added added = ModularRework.addAll(item, groups, ClientMaterials.on(level), EngineeringAssembly.types(level));
        if (!added.ok())
            return Outcome.of(DOES_NOT_FIT);
        for (int g = 0; g < slots.size(); g++) {
            int slot = EngineeringTableBlockEntity.ATTACHMENTS + slots.get(g);
            ItemStack s = table.getItem(slot);
            s.shrink(added.used()[g]);
            table.setItem(slot, s.isEmpty() ? ItemStack.EMPTY : s);
        }
        table.setItem(EngineeringTableBlockEntity.FIT_ITEM, added.out().get());
        wear(table);
        return Outcome.of(FITTED);
    }

    /** Whether a stack may sit in the Fit grid or the Repair stock grid: a shaped part, a held module or stock of some material. */
    public static boolean isStock(ItemStack stack, Level level) {
        return stack.getItem() instanceof ModularPartItem || stack.getItem() instanceof io.github.soundgoodizerfan.feedback.item.CircuitItem
                || ModularNest.holdable(stack) || Material.find(ClientMaterials.on(level), stack).isPresent();
    }

    // --- Treatise tab -------------------------------------------------------------------------

    /** Whether {@code stack} is blank paper a blueprint can be written on: any {@code #feedback:blueprint_paper} item that is not already a sheet. */
    public static boolean isBlankPaper(ItemStack stack) {
        return stack.is(FTags.BLUEPRINT_PAPER) && !stack.is(FModular.BLUEPRINT.get());
    }

    /**
     * Takes the specimen apart onto the blank slot's paper. A blank treatise becomes the volume of a proven prototype or first die, else of the
     * specimen's school ({@link TreatiseGame#onLearn}); blank blueprint paper becomes a sheet of a complex specimen's design ({@link #measure}),
     * never of a prototype. A modular specimen's parts go to the player; a copy of a drawing needs no treatise.
     */
    public static Outcome learn(Container table, ServerPlayer server) {
        return learn(table, server, 0.5f, false);
    }

    /** The learning game a specimen is written up with, and its rounds. */
    public record LearnGame(ResourceLocation id, int rounds) {
    }

    /**
     * The one place the learning game is chosen: a prototype's drawing is cleared of its bodges ({@link EngineeringMinigames#DESIGN_FIX}, a round per part),
     * anything else is measured, and a specimen with no design of its own is measured whole.
     */
    public static LearnGame learnGame(ItemStack specimen) {
        if (Prototypes.is(specimen))
            return new LearnGame(EngineeringMinigames.DESIGN_FIX, designParts(specimen).size());
        GearBuild design = ModularStacks.build(specimen);
        int rounds = design == null ? ModularTuning.NOTES_WHOLE_ROUNDS : Math.min(ModularTuning.NOTES_MAX_PARTS, Math.max(1, (int) design.fills().stream()
                .filter(f -> !io.github.soundgoodizerfan.feedback.combat.hit.KillCounter.FORM.equals(f.part().getPath())).count()));
        return new LearnGame(EngineeringMinigames.NOTES, rounds);
    }

    /** One distinct part of a prototype: a modular specimen's fill, else a stack it was built of; neither for a wreck's unknown parts. */
    public record DesignPart(String socket, GearBuild.Fill fill, ItemStack stack) {

        public net.minecraft.network.chat.Component name() {
            return fill != null ? Component.translatable("modular.feedback.role." + socket)
                    : stack.isEmpty() ? Component.translatable("gui.feedback.design_fix.part.unknown") : stack.getHoverName();
        }

        /** The part's main material, or null when none is known (a finished item held whole, a wreck). */
        public ResourceLocation material(Map<ResourceLocation, Material> materials, GearData data) {
            if (fill != null)
                return fill.held().isEmpty() ? GearBake.main(fill, data) : null;
            return stack.isEmpty() ? null : Material.find(materials, stack).map(Material.Located::id).orElse(null);
        }
    }

    /**
     * The distinct parts of a prototype, which set the fix-the-design game's sheet: a modular one's fills,
     * alike ones once; else what it was built of, one of each item; else (a wreck) three unknown ones. At most
     * {@link ModularTuning#DESIGN_MAX_PARTS}.
     */
    public static List<DesignPart> designParts(ItemStack specimen) {
        List<DesignPart> out = new ArrayList<>();
        Set<Object> seen = new HashSet<>();
        GearBuild build = ModularStacks.build(specimen);
        var mark = Prototypes.of(specimen);
        if (build != null) {
            build.sockets().forEach((socket, fills) -> {
                for (GearBuild.Fill fill : fills)
                    if (seen.add(List.of(fill.part(), fill.materials())))
                        out.add(new DesignPart(socket, fill, ItemStack.EMPTY));
            });
        } else if (mark != null)
            for (ItemStack stack : mark.spent())
                if (!stack.isEmpty() && seen.add(stack.getItem()))
                    out.add(new DesignPart("", null, stack));
        if (out.isEmpty())
            for (int i = 0; i < ModularTuning.DESIGN_WRECK_PARTS; i++)
                out.add(new DesignPart("", null, ItemStack.EMPTY));
        return out.size() > ModularTuning.DESIGN_MAX_PARTS ? List.copyOf(out.subList(0, ModularTuning.DESIGN_MAX_PARTS)) : out;
    }

    /** The session data of the fix-the-design game: each part's strength, their stock's mean toughness and weight (middling for a part of no known material) and the test notes. */
    public static String designData(ItemStack specimen, Level level) {
        Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
        List<DesignPart> parts = designParts(specimen);
        List<Integer> strong = new ArrayList<>();
        float tough = 0f, heavy = 0f;
        for (DesignPart part : parts) {
            ResourceLocation id = part.material(materials, GearData.on(level));
            Material m = id == null ? null : materials.get(id);
            strong.add(Math.round(100f * (m == null ? 0.5f : ModularBake.strong(m))));
            tough += m == null ? 0.5f : ModularBake.tough(m);
            heavy += m == null ? 0.5f : GearTuning.saturate(m.density().muPerMb(), ModularTuning.DESIGN_HEAVY_HALF);
        }
        float each = 100f / parts.size();
        var mark = Prototypes.of(specimen);
        return new DesignFix.Params(strong, Math.round(tough * each), Math.round(heavy * each), mark == null ? 0 : mark.notes()).encode();
    }

    /**
     * The volume field a specimen teaches, or the refusal ({@code -note}) why it teaches none: a proven prototype or first die teaches the
     * volume it proved, any other specimen its type's school.
     */
    private record Lesson(String field, int refusal) {
    }

    private static Lesson lesson(ItemStack specimen, Level level) {
        // a rack with stock or fittings still on it is not worked on
        if (specimen.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.RACK_STOCK.get()))
            return new Lesson(null, NO_SPECIMEN);
        if (Prototypes.isProvable(specimen)) {
            String proven = Prototypes.provenVolume(specimen);
            return new Lesson(proven, proven == null ? UNPROVEN : NONE);
        }
        GearType type = typeOf(specimen, level);
        return type == null ? new Lesson(null, NO_SPECIMEN) : new Lesson(type.school(), NONE);
    }

    /**
     * Whether a Blank Treatise with a specimen beside it is ready to be learned from: the rounds the learning game plays (the specimen's
     * distinct parts), or the reason it is not (a negative note code, {@code -note}). Blank paper is not played: it is copied at once.
     */
    public static int learnRounds(Container table, ServerPlayer server) {
        Level level = server.level();
        ItemStack blank = table.getItem(EngineeringTableBlockEntity.BLANK);
        ItemStack specimen = table.getItem(EngineeringTableBlockEntity.SPECIMEN);
        if (!blank.is(FModular.BLANK_TREATISE.get()))
            return -NO_BLANK;
        Lesson lesson = lesson(specimen, level);
        if (lesson.refusal() != NONE)
            return -lesson.refusal();
        School taught = School.of(lesson.field());
        if (taught == null)
            return -NO_SCHOOL;
        if (unmetPrerequisite(server, taught, School.volumeOf(lesson.field())) != null)
            return -SCHOOL;
        int tool = hammer(table);
        if (tool != 0)
            return -tool;
        return learnGame(specimen).rounds();
    }

    /** The first volume of another school that volume {@code volume} of {@code school} is built on ({@code requires} in its research plan) and the player lacks, or null. */
    private static School.Need unmetPrerequisite(ServerPlayer server, School school, int volume) {
        var plan = io.github.soundgoodizerfan.feedback.modular.research.ResearchPlans.get().volume(school, volume);
        return plan == null ? null : School.missing(Treatises.mask(server), String.join("+", plan.requires));
    }

    /** Learns the specimen's volume with notes of {@code quality}; {@code played} says the learning game ran (it needs no further check). */
    public static Outcome learn(Container table, ServerPlayer server, float quality, boolean played) {
        Level level = server.level();
        ItemStack blank = table.getItem(EngineeringTableBlockEntity.BLANK);
        ItemStack specimen = table.getItem(EngineeringTableBlockEntity.SPECIMEN);
        boolean paper = isBlankPaper(blank);
        if (!blank.is(FModular.BLANK_TREATISE.get()) && !paper)
            return Outcome.of(NO_BLANK);
        GearType type = typeOf(specimen, level);
        if (paper) {
            if (Prototypes.isProvable(specimen))
                return Outcome.of(PROTOTYPE);
            return type == null ? Outcome.of(NO_SPECIMEN) : measure(table, server, specimen, type);
        }
        Lesson lesson = lesson(specimen, level);
        if (lesson.refusal() != NONE)
            return Outcome.of(lesson.refusal());
        School school = School.of(lesson.field());
        if (school == null)
            return Outcome.of(NO_SCHOOL);
        int volume = School.volumeOf(lesson.field());
        School.Need unmet = unmetPrerequisite(server, school, volume);
        if (unmet != null)
            return new Outcome(SCHOOL, (unmet.school().ordinal() + 1) * 8 + unmet.volume());
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        // one specimen is used up: a modular one gives its parts back, a machine what it was built of
        var mark = Prototypes.of(specimen);
        List<ItemStack> parts = type == null ? mark == null ? List.of() : mark.spent().stream().map(ItemStack::copy).toList()
                : ModularRework.dismantle(specimen, ClientMaterials.on(level), EngineeringAssembly.types(level), 0f);
        table.setItem(EngineeringTableBlockEntity.BLANK, TreatiseGame.onLearn(server, school, volume, specimen, quality));
        unload(server, specimen);
        specimen.shrink(1);
        table.setItem(EngineeringTableBlockEntity.SPECIMEN, specimen.isEmpty() ? ItemStack.EMPTY : specimen);
        parts.forEach(p -> server.getInventory().placeItemBackInInventory(p));
        wear(table);
        HudReadoutPayload.send(server, Component.translatable("message.feedback.treatise.written", Component.translatable(school.itemKey(volume))), 60);
        return Outcome.of(WRITTEN);
    }

    /**
     * Taking a complex item apart with blank paper in the blank slot measures it: the paper becomes a blueprint sheet of its design (the parts of
     * it that are shaped; a circuit or cell it carried is not part of what a blueprint pins) and the item's parts go to the player. A simple
     * type has no drawing worth keeping, so it is refused.
     */
    private static Outcome measure(Container table, ServerPlayer server, ItemStack specimen, GearType type) {
        if (!type.needsBlueprint())
            return Outcome.of(NO_SCHOOL);
        int tool = hammer(table);
        if (tool != 0)
            return Outcome.of(tool);
        Level level = server.level();
        GearBuild design = ModularStacks.build(specimen);
        GearBuild pinned = design;
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet())
            pinned = pinned.with(e.getKey(), e.getValue().stream().filter(f -> f.held().isEmpty()).toList());
        var figures = ToolDesigns.predict(pinned, EngineeringAssembly.types(level), ClientMaterials.on(level));
        List<ItemStack> parts = ModularRework.dismantle(specimen, ClientMaterials.on(level), EngineeringAssembly.types(level), 0f);
        unload(server, specimen);
        table.setItem(EngineeringTableBlockEntity.BLANK, ModularBlueprints.sheet(pinned, figures.orElse(null)));
        table.setItem(EngineeringTableBlockEntity.SPECIMEN, ItemStack.EMPTY);
        parts.forEach(p -> server.getInventory().placeItemBackInInventory(p));
        wear(table);
        HudReadoutPayload.send(server, Component.translatable("message.feedback.plan.measured"), 60);
        return Outcome.of(WRITTEN);
    }
}
