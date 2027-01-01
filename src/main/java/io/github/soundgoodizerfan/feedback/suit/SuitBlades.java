// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.Stances;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.ModularGlove;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * Mantis blades: a blade module on the exo glove ({@link SuitModules#BLADE}) slides a pair of blades out along the forearms while the
 * {@code suit_blade} cast is held. Out, and only on an empty main hand, they add a long narrow edge to every barehanded blow (damage and reach
 * by the blade's length, times its edge's factor; a long blade swings slower), cut what a sword cuts, and wear the glove by what they hit.
 * The glove carries {@link FDataComponents#BLADES_OUT} while they are out, so every nearby player draws them; it is not saved, and a glove
 * taken off loses it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class SuitBlades {

    private static final ResourceLocation REACH = Feedback.id("suit_blade_reach"), SWING = Feedback.id("suit_blade_swing");

    /** A sword's own mining rules, read off the vanilla sword (what it cuts fast, what it drops), so the blades cut exactly what a sword cuts. */
    private static Tool sword;

    private SuitBlades() {
    }

    /** Whether {@code glove}'s blades are out (and it still works). */
    public static boolean out(ItemStack glove) {
        return !glove.isEmpty() && Boolean.TRUE.equals(glove.get(FDataComponents.BLADES_OUT.get())) && !ModularStacks.broken(glove);
    }

    /** The glove whose blades {@code p} strikes with now: out, on an empty main hand; empty otherwise. */
    public static ItemStack striking(Player p) {
        if (!Stances.mainHand(p).isEmpty())
            return ItemStack.EMPTY;
        ItemStack glove = SuitMounts.glove(p);
        return out(glove) ? glove : ItemStack.EMPTY;
    }

    /** The best blade module the glove holds: {@code {length share, edge factor}}, or null with none. */
    static float[] blade(ItemStack glove) {
        ModularFigures f = ModularStacks.figures(glove);
        if (f == null)
            return null;
        float[] best = null;
        for (int i = 0; i < Fig.ATTACHMENTS; i++)
            if (Math.round(f.get(Fig.att(i))) == SuitModules.BLADE && f.get(Fig.pow(i)) > 0f
                    && (best == null || f.get(Fig.xtr(i)) * (1f + f.get(Fig.arg(i))) > best[1] * (1f + best[0])))
                best = new float[] {f.get(Fig.arg(i)), f.get(Fig.xtr(i))};
        return best;
    }

    /** Whether {@code glove} is a working glove with a blade module, drawn or not. */
    public static boolean fitted(ItemStack glove) {
        return !glove.isEmpty() && !ModularStacks.broken(glove) && blade(glove) != null;
    }

    /** The hardness of the edge of {@code glove}'s blades (its edge factor read back to the hardness that made it), 0 with none. */
    public static float hardness(ItemStack glove) {
        float[] b = blade(glove);
        if (b == null)
            return 0f;
        float share = Math.max(0.01f, Math.min(0.99f, (b[1] - SuitTuning.BLADE_EDGE_SOFT) / (SuitTuning.BLADE_EDGE_HARD - SuitTuning.BLADE_EDGE_SOFT)));
        return ModularTuning.IRON_CLASS_HARDNESS * share / (1f - share);
    }

    /** What the blades add to a blow: from the short end of the length to the long, times the edge. */
    public static float damage(ItemStack glove) {
        float[] b = blade(glove);
        return b == null ? 0f : (SuitTuning.BLADE_DAMAGE_SHORT + (SuitTuning.BLADE_DAMAGE_LONG - SuitTuning.BLADE_DAMAGE_SHORT) * b[0]) * b[1];
    }

    /**
     * A blade blow landed on {@code target}: the glove gives a point, and a point more for each {@code 1 / BLADE_WEAR_PER_HARDNESS} of hardness
     * the struck armour has over the edge (the edge's factor read back to the hardness that made it).
     */
    public static void struck(ServerPlayer p, ItemStack glove, LivingEntity target) {
        float[] b = blade(glove);
        if (b == null)
            return;
        float over = Math.max(0f, io.github.soundgoodizerfan.feedback.combat.kick.Boot.struck(target) - hardness(glove));
        int points = Math.round(SuitTuning.BLADE_WEAR + over * SuitTuning.BLADE_WEAR_PER_HARDNESS);
        if (points > 0)
            glove.hurtAndBreak(points, p.serverLevel(), p, item -> { });
    }

    // --- out and in (the cast) -----------------------------------------------------------------------------

    /** The cast drew the blades: the glove shows them and the arm reaches with them. False with no blade module on a worn glove. */
    static boolean extend(ServerPlayer p) {
        ItemStack glove = SuitMounts.glove(p);
        if (glove.isEmpty() || ModularStacks.broken(glove) || blade(glove) == null)
            return false;
        glove.set(FDataComponents.BLADES_OUT.get(), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8f, 1.6f);
        hold(p);
        return true;
    }

    /** The blades go back in: the key let go, the power lost or the heat cut out. */
    static void retract(ServerPlayer p) {
        ItemStack glove = SuitMounts.glove(p);
        if (glove.has(FDataComponents.BLADES_OUT.get())) {
            glove.remove(FDataComponents.BLADES_OUT.get());
            p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
        }
        modifiers(p, null);
    }

    /** Each tick the blades are out: they reach and slow the swing only while the main hand is empty (holding anything, they do nothing). */
    static void hold(ServerPlayer p) {
        ItemStack glove = striking(p);
        modifiers(p, glove.isEmpty() ? null : blade(glove));
    }

    private static void modifiers(ServerPlayer p, float[] b) {
        set(p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), REACH,
                b == null ? 0f : SuitTuning.BLADE_REACH_SHORT + (SuitTuning.BLADE_REACH_LONG - SuitTuning.BLADE_REACH_SHORT) * b[0],
                AttributeModifier.Operation.ADD_VALUE);
        set(p.getAttribute(Attributes.ATTACK_SPEED), SWING, b == null ? 0f : -SuitTuning.BLADE_SWING_LOSS * b[0],
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** Puts {@code amount} on as {@code id}, changing nothing when it is already there (0 takes it off). */
    private static void set(AttributeInstance a, ResourceLocation id, float amount, AttributeModifier.Operation op) {
        if (a == null)
            return;
        AttributeModifier had = a.getModifier(id);
        if (amount == 0f) {
            if (had != null)
                a.removeModifier(id);
            return;
        }
        if (had != null && had.amount() == amount)
            return;
        a.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
    }

    // --- cutting blocks ------------------------------------------------------------------------------------

    private static Tool sword() {
        if (sword == null)
            sword = new ItemStack(Items.IRON_SWORD).get(DataComponents.TOOL);
        return sword;
    }

    /** How much faster the blades cut {@code state} than a bare hand: a sword's speed on it, 1 where a sword is no help. */
    private static float cut(BlockState state) {
        Tool t = sword();
        return t == null ? 1f : t.getMiningSpeed(state);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player p = event.getEntity();
        float speed = cut(event.getState());
        if (speed > 1f && !striking(p).isEmpty())
            event.setNewSpeed(event.getNewSpeed() * speed);
    }

    @SubscribeEvent
    public static void onHarvest(PlayerEvent.HarvestCheck event) {
        Tool t = sword();
        if (!event.canHarvest() && t != null && t.isCorrectForDrops(event.getTargetBlock()) && !striking(event.getEntity()).isEmpty())
            event.setCanHarvest(true);
    }

    /** A block cut with the blades costs the glove a point. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || cut(event.getState()) <= 1f)
            return;
        ItemStack glove = striking(p);
        if (!glove.isEmpty())
            glove.hurtAndBreak(1, p.serverLevel(), p, item -> { });
    }

    /** A glove taken off loses its drawn blades, and the arm its reach. */
    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getFrom().getItem() instanceof ModularGlove && event.getFrom().has(FDataComponents.BLADES_OUT.get())) {
            event.getFrom().remove(FDataComponents.BLADES_OUT.get());
            modifiers(p, null);
        }
    }
}
