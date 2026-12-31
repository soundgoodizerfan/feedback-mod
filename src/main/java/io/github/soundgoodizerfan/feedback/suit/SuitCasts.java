// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.List;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The suit's casts as the cast keys see them. A worn exo piece bakes the casts its modules give into {@code feedback:grants} ({@link #grantsOf}),
 * as a ring grants its jewel cast; {@code Casts.find} asks {@link #cast} for an id with the {@code suit_} prefix. A suit cast costs no stamina and
 * has no skill-tree rearm: the suit pays charge and heat as {@code SuitServer.cast} does, and its cooldown is the suit's ({@link SuitServer#wait}).
 */
public final class SuitCasts {

    private SuitCasts() {
    }

    private static final java.util.Map<String, Casts.Cast> CACHE = new java.util.HashMap<>();

    /** Whether {@code id} names a suit cast. */
    public static boolean is(String id) {
        return id.startsWith(SuitCast.PREFIX);
    }

    /** The cast of suit technique {@code id}, or null. */
    public static Casts.Cast cast(String id) {
        SuitCast c = SuitCast.of(id);
        if (c == null)
            return null;
        // the suit is asked first, then the exo bracer
        return CACHE.computeIfAbsent(id, k -> new Casts.Cast(k, 0, false, p -> SuitServer.cast(p, c) || Wrist.cast(p, c),
                c.held() ? new Casts.Hold(0, p -> SuitServer.holding(p, c) || Wrist.holding(p, c), p -> {
                    SuitServer.letGo(p, c);
                    Wrist.letGo(p, c);
                }) : null));
    }

    /** The suit technique ids a wearer's worn pieces grant, for the equip screen. */
    public static List<String> owned(net.minecraft.world.entity.LivingEntity who) {
        List<String> out = new java.util.ArrayList<>();
        for (ResourceLocation g : io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.grants(who))
            if (is(g.getPath()) && !out.contains(g.getPath()))
                out.add(g.getPath());
        return out;
    }

    /** The cooldown {@code Casts} shows for {@code id}: 0 when ready. With both the suit and the bracer giving it, the sooner of the two. */
    public static int wait(net.minecraft.server.level.ServerPlayer p, String id) {
        SuitCast c = SuitCast.of(id);
        if (c == null)
            return 0;
        if (!Wrist.gives(p, c))
            return SuitServer.wait(p, c);
        return SuitServer.gives(p, c) ? Math.min(SuitServer.wait(p, c), Wrist.wait(p, c)) : Wrist.wait(p, c);
    }

    /** The cast bits the modules fitted in a piece's upgrade slots give on the piece worn in {@code slot}, from its baked figures. */
    public static int mask(ModularFigures f, EquipmentSlot slot) {
        int piece = switch (slot) {
            case HEAD -> SuitModules.HEAD;
            case CHEST -> SuitModules.CHEST;
            case LEGS -> SuitModules.LEGS;
            case FEET -> SuitModules.FEET;
            default -> -1;
        };
        return mask(f, piece);
    }

    /** The cast bits of the modules fitted in a piece ({@link SuitModules#HEAD} .. {@link SuitModules#HANDS}), from its baked figures. */
    public static int mask(ModularFigures f, int piece) {
        if (piece < 0)
            return 0;
        int mask = 0;
        for (int i = 0; i < Fig.ATTACHMENTS; i++) {
            int mech = Math.round(f.get(Fig.att(i)));
            int fn = SuitModules.function(mech, piece);
            if (fn > 0 && mech == SuitModules.MOUNT && SuitMounts.pieceOf(Math.round(f.get(Fig.xtr(i)))) != piece)
                continue;
            if (fn > 0 && f.get(Fig.pow(i)) > 0f)
                mask |= SuitModules.casts(fn, Math.round(f.get(Fig.sup(i))));
        }
        return mask;
    }

    /** The technique ids a worn piece grants from its baked figures. */
    public static List<ResourceLocation> grantsOf(ModularFigures f, EquipmentSlot slot) {
        return SuitCast.grants(mask(f, slot));
    }

    /** The technique ids an exo bracer grants from its baked figures. */
    public static List<ResourceLocation> wrist(ModularFigures f) {
        return SuitCast.grants(mask(f, SuitModules.WRIST));
    }

    /** The technique ids an exo glove grants from its baked figures. */
    public static List<ResourceLocation> glove(ModularFigures f) {
        return SuitCast.grants(mask(f, SuitModules.HANDS));
    }
}
