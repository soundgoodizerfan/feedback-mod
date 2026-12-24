// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.modular.attunement.EchoKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.EdgeKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.WagerKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHafted;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;


import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * The replaceable head of a Mechanical Hammer or Press (machine shop spec 2.5): the part that wears, and the
 * part whose material and shape set the strength of the blow. The machine body does neither.
 *
 * <h2>Condition lives on the stack</h2>
 * As the Lathe's tool bit does ({@code FDataComponents#TOOL_CONDITION}), so swapping in a fresh head resets the
 * machine's wear and a worn head carries its wear to another machine. Absent means new.
 */
public final class HeadSlot {

    private ItemStack head = ItemStack.EMPTY;
    /** The levels the head's twisted words act at on this machine now, as the last aura read left them; not kept across a reload. */
    private java.util.Map<String, Integer> twisted = java.util.Map.of();

    public void twisted(java.util.Map<String, Integer> levels) {
        twisted = levels;
    }

    /** The levels of every kind on the head as it acts now. */
    public java.util.Map<String, Integer> levels() {
        var out = MachineKinds.levels(head);
        twisted.forEach((kind, n) -> out.merge(kind, n, Integer::sum));
        return out;
    }

    /** What the head's edge and padding make of its blow now. */
    public float blowShare() {
        return EdgeKinds.headBlow(levels());
    }

    public ItemStack get() {
        return head;
    }

    public boolean isEmpty() {
        return head.isEmpty();
    }

    /** Whether {@code stack} is a loose hammer head part: the head a Hammer, Press, Pivot Mast or crush head takes, with no handle. */
    public static boolean takes(ItemStack stack) {
        return stack.getItem() instanceof ModularPartItem && stack.has(FModular.FILL.get())
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(HEAD_PART);
    }

    private static final ResourceLocation HEAD_PART = Feedback.id("hammer_head");
    private static final ResourceLocation HAFTED = Feedback.id("hafted_tool");

    /** Seats one of {@code in}, taking it off the stack, and returns the head it replaces (empty if none). */
    public ItemStack swap(ItemStack in) {
        ItemStack out = part();
        head = mounted(in.split(1));
        twisted = java.util.Map.of();
        return out;
    }

    public ItemStack take() {
        ItemStack out = part();
        head = ItemStack.EMPTY;
        twisted = java.util.Map.of();
        return out;
    }

    /** The seated head as the player holds it: a hammer head is the loose part again, a machine head the item it is. */
    public ItemStack part() {
        GearBuild design = head.getItem() instanceof ModularHafted ? ModularStacks.build(head) : null;
        GearBuild.Fill h = design == null || design.fill("haft") != null ? null : design.fill("head");
        if (h == null)
            return head;
        ItemStack out = new ItemStack(BuiltInRegistries.ITEM.get(HEAD_PART));
        out.set(FModular.FILL.get(), h);
        copy(FDataComponents.TOOL_CONDITION.get(), head, out);
        copy(FDataComponents.MAX_CONDITION.get(), head, out);
        return out;
    }

    private static <T> void copy(net.minecraft.core.component.DataComponentType<T> type, ItemStack from, ItemStack to) {
        T value = from.get(type);
        if (value != null)
            to.set(type, value);
    }

    /**
     * A loose hammer head as the machine runs it: a hafted hammer plan holding only that head (the one tool that stands with no haft,
     * {@code ModularBake#needsHaft}), so its blow, wear, attunements and welds are read the way any hammer's are. Anything else as it is.
     */
    private static ItemStack mounted(ItemStack in) {
        if (!takes(in))
            return in;
        GearBuild.Fill made = in.get(FModular.FILL.get());
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        GearBuild design = new GearBuild(HAFTED, java.util.Map.of("head", java.util.List.of(made)));
        ItemStack out = ModularStacks.blank(design.type()).orElse(ItemStack.EMPTY);
        if (out.isEmpty() || !ModularStacks.assemble(out, design, materials))
            return in;
        copy(FDataComponents.TOOL_CONDITION.get(), in, out);
        copy(FDataComponents.MAX_CONDITION.get(), in, out);
        return out;
    }

