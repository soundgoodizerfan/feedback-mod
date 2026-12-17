// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunAmmo;
import io.github.soundgoodizerfan.feedback.weapon.GunFigures;
import io.github.soundgoodizerfan.feedback.weapon.GunHazard;
import io.github.soundgoodizerfan.feedback.weapon.GunShots;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import io.github.soundgoodizerfan.feedback.weapon.Magazine;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;

/**
 * A gun is a modular item like a pick: its figures come out of its
 * parts and their metals with no row anywhere, and the Engineering Table's inference reads the parts back as a gun. Tests are built from a design the way a player's parts make one: {@link #steel}, {@link #with}.
 */
@GameTestHolder(Feedback.MOD_ID)
@PrefixGameTestTemplate(false)
public class GunGameTests {

    private static final ResourceLocation GUN = Feedback.id("gun");

    /** The gun type's starter design in steel: a 9 mm self-loading handgun, medium barrel, standard wall. */
    public static GearBuild steel() {
        return ToolDesigns.starter(GUN, GearData.get(), MaterialTable.get().materials()).orElseThrow();
    }

    /** {@code design} with {@code part} in {@code socket}, added if the design had none; sockets kept in the type's order. */
    public static GearBuild with(GearBuild design, String socket, GearBuild.Fill part) {
        return design.with(socket, List.of(part));
    }

    /** {@code design} without {@code socket}. */
    public static GearBuild without(GearBuild design, String socket) {
        return design.with(socket, List.of());
    }

    /** A part of {@code partId} ({@code gun_barrel}, {@code cylinder}) in {@code material}, as {@code form} stock. */
    public static GearBuild.Fill part(String material, String form, int count, String partId, String variant, Map<String, Float> axes) {
        var part = GearData.get().parts().get(Feedback.id(partId));
        String name = part == null || part.materials().isEmpty() ? "body" : part.materials().keySet().iterator().next();
        return new GearBuild.Fill(Feedback.id(partId), variant, Map.of(name, Feedback.id(material)), form, count, axes, 1f, 0);
    }

    /** The barrel as the lathe left it: a bore, an outside and a length. */
    public static GearBuild barrel(GearBuild d, String material, float bore, float wall, float length) {
        return with(d, "barrel", part(material, "ingot", 1, "gun_barrel", "", Map.of("bore", bore, "outer", bore + 2 * wall, "length", length)));
    }

    public static GunSpec spec(GearBuild d) {
        return GunSpec.of(d, GearData.get().types().get(GUN), MaterialTable.get().materials()).orElseThrow(() -> new AssertionError("a gun: " + d));
    }

    public static GunFigures bake(GearBuild d) {
        return spec(d).bake(MaterialTable.get().materials()).orElseThrow();
    }

    private static boolean legal(GearBuild d) {
        return GunSpec.of(d, GearData.get().types().get(GUN), MaterialTable.get().materials()).isPresent();
    }

    @GameTest(template = "empty")
    public static void figuresComeOutOfThePartsAndTheMetal(GameTestHelper helper) {
        GearBuild base = steel();
        GunFigures steel = bake(base);
        float speed = steel.muzzleSpeed() * 20;
        helper.assertTrue(speed > 150 && speed < 500, "a 9 mm medium barrel is a pistol's speed, got " + speed + " m/s");
        helper.assertTrue(steel.overpressure() < 1, "steel holds black powder, got " + steel.overpressure());

        GunFigures lead = bake(barrel(base, "lead", 9, 3, 0.2f));
        helper.assertTrue(lead.chamberRating().value() < steel.chamberRating().value(), "lead holds less than steel");
        helper.assertTrue(lead.overpressure() > 1, "a lead chamber is over its rating, got " + lead.overpressure());

        GunFigures thin = bake(barrel(base, "steel", 9, 1.5f, 0.2f)), thick = bake(barrel(base, "steel", 9, 5, 0.2f));
        helper.assertTrue(thin.chamberRating().value() < thick.chamberRating().value(), "thicker wall, higher rating");
        helper.assertTrue(thin.gunMass().value() < thick.gunMass().value(), "thicker wall, heavier gun");
        helper.assertTrue(thin.muzzleSpeed() == thick.muzzleSpeed(), "the wall does not change the barrel's push");

        GunFigures shortBarrel = bake(barrel(base, "steel", 9, 3, 0.1f)), longBarrel = bake(barrel(base, "steel", 9, 3, 0.4f));
        helper.assertTrue(longBarrel.muzzleSpeed() > shortBarrel.muzzleSpeed(), "a longer barrel is faster");
        helper.assertTrue(longBarrel.spreadDeg() < shortBarrel.spreadDeg(), "and tighter");
        helper.assertTrue(longBarrel.gunMass().value() > shortBarrel.gunMass().value(), "and heavier");

        GunFigures wide = bake(barrel(base, "steel", 12, 3, 0.2f));
        helper.assertTrue(wide.muzzleEnergy() > steel.muzzleEnergy() && wide.kickDeg() > steel.kickDeg(), "a bigger bore: more work and more kick");
        helper.assertTrue(longBarrel.spreadDeg() > 0, "spread has a floor");
        helper.succeed();
    }

