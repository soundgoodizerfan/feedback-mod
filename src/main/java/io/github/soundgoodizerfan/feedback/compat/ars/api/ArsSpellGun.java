// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

import com.hollingsworth.arsnouveau.api.event.ScribesTableInteractEvent;
import com.hollingsworth.arsnouveau.api.event.SpellModifierEvent;
import com.hollingsworth.arsnouveau.api.item.ICasterTool;
import com.hollingsworth.arsnouveau.api.registry.SpellCasterRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractAugment;
import com.hollingsworth.arsnouveau.api.spell.AbstractCaster;
import com.hollingsworth.arsnouveau.api.spell.AbstractEffect;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.api.spell.SpellCaster;
import com.hollingsworth.arsnouveau.api.spell.SpellContext;
import com.hollingsworth.arsnouveau.api.spell.SpellResolver;
import com.hollingsworth.arsnouveau.api.spell.SpellSchool;
import com.hollingsworth.arsnouveau.api.spell.wrapped_caster.PlayerCaster;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.hollingsworth.arsnouveau.common.items.SpellParchment;
import com.hollingsworth.arsnouveau.common.spell.augment.AugmentSplit;
import com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.Aim;
import io.github.soundgoodizerfan.feedback.core.Later;
import io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGunTuning;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellImpact;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellLoad;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * The Source Tuner: a weapon with it is an enchanter's tool. It is inscribed at a Scribe's Table by the Enchanter's Bow's own rules (no
 * form of its own, a projectile form led in front; manipulation essence hides the spell), keeps the spell on Ars's own caster component,
 * and every round resolves it with Ars's resolver where it hits, paid in Ars mana. Split sends extra spell-only bolts.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): {@code SpellBow}'s scribing methods,
 * called on Ars's own item; {@code SpellResolver}'s {@code getResolveCost}, {@code postEvent} and {@code onResolveEffect},
 * the wrapped caster's {@code expendMana}; {@code ScribesTableInteractEvent}, {@code SpellModifierEvent}, the caster registry, the mana capability. Rejected: its bow item class, arrow and projectile entities, models and its discount interface.
 */
final class ArsSpellGun {

    private ArsSpellGun() {
    }

