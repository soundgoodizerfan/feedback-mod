// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Stamina;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Perks that carry the abilities of Goety's relic weapons as properties of a part's material. Damage scales from the build's own attack
 * damage, slashes cost stamina, and no hit pays souls ({@code soul_drink} is the soul perk). A machine head gets the smash, the pull and
 * the sapping; the dash and the slashes need a wielder.
 *
 * <p>Taken (design; Goety-3, {@code com/Polarice3/**}, MIT, Copyright (c) 2023 Polarice3): the Blade of Ender's hop and sprinting charge
 * with their rests (20 and 100 t) and void marking, the full-swing void slash and flying scythe slash, the sapping, the hammer's smash of
 * what stands beside the struck creature (1.75 blocks) and the Bonehead Hammer's pull (3.5 blocks); entity and effect ids, the slashes'
 * saved keys and {@code ScytheSlash#setDamage}. Rejected: its code and assets, flat damage figures, souls per hit, soul repair,
 * persist-at-one-durability, the iron-block anvil click and everything under {@code com/Vivideru}.
 */
public final class GoetyPerks {

    private static final ResourceLocation VOID_SLASH = ResourceLocation.parse("goety:void_slash"), SCYTHE = ResourceLocation.parse("goety:scythe"),
            VOID_TOUCHED = ResourceLocation.parse("goety:void_touched"), SAPPED = ResourceLocation.parse("goety:sapped");

    /** Stamina a slash costs, ticks before the same wielder may throw another. Invented. */
    private static final float SLASH_STAMINA = 14f;
    private static final int SLASH_REST_TICKS = 20;

    private GoetyPerks() {
    }

    private static void afflict(LivingEntity target, ResourceLocation effect, int ticks) {
        BuiltInRegistries.MOB_EFFECT.getHolder(effect).ifPresent(e -> {
            if (!target.hasEffect(e))
                target.addEffect(new MobEffectInstance(e, ticks, 0));
        });
    }

    /** A slash waiting for the swing to reach its strike. */
    private record Due(long at) {
    }

    /** A full swing throws one of Goety's slashes at the moment the blow would land, if the stamina is there. */
    private abstract static class Slasher implements ModularTrait {
        private final WielderState<Due> due = new WielderState<>();
        private final WielderState<Long> rest = new WielderState<>();

        @Override
        public void onSwing(ServerPlayer player, ItemStack weapon, int strikeTicks, Params params) {
            Feedback.LOGGER.debug("goety: full swing, slash due in {} t", strikeTicks);
            if (ModList.get().isLoaded("goety") && !PerkEffects.cooling(rest, player))
                due.put(player.getUUID(), new Due(player.level().getGameTime() + strikeTicks));
        }

        @Override
        public void onHeldTick(Player player, ItemStack weapon, Params params) {
            Due d = due.get(player.getUUID());
            if (d == null || player.level().getGameTime() < d.at())
                return;
            due.remove(player.getUUID());
            if (!(player instanceof ServerPlayer server) || !Stamina.spend(server, SLASH_STAMINA))
                return;
            PerkEffects.start(rest, player, SLASH_REST_TICKS);
            launch(server);
        }

        abstract void launch(ServerPlayer player);

        static void send(ServerPlayer player, ResourceLocation id, double speed, java.util.function.Consumer<CompoundTag> keys,
                java.util.function.Consumer<Entity> after) {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            Entity slash = type == null ? null : type.create(player.level());
            if (!(slash instanceof Projectile projectile))
                return;
            Vec3 look = player.getLookAngle();
            projectile.setOwner(player);
            projectile.moveTo(player.getX() + look.x, player.getEyeY() - 0.4, player.getZ() + look.z, player.getYRot(), player.getXRot());
            projectile.setDeltaMovement(look.scale(speed));
            CompoundTag tag = projectile.saveWithoutId(new CompoundTag());
            keys.accept(tag);
            projectile.load(tag);
            after.accept(projectile);
            player.level().addFreshEntity(projectile);
            Feedback.LOGGER.debug("goety: threw {}", id);
        }
    }

    /** The Blade of Ender: use hops back, or charges while sprinting; a full swing throws a void slash; blows mark. */
    public static final class Ender extends Slasher {
        private static final int HOP_REST_TICKS = 20, CHARGE_REST_TICKS = 100, CHARGE_TICKS = 9, MARK_TICKS = 100;
        private static final double HOP = 1.1, CHARGE = 2.2;

        private record Charge(long until, Set<UUID> struck) {
        }

        private static final WielderState<Charge> CHARGING = new WielderState<>();

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack weapon, Params params) {
            if (!ModList.get().isLoaded("goety") || player.getCooldowns().isOnCooldown(weapon.getItem()))
                return InteractionResultHolder.pass(weapon);
            if (!level.isClientSide) {
                boolean charge = player.isSprinting();
                Vec3 along = Vec3.directionFromRotation(0f, player.getYRot()).scale(charge ? CHARGE : -HOP);
                player.setDeltaMovement(along.x, charge ? 0.15 : 0.4, along.z);
                player.hurtMarked = true;
                if (charge)
                    CHARGING.put(player.getUUID(), new Charge(level.getGameTime() + CHARGE_TICKS, new HashSet<>()));
                player.getCooldowns().addCooldown(weapon.getItem(), charge ? CHARGE_REST_TICKS : HOP_REST_TICKS);
            }
            return InteractionResultHolder.success(weapon);
        }

        @Override
        public void onHeldTick(Player player, ItemStack weapon, Params params) {
            super.onHeldTick(player, weapon, params);
            Charge c = CHARGING.get(player.getUUID());
            if (c == null)
                return;
            if (player.level().getGameTime() > c.until()) {
                CHARGING.remove(player.getUUID());
                return;
            }
            for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.0),
                    e -> e != player && e.isAlive() && !Allies.of(player, e)))
                if (c.struck().add(e.getUUID())) {
                    e.hurt(player.damageSources().playerAttack(player), (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    afflict(e, VOID_TOUCHED, MARK_TICKS);
                    e.knockback(0.6, player.getX() - e.getX(), player.getZ() - e.getZ());
                }
        }

        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            // The mark doubles the next hurt, so it is laid after this one is dealt.
            if (event.getSource().getDirectEntity() == attacker && attacker.level() instanceof ServerLevel level)
                level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(),
                        () -> afflict(event.getEntity(), VOID_TOUCHED, MARK_TICKS)));
        }

        @Override
        void launch(ServerPlayer player) {
            float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            send(player, VOID_SLASH, 0.5, tag -> {
                tag.putFloat("Damage", damage);
                tag.putInt("Lifespan", 10);
                tag.putInt("VoidLevel", 1);
                tag.putFloat("Radius", 0.5f);
                tag.putFloat("MaxRadius", 3f);
            }, e -> {});
        }
    }

    /** The Death Scythe: a full swing sends a slash flying; blows sap, in a hand or a machine head. */
    public static final class DeathSlash extends Slasher {
        private static final int SAP_TICKS = 100;
        private static MethodHandle setDamage;

        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            afflict(event.getEntity(), SAPPED, SAP_TICKS);
        }

        @Override
        public void onMachineHit(ServerLevel level, LivingEntity target, Params params) {
            afflict(target, SAPPED, SAP_TICKS);
        }

        @Override
        void launch(ServerPlayer player) {
            float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            send(player, SCYTHE, 0.1, tag -> tag.putInt("TotalLife", 60), e -> {
                try {
                    if (setDamage == null)
                        setDamage = MethodHandles.publicLookup().findVirtual(e.getClass(), "setDamage", MethodType.methodType(void.class, float.class));
                    setDamage.invoke(e, damage);
                } catch (Throwable t) {
                    Feedback.LOGGER.warn("goety: the scythe slash keeps its own damage ({})", t.toString());
                }
            });
        }
    }

    /** A full blow smashes what stands beside the struck creature, or with {@code pull} drags it in; a machine head's does the same. */
    public static final class Quake implements ModularTrait {
        private static final double SMASH_BLOCKS = 1.75, PULL_BLOCKS = 3.5;
        private static final float SMASH_SHARE = 0.7f, MACHINE_DAMAGE = 4f;
        /** Set while the smash is dealing its own blows, which come back through {@link #onAttack}. */
        private static boolean smashing;
        private final boolean pull;

        public Quake(boolean pull) {
            this.pull = pull;
        }

        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            if (!(attacker instanceof Player player) || smashing || event.getSource().getDirectEntity() != attacker
                    || !(player.level() instanceof ServerLevel level))
                return;
            strike(level, event.getEntity(), player, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * SMASH_SHARE);
        }

        @Override
        public void onMachineStrike(ServerLevel level, BlockPos at, LivingEntity target, Params params) {
            if (!smashing)
                strike(level, target, null, MACHINE_DAMAGE);
        }

        private void strike(ServerLevel level, LivingEntity target, Player player, float damage) {
            AABB near = target.getBoundingBox().inflate(pull ? PULL_BLOCKS : SMASH_BLOCKS, pull ? 1.0 : 0.25, pull ? PULL_BLOCKS : SMASH_BLOCKS);
            smashing = true;
            try {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, near,
                        e -> e != target && e != player && e.isAlive() && (player == null || !Allies.of(player, e)))) {
                    if (pull)
                        // Knockback pushes away from the given offset, so the offset points from the target to the creature.
                        e.knockback(0.9, e.getX() - target.getX(), e.getZ() - target.getZ());
                    else {
                        e.hurt(player == null ? level.damageSources().generic() : level.damageSources().playerAttack(player), damage);
                        e.knockback(0.4, target.getX() - e.getX(), target.getZ() - e.getZ());
                    }
                    e.hurtMarked = true;
                }
            } finally {
                smashing = false;
            }
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.getX(), target.getY() + 0.1, target.getZ(), 8, 0.8, 0.0, 0.8, 0.01);
        }
    }
}
