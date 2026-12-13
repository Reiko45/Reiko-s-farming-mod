package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Dairy: the Butter Churn and the Cheese Press, and the butter and cheese they make from milk.
 *
 * <p>The churn turns a bucket of milk into two Butter (HarvestCraft's own Butter when its Food Core
 * is installed, through {@link ChurningRecipe}s). The press turns four buckets into a fresh Cheese
 * Wheel, which ages where it is put down into an Aged Cheese Wheel that is cut into slices of Aged
 * Cheese. Aged Cheese is in {@code c:cheese} and our Butter in {@code c:butter}, the tags every
 * HarvestCraft recipe with cheese or butter asks for.
 *
 * <p>Goats give Goat Milk (see {@link GoatMilking}), and four buckets of it press into a Goat Cheese
 * Wheel, which ages the same way into slices of Goat Cheese.
 */
public final class Dairy {
    // --- Machines

    public static final DeferredBlock<ButterChurnBlock> BUTTER_CHURN = ModRegistries.BLOCKS.register("butter_churn",
            () -> new ButterChurnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> BUTTER_CHURN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BUTTER_CHURN);

    public static final DeferredBlock<CheesePressBlock> CHEESE_PRESS = ModRegistries.BLOCKS.register("cheese_press",
            () -> new CheesePressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> CHEESE_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHEESE_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ButterChurnBlockEntity>> BUTTER_CHURN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("butter_churn",
                    () -> BlockEntityType.Builder.of(ButterChurnBlockEntity::new, BUTTER_CHURN.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CheesePressBlockEntity>> CHEESE_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cheese_press",
                    () -> BlockEntityType.Builder.of(CheesePressBlockEntity::new, CHEESE_PRESS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ChurningRecipe>> CHURNING_TYPE =
            ModRegistries.RECIPE_TYPES.register("churning", () -> RecipeType.simple(ReikosFarming.id("churning")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ChurningRecipe>> CHURNING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("churning", ChurningRecipe.Serializer::new);

    // --- Cheese wheels: placed like a cake

    public static final DeferredBlock<CheeseWheelBlock> CHEESE_WHEEL = ModRegistries.BLOCKS.register("cheese_wheel",
            () -> new CheeseWheelBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> Dairy.AGED_CHEESE_WHEEL.get()));
    public static final DeferredItem<BlockItem> CHEESE_WHEEL_ITEM = ModRegistries.ITEMS.register("cheese_wheel",
            () -> new BlockItem(CHEESE_WHEEL.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredBlock<AgedCheeseWheelBlock> AGED_CHEESE_WHEEL = ModRegistries.BLOCKS.register("aged_cheese_wheel",
            () -> new AgedCheeseWheelBlock(cheeseProperties(MapColor.COLOR_ORANGE), () -> Dairy.AGED_CHEESE.get()));
    public static final DeferredItem<BlockItem> AGED_CHEESE_WHEEL_ITEM = ModRegistries.ITEMS.register("aged_cheese_wheel",
            () -> new BlockItem(AGED_CHEESE_WHEEL.get(), new Item.Properties().stacksTo(16)));

    /** Pressed from four buckets of Goat Milk; ages like a Cheese Wheel. */
    public static final DeferredBlock<CheeseWheelBlock> GOAT_CHEESE_WHEEL = ModRegistries.BLOCKS.register("goat_cheese_wheel",
            () -> new CheeseWheelBlock(cheeseProperties(MapColor.SNOW), () -> Dairy.AGED_GOAT_CHEESE_WHEEL.get()));
    public static final DeferredItem<BlockItem> GOAT_CHEESE_WHEEL_ITEM = ModRegistries.ITEMS.register("goat_cheese_wheel",
            () -> new BlockItem(GOAT_CHEESE_WHEEL.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredBlock<AgedCheeseWheelBlock> AGED_GOAT_CHEESE_WHEEL = ModRegistries.BLOCKS.register("aged_goat_cheese_wheel",
            () -> new AgedCheeseWheelBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> Dairy.GOAT_CHEESE.get()));
    public static final DeferredItem<BlockItem> AGED_GOAT_CHEESE_WHEEL_ITEM = ModRegistries.ITEMS.register("aged_goat_cheese_wheel",
            () -> new BlockItem(AGED_GOAT_CHEESE_WHEEL.get(), new Item.Properties().stacksTo(16)));

    // --- What they make

    /** Churned from milk. An ingredient (in {@code c:butter}), not a snack. */
    public static final DeferredItem<Item> BUTTER = ModRegistries.ITEMS.register("butter", () -> new Item(new Item.Properties()));
    /** A slice cut from an Aged Cheese Wheel: rich and filling. In {@code c:cheese} for HarvestCraft's cheese recipes. */
    public static final DeferredItem<Item> AGED_CHEESE = ModRegistries.ITEMS.register("aged_cheese",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8F).build())));

    /** A slice cut from an Aged Goat Cheese Wheel: tangy and crumbly. In {@code c:cheese} too. */
    public static final DeferredItem<Item> GOAT_CHEESE = ModRegistries.ITEMS.register("goat_cheese",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(1.0F).build())));

    // --- Goat milk

    /** What a goat gives when milked. Drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> GOAT_MILK_BUCKET = ModRegistries.ITEMS.register("goat_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    /**
     * When a milked goat has milk again, as a game time. Saved on the goat; 0 (never milked, or grazed
     * since) means it has milk now.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> GOAT_MILK_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("goat_milk_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    /** The churn and the press, in the order they go in the creative tab (after the Drying Rack). */
    public static final List<DeferredItem<? extends Item>> MACHINES = List.of(BUTTER_CHURN_ITEM, CHEESE_PRESS_ITEM);
    /** Butter, the milk and the cheeses, in the order they go in the creative tab (at the end, with the other food). */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BUTTER, CHEESE_WHEEL_ITEM, AGED_CHEESE_WHEEL_ITEM, AGED_CHEESE,
            GOAT_MILK_BUCKET, GOAT_CHEESE_WHEEL_ITEM, AGED_GOAT_CHEESE_WHEEL_ITEM, GOAT_CHEESE);

    /** What the Cheese Press (and the mod's butter recipe) takes as a bucket of milk: {@code #c:buckets/milk}. */
    public static final TagKey<Item> DAIRY_MILK = ItemTags.create(ReikosFarming.id("dairy_milk"));
    /** Milk that presses into Goat Cheese (when all four buckets in the press are): our Goat Milk. Packs can add other mods' goat milk. */
    public static final TagKey<Item> GOAT_MILK = ItemTags.create(ReikosFarming.id("goat_milk"));

    private Dairy() {
    }

    private static BlockBehaviour.Properties cheeseProperties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .forceSolidOn()
                .strength(0.5F)
                .sound(SoundType.WOOL)
                .pushReaction(PushReaction.DESTROY);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Dairy::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(GoatMilking::onEntityInteract);
    }

    /** Lets hoppers pour milk in and take out the butter, the wheels and the empty buckets. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BUTTER_CHURN_BLOCK_ENTITY.get(), (churn, side) -> churn.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHEESE_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
    }
}