    /** The strength each running cast of a spell gun has, by its context; gone with the context. */
    private static final Map<SpellContext, Float> STRENGTH = new WeakHashMap<>();
    private static final ResourceLocation SPELL_BOW = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "spell_bow");
    private static final double SPLIT_RANGE = 40;
    /** Degrees between split bolts. */
    private static final float SPLIT_DEG = 10f;
    /** Amplification a cast gains for each whole step of power over 1. */
    private static final float AMP_PER_POWER = 2f;

    static void init() {
        SpellGuns.host(SpellCoreItem.Kind.SOURCE, ArsSpellGun::read);
        NeoForge.EVENT_BUS.addListener(ArsSpellGun::scribe);
        NeoForge.EVENT_BUS.addListener(ArsSpellGun::modify);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            NeoForge.EVENT_BUS.addListener(ArsSpellGun::tooltip);
    }

    private static void scribe(ScribesTableInteractEvent event) {
        // Read as a container: the tile's own class drags in its animation library, which we do not compile against.
        if (!(event.level.getBlockEntity(event.pos) instanceof Container tile))
            return;
        ItemStack table = tile.getItem(0), held = event.player.getItemInHand(event.hand);
        if (event.hand != InteractionHand.MAIN_HAND || !SpellGuns.has(table, SpellCoreItem.Kind.SOURCE)
                || !(held.getItem() instanceof SpellBook || held.getItem() instanceof SpellParchment
                        || held.getItem() == ItemsRegistry.MANIPULATION_ESSENCE.asItem()))
            return;
        if (!event.level.isClientSide) {
            if (!table.has(DataComponentRegistry.SPELL_CASTER))
                table.set(DataComponentRegistry.SPELL_CASTER, new SpellCaster());
            // By id, as the interface: the bow's own class drags in its animation library, which we do not compile against.
            boolean took = BuiltInRegistries.ITEM.get(SPELL_BOW) instanceof ICasterTool bow
                    && bow.onScribe(event.level, event.pos, event.player, event.hand, table);
            Feedback.LOGGER.debug("Inscribing a spell gun at {}: {}", event.pos, took);
            tile.setChanged();
            var state = event.level.getBlockState(event.pos);
            event.level.sendBlockUpdated(event.pos, state, state, 2);
        }
        event.setCanceled(true);
    }

    private static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!SpellGuns.has(stack, SpellCoreItem.Kind.SOURCE))
            return;
        AbstractCaster<?> caster = SpellCasterRegistry.from(stack);
        if (caster == null || caster.getSpell().isEmpty() && !caster.isSpellHidden())
            event.getToolTip().add(Component.translatable("gun.feedback.spell.empty"));
        else
            stack.addToTooltip(caster.getComponentType(), event.getContext(), event.getToolTip()::add, event.getFlags());
    }

    private static Optional<SpellLoad> read(ServerPlayer shooter, ItemStack gun) {
        AbstractCaster<?> caster = SpellCasterRegistry.from(gun);
        if (caster == null || caster.getSpell().isEmpty())
            return Optional.empty();
        Spell spell = caster.modifySpellBeforeCasting(shooter.serverLevel(), shooter, InteractionHand.MAIN_HAND, caster.getSpell());
        return Optional.of(new Load(shooter, gun.copy(), caster.getSpellName(), spell));
    }

    private static List<SpellSide> sides(Spell spell) {
        Set<String> schools = new LinkedHashSet<>();
        for (AbstractSpellPart part : spell.unsafeList())
            if (part instanceof AbstractEffect)
                for (SpellSchool school : part.spellSchools)
                    schools.add("ars_nouveau:" + school.getId());
        if (schools.isEmpty())
            schools.add("ars_nouveau:none");
        List<SpellSide> sides = new ArrayList<>();
        for (String school : schools)
            sides.add(SchoolElements.of(school));
        return sides;
    }

    private static final class Load implements SpellLoad {

        private final ServerPlayer shooter;
        private final ItemStack gun;
        private final String name;
        private final Spell spell;

        Load(ServerPlayer shooter, ItemStack gun, String name, Spell spell) {
            this.shooter = shooter;
            this.gun = gun;
            this.name = name;
            this.spell = spell;
        }

        private SpellResolver resolver() {
            return new SpellResolver(new SpellContext(shooter.level(), spell, shooter, new PlayerCaster(shooter), gun)).withSilent(true);
        }

        @Override
        public Component name() {
            return name == null || name.isEmpty() ? Component.translatable("gun.feedback.spell.inscribed") : Component.literal(name);
        }

        @Override
        public List<SpellSide> sides() {
            return ArsSpellGun.sides(spell);
        }

        @Override
        public float capPerPoint() {
            return SpellGunTuning.CAP_SOURCE_MANA_PER_POINT;
        }

        @Override
        public int level() {
            return 1;
        }

        /** The Enchanter's Bow's discount: the leading projectile form is free. */
        @Override
        public float cost(int level) {
            return Math.max(0, resolver().getResolveCost() - MethodProjectile.INSTANCE.getCastingCost());
        }

        @Override
        public float have(ServerPlayer player) {
            var mana = CapabilityRegistry.getMana(player);
            return mana == null ? 0f : (float) mana.getCurrentMana();
        }

        @Override
        public void spend(ServerPlayer player, float amount) {
            new PlayerCaster(player).expendMana((int) Math.ceil(amount));
        }

        @Override
        public boolean allowed(ServerPlayer player, int level) {
            return !resolver().postEvent().isCanceled();
        }

        /** Each Split is one more bolt, fanned beside the shot: spell only, no round, resolved where its straight path ends. */
        @Override
        public void fired(ServerPlayer player, int level, float power) {
            int splits = spell.getBuffsAtIndex(0, player, AugmentSplit.INSTANCE);
            for (int i = 0; i < splits; i++) {
                float turn = (i / 2 + 1) * SPLIT_DEG * (i % 2 == 0 ? -1 : 1);
                Vec3 way = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + turn);
                Vec3 from = player.getEyePosition();
                Vec3 end = from.add(way.scale(SPLIT_RANGE));
                var block = player.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
                var body = ProjectileUtil.getEntityHitResult(player.level(), player, from, stop, new AABB(from, stop).inflate(1),
                        e -> e.isPickable() && !e.isSpectator() && e != player);
                HitResult hit = body != null ? body : block;
                if (hit.getType() == HitResult.Type.MISS)
                    continue;
                Aim.trail(player.serverLevel(), from, hit.getLocation(), ParticleTypes.WITCH, 0.6);
                int ticks = 1 + (int) (from.distanceTo(hit.getLocation()) / 3);
                Later.in(ticks, () -> {
                    if (!player.isRemoved())
                        cast(hit, power, player.serverLevel());
                });
            }
        }

        private void cast(HitResult hit, float power, net.minecraft.server.level.ServerLevel level) {
            SpellResolver resolver = resolver();
            STRENGTH.put(resolver.spellContext, power);
            resolver.onResolveEffect(level, hit);
        }

        @Override
        public void land(ServerPlayer player, SpellImpact impact, int level, float power) {
            cast(impact.hitResult(), power, impact.level());
        }
    }

    private static void modify(SpellModifierEvent event) {
        Float power = STRENGTH.get(event.spellContext);
        if (power == null)
            return;
        event.builder.addDamageModifier(Math.max(0f, power - 1f) * AMP_PER_POWER);
        event.builder.addAmplification((power - 1f) * AMP_PER_POWER);
    }
}
