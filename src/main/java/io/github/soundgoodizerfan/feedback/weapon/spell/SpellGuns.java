// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon.spell;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunHazard;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Spell guns. A weapon with a spell core holds one spell; every round it fires carries it, and it goes off where the round hits. The
 * capacity of the bullet's metal for the spell's element ({@link SchoolElements}) sets the spell's strength and the most mana or souls
 * the round can take; the cost comes out of the shooter's own pool. A spell dearer than the round takes steps down to a level that fits
 * (or, with none, the round flies plain), and either way the misuse is paid for: the weapon is damaged, the whole pool drains and the
 * shooter is hurt.
 */
public final class SpellGuns {

    private SpellGuns() {
    }

    /** The role every spell core goes in: one per weapon, so the three parts exclude each other. */
    public static final String ROLE = "spell_core";

    private static final Map<SpellCoreItem.Kind, BiFunction<ServerPlayer, ItemStack, Optional<SpellLoad>>> HOSTS =
            new EnumMap<>(SpellCoreItem.Kind.class);

    /** The spell of the rounds being launched right now; read as each shot is made, on the server thread. */
    private static Carried launching;

    /** What counts as a focus for the soul channeler; nothing until Goety says. */
    private static Predicate<ItemStack> focus = stack -> false;

    public static void focuses(Predicate<ItemStack> test) {
        focus = test;
    }

    public static boolean isFocus(ItemStack stack) {
        return focus.test(stack);
    }

    /** The focus held by a weapon's soul channeler, or empty. */
    public static ItemStack focus(ItemStack weapon) {
        ItemContainerContents held = weapon.get(FDataComponents.SPELL_FOCUS.get());
        return held == null ? ItemStack.EMPTY : held.copyOne();
    }

    public static void setFocus(ItemStack weapon, ItemStack stack) {
        if (stack.isEmpty())
            weapon.remove(FDataComponents.SPELL_FOCUS.get());
        else
            weapon.set(FDataComponents.SPELL_FOCUS.get(), ItemContainerContents.fromItems(List.of(stack.copyWithCount(1))));
    }

    /** Whether a focus the weapon holds was written back by a spell (its own counters live on it). */
    public static boolean holds(ItemStack weapon) {
        return has(weapon, SpellCoreItem.Kind.SOUL) && !focus(weapon).isEmpty();
    }

