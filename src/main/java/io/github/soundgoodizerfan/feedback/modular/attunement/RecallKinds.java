// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * The runtime kinds of Anchor and Recall: planted, or coming back. {@code anchor} and {@code anchor_attacker} hold the target or the striker where it
 * stands ({@link #plant}) and keep it from teleporting; {@code anchor_wielder} keeps whoever holds or wears it from being knocked back, hooked or
 * teleported ({@link #fixed}). {@code snap_back} and its {@code _attacker} send a body back, a little later, to where the blow found it;
 * {@code recall} on a grip brings the tool back when thrown ({@link #returns}) or dropped ({@link #comeBack}); {@code rewind} on a lining turns
 * a deadly hit into a return to where the wearer stood seconds ago. A machine's head with either Recall kind goes to a player when its machine is lost.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class RecallKinds {

    /** The return rate a recall gives a thrown weapon, before {@link Throwing} scales it by mass. [OPEN] until played. */
    private static final float RETURN = 0.6f;
    /** Ticks a struck target is held per level of anchor, how long it cannot teleport per level, and before it can be held again. [OPEN] until played. */
    private static final int ANCHOR_TICKS = 20, FIXED_TICKS = 100, PLANT_REARM = 100;
    /** Share of knockback a level of held or worn anchor takes off (all of it at 3). [OPEN] until played */
    private static final float KNOCK_PER_LEVEL = 0.34f;
    /** Ticks before a struck body snaps back, and what a level adds; the ticks before a dropped tool comes back, and the furthest either works. [OPEN] until played */
    private static final int SNAP_TICKS = 20, SNAP_PER_LEVEL = 20, COME_BACK_TICKS = 40, SNAP_REACH = 32;
    private static final String FIXED_UNTIL = "feedback_fixed_until", PLANTED_UNTIL = "feedback_planted_until", SNAPPING_UNTIL = "feedback_snapping_until", REWIND_AGAIN = "feedback_rewind_again";
    /** Slowness amplitude that stops a walker (past -100% speed). [OPEN] until played. */
    private static final int ANCHOR_SLOW = 6;
    /** Brass return: refund chance per level and its cap. [OPEN] until played. */
    private static final float BRASS_PER_LEVEL = 0.15f, BRASS_CAP = 0.6f;

    /** Ticks between position samples, and how many are kept: 12 x 10 t = 6 s of history. [OPEN] until played. */
    private static final int SAMPLE_EVERY = 10;
    private static final int SAMPLES = 12;
    /** Rewind cooldown in ticks (5 min), the health a level leaves, and wear per level on each rewinding part. [OPEN] until played. */
    private static final long REWIND_COOLDOWN = 6000;
    private static final float REWIND_HEALTH = 2f;
    private static final int REWIND_WEAR_PER_LEVEL = 3;

    /** Where a wearer stood, newest last. Cleared on logout, on death and by a change of dimension. */
    private record Spot(net.minecraft.resources.ResourceKey<Level> dimension, net.minecraft.world.phys.Vec3 pos) {
    }

    private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<Spot>> TRAILS = new java.util.HashMap<>();

    private RecallKinds() {
    }

    /** Samples the position every {@link #SAMPLE_EVERY} ticks, only for a wearer of a rewinding part. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        net.minecraft.world.entity.player.Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % SAMPLE_EVERY != 0)
            return;
        if (TideKinds.worn(player, "rewind") == 0) {
            TRAILS.remove(player.getUUID());
            return;
        }
        var trail = TRAILS.computeIfAbsent(player.getUUID(), id -> new java.util.ArrayDeque<>());
        if (!trail.isEmpty() && trail.peekLast().dimension() != player.level().dimension())
            trail.clear();
        if (trail.size() >= SAMPLES)
            trail.removeFirst();
        trail.addLast(new Spot(player.level().dimension(), player.position()));
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        TRAILS.remove(event.getEntity().getUUID());
    }

    /** A deadly hit sends the wearer back to the oldest sample instead: not from another dimension, into a wall, or while something keeps them where they are. */
    @SubscribeEvent
    public static void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL))
            return;
        int level = TideKinds.worn(player, "rewind");
        // Taken out either way: a death that stands must not leave a way back for the respawned player.
        var trail = TRAILS.remove(player.getUUID());
        Spot spot = level == 0 || trail == null ? null : trail.peekFirst();
        long now = player.serverLevel().getServer().overworld().getGameTime();
        // In the part of the player's data that outlives death, so neither dying nor logging out rests it.
        var kept = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        if (spot == null || kept.getLong(REWIND_AGAIN) > now || spot.dimension() != player.level().dimension() || !sendTo(player, spot.pos()))
            return;
        event.setCanceled(true);
        player.setHealth(Math.min(player.getMaxHealth(), REWIND_HEALTH * level));
        player.clearFire();
        kept.putLong(REWIND_AGAIN, now + REWIND_COOLDOWN);
        player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, kept);
        for (ItemStack stack : GearKinds.worn(player)) {
            int n = TideKinds.level(stack, "rewind", player);
            if (n > 0 && stack.isDamageableItem())
                stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + n * REWIND_WEAR_PER_LEVEL));
        }
    }

    /** Whether nothing moves {@code who} through space: struck by an anchor, holding or wearing one, or silenced by Quell. */
    public static boolean fixed(LivingEntity who) {
        return who.getPersistentData().getLong(FIXED_UNTIL) > who.level().getGameTime() || TideKinds.carried(who, "anchor_wielder") > 0 || QuellKinds.silenced(who);
    }

    /** Puts {@code who} at {@code to}, unless it is fixed or the spot is blocked. */
    private static boolean sendTo(LivingEntity who, net.minecraft.world.phys.Vec3 to) {
        if (fixed(who) || !who.level().noCollision(who, who.getBoundingBox().move(to.subtract(who.position()))))
            return false;
        who.stopRiding();
        who.teleportTo(to.x, to.y, to.z);
        who.fallDistance = 0f;
        return true;
    }

    /** Holds {@code who} where it stands, not again until {@link #PLANT_REARM} has passed, and keeps it from teleporting for longer. Bosses still walk, unless it is {@code sure}. */
    static void plant(LivingEntity who, int level, boolean sure) {
        long now = who.level().getGameTime();
        who.getPersistentData().putLong(FIXED_UNTIL, Math.max(who.getPersistentData().getLong(FIXED_UNTIL), now + (long) FIXED_TICKS * level));
        if (who.getPersistentData().getLong(PLANTED_UNTIL) > now || !sure && who.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
            return;
        who.getPersistentData().putLong(PLANTED_UNTIL, now + PLANT_REARM);
        who.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ANCHOR_TICKS * level, ANCHOR_SLOW, false, false));
    }

    /** {@code who} is back where it stands now in a moment; one return at a time, and never a boss unless it is {@code sure}. */
    private static void snapBack(LivingEntity who, int level, boolean sure) {
        long now = who.level().getGameTime();
        if (who.getPersistentData().getLong(SNAPPING_UNTIL) > now || !sure && who.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
            return;
        int ticks = SNAP_TICKS + SNAP_PER_LEVEL * level;
        who.getPersistentData().putLong(SNAPPING_UNTIL, now + ticks);
        net.minecraft.world.phys.Vec3 here = who.position();
        Level there = who.level();
        later(ticks, () -> {
            if (who.isAlive() && who.level() == there && who.distanceToSqr(here) < SNAP_REACH * SNAP_REACH)
                sendTo(who, here);
        });
    }

    private record Later(long at, Runnable what) {
    }

    private static final java.util.List<Later> LATER = new java.util.ArrayList<>();
    private static long clock;

    /** Runs {@code what} on the server in {@code ticks}. Forgotten when the server stops. */
    static void later(int ticks, Runnable what) {
        LATER.add(new Later(clock + ticks, what));
    }

    @SubscribeEvent
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        clock++;
        if (LATER.isEmpty())
            return;
        java.util.List<Later> due = LATER.stream().filter(l -> l.at() <= clock).toList();
        LATER.removeAll(due);
        due.forEach(l -> l.what().run());
    }

    @SubscribeEvent
    public static void onStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        LATER.clear();
        TRAILS.clear();
    }

    /** A recalling tool on the ground goes back to {@code owner} in a moment. */
    static void comeBack(net.minecraft.world.entity.item.ItemEntity item, LivingEntity owner) {
        if (owner.level().isClientSide || TideKinds.level(item.getItem(), "recall", owner) == 0)
            return;
        later(COME_BACK_TICKS, () -> {
            if (!item.isAlive() || !owner.isAlive() || item.level() != owner.level() || item.distanceToSqr(owner) > SNAP_REACH * SNAP_REACH)
                return;
            item.setNoPickUpDelay();
            item.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        });
    }

    /** Ticks between looks at an arrow that is to come back. */
    private static final int ARROW_LOOK = 10;
    /** Set on an arrow that is on its way back, so that a copy loaded from disk can be picked up. */
    private static final String RETURNING = "feedback_returning";

    /**
     * An arrow off a recalling string goes back to {@code owner} about two seconds after it was loosed, or as soon as it has stopped if it flew
     * longer. Nobody else can pick it up meanwhile. An arrow that could not have been picked up anyway stays as it is.
     * One saved to disk while it waits is an ordinary arrow again when it loads ({@link #onArrowLoaded}).
     */
    static void returnArrow(net.minecraft.world.entity.projectile.AbstractArrow arrow, net.minecraft.world.entity.player.Player owner) {
        if (arrow.pickup != net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED)
            return;
        arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        arrow.getPersistentData().putBoolean(RETURNING, true);
        ItemStack back = arrow.getPickupItemStackOrigin().copy();
        later(COME_BACK_TICKS, () -> bringBack(arrow, owner, back, null));
    }

    private static void bringBack(net.minecraft.world.entity.projectile.AbstractArrow arrow, net.minecraft.world.entity.player.Player owner, ItemStack back,
                                  net.minecraft.world.phys.Vec3 last) {
        // Gone with its chunk, not used up: the saved arrow is the one that counts.
        if (arrow.getRemovalReason() != null && arrow.getRemovalReason().shouldSave())
            return;
        boolean there = !arrow.isRemoved();
        if (there && !arrow.position().equals(last)) {
            net.minecraft.world.phys.Vec3 now = arrow.position();
            later(last == null ? 1 : ARROW_LOOK, () -> bringBack(arrow, owner, back, now));
            return;
        }
        if (owner.isRemoved() || !owner.isAlive()) {
            if (there)
                arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED;
            else
                arrow.spawnAtLocation(back);
            return;
        }
        arrow.discard();
        if (!owner.getInventory().add(back))
            owner.drop(back, false);
        owner.level().playSound(null, owner, net.minecraft.sounds.SoundEvents.TRIDENT_RETURN, net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1.5f);
    }

    @SubscribeEvent
    public static void onArrowLoaded(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow && arrow.getPersistentData().getBoolean(RETURNING)) {
            arrow.getPersistentData().remove(RETURNING);
            arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED;
        }
    }

    @SubscribeEvent
    public static void onToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
        comeBack(event.getEntity(), event.getPlayer());
    }

    /** No teleport moves a fixed body: a pearl, a chorus fruit, an enderman's own (the console's commands are the one exception). */
    @SubscribeEvent
    public static void onTeleport(net.neoforged.neoforge.event.entity.EntityTeleportEvent event) {
        if (event instanceof net.neoforged.neoforge.event.entity.EntityTeleportEvent.TeleportCommand
                || event instanceof net.neoforged.neoforge.event.entity.EntityTeleportEvent.SpreadPlayersCommand)
            return;
        if (event.getEntity() instanceof LivingEntity living && !living.level().isClientSide && fixed(living))
            event.setCanceled(true);
    }

    /** A fishing hook does not catch on whoever holds or wears an anchor, so it cannot reel them in. */
    @SubscribeEvent
    public static void onHook(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof net.minecraft.world.entity.projectile.FishingHook
                && event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && TideKinds.carried(living, "anchor_wielder") > 0)
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnock(net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent event) {
        int level = TideKinds.carried(event.getEntity(), "anchor_wielder");
        if (level > 0)
            event.setStrength(event.getStrength() * Math.max(0f, 1f - level * KNOCK_PER_LEVEL));
    }

    public static void register() {
        AttunementKinds.onStrike("anchor", (event, a) -> plant(event.getEntity(), a.level(), a.sure()));
        AttunementKinds.onStruck("anchor_attacker", (attacker, a) -> plant(attacker, a.level(), a.sure()));
        AttunementKinds.onStrike("snap_back", (event, a) -> snapBack(event.getEntity(), a.level(), a.sure()));
        AttunementKinds.onStruck("snap_back_attacker", (attacker, a) -> snapBack(attacker, a.level(), a.sure()));
    }

    /** Brass return: after a shot, a magnetic receiver below its Curie point may put the spent round back (never above capacity). */
    public static void refund(ItemStack gun, Level level, io.github.soundgoodizerfan.feedback.weapon.Cartridge round) {
        float chance = 0f;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(gun))
            if (a.kind().equals("brass_return") && a.material().separation().magnetic()
                    && a.material().separation().curieTemperature()
                    .map(curie -> io.github.soundgoodizerfan.feedback.weapon.GunCondition.temperature(gun, level).value() <= curie.value()).orElse(true))
                chance += a.level() * BRASS_PER_LEVEL;
        if (chance > 0 && level.random.nextFloat() < Math.min(BRASS_CAP, chance)
                && io.github.soundgoodizerfan.feedback.weapon.GunAmmo.count(gun) < io.github.soundgoodizerfan.feedback.weapon.GunAmmo.capacity(gun))
            gun.set(io.github.soundgoodizerfan.feedback.registry.FWeapons.MAGAZINE.get(),
                    io.github.soundgoodizerfan.feedback.weapon.GunAmmo.magazine(gun).push(round));
    }

    /** The return rate attunement gives {@code weapon} when thrown. */
    public static float returns(ItemStack weapon, LivingEntity thrower) {
        return TideKinds.level(weapon, "recall", thrower) > 0 ? RETURN : 0f;
    }

    /** The head of a machine, when it is taken off {@code at} by a break or a blast: with {@code recall} or {@code snap_back}, it goes to {@code to} instead of falling loose. */
    private static void recall(net.minecraft.world.level.block.entity.BlockEntity at, net.minecraft.world.entity.player.Player to) {
        if (!(at instanceof io.github.soundgoodizerfan.feedback.machine.Headed headed) || headed.getHead().isEmpty()
                || TideKinds.level(headed.getHead().get(), "recall") + TideKinds.level(headed.getHead().get(), "snap_back") == 0)
            return;
        ItemStack head = headed.getHead().take();
        at.setChanged();
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(to, head);
    }

    /** A machine broken by hand gives its recalling head to the one who broke it. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (!event.getLevel().isClientSide() && event.getLevel().getBlockEntity(event.getPos()) instanceof net.minecraft.world.level.block.entity.BlockEntity be)
            recall(be, event.getPlayer());
    }

    /** A machine blown up gives its recalling head to the nearest player within reach. */
    @SubscribeEvent
    public static void onBlast(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level))
            return;
        for (var pos : event.getAffectedBlocks())
            if (level.getBlockEntity(pos) instanceof io.github.soundgoodizerfan.feedback.machine.Headed) {
                var near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, RECALL_REACH, false);
                if (near != null)
                    recall(level.getBlockEntity(pos), near);
            }
    }

    /** Blocks within which a blast hands a recalling head to a player. [OPEN] until played */
    private static final double RECALL_REACH = 16.0;
}
