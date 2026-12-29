// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.Canned;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.prep.DishItem;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.client.combat.ChargeClient;

import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;

/** Tints each layer of a modular item by the material of the part it draws (layer n is the type's nth role), and a shaped part by its own. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModularClient {

    private ModularClient() {
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register(ModularClient::tint, FModular.items().toArray(net.minecraft.world.item.Item[]::new));
        event.register((stack, layer) -> {
            GearBuild.Fill made = stack.get(FModular.FILL.get());
            // A relic's drawn head is painted whole: no material tints it.
            if (made == null || relicPart(stack) > 0)
                return 0xFFFFFFFF;
            // Of the parts only a loose armour plate or frame has a second layer, the lining it does not hold yet.
            return layer == 0 ? 0xFF000000 | MaterialColors.of(made) : layer == 1 ? GearModels.DEFAULT_SUIT : 0xFFFFFFFF;
        }, FModular.PARTS.stream().map(p -> (net.minecraft.world.item.Item) p.get()).toArray(net.minecraft.world.item.Item[]::new));
    }

    /** A dud draught is tinted by the class it leans toward; a real potion keeps its look. */
    @SubscribeEvent
    public static void registerPotionColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            var state = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.POTION_STATE.get());
            return state != null && state.dud() && state.tint() >= 0 && layer == 0 ? 0xFF000000 | state.tint() : 0xFFFFFFFF;
        }, io.github.soundgoodizerfan.feedback.registry.FItems.POTION.get());
    }

    /** What a jar holds colours it; a serving from the pot shows its two main ingredients in a liquid of them all. */
    @SubscribeEvent
    public static void registerFoodColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            Canned can = stack.get(FDataComponents.CANNED.get());
            if (layer != 1)
                return 0xFFFFFFFF;
            if (can == null)
                return 0xFF000000 | STEW;
            Meal meal = can.food().get(FDataComponents.MEAL.get());
            return 0xFF000000 | (meal != null ? serving(meal, 1) : Material.find(ClientMaterials.known(), can.food())
                    .map(at -> MaterialColors.ofFood(at.id(), at.form()))
                    .orElseGet(() -> MaterialColors.ofItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(can.food().getItem()), STEW)));
        }, FItems.JARRED_FOOD.get());
        // The sauce shows through the bottle; an empty bottle has no overlay.
        event.register((stack, layer) -> layer != 1 ? 0xFFFFFFFF
                : stack.has(FDataComponents.SAUCE_BOTTLE.get()) ? 0xFF000000 | sauceColour(stack) : 0x00FFFFFF, FItems.SAUCE_BOTTLE.get());
        event.register((stack, layer) -> {
            Meal meal = stack.get(FDataComponents.MEAL.get());
            if (layer == 0)
                return 0xFFFFFFFF;
            boolean broth = meal != null && meal.dish().equals("broth");
            // a sauce has no pieces and no glints
            if (layer > 1 && (meal != null && meal.sauce().isPresent() || broth != (layer == 4)))
                return 0x00FFFFFF; // a broth has no pieces, only the glints and herb of layer 4, painted in their own colours
            if (layer == 4)
                return 0xFFFFFFFF;
            return 0xFF000000 | (meal == null ? PLAIN[layer - 1] : serving(meal, layer));
        }, FItems.MEAL.get());
        // Fries and chips are drawn in their own colours; every other slice is a grey shape in its food's colour, with a second layer for a fruit's cut face or a fish's skin.
        event.register((stack, layer) -> {
            if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA) || FoodCut.of(stack) == null)
                return 0xFFFFFFFF;
            ItemStack whole = FoodCut.whole(stack);
            boolean inside = layer == (sliceShape(stack) == FISH ? 0 : 1) || FoodCut.levelOf(stack) == FoodCut.MINCED;
            return 0xFF000000 | Material.find(ClientMaterials.known(), whole).map(at -> sliceColour(at, inside))
                    .orElseGet(() -> flesh(MaterialColors.ofItem(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(whole.getItem()), STEW)));
        }, FItems.FOOD_SLICE.get());
    }

    /** What a fruit's pale flesh leans to, nine parts of this to one of its skin's colour, and what cooking leans a fish's to, a third of the way. */
    private static final int PALE_FLESH = 0xFFF2CE, BROWNED = 0xB87840;

    /**
     * A slice's colour. A fruit and a fish are one colour inside and another outside: as their food says ({@code Food.flesh}, {@code Food.skin}),
     * else a fruit is pale inside, unless it names a skin, when its material's colour is its flesh.
     */
    private static int sliceColour(Material.Located at, boolean inside) {
        return sliceColour(at, inside, flesh(MaterialColors.ofFood(at.id(), at.form())));
    }

    private static int sliceColour(Material.Located at, boolean inside, int own) {
        Material.Food food = at.material().get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.FOOD).orElse(null);
        if (food == null)
            return own;
        java.util.Optional<Integer> said = inside ? food.flesh() : food.skin();
        if (said.isPresent())
            return at.form().equals("cooked") ? net.minecraft.util.FastColor.ARGB32.lerp(0.35f, said.get(), BROWNED) & 0xFFFFFF : said.get();
        boolean pale = inside && at.material().kind().orElse(null) == Material.Kind.FRUIT && food.skin().isEmpty();
        return pale ? net.minecraft.util.FastColor.ARGB32.lerp(0.9f, own, PALE_FLESH) & 0xFFFFFF : own;
    }

    /** The colour a food laid on a placed dish has outside or inside: a slice's, but for a cooked food that says how it looks roasted. */
    public static int laidColour(GearBuild.Fill f, Material m, boolean inside) {
        java.util.Optional<Integer> roasted = !f.form().equals("cooked") ? java.util.Optional.empty()
                : m.get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.FOOD).flatMap(Material.Food::roasted);
        // A chosen colour has no outline averaged into it to make up for.
        int own = MaterialColors.of(f);
        return roasted.orElseGet(() -> sliceColour(new Material.Located(f.material(), m, f.form()), inside, m.color().isPresent() ? own : flesh(own)));
    }

    /** A food's sampled colour averages in its dark outline; its cut face is about this much lighter. */
    private static final float FLESH = 1.4f;

    private static int flesh(int rgb) {
        return Math.min(255, (int) ((rgb >> 16 & 0xFF) * FLESH)) << 16 | Math.min(255, (int) ((rgb >> 8 & 0xFF) * FLESH)) << 8
                | Math.min(255, (int) ((rgb & 0xFF) * FLESH));
    }

    private static final float FISH = 2 / 8f;

    /** {@code feedback:slice}: which shape a slice is drawn as, in eighths. 0 a round, 1 meat, 2 fish, 3 a wedge of fruit, 4 bread, 5 mince. */
    private static float sliceShape(ItemStack stack) {
        if (FoodCut.levelOf(stack) == FoodCut.MINCED)
            return 5 / 8f;
        Material.Kind kind = Material.find(ClientMaterials.known(), FoodCut.whole(stack)).flatMap(at -> at.material().kind()).orElse(null);
        return kind == null ? 0f : switch (kind) {
            case ANIMAL -> 1 / 8f;
            case SEAFOOD -> FISH;
            case FRUIT -> 3 / 8f;
            case DOUGH -> 4 / 8f;
            default -> 0f;
        };
    }

    private static final int BROTH = 0xF4BE4C, STEW = 0xA8683A;
    /** Liquid, first and second pieces: of a stew nobody recorded, and of a scorched one. */
    private static final int[] PLAIN = { STEW, 0xE8842A, 0x8A4A30 }, SCORCHED = { 0x3A2A1E, 0x261C16, 0x4A382C };

    /** What a pot serving looks like on a placed dish, RGB: its liquid, then the two foods there is most of in it, which a broth and a sauce do not show. */
    public static int[] servingColours(ItemStack serving) {
        Meal meal = serving.get(FDataComponents.MEAL.get());
        return meal == null ? PLAIN : meal.sauce().isPresent() || meal.dish().equals("broth") ? new int[] {serving(meal, 1)}
                : new int[] {serving(meal, 1), serving(meal, 2), serving(meal, 3)};
    }

    /** The colour of the sauce in a sauce bottle, as RGB. */
    public static int sauceColour(ItemStack bottle) {
        var held = bottle.get(FDataComponents.SAUCE_BOTTLE.get());
        Meal meal = held == null ? null : held.sauce().get(FDataComponents.MEAL.get());
        return meal == null ? STEW : serving(meal, 1);
    }

    /** Layer 1 is the liquid, its own colour with its ingredients mixed in by share, a quarter in a broth and half in a stew; layers 2 and 3 are the largest and the next. */
    private static int serving(Meal meal, int layer) {
        if (meal.dish().equals("scorched"))
            return SCORCHED[layer - 1];
        if (meal.sauce().isPresent())
            return sauceColour(meal.ingredients(), meal.sauce().get().cook(), meal.sauce().get().bound());
        if (meal.ingredients().isEmpty())
            return meal.dish().equals("broth") ? BROTH : PLAIN[layer - 1];
        List<java.util.Map.Entry<String, Float>> most = new java.util.ArrayList<>(meal.ingredients().entrySet());
        most.sort(java.util.Map.Entry.<String, Float>comparingByValue().reversed().thenComparing(java.util.Map.Entry.comparingByKey()));
        if (layer > 1)
            return food(most.get(Math.min(layer - 2, most.size() - 1)).getKey());
        boolean broth = meal.dish().equals("broth");
        int base = broth ? BROTH : STEW;
        float own = broth ? 3f : 1f;
        float r = (base >> 16 & 0xFF) * own, g = (base >> 8 & 0xFF) * own, b = (base & 0xFF) * own;
        for (var e : most) {
            int rgb = food(e.getKey());
            r += (rgb >> 16 & 0xFF) * e.getValue();
            g += (rgb >> 8 & 0xFF) * e.getValue();
            b += (rgb & 0xFF) * e.getValue();
        }
        return Math.min(255, (int) (r / (own + 1))) << 16 | Math.min(255, (int) (g / (own + 1))) << 8 | Math.min(255, (int) (b / (own + 1)));
    }

    /** What sugar and honey turn when they cook, and the white the fine drops of an emulsion scatter. */
    private static final int CARAMEL = 0xB06020, CREAMY = 0xFFF8E6;

    /** A sauce's colour, RGB: what is in it by share, cooked or raw, and half way to white when all that holds it is an emulsion. */
    private static int sauceColour(java.util.Map<String, Float> ingredients, float cook, float bound) {
        var materials = ClientMaterials.known();
        float r = 0f, g = 0f, b = 0f, all = 0f;
        for (var e : ingredients.entrySet()) {
            var id = Feedback.id(e.getKey());
            Material m = materials.get(id);
            if (m == null)
                continue;
            String form = cook >= 0.5f && m.forms().containsKey("cooked") ? "cooked" : "raw";
            int own = MaterialColors.ofFood(id, form);
            java.util.Optional<Integer> roasted = !form.equals("cooked") ? java.util.Optional.empty()
                    : m.get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.FOOD).flatMap(Material.Food::roasted);
            boolean sweet = m.traits().contains(Material.Trait.SEASONING) && m.traits().contains(Material.Trait.ENRICHING);
            int rgb = sweet && cook >= 0.5f ? CARAMEL
                    : roasted.orElseGet(() -> sliceColour(new Material.Located(id, m, form), false, m.color().isPresent() ? own : flesh(own)));
            r += (rgb >> 16 & 0xFF) * e.getValue();
            g += (rgb >> 8 & 0xFF) * e.getValue();
            b += (rgb & 0xFF) * e.getValue();
            all += e.getValue();
        }
        if (all <= 0f)
            return STEW;
        int mixed = (int) (r / all) << 16 | (int) (g / all) << 8 | (int) (b / all);
        return net.minecraft.util.FastColor.ARGB32.lerp(0.5f * Math.clamp(bound, 0f, 1f), mixed, CREAMY) & 0xFFFFFF;
    }

    /** As above for a sauce lying on a dish. */
    public static int sauceColour(GearBuild.Fill sauce) {
        java.util.Map<String, Float> ingredients = new java.util.HashMap<>();
        sauce.state().forEach((key, share) -> {
            if (key.startsWith(DishBake.ING))
                ingredients.put(key.substring(DishBake.ING.length()), share);
        });
        return sauceColour(ingredients, sauce.state(DishBake.SAUCE_COOK, 0f), sauce.state(DishBake.SAUCE_BOUND, 0f));
    }

    private static int food(String material) {
        return MaterialColors.ofFood(Feedback.id(material), "cooked");
    }

    @SubscribeEvent
    public static void registerExtensions(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent event) {
        event.registerItem(new ChargeClient.Extension(), FModular.HAFTED_TOOL.get());
        event.registerItem(new ShieldRenderer.Extension(), FModular.SHIELD.get());
        // The staff and its loose parts are drawn in boxes, in each piece's own material.
        event.registerItem(new StaffRenderer.Extension(), java.util.stream.Stream.concat(java.util.stream.Stream.of(FModular.STAFF.get()),
                FModular.PARTS.stream().filter(p -> p.getId().getPath().startsWith("staff_")).map(p -> (net.minecraft.world.item.Item) p.get()))
                .toArray(net.minecraft.world.item.Item[]::new));
        event.registerItem(new MoteRenderer.Extension(),io.github.soundgoodizerfan.feedback.registry.FItems.MOTE.get());
        event.registerItem(new GearModels.Extension(), FModular.HELMET.get(), FModular.CHESTPLATE.get(), FModular.LEGGINGS.get(), FModular.BOOTS.get(),
                FModular.EXO_HELM.get(), FModular.EXO_CHEST.get(), FModular.EXO_LEGS.get(), FModular.EXO_BOOTS.get());
        event.registerItem(new io.github.soundgoodizerfan.feedback.client.robot.RobotItemRenderer.Extension(), FModular.ROBOT.get());
        event.registerItem(new io.github.soundgoodizerfan.feedback.client.gun.GunRenderer.Extension(),
                io.github.soundgoodizerfan.feedback.registry.FWeapons.GUN.get(), io.github.soundgoodizerfan.feedback.registry.FWeapons.FLINTLOCK.get(),
                io.github.soundgoodizerfan.feedback.registry.FModular.ELECTRIC_GUN.get(), io.github.soundgoodizerfan.feedback.registry.FModular.LAUNCHER.get(), io.github.soundgoodizerfan.feedback.registry.FModular.CASTER.get());
    }

    /**
     * {@code feedback:variant}: 1 + the index of the first layer's part shape among its role's variants, 0 for the
     * standard shape. Models read it as a threshold, so the highest listed override at or under it wins.
     */
    @SubscribeEvent
    public static void registerProperties(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // 1 for a prototype, on any item: its model names the patched-up look it has then.
            net.minecraft.client.renderer.item.ItemProperties.registerGeneric(Feedback.id("prototype"),
                    (stack, level, entity, seed) -> io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.is(stack) ? 1f : 0f);
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("variant"), (stack, level, entity, seed) -> variant(stack)));
            // The same for the second layer's part (a spellbook's pages).
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("second_variant"), (stack, level, entity, seed) -> variant(stack, 1)));
            // 1 once the type's second role is fitted (the antenna's loading coil), so a model can draw that layer only then.
            FModular.items().forEach(item -> net.minecraft.client.renderer.item.ItemProperties.register(
                    item, Feedback.id("fitted"), (stack, level, entity, seed) -> {
                        GearBuild d = ModularStacks.build(stack);
                        GearType t = d == null ? null : GearData.known().types().get(d.type());
                        return t != null && order(t).size() > 1 && d.fill(order(t).get(1)) != null ? 1f : 0f;
                    }));
            // A bracer whose shell is a relic with a sprite of its own (Feedbacker, Knuckleblaster, Whiplash) shows that sprite.
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.curio("bracer"), Feedback.id("relic"),
                    (stack, level, entity, seed) -> relicSprite(stack));
            // A part made of a relic material (a Frozen Blade's blade) shows the relic's drawn head, as it does on the built tool.
            FModular.PARTS.forEach(part -> net.minecraft.client.renderer.item.ItemProperties.register(
                    part.get(), Feedback.id("relic_part"), (stack, level, entity, seed) -> relicPart(stack)));
            // A shaped part's icon follows its variant too (the bedroll and the flat mattress, the bedstead and the cot).
            FModular.PARTS.forEach(part -> net.minecraft.client.renderer.item.ItemProperties.register(
                    part.get(), Feedback.id("variant"), (stack, level, entity, seed) -> partVariant(stack)));
            // Shears and their loose blade are drawn at the blade's length: 0 the usual, 1 long, 2 longest, 3 short.
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.SHEARS.get(), Feedback.id("shears_length"),
                    (stack, level, entity, seed) -> {
                        GearBuild build = ModularStacks.build(stack);
                        return shearsLength(build == null ? null : build.fill("blade"));
                    });
            FModular.PARTS.stream().filter(part -> part.getId().equals(SHEARS_BLADE)).forEach(part -> net.minecraft.client.renderer.item.ItemProperties.register(
                    part.get(), Feedback.id("shears_length"), (stack, level, entity, seed) -> shearsLength(stack.get(FModular.FILL.get()))));
            // The hafted tool is drawn as its front face's tool: 1 plus the place of the face's head kind in ModularFaces.KINDS.
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.HAFTED_TOOL.get(), Feedback.id("face"),
                    (stack, level, entity, seed) -> face(stack));
            net.minecraft.client.renderer.item.ItemProperties.register(FItems.FOOD_SLICE.get(), Feedback.id("slice"),
                    (stack, level, entity, seed) -> sliceShape(stack));
            // The XP vial shows liquid in its glass once it holds any (1), an empty glass otherwise (0).
            net.minecraft.client.renderer.item.ItemProperties.register(FModular.XP_CONTAINER.get(), Feedback.id("xp_filled"),
                    (stack, level, entity, seed) -> {
                        var store = stack.get(io.github.soundgoodizerfan.feedback.registry.FDataComponents.XP_STORE.get());
                        return store != null && store.points() > 0 ? 1f : 0f;
                    });
            registerDraw();
        });
    }

    /** The vanilla bow and crossbow model predicates, read off the modular bow's and crossbow's own draw time. */
    private static void registerDraw() {
        var bow = FModular.BOW.get();
        net.minecraft.client.renderer.item.ItemProperties.register(bow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack ? 0f
                        : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks())
                                / (ModularStacks.drawTicks(stack) * io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch.drawScale(stack)));
        net.minecraft.client.renderer.item.ItemProperties.register(bow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f);
        var crossbow = FModular.CROSSBOW.get();
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack || net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 0f
                        : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks())
                                / io.github.soundgoodizerfan.feedback.modular.item.ModularCrossbow.loadTicks(stack));
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1f : 0f);
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("charged"), (stack, level, entity, seed) ->
                net.minecraft.world.item.CrossbowItem.isCharged(stack) ? 1f : 0f);
        net.minecraft.client.renderer.item.ItemProperties.register(crossbow, net.minecraft.resources.ResourceLocation.withDefaultNamespace("firework"), (stack, level, entity, seed) ->
                stack.getOrDefault(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES, net.minecraft.world.item.component.ChargedProjectiles.EMPTY)
                        .contains(net.minecraft.world.item.Items.FIREWORK_ROCKET) ? 1f : 0f);
    }

    /** The head kinds in the order the item model's {@code feedback:face} overrides list them: the property is 1 plus a kind's place here. */
    private static final List<String> HEAD_KINDS = List.of("pickaxe_head", "axe_head", "shovel_head", "hoe_head", "hammer_head", "sickle_head",
            "blade", "file_head", "driver_bit", "drill_tip", "pry_head");

    private static float face(ItemStack stack) {
        GearBuild build = ModularStacks.build(stack);
        if (build == null)
            return 0;
        for (GearHead head : GearHead.of(build, GearData.known()))
            if (!head.spent())
                return 1 + HEAD_KINDS.indexOf(head.kind());
        return 0;
    }

    private static final net.minecraft.resources.ResourceLocation SHEARS_BLADE = Feedback.id("shears_blade");

    /** Which length of shears a blade draws as (the {@code feedback:shears_length} property); 0, the usual, for none. */
    private static float shearsLength(GearBuild.Fill blade) {
        GearPart part = blade == null ? null : GearData.known().parts().get(blade.part());
        if (part == null || !part.axes().containsKey("length"))
            return 0;
        float cm = blade.axis("length", part.axes().get("length").def());
        return cm <= ModularTuning.SHEARS_ART_SHORT ? 3 : cm > ModularTuning.SHEARS_ART_LONGEST ? 2 : cm > ModularTuning.SHEARS_ART_LONG ? 1 : 0;
    }

    /** The sockets of {@code type} in order. */
    private static List<String> order(GearType type) {
        return List.copyOf(type.sockets().keySet());
    }

    /** The sprite layer a socket draws on; 9 for none. */
    private static int layer(GearType.Socket socket) {
        var carry = socket.carry().filter(com.google.gson.JsonElement::isJsonObject).map(com.google.gson.JsonElement::getAsJsonObject);
        return carry.isPresent() && carry.get().has("layer") ? carry.get().get("layer").getAsInt() : 9;
    }

    /** One plus the place of a part stack's variant among the variants of its part; 0 for the base or none. */
    private static float partVariant(ItemStack stack) {
        var made = stack.get(FModular.FILL.get());
        if (made == null || made.variant().isEmpty())
            return 0;
        GearPart part = GearData.known().parts().get(made.part());
        if (part == null)
            return 0;
        for (int i = 0; i < part.variants().size(); i++)
            if (part.variants().get(i).name().equals(made.variant()))
                return i + 1;
        return 0;
    }

    private static float variant(ItemStack stack) {
        return variant(stack, 0);
    }

    private static float variant(ItemStack stack, int layer) {
        GearBuild design = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.type.Modular
                ? ModularStacks.build(stack) : null;
        GearType type = design == null ? null : GearData.known().any(design.type());
        if (type == null || layer >= order(type).size())
            return 0;
        GearBuild.Fill part = design.fill(order(type).get(layer));
        if (part == null)
            return 0;
        GearPart shape = GearData.known().parts().get(part.part());
        List<GearPart.Variant> variants = shape == null ? List.of() : shape.variants();
        // A dish's container that names no shape (a wooden bowl) is its part's first one: a bowl, not the plate the model falls back to.
        if (part.variant().isEmpty())
            return stack.getItem() instanceof DishItem && !variants.isEmpty() ? 1 : 0;
        for (int i = 0; i < variants.size(); i++)
            if (variants.get(i).name().equals(part.variant()))
                return i + 1;
        return 0;
    }

    /**
     * Every relic with drawn art (a hafted head's three cuts, or a whole sprite), sorted: the position plus one is {@code feedback:relic_part}.
     * {@code scripts/relic_part_models.py} writes the models that read it and checks this list.
     */
    private static final List<String> RELIC_PARTS = List.of(
            "amethyst_rapier", "blade_of_ender", "bonehead_hammer", "boreal_blade", "candy_cane_sword", "dark_scythe", "death_scythe", "enchanters_sword", "feedbacker", "flaming_sword", "frozen_blade", "great_hammer", "hellrazor", "holy_sword", "keeper_flamberge", "knuckleblaster", "legionnaire_flamberge", "lightning_sword", "magehunter", "misery", "philosophers_mace", "spellbreaker", "starcaller", "stormlander", "sundering_anchor", "terra_blade", "thundercaller", "twilight_gale", "whiplash");
    private static final java.util.Set<String> LOGGED_PART = new java.util.HashSet<>();

    /**
     * {@code feedback:relic_part} of a part: 1 plus the place of its main material in {@link #RELIC_PARTS}, 0 for any other part. The part
     * models' overrides pick the relic's drawn sprite (its head cuts layered back, mid, front, as they sit on the built tool) at that number.
     * Assumes the stack's main material id is the relic's id (they share it: {@code data/feedback/relic/<id>.json} is the material).
     */
    private static float relicPart(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null)
            return 0;
        GearData data = GearData.known();
        var main = io.github.soundgoodizerfan.feedback.modular.schema.GearBake.main(made, data);
        int at = main == null ? -1 : RELIC_PARTS.indexOf(main.getPath());
        if (at >= 0 && LOGGED_PART.add(main.getPath()))
            Feedback.LOGGER.debug("Relic part icon: {} of {} -> drawn sprite {}", made.part(), main, at + 1);
        return at + 1;
    }

    private static final java.util.Set<Integer> LOGGED_RELIC = new java.util.HashSet<>();

    /**
     * {@code feedback:relic} of a bracer: 1 Feedbacker, 2 Knuckleblaster, 3 Whiplash (read off the grants its relic shell gives, as the worn
     * render does), 0 for any other bracer. The item model's overrides pick the relic's own sprite at 1 to 3.
     */
    private static float relicSprite(ItemStack stack) {
        var grants = stack.getOrDefault(io.github.soundgoodizerfan.feedback.registry.FDataComponents.GRANTS.get(), List.<net.minecraft.resources.ResourceLocation>of());
        int sprite = grants.isEmpty() ? 0
                : grants.contains(io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning.PUNCH_PROJECTILES) ? 1
                : grants.contains(io.github.soundgoodizerfan.feedback.combat.punch.PunchTuning.HEAVY_PUNCH) ? 2
                : grants.contains(io.github.soundgoodizerfan.feedback.combat.whip.WhipTuning.WHIPLASH) ? 3 : 0;
        if (sprite > 0 && LOGGED_RELIC.add(sprite))
            Feedback.LOGGER.debug("Relic bracer icon: {} grants {} -> relic sprite {}", stack.getItem(), grants, sprite);
        return sprite;
    }

    /** The dish last tinted and its layers' colours: the game asks once for every quad of a sprite, many times running for one stack. */
    private static GearBuild tintedDish;
    private static java.util.Map<net.minecraft.resources.ResourceLocation, Material> tintedWith;
    private static int[] dishColours = new int[0];

    /**
     * A dish's layers: its container, up to three foods with the most of it first, the first seasoning over them, and the sauce there is most of. A pie or
     * a sandwich shows two foods and then what closes it. A layer with nothing to show is clear.
     */
    private static int dishTint(GearBuild dish, GearType type, int layer) {
        var materials = ClientMaterials.known();
        if (dish != tintedDish || materials != tintedWith) {
            GearBuild.Fill container = dish.fill(type.primary());
            List<GearBuild.Fill> foods = DishBake.leading(dish, GearData.known(), materials);
            GearBuild.Fill lid = container == null ? null : DishBake.lid(container, DishBake.foods(dish), materials);
            GearBuild.Fill pinch = DishBake.foods(dish).stream()
                    .filter(f -> materials.containsKey(f.material()) && DishBake.pinch(materials.get(f.material()))).findFirst().orElse(null);
            boolean closable = container != null && DishBake.closable(container, materials);
            GearBuild.Fill third = closable ? lid : at(foods, 2);
            boolean bread = closable && materials.get(container.material()).traits().contains(Material.Trait.LOAF);
            int sauce = colour(DishBake.foods(dish).stream().filter(DishBake::sauce).max(java.util.Comparator.comparingDouble(DishBake::amount)).orElse(null));
            dishColours = bread
                    ? new int[] {cutColour(container), cutColour(at(foods, 0)), cutColour(at(foods, 1)), cutColour(third), colour(pinch), sauce}
                    : dish.type().equals(Feedback.id("skewer")) || container != null && container.variant().equals("crock") // both draw cut chunks
                    ? new int[] {colour(container), cutColour(at(foods, 0)), cutColour(at(foods, 1)), cutColour(third), colour(pinch), sauce}
                    : new int[] {colour(container), colour(at(foods, 0)), colour(at(foods, 1)), colour(third), colour(pinch), sauce};
            tintedDish = dish;
            tintedWith = materials;
        }
        return layer < dishColours.length ? dishColours[layer] : 0xFFFFFFFF;
    }

    private static GearBuild.Fill at(List<GearBuild.Fill> foods, int i) {
        return i < foods.size() ? foods.get(i) : null;
    }

    private static int colour(GearBuild.Fill f) {
        return f == null ? 0x00FFFFFF : 0xFF000000 | (DishBake.sauce(f) ? sauceColour(f) : MaterialColors.of(f));
    }

    /** As {@link #colour}, as light as a slice of the food is drawn: what a sandwich, a skewer or a crock shows of its food is the cut side. */
    public static int cutColour(GearBuild.Fill f) {
        return f == null ? 0x00FFFFFF : 0xFF000000 | (DishBake.sauce(f) ? sauceColour(f) : flesh(MaterialColors.of(f)));
    }

    private static int tint(ItemStack stack, int layer) {
        // A relic's own sprite is painted whole: no material tints it.
        if (stack.is(FModular.curio("bracer")) && relicSprite(stack) > 0)
            return 0xFFFFFFFF;
        // A named dish's own sprite (salsa, FoodNames) is painted whole too.
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA))
            return 0xFFFFFFFF;
        GearBuild design = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.type.Modular
                ? ModularStacks.build(stack) : null; // a blueprint carries a build and is paper, not parts
        GearType type = design == null ? null : GearData.known().any(design.type());
        if (type == null) // a dish nobody made (a quest's icon) is its empty vessel
            return layer > 0 && stack.getItem() instanceof DishItem ? 0x00FFFFFF : 0xFFFFFFFF;
        if (stack.getItem() instanceof DishItem)
            return dishTint(design, type, layer);
        List<String> order = order(type);
        // An optional layer of a type that hides absent parts (a book with no clasp) is not seen at all.
        if (type.carried().has("hide_absent") && layer < order.size() && design.fill(order.get(layer)) == null)
            return 0x00FFFFFF;
        // A socket with no sprite layer (layer 9) is not drawn, so a layer past the drawn sockets (a nocked arrow) stays untinted.
        // A hafted tool's model (HaftedModel) tints by the socket's place in the order, and its binding, tip, edge guard and spring have no layer number, so they are tinted all the same.
        boolean drawn = !type.heads().isEmpty() || (layer < order.size() && layer(type.sockets().get(order.get(layer))) < 9);
        GearBuild.Fill part = layer < order.size() && drawn ? design.fill(order.get(layer)) : null;
        // The second layer of an armour icon is its lining; a piece with none shows the same dark suit there as on the body.
        if (part == null && layer == 1 && stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.item.ModularArmor)
            return GearModels.DEFAULT_SUIT;
        return part == null ? 0xFFFFFFFF : 0xFF000000 | MaterialColors.of(part);
    }
}
