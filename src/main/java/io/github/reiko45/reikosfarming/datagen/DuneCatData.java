package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.cleanup.CleanupCrew;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.dune.Dunes;
import io.github.reiko45.reikosfarming.dune.TsammaVineBlock;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.wildcat.WildCats;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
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
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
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
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, loot, models, spawns and wild plants for the small wild cats ({@link WildCats}) and the animals of the dunes ({@link Dunes}). Kept
 * apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only to share its helpers; it's never run on
 * its own.)
 */
final class DuneCatData extends RecipeProvider {
    /** A patch of Tsamma Melons turns up in about one chunk in this many of the desert. */
    private static final int TSAMMA_RARITY = 9;

    private static final ResourceKey<ConfiguredFeature<?, ?>> MELONS = ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_tsamma_melons"));
    private static final ResourceKey<PlacedFeature> MELONS_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_tsamma_melons"));

    /** The animals that aren't game: they leave nothing. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> EMPTY_HANDED = List.of(WildCats.SERVAL, WildCats.CARACAL, WildCats.LYNX,
            WildCats.PALLAS_CAT, WildCats.SAND_CAT, Dunes.FENNEC_FOX, Dunes.JERBOA);

    private DuneCatData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return Stream.concat(EMPTY_HANDED.stream().map(DeferredHolder::get), Stream.of(Dunes.ORYX.get(), Dunes.SIDEWINDER.get()));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, WildCats.FEATHER_LURE.get())
                .pattern("/S")
                .pattern(" F")
                .define('/', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('F', Tags.Items.FEATHERS)
                .unlockedBy("has_feather", has(Tags.Items.FEATHERS))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Dunes.TSAMMA_SEEDS.get(), 2)
                .requires(Dunes.TSAMMA_MELON.get())
                .unlockedBy("has_tsamma_melon", has(Dunes.TSAMMA_MELON.get()))
                .save(output);
        Ingredient seeds = Ingredient.of(Dunes.TSAMMA_SEEDS.get());
        SimpleCookingRecipeBuilder.smelting(seeds, RecipeCategory.FOOD, Dunes.ROASTED_TSAMMA_SEEDS.get(), 0.1F, 200)
                .unlockedBy("has_tsamma_seeds", has(Dunes.TSAMMA_SEEDS.get())).save(output);
        SimpleCookingRecipeBuilder.smoking(seeds, RecipeCategory.FOOD, Dunes.ROASTED_TSAMMA_SEEDS.get(), 0.1F, 100)
                .unlockedBy("has_tsamma_seeds", has(Dunes.TSAMMA_SEEDS.get())).save(output, ReikosFarming.id("roasted_tsamma_seeds_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(seeds, RecipeCategory.FOOD, Dunes.ROASTED_TSAMMA_SEEDS.get(), 0.1F, 600)
                .unlockedBy("has_tsamma_seeds", has(Dunes.TSAMMA_SEEDS.get())).save(output, ReikosFarming.id("roasted_tsamma_seeds_from_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        Item melon = Dunes.TSAMMA_MELON.get();
        Item seeds = Dunes.TSAMMA_SEEDS.get();
        tag.apply(WildCats.CAT_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.FOODS_RAW_FISH);
        // A fennec eats whatever it comes across.
        tag.apply(Dunes.FENNEC_FOOD).addTag(Tags.Items.EGGS).add(Items.CHICKEN, Items.RABBIT, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Soils.EARTHWORM.get(), melon);
        // Not the seeds it stuffs in its cheeks: those it takes whether it's hungry or not.
        tag.apply(Dunes.JERBOA_FOOD).add(Items.WHEAT, Items.DANDELION, seeds, melon);
        tag.apply(Dunes.ORYX_FOOD).add(Items.WHEAT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.DEAD_BUSH, Steppes.FEATHER_GRASS_ITEM.get(), melon);
        tag.apply(ItemTags.CAMEL_FOOD).add(melon);
        // Pallas fluff stuffs quilts and pillows as down does.
        tag.apply(Geese.DOWN).add(WildCats.PALLAS_FLUFF.get());
        tag.apply(Tags.Items.FOODS_FRUIT).add(melon);
        tag.apply(ItemTags.CHICKEN_FOOD).add(seeds);
        tag.apply(ItemTags.PARROT_FOOD).add(seeds);
        tag.apply(ItemTags.DURABILITY_ENCHANTABLE).add(WildCats.FEATHER_LURE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.SWORD_EFFICIENT).add(Dunes.TSAMMA_VINE.get());
        tag.apply(BlockTags.BEE_GROWABLES).add(Dunes.TSAMMA_VINE.get());
        tag.apply(Dunes.FENNEC_HEARS).add(Blocks.SUSPICIOUS_SAND, Blocks.SUSPICIOUS_GRAVEL);
        tag.apply(Dunes.FENNEC_DIGS_IN).addTag(BlockTags.SAND).add(Blocks.GRAVEL);
        tag.apply(WildCats.SPAWNABLE_ON).addTag(DesertAnimals.SPAWNABLE_ON).add(Blocks.SNOW_BLOCK, Blocks.PODZOL, Blocks.STONE, Blocks.GRAVEL);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> serval = WildCats.SERVAL.get();
        EntityType<?> caracal = WildCats.CARACAL.get();
        EntityType<?> lynx = WildCats.LYNX.get();
        EntityType<?> pallas = WildCats.PALLAS_CAT.get();
        EntityType<?> sandCat = WildCats.SAND_CAT.get();
        EntityType<?> fennec = Dunes.FENNEC_FOX.get();
        EntityType<?> jerboa = Dunes.JERBOA.get();
        EntityType<?> oryx = Dunes.ORYX.get();
        EntityType<?> sidewinder = Dunes.SIDEWINDER.get();
        EntityType<?> mouse = Mice.ENTITY.get();
        EntityType<?> mole = Moles.ENTITY.get();
        EntityType<?> scorpion = Crawlies.SCORPION.get();

        // What each cat hunts, tame or wild: a serval mice and moles, down their holes; a lynx rabbits; a sand cat snakes and scorpions.
        tag.apply(WildCats.SERVAL_PREY).add(mouse, mole, EntityType.RABBIT, EntityType.SILVERFISH);
        tag.apply(WildCats.CARACAL_PREY).add(mouse, EntityType.RABBIT, EntityType.SILVERFISH);
        tag.apply(WildCats.LYNX_PREY).add(mouse, EntityType.RABBIT);
        tag.apply(WildCats.PALLAS_CAT_PREY).add(mouse, mole, EntityType.SILVERFISH);
        tag.apply(WildCats.SAND_CAT_PREY).add(mouse, DesertAnimals.RATTLESNAKE.get(), sidewinder, scorpion, EntityType.SILVERFISH);
        tag.apply(Dunes.FENNEC_PREY).add(mouse, scorpion, EntityType.SILVERFISH, EntityType.ENDERMITE);
        tag.apply(WildCats.CARACAL_SWATS).add(EntityType.PHANTOM, EntityType.VEX);
        tag.apply(WildCats.LYNX_RIVALS).add(EntityType.FOX, Predators.COYOTE.get(), Predators.BOBCAT.get(), NightCritters.RACCOON.get(), SmallHunters.WEASEL.get(),
                serval, caracal);
        tag.apply(WildCats.PLAYS_WITH_LURE).add(EntityType.CAT, EntityType.OCELOT);

        // Llamas and donkeys see off the three that take poultry, and pheasants fly up from them. (One that's been won over they leave be.)
        tag.apply(Predators.LIVESTOCK_PREDATORS).add(serval, caracal, lynx);
        tag.apply(GameBirds.FLUSHES).add(serval, caracal, lynx);
        // An oryx isn't afraid of anything that hunts.
        tag.apply(Dunes.ORYX_SEES_OFF).add(BigCats.LION.get(), BigCats.TIGER.get(), BigCats.LEOPARD.get(), BigCats.COUGAR.get(), Plains.CHEETAH.get(), Plains.HYENA.get(),
                Predators.COYOTE.get(), Predators.BOBCAT.get(), CragAnimals.SNOW_LEOPARD.get(), EntityType.FOX, serval, caracal, lynx);

        // Rattlesnakes and sidewinders slide away from a sand cat, and whatever hunts rattlesnakes hunts sidewinders.
        tag.apply(DesertAnimals.SNAKE_HUNTERS).add(sandCat);
        tag.apply(CleanupCrew.SNAKES).add(sidewinder);
        tag.apply(CleanupCrew.SECRETARY_BIRD_PREY).add(sidewinder);
        tag.apply(DesertAnimals.ROADRUNNER_PREY).add(sidewinder);
        tag.apply(DesertAnimals.MEERKATS_MOB).add(sidewinder);

        // What frightens the little ones.
        tag.apply(NightCritters.THREATS).add(DesertAnimals.RATTLESNAKE.get());
        tag.apply(Predators.PREY).add(jerboa);

        tag.apply(MiniAnimals.CARRIABLE).add(sandCat, fennec, jerboa);
        tag.apply(Bears.SPRAY_REPELS).add(serval, caracal, lynx, pallas, sandCat);
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(oryx);
        tag.apply(Tanning.HIDE_ANIMALS).add(oryx);
        tag.apply(Composting.MAKES_MANURE).add(oryx);
        // Its paws are as good as snowshoes.
        tag.apply(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS).add(lynx);
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        tag.apply(WildCats.SERVALS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(WildCats.CARACALS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.WINDSWEPT_SAVANNA, Biomes.WOODED_BADLANDS);
        tag.apply(WildCats.LYNX_SPAWN_IN).add(Biomes.TAIGA, Biomes.SNOWY_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.GROVE);
        tag.apply(WildCats.PALLAS_CATS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.STONY_PEAKS, Biomes.SNOWY_PLAINS);
        tag.apply(WildCats.SAND_CATS_SPAWN_IN).add(Biomes.DESERT);
        tag.apply(Dunes.FENNEC_FOXES_SPAWN_IN).add(Biomes.DESERT);
        tag.apply(Dunes.JERBOAS_SPAWN_IN).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS);
        tag.apply(Dunes.ORYX_SPAWN_IN).add(Biomes.DESERT, Biomes.SAVANNA, Biomes.BADLANDS);
        tag.apply(Dunes.HAS_GEMSBOK).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag.apply(Dunes.HAS_SCIMITAR_ORYX).add(Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);
        tag.apply(Dunes.SIDEWINDERS_SPAWN_IN).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS);
        tag.apply(Dunes.HAS_TSAMMA_MELONS).add(Biomes.DESERT, Biomes.BADLANDS);
    }

    // --- Loot

    /** What a fennec digs up out of plain sand: more, and better, than a gang of meerkats finds. */
    record DiggingLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Dunes.FENNEC_DIGGING, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(14)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Dunes.TSAMMA_SEEDS.get()).setWeight(14)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(12)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 5.0F))))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(10))
                    .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(8)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.GLASS_BOTTLE).setWeight(6))
                    .add(LootItem.lootTableItem(Items.LAPIS_LAZULI).setWeight(6)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.EMERALD).setWeight(4))
                    .add(LootItem.lootTableItem(Items.ARCHER_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.MINER_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.PRIZE_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.SKULL_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.ARMS_UP_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.BREWER_POTTERY_SHERD).setWeight(1))));
        }
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(Dunes.TSAMMA_SEEDS, new Compostable(0.3F), false);
        compostables.add(Dunes.TSAMMA_MELON, new Compostable(0.65F), false);
        compostables.add(WildCats.PALLAS_FLUFF, new Compostable(0.3F), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(WildCats.FEATHER_LURE.get(), 12);
        worth.accept(WildCats.PALLAS_FLUFF.get(), 25);
        worth.accept(Dunes.TSAMMA_SEEDS.get(), 2);
        worth.accept(Dunes.TSAMMA_MELON.get(), 7);
        worth.accept(Dunes.ROASTED_TSAMMA_SEEDS.get(), 4);
    }

    // --- The wild: Tsamma Melons and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        BlockState vine = Dunes.TSAMMA_VINE.get().defaultBlockState();
        var vines = new WeightedStateProvider(SimpleWeightedRandomList.<BlockState>builder()
                .add(vine.setValue(TsammaVineBlock.AGE, TsammaVineBlock.RIPE), 3)
                .add(vine.setValue(TsammaVineBlock.AGE, 2), 2)
                .add(vine.setValue(TsammaVineBlock.AGE, 1), 1));
        context.register(MELONS, new ConfiguredFeature<>(Feature.RANDOM_PATCH, FeatureUtils.simplePatchConfiguration(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(vines), List.of(Blocks.SAND, Blocks.RED_SAND), 14)));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(MELONS_PLACED, new PlacedFeature(configured.getOrThrow(MELONS), List.of(
                RarityFilter.onAverageOnceEvery(TSAMMA_RARITY), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("wild_tsamma_melons"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Dunes.HAS_TSAMMA_MELONS),
                HolderSet.direct(placed.getOrThrow(MELONS_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
        spawn(context, biomes, WildCats.SERVALS_SPAWN_IN, WildCats.SERVAL, 3, 1, 1);
        spawn(context, biomes, WildCats.CARACALS_SPAWN_IN, WildCats.CARACAL, 2, 1, 1);
        spawn(context, biomes, WildCats.LYNX_SPAWN_IN, WildCats.LYNX, 3, 1, 1);
        spawn(context, biomes, WildCats.PALLAS_CATS_SPAWN_IN, WildCats.PALLAS_CAT, 3, 1, 1);
        spawn(context, biomes, WildCats.SAND_CATS_SPAWN_IN, WildCats.SAND_CAT, 3, 1, 1);
        spawn(context, biomes, Dunes.FENNEC_FOXES_SPAWN_IN, Dunes.FENNEC_FOX, 4, 2, 3);
        spawn(context, biomes, Dunes.JERBOAS_SPAWN_IN, Dunes.JERBOA, 4, 1, 3);
        spawn(context, biomes, Dunes.ORYX_SPAWN_IN, Dunes.ORYX, 3, 3, 5);
        spawn(context, biomes, Dunes.SIDEWINDERS_SPAWN_IN, Dunes.SIDEWINDER, 3, 1, 1);
    }

    private static ResourceKey<BiomeModifier> modifier(String name) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(modifier(type.getId().getPath() + "_spawns"),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        ModelFile[] vines = new ModelFile[TsammaVineBlock.RIPE + 1];
        for (int age = 0; age < vines.length; age++) {
            vines[age] = vine(provider, age);
        }
        provider.getVariantBuilder(Dunes.TSAMMA_VINE.get())
                .forAllStates(state -> ConfiguredModel.allYRotations(vines[state.getValue(TsammaVineBlock.AGE)], 0, false));
        var items = provider.itemModels();
        for (var item : List.of(Dunes.TSAMMA_SEEDS, Dunes.TSAMMA_MELON, Dunes.ROASTED_TSAMMA_SEEDS, WildCats.PALLAS_FLUFF)) {
            items.basicItem(item.get());
        }
        items.withExistingParent("feather_lure", provider.mcLoc("item/handheld_rod")).texture("layer0", provider.modLoc("item/feather_lure"));
        Stream.concat(Dunes.SPAWN_EGGS.stream(), WildCats.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }

    /** A Tsamma Melon's vine: runners and grey-green leaves flat on the sand, more of them as it grows, and at last two round striped melons. */
    private static ModelFile vine(BlockStateProvider provider, int age) {
        String name = "tsamma_vine_" + age;
        BlockModelBuilder model = provider.models().getBuilder(name).renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/" + name))
                .texture("leaves", provider.modLoc("block/" + name))
                .texture("upright", provider.modLoc("block/tsamma_vine_upright"))
                .texture("melon", provider.modLoc("block/tsamma_melon_side"))
                .texture("top", provider.modLoc("block/tsamma_melon_top"));
        mat(model, 0.3F, 0, age == 0 ? 3 : 0);
        if (age > 0) {
            mat(model, 1.6F, 45, age == 1 ? 3 : 1);
        }
        if (age > 1) {
            for (float angle : new float[] {22.5F, -45}) {
                model.element().from(2, 0, 8).to(14, 8, 8).rotation().origin(8, 0, 8).axis(Direction.Axis.Y).angle(angle).end()
                        .face(Direction.NORTH).texture("#upright").uvs(0, 4, 16, 16).end()
                        .face(Direction.SOUTH).texture("#upright").uvs(0, 4, 16, 16).end().end();
            }
        }
        if (age == TsammaVineBlock.RIPE) {
            melon(model, 1.5F, 2.5F, 6.4F, 22.5F);
            melon(model, 8.8F, 8.2F, 5.2F, -22.5F);
        }
        return model;
    }

    /** A flat sheet of leaves at {@code height}, turned and drawn in from the edges. */
    private static void mat(BlockModelBuilder model, float height, float angle, float in) {
        model.element().from(in, height, in).to(16 - in, height, 16 - in).rotation().origin(8, height, 8).axis(Direction.Axis.Y).angle(angle).end()
                .face(Direction.UP).texture("#leaves").uvs(0, 0, 16, 16).end()
                .face(Direction.DOWN).texture("#leaves").uvs(0, 0, 16, 16).end().end();
    }

    /** A round melon {@code size} across: a box with its corners taken off, by way of two more through it. */
    private static void melon(BlockModelBuilder model, float x, float z, float size, float angle) {
        float in = size * 0.14F;
        float cx = x + size / 2;
        float cz = z + size / 2;
        for (float[] box : new float[][] {{in, 0, in, size - in, size, size - in}, {0, in, in, size, size - in, size - in}, {in, in, 0, size - in, size - in, size}}) {
            model.element().from(x + box[0], box[1], z + box[2]).to(x + box[3], box[4], z + box[5])
                    .rotation().origin(cx, 0, cz).axis(Direction.Axis.Y).angle(angle).end()
                    .allFaces((side, face) -> {
                        if (side.getAxis().isVertical()) {
                            face.texture("#top").uvs(box[0] / size * 16, box[2] / size * 16, box[3] / size * 16, box[5] / size * 16);
                        } else {
                            boolean alongX = side.getAxis() == Direction.Axis.Z;
                            face.texture("#melon").uvs((alongX ? box[0] : box[2]) / size * 16, 16 - box[4] / size * 16, (alongX ? box[3] : box[5]) / size * 16,
                                    16 - box[1] / size * 16);
                        }
                    });
        }
    }
}
