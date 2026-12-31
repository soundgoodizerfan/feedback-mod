// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * The apps that come on disks. A Floppy Disk with the {@code app} component carries one, and the app runs on a Computer exactly while
 * that disk sits in one of its four drive bays: pull the disk and the app's window closes, put it in another Computer and the app is
 * there. The core apps (Drive, Editor, Settings, Monitor, Links, Terminal) are built in. A disk with an app is not a program medium: the
 * Computer will not edit, run or copy onto it.
 */
public final class ComputerApps {

    /**
     * One blob that comes on a disk: its id (the disk's {@code app} component, the lang key {@code item.feedback.app.<id>} and the desktop entry's id) and
     * its {@code job}. Blobs that share a job are variants of it, and the first listed that is installed runs; a blob that is its own job runs beside the others.
     */
    public record AppDef(String id, String job) {
        static AppDef of(String id) {
            return new AppDef(id, id);
        }

        static AppDef of(String id, String job) {
            return new AppDef(id, job);
        }
    }

    /** Every blob that needs a disk, in the order the creative tab lists them; a job's variants are priority-ordered by their place here (the first is the default). */
    public static final List<AppDef> ALL = List.of(AppDef.of("scope"), AppDef.of("linkmap"), AppDef.of("notes"), AppDef.of("converter"), AppDef.of("calc"),
            AppDef.of("power"), AppDef.of("arcade"), AppDef.of("cabinet"), AppDef.of("puzzlehall"), AppDef.of("cardtable"), AppDef.of("edutainment"),
            AppDef.of("blueprint"), AppDef.of("network"), AppDef.of("desktop"), AppDef.of("kobald", "desktop"), AppDef.of("ked", "desktop"),
            AppDef.of("honeycrisp", "desktop"), AppDef.of("portholez", "desktop"), AppDef.of("viz", "editor"), AppDef.of("edmac", "editor"),
            AppDef.of("commander", "files"), AppDef.of("exploder", "files"), AppDef.of("seeker", "files"),
            // these four run on an exo bracer (suit/WristBlobs); a Computer's window for one only says so
            AppDef.of("targeting"), AppDef.of("pager"), AppDef.of("breadcrumbs"), AppDef.of("deadman"));

    /** Every blob id in {@link #ALL} order. */
    public static final List<String> DISK_APPS = ALL.stream().map(AppDef::id).toList();

    private static final Map<String, String> JOB_OF = ALL.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(AppDef::id, AppDef::job));

    private ComputerApps() {
    }

    /** The job an app fills, or its own id. */
    public static String jobOf(String id) {
        return JOB_OF.getOrDefault(id, id);
    }

    /** The variants of a job in priority order. */
    public static List<String> variants(String job) {
        List<String> found = ALL.stream().filter(d -> d.job().equals(job)).map(AppDef::id).toList();
        return found.isEmpty() ? List.of(job) : found;
    }

    /** The variant of {@code job} that runs, given which app ids are present on the Computer; null when none is. */
    public static String active(String job, Predicate<String> present) {
        for (String id : variants(job))
            if (present.test(id))
                return id;
        return null;
    }

    /** Whether the app {@code id} runs: it is present and no variant ahead of it in its job is. */
    public static boolean runs(String id, Predicate<String> present) {
        return id.equals(active(jobOf(id), present));
    }

    /** The app a stack carries, or null for none (or an id nothing here knows). */
    public static String idOf(ItemStack stack) {
        String id = stack.isEmpty() ? null : stack.get(FDataComponents.APP.get());
        return id != null && DISK_APPS.contains(id) ? id : null;
    }

    public static boolean isApp(ItemStack stack) {
        return idOf(stack) != null;
    }

    /** Whether any of the first {@code bays} slots of {@code container} holds a disk with {@code id}. */
    public static boolean installed(Container container, int bays, String id) {
        for (int i = 0; i < bays; i++)
            if (id.equals(idOf(container.getItem(i))))
                return true;
        return false;
    }

    /** A Floppy Disk carrying the app, named for it. */
    public static ItemStack disk(String id) {
        ItemStack stack = new ItemStack(FItems.FLOPPY_DISK.get());
        stack.set(FDataComponents.APP.get(), id);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.feedback.app." + id));
        return stack;
    }
}
