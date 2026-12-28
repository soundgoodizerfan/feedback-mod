// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.twilight;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.trait.PerkEffects;
import io.github.soundgoodizerfan.feedback.process.LooseCooking;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Perks that carry the abilities of Twilight Forest's gear as properties of a part's material. None of them names one of its classes, so they
 * would work on any material; only its own metals and relics carry them.
 *
 * <p>Taken (behaviour, Twilight Forest 4.8.3345, LGPL-2.1): the knightmetal bonus of 2 against armour (an axe: against none), the minotaur
 * axe's 7 while sprinting, the glass sword's 36 and its one blow, the mazebreaker's sixteenfold speed, and what its four bows do. Rejected:
 * its code, its arrow entities and the seeker arrow's halved damage.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class TwilightPerks {

    /** Damage added a blow: knightslayer, gore, shatter. The host's own figures. */
    private static final float KNIGHTSLAYER = 2f, GORE = 7f, SHATTER = 36f;
    private static final float MAZEBREAK_SPEED = 16f;
    private static final int FROST_TICKS = 200;
    /** How far a seeking arrow looks, how sharply it turns a tick (share of the way to the target's bearing), and the widest angle it follows (cosine). */
    private static final double SEEK_BLOCKS = 8, SEEK_TURN = 0.25, SEEK_COS = 0.5;

    private static final TagKey<Block> MAZE_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.parse("twilightforest:mazebreaker_accelerated_mining"));
    private static final Set<AbstractArrow> SEEKERS = Collections.newSetFromMap(new WeakHashMap<>());

    private TwilightPerks() {
    }

    /** Knightslayer: harder on a target in armour, by how much of it is worn; an axe instead on one with none. */
    public static final class Knightslayer implements ModularTrait {
        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            LivingEntity target = event.getEntity();
            boolean axe = weapon.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_STRIP), armoured = target.getArmorValue() > 0;
            if (axe == armoured)
                return;
            float worn = target.getArmorCoverPercentage();
            event.setAmount(event.getAmount() + KNIGHTSLAYER * (armoured && worn > 0f ? worn : 1f));
        }
    }

    /** Gore: a blow landed at a sprint. */
    public static final class Gore implements ModularTrait {
        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            if (attacker.isSprinting())
                event.setAmount(event.getAmount() + GORE);
        }
    }

    /** Shatter: one great blow, and the blade is spent. */
    public static final class Shatter implements ModularTrait {
        @Override
        public void onAttack(LivingIncomingDamageEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
            if (!(attacker.level() instanceof ServerLevel level) || attacker instanceof Player p && p.getAbilities().instabuild)
                return;
            event.setAmount(event.getAmount() + SHATTER);
            weapon.hurtAndBreak(weapon.getMaxDamage(), attacker, EquipmentSlot.MAINHAND);
            PerkEffects.sound(level, attacker, SoundEvents.GLASS_BREAK, 0.8f);
        }
    }

    /** Frost shot: an arrow freezes what it hits. */
    public static final class FrostShot implements ModularTrait {
        @Override
        public void onArrowHit(LivingIncomingDamageEvent event, AbstractArrow arrow, ItemStack weapon, Params params) {
            LivingEntity target = event.getEntity();
            if (target.canFreeze())
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + FROST_TICKS));
        }
    }

    /** Swap shot: the archer and what the arrow hits trade places. */
    public static final class SwapShot implements ModularTrait {
        @Override
        public void onArrowHit(LivingIncomingDamageEvent event, AbstractArrow arrow, ItemStack weapon, Params params) {
            LivingEntity target = event.getEntity();
            if (!(arrow.getOwner() instanceof LivingEntity archer) || archer == target || archer.level() != target.level() || !(archer.level() instanceof ServerLevel level))
                return;
            Vec3 from = archer.position(), to = target.position();
            archer.stopRiding();
            target.stopRiding();
            archer.teleportTo(to.x, to.y, to.z);
            target.teleportTo(from.x, from.y, from.z);
            archer.resetFallDistance();
            PerkEffects.sound(level, archer, SoundEvents.CHORUS_FRUIT_TELEPORT, 1f);
        }
    }

    /** Volley: the bow looses three arrows ({@code RangedDispatch.split}), and each of them counts. */
    public static final class Volley implements ModularTrait {
        @Override
        public void onArrowHit(LivingIncomingDamageEvent event, AbstractArrow arrow, ItemStack weapon, Params params) {
            event.getEntity().invulnerableTime = 0;
        }
    }

    /** Seeking: an arrow in flight bends toward a creature ahead of it, a hostile one first. */
    public static final class Seeking implements ModularTrait {
        @Override
        public void onArrow(AbstractArrow arrow, ItemStack weapon, Params params) {
            if (!arrow.level().isClientSide)
                SEEKERS.add(arrow);
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow) || arrow.level().isClientSide || !SEEKERS.contains(arrow))
            return;
        Vec3 flight = arrow.getDeltaMovement();
        double speed = flight.length();
        if (speed < 0.3 || arrow.tickCount > 200) {
            SEEKERS.remove(arrow);
            return;
        }
        Vec3 ahead = flight.scale(1 / speed);
        LivingEntity best = null;
        double bestScore = SEEK_COS;
        for (LivingEntity c : arrow.level().getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(SEEK_BLOCKS))) {
            if (c == arrow.getOwner() || !c.isAlive() || c instanceof OwnableEntity pet && pet.getOwner() == arrow.getOwner() && pet.getOwner() != null)
                continue;
            double cos = c.getBoundingBox().getCenter().subtract(arrow.position()).normalize().dot(ahead);
            double score = cos + (c instanceof Monster ? 1 : 0);
            if (cos > SEEK_COS && score > bestScore && c.hasLineOfSight(arrow)) {
                best = c;
                bestScore = score;
            }
        }
        if (best == null)
            return;
        Vec3 to = best.getBoundingBox().getCenter().subtract(arrow.position()).normalize();
        arrow.setDeltaMovement(ahead.lerp(to, SEEK_TURN).normalize().scale(speed));
        arrow.hasImpulse = true;
        ((ServerLevel) arrow.level()).sendParticles(ParticleTypes.WITCH, arrow.getX(), arrow.getY(), arrow.getZ(), 1, 0, 0, 0, 0);
    }

    /** Mazebreak: Twilight Forest's mazestone and castle brick come away sixteen times as fast. */
    @SubscribeEvent
    public static void onDigSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(MAZE_BLOCKS) && ModularTraits.has(event.getEntity().getMainHandItem(), "mazebreak"))
            event.setNewSpeed(event.getNewSpeed() * MAZEBREAK_SPEED);
    }

    /** Searing: what is dug comes out at the tool's heat, and is changed only if the thermal rows change it there. */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (event.getDrops().isEmpty() || !(event.getBreaker() instanceof Player) || !ModularTraits.has(event.getTool(), "searing"))
            return;
        for (ItemEntity drop : event.getDrops())
            drop.setItem(LooseCooking.instant(event.getLevel(), drop.getItem(), ForeignHeatTuning.FIERY_TOOL_TU));
    }

    /** The registered traits by perk id; the ones with no hook of their own are asked for by name. */
    public static Map<String, ModularTrait> all() {
        ModularTrait asked = new ModularTrait() { };
        return Map.ofEntries(Map.entry("knightslayer", new Knightslayer()), Map.entry("gore", new Gore()), Map.entry("shatter", new Shatter()),
                Map.entry("frost_shot", new FrostShot()), Map.entry("swap_shot", new SwapShot()), Map.entry("volley", new Volley()),
                Map.entry("seeking", new Seeking()), Map.entry("mazebreak", asked), Map.entry("searing", asked), Map.entry("giant_dig", asked),
                Map.entry("gravebound", asked), Map.entry("snow_tread", asked), Map.entry("long_reach", asked));
    }
}
