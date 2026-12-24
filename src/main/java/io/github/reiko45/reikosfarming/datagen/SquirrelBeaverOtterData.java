package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.beaver.BeaverLodgeBlock;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.otter.OtterHoltBlock;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.squirrel.SquirrelFeederBlock;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, loot and models for squirrels, beavers and river otters, the Squirrel Feeder, the Beaver Lodge and Dam, and the
 * Otter Holt. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities}, {@link #dataMaps} and {@link #models}, and {@link LeafLoot} and {@link CatchLoot} write the acorns in oak
 * leaves and an otter's dive. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class SquirrelBeaverOtterData extends RecipeProvider {
    /** HarvestCraft's tree nuts, each planting its own sapling: {@code pamhc2trees:<nut>item} and {@code <nut>_sapling}. */
    private static final List<String> HARVESTCRAFT_NUTS = List.of("acorn", "almond", "cashew", "chestnut", "hazelnut", "pecan",
            "pinenut", "pistachio", "walnut");

    private SquirrelBeaverOtterData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Squirrel Feeder: a slab lid over a plank box with an open front, and a nut in it to start them off.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Squirrels.FEEDER_ITEM.get())
                .pattern("SSS")
                .pattern("PNP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('N', Squirrels.FOOD)
                .unlockedBy("has_nut", has(Squirrels.FOOD))
                .save(output);
        // A Beaver Lodge: a heap of sticks and logs plastered with mud.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Beavers.LODGE_ITEM.get())
                .pattern("TMT")
                .pattern("MLM")
                .pattern("LML")
                .define('T', Items.STICK)
                .define('M', Items.MUD)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_mud", has(Items.MUD))
                .save(output);
        // Beaver Dam, to build one yourself: sticks woven through mud.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Beavers.DAM_ITEM.get(), 4)
                .pattern("TMT")
                .pattern("MTM")
                .pattern("TMT")
                .define('T', Items.STICK)
                .define('M', Items.MUD)
                .unlockedBy("has_mud", has(Items.MUD))
                .save(output);
        // An Otter Holt: earth and stones dug into a bank round a hole, with a fish in it to tempt one.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Otters.HOLT_ITEM.get())
                .pattern("CDC")
                .pattern("DFD")
                .pattern("CDC")
                .define('C', Items.COBBLESTONE)
                .define('D', ItemTags.DIRT)
                .define('F', Otters.FOOD)
                .unlockedBy("has_fish", has(Otters.FOOD))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The acorn is a nut, as HarvestCraft's is.
        tag.apply(Squirrels.ACORNS).add(Squirrels.ACORN.get());
        tag.apply(ModTags.Items.NUTS).addTag(Squirrels.ACORNS);
        // Squirrels eat, bury and breed on acorns and nuts (sunflower seeds and peanuts too, which never sprout).
        tag.apply(Squirrels.FOOD).add(Squirrels.ACORN.get()).addOptionalTag(ModTags.Items.NUTS.location());
        // Beavers eat bark and twigs, leaves and fruit: saplings, willow withies and cuttings, apples.
        tag.apply(Beavers.FOOD).addTag(ItemTags.SAPLINGS).add(Basketry.WILLOW_WITHY.get(), Basketry.WILLOW_CUTTING.get(), Items.APPLE);
        // What a Beaver Lodge takes for dam timber: sticks and logs (worth four), and willow withies.
        tag.apply(Beavers.TIMBER_ITEMS).add(Items.STICK, Basketry.WILLOW_WITHY.get()).addTag(ItemTags.LOGS);
        // Otters eat (and breed on) raw fish and crayfish.
        tag.apply(Otters.FOOD).addTag(Tags.Items.FOODS_RAW_FISH).add(Items.COD, Items.SALMON, FishTraps.RAW_CRAYFISH.get(),
                FishFarming.RAW_CARP.get(), FishFarming.RAW_TROUT.get(), WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.RAW_TILAPIA.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Where a squirrel buries a nut (and where it comes up): soil.
        tag.apply(Squirrels.CACHE_GROUND).addTag(BlockTags.DIRT);
        // Soil that floods to mud under a beaver pond, and where reeds grow on its banks.
        tag.apply(Beavers.FLOODABLE).add(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);
        // The trees beavers fell: every wood that burns (the nether stems don't grow by water anyway).
        tag.apply(Beavers.FELLABLE).addTag(BlockTags.LOGS_THAT_BURN);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Squirrels.FEEDER.get(), Beavers.LODGE.get(), Beavers.STUMP.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Beavers.DAM.get(), Otters.HOLT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What sends a squirrel up the nearest tree: dogs, cats, foxes, wolves and ferrets.
        tag.apply(Squirrels.THREATS).add(EntityType.WOLF, EntityType.CAT, EntityType.OCELOT, EntityType.FOX, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Ferrets.ENTITY.get());
        // What makes a beaver slap its tail and dive: wolves, bears, dogs and alligators.
        tag.apply(Beavers.THREATS).add(EntityType.WOLF, EntityType.POLAR_BEAR, FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(),
                HerdingDogs.CORGI.get(), Alligators.ENTITY.get());
        // And an otter: wolves, bears, dogs and alligators.
        tag.apply(Otters.THREATS).add(EntityType.WOLF, EntityType.POLAR_BEAR, FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(),
                HerdingDogs.CORGI.get(), Alligators.ENTITY.get());
        // The fish an otter hunts: cod, salmon and tropical fish, and wild carp, trout, catfish and tilapia (never koi, and never
        // a Fish Feeder's fish unless otterRaidFishPonds).
        tag.apply(Otters.PREY).add(EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, FishFarming.CARP.get(),
                FishFarming.TROUT.get(), WarmWaterFish.CATFISH.get(), WarmWaterFish.TILAPIA.get());
        // A squirrel goes in a Wicker Carrier, to bring one home to the feeder.
        tag.apply(MiniAnimals.CARRIABLE).add(Squirrels.ENTITY.get());
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables, DataMapProvider.Builder<Squirrels.Sprout, Item> sprouts) {
        compostables.add(Squirrels.ACORN, new Compostable(0.3F), false);
        // A buried acorn comes up an oak; HarvestCraft's nuts as their own trees.
        sprouts.add(Squirrels.ACORN, new Squirrels.Sprout(Blocks.OAK_SAPLING), false);
        for (String nut : HARVESTCRAFT_NUTS) {
            ResourceLocation sapling = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, nut + "_sapling");
            Block block = BuiltInRegistries.BLOCK.get(sapling);
            if (block != Blocks.AIR) {
                sprouts.add(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, nut + "item"), new Squirrels.Sprout(block),
                        false, new ModLoadedCondition(HarvestCraftCompat.TREES));
            }
        }
    }

    // --- Loot

    /** The acorns now and then in oak and dark oak leaves (added to their drops by a loot modifier). */
    record LeafLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Squirrels.ACORNS_FROM_LEAVES, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Squirrels.ACORN.get()))
                    .when(LootItemRandomChanceCondition.randomChance(0.04F))));
        }
    }

    /** What an otter brings up from the river bed: a fish, a crayfish or a mussel. */
    record CatchLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Otters.DIVE_CATCH, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.COD).setWeight(5))
                    .add(LootItem.lootTableItem(Items.SALMON).setWeight(4))
                    .add(LootItem.lootTableItem(FishTraps.RAW_CRAYFISH.get()).setWeight(3))
                    .add(LootItem.lootTableItem(Shellfish.MUSSEL.get()).setWeight(2))));
        }
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            feeder();
            lodge();
            dam();
            stump();
            holt();
            provider.itemModels().basicItem(Squirrels.ACORN.get());
            for (var egg : List.of(Squirrels.SPAWN_EGG, Beavers.SPAWN_EGG, Otters.SPAWN_EGG)) {
                provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Squirrel Feeder, facing north: a spruce box with an open front and a low lip, under an overhanging dark oak lid;
         * stocked, a handful of acorns and nuts in its tray.
         */
        private void feeder() {
            ModelFile[] models = new ModelFile[2];
            for (int stocked = 0; stocked < 2; stocked++) {
                BlockModelBuilder model = provider.models().getBuilder("squirrel_feeder" + (stocked == 1 ? "_stocked" : ""))
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("wood", provider.mcLoc("block/spruce_planks"))
                        .texture("lid", provider.mcLoc("block/dark_oak_planks"))
                        .texture("nuts", provider.modLoc("block/squirrel_feeder_nuts"));
                box(model, 2, 0, 2, 14, 1, 14, "#wood", "#wood");
                box(model, 2, 1, 12, 14, 9, 14, "#wood", "#wood");
                box(model, 2, 1, 2, 3, 9, 12, "#wood", "#wood");
                box(model, 13, 1, 2, 14, 9, 12, "#wood", "#wood");
                box(model, 3, 1, 2, 13, 3, 3, "#wood", "#wood");
                box(model, 1, 9, 1, 15, 11, 15, "#lid", "#lid");
                if (stocked == 1) {
                    box(model, 4, 1, 4, 6, 2, 6, "#nuts", "#nuts");
                    box(model, 7, 1, 5, 9, 2.5F, 7, "#nuts", "#nuts");
                    box(model, 10, 1, 4, 12, 2, 6, "#nuts", "#nuts");
                    box(model, 5, 1, 7, 7, 2, 9, "#nuts", "#nuts");
                    box(model, 9, 1, 8, 11, 2, 10, "#nuts", "#nuts");
                }
                models[stocked] = model;
            }
            provider.getVariantBuilder(Squirrels.FEEDER.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(SquirrelFeederBlock.STOCKED) ? 1 : 0])
                    .rotationY(yRotation(state.getValue(SquirrelFeederBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Squirrels.FEEDER.get(), models[1]);
        }

        /**
         * The Beaver Lodge: its lower half a whole block of sticks and mud (in the water), its upper half the dome above the
         * surface, crowned with fresh mud when beavers are asleep inside. Its item is a flat picture of the whole mound.
         */
        private void lodge() {
            ModelFile lower = provider.models().cubeBottomTop("beaver_lodge_lower", provider.modLoc("block/beaver_lodge_side"),
                    provider.modLoc("block/beaver_lodge_side"), provider.modLoc("block/beaver_lodge_side"));
            ModelFile[] upper = new ModelFile[2];
            for (int occupied = 0; occupied < 2; occupied++) {
                BlockModelBuilder model = provider.models().getBuilder("beaver_lodge_upper" + (occupied == 1 ? "_occupied" : ""))
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/beaver_lodge_side"))
                        .texture("side", provider.modLoc("block/beaver_lodge_side"))
                        .texture("top", provider.modLoc("block/beaver_lodge_top"))
                        .texture("crown", provider.modLoc(occupied == 1 ? "block/beaver_lodge_mud" : "block/beaver_lodge_top"));
                box(model, 1, 0, 1, 15, 8, 15, "#side", "#top");
                box(model, 3, 8, 3, 13, 13, 13, "#side", "#crown");
                upper[occupied] = model;
            }
            provider.getVariantBuilder(Beavers.LODGE.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(BeaverLodgeBlock.HALF) == DoubleBlockHalf.LOWER ? lower
                            : upper[state.getValue(BeaverLodgeBlock.OCCUPIED) ? 1 : 0])
                    .build(), BeaverLodgeBlock.WATERLOGGED);
            provider.itemModels().withExistingParent(Beavers.LODGE_ITEM.getId().getPath(), provider.mcLoc("item/generated"))
                    .texture("layer0", provider.modLoc("item/beaver_lodge"));
        }

        /** The Beaver Dam: sticks woven through mud, the same on every side. */
        private void dam() {
            ModelFile dam = provider.models().cubeAll("beaver_dam", provider.modLoc("block/beaver_dam"));
            provider.simpleBlock(Beavers.DAM.get(), dam);
            provider.simpleBlockItem(Beavers.DAM.get(), dam);
        }

        /** The Gnawed Stump: a ring of oak bark round pale wood chewed to a rough point. */
        private void stump() {
            BlockModelBuilder model = provider.models().getBuilder("gnawed_stump")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/oak_log"))
                    .texture("bark", provider.mcLoc("block/oak_log"))
                    .texture("rings", provider.modLoc("block/gnawed_stump_top"))
                    .texture("chewed", provider.modLoc("block/gnawed_stump_chewed"));
            box(model, 2, 0, 2, 14, 6, 14, "#bark", "#rings");
            box(model, 4, 6, 4, 12, 10, 12, "#chewed", "#chewed");
            box(model, 6, 10, 6, 10, 12, 10, "#chewed", "#chewed");
            provider.simpleBlock(Beavers.STUMP.get(), model);
            provider.simpleBlockItem(Beavers.STUMP.get(), model);
        }

        /** The Otter Holt: rooty earth and stones round a dark way in, fish showing in it when its larder's stocked. */
        private void holt() {
            ModelFile[] models = new ModelFile[2];
            for (int stocked = 0; stocked < 2; stocked++) {
                models[stocked] = provider.models().orientable("otter_holt" + (stocked == 1 ? "_stocked" : ""),
                        provider.modLoc("block/otter_holt_side"),
                        provider.modLoc("block/otter_holt_front" + (stocked == 1 ? "_stocked" : "")),
                        provider.modLoc("block/otter_holt_top"));
            }
            provider.getVariantBuilder(Otters.HOLT.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(OtterHoltBlock.STOCKED) ? 1 : 0])
                    .rotationY(yRotation(state.getValue(OtterHoltBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Otters.HOLT.get(), models[0]);
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
