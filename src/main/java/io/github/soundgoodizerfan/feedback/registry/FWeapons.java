// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.weapon.FireMode;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.CartridgeItem;
import io.github.soundgoodizerfan.feedback.weapon.Magazine;
import io.github.soundgoodizerfan.feedback.weapon.MagazineItem;
import io.github.soundgoodizerfan.feedback.weapon.MagazineSize;
import io.github.soundgoodizerfan.feedback.weapon.ReloadingPressBlock;
import io.github.soundgoodizerfan.feedback.weapon.ReloadingPressBlockEntity;
import io.github.soundgoodizerfan.feedback.weapon.FirearmItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Weapons: every gun registration in one place ({@code docs/specs/feedback_guns_spec.md}). */
public class FWeapons {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Feedback.MOD_ID);

    /** The rounds a magazine or a gun's well holds (spec 5). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Magazine>> MAGAZINE =
            COMPONENTS.register("magazine", () -> DataComponentType.<Magazine>builder()
                    .persistent(Magazine.CODEC)
                    .networkSynchronized(Magazine.STREAM_CODEC)
                    .build());

    /** The round in the chamber, if any: what the next trigger pull fires. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Cartridge>> CHAMBER =
            COMPONENTS.register("chamber", () -> DataComponentType.<Cartridge>builder()
                    .persistent(Cartridge.CODEC)
                    .networkSynchronized(Cartridge.STREAM_CODEC)
                    .build());

    /**
     * Damage this gun has taken from overpressure, 0 up; at 1 it is spent. Kept apart from wear
     * (spec 6: worn against damaged by overpressure are two lines), and it is misuse's record.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> GUN_DAMAGE =
            COMPONENTS.register("gun_damage", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.FLOAT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT)
                    .build());

    /** Bore erosion: 0 as built, rising with use and with heat. Condition is 1 - wear, floored. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> GUN_WEAR =
            COMPONENTS.register("gun_wear", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.FLOAT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT)
                    .build());

    /** What one trigger pull does. Absent means automatic, which is what held fire always was. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FireMode>> FIRE_MODE =
            COMPONENTS.register("fire_mode", () -> DataComponentType.<FireMode>builder()
                    .persistent(FireMode.CODEC)
                    .networkSynchronized(FireMode.STREAM_CODEC)
                    .build());

    /** A Mechanical Hammer cam's pattern: the name of the forged shape (a variant with a rhythm) whose notes it plays. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> HAMMER_CAM =
            COMPONENTS.register("hammer_cam", () -> DataComponentType.<String>builder()
                    .persistent(com.mojang.serialization.Codec.STRING)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                    .build());

    /** Grit loaded in a waterjet cutter head, in cuts' worth (garnet or any hard grit stirred into the jet). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> NOZZLE_GRIT =
            COMPONENTS.register("nozzle_grit", () -> DataComponentType.<Integer>builder()
                    .persistent(com.mojang.serialization.Codec.intRange(0, 100000))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** How abrasive the grit in a waterjet head is (the last grit loaded, averaged by amount): it sets how fast the nozzle wears. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> NOZZLE_GRIT_ABRASIVENESS =
            COMPONENTS.register("nozzle_grit_abrasiveness", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.floatRange(0f, 1f))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT)
                    .build());

    /** The picture a photograph carries. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<io.github.soundgoodizerfan.feedback.item.Photo>> PHOTO =
            COMPONENTS.register("photo", () -> DataComponentType.<io.github.soundgoodizerfan.feedback.item.Photo>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.item.Photo.CODEC)
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.item.Photo.STREAM_CODEC)
                    .build());

    /** A radio set's band, 1 to {@code RadioTuning.BANDS}; absent reads 1. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RADIO_BAND =
            COMPONENTS.register("radio_band", () -> DataComponentType.<Integer>builder()
                    .persistent(com.mojang.serialization.Codec.intRange(1, 16))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** The conductivity of the conductor a radio set's antenna is made of, copper 1; absent is copper (wire wound on). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> RADIO_ANTENNA_CONDUCTIVITY =
            COMPONENTS.register("radio_antenna_conductivity", () -> DataComponentType.<Float>builder()
                    .persistent(com.mojang.serialization.Codec.floatRange(0f, 100f))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.FLOAT)
                    .build());

    /** A radio set's antenna length in mm of wire wound on; absent is none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RADIO_ANTENNA_MM =
            COMPONENTS.register("radio_antenna_mm", () -> DataComponentType.<Integer>builder()
                    .persistent(com.mojang.serialization.Codec.intRange(0, 100000))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** A bipod's last order: game time plus one when told to deploy, minus that when told to fold; absent is folded since forever. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> BIPOD_AT =
            COMPONENTS.register("bipod_at", () -> DataComponentType.<Long>builder()
                    .persistent(com.mojang.serialization.Codec.LONG)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG)
                    .build());

    /** A lit reticle's shutter: present and true when it is shut. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> RETICLE_SHUT =
            COMPONENTS.register("reticle_shut", () -> DataComponentType.<Boolean>builder()
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
                    .build());

    /** A round too weak to leave the muzzle is lodged in the bore: the next shot into the obstructed barrel is the hazard, until a cleaning rod clears it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> GUN_LODGED =
            COMPONENTS.register("gun_lodged", () -> DataComponentType.<Boolean>builder()
                    .persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL)
                    .build());

    /** A fuse-control launcher's selected fuse mode ({@code SmartFuse.Mode} ordinal). Absent reads the round's own fuse. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FUSE_MODE =
            COMPONENTS.register("fuse_mode", () -> DataComponentType.<Integer>builder()
                    .persistent(com.mojang.serialization.Codec.intRange(0, 8))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** A magazine item's size band, and on a gun the size of the magazine in it (spec 12). Absent reads standard. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MagazineSize>> MAGAZINE_SIZE =
            COMPONENTS.register("magazine_size", () -> DataComponentType.<MagazineSize>builder()
                    .persistent(MagazineSize.CODEC)
                    .networkSynchronized(MagazineSize.STREAM_CODEC)
                    .build());

    /** What a loaded round is. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Cartridge>> CARTRIDGE =
            COMPONENTS.register("cartridge", () -> DataComponentType.<Cartridge>builder()
                    .persistent(Cartridge.CODEC)
                    .networkSynchronized(Cartridge.STREAM_CODEC)
                    .build());

    public static final DeferredItem<CartridgeItem> CARTRIDGE_ITEM = ITEMS.register("cartridge",
            () -> new CartridgeItem(new Item.Properties()));

    public static final DeferredItem<MagazineItem> MAGAZINE_ITEM = ITEMS.register("magazine",
            () -> new MagazineItem(new Item.Properties()));

    /** Seats a case, a charge and a projectile (spec 5). */
    public static final DeferredBlock<ReloadingPressBlock> RELOADING_PRESS = BLOCKS.register("reloading_press",
            () -> new ReloadingPressBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> RELOADING_PRESS_ITEM = ITEMS.registerSimpleBlockItem(RELOADING_PRESS);

    /** A placed explosive, packed by hand and lit by anything hot (guns spec 13.4a). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.weapon.DemolitionChargeBlock> DEMOLITION_CHARGE =
            BLOCKS.register("demolition_charge", () -> new io.github.soundgoodizerfan.feedback.weapon.DemolitionChargeBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.5f).sound(SoundType.GRASS)));

    public static final DeferredItem<BlockItem> DEMOLITION_CHARGE_ITEM = ITEMS.registerSimpleBlockItem(DEMOLITION_CHARGE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.weapon.DemolitionChargeBlockEntity>> DEMOLITION_CHARGE_ENTITY =
            BLOCK_ENTITIES.register("demolition_charge", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.weapon.DemolitionChargeBlockEntity::new, DEMOLITION_CHARGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReloadingPressBlockEntity>> PRESS_ENTITY =
            BLOCK_ENTITIES.register("reloading_press",
                    () -> BlockEntityType.Builder.of(ReloadingPressBlockEntity::new, RELOADING_PRESS.get()).build(null));

    /** The parts of one mixture, by material and count: what the press seats as the charge (guns spec 13.4b) and what the mixture table is asked about. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<Cartridge.Charge>>> MIXTURE =
            COMPONENTS.register("mixture", () -> DataComponentType.<java.util.List<Cartridge.Charge>>builder()
                    .persistent(Cartridge.Charge.CODEC.listOf())
                    .networkSynchronized(Cartridge.Charge.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    /** The fluid parts of a mixture (material and mB); absent when it has none. A mixture with any is never a gun charge. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<io.github.soundgoodizerfan.feedback.process.Mixture.FluidPart>>> MIXTURE_FLUID =
            COMPONENTS.register("mixture_fluid", () -> DataComponentType.<java.util.List<io.github.soundgoodizerfan.feedback.process.Mixture.FluidPart>>builder()
                    .persistent(io.github.soundgoodizerfan.feedback.process.Mixture.FluidPart.CODEC.listOf())
                    .networkSynchronized(io.github.soundgoodizerfan.feedback.process.Mixture.FluidPart.STREAM_CODEC.apply(net.minecraft.network.codec.ByteBufCodecs.list()))
                    .build());

    public static final DeferredItem<io.github.soundgoodizerfan.feedback.weapon.MixtureItem> MIXTURE_ITEM =
            ITEMS.register("mixture", () -> new io.github.soundgoodizerfan.feedback.weapon.MixtureItem(
                    new Item.Properties().stacksTo(1)));

    /** Blends loose powders by turning (guns spec 13.4b). */
    public static final DeferredBlock<io.github.soundgoodizerfan.feedback.machine.mixer.MixerBlock> MIXER =
            BLOCKS.register("mixer", () -> new io.github.soundgoodizerfan.feedback.machine.mixer.MixerBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).noOcclusion()));

    public static final DeferredItem<BlockItem> MIXER_ITEM = ITEMS.registerSimpleBlockItem(MIXER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<io.github.soundgoodizerfan.feedback.machine.mixer.MixerBlockEntity>> MIXER_ENTITY =
            BLOCK_ENTITIES.register("mixer", () -> BlockEntityType.Builder
                    .of(io.github.soundgoodizerfan.feedback.machine.mixer.MixerBlockEntity::new, MIXER.get()).build(null));

    /** A gun: a modular item of the gun type, its parts and figures the core's (modular spec 8.3). */
    public static final DeferredItem<FirearmItem> GUN = ITEMS.register("gun", () -> new FirearmItem(new Item.Properties()));

    /** A flintlock: the gun type that needs no blueprint, made at the Engineering Table from forged parts. */
    public static final DeferredItem<FirearmItem> FLINTLOCK = ITEMS.register("flintlock", () -> new FirearmItem(new Item.Properties()));

    /** Spell gun parts, one core role to a weapon: Ars Nouveau's, Iron's Spells' and Goety's. Hidden without their mod ({@code compat/Interop}). */
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem> SOURCE_TUNER =
            spellCore("source_tuner", io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem.Kind.SOURCE);
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem> FIELD_MANIPULATOR =
            spellCore("field_manipulator", io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem.Kind.FIELD);
    public static final DeferredItem<io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem> SOUL_CHANNELER =
            spellCore("soul_channeler", io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem.Kind.SOUL);

    private static DeferredItem<io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem> spellCore(String id,
            io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem.Kind kind) {
        return ITEMS.register(id, () -> new io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem(kind, new Item.Properties().stacksTo(16)));
    }

    private FWeapons() {
    }

    /**
     * A shot is a vibration (spec 11 step 4's owed "gunfire as a vibration"): sculk hears it, and a
     * warden. Three radii, because a game event's reach is fixed per type: an open or braked muzzle
     * carries far, a suppressed one does not ({@code GunTuning.GUN_QUIET_REPORT}).
     */
    public static final DeferredRegister<net.minecraft.world.level.gameevent.GameEvent> GAME_EVENTS =
            DeferredRegister.create(Registries.GAME_EVENT, Feedback.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.gameevent.GameEvent,
            net.minecraft.world.level.gameevent.GameEvent> GUNSHOT =
            GAME_EVENTS.register("gunshot", () -> new net.minecraft.world.level.gameevent.GameEvent(32));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.gameevent.GameEvent,
            net.minecraft.world.level.gameevent.GameEvent> GUNSHOT_QUIET =
            GAME_EVENTS.register("gunshot_quiet", () -> new net.minecraft.world.level.gameevent.GameEvent(8));
    /** An electrical arc ({@code core/electric/Sparks}); heard by the coherer and the cat's whisker. Radius is {@code ElectricTuning.SPARK_RANGE_BLOCKS}. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.gameevent.GameEvent,
            net.minecraft.world.level.gameevent.GameEvent> SPARK =
            GAME_EVENTS.register("spark", () -> new net.minecraft.world.level.gameevent.GameEvent(io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning.SPARK_RANGE_BLOCKS));
    /** A bare supersonic shot: blast and crack both full. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.gameevent.GameEvent,
            net.minecraft.world.level.gameevent.GameEvent> GUNSHOT_THUNDEROUS =
            GAME_EVENTS.register("gunshot_thunderous", () -> new net.minecraft.world.level.gameevent.GameEvent(64));

    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, Feedback.MOD_ID);

    /** The loose rounds a skeleton carries beyond its gun's load; saved with it. */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons.Spares>> SPARES =
            ATTACHMENTS.register("skeleton_spares", () -> net.neoforged.neoforge.attachment.AttachmentType
                    .builder(() -> io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons.Spares.NONE)
                    .serialize(io.github.soundgoodizerfan.feedback.weapon.ArmedSkeletons.Spares.CODEC).build());

    /** The container a village guard is walking to for rounds; not saved (it looks again after a reload). */
    public static final java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType<java.util.Optional<net.minecraft.core.BlockPos>>> GUARD_AMMO_RUN =
            ATTACHMENTS.register("guard_ammo_run", () -> net.neoforged.neoforge.attachment.AttachmentType
                    .builder(() -> java.util.Optional.<net.minecraft.core.BlockPos>empty()).build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        GAME_EVENTS.register(modBus);
        COMPONENTS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
