// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.malum;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * Everything of Malum 1.8.2 that Feedback's code touches, in this one class (1.9.0 renames and rewrites these types, so the swap is
 * here), reached by method handle so no Malum type is linked and nothing loads without the mod. Malum's licence is unsettled
 * (declared LGPL-3.0-or-later; the released 1.8.2 jar states All Rights Reserved), so only names and signatures are used.
 *
 * <p>Taken from Malum: the attachment {@code MalumAttachmentTypes.LIVING_SOUL_INFO} (a {@code Supplier} of an
 * {@code AttachmentType<LivingSoulData>}) and {@code LivingSoulData.setExposed()}, which is what Malum's own
 * {@code SoulDataHandler.exposeSoul} calls on a hit by a soul-shatter weapon. Rejected: the item tag
 * {@code malum:soul_shatter_capable_weapon} (a tag would give every modular build the effect; the material perk does it by part), its
 * spirit, rite and soul ward systems, and every asset.
 */
public final class MalumCompat {

    public static final String MOD = "malum";

    private static boolean tried;
    private static AttachmentType<Object> soulInfo;
    private static MethodHandle setExposed, dropsSpirits, soulless, wardAmount;
    private static AttachmentType<Object> wardInfo;

    private MalumCompat() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD);
    }

    @SuppressWarnings("unchecked")
    private static synchronized void bind() {
        if (tried)
            return;
        tried = true;
        if (!loaded())
            return;
        try {
            Supplier<AttachmentType<Object>> supplier = (Supplier<AttachmentType<Object>>) Class.forName("com.sammy.malum.registry.common.MalumAttachmentTypes")
                    .getField("LIVING_SOUL_INFO").get(null);
            soulInfo = supplier.get();
            setExposed = MethodHandles.publicLookup().findVirtual(Class.forName("com.sammy.malum.common.data.attachment.soul_data.LivingSoulData"),
                    "setExposed", MethodType.methodType(void.class));
            Class<?> data = Class.forName("com.sammy.malum.common.data.attachment.soul_data.LivingSoulData");
            dropsSpirits = MethodHandles.publicLookup().findVirtual(data, "shouldDropSpirits", MethodType.methodType(boolean.class));
            soulless = MethodHandles.publicLookup().findVirtual(data, "isSoulless", MethodType.methodType(boolean.class));
            wardInfo = ((Supplier<AttachmentType<Object>>) Class.forName("com.sammy.malum.registry.common.MalumAttachmentTypes").getField("SOUL_WARD").get(null)).get();
            wardAmount = MethodHandles.publicLookup().findVirtual(Class.forName("com.sammy.malum.common.data.attachment.SoulWardData"), "getSoulWard", MethodType.methodType(double.class));
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            Feedback.LOGGER.warn("Malum is present but its soul exposure could not be bound (1.8.2 expected): {}", e.toString());
            soulInfo = null;
            setExposed = dropsSpirits = soulless = wardAmount = null;
        }
    }

    /**
     * The {@code soul_edge} perk: a blow with the part (held, worn back at whoever struck the wearer, or a machine head's strike) exposes
     * {@code target}'s soul as Malum's own soul-shatter weapons do. A machine's kill is allowed (consistency: the part does it wherever it
     * goes); the spirits fall where the victim stood.
     */
    public static void expose(ServerLevel level, LivingEntity target, LivingEntity striker) {
        bind();
        if (soulInfo == null)
            return;
        try {
            setExposed.invoke(target.getData(soulInfo));
        } catch (Throwable t) {
            // a creature that cannot be exposed (a soulless one) is left alone
        }
    }

    /** A creature's soul: 0 whole, 1 exposed (a kill now sheds spirits), 2 spent (soulless), -1 when Malum cannot say. */
    public static int soulState(LivingEntity target) {
        bind();
        if (soulInfo == null)
            return -1;
        try {
            Object data = target.getData(soulInfo);
            return (boolean) soulless.invoke(data) ? 2 : (boolean) dropsSpirits.invoke(data) ? 1 : 0;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** The soul ward {@code who} holds now, in Malum's points of damage it can still absorb; -1 when Malum cannot say. */
    public static double ward(LivingEntity who) {
        bind();
        if (wardInfo == null)
            return -1;
        try {
            return (double) wardAmount.invoke(who.getData(wardInfo));
        } catch (Throwable t) {
            return -1;
        }
    }

    // --- Infernal furnace rite ---------------------------------------------------------------------------------------------------

    /** Tu a vessel gains per unit of rite impact (a rite pulse is about twenty), STAND-IN: slow against a firebox, so the rite helps a fire and is no fire. */
    public static final float RITE_TU_PER_IMPACT = 0.6f;
    /** The rite only warms a vessel that is already hot, and never past this: a quickened fire, not a made one. */
    public static final float RITE_MIN_TU = 400f, RITE_CEILING_TU = 1300f;

    /** The infernal furnace rite reaches {@code pos}: a thermal vessel there that is already burning warms toward the ceiling. */
    public static void quickenVessel(ServerLevel level, net.minecraft.core.BlockPos pos, float impact) {
        if (io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(pos)) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body) {
            float now = body.getTemperature().value();
            if (now >= RITE_MIN_TU && now < RITE_CEILING_TU)
                body.setTemperature(new io.github.soundgoodizerfan.feedback.core.unit.Tu(Math.min(RITE_CEILING_TU, now + RITE_TU_PER_IMPACT * 20f * impact)));
        }
    }

    // --- Soul ward ---------------------------------------------------------------------------------------------------------------

    /** Share of its usual absorption a soul ward keeps against a Feedback hazard (heat, scald, acid, current): arcana turns a blow, not a burn. STAND-IN. */
    public static final float HAZARD_ABSORPTION = 0.35f;
    private static final net.minecraft.tags.TagKey<net.minecraft.world.damagesource.DamageType> POOR = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "soul_ward_poor"));

    /** Called from {@link #initCommon}: Malum's {@code ModifySoulWardPropertiesEvent} lowers a ward's absorption for the damage types of {@link #POOR}. */
    @SuppressWarnings("unchecked")
    public static void initCommon() {
        try {
            Class<net.neoforged.bus.api.Event> event = (Class<net.neoforged.bus.api.Event>) Class.forName("com.sammy.malum.core.systems.events.ModifySoulWardPropertiesEvent");
            java.lang.reflect.Method source = Class.forName("com.sammy.malum.core.systems.events.SoulWardEvent").getMethod("getSource");
            var l = MethodHandles.publicLookup();
            MethodHandle getPhys = l.findVirtual(event, "getNewPhysicalDamageAbsorption", MethodType.methodType(double.class));
            MethodHandle setPhys = l.findVirtual(event, "setNewPhysicalDamageAbsorption", MethodType.methodType(void.class, double.class));
            MethodHandle getMagic = l.findVirtual(event, "getNewMagicDamageAbsorption", MethodType.methodType(double.class));
            MethodHandle setMagic = l.findVirtual(event, "setNewMagicDamageAbsorption", MethodType.methodType(void.class, double.class));
            // A soul that is about to shatter (exposed, not spent) pulses every Soul Trigger in reach, before Malum's own death handler spends it.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false,
                    net.neoforged.neoforge.event.entity.living.LivingDeathEvent.class, d -> {
                        if (!d.getEntity().level().isClientSide && soulState(d.getEntity()) == 1)
                            if (d.getEntity().level() instanceof net.minecraft.server.level.ServerLevel freed)
                                io.github.soundgoodizerfan.feedback.fitting.mount.InstrumentStore.listening(freed,
                                        (mount, listener) -> listener.soulFreed(mount, d.getEntity().position()));
                    });
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, event, e -> {
                try {
                    if (((net.minecraft.world.damagesource.DamageSource) source.invoke(e)).is(POOR)) {
                        setPhys.invoke(e, (double) getPhys.invoke(e) * HAZARD_ABSORPTION);
                        setMagic.invoke(e, (double) getMagic.invoke(e) * HAZARD_ABSORPTION);
                    }
                } catch (Throwable t) {
                    // a ward that cannot be asked absorbs as it did
                }
            });
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("Malum is present but its soul ward could not be hooked (1.8.2 expected): {}", e.toString());
        }
    }

    // --- Encyclopedia Arcana (1.8.2: AbstractProgressionCodexScreen posts SetupMalumCodexEntriesEvent while laying out) ----------------

    /** One entry: its id (title key {@code malum.gui.book.entry.<id>}), where it sits, the icon item, and its page count (lang {@code ...page.text.<id>.<n>}). */
    private record Entry(String id, int x, int y, String icon, int pages) {
    }

    /** Placements are STAND-INS picked blind: the screen has no free-cell query; adjust against the real map. */
    private static final Entry[] ENTRIES = {
            new Entry("feedback.soul_edge", 14, 6, "malum:soul_stained_steel_ingot", 2),
            new Entry("feedback.cast_iron", 14, 9, "minecraft:iron_ingot", 2),
            new Entry("feedback.spirit_gauge", 17, 6, "feedback:spirit_gauge", 2),
            new Entry("feedback.furnaces", 17, 9, "minecraft:furnace", 1),
    };

    /** Client only, when Malum is loaded: puts Feedback's entries on the Arcana codex screen. Called from {@code Feedback}. */
    @SuppressWarnings("unchecked")
    public static void initClient() {
        try {
            Class<net.neoforged.bus.api.Event> event = (Class<net.neoforged.bus.api.Event>) Class.forName("com.sammy.malum.core.systems.events.SetupMalumCodexEntriesEvent");
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, event, MalumCompat::codex);
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("Malum is present but its codex could not be hooked (1.8.2 expected): {}", e.toString());
        }
    }

    private static void codex(net.neoforged.bus.api.Event event) {
        try {
            Object screen = event.getClass().getMethod("getScreen").invoke(event);
            if (!screen.getClass().getName().endsWith(".ArcanaProgressionScreen"))
                return;
            Class<?> headline = Class.forName("com.sammy.malum.client.screen.codex.pages.text.HeadlineTextPage");
            Class<?> text = Class.forName("com.sammy.malum.client.screen.codex.pages.text.TextPage");
            Class<?> page = Class.forName("com.sammy.malum.client.screen.codex.pages.BookPage");
            Class<?> builder = Class.forName("com.sammy.malum.client.screen.codex.BookEntryBuilder");
            java.lang.reflect.Method addPage = builder.getMethod("addPage", page);
            java.lang.reflect.Method configure = Class.forName("com.sammy.malum.client.screen.codex.PlacedBookEntryBuilder").getMethod("configureWidget", java.util.function.Consumer.class);
            java.lang.reflect.Method setIcon = Class.forName("com.sammy.malum.client.screen.codex.objects.progression.ProgressionEntryObject")
                    .getMethod("setIcon", net.minecraft.world.item.Item.class);
            java.lang.reflect.Method addEntry = Class.forName("com.sammy.malum.client.screen.codex.PlacedEntryAcceptor")
                    .getMethod("addEntry", String.class, int.class, int.class, java.util.function.Consumer.class);
            for (Entry e : ENTRIES) {
                net.minecraft.world.item.Item icon = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(e.icon()));
                java.util.function.Consumer<Object> build = b -> {
                    try {
                        addPage.invoke(b, headline.getConstructor(String.class).newInstance(e.id()));
                        for (int n = 1; n <= e.pages(); n++)
                            addPage.invoke(b, text.getConstructor(String.class).newInstance(e.id() + "." + n));
                        java.util.function.Consumer<Object> widget = w -> {
                            try {
                                setIcon.invoke(w, icon);
                            } catch (ReflectiveOperationException ex) {
                                // an entry without its icon still shows
                            }
                        };
                        configure.invoke(b, widget);
                    } catch (ReflectiveOperationException ex) {
                        Feedback.LOGGER.warn("Malum codex entry {} could not be built: {}", e.id(), ex.toString());
                    }
                };
                addEntry.invoke(screen, e.id(), e.x(), e.y(), build);
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            Feedback.LOGGER.warn("Malum codex entries could not be added: {}", ex.toString());
        }
    }
}
