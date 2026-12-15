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

    /** Every app that needs a disk, in the order the creative tab lists them. */
    public static final List<String> DISK_APPS = List.of("scope", "linkmap", "notes", "converter", "calc", "power", "arcade", "cabinet", "puzzlehall", "cardtable", "edutainment", "blueprint", "network", "desktop", "kobald", "ked", "honeycrisp", "portholez", "viz", "edmac", "commander", "exploder", "seeker");

    /**
     * The jobs that more than one app disk can fill, each with its variants in priority order (the first is the default). An app not named
     * here is its own job (the arcade discs are each their own, so any number of them run at once, each in its own window). A Computer runs one variant of a job at a time: the first of these that is installed; a second disk of the same
     * job stays in its bay or on the disk but does nothing until the first goes.
     */
    public static final Map<String, List<String>> JOBS = Map.of("desktop", List.of("desktop", "kobald", "ked", "honeycrisp", "portholez"), "editor", List.of("viz", "edmac"), "files", List.of("commander", "exploder", "seeker"));

    private ComputerApps() {
    }

    /** The job an app fills: its key in {@link #JOBS}, or its own id. */
    public static String jobOf(String id) {
        for (Map.Entry<String, List<String>> job : JOBS.entrySet())
            if (job.getValue().contains(id))
                return job.getKey();
        return id;
    }

    /** The variants of a job in priority order. */
    public static List<String> variants(String job) {
        return JOBS.getOrDefault(job, List.of(job));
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
