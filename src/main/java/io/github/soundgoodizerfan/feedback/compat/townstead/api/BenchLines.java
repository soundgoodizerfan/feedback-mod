// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

import com.aetherianartificer.townstead.supply.SupplyLines;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.item.ModularHandTool;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * The things a bench asks for that no item id names: a tool by what it can do, a fastener by what the recipe accepts, a treatise by the volume it
 * holds, a saw, a bucket of water. Each is a Townstead supply line (a synthetic ingredient id backed by a test on the stack), so a villager fetches
 * whatever in village storage passes the test. Lines are made when a recipe that needs one is discovered and live as long as the game does.
 *
 * <p>Interop only: the line interface is Townstead's; the tests are Feedback's own.
 */
final class BenchLines {

    private static final Map<ResourceLocation, SupplyLines.Line> MADE = new ConcurrentHashMap<>();

    private BenchLines() {
    }

    private record Made(ResourceLocation id, BiPredicate<ItemStack, ServerLevel> test, ToIntFunction<ItemStack> prefer) implements SupplyLines.Line {

        @Override
        public boolean active() {
            return true;
        }

        @Override
        public boolean matches(ItemStack stack, ServerLevel level) {
            return test.test(stack, level);
        }

        @Override
        public int preference(ItemStack stack, ServerLevel level) {
            return prefer.applyAsInt(stack);
        }
    }

    static ResourceLocation line(String path, BiPredicate<ItemStack, ServerLevel> test, ToIntFunction<ItemStack> prefer) {
        ResourceLocation id = Feedback.id(path);
        MADE.computeIfAbsent(id, k -> {
            Made made = new Made(k, test, prefer);
            SupplyLines.register(made);
            return made;
        });
        return id;
    }

    /** A tool with {@code ability} that is not broken, a hammer also one that can strike at least what the recipe still lets through; the most durable first. */
    static ResourceLocation tool(ItemAbility ability, float hammerStrength) {
        String path = "bench/tool/" + ResourceLocation.parse(ability.name()).getPath() + (hammerStrength > 0f ? "/" + Math.round(hammerStrength * 100f) : "");
        float floor = hammerStrength * (1f - ModularTuning.HAMMER_SHORT_REFUSE);
        return line(path, (s, l) -> ToolAbilities.can(s, ability) && !ModularStacks.broken(s) && (hammerStrength <= 0f || ModularHandTool.blow(s) >= floor),
                s -> Math.max(1, s.getMaxDamage() - s.getDamageValue()));
    }

    /** A fastener of a form the need accepts, the best first. */
    static ResourceLocation fastener(Fasteners.Need need) {
        String path = "bench/fastener/" + Integer.toHexString(java.util.Objects.hash(need.forms(), need.notForms()));
        return line(path, (s, l) -> Fasteners.quality(s, need) > 0, s -> Fasteners.quality(s, need));
    }

    /** A treatise (or a binder of them) that holds every volume the school field names. */
    static ResourceLocation treatise(String field) {
        String path = "bench/treatise/" + field.replace(':', '_').replace('+', '-');
        return line(path, (s, l) -> School.met(Treatises.mask(s), field), s -> 1);
    }
}
