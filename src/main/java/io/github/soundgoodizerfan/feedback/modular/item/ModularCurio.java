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
 * ({@code modular/bake/CurioBake}), applied here as attributes and hazard cuts, and read by the combat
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

    /** Armour, the speed a heavy or hanging piece takes, and the fall a cloak softens, while worn. */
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
        add(event, id, Attributes.MOVEMENT_SPEED, -f.get(Fig.SLOW) - f.get(Fig.BREATH_DRAG), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, Attributes.SNEAKING_SPEED, -f.get(Fig.SNEAK_SLOW), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        add(event, id, Attributes.FALL_DAMAGE_MULTIPLIER, -f.get(Fig.FALL_SOFTEN), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void add(CurioAttributeModifierEvent event, ResourceLocation id, Holder<Attribute> attribute, float amount,
                            AttributeModifier.Operation how) {
        if (amount != 0f)
            event.addModifier(attribute, new AttributeModifier(id, amount, how));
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
