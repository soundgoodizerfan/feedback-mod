// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the Prep Table's counter does on the server: the board of food pieces and the games (cut, knead, finish) played on them. The menu
 * ({@link PartBenchMenu}) owns the slots and routes the buttons; this holds the rules, so every move of an item is decided here, once.
 *
 * <p><b>The board.</b> {@link PrepTableBlockEntity#BOARD_SLOTS} cells, each one stack of food of one kind and state (stacks that differ in
 * state or cut do not merge, as anywhere else). Items only ever cross by a button the server validates: nothing is in flight between the
 * inventory and the board, so closing the screen, losing the connection or a full inventory cannot lose or double an item. Each move
 * takes from one place and puts in another inside one call, and refuses before it starts when the far side has no room (a food is never
 * dropped on the floor to make a move work).
 *
 * <p><b>The games.</b> The rules of the cut, the knead and the finish are the ones the menu always had ({@link PrepWork}, {@link Kneading}):
 * the begin is noted, the finish is graded again here from the stack as it is now, and a finish that came faster than the play could run
 * is refused. What is new is that a game is played on a piece (a board cell) as well as on the centre slot, so the begin names which, and
 * the finish checks the piece is still what the game began on. Foods on the board keep their word for later: the cut or knead grade is
 * not announced when the game ends but when the piece leaves the board for the inventory ({@link #word}).
 */
public final class PrepCounter {

    /** Games: the cut, the finish (a pour, shake or placing) and the knead; {@code CANCEL} lets go of the game in play. */
    public static final int KIND_CUT = 0, KIND_POUR = 1, KIND_KNEAD = 2, CANCEL = -1;
    /** Which stack a game is played on: a board cell {@code 0..BOARD_SLOTS-1}, or {@code CENTRE}, the centre slot (what the first screen plays on, and the finish's dish). */
    public static final int CENTRE = -1;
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

        /** A step of the recipe was done ({@link PrepRecipe} kinds): written on the recording paper, if there is one. */
        default void note(int kind, ItemStack of, int arg, String what) {
        }
    }

    private final Container table;
    private final Host host;

    // The game in play: which (CANCEL for none), on which stack, what that stack was, and when it began.
    private int kind = CANCEL, piece = CENTRE;
    private ItemStack snapshot = ItemStack.EMPTY;
    private net.minecraft.world.item.Item season = net.minecraft.world.item.Items.AIR;
    private GearBuild design;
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

    /** What a game is played on: a board cell or the centre slot. */
    public ItemStack work(int piece) {
        return piece == CENTRE ? table.getItem(PartBenchBlockEntity.TOOL) : table.getItem(BOARD + piece);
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
     * A food coming back off the plate (or leftover stock from shaping): onto the board if it is a food that lies down and there is room,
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

    /**
     * Whether the cut (a food that is not a seasoning, and a knife), the finish (a finished dish in the centre with no finish yet, and a seasoning
     * beside it) or the knead (a kneadable dough, bare hands) can be played now on {@code on}: the cut and the knead on a board cell, the finish on the
     * centre slot.
     */
    public boolean preparable(Level level, int game, int on) {
        if (on != CENTRE && !isCell(on))
            return false;
        // The cut and the knead are played on board pieces only; the centre slot holds the dish the finish is poured on.
        if (on == CENTRE && game != KIND_POUR)
            return false;
        ItemStack w = work(on);
        if (w.isEmpty())
            return false;
        if (game == KIND_CUT)
            return FoodCut.levelOf(w) < FoodCut.MINCED && Cooking.find(level, w).isPresent() && !PartBenchMenu.isSeasoning(level, w) && host.knifeReady();
        if (game == KIND_KNEAD)
            return Cooking.find(level, w).filter(Cooking.Entry::kneadable).isPresent();
        return game == KIND_POUR && on == CENTRE && PartBenchMenu.isDish(w) && PartBenchMenu.isSeasoning(level, seasoning())
                && !PartBenchMenu.finished(level, w);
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
        snapshot = work(on).copy();
        season = seasoning().getItem();
        design = DishBake.buildOf(work(on));
        start = server.level().getGameTime();
    }

    private void release() {
        kind = CANCEL;
        piece = CENTRE;
        snapshot = ItemStack.EMPTY;
        design = null;
    }

    /**
     * The cut's mark positions (0..1000), the pour's held ticks or the knead's press samples (0..100). The class is recomputed here from the
     * food's own figures, never taken from the client; a result sent faster than the play could have run is refused, a ragged cut or a
     * flooded pour is applied (a price, not a refusal). Needs a begin, the same stack still where it was, and the knife for a cut.
     */
    public void finish(ServerPlayer server, int game, List<Integer> marks, int heldTicks) {
        // The screen already announced its predicted grade; a refusal must take that back.
        if (!apply(server, game, marks, heldTicks))
            HudReadoutPayload.send(server, Component.translatable("prep.feedback.refused"), 60);
    }

    private ItemStack seasoning() {
        return table.getItem(PartBenchBlockEntity.PLAN);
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

    private boolean apply(ServerPlayer server, int game, List<Integer> marks, int heldTicks) {
        int begun = kind, on = piece;
        ItemStack was = snapshot;
        net.minecraft.world.item.Item seasonWas = season;
        GearBuild designWas = design;
        long began = start;
        release();
        Level level = server.level();
        if (begun != game || !preparable(level, game, on))
            return false;
        ItemStack stack = work(on);
        // The pour checks its dish and seasoning below, by design; the cut and the knead check the very stack they began on.
        if (game == KIND_POUR ? stack.getItem() != was.getItem() : !sameWork(was, stack))
            return false;
        long elapsed = level.getGameTime() - began + ModularTuning.PREP_SLACK_TICKS;
        Component said;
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
            said = PartBenchMenu.cutName(FoodCut.of(done));
            put(on, done);
            if (!rest.isEmpty())
                giveBack(server, rest, true);
            host.note(PrepRecipe.CUT, stack, FoodCut.levelOf(done), "");
        } else if (game == KIND_KNEAD) {
            // The press samples (0..100, one per KNEAD_STEP_TICKS) cannot outnumber the ticks that have passed.
            Optional<Cooking.Entry> entry = Cooking.find(level, stack);
            if (entry.isEmpty() || !Kneading.valid(marks) || (long) (marks.size() * ModularTuning.KNEAD_STEP_TICKS * ModularTuning.KNEAD_TIME_SHARE) > elapsed)
                return false;
            int grade = Kneading.grade(entry.get().food(), marks);
            ItemStack done = stack.copy();
            done.set(FDataComponents.FOOD_KNEAD.get(), new FoodKnead(grade));
            put(on, done);
            said = Component.translatable("prep.feedback.knead." + grade);
            host.note(PrepRecipe.KNEAD, stack, 0, "");
        } else {
            ItemStack seasoning = seasoning();
            Map<ResourceLocation, Material> materials = ClientMaterials.on(level);
            Optional<Material.Located> what = Material.find(materials, seasoning);
            GearBuild now = DishBake.buildOf(stack);
            GearType type = now == null ? null : GearData.on(level).dishes().get(now.type());
            String finish = type == null ? null : DishBake.finish(type);
            if (seasoning.getItem() != seasonWas || now == null || !now.equals(designWas) || what.isEmpty() || finish == null)
                return false;
            // Poured: held ticks. Shaken: heldTicks is the sweeps. Placed: the marks are the pieces. Each is bounded by the time it takes.
            int mode = PrepWork.mode(what.get().material());
            float strength;
            if (mode == PrepWork.PLACE) {
                if (marks.isEmpty() || !PrepWork.validPlaced(marks) || (long) marks.size() * ModularTuning.CUT_TICKS_PER_MARK > elapsed)
                    return false;
                strength = PrepWork.placed(marks);
            } else if (mode == PrepWork.SHAKE) {
                if (heldTicks <= 0 || heldTicks > ModularTuning.SHAKE_MAX_STROKES || (long) heldTicks * ModularTuning.SHAKE_TICKS_PER_STROKE > elapsed)
                    return false;
                strength = PrepWork.shaken(heldTicks);
            } else {
                if (heldTicks <= 0 || heldTicks > ModularTuning.POUR_MAX_TICKS || heldTicks > elapsed)
                    return false;
                strength = PrepWork.strength(PrepWork.poured(heldTicks, PrepWork.flow(what.get().material())));
            }
            // The seasoning joins the design as its finish part, carrying its state and any cut, plus how it was poured.
            GearBuild.Fill base = ModularAssembly.fillFor(type.sockets().get(finish), GearData.on(level), seasoning.copyWithCount(1), what.get(), true, false, new int[1]);
            if (base == null)
                return false;
            ItemStack done = stack.copy();
            if (!ModularStacks.assemble(done, now.with(finish, List.of(base.withState("pour", strength))), materials))
                return false;
            table.setItem(PartBenchBlockEntity.PLAN, ItemStack.EMPTY);
            put(on, done);
            said = PartBenchMenu.finishName(mode, strength);
            host.note(PrepRecipe.FINISH, seasoning, mode, "");
        }
        // A piece on the board keeps its word until it leaves the board (see word); the centre's is said now, as it always was.
        if (on == CENTRE)
            HudReadoutPayload.send(server, said, 60);
        host.changed();
        return true;
    }

    private void put(int on, ItemStack stack) {
        table.setItem(on == CENTRE ? PartBenchBlockEntity.TOOL : BOARD + on, stack);
    }
}
