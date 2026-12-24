// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.enchant;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.machine.creative.CreativeXpBlockEntity;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FMenus;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.modular.attunement.Twist;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ForgeRhythm;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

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
import io.github.soundgoodizerfan.feedback.process.FormShape;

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
    /** The infusion tab (Apothic Enchanting): its own seat for the item, a read-only slot showing what the recipe would make, and what the server found, synced as data. */
    private final Container seat = new SimpleContainer(1), preview = new SimpleContainer(1);
    private final net.minecraft.world.inventory.DataSlot tab = net.minecraft.world.inventory.DataSlot.standalone(),
            infusion = net.minecraft.world.inventory.DataSlot.standalone(), eternaNeed = net.minecraft.world.inventory.DataSlot.standalone(),
            infusionCost = net.minecraft.world.inventory.DataSlot.standalone();
    /** Infusion states: nothing seated, no recipe takes the item, the room is too weak for it, ready. */
    public static final int INF_EMPTY = 0, INF_NONE = 1, INF_WEAK = 2, INF_READY = 3;
    /** Button ids: show the attunement tab, show the infusion tab. */
    public static final int BTN_ATTUNE = 0, BTN_INFUSE = 1;
    public static final int SEAT_SLOT = 37, PREVIEW_SLOT = 38;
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
                return !infusing() && takes(stack);
            }

            @Override
            public boolean isActive() {
                return !infusing();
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
        // The infusion tab's seat and preview come last, so every earlier slot index is what it was.
        addSlot(new Slot(seat, 0, PART_X, PART_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return infusing();
            }

            @Override
            public boolean isActive() {
                return infusing();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(preview, 0, PART_X + 40, PART_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player p) {
                return false;
            }

            @Override
            public boolean isActive() {
                return infusing();
            }
        });
        addDataSlot(tab);
        addDataSlot(infusion);
        addDataSlot(eternaNeed);
        addDataSlot(infusionCost);
    }

    /** Whether the infusion tab is showing. */
    public boolean infusing() {
        return tab.get() == 1;
    }

    /** What the server found for the item on the infusion seat: one of the {@code INF_} states. */
    public int infusionState() {
        return infusion.get();
    }

    /** The Eterna the recipe for the seated item asks, and the experience a session costs. */
    public int infusionEterna() {
        return eternaNeed.get();
    }

    public int infusionCost() {
        return infusionCost.get();
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if ((id != BTN_ATTUNE && id != BTN_INFUSE) || id == BTN_INFUSE && !io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.available())
            return false;
        tab.set(id);
        return true;
    }

    /** Server side, every sync: what the seated item would become here, and what it would cost. */
    @Override
    public void broadcastChanges() {
        if (!player.level().isClientSide && infusing()) {
            ItemStack in = seat.getItem(0);
            var here = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.match(player.level(), in, room().room());
            var any = here != null ? here : io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.anyMatch(player.level(), in);
            infusion.set(in.isEmpty() ? INF_EMPTY : any == null ? INF_NONE : here == null ? INF_WEAK : INF_READY);
            eternaNeed.set(any == null ? 0 : any.eterna());
            infusionCost.set(any == null ? 0 : Math.max(1, Math.round(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.cost(any.eterna()) * room().costFactor())));
            ItemStack shown = any == null ? ItemStack.EMPTY : any.output();
            if (!ItemStack.matches(preview.getItem(0), shown))
                preview.setItem(0, shown);
        }
        super.broadcastChanges();
    }

    public ItemStack part() {
        return infusing() ? seat.getItem(0) : part.getItem(0);
    }

    /** The room as the screen opened it: what it may attempt and how fitted it is. */
    public Rites.Library library() {
        return library;
    }

    /** Sets the Enchanting Table of the Raven's dials (server side; a plain table ignores it). */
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
        if (!Vessel.of(stack, player.level()).isEmpty())
            return true;
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem)
            return stack.has(FModular.FILL.get());
        if (stack.getItem() instanceof ModularPartItem)
            return stack.has(FModular.FILL.get());
        return Material.find(ClientMaterials.on(player.level()), stack)
                .filter(l -> !stockParts(l.form()).isEmpty())
                .isPresent();
    }

    /**
     * The parts plain stock of {@code form} fills as it is, by part id.
     */
    private static java.util.List<net.minecraft.resources.ResourceLocation> stockParts(String form) {
        java.util.List<net.minecraft.resources.ResourceLocation> out = new java.util.ArrayList<>();
        GearData.known().parts().forEach((id, part) -> {
            if (part.stockFills().isPresent() && io.github.soundgoodizerfan.feedback.process.FormShape.fitsAny(part.stockFills().get().forms(), form))
                out.add(id);
        });
        return out;
    }

    /** What the seated item takes by its own enchantments; empty for a part or stock. */
    public List<Vessel.Word> vessel() {
        if (infusing())
            return List.of();
        ItemStack stack = part();
        // Asked every frame: the registry is walked once a seated stack.
        if (stack != vesselOf) {
            vesselOf = stack;
            vessel = Vessel.of(stack, player.level());
        }
        return vessel;
    }

    private ItemStack vesselOf;
    private List<Vessel.Word> vessel = List.of();

    private Vessel.Word word(Attunements.Effect e, boolean mirror) {
        return vessel().stream().filter(w -> w.effect().id().equals(e.id()) && w.mirror() == mirror).findFirst().orElse(null);
    }

    private Material.Located located() {
        // The infusion seat and a vessel have no material: the pen is judged against a fixed reference, so the medium is a gem of amethyst, the resonating crystal.
        if (infusing() || !vessel().isEmpty()) {
            var id = io.github.soundgoodizerfan.feedback.Feedback.id("amethyst");
            Material m = ClientMaterials.on(player.level()).get(id);
            return m == null ? null : new Material.Located(id, m, "gem");
        }
        // A saw or plasma head is one item for every material, told by its stamp like a shaped part.
        if (part().getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem) {
            GearBuild.Fill made = part().get(FModular.FILL.get());
            Material m = made == null ? null : ClientMaterials.on(player.level()).get(made.material());
            return m == null ? null : new Material.Located(made.material(), m, "cutter_head");
        }
        return part().isEmpty() ? null : Material.find(ClientMaterials.on(player.level()), part()).orElse(null);
    }

    /** The names (and classes) of the roles the part in the slot could fill in some tool; empty when it is not known or the slot is empty. */
    public java.util.Map<String, String> roles() {
        ItemStack stack = part();
        if (!vessel().isEmpty())
            return java.util.Map.of();
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem)
            return java.util.Map.of(io.github.soundgoodizerfan.feedback.machine.cutter.CutterHeadItem.ROLE, "working_face");
        Material.Located l = located();
        GearData data = GearData.known();
        java.util.List<net.minecraft.resources.ResourceLocation> ids = new java.util.ArrayList<>();
        if (stack.getItem() instanceof ModularPartItem) {
            GearBuild.Fill made = stack.get(FModular.FILL.get());
            if (made != null)
                ids.add(made.part());
        } else if (l != null)
            ids.addAll(stockParts(l.form()));
        java.util.Map<String, String> out = new java.util.HashMap<>();
        for (GearType t : data.types().values())
            t.sockets().forEach((name, socket) -> {
                for (var id : ids) {
                    GearPart part = data.parts().get(id);
                    if (part != null && !socket.wants().held() && part.answers().contains(socket.wants().word()))
                        out.put(name, io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.classOf(part));
                }
            });
        return out;
    }

    /** The material of the part in the slot, as this side knows it, or null. */
    /** The medium the pen writes in: the infusion reference while that tab shows, else the seated part's material. */
    public Material.Attuning attuning() {
        if (infusing())
            return io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ATTUNING;
        Material m = material();
        return m == null ? null : m.attuning();
    }

    public Material material() {
        Material.Located l = located();
        return l == null ? null : l.material();
    }

    /** What the seated part already holds. */
    public java.util.Map<String, Float> held() {
        if (!vessel().isEmpty())
            return java.util.Map.of();
        GearBuild.Fill made = part().get(FModular.FILL.get());
        return made == null ? java.util.Map.of() : made.attuned();
    }

    /**
     * Whether the part has no room for {@code effect}: level 1 of neither side fits within capacity plus
     * {@link ModularTuning#ATTUNE_WRITE_OVER} ({@link AttunementField#room}). Re-attuning an effect it already has replaces that one.
     */
    public boolean full(ResourceLocation effect) {
        Material m = material();
        Attunements.Effect e = Attunements.known().get(effect);
        if (e != null && !vessel().isEmpty())
            return word(e, false) == null && word(e, true) == null; // nothing this item takes: refused before it costs anything
        return m != null && e != null && !AttunementField.room(Twist.write(Twist.NONE, held(), e.key()), e, m, ClientMaterials.on(player.level()));
    }

    /** Whether {@code twist} means anything on one side of {@code e} on the seated part, in some role it could fill. */
    public boolean takes(Twist twist, Attunements.Effect e, boolean mirror) {
        return roles().entrySet().stream().anyMatch(r -> e.takes(twist, r.getKey(), r.getValue(), mirror));
    }

    /** What one side of {@code e} does in each role the seated part could fill. */
    private List<Attunements.Behaviour> behaviours(Attunements.Effect e, boolean mirror) {
        return roles().entrySet().stream().map(r -> e.on(r.getKey(), r.getValue(), mirror)).filter(java.util.Objects::nonNull).toList();
    }

    /** Whether the seated part is a machine's, so a twist is met by the machine and not by whoever holds it. */
    public boolean machine(Attunements.Effect e, boolean mirror) {
        var all = behaviours(e, mirror).stream().map(Attunements.Behaviour::reach).filter(r -> r != Twist.Reach.NONE).toList();
        return !all.isEmpty() && all.stream().allMatch(Twist.Reach::machine);
    }

    /** Why {@code twist} means nothing there, as the end of a lang key. */
    public String refusal(Twist twist, Attunements.Effect e, boolean mirror) {
        var all = behaviours(e, mirror).stream().map(Attunements.Behaviour::reach).toList();
        if (all.stream().allMatch(r -> r == Twist.Reach.NONE))
            return "fixed";
        if (twist == Twist.HEDGE)
            return "unresisted";
        if (twist == Twist.WAGER && all.stream().anyMatch(r -> r.takes(twist)))
            return "no_opposite";
        return all.contains(Twist.Reach.BLOW_NOW) ? "now" : "always";
    }

    /** The level of {@code e} the part takes of {@code signed} with {@code twists} on it: lowered until it fits, 0 when level 1 does not. */
    public int fit(Attunements.Effect e, int signed, java.util.Set<Twist> twists) {
        if (e.id().equals(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID))
            return signed;
        if (!vessel().isEmpty()) {
            Vessel.Word w = word(e, signed < 0);
            return w == null ? 0 : Integer.signum(signed) * Math.min(Math.abs(signed), w.enchantment().value().getMaxLevel());
        }
        Material m = material();
        return m == null ? 0 : AttunementField.fit(Twist.write(twists, held(), e.key()), e, signed, m, ClientMaterials.on(player.level()), room().writeHeadroom());
    }

    /** The seated part's grain for one side of {@code e}: its material's lean toward that side, 0 with nothing seated. */
    public float grain(Attunements.Effect e, boolean mirror) {
        Material m = material();
        return m == null || !vessel().isEmpty() ? 0f : AttunementField.grain(m, e.element(), mirror, ClientMaterials.on(player.level()));
    }

    /** The grain of the side {@code e} is written on for a pen that has not yet named one: the worst of the sides it can be written on, so the price asked up front covers either. */
    public float worstGrain(Attunements.Effect e) {
        return e.hasMirror() ? Math.min(grain(e, false), grain(e, true)) : grain(e, false);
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
        if (effect.equals(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID)) {
            beginInfusion(server);
            return;
        }
        Material m = material();
        if (m == null || !Attunements.get().effects().containsKey(effect))
            return;
        float temperature = EnchantGame.start(m.attuning(), ItemHeat.get(part(), server.level()).value());
        Rites.Library room = room();
        Attunements.Effect named = Attunements.get().effects().get(effect);
        int owed = Math.max(1, Math.round(price(server, named, EnchantGame.cost(m.attuning(), temperature)) * room.costFactor()
                * EnchantGame.costScale(worstGrain(named))));
        if (room.top(named) <= 0) {
            say(server, "no_rite");
        } else if (full(effect)) {
            say(server, "no_room");
        } else if (!server.isCreative() && tap(owed) == null && run(owed) == null && io.github.soundgoodizerfan.feedback.modular.research.Researching.points(server) < owed) {
            say(server, "xp");
        } else
            EnchantGame.begin(server.getUUID(), new EnchantGame.Session(effect, server.level().getGameTime(), temperature));
    }

    /** Begin on the infusion tab: refuse an empty seat, an item no recipe takes, a room too weak, or a price the player cannot pay. */
    private void beginInfusion(ServerPlayer server) {
        if (!infusing() || !io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.available())
            return;
        broadcastChanges();
        int cost = infusionCost();
        if (infusionState() == INF_EMPTY || infusionState() == INF_NONE) {
            say(server, "inf_none");
        } else if (infusionState() == INF_WEAK) {
            say(server, "inf_weak");
        } else if (!server.isCreative() && tap(cost) == null && run(cost) == null
                && io.github.soundgoodizerfan.feedback.modular.research.Researching.points(server) < cost) {
            say(server, "xp");
        } else
            EnchantGame.begin(server.getUUID(), new EnchantGame.Session(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID,
                    server.level().getGameTime(), io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ATTUNING.temperature().value()));
    }

    /**
     * The pen of an infusion, replayed and judged against the synthetic effect: a clean word runs the recipe the room matches now, by the mod's own assembly;
     * a failed one, or a room that has since weakened, spends the experience and keeps the item. The price is paid either way.
     */
    private void finishInfusion(ServerPlayer server, List<Integer> samples) {
        var inf = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.class;
        EnchantGame.Session session = EnchantGame.end(server.getUUID());
        if (session == null || !session.effect().equals(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID) || !infusing() || seat.getItem(0).isEmpty()
                || samples.size() > server.level().getGameTime() - session.started() + ModularTuning.ENCHANT_TICK_SLACK) {
            say(server, "lost");
            return;
        }
        var effect = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.EFFECT;
        Sigil.Result result = Sigil.run(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ATTUNING, session.temperature(), Sigil.word(effect), EnchantGame.bounded(samples));
        Rites.Library room = room();
        EnchantGame.Verdict verdict = EnchantGame.judge(effect, 1, room.bandFactor(), result.accuracy(), false, result.reached());
        var match = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.match(server.level(), seat.getItem(0), room.room());
        int eterna = match != null ? match.eterna() : infusionEterna();
        int cost = Math.max(1, Math.round(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.cost(eterna) * room.costFactor()));
        pay(server, cost);
        if (verdict.none() || match == null) {
            say(server, "inf_failed");
            return;
        }
        ItemStack made = io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.assembleOf(match, seat.getItem(0), room.room());
        if (made.isEmpty()) {
            say(server, "inf_failed");
            return;
        }
        seat.setItem(0, made);
        broadcastChanges();
        say(server, "inf_done");
    }

    /** Takes {@code cost} experience as a session does: from a Creative source or an XP run beside the table, else the player's own points. */
    private void pay(ServerPlayer server, int cost) {
        if (server.isCreative() || tap(cost) != null)
            return;
        var run = run(cost);
        if (run != null)
            run.draw(cost);
        else
            server.giveExperiencePoints(-cost);
    }

    /** The pen the player held, tick by tick: replay it, judge it, and mark the part. Never trusts a client result. */
    public void finish(ServerPlayer server, ResourceLocation effect, java.util.Set<Twist> picked, float start, List<Integer> samples) {
        if (effect.equals(io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicInfusion.ID)) {
            finishInfusion(server, samples);
            return;
        }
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
        float grain = grain(e, result.negative());
        EnchantGame.Verdict verdict = EnchantGame.judge(e, top, room.bandFactor() * EnchantGame.bandScale(grain), result.accuracy(), result.negative(), result.reached());
        int cost = Math.max(1, Math.round(price(server, e, EnchantGame.cost(m.attuning(), session.temperature())) * room.costFactor() * EnchantGame.costScale(grain)));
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
        java.util.Set<Twist> twists = java.util.EnumSet.noneOf(Twist.class);
        picked.stream().filter(t -> takes(t, e, result.negative())).forEach(twists::add);
        // The judged level is lowered to what the part will take on that side.
        int level = verdict.none() ? 0 : fit(e, verdict.level(), twists);
        if (level == 0) {
            say(server, "nothing");
            return;
        }
        ItemStack stack = part();
        Vessel.Word written = word(e, result.negative());
        if (written != null) {
            net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(stack, held -> held.set(written.enchantment(), Math.abs(level)));
            broadcastChanges();
            say(server, "clean");
            return;
        }
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null) // raw stock: the stamp carries the attunement, the item still says what it is
            made = GearBuild.Fill.stock(located().id(), located().form(), 1);
        stack.set(FModular.FILL.get(), made.withFlaw(Math.min(ForgeRhythm.MAX_FLAW, made.flaw() + verdict.flaw()))
                .withAttuned(Twist.write(twists, made.attuned(), e.key())).withAttuned(e.key(), level));
        broadcastChanges();
        say(server, verdict.flaw() > 0 ? "flawed" : "clean");
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        EnchantGame.end(player.getUUID());
        if (part instanceof SimpleContainer)
            access.execute((level, pos) -> clearContainer(player, part));
        // What sits on the infusion seat goes back to the player, never lost with the screen.
        access.execute((level, pos) -> clearContainer(player, seat));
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
        if (index == 0 || index == SEAT_SLOT) {
            if (!moveItemStackTo(held, 1, SEAT_SLOT, true))
                return ItemStack.EMPTY;
        } else if (index == PREVIEW_SLOT) {
            return ItemStack.EMPTY;
        } else if (infusing() && slots.get(SEAT_SLOT).mayPlace(held)) {
            if (!moveItemStackTo(held, SEAT_SLOT, SEAT_SLOT + 1, false))
                return ItemStack.EMPTY;
        } else if (!infusing() && slots.get(0).mayPlace(held)) {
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
