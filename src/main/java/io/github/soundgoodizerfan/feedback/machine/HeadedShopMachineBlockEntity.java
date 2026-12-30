// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A machine-shop machine whose work is a replaceable head's (the Press, Rolling Mill, Wire Drawer, Lathe, Drill
 * Press, Grinding Wheel): the head carries the condition, a stroke that lands nothing wears the head and not the
 * body, and with no head the machine does nothing and wears nothing. Seating and removal are the blocks'.
 */
public abstract class HeadedShopMachineBlockEntity extends ShopMachineBlockEntity implements Headed {

    private final HeadSlot head = new HeadSlot();
    /** An optional circuit on a machine whose output can spoil ({@link #takesCircuit}): its noise cuts the chance a stroke spoils the work. The machine works without one, as it always did. */
    private final CircuitSlot circuit = new CircuitSlot();

    /** Whether this machine has a circuit slot: the ones whose strokes can ruin the workpiece (the Wire Drawer, the Drill Press). */
    protected boolean takesCircuit() {
        return false;
    }

    public CircuitSlot circuit() {
        return circuit;
    }

    /** The scale on this machine's chance of spoiling a stroke: 1 with no circuit, down to {@code 1 - CIRCUIT_ACCURACY_CUT} for a silent one. */
    protected float spoilFactor() {
        return level == null ? 1f : circuit.oddsFactor(level);
    }

    /** The die seated beside the head, if any: an item of a die family ({@link io.github.soundgoodizerfan.feedback.process.Dies}) that picks which of the steps sharing an input this machine's operation takes. */
    private ItemStack die = ItemStack.EMPTY;

    protected HeadedShopMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack getDie() {
        return die;
    }

    /** The die family the machine works through for {@code workpiece}: the seated die's, or none (the plain route). */
    protected String dieFamily(ItemStack workpiece) {
        return die.isEmpty() || level == null ? "" : io.github.soundgoodizerfan.feedback.process.Dies.family(die, level);
    }

    /** Whether a seated die stops the work: worn out, or softer than the piece, so it cannot hold it. */
    protected boolean dieBlocks(ItemStack workpiece) {
        return !die.isEmpty() && level != null && !io.github.soundgoodizerfan.feedback.process.Dies.holds(die, workpiece, level);
    }

    /** One finished piece wore the die a point. */
    protected void wearDie() {
        if (die.isEmpty())
            return;
        io.github.soundgoodizerfan.feedback.process.Dies.wear(die);
        sync();
    }

    @Override
    public HeadSlot getHead() {
        return head;
    }

    /** The modular type id of the head this machine takes (a roll, a wire die...); null for one that takes a hand-hammer head. */
    public String headKind() {
        return null;
    }

    /** Whether {@code stack} is a machine head this machine seats: its {@link #headKind}, unless it takes more than one. */
    protected boolean takesHead(ItemStack stack) {
        String kind = headKind();
        return kind != null && io.github.soundgoodizerfan.feedback.modular.item.ModularMachineHead.is(stack, kind);
    }

    /**
     * A player right-clicks with {@code stack}: if it is this machine's kind of head it is seated and the one it
     * replaces comes back to the player. Returns whether it was a head.
     */
    public boolean tryHead(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (takesCircuit() && CircuitSlot.accepts(stack)) {
            if (!player.level().isClientSide) {
                give(player, circuit.seat(stack));
                sync();
            }
            return true;
        }
        if (tryDie(player, stack))
            return true;
        if (!takesHead(stack))
            return false;
        if (!player.level().isClientSide)
            give(player, seatHead(stack));
        return true;
    }

    /** Whether {@code stack} seats as this machine's die: any die family's, unless the machine takes more. */
    protected boolean takesDie(ItemStack stack, net.minecraft.world.level.Level level) {
        return io.github.soundgoodizerfan.feedback.process.Dies.is(stack, level);
    }

    /** A player right-clicks with {@code stack}: a die of any family is seated and the one it replaces comes back. Returns whether it was a die. */
    public boolean tryDie(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (!takesDie(stack, player.level()))
            return false;
        if (!player.level().isClientSide) {
            ItemStack old = die;
            die = stack.split(1);
            give(player, old);
            sync();
        }
        return true;
    }

    /** Takes the seated die out (empty if none). */
    public ItemStack removeDie() {
        ItemStack out = die;
        die = ItemStack.EMPTY;
        sync();
        return out;
    }

    /** The empty-handed take-out once the workpiece is out: the die, then the head, then the circuit. */
    public void giveHead(net.minecraft.world.entity.player.Player player) {
        if (!die.isEmpty()) {
            give(player, die);
            die = ItemStack.EMPTY;
            sync();
            return;
        }
        give(player, getHead().isEmpty() ? circuit.take() : removeHead());
    }

    public static void give(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (stack.isEmpty())
            return;
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    /** Seats one of {@code stack}; the head it replaces comes back. */
    public ItemStack seatHead(ItemStack stack) {
        ItemStack old = head.swap(stack);
        sync();
        return old;
    }

    public ItemStack removeHead() {
        ItemStack taken = head.take();
        sync();
        return taken;
    }

    @Override
    public float getCondition() {
        return head.condition();
    }

    @Override
    protected void wear(float stAbsorbed) {
        if (stAbsorbed <= 0)
            return;
        setChanged();
        if (head.wear(stAbsorbed, MachineTuning.SHOP_MACHINE_WEAR_PER_ST, MachineTuning.SHOP_MACHINE_CONDITION_FLOOR))
            sync();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        head.save(tag, registries);
        circuit.save(tag, registries);
        tag.put("Die", die.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        head.load(tag, registries);
        circuit.load(tag, registries);
        die = ItemStack.parseOptional(registries, tag.getCompound("Die"));
    }
}