    /** A focus on the cursor, right-clicked onto a weapon with a soul channeler in the inventory, goes in (the old one comes out). */
    public static boolean focusOnto(ItemStack weapon, ItemStack cursor, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player) || !has(weapon, SpellCoreItem.Kind.SOUL)
                || !isFocus(cursor) || cursor.getCount() != 1)
            return false;
        ItemStack old = focus(weapon);
        setFocus(weapon, cursor);
        access.set(old);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 1f);
        return true;
    }

    /** The weapon on the cursor, right-clicked on an empty slot, puts its focus there. */
    public static boolean focusOut(ItemStack weapon, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || slot.hasItem() || !holds(weapon))
            return false;
        ItemStack held = focus(weapon);
        if (!slot.mayPlace(held) || !slot.allowModification(player))
            return false;
        slot.safeInsert(held);
        setFocus(weapon, ItemStack.EMPTY);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1f);
        return true;
    }

    /** A magic mod says how it reads the spell on a weapon with its core. Called once from its compat entry point. */
    public static void host(SpellCoreItem.Kind kind, BiFunction<ServerPlayer, ItemStack, Optional<SpellLoad>> read) {
        HOSTS.put(kind, read);
    }

    /** The spell on its way in one round, or in all the pellets of one shot; it goes off once. */
    public static final class Carried {
        private final ServerPlayer shooter;
        private final SpellLoad load;
        private final int level;
        private final float power;
        private boolean spent;

        private Carried(ServerPlayer shooter, SpellLoad load, int level, float power) {
            this.shooter = shooter;
            this.load = load;
            this.level = level;
            this.power = power;
        }
    }

    /** The core clipped into {@code weapon}, or empty. */
    public static ItemStack core(ItemStack weapon) {
        GearBuild design = ModularStacks.build(weapon);
        if (design == null)
            return ItemStack.EMPTY;
        for (GearBuild.Fill part : design.fills())
            if (part.held().getItem() instanceof SpellCoreItem)
                return part.held();
        return ItemStack.EMPTY;
    }

    public static boolean has(ItemStack weapon, SpellCoreItem.Kind kind) {
        return core(weapon).getItem() instanceof SpellCoreItem item && item.kind() == kind;
    }

    /** The capacity of a bullet's metal (its core weighed in) for the spell's sides. */
    public static float capacity(ResourceLocation projectile, Optional<ResourceLocation> core, List<SpellSide> sides,
                                 Map<ResourceLocation, Material> materials) {
        if (sides.isEmpty())
            return 0f;
        float outer = capacity(materials.get(projectile), sides, materials);
        if (core.isEmpty())
            return outer;
        float inner = capacity(materials.get(core.get()), sides, materials);
        return outer + (inner - outer) * GunTuning.GUN_CORE_FRACTION;
    }

    private static float capacity(@Nullable Material material, List<SpellSide> sides, Map<ResourceLocation, Material> materials) {
        if (material == null)
            return 0f;
        float total = 0f;
        for (SpellSide side : sides)
            total += side.capacity(material, materials);
        return total / sides.size();
    }

    public static float power(float capacity) {
        return Math.max(SpellGunTuning.POWER_MIN, Math.min(SpellGunTuning.POWER_MAX,
                SpellGunTuning.POWER_BASE + capacity / SpellGunTuning.POWER_PER));
    }

    /** The round about to be launched from {@code gun} takes the weapon's spell with it, if it can: paid for here. Pair with {@link #launched()}. */
    public static void launching(LivingEntity shooter, ItemStack gun, Cartridge round) {
        launching = shooter instanceof ServerPlayer player ? arm(player, gun, round.projectile(), round.core()) : null;
    }

    /**
     * A pulse with no bullet takes the spell with it: the electric gun's barrel is the metal that carries it (the capacity is the barrel's, no core).
     * Pair with {@link #launched()}.
     */
    public static void launching(LivingEntity shooter, ItemStack gun, ResourceLocation barrel) {
        launching = shooter instanceof ServerPlayer player ? arm(player, gun, barrel, Optional.empty()) : null;
    }

    public static void launched() {
        launching = null;
    }

    /** The spell of the shot being made now, or null. */
    @Nullable
    public static Carried carried() {
        return launching;
    }

    @Nullable
    private static Carried arm(ServerPlayer shooter, ItemStack gun, ResourceLocation projectile, Optional<ResourceLocation> core) {
        if (!(core(gun).getItem() instanceof SpellCoreItem item))
            return null;
        var host = HOSTS.get(item.kind());
        SpellLoad load = host == null ? null : host.apply(shooter, gun).orElse(null);
        if (load == null || load.cooling(shooter))
            return null;
        float capacity = capacity(projectile, core, load.sides(), MaterialTable.get().materials());
        float cap = capacity * load.capPerPoint();
        int level = load.level();
        float asked = load.cost(level);
        boolean over = asked > cap;
        if (over) {
            while (level > 0 && load.cost(level) > cap)
                level--;
        }
        float have = load.have(shooter);
        boolean free = load.free(shooter);
        boolean fires = level > 0 && (free || have >= load.cost(level)) && load.allowed(shooter, level);
        Feedback.LOGGER.debug("spell gun: {} level {} cost {} against a cap of {} (capacity {}), over {}, fires {}",
                load.name().getString(), level, asked, cap, capacity, over, fires);
        if (over) {
            if (!free && have > 0)
                load.spend(shooter, have);
            backfire(shooter, gun, asked / Math.max(1f, cap) - 1f);
            shooter.displayClientMessage(Component.translatable(fires ? "gun.feedback.spell.over_stepped" : "gun.feedback.spell.over_plain",
                    load.name()), true);
        } else if (!fires) {
            if (!free && have < asked)
                shooter.displayClientMessage(Component.translatable("gun.feedback.spell.too_little", load.name()), true);
        } else if (!free) {
            load.spend(shooter, asked);
        }
        if (!fires)
            return null;
        load.startCooldown(shooter, level);
        load.fired(shooter, level, power(capacity));
        return new Carried(shooter, load, level, power(capacity));
    }

    /** More was asked of the bullet than its metal takes: the excess goes into the weapon and the hand holding it. */
    private static void backfire(ServerPlayer shooter, ItemStack gun, float ratio) {
        float wear = Math.min(SpellGunTuning.OVER_GUN_DAMAGE_MAX,
                SpellGunTuning.OVER_GUN_DAMAGE + SpellGunTuning.OVER_GUN_DAMAGE_PER_RATIO * ratio);
        gun.set(FWeapons.GUN_DAMAGE.get(), GunHazard.damage(gun) + wear);
        io.github.soundgoodizerfan.feedback.core.EventTrigger.fire(shooter, "combat/overrun");
        shooter.hurt(shooter.damageSources().magic(),
                Math.min(SpellGunTuning.OVER_HURT_MAX, SpellGunTuning.OVER_HURT + SpellGunTuning.OVER_HURT_PER_RATIO * ratio));
        shooter.serverLevel().sendParticles(ParticleTypes.WITCH, shooter.getX(), shooter.getEyeY(), shooter.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
        shooter.level().playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(), SoundEvents.EVOKER_CAST_SPELL,
                SoundSource.PLAYERS, 1f, 0.6f);
    }

    /** A round came down: its spell, if it still holds one, goes off there. */
    public static void land(@Nullable Carried carried, SpellImpact impact) {
        if (carried == null || carried.spent || carried.shooter.isRemoved() || carried.shooter.level() != impact.level())
            return;
        carried.spent = true;
        try {
            carried.load.land(carried.shooter, impact, carried.level, carried.power);
        } catch (RuntimeException | LinkageError e) {
            Feedback.LOGGER.warn("spell gun: {} could not be cast where the round hit", carried.load.name().getString(), e);
        }
    }
}
