// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.compat.JewelMana;
import io.github.soundgoodizerfan.feedback.modular.attunement.ReservoirKinds;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * The casts of an attuned stone. A whole ring or bangle whose stone holds an attunement (a {@code cast_<effect>[_mirror]} row on its
 * role) grants the technique {@code jewel_<effect>[_mirror]_<ring|bangle>}: the ring's aimed act, the bangle's burst. The techniques
 * are built from the attunement table, never listed in {@link Casts#ALL}; {@link Casts#find} asks here for an id with the prefix.
 * A cast costs experience (the stone's own store first, then the wearer's) and wears the curio that fired; each technique has a
 * cooldown, and the whole curios granting the same technique are its charges: only spending the last starts the cooldown.
 */
public final class JewelCasts {

    public static final String PREFIX = "jewel_";

    private JewelCasts() {
    }

    /** One technique read apart: the effect (the attunement file's name), which side of it, and which delivery. */
    record Spec(String effect, boolean mirror, boolean burst, boolean held) {
        String id() {
            return PREFIX + effect + (mirror ? "_mirror" : "") + (held ? "_held" : burst ? "_bangle" : "_ring");
        }
    }

    private static final Map<String, Casts.Cast> CACHE = new HashMap<>();

    /** Whether a cast has marked {@code stack} with {@code kind} ("nowear": takes no wear) and the mark has not run out. */
    public static boolean marked(ItemStack stack, String kind) {
        return JewelStates.marked(stack, kind);
    }

    /** Whether {@code id} names a jewel technique. */
    public static boolean is(String id) {
        return id.startsWith(PREFIX);
    }

    static Spec parse(String id) {
        if (!is(id))
            return null;
        boolean burst = id.endsWith("_bangle"), held = id.endsWith("_held");
        if (!burst && !held && !id.endsWith("_ring"))
            return null;
        String body = id.substring(PREFIX.length(), id.length() - (burst ? "_bangle".length() : held ? "_held".length() : "_ring".length()));
        boolean mirror = body.endsWith("_mirror");
        return new Spec(mirror ? body.substring(0, body.length() - "_mirror".length()) : body, mirror, burst, held);
    }

    /** The cast of jewel technique {@code id}, or null when no such effect is built. */
    public static Casts.Cast cast(String id) {
        Spec spec = parse(id);
        if (spec == null || !JewelEffects.has(spec.effect(), spec.mirror()))
            return null;
        if (spec.held())
            return CACHE.computeIfAbsent(id, k -> new Casts.Cast(k, 0, true, p -> JewelHeld.begin(p, k, spec), new Casts.Hold(0, JewelHeld::tick, JewelHeld::letGo)));
        return CACHE.computeIfAbsent(id, k -> new Casts.Cast(k, 0, p -> act(p, k)));
    }

    /** The jewel techniques a design grants: the one cast kind of its stone at the highest acting level, ties to the first written. */
    public static List<ResourceLocation> grantsOf(GearBuild design) {
        GearType type = GearData.known().types().get(design.type());
        String delivery = design.type().getPath();
        boolean held = type != null && heldSocket(type) != null;
        if (type == null || !delivery.equals("ring") && !delivery.equals("bangle") && !held)
            return List.of();
        MaterialPerks.Attunement best = null;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(design))
            if (a.kind().startsWith("cast_") && a.level() > 0 && (best == null || a.level() > best.level())
                    && parseKind(a.kind(), delivery.equals("bangle"), held) != null)
                best = a;
        return best == null ? List.of() : List.of(Feedback.id(parseKind(best.kind(), delivery.equals("bangle"), held).id()));
    }

    /**
     * The stone socket of a type whose stone is cast by holding the cast key ({@code carry.held_cast} in its type file), or null: the delivery
     * is read from that carry, never from the item's id, so any worn type with a stone socket can be a held caster.
     */
    static String heldSocket(GearType type) {
        var carried = type.carried();
        return carried.has("held_cast") ? carried.get("held_cast").getAsString() : null;
    }

    static Spec parseKind(String kind, boolean burst) {
        return parseKind(kind, burst, false);
    }

    static Spec parseKind(String kind, boolean burst, boolean held) {
        String body = kind.substring("cast_".length());
        boolean mirror = body.endsWith("_mirror");
        Spec spec = new Spec(mirror ? body.substring(0, body.length() - "_mirror".length()) : body, mirror, burst, held);
        return JewelEffects.has(spec.effect(), spec.mirror()) ? spec : null;
    }

    /** The technique ids a player's worn curios grant, for the equip screen and the radial. */
    public static List<String> owned(LivingEntity who) {
        List<String> out = new ArrayList<>();
        for (ResourceLocation g : io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.grants(who))
            if (g.getNamespace().equals(Feedback.MOD_ID) && is(g.getPath()) && !out.contains(g.getPath()))
                out.add(g.getPath());
        return out;
    }

    /** How many whole worn curios grant {@code id}: the charges of its pool (the HUD shows them as a count after the name). */
    public static int charges(LivingEntity who, String id) {
        return granting(who, id).size();
    }

    /** Whole worn curios granting {@code id}. */
    static List<ItemStack> granting(LivingEntity who, String id) {
        List<ItemStack> out = new ArrayList<>(2);
        ResourceLocation want = Feedback.id(id);
        CuriosApi.getCuriosInventory(who).ifPresent(inv -> inv
                .findCurios(s -> s.getItem() instanceof ModularCurio && !ModularStacks.broken(s)
                        && s.getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.GRANTS.get(), List.<ResourceLocation>of()).contains(want))
                .forEach(f -> out.add(f.stack())));
        return out;
    }

    private record Pool(int spent, long last, int next) {
    }

    private static final Map<UUID, Map<String, Pool>> POOLS = new HashMap<>();

    /** Whether {@code id} may fire: not cooling down. A pool left partly spent for {@link JewelTuning#POOL_REFILL_TICKS} is full again. */
    static boolean ready(ServerPlayer p, String id) {
        Map<String, Pool> mine = POOLS.get(p.getUUID());
        Pool pool = mine == null ? null : mine.get(id);
        if (pool != null && p.level().getGameTime() - pool.last() > JewelTuning.POOL_REFILL_TICKS)
            mine.remove(id);
        return Rearms.ready(p, id);
    }

    /** The cooldown {@link Rearms#wait} reads for {@code id}, 0 when it may fire. */
    public static int wait(ServerPlayer p, String id) {
        return ready(p, id) ? 0 : Rearms.wait(p, id);
    }

    /** What a cast key does: pays, fires the effect from the next curio in turn, wears it, spends a charge. True if it happened. */
    private static boolean act(ServerPlayer p, String id) {
        Spec spec = parse(id);
        return spec != null && fire(p, id, spec, granting(p, id));
    }

    /**
     * The core of a cast, from a key ({@link #act}) or a charm's trigger ({@link JewelCharms}): {@code curios} are the whole worn curios that share
     * {@code id}'s pool, taken in turn. Pays, acts, lets the worn bead strands ride along ({@link JewelRiders}), wears, and spends a charge.
     */
    /** Says on the action bar why a cast did nothing; a charm's own trigger stays quiet. */
    private static void deny(ServerPlayer p, String id, Component why) {
        if (!id.startsWith("charm_"))
            p.displayClientMessage(why.copy().withStyle(net.minecraft.ChatFormatting.RED), true);
    }

    static boolean fire(ServerPlayer p, String id, Spec spec, List<ItemStack> curios) {
        return fire(p, id, spec, curios, 0, 1f, true, true);
    }

    /**
     * {@link #fire} for a held cast ({@link JewelHeld}): {@code bonus} levels of charge on the stone's, {@code xpShare} of the cast's experience
     * (a channel's pulse), {@code wears} whether the curio takes its wear this time, {@code closes} whether it spends a charge and starts the cooldown.
     */
    static boolean fire(ServerPlayer p, String id, Spec spec, List<ItemStack> curios, int bonus, float xpShare, boolean wears, boolean closes) {
        JewelEffects.Effect effect = JewelEffects.get(spec.effect(), spec.mirror());
        if (effect == null || curios.isEmpty())
            return false;
        if (io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.silenced(p)) {
            deny(p, id, Component.translatable("gui.feedback.cast.fail.quelled"));
            return false;
        }
        if (!ready(p, id)) {
            int w = wait(p, id);
            deny(p, id, w >= 10 ? Component.translatable("gui.feedback.cast.fail.wait", ((w - 10) * 5 + 19) / 20) : Component.translatable("gui.feedback.cast.fail.wait.soon"));
            return false;
        }
        Map<String, Pool> mine = POOLS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        Pool pool = mine.getOrDefault(id, new Pool(0, 0, 0));
        ItemStack stack = curios.get(pool.next() % curios.size());
        GearBuild design = ModularStacks.build(stack);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.types().get(design.type());
        boolean charm = design != null && design.type().getPath().equals("charm");
        String kind = design == null ? "" : design.type().getPath();
        // The stone sits in the charm's body, a bangle's inlay, the socket a held-cast type names (its `held_cast` carry), else the ring's own stone socket.
        String held = type == null ? null : heldSocket(type);
        GearBuild.Fill stone = type == null ? null : design.fill(charm ? "charm_body" : kind.equals("bangle") ? "bangle_inlay" : held != null ? held : kind + "_stone");
        GearBake.View stoneView = stone == null ? null : GearBake.View.of(stone, data);
        if (stone == null || stoneView == null) {
            deny(p, id, Component.translatable("gui.feedback.cast.fail.worn"));
            return false;
        }
        int level = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack))
            if (a.kind().equals("cast_" + spec.effect() + (spec.mirror() ? "_mirror" : "")))
                level = Math.max(level, a.level());
        if (level <= 0) {
            deny(p, id, Component.translatable("gui.feedback.cast.fail.worn"));
            return false;
        }
        level += bonus + io.github.soundgoodizerfan.feedback.modular.attunement.QuellKinds.kindled(p);
        float size = stoneView.axis("stone_size");
        GearBuild.Fill bandFill = charm ? null : design.fill(kind + "_band");
        GearBake.View band = bandFill == null ? null : GearBake.View.of(bandFill, data);
        float width = band == null ? 3f : Math.max(1f, band.axis(kind.equals("ring") ? "ring_width" : "thickness"));
        float spread = Math.max(0f, Math.min(1f, (size - 2f) / 18f));
        List<JewelRiders.Rider> riders = JewelRiders.worn(p);
        int xp = Math.max(1, Math.round(effect.tier().xp * (1f + JewelTuning.XP_PER_LEVEL * (level - 1))
                * (1f - JewelTuning.XP_SIZE_SPREAD / 2f + JewelTuning.XP_SIZE_SPREAD * spread) * (1f + JewelTuning.RIDER_XP * riders.size()) * xpShare));
        int fromStone = Math.min(ReservoirKinds.stored(stack), xp);
        int rest = xp - fromStone;
        // what the stone's own store does not cover: mana of the preferred pool when the config allows and it holds enough, else the wearer's experience
        float mana = rest * JewelConfig.MANA_PER_EXPERIENCE.get();
        boolean byMana = rest > 0 && JewelConfig.USE_MANA.get() && JewelMana.spend(p, mana, false);
        long have = io.github.soundgoodizerfan.feedback.modular.research.Researching.points(p);
        if (rest > 0 && !byMana && have < rest) {
            Feedback.LOGGER.debug("jewel cast {}: needs {} experience (or {} mana), stone holds {}, wearer has {}", id, xp, mana, fromStone, have);
            deny(p, id, JewelConfig.USE_MANA.get() && JewelMana.available()
                    ? Component.translatable("gui.feedback.cast.fail.xp_or_mana", rest, Math.round(mana))
                    : Component.translatable("gui.feedback.cast.fail.xp", rest));
            return false;
        }
        JewelEffects.Ctx ctx = new JewelEffects.Ctx(p, level, spread, spec.mirror(), stack);
        net.minecraft.world.phys.Vec3 aim = spec.burst() ? null : JewelFx.aim(ctx);
        if (!(spec.burst() ? effect.burst() : effect.aimed()).run(ctx)) {
            Feedback.LOGGER.debug("jewel cast {}: nothing to act on", id);
            deny(p, id, Component.translatable("gui.feedback.cast.fail.target"));
            return false;
        }
        JewelFx.show(ctx, spec, aim);
        JewelRiders.ride(p, riders, spec.burst(), spread);
        ReservoirKinds.take(stack, fromStone);
        if (byMana)
            JewelMana.spend(p, mana, true);
        else if (rest > 0)
            p.giveExperiencePoints(-rest);
        // each overload flaw of the stone (load past its capacity) adds a point of wear per cast; three or more and a burst lands on the wearer too
        int over = io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField.of(design).part(design.fills().indexOf(stone)).overload();
        int wear = Math.max(1, Math.round(effect.tier().wear * level / Math.max(1f, width / 3f))) + over;
        if (over >= 3 && spec.burst())
            p.hurt(p.damageSources().magic(), Math.max(1f, ctx.damage() / 2f));
        if (wears)
            stack.hurtAndBreak(ModularStacks.cap(stack, wear), p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        if (!closes)
            return true;
        int spent = pool.spent() + 1;
        // the last charge spent starts the cooldown, which refills them all
        if (spent >= curios.size()) {
            Rearms.spendFor(p, id, effect.tier().cooldown);
            mine.remove(id);
        } else
            mine.put(id, new Pool(spent, p.level().getGameTime(), pool.next() + 1));
        Feedback.LOGGER.debug("jewel cast {}: level {} size {} paid {} experience ({}), wore {}, {} of {} charges spent", id, level, size, xp, byMana ? "by mana" : "by experience", wear,
                spent, curios.size());
        return true;
    }
}
