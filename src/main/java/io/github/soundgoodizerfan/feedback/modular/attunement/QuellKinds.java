// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.parry.Parrying;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The runtime kinds of Quell and Kindle: magic dies in the part, or gathers in it. {@code quell} and {@code quell_attacker} silence the target or
 * the striker for a while; {@code quell_wielder} silences whoever holds or wears it, and magic barely hurts them. {@code kindle} and
 * {@code kindle_attacker} leave a body open to magic for a while; {@code kindle_wielder} makes the holder's own magic stronger and what they take
 * worse. Magic is casting, teleports ({@link RecallKinds}) and damage tagged {@code #feedback:magic}; a potion a player throws is not magic here.
 * {@link #silenced} is the one question every caster asks: the jewel casts, and the hooks of Iron's Spells, Ars Nouveau and Goety.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class QuellKinds {

    /** Ticks a level of quell silences, and of kindle opens, a body. [OPEN] until played */
    private static final int QUELL_TICKS = 60, KINDLE_TICKS = 100;
    /** Share of magic harm a level of held or worn quell turns away, and the least that gets through. [OPEN] until played */
    private static final float QUELL_CUT = 0.3f, QUELL_LEAST = 0.1f;
    /** Share of magic harm a level of kindle adds: on a kindled body, to what its holder takes, and to what its holder deals. [OPEN] until played */
    private static final float KINDLED = 0.2f, KINDLE_TAKES = 0.25f, KINDLE_DEALS = 0.15f;

    /** What a spell leaves in the world (fangs, vexes, a shulker's bullet, a witch's potion): it does not come for a silenced caster. */
    private static final TagKey<EntityType<?>> SPELLWORK = TagKey.create(Registries.ENTITY_TYPE, Feedback.id("spellwork"));

    private static final String UNTIL = "feedback_quelled_until", KINDLED_UNTIL = "feedback_kindled_until", KINDLED_LEVEL = "feedback_kindled_level";

    private QuellKinds() {
    }

    public static void register() {
        AttunementKinds.onStrike("quell", (event, a) -> quell(event.getEntity(), a.level()));
        AttunementKinds.onStruck("quell_attacker", (attacker, a) -> quell(attacker, a.level()));
        AttunementKinds.onStrike("kindle", (event, a) -> kindle(event.getEntity(), a.level(), KINDLE_TICKS));
        AttunementKinds.onStruck("kindle_attacker", (attacker, a) -> kindle(attacker, a.level(), KINDLE_TICKS));
    }

    /** A quelling blow or answer: silence, and the mana goes with it. */
    private static void quell(LivingEntity who, int level) {
        silence(who, QUELL_TICKS * level);
        if (who instanceof net.minecraft.server.level.ServerPlayer player)
            io.github.soundgoodizerfan.feedback.compat.JewelMana.drain(player);
    }

    /** {@code who} casts nothing and teleports nowhere for {@code ticks}. */
    public static void silence(LivingEntity who, int ticks) {
        who.getPersistentData().putLong(UNTIL, Math.max(who.getPersistentData().getLong(UNTIL), who.level().getGameTime() + ticks));
    }

    /** Magic does {@code who} more harm for {@code ticks}. */
    public static void kindle(LivingEntity who, int level, int ticks) {
        var data = who.getPersistentData();
        long now = who.level().getGameTime();
        // A weaker touch never cuts a stronger one down.
        data.putInt(KINDLED_LEVEL, data.getLong(KINDLED_UNTIL) > now ? Math.max(level, data.getInt(KINDLED_LEVEL)) : level);
        data.putLong(KINDLED_UNTIL, Math.max(data.getLong(KINDLED_UNTIL), now + ticks));
    }

    /** Whether {@code who} can cast nothing now: silenced by a blow, or holding or wearing a quelled part. */
    public static boolean silenced(LivingEntity who) {
        return who.getPersistentData().getLong(UNTIL) > who.level().getGameTime() || TideKinds.carried(who, "quell_wielder") > 0;
    }

    /** Levels the holder's own jewel casts gain. */
    public static int kindled(LivingEntity who) {
        return (TideKinds.carried(who, "kindle_wielder") + 1) / 2;
    }

    /** Magic harm. Run by {@code DamageResolver}, in its phase. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity who = event.getEntity();
        if (who.level().isClientSide || !Parrying.magic(event.getSource()))
            return;
        Entity by = event.getSource().getDirectEntity();
        boolean potion = by instanceof ThrownPotion || by instanceof net.minecraft.world.entity.AreaEffectCloud;
        float factor = 1f;
        if (!potion && event.getSource().getEntity() instanceof LivingEntity caster) {
            if (silenced(caster)) {
                event.setCanceled(true);
                return;
            }
            factor += KINDLE_DEALS * TideKinds.carried(caster, "kindle_wielder");
        }
        factor *= Math.max(QUELL_LEAST, 1f - QUELL_CUT * TideKinds.carried(who, "quell_wielder")) * (1f + KINDLE_TAKES * TideKinds.carried(who, "kindle_wielder"));
        if (who.getPersistentData().getLong(KINDLED_UNTIL) > who.level().getGameTime())
            factor *= 1f + KINDLED * who.getPersistentData().getInt(KINDLED_LEVEL);
        event.setAmount(event.getAmount() * factor);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && !event.loadedFromDisk() && event.getEntity().getType().is(SPELLWORK)
                && event.getEntity() instanceof TraceableEntity work && work.getOwner() instanceof LivingEntity caster
                && !(caster instanceof Player && work instanceof ThrownPotion) && silenced(caster))
            event.setCanceled(true);
    }
}
