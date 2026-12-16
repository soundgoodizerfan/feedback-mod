// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.part.Quiver;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

/**
 * A modular curio: any type of the families {@code ACCESSORY}, {@code JEWEL} and {@code ORNAMENT}, worn in the
 * Curios slot its item tag names. The item holds nothing of its own: what it gives is its baked figures
 * ({@code modular/schema/GearCurio}), applied here as attributes and hazard cuts, and read by the combat
 * mechanics through {@link CombatGear}. A relic part in it grants its technique ({@code feedback:grants}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public class ModularCurio extends ModularItem {

    public ModularCurio(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        List<ResourceLocation> grants = stack.get(FDataComponents.GRANTS.get());
        if (grants != null)
            for (ResourceLocation id : grants)
                tooltip.add(Component.translatable("item.feedback.gear.grants", Component.translatable("technique." + id.getNamespace() + "." + id.getPath()))
                        .withStyle(ChatFormatting.GOLD));
    }

    /** A quiver opens from the hand; nothing else has a use. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Quiver.is(stack))
            return super.use(level, player, hand);
        if (player instanceof ServerPlayer sp)
            Quiver.open(sp, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Armour, the swing an arm's weight takes, the breath a face piece costs and the fall a cloak softens, while worn; the weight's walking slow is {@code WornLoad}'s, for the whole body. */
    @SubscribeEvent
    public static void onCurioAttributes(CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ModularCurio) || ModularStacks.broken(stack))
            return;
        ModularFigures f = ModularStacks.figures(stack);
        if (f == null)
            return;
        ResourceLocation id = Feedback.id("curio_" + event.getSlotContext().identifier() + "_" + event.getSlotContext().index());
        add(event, id, Attributes.ARMOR, f.get(Fig.ARMOUR), AttributeModifier.Operation.ADD_VALUE);
        add(event, id, Attributes.ATTACK_SPEED, -f.get(Fig.SWING_DRAG), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, Attributes.MOVEMENT_SPEED, -f.get(Fig.BREATH_DRAG), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED, -f.get(Fig.WATER_DRAG), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, Attributes.SNEAKING_SPEED, -f.get(Fig.SNEAK_SLOW), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, Attributes.FALL_DAMAGE_MULTIPLIER, -f.get(Fig.FALL_SOFTEN), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        // A relic's perks that are attributes (mana well, mana flow, feeble) and what a found Iron's piece gave its wearer act from the curio slot too:
        // the item-attribute event that carries them for armour and held tools is never asked for a worn curio.
        io.github.soundgoodizerfan.feedback.modular.trait.GrantPerks.grants(stack, "curio_" + event.getSlotContext().identifier() + "_" + event.getSlotContext().index(),
                (attribute, modifier) -> event.addModifier(attribute, modifier));
        var carried = stack.get(FDataComponents.CARRIED_ATTRIBUTES.get());
        if (carried != null)
            carried.modifiers().forEach(e -> event.addModifier(e.attribute(), new AttributeModifier(
                    Feedback.id("carried_" + event.getSlotContext().identifier() + "_" + e.modifier().id().getPath().replace('/', '_')),
                    e.modifier().amount(), e.modifier().operation())));
    }

    private static void add(CurioAttributeModifierEvent event, ResourceLocation id, Holder<Attribute> attribute, float amount,
                            AttributeModifier.Operation how) {
        if (amount != 0f)
            event.addModifier(attribute, new AttributeModifier(id, amount, how));
    }

    private static final ResourceLocation WET = Feedback.id("cloak_wet");

    /** A wet absorbent cloak is heavy; a burning one wears and feeds the fire. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide || p.tickCount % 10 != 0)
            return;
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        float heavy = p.isInWaterOrRain() ? CombatGear.sum(p, Fig.WET_WEIGHT) : 0f;
        if (speed != null) {
            boolean has = speed.hasModifier(WET);
            if (heavy > 0f && (!has || speed.getModifier(WET).amount() != -heavy)) {
                speed.removeModifier(WET);
                speed.addTransientModifier(new AttributeModifier(WET, -heavy, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            } else if (heavy <= 0f && has)
                speed.removeModifier(WET);
        }
        if (p.isOnFire() && p.tickCount % io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning.CLOAK_FLAME_PERIOD == 0 && CombatGear.sum(p, Fig.FLAME_RISK) > 0f) {
            CombatGear.wear(p, Fig.FLAME_RISK);
            p.setRemainingFireTicks(p.getRemainingFireTicks() + io.github.soundgoodizerfan.feedback.modular.bake.CurioTuning.CLOAK_FLAME_EXTRA);
        }
    }

    /** Where and when a thrown potion last burst: its effects land in the same tick, a few blocks round. */
    private static net.minecraft.world.phys.Vec3 burstAt;
    private static long burstTick = -1;

    @SubscribeEvent
    public static void onBurst(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof net.minecraft.world.entity.projectile.ThrownPotion potion && !potion.level().isClientSide) {
            burstAt = potion.position();
            burstTick = potion.level().getGameTime();
        }
    }

    /** Whether an effect reaching {@code p} comes from a thrown or lingering potion: its source says so, or the potion burst this tick beside {@code p}, or {@code p} stands in a cloud. */
    private static boolean fromPotion(Player p, net.minecraft.world.entity.Entity source) {
        if (source instanceof net.minecraft.world.entity.projectile.ThrownPotion || source instanceof net.minecraft.world.entity.AreaEffectCloud)
            return true;
        if (burstAt != null && burstTick == p.level().getGameTime() && burstAt.distanceToSqr(p.position()) < 36)
            return true;
        return !p.level().getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, p.getBoundingBox()).isEmpty();
    }

    /** A mask's coverage turns away part of a thrown or lingering potion's harm. */
    @SubscribeEvent
    public static void onSplash(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide || event.getEffectInstance().getEffect().value().isBeneficial()
                || !fromPotion(p, event.getEffectSource()))
            return;
        float guard = CombatGear.sum(p, Fig.SPLASH_GUARD);
        if (guard > 0f && p.getRandom().nextFloat() < guard) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            CombatGear.wear(p, Fig.SPLASH_GUARD);
        }
    }

    /** A small quiver case draws quicker: some draw ticks count twice. */
    @SubscribeEvent
    public static void onDraw(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide)
            return;
        var anim = event.getItem().getUseAnimation();
        if (anim != net.minecraft.world.item.UseAnim.BOW && anim != net.minecraft.world.item.UseAnim.CROSSBOW)
            return;
        float quick = CombatGear.sum(p, Fig.QUIVER_DRAW);
        if (quick > 0f && p.getRandom().nextFloat() < quick && event.getDuration() > 1)
            event.setDuration(event.getDuration() - 1);
    }

    /** A back plate takes a blow's shock and a cloak a fall's: each wears for it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSoaked(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || event.getAmount() <= 0f)
            return;
        if (event.getSource().is(DamageTypeTags.IS_FALL))
            CombatGear.wear(player, Fig.FALL_SOFTEN);
        else if (event.getSource().getDirectEntity() instanceof LivingEntity)
            CombatGear.wear(player, Fig.CARRIED_MASS);
    }

    /** Cloth and a mask keep heat and cold off the wearer; the piece that did takes the wear. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || !(event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(DamageTypeTags.IS_FREEZING)))
            return;
        float kept = CombatGear.of(player).heatKept();
        if (kept <= 0f)
            return;
        event.setAmount(event.getAmount() * (1f - kept));
        CombatGear.wear(player, Fig.HEAT_KEPT);
    }

    /** Set while the shortened copy of a blinding is being applied, so it is not shortened again. */
    private static boolean shortening;

    /** A dark lens shortens a blinding or a darkening. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        MobEffectInstance effect = event.getEffectInstance();
        LivingEntity who = event.getEntity();
        if (shortening || effect == null || who.level().isClientSide || !(who instanceof Player) || effect.isInfiniteDuration()
                || !(effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS)))
            return;
        float cut = CombatGear.of(who).glareCut();
        if (cut <= 0f)
            return;
        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        shortening = true;
        try {
            who.addEffect(new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * (1f - cut))),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        } finally {
            shortening = false;
        }
    }
}
