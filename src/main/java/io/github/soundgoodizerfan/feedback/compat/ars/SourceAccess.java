// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;

/**
 * Reads and draws off the Source stored in an Ars Nouveau block (a Source Jar, a relay, a Sourcelink) beside ours, through its public
 * {@code ars_nouveau:source} block capability. Method handles, as with the Thaumaturge readers: no Ars type appears in a signature here, so
 * this class loads without the mod and reads nothing and draws nothing when it is absent.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the id of the public Source capability and
 * the signatures of {@code ISourceCap.getSource/getSourceCapacity/extractSource}. Rejected: its code, assets and values, and its Source
 * network search ({@code SourceManager}); Feedback blocks read only the block they touch.
 */
public final class SourceAccess {

    private static boolean ready;
    private static boolean usable;
    private static BlockCapability<Object, Direction> source;
    private static MethodHandle stored;
    private static MethodHandle capacity;
    private static MethodHandle extract;

    private SourceAccess() {
    }

    /** Whether Ars Nouveau is loaded and its Source capability could be reached. */
    public static boolean present() {
        init();
        return usable;
    }

    /** The first Source store touching {@code pos} (any face), as the handle the other calls take, or null. */
    public static Object around(Level level, BlockPos pos) {
        if (!present())
            return null;
        for (Direction face : Direction.values()) {
            Object s = at(level, pos.relative(face), face.getOpposite());
            if (s != null)
                return s;
        }
        return null;
    }

    /** The Source store of the block at {@code pos} as seen from {@code face}, or null. */
    public static Object at(Level level, BlockPos pos, Direction face) {
        if (!present())
            return null;
        try {
            return level.getCapability(source, pos, face);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Source held by a store from {@link #at}. */
    public static int stored(Object store) {
        try {
            return (int) stored.invoke(store);
        } catch (Throwable t) {
            return fail(t);
        }
    }

    /** Source a store from {@link #at} can hold. */
    public static int capacity(Object store) {
        try {
            return (int) capacity.invoke(store);
        } catch (Throwable t) {
            return fail(t);
        }
    }

    /** Draws up to {@code amount} Source out of a store from {@link #at}; returns what came out. */
    public static int draw(Object store, int amount) {
        if (amount <= 0)
            return 0;
        try {
            return (int) extract.invoke(store, amount, false);
        } catch (Throwable t) {
            fail(t);
            return 0;
        }
    }

    private static int fail(Throwable t) {
        Feedback.LOGGER.warn("ars: the Source capability stopped answering ({}); Source blocks read nothing from now on", t.toString());
        usable = false;
        return 0;
    }

    @SuppressWarnings("unchecked")
    private static synchronized void init() {
        if (ready)
            return;
        ready = true;
        if (!ModList.get().isLoaded("ars_nouveau"))
            return;
        try {
            Class<?> cap = Class.forName("com.hollingsworth.arsnouveau.api.source.ISourceCap");
            // The same interned capability object Ars registered: created by name and type, returned when it already exists.
            source = (BlockCapability<Object, Direction>) (BlockCapability<?, Direction>) BlockCapability.createSided(ResourceLocation.parse("ars_nouveau:source"), cap);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            stored = lookup.findVirtual(cap, "getSource", MethodType.methodType(int.class)).asType(MethodType.methodType(int.class, Object.class));
            capacity = lookup.findVirtual(cap, "getSourceCapacity", MethodType.methodType(int.class)).asType(MethodType.methodType(int.class, Object.class));
            extract = lookup.findVirtual(cap, "extractSource", MethodType.methodType(int.class, int.class, boolean.class))
                    .asType(MethodType.methodType(int.class, Object.class, int.class, boolean.class));
            usable = true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            Feedback.LOGGER.warn("ars: Ars Nouveau is present but its Source capability could not be reached ({}); Source blocks read nothing", e.toString());
        }
    }
}
