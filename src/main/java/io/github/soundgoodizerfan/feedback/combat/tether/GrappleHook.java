// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.GrappleItem;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The grapple's hook, the second {@link Tether} source (plan 2.5). Flies on a short arc, bites a block
 * or a living thing and makes a tether on the lighter body:
 *
 * <ul>
 * <li><b>Swing or drag, by mass.</b> A block is infinitely heavy, and a creature is compared with the
 * thrower by {@link BodyMass}. With a barb, a lighter creature is reeled to the thrower. Otherwise the thrower
 * swings: the line is a fixed length (the distance at the bite, at most {@link #maxRope}),
 * nothing pulls, and when the thrower is taut the outward share of their velocity is cancelled and the
 * stretch drawn back, so gravity and what they carried make a pendulum.
 * <li><b>Fittings</b> ({@link #ROPE}, {@link #WINCH}, {@link #BARB}) come from the grapple that threw it. Without a barb a
 * creature is only an anchor to swing from; the thrower's own client winches the swing in while the use key is held
 * ({@code client/GrappleSwing}) and keeps the momentum, boosted, on letting go.
 * <li><b>The line has a rating.</b> Its material's yield strength (string is wool's) times
 * {@link ModularTuning#GRAPPLE_RATING_PER_ST} is the load it takes. The load is the pulled body's
 * mass, tripled on a tick the reel stalls (caught on a corner, held by the ground). Over the rating
 * the line gains strain each tick and parts at 1 -- wear by misuse, not instant; a clean pull never
 * strains it.
 * <li><b>Release</b> on reaching the anchor, on sneaking, on using the grapple again, on the
 * line parting, or when either end is gone.
 * </ul>
 *
 * <p>The tether is keyed by this hook's uuid. Server-authoritative; the client only flies and draws it.
 */
public class GrappleHook extends Projectile {

    /** Fittings (bit set, from the grapple's component): an extra coil of line. */
    public static final int ROPE = 1;
    /** A winch: the reel runs faster. */
    public static final int WINCH = 2;
    /** A barbed head: a lighter creature the hook bites is reeled in, not swung from. */
    public static final int BARB = 4;
    /** A second hook head: using the grapple again with a line out throws a second line. */
    public static final int MULTI = 8;
    /** Thrown from the Whiplash arm: the line reels at once after the bite until the wearer meets what it holds or presses the key again, the spear also bites items and projectiles, and a coin it passes is knocked up. */
    public static final int WHIP = 16;

    private static final EntityDataAccessor<Integer> DATA_FITTINGS = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ANCHORED = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.BOOLEAN);

    /** The material a line is made of unless its grapple says otherwise; the grapple's recipe takes string. */
    private static final ResourceLocation ROPE_MATERIAL = Feedback.id("wool");

    /** The material this hook's line is made of (from the grapple that threw it). */
    private ResourceLocation line = ROPE_MATERIAL;

    public void setLine(ResourceLocation material) {
        line = material;
    }

    private Material lineMaterial() {
        return MaterialTable.get().materials().get(line);
    }

    /** The fixed line length of a swing the owner is on (0 when the hook drags a creature or has not bitten): the owner's client runs the pendulum with it. */
    private static final EntityDataAccessor<Float> DATA_SWING_ROPE = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.FLOAT);

    /** Where the line bends round block edges, anchor outward (synced; the server lays them, clients read them). */
    private static final EntityDataAccessor<net.minecraft.nbt.CompoundTag> DATA_BENDS = SynchedEntityData.defineId(GrappleHook.class, EntityDataSerializers.COMPOUND_TAG);
    private final java.util.List<Vec3> bends = new java.util.ArrayList<>();

    /** The creature the hook bit, or -1 for a block. */
    private int anchorEntity = -1;
    private Vec3 anchorPoint = Vec3.ZERO;
    /** The pulled body, -1 before the hook bites. */
    private int heldId = -1;
    private int reelTicks;
    /** A whip's spear has hauled its creature all the way in (once). */
    private boolean arrived;
    private float lastDistance;
    private float strain;
    private float rating;
    /** The fixed line length of a swing, in blocks. */
    private float rope;
    /** The block a swing is hooked to, or null (creature anchor, drag). */
    private BlockPos anchorBlock;
    /** Strain on what the hook bit into: over the block's holding figure it works loose and rips free. */
    private float holdStrain;
    private int lastCutter = -1;
    private int lastCutTick;
    /** The item or projectile a whip's spear caught, or -1: it is fetched on release. */
    private int carriedId = -1;

    public GrappleHook(EntityType<? extends GrappleHook> type, Level level) {
        super(type, level);
    }

    public GrappleHook(Level level, LivingEntity thrower) {
        super(FEntities.GRAPPLE_HOOK.get(), level);
        setOwner(thrower);
        setPos(thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ANCHORED, false);
        builder.define(DATA_FITTINGS, 0);
        builder.define(DATA_SWING_ROPE, 0f);
        builder.define(DATA_BENDS, RopeWrap.toTag(java.util.List.of()));
    }

    /** The bends in the line, anchor outward (empty when it runs straight). Read by the owner's client for the pendulum and by every client to draw. */
    public java.util.List<Vec3> bends() {
        return RopeWrap.fromTag(entityData.get(DATA_BENDS));
    }

    /** The line length of the swing the owner is on, or 0 when there is none. Read by the owner's client, which moves them. */
    public float swingRope() {
        return entityData.get(DATA_SWING_ROPE);
    }

    /** Pendulum constraint on a velocity: past the rope's length, cancel the share running away from the anchor and draw the stretch back; slack line leaves it alone. */
    public static Vec3 constrain(Vec3 offset, float rope, Vec3 velocity) {
        double distance = offset.length();
        double stretch = distance - rope;
        if (stretch <= 0 || distance < 1.0e-4)
            return velocity;
        Vec3 r = offset.scale(1 / distance);
        double along = velocity.dot(r); // toward the anchor when positive
        Vec3 v = along < 0 ? velocity.subtract(r.scale(along)) : velocity;
        return v.add(r.scale(Math.min(stretch, ModularTuning.GRAPPLE_SWING_DRAW)));
    }

    /** A whip's spear bites an item or a projectile in flight as well as a creature (neither is pickable, so the plain rule would pass through them). */
    @Override
    protected boolean canHitEntity(Entity entity) {
        if (has(WHIP) && entity != getOwner() && !(entity instanceof GrappleHook) && entity.isAlive()
                && (entity instanceof net.minecraft.world.entity.item.ItemEntity || entity instanceof Projectile))
            return true;
        return super.canHitEntity(entity);
    }

    public void setFittings(int fittings) {
        entityData.set(DATA_FITTINGS, fittings);
    }

    public boolean has(int fitting) {
        return (entityData.get(DATA_FITTINGS) & fitting) != 0;
    }

    /** The longest line this hook carries, blocks. */
    public float maxRope() {
        return has(ROPE) ? ModularTuning.GRAPPLE_ROPE_LONG : ModularTuning.GRAPPLE_ROPE;
    }

    /** Blocks per tick the reel draws in. */
    public float reelSpeed() {
        return ModularTuning.GRAPPLE_REEL * (has(WINCH) ? ModularTuning.GRAPPLE_WINCH_MULT : 1f);
    }

    public boolean anchored() {
        return entityData.get(DATA_ANCHORED);
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return true;
    }

    /** The load the line takes, in Mu: its material's yield strength, less when a fibrous line is wet. */
    private float lineRating() {
        return lineRating(line, getOwner() != null && getOwner().isInWaterOrRain());
    }

    /** The load, in Mu, a line of {@code material} takes (a fixed line is rated the same way as a grapple's); less when a fibrous line is {@code wet}. */
    public static float lineRating(ResourceLocation material, boolean wet) {
        Material m = MaterialTable.get().materials().get(material);
        float st = m != null ? m.mechanical().yieldStrength().map(s -> s.value()).orElse(ModularTuning.GRAPPLE_FALLBACK_ST)
                : ModularTuning.GRAPPLE_FALLBACK_ST;
        return st * ModularTuning.GRAPPLE_RATING_PER_ST
                * (m != null && m.traits().contains(Material.Trait.FIBROUS) && wet ? ModularTuning.GRAPPLE_WET_RATING : 1f);
    }

    /** What the line itself weighs, in Mu: a heavy chain hangs on the one holding it, a thread hardly does. */
    private float lineWeight() {
        Material m = lineMaterial();
        return m == null ? 0f : m.density().muPerMb() * maxRope() * ModularTuning.GRAPPLE_LINE_AREA;
    }

    /** A metal line is a path for lightning: out in a thunderstorm under open sky, it draws a strike on its holder now and then. */
    private boolean struck(Entity holder) {
        Material m = lineMaterial();
        if (m == null || m.kind().orElse(null) != Material.Kind.METAL || !level().isThundering() || level().getGameTime() % 20 != 0
                || !level().canSeeSky(holder.blockPosition()) || level().random.nextFloat() >= ModularTuning.GRAPPLE_STRIKE_CHANCE)
            return false;
        var bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level());
        if (bolt == null)
            return false;
        bolt.moveTo(holder.position());
        level().addFreshEntity(bolt);
        return true;
    }

    // --- flight ---------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (anchored()) {
            if (!level().isClientSide) {
                if (carriedId >= 0)
                    carry();
                else
                    reel();
            }
            return;
        }
        Entity owner = getOwner();
        if (!level().isClientSide) {
            if (owner == null || !owner.isAlive() || owner.distanceTo(this) > maxRope()) {
                discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (anchored() || isRemoved())
                    return;
            }
        }
        setPos(position().add(getDeltaMovement()));
        // A coin the spear passes is knocked back up where it hangs.
        if (!level().isClientSide && has(WHIP) && owner instanceof net.minecraft.server.level.ServerPlayer thrower)
            io.github.soundgoodizerfan.feedback.weapon.CoinShot.touch(thrower, position(), io.github.soundgoodizerfan.feedback.combat.whip.WhipTuning.COIN_TOUCH_RADIUS);
        setDeltaMovement(getDeltaMovement().scale(0.99).add(0, -ModularTuning.GRAPPLE_GRAVITY, 0));
        ProjectileUtil.rotateTowardsMovement(this, 0.5f);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        // The anchor sits a hair off the face so the line's first ray does not start inside its own block.
        bite(null, hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(ModularTuning.GRAPPLE_BEND_CLEARANCE)), hit.getBlockPos());
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (hit.getEntity() instanceof LivingEntity target)
            bite(target, hit.getLocation(), null);
        else if (has(WHIP) && canHitEntity(hit.getEntity())) {
            // The spear catches an item or a projectile and holds it where it is until the key comes up.
            carriedId = hit.getEntity().getId();
            setDeltaMovement(Vec3.ZERO);
            setPos(hit.getEntity().position());
            entityData.set(DATA_ANCHORED, true);
            playSound(SoundEvents.CHAIN_HIT, 1f, 1.2f);
        } else
            discard();
    }

    /** Fixes the hook and puts the tether on whichever body is lighter. */
    private void bite(LivingEntity target, Vec3 at, BlockPos block) {
        if (!(getOwner() instanceof LivingEntity owner)) {
            discard();
            return;
        }
        boolean dragTarget = target != null && has(BARB) && BodyMass.of(target) <= BodyMass.of(owner) * ModularTuning.GRAPPLE_DRAG_MASS_RATIO;
        LivingEntity held = dragTarget ? target : owner;
        Tether.Anchor anchor = dragTarget ? new Tether.Anchor.OnEntity(owner.getId())
                : target != null ? new Tether.Anchor.OnEntity(target.getId()) : new Tether.Anchor.OnBlock(block);
        anchorEntity = target != null ? target.getId() : -1;
        anchorPoint = at;
        anchorBlock = block;
        heldId = held.getId();
        rating = lineRating();
        lastDistance = (float) held.position().distanceTo(anchorPoint());
        rope = Math.min(maxRope(), Math.max(lastDistance, (float) ModularTuning.GRAPPLE_STOP_DISTANCE));
        Tethers.add(held, new Tether(getUUID(), anchor, maxRope(), dragTarget ? reelSpeed() : 0f, 1f,
                new Tether.Release(ModularTuning.GRAPPLE_STOP_DISTANCE, ModularTuning.GRAPPLE_MAX_TICKS)));
        if (owner instanceof net.minecraft.server.level.ServerPlayer line)
            io.github.soundgoodizerfan.feedback.core.Awards.give(line, "progress/survival/lashed");
        setDeltaMovement(Vec3.ZERO);
        setPos(anchorPoint());
        entityData.set(DATA_SWING_ROPE, !dragTarget && owner instanceof Player ? rope : 0f);
        entityData.set(DATA_ANCHORED, true);
        playSound(SoundEvents.CHAIN_HIT, 1f, 1f);
        if (has(WHIP) && target != null)
            target.hurt(damageSources().thrown(this, owner), io.github.soundgoodizerfan.feedback.combat.whip.WhipTuning.BITE_DAMAGE);
    }

    /**
     * What the whip's spear caught that is not a creature: drawn in along the line. An item
     * is dropped at the wearer's feet ready to pick up; a projectile is handed to the wearer and sent along their look.
     */
    private void carry() {
        Entity owner = getOwner();
        Entity caught = level().getEntity(carriedId);
        if (!(owner instanceof LivingEntity thrower) || !owner.isAlive() || caught == null || !caught.isAlive()
                || ++reelTicks > ModularTuning.GRAPPLE_MAX_TICKS || reelTicks > ModularTuning.GRAPPLE_SNEAK_GRACE && owner.isShiftKeyDown()) {
            discard();
            return;
        }
        Vec3 offset = thrower.getEyePosition().add(0, -0.3, 0).subtract(caught.position());
        if (offset.length() <= ModularTuning.GRAPPLE_STOP_DISTANCE) {
            if (caught instanceof net.minecraft.world.entity.item.ItemEntity item)
                item.setPickUpDelay(0);
            else if (caught instanceof Projectile projectile)
                io.github.soundgoodizerfan.feedback.combat.parry.Parrying.turn(thrower, projectile, io.github.soundgoodizerfan.feedback.combat.whip.WhipTuning.RETURN_SPEED);
            discard();
            return;
        }
        caught.setPos(caught.position().add(offset.normalize().scale(Math.min(offset.length(), reelSpeed()))));
        caught.setDeltaMovement(Vec3.ZERO);
        caught.hurtMarked = true;
        setPos(caught.position());
    }

    /**
     * What the line says about its load to the one holding the grapple: in words (slack, taut, straining, about to part) for anyone,
     * exact to the percent for a reader at the truth tier. A line load over 1 is a rating exceeded, and strain is already building.
     */
    private void tension(Entity owner, float ratio) {
        if (!(owner instanceof net.minecraft.server.level.ServerPlayer player) || tickCount % 5 != 0
                || !(player.getMainHandItem().getItem() instanceof GrappleItem || player.getOffhandItem().getItem() instanceof GrappleItem))
            return;
        net.minecraft.network.chat.Component line = io.github.soundgoodizerfan.feedback.instrument.Instruments.exact(player,
                io.github.soundgoodizerfan.feedback.instrument.Quantity.FIGURE)
                ? net.minecraft.network.chat.Component.translatable("feedback.grapple.tension.exact", Math.round(ratio * 100), Math.round(strain * 100))
                : net.minecraft.network.chat.Component.translatable(ratio < 0.3f ? "feedback.grapple.tension.slack" : ratio < 0.7f
                        ? "feedback.grapple.tension.taut" : ratio <= 1f ? "feedback.grapple.tension.straining" : "feedback.grapple.tension.parting");
        player.displayClientMessage(line, true);
    }

    /** Bends that are edges the line is dragged over, not sheaves it runs free round. */
    private int sawing() {
        int n = 0;
        for (Vec3 b : bends)
            if (!RopeWrap.onSheave(level(), b))
                n++;
        return n;
    }

    /** Where the line is fixed: the hit point, or the middle of the creature it bit. */
    private Vec3 anchorPoint() {
        if (anchorEntity >= 0) {
            Entity e = level().getEntity(anchorEntity);
            if (e != null)
                return e.position().add(0, e.getBbHeight() * 0.5, 0);
        }
        return onBody() ? body().logicalPose().transformPosition(anchorPoint) : anchorPoint;
    }

    /**
     * The Sable body the hook bit, or null. A clip against a body answers in its plot (the shipyard far from the world), so the hit is kept
     * there and carried through the body's pose each tick: without that the hook, the reel and the pull all went to the plot's coordinates.
     */
    private dev.ryanhcode.sable.companion.SubLevelAccess body() {
        return dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.getContaining(level(), anchorPoint);
    }

    private boolean onBody() {
        return anchorEntity < 0 && body() != null;
    }

    // --- the reel -------------------------------------------------------------------------------

    private void reel() {
        Entity owner = getOwner();
        Entity held = level().getEntity(heldId);
        if (owner == null || !owner.isAlive() || !(held instanceof LivingEntity living) || !living.isAlive()
                || anchorEntity >= 0 && level().getEntity(anchorEntity) == null) {
            discard();
            return;
        }
        if (anchorBlock != null && level().getBlockState(anchorBlock).isAir()) {
            discard();
            return;
        }
        Vec3 to = anchorPoint();
        setPos(to);
        Vec3 offset = to.subtract(living.position().add(0, living.getBbHeight() * 0.5, 0));
        float distance = (float) offset.length();
        boolean swing = living == owner;
        // A whip's swing is over when the reel has brought the wearer to the anchor.
        if (swing && has(WHIP) && distance <= ModularTuning.GRAPPLE_STOP_DISTANCE + 0.5) {
            discard();
            return;
        }
        // A whip's spear stays in a creature it has reeled in: it holds, and pulls again if the creature breaks away, until the key is pressed again.
        if (has(WHIP) && !swing && distance <= ModularTuning.GRAPPLE_STOP_DISTANCE) {
            if (!arrived) {
                arrived = true;
                if (owner instanceof LivingEntity thrower)
                    io.github.soundgoodizerfan.feedback.combat.grab.Throwing.attempt(thrower, living);
            }
            reelTicks = 0;
            lastDistance = distance;
            if (owner.isShiftKeyDown())
                discard();
            return;
        }
        if (++reelTicks > ModularTuning.GRAPPLE_MAX_TICKS || !swing && distance <= ModularTuning.GRAPPLE_STOP_DISTANCE
                || reelTicks > ModularTuning.GRAPPLE_SNEAK_GRACE && owner.isShiftKeyDown()) {
            // A staggered body hauled all the way in is the Throw's moment (Throwing checks skill and stagger).
            if (living != owner && owner instanceof LivingEntity thrower && distance <= ModularTuning.GRAPPLE_STOP_DISTANCE)
                io.github.soundgoodizerfan.feedback.combat.grab.Throwing.attempt(thrower, living);
            discard();
            return;
        }
        boolean stalled = !swing && reelTicks > 2 && lastDistance - distance < reelSpeed() * ModularTuning.GRAPPLE_STALL_FRACTION;
        lastDistance = distance;
        // Bends are laid from block clips, which answer in plot space on a body: a line to a body runs straight.
        if (swing && anchorEntity < 0 && !onBody() && owner instanceof Player) {
            Vec3 end = living.position().add(0, living.getBbHeight() * 0.5, 0);
            if (RopeWrap.update(level(), this, to, bends, end))
                entityData.set(DATA_BENDS, RopeWrap.toTag(bends));
        }
        // Each edge the line is dragged over saws at it: a bent line takes more than the body weighs.
        rating = lineRating();
        if (struck(owner)) {
            discard();
            return;
        }
        // A sheave turns the line without sawing it: only the edges it is dragged over count.
        float load = (BodyMass.of(living) * (stalled ? ModularTuning.GRAPPLE_STALL_LOAD : 1f) + lineWeight())
                * (1f + sawing() * ModularTuning.GRAPPLE_BEND_LOAD);
        if (load > rating)
            strain += (load / rating - 1f) * ModularTuning.GRAPPLE_STRAIN_PER_TICK;
        tension(owner, load / rating);
        if (owner instanceof net.minecraft.server.level.ServerPlayer holder && living == owner)
            handBurn(holder, load);
        Vec3 end = living.position().add(0, living.getBbHeight() * 0.5, 0);
        java.util.List<Vec3> path = path(to, end);
        strain += burn(path) + cut(path, owner, living, rating);
        if (strain >= 1f) {
            playSound(SoundEvents.LEASH_KNOT_BREAK, 1f, 1f);
            if (owner instanceof Player p)
                GrappleItem.wear(p, ModularTuning.GRAPPLE_BREAK_WEAR);
            discard();
            return;
        }
        // A hook in soft or loose ground works out under the same load; a drag has no block to lose.
        if (anchorBlock != null) {
            float hold = holdingFigure(level().getBlockState(anchorBlock), level(), anchorBlock);
            if (load > hold) {
                holdStrain += (load / hold - 1f) * ModularTuning.GRAPPLE_STRAIN_PER_TICK;
                if (holdStrain >= 1f) {
                    level().playSound(null, anchorBlock, SoundEvents.CHAIN_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.8f);
                    discard();
                    return;
                }
            }
        }
        if (swing) {
            swing(living, offset, distance);
            return;
        }
        float speed = reelSpeed();
        speed *= 1f - (float) living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        // A body heavier than the thrower comes slower, by the mass ratio.
        speed *= Math.min(1f, BodyMass.of(owner) / BodyMass.of(living));
        // A crouched player with footing holds back a share of the pull (armour mass adds to it).
        if (living instanceof Player held2) {
            float hold = io.github.soundgoodizerfan.feedback.combat.skill.Skills.tetherPullScale(held2);
            if (hold < 1f && held2 instanceof net.minecraft.server.level.ServerPlayer sp)
                io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.heldPull(sp, owner.getUUID());
            speed *= hold;
        }
        Vec3 pull = offset.normalize().scale(speed);
        living.setDeltaMovement(pull.x, pull.y + ModularTuning.REEL_LIFT * speed, pull.z);
        living.fallDistance = 0f;
        living.hurtMarked = true;
    }

    /**
     * Pendulum for a body that is not a player: {@link #constrain} on its last-step velocity. A player's own client runs this instead
     * (the server holds no real motion for one, and pushing its guess down made the swing bounce); here the server only keeps fall damage off.
     */
    private void swing(LivingEntity body, Vec3 offset, float distance) {
        body.fallDistance = 0f;
        tow(body, offset, distance);
        if (body instanceof Player || distance <= rope)
            return;
        body.setDeltaMovement(constrain(offset, rope, new Vec3(body.getX() - body.xo, body.getY() - body.yo, body.getZ() - body.zo)));
        body.hurtMarked = true;
    }

    /**
     * A taut line fixed to a Sable body pulls it as well as holding the swinger: the swinger's weight, as a force for one physics tick, drawn
     * from the bite point toward them ({@link ModularTuning#GRAPPLE_TOW_IMPULSE_PER_MU} per Mu of {@link BodyMass}), so a light body is dragged
     * along and a heavy one barely stirs, by its own mass. Applied through the body's own handle as a linear impulse (in the body's frame, as
     * Sable takes it), waking it.
     */
    private void tow(LivingEntity swinger, Vec3 offset, float distance) {
        if (!onBody() || distance < rope - ModularTuning.GRAPPLE_TOW_SLACK || distance < 1.0e-4 || !(level() instanceof net.minecraft.server.level.ServerLevel server))
            return;
        var access = body();
        if (access == null || !(dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer.getContainer(server).getSubLevel(access.getUniqueId())
                instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel sub) || sub.isRemoved())
            return;
        // From the bite toward the swinger (offset runs from the swinger to the anchor).
        Vec3 toward = offset.scale(-1.0 / distance);
        double impulse = BodyMass.of(swinger) * ModularTuning.GRAPPLE_TOW_IMPULSE_PER_MU;
        org.joml.Vector3d world = new org.joml.Vector3d(toward.x, toward.y, toward.z).mul(impulse);
        dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle.of(sub).applyLinearAndAngularImpulse(
                sub.logicalPose().transformNormalInverse(world, new org.joml.Vector3d()), new org.joml.Vector3d(), true);
    }

    // --- what the world does to the line and the bite -------------------------------------------

    /**
     * The load, in Mu, the block the hook bit holds: its hardness times {@link ModularTuning#GRAPPLE_HOLD_PER_HARDNESS}.
     * A falling block (sand, gravel) holds half, and a slick one (ice) a third; an unbreakable block holds anything.
     */
    static float holdingFigure(net.minecraft.world.level.block.state.BlockState state, Level level, BlockPos pos) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0)
            return Float.MAX_VALUE;
        float hold = Math.max(hardness, 0.05f) * ModularTuning.GRAPPLE_HOLD_PER_HARDNESS;
        if (state.getBlock() instanceof net.minecraft.world.level.block.Fallable)
            hold *= ModularTuning.GRAPPLE_HOLD_LOOSE;
        if (state.getBlock().getFriction() >= ModularTuning.GRAPPLE_SLICK_FRICTION)
            hold *= ModularTuning.GRAPPLE_HOLD_SLICK;
        return hold;
    }

    /** The line as a polyline: the anchor, each bend, the held body. */
    private java.util.List<Vec3> path(Vec3 anchor, Vec3 end) {
        java.util.List<Vec3> pts = new java.util.ArrayList<>(bends.size() + 2);
        pts.add(anchor);
        pts.addAll(bends);
        pts.add(end);
        return pts;
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        double t = len2 < 1.0e-9 ? 0 : Math.max(0, Math.min(1, p.subtract(a).dot(ab) / len2));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private static double distanceToLine(Vec3 p, java.util.List<Vec3> path) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i + 1 < path.size(); i++)
            best = Math.min(best, distanceToSegment(p, path.get(i), path.get(i + 1)));
        return best;
    }

    /**
     * A line held under a load the hand cannot grip runs through it and burns it: the hand holds
     * {@link ModularTuning#GRAPPLE_HAND_HOLD} bare and more by the grip of a worn glove ({@code Fig.GRIP}). A consequence, never a lock:
     * the line still holds; the wearer is hurt, and told why.
     */
    private void handBurn(net.minecraft.server.level.ServerPlayer holder, float load) {
        // a powered grip actuator closes the hand harder on the line
        float grip = io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.glove(holder,
                io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.GRIP) + io.github.soundgoodizerfan.feedback.suit.SuitServer.handGrip(holder);
        float hold = ModularTuning.GRAPPLE_HAND_HOLD * (1f + ModularTuning.GRAPPLE_HAND_GRIP_GAIN * Math.min(1f, grip));
        if (load <= hold || tickCount % ModularTuning.GRAPPLE_HAND_BURN_TICKS != 0)
            return;
        holder.hurt(level().damageSources().generic(), Math.min(ModularTuning.GRAPPLE_HAND_BURN_MAX, (load / hold - 1f) * ModularTuning.GRAPPLE_HAND_BURN));
        holder.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.feedback.grapple.hand_burn").withStyle(net.minecraft.ChatFormatting.RED), true);
    }

    /** Strain this tick from fire or lava touching the line, when it is hotter than the line's material oxidises. */
    private float burn(java.util.List<Vec3> path) {
        Material m = lineMaterial();
        if (m == null || m.thermal().oxidationTemperature().isEmpty())
            return 0f;
        float oxidises = m.thermal().oxidationTemperature().get().value();
        for (int i = 0; i + 1 < path.size(); i++) {
            Vec3 a = path.get(i), b = path.get(i + 1);
            int steps = Math.max(1, (int) Math.ceil(a.distanceTo(b) / 2.0));
            for (int k = 0; k <= steps; k++) {
                Vec3 p = a.lerp(b, k / (double) steps);
                BlockPos at = BlockPos.containing(p);
                net.minecraft.world.level.block.state.BlockState state = level().getBlockState(at);
                float heat = state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning.FIRE_TU_LAVA.value()
                        : state.is(net.minecraft.tags.BlockTags.FIRE) ? io.github.soundgoodizerfan.feedback.core.FTuning.FIRE_TU_CAMPFIRE.value() : 0f;
                if (heat > oxidises) {
                    ((net.minecraft.server.level.ServerLevel) level()).sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
                    return ModularTuning.GRAPPLE_BURN_PER_TICK;
                }
            }
        }
        return 0f;
    }

    /**
     * Strain from a blade swung across the line or an arrow through it: the attacker's attack damage (arrow: speed times
     * base damage) over the line's rating, times {@link ModularTuning#GRAPPLE_CUT_PER_DAMAGE}. Your own arrows pass.
     */
    private float cut(java.util.List<Vec3> path, Entity owner, LivingEntity held, float rating) {
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(path.get(0), path.get(0));
        for (Vec3 p : path)
            box = box.minmax(new net.minecraft.world.phys.AABB(p, p));
        box = box.inflate(ModularTuning.GRAPPLE_CUT_REACH + 1.0);
        float edge = 0f;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e != held && e.swinging && e.swingTime <= 0)) {
            if (lastCutter == e.getId() && tickCount - lastCutTick < 8)
                continue;
            Vec3 eye = e.getEyePosition(), look = e.getLookAngle();
            for (int k = 1; k <= 3; k++) {
                if (distanceToLine(eye.add(look.scale(k)), path) < ModularTuning.GRAPPLE_CUT_WIDTH) {
                    edge += (float) e.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    lastCutter = e.getId();
                    lastCutTick = tickCount;
                    break;
                }
            }
        }
        for (net.minecraft.world.entity.projectile.AbstractArrow a : level().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, box,
                a -> a.getOwner() != owner && !a.onGround() && a.getDeltaMovement().lengthSqr() > 0.04)) {
            if (distanceToLine(a.position(), path) < ModularTuning.GRAPPLE_CUT_WIDTH)
                edge += (float) (a.getDeltaMovement().length() * a.getBaseDamage());
        }
        return edge <= 0f ? 0f : edge / rating * ModularTuning.GRAPPLE_CUT_PER_DAMAGE;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && heldId >= 0 && level().getEntity(heldId) instanceof LivingEntity held)
            Tethers.remove(held, getUUID());
        super.remove(reason);
    }

    /** Lets the line go. */
    public void release() {
        discard();
    }

    /** Every hook {@code owner} has out (at most two). */
    public static java.util.List<GrappleHook> allOf(Level level, LivingEntity owner) {
        return level.getEntitiesOfClass(GrappleHook.class, owner.getBoundingBox().inflate(ModularTuning.GRAPPLE_ROPE_LONG + 8), h -> h.getOwner() == owner);
    }

    /** The hook {@code owner} has out, or null. */
    public static GrappleHook of(Level level, LivingEntity owner) {
        for (GrappleHook h : level.getEntitiesOfClass(GrappleHook.class, owner.getBoundingBox().inflate(ModularTuning.GRAPPLE_ROPE_LONG + 8)))
            if (h.getOwner() == owner)
                return h;
        return null;
    }
}
