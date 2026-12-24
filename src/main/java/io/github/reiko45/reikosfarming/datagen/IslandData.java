package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.island.BoobyNestBlock;
import io.github.reiko45.reikosfarming.island.CoconutPalms;
import io.github.reiko45.reikosfarming.island.CoconutsBlock;
import io.github.reiko45.reikosfarming.island.Islands;
import io.github.reiko45.reikosfarming.island.PalmFrondBlock;
import io.github.reiko45.reikosfarming.island.SproutingCoconutBlock;
import io.github.reiko45.reikosfarming.island.TropicalIslandStructure;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.StructureTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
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
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.util.TransformationHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Recipes, tags, loot, models and the lie of the land for the tropical islands: their animals ({@link Islands}), and the palms that grow there
 * ({@link CoconutPalms}). Kept apart from the providers so they stay readable; they call the methods here. (It's a recipe provider only to
 * share its helpers; it's never run on its own.)
 */
final class IslandData extends RecipeProvider {
    /** There's an island in about every square of sea this many chunks across, and never two nearer each other than the second number. */
    private static final int SPACING = 26;
    private static final int SEPARATION = 12;
    private static final int SALT = 731940562;

    /** They aren't game: they leave nothing but a feather, those that have any. */
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> EMPTY_HANDED = List.of(Islands.GIANT_TORTOISE, Islands.COCONUT_CRAB);
    static final List<DeferredHolder<EntityType<?>, ? extends EntityType<?>>> FEATHERED = List.of(Islands.BOOBY, Islands.FRIGATEBIRD);

    private IslandData() {
        super(null, null);
    }

    static Stream<EntityType<?>> animals() {
        return Stream.concat(EMPTY_HANDED.stream(), FEATHERED.stream()).map(DeferredHolder::get);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Split: two halves to eat, and the husk is left over.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CoconutPalms.COCONUT_HALF.get(), 2)
                .requires(CoconutPalms.COCONUT.get())
                .unlockedBy("has_coconut", has(CoconutPalms.COCONUT.get()))
                .save(output);
        // Coir twists into the best rope there is for boats.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Textiles.ROPE_ITEM.get(), 2)
                .pattern("C")
                .pattern("C")
                .pattern("C")
                .define('C', CoconutPalms.COIR.get())
                .unlockedBy("has_coir", has(CoconutPalms.COIR.get()))
                .save(output, ReikosFarming.id("rope_from_coir"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING)
                .requires(CoconutPalms.COIR.get(), 2)
                .unlockedBy("has_coir", has(CoconutPalms.COIR.get()))
                .save(output, ReikosFarming.id("string_from_coir"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.JUNGLE_PLANKS, 4)
                .requires(CoconutPalms.TRUNK_ITEM.get())
                .unlockedBy("has_palm_trunk", has(CoconutPalms.TRUNK_ITEM.get()))
                .save(output, ReikosFarming.id("jungle_planks_from_palm_trunk"));
        // A scrape in the sand with a ring round it, to start a colony of your own.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Islands.BOOBY_NEST_ITEM.get())
                .pattern(" G ")
                .pattern("GSG")
                .pattern(" G ")
                .define('G', Islands.SEABIRD_GUANO.get())
                .define('S', ItemTags.SAND)
                .unlockedBy("has_seabird_guano", has(Islands.SEABIRD_GUANO.get()))
                .save(output);
        // Coconut oil, for want of any other name for it.
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        Ingredient coconuts = Ingredient.of(CoconutPalms.WHOLE);
        ModRecipeProvider.pressOil(output.withConditions(new NotCondition(foodCore)), "cooking_oil_from_coconuts", coconuts, 1, OilPressing.COOKING_OIL.get(), 2);
        ModRecipeProvider.pressOil(output.withConditions(foodCore), "cooking_oil_from_coconuts_harvestcraft", coconuts, 1,
                ModRecipeProvider.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "cookingoilitem"), 2);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // This mod's coconuts, and whatever other mods call one.
        tag.apply(ModTags.Items.crop("coconut")).add(CoconutPalms.COCONUT.get());
        tag.apply(common("fruits/coconut")).add(CoconutPalms.COCONUT.get());
        tag.apply(CoconutPalms.WHOLE).add(CoconutPalms.COCONUT.get()).addTag(ModTags.Items.crop("coconut")).addTag(common("fruits/coconut"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "coconutitem"));
        tag.apply(Jungles.FRUIT).add(CoconutPalms.COCONUT_HALF.get());
        tag.apply(Islands.GIANT_TORTOISE_FOOD).addTag(Jungles.FRUIT).add(Items.CACTUS, Items.DANDELION, Items.CARROT, Items.BEETROOT);
        tag.apply(Islands.COCONUT_CRAB_FOOD).addTag(CoconutPalms.WHOLE).add(CoconutPalms.COCONUT_HALF.get());
        tag.apply(Islands.COCONUT_CRAB_TREASURES).addTag(Tags.Items.INGOTS).addTag(Tags.Items.NUGGETS).addTag(Tags.Items.GEMS).addTag(Tags.Items.TOOLS)
                .addTag(Tags.Items.MUSIC_DISCS)
                .add(Items.CLOCK, Items.COMPASS, Items.RECOVERY_COMPASS, Items.SPYGLASS, Items.GLASS_BOTTLE, Items.LANTERN, Items.BELL, Items.GOLDEN_APPLE,
                        Items.GOLDEN_CARROT, Shellfish.PEARL.get());
        tag.apply(ItemTags.LOGS_THAT_BURN).add(CoconutPalms.TRUNK_ITEM.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(CoconutPalms.COCONUT.get(), CoconutPalms.COCONUT_HALF.get(), CoconutPalms.COIR.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.LOGS_THAT_BURN).add(CoconutPalms.TRUNK.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(CoconutPalms.COCONUTS.get());
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(CoconutPalms.FROND.get());
        tag.apply(BlockTags.SWORD_EFFICIENT).add(CoconutPalms.FROND.get(), CoconutPalms.SPROUTING_COCONUT.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Islands.BOOBY_NEST.get());
        tag.apply(AsianForests.GIBBON_HOLDS).add(CoconutPalms.FROND.get());
        // It leaves the flowers it has sown alone, and has the rest.
        tag.apply(Islands.GIANT_TORTOISE_GRAZES).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.DANDELION, Blocks.DEAD_BUSH, Blocks.CACTUS);
        tag.apply(Islands.GIANT_TORTOISE_SOWS).add(Blocks.POPPY, Blocks.ORANGE_TULIP, Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY,
                Blocks.CORNFLOWER, Blocks.FERN);
        tag.apply(Islands.COCONUT_CRAB_CHESTS).addTag(Tags.Blocks.CHESTS_WOODEN).addTag(Tags.Blocks.BARRELS);
        tag.apply(Islands.BOOBIES_NEST_ON).addTag(BlockTags.SAND).addTag(BlockTags.DIRT).addTag(BlockTags.BASE_STONE_OVERWORLD)
                .add(Blocks.GRAVEL, Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.SANDSTONE);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(Islands.FRIGATEBIRD_VICTIMS).add(Islands.BOOBY.get(), Shorebirds.SEAGULL.get(), Shorebirds.PELICAN.get(), Shorebirds.PUFFIN.get());
        // Small enough for a Wicker Carrier, if you mind the claws.
        tag.apply(MiniAnimals.CARRIABLE).add(Islands.COCONUT_CRAB.get(), Islands.BOOBY.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        tag.apply(Islands.HAS_TROPICAL_ISLANDS).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        tag.apply(Islands.FRIGATEBIRDS_VISIT).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        tag.apply(Islands.COCONUT_CRABS_COME_IN).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.BEACH, Biomes.MANGROVE_SWAMP);
    }

    /** The one structure tag: what a frigatebird knows the way to. */
    static final class StructureTags extends StructureTagsProvider {
        StructureTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
            super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            tag(Islands.TROPICAL_ISLANDS).add(Islands.TROPICAL_ISLAND);
        }
    }

    // --- Loot and values

    private static LootPool.Builder one(LootPool.Builder pool, int weight, ItemLike item, int most) {
        return pool.add(LootItem.lootTableItem(item).setWeight(weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, most))));
    }

    /** What a booby finds for whoever has danced with him. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder presents = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
            one(presents, 20, Items.STICK, 1);
            one(presents, 16, Items.FEATHER, 2);
            one(presents, 12, ReefLife.TURBAN_SHELL.get(), 1);
            one(presents, 12, ReefLife.WHELK_SHELL.get(), 1);
            one(presents, 12, ReefLife.MOON_SHELL.get(), 1);
            one(presents, 10, Items.FLINT, 1);
            one(presents, 6, Items.PRISMARINE_CRYSTALS, 2);
            one(presents, 5, ReefLife.CONCH.get(), 1);
            one(presents, 4, Items.NAUTILUS_SHELL, 1);
            one(presents, 2, Shellfish.PEARL.get(), 1);
            one(presents, 1, Items.HEART_OF_THE_SEA, 1);
            output.accept(Islands.BOOBY_PRESENT, LootTable.lootTable().withPool(presents));
        }
    }

    /** What generations of robber crabs have carried off from passing ships. */
    record HoardLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder shiny = LootPool.lootPool().setRolls(UniformGenerator.between(4.0F, 7.0F));
            one(shiny, 18, Items.GOLD_NUGGET, 9);
            one(shiny, 16, Items.IRON_NUGGET, 9);
            one(shiny, 12, Items.IRON_INGOT, 3);
            one(shiny, 9, Items.GOLD_INGOT, 3);
            one(shiny, 8, Items.GLASS_BOTTLE, 2);
            one(shiny, 7, Items.EMERALD, 3);
            one(shiny, 5, Shellfish.PEARL.get(), 2);
            one(shiny, 4, Items.LAPIS_LAZULI, 6);
            one(shiny, 2, Items.DIAMOND, 1);
            LootPool.Builder things = LootPool.lootPool().setRolls(UniformGenerator.between(1.0F, 3.0F));
            one(things, 8, Items.SPYGLASS, 1);
            one(things, 8, Items.COMPASS, 1);
            one(things, 7, Items.CLOCK, 1);
            one(things, 7, Items.SHEARS, 1);
            one(things, 6, Items.IRON_SHOVEL, 1);
            one(things, 5, Items.LANTERN, 1);
            one(things, 4, Items.GOLDEN_PICKAXE, 1);
            one(things, 3, Items.BELL, 1);
            one(things, 2, Items.MUSIC_DISC_CAT, 1);
            LootPool.Builder husks = LootPool.lootPool().setRolls(ConstantValue.exactly(2.0F));
            one(husks, 3, CoconutPalms.COCONUT_SHELL.get(), 4);
            one(husks, 2, CoconutPalms.COIR.get(), 5);
            one(husks, 2, CoconutPalms.COCONUT.get(), 2);
            output.accept(Islands.ROBBER_CRAB_HOARD, LootTable.lootTable().withPool(shiny).withPool(things).withPool(husks));
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(CoconutPalms.COCONUT.get(), 20);
        worth.accept(CoconutPalms.COCONUT_HALF.get(), 9);
        worth.accept(CoconutPalms.COIR.get(), 4);
        worth.accept(Islands.SEABIRD_GUANO.get(), 6);
    }

    // --- The islands

    static void structures(BootstrapContext<Structure> context) {
        context.register(Islands.TROPICAL_ISLAND, new TropicalIslandStructure(new Structure.StructureSettings.Builder(
                context.lookup(Registries.BIOME).getOrThrow(Islands.HAS_TROPICAL_ISLANDS))
                .generationStep(GenerationStep.Decoration.SURFACE_STRUCTURES)
                .spawnOverrides(Map.of(MobCategory.CREATURE, new StructureSpawnOverride(StructureSpawnOverride.BoundingBoxType.PIECE, WeightedRandomList.create(
                        new MobSpawnSettings.SpawnerData(Islands.GIANT_TORTOISE.get(), 3, 1, 2),
                        new MobSpawnSettings.SpawnerData(Islands.COCONUT_CRAB.get(), 4, 1, 2),
                        new MobSpawnSettings.SpawnerData(Islands.BOOBY.get(), 5, 2, 4),
                        new MobSpawnSettings.SpawnerData(Islands.FRIGATEBIRD.get(), 2, 1, 2)))))
                .build()));
    }

    static void structureSets(BootstrapContext<StructureSet> context) {
        context.register(Islands.TROPICAL_ISLANDS_SET, new StructureSet(context.lookup(Registries.STRUCTURE).getOrThrow(Islands.TROPICAL_ISLAND),
                new RandomSpreadStructurePlacement(SPACING, SEPARATION, RandomSpreadType.LINEAR, SALT)));
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var item : List.of(CoconutPalms.COCONUT, CoconutPalms.COCONUT_HALF, CoconutPalms.COCONUT_SHELL, CoconutPalms.COIR, CoconutPalms.FROND_ITEM, Islands.SEABIRD_GUANO)) {
            items.basicItem(item.get());
        }
        Islands.SPAWN_EGGS.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));

        ModelFile trunk = trunk(provider);
        provider.axisBlock(CoconutPalms.TRUNK.get(), trunk, trunk);
        provider.simpleBlockItem(CoconutPalms.TRUNK.get(), trunk);

        ModelFile heart = heart(provider);
        ModelFile[][] lengths = new ModelFile[2][];
        for (int slant = 0; slant < 2; slant++) {
            lengths[slant] = new ModelFile[] {frond(provider, "inner", 9.5F, 22.5F, slant == 1), frond(provider, "middle", 16.1F, -22.5F, slant == 1),
                    frond(provider, "tip", 25.4F, -45.0F, slant == 1)};
        }
        provider.getVariantBuilder(CoconutPalms.FROND.get()).forAllStatesExcept(state -> {
            PalmFrondBlock.Part part = state.getValue(PalmFrondBlock.PART);
            return ConfiguredModel.builder()
                    .modelFile(part == PalmFrondBlock.Part.HEART ? heart : lengths[state.getValue(PalmFrondBlock.DIAGONAL) ? 1 : 0][part.ordinal() - 1])
                    .rotationY(((int) state.getValue(PalmFrondBlock.FACING).toYRot() + 180) % 360)
                    .build();
        }, PalmFrondBlock.PERSISTENT);

        ModelFile[] bunches = {bunch(provider, 0, "green", 3.4F), bunch(provider, 1, "turning", 4.6F), bunch(provider, 2, "brown", 5.6F)};
        provider.getVariantBuilder(CoconutPalms.COCONUTS.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(bunches[state.getValue(CoconutsBlock.AGE)])
                .rotationY(((int) state.getValue(CoconutsBlock.FACING).toYRot() + 180) % 360)
                .build());
        ModelFile[] sprouts = {sprout(provider, 0), sprout(provider, 1)};
        provider.getVariantBuilder(CoconutPalms.SPROUTING_COCONUT.get()).forAllStates(state ->
                ConfiguredModel.allYRotations(sprouts[state.getValue(SproutingCoconutBlock.STAGE)], 0, false));

        provider.getVariantBuilder(Islands.BOOBY_NEST.get()).forAllStates(state ->
                ConfiguredModel.allYRotations(nest(provider, state.getValue(BoobyNestBlock.GUANO), state.getValue(BoobyNestBlock.EGGS)), 0, false));
        provider.simpleBlockItem(Islands.BOOBY_NEST.get(), nest(provider, 2, 2));
    }

    /** A palm's trunk: ten pixels across, a little thicker at every ring. */
    private static ModelFile trunk(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("coconut_palm_trunk")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/coconut_palm_trunk"))
                .texture("side", provider.modLoc("block/coconut_palm_trunk"))
                .texture("end", provider.modLoc("block/coconut_palm_trunk_top"));
        model.element().from(3.4F, 0, 3.4F).to(12.6F, 16, 12.6F).allFaces((face, side) -> {
            boolean end = face.getAxis() == Direction.Axis.Y;
            side.texture(end ? "#end" : "#side").uvs(3.4F, end ? 3.4F : 0, 12.6F, end ? 12.6F : 16).cullface(end ? face : null);
        }).end();
        for (int ring = 0; ring < 3; ring++) {
            float y = 1.0F + ring * 5.0F;
            model.element().from(2.9F, y, 2.9F).to(13.1F, y + 1.6F, 13.1F).allFaces((face, side) -> {
                boolean end = face.getAxis() == Direction.Axis.Y;
                side.texture("#side").uvs(2.9F, end ? 6 : 16 - y - 1.6F, 13.1F, end ? 8 : 16 - y);
            }).end();
        }
        return model;
    }

    /** The crown of a palm: the brown foot of the fronds, and the young ones standing up out of it. */
    private static ModelFile heart(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("palm_frond_heart").renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/palm_frond_crown"))
                .texture("crown", provider.modLoc("block/palm_frond_crown"))
                .texture("young", provider.modLoc("block/palm_frond_heart"));
        BearPredatorData.heap(model, 4, 0, 4, 12, 5, 12, "#crown", "#crown");
        BearPredatorData.heap(model, 5, 5, 5, 11, 10, 11, "#crown", "#crown");
        for (float turn : new float[] {45.0F, -45.0F}) {
            model.element().from(-4, 7, 8).to(20, 31, 8).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(turn).end().shade(false)
                    .face(Direction.NORTH).texture("#young").uvs(0, 0, 16, 16).end()
                    .face(Direction.SOUTH).texture("#young").uvs(0, 0, 16, 16).end().end();
        }
        return model;
    }

    /**
     * A length of frond growing north: its rib starts {@code height} up in the south and slopes at {@code slope}. The leaflets lie out to both
     * sides, and hang from it. One that slants is the same thing, longer, turned an eighth of the way round.
     */
    private static ModelFile frond(BlockStateProvider provider, String part, float height, float slope, boolean slanting) {
        BlockModelBuilder model = provider.models().getBuilder("palm_frond_" + part + (slanting ? "_slanting" : "")).renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/palm_frond_middle"))
                .texture("leaf", provider.modLoc("block/palm_frond_" + part))
                .texture("fringe", provider.modLoc("block/palm_frond_" + part + "_fringe"));
        // Turned round the end it's joined on by; the game stretches it to reach the other.
        plane(model, 0.0F, 16.0F, height, slope, 0.0F);
        plane(model, 1.5F, 14.5F, height - 1.2F, slope, 0.0F);
        hanging(model, 8.0F, height, 9.0F, slope);
        hanging(model, 4.4F, height, 6.0F, slope);
        hanging(model, 11.6F, height, 6.0F, slope);
        if (part.equals("inner")) { // its stalk, out of the crown in the block before
            model.element().from(7.2F, height - 1.6F, 15.5F).to(8.8F, height, 21.5F).rotation().origin(8, height, 16).axis(Direction.Axis.X).angle(slope).end()
                    .allFaces((face, side) -> side.texture("#leaf").uvs(7.5F, 4, 8.5F, 10)).end();
        }
        if (slanting) {
            model.rootTransforms().origin(TransformationHelper.TransformOrigin.CENTER).scale(1.0F, 1.0F, 1.4142F).leftRotation(0.0F, -45.0F, 0.0F, true).end();
        }
        return model;
    }

    /** The leaflets from above and below, {@code from} to {@code to} across. */
    private static void plane(BlockModelBuilder model, float from, float to, float height, float slope, float nudge) {
        model.element().from(from, height + nudge, 0).to(to, height + nudge, 16)
                .rotation().origin(8, height, 16).axis(Direction.Axis.X).angle(slope).rescale(true).end().shade(false)
                .face(Direction.UP).texture("#leaf").uvs(from, 0, to, 16).end()
                .face(Direction.DOWN).texture("#leaf").uvs(from, 16, to, 0).end().end();
    }

    /** The leaflets that hang down, in a sheet along the frond at {@code x}. */
    private static void hanging(BlockModelBuilder model, float x, float height, float deep, float slope) {
        model.element().from(x, height - deep, 0).to(x, height, 16)
                .rotation().origin(8, height, 16).axis(Direction.Axis.X).angle(slope).rescale(true).end().shade(false)
                .face(Direction.EAST).texture("#fringe").uvs(16, 0, 0, 16).end()
                .face(Direction.WEST).texture("#fringe").uvs(0, 0, 16, 16).end().end();
    }

    /** Coconuts hanging by their stalks against the trunk, which is to the north. */
    private static ModelFile bunch(BlockStateProvider provider, int age, String colour, float size) {
        BlockModelBuilder model = provider.models().getBuilder("coconuts_" + age)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/coconut_" + colour))
                .texture("nut", provider.modLoc("block/coconut_" + colour))
                .texture("stalk", provider.modLoc("block/coconut_turning"));
        BearPredatorData.heap(model, 7.4F, 13.4F, -2.6F, 8.6F, 14.6F, 4.6F, "#stalk", "#stalk");
        nut(model, 8.0F, 13.8F, 3.4F, size);
        nut(model, 5.0F, 11.4F, 1.6F, size * 0.94F);
        nut(model, 11.2F, 11.0F, 2.0F, size);
        nut(model, 8.2F, 8.6F, 2.6F, size * 0.97F);
        return model;
    }

    /** One coconut, a cube with a smaller one through it each way so that it's nearly round, hanging from {@code top}. */
    private static void nut(BlockModelBuilder model, float x, float top, float z, float size) {
        float half = size / 2;
        float in = size * 0.14F;
        BearPredatorData.heap(model, x - half + in, top - size, z - half + in, x + half - in, top, z + half - in, "#nut", "#nut");
        BearPredatorData.heap(model, x - half, top - size + in, z - half + in, x + half, top - in, z + half - in, "#nut", "#nut");
        BearPredatorData.heap(model, x - half + in, top - size + in, z - half, x + half - in, top - in, z + half, "#nut", "#nut");
    }

    /** A coconut half in the ground with a shoot coming out of it. */
    private static ModelFile sprout(BlockStateProvider provider, int stage) {
        BlockModelBuilder model = provider.models().getBuilder("sprouting_coconut_" + stage).renderType("cutout").ao(false)
                .texture("particle", provider.modLoc("block/coconut_brown"))
                .texture("nut", provider.modLoc("block/coconut_brown"))
                .texture("leaf", provider.modLoc("block/sprouting_coconut_" + stage));
        nut(model, 8.0F, 4.2F, 8.0F, 6.4F);
        for (float turn : new float[] {45.0F, -45.0F}) {
            model.element().from(0.8F, 0, 8).to(15.2F, 16, 8).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(turn).rescale(true).end().shade(false)
                    .face(Direction.NORTH).texture("#leaf").uvs(0, 0, 16, 16).end()
                    .face(Direction.SOUTH).texture("#leaf").uvs(0, 0, 16, 16).end().end();
        }
        return model;
    }

    /** A booby's nest: a bare patch, the ring round it heaped higher the longer it's been there, and the eggs. */
    private static ModelFile nest(BlockStateProvider provider, int guano, int eggs) {
        BlockModelBuilder model = provider.models().getBuilder("booby_nest_" + guano + "_" + eggs).renderType("cutout")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/booby_nest_0"))
                .texture("ground", provider.modLoc("block/booby_nest_" + guano))
                .texture("guano", provider.modLoc("block/booby_nest_guano"))
                .texture("egg", provider.modLoc("block/booby_nest_egg"));
        model.element().from(0, 0, 0).to(16, 0.35F, 16).face(Direction.UP).texture("#ground").uvs(0, 0, 16, 16).end().end();
        // Splashed up into little crusts all the way round.
        float[][] crusts = {{2.0F, 6.2F, 1.8F, 3.4F}, {12.6F, 5.0F, 1.6F, 3.8F}, {5.6F, 12.8F, 4.0F, 1.6F}, {6.8F, 1.6F, 3.6F, 1.5F}, {11.4F, 11.2F, 2.0F, 2.0F}, {3.0F, 10.8F, 2.0F, 2.0F}, {3.4F, 3.0F, 2.0F, 1.8F},
                {11.2F, 2.8F, 1.8F, 2.0F}};
        for (int i = 0; i < Math.min(crusts.length, guano * 3); i++) {
            float[] crust = crusts[i];
            BearPredatorData.heap(model, crust[0], 0.3F, crust[1], crust[0] + crust[2], 0.6F + guano * 0.25F + (i % 3) * 0.2F, crust[1] + crust[3], "#guano", "#guano");
        }
        for (int i = 0; i < eggs; i++) {
            float x = i == 0 ? 5.6F : 8.4F;
            float z = i == 0 ? 6.4F : 7.6F;
            model.element().from(x, 0.3F, z).to(x + 2.4F, 2.5F, z + 2.0F).allFaces((face, side) -> side.texture("#egg").uvs(0, 0, 8, 8)).end();
            model.element().from(x + 0.3F, 0.5F, z - 0.4F).to(x + 2.1F, 2.2F, z + 2.4F).allFaces((face, side) -> side.texture("#egg").uvs(4, 4, 12, 12)).end();
        }
        return model;
    }
}
