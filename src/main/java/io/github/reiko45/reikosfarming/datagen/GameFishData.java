package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import io.github.reiko45.reikosfarming.gamefish.FreshwaterCatchModifier;
import io.github.reiko45.reikosfarming.gamefish.GameFish;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlock;
import io.github.reiko45.reikosfarming.gamefish.TrophyMountBlock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.IntRange;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.TimeCheck;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Bass, pike, perch and walleye, the Fishing Record Board and the Trophy Mount: recipes, tags, sizes, spawns, what bites in fresh water, models and prices. */
final class GameFishData extends RecipeProvider {
    private static final List<Supplier<? extends EntityType<?>>> FISH = List.of(GameFish.BASS, GameFish.PIKE, GameFish.PERCH, GameFish.WALLEYE);
    private static final List<Supplier<? extends Item>> RAW = List.of(GameFish.RAW_BASS, GameFish.RAW_PIKE, GameFish.RAW_PERCH, GameFish.RAW_WALLEYE);
    private static final List<Supplier<? extends Item>> COOKED = List.of(GameFish.COOKED_BASS, GameFish.COOKED_PIKE, GameFish.COOKED_PERCH, GameFish.COOKED_WALLEYE);
    private static final List<Supplier<? extends Item>> DRESSED = List.of(GameFish.SMOKED_PIKE, GameFish.FRIED_PERCH, GameFish.LEMON_BUTTER_BASS);
    /** From an hour after sunset until an hour before sunrise: a walleye's time. */
    private static final int NIGHTFALL = 13000;
    private static final int DAYBREAK = 23000;

    private GameFishData() {
        super(null, null);
    }

