// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.feel.CombatCues;
import io.github.soundgoodizerfan.feedback.combat.skill.Rearms;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillTree.Rearm;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.StrikeSource;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The state-reading melee techniques (skill spec 4.3). Each reads where or how a blow landed, never what
 * weapon it was, and each is keyed on the weapon's own baked reach and balance:
 * <ul>
 * <li><b>Far End</b> and <b>Close Work</b> (exclusive stances): a blow landing out at the tip of the
 * wielder's reach hits harder, scaled by how head-heavy the weapon is (a head far out moves fastest); a blow
 * landing inside half reach recharges the swing faster. Neither is the right one: a long spear wants the
 * first, a dagger in a doorway the second.</li>
 * <li><b>Pry Open</b>: a blow landing on a target whose weapon was just beaten (it is staggered, or its
 * guard is up) binds that hand. A raised shield is disabled instead. Softer or more worn steel binds longer.
 * Spent until the wielder completes a parry, so it is the follow-up to an opening, not a free move.</li>
 * </ul>
 * Main-hand blows only: an off-hand strike reaches by its own weapon's figures.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class MeleeStances {

    private MeleeStances() {
    }

    /** Run by {@code DamageResolver}, in its phase. */
    public static void onIncoming(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK) || DamageResolver.bullet()
                || StrikeSource.hand(source) != InteractionHand.MAIN_HAND)
            return;
        LivingEntity target = event.getEntity();
        double reach = player.entityInteractionRange();
        double dist = Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
        ItemStack weapon = player.getMainHandItem();
        var figures = ModularStacks.figures(weapon);

        if (dist >= reach * MeleeTuning.FAR_FRACTION && Skills.unlocked(player, SkillKey.FAR_END)) {
            float balance = figures == null ? 0.5f : Mth.clamp(figures.get(Fig.BALANCE), 0f, 1f);
            event.setAmount(event.getAmount() * (1 + MeleeTuning.FAR_BONUS * (0.5f + balance)));
        } else if (dist <= reach * MeleeTuning.CLOSE_FRACTION && Skills.unlocked(player, SkillKey.CLOSE_WORK)) {
            // Vanilla resets the swing clock after the blow is dealt, so the shave goes in once that is done.
            player.getServer().execute(() -> player.attackStrengthTicker += MeleeTuning.CLOSE_SHAVE);
        }

        if (Skills.unlocked(player, SkillKey.PRY_OPEN) && Rearms.ready(player, "pry_open")
                && (target.isBlocking() || CombatState.of(target).phase() == CombatPhase.STAGGER)) {
            float soft = figures(target) == null ? 1f
                    : Mth.clamp(ModularTuning.IRON_CLASS_HARDNESS / Math.max(0.1f, figures(target).get(Fig.HARDNESS)), 0.5f, 2f);
            float worn = 1 + ModularStacks.worn(target.getMainHandItem());
            int ticks = Math.round(MeleeTuning.PRY_TICKS * soft * worn);
            if (pry(target, ticks)) {
                Rearms.spend(player, "pry_open");
                // The opened hand takes a bottle broken across it.
                io.github.soundgoodizerfan.feedback.combat.cast.Vials.dose(player, target,
                        io.github.soundgoodizerfan.feedback.combat.cast.Vials.draw(player, io.github.soundgoodizerfan.feedback.potion.PotionTuning.SPRAY_DOSE_MB));
                io.github.soundgoodizerfan.feedback.combat.cast.Disorder.note(player, target, io.github.soundgoodizerfan.feedback.combat.cast.Disorder.Kind.STRIPPED);
            }
        }
    }

    /** What was held, and what kind of weapon it reads as: its family and the way it would rather strike. */
    private record Held(ItemStack stack, String family) {
    }

    private static final io.github.soundgoodizerfan.feedback.core.Transient<Held> HELD = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /**
     * Draw Switch: swapping to a weapon of a different baked family or way of striking gives the swing back at once, where vanilla
     * would restart the recharge. Spent on the clock, so it is once in a while, not a way to double the swing rate.
     */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p))
            return;
        ItemStack now = p.getMainHandItem();
        Held prev = HELD.get(p.getUUID());
        if (prev != null && !ItemStack.matches(prev.stack(), now)) {
            String fam = kind(now);
            if (fam != null && prev.family() != null && !fam.equals(prev.family()) && Skills.unlocked(p, SkillKey.DRAW_SWITCH)
                    && Rearms.ready(p, "draw_switch")) {
                p.attackStrengthTicker = (int) Math.ceil(p.getCurrentItemAttackStrengthDelay());
                Rearms.spend(p, "draw_switch");
            }
        }
        if (prev == null || !ItemStack.matches(prev.stack(), now))
            HELD.put(p.getUUID(), new Held(now.copy(), kind(now)));
    }

    private static String kind(ItemStack stack) {
        var family = io.github.soundgoodizerfan.feedback.combat.skill.SkillEarning.family(stack);
        if (family == null)
            return null;
        // the skill tables are keyed by the old two-way split: a line delivery is a STAB, anything else a SWING
        var preferred = Strike.preferred(stack);
        return family + (preferred != null && preferred.style().delivery() == StrikeStyle.Delivery.LINE ? "STAB" : "SWING");
    }

    private static io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures figures(LivingEntity who) {
        return ModularStacks.figures(who.getMainHandItem());
    }

    /**
     * Binds {@code target}'s weapon hand for {@code ticks}: a raised shield is disabled, a player's held
     * weapon goes on cooldown, and anything else is held in its stagger as long (a mob has no cooldown to put on).
     * @return whether anything was bound
     */
    private static boolean pry(LivingEntity target, int ticks) {
        if (target.isBlocking()) {
            if (target instanceof Player p)
                p.getCooldowns().addCooldown(p.getUseItem().getItem(), ticks);
            target.stopUsingItem();
            target.level().broadcastEntityEvent(target, (byte) 30);
            return true;
        }
        if (target instanceof Player p && !p.getMainHandItem().isEmpty())
            p.getCooldowns().addCooldown(p.getMainHandItem().getItem(), ticks);
        else
            CombatTicker.stagger(target, ticks, io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.STAGGER_SLOW);
        return true;
    }
}
