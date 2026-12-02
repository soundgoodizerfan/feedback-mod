// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Enchanting Table's menu ({@code docs/specs/feedback_enchanting_spec.md} 4): one slot for a hot shaped part, the
 * player's inventory, and the attuning game ({@link EnchantGame}) the screen plays against it. Like the vanilla table
 * the slot is the table's block entity container, so the part stays on the table when the screen closes. The room around the table
 * ({@link Rites.Library}) is read when the screen opens and again on Begin and Finish: the rites on its shelves say which effects can be
 * attempted and to what level, its power takes experience off and widens the band.
 *
 * <p>shortcut: one slot and no reagent. The spec's reagent slot waits on its [OPEN] questions; the cost is
 * {@link ModularTuning#ENCHANT_XP_COST} of experience, drawn from a Creative XP source beside the table (nothing else
 * produces XPu yet) or else the player's own points, spent whatever the outcome. A part takes effects while its
 * material has room for their element ({@link AttunementField}); a later one is an independent session and disturbs no earlier one (ruled 2026-10-23).
 */
public class EnchantMenu extends AbstractContainerMenu {

    public static final int W = 306, H = 280, PART_X = 200, PART_Y = 28, INV_X = 72, INV_Y = 198;

    private final Container part;
    private final ContainerLevelAccess access;
    private final Player player;
    /** The room as it was when the screen opened: shelf power and the rites on the shelves. The server reads it again when it matters. */
    private final Rites.Library library;

    /** Client-side open: the room the server sent. */
    public EnchantMenu(int id, Inventory inventory, Rites.Library library) {
        this(id, inventory, ContainerLevelAccess.NULL, new SimpleContainer(1), library);
    }

    public EnchantMenu(int id, Inventory inventory, ContainerLevelAccess access, Container part, Rites.Library library) {
        super(FMenus.ENCHANT.get(), id);
        this.library = library;
        this.part = part;
        this.access = access;
        this.player = inventory.player;
        addSlot(new Slot(part, 0, PART_X, PART_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return takes(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + row * 9 + 9, INV_X + column * 18, INV_Y + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, INV_X + column * 18, INV_Y + 58));
    }

    public ItemStack part() {
        return part.getItem(0);
    }

    /** The room as the screen opened it: what it may attempt and how fitted it is. */
    public Rites.Library library() {
        return library;
    }

    /** Sets the Raven Enchanting Table's dials (server side; a plain table ignores it). */
    public void setDials(int eterna, int quanta, int arcana) {
        access.execute((level, pos) -> {
            if (level.getBlockState(pos).getBlock() instanceof RavenEnchantingTableBlock && level.getBlockEntity(pos) instanceof EnchantingTableBlockEntity table)
                table.setDials(eterna, quanta, arcana);
        });
    }

    /** The room now, as the server reads it (a shelf may have been emptied since the screen opened); the opening copy on a client. */
    private Rites.Library room() {
        return access.evaluate((level, pos) -> Rites.scan(level, pos, player)).orElse(library);
    }

    /**
     * Whether {@code stack} can be attuned: a shaped part, or raw stock in a form some tool's role takes (a rod, a grip, a
     * bone) -- the parts that are not shaped but still sit in a tool.
     */
    private boolean takes(ItemStack stack) {
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem)
            return stack.has(FDataComponents.MADE_OF.get());
        if (stack.getItem() instanceof ModularPartItem)
            return stack.has(FDataComponents.MADE_OF.get());
        return Material.find(ClientMaterials.on(player.level()), stack)
                .filter(l -> ModularTypes.known().values().stream()
                        .anyMatch(t -> t.roles().values().stream().anyMatch(r -> r.part().isEmpty() && ModularType.fits(r.forms(), l.form()))))
                .isPresent();
    }

    private Material.Located located() {
        // A saw or plasma head is one item for every material, told by its stamp like a shaped part.
        if (part().getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem) {
            MadeOf made = part().get(FDataComponents.MADE_OF.get());
            Material m = made == null ? null : ClientMaterials.on(player.level()).get(made.material());
            return m == null ? null : new Material.Located(made.material(), m, "cutter_head");
        }
        return part().isEmpty() ? null : Material.find(ClientMaterials.on(player.level()), part()).orElse(null);
    }