    static Stream<EntityType<?>> types() {
        return FISH.stream().map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GameFish.RECORD_BOARD_ITEM.get())
                .pattern("PFP")
                .pattern("PBP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('F', Tags.Items.FOODS_RAW_FISH)
                .define('B', Tags.Items.DYES_BLACK)
                .unlockedBy("has_raw_fish", has(Tags.Items.FOODS_RAW_FISH))
                .unlockedBy("has_fishing_rod", has(Items.FISHING_ROD))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GameFish.TROPHY_MOUNT_ITEM.get())
                .pattern(" P ")
                .pattern("PCP")
                .pattern(" P ")
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_raw_fish", has(Tags.Items.FOODS_RAW_FISH))
                .unlockedBy("has_fishing_rod", has(Items.FISHING_ROD))
                .save(output);
        for (int fish = 0; fish < RAW.size(); fish++) {
            cook(output, RAW.get(fish).get(), COOKED.get(fish).get());
        }
        output.accept(ReikosFarming.id("smokehouse/smoked_northern_pike"), new SmokehouseRecipe("", CookingBookCategory.FOOD, Ingredient.of(GameFish.RAW_PIKE.get()),
                new ItemStack(GameFish.SMOKED_PIKE.get()), 0.0F, 2400), null);
        output.accept(ReikosFarming.id("frying/fried_perch"), new FryingRecipe("", CookingBookCategory.FOOD, Ingredient.of(GameFish.RAW_PERCH.get()),
                new ItemStack(GameFish.FRIED_PERCH.get()), 0.1F, 100), null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, GameFish.LEMON_BUTTER_BASS.get())
                .requires(GameFish.COOKED_BASS.get())
                .requires(common("crops/lemon"))
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_cooked_largemouth_bass", has(GameFish.COOKED_BASS.get()))
                .save(output);
        // Fish off the fire, potatoes and beans, by the lake.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, GameFish.SHORE_LUNCH.get())
                .requires(GameFish.COOKED_WALLEYE.get())
                .requires(Items.BAKED_POTATO)
                .requires(common("crops/soybean"))
                .requires(Items.BOWL)
                .unlockedBy("has_cooked_walleye", has(GameFish.COOKED_WALLEYE.get()))
                .save(output);
    }

    private static void cook(RecipeOutput output, Item raw, Item cooked) {
        Ingredient ingredient = Ingredient.of(raw);
        String name = BuiltInRegistries.ITEM.getKey(cooked).getPath();
        String unlock = "has_" + BuiltInRegistries.ITEM.getKey(raw).getPath();
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200).unlockedBy(unlock, has(raw)).save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100).unlockedBy(unlock, has(raw)).save(output, ReikosFarming.id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600).unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_campfire_cooking"));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The order they're on the board in.
        tag.apply(GameFish.RECORD_FISH).add(GameFish.RAW_BASS.get(), GameFish.RAW_PIKE.get(), GameFish.RAW_PERCH.get(), GameFish.RAW_WALLEYE.get(), FishFarming.RAW_TROUT.get(),
                FishFarming.RAW_CARP.get(), WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.RAW_TILAPIA.get(), RiverLife.RAW_STURGEON.get(), Items.SALMON, Items.COD);
        // Salmon do come up rivers.
        tag.apply(GameFish.SEA_CATCHES).add(Items.COD, Items.TROPICAL_FISH, Items.PUFFERFISH);
        for (Supplier<? extends Item> raw : RAW) {
            tag.apply(ItemTags.FISHES).add(raw.get());
            tag.apply(ItemTags.CAT_FOOD).add(raw.get());
            tag.apply(ItemTags.OCELOT_FOOD).add(raw.get());
            tag.apply(Tags.Items.FOODS_RAW_FISH).add(raw.get());
            tag.apply(common("rawfish")).add(raw.get());
            tag.apply(common("fishes")).add(raw.get());
            tag.apply(ModTags.Items.CRATE_STORABLE).add(raw.get());
        }
        for (Supplier<? extends Item> cooked : COOKED) {
            tag.apply(ItemTags.FISHES).add(cooked.get());
        }
        Stream.concat(COOKED.stream(), DRESSED.stream()).forEach(cooked -> {
            tag.apply(Tags.Items.FOODS_COOKED_FISH).add(cooked.get());
            tag.apply(common("cookedfish")).add(cooked.get());
            tag.apply(ModTags.Items.CRATE_STORABLE).add(cooked.get());
        });
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Whatever throws a shadow: lily pads, fallen trees, and people's jetties.
        tag.apply(GameFish.FISH_COVER).add(Blocks.LILY_PAD, Blocks.BIG_DRIPLEAF, Blocks.MANGROVE_ROOTS).addTag(BlockTags.LOGS).addTag(BlockTags.LEAVES).addTag(BlockTags.PLANKS)
                .addTag(BlockTags.WOODEN_SLABS).addTag(BlockTags.WOODEN_STAIRS).addTag(BlockTags.WOODEN_TRAPDOORS);
        tag.apply(GameFish.FISH_WEED).add(Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT, Blocks.MANGROVE_ROOTS, Blocks.BIG_DRIPLEAF_STEM);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(GameFish.RECORD_BOARD.get(), GameFish.TROPHY_MOUNT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        for (Supplier<? extends EntityType<?>> fish : FISH) {
            tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(fish.get());
            tag.apply(EntityTypeTags.AQUATIC).add(fish.get());
            tag.apply(EntityTypeTags.AXOLOTL_HUNT_TARGETS).add(fish.get());
            tag.apply(FishPonds.POND_FISH).add(fish.get());
        }
        // What herons and the like can swallow. Not a pike: it's as long as they are.
        tag.apply(Shores.PREY).add(GameFish.BASS.get(), GameFish.PERCH.get(), GameFish.WALLEYE.get());
        tag.apply(GameFish.PIKE_PREY).add(GameFish.PERCH.get(), GameFish.BASS.get(), GameFish.WALLEYE.get(), GameFish.PIKE.get(), EntityType.TADPOLE);
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        tag.apply(GameFish.BASS_SPAWN_IN).add(Biomes.RIVER, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.FLOWER_FOREST);
        tag.apply(GameFish.PIKE_SPAWN_IN).addTag(BiomeTags.IS_RIVER).addTag(BiomeTags.IS_TAIGA).add(Biomes.SWAMP);
        tag.apply(GameFish.PERCH_SPAWN_IN).addTag(BiomeTags.IS_RIVER).addTag(BiomeTags.IS_TAIGA).add(Biomes.SWAMP, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST,
                Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.MEADOW);
        tag.apply(GameFish.WALLEYE_SPAWN_IN).addTag(BiomeTags.IS_RIVER).addTag(BiomeTags.IS_TAIGA);
    }

    // --- The wild

    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, GameFish.BASS_SPAWN_IN, GameFish.BASS, 3, 1, 2);
        spawn(context, biomes, GameFish.PIKE_SPAWN_IN, GameFish.PIKE, 2, 1, 1);
        spawn(context, biomes, GameFish.PERCH_SPAWN_IN, GameFish.PERCH, 2, 2, 4);
        spawn(context, biomes, GameFish.WALLEYE_SPAWN_IN, GameFish.WALLEYE, 3, 1, 3);
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    // --- What's on the hook

    /** Vanilla's fishing table, with whatever it goes on to roll. */
    static LootItemCondition[] fishing() {
        return new LootItemCondition[] {LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("gameplay/fishing")).build()};
    }

    /** What bites in a river, a swamp and a pond. Walleye do mostly at night. */
    record CatchLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder river = LootPool.lootPool();
            one(river, 26, GameFish.RAW_PERCH);
            one(river, 18, FishFarming.RAW_TROUT);
            one(river, 13, GameFish.RAW_BASS);
            one(river, 12, FishFarming.RAW_CARP);
            one(river, 9, GameFish.RAW_PIKE);
            one(river, 8, WarmWaterFish.RAW_CATFISH);
            one(river, 2, RiverLife.RAW_STURGEON);
            walleye(river, 6, 24);
            output.accept(FreshwaterCatchModifier.RIVER, LootTable.lootTable().withPool(river));
            LootPool.Builder swamp = LootPool.lootPool();
            one(swamp, 28, GameFish.RAW_BASS);
            one(swamp, 20, WarmWaterFish.RAW_CATFISH);
            one(swamp, 16, GameFish.RAW_PERCH);
            one(swamp, 14, FishFarming.RAW_CARP);
            one(swamp, 14, GameFish.RAW_PIKE);
            one(swamp, 5, WarmWaterFish.RAW_TILAPIA);
            output.accept(FreshwaterCatchModifier.SWAMP, LootTable.lootTable().withPool(swamp));
            LootPool.Builder pond = LootPool.lootPool();
            one(pond, 28, GameFish.RAW_PERCH);
            one(pond, 22, GameFish.RAW_BASS);
            one(pond, 20, FishFarming.RAW_CARP);
            one(pond, 9, GameFish.RAW_PIKE);
            one(pond, 8, FishFarming.RAW_TROUT);
            one(pond, 7, WarmWaterFish.RAW_CATFISH);
            walleye(pond, 3, 14);
            output.accept(FreshwaterCatchModifier.POND, LootTable.lootTable().withPool(pond));
        }

        private static void one(LootPool.Builder pool, int weight, ItemLike fish) {
            pool.add(LootItem.lootTableItem(fish).setWeight(weight));
        }

        private static void walleye(LootPool.Builder pool, int byDay, int more) {
            one(pool, byDay, GameFish.RAW_WALLEYE);
            pool.add(LootItem.lootTableItem(GameFish.RAW_WALLEYE).setWeight(more).when(TimeCheck.time(IntRange.range(NIGHTFALL, DAYBREAK)).setPeriod(24000L)));
        }
    }

    /** The board drops once, from its lower left quarter. */
    static LootTable.Builder recordBoard() {
        return LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(GameFish.RECORD_BOARD_ITEM.get())
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(GameFish.RECORD_BOARD.get())
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(RecordBoardBlock.QUARTER, RecordBoardBlock.Quarter.LOWER_LEFT))))
                .when(ExplosionCondition.survivesExplosion()));
    }

    // --- How big they get, and what they fetch

    static void sizes(DataMapProvider.Builder<FishSize, Item> sizes) {
        // An ordinary one in kilograms, the biggest ever landed, and how long an ordinary one is in centimetres.
        size(sizes, GameFish.RAW_BASS.get(), 1.0F, 10.1F, 40.0F, GameFish.BASS.get());
        size(sizes, GameFish.RAW_PIKE.get(), 2.5F, 25.0F, 70.0F, GameFish.PIKE.get());
        size(sizes, GameFish.RAW_PERCH.get(), 0.2F, 1.9F, 24.0F, GameFish.PERCH.get());
        size(sizes, GameFish.RAW_WALLEYE.get(), 1.0F, 11.3F, 47.0F, GameFish.WALLEYE.get());
        size(sizes, FishFarming.RAW_TROUT.get(), 1.0F, 21.8F, 42.0F, FishFarming.TROUT.get());
        size(sizes, FishFarming.RAW_CARP.get(), 3.0F, 51.0F, 55.0F, FishFarming.CARP.get());
        size(sizes, WarmWaterFish.RAW_CATFISH.get(), 1.5F, 26.3F, 52.0F, WarmWaterFish.CATFISH.get());
        size(sizes, WarmWaterFish.RAW_TILAPIA.get(), 0.6F, 6.0F, 30.0F, WarmWaterFish.TILAPIA.get());
        size(sizes, RiverLife.RAW_STURGEON.get(), 30.0F, 212.0F, 160.0F, RiverLife.STURGEON.get());
        size(sizes, Items.SALMON, 5.0F, 44.0F, 76.0F, EntityType.SALMON);
        size(sizes, Items.COD, 4.0F, 47.0F, 75.0F, EntityType.COD);
    }

    private static void size(DataMapProvider.Builder<FishSize, Item> sizes, Item fish, float typical, float biggest, float length, EntityType<?> alive) {
        Holder<Item> holder = fish.builtInRegistryHolder();
        sizes.add(holder, new FishSize(typical, biggest, length, Optional.of(alive)), false);
    }

    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(GameFish.RAW_BASS.get(), 10);
        item.accept(GameFish.COOKED_BASS.get(), 16);
        item.accept(GameFish.LEMON_BUTTER_BASS.get(), 40);
        item.accept(GameFish.RAW_PIKE.get(), 14);
        item.accept(GameFish.COOKED_PIKE.get(), 20);
        item.accept(GameFish.SMOKED_PIKE.get(), 34);
        item.accept(GameFish.RAW_PERCH.get(), 6);
        item.accept(GameFish.COOKED_PERCH.get(), 10);
        item.accept(GameFish.FRIED_PERCH.get(), 16);
        item.accept(GameFish.RAW_WALLEYE.get(), 12);
        item.accept(GameFish.COOKED_WALLEYE.get(), 20);
        item.accept(GameFish.SHORE_LUNCH.get(), 48);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        provider.getVariantBuilder(GameFish.RECORD_BOARD.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(unchecked(provider, "block/fishing_record_board_" + state.getValue(RecordBoardBlock.QUARTER).getSerializedName()))
                .rotationY(turn(state.getValue(RecordBoardBlock.FACING))).build());
        ModelFile mount = unchecked(provider, "block/trophy_mount");
        provider.getVariantBuilder(GameFish.TROPHY_MOUNT.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(mount)
                .rotationY(turn(state.getValue(TrophyMountBlock.FACING))).build());
        provider.simpleBlockItem(GameFish.TROPHY_MOUNT.get(), mount);
        var items = provider.itemModels();
        Stream.concat(GameFish.STOCK.stream(), GameFish.FOODS.stream()).map(Supplier::get).forEach(items::basicItem);
        GameFish.SPAWN_EGGS.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }

    /** These are drawn by hand: they're in with the other resources. */
    private static ModelFile unchecked(BlockStateProvider provider, String path) {
        return new ModelFile.UncheckedModelFile(provider.modLoc(path));
    }

    private static int turn(Direction facing) {
        return (int) (facing.toYRot() + 180.0F) % 360;
    }
}
