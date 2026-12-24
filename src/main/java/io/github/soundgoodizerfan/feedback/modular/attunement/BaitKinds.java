// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Bait and Spook: a part creatures want, or flee. {@code lure} in the hand and {@code worn_lure} on a lining: animals near
 * walk to the holder, and monsters notice them from further off; {@code scare} and {@code worn_scare}: animals and weak monsters keep away
 * (checked once a second; tamed pets are left alone). {@code entice} on a head and {@code entice_attacker} on a plate: the creature struck, or the
 * one that struck, wants its owner and no one else for a while; {@code repel} and {@code repel_attacker}: it runs from them, and does not turn back until that
 * has passed. Nothing wears.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class BaitKinds {

    /** Radius in blocks, per level, capped at {@link #MAX_RADIUS}. [OPEN] until played */
    private static final double RADIUS_PER_LEVEL = 4;
    private static final double MAX_RADIUS = 12;
    /** Ticks between checks. [OPEN] until played */
    private static final int PERIOD = 20;
    /** Most max health a hostile can have and still be scared off. [OPEN] until played */
    private static final float WEAK_HEALTH = 20f;

    /** Ticks a level of entice, repel or forget lasts. [OPEN] until played */
    private static final int ENTICE_TICKS_PER_LEVEL = 100, REPEL_TICKS_PER_LEVEL = 40, FORGET_TICKS_PER_LEVEL = 60;
    /** Share a level of bait adds to how far off monsters notice its holder. [OPEN] until played */
    private static final double VISIBILITY_PER_LEVEL = 0.2;
    /** Share a level of forget takes off it, and the least left. [OPEN] until played */
    private static final double OVERLOOKED_PER_LEVEL = 0.25, OVERLOOKED_LEAST = 0.2;
    private static final String MINDFUL_UNTIL = "feedback_mindful_until", MINDFUL_OF = "feedback_mindful_of", WANTS = "feedback_mindful_wants", LURE = "feedback_lure", OVERLOOKED = "feedback_overlooked";

    private BaitKinds() {
    }

    public static void register() {
        AttunementKinds.onStrike("entice", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity owner)
                entice(event.getEntity(), owner, a.level());
        });
        AttunementKinds.onAnswer("entice_attacker", (attacker, wearer, a) -> entice(attacker, wearer, a.level()));
        AttunementKinds.onStrike("repel", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity owner)
                repel(event.getEntity(), owner, a.level(), a.sure());
        });
        AttunementKinds.onAnswer("repel_attacker", (attacker, wearer, a) -> repel(attacker, wearer, a.level(), a.sure()));
    }

    private static void remember(LivingEntity who, LivingEntity of, boolean wants, int ticks) {
        var data = who.getPersistentData();
        data.putLong(MINDFUL_UNTIL, who.level().getGameTime() + ticks);
        data.putUUID(MINDFUL_OF, of.getUUID());
        data.putBoolean(WANTS, wants);
    }

    private static void entice(LivingEntity body, LivingEntity owner, int level) {
        if (!(body instanceof Mob mob))
            return;
        remember(mob, owner, true, ENTICE_TICKS_PER_LEVEL * level);
        if (mob instanceof Enemy || mob instanceof net.minecraft.world.entity.NeutralMob)
            mob.setTarget(owner);
        else
            mob.getNavigation().moveTo(owner, 1.3);
    }

    private static void repel(LivingEntity body, LivingEntity owner, int level, boolean sure) {
        if (!(body instanceof PathfinderMob mob) || !sure && mob.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
            return;
        remember(mob, owner, false, REPEL_TICKS_PER_LEVEL * level);
        mob.setTarget(null);
        flee(mob, owner);
    }

    /** {@code body} loses track of {@code of} for a while, then minds them for as long before it can forget again. */
    static void forget(LivingEntity body, LivingEntity of, int level, boolean sure) {
        int ticks = FORGET_TICKS_PER_LEVEL * level;
        if (!(body instanceof Mob mob) || !sure && mob.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)
                || mob.getPersistentData().getLong(MINDFUL_UNTIL) + ticks > mob.level().getGameTime())
            return;
        remember(mob, of, false, ticks);
        mob.setTarget(null);
        mob.getNavigation().stop();
    }

    private static void flee(PathfinderMob mob, LivingEntity from) {
        Vec3 away = DefaultRandomPos.getPosAway(mob, 8, 4, from.position());
        if (away != null)
            mob.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
    }

    /** An enticed creature turns on no one else, and a repelled or forgetful one not on whoever made it so. */
    @SubscribeEvent
    public static void onRetarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        var data = event.getEntity().getPersistentData();
        if (next == null || data.getLong(MINDFUL_UNTIL) <= event.getEntity().level().getGameTime())
            return;
        boolean same = next.getUUID().equals(data.getUUID(MINDFUL_OF)), wants = data.getBoolean(WANTS);
        if (wants != same)
            event.setCanceled(true);
    }

    /** Whoever smells of bait is noticed from further off, and whoever is forgotten only from close by. */
    @SubscribeEvent
    public static void onVisibility(net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getLookingEntity() instanceof Enemy))
            return;
        int lure = player.getPersistentData().getInt(LURE); // read by onTick: every monster looking for a target comes through here
        if (lure > 0)
            event.modifyVisibility(1.0 + VISIBILITY_PER_LEVEL * lure);
        int overlooked = player.getPersistentData().getInt(OVERLOOKED);
        if (overlooked > 0)
            event.modifyVisibility(Math.max(OVERLOOKED_LEAST, 1.0 - OVERLOOKED_PER_LEVEL * overlooked));
    }

    /** The summed level of {@code kind} across the player's worn armour parts. Allocates; call gated. */
    public static int worn(LivingEntity wearer, String kind) {
        int n = 0;
        for (ItemStack piece : GearKinds.worn(wearer))
            if (!piece.isEmpty())
                n += TideKinds.level(piece, kind, wearer);
        return n;
    }

    /** As {@link #worn} but only the piece in {@code slot}. */
    public static int wornAt(LivingEntity wearer, EquipmentSlot slot, String kind) {
        ItemStack piece = wearer.getItemBySlot(slot);
        return piece.isEmpty() ? 0 : TideKinds.level(piece, kind, wearer);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % PERIOD != 0)
            return;
        int lure = worn(player, "worn_lure"), scare = worn(player, "worn_scare");
        for (ItemStack held : player.getHandSlots()) {
            lure += TideKinds.level(held, "lure", player);
            scare += TideKinds.level(held, "scare", player);
        }
        if (lure != player.getPersistentData().getInt(LURE))
            player.getPersistentData().putInt(LURE, lure);
        int overlooked = TideKinds.carried(player, "forget_wielder");
        if (overlooked != player.getPersistentData().getInt(OVERLOOKED))
            player.getPersistentData().putInt(OVERLOOKED, overlooked);
        if (lure + scare == 0)
            return;
        boolean scares = scare > 0;
        double r = Math.min(MAX_RADIUS, RADIUS_PER_LEVEL * (lure + scare)) * io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaReach(player);
        List<Mob> near = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().move(io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.areaCentre(player).subtract(player.position())).inflate(r),
                m -> m instanceof Animal || (scares && m instanceof Enemy && m.getMaxHealth() <= WEAK_HEALTH));
        for (Mob mob : near) {
            if (mob instanceof TamableAnimal pet && pet.isTame())
                continue;
            // Worn together, the stronger decides for animals; a monster only ever flees.
            if (mob instanceof Animal && lure > scare) {
                if (mob.distanceToSqr(player) > 4)
                    mob.getNavigation().moveTo(player, 1.0);
            } else if ((scare > lure || !(mob instanceof Animal)) && mob instanceof PathfinderMob pm) {
                flee(pm, player);
            }
        }
    }
}