    /** The table reads the parts back as a gun, and its stack's figures are the reference bake of the same parts. */
    @GameTest(template = "empty")
    public static void theTableMakesTheGunTheParts(GameTestHelper helper) {
        var types = GearData.get();
        var materials = MaterialTable.get().materials();
        for (GearBuild d : List.of(steel(), barrel(steel(), "steel", 12, 3, 0.4f))) {
            Optional<ItemStack> built = ToolDesigns.build(d, types, materials);
            helper.assertTrue(built.isPresent() && built.get().is(FWeapons.GUN.get()), "the Engineering Table logic makes a gun of " + d.fills());
            GunFigures stacked = GunFigures.of(ModularStacks.figures(built.get()));
            GunFigures direct = bake(ModularStacks.build(built.get()));
            helper.assertTrue(stacked != null && stacked.equals(direct), "the stack carries the reference bake of its parts");
            helper.assertTrue(io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours.bake(ModularStacks.build(built.get()), types, materials, 0, io.github.soundgoodizerfan.feedback.modular.bench.Edge.STANDARD, false).getOrDefault("mass", 0f) > 0,
                    "the gun's mass is the core's MASS figure");
        }
        helper.succeed();
    }

    /** An action works only with a feed that suits it, and a second barrel only on a break action. */
    @GameTest(template = "empty")
    public static void theActionAndTheFeedHaveToWork(GameTestHelper helper) {
        GearBuild d = steel();
        GearBuild.Fill cylinder = part("steel", "ground_ingot", 1, "cylinder", "", Map.of());
        helper.assertFalse(legal(with(d, "feed", cylinder)), "a self-loading slide is striker-fired: no hammer for a cylinder");
        GearBuild bolt = with(without(d, "action"), "action", part("steel", "rod", 1, "bolt", "", Map.of()));
        helper.assertTrue(legal(bolt) && !legal(with(bolt, "feed", cylinder)), "a bolt action has no hammer for a cylinder");
        GearBuild lever = with(without(bolt, "action"), "action", part("steel", "rod", 1, "bolt", "lever", Map.of()));
        helper.assertTrue(legal(with(lever, "feed", cylinder)), "a lever action does");
        GearBuild second = with(d, "second_barrel", part("steel", "turned_rod", 1, "gun_barrel", "", Map.of()));
        helper.assertFalse(legal(second), "a second barrel needs a break action");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHotChamberCooksOff(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 2.2));
        player.setPos(feet.x, feet.y, feet.z);
        var level = helper.getLevel();
        ItemStack gun = ToolDesigns.build(steel(), GearData.get(), MaterialTable.get().materials()).orElseThrow();
        gun.set(FWeapons.CHAMBER.get(), Cartridge.reference(9));
        gun.set(FWeapons.MAGAZINE.get(), new Magazine(java.util.List.of(Cartridge.reference(9))));
        helper.assertFalse(GunShots.cookOff(level, player, gun, 5_000_000L), "a cold barrel does not cook off");
        gun.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.TEMPERATURE.get(), 450f);
        gun.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.HEATED_AT.get(), level.getGameTime());
        helper.assertTrue(GunShots.cookOff(level, player, gun, 5_000_100L), "past the ignition temperature it goes off");
        helper.assertTrue(GunAmmo.count(gun) == 1, "the chambered round is gone and the next is fed");
        helper.assertTrue(GunHazard.cookOffHp(4, 1f) > 0, "it is a hazard to the one holding it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCycleIsWallClockAndToleratesJitter(GameTestHelper helper) {
        GunFigures f = bake(steel());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        long t = 1_000_000L;
        helper.assertTrue(GunShots.accept(player, f, t), "the first shot is accepted");
        helper.assertFalse(GunShots.accept(player, f, t + 10), "ten ms later is far inside the cycle");
        helper.assertTrue(GunShots.accept(player, f, t + f.cycleMs()), "one cycle later is accepted");
        helper.succeed();
    }
}
