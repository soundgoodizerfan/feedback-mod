// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.attunement.GearKinds;
import io.github.soundgoodizerfan.feedback.modular.attunement.TideKinds;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.process.FormType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularItem;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * A pack worn in the Curios {@code back} slot. The shell's shape fixes the slots, the strap's strength fixes the carry rating, and the
 * contents sit in the vanilla container component on the stack. Fittings added at the Engineering Table take mounting points (the shell's, plus
 * the frame's): a frame, a padded panel and a hip belt raise the carry rating; a holster, bottle loops, a bedroll lashing and a bandolier add
 * a row of typed slots under the fixed ones (see {@link PackMenu}); a crafting pad opens the 3x3 grid on firm ground. Mass is the pack plus
 * what it holds (nothing else the wearer carries); over the rating the wearer is slowed and cannot sprint, the strap wears while it stays
 * so, and a strap at its last point lets go: the pack drops off with its contents.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class ModularBackpack extends ModularItem {

    /** The shell socket's name in the type file. */
    public static final String SHELL = "shell";
    /** The strap socket's name in the type file. */
    public static final String STRAP = "strap";
    /** Fitting roles (raw stock added by rework): frame, side holster, bottle loops, bedroll lashing, bandolier, padded panel, hip belt, crafting pad. */
    public static final String FRAME = "pack_frame", HOLSTER = "holster", LOOPS = "bottle_loops", LASHING = "lashing", BANDOLIER = "bandolier", PANEL = "panel", BELT = "hip_belt", PAD = "pad";
    /** More fittings: hard liner, fire patch, oiled coat, warm liner, quick-release buckle, lamp bracket. */
    public static final String LINER = "hard_liner", PATCH = "fire_patch", COAT = "oiled_coat", WARM = "warm_liner", BUCKLE = "buckle", LAMP = "lamp_bracket";
    /** The battery fitting: one slot that takes only a battery, which a tethered pulse gun draws from. */
    public static final String BAY = "battery_fitting";
    /** Roles that carry load, and so are down to the carry rating. */
    public static final List<String> CARRY_ROLES = List.of(STRAP, FRAME, PANEL, BELT);
    /** The store roles in the order their slots sit in the extra row, each with how many slots it adds. */
    public static final Map<String, Integer> STORES = new LinkedHashMap<>();
    public static final List<String> STORE_ROLES;
    static {
        STORES.put(HOLSTER, 1);
        STORES.put(LOOPS, 3);
        STORES.put(LASHING, 1);
        STORES.put(BANDOLIER, 3);
        STORES.put(LAMP, 1);
        STORES.put(BAY, 1);
        STORE_ROLES = List.copyOf(STORES.keySet());
    }

    /** Item tags a datapack fills to say what a stack item weighs; checked before the material is. */
    private static final TagKey<Item> LIGHT = TagKey.create(Registries.ITEM, Feedback.id("pack_mass/light"));
    private static final TagKey<Item> HEAVY = TagKey.create(Registries.ITEM, Feedback.id("pack_mass/heavy"));
    private static final ResourceLocation LOAD_ID = Feedback.id("pack_load");
    private static final String OVER = "feedback_pack_over";

    public ModularBackpack(Properties properties) {
        super(properties);
    }

    /** Used sneaking on a block, a held pack is set down there ({@link PlacedPackBlock}). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive())
            return super.useOn(context);
        ItemStack stack = context.getItemInHand();
        // An unbuilt pack has no slots to open.
        if (slots(stack) < 9)
            return InteractionResult.FAIL;
        BlockPlaceContext place = new BlockPlaceContext(context);
        Level level = context.getLevel();
        BlockPos pos = place.getClickedPos();
        BlockState state = place.canPlace() ? FModular.PLACED_PACK.get().getStateForPlacement(place) : null;
        if (state == null || !level.isUnobstructed(state, pos, CollisionContext.of(player)) || !level.setBlock(pos, state, 11))
            return InteractionResult.FAIL;
        if (level.getBlockEntity(pos) instanceof PlacedPackBlockEntity be)
            be.setPack(stack);
        if (!level.isClientSide)
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1f, 0.9f);
        if (!player.getAbilities().instabuild)
            stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Puts {@code bag} in {@code player}'s first empty back slot; false when there is none. */
    static boolean putOn(Player player, ItemStack bag) {
        return CuriosApi.getCuriosInventory(player).map(inv -> inv.getStacksHandler("back").map(back -> {
            for (int i = 0; i < back.getSlots(); i++)
                if (back.getStacks().getStackInSlot(i).isEmpty()) {
                    inv.setEquippedCurio("back", i, bag);
                    return true;
                }
            return false;
        }).orElse(false)).orElse(false);
    }

    /** The worn pack, or null. */
    private static SlotResult worn(Player player) {
        return CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof ModularBackpack)).orElse(null);
    }

    /** The worn pack's stack, or empty. */
    public static ItemStack wornStack(Player player) {
        SlotResult r = worn(player);
        return r == null ? ItemStack.EMPTY : r.stack();
    }

    static int slots(ItemStack bag) {
        ModularFigures f = ModularStacks.figures(bag);
        return f == null ? 0 : Math.round(f.get(Fig.SLOTS));
    }

    /** Mounting points a fitting takes: the frame none (it gives some), the crafting pad most. */
    public static int cost(String role) {
        return role.equals(SHELL) || role.equals(STRAP) || role.equals(FRAME) ? 0
                : role.equals(PAD) ? ModularTuning.PACK_PAD_POINTS : ModularTuning.PACK_FITTING_POINTS;
    }

    /** Store kind of each slot of the extra row of {@code bag}, in a row of nine: 0 is never used there, a positive kind is a store, -1 a slot no fitting gives. Empty when there is no store. */
    public static int[] extraRow(ItemStack bag) {
        GearBuild d = ModularStacks.build(bag);
        int[] row = new int[9];
        java.util.Arrays.fill(row, -1);
        if (d == null)
            return new int[0];
        int at = 0;
        for (int k = 0; k < STORE_ROLES.size(); k++)
            if (d.fill(STORE_ROLES.get(k)) != null)
                for (int i = 0; i < STORES.get(STORE_ROLES.get(k)) && at < row.length; i++)
                    row[at++] = k + 1;
        return at == 0 ? new int[0] : row;
    }

    /** Whether a slot of {@code kind} (0 the fixed slots, else the store's index plus one) takes {@code stack}. Used on both sides so the client's prediction agrees. */
    public static boolean accepts(int kind, ItemStack stack) {
        if (kind < 0 || stack.getItem() instanceof ModularBackpack)
            return false;
        if (kind == 0)
            return true;
        return switch (STORE_ROLES.get(kind - 1)) {
            case HOLSTER -> stack.getMaxStackSize() == 1 && stack.isDamageableItem() && !(stack.getItem() instanceof ModularBed);
            case LOOPS -> stack.has(DataComponents.POTION_CONTENTS) || stack.getCapability(Capabilities.FluidHandler.ITEM) != null;
            case LASHING -> ModularBed.frameless(stack);
            case LAMP -> stack.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock() instanceof net.minecraft.world.level.block.LanternBlock;
            case BAY -> io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.is(stack);
            default -> stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.CartridgeItem
                    || stack.is(net.minecraft.tags.ItemTags.ARROWS);
        };
    }

    /** Opens the worn pack's contents for {@code player}; the key's payload lands here. */
    public static void open(ServerPlayer player) {
        SlotResult r = worn(player);
        if (r == null || ModularStacks.broken(r.stack()) || slots(r.stack()) < 9)
            return;
        ItemStack bag = r.stack();
        openMenu(player, bag, contents(bag, () -> weigh(player), who -> {
            SlotResult now = worn(player);
            return who == player && now != null && now.stack() == bag;
        }));
    }

    /** What each slot of {@code bag} takes ({@link #accepts}): the fixed rows, then the store row if it has one. */
    private static int[] kinds(ItemStack bag) {
        int[] extra = extraRow(bag);
        int fixed = Math.min(3, slots(bag) / 9);
        int[] kinds = new int[(fixed + (extra.length > 0 ? 1 : 0)) * 9];
        System.arraycopy(extra, 0, kinds, fixed * 9, extra.length);
        return kinds;
    }

    /** {@code bag}'s slots as a container that writes every change back to it, then runs {@code changed}. */
    static Container contents(ItemStack bag, Runnable changed, Predicate<Player> valid) {
        return new Contents(bag, kinds(bag), changed, valid);
    }

    /** Shows {@code player} the pack screen over {@code held}, the {@link #contents} of {@code bag}. */
    static void openMenu(ServerPlayer player, ItemStack bag, Container held) {
        int[] kinds = kinds(bag);
        int rows = kinds.length / 9;
        if (rows == 0)
            return;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PackMenu(id, inv, held, rows, kinds), bag.getHoverName()),
                buf -> PackMenu.write(buf, rows, kinds));
    }

    /** Whether there is anything in {@code bag}. */
    static boolean holdsAnything(ItemStack bag) {
        return bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext();
    }

    /** Whether {@code bag}'s lamp bracket holds a lantern. */
    static boolean lamp(ItemStack bag) {
        return fitted(bag, LAMP) && !stored(bag, LAMP).isEmpty();
    }

    /** {@code bag} as an onlooker sees it: nothing of its contents but the bedroll on the lashing. */
    static ItemStack look(ItemStack bag) {
        ItemStack seen = bag.copy();
        ItemStack roll = fitted(bag, LASHING) ? stored(bag, LASHING) : ItemStack.EMPTY;
        if (roll.isEmpty())
            seen.remove(DataComponents.CONTAINER);
        else
            seen.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(roll)));
        return seen;
    }

    /** Opens the 3x3 crafting grid from a fold-out pad: that of the placed pack looked at, else the worn pack's, on firm ground. */
    public static void openPad(ServerPlayer player) {
        PlacedPackBlockEntity placed = PlacedPackBlock.lookedAt(player, PAD);
        if (placed != null) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new CraftingMenu(id, inv, ContainerLevelAccess.create(player.level(), placed.getBlockPos())) {
                @Override
                public boolean stillValid(Player who) {
                    return Container.stillValidBlockEntity(placed, who);
                }
            }, Component.translatable("container.crafting")));
            return;
        }
        SlotResult r = worn(player);
        if (r == null || ModularStacks.broken(r.stack()) || ModularStacks.build(r.stack()) == null
                || ModularStacks.build(r.stack()).fill(PAD) == null)
            return;
        if (!player.onGround() || player.isInWater()) {
            player.displayClientMessage(Component.translatable("message.feedback.pack_pad_ground"), true);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new CraftingMenu(id, inv, ContainerLevelAccess.create(player.level(), player.blockPosition())) {
            @Override
            public boolean stillValid(Player who) {
                SlotResult w = worn(who);
                return w != null && who.onGround() && ModularStacks.build(w.stack()) != null && ModularStacks.build(w.stack()).fill(PAD) != null;
            }
        }, Component.translatable("container.crafting")));
    }

    /** The pack's slots as a container: read off the stack on opening, written back on every change. Each slot has a kind ({@link #accepts}). */
    private static final class Contents extends SimpleContainer {
        private final int[] kinds;
        private final Predicate<Player> valid;

        Contents(ItemStack bag, int[] kinds, Runnable changed, Predicate<Player> valid) {
            super(kinds.length);
            this.kinds = kinds;
            this.valid = valid;
            List<ItemStack> held = bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList();
            for (int i = 0; i < Math.min(kinds.length, held.size()); i++)
                setItem(i, held.get(i).copy());
            addListener(c -> {
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(
                        java.util.stream.IntStream.range(0, getContainerSize()).mapToObj(this::getItem).toList()));
                changed.run();
            });
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return accepts(kinds[slot], stack);
        }

        @Override
        public boolean stillValid(Player player) {
            return valid.test(player);
        }
    }

    // --- mass ------------------------------------------------------------------------------

    private static final Map<Item, Float> MASSES = new ConcurrentHashMap<>();
    private static int massGeneration = -1;

    /**
     * STAND-IN: {@code Mu} of one {@code item}: a mass-class tag first, else its material's density times its form's volume
     * (an iron ingot is a bit over a Mu), else a flat default. Replace when items carry a mass.
     */
    public static float massOf(Item item) {
        if (massGeneration != MaterialTable.generation()) {
            MASSES.clear();
            massGeneration = MaterialTable.generation();
        }
        return MASSES.computeIfAbsent(item, i -> {
            ItemStack one = new ItemStack(i);
            if (one.is(HEAVY))
                return ModularTuning.PACK_MASS_HEAVY;
            if (one.is(LIGHT))
                return ModularTuning.PACK_MASS_LIGHT;
            return Material.find(MaterialTable.get().materials(), i).map(l -> {
                FormType t = FormItems.types().get(l.form());
                return l.material().density().muPerMb() * (t == null ? FormType.DEFAULT_MB : t.mb()) / 1000f;
            }).filter(m -> m > 0f).orElse(ModularTuning.PACK_MASS_DEFAULT);
        });
    }

    /** {@code Mu} of the pack and everything in it, the stores' contents too. */
    public static float load(ItemStack bag) {
        ModularFigures f = ModularStacks.figures(bag);
        float total = f == null ? 0f : f.get(Fig.MASS);
        for (ItemStack s : bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems())
            total += io.github.soundgoodizerfan.feedback.logistics.store.Goods.unitMass(s) * s.getCount();
        return total;
    }

    // --- the wearer ------------------------------------------------------------------------

    private static final String WET = "feedback_pack_wet", LIT = "feedback_pack_lit", LIGHT_AT = "feedback_pack_light";

    /** Whether {@code bag} carries the fitting {@code role}. */
    public static boolean fitted(ItemStack bag, String role) {
        GearBuild d = ModularStacks.build(bag);
        return d != null && d.fill(role) != null;
    }

    /** The battery in {@code bag}'s battery fitting, or empty. */
    public static ItemStack battery(ItemStack bag) {
        int at = storeIndex(bag, BAY);
        List<ItemStack> held = bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList();
        return at >= 0 && at < held.size() && io.github.soundgoodizerfan.feedback.machine.battery.BatteryStack.is(held.get(at)) ? held.get(at) : ItemStack.EMPTY;
    }

    /** Puts {@code battery} (what a draw left of it) back in {@code bag}'s battery fitting. */
    public static void setBattery(ItemStack bag, ItemStack battery) {
        int at = storeIndex(bag, BAY);
        if (at < 0)
            return;
        java.util.ArrayList<ItemStack> held = new java.util.ArrayList<>(bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
        while (held.size() <= at)
            held.add(ItemStack.EMPTY);
        held.set(at, battery.copy());
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(held));
    }

    /** The worn pack's battery fitting's pack stack (so the cell in it can be written back), or empty with no pack or no fitting. */
    public static ItemStack wornWithBattery(Player player) {
        SlotResult r = worn(player);
        return r != null && !battery(r.stack()).isEmpty() ? r.stack() : ItemStack.EMPTY;
    }

    /** Index in the container list of the first slot of store {@code role}, or -1: fixed rows first, then the store's place in the extra row. */
    private static int storeIndex(ItemStack bag, String role) {
        int[] row = extraRow(bag);
        int kind = STORE_ROLES.indexOf(role) + 1;
        for (int i = 0; i < row.length; i++)
            if (row[i] == kind)
                return Math.min(3, slots(bag) / 9) * 9 + i;
        return -1;
    }

    /** The stack in store {@code role}'s first slot (empty if none). */
    public static ItemStack stored(ItemStack bag, String role) {
        int at = storeIndex(bag, role);
        List<ItemStack> held = bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList();
        return at < 0 || at >= held.size() ? ItemStack.EMPTY : held.get(at);
    }

    /** Whether the shell is made of a material with {@code trait}. */
    private static boolean shellIs(ItemStack bag, Material.Trait trait) {
        GearBuild d = ModularStacks.build(bag);
        GearBuild.Fill shell = d == null ? null : d.fill(SHELL);
        Material m = shell == null ? null : MaterialTable.get().materials().get(shell.material());
        return m != null && m.traits().contains(trait);
    }

    /**
     * Weighs the worn pack now: over its rating the wearer is slowed and flagged so they cannot sprint, and a pack whose strap is gone
     * drops off. A cloth shell soaks in water or rain unless it has an oiled coat. Called when a pack goes on or off, when its contents
     * change, at login, and every {@link ModularTuning#PACK_FALLBACK_TICKS} as a net.
     */
    public static void weigh(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(LOAD_ID);
        boolean over = false;
        boolean lit = false;
        SlotResult r = worn(player);
        if (r != null && ModularStacks.broken(r.stack())) {
            shed(player, r);
        } else if (r != null) {
            ItemStack bag = r.stack();
            ModularFigures f = ModularStacks.figures(bag);
            float load = load(bag);
            boolean wet = player.isInWaterOrRain() && !fitted(bag, COAT) && TideKinds.level(bag, "seal", player) + TideKinds.level(bag, "dry_attacker", player) == 0 && shellIs(bag, Material.Trait.FIBROUS);
            player.getPersistentData().putBoolean(WET, wet);
            if (wet)
                load *= ModularTuning.PACK_WET_FACTOR;
            over = f != null && load > f.get(Fig.CARRY) * GearKinds.carryShare(bag) * io.github.soundgoodizerfan.feedback.suit.ExoSuit.carryFactor(player);
            if (over)
                io.github.soundgoodizerfan.feedback.core.Awards.give(player, "progress/survival/heavy_load");
            if (over)
                speed.addTransientModifier(new AttributeModifier(LOAD_ID, -ModularTuning.PACK_OVERLOAD_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            lit = lamp(bag);
        }
        player.getPersistentData().putBoolean(OVER, over);
        player.getPersistentData().putBoolean(LIT, lit);
    }

    /** A pack going on or off the back weighs at once, after the slot has settled. */
    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (event.getFrom().getItem() instanceof ModularBackpack || event.getTo().getItem() instanceof ModularBackpack))
            player.server.execute(() -> weigh(player));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            weigh(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().putBoolean(LIT, false);
            light(player);
        }
    }

    /** Whether a lit, online wearer still follows the light at {@code pos}. */
    public static boolean holds(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        return level.players().stream().anyMatch(p -> p.getPersistentData().getBoolean(LIT)
                && p.getPersistentData().contains(LIGHT_AT) && p.getPersistentData().getLong(LIGHT_AT) == pos.asLong());
    }

    /** A lantern in the bracket lights the wearer: one light block at head height that follows, removed when it is not wanted. */
    private static void light(ServerPlayer player) {
        var data = player.getPersistentData();
        net.minecraft.core.BlockPos old = data.contains(LIGHT_AT) ? net.minecraft.core.BlockPos.of(data.getLong(LIGHT_AT)) : null;
        net.minecraft.core.BlockPos at = data.getBoolean(LIT) ? player.blockPosition().above() : null;
        var level = player.level();
        if (old != null && !old.equals(at)) {
            if (level.getBlockState(old).is(io.github.soundgoodizerfan.feedback.registry.FBlocks.PACK_LIGHT.get()))
                level.removeBlock(old, false);
            data.remove(LIGHT_AT);
        }
        if (at != null && !at.equals(old) && level.getBlockState(at).isAir()) {
            level.setBlock(at, io.github.soundgoodizerfan.feedback.registry.FBlocks.PACK_LIGHT.get().defaultBlockState(), 3);
            data.putLong(LIGHT_AT, at.asLong());
        }
    }

    /** Over the rating the pack cannot be sprinted in and the strap wears each second (a hard liner halves it); a naked cloth shell burns, a warm liner thaws; now and then the pack is weighed anyway. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;
        var data = player.getPersistentData();
        boolean over = data.getBoolean(OVER);
        if (over)
            player.setSprinting(false);
        if (data.getBoolean(LIT) || data.contains(LIGHT_AT)) {
            if (player.tickCount % 10 == 0)
                light(player);
        }
        if (player.tickCount % 20 != 0) {
            if (player.tickCount % ModularTuning.PACK_FALLBACK_TICKS == 10)
                weigh(player);
            return;
        }
        SlotResult r = worn(player);
        if (r == null) {
            if (over)
                weigh(player);
            return;
        }
        ItemStack bag = r.stack();
        boolean wear = over && (!fitted(bag, LINER) || player.tickCount % 40 == 0);
        if (player.isOnFire() && shellIs(bag, Material.Trait.FLAMMABLE) && scorches(bag, player)) {
            bag.setDamageValue(Math.min(bag.getMaxDamage() - 1, bag.getDamageValue() + GearKinds.packWear(bag, ModularTuning.PACK_SCORCH_WEAR)));
            ModularStacks.refresh(bag);
            wear = true;
        }
        if (wear) {
            if (over)
                bag.setDamageValue(Math.min(bag.getMaxDamage() - 1, bag.getDamageValue() + GearKinds.packWear(bag, ModularTuning.PACK_OVERLOAD_WEAR)));
            ModularStacks.refresh(bag);
        }
        if (player.getTicksFrozen() > 0 && fitted(bag, WARM))
            player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - ModularTuning.PACK_THAW_TICKS));
        if (wear || over || data.getBoolean(WET) != (player.isInWaterOrRain() && !fitted(bag, COAT) && TideKinds.level(bag, "seal", player) + TideKinds.level(bag, "dry_attacker", player) == 0 && shellIs(bag, Material.Trait.FIBROUS)))
            weigh(player);
        else if (player.tickCount % ModularTuning.PACK_FALLBACK_TICKS == 0)
            weigh(player);
    }

    /** Whether this tick's fire reaches the shell: all of it with no patch, else the share the patch's metal conducts. */
    private static boolean scorches(ItemStack bag, Player player) {
        if (!fitted(bag, PATCH))
            return true;
        ModularFigures f = ModularStacks.figures(bag);
        float c = f == null ? 0f : f.get(Fig.FIRE_CONDUCT);
        return player.getRandom().nextFloat() < c / (c + ModularTuning.PACK_PATCH_HALF_CONDUCT);
    }

    /** The quick-release buckle: the pack comes off at once and lands at the wearer's feet, contents and all. */
    public static void release(ServerPlayer player) {
        SlotResult r = worn(player);
        if (r == null || !fitted(r.stack(), BUCKLE))
            return;
        ItemStack bag = r.stack().copy();
        CuriosApi.getCuriosInventory(player).ifPresent(inv ->
                inv.setEquippedCurio(r.slotContext().identifier(), r.slotContext().index(), ItemStack.EMPTY));
        player.drop(bag, false);
    }

    /** Beds down in the bedroll on the lashing, without taking it out: that of the placed pack looked at, else the worn pack's. */
    public static void sleep(ServerPlayer player) {
        PlacedPackBlockEntity placed = PlacedPackBlock.lookedAt(player, LASHING);
        if (placed != null) {
            ItemStack roll = stored(placed.pack(), LASHING).copy();
            // Through the shared container, so a player who has the pack open cannot write the unworn bedroll back.
            if (roll.getItem() instanceof ModularBed && ModularBed.rest(player, roll))
                placed.contents().setItem(storeIndex(placed.pack(), LASHING), roll);
            return;
        }
        SlotResult r = worn(player);
        if (r == null || !fitted(r.stack(), LASHING))
            return;
        ItemStack bag = r.stack();
        int at = storeIndex(bag, LASHING);
        List<ItemStack> held = new java.util.ArrayList<>(bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().toList());
        if (at < 0 || at >= held.size() || !(held.get(at).getItem() instanceof ModularBed))
            return;
        ItemStack roll = held.get(at).copy();
        if (ModularBed.rest(player, roll)) {
            held.set(at, roll);
            bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(held));
        }
    }

    /** The strap has let go: the pack, contents and all, drops off the wearer. */
    private static void shed(ServerPlayer player, SlotResult r) {
        ItemStack bag = r.stack().copy();
        CuriosApi.getCuriosInventory(player).ifPresent(inv ->
                inv.setEquippedCurio(r.slotContext().identifier(), r.slotContext().index(), ItemStack.EMPTY));
        player.drop(bag, true);
        player.displayClientMessage(Component.translatable("message.feedback.pack_strap_broke"), true);
    }
}
