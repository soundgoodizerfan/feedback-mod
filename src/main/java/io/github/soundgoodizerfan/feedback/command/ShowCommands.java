// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.command;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelCommand;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStore;
import io.github.soundgoodizerfan.feedback.geology.BasinState;
import io.github.soundgoodizerfan.feedback.registry.FVillage;
import io.github.soundgoodizerfan.feedback.space.SpaceTravel;
import io.github.soundgoodizerfan.feedback.space.SpaceTrigger;
import io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable;
import io.github.soundgoodizerfan.feedback.vehicle.AirDrag;
import io.github.soundgoodizerfan.feedback.vehicle.Gravity;
import io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning;
import io.github.soundgoodizerfan.feedback.village.BuysTable;
import io.github.soundgoodizerfan.feedback.village.GoodsTable;
import io.github.soundgoodizerfan.feedback.village.Guilds;
import io.github.soundgoodizerfan.feedback.village.Ledger;
import io.github.soundgoodizerfan.feedback.village.Order;
import io.github.soundgoodizerfan.feedback.village.OrderWords;
import io.github.soundgoodizerfan.feedback.village.VillageEconomy;
import io.github.soundgoodizerfan.feedback.worldgen.OreVeinFeature;
import io.github.soundgoodizerfan.feedback.worldgen.OreVeinTable;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** {@code /feedback show ...}: prints hidden server state exactly. What the client can show by itself is in {@code client/ClientCommands}. */
final class ShowCommands {

    private static final double LOOK_REACH = 16;

