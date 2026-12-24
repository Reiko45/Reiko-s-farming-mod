package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.CoralReef;
import io.github.reiko45.reikosfarming.coralreef.SeaAnemoneBlock;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.kelpcoast.KelpCoast;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, loot, spawns and models for the kelp coast ({@link KelpCoast}: sea otters, sea lions, cuttlefish, sea urchins and sunfish)
 * and the coral reef ({@link CoralReef}: clownfish and their sea anemones, lionfish, parrotfish and cleaner shrimp). Kept apart from the
 * providers so they stay readable; they call its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class KelpReefData extends RecipeProvider {
    /** What leaves nothing behind. (What a sea otter or a sea lion was carrying it drops by itself.) */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(KelpCoast.SEA_OTTER, KelpCoast.SEA_LION, KelpCoast.SEA_URCHIN, KelpCoast.SUNFISH,
            CoralReef.CLEANER_SHRIMP);
    private static final ResourceKey<ConfiguredFeature<?, ?>> ANEMONES = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("sea_anemones"));
    private static final ResourceKey<PlacedFeature> ANEMONES_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("sea_anemones"));
    /** There's a bed of sea anemones in one chunk of warm sea in this many. */
    private static final int ANEMONE_RARITY = 5;

    private KelpReefData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(EMPTY_HANDED.stream(), Stream.of(KelpCoast.CUTTLEFISH, CoralReef.CLOWNFISH, CoralReef.LIONFISH, CoralReef.PARROTFISH)).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Uni on rice, tied up with seaweed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, KelpCoast.UNI_NIGIRI.get(), 2)
                .requires(ModTags.Items.crop("rice"))
                .requires(KelpCoast.UNI.get())
                .requires(Items.DRIED_KELP)
                .unlockedBy("has_uni", has(KelpCoast.UNI.get()))
                .save(output);
        // Pasta as black as your hat: sepia, garlic and a bowl. The bottle comes back.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, KelpCoast.BLACK_PASTA.get())
                .requires(common("pasta"))
                .requires(KelpCoast.SEPIA.get())
                .requires(ModTags.Items.crop("garlic"))
                .requires(Items.BOWL)
                .unlockedBy("has_sepia", has(KelpCoast.SEPIA.get()))
                .save(output);
        // Sepia is what sepia pictures are brown with.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BROWN_DYE, 3)
                .requires(KelpCoast.SEPIA.get())
                .group("brown_dye")
                .unlockedBy("has_sepia", has(KelpCoast.SEPIA.get()))
                .save(output, ReikosFarming.id("brown_dye_from_sepia"));
        // Six gores of leather, blown up through a stopper of slime.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, KelpCoast.BEACH_BALL.get())
                .pattern("RLY")
                .pattern("LSL")
                .pattern(" B ")
                .define('L', Tags.Items.LEATHERS)
                .define('S', Tags.Items.SLIMEBALLS)
                .define('R', Tags.Items.DYES_RED)
                .define('Y', Tags.Items.DYES_YELLOW)
                .define('B', Tags.Items.DYES_BLUE)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .unlockedBy("has_slime_ball", has(Tags.Items.SLIMEBALLS))
                .save(output);
        // A Cuttlebone is chalk: bone meal by hand, or lime for the fields in the Grain Mill.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, 3)
                .requires(KelpCoast.CUTTLEBONE.get())
                .group("bonemeal")
                .unlockedBy("has_cuttlebone", has(KelpCoast.CUTTLEBONE.get()))
                .save(output, ReikosFarming.id("bone_meal_from_cuttlebone"));
        output.accept(ReikosFarming.id("milling/garden_lime_from_cuttlebone"),
                new MillingRecipe(Ingredient.of(KelpCoast.CUTTLEBONE.get()), 1, new ItemStack(SoilAcidity.GARDEN_LIME.get(), 2)), null);

        for (SeaAnemoneBlock.Colour colour : SeaAnemoneBlock.Colour.values()) {
            Item dye = DyeItem.byColor(colour.dye());
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, dye, 2)
                    .requires(CoralReef.anemone(colour))
                    .group(getItemName(dye))
                    .unlockedBy("has_sea_anemone", has(CoralReef.SEA_ANEMONES))
                    .save(output, ReikosFarming.id(getItemName(dye) + "_from_sea_anemone"));
        }
        cook(output, CoralReef.RAW_LIONFISH.get(), CoralReef.COOKED_LIONFISH.get());
        // A Lionfish Spine poisons a quiver of arrows, as a stingray's does.
        ItemStack poisoned = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON).copyWithCount(8);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, poisoned)
                .pattern("AAA")
                .pattern("ASA")
                .pattern("AAA")
                .define('A', Items.ARROW)
                .define('S', CoralReef.LIONFISH_SPINE.get())
                .unlockedBy("has_lionfish_spine", has(CoralReef.LIONFISH_SPINE.get()))
                .save(output, ReikosFarming.id("poison_arrows_from_lionfish_spine"));
    }

    private static void cook(RecipeOutput output, Item raw, Item cooked) {
        Ingredient ingredient = Ingredient.of(raw);
        String unlock = "has_" + getItemName(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy(unlock, has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(getItemName(cooked) + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(getItemName(cooked) + "_from_campfire_cooking"));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        Item[] urchins = KelpCoast.URCHIN_ITEMS.stream().map(urchin -> (Item) urchin.get()).toArray(Item[]::new);
        tag.apply(KelpCoast.SEA_URCHINS).add(urchins);
        // A sea otter eats anything with a shell on it; a sunfish, jellyfish and whatever else is soft; an urchin, kelp.
        tag.apply(KelpCoast.SEA_OTTER_FOOD).addTag(KelpCoast.SEA_URCHINS).addTag(Shellfish.SHELLFISH).add(FishTraps.RAW_CRAYFISH.get(), DeepSea.LOBSTER_ITEM.get());
        tag.apply(KelpCoast.SUNFISH_FOOD).add(SeaLife.KRILL.get(), DeepSea.RAW_CALAMARI.get(), ReefLife.JELLYFISH_BUCKET.get());
        tag.apply(KelpCoast.URCHIN_FOOD).add(Items.KELP, Items.DRIED_KELP, Items.SEAGRASS);
        tag.apply(Shellfish.SHUCKABLE).addTag(KelpCoast.SEA_URCHINS);
        tag.apply(CoralReef.SEA_ANEMONES).add(CoralReef.ANEMONE_ITEMS.stream().map(anemone -> (Item) anemone.get()).toArray(Item[]::new));
        // Reef fish take a bit of anything: fish, krill, weed, and what the Fish Feeder is filled with.
        tag.apply(CoralReef.REEF_FISH_FOOD).add(SeaLife.KRILL.get(), FishFarming.FISH_FOOD.get(), Items.SEAGRASS, Items.KELP,
                DeepSea.RAW_CALAMARI.get(), KelpCoast.UNI.get()).addTag(Shores.FISH);
        tag.apply(CoralReef.CLEANER_SHRIMP_FOOD).add(SeaLife.KRILL.get(), FishFarming.FISH_FOOD.get());

        Item raw = CoralReef.RAW_LIONFISH.get();
        Item cooked = CoralReef.COOKED_LIONFISH.get();
        tag.apply(ItemTags.FISHES).add(raw, cooked);
        tag.apply(ItemTags.CAT_FOOD).add(raw);
        tag.apply(ItemTags.OCELOT_FOOD).add(raw);
        tag.apply(Tags.Items.FOODS_RAW_FISH).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_FISH).add(cooked);
        tag.apply(common("rawfish")).add(raw);
        tag.apply(common("fishes")).add(raw);
        tag.apply(common("cookedfish")).add(cooked);
        tag.apply(Tags.Items.FOODS).add(KelpCoast.UNI.get(), KelpCoast.UNI_NIGIRI.get(), KelpCoast.BLACK_PASTA.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(raw, cooked, KelpCoast.UNI.get(), KelpCoast.UNI_NIGIRI.get()).add(urchins);
        // There's venom in its spines.
        tag.apply(Crawlies.VENOMS).add(CoralReef.LIONFISH_SPINE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(KelpCoast.URCHINS_GRAZE).add(Blocks.KELP, Blocks.KELP_PLANT, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS);
        tag.apply(KelpCoast.OTTERS_WRAP_IN).add(Blocks.KELP, Blocks.KELP_PLANT);
        tag.apply(CoralReef.PARROTFISH_BITES).addTag(BlockTags.CORAL_BLOCKS).add(Blocks.DEAD_TUBE_CORAL_BLOCK, Blocks.DEAD_BRAIN_CORAL_BLOCK,
                Blocks.DEAD_BUBBLE_CORAL_BLOCK, Blocks.DEAD_FIRE_CORAL_BLOCK, Blocks.DEAD_HORN_CORAL_BLOCK);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        for (Supplier<? extends EntityType<?>> swimmer : List.of(KelpCoast.CUTTLEFISH, KelpCoast.SEA_URCHIN, KelpCoast.SUNFISH, CoralReef.CLOWNFISH, CoralReef.LIONFISH,
                CoralReef.PARROTFISH)) {
            tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(swimmer.get());
            tag.apply(EntityTypeTags.AQUATIC).add(swimmer.get());
        }
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(CoralReef.CLEANER_SHRIMP.get());
        tag.apply(EntityTypeTags.ARTHROPOD).add(CoralReef.CLEANER_SHRIMP.get());
        tag.apply(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES).add(KelpCoast.SEA_OTTER.get(), KelpCoast.SEA_LION.get());
        // Fur, blubber, spines and shells keep stings out; clownfish are used to them; and a sunfish lives on jellyfish.
        tag.apply(ReefLife.STING_PROOF).add(KelpCoast.SEA_OTTER.get(), KelpCoast.SEA_LION.get(), KelpCoast.CUTTLEFISH.get(), KelpCoast.SEA_URCHIN.get(),
                KelpCoast.SUNFISH.get(), CoralReef.CLOWNFISH.get(), CoralReef.LIONFISH.get(), CoralReef.PARROTFISH.get(), CoralReef.CLEANER_SHRIMP.get());
        tag.apply(KelpCoast.CUTTLEBONE_BIRDS).add(EntityType.CHICKEN, EntityType.PARROT, Ducks.ENTITY.get(), Geese.ENTITY.get(), Turkeys.ENTITY.get(), Quails.ENTITY.get(),
                GuineaFowl.ENTITY.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Kelp grows in every sea but the frozen and the warm one, and sea otters where it's coolest.
        tag.apply(KelpCoast.SEA_OTTERS_SPAWN_IN).add(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN);
        tag.apply(KelpCoast.SEA_LIONS_SPAWN_IN).add(Biomes.BEACH, Biomes.STONY_SHORE);
        tag.apply(KelpCoast.SEA_URCHINS_SPAWN_IN).add(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.WARM_OCEAN,
                Biomes.STONY_SHORE);
        tag.apply(KelpCoast.CUTTLEFISHES.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN,
                Biomes.COLD_OCEAN);
        tag.apply(KelpCoast.SUNFISHES.biomes()).add(Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN);
        tag.apply(CoralReef.REEF_FISH_SPAWN_IN).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN);
        tag.apply(CoralReef.HAS_ANEMONES).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN);
    }

    static void damageTypes(BootstrapContext<DamageType> context) {
        context.register(CoralReef.ANEMONE_STING, new DamageType("reikosfarming.seaAnemone", 0.1F));
    }

    // --- The wild

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(ANEMONES, new ConfiguredFeature<>(CoralReef.ANEMONE_FEATURE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        context.register(ANEMONES_PLACED, new PlacedFeature(context.lookup(Registries.CONFIGURED_FEATURE).getOrThrow(ANEMONES),
                List.of(RarityFilter.onAverageOnceEvery(ANEMONE_RARITY), InSquarePlacement.spread(), PlacementUtils.HEIGHTMAP_TOP_SOLID, BiomeFilter.biome())));
    }

    /** How often each of them turns up in the wild, and how many together; and the sea anemones. */
    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, KelpCoast.SEA_OTTERS_SPAWN_IN, KelpCoast.SEA_OTTER, 1, 2, 4);
        spawn(context, biomes, KelpCoast.SEA_LIONS_SPAWN_IN, KelpCoast.SEA_LION, 4, 3, 6);
        spawn(context, biomes, KelpCoast.CUTTLEFISHES.biomes(), KelpCoast.CUTTLEFISH, 3, 1, 2);
        spawn(context, biomes, KelpCoast.SEA_URCHINS_SPAWN_IN, KelpCoast.SEA_URCHIN, 4, 1, 3);
        spawn(context, biomes, KelpCoast.SUNFISHES.biomes(), KelpCoast.SUNFISH, 1, 1, 1);
        spawn(context, biomes, CoralReef.REEF_FISH_SPAWN_IN, CoralReef.CLOWNFISH, 2, 1, 2);
        spawn(context, biomes, CoralReef.REEF_FISH_SPAWN_IN, CoralReef.LIONFISH, 3, 1, 2);
        spawn(context, biomes, CoralReef.REEF_FISH_SPAWN_IN, CoralReef.PARROTFISH, 4, 2, 4);
        spawn(context, biomes, CoralReef.REEF_FISH_SPAWN_IN, CoralReef.CLEANER_SHRIMP, 3, 1, 2);
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("sea_anemones")), new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(CoralReef.HAS_ANEMONES), HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(ANEMONES_PLACED)),
                GenerationStep.Decoration.VEGETAL_DECORATION));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    // --- Loot and values

    /** What a sea otter comes up with, if there are no sea urchins to be had. */
    record DiveLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder pool = LootPool.lootPool();
            one(pool, 34, Shellfish.MUSSEL.get());
            one(pool, 26, Shellfish.OYSTER.get());
            one(pool, 16, FishTraps.RAW_CRAYFISH.get());
            KelpCoast.URCHIN_ITEMS.subList(0, 3).forEach(urchin -> one(pool, 8, urchin.get()));
            output.accept(KelpCoast.OTTER_DIVE_LOOT, LootTable.lootTable().withPool(pool));
        }

        private static void one(LootPool.Builder pool, int weight, ItemLike item) {
            pool.add(LootItem.lootTableItem(item).setWeight(weight));
        }
    }

    /** A cuttlefish: its bone, and a little meat. */
    static LootTable.Builder cuttlefish() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(KelpCoast.CUTTLEBONE.get())))
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(DeepSea.RAW_CALAMARI.get()).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))));
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        KelpCoast.URCHIN_ITEMS.forEach(urchin -> item.accept(urchin.get(), 12));
        item.accept(KelpCoast.UNI.get(), 30);
        item.accept(KelpCoast.UNI_NIGIRI.get(), 28);
        item.accept(KelpCoast.SEPIA.get(), 35);
        item.accept(KelpCoast.BLACK_PASTA.get(), 75);
        item.accept(KelpCoast.CUTTLEBONE.get(), 12);
        item.accept(KelpCoast.BEACH_BALL.get(), 40);
        CoralReef.ANEMONE_ITEMS.forEach(anemone -> item.accept(anemone.get(), 60));
        item.accept(CoralReef.RAW_LIONFISH.get(), 25);
        item.accept(CoralReef.COOKED_LIONFISH.get(), 40);
        item.accept(CoralReef.LIONFISH_SPINE.get(), 25);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        // The shapes of a sea anemone, open and shut, are models by hand (block/sea_anemone_open and _shut); each colour is a texture on them.
        for (SeaAnemoneBlock.Colour colour : SeaAnemoneBlock.Colour.values()) {
            SeaAnemoneBlock block = CoralReef.anemone(colour);
            String name = colour.getSerializedName() + "_sea_anemone";
            ResourceLocation sheet = provider.modLoc("block/" + name);
            ModelFile open = provider.models().withExistingParent(name, provider.modLoc("block/sea_anemone_open")).texture("sheet", sheet);
            ModelFile shut = provider.models().withExistingParent(name + "_shut", provider.modLoc("block/sea_anemone_shut")).texture("sheet", sheet);
            provider.getVariantBuilder(block).forAllStates(state -> {
                ModelFile model = state.getValue(SeaAnemoneBlock.WATERLOGGED) ? open : shut;
                return ConfiguredModel.builder().modelFile(model).nextModel().modelFile(model).rotationY(90).nextModel().modelFile(model).rotationY(180)
                        .nextModel().modelFile(model).rotationY(270).build();
            });
            provider.simpleBlockItem(block, open);
        }
        // The Beach Ball's is by hand as well (item/beach_ball): it's round, or as near as it gets.
        var items = provider.itemModels();
        Stream.concat(KelpCoast.GOODS.stream(), CoralReef.GOODS.stream()).filter(item -> item != KelpCoast.BEACH_BALL && !CoralReef.ANEMONE_ITEMS.contains(item))
                .map(Supplier::get).forEach(items::basicItem);
        Stream.concat(KelpCoast.SPAWN_EGGS.stream(), CoralReef.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }
}
