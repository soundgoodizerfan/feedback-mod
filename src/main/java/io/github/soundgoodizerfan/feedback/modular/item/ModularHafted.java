// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.item.HandTool;
import io.github.soundgoodizerfan.feedback.item.HandWork;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.hit.Strike;
import io.github.soundgoodizerfan.feedback.combat.hit.StrikeStyle;
import io.github.soundgoodizerfan.feedback.modular.combat.Hammer;
import io.github.soundgoodizerfan.feedback.modular.trait.Throw;
import io.github.soundgoodizerfan.feedback.process.Operation;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTooltip;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearFaces;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.combat.hit.StyleEffects;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Every tool you hold by a haft: a pick, an axe, a hoe, a sword, a spear, a maul, a hammer, a file. It is one item because it is one
 * thing (spec 2): a haft with one to three faces, and what it does is the union of what its live faces do ({@link GearFaces}), never
 * a class chosen per type. It is vanilla's {@link MaceItem} so a heavy head's smash is the mace's, and it answers NeoForge's item
 * abilities from its faces so vanilla and other mods see a pick, an axe or a sword where there is one.
 *
 * <ul>
 *   <li><b>Digs</b> by the {@code TOOL} component the bake writes from every live face's mines.</li>
 *   <li><b>Strips, scrapes, tills, flattens</b> ({@link #useOn}) by what the faces' definitions list as actions, through vanilla's own
 *       axe, hoe and shovel code (the instances below are used only for that, never registered).</li>
 *   <li>A hammer face <b>smashes</b> ({@link Hammer}); a point <b>charges</b> ({@link BladeCharge}) or, sneaking, is <b>thrown</b>.</li>
 *   <li><b>Is a hand tool</b> ({@link HandTool}) when a face is a hammer's: the grid's blow, its remainder one point worse.</li>
 *   <li><b>Is held by the haft</b>: a hot head reaches the hand only through it ({@link #holdsUpToTu}).</li>
 *   <li><b>Wears face by face</b> ({@link #damageItem}).</li>
 * </ul>
 */
public class ModularHafted extends MaceItem implements Modular, HandTool, io.github.soundgoodizerfan.feedback.core.hazard.Handled {

    /** Vanilla's own use code for what a face does to a block, in three registered but hidden items that nobody holds ({@code FModular.items} leaves them out). */
    public static Item axe() {
        return io.github.soundgoodizerfan.feedback.registry.FModular.AXE_DELEGATE.get();
    }

    public static Item hoe() {
        return io.github.soundgoodizerfan.feedback.registry.FModular.HOE_DELEGATE.get();
    }

    public static Item shovel() {
        return io.github.soundgoodizerfan.feedback.registry.FModular.SHOVEL_DELEGATE.get();
    }

    public ModularHafted(Properties properties) {
        super(properties);
    }

    // --- what it is -----------------------------------------------------------------------------

    /** The haft holds the hand as far off a hot head as tongs' arms do, if what it is made of insulates: a wooden one does, a steel one does not. */
    @Override
    public float holdsUpToTu(ItemStack stack, Level level) {
        var design = ModularStacks.build(stack);
        var haft = design == null ? null : design.fill("haft");
        return haft == null ? 0f : io.github.soundgoodizerfan.feedback.core.hazard.Grip.safeUpTo(level, haft.material(), io.github.soundgoodizerfan.feedback.core.FTuning.TONGS_EXPOSURE);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ModularStacks.name(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModularTooltip.add(stack, tooltip);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        HandWork.sweep(stack, entity);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return false;
    }

    /** Each face wears on its own: the point lands on the face being used, and the bar follows the most worn one. */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        amount = ShrinkFits.toolWear(stack, amount, entity == null ? null : entity.level());
        // Vanilla asks the item before it checks for creative, and wear here is written into the stack.
        if (entity != null && entity.hasInfiniteMaterials())
            return 0;
        return GearFaces.wear(stack, amount);
    }

    // --- what it does to blocks -----------------------------------------------------------------

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        GearFaces.use(stack, state);
        try {
            boolean result = super.mineBlock(stack, level, state, pos, miner);
            ModularStacks.mined(stack, level, state, pos, miner);
            sweep(stack, level, state, pos, miner);
            return result;
        } finally {
            GearFaces.done();
        }
    }

    /** A sickle face reaps a crop or a leaf's neighbours on the same level too: one extra point of wear per four taken. */
    private static void sweep(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (level.isClientSide || !reapable(state) || ModularStacks.broken(stack) || !GearFaces.has(stack, "sickle_head")
                || ModularTraits.of(stack).map(a -> a.params().get("sweep", 1f)).orElse(1f) == 0)
            return;
        int taken = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1)))
            if (!near.equals(pos) && reapable(level.getBlockState(near)) && level.destroyBlock(near.immutable(), true, miner))
                taken++;
        if (taken >= 4)
            stack.hurtAndBreak(taken / 4, miner, EquipmentSlot.MAINHAND);
    }

    private static boolean reapable(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.CROPS) || state.is(net.minecraft.tags.BlockTags.LEAVES)
                || state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_HOE);
    }

    /** Strips, scrapes, tills or flattens by what the live faces do, through vanilla's own code for each. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (ModularStacks.broken(stack))
            return InteractionResult.PASS;
        InteractionResult work = io.github.soundgoodizerfan.feedback.modular.bench.FaceWork.use(context);
        if (work != InteractionResult.PASS)
            return work;
        InteractionResult traited = ModularTraits.useOn(context);
        if (traited != InteractionResult.PASS)
            return traited;
        Set<String> acts = GearFaces.actions(stack);
        if (acts.isEmpty())
            return InteractionResult.PASS;
        if (acts.contains("strip") || acts.contains("scrape") || acts.contains("wax_off")) {
            InteractionResult r = axe().useOn(context);
            if (r.consumesAction())
                return r;
        }
        if (acts.contains("till")) {
            InteractionResult r = hoe().useOn(context);
            if (r.consumesAction()) {
                kama(context, r);
                return r;
            }
        }
        if (acts.contains("flatten")) {
            InteractionResult r = shovel().useOn(context);
            if (r.consumesAction())
                return r;
        }
        return InteractionResult.PASS;
    }

    /** A kama's tilling takes its neighbours on the same level too (trait {@code kama}). */
    private void kama(UseOnContext context, InteractionResult result) {
        var player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (!result.consumesAction() || context.getLevel().isClientSide || player == null || player.isShiftKeyDown())
            return;
        ModularTraits.find(stack, io.github.soundgoodizerfan.feedback.modular.trait.Kama.class).ifPresent(a -> {
            for (BlockPos spot : io.github.soundgoodizerfan.feedback.modular.trait.Kama.extra(context, a.params())) {
                if (ModularStacks.broken(stack))
                    break;
                hoe().useOn(new UseOnContext(context.getLevel(), player, context.getHand(), stack,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(spot),
                                net.minecraft.core.Direction.UP, spot, false)));
            }
            player.getCooldowns().addCooldown(this, (int) io.github.soundgoodizerfan.feedback.core.Haste.time((long) a.params().get("cooldown_ticks", 20f), player));
        });
    }

    // --- what it does to creatures --------------------------------------------------------------

    /** Whether this blow of {@code attacker}'s is a hammer's fall smash, and they can pay for it. */
    private static boolean smashes(ItemStack stack, LivingEntity attacker) {
        return Hammer.is(stack) && canSmashAttack(attacker) && Hammer.affordsSmash(attacker, stack);
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        ItemStack weapon = source.getWeaponItem() != null ? source.getWeaponItem() : ItemStack.EMPTY;
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || !smashes(weapon, attacker))
            return 0f;
        return (super.getAttackDamageBonus(target, damage, source)
                + io.github.soundgoodizerfan.feedback.modular.attunement.SpringKinds.smash(attacker, weapon, attacker.fallDistance)) * Hammer.weight(weapon);
    }

    /** A chop style brings a raised shield down for vanilla's own time (a skill's longer disable replaces it). */
    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        boolean chop = StyleEffects.swinging(attacker) && StyleEffects.has(attacker, stack, "chop");
        if (chop)
            Feedback.LOGGER.debug("[style-fx] {} chop disables shield of {}", attacker.getScoreboardName(), entity.getScoreboardName());
        return chop;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return !smashes(stack, attacker) || super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        GearFaces.use(stack, null);
        var style = Strike.of(attacker, stack);
        if (style != null)
            GearFaces.useHead(style.head());
        try {
            if (smashes(stack, attacker)) {
                float fall = attacker.fallDistance;
                Hammer.paySmash(attacker, stack);
                super.postHurtEnemy(stack, target, attacker);
                io.github.soundgoodizerfan.feedback.modular.attunement.SpringKinds.burst(attacker, stack, fall);
                return;
            }
            String combat = GearFaces.combat(stack);
            if (style != null && "smash".equals(style.style().effect())) {
                Hammer.stagger(target, attacker, stack);
                Feedback.LOGGER.debug("[style-fx] {} smash staggers {}", attacker.getScoreboardName(), target.getScoreboardName());
            }
            if (style != null && "hook".equals(style.style().effect()) && StyleEffects.swinging(attacker))
                StyleEffects.hook(target, attacker);
            stack.hurtAndBreak(combat.equals("dig") || combat.equals("hammer") ? 2 : 1, attacker, EquipmentSlot.MAINHAND);
            ModularStacks.wetUse(stack, attacker);
        } finally {
            GearFaces.done();
        }
    }

    // --- use: charge, throw, and the traits' own ------------------------------------------------

    /** Whether {@code stack} can be thrown at all: any hafted build that is whole. How well it flies is {@link Throwing}'s. */
    public static boolean canThrow(ItemStack stack) {
        return stack.getItem() instanceof ModularHafted && ModularStacks.figures(stack) != null && !ModularStacks.broken(stack);
    }

    /** Whether the build has a point to fly behind: it bakes a thrust. */
    private static boolean pointed(ItemStack stack) {
        var figures = ModularStacks.figures(stack);
        return figures != null && figures.get(StrikeStyle.key("thrust")) > 0f;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (ModularHandTool.isHand(stack) && !ModularStacks.broken(stack)) {
            InteractionResultHolder<ItemStack> work = HandWork.begin(level, player, hand);
            if (work.getResult() != InteractionResult.PASS)
                return work;
        }
        if (Strike.throwing(player, stack)) {
            player.startUsingItem(hand);
            Feedback.LOGGER.debug("[usekey] {} winds up a throw", player.getScoreboardName());
            return InteractionResultHolder.consume(stack);
        }
        InteractionResultHolder<ItemStack> traited = ModularTraits.use(level, player, hand, stack);
        if (traited.getResult() != InteractionResult.PASS) {
            if (ModularTraits.useDuration(stack) > 0)
                player.startUsingItem(hand);
            return traited;
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        if (HandWork.working(stack))
            return HandWork.useDuration();
        int duration = ModularTraits.useDuration(stack);
        return duration > 0 ? duration : canThrow(stack) ? Throw.WINDUP : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        if (HandWork.working(stack))
            return HandWork.animation();
        UseAnim anim = ModularTraits.useAnimation(stack);
        return anim != UseAnim.NONE ? anim : canThrow(stack) ? UseAnim.SPEAR : UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (HandWork.working(stack)) {
            HandWork.tick(level, user, stack, remaining);
            return;
        }
        ModularTraits.onUseTick(level, user, stack, remaining);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (HandWork.working(stack)) {
            HandWork.release(stack, user);
            return;
        }
        // Read from the stance, which each side holds for itself: a shared "winding up" mark would be cleared by the client first in single player.
        if (user instanceof Player player && Strike.throwing(player, stack)) {
            int held = getUseDuration(stack, user) - remaining;
            var thrown = ModularTraits.find(stack, Throw.class);
            if (thrown.isPresent())
                thrown.get().trait().releaseUsing(stack, level, user, Throw.WINDUP - held, thrown.get().params());
            else
                // a point flies true; anything else turns end over end and is harder on the build
                Throwing.release(stack, level, player, held, new ModularTrait.Params(java.util.Map.of("tumble", pointed(stack) ? 0f : 1f)),
                        pointed(stack) ? 1 : 2);
            return;
        }
        if (ModularTraits.useDuration(stack) > 0)
            ModularTraits.releaseUsing(stack, level, user, remaining);
    }

    // --- abilities ------------------------------------------------------------------------------

    /** What the live faces make of {@code ability}: NeoForge's tool actions, the blade's sweep, the bench abilities, a blocking guard. */
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        if (ModularStacks.broken(stack))
            return false;
        if (ability == ItemAbilities.SHIELD_BLOCK)
            return ModularTraits.find(stack, io.github.soundgoodizerfan.feedback.modular.trait.Blocking.class).isPresent();
        Set<String> acts = GearFaces.actions(stack);
        if (ability == ItemAbilities.AXE_STRIP)
            return acts.contains("strip");
        if (ability == ItemAbilities.AXE_SCRAPE)
            return acts.contains("scrape");
        if (ability == ItemAbilities.AXE_WAX_OFF)
            return acts.contains("wax_off");
        if (ability == ItemAbilities.HOE_TILL)
            return acts.contains("till");
        if (ability == ItemAbilities.SHOVEL_FLATTEN || ability == ItemAbilities.SHOVEL_DOUSE)
            return acts.contains("flatten");
        if (ability == ItemAbilities.SWORD_SWEEP)
            return GearFaces.combat(stack).equals("blade");
        if (ability == ItemAbilities.PICKAXE_DIG || ability == ItemAbilities.AXE_DIG || ability == ItemAbilities.SHOVEL_DIG
                || ability == ItemAbilities.HOE_DIG)
            return GearFaces.digs(stack, ability.name().substring(0, ability.name().indexOf('_')));
        return GearFaces.toolAbility(stack, ability);
    }

    // --- the hand tool a hammer face is ---------------------------------------------------------

    @Override
    public St getStrength(ItemStack stack) {
        return ModularHandTool.of(stack, io.github.soundgoodizerfan.feedback.item.ItemTuning.HAND_SWING_ST);
    }

    @Override
    public Operation getOperation() {
        return Operation.BLOW;
    }

    @Override
    public Operation getOperation(ItemStack stack) {
        if (io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.face(stack, "drill_tip") != null)
            return Operation.DRILL;
        return io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities.face(stack, "file_head") != null ? Operation.FILE : Operation.BLOW;
    }

    @Override
    public SoundEvent getWorkSound() {
        return SoundEvents.ANVIL_LAND;
    }

    /** A hammer's use in a grid leaves it one point worse (worn out is broken, not gone); any other tool is not a grid ingredient. */
    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        ItemStack remainder = stack.copy();
        remainder.setDamageValue(remainder.getDamageValue() + Math.max(0, Math.min(1, stack.getMaxDamage() - 1 - stack.getDamageValue())));
        return remainder;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return ModularHandTool.isHand(stack);
    }
}
