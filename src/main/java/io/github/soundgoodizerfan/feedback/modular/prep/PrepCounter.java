// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the Prep Table's counter does on the server: the board of food pieces and the games (cut, knead) played on them. The menu
 * ({@link PartBenchMenu}) owns the slots and routes the buttons; this holds the rules, so every move of an item is decided here, once.
 *
 * <p><b>The board.</b> {@link PrepTableBlockEntity#BOARD_SLOTS} cells, each one stack of food of one kind and state (stacks that differ in
 * state or cut do not merge, as anywhere else). Items only ever cross by a button the server validates: nothing is in flight between the
 * inventory and the board, so closing the screen, losing the connection or a full inventory cannot lose or double an item. Each move
 * takes from one place and puts in another inside one call, and refuses before it starts when the far side has no room (a food is never
 * dropped on the floor to make a move work).
 *
 * <p><b>The games.</b> The begin of a cut or a knead ({@link PrepWork}, {@link Kneading}) is noted with the board cell it is played on; the
 * result is graded again here from the stack as it is now, refused when it came faster than the play could run or when the piece is no longer
 * what the game began on. Foods on the board keep their word for later: the cut or knead grade is not announced when the game ends but when
 * the piece leaves the board for the inventory ({@link #word}).
 */
public final class PrepCounter {

    /** Games: the cut and the knead; {@code CANCEL} lets go of the game in play. */
    public static final int KIND_CUT = 0, KIND_KNEAD = 1, CANCEL = -1;
    /** The cell a lay names when it means "wherever it fits": a matching cell, then an empty one. */
    public static final int ANYWHERE = 7;

    private static final int BOARD = PrepTableBlockEntity.BOARD, CELLS = PrepTableBlockEntity.BOARD_SLOTS;

    /** What the counter needs of the menu that owns it: the level, the knife, and a word that the table changed. */
    public interface Host {
        Level level();

        /** Whether a hand knife is in the knife slot. */
        boolean knifeReady();

        ItemStack knife();

        /** The knife's accepted wear: one point. */
        void wearKnife();

        /** The table changed under the games: recompute the output and tell the client. */
        void changed();
    }

    private final Container table;
    private final Host host;

    // The game in play: which (CANCEL for none), on which cell, what its stack was, and when it began.
    private int kind = CANCEL, piece;
    private ItemStack snapshot = ItemStack.EMPTY;
    private long start;

    public PrepCounter(Container table, Host host) {
        this.table = table;
        this.host = host;
    }

    // --- the board ---------------------------------------------------------------------------------

    public static boolean isCell(int cell) {
        return cell >= 0 && cell < CELLS;
    }

    /** The stack on board cell {@code cell}. */
    public ItemStack cell(int cell) {
        return table.getItem(BOARD + cell);
    }

    /** Whether a game is being played on {@code cell}: its stack is the snapshot the finish will be checked against, so no move may touch it. */
    public boolean locked(int cell) {
        return kind != CANCEL && piece == cell;
    }

    /** Whether {@code stack} may lie on the board: a food (not a seasoning, a dish or a container part), as the cut and the knead take it. */
    public static boolean laysDown(Level level, ItemStack stack) {
        return !stack.isEmpty() && Cooking.find(level, stack).isPresent() && !PartBenchMenu.isSeasoning(level, stack)
                && !PartBenchMenu.isDish(stack) && !stack.has(FModular.FILL.get());
    }

    /**
     * Lay food from inventory slot {@code src} on the board: {@code n} items of its stack (all of it, or one) onto {@code cell}, or
     * {@link #ANYWHERE}. Only what fits goes (a cell holds one stack of one kind up to the item's stack size); the rest stays where it was.
     * The board gets the items before the slot gives them up, in one call, so nothing is lost or doubled. False when nothing moved.
     */
    public boolean lay(ServerPlayer player, Slot src, int cell, int n) {
        ItemStack held = src.getItem();
        if (held.isEmpty() || !src.mayPickup(player))
            return false;
        int moved = layIn(held, cell, n);
        if (moved <= 0)
            return false;
        held.shrink(moved);
        if (held.isEmpty())
            src.setByPlayer(ItemStack.EMPTY);
        else
            src.setChanged();
        return true;
    }

    /**
     * Put up to {@code n} items of {@code held} on the board (a cell, or {@link #ANYWHERE}) and return how many went; {@code held} itself is not
     * changed, its owner shrinks it by the result (a slot, or the stack on the cursor).
     */
    public int layIn(ItemStack held, int cell, int n) {
        if (held.isEmpty() || n < 1 || !laysDown(host.level(), held))
            return 0;
        if (cell != ANYWHERE && (!isCell(cell) || locked(cell)))
            return 0;
        ItemStack moving = held.copyWithCount(Math.min(n, held.getCount()));
        if (cell == ANYWHERE)
            return stash(moving);
        ItemStack in = cell(cell);
        if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, moving))
            return 0;
        int moved = Math.min(moving.getCount(), moving.getMaxStackSize() - in.getCount());
        if (moved <= 0)
            return 0;
        if (in.isEmpty())
            table.setItem(BOARD + cell, moving.copyWithCount(moved));
        else {
            in.grow(moved);
            table.setItem(BOARD + cell, in);
        }
        return moved;
    }

    /**
     * Move the stack on cell {@code from} to cell {@code to}: into an empty cell, onto a matching stack (what does not fit stays), else the two
     * swap. Refused when either cell has a game in play. One call, so nothing is lost or doubled.
     */
    public boolean moveCell(int from, int to) {
        if (!isCell(from) || !isCell(to) || from == to || locked(from) || locked(to) || cell(from).isEmpty())
            return false;
        ItemStack a = cell(from), b = cell(to);
        if (b.isEmpty()) {
            table.setItem(BOARD + to, a);
            table.setItem(BOARD + from, ItemStack.EMPTY);
        } else if (ItemStack.isSameItemSameComponents(a, b)) {
            int n = Math.min(a.getCount(), b.getMaxStackSize() - b.getCount());
            if (n <= 0)
                return false;
            b.grow(n);
            a.shrink(n);
            table.setItem(BOARD + to, b);
            table.setItem(BOARD + from, a.isEmpty() ? ItemStack.EMPTY : a);
        } else {
            table.setItem(BOARD + to, a);
            table.setItem(BOARD + from, b);
        }
        return true;
    }

    /**
     * Put as much of {@code stack} on the board as fits: into cells already holding the same kind first, then empty ones. The stack is
     * shrunk by what went, which is returned. A cell with a game in play is skipped.
     */
    public int stash(ItemStack stack) {
        int moved = 0;
        for (int c = 0; c < CELLS && !stack.isEmpty(); c++) {
            ItemStack in = cell(c);
            if (in.isEmpty() || locked(c) || !ItemStack.isSameItemSameComponents(in, stack))
                continue;
            int n = Math.min(stack.getCount(), in.getMaxStackSize() - in.getCount());
            if (n > 0) {
                in.grow(n);
                stack.shrink(n);
                moved += n;
                table.setItem(BOARD + c, in);
            }
        }
        for (int c = 0; c < CELLS && !stack.isEmpty(); c++) {
            if (!cell(c).isEmpty() || locked(c))
                continue;
            int n = Math.min(stack.getCount(), stack.getMaxStackSize());
            table.setItem(BOARD + c, stack.copyWithCount(n));
            stack.shrink(n);
            moved += n;
        }
        return moved;
    }

    /** How many items of {@code stack} {@link #stash} would take now. */
    public int boardRoom(ItemStack stack) {
        int room = 0;
        for (int c = 0; c < CELLS; c++) {
            ItemStack in = cell(c);
            if (locked(c))
                continue;
            if (in.isEmpty())
                room += stack.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(in, stack))
                room += in.getMaxStackSize() - in.getCount();
        }
        return room;
    }

    /** How many items of {@code stack} the player's main inventory takes: counted by hand, because {@code Inventory#add} swallows what does not fit in creative. */
    public static int inventoryRoom(ServerPlayer player, ItemStack stack) {
        int room = 0;
        for (ItemStack s : player.getInventory().items)
            if (s.isEmpty())
                room += stack.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(s, stack))
                room += s.getMaxStackSize() - s.getCount();
        return room;
    }

    /**
     * Send a piece back to the inventory: all of its stack that fits (the rest stays on the board), and it says its word now. False when
     * nothing moved (an empty cell, a cell in play, a full inventory).
     */
    public boolean returnCell(ServerPlayer player, int cell) {
        if (!isCell(cell) || locked(cell) || cell(cell).isEmpty())
            return false;
        ItemStack in = cell(cell);
        int n = Math.min(in.getCount(), inventoryRoom(player, in));
        if (n < in.getCount())
            HudReadoutPayload.send(player, Component.translatable(n <= 0 ? "gui.feedback.prep_counter.no_room.inventory" : "gui.feedback.prep_counter.no_room.part"), 60);
        if (n <= 0)
            return false;
        ItemStack out = in.copyWithCount(n);
        in.shrink(n);
        table.setItem(BOARD + cell, in.isEmpty() ? ItemStack.EMPTY : in);
        // The room was counted above, so this puts all of it in a slot and drops nothing.
        player.getInventory().placeItemBackInInventory(out.copy());
        say(player, out);
        return true;
    }

    /**
     * Food with no cell of its own (what a cut left whole, or leftover stock from shaping): onto the board if it is a food that lies down and there is room,
     * else into the inventory, else refused. Checked as a whole before anything moves, so it is all or nothing. With {@code boardFirst}
     * false the inventory is tried first (stock a player had no reason to put on a counter).
     */
    public boolean giveBack(ServerPlayer player, ItemStack stack, boolean boardFirst) {
        if (!canGiveBack(player, stack))
            return false;
        ItemStack rest = stack.copy();
        if (boardFirst && laysDown(host.level(), rest) && boardRoom(rest) > 0)
            stash(rest);
        int fits = Math.min(rest.getCount(), inventoryRoom(player, rest));
        if (fits > 0) {
            ItemStack out = rest.copyWithCount(fits);
            player.getInventory().placeItemBackInInventory(out.copy());
            rest.shrink(fits);
            // What reaches the inventory leaves the board's secrecy, as with returnCell.
            say(player, out);
        }
        if (!rest.isEmpty())
            stash(rest);
        return rest.isEmpty();
    }

    /** Whether {@link #giveBack} would take all of {@code stack}: the board and the inventory together have room for every item. */
    public boolean canGiveBack(ServerPlayer player, ItemStack stack) {
        int onBoard = laysDown(host.level(), stack) ? boardRoom(stack) : 0;
        return onBoard + inventoryRoom(player, stack) >= stack.getCount();
    }

    /** The word a worked piece says on leaving the board: its knead, then its cut, or null for a piece nobody worked. */
    public static Component word(ItemStack stack) {
        FoodKnead knead = stack.get(FDataComponents.FOOD_KNEAD.get());
        FoodCut cut = stack.get(FDataComponents.FOOD_CUT.get());
        Component k = knead == null ? null : Component.translatable("prep.feedback.knead." + knead.grade());
        Component c = cut == null ? null : PartBenchMenu.cutName(cut);
        return k == null ? c : c == null ? k : Component.empty().append(k).append(", ").append(c);
    }

    private void say(ServerPlayer player, ItemStack left) {
        Component word = word(left);
        if (word != null)
            HudReadoutPayload.send(player, word, 60);
    }

    // --- the games ---------------------------------------------------------------------------------

    /** Whether the cut (a food that is not a seasoning, and a knife) or the knead (a kneadable dough, bare hands) can be played now on cell {@code on}. */
    public boolean preparable(Level level, int game, int on) {
        if (!isCell(on) || cell(on).isEmpty())
            return false;
        ItemStack w = cell(on);
        if (game == KIND_CUT)
            return FoodCut.levelOf(w) < FoodCut.MINCED && Cooking.find(level, w).isPresent() && !PartBenchMenu.isSeasoning(level, w) && host.knifeReady();
        return game == KIND_KNEAD && Cooking.find(level, w).filter(Cooking.Entry::kneadable).isPresent();
    }

    /**
     * The player opened a game on {@code on}: note when, and what lay there, so {@link #finish} can refuse a result sent faster than it could be
     * played or one for a piece that is no longer what was begun on. A begin lets go of any game before it (the screen may have dropped one
     * without saying), and {@link #CANCEL} is only that: Esc on a game tells the server here, so a cell is not left locked.
     */
    public void begin(ServerPlayer server, int game, int on) {
        release();
        if (game == CANCEL || !preparable(server.level(), game, on))
            return;
        kind = game;
        piece = on;
        snapshot = cell(on).copy();
        start = server.level().getGameTime();
    }

    private void release() {
        kind = CANCEL;
        snapshot = ItemStack.EMPTY;
    }

    /**
     * The cut's mark positions (0..1000) or the knead's press samples (0..100). The class is recomputed here from the food's own figures, never
     * taken from the client; a result sent faster than the play could have run is refused, a ragged cut is applied (a price, not a refusal).
     * Needs a begin, the same stack still where it was, and the knife for a cut.
     */
    public void finish(ServerPlayer server, int game, List<Integer> marks) {
        // The screen already announced its predicted grade; a refusal must take that back.
        if (!apply(server, game, marks))
            HudReadoutPayload.send(server, Component.translatable("prep.feedback.refused"), 60);
    }

    /**
     * The same stack, whatever the lazy clock has done to it since the begin: item, count and every component but the food's state and what
     * is derived from it ({@code Cooking.apply} and {@code FoodNames.stamp} rewrite the food figures, the name and the model when anything
     * re-settles the stack), which move with the clock and not with the player.
     */
    private static boolean sameWork(ItemStack a, ItemStack b) {
        return ItemStack.matches(bare(a), bare(b));
    }

    private static ItemStack bare(ItemStack s) {
        ItemStack c = s.copy();
        c.remove(FDataComponents.FOOD_STATE.get());
        c.remove(DataComponents.FOOD);
        c.remove(DataComponents.ITEM_NAME);
        c.remove(FDataComponents.FOOD_DISH.get());
        c.remove(DataComponents.CUSTOM_MODEL_DATA);
        return c;
    }

    private boolean apply(ServerPlayer server, int game, List<Integer> marks) {
        int begun = kind, on = piece;
        ItemStack was = snapshot;
        long began = start;
        release();
        Level level = server.level();
        if (begun != game || !preparable(level, game, on))
            return false;
        ItemStack stack = cell(on);
        if (!sameWork(was, stack))
            return false;
        long elapsed = level.getGameTime() - began + ModularTuning.PREP_SLACK_TICKS;
        if (game == KIND_CUT) {
            Cooking.Entry entry = Cooking.find(level, stack).get();
            if (!PrepWork.valid(marks) || (long) marks.size() * ModularTuning.CUT_TICKS_PER_MARK > elapsed)
                return false;
            ItemStack done = stack.copy();
            int[] landed = marks.stream().mapToInt(m -> PrepWork.land(m, entry.food(), PrepWork.Edge.of(host.knife()))).toArray();
            if (landed.length == 0)
                return true;
            int grade = PrepWork.cutGrade(landed, landed.length);
            FoodCut was0 = FoodCut.of(stack);
            ItemStack rest = ItemStack.EMPTY;
            if (was0 != null)
                done.set(FDataComponents.FOOD_CUT.get(), new FoodCut(was0.food(), was0.pieces(), FoodCut.MINCED, grade));
            else {
                // As many of the stack as their slices still make one stack; the rest stays whole, and the cut is refused if it has nowhere to go.
                int pieces = landed.length + 1, wholes = Math.min(stack.getCount(), stack.getMaxStackSize() == 1 ? 1 : 64 / pieces);
                rest = stack.copyWithCount(stack.getCount() - wholes);
                if (!rest.isEmpty() && !canGiveBack(server, rest)) {
                    HudReadoutPayload.send(server, Component.translatable("gui.feedback.prep_counter.no_room.part"), 60);
                    return false;
                }
                done = FoodCut.slice(stack, wholes, pieces, grade);
            }
            host.wearKnife();
            Cooking.apply(done, entry, Cooking.state(stack, entry));
            table.setItem(BOARD + on, done);
            if (!rest.isEmpty())
                giveBack(server, rest, true);
        } else {
            // The press samples (0..100, one per KNEAD_STEP_TICKS) cannot outnumber the ticks that have passed.
            Optional<Cooking.Entry> entry = Cooking.find(level, stack);
            if (entry.isEmpty() || !Kneading.valid(marks) || (long) (marks.size() * ModularTuning.KNEAD_STEP_TICKS * ModularTuning.KNEAD_TIME_SHARE) > elapsed)
                return false;
            int grade = Kneading.grade(entry.get().food(), marks);
            ItemStack done = stack.copy();
            done.set(FDataComponents.FOOD_KNEAD.get(), new FoodKnead(grade));
            table.setItem(BOARD + on, done);
        }
        // A piece on the board keeps its word until it leaves the board (see word).
        host.changed();
        return true;
    }
}
