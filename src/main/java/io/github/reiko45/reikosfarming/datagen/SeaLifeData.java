package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shorebird.DockPilingBlock;
import io.github.reiko45.reikosfarming.shorebird.LawnFlamingoBlock;
import io.github.reiko45.reikosfarming.shorebird.PuffinBurrowBlock;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, spawns and models for the sea life ({@link SeaLife}: whales, sharks, manta rays and seahorses) and the birds of the
 * shore ({@link Shorebirds}: seagulls, pelicans, puffins and flamingos). Kept apart from the providers so they stay readable; they call
 * its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class SeaLifeData extends RecipeProvider {
    /** What leaves nothing behind (shorebirds drop what they're carrying). */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(SeaLife.HUMPBACK_WHALE, SeaLife.SPERM_WHALE, SeaLife.ORCA,
            SeaLife.MANTA_RAY, SeaLife.SEAHORSE, Shorebirds.SEAGULL, Shorebirds.PELICAN, Shorebirds.PUFFIN, Shorebirds.FLAMINGO);
    /** What leaves teeth. */
    static final List<Supplier<? extends EntityType<?>>> SHARKS = List.of(SeaLife.GREAT_WHITE_SHARK, SeaLife.HAMMERHEAD_SHARK, SeaLife.REEF_SHARK);

    private SeaLifeData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(EMPTY_HANDED.stream(), SHARKS.stream()).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Chum: raw fish chopped up with its bones.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SeaLife.CHUM.get(), 2)
                .requires(ItemTags.FISHES)
                .requires(Items.BONE_MEAL)
                .unlockedBy("has_fish", has(ItemTags.FISHES))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, SeaLife.SHARK_TOOTH_NECKLACE.get())
                .pattern(" S ")
                .pattern("S S")
                .pattern("TTT")
                .define('S', Tags.Items.STRINGS)
                .define('T', SeaLife.SHARK_TOOTH.get())
                .unlockedBy("has_shark_tooth", has(SeaLife.SHARK_TOOTH.get()))
                .save(output);
        // Perfume: flowers steeped, and ambergris to make their scent last.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SeaLife.PERFUME.get())
                .requires(SeaLife.AMBERGRIS.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(net.minecraft.world.item.crafting.Ingredient.of(Floristry.CUT_FLOWERS_TAG), 3)
                .unlockedBy("has_ambergris", has(SeaLife.AMBERGRIS.get()))
                .save(output);
        // A Seahorse Hotel: a cage of sticks and string with some weed to start it off.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SeaLife.HOTEL_ITEM.get())
                .pattern("TST")
                .pattern("SWS")
                .pattern("TST")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('W', Items.SEAGRASS)
                .unlockedBy("has_seagrass", has(Items.SEAGRASS))
                .save(output);
        // A Hawk Kite: paper wings with a feather in them, on a string and a stake.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shorebirds.KITE_ITEM.get())
                .pattern("PFP")
                .pattern(" S ")
                .pattern(" T ")
                .define('P', Items.PAPER)
                .define('F', Tags.Items.FEATHERS)
                .define('S', Tags.Items.STRINGS)
                .define('T', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output);
        // Dock Pilings: a log bound with string, stood on another.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shorebirds.PILING_ITEM.get(), 4)
                .pattern("S")
                .pattern("L")
                .pattern("L")
                .define('S', Tags.Items.STRINGS)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        // A Puffin Burrow: a grassy bank with a bed of dry grass in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shorebirds.BURROW_ITEM.get())
                .pattern("GGG")
                .pattern("DWD")
                .pattern("DDD")
                .define('G', Items.SHORT_GRASS)
                .define('D', Items.DIRT)
                .define('W', Items.WHEAT)
                .unlockedBy("has_grass", has(Items.SHORT_GRASS))
                .save(output);
        // A Lawn Flamingo: as pink as it gets, on two wires.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shorebirds.LAWN_FLAMINGO_ITEM.get())
                .pattern(" K")
                .pattern("PP")
                .pattern("II")
                .define('K', Tags.Items.DYES_PINK)
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_pink_dye", has(Tags.Items.DYES_PINK))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.PINK_DYE)
                .requires(Shorebirds.FLAMINGO_FEATHER.get())
                .unlockedBy("has_flamingo_feather", has(Shorebirds.FLAMINGO_FEATHER.get()))
                .save(output, ReikosFarming.id("pink_dye_from_flamingo_feather"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Gulls follow, and breed on, raw fish and bread.
        tag.apply(Shorebirds.GULL_FOOD).addTag(Tags.Items.FOODS_RAW_FISH).add(Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.BREAD,
                FishFarming.RAW_CARP.get(), FishFarming.RAW_TROUT.get(), WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.RAW_TILAPIA.get());
        // They know better than to touch these.
        tag.apply(Shorebirds.GULLS_LEAVE).add(Items.PUFFERFISH, Items.POISONOUS_POTATO, Items.SPIDER_EYE, Items.ROTTEN_FLESH, Items.CHORUS_FRUIT,
                Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_CARROT, Items.SUSPICIOUS_STEW);
        tag.apply(Tags.Items.FEATHERS).add(Shorebirds.FLAMINGO_FEATHER.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What a seahorse winds its tail round.
        tag.apply(SeaLife.HOLDS).addTag(BlockTags.CORALS).add(Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT,
                Blocks.SEA_PICKLE, SeaLife.HOTEL.get());
        // What whales make grow.
        tag.apply(SeaLife.FED_BY_WHALES).add(Blocks.SEAGRASS, Blocks.KELP);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(SeaLife.HOTEL.get(), Shorebirds.KITE.get(), Shorebirds.PILING.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Shorebirds.BURROW.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Whales do come up to breathe, but on their own time, never because they're drowning.
        SeaLife.SPECIES.forEach(species -> {
            tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(species.type().get());
            tag.apply(EntityTypeTags.AQUATIC).add(species.type().get());
        });
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Humpbacks roam all the deep oceans, and sperm whales all but the frozen ones: they need the depth.
        tag.apply(SeaLife.HUMPBACK.biomes()).addTag(BiomeTags.IS_DEEP_OCEAN);
        tag.apply(SeaLife.SPERM.biomes()).add(Biomes.DEEP_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        // Orcas like it cool, great whites cool to mild, and hammerheads, reef sharks and manta rays warm.
        tag.apply(SeaLife.ORCAS.biomes()).add(Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN);
        tag.apply(SeaLife.GREAT_WHITES.biomes()).add(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        tag.apply(SeaLife.HAMMERHEADS.biomes()).add(Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN);
        tag.apply(SeaLife.REEF_SHARKS.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN);
        tag.apply(SeaLife.MANTAS.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        // Seahorses live among weed and coral; a pair comes to a hotel in any sea that isn't icy, or at the mouth of a river.
        tag.apply(SeaLife.SEAHORSES.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.OCEAN);
        tag.apply(SeaLife.HOTEL_WATERS).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN, Biomes.DEEP_OCEAN,
                Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.BEACH, Biomes.STONY_SHORE, Biomes.RIVER, Biomes.MANGROVE_SWAMP);
        // Gulls are on every shore, pelicans on the warm ones and in the swamps, puffins on the cold ones, flamingos where it's hot.
        tag.apply(Shorebirds.GULLS_SPAWN_IN).add(Biomes.BEACH, Biomes.SNOWY_BEACH, Biomes.STONY_SHORE);
        tag.apply(Shorebirds.PELICANS_SPAWN_IN).add(Biomes.BEACH, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag.apply(Shorebirds.PUFFINS_SPAWN_IN).add(Biomes.STONY_SHORE, Biomes.SNOWY_BEACH);
        tag.apply(Shorebirds.FLAMINGOS_SPAWN_IN).add(Biomes.MANGROVE_SWAMP, Biomes.SAVANNA, Biomes.SPARSE_JUNGLE, Biomes.BEACH);
    }

    /** How often each of them turns up in the wild, and how many together. */
    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, SeaLife.HUMPBACK.biomes(), SeaLife.HUMPBACK_WHALE, 1, 1, 2);
        spawn(context, biomes, SeaLife.SPERM.biomes(), SeaLife.SPERM_WHALE, 1, 1, 2);
        spawn(context, biomes, SeaLife.ORCAS.biomes(), SeaLife.ORCA, 1, 2, 4);
        spawn(context, biomes, SeaLife.GREAT_WHITES.biomes(), SeaLife.GREAT_WHITE_SHARK, 1, 1, 1);
        spawn(context, biomes, SeaLife.HAMMERHEADS.biomes(), SeaLife.HAMMERHEAD_SHARK, 4, 1, 3);
        spawn(context, biomes, SeaLife.REEF_SHARKS.biomes(), SeaLife.REEF_SHARK, 6, 1, 3);
        spawn(context, biomes, SeaLife.MANTAS.biomes(), SeaLife.MANTA_RAY, 4, 1, 2);
        spawn(context, biomes, SeaLife.SEAHORSES.biomes(), SeaLife.SEAHORSE, 5, 1, 3);
        spawn(context, biomes, Shorebirds.GULLS_SPAWN_IN, Shorebirds.SEAGULL, 8, 2, 4);
        spawn(context, biomes, Shorebirds.PELICANS_SPAWN_IN, Shorebirds.PELICAN, 3, 1, 3);
        spawn(context, biomes, Shorebirds.PUFFINS_SPAWN_IN, Shorebirds.PUFFIN, 5, 2, 5);
        spawn(context, biomes, Shorebirds.FLAMINGOS_SPAWN_IN, Shorebirds.FLAMINGO, 3, 4, 7);
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            net.neoforged.neoforge.registries.DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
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
            hotel();
            piling();
            burrow();
            lawnFlamingo();
            kite();
            for (var item : List.of(SeaLife.KRILL, SeaLife.CHUM, SeaLife.SHARK_TOOTH, SeaLife.SHARK_TOOTH_NECKLACE, SeaLife.AMBERGRIS, SeaLife.PERFUME,
                    SeaLife.SEAHORSE_BUCKET, Shorebirds.FLAMINGO_FEATHER)) {
                provider.itemModels().basicItem(item.get());
            }
            Stream.concat(SeaLife.SPAWN_EGGS.stream(), Shorebirds.SPAWN_EGGS.stream()).forEach(egg ->
                    provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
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
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture, String top) {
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

        /** The Seahorse Hotel: a frame of driftwood hung with rope mesh, and eelgrass growing up through it. */
        private void hotel() {
            BlockModelBuilder model = start("seahorse_hotel").renderType("cutout")
                    .texture("particle", provider.modLoc("block/seahorse_hotel"))
                    .texture("wood", provider.modLoc("block/seahorse_hotel"))
                    .texture("mesh", provider.modLoc("block/seahorse_hotel_mesh"))
                    .texture("weed", provider.modLoc("block/seahorse_hotel_weed"));
            for (int x : new int[] {1, 13}) {
                for (int z : new int[] {1, 13}) {
                    box(model, x, 0, z, x + 2, 16, z + 2, "#wood", "#wood");
                }
                box(model, x + 0.25F, 14, 3, x + 1.75F, 15.5F, 13, "#wood", "#wood");
                box(model, x + 0.25F, 1, 3, x + 1.75F, 2.5F, 13, "#wood", "#wood");
                box(model, 3, 14, x + 0.25F, 13, 15.5F, x + 1.75F, "#wood", "#wood");
                box(model, 3, 1, x + 0.25F, 13, 2.5F, x + 1.75F, "#wood", "#wood");
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                boolean across = side.getAxis() == Direction.Axis.Z;
                float at = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 14 : 2;
                model.element().from(across ? 2 : at, 2, across ? at : 2).to(across ? 14 : at, 14, across ? at : 14)
                        .face(side).texture("#mesh").uvs(2, 2, 14, 14).end()
                        .face(side.getOpposite()).texture("#mesh").uvs(14, 2, 2, 14).end().end();
            }
            model.element().from(2, 14.6F, 2).to(14, 14.6F, 14).face(Direction.UP).texture("#mesh").uvs(2, 2, 14, 14).end()
                    .face(Direction.DOWN).texture("#mesh").uvs(2, 2, 14, 14).end().end();
            for (float angle : new float[] {45.0F, -45.0F}) {
                model.element().from(1.5F, 0, 8).to(14.5F, 13.5F, 8).rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                        .face(Direction.NORTH).texture("#weed").uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture("#weed").uvs(0, 0, 16, 16).end().end();
            }
            provider.simpleBlock(SeaLife.HOTEL.get(), model);
            provider.simpleBlockItem(SeaLife.HOTEL.get(), model);
        }

        /** The Dock Piling: a round-shouldered post, weedy bands on the ones below, and a turn of rope round the top one. */
        private void piling() {
            BlockModelBuilder post = pilingModel("dock_piling_post");
            box(post, 5, 0, 4, 11, 16, 12, "#wood", "#end");
            box(post, 4, 0, 5, 12, 16, 11, "#wood", "#end");
            box(post, 4.75F, 0, 3.75F, 11.25F, 5, 12.25F, "#weed", "#weed");
            box(post, 3.75F, 0, 4.75F, 12.25F, 5, 11.25F, "#weed", "#weed");
            BlockModelBuilder top = pilingModel("dock_piling");
            box(top, 5, 0, 4, 11, 16, 12, "#wood", "#end");
            box(top, 4, 0, 5, 12, 16, 11, "#wood", "#end");
            box(top, 4.6F, 10, 3.6F, 11.4F, 13, 12.4F, "#rope", "#rope");
            box(top, 3.6F, 10, 4.6F, 12.4F, 13, 11.4F, "#rope", "#rope");
            box(top, 11.5F, 6, 6, 13, 10, 7.5F, "#rope", "#rope");
            provider.getVariantBuilder(Shorebirds.PILING.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(DockPilingBlock.TOP) ? top : post).build(), DockPilingBlock.WATERLOGGED);
            provider.simpleBlockItem(Shorebirds.PILING.get(), top);
        }

        private BlockModelBuilder pilingModel(String name) {
            return start(name)
                    .texture("particle", provider.modLoc("block/dock_piling"))
                    .texture("wood", provider.modLoc("block/dock_piling"))
                    .texture("end", provider.modLoc("block/dock_piling_top"))
                    .texture("weed", provider.modLoc("block/dock_piling_band"))
                    .texture("rope", provider.modLoc("block/shore_rope"));
        }

        /** The Puffin Burrow, facing north: a turfed bank, the hole in it going back into the dark, and an egg in there or not. */
        private void burrow() {
            BlockModelBuilder[] models = new BlockModelBuilder[2];
            for (int egg = 0; egg < 2; egg++) {
                BlockModelBuilder model = start("puffin_burrow" + (egg == 1 ? "_egg" : ""))
                        .texture("particle", provider.modLoc("block/puffin_burrow_bank"))
                        .texture("bank", provider.modLoc("block/puffin_burrow_bank"))
                        .texture("turf", provider.modLoc("block/puffin_burrow_turf"))
                        .texture("hole", provider.modLoc("block/puffin_burrow_hole"))
                        .texture("nest", provider.modLoc("block/puffin_burrow_nest"))
                        .texture("egg", provider.modLoc("block/puffin_burrow_egg"));
                // Round the hole: a sill, two sides and an arched top.
                box(model, 0, 0, 0, 16, 1, 16, "#bank", "#nest");
                box(model, 0, 1, 0, 4, 14, 16, "#bank", "#turf");
                box(model, 12, 1, 0, 16, 14, 16, "#bank", "#turf");
                box(model, 4, 9, 0, 12, 14, 16, "#bank", "#turf");
                box(model, 4, 7.5F, 0, 5.5F, 9, 10, "#bank", "#bank");
                box(model, 10.5F, 7.5F, 0, 12, 9, 10, "#bank", "#bank");
                // The bank rises behind it.
                box(model, 1, 14, 2, 15, 15, 15, "#turf", "#turf");
                box(model, 3, 15, 4, 13, 16, 13, "#turf", "#turf");
                // The dark, lined where it can be seen.
                box(model, 4, 1, 10, 12, 9, 16, "#hole", "#hole");
                box(model, 4, 1, 3, 4.1F, 9, 10, "#hole", "#hole");
                box(model, 11.9F, 1, 3, 12, 9, 10, "#hole", "#hole");
                box(model, 4, 8.9F, 3, 12, 9, 10, "#hole", "#hole");
                box(model, 5, 1, 4, 11, 2, 10, "#nest", "#nest");
                if (egg == 1) {
                    box(model, 6.5F, 2, 4.5F, 9.5F, 5.5F, 7.5F, "#egg", "#egg");
                    box(model, 7, 5.5F, 5, 9, 6.25F, 7, "#egg", "#egg");
                }
                models[egg] = model;
            }
            provider.getVariantBuilder(Shorebirds.BURROW.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(PuffinBurrowBlock.EGG) ? 1 : 0])
                    .rotationY(yRotation(state.getValue(PuffinBurrowBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Shorebirds.BURROW.get(), models[0]);
        }

        /** The Lawn Flamingo, facing north: a plump plastic body, an S of a neck, a bent black-tipped bill, on two wires. */
        private void lawnFlamingo() {
            BlockModelBuilder model = start("lawn_flamingo")
                    .texture("particle", provider.modLoc("block/lawn_flamingo"))
                    .texture("pink", provider.modLoc("block/lawn_flamingo"))
                    .texture("wing", provider.modLoc("block/lawn_flamingo_wing"))
                    .texture("pale", provider.modLoc("block/lawn_flamingo_beak"))
                    .texture("tip", provider.modLoc("block/lawn_flamingo_bill"))
                    .texture("eye", provider.modLoc("block/lawn_flamingo_eye"))
                    .texture("wire", provider.modLoc("block/lawn_flamingo_wire"));
            box(model, 6, 0, 8, 6.75F, 9, 8.75F, "#wire", "#wire");
            box(model, 9.25F, 0, 8, 10, 9, 8.75F, "#wire", "#wire");
            box(model, 5.5F, 8, 4, 10.5F, 13, 13, "#pink", "#pink");
            box(model, 6.25F, 9.5F, 13, 9.75F, 13.5F, 15.5F, "#pink", "#wing");
            box(model, 5, 9, 6, 5.5F, 12.5F, 14, "#wing", "#wing");
            box(model, 10.5F, 9, 6, 11, 12.5F, 14, "#wing", "#wing");
            box(model, 7, 10, 2.5F, 9, 14, 4.5F, "#pink", "#pink");
            box(model, 7, 13, 3.5F, 9, 18, 5.5F, "#pink", "#pink");
            box(model, 7, 17, 2.5F, 9, 21, 4.5F, "#pink", "#pink");
            // Its head, with an eye on each side.
            model.element().from(6.5F, 20, 0.5F).to(9.5F, 23, 4.5F).allFaces((side, face) -> {
                if (side == Direction.EAST) {
                    face.texture("#eye").uvs(2, 1, 6, 6);
                } else if (side == Direction.WEST) {
                    face.texture("#eye").uvs(6, 1, 2, 6);
                } else {
                    face.texture("#pink").uvs(6, 0, 9, 3);
                }
            }).end();
            box(model, 7.25F, 20.25F, -1.5F, 8.75F, 21.75F, 0.5F, "#pale", "#pale");
            box(model, 7.25F, 18.5F, -2.25F, 8.75F, 20.75F, -0.75F, "#tip", "#tip");
            provider.getVariantBuilder(Shorebirds.LAWN_FLAMINGO.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(yRotation(state.getValue(LawnFlamingoBlock.FACING)))
                    .build(), LawnFlamingoBlock.WATERLOGGED);
            provider.simpleBlockItem(Shorebirds.LAWN_FLAMINGO.get(), model);
        }

        /** The Hawk Kite's stake, with the string's reel on it: the kite itself is drawn moving. In the pack it's a picture of one. */
        private void kite() {
            BlockModelBuilder model = start("hawk_kite")
                    .texture("particle", provider.modLoc("block/hawk_kite_stake"))
                    .texture("wood", provider.modLoc("block/hawk_kite_stake"))
                    .texture("rope", provider.modLoc("block/shore_rope"));
            box(model, 7, 0, 7, 9, 15, 9, "#wood", "#wood");
            box(model, 5.5F, 9, 6.25F, 10.5F, 10, 9.75F, "#wood", "#wood");
            box(model, 5.5F, 13, 6.25F, 10.5F, 14, 9.75F, "#wood", "#wood");
            box(model, 6.25F, 10, 6.25F, 9.75F, 13, 9.75F, "#rope", "#rope");
            provider.simpleBlock(Shorebirds.KITE.get(), model);
            provider.itemModels().basicItem(Shorebirds.KITE_ITEM.get());
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
