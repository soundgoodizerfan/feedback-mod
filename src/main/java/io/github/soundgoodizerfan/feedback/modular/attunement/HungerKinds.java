// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The runtime kinds of Hunger and Famine. A hungry part eats and its owner has the good of it: {@code feed} from what it strikes,
 * {@code feed_attacker} from whoever strikes it ({@link #bite}), {@code hunger_wielder} on a grip from the holder, for a harder blow, and
 * {@code hungry_wielder} on a lining makes the wearer hungry sooner. Famine shuts a body down: {@code famish} and {@code famish_attacker} stop
 * the target or the striker healing at all for a while ({@link #famish}), and {@code famish_wielder} makes whoever holds or wears it burn far
 * less food and not heal by eating ({@link #famished}, read by {@code FoodDataMixin}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class HungerKinds {

    /** Food and saturation a bite takes from a player per level, the ticks it weakens a mob, and the saturation it gives. [OPEN] until played. */
    private static final int BITE_FOOD_PER_LEVEL = 1, BITE_WEAKNESS_TICKS_PER_LEVEL = 60;
    private static final float BITE_SATURATION_PER_LEVEL = 0.5f;
    /** Food points and saturation modifier a kill restores per level. [OPEN] until played. */
    private static final int FEED_FOOD_PER_LEVEL = 2;
    private static final float FEED_SATURATION_MODIFIER = 0.5f;
    /** Exhaustion a level of hungry grip eats per blow (4.0 is one food point), and the damage it gives for it. [OPEN] until played. */
    private static final float GRIP_EXHAUSTION = 1f, GRIP_DAMAGE = 1f;
    /** Ticks a level of famine stops a body healing. [OPEN] until played. */
    private static final int FAMISH_TICKS_PER_LEVEL = 100;

    /** Share of exhaustion a level of famine turns away, the least left, and what a level of hunger adds; ticks between re-reading the gear. [OPEN] until played. */
    private static final float SPARE_PER_LEVEL = 0.2f, SPARE_LEAST = 0.2f, HUNGRY_PER_LEVEL = 0.5f;
    private static final int RECHECK = 20;
    private static final String FAMISHED = "feedback_famished", HUNGRY = "feedback_hungry", LAST_EXHAUSTION = "feedback_reserve_last",
            FAMISHED_UNTIL = "feedback_famished_until";

    /** Blocks around a working machine whose crew it reaches, and the saturation a level feeds them a read (never past a full belly). [OPEN] until played */
    private static final double AURA_REACH = 4.0;
    private static final float AURA_FEED_SATURATION = 0.5f;

    /** What a working machine's head does to who is within reach, each aura read: {@code feed} fills the crew, {@code famish} stops the crew and hostile mobs healing. */
    static void aura(ServerLevel level, BlockPos pos, Map<String, Integer> kinds) {
        int feed = kinds.getOrDefault("feed", 0), famish = kinds.getOrDefault("famish", 0);
        if (feed + famish == 0)
            return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(AURA_REACH), x -> x instanceof Player && !x.isSpectator() || x instanceof Enemy)) {
            if (feed > 0 && e instanceof Player p)
                fill(p, AURA_FEED_SATURATION * feed);
            if (famish > 0)
                famish(e, famish);
        }
    }

    private HungerKinds() {
    }

    private static void fill(Player p, float saturation) {
        var food = p.getFoodData();
        food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel() + saturation));
    }

    /** Eats from {@code body} (a player's food; a mob is weakened) and feeds {@code eater}. */
    private static void bite(LivingEntity body, LivingEntity eater, int level) {
        if (body instanceof Player victim) {
            var food = victim.getFoodData();
            food.setFoodLevel(Math.max(0, food.getFoodLevel() - BITE_FOOD_PER_LEVEL * level));
            food.setSaturation(Math.max(0f, Math.min(food.getFoodLevel(), food.getSaturationLevel() - BITE_FOOD_PER_LEVEL * level)));
        } else {
            body.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, BITE_WEAKNESS_TICKS_PER_LEVEL * level));
        }
        if (eater instanceof Player p)
            fill(p, BITE_SATURATION_PER_LEVEL * level);
    }

    /** {@code body} heals by nothing for a while. */
    private static void famish(LivingEntity body, int level) {
        body.getPersistentData().putLong(FAMISHED_UNTIL, body.level().getGameTime() + (long) FAMISH_TICKS_PER_LEVEL * level);
    }

    public static void register() {
        AttunementKinds.onStrike("feed", (event, a) -> {
            if (event.getSource().getEntity() instanceof LivingEntity wielder)
                bite(event.getEntity(), wielder, a.level());
        });
        AttunementKinds.onAnswer("feed_attacker", (attacker, wearer, a) -> bite(attacker, wearer, a.level()));
        AttunementKinds.onStrike("famish", (event, a) -> famish(event.getEntity(), a.level()));
        AttunementKinds.onStruck("famish_attacker", (attacker, a) -> famish(attacker, a.level()));
        AttunementKinds.onStrike("hunger_wielder", (event, a) -> {
            if (!(event.getSource().getEntity() instanceof Player wielder) || wielder.getFoodData().getFoodLevel() <= 0)
                return;
            wielder.causeFoodExhaustion(GRIP_EXHAUSTION * a.level());
            event.setAmount(event.getAmount() + GRIP_DAMAGE * a.level());
        });
    }

    /** Whether something {@code p} holds or wears keeps their body from healing by food. */
    public static boolean famished(Player p) {
        return p.getPersistentData().getInt(FAMISHED) > 0;
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        LivingEntity body = event.getEntity();
        if (!body.level().isClientSide && body.getPersistentData().getLong(FAMISHED_UNTIL) > body.level().getGameTime())
            event.setCanceled(true);
    }

    /**
     * Famine turns away a share of the exhaustion the holder gains from every source, and hunger adds to it. The levels are cached on the player
     * and re-read once a second, so the cost a tick is a few NBT reads.
     */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide)
            return;
        var data = p.getPersistentData();
        if (p.tickCount % RECHECK == 0) {
            data.putInt(FAMISHED, TideKinds.level(p.getMainHandItem(), "famish_wielder", p) + TideKinds.level(p.getOffhandItem(), "famish_wielder", p)
                    + TideKinds.worn(p, "famish_wielder"));
            data.putInt(HUNGRY, TideKinds.worn(p, "hungry_wielder"));
        }
        int spare = data.getInt(FAMISHED), hungry = data.getInt(HUNGRY);
        var food = p.getFoodData();
        float now = food.getExhaustionLevel(), delta = now - data.getFloat(LAST_EXHAUSTION);
        if (spare + hungry > 0 && delta > 0f) { // a fall (the bar rolling over) is never a gain
            now += delta * (Math.max(SPARE_LEAST, 1f - SPARE_PER_LEVEL * spare) * (1f + HUNGRY_PER_LEVEL * hungry) - 1f);
            food.setExhaustion(now);
        }
        data.putFloat(LAST_EXHAUSTION, now);
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player killer) || killer.level().isClientSide
                || event.getSource().getDirectEntity() != killer)
            return;
        int n = TideKinds.level(StrikeSource.weapon(killer, event.getSource()), "feed", killer);
        if (n > 0)
            killer.getFoodData().eat(FEED_FOOD_PER_LEVEL * n, FEED_SATURATION_MODIFIER);
    }
}
