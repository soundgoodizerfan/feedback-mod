// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.fitting.mount.Mount;
import io.github.soundgoodizerfan.feedback.fitting.mount.Mountable;
import io.github.soundgoodizerfan.feedback.machine.WorkpieceHolder;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.machine.Wearing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Turns "kinda flattened" into a figure.
 *
 * <h2>An instrument that refines rather than reveals</h2>
 * The player could always see a workpiece flattening — beat 1 deliberately ships no measuring
 * tool, because eyes are sufficient for *avoiding* scrap. What eyes cannot do is <em>aim</em>.
 * <p>
 * Calipers exist because of the overrun band: foil is a genuinely useful material sitting in a
 * narrow window past plate, and hitting that window on purpose every time is the first thing in
 * the game that needs a number rather than a glance. So this is a yield technology and not a key
 * (§7). It unlocks nothing. It improves a conversion ratio, which is why anyone buys it.
 * <p>
 * It matters that this is the weaker of the slice's two instruments and arrives first. When the
 * thermometer turns up it will reveal a quantity the player cannot perceive at all, which is a
 * much larger event — and it lands harder because calipers already taught what an instrument is
 * for.
 *
 * <h2>Why holding it is enough — for an item</h2>
 * No right-click to read a workpiece. Applying calipers is a real action, but on something the
 * player is already holding it is a keystroke with no decision inside it, and §3 cuts mechanics
 * that are real, well-precedented and simply not fun. Holding them is the same information at the
 * same price.
 * <p>
 * <b>That argument is about items and does not extend to machines.</b> Reading a machine's wear
 * means getting down and putting the instrument on it, and a running hammer cannot be measured --
 * so the reading costs a stopped line, and there is a genuine decision in whether to pay it (§5).
 * The rule §8 states is about price rather than object: <em>a reading is passive when taking it
 * is free, and an action when taking it costs something.</em> One instrument, both behaviours,
 * and it is the same measurement either way -- a mushroomed head is a piece of metal that has
 * deformed, which is what calipers were already for.
 */
public class CalipersItem extends Item implements Mountable {

    public CalipersItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canRead(Quantity quantity) {
        return quantity == Quantity.WORK || quantity == Quantity.CONDITION || quantity == Quantity.LENGTH;
    }

    /** Held against a made item in the other hand: stamps its axes and fit on it, exact. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        return io.github.soundgoodizerfan.feedback.modular.bench.Measured.apply(io.github.soundgoodizerfan.feedback.modular.bench.Measured.Kind.CALIPERS, level, player, hand);
    }

    @Override
    public float resolution(Quantity quantity) {
        return switch (quantity) {
            case CONDITION -> ItemTuning.CALIPERS_RESOLUTION_CONDITION;
            case LENGTH -> ItemTuning.CALIPERS_RESOLUTION_MM;
            default -> 1f;   // Wu is whole numbers; there is nothing finer to resolve.
        };
    }

    /**
     * Puts the calipers on a machine.
     *
     * <h3>Why this runs before the block gets the click</h3>
     * NeoForge's {@code onItemUseFirst} is called ahead of any block interaction, which is the
     * only seam that works here: a hammer's own right-click accepts whatever is held as a
     * workpiece, so without this the first thing a player measuring a hammer would do is forge
     * their calipers into a plate. Taking the click here also means no machine block needs to know
     * that instruments exist -- a second wearing machine costs nothing.
     *
     * <h3>Server-side, and that is not a formality</h3>
     * Condition is only synced to the client when the <em>adjective</em> would change, because
     * wear happens blow by blow and a packet per blow would say nothing new. So the client's copy
     * is stale by up to a whole band, and a five-per-cent reading taken from it would be fiction.
     * The figure is read where it is true.
     */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockEntity(context.getClickedPos()) instanceof Wearing machine))
            return InteractionResult.PASS;

        if (!level.isClientSide)
            read(player, context.getClickedPos(), machine);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The reading, or the reason there isn't one.
     *
     * <h3>The refusal is the price, and the price is the point</h3>
     * A running machine cannot be measured, so the figure costs a stopped line and there is a real
     * decision in whether to pay it (§5). A player who would rather keep producing declines to
     * know -- and that is the general rule §8 states: <em>a reading is passive when taking it is
     * free, and an action when taking it costs something.</em>
     */
    private void read(Player player, net.minecraft.core.BlockPos pos, Wearing machine) {
        if (machine.isRunning()) {
            io.github.soundgoodizerfan.feedback.net.AimPayloads.read(player, pos, this, Component.translatable("feedback.readout.condition.running").withStyle(ChatFormatting.RED));
            return;
        }

        float shown = Instruments.quantise(machine.getCondition(), resolution(Quantity.CONDITION));
        io.github.soundgoodizerfan.feedback.net.AimPayloads.dial(player, pos, this, Component.translatable("feedback.readout.condition.figure", Math.round(shown * 100)),
                Quantity.CONDITION, shown);
    }

    @Override
    public Component label() {
        return Component.translatable("feedback.instrument.calipers");
    }

    // --- mounted --------------------------------------------------------------------------------

    @Override
    public boolean reads(Mount mount, Quantity quantity) {
        return quantity == Quantity.WORK ? mount.find(WorkpieceHolder.class) != null
                : quantity == Quantity.CONDITION && mount.find(Wearing.class) != null;
    }

    /**
     * On a station, the work beaten into the piece on it: it moves only on a stroke, so what is read is always the head at rest. A
     * machine's condition is taken only while it stands still, and held while it runs.
     */
    @Override
    public float truth(Mount mount, Quantity quantity, int channel) {
        if (quantity == Quantity.WORK)
            return Station.work(mount);
        Wearing machine = mount.find(Wearing.class);
        if (machine == null)
            return Float.NaN;
        if (!machine.isRunning())
            return machine.getCondition();
        Float last = mount.memory(Float.class);
        return last == null ? Float.NaN : last;
    }

    @Override
    public int samplePeriod() {
        return ItemTuning.CALIPERS_MOUNTED_PERIOD_TICKS;
    }

    @Override
    public void sample(Mount mount) {
        Wearing machine = mount.find(Wearing.class);
        if (machine != null && !machine.isRunning())
            mount.remember(machine.getCondition());
    }
}
