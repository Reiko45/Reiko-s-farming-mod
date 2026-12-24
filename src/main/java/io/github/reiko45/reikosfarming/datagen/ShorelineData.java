package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.heron.HeronDecoyBlock;
import io.github.reiko45.reikosfarming.heron.Herons;
import io.github.reiko45.reikosfarming.kingfisher.KingfisherPerchBlock;
import io.github.reiko45.reikosfarming.kingfisher.Kingfishers;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.penguin.PenguinNestBoxBlock;
import io.github.reiko45.reikosfarming.penguin.Penguins;
import io.github.reiko45.reikosfarming.seal.SealRaftBlock;
import io.github.reiko45.reikosfarming.seal.Seals;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags, loot and models for the animals of the water's edge: herons (the Heron Decoy), kingfishers (the Kingfisher Perch),
 * seals (the Seal Raft) and penguins (the Penguin Nest Box and Penguin Guano). Kept apart from the providers so they stay readable;
 * they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities}, {@link #biomes} and {@link #models}, and
 * {@link GiftLoot} writes what a seal brings up. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ShorelineData extends RecipeProvider {
    private ShorelineData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Heron Decoy: a carved plank body with a feather in it, on a stake.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Herons.DECOY_ITEM.get())
                .pattern(" TF")
                .pattern("PPF")
                .pattern(" T ")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('F', Tags.Items.FEATHERS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_feather", has(Tags.Items.FEATHERS))
                .save(output);
        // A Kingfisher Perch: an old post with a stick across it and moss on it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Kingfishers.PERCH_ITEM.get())
                .pattern("TTT")
                .pattern(" LM")
                .pattern(" L ")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('L', ItemTags.LOGS)
                .define('M', Items.MOSS_CARPET)
                .unlockedBy("has_moss", has(Items.MOSS_CARPET))
                .save(output);
        // A Seal Raft: slabs roped over two logs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Seals.RAFT_ITEM.get())
                .pattern("SSS")
                .pattern("R R")
                .pattern("L L")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('R', Tags.Items.STRINGS)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        // A Penguin Nest Box: a little plank house with a floor of pebbles.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Penguins.NEST_BOX_ITEM.get())
                .pattern("SSS")
                .pattern("P P")
                .pattern("PGP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('G', Tags.Items.GRAVELS)
                .unlockedBy("has_gravel", has(Tags.Items.GRAVELS))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Herons, seals and penguins eat (and breed on) raw fish.
        tag.apply(Shores.FISH).addTag(Tags.Items.FOODS_RAW_FISH).add(Items.COD, Items.SALMON, Items.TROPICAL_FISH,
                FishFarming.RAW_CARP.get(), FishFarming.RAW_TROUT.get(), WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.RAW_TILAPIA.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Where seals and penguins come ashore: sand, gravel, stone, snow and ice (and a grassy bank by a player's own water).
        tag.apply(Shores.GROUND).addTag(BlockTags.SAND).addTag(BlockTags.ICE).addTag(BlockTags.DIRT).addTag(BlockTags.BASE_STONE_OVERWORLD)
                .add(Blocks.GRAVEL, Blocks.SNOW_BLOCK, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
                        Blocks.CALCITE, Blocks.CLAY);
        // What a penguin toboggans over: snow and ice.
        tag.apply(Penguins.SLIDES).addTag(BlockTags.SNOW).addTag(BlockTags.ICE);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Herons.DECOY.get(), Kingfishers.PERCH.get(), Seals.RAFT.get(), Penguins.NEST_BOX.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What sends them off, into the water or the air: wolves, bears, foxes, dogs and alligators.
        tag.apply(Shores.THREATS).add(EntityType.WOLF, EntityType.POLAR_BEAR, EntityType.FOX, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Alligators.ENTITY.get());
        // The wild fish seals and penguins chase (never a Fish Feeder's, and never koi).
        tag.apply(Shores.PREY).add(EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, FishFarming.CARP.get(),
                FishFarming.TROUT.get(), WarmWaterFish.CATFISH.get(), WarmWaterFish.TILAPIA.get());
        // A heron spears those too, and mice on land.
        tag.apply(Herons.PREY).addTag(Shores.PREY).add(Mice.ENTITY.get());
    }

    static void biomes(Function<TagKey<Biome>, net.minecraft.data.tags.TagsProvider.TagAppender<Biome>> tag) {
        // Herons and kingfishers fish the rivers and swamps; herons the mangroves and shores as well.
        tag.apply(Herons.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag.apply(Kingfishers.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP);
        // Seals haul out on beaches, stony shores and the ice; emperors and gentoos live on the ice and the snowy shores,
        // African penguins on the beaches.
        tag.apply(Seals.SPAWNS_IN).add(Biomes.BEACH, Biomes.SNOWY_BEACH, Biomes.STONY_SHORE, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
        tag.apply(Penguins.SPAWNS_IN).add(Biomes.SNOWY_BEACH, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.ICE_SPIKES);
        tag.apply(Penguins.SPAWNS_AFRICAN_IN).add(Biomes.BEACH);
        // Where they come to a raft or a nest box: the sea, the shores, and the rivers near them.
        tag.apply(Shores.COASTS).addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH).addTag(BiomeTags.IS_RIVER)
                .add(Biomes.STONY_SHORE, Biomes.ICE_SPIKES, Biomes.SNOWY_PLAINS);
    }

    // --- Loot

    /** What a seal brings you up off the bottom: mostly weed and shellfish, now and then something finer. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Seals.GIFT, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.KELP).setWeight(20))
                    .add(LootItem.lootTableItem(Shellfish.MUSSEL.get()).setWeight(16))
                    .add(LootItem.lootTableItem(Shellfish.OYSTER.get()).setWeight(12))
                    .add(LootItem.lootTableItem(Items.SEA_PICKLE).setWeight(10))
                    .add(LootItem.lootTableItem(Shellfish.OYSTER_SHELL.get()).setWeight(10))
                    .add(LootItem.lootTableItem(Items.PRISMARINE_SHARD).setWeight(8))
                    .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(8))
                    .add(LootItem.lootTableItem(Items.PRISMARINE_CRYSTALS).setWeight(5))
                    .add(LootItem.lootTableItem(Shellfish.PEARL.get()).setWeight(3))
                    .add(LootItem.lootTableItem(Items.NAUTILUS_SHELL).setWeight(2))));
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
            decoy();
            perch();
            raft();
            nestBox();
            provider.itemModels().basicItem(Penguins.GUANO.get());
            for (var egg : List.of(Herons.SPAWN_EGG, Kingfishers.SPAWN_EGG, Seals.SPAWN_EGG, Penguins.SPAWN_EGG)) {
                provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
        }

        private BlockModelBuilder start(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /** A coordinate brought back into a texture's 0 to 16, for a box that sticks out of its block. */
        private static float wrap(float at, float size) {
            float from = ((at % 16) + 16) % 16;
            return from + size > 16 ? 0 : from;
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                String top) {
            float w = x2 - x1;
            float h = y2 - y1;
            float d = z2 - z1;
            float x = wrap(x1, w);
            float y = wrap(16 - y2, h);
            float z = wrap(z1, d);
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x, z, x + w, z + d);
                    case DOWN -> face.texture(texture).uvs(x, z, x + w, z + d);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x, y, x + w, y + h);
                    default -> face.texture(texture).uvs(z, y, z + d, y + h);
                }
            }).end();
        }

        /** The Heron Decoy, looking north: a painted wooden body on a stake, a straight neck, and a long bill. */
        private void decoy() {
            BlockModelBuilder model = start("heron_decoy")
                    .texture("particle", provider.modLoc("block/heron_decoy"))
                    .texture("paint", provider.modLoc("block/heron_decoy"))
                    .texture("pale", provider.modLoc("block/heron_decoy_neck"))
                    .texture("dark", provider.modLoc("block/heron_decoy_crest"))
                    .texture("bill", provider.modLoc("block/heron_decoy_bill"))
                    .texture("stake", provider.mcLoc("block/stripped_spruce_log"));
            box(model, 7, 0, 7, 9, 8, 9, "#stake", "#stake");
            box(model, 5, 8, 3, 11, 12, 12, "#paint", "#paint");
            box(model, 6, 9, 12, 10, 11, 15, "#dark", "#dark");
            box(model, 7, 11, 2, 9, 19, 4, "#pale", "#pale");
            box(model, 6.5F, 19, 1, 9.5F, 21.5F, 5, "#pale", "#dark");
            box(model, 7.5F, 20, 5, 8.5F, 21, 9, "#dark", "#dark");
            box(model, 7.5F, 19.5F, -4, 8.5F, 20.5F, 1, "#bill", "#bill");
            provider.getVariantBuilder(Herons.DECOY.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(yRotation(state.getValue(HeronDecoyBlock.FACING)))
                    .build(), HeronDecoyBlock.WATERLOGGED);
            provider.simpleBlockItem(Herons.DECOY.get(), model);
        }

        /** The Kingfisher Perch, facing north: a mossy post with a branch across it, and a twig at one end. */
        private void perch() {
            BlockModelBuilder model = start("kingfisher_perch")
                    .texture("particle", provider.modLoc("block/kingfisher_perch"))
                    .texture("bark", provider.modLoc("block/kingfisher_perch"))
                    .texture("moss", provider.modLoc("block/kingfisher_perch_top"));
            box(model, 6, 0, 6, 10, 16, 10, "#bark", "#moss");
            box(model, 0, KingfisherPerchBlock.BRANCH - 2, 7, 16, KingfisherPerchBlock.BRANCH, 9, "#bark", "#moss");
            box(model, 1, KingfisherPerchBlock.BRANCH, 7.5F, 2, KingfisherPerchBlock.BRANCH + 4, 8.5F, "#bark", "#bark");
            box(model, 2, KingfisherPerchBlock.BRANCH + 2, 7.5F, 4, KingfisherPerchBlock.BRANCH + 3, 8.5F, "#bark", "#bark");
            provider.getVariantBuilder(Kingfishers.PERCH.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(yRotation(state.getValue(KingfisherPerchBlock.FACING)))
                    .build(), KingfisherPerchBlock.WATERLOGGED);
            provider.simpleBlockItem(Kingfishers.PERCH.get(), model);
        }

        /** The Seal Raft, its planks running north and south: four planks, lashed down with rope over two logs awash in the water below. */
        private void raft() {
            BlockModelBuilder model = start("seal_raft")
                    .texture("particle", provider.modLoc("block/seal_raft"))
                    .texture("planks", provider.modLoc("block/seal_raft"))
                    .texture("log", provider.modLoc("block/seal_raft_float"));
            for (int plank = 0; plank < 4; plank++) {
                box(model, plank * 4 + 0.25F, SealRaftBlock.TOP - 2, 0, plank * 4 + 3.75F, SealRaftBlock.TOP, 16, "#planks", "#planks");
            }
            box(model, 0, -3, 2, 16, SealRaftBlock.TOP - 2, 6, "#log", "#log");
            box(model, 0, -3, 10, 16, SealRaftBlock.TOP - 2, 14, "#log", "#log");
            provider.getVariantBuilder(Seals.RAFT.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(state.getValue(SealRaftBlock.AXIS) == Direction.Axis.Z ? 0 : 90)
                    .build());
            provider.simpleBlockItem(Seals.RAFT.get(), model);
        }

        /** The Penguin Nest Box, facing north: plank walls round a way in, a stepped roof, a pebble floor, and what's been left on it. */
        private void nestBox() {
            ModelFile[] models = new ModelFile[3];
            for (int heap = 0; heap < 3; heap++) {
                BlockModelBuilder model = start("penguin_nest_box" + (heap == 0 ? "" : heap == 1 ? "_guano" : "_full"))
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("wall", provider.mcLoc("block/spruce_planks"))
                        .texture("roof", provider.modLoc("block/penguin_nest_box_roof"))
                        .texture("pebbles", provider.modLoc("block/penguin_nest_box_pebbles"))
                        .texture("guano", provider.modLoc("block/penguin_nest_box_guano"));
                box(model, 1, 0, 1, 15, 1, 15, "#wall", "#pebbles");
                box(model, 1, 1, 13, 15, 9, 15, "#wall", "#wall");
                box(model, 1, 1, 1, 3, 9, 13, "#wall", "#wall");
                box(model, 13, 1, 1, 15, 9, 13, "#wall", "#wall");
                box(model, 3, 1, 1, 4, 9, 3, "#wall", "#wall");
                box(model, 12, 1, 1, 13, 9, 3, "#wall", "#wall");
                box(model, 4, 7, 1, 12, 9, 3, "#wall", "#wall");
                box(model, 0, 9, 0, 16, 10.5F, 16, "#roof", "#roof");
                box(model, 2, 10.5F, 0.5F, 14, 12, 15.5F, "#roof", "#roof");
                box(model, 5, 12, 1, 11, 13.5F, 15, "#roof", "#roof");
                box(model, 3, 1, 3, 13, 2, 13, "#pebbles", "#pebbles");
                if (heap >= 1) {
                    box(model, 5, 2, 2, 9, 3, 6, "#guano", "#guano");
                }
                if (heap == 2) {
                    box(model, 8, 2, 4, 12, 3.5F, 9, "#guano", "#guano");
                    box(model, 6, 3, 3, 8, 4, 5, "#guano", "#guano");
                }
                models[heap] = model;
            }
            provider.getVariantBuilder(Penguins.NEST_BOX.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[(state.getValue(PenguinNestBoxBlock.GUANO) + 1) / 2])
                    .rotationY(yRotation(state.getValue(PenguinNestBoxBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Penguins.NEST_BOX.get(), models[0]);
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