    /** How sound the head is; a machine with none reads as new, so nothing to hit with never shows as worn. */
    public float condition() {
        return head.isEmpty() ? 1f : head.getOrDefault(FDataComponents.TOOL_CONDITION.get(), 1f);
    }

    /** The most St a blow can carry now: the head's baked ceiling, less what wear has cost. Zero with no head. */
    public St ceiling() {
        float blow = head.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead
                ? io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead.ceiling(head) : ModularHandTool.blow(head);
        return new St(blow * blowShare() * condition());
    }

    /** The hardness of a machine head's edge as built, wear not taken off; zero with no head or one that carries none. */
    public St hardness() {
        return new St(io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead.hardness(head));
    }

    /**
     * The St of one stroke: the ceiling, as a coin flip if the head carries {@code gamble} (double or a stroke that does nothing) and
     * repeated a beat later at a share if it carries {@code echo_blow}. Used where a machine strikes once per stroke.
     */
    public St stroke(net.minecraft.util.RandomSource random) {
        float st = ceiling().value();
        if (st <= 0f)
            return ceiling();
        st *= EchoKinds.strokeShare(head) * WagerKinds.strokeCoin(head, random);
        return new St(st);
    }

    /** The stroke the lagging head holds back, and the game time it was struck. Not kept across a reload. */
    private float lagBank;
    private long lagAt;

    /**
     * One stroke of a placed machine's head: {@link #stroke(RandomSource)} times what its pack and lone make of the machines beside it. A head with
     * {@code lag_blow} lands each stroke one stroke late (the first lands nothing, one held longer than a few seconds is lost); a head with
     * {@code pulse} charges a jar or battery beside the machine, one with {@code sense} says how hard the stroke was.
     */
    public St stroke(net.minecraft.util.RandomSource random, net.minecraft.world.level.block.entity.BlockEntity at) {
        float st = stroke(random).value();
        if (st <= 0f || at == null || at.getLevel() == null)
            return new St(st);
        net.minecraft.world.level.Level level = at.getLevel();
        st *= io.github.soundgoodizerfan.feedback.modular.attunement.PackKinds.strokeShare(head, at);
        if (io.github.soundgoodizerfan.feedback.modular.attunement.EchoKinds.lagLevel(head) > 0) {
            long now = level.getGameTime();
            float held = now - lagAt <= io.github.soundgoodizerfan.feedback.modular.attunement.EchoKinds.LAG_WINDOW ? lagBank : 0f;
            lagBank = st;
            lagAt = now;
            st = held;
        }
        var levels = levels();
        // A motor head draws charge from a jar or battery beside the machine for a harder stroke while it lasts.
        st *= io.github.soundgoodizerfan.feedback.modular.attunement.PiezoKinds.boost(level, at.getBlockPos(), levels);
        io.github.soundgoodizerfan.feedback.modular.attunement.PiezoKinds.strain(level, at.getBlockPos(), levels);
        return new St(st);
    }

    /**
     * The head absorbs {@code stAbsorbed}: condition falls toward {@code floor} and never past it.
     *
     * @return whether the condition band changed, so the machine should sync.
     */
    public boolean wear(float stAbsorbed, float perSt, float floor) {
        if (head.isEmpty() || stAbsorbed <= 0)
            return false;
        int before = FTuning.conditionBand(condition());
        // A soaking head turns some of the wear away, as it does on a tool; a machine head's own edge toughness, durability, mass and
        // corrosion resistance scale what each unit of misuse costs it (HeadWear).
        head.set(FDataComponents.TOOL_CONDITION.get(), Math.max(floor,
                condition() - stAbsorbed * perSt * MachineKinds.wearShare(head) * io.github.soundgoodizerfan.feedback.modular.bake.HeadWear.factor(head)));
        return FTuning.conditionBand(condition()) != before;
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Head", head.saveOptional(registries));
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        head = ItemStack.parseOptional(registries, tag.getCompound("Head"));
        twisted = java.util.Map.of();
    }
}
