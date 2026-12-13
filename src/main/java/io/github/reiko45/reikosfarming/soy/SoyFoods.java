package io.github.reiko45.reikosfarming.soy;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Soybeans and what's made of them: the bean in the field, the Tofu Press that grinds it with water into Soy Milk and sets it
 * into Silken or Firm Tofu ({@link TofuPressingRecipe}s), Soy Sauce brewed in the Fermentation Crock, and a couple of dishes.
 *
 * <p>Soybeans turn up in the grass (see {@link WildSoybeansModifier}). HarvestCraft 2 Crops has its own soybean, which takes
 * the place of this mod's when it's installed, the way its flax and cotton do; the press and the crock take either, through
 * {@code c:crops/soybean}. HarvestCraft 2 Food Extended has its own Soy Milk, Silken Tofu, Firm Tofu and Soy Sauce, and its
 * dishes ask for them: with it, the press and the crock make its own, so they go straight into its recipes.
 */
public final class SoyFoods {
    // --- The crop

    public static final DeferredBlock<SoybeanCropBlock> SOYBEAN_CROP = ModRegistries.BLOCKS.register("soybean_crop",
            () -> new SoybeanCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    /** Soybeans: picked from the plant, and planted again like carrots. */
    public static final DeferredItem<ItemNameBlockItem> SOYBEANS = ModRegistries.ITEMS.register("soybeans",
            () -> new ItemNameBlockItem(SOYBEAN_CROP.get(), new Item.Properties()));

    // --- The press

    public static final DeferredBlock<TofuPressBlock> TOFU_PRESS = ModRegistries.BLOCKS.register("tofu_press",
            () -> new TofuPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> TOFU_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TOFU_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TofuPressBlockEntity>> TOFU_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("tofu_press",
                    () -> BlockEntityType.Builder.of(TofuPressBlockEntity::new, TOFU_PRESS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<TofuPressingRecipe>> TOFU_PRESSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("tofu_pressing", () -> RecipeType.simple(ReikosFarming.id("tofu_pressing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TofuPressingRecipe>> TOFU_PRESSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("tofu_pressing", TofuPressingRecipe.Serializer::new);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildSoybeansModifier>> WILD_SOYBEANS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_soybeans", () -> WildSoybeansModifier.CODEC);

    // --- What it makes

    /** Ground soybeans and water, strained: a creamy drink, and HarvestCraft's dishes take it as milk. */
    public static final DeferredItem<DrinkItem> SOY_MILK = ModRegistries.ITEMS.register("soy_milk",
            () -> new DrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build())));
    /** Soy milk set in the mold with a coagulant: soft and smooth. */
    public static final DeferredItem<Item> SILKEN_TOFU = food("silken_tofu", 3, 0.5F);
    /** Soy milk set with a coagulant and pressed under the press board: firm enough to slice and fry. */
    public static final DeferredItem<Item> FIRM_TOFU = food("firm_tofu", 4, 0.6F);
    /** The pulp left in the press: fed to animals (it makes Animal Feed) or composted. */
    public static final DeferredItem<Item> OKARA = ModRegistries.ITEMS.registerSimpleItem("okara");
    /** Soybeans and wheat brewed in brine in the Fermentation Crock: dark and salty. */
    public static final DeferredItem<Item> SOY_SAUCE = ModRegistries.ITEMS.registerSimpleItem("soy_sauce");
    /** Firm tofu cooked golden in a furnace, a smoker or over a campfire. */
    public static final DeferredItem<Item> FRIED_TOFU = food("fried_tofu", 6, 0.7F);
    /** Silken tofu simmered with pork, soy sauce and pepper, in a bowl. */
    public static final DeferredItem<Item> MAPO_TOFU = ModRegistries.ITEMS.register("mapo_tofu",
            () -> new Item(new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).usingConvertsTo(Items.BOWL).build())));

    /** The press, in the creative tab right after the Pasta Maker (a windmill turns it the same way). */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(TOFU_PRESS_ITEM);
    /** What it makes, at the end of the tab with the other food. The soybeans go with the other crops just before. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SOYBEANS, SOY_MILK, SILKEN_TOFU, FIRM_TOFU, OKARA, SOY_SAUCE,
            FRIED_TOFU, MAPO_TOFU);

    // --- Tags

    /** What sets soy milk into tofu: vinegar, salt (with HarvestCraft) and lemon (with HarvestCraft Trees). */
    public static final TagKey<Item> TOFU_COAGULANTS = ItemTags.create(ReikosFarming.id("tofu_coagulants"));
    /** Silken tofu: this mod's and HarvestCraft's. */
    public static final TagKey<Item> SILKEN_TOFU_TAG = ItemTags.create(ReikosFarming.id("silken_tofu"));
    /** Soy milk: this mod's and HarvestCraft's, HarvestCraft's {@code c:milk/soymilk}. */
    public static final TagKey<Item> SOY_MILK_TAG = common("milk/soymilk");
    /** Firm tofu: this mod's and HarvestCraft's, HarvestCraft's {@code c:firmtofu}, which its tofu dishes ask for. */
    public static final TagKey<Item> FIRM_TOFU_TAG = common("firmtofu");
    /** Soy sauce: this mod's and HarvestCraft's, HarvestCraft's {@code c:soysauce}. */
    public static final TagKey<Item> SOY_SAUCE_TAG = common("soysauce");

    private SoyFoods() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Whether HarvestCraft 2 Crops' own soybean takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What grass gives: HarvestCraft's soybean seed when it replaces this mod's soybean, otherwise this mod's Soybeans. */
    public static Item wildSoybeans() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "soybeanseeditem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return SOYBEANS.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SoyFoods::registerCapabilities);
    }

    /** Hoppers feed the press with beans and coagulant and take out what it makes; pipes and tanks fill it with water. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TOFU_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TOFU_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getFluidHandler());
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
