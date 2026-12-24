package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.crawly.AntFarmBlock;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.FlatStoneBlock;
import io.github.reiko45.reikosfarming.crawly.LeafcutterNestBlock;
import io.github.reiko45.reikosfarming.crawly.TerrariumBlock;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugs;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Recipes, tags, loot, models and wild places of the tarantulas, scorpions, leafcutter ants and stick insects, and of what they live in and make. */
final class CreepyCrawlyData extends RecipeProvider {
    private static final String NEST = "leafcutter_nest";
    private static final String FLAT_STONES = "flat_stones";
    /** One chunk in this many has a nest tried for in it, and one in this many a few Flat Stones. */
    private static final int NEST_RARITY = 14;
    private static final int FLAT_STONE_RARITY = 9;

    private CreepyCrawlyData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. (The ants are never more than their colony's, and have none.) */
    static Stream<EntityType<?>> types() {
        return Stream.of(Crawlies.TARANTULA, Crawlies.SCORPION, Crawlies.STICK_INSECT).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Tarantula Burrow: silk spun round a hole in the earth.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Crawlies.TARANTULA_BURROW_ITEM.get())
                .pattern(" S ")
                .pattern("SDS")
                .pattern(" S ")
                .define('S', Tags.Items.STRINGS)
                .define('D', Items.COARSE_DIRT)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .save(output);
        // A Flat Stone: two slabs, one on the other.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, Crawlies.FLAT_STONE_ITEM.get())
                .requires(Ingredient.of(Items.COBBLESTONE_SLAB, Items.MOSSY_COBBLESTONE_SLAB), 2)
                .unlockedBy("has_cobblestone_slab", has(Items.COBBLESTONE_SLAB))
                .save(output);
        // An Ant Farm: earth between two panes of glass, in a wooden frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Crawlies.ANT_FARM_ITEM.get())
                .pattern("PPP")
                .pattern("GDG")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('G', Tags.Items.GLASS_PANES)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_leafcutter_queen", has(Crawlies.QUEEN.get()))
                .unlockedBy("has_glass_pane", has(Tags.Items.GLASS_PANES))
                .save(output);
        // A Terrarium: glass on a wooden tray of sand, with a mesh lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Crawlies.TERRARIUM_ITEM.get())
                .pattern("BBB")
                .pattern("G G")
                .pattern("PSP")
                .define('B', Items.IRON_BARS)
                .define('G', Tags.Items.GLASS_BLOCKS_CHEAP)
                .define('P', ItemTags.PLANKS)
                .define('S', ItemTags.SAND)
                .unlockedBy("has_glass", has(Tags.Items.GLASS_BLOCKS_CHEAP))
                .save(output);
        // Climbing Boots: leather boots with the feet of four molts sewn on to the soles.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Crawlies.CLIMBING_BOOTS.get())
                .pattern("MSM")
                .pattern("MBM")
                .pattern(" S ")
                .define('M', Crawlies.TARANTULA_MOLT.get())
                .define('S', Tags.Items.STRINGS)
                .define('B', Items.LEATHER_BOOTS)
                .unlockedBy("has_tarantula_molt", has(Crawlies.TARANTULA_MOLT.get()))
                .save(output);
        // Scorpion Venom poisons a quiver of arrows, as a stingray's spine does.
        ItemStack poisoned = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON).copyWithCount(8);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, poisoned)
                .pattern("AAA")
                .pattern("AVA")
                .pattern("AAA")
                .define('A', Items.ARROW)
                .define('V', Crawlies.SCORPION_VENOM.get())
                .unlockedBy("has_scorpion_venom", has(Crawlies.SCORPION_VENOM.get()))
                .save(output, ReikosFarming.id("poison_arrows_from_scorpion_venom"));
        // And a drop of it in water is the end of anything that's eating your crops.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.CROP_SPRAY.get())
                .requires(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER), Items.POTION))
                .requires(Crawlies.SCORPION_VENOM.get())
                .unlockedBy("has_scorpion_venom", has(Crawlies.SCORPION_VENOM.get()))
                .save(output, ReikosFarming.id("crop_spray_from_scorpion_venom"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Birdeaters don't, as a rule, but they won't say no.
        tag.apply(Crawlies.CRAWLY_FOOD).addTag(GardenBugs.CRICKET_ITEMS).add(Soils.EARTHWORM.get(), Items.CHICKEN);
        tag.apply(Crawlies.STICK_INSECT_FOOD).addTag(ItemTags.LEAVES).add(Items.FERN, Items.SWEET_BERRIES);
        tag.apply(Crawlies.LEAFCUTTER_LEAVES).addTag(ItemTags.LEAVES).addTag(ItemTags.FLOWERS);
        tag.apply(Crawlies.VENOMS).add(DesertAnimals.SNAKE_VENOM.get(), Crawlies.SCORPION_VENOM.get());
        // What ants grow is a mushroom to every kitchen.
        tag.apply(Tags.Items.MUSHROOMS).add(Crawlies.ANT_FUNGUS.get());
        tag.apply(ItemTags.FOOT_ARMOR).add(Crawlies.CLIMBING_BOOTS.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(Crawlies.LEAFCUTTERS_CUT).addTag(BlockTags.FLOWERS);
        tag.apply(Crawlies.LEAFCUTTERS_DIG).addTag(BlockTags.DIRT).addTag(BlockTags.SAND);
        tag.apply(Crawlies.TARANTULAS_DIG).addTag(BlockTags.DIRT).addTag(BlockTags.SAND).addTag(BlockTags.TERRACOTTA).add(Blocks.GRAVEL, Blocks.CLAY);
        tag.apply(Crawlies.CRAWLIES_SPAWN_ON).addTag(BlockTags.DIRT).addTag(BlockTags.SAND).addTag(BlockTags.TERRACOTTA).add(Blocks.GRAVEL, Blocks.STONE, Blocks.SANDSTONE,
                Blocks.RED_SANDSTONE);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Crawlies.TARANTULA_BURROW.get(), Crawlies.LEAFCUTTER_NEST.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Crawlies.FLAT_STONE.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Crawlies.ANT_FARM.get(), Crawlies.TERRARIUM.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(EntityTypeTags.ARTHROPOD).add(Crawlies.TARANTULA.get(), Crawlies.SCORPION.get(), Crawlies.STICK_INSECT.get(), Crawlies.LEAFCUTTER_ANT.get());
        tag.apply(Crawlies.PREY).add(EntityType.SILVERFISH, EntityType.ENDERMITE, Mice.ENTITY.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Red-kneed and rose hair tarantulas where it's dry, goliaths, pink-toed and cobalt blue ones where it's wet.
        tag.apply(Crawlies.TARANTULAS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS)
                .add(Biomes.DESERT, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag.apply(Crawlies.SCORPIONS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS).add(Biomes.DESERT);
        tag.apply(Crawlies.STICK_INSECTS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST);
        tag.apply(Crawlies.HAS_NESTS).addTag(BiomeTags.IS_JUNGLE).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(Crawlies.HAS_FLAT_STONES).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS).add(Biomes.DESERT, Biomes.SPARSE_JUNGLE, Biomes.PLAINS, Biomes.FOREST,
                Biomes.MEADOW, Biomes.TAIGA, Biomes.WINDSWEPT_HILLS);
    }

    // --- The wild

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id(name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id(name));
    }

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(configured(NEST), new ConfiguredFeature<>(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(Crawlies.LEAFCUTTER_NEST.get().defaultBlockState()))));
        // Two or three lying about together, with something under each.
        SimpleWeightedRandomList.Builder<BlockState> stones = SimpleWeightedRandomList.builder();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            stones.add(Crawlies.FLAT_STONE.get().defaultBlockState().setValue(FlatStoneBlock.FACING, facing).setValue(FlatStoneBlock.STOCKED, true), 1);
        }
        context.register(configured(FLAT_STONES), new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(6, 4, 2,
                PlacementUtils.filtered(Feature.SIMPLE_BLOCK, new SimpleBlockConfiguration(new WeightedStateProvider(stones)), onOpenGround(Crawlies.CRAWLIES_SPAWN_ON)))));
    }

    /** Nothing in the way but grass, and one of {@code ground} under it. */
    private static BlockPredicate onOpenGround(TagKey<Block> ground) {
        return BlockPredicate.allOf(BlockPredicate.replaceable(), BlockPredicate.noFluid(), BlockPredicate.matchesTag(Direction.DOWN.getNormal(), ground));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        var features = context.lookup(Registries.CONFIGURED_FEATURE);
        // On the ground, and not in the treetops.
        var ground = HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
        context.register(placed(NEST), new PlacedFeature(features.getOrThrow(configured(NEST)), List.of(RarityFilter.onAverageOnceEvery(NEST_RARITY), InSquarePlacement.spread(),
                ground, net.minecraft.world.level.levelgen.placement.BlockPredicateFilter.forPredicate(onOpenGround(Crawlies.LEAFCUTTERS_DIG)), BiomeFilter.biome())));
        context.register(placed(FLAT_STONES), new PlacedFeature(features.getOrThrow(configured(FLAT_STONES)), List.of(RarityFilter.onAverageOnceEvery(FLAT_STONE_RARITY),
                InSquarePlacement.spread(), ground, BiomeFilter.biome())));
    }

    /** How often each of them turns up in the wild, and how many together; and the nests and the stones. */
    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, Crawlies.TARANTULAS_SPAWN_IN, Crawlies.TARANTULA, 3, 1, 2);
        spawn(context, biomes, Crawlies.SCORPIONS_SPAWN_IN, Crawlies.SCORPION, 3, 1, 2);
        spawn(context, biomes, Crawlies.STICK_INSECTS_SPAWN_IN, Crawlies.STICK_INSECT, 5, 1, 3);
        feature(context, biomes, Crawlies.HAS_NESTS, NEST);
        feature(context, biomes, Crawlies.HAS_FLAT_STONES, FLAT_STONES);
    }

    private static void feature(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where, String name) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name)), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(where),
                HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(placed(name))), GenerationStep.Decoration.VEGETAL_DECORATION));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    /** A soldier ant's bite: "was bitten to death by soldier ants". */
    static void damageTypes(BootstrapContext<DamageType> context) {
        context.register(Crawlies.ANT_BITE, new DamageType("reikosfarming.antBite", 0.1F));
    }

    // --- Loot and values

    /** What's under a Flat Stone, if it isn't a scorpion. */
    record StoneLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder finds = LootPool.lootPool().setRolls(ConstantValue.exactly(1));
            GardenBugs.CRICKETS.items().forEach(cricket -> find(finds, 9, cricket.get(), 2));
            find(finds, 26, Soils.EARTHWORM.get(), 3);
            find(finds, 12, Items.CLAY_BALL, 3);
            find(finds, 8, Items.FLINT, 1);
            find(finds, 6, Items.BONE, 1);
            find(finds, 6, Greywater.HUMUS.get(), 1);
            find(finds, 4, Items.IRON_NUGGET, 4);
            find(finds, 2, Items.GOLD_NUGGET, 3);
            find(finds, 1, Items.EMERALD, 1);
            output.accept(Crawlies.FLAT_STONE_LOOT, LootTable.lootTable().withPool(finds));
        }

        private static void find(LootPool.Builder pool, int weight, ItemLike item, int most) {
            var entry = LootItem.lootTableItem(item).setWeight(weight);
            pool.add(most == 1 ? entry : entry.apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, most))));
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        Crawlies.TARANTULA_ITEMS.forEach(tarantula -> item.accept(tarantula.get(), 60));
        Crawlies.SCORPION_ITEMS.forEach(scorpion -> item.accept(scorpion.get(), 60));
        Crawlies.STICK_INSECT_ITEMS.forEach(insect -> item.accept(insect.get(), 40));
        item.accept(Crawlies.TARANTULA_MOLT.get(), 35);
        item.accept(Crawlies.SCORPION_VENOM.get(), 25);
        item.accept(Crawlies.ANT_FUNGUS.get(), 8);
        item.accept(Crawlies.QUEEN.get(), 100);
        item.accept(Crawlies.FRASS.get(), 6);
    }

    /** What rots down in a composter: the fungus and the Frass. */
    static void compostables(BiConsumer<DeferredItem<?>, Float> item) {
        item.accept(Crawlies.ANT_FUNGUS, 0.65F);
        item.accept(Crawlies.FRASS, 0.5F);
    }

    static ChickenCoop.Hatching hatching() {
        return new ChickenCoop.Hatching(Crawlies.STICK_INSECT.get());
    }

    // --- Models

    static void models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final net.neoforged.neoforge.client.model.generators.BlockStateProvider provider;

        Models(net.neoforged.neoforge.client.model.generators.BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            burrow();
            flatStone();
            nest();
            antFarm();
            terrarium();
            var items = provider.itemModels();
            List<Item> flat = new ArrayList<>(List.of(Crawlies.TARANTULA_MOLT.get(), Crawlies.SCORPION_VENOM.get(), Crawlies.ANT_FUNGUS.get(), Crawlies.QUEEN.get(),
                    Crawlies.FRASS.get(), Crawlies.STICK_INSECT_EGG.get(), Crawlies.CLIMBING_BOOTS.get()));
            Stream.of(Crawlies.TARANTULA_ITEMS, Crawlies.SCORPION_ITEMS, Crawlies.STICK_INSECT_ITEMS).flatMap(List::stream).forEach(item -> flat.add(item.get()));
            flat.forEach(items::basicItem);
            Crawlies.SPAWN_EGGS.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
        }

        private ResourceLocation block(String name) {
            return provider.modLoc("block/" + name);
        }

        private BlockModelBuilder start(String name, String particle) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block"))).texture("particle", block(particle));
        }

        /** A box with each face cut from its texture where it lies in the block, and hidden where it's against a neighbouring block. */
        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture, String top) {
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
                boolean edge = switch (side) {
                    case UP -> y2 == 16;
                    case DOWN -> y1 == 0;
                    case NORTH -> z1 == 0;
                    case SOUTH -> z2 == 16;
                    case WEST -> x1 == 0;
                    case EAST -> x2 == 16;
                };
                if (edge) {
                    face.cullface(side);
                }
            });
        }

        /** The four sides of a hollow box, {@code thick} thick. */
        private static void ring(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, float thick, String texture, String top) {
            box(model, x1, y1, z1, x2, y2, z1 + thick, texture, top);
            box(model, x1, y1, z2 - thick, x2, y2, z2, texture, top);
            box(model, x1, y1, z1 + thick, x1 + thick, y2, z2 - thick, texture, top);
            box(model, x2 - thick, y1, z1 + thick, x2, y2, z2 - thick, texture, top);
        }

        /** Something flat lying on the ground, seen from above only. */
        private static void flat(BlockModelBuilder model, float from, float y, float to, String texture) {
            model.element().from(from, y, from).to(to, y, to).face(Direction.UP).texture(texture).uvs(from, from, to, to).end().end();
        }

        /** Something leafy: two pictures crossed, {@code size} wide and high, standing at {@code x}, {@code y}, {@code z}. */
        private static void crossed(BlockModelBuilder model, float x, float y, float z, float size, String texture) {
            for (float angle : new float[] {45.0F, -45.0F}) {
                model.element().from(x - size / 2, y, z).to(x + size / 2, y + size, z).rotation().origin(x, y, z).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                        .face(Direction.NORTH).texture(texture).uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture(texture).uvs(0, 0, 16, 16).end().end();
            }
        }

        /** The Tarantula Burrow: a black hole with a round rim of silk, eight pieces of it, and earth and threads scattered round about. */
        private void burrow() {
            BlockModelBuilder model = start("tarantula_burrow", "tarantula_burrow_silk").renderType("cutout")
                    .texture("hole", block("tarantula_burrow"))
                    .texture("silk", block("tarantula_burrow_silk"));
            flat(model, 0, 0.1F, 16, "#hole");
            for (float angle : new float[] {0.0F, 45.0F}) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    float x = 8 + side.getStepX() * 4.4F;
                    float z = 8 + side.getStepZ() * 4.4F;
                    float wide = side.getAxis() == Direction.Axis.Z ? 2.1F : 0.7F;
                    float deep = side.getAxis() == Direction.Axis.X ? 2.1F : 0.7F;
                    // Those at an angle a shade lower, so they don't fight with the others where they meet.
                    box(model, x - wide, 0, z - deep, x + wide, angle == 0.0F ? 1.4F : 1.25F, z + deep, "#silk", "#silk")
                            .rotation().origin(8, 0, 8).axis(Direction.Axis.Y).angle(angle).end();
                }
            }
            provider.simpleBlock(Crawlies.TARANTULA_BURROW.get(), model);
            provider.simpleBlockItem(Crawlies.TARANTULA_BURROW.get(), model);
        }

        /** The Flat Stone: lying, and leaning up on its edge with its damp side to you. */
        private void flatStone() {
            BlockModelBuilder lying = stoneModel("flat_stone");
            box(lying, 1.5F, 0.6F, 1, 14.5F, 3.4F, 15, "#side", "#stone");
            box(lying, 1, 0.8F, 2.5F, 1.5F, 3, 13.5F, "#side", "#stone");
            box(lying, 14.5F, 0.8F, 2, 15, 3.1F, 12.5F, "#side", "#stone");
            box(lying, 3, 3.4F, 2, 13, 4.4F, 13, "#side", "#stone");
            box(lying, 4.5F, 4.4F, 3.5F, 11, 5, 10, "#side", "#stone");
            // It lies on pebbles: there's room to get in under it.
            box(lying, 2, 0, 11.5F, 5, 0.6F, 14.5F, "#side", "#side");
            box(lying, 11, 0, 11, 14, 0.6F, 14, "#side", "#side");
            box(lying, 2.5F, 0, 1.5F, 5, 0.6F, 4, "#side", "#side");
            box(lying, 11.5F, 0, 2, 13.5F, 0.6F, 4.5F, "#side", "#side");
            BlockModelBuilder turned = stoneModel("flat_stone_turned");
            flat(turned, 0, 0.1F, 16, "#damp");
            leaning(turned, 1, 0.5F, 11, 15, 12.5F, 13.8F, "#under");
            leaning(turned, 2.5F, 12.5F, 11.2F, 13.5F, 13.2F, 13.6F, "#under");
            leaning(turned, 3, 2, 13.8F, 13, 11.5F, 14.8F, "#stone");
            provider.getVariantBuilder(Crawlies.FLAT_STONE.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(FlatStoneBlock.TURNED) ? turned : lying)
                    .rotationY((int) state.getValue(FlatStoneBlock.FACING).getOpposite().toYRot()).build(), FlatStoneBlock.STOCKED);
            provider.simpleBlockItem(Crawlies.FLAT_STONE.get(), lying);
        }

        /** Part of the stone, tipped back against nothing much. {@code front} is what's to be seen of it from the front. */
        private static void leaning(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String front) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).rotation().origin(8, 0.5F, 12.5F).axis(Direction.Axis.X).angle(22.5F).end().allFaces((side, face) -> {
                switch (side) {
                    case NORTH -> face.texture(front).uvs(x1, 16 - y2, x2, 16 - y1);
                    case SOUTH -> face.texture("#stone").uvs(x1, 16 - y2, x2, 16 - y1);
                    case UP, DOWN -> face.texture("#side").uvs(x1, z1, x2, z2);
                    default -> face.texture("#side").uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        private BlockModelBuilder stoneModel(String name) {
            return start(name, "flat_stone").renderType("cutout")
                    .texture("stone", block("flat_stone"))
                    .texture("side", block("flat_stone_side"))
                    .texture("under", block("flat_stone_under"))
                    .texture("damp", block("flat_stone_damp"));
        }

        /** The Leafcutter Nest: a crater of crumbs, with more or less fungus to be seen down the hole. */
        private void nest() {
            BlockModelBuilder[] models = new BlockModelBuilder[4];
            for (int fungus = 0; fungus < models.length; fungus++) {
                BlockModelBuilder model = start("leafcutter_nest" + (fungus == 0 ? "" : "_" + fungus), "leafcutter_nest")
                        .texture("crumbs", block("leafcutter_nest"))
                        .texture("hole", block("leafcutter_nest_top"))
                        .texture("fungus", block("ant_fungus"));
                box(model, 0, 0, 0, 16, 1.5F, 16, "#crumbs", "#crumbs");
                box(model, 1, 1.5F, 1, 15, 3.5F, 15, "#crumbs", "#crumbs");
                box(model, 2.25F, 3.5F, 2.25F, 13.75F, 5.5F, 13.75F, "#crumbs", "#hole");
                ring(model, 3.25F, 5.5F, 3.25F, 12.75F, 7.25F, 12.75F, 2.25F, "#crumbs", "#crumbs");
                ring(model, 4, 7.25F, 4, 12, 8.75F, 12, 1.75F, "#crumbs", "#crumbs");
                if (fungus > 0) {
                    box(model, 8, 5.5F, 5.75F, 10.25F, 5.5F + fungus * 0.8F, 8, "#fungus", "#fungus");
                }
                if (fungus > 1) {
                    box(model, 5.75F, 5.5F, 7.5F, 8, 5.2F + fungus * 0.8F, 10.25F, "#fungus", "#fungus");
                }
                if (fungus > 2) {
                    box(model, 8.25F, 5.5F, 8.25F, 10.25F, 7.4F, 10.25F, "#fungus", "#fungus");
                }
                models[fungus] = model;
            }
            // Turned any way it likes.
            provider.getVariantBuilder(Crawlies.LEAFCUTTER_NEST.get()).forAllStates(state ->
                    ConfiguredModel.allYRotations(models[state.getValue(LeafcutterNestBlock.FUNGUS)], 0, false));
            provider.simpleBlockItem(Crawlies.LEAFCUTTER_NEST.get(), models[0]);
        }

        /** The Ant Farm: a frame, the earth, and a pane of glass on each side of it. The ants are drawn moving. */
        private void antFarm() {
            BlockModelBuilder empty = farmModel("ant_farm", "ant_farm_earth");
            BlockModelBuilder[] models = new BlockModelBuilder[4];
            for (int fungus = 0; fungus < models.length; fungus++) {
                String level = fungus == 0 ? "" : "_" + fungus;
                models[fungus] = farmModel("ant_farm_colony" + level, "ant_farm_soil" + level);
            }
            provider.horizontalBlock(Crawlies.ANT_FARM.get(), state -> state.getValue(AntFarmBlock.COLONY) ? models[state.getValue(AntFarmBlock.FUNGUS)] : empty);
            // In the pack, with the tunnels: that's what it's for.
            provider.simpleBlockItem(Crawlies.ANT_FARM.get(), models[2]);
        }

        private BlockModelBuilder farmModel(String name, String earth) {
            BlockModelBuilder model = start(name, "terrarium_frame").renderType("translucent")
                    .texture("wood", block("terrarium_frame"))
                    .texture("earth", block(earth))
                    .texture("glass", block("terrarium_glass"));
            box(model, 0, 0, 4, 16, 1.5F, 12, "#wood", "#wood");
            box(model, 0, 14.5F, 4, 16, 16, 12, "#wood", "#wood");
            box(model, 0, 1.5F, 4.25F, 1.5F, 14.5F, 11.75F, "#wood", "#wood");
            box(model, 14.5F, 1.5F, 4.25F, 16, 14.5F, 11.75F, "#wood", "#wood");
            box(model, 1.5F, 1.5F, 5.5F, 14.5F, 14.5F, 10.5F, "#earth", "#earth");
            pane(model, Direction.NORTH, 1.5F, 1.5F, 14.5F, 14.5F, 4.5F);
            pane(model, Direction.SOUTH, 1.5F, 1.5F, 14.5F, 14.5F, 4.5F);
            return model;
        }

        /** A sheet of glass, {@code in} from the edge on the {@code side}, from {@code a1} to {@code a2} along it. */
        private static void pane(BlockModelBuilder model, Direction side, float a1, float y1, float a2, float y2, float in) {
            float at = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 - in : in;
            boolean across = side.getAxis() == Direction.Axis.Z;
            model.element().from(across ? a1 : at, y1, across ? at : a1).to(across ? a2 : at, y2, across ? at : a2)
                    .face(side).texture("#glass").uvs(0, 0, 16, 16).end().end();
        }

        /** The Terrarium, done up for whoever lives in it, who's drawn moving. */
        private void terrarium() {
            BlockModelBuilder empty = tankModel("terrarium", "terrarium_soil");
            bark(empty);
            // For a tarantula: earth, and a slab of cork bark to climb.
            BlockModelBuilder tarantula = tankModel("terrarium_tarantula", "terrarium_soil");
            bark(tarantula);
            crossed(tarantula, 2.75F, 3, 12.5F, 5.5F, "#plant");
            // For a scorpion: sand, and stones piled up at the back.
            BlockModelBuilder scorpion = tankModel("terrarium_scorpion", "terrarium_sand");
            box(scorpion, 8, 3, 12.25F, 14.75F, 5, 14.75F, "#stone", "#stone");
            box(scorpion, 9.25F, 5, 12.75F, 14, 6.75F, 14.75F, "#stone", "#stone");
            box(scorpion, 1.25F, 3, 13, 4, 4.5F, 14.75F, "#stone", "#stone");
            // For a stick insect: leaves, and a twig to hang about on.
            BlockModelBuilder insect = tankModel("terrarium_stick_insect", "terrarium_litter");
            box(insect, 1.5F, 5.7F, 7.4F, 14.5F, 6.7F, 8.6F, "#bark", "#bark").rotation().origin(8, 6.7F, 8).axis(Direction.Axis.Z).angle(-22.5F).end();
            box(insect, 11.5F, 3, 7.5F, 12.4F, 4.6F, 8.5F, "#bark", "#bark");
            box(insect, 3.1F, 3, 7.5F, 4, 7.7F, 8.5F, "#bark", "#bark");
            crossed(insect, 3, 3, 12.75F, 7.5F, "#plant");
            crossed(insect, 12.75F, 3, 12.5F, 6, "#plant");
            provider.horizontalBlock(Crawlies.TERRARIUM.get(), state -> switch (state.getValue(TerrariumBlock.GUEST)) {
                case EMPTY -> empty;
                case TARANTULA -> tarantula;
                case SCORPION -> scorpion;
                case STICK_INSECT -> insect;
            });
            provider.simpleBlockItem(Crawlies.TERRARIUM.get(), empty);
        }

        private static void bark(BlockModelBuilder model) {
            box(model, 5.5F, 3, 13.5F, 14.75F, 10.5F, 14.75F, "#bark", "#bark");
            box(model, 7, 3, 12.75F, 13, 8.5F, 13.5F, "#bark", "#bark");
        }

        private BlockModelBuilder tankModel(String name, String floor) {
            BlockModelBuilder model = start(name, "terrarium_frame").renderType("translucent")
                    .texture("wood", block("terrarium_frame"))
                    .texture("floor", block(floor))
                    .texture("glass", block("terrarium_glass"))
                    .texture("mesh", block("terrarium_mesh"))
                    .texture("bark", block("terrarium_bark"))
                    .texture("stone", block("flat_stone"))
                    .texture("plant", block("terrarium_plant"));
            box(model, 0, 0, 0, 16, 1.5F, 16, "#wood", "#wood");
            ring(model, 0, 12, 0, 16, 13, 16, 1, "#wood", "#wood");
            for (float x : new float[] {0, 15}) {
                for (float z : new float[] {0, 15}) {
                    box(model, x, 1.5F, z, x + 1, 12, z + 1, "#wood", "#wood");
                }
            }
            box(model, 0.75F, 1.5F, 0.75F, 15.25F, 3, 15.25F, "#floor", "#floor");
            for (Direction side : Direction.Plane.HORIZONTAL) {
                pane(model, side, 1, 1.5F, 15, 12, 0.4F);
            }
            model.element().from(1, 12.6F, 1).to(15, 12.6F, 15).face(Direction.UP).texture("#mesh").uvs(1, 1, 15, 15).end()
                    .face(Direction.DOWN).texture("#mesh").uvs(1, 1, 15, 15).end().end();
            return model;
        }
    }
}
