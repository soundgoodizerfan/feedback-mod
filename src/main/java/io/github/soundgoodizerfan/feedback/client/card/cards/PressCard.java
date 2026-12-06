// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;
import io.github.soundgoodizerfan.feedback.client.card.CardChip;
import io.github.soundgoodizerfan.feedback.client.card.CardDisplay;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardText;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.ReachCard;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.BulletShape;
import io.github.soundgoodizerfan.feedback.weapon.Cartridge;
import io.github.soundgoodizerfan.feedback.weapon.GunTuning;
import io.github.soundgoodizerfan.feedback.weapon.ReloadingPressBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
/**
 * What the Reloading Press makes: one card per round (a bullet shape). The case, the powder and the bullet go in, the finished round
 * comes out. The press names no cartridge -- it seats whatever is in it -- so the powder slot cycles every propellant (the round
 * cycles in step), and the figures of the powder on show (peak pressure, burn rate, charge) are chips that follow it. The slots beside
 * it, dimmed, are what the press takes in addition: a core, a payload and a fuse.
 *
 * @param powders every propellant item, with its material's figures: the powder slot and the round slot cycle these together.
 * @param cases   every case form, every bullet of this shape: what the other two slots accept.
 */
public record PressCard(BulletShape shape, List<Powder> powders, List<Item> cases, List<Item> bullets) implements CardView {

    /** One propellant item and what its material says of it. */
    public record Powder(ResourceLocation material, Item item, float peakPressure, float burnRate) {
    }

    private static final int WIDTH = 160, HEIGHT = 98 + ReachCard.HEIGHT;
    private static final int TITLE_COLOUR = 0xFF3F3F3F, LABEL_COLOUR = 0xFF7A7A7A, VALUE_COLOUR = 0xFF262626;
    private static final int ADD_X = 30, OUT_X = WIDTH - 25, CHIP_Y = 72;
    private static final int BORE = 9;

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.reloading_press");
    }

    private static final java.util.Map<Integer, List<ItemStack>> ADDITIONS = new java.util.HashMap<>();
    private static Object additionsFor;

    /** Every item the press accepts in slot {@code slot} (core 4, payload 5, fuse 6), read once per material table. */
    private static List<ItemStack> accepting(int slot) {
        var materials = ClientMaterials.get();
        if (additionsFor != materials) {
            ADDITIONS.clear();
            additionsFor = materials;
        }
        return ADDITIONS.computeIfAbsent(slot, s -> {
            List<ItemStack> out = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                try {
                    if (ReloadingPressBlockEntity.fits(s, stack, materials))
                        out.add(stack);
                } catch (RuntimeException e) {
                    // an item the press cannot judge without a world is not listed
                }
            }
            return out;
        });
    }

    private ItemStack round(Powder powder) {
        ItemStack round = new ItemStack(FWeapons.CARTRIDGE_ITEM.get());
        Cartridge reference = Cartridge.reference(BORE);
        round.set(FWeapons.CARTRIDGE.get(), new Cartridge(BORE, reference.caseMaterial(),
                List.of(new Cartridge.Charge(powder.material(), GunTuning.GUN_CHARGE_NOMINAL)), reference.projectile(), Optional.empty(),
                shape.shot(), shape, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false));
        return round;
    }

    @Override
    public List<CardSlot> slots() {
        CardLayout builder = new CardLayout();
        builder.addInputSlot(1, 16).setStandardSlotBackground().addItemStacks(cases.stream().map(ItemStack::new).toList());
        builder.addInputSlot(1, 34).setStandardSlotBackground()
                .addItemStacks(powders.stream().map(p -> new ItemStack(p.item(), GunTuning.GUN_CHARGE_NOMINAL)).toList());
        builder.addInputSlot(1, 52).setStandardSlotBackground().addItemStacks(bullets.stream().map(ItemStack::new).toList());
        builder.addInputSlot(ADD_X, 16).setStandardSlotBackground().addItemStacks(accepting(4));
        builder.addInputSlot(ADD_X, 34).setStandardSlotBackground().addItemStacks(accepting(5));
        builder.addInputSlot(ADD_X, 52).setStandardSlotBackground().addItemStacks(accepting(6));
        builder.addOutputSlot(OUT_X, 34).setOutputSlotBackground().addItemStacks(powders.stream().map(this::round).toList());
        return builder.slots();
    }

    /** The powder whose slot is showing now. */
    private Optional<Powder> shown() {
        List<CardSlot> slots = CardDisplay.slots(this);
        if (slots.size() < 2 || slots.get(1).items().isEmpty())
            return Optional.empty();
        ItemStack shown = CardDisplay.shown(slots, 1);
        return powders.stream().filter(p -> shown.is(p.item())).findFirst();
    }

    private List<CardChip> chips() {
        List<CardChip> out = new ArrayList<>();
        shown().ifPresent(p -> {
            out.add(CardChip.prefix(CardChip.Glyph.GAUGE, 1, CHIP_Y, Readout.number(p.peakPressure()), "Pu",
                    List.of(Component.translatable("feedback.jei.press.peak")), List.of(Component.translatable("feedback.jei.unit.pu"))));
            out.add(CardChip.prefix(CardChip.Glyph.FLAME, 74, CHIP_Y, Readout.number(p.burnRate()), "per m",
                    List.of(Component.translatable("feedback.jei.press.burn")), List.of(Component.translatable("feedback.jei.press.burn_unit"))));
        });
        out.add(CardChip.prefix(CardChip.Glyph.WEIGHT, 1, CHIP_Y + 12, String.valueOf(GunTuning.GUN_CHARGE_NOMINAL), "of " + GunTuning.GUN_CHARGE_MAX,
                List.of(Component.translatable("feedback.jei.press.charge", GunTuning.GUN_CHARGE_NOMINAL, GunTuning.GUN_CHARGE_MAX,
                        Math.round(GunTuning.GUN_CHARGE_REF_BORE_MM))), List.of()));
        out.add(CardChip.prefix(CardChip.Glyph.BULLET, 74, CHIP_Y + 12, String.valueOf(BORE), "mm",
                List.of(Component.translatable("feedback.jei.press.bore")), List.of(Component.translatable("feedback.jei.unit.mm"))));
        for (int i = 0; i < 3; i++)
            out.add(CardChip.badge(CardChip.Glyph.OPTIONAL, ADD_X, 16 + 18 * i,
                    List.of(Component.translatable("feedback.jei.press.addition." + i))));
        return out;
    }

    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return CardChip.hover(chips(), mouseX, mouseY);
    }

    @Override
    public void draw(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        CardText.title(graphics, font, Component.translatable("gui.feedback.reloading_press.shape." + shape.getSerializedName())
                .getString().toUpperCase(Locale.ROOT), 1, 1, WIDTH - 2, TITLE_COLOUR);
        graphics.fill(1, 11, WIDTH - 1, 12, 0x40000000);
        for (int i = 0; i < 3; i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(0f, 0f, 250f);
            graphics.fill(ADD_X - 1, 15 + 18 * i, ADD_X + 17, 33 + 18 * i - 1, 0x90C6C6C6);
            graphics.pose().popPose();
        }
        for (int i = 0; i < 4; i++)
            graphics.fill(OUT_X - 18 + i, 38 + i, OUT_X - 17 + i, 46 - i, 0xFF8B8B8B);
        CardChip.drawAll(graphics, chips());
        ReachCard.draw(graphics, WIDTH, 98, io.github.soundgoodizerfan.feedback.instrument.Quantity.PRESSURE, LABEL_COLOUR, VALUE_COLOUR);
    }
}
