// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.parry;

import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.core.unit.Work;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.feel.FeelTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FCombat;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import io.github.soundgoodizerfan.feedback.weapon.GunShots;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The parry, server side (implementation plan 2.2). A press opens a short active window nested inside a
 * longer committed one: the window turns a blow aside, and whatever the window did not catch, the
 * recovery behind it leaves the fighter open for. Block is a different verb and is untouched.
 *
 * <p>Resolution runs at HIGHEST in {@code LivingIncomingDamageEvent}, before the traits and perks see a
 * blow, so a parried hit never reaches them. A parry cancels the event and then pays out ({@link #result}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Parrying {

    private Parrying() {
    }

    /** A press. Does nothing unless the fighter is free and holds something that parries (or wears a Feedbacker). */
    public static void begin(ServerPlayer player) {
        CombatState s = CombatState.of(player);
        if (!s.ready() || player.isSpectator() || player.getData(io.github.soundgoodizerfan.feedback.registry.FCombat.STAFF_GUARD))
            return;
        // The ping pad lengthens the active window only, never the lockout, and is capped so a laggy
        // press is forgiven a little and a very laggy one is not forgiven a parry.
        int pad = Mth.clamp(player.connection.latency() / 50, 0, ParryTuning.PING_CAP);
        Optional<ParryStats> stats = ParryStats.of(player);
        int window, recovery;
        net.minecraft.world.InteractionHand hand;
        if (stats.isPresent()) {
            window = stats.get().window();
            recovery = stats.get().recovery();
            hand = stats.get().hand();
        } else if (!CombatGear.granting(player, ParryTuning.PUNCH_PROJECTILES).isEmpty()) {
            window = ParryTuning.FEEDBACKER_WINDOW + CombatGear.of(player).windowTicks();
            recovery = ParryTuning.FEEDBACKER_RECOVERY;
            hand = io.github.soundgoodizerfan.feedback.combat.punch.Punching.hand(player); // the left arm, where the gauntlet is worn
            io.github.soundgoodizerfan.feedback.weapon.HeatPellets.punch(player); // or the wielder's own slow heat pellets
        } else if (!MagicDeflection.worn(player).isEmpty()) {
            window = ParryTuning.DEFLECT_WINDOW_MAX + CombatGear.of(player).windowTicks();
            recovery = ParryTuning.DEFLECT_RECOVERY;
            hand = io.github.soundgoodizerfan.feedback.combat.punch.Punching.hand(player);
        } else
            return;
        io.github.soundgoodizerfan.feedback.weapon.CoinShot.punch(player); // a parry sends the flipper's own coin back up
        CombatState.set(player, new CombatState(CombatPhase.PARRY_ACTIVE, window + pad, recovery, s.iFrames()));
        player.swing(hand, true);
        CombatCues.everyone(player, FSounds.PARRY_RAISE.get(), FeelTuning.RAISE_VOLUME, FeelTuning.RAISE_PITCH);
    }

    /**
     * The Feedbacker (plan 0): a wearer in the active window punches any projectile about to land, through the
     * impact event rather than the damage event, because a fireball explodes on impact whatever the damage does.
     * A weapon in hand still parries melee the plain way. The punch is gated by the
     * {@code feedback:punch_projectiles} grant, never by what the projectile is.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity defender)
                || defender.level().isClientSide || projectile.getOwner() == defender || !defender.hasData(FCombat.STATE)
                || CombatState.of(defender).phase() != CombatPhase.PARRY_ACTIVE
                || !inCone(defender, projectile.position(), ParryTuning.FEEDBACKER_CONE_DEG))
            return;
        ItemStack gauntlet = CombatGear.granting(defender, ParryTuning.PUNCH_PROJECTILES);
        if (gauntlet.isEmpty())
            return;
        event.setCanceled(true);
        CombatState.set(defender, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(defender).iFrames()));

        float speedIn = Math.max(0.5f, (float) projectile.getDeltaMovement().length());
        wear(defender, gauntlet, projectile.getBbWidth() * projectile.getBbWidth() * projectile.getBbHeight() * ParryTuning.BBOX_DENSITY, speedIn);

        turn(defender, projectile, speedIn * ParryTuning.FEEDBACKER_SPEED);
    }

    /**
     * A bullet about to hit {@code defender}: a wearer of the gauntlet in the active window inside its cone
     * punches it back (negated, then {@link GunShots#strike} along the line to the shooter at
     * {@link ParryTuning#FEEDBACKER_SPEED} times the damage, attributed to the wearer). Bullets are swept
     * segments with no entity, so this is called by {@code GunShots} rather than heard as an event.
     * Only the gauntlet turns a bullet: a weapon parry ignores it (see {@link #onIncoming}).
     * @return whether the bullet was caught and must not land.
     */
    public static boolean catchBullet(ServerLevel level, LivingEntity shooter, LivingEntity defender, float massMu, float speed, float damage) {
        if (!defender.hasData(FCombat.STATE) || CombatState.of(defender).phase() != CombatPhase.PARRY_ACTIVE)
            return false;
        ItemStack gauntlet = CombatGear.granting(defender, ParryTuning.PUNCH_PROJECTILES);
        if (gauntlet.isEmpty())
            return false;
        if (!inCone(defender, shooter.position(), ParryTuning.FEEDBACKER_CONE_DEG))
            return false;
        CombatState.set(defender, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(defender).iFrames()));
        io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.parried(defender, GunShots.attack(level, shooter));
        Rearms.on(defender, Rearm.PARRY);
        wear(defender, gauntlet, massMu, speed);
        GunShots.strike(level, defender, defender.getEyePosition(), shooter.getBoundingBox().getCenter(),
                damage * ParryTuning.FEEDBACKER_SPEED);
        return true;
    }

    /**
     * A Feedbacker punching the wielder's own slow shot back: the same parry as catching a bullet (the window is spent, the
     * skills and rearm hear it, the gauntlet wears and the feel fires), with no shooter to aim at.
     */
    public static void punchedOwn(ServerLevel level, LivingEntity defender, float massMu, float speed) {
        ItemStack gauntlet = CombatGear.granting(defender, ParryTuning.PUNCH_PROJECTILES);
        if (gauntlet.isEmpty())
            return;
        CombatState.set(defender, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(defender).iFrames()));
        io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.parried(defender, GunShots.attack(level, defender));
        Rearms.on(defender, Rearm.PARRY);
        wear(defender, gauntlet, massMu, speed);
    }

    /**
     * Impulse against the gauntlet's joint rating (philosophy 7): force that cannot go into the punch goes
     * into the gauntlet. Over the rating it is still punched, and the gauntlet pays for it, down to its last
     * point and never past it. Also fires the feel.
     */
    private static void wear(LivingEntity defender, ItemStack gauntlet, float mass, float speed) {
        float ratio = mass * speed / (ParryTuning.FEEDBACKER_RATING * (1f + CombatGear.of(defender).joint()));
        int cost = ParryTuning.WEAR_CLEAN + Math.round(ratio * ParryTuning.FEEDBACKER_WEAR_PER_RATING)
                + (ratio > 1f ? ParryTuning.FEEDBACKER_WRECK_WEAR : 0);
        gauntlet.hurtAndBreak(ModularStacks.cap(gauntlet, cost), defender, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        if (defender instanceof ServerPlayer player) {
            CombatCues.everyone(player, FSounds.FEEDBACKER_PARRY.get(), 1f, 1f);
            (ratio > 0.5f ? FeelTuning.HEAVY : FeelTuning.LIGHT).fire(player, player.getEyePosition().add(player.getLookAngle()));
        }
    }

    /** Hand {@code projectile} to {@code defender} and send it along their look at {@code speed}, at the end of the tick. */
    public static void turn(LivingEntity defender, Projectile projectile, float speed) {
        Vec3 look = defender.getLookAngle();
        projectile.setOwner(defender);
        // The projectile's own tick runs on after the hit and would overwrite a velocity set now.
        defender.getServer().execute(() -> {
            if (projectile.isRemoved())
                return;
            if (projectile instanceof AbstractHurtingProjectile hurting) {
                // A fireball is driven by its acceleration as well as its velocity: the shot below points the velocity along the look.
                hurting.accelerationPower *= ParryTuning.FEEDBACKER_SPEED;
            }
            projectile.shoot(look.x, look.y, look.z, speed, Math.max(0f, ParryTuning.REDIRECT_INACCURACY
                    + io.github.soundgoodizerfan.feedback.combat.skill.Skills.modifier(defender,
                            io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Figure.REDIRECT_INACCURACY)));
            projectile.hurtMarked = true;
        });
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide || !defender.hasData(FCombat.STATE)
                || CombatState.of(defender).phase() != CombatPhase.PARRY_ACTIVE)
            return;
        DamageSource source = event.getSource();
        // A deflector bracer turns any spell, whatever mod it comes from, in its own cone; it never reads a weapon.
        if (magic(source) && deflect(event, defender, source))
            return;
        // A bullet arrives as a plain attack by the shooter; read as melee it would stagger and shove the
        // shooter. Only the gauntlet turns a bullet (catchBullet); a weapon parry lets it through.
        if (DamageResolver.bullet() || !parryable(source))
            return;
        Optional<ParryStats> stats = ParryStats.of(defender);
        Entity direct = source.getDirectEntity();
        Vec3 from = direct != null ? direct.position() : source.getSourcePosition();
        if (stats.isEmpty() || from == null || !inCone(defender, from, stats.get().coneHalfDeg())
                || stats.get().projectilesOnly() && !(direct instanceof Projectile)
                || stats.get().bare() && (direct instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(PARRYABLE)))
            return;
        event.setCanceled(true);
        // The window's last tick is the narrow one: Slip and Roll With It only pay there.
        boolean late = CombatState.of(defender).ticksLeft() <= 1;
        // A parry that lands is spent, not held: the fighter is free at once (the reward for the timing).
        CombatState.set(defender, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(defender).iFrames()));
        result(defender, source, direct, event.getAmount(), stats.get(), late);
        // A springy blade bends round the guard: the window is spent by now, so what gets through lands as a plain hurt.
        if (direct instanceof LivingEntity attacker) {
            var weapon = io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource.weapon(attacker, source);
            float blow = event.getAmount();
            io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits.find(weapon, io.github.soundgoodizerfan.feedback.modular.trait.Flex.class)
                    .ifPresent(a -> defender.hurt(defender.damageSources().generic(),
                            blow * io.github.soundgoodizerfan.feedback.modular.trait.Flex.through(defender, attacker, weapon, a.params())));
        }
    }

    /**
     * The deflector bracer's parry: {@code defender}, in the active window and wearing a bracer whose shell deflects, turns a spell
     * ({@code #feedback:magic}) aside inside the bracer's cone. A solid body (a spell projectile) goes back along the look at the
     * redirect speed; a beam, an aura or a curse has no body to turn, so it is negated and, when it was cast by a creature, that
     * caster is staggered by the spell's own work. The bracer wears with the damage turned.
     *
     * @return whether the spell was turned (the event is cancelled)
     */
    private static boolean deflect(LivingIncomingDamageEvent event, LivingEntity defender, DamageSource source) {
        ItemStack bracer = MagicDeflection.worn(defender);
        if (bracer.isEmpty())
            return false;
        Entity direct = source.getDirectEntity();
        Vec3 from = direct != null ? direct.position() : source.getSourcePosition();
        if (from == null || !inCone(defender, from, ParryTuning.DEFLECT_CONE_DEG))
            return false;
        // The press opened the full window; this spell is turned only if it lands inside the share this shell gives its element side.
        int pad = defender instanceof ServerPlayer p ? Mth.clamp(p.connection.latency() / 50, 0, ParryTuning.PING_CAP) : 0;
        int gear = CombatGear.of(defender).windowTicks();
        int full = ParryTuning.DEFLECT_WINDOW_MAX + gear + pad;
        int allowed = MagicDeflection.allowed(bracer, source);
        int elapsed = full - CombatState.of(defender).ticksLeft();
        Feedback.LOGGER.debug("deflect: {} elapsed {} of allowed {} (share {})", source.getMsgId(), elapsed, allowed + gear + pad,
                MagicDeflection.share(bracer, source));
        if (allowed <= 0 || elapsed >= allowed + gear + pad)
            return false;
        event.setCanceled(true);
        CombatState.set(defender, new CombatState(CombatPhase.IDLE, 0, 0, CombatState.of(defender).iFrames()));
        Rearms.on(defender, Rearm.PARRY);
        turnSpell(defender, source, event.getAmount());
        io.github.soundgoodizerfan.feedback.combat.cast.CastFx.parry(defender, true);
        bracer.hurtAndBreak(ModularStacks.cap(bracer, ParryTuning.WEAR_CLEAN + Math.round(event.getAmount() * ParryTuning.DEFLECT_WEAR_PER_DAMAGE)),
                defender, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        if (defender instanceof ServerPlayer player) {
            CombatCues.everyone(player, FSounds.FEEDBACKER_PARRY.get(), 1f, 1.3f);
            FeelTuning.LIGHT.fire(player, player.getEyePosition().add(player.getLookAngle()));
            io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.parried(defender, source);
        }
        return true;
    }

    /** Game tick each fighter's Answer guard drops. Server only, same staleness rule as {@link #RIPOSTE_UNTIL}. */
    private static final java.util.Map<java.util.UUID, Long> ANSWER_UNTIL = new java.util.HashMap<>();

    /**
     * Answer (skill variant of the riposte stem): the first blow after a clean parry is blocked outright. The
     * guard is spent, and with the stem's clock overridden to {@code STRIKE} it comes back only when the
     * fighter lands a blow, so a player who waits has no extra protection. Runs after the parry's own
     * resolution; a blow the parry already cancelled is not heard.
     */
    /** Run by {@code DamageResolver}, in its phase. */
    public static void onAnswer(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide || ANSWER_UNTIL.isEmpty() || !parryable(event.getSource()))
            return;
        Long until = ANSWER_UNTIL.remove(defender.getUUID());
        if (until == null || defender.level().getGameTime() > until)
            return;
        event.setCanceled(true);
        Rearms.spend(defender, "answer");
        if (defender instanceof ServerPlayer p)
            CombatCues.everyone(p, FSounds.PARRY_RAISE.get(), FeelTuning.RAISE_VOLUME, 1.4f);
    }

    /** Game tick each fighter's riposte window closes. Server only; a stale entry is harmless (compared to the clock). */
    private static final java.util.Map<java.util.UUID, Long> RIPOSTE_UNTIL = new java.util.HashMap<>();

    /**
     * Riposte (skill unlock): the first strike a parrier lands inside the window a landed parry opened is
     * boosted by {@link ParryTuning#RIPOSTE_MULT} and spends the window. Runs after the parry's own cancel
     * (a cancelled event is not heard), before armour and enchantments reduce the amount.
     */
    /** Run by {@code DamageResolver}, in its phase. */
    public static void onRiposte(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK) || DamageResolver.bullet())
            return;
        Long until = RIPOSTE_UNTIL.remove(player.getUUID());
        if (until == null || player.level().getGameTime() > until)
            return;
        event.setAmount(event.getAmount() * ParryTuning.RIPOSTE_MULT);
        CombatCues.everyone(player, FSounds.FEEL_LIGHT.get(), FeelTuning.LIGHT_VOLUME, 1.5f);
    }

    /**
     * Damage types another mod's spells land as a solid body (an ice spike, a flying sword, a bone shard): a weapon parry turns
     * them like any projectile. Mods list theirs in {@code data/feedback/tags/damage_type/parryable.json} (compat data, optional ids).
     */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> PARRYABLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, Feedback.id("parryable"));

    /**
     * All damage that is magic whatever mod it comes from (vanilla magic, {@code #c:is_magic}, and each compat's spell types). A weapon
     * parry does not turn a beam, an aura or a curse; only a magic deflector may.
     */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> MAGIC =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, Feedback.id("magic"));

    /** Whether {@code source} is a spell of any installed mod ({@code #feedback:magic}), solid or not. */
    public static boolean magic(DamageSource source) {
        return source.is(MAGIC);
    }

    /** Melee, projectile and thrown, and a mod's solid spell projectiles ({@link #PARRYABLE}). Not fire, magic, explosion or a fall: those are not struck at the guard. */
    static boolean parryable(DamageSource source) {
        if (source.is(PARRYABLE))
            return true;
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION))
            return false;
        return source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.PLAYER_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
    }

    /** Whether {@code from} lies within {@code halfDeg} of where {@code who} looks, measured flat. */
    static boolean inCone(LivingEntity who, Vec3 from, float halfDeg) {
        Vec3 to = from.subtract(who.position()).multiply(1, 0, 1);
        Vec3 look = who.getViewVector(1f).multiply(1, 0, 1);
        if (to.lengthSqr() < 1.0E-6 || look.lengthSqr() < 1.0E-6)
            return true;
        return to.normalize().dot(look.normalize()) >= Math.cos(Math.toRadians(halfDeg));
    }

    /**
     * A parry with no weapon and no window: {@code defender} turned {@code source} aside by other means (a
     * Last Stand dodge), so the attacker is staggered by the blow's own impact and the riposte opens, but
     * nothing is worn and nothing is spent but the technique's own rearm.
     */
    public static void freeParry(LivingEntity defender, DamageSource source, float amount) {
        io.github.soundgoodizerfan.feedback.combat.cast.CastFx.parry(defender, magic(source));
        Rearms.on(defender, Rearm.PARRY);
        if (defender instanceof ServerPlayer p && Skills.unlocked(p, SkillKey.RIPOSTE))
            RIPOSTE_UNTIL.put(p.getUUID(), p.level().getGameTime() + ParryTuning.RIPOSTE_TICKS);
        if (source.getEntity() instanceof LivingEntity living && source.getDirectEntity() == living) {
            ModularFigures held = ModularStacks.figures(living.getMainHandItem());
            float impact = held != null && held.get(ModularFigures.Fig.IMPACT) > 0 ? held.get(ModularFigures.Fig.IMPACT)
                    : amount * ParryTuning.WORK_PER_DAMAGE;
            CombatTicker.stagger(living, ParryTuning.staggerTicks(new Work(impact), ParryTuning.standInMass(living)), ParryTuning.STAGGER_SLOW);
            Rearms.on(defender, Rearm.STAGGER);
        }
        if (defender instanceof ServerPlayer p)
            FeelTuning.LIGHT.fire(p, p.getEyePosition().add(p.getLookAngle()));
    }

    /**
     * Moves {@code defender} to just behind {@code foe}, facing the same way, if there is room.
     * @return whether the step happened
     */
    private static boolean stepBehind(LivingEntity defender, LivingEntity foe) {
        if (!(defender.level() instanceof ServerLevel level))
            return false;
        Vec3 back = foe.getViewVector(1f).multiply(1, 0, 1);
        if (back.lengthSqr() < 1.0E-6)
            return false;
        back = back.normalize().scale(-(foe.getBbWidth() + defender.getBbWidth()) / 2 - 0.3);
        Vec3 to = foe.position().add(back);
        if (!level.noCollision(defender, defender.getBoundingBox().move(to.subtract(defender.position()))))
            return false;
        return defender.teleportTo(level, to.x, to.y, to.z, java.util.Set.of(), foe.getYRot(), defender.getXRot());
    }

    /**
     * A blow met by a held guard ({@code combat/cast/StaffGuard}), which has no window: melee and projectiles inside the staff's
     * own cone count as parried, and a staff carrying a focus turns spells too. {@code pay} takes the blow's price; a guard that
     * cannot pay lets the blow through.
     *
     * @return whether the blow was stopped (the event is cancelled)
     */
    public static boolean guarded(LivingIncomingDamageEvent event, ServerPlayer defender, boolean turnsSpells,
            java.util.function.Predicate<Float> pay) {
        DamageSource source = event.getSource();
        boolean spell = magic(source);
        if (spell ? !turnsSpells : DamageResolver.bullet() || !parryable(source))
            return false;
        Optional<ParryStats> stats = ParryStats.of(defender.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
        Entity direct = source.getDirectEntity();
        Vec3 from = direct != null ? direct.position() : source.getSourcePosition();
        if (stats.isEmpty() || from == null || !inCone(defender, from, stats.get().coneHalfDeg()) || !pay.test(event.getAmount()))
            return false;
        event.setCanceled(true);
        if (!spell) {
            result(defender, source, direct, event.getAmount(), stats.get(), false);
            return true;
        }
        Rearms.on(defender, Rearm.PARRY);
        io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.parried(defender, source);
        turnSpell(defender, source, event.getAmount());
        io.github.soundgoodizerfan.feedback.combat.cast.CastFx.parry(defender, true);
        ItemStack staff = stats.get().stack();
        staff.hurtAndBreak(ModularStacks.cap(staff, ParryTuning.WEAR_CLEAN + Math.round(event.getAmount() * ParryTuning.DEFLECT_WEAR_PER_DAMAGE)),
                defender, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        FeelTuning.LIGHT.fire(defender, defender.getEyePosition().add(defender.getLookAngle()));
        return true;
    }

    /** A turned spell: a solid body goes back along the look; anything else staggers the creature that cast it by the spell's own work. */
    private static void turnSpell(LivingEntity defender, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof Projectile projectile)
            turn(defender, projectile, Math.max(0.5f, (float) projectile.getDeltaMovement().length()) * ParryTuning.REDIRECT_SPEED);
        else if (source.getEntity() instanceof LivingEntity caster && caster != defender)
            CombatTicker.stagger(caster, ParryTuning.staggerTicks(new Work(amount * ParryTuning.WORK_PER_DAMAGE),
                    ParryTuning.standInMass(caster)), ParryTuning.STAGGER_SLOW);
    }

    /** The parry's payout: the attacker staggered, the weapon worn by the excess, the feel, a projectile turned. */
    private static void result(LivingEntity defender, DamageSource source, Entity direct, float amount, ParryStats stats,
            boolean late) {
        Entity attacker = source.getEntity();
        io.github.soundgoodizerfan.feedback.combat.cast.CastFx.parry(defender, false);
        io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.parried(defender, source);
        Rearms.on(defender, Rearm.PARRY);
        io.github.soundgoodizerfan.feedback.combat.cast.Casts.parried(defender, source, amount);
        if (Skills.unlocked(defender, SkillKey.ANSWER) && Rearms.ready(defender, "answer"))
            ANSWER_UNTIL.put(defender.getUUID(), defender.level().getGameTime() + ParryTuning.RIPOSTE_TICKS);
        // Slip: caught on the very last tick, the blow whiffs and the parrier steps through to behind the attacker.
        if (late && direct == attacker && attacker instanceof LivingEntity foe && Skills.unlocked(defender, SkillKey.SLIP)
                && Rearms.ready(defender, "slip") && stepBehind(defender, foe)) {
            Rearms.spend(defender, "slip");
            return;
        }
        float impact = amount * ParryTuning.WORK_PER_DAMAGE;
        if (defender instanceof ServerPlayer p && io.github.soundgoodizerfan.feedback.combat.skill.Skills.unlocked(p, SkillKey.RIPOSTE))
            RIPOSTE_UNTIL.put(p.getUUID(), p.level().getGameTime() + ParryTuning.RIPOSTE_TICKS);
        // Roll With It: on the last tick the blow lands on the flat, and the excess goes into the attacker, not the weapon.
        boolean flat = late && Skills.unlocked(defender, SkillKey.ROLL_WITH_IT) && Rearms.ready(defender, "roll_with_it");
        float rating = ParryTuning.rating(stats.mass());
        if (attacker instanceof LivingEntity living) {
            ModularFigures held = ModularStacks.figures(living.getMainHandItem());
            if (direct == attacker && held != null && held.get(ModularFigures.Fig.IMPACT) > 0)
                impact = held.get(ModularFigures.Fig.IMPACT);
            if (direct == attacker) {
                // STAND-IN mass: bounding-box volume times a density, for want of a mass on mobs (plan 5.18).
                int ticks = Math.round(ParryTuning.staggerTicks(new Work(impact), ParryTuning.standInMass(living))
                        * Math.max(0f, 1 + io.github.soundgoodizerfan.feedback.combat.skill.Skills.modifier(defender,
                                io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Figure.STAGGER_POWER)));
                if (flat) {
                    ticks = Math.round(ticks * (1 + Mth.clamp(impact / rating - 1, 0f, 1f)));
                    Rearms.spend(defender, "roll_with_it");
                }
                // Throwback: with the off hand empty the stagger comes back doubled (the riposte window is the free counter).
                if (stats.hand() == net.minecraft.world.InteractionHand.MAIN_HAND && defender.getOffhandItem().isEmpty()
                        && Skills.unlocked(defender, SkillKey.THROWBACK) && Rearms.ready(defender, "throwback")) {
                    ticks *= 2;
                    Rearms.spend(defender, "throwback");
                }
                CombatTicker.stagger(living, ticks, ParryTuning.STAGGER_SLOW);
                Rearms.on(defender, Rearm.STAGGER);
                if (stats.knock() > 0)
                    living.knockback(stats.knock(), defender.getX() - living.getX(), defender.getZ() - living.getZ());
            }
        }

        // Force beyond what the weapon was built to take goes into the weapon (philosophy 7): a blow
        // within its rating is a clean parry and costs a point, one far over it costs a lot.
        float over = impact / rating;
        int cost = ParryTuning.WEAR_CLEAN + (over > 1 && !flat ? (int) Math.ceil((over - 1) * ParryTuning.WEAR_PER_OVER) : 0);
        stats.stack().hurtAndBreak(ModularStacks.cap(stats.stack(), cost), defender, LivingEntity.getSlotForHand(stats.hand()));
        CombatGear.wear(defender, io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.PARRY_WINDOW);

        if (defender instanceof ServerPlayer player)
            (over > 1 ? FeelTuning.HEAVY : FeelTuning.LIGHT)
                    .fire(player, player.getEyePosition().add(player.getLookAngle()));

        // Return fire: turning an arrow or a thrown thing back is trained; a deflecting shield does it by its shape. A bullet is too fast for any weapon.
        if (direct instanceof Projectile projectile && (stats.projectilesOnly() || Skills.unlocked(defender, SkillKey.GUN_FU_RETURN_FIRE))) {
            turn(defender, projectile, Math.max(0.5f, (float) projectile.getDeltaMovement().length()) * stats.redirect());
        }
    }
}