    private ShowCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("show")
                .then(Commands.literal("space").executes(ShowCommands::space))
                .then(Commands.literal("basin").executes(ShowCommands::basin))
                .then(Commands.literal("villager").executes(ShowCommands::villager))
                .then(Commands.literal("computers").executes(ShowCommands::computers))
                .then(Commands.literal("vein").executes(c -> vein(c, null))
                        .then(Commands.argument("deposit", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggestResource(
                                        OreVeinTable.get().entries().stream().map(v -> v.id().orElseThrow()), b))
                                .executes(c -> vein(c, net.minecraft.commands.arguments.ResourceLocationArgument.getId(c, "deposit")))))
                .then(FeelCommand.node());
    }

    private static String f(String format, Object... args) {
        return String.format(Locale.ROOT, format, args);
    }

    /** What the crossing trigger sees for the body you stand on or look at. */
    private static int space(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        var body = SpaceTravel.bodyOf(player);
        if (body == null)
            throw FCommands.error("space.no_body");
        var level = player.serverLevel();
        double y = body.logicalPose().position().y();
        var vel = ServerSubLevelContainer.getContainer(level).physicsSystem().getPhysicsHandle(body).getLinearVelocity(new Vector3d());
        double speed = vel.length(), mass = body.getMassTracker().getMass();
        double density = AirDensityTable.at(level, y);
        Vector3d along = speed < 1e-3 ? new Vector3d(0, 1, 0)
                : body.logicalPose().transformNormalInverse(new Vector3d(vel).div(speed), new Vector3d());
        double area = AirDrag.area(body, along), k = VehicleTuning.AIR_DRAG, weight = mass * Gravity.of(level);
        FCommands.say(c, "space.place", f("%.1f", y), f("%.3f", density), SpaceTrigger.held(body.getUniqueId()));
        return FCommands.say(c, "space.forces", f("%.1f", speed), f("%.0f", mass), f("%.2f", area), f("%.0f", k * density * area * speed * speed),
                f("%.0f", weight), f("%.0f", Math.sqrt(weight / Math.max(1e-6, k * density * area))));
    }

    /** The basin under the caller's column: what is left, its pressure and its grade. */
    private static int basin(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var level = c.getSource().getLevel();
        BasinState.Entry b = BasinState.at(level, net.minecraft.core.BlockPos.containing(c.getSource().getPosition()));
        if (b == null)
            throw FCommands.error("basin.none");
        FCommands.say(c, "basin.where", b.fluid().toString(), b.centre().toShortString(), b.radius());
        FCommands.say(c, "basin.left", b.remainingMb(), b.volumeMb(), f("%.1f", 100.0 * b.remainingMb() / b.volumeMb()), f("%.1f", b.pressure().value()));
        return FCommands.say(c, "basin.grade", f("%.3f", b.grade().density()), f("%.3f", b.grade().sulfur()), f("%.3f", b.grade().lightFraction()),
                f("%.3f", b.grade().xp()));
    }

    /** Everything the villager looked at hides: the targets behind its orders, its quirks and leans, today's sales and how tired it is of each good. */
    private static int villager(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Vec3 eye = player.getEyePosition(), reach = player.getLookAngle().scale(LOOK_REACH);
        var hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(reach), player.getBoundingBox().expandTowards(reach).inflate(1),
                e -> e instanceof AbstractVillager, LOOK_REACH * LOOK_REACH);
        if (hit == null)
            throw FCommands.error("villager.none");
        AbstractVillager m = (AbstractVillager) hit.getEntity();
        long day = VillageEconomy.today(m);
        Ledger ledger = m.getData(FVillage.LEDGER).on(day);
        FCommands.say(c, "villager.who", VillageEconomy.profession(m).toString(), VillageEconomy.level(m), VillageEconomy.villagerType(m),
                m instanceof Villager v ? io.github.soundgoodizerfan.feedback.village.VillageStanding.of(v, player) : 0, day);
        if (m instanceof Villager v) {
            List<Order> orders = Guilds.ordersOf(v, day);
            for (int i = 0; i < orders.size(); i++) {
                Order o = orders.get(i);
                FCommands.say(c, "villager.order", i + 1, OrderWords.typeName(o), o.pay(),
                        Component.translatable("commands.feedback.villager." + (ledger.done(i) ? "done" : Guilds.isGuildOrder(v, i) ? "guild" : "open")));
                for (Order.Ask a : o.asks())
                    line(c, "villager.ask", a.role(), a.material() != null ? a.material().toString() : a.kind().name().toLowerCase(Locale.ROOT));
                o.terms().forEach(t -> line(c, "villager.term", term(t)));
                o.quirks().forEach(t -> line(c, "villager.quirk", term(t)));
                o.leans().forEach(t -> line(c, "villager.lean", term(t)));
            }
        }
        List<String> wants = new ArrayList<>();
        for (int i : VillageEconomy.wants(m, day)) {
            var w = BuysTable.get().entries().get(i);
            wants.add(w.icon().getHoverName().getString() + " " + ledger.bought(i) + "/" + w.max());
        }
        FCommands.say(c, "villager.wants", wants.isEmpty() ? "-" : String.join(", ", wants));
        List<String> sold = new ArrayList<>();
        var goods = GoodsTable.get().entries();
        for (int i = 0; i < goods.size(); i++)
            if (ledger.sold(i) > 0)
                sold.add(new net.minecraft.world.item.ItemStack(goods.get(i).item()).getHoverName().getString() + " x" + ledger.sold(i));
        FCommands.say(c, "villager.sold", sold.isEmpty() ? "-" : String.join(", ", sold), ledger.errands(), ledger.mentored());
        ledger.bins().keySet().stream().sorted().filter(k -> ledger.load(k, day) > 0f)
                .forEach(k -> line(c, "villager.bin", k, f("%.2f", ledger.load(k, day)), f("%.0f", 100 * ledger.payKept(k, day))));
        return 1;
    }

    private static void line(CommandContext<CommandSourceStack> c, String key, Object... args) {
        FCommands.say(c, key, args);
    }

    /** A term as its test: {@code mass >= 2.40} or {@code reach 3.10 to 3.40}. */
    private static String term(Order.Term t) {
        String fig = t.fig().name().toLowerCase(Locale.ROOT);
        float half = t.tol() * t.range();
        return t.must() ? f("%s %s %.2f", fig, t.above() ? ">=" : "<=", t.target()) : f("%s %.2f to %.2f", fig, t.target() - half, t.target() + half);
    }

    /** The internal disks of every Computer. Carried and long unseen first: those are the ones worth purging. */
    private static int computers(CommandContext<CommandSourceStack> c) {
        ComputerStore store = ComputerStore.get(c.getSource().getServer());
        long now = c.getSource().getServer().overworld().getGameTime();
        List<Map.Entry<UUID, ComputerStore.Entry>> rows = new ArrayList<>(store.all().entrySet());
        rows.sort(Comparator.comparing((Map.Entry<UUID, ComputerStore.Entry> e) -> !e.getValue().carried()).thenComparingLong(e -> e.getValue().lastSeen()));
        for (var e : rows) {
            var entry = e.getValue();
            String where = entry.carried() ? "carried" : store.isClaimed(e.getKey()) ? "placed_loaded" : "placed";
            FCommands.say(c, "computers.row", e.getKey().toString().substring(0, 8), Component.translatable("commands.feedback.computers." + where),
                    entry.files().size(), entry.bytes(), Math.max(0, now - entry.lastSeen()) / 1200);
        }
        FCommands.say(c, "computers.total", rows.size());
        return rows.size();
    }

    /** Regions searched each way round the caller: 40 regions is 1920 blocks. */
    private static final int VEIN_REACH = 40, VEIN_ROWS = 5;

    /**
     * The nearest deposit centres by the placement's own draws (no chunk need be generated), of one deposit or of any.
     * A centre is not a promise of ore: each block's fate is a hash of density and host rock.
     */
    private static int vein(CommandContext<CommandSourceStack> c, net.minecraft.resources.ResourceLocation only) throws CommandSyntaxException {
        var level = c.getSource().getLevel();
        var here = net.minecraft.core.BlockPos.containing(c.getSource().getPosition());
        if (only != null && OreVeinTable.get().byId(only) == null)
            throw FCommands.error("vein.unknown", only.toString());
        int shown = 0;
        for (OreVeinFeature.Member m : OreVeinFeature.around(level, here.getX(), here.getZ(), VEIN_REACH)) {
            if (only != null && !only.equals(m.vein().id().orElse(null)))
                continue;
            double distance = Math.sqrt(Math.pow(m.x() - here.getX(), 2) + Math.pow(m.z() - here.getZ(), 2));
            FCommands.say(c, "vein.row", m.vein().id().map(Object::toString).orElse("?"), m.x(), m.y(), m.z(), f("%.0f", distance),
                    f("%.0f", m.vein().radius() * m.scale()));
            if (++shown == VEIN_ROWS)
                break;
        }
        if (shown == 0)
            throw FCommands.error("vein.none", VEIN_REACH * 48);
        return shown;
    }
}
