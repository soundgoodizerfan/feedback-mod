// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemStackedOnOtherEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The temperature of a loose workpiece -- in a machine, in a chest, in your hand, on the floor.
 *
 * <h2>Nothing here is ticked, and that is the whole design</h2>
 * Philosophy 9 says a heated item is hot <em>wherever it is</em>, cooling towards ambient in hand,
 * in a chest, in transit. Taking that literally rules out the obvious implementation. Items are
 * ticked only in a player's inventory and as dropped entities; a chest is not ticked, a hopper's
 * contents are not ticked, and an item passing through somebody else's pipe is certainly not. Any
 * scheme that cools by ticking has a list of places where heat quietly stops mattering, and the
 * player will find that list.
 * <p>
 * So a stack does not store its current temperature. It stores the temperature it was last
 * <em>set</em> to and the game tick that happened on, and the current figure is computed from
 * those whenever anybody asks. Decay is closed-form, so one evaluation is exact however long the
 * gap was, and "wherever it is" needs no enumerating: an ingot in an unloaded chunk, in a dropped
 * stack, or in a mod we have never heard of cools correctly because nothing had to remember to
 * cool it.
 *
 * <h2>Confirmed rather than invented</h2>
 * TerraFirmaCraft stores {@code (capacity, lastTemperature, lastTick)} on its own heat component
 * for exactly this reason. That is convergence on the one approach the problem admits, and it is
 * worth knowing the shape is load-tested rather than clever. Its licence means the code could not
 * have been borrowed even if we had wanted to -- see THIRD-PARTY-LICENSES.md.
 *
 * <h2>The stacking consequence, which is a feature</h2>
 * Components are part of a stack's identity, so two ingots heated at the same instant to the same
 * temperature merge and two heated a minute apart do not. That is correct -- they are not the same
 * object any more -- and it is why {@link #settle} matters: once a workpiece is close enough to
 * ambient its components are dropped entirely, so it becomes byte-identical to one that was never
 * heated and the player's chest does not fill with piles of one.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ItemHeat {

    private ItemHeat() {
    }

    /**
     * An item that sheds heat at a rate of its own, not the loose workpiece's: a gun is thousands
     * of Work per Tu of metal, so a heavy barrel cools slowly where an ingot would not. Asked of
     * the stack's item, so {@link #get} stays the one place a temperature is read -- an
     * instrument and the item's own logic agree because there is no second reading.
     */
    public interface Cooling {
        TuRate coolingRate(ItemStack stack);

        /** A heat the stack never drops under (a skewer of blaze rod holds its dish warm), or null for none. */
        default Tu holdsAt(ItemStack stack) {
            return null;
        }
    }

    /**
     * How fast a loose stack sheds heat: its item's own say, else its material's {@code thermal.cooling_rate} (derived from
     * conductivity, density and specific heat), else the stock rate for anything that is no material.
     */
    public static TuRate coolingRate(ItemStack stack) {
        if (stack.getItem() instanceof Cooling c)
            return c.coolingRate(stack);
        // Food changes temperature by what it weighs thermally, not at the stock workpiece rate: one global room trade over its own mass (never faster than stock).
        if (stack.has(net.minecraft.core.component.DataComponents.FOOD)) {
            float mass = Contents.mass(stack).workPerTu();
            if (mass > 0f)
                return new TuRate(Math.min(ThermalTuning.ITEM_COOLING_TU_PER_TICK.tuPerTick(), ThermalTuning.FOOD_ROOM_TRADE_WORK_PER_TICK / mass));
        }
        return io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(stack)
                .map(l -> l.material().looseCooling()).orElse(ThermalTuning.ITEM_COOLING_TU_PER_TICK);
    }

    /** The reading over which a stack counts as hot in this level's rooms. */
    public static float warmLine(Level level) {
        return ThermalTuning.warmLine(AmbientTable.at(level)).value();
    }

    /** Stamp a stack as being at this temperature, now. */
    public static void set(ItemStack stack, Tu tu, Level level) {
        // What it cooked on its old stamp is counted before the stamp is overwritten.
        LooseCooking.bank(stack, level);
        stamp(stack, tu, level);
        if (!level.isClientSide)
            io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.coatBurn(stack, tu.value());
    }

    /** As {@link #set}, for a stack a vessel holds: it is still inside, so no air reaches its coat (the vessel's own tick answers an open one). */
    public static void setHeld(ItemStack stack, Tu tu, Level level) {
        LooseCooking.bank(stack, level);
        stamp(stack, tu, level);
    }

    /** As {@link #set}, for a machine that runs the cooking itself while it holds the stack: nothing is counted loose over the same ticks. */
    public static void setWorked(ItemStack stack, Tu tu, Level level) {
        stack.remove(FDataComponents.LOOSE_COOK.get());
        stamp(stack, tu, level);
    }

    /** A stack going into a machine that cooks it: what it cooked loose is counted, and the stamp dropped so those ticks end there. */
    public static void enter(ItemStack stack, Level level) {
        LooseCooking.bank(stack, level);
        clear(stack);
    }

    private static void stamp(ItemStack stack, Tu tu, Level level) {
        // A two-metal join is worked by the swing, so it hears where the stack was before this stamp.
        if (!level.isClientSide && stack.has(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get()))
            io.github.soundgoodizerfan.feedback.modular.item.BondStrain.heated(stack,
                    stack.has(FDataComponents.TEMPERATURE.get()) ? get(stack, level).value() : AmbientTable.at(level).value(), tu.value());
        // A stamp holds below the room too (a chilled drink, a frozen cut): it is cleared only when it is within COLD_EPS of the room or no hotter than the warm line.
        float room = AmbientTable.at(level).value();
        if (tu.value() <= warmLine(level) && tu.value() >= room - COLD_EPS) {
            clear(stack);
            return;
        }
        stack.set(FDataComponents.TEMPERATURE.get(), tu.value());
        stack.set(FDataComponents.HEATED_AT.get(), level.getGameTime());
        io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.eraseIfOverheated(stack, tu, level);
        io.github.soundgoodizerfan.feedback.process.WorkHardening.annealIfHot(stack, tu, level);
    }

    public static void clear(ItemStack stack) {
        stack.remove(FDataComponents.TEMPERATURE.get());
        stack.remove(FDataComponents.HEATED_AT.get());
        // A hold left part done slips away with the heat, and the stack stacks with its twins again; a finished one waits to be handled.
        var cook = stack.get(FDataComponents.LOOSE_COOK.get());
        if (cook != null && cook.done() < 1f)
            stack.remove(FDataComponents.LOOSE_COOK.get());
    }

    /** How far under the room a stamp must be to be kept: a stack nearer the room than this has nothing to say. */
    public static final float COLD_EPS = 0.5f;

    /** Whether this stack is colder than the room by more than {@link #COLD_EPS} (held cold, not yet warmed back). */
    public static boolean isChilled(ItemStack stack, Level level) {
        return tracked(stack, level) && get(stack, level).value() < AmbientTable.at(level).value() - COLD_EPS;
    }

    /** What this stack is at right now, having cooled (or, under the room, warmed) since it was stamped. */
    public static Tu get(ItemStack stack, Level level) {
        // A stack still in its heater has no stamp yet; its holder's screen says what it is at.
        Tu live = LiveHeat.of(stack, level);
        if (live != null)
            return live;
        // The component is a Float, and reading it boxes. That is the wire format's doing rather
        // than this package's, and it is a far bigger allocation than any unit wrapper.
        Float stamped = stack.get(FDataComponents.TEMPERATURE.get());
        Tu floor = stack.getItem() instanceof Cooling hold ? hold.holdsAt(stack) : null;
        if (stamped == null)
            return floor != null ? floor : AmbientTable.at(level);
        long at = stack.getOrDefault(FDataComponents.HEATED_AT.get(), level.getGameTime());
        float elapsed = Math.max(0, level.getGameTime() - at);
        TuRate rate = coolingRate(stack);
        Tu cooled = Heat.cooled(new Tu(stamped), elapsed, rate, AmbientTable.at(level));
        return floor != null && floor.value() > cooled.value() ? floor : cooled;
    }

    /**
     * What a skill that reads "a hot held item" feels: the stack's real temperature, or the standing heat of an
     * attuned Heat+ edge if that is hotter. The attunement is part of the item, so it never cools.
     */
    public static Tu felt(ItemStack stack, Level level) {
        Tu real = get(stack, level);
        Tu edge = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularItem
                ? io.github.soundgoodizerfan.feedback.modular.attunement.HeatKinds.edgeTu(stack) : null;
        return edge != null && edge.value() > real.value() ? edge : real;
    }

    /**
     * What a skill that excludes guns feels: a gun's barrel heat is its own business, so a gun counts only through its
     * Heat+ edge (null if none); anything else is {@link #felt}, or null if not hot.
     */
    public static Tu feltNoBarrel(ItemStack stack, Level level) {
        Tu t = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.GunItem
                ? io.github.soundgoodizerfan.feedback.modular.attunement.HeatKinds.edgeTu(stack) : felt(stack, level);
        return t != null && t.value() > warmLine(level) ? t : null;
    }

    /** {@link #isHot} counting a Heat+ edge. */
    public static boolean isHotFelt(ItemStack stack, Level level) {
        return felt(stack, level).value() > warmLine(level);
    }

    /** A skill spends heat: only the real temperature falls (never below ambient); an attuned edge is not used up. */
    public static void drain(ItemStack stack, Level level, float amount) {
        if (!isHot(stack, level))
            return;
        set(stack, new Tu(Math.max(AmbientTable.at(level).value(), get(stack, level).value() - amount)), level);
    }

    /** Whether this stack has a temperature of its own to read: stamped, or (on the client) shown by the heater holding it. */
    public static boolean tracked(ItemStack stack, Level level) {
        return stack.has(FDataComponents.TEMPERATURE.get()) || LiveHeat.of(stack, level) != null;
    }

    public static boolean isHot(ItemStack stack, Level level) {
        return tracked(stack, level) && get(stack, level).value() > warmLine(level);
    }

    /**
     * Drop the heat components once a stack has cooled to nothing worth describing.
     * <p>
     * Called wherever a stack passes through our hands anyway -- a machine inserting or ejecting
     * one. There is deliberately no sweep looking for cold stacks to tidy: a stale component is
     * harmless, reads correctly if anybody asks, and clears itself the next time the item is
     * touched by anything of ours.
     */
    public static void settle(ItemStack stack, Level level) {
        // A rod that stores heat keeps its stamp when it goes cold: the stamp is how a spent rod is told from one fresh from the world.
        if (stack.has(FDataComponents.TEMPERATURE.get()) && !stack.is(io.github.soundgoodizerfan.feedback.registry.FTags.CHARGED_RODS)
                && get(stack, level).value() <= warmLine(level) && !isChilled(stack, level)) {
            io.github.soundgoodizerfan.feedback.process.LooseCooking.bank(stack, level);
            clear(stack);
        }
    }

    /**
     * Settles what a player carries, once a second. A stamp left on a stack that has since gone cold
     * keeps it from merging with its twins (charcoal drawn from a campfire, ingots taken a click
     * apart) until something happens to touch it, and nothing does in a pocket. Only the player's own
     * inventory is swept: chests and pipes settle when a machine of ours handles the stack.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide || (player.tickCount + player.getId()) % 20 != 0)
            return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            var cooked = io.github.soundgoodizerfan.feedback.process.LooseCooking.apply(stack, player.level());
            if (cooked.get(0) != stack) {
                inventory.setItem(i, cooked.get(0));
                for (int extra = 1; extra < cooked.size(); extra++)
                    if (!inventory.add(cooked.get(extra)))
                        player.drop(cooked.get(extra), false);
            } else if (stack.has(FDataComponents.TEMPERATURE.get()))
                settle(stack, player.level());
        }
        // An open chest is being handled: what finished in it changes while the player looks.
        for (var slot : player.containerMenu.slots) {
            if (slot.container == inventory)
                continue;
            ItemStack stack = slot.getItem();
            var cooked = io.github.soundgoodizerfan.feedback.process.LooseCooking.apply(stack, player.level());
            if (cooked.size() == 1 && cooked.get(0) != stack && slot.mayPlace(cooked.get(0))
                    && cooked.get(0).getCount() <= slot.getMaxStackSize(cooked.get(0)))
                slot.set(cooked.get(0));
        }
    }

    /**
     * Bring two stacks of one item to their count-weighted mean temperature, stamped on this tick,
     * so they carry identical components and merge. Ingots taken from a heater one click at a time
     * differ by the ticks between clicks (1.5 Tu each), and no rounding can make that go away; a
     * bench that wants them as one pile blends them instead. Heat is conserved: the mean of equal
     * pieces, so nothing is made hotter or colder for free, only equalised as touching metal would.
     */
    public static void blend(ItemStack a, ItemStack b, Level level) {
        if (a.isEmpty() || b.isEmpty() || !ItemStack.isSameItem(a, b) || (!isHot(a, level) && !isHot(b, level)))
            return;
        LooseCooking.level(a, b, level);
        float mean = (get(a, level).value() * a.getCount() + get(b, level).value() * b.getCount()) / (a.getCount() + b.getCount());
        set(a, new Tu(mean), level);
        set(b, new Tu(mean), level);
    }

    /**
     * The gesture: right-click a held stack onto a slot of the same item that differs only in heat, in any container, and
     * they blend and merge into the slot (as much as fits). Fires on both sides, so the client predicts what the server does.
     * Left-click stays vanilla. Done as a deliberate act, like a Bundle, so heat is never averaged behind the player's back.
     */
    @SubscribeEvent
    public static void onStackedOnOther(ItemStackedOnOtherEvent event) {
        ItemStack held = event.getCarriedItem();
        ItemStack onto = event.getStackedOnItem();
        var slot = event.getSlot();
        int room = onto.isEmpty() ? 0 : Math.min(slot.getMaxStackSize(onto), onto.getMaxStackSize()) - onto.getCount();
        if (event.getClickAction() != ClickAction.SECONDARY || held.isEmpty() || room <= 0 || !ItemStack.isSameItem(held, onto)
                || (!held.has(FDataComponents.TEMPERATURE.get()) && !onto.has(FDataComponents.TEMPERATURE.get()))
                || ItemStack.isSameItemSameComponents(held, onto) || !slot.mayPlace(held))
            return;
        // Same item and components bar the heat stamp, or it is a different workpiece and vanilla's rules stand.
        ItemStack a = held.copy();
        ItemStack b = onto.copy();
        clear(a);
        clear(b);
        a.remove(FDataComponents.LOOSE_COOK.get());
        b.remove(FDataComponents.LOOSE_COOK.get());
        if (!ItemStack.isSameItemSameComponents(a, b))
            return;
        var level = event.getPlayer().level();
        blend(held, onto, level);
        if (!ItemStack.isSameItemSameComponents(held, onto))
            return; // settled to cold on one side only; leave it to vanilla
        int moved = Math.min(room, held.getCount());
        onto.grow(moved);
        held.shrink(moved);
        slot.setChanged();
        event.setCanceled(true);
    }
}
