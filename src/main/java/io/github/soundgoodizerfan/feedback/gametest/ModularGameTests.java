// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularRework;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * The load-bearing parts of the modular core: a pattern
 * of parts at the Engineering Table makes the item, the bake is physics (a heavier head hits harder and swings slower),
 * the hardness gate is arithmetic on the edge, and a worn item is mended by its own stuff.
 */
@GameTestHolder(Feedback.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModularGameTests {

    /** What the Engineering Table's slots make from these stacks, equal ones stacked in one slot as a player would. */
    private static ItemStack craft(GameTestHelper helper, List<ItemStack> stacks) {
        List<ItemStack> slots = new ArrayList<>();
        for (ItemStack s : stacks) {
            if (s.isEmpty())
                continue;
            ItemStack same = slots.stream().filter(o -> ItemStack.isSameItemSameComponents(o, s)).findFirst().orElse(null);
            if (same != null)
                same.grow(s.getCount());
            else
                slots.add(s.copy());
        }
        while (slots.size() < ModularAssembly.GRID_SLOTS)
            slots.add(ItemStack.EMPTY);
        return ModularAssembly.infer(slots, ItemStack.EMPTY, ClientMaterials.on(helper.getLevel()), GearData.on(helper.getLevel()))
                .map(ModularAssembly.Match::tool).orElseGet(() -> {
                    helper.fail("the slots should have made a modular item");
                    return ItemStack.EMPTY;
                });
    }

    /** A shaped part as the hammer makes it: {@code cells} of {@code stock} in one part item. */
    static ItemStack part(GameTestHelper helper, net.neoforged.neoforge.registries.DeferredItem<?> item, Item stock, int cells) {
        var located = io.github.soundgoodizerfan.feedback.process.Material.find(
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials(), stock);
        if (located.isEmpty())
            helper.fail(stock + " is in no material file");
        return part(helper, item, located.get().id(), located.get().form(), cells);
    }

    /** As above for a material and form named outright. */
    static ItemStack part(GameTestHelper helper, net.neoforged.neoforge.registries.DeferredItem<?> item, net.minecraft.resources.ResourceLocation material, String form, int cells) {
        ItemStack out = new ItemStack(item.get());
        // The part item's own id and its material slots, as the hammer stamps them (the assembly looks the part up by this id).
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.get());
        var gp = GearData.get().parts().get(id);
        java.util.Map<String, net.minecraft.resources.ResourceLocation> slots = new java.util.LinkedHashMap<>();
        if (gp == null)
            helper.fail(id + " is no part in the gear data");
        else
            gp.materials().forEach((n, m) -> slots.put(n, m.fixed().isEmpty() ? material : net.minecraft.resources.ResourceLocation.parse(m.fixed())));
        String variant = gp == null || gp.variants().isEmpty() ? "" : gp.variants().get(0).name();
        out.set(FModular.FILL.get(), new io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill(id, variant, slots, form, cells,
                java.util.Map.of(), 1f, 0));
        return out;
    }

    static ItemStack partOf(GameTestHelper helper, String id, Item stock, int cells) {
        return part(helper, FModular.PARTS.stream().filter(p -> p.getId().getPath().equals(id)).findFirst().orElseThrow(), stock, cells);
    }

    /** The leather binding every handled tool's pattern asks for, one cell. */
    static ItemStack binding(GameTestHelper helper) {
        return partOf(helper, "tool_binding", Items.LEATHER, 1);
    }

    /** A pickaxe head of three over two handles and a binding, made of whatever the head item is. */
    static ItemStack pickaxe(GameTestHelper helper, Item head) {
        ItemStack h = partOf(helper, "pickaxe_head", head, 3);
        ItemStack s = new ItemStack(Items.STICK);
        return craft(helper, List.of(h, s, s, binding(helper)));
    }

    /** The ranking shortcut (figures baked straight from the drawing) reads what the full prediction reads, for every type's starter. */
    @GameTest(template = "empty")
    public static void figuresOfMatchesPredict(GameTestHelper helper) {
        var mats = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
        GearData data = GearData.get();
        List<String> off = new ArrayList<>();
        for (var id : data.all().keySet()) {
            var d = io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.starter(id, data, mats);
            if (d.isEmpty())
                continue;
            var full = io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.predict(d.get(), data, mats);
            var quick = io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.figuresOf(d.get(), data, mats);
            if (full.isEmpty() || quick.isEmpty())
                continue; // no shortcut for this type: the board falls back to predict
            for (Fig f : Fig.values())
                if (Math.abs(full.get().get(f) - quick.get().get(f)) > 1e-4f * Math.max(1f, Math.abs(full.get().get(f))))
                    off.add(id.getPath() + " " + f + " " + full.get().get(f) + "/" + quick.get().get(f));
        }
        helper.assertTrue(off.isEmpty(), "figuresOf differs from predict: " + off);
        helper.succeed();
    }

    /**
     * The Blueprint Table's dock slots (the main inventory, after the shelf mirror) sit where the screen draws them and shift-click through
     * them: paper from the inventory reaches the paper slot, paper from the table goes to the hotbar and then to the dock, and a shelf
     * mirror slot never moves.
     */
    @GameTest(template = "empty")
    public static void blueprintDockSlots(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var inv = player.getInventory();
        var menu = new io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu(1, inv);
        int hotbar = 4, main = hotbar + 9 + io.github.soundgoodizerfan.feedback.modular.blueprint.ShelfBlueprints.MAX;
        for (int i = 0; i < 9; i++)
            helper.assertTrue(menu.slots.get(hotbar + i).getContainerSlot() == i, "hotbar slot " + i + " is not inventory slot " + i);
        for (int i = 0; i < 27; i++) {
            var slot = menu.slots.get(main + i);
            helper.assertTrue(slot.getContainerSlot() == 9 + i, "dock slot " + i + " is inventory slot " + slot.getContainerSlot());
            helper.assertTrue(slot.x == io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu.HOTBAR_X + i % 9 * 18
                    && slot.y == io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintTableMenu.DOCK_Y + i / 9 * 18, "dock slot " + i + " is not on its grid place");
            helper.assertTrue(!slot.isActive(), "a folded dock slot " + i + " is active");
        }
        // paper in the dock goes to the paper slot
        inv.setItem(9, new ItemStack(Items.PAPER));
        menu.quickMoveStack(player, main);
        helper.assertTrue(menu.getSlot(0).getItem().is(Items.PAPER) && inv.getItem(9).isEmpty(), "paper in the dock did not reach the paper slot");
        // paper from the table goes to the first free hotbar slot
        menu.quickMoveStack(player, 0);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && has(inv, 0, 9, Items.PAPER), "paper from the table did not go to the hotbar");
        // with the hotbar full it goes on to the dock
        for (int i = 0; i < 9; i++)
            inv.setItem(i, new ItemStack(Items.DIRT));
        menu.getSlot(0).set(new ItemStack(Items.PAPER));
        menu.quickMoveStack(player, 0);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && has(inv, 9, 36, Items.PAPER), "paper from the table did not go to the dock when the hotbar was full");
        // a shelf mirror slot never moves
        helper.assertTrue(menu.quickMoveStack(player, hotbar + 9).isEmpty(), "a shelf mirror slot moved");
        helper.succeed();
    }

    private static boolean has(net.minecraft.world.entity.player.Inventory inv, int from, int to, Item item) {
        for (int i = from; i < to; i++)
            if (inv.getItem(i).is(item))
                return true;
        return false;
    }

    /** A ring band and a gem make a ring with the gem as its stone (a gem once went to the accent, then to no ring at all). */
    @GameTest(template = "empty")
    public static void ringTakesGemAsStone(GameTestHelper helper) {
        ItemStack band = partOf(helper, "ring_band", Items.GOLD_INGOT, 1);
        for (Item gem : List.of(Items.DIAMOND, Items.AMETHYST_SHARD, Items.EMERALD)) {
            ItemStack ring = craft(helper, List.of(band, new ItemStack(gem)));
            var design = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(ring);
            helper.assertTrue(design != null && design.type().getPath().equals("ring"), gem + " with a band made " + ring);
            helper.assertTrue(design.fill("ring_stone") != null && design.fill("ring_accent") == null, gem + " should be the ring's stone, got " + design.fills());
        }
        // an attuned gem carries MADE_OF for what is written on it, and is still the ring's stone
        var found = io.github.soundgoodizerfan.feedback.process.Material.find(
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials(), Items.DIAMOND).orElseThrow();
        ItemStack attuned = new ItemStack(Items.DIAMOND);
        attuned.set(FModular.FILL.get(), io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill
                .stock(found.id(), found.form(), 1).withAttuned("fulgur", 1f));
        var withAttuned = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(craft(helper, List.of(band, attuned)));
        helper.assertTrue(withAttuned != null && withAttuned.fill("ring_stone") != null, "an attuned gem should still be the ring's stone, got " + withAttuned);
        // the same band in ceramic steel, through the Engineering Table's second pass (a start, one type)
        for (String form : List.of("plate", "ingot", "sheet")) {
            ItemStack ceramic = part(helper, FModular.PARTS.stream().filter(pt -> pt.getId().getPath().equals("ring_band")).findFirst().orElseThrow(),
                    io.github.soundgoodizerfan.feedback.Feedback.id("ceramic_steel_armour"), form, 1);
            List<ItemStack> grid = new ArrayList<>(List.of(ceramic, new ItemStack(Items.DIAMOND)));
            while (grid.size() < ModularAssembly.GRID_SLOTS)
                grid.add(ItemStack.EMPTY);
            var types = GearData.on(helper.getLevel());
            var made = ModularAssembly.infer(grid, ItemStack.EMPTY, ClientMaterials.on(helper.getLevel()),
                    types,
                    t -> true, new io.github.soundgoodizerfan.feedback.modular.type.ModularFit.Start(0, -1f));
            helper.assertTrue(made.isPresent(), "a ceramic steel band (" + form + ") with a gem should make a ring through the engineering pass");
        }
        helper.succeed();
    }

    /** The blueprint board's tree layout gives every part of every type its own cell, so no two nodes can overlap. */
    @GameTest(template = "empty")
    public static void boardLayoutNeverOverlaps(GameTestHelper helper) {
        GearData.on(helper.getLevel()).types().forEach((id, type) -> {
            List<String> roles = new ArrayList<>(type.sockets().keySet());
            List<int[]> edges = new ArrayList<>();
            type.sockets().forEach((name, s) -> {
                if (!s.on().isEmpty() && roles.contains(s.on()))
                    edges.add(new int[]{roles.indexOf(name), roles.indexOf(s.on())});
            });
            int n = roles.size();
            int[] hint = new int[n];
            java.util.Arrays.fill(hint, -1);
            float[] seed = new float[n];
            for (int i = 0; i < n; i++)
                seed[i] = i;
            float gap = io.github.soundgoodizerfan.feedback.modular.blueprint.BoardTree.minSeparation(
                    io.github.soundgoodizerfan.feedback.modular.blueprint.BoardTree.place(n, edges, hint, seed, seed));
            helper.assertTrue(n < 2 || gap >= 0.999f, id + " board nodes overlap, separation " + gap);
        });
        helper.succeed();
    }

    /** Gold is soft and nearly three times iron's density: a heavy head that swings slow and bites poorly. */
    @GameTest(template = "empty")
    public static void heavierHeadHitsHarderAndSwingsSlower(GameTestHelper helper) {
        ModularFigures iron = ModularStacks.figures(pickaxe(helper, Items.IRON_INGOT));
        ModularFigures gold = ModularStacks.figures(pickaxe(helper, Items.GOLD_INGOT));
        helper.assertTrue(gold.get(Fig.IMPACT) > iron.get(Fig.IMPACT), "a gold head carries more per blow than iron");
        helper.assertTrue(gold.get(Fig.SWING) < iron.get(Fig.SWING), "a gold head swings slower than iron");
        helper.assertTrue(gold.get(Fig.DIG_SPEED) < iron.get(Fig.DIG_SPEED), "soft gold digs slower despite the weight");
        helper.succeed();
    }

    /** Hardness is the gate: gold cannot take iron ore, iron cannot take obsidian, diamond can. */
    @GameTest(template = "empty")
    public static void hardnessGatesWhatDrops(GameTestHelper helper) {
        Tool soft = pickaxe(helper, Items.GOLD_INGOT).get(DataComponents.TOOL);
        // Vanilla iron is cast iron, brittle at the edge: wrought iron is the iron age's tough one.
        Tool iron = pickaxe(helper, net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Feedback.id("wrought_iron_ingot"))).get(DataComponents.TOOL);
        Tool diamond = pickaxe(helper, Items.DIAMOND).get(DataComponents.TOOL);
        helper.assertTrue(!soft.isCorrectForDrops(Blocks.IRON_ORE.defaultBlockState()), "gold is too soft for iron ore");
        helper.assertTrue(iron.isCorrectForDrops(Blocks.IRON_ORE.defaultBlockState()), "iron takes iron ore");
        helper.assertTrue(iron.isCorrectForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "iron takes diamond ore");
        helper.assertTrue(!iron.isCorrectForDrops(Blocks.OBSIDIAN.defaultBlockState()), "iron cannot take obsidian");
        helper.assertTrue(diamond.isCorrectForDrops(Blocks.OBSIDIAN.defaultBlockState()), "diamond takes obsidian");
        helper.succeed();
    }

    /** The stuff the head is made of puts durability back; a spent item stops at one point, not zero. */
    @GameTest(template = "empty")
    public static void mendingAndBreaking(GameTestHelper helper) {
        ItemStack pick = pickaxe(helper, Items.IRON_INGOT);
        // A hafted tool is broken when every face is spent: wear the one face right out.
        io.github.soundgoodizerfan.feedback.modular.schema.GearFaces.wear(pick, pick.getMaxDamage() * 2);
        helper.assertTrue(ModularStacks.broken(pick), "one point from the limit is broken");
        helper.assertTrue(ModularStacks.cap(pick, 5) == 0, "a broken item takes no further damage");
        ItemStack ingot = new ItemStack(Items.IRON_INGOT);
        ItemStack mended = ModularRework.rework(pick, List.of(ingot), ClientMaterials.on(helper.getLevel()), GearData.on(helper.getLevel()))
                .orElseThrow();
        helper.assertTrue(mended.getDamageValue() < pick.getDamageValue(), "an iron ingot mends an iron head");
        helper.succeed();
    }

    /** A weak string is the limit: stiffer limbs on it overload it and shoot no faster. */
    @GameTest(template = "empty")
    public static void stiffLimbsShootFasterAndDrawSlower(GameTestHelper helper) {
        net.minecraft.world.item.Item steelRod = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(io.github.soundgoodizerfan.feedback.Feedback.id("steel_rod"));
        ItemStack w = new ItemStack(Items.STRING);
        // The limbs are one shaped part of three cells; the string is three of its own.
        ModularFigures wood = ModularStacks.figures(craft(helper, List.of(partOf(helper, "bow_limbs", Items.STICK, 3), w, w, w)));
        ModularFigures steel = ModularStacks.figures(craft(helper, List.of(partOf(helper, "bow_limbs", steelRod, 3), w, w, w)));
        helper.assertTrue(wood.get(Fig.VELOCITY) >= 0.95f && wood.get(Fig.VELOCITY) < 1.15f, "a wooden bow is at least vanilla's speed, got " + wood.get(Fig.VELOCITY));
        // The string still holds only so much (a plain string is overloaded by stiff limbs), and the heavy limb now counts: it draws slower and is not faster.
        helper.assertTrue(steel.get(Fig.DRAW) >= wood.get(Fig.DRAW) - 1e-3f, "stiff limbs draw no faster: " + steel.get(Fig.DRAW) + " against " + wood.get(Fig.DRAW));
        helper.assertTrue(steel.get(Fig.VELOCITY) <= wood.get(Fig.VELOCITY) + 1e-3f, "under a plain string heavy steel limbs shoot no faster: " + steel.get(Fig.VELOCITY) + " against " + wood.get(Fig.VELOCITY));
        helper.assertTrue(steel.get(Fig.JOINT) > wood.get(Fig.JOINT) && steel.get(Fig.JOINT) > 1, "a plain string is overloaded by steel limbs");
        helper.succeed();
    }

    /** Plate stops more the better the plate is, and heavy metal slows the wearer. */
    @GameTest(template = "empty")
    public static void betterPlateStopsMore(GameTestHelper helper) {
        ItemStack i = new ItemStack(Items.IRON_INGOT);
        ItemStack d = new ItemStack(Items.DIAMOND);
        ItemStack g = new ItemStack(Items.GOLD_INGOT);
        ItemStack e = ItemStack.EMPTY;
        ItemStack ironChest = craft(helper, List.of(partOf(helper, "chestplate_plate", i.getItem(), 8), e));
        ItemStack diamondChest = craft(helper, List.of(partOf(helper, "chestplate_plate", d.getItem(), 8), e));
        ItemStack goldChest = craft(helper, List.of(partOf(helper, "chestplate_plate", g.getItem(), 8), e));
        helper.assertTrue(ironChest.is(FModular.CHESTPLATE.get()), "eight plates in the chest shape are a chestplate");
        float iron8 = ModularStacks.figures(ironChest).get(Fig.ARMOUR);
        helper.assertTrue(iron8 > 5 && iron8 < 7, "an iron chestplate gives near 6, got " + iron8);
        helper.assertTrue(ModularStacks.figures(diamondChest).get(Fig.ARMOUR) > iron8, "diamond stops more than iron");
        helper.assertTrue(ModularStacks.figures(goldChest).get(Fig.ARMOUR) < iron8, "soft gold stops less than iron");
        helper.assertTrue(ModularStacks.figures(goldChest).get(Fig.MASS) > ModularStacks.figures(ironChest).get(Fig.MASS),
                "a gold chestplate is heavier to carry");
        helper.succeed();
    }

    /**
     * What the testing commands stand on, run without a player: {@code /feedback give build} and {@code give build parts} (every type's starter and every
     * pool gun builds and breaks into parts), {@code give blueprint} (the figures a held item's design predicts), {@code give rite all} (a rite for
     * every effect), {@code set potion learn all}, {@code show computers}, {@code audit materials} and {@code summon gunskeleton} (an early gun arms a skeleton).
     * Bit once: the gun pool's files were in a retired format, so the pool loaded empty and the skeleton command always refused.
     */
    @GameTest(template = "empty")
    public static void commandLogicHolds(GameTestHelper helper) {
        var data = GearData.get();
        var mats = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
        List<String> bad = new ArrayList<>();
        for (var id : data.all().keySet()) {
            var design = io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.starter(id, data, mats);
            if (design.isEmpty() || data.all().get(id).behaviour().equals("dish"))
                continue; // a dish is cooked, not built at the Engineering Table
            try {
                ItemStack bp = new ItemStack(FModular.BLUEPRINT.get());
                bp.set(FModular.BUILD.get(), design.get());
                if (io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.predict(design.get(), data, mats).isEmpty())
                    bad.add(id + ": blueprint predicts no figures");
                if (io.github.soundgoodizerfan.feedback.command.GiveCommands.toolFor(bp).isEmpty())
                    bad.add(id + ": build gives nothing");
                if (io.github.soundgoodizerfan.feedback.command.GiveCommands.toolPartsFor(design.get()).isEmpty())
                    bad.add(id + ": build parts gives nothing");
            } catch (Throwable t) {
                bad.add(id + ": " + t);
            }
        }
        var pool = io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool.get();
        helper.assertTrue(pool.earlyIds().size() > 0, "the gun pool has early guns for a skeleton");
        var skeleton = net.minecraft.world.entity.EntityType.SKELETON.create(helper.getLevel());
        helper.assertTrue(io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons.equip(skeleton, pool.drawEarly(helper.getLevel().random)),
                "an early pool gun arms a skeleton");
        for (var effect : io.github.soundgoodizerfan.feedback.modular.attunement.Attunements.get().effects().values())
            if (io.github.soundgoodizerfan.feedback.modular.attunement.Rites.of(effect.id(), 1f).isEmpty())
                bad.add(effect.id() + ": no rite item");
        helper.assertTrue(!io.github.soundgoodizerfan.feedback.potion.PotionKnowledge.everything(
                io.github.soundgoodizerfan.feedback.potion.PotionMap.get().on("water")).equals(io.github.soundgoodizerfan.feedback.potion.PotionKnowledge.EMPTY),
                "set potion learn all teaches something");
        try {
            io.github.soundgoodizerfan.feedback.control.computer.ComputerStore.get(helper.getLevel().getServer()).all();
            io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns.materialAudit(data.types(), mats);
        } catch (Throwable t) {
            bad.add("computers or audit: " + t);
        }
        helper.assertTrue(bad.isEmpty(), "command logic: " + bad);
        helper.succeed();
    }

    /**
     * Bug: at the Woodworking Table the bed frame animates into the result slot and yields no item. The client presses pick then make; seven oak
     * planks and a wooden axe must put a bed frame in the player's hands, the whole menu path and not just the shaping.
     */
    @GameTest(template = "empty")
    public static void woodworkingMakesBedFrame(GameTestHelper helper) {
        var pos = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(pos, FModular.WOODWORKING_TABLE.get().defaultBlockState());
        var table = (io.github.soundgoodizerfan.feedback.modular.bench.StationBlockEntity) helper.getBlockEntity(pos);
        table.setItem(io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity.HAMMER,
                craft(helper, List.of(partOf(helper, "axe_head", Items.IRON_INGOT, 3), new ItemStack(Items.STICK), new ItemStack(Items.STICK), binding(helper))));
        table.setItem(io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity.TOOL, new ItemStack(Items.OAK_PLANKS, 7));
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "bench-tester");
        var player = new net.minecraft.server.level.ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, net.minecraft.server.level.ClientInformation.createDefault());
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false));
        var menu = new io.github.soundgoodizerfan.feedback.modular.bench.StationMenu(1, player.getInventory(), table,
                io.github.soundgoodizerfan.feedback.modular.bench.Station.WOODWORKING);
        var options = io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.options(menu.shapes(helper.getLevel()));
        List<String> bad = new ArrayList<>();
        // a first refresh notes the centre item (and clears any pick), as putting the planks in does at the real bench
        menu.clickMenuButton(player, io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu.BTN_DESELECT);
        for (int i = 0; i < options.size(); i++) {
            if (!options.get(i).item().getPath().equals("bed_frame"))
                continue;
            int before = player.getInventory().countItem(FModular.PARTS.stream().filter(x -> x.getId().getPath().equals("bed_frame")).findFirst().orElseThrow().get());
            menu.clickMenuButton(player, io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu.BTN_PICK + i);
            menu.clickMenuButton(player, io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu.BTN_MAKE);
            int after = player.getInventory().countItem(FModular.PARTS.stream().filter(x -> x.getId().getPath().equals("bed_frame")).findFirst().orElseThrow().get());
            if (after != before + 1)
                bad.add(options.get(i).variant().name() + ": bed frames " + before + " -> " + after);
        }
        helper.assertTrue(bad.isEmpty(), "bed frame from oak planks through the menu: " + bad);
        helper.succeed();
    }

    /**
     * The bench sends a shape as its index in a scan of the types and parts, so a server and its client must scan in one order: sorted, never
     * {@code Map.copyOf}'s per-JVM random one.
     */
    @GameTest(template = "empty")
    public static void gearDataScansInSortedOrder(GameTestHelper helper) {
        var data = GearData.get();
        for (var map : List.of(data.types().keySet(), data.dishes().keySet(), data.parts().keySet()))
            helper.assertTrue(new ArrayList<>(map).equals(map.stream().sorted().toList()), "gear data iterates in sorted order: " + map.stream().limit(5).toList());
        helper.succeed();
    }

    /** Every plank item with a material must make both bed frame shapes at the Woodworking Table. */
    @GameTest(template = "empty")
    public static void everyPlankMakesBedFrame(GameTestHelper helper) {
        var level = helper.getLevel();
        var mats = ClientMaterials.on(level);
        var station = io.github.soundgoodizerfan.feedback.modular.bench.Station.WOODWORKING;
        var frames = io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.options(GearData.on(level)).stream()
                .filter(o -> o.item().getPath().equals("bed_frame")).toList();
        List<String> bad = new ArrayList<>();
        for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var located = io.github.soundgoodizerfan.feedback.process.Material.find(mats, item);
            if (located.isEmpty() || !located.get().form().endsWith("planks"))
                continue;
            for (var o : frames)
                if (io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.make(station, o, List.of(new ItemStack(item, 7)), mats, level).isEmpty())
                    bad.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item) + "/" + o.variant().name() + " takes="
                            + io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping.takes(station, o, located.get()));
        }
        helper.assertTrue(bad.isEmpty(), "planks that make no bed frame: " + bad);
        helper.succeed();
    }

    /**
     * The blow phase's order (DamageResolver): the attacker's flats go on before any defender cut, so a defender's multiplier scales the whole
     * blow. A silver pick's smite flat on an undead target held by a tether (a defender multiplier listed before the weapon perks until
     * 2026-12-17) must come out exactly the tether's multiple of the same blow untethered.
     */
    @GameTest(template = "empty")
    public static void blowFlatsBeforeDefenderCuts(GameTestHelper helper) {
        var silver = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().get(Feedback.id("silver"));
        Item ingot = silver == null ? null : silver.item(Feedback.id("silver"), "ingot").orElse(null);
        if (ingot == null) {
            helper.fail("silver should have an ingot");
            return;
        }
        ItemStack pick = pickaxe(helper, ingot);
        var attacker = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 1, 2, 1);
        attacker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
        var target = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 3, 2, 1);
        float free = blow(attacker, target);
        float vulnerability = 2f;
        io.github.soundgoodizerfan.feedback.combat.tether.Tethers.add(target, new io.github.soundgoodizerfan.feedback.combat.tether.Tether(
                java.util.UUID.randomUUID(), new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Anchor.AtPoint(target.position()), 4f, 0f,
                vulnerability, new io.github.soundgoodizerfan.feedback.combat.tether.Tether.Release(0d, 200)));
        float held = blow(attacker, target);
        helper.assertTrue(free > 4f, "the silver pick's smite should add to a 4-point blow on a zombie, got " + free);
        helper.assertTrue(Math.abs(held - free * vulnerability) < 1e-3f,
                "a tether's " + vulnerability + "x should scale the whole blow with its smite flat: free " + free + ", held " + held);
        helper.succeed();
    }

    private static float blow(net.minecraft.world.entity.LivingEntity attacker, net.minecraft.world.entity.LivingEntity target) {
        var event = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(target,
                new net.neoforged.neoforge.common.damagesource.DamageContainer(attacker.damageSources().mobAttack(attacker), 4f));
        io.github.soundgoodizerfan.feedback.combat.DamageResolver.blow(event);
        return event.getAmount();
    }
}