    /** The names (and classes) of the roles the part in the slot could fill in some tool; empty when it is not known or the slot is empty. */
    public java.util.Map<String, String> roles() {
        ItemStack stack = part();
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem)
            return java.util.Map.of(io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.ROLE, "working_face");
        Material.Located l = located();
        String form = stack.getItem() instanceof ModularPartItem
                ? net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                : l == null ? null : l.form();
        java.util.Map<String, String> out = new java.util.HashMap<>();
        if (form != null)
            for (ModularType t : ModularTypes.known().values())
                t.roles().values().forEach(r -> {
                    if (ModularType.fits(r.forms(), form))
                        out.put(r.name(), r.cls());
                });
        return out;
    }

    /** The material of the part in the slot, as this side knows it, or null. */
    public Material material() {
        Material.Located l = located();
        return l == null ? null : l.material();
    }

    /** What the seated part already holds. */
    public java.util.Map<String, Float> held() {
        MadeOf made = part().get(FDataComponents.MADE_OF.get());
        return made == null ? java.util.Map.of() : made.measures().attuned();
    }

    /**
     * Whether the part has no room for {@code effect}: level 1 of neither side fits within capacity plus
     * {@link ModularTuning#ATTUNE_WRITE_OVER} ({@link AttunementField#room}). Re-attuning an effect it already has replaces that one.
     */
    public boolean full(ResourceLocation effect) {
        Material m = material();
        Attunements.Effect e = Attunements.known().get(effect);
        return m != null && e != null && !AttunementField.room(held(), e, m, ClientMaterials.on(player.level()));
    }

    /** The level of {@code e} the part takes of {@code signed}: lowered until it fits, 0 when level 1 does not. */
    public int fit(Attunements.Effect e, int signed) {
        Material m = material();
        return m == null ? 0 : AttunementField.fit(held(), e, signed, m, ClientMaterials.on(player.level()), room().writeHeadroom());
    }

    /** The Creative XP source beside the table that can pay a session, or null. */
    private CreativeXpBlockEntity tap(int cost) {
        // evaluate wraps its result in Optional.of, so a null from the lambda is an NPE: return an Optional of our own.
        return access.evaluate((level, pos) -> {
            for (Direction d : Direction.values())
                if (level.getBlockEntity(pos.relative(d)) instanceof CreativeXpBlockEntity source && source.on()
                        && source.xpu().value() >= cost)
                    return Optional.of(source);
            return Optional.<CreativeXpBlockEntity>empty();
        }).flatMap(o -> o).orElse(null);
    }

    /** The XP run beside the table that can pay {@code cost} at a level of at least the minimum, or null. */
    private io.github.soundgoodizerfan.feedback.core.xp.XpNetwork run(int cost) {
        return access.evaluate((level, pos) -> {
            for (Direction d : Direction.values())
                if (level.getBlockEntity(pos.relative(d)) instanceof io.github.soundgoodizerfan.feedback.core.xp.XpNode node
                        && node.network() != null && node.network().canPay(cost, ModularTuning.ENCHANT_RUN_MIN_LEVEL))
                    return Optional.of(node.network());
            return Optional.<io.github.soundgoodizerfan.feedback.core.xp.XpNetwork>empty();
        }).flatMap(o -> o).orElse(null);
    }

    /** The slot of a potion bottle in {@code server}'s inventory matching the effect's optional potion reagent, or -1. */
    private static int reagentSlot(ServerPlayer server, Attunements.Effect e) {
        if (e.reagent().isEmpty())
            return -1;
        var inv = server.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            io.github.soundgoodizerfan.feedback.potion.PotionState state = s.getItem() instanceof io.github.soundgoodizerfan.feedback.potion.PotionItem
                    ? s.get(FDataComponents.POTION_STATE.get()) : null;
            if (state != null && state.effect().filter(e.reagent().get()::equals).isPresent() && state.amplifierNow(server.level()) >= 0)
                return i;
        }
        return -1;
    }

    /** The experience a session costs this player: the game's price, less a share of it when a potion reagent is at hand. */
    private static int price(ServerPlayer server, Attunements.Effect e, int cost) {
        int slot = reagentSlot(server, e);
        if (slot < 0)
            return cost;
        float potency = server.getInventory().getItem(slot).get(FDataComponents.POTION_STATE.get()).potencyNow(server.level());
        return Math.max(1, Math.round(cost * (1f - ModularTuning.ENCHANT_REAGENT_DISCOUNT * potency)));
    }

    private static void say(ServerPlayer player, String key) {
        io.github.soundgoodizerfan.feedback.net.AimPayloads.screen(player, Component.translatable("message.feedback.enchant." + key));
    }

    /** The player pressed Begin: refuse an already-full or unaffordable part, else note when and how hot. */
    public void begin(ServerPlayer server, ResourceLocation effect) {
        Material m = material();
        if (m == null || !Attunements.get().effects().containsKey(effect))
            return;
        float temperature = EnchantGame.start(m.attuning(), ItemHeat.get(part(), server.level()).value());
        Rites.Library room = room();
        Attunements.Effect named = Attunements.get().effects().get(effect);
        int owed = Math.max(1, Math.round(price(server, named, EnchantGame.cost(m.attuning(), temperature)) * room.costFactor()));
        if (room.top(named) <= 0) {
            say(server, "no_rite");
        } else if (full(effect)) {
            say(server, "no_room");
        } else if (!server.isCreative() && tap(owed) == null && run(owed) == null && io.github.soundgoodizerfan.feedback.modular.research.Researching.points(server) < owed) {
            say(server, "xp");
        } else
            EnchantGame.begin(server.getUUID(), new EnchantGame.Session(effect, server.level().getGameTime(), temperature));
    }

    /** The pen the player held, tick by tick: replay it, judge it, and mark the part. Never trusts a client result. */
    public void finish(ServerPlayer server, ResourceLocation effect, float start, List<Integer> samples) {
        EnchantGame.Session session = EnchantGame.end(server.getUUID());
        Attunements.Effect e = Attunements.get().effects().get(effect);
        Material m = material();
        if (session == null || e == null || m == null || !session.effect().equals(effect) || part().isEmpty()) {
            say(server, "lost");
            return;
        }
        // A result cannot have more ticks in it than have gone by since Begin.
        if (samples.size() > server.level().getGameTime() - session.started() + ModularTuning.ENCHANT_TICK_SLACK) {
            say(server, "lost");
            return;
        }
        // The screen began from its own reading of the heat; Begin took a few ticks to arrive, so allow that much cooling.
        float temperature = Math.abs(start - session.temperature())
                <= ThermalTuning.ITEM_COOLING_TU_PER_TICK.tuPerTick() * ModularTuning.ENCHANT_TICK_SLACK ? start : session.temperature();
        List<Integer> played = EnchantGame.bounded(samples);
        Sigil.Result result = Sigil.run(m.attuning(), temperature, Sigil.word(e), played);
        Rites.Library room = room();
        int top = room.top(e);
        if (top <= 0) {
            say(server, "no_rite");
            return;
        }
        EnchantGame.Verdict verdict = EnchantGame.judge(e, top, room.bandFactor(), result.accuracy(), result.negative(), result.reached());
        int cost = Math.max(1, Math.round(price(server, e, EnchantGame.cost(m.attuning(), session.temperature())) * room.costFactor()));
        // The potion reagent is burned with the session, whatever the outcome; the empty bottle comes back.
        int reagent = reagentSlot(server, e);
        if (reagent >= 0) {
            server.getInventory().setItem(reagent, new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE));
            server.containerMenu.broadcastChanges();
        }
        if (!server.isCreative() && tap(cost) == null) {
            var run = run(cost);
            if (run != null)
                run.draw(cost);
            else
                server.giveExperiencePoints(-cost);
        }
        // The judged level is lowered to what the part will take on that side.
        int level = verdict.none() ? 0 : fit(e, verdict.level());
        if (level == 0) {
            say(server, "nothing");
            return;
        }
        ItemStack stack = part();
        MadeOf made = stack.get(FDataComponents.MADE_OF.get());
        if (made == null) // raw stock: the stamp carries the attunement, the item still says what it is
            made = new MadeOf(located().id(), located().form(), 1);
        stack.set(FDataComponents.MADE_OF.get(), new MadeOf(made.material(), made.stock(), made.cells(), made.variant(),
                Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + verdict.flaw()), made.measures().withAttuned(e.key(), level)));
        broadcastChanges();
        say(server, verdict.flaw() > 0 ? "flawed" : "clean");
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        EnchantGame.end(player.getUUID());
        if (part instanceof SimpleContainer)
            access.execute((level, pos) -> clearContainer(player, part));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, FModular.ENCHANTING_TABLE.get()) || stillValid(access, player, FModular.RAVEN_ENCHANTING_TABLE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack held = slot.getItem();
        ItemStack moved = held.copy();
        if (index == 0) {
            if (!moveItemStackTo(held, 1, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (slots.get(0).mayPlace(held)) {
            if (!moveItemStackTo(held, 0, 1, false))
                return ItemStack.EMPTY;
        } else
            return ItemStack.EMPTY;
        if (held.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        return moved;
    }
}
