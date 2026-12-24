// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.api.ANFakePlayer;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.EntitySpellResolver;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.IWrappedCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.LivingCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.TileCaster;
import com.hollingsworth.arsnouveau.common.items.SpellParchment;

import io.github.soundgoodizerfan.feedback.compat.ars.SourceAccess;
import io.github.soundgoodizerfan.feedback.modular.attunement.MachineAura;
import io.github.soundgoodizerfan.feedback.modular.attunement.ReactiveHooks;
import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The Reactive word: a spell scribed on attuned gear casts on its events, a quarter of a chance a level (Ars's own figure), paid from the
 * wielder's mana. On a machine shell or a bed it casts as a turret does, paid in Source from a jar touching it, and never from anyone's mana.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the Reactive enchantment's chance a level,
 * the turret's fake player and tile caster, and the resolver calls. Rejected: its enchantment, its empty-swing triggers and its recipe.
 */
final class ArsReactive {

    private static final float CHANCE_PER_LEVEL = 0.25f;
    /** Ticks between casts of one wearing shell, which wears every tick it is over pressure. */
    private static final int SHELL_REST = 40;
    private static final double SHELL_REACH = 6;
    private static final String SPELL = "feedback_reactive_spell", RESTS = "feedback_reactive_rests";

    /** A spell's own harm raises the events that cast it. */
    private static boolean casting;

    private ArsReactive() {
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ArsReactive::damage);
        NeoForge.EVENT_BUS.addListener(ArsReactive::broke);
        NeoForge.EVENT_BUS.addListener(ArsReactive::scribeMachine);
        ReactiveHooks.shell = ArsReactive::shell;
        ReactiveHooks.bed = ArsReactive::bed;
    }

    static int level(ItemStack stack, String kind, LivingEntity holder) {
        if (!(stack.getItem() instanceof Modular))
            return 0;
        int sum = 0;
        for (MaterialPerks.Attunement a : MaterialPerks.attunements(stack, holder))
            if (a.kind().equals(kind))
                sum += a.level();
        return sum;
    }

    private static void damage(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (casting || victim.level().isClientSide)
            return;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity living && living != victim ? living : null;
        if (attacker != null) {
            ItemStack held = attacker.getMainHandItem();
            gear(attacker, held, "reactive", victim);
            // The grip's own copy answers a blow struck by hand, not a shot.
            if (event.getSource().getDirectEntity() == attacker)
                gear(attacker, held, "reactive_wielder", attacker);
        }
        for (ItemStack worn : victim.getArmorSlots()) {
            gear(victim, worn, "reactive_wielder", victim);
            if (attacker != null && event.getSource().getDirectEntity() == attacker)
                gear(victim, worn, "reactive_attacker", attacker);
        }
    }

    private static void broke(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        ItemStack held = player.getMainHandItem();
        if (casting || !(player.level() instanceof ServerLevel level) || !rolls(level, level(held, "reactive", player)))
            return;
        SpellResolver resolver = resolver(level, player, held);
        if (resolver != null)
            cast(() -> resolver.onCastOnBlock(new BlockHitResult(Vec3.atCenterOf(event.getPos()), Direction.UP, event.getPos(), false)));
    }

    private static boolean rolls(ServerLevel level, int attuned) {
        return attuned > 0 && level.random.nextFloat() < CHANCE_PER_LEVEL * attuned;
    }

    private static void gear(LivingEntity caster, ItemStack stack, String kind, LivingEntity target) {
        if (!(caster.level() instanceof ServerLevel level) || !rolls(level, level(stack, kind, caster)))
            return;
        SpellResolver resolver = resolver(level, caster, stack);
        if (resolver != null)
            cast(() -> resolver.onCastOnEntity(stack, target, InteractionHand.MAIN_HAND));
    }

    private static SpellResolver resolver(ServerLevel level, LivingEntity caster, ItemStack stack) {
        AbstractCaster<?> scribed = SpellCasterRegistry.from(stack);
        if (scribed == null || scribed.getSpell().isEmpty())
            return null;
        IWrappedCaster wrapped = caster instanceof Player player ? new PlayerCaster(player) : new LivingCaster(caster);
        SpellContext context = new SpellContext(level, scribed.modifySpellBeforeCasting(level, caster, InteractionHand.MAIN_HAND, scribed.getSpell()),
                caster, wrapped, stack);
        return caster instanceof Player ? new SpellResolver(context) : new EntitySpellResolver(context);
    }

    private static void cast(Runnable spell) {
        casting = true;
        try {
            spell.run();
        } finally {
            casting = false;
        }
    }

    /** A spell parchment used on a placed, attuned shell leaves its spell there. */
    private static void scribeMachine(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof SpellParchment))
            return;
        BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (be == null)
            return;
        if (event.getLevel() instanceof ServerLevel level) {
            AbstractCaster<?> scribed = SpellCasterRegistry.from(event.getItemStack());
            if (MachineAura.levelsOf(be).getOrDefault("reactive_shell", 0) <= 0 || scribed == null || scribed.getSpell().isEmpty())
                return;
            Spell.CODEC.codec().encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), scribed.getSpell())
                    .result().ifPresent(tag -> {
                        be.getPersistentData().put(SPELL, tag);
                        be.setChanged();
                        event.getEntity().displayClientMessage(Component.translatable("message.feedback.reactive.scribed"), true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                    });
        }
    }

    private static void shell(ServerLevel level, BlockPos pos, int attuned) {
        BlockEntity be = level.getBlockEntity(pos);
        if (casting || be == null || !be.getPersistentData().contains(SPELL) || be.getPersistentData().getLong(RESTS) > level.getGameTime())
            return;
        be.getPersistentData().putLong(RESTS, level.getGameTime() + SHELL_REST);
        if (!rolls(level, attuned))
            return;
        Spell spell = Spell.CODEC.codec().parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), be.getPersistentData().get(SPELL))
                .result().orElse(null);
        if (spell == null)
            return;
        LivingEntity near = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(SHELL_REACH), e -> e instanceof Enemy && e.isAlive())
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(Vec3.atCenterOf(pos)))).orElse(null);
        machine(level, pos, be, spell, near);
    }

    private static void bed(ServerLevel level, BlockPos pos, ItemStack bed, LivingEntity sleeper, int attuned) {
        BlockEntity be = level.getBlockEntity(pos);
        AbstractCaster<?> scribed = SpellCasterRegistry.from(bed);
        if (casting || be == null || scribed == null || scribed.getSpell().isEmpty() || !rolls(level, attuned))
            return;
        machine(level, pos, be, scribed.getSpell(), sleeper);
    }

    /** Casts from a block at {@code target}, or on the block itself with none, if a jar touching it holds the spell's cost. */
    private static void machine(ServerLevel level, BlockPos pos, BlockEntity be, Spell spell, LivingEntity target) {
        Object jar = SourceAccess.around(level, pos);
        int cost = spell.getCost();
        if (jar == null || SourceAccess.stored(jar) < cost)
            return;
        SourceAccess.draw(jar, cost);
        ANFakePlayer hand = ANFakePlayer.getPlayer(level);
        hand.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        SpellResolver resolver = new EntitySpellResolver(new SpellContext(level, spell, hand, new TileCaster(be, SpellContext.CasterType.TURRET)));
        cast(() -> {
            if (target != null)
                resolver.onCastOnEntity(ItemStack.EMPTY, target, InteractionHand.MAIN_HAND);
            else
                resolver.onCastOnBlock(new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
    }
}
