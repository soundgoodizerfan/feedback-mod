// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * The short states a jewel cast leaves on a creature: a guard against one kind of damage, a goad, a calm, a first hit cut, no knockback, a held-off
 * fluid, and a count of the next breaks that drop more or whole. Server side, not persisted (a state is seconds long); each is a level, an expiry
 * tick and a count, read by the one event hook that applies it. A state on a creature of the caster's own kind is never harmful, one on another
 * player is only put there by a cast that obeyed {@code canHarmPlayer} (JewelEffects).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class JewelStates {

    private JewelStates() {
    }

    /** The kinds. A guard is {@code guard_<tag>}; {@code adapt_<type>} is a guard against one damage type. */
    static final String GOAD = "goad", FURY = "fury", CALM = "calm", ALOOF = "aloof", ROD = "rod", ECHO = "echo", MARK = "mark", LAG = "lag",  STAND = "stand", ROLL = "roll", SOFT = "soft", HOLDFAST = "holdfast", HOLD = "hold", YIELD = "yield", INTACT = "intact";

    record State(long until, int level, int count) {
    }

    private static final Map<LivingEntity, Map<String, State>> STATES = new WeakHashMap<>();
    private static final Map<LivingEntity, ResourceKey<DamageType>> LAST = new WeakHashMap<>();

    static void put(LivingEntity e, String kind, int level, int ticks, int count) {
        STATES.computeIfAbsent(e, k -> new HashMap<>()).put(kind, new State(e.level().getGameTime() + ticks, level, count));
    }

    static State get(LivingEntity e, String kind) {
        Map<String, State> mine = STATES.get(e);
        State s = mine == null ? null : mine.get(kind);
        if (s != null && (s.until() < e.level().getGameTime() || s.count() == 0)) {
            mine.remove(kind);
            return null;
        }
        return s;
    }

    /** One of a counted state used up. */
    private static void use(LivingEntity e, String kind, State s) {
        if (s.count() > 0)
            STATES.get(e).put(kind, new State(s.until(), s.level(), s.count() - 1));
    }

    private static final Map<ItemStack, Map<String, Long>> MARKS = new WeakHashMap<>();
    private static long clock;

    /** Marks {@code stack} with {@code kind} for {@code ticks} (the stack object itself, so it holds while the piece stays where it is). */
    static void mark(ItemStack stack, String kind, int ticks) {
        MARKS.computeIfAbsent(stack, k -> new HashMap<>()).put(kind, clock + ticks);
    }

    static boolean marked(ItemStack stack, String kind) {
        Map<String, Long> m = MARKS.get(stack);
        Long until = m == null ? null : m.get(kind);
        return until != null && until >= clock;
    }

    private static final Map<LivingEntity, Float> LAST_AMOUNT = new WeakHashMap<>();
    private static final Map<LivingEntity, Map<LivingEntity, Long>> HIT_BY = new WeakHashMap<>();

    /** The size of the last blow {@code e} took, 0 if none. */
    static float lastAmount(LivingEntity e) {
        return LAST_AMOUNT.getOrDefault(e, 0f);
    }

    /** What struck {@code e} within {@code ticks}. */
    static java.util.List<LivingEntity> struckBy(LivingEntity e, int ticks) {
        Map<LivingEntity, Long> m = HIT_BY.get(e);
        java.util.List<LivingEntity> out = new java.util.ArrayList<>();
        if (m != null)
            m.forEach((by, at) -> {
                if (e.level().getGameTime() - at <= ticks && by.isAlive())
                    out.add(by);
            });
        return out;
    }

    /** The last blow each striker landed: how hard, on whom, and when. */
    record Blow(float amount, LivingEntity target, long at) {
    }

    private static final Map<LivingEntity, Blow> LAST_BLOW = new WeakHashMap<>();
    private static final Map<ServerPlayer, java.util.ArrayDeque<net.minecraft.world.phys.Vec3>> TRAIL = new WeakHashMap<>();
    private static boolean lagging;

    static Blow lastBlow(LivingEntity by) {
        return LAST_BLOW.get(by);
    }

    /** Where {@code p} stood about five seconds ago, or null. */
    static net.minecraft.world.phys.Vec3 trailEnd(ServerPlayer p) {
        java.util.ArrayDeque<net.minecraft.world.phys.Vec3> t = TRAIL.get(p);
        return t == null || t.size() < 4 ? null : t.peekFirst();
    }

    private record Delayed(LivingEntity who, net.minecraft.world.damagesource.DamageSource source, float amount, long at) {
    }

    private static final java.util.List<Delayed> LATER = new java.util.ArrayList<>();

    static ResourceKey<DamageType> last(LivingEntity e) {
        return LAST.get(e);
    }

    /** The share a guard of {@code level} takes off: the written ward's rate, to the written ward's cap. */
    static float guardCut(int level, float size) {
        return Math.min(ModularTuning.WRITTEN_WARD_MOST, ModularTuning.WRITTEN_WARD_PER_LEVEL * level * (1f + size));
    }

    static void guard(LivingEntity e, TagKey<DamageType> tag, int level, float size, int ticks) {
        put(e, "guard_" + tag.location(), Math.round(guardCut(level, size) * 100f), ticks, -1);
    }

    static void guardType(LivingEntity e, ResourceKey<DamageType> type, int level, float size, int ticks) {
        put(e, "adapt_" + type.location(), Math.round(guardCut(level, size) * 100f), ticks, -1);
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide)
            return;
        float amount = event.getAmount();
        Map<String, State> mine = STATES.get(who);
        if (mine != null)
            for (String kind : java.util.List.copyOf(mine.keySet())) {
                State s = get(who, kind);
                if (s == null)
                    continue;
                if (kind.startsWith("guard_") && event.getSource().is(TagKey.create(Registries.DAMAGE_TYPE, net.minecraft.resources.ResourceLocation.parse(kind.substring(6)))))
                    amount *= 1f - s.level() / 100f;
                else if (kind.startsWith("adapt_") && event.getSource().typeHolder().unwrapKey().map(k -> k.location().toString().equals(kind.substring(6))).orElse(false))
                    amount *= 1f - s.level() / 100f;
                else if (kind.equals(GOAD))
                    amount *= 1f + 0.1f * s.level();
                else if (kind.equals(ALOOF)) {
                    amount *= 1f - Math.min(0.9f, 0.25f * s.level());
                    use(who, kind, s);
                }
            }
        if (get(who, ROLL) != null)
            amount *= 0.4f;
        State mark = get(who, MARK);
        if (mark != null) {
            amount *= 1f + 0.3f * mark.level();
            use(who, MARK, mark);
        }
        // the one who strikes: a fury hits harder, a calm softer
        if (event.getSource().getEntity() instanceof LivingEntity by && !by.level().isClientSide) {
            State fury = get(by, FURY), calm = get(by, CALM);
            if (fury != null)
                amount *= 1f + 0.15f * fury.level();
            State echo = get(by, ECHO);
            if (echo != null) {
                amount *= 2f;
                use(by, ECHO, echo);
            }
            LAST_BLOW.put(by, new Blow(amount, who, who.level().getGameTime()));
            if (calm != null)
                amount *= Math.max(0.1f, 1f - 0.15f * calm.level());
        }
        event.getSource().typeHolder().unwrapKey().ifPresent(k -> LAST.put(who, k));
        if (get(who, ROD) != null && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT)) {
            io.github.soundgoodizerfan.feedback.modular.attunement.ChargeKinds.give(who, 8f);
            event.setCanceled(true);
            return;
        }
        State lag = lagging ? null : get(who, LAG);
        if (lag != null) {
            LATER.add(new Delayed(who, event.getSource(), amount, who.level().getGameTime() + 20L * (1 + lag.level())));
            event.setCanceled(true);
            return;
        }
        LAST_AMOUNT.put(who, amount);
        if (event.getSource().getEntity() instanceof LivingEntity by)
            HIT_BY.computeIfAbsent(who, k -> new WeakHashMap<>()).put(by, who.level().getGameTime());
        event.setAmount(amount);
    }

    /** A creature that has forgotten a player does not take it as a target. */
    @SubscribeEvent
    public static void onTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next != null && !event.getEntity().level().isClientSide && get(event.getEntity(), "forget_" + next.getUUID()) != null)
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity().level().isClientSide)
            return;
        if (get(event.getEntity(), STAND) != null)
            event.setCanceled(true);
        else if (get(event.getEntity(), ROLL) != null)
            event.setStrength(event.getStrength() * 2.5f);
    }

    /** The next breaks of a digger who holds a yield or an intact state: more drops, or the block itself. */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer p))
            return;
        State whole = get(p, INTACT), more = get(p, YIELD);
        if (whole != null) {
            BlockState state = event.getState();
            ItemStack item = new ItemStack(state.getBlock().asItem());
            if (!item.isEmpty()) {
                event.getDrops().clear();
                event.getDrops().add(new ItemEntity(event.getLevel(), event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, item));
                use(p, INTACT, whole);
            }
        } else if (more != null) {
            for (ItemEntity drop : java.util.List.copyOf(event.getDrops())) {
                ItemStack extra = drop.getItem().copy();
                extra.setCount(Math.max(1, Math.round(extra.getCount() * 0.5f * more.level())));
                event.getDrops().add(new ItemEntity(event.getLevel(), drop.getX(), drop.getY(), drop.getZ(), extra));
            }
            use(p, YIELD, more);
        }
    }

    @SubscribeEvent
    public static void onFall(net.neoforged.neoforge.event.entity.living.LivingFallEvent event) {
        State soft = event.getEntity().level().isClientSide ? null : get(event.getEntity(), SOFT);
        if (soft != null)
            event.setDamageMultiplier(Math.max(0f, 1f - 0.25f * soft.level()) * event.getDamageMultiplier());
    }

    /** A held fast hand cannot throw what it holds. */
    @SubscribeEvent
    public static void onToss(net.neoforged.neoforge.event.entity.item.ItemTossEvent event) {
        if (!event.getPlayer().level().isClientSide && get(event.getPlayer(), HOLDFAST) != null)
            event.setCanceled(true);
    }

    /** Held-off fluids, and the clock that drops spent states. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        clock = p.level().getGameTime();
        if (p.tickCount % 20 == 0) {
            java.util.ArrayDeque<net.minecraft.world.phys.Vec3> trail = TRAIL.computeIfAbsent(p, k -> new java.util.ArrayDeque<>());
            trail.addLast(p.position());
            if (trail.size() > 5)
                trail.removeFirst();
        }
        for (java.util.Iterator<Delayed> it = LATER.iterator(); it.hasNext(); ) {
            Delayed d = it.next();
            if (d.who().isRemoved() || !d.who().isAlive())
                it.remove();
            else if (d.at() <= clock) {
                it.remove();
                lagging = true;
                try {
                    d.who().hurt(d.source(), d.amount());
                } finally {
                    lagging = false;
                }
            }
        }
        if (p.tickCount % 4 != 0)
            return;
        State hold = get(p, HOLD);
        if (hold != null) {
            ServerLevel level = p.serverLevel();
            BlockPos c = p.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 2, 1))) {
                FluidState fluid = level.getFluidState(pos);
                if (!fluid.isEmpty() && level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.LiquidBlock
                        && (hold.level() > 1 || fluid.is(net.minecraft.tags.FluidTags.WATER)))
                    level.setBlock(pos.immutable(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
        Map<String, State> mine = STATES.get(p);
        if (mine != null && p.tickCount % 100 == 0)
            for (Iterator<Map.Entry<String, State>> it = mine.entrySet().iterator(); it.hasNext(); ) {
                State s = it.next().getValue();
                if (s.until() < p.level().getGameTime() || s.count() == 0)
                    it.remove();
            }
    }

    @SubscribeEvent
    public static void onOut(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity());
        LAST.remove(event.getEntity());
    }
}
