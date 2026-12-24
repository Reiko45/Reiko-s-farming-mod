package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.cave.CaveAnimals;
import io.github.reiko45.reikosfarming.cave.GlowwormBlock;
import io.github.reiko45.reikosfarming.cave.SalamanderLogBlock;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import io.github.reiko45.reikosfarming.wetland.WetlandBirds;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, spawns and models for the wetland birds ({@link WetlandBirds}: cranes, storks, shoebills, cormorants and loons) and the
 * cave animals ({@link CaveAnimals}: salamanders, olms, blind cave fish and glowworms). Kept apart from the providers so they stay
 * readable; they call its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class WetlandCaveData extends RecipeProvider {
    /** What leaves nothing behind (the birds drop what they're carrying). */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(WetlandBirds.CRANE, WetlandBirds.STORK, WetlandBirds.SHOEBILL,
            WetlandBirds.CORMORANT, WetlandBirds.LOON, CaveAnimals.SALAMANDER, CaveAnimals.OLM);
    static final List<Supplier<? extends Block>> DROP_THEMSELVES = List.of(WetlandBirds.PAPER_CRANES, WetlandBirds.STORK_NEST,
            WetlandBirds.CORMORANT_PERCH, WetlandBirds.LOON_RAFT, CaveAnimals.SALAMANDER_LOG);
    /** How many spots in a chunk a ceiling of glowworms is tried over: most are solid rock, or have no water under them. */
    private static final int GLOWWORM_TRIES = 22;

    private static final ResourceKey<ConfiguredFeature<?, ?>> GLOWWORM_CEILING =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("glowworm_ceiling"));
    private static final ResourceKey<PlacedFeature> GLOWWORM_CEILING_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("glowworm_ceiling"));

    private WetlandCaveData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(EMPTY_HANDED.stream(), Stream.of(CaveAnimals.BLIND_CAVE_FISH)).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Paper Cranes: folded paper, red dye for luck, hung from bamboo.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WetlandBirds.PAPER_CRANES_ITEM.get())
                .pattern("BSB")
                .pattern("PRP")
                .pattern(" B ")
                .define('B', Items.BAMBOO)
                .define('S', Tags.Items.STRINGS)
                .define('P', Items.PAPER)
                .define('R', Tags.Items.DYES_RED)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output);
        // A Stork Nest: a great heap of sticks with a bed of wheat straw.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WetlandBirds.STORK_NEST_ITEM.get())
                .pattern("TWT")
                .pattern("TTT")
                .pattern("TTT")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('W', Items.WHEAT)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
        // A Cormorant Perch: a crossbar lashed to two posts.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WetlandBirds.CORMORANT_PERCH_ITEM.get(), 2)
                .pattern("LLL")
                .pattern("S S")
                .pattern("L L")
                .define('L', ItemTags.LOGS)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        // A Loon Raft: logs that float, with a heap of wet weed on them.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WetlandBirds.LOON_RAFT_ITEM.get())
                .pattern("GGG")
                .pattern("SLS")
                .pattern("LLL")
                .define('G', Ingredient.of(Items.SEAGRASS, Items.KELP, Items.SHORT_GRASS, Items.VINE))
                .define('S', Tags.Items.STRINGS)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        // A Salamander Log: hollowed out, left to rot, and mossed over.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CaveAnimals.SALAMANDER_LOG_ITEM.get())
                .pattern("MMM")
                .pattern("L L")
                .pattern("LRL")
                .define('M', Ingredient.of(Items.MOSS_BLOCK, Items.MOSS_CARPET, Items.VINE))
                .define('L', ItemTags.LOGS)
                .define('R', Items.ROTTEN_FLESH)
                .unlockedBy("has_moss", has(Items.MOSS_BLOCK))
                .save(output);
        cook(output, "cooked_cave_fish", CaveAnimals.RAW_CAVE_FISH.get(), CaveAnimals.COOKED_CAVE_FISH.get());
        // Glow Silk's beads make ink glow.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.GLOW_INK_SAC)
                .requires(CaveAnimals.GLOW_SILK.get())
                .requires(Items.INK_SAC)
                .unlockedBy("has_glow_silk", has(CaveAnimals.GLOW_SILK.get()))
                .save(output, ReikosFarming.id("glow_ink_sac_from_glow_silk"));
    }

    private static void cook(RecipeOutput output, String name, Item raw, Item cooked) {
        Ingredient ingredient = Ingredient.of(raw);
        var unlock = has(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Cranes glean the fields: grain, rice and corn.
        tag.apply(WetlandBirds.CRANE_FOOD).add(Items.WHEAT, Items.WHEAT_SEEDS, SakeBrewing.RICE.get()).addTag(CornDrying.CRIB_CORN)
                .addOptionalTag(common("crops/rice")).addOptionalTag(common("crops/corn")).addOptionalTag(common("grain"));
        // Storks take worms and fish; salamanders worms and spiders; olms worms, and what falls from the bats.
        tag.apply(WetlandBirds.STORK_FOOD).add(Soils.EARTHWORM.get()).addTag(Shores.FISH);
        tag.apply(CaveAnimals.SALAMANDER_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE);
        tag.apply(CaveAnimals.OLM_FOOD).add(Soils.EARTHWORM.get(), BatHouses.BAT_GUANO.get());
        // Cave fish are fish to everything that eats fish, and to HarvestCraft's recipes.
        Item raw = CaveAnimals.RAW_CAVE_FISH.get();
        Item cooked = CaveAnimals.COOKED_CAVE_FISH.get();
        tag.apply(ItemTags.FISHES).add(raw, cooked);
        tag.apply(ItemTags.CAT_FOOD).add(raw);
        tag.apply(ItemTags.OCELOT_FOOD).add(raw);
        tag.apply(Tags.Items.FOODS_RAW_FISH).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_FISH).add(cooked);
        tag.apply(common("rawfish")).add(raw);
        tag.apply(common("fishes")).add(raw);
        tag.apply(common("cookedfish")).add(cooked);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(raw, cooked);
        tag.apply(Tags.Items.STRINGS).add(CaveAnimals.GLOW_SILK.get());
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(WetlandBirds.PAPER_CRANES.get(), WetlandBirds.STORK_NEST.get(), WetlandBirds.CORMORANT_PERCH.get(),
                WetlandBirds.LOON_RAFT.get(), CaveAnimals.SALAMANDER_LOG.get());
        // Ground that keeps a salamander wet without any water near.
        tag.apply(CaveAnimals.DAMP_GROUND).add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.MOSS_BLOCK, Blocks.MYCELIUM, Blocks.PODZOL, Blocks.CLAY,
                MushroomFarm.MUSHROOM_BED.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> fish = CaveAnimals.BLIND_CAVE_FISH.get();
        tag.apply(FishPonds.POND_FISH).add(fish);
        tag.apply(EntityTypeTags.AQUATIC).add(fish, CaveAnimals.OLM.get());
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(CaveAnimals.OLM.get(), CaveAnimals.SALAMANDER.get());
        tag.apply(EntityTypeTags.AXOLOTL_HUNT_TARGETS).add(fish);
        tag.apply(Shores.PREY).add(fish);
        // Salamanders weigh nothing, and they're slippery.
        tag.apply(EntityTypeTags.FALL_DAMAGE_IMMUNE).add(CaveAnimals.SALAMANDER.get());
        // A stork on the ground hunts mice and vermin.
        tag.apply(WetlandBirds.STORK_PREY).add(Mice.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE);
        // The stork brings twins to anything that has one baby at a time. (Pigs have litters without its help.)
        tag.apply(WetlandBirds.STORK_BLESSES).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.GOAT, EntityType.HORSE, EntityType.DONKEY,
                EntityType.LLAMA, EntityType.CAMEL, WaterBuffaloes.ENTITY.get(), Yaks.ENTITY.get(), Reindeer.ENTITY.get(), Alpacas.ENTITY.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Cranes turn up on any wide wet ground, from the snow to the savanna; storks on farmland; the shoebill only in the swamps.
        tag.apply(WetlandBirds.CRANES_SPAWN_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.SAVANNA, Biomes.MEADOW, Biomes.PLAINS, Biomes.SNOWY_PLAINS, Biomes.TAIGA);
        tag.apply(WetlandBirds.STORKS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.SWAMP, Biomes.SAVANNA);
        tag.apply(WetlandBirds.SHOEBILLS_SPAWN_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        // Cormorants wherever there are fish, and loons on the lakes of the north woods.
        tag.apply(WetlandBirds.CORMORANTS_SPAWN_IN).add(Biomes.RIVER, Biomes.BEACH, Biomes.STONY_SHORE, Biomes.SWAMP);
        tag.apply(WetlandBirds.LOONS_SPAWN_IN).addTag(BiomeTags.IS_TAIGA).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.RIVER, Biomes.FROZEN_RIVER);
        // Everything that lives in the caves lives in all of them.
        for (TagKey<Biome> cave : List.of(CaveAnimals.SALAMANDERS_SPAWN_IN, CaveAnimals.OLMS_SPAWN_IN, CaveAnimals.CAVE_FISH_SPAWN_IN, CaveAnimals.GLOWWORMS_GROW_IN)) {
            tag.apply(cave).addTag(BiomeTags.IS_OVERWORLD);
        }
    }

    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(CaveAnimals.GLOW_SILK.get(), 6);
        worth.accept(CaveAnimals.GLOWWORMS_ITEM.get(), 12);
        worth.accept(WetlandBirds.PAPER_CRANES_ITEM.get(), 10);
    }

    // --- The wild: glowworm ceilings and spawns

    static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        context.register(GLOWWORM_CEILING, new ConfiguredFeature<>(CaveAnimals.GLOWWORM_CEILING.get(), FeatureConfiguration.NONE));
    }

    static void placed(BootstrapContext<PlacedFeature> context, HolderGetter<ConfiguredFeature<?, ?>> configured) {
        context.register(GLOWWORM_CEILING_PLACED, new PlacedFeature(configured.getOrThrow(GLOWWORM_CEILING), List.of(CountPlacement.of(GLOWWORM_TRIES),
                InSquarePlacement.spread(), HeightRangePlacement.uniform(VerticalAnchor.aboveBottom(12), VerticalAnchor.absolute(52)), BiomeFilter.biome())));
    }

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, HolderGetter<PlacedFeature> placed) {
        context.register(modifier("glowworm_ceilings"), new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(CaveAnimals.GLOWWORMS_GROW_IN),
                HolderSet.direct(placed.getOrThrow(GLOWWORM_CEILING_PLACED)), GenerationStep.Decoration.UNDERGROUND_DECORATION));
        spawn(context, biomes, WetlandBirds.CRANES_SPAWN_IN, WetlandBirds.CRANE, 5, 2, 4);
        spawn(context, biomes, WetlandBirds.STORKS_SPAWN_IN, WetlandBirds.STORK, 5, 1, 3);
        spawn(context, biomes, WetlandBirds.SHOEBILLS_SPAWN_IN, WetlandBirds.SHOEBILL, 3, 1, 1);
        spawn(context, biomes, WetlandBirds.CORMORANTS_SPAWN_IN, WetlandBirds.CORMORANT, 4, 1, 3);
        spawn(context, biomes, WetlandBirds.LOONS_SPAWN_IN, WetlandBirds.LOON, 4, 2, 2);
        spawn(context, biomes, CaveAnimals.SALAMANDERS_SPAWN_IN, CaveAnimals.SALAMANDER, 6, 1, 2);
        spawn(context, biomes, CaveAnimals.OLMS_SPAWN_IN, CaveAnimals.OLM, 3, 1, 2);
        spawn(context, biomes, CaveAnimals.CAVE_FISH_SPAWN_IN, CaveAnimals.BLIND_CAVE_FISH, 5, 3, 5);
    }

    private static ResourceKey<BiomeModifier> modifier(String name) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name));
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            net.neoforged.neoforge.registries.DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(modifier(type.getId().getPath() + "_spawns"),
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
            paperCranes();
            storkNest();
            cormorantPerch();
            loonRaft();
            salamanderLog();
            glowworms();
            for (var item : List.of(WetlandBirds.PAPER_CRANES_ITEM, CaveAnimals.GLOWWORMS_ITEM, CaveAnimals.GLOW_SILK, CaveAnimals.SALAMANDER_BUCKET,
                    CaveAnimals.OLM_BUCKET, CaveAnimals.CAVE_FISH_BUCKET, CaveAnimals.CAVE_FISH_FRY_BUCKET, CaveAnimals.RAW_CAVE_FISH, CaveAnimals.COOKED_CAVE_FISH)) {
                provider.itemModels().basicItem(item.get());
            }
            Stream.concat(WetlandBirds.SPAWN_EGGS.stream(), CaveAnimals.SPAWN_EGGS.stream()).forEach(egg ->
                    provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
        }

        private BlockModelBuilder start(String name, String... textures) {
            BlockModelBuilder model = provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
            for (int i = 0; i < textures.length; i += 2) {
                model.texture(textures[i], provider.modLoc("block/" + textures[i + 1]));
            }
            return model.texture("particle", provider.modLoc("block/" + textures[1]));
        }

        /** A coordinate brought back into a texture's 0 to 16, for a box that sticks out of its block. */
        private static float wrap(float at, float size) {
            float from = ((at % 16) + 16) % 16;
            return from + size > 16 ? 0 : from;
        }

        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            return box(model, x1, y1, z1, x2, y2, z2, texture, texture, texture);
        }

        /** A box with each face cut from its texture where it lies in the block: its sides, its top and bottom, and its two ends along z. */
        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String sides,
                String top, String ends) {
            float w = x2 - x1;
            float h = y2 - y1;
            float d = z2 - z1;
            float x = wrap(x1, w);
            float y = wrap(16 - y2, h);
            float z = wrap(z1, d);
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(top).uvs(x, z, x + w, z + d);
                    case NORTH, SOUTH -> face.texture(ends).uvs(x, y, x + w, y + h);
                    default -> face.texture(sides).uvs(z, y, z + d, y + h);
                }
            });
        }

        private static void turn(BlockModelBuilder.ElementBuilder element, float x, float y, float z, Direction.Axis axis, float angle) {
            element.rotation().origin(x, y, z).axis(axis).angle(angle).end();
        }

        /** Paper Cranes, facing north: a bamboo pole with a crosspiece, and seven folded cranes on threads, each in its own paper. */
        private void paperCranes() {
            BlockModelBuilder model = start("paper_cranes", "bamboo", "paper_cranes_bamboo", "red", "paper_crane_red", "white", "paper_crane_white",
                    "blue", "paper_crane_blue", "gold", "paper_crane_gold", "rope", "shore_rope");
            box(model, 7.1F, 0, 7.1F, 8.9F, 25, 8.9F, "#bamboo");
            model.element().from(-3, 22.2F, 7.35F).to(19, 23.5F, 8.65F).allFaces((side, face) -> {
                if (side.getAxis() == Direction.Axis.X) {
                    face.texture("#bamboo").uvs(4, 2, 5.3F, 3.3F);
                } else {
                    face.texture("#bamboo").uvs(3, 0, 4.3F, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
                }
            });
            box(model, 6.7F, 21.8F, 6.9F, 9.3F, 23.9F, 9.1F, "#rope");
            crane(model, -1.6F, 17.5F, 8, "#red");
            crane(model, 3.2F, 14.5F, 8, "#white");
            crane(model, 12.8F, 18.0F, 8, "#gold");
            crane(model, 17.4F, 14.0F, 8, "#blue");
            crane(model, -1.6F, 11.5F, 8, "#blue");
            crane(model, 3.2F, 8.0F, 8, "#gold");
            crane(model, 12.8F, 11.0F, 8, "#red");
            for (float[] thread : new float[][] {{-1.6F, 12.2F}, {3.2F, 8.7F}, {12.8F, 11.7F}, {17.4F, 14.7F}}) {
                box(model, thread[0] - 0.12F, thread[1], 7.88F, thread[0] + 0.12F, 22.3F, 8.12F, "#rope");
            }
            facing(WetlandBirds.PAPER_CRANES.get(), model);
        }

        /** One folded crane looking north with its back at {@code y}: a body on edge, a neck and a tail in points, wings up. */
        private static void crane(BlockModelBuilder model, float x, float y, float z, String paper) {
            turn(box(model, x - 0.7F, y - 0.7F, z - 1.3F, x + 0.7F, y + 0.7F, z + 1.3F, paper), x, y, z, Direction.Axis.Z, 45.0F);
            turn(box(model, x - 3.1F, y + 0.3F, z - 1.1F, x - 0.2F, y + 0.5F, z + 1.1F, paper), x, y + 0.4F, z, Direction.Axis.Z, -22.5F);
            turn(box(model, x + 0.2F, y + 0.3F, z - 1.1F, x + 3.1F, y + 0.5F, z + 1.1F, paper), x, y + 0.4F, z, Direction.Axis.Z, 22.5F);
            // The neck leans out to the front and the tail out to the back, both folded thin.
            turn(box(model, x - 0.25F, y, z - 1.4F, x + 0.25F, y + 2.9F, z - 0.8F, paper), x, y, z - 1.1F, Direction.Axis.X, -45.0F);
            turn(box(model, x - 0.22F, y, z + 0.8F, x + 0.22F, y + 3.2F, z + 1.4F, paper), x, y, z + 1.1F, Direction.Axis.X, 45.0F);
            turn(box(model, x - 0.2F, y + 1.75F, z - 4.4F, x + 0.2F, y + 2.25F, z - 3.0F, paper), x, y + 2.0F, z - 3.0F, Direction.Axis.X, -22.5F);
        }

        /** The Stork Nest: a deep drum of sticks, wider at the top, a rim with sticks poking out of it every way, and straw inside. */
        private void storkNest() {
            BlockModelBuilder model = start("stork_nest", "twigs", "stork_nest_twigs", "straw", "stork_nest_straw");
            box(model, 2, 0, 2, 14, 2, 14, "#twigs");
            box(model, 0.75F, 1.5F, 0.75F, 15.25F, 4.8F, 15.25F, "#twigs");
            box(model, 1.6F, 4.6F, 1.6F, 14.4F, 5.3F, 14.4F, "#straw");
            box(model, 0, 3.4F, 0, 16, 8.4F, 2.2F, "#twigs");
            box(model, 0, 3.4F, 13.8F, 16, 8.4F, 16, "#twigs");
            box(model, 0, 3.4F, 2.2F, 2.2F, 8.4F, 13.8F, "#twigs");
            box(model, 13.8F, 3.4F, 2.2F, 16, 8.4F, 13.8F, "#twigs");
            // Loose sticks laid round it, one way and the other.
            Random random = new Random(19);
            for (int i = 0; i < 26; i++) {
                float low = 1.6F + random.nextFloat() * 6.6F;
                float at = random.nextBoolean() ? -0.7F + random.nextFloat() * 1.2F : 15.0F + random.nextFloat() * 1.2F;
                float from = -2.4F + random.nextFloat() * 4.0F;
                float to = 14.0F + random.nextFloat() * 4.4F;
                float thick = 0.55F + random.nextFloat() * 0.35F;
                if (i % 2 == 0) {
                    box(model, from, low, at, to, low + thick, at + thick, "#twigs");
                } else {
                    box(model, at, low, from, at + thick, low + thick, to, "#twigs");
                }
            }
            // The ones that stick out.
            for (float[] stick : new float[][] {{-2, 6, 3, 9, 22.5F}, {7, 7.6F, -1, 18, -22.5F}, {-1, 7.9F, 12, 10, -22.5F}, {6, 5, 14.6F, 18.4F, 22.5F}, {3, 8.2F, 1, 13, 22.5F}, {4, 8.3F, 14.2F, 15, -22.5F}}) {
                turn(box(model, stick[0], stick[1], stick[2], stick[3], stick[1] + 0.7F, stick[2] + 0.7F, "#twigs"), 8, stick[1], stick[2], Direction.Axis.Y, stick[4]);
            }
            for (float[] stick : new float[][] {{1, 5, -2, 9, 22.5F}, {14.2F, 7.4F, 5, 18, 22.5F}, {0.4F, 8.1F, 4, 17, -22.5F}}) {
                turn(box(model, stick[0], stick[1], stick[2], stick[0] + 0.7F, stick[1] + 0.7F, stick[3], "#twigs"), stick[0], stick[1], 8, Direction.Axis.Y, stick[4]);
            }
            facing(WetlandBirds.STORK_NEST.get(), model);
            provider.simpleBlockItem(WetlandBirds.STORK_NEST.get(), model);
        }

        /** The Cormorant Perch, its crossbar from east to west: two driftwood posts, weedy at the foot, lashed to a bar they've whitewashed. */
        private void cormorantPerch() {
            BlockModelBuilder model = start("cormorant_perch", "wood", "cormorant_perch_wood", "top", "cormorant_perch_top", "foot", "cormorant_perch_foot", "rope", "shore_rope");
            for (float x : new float[] {1.2F, 12.2F}) {
                box(model, x, 0, 6.7F, x + 2.6F, 13.4F, 9.3F, "#wood");
                box(model, x - 0.2F, 0, 6.5F, x + 2.8F, 5.5F, 9.5F, "#foot");
                box(model, x - 0.3F, 11.4F, 6.3F, x + 2.9F, 12.8F, 9.7F, "#rope");
            }
            box(model, 0, 13, 6.4F, 16, 15.9F, 9.6F, "#top", "#top", "#top");
            box(model, 0.9F, 12.8F, 6.2F, 2.3F, 16, 9.8F, "#rope");
            box(model, 13.7F, 12.8F, 6.2F, 15.1F, 16, 9.8F, "#rope");
            turn(box(model, 3.2F, 7.4F, 7.4F, 12.8F, 8.6F, 8.6F, "#wood"), 8, 8, 8, Direction.Axis.Z, 22.5F);
            facing(WetlandBirds.CORMORANT_PERCH.get(), model);
            provider.simpleBlockItem(WetlandBirds.CORMORANT_PERCH.get(), model);
        }

        /** The Loon Raft: four cedar logs roped together, and a heap of wet weed with a hollow in it and two speckled olive eggs. */
        private void loonRaft() {
            BlockModelBuilder model = start("loon_raft", "log", "loon_raft_log", "end", "loon_raft_end", "weed", "loon_raft_weed", "egg", "loon_raft_egg", "rope", "shore_rope");
            for (int i = 0; i < 4; i++) {
                float from = i % 2 == 0 ? 0 : 0.6F;
                box(model, i * 4 + 0.1F, -0.6F, from, i * 4 + 3.9F, 2.6F, 16 - (i % 2 == 0 ? 0.5F : 0), "#log", "#log", "#end");
                box(model, i * 4 + 0.7F, 2.4F, from + 0.05F, i * 4 + 3.3F, 2.9F, 15.45F, "#log", "#log", "#end");
            }
            for (float z : new float[] {2.0F, 13.0F}) {
                box(model, -0.1F, -0.7F, z, 16.1F, 3.05F, z + 1.0F, "#rope");
            }
            box(model, 3, 2.7F, 3.2F, 13, 3.6F, 12.8F, "#weed");
            box(model, 2.4F, 2.7F, 2.8F, 13.6F, 4.7F, 5, "#weed");
            box(model, 2.4F, 2.7F, 11, 13.6F, 4.7F, 13.2F, "#weed");
            box(model, 2.2F, 2.7F, 4.6F, 4.6F, 4.5F, 11.4F, "#weed");
            box(model, 11.4F, 2.7F, 4.6F, 13.8F, 4.5F, 11.4F, "#weed");
            turn(box(model, 6.0F, 3.4F, 7.2F, 7.6F, 4.6F, 9.4F, "#egg"), 7, 4, 8, Direction.Axis.Y, 22.5F);
            turn(box(model, 8.4F, 3.4F, 6.8F, 10.0F, 4.6F, 9.0F, "#egg"), 9, 4, 8, Direction.Axis.Y, -22.5F);
            facing(WetlandBirds.LOON_RAFT.get(), model);
            provider.simpleBlockItem(WetlandBirds.LOON_RAFT.get(), model);
        }

        /** The Salamander Log, its hollow from north to south: a rotten shell, round inside and out, under thick moss, with shelf fungus and ferns. */
        private void salamanderLog() {
            BlockModelBuilder model = start("salamander_log", "bark", "salamander_log_bark", "inside", "salamander_log_inside", "end", "salamander_log_end",
                    "moss", "salamander_log_moss", "fungus", "salamander_log_fungus", "fern", "salamander_log_fern").renderType("cutout");
            // The shell, a ring of eight staves: bark outside, soft red wood inside.
            box(model, 3, 0, 0, 13, 1.2F, 16, "#bark", "#inside", "#end");
            box(model, 0.6F, 3, 0, 2.6F, 9.6F, 16, "#bark", "#bark", "#end");
            box(model, 13.4F, 3, 0, 15.4F, 9.6F, 16, "#bark", "#bark", "#end");
            box(model, 3.4F, 11, 0, 12.6F, 12.8F, 16, "#inside", "#bark", "#end");
            box(model, 1.3F, 0.5F, 0.05F, 3.6F, 3.3F, 15.95F, "#bark", "#bark", "#end");
            box(model, 12.4F, 0.5F, 0.05F, 14.7F, 3.3F, 15.95F, "#bark", "#bark", "#end");
            box(model, 1.4F, 9.2F, 0.05F, 4.1F, 12.0F, 15.95F, "#bark", "#bark", "#end");
            box(model, 11.9F, 9.2F, 0.05F, 14.6F, 12.0F, 15.95F, "#bark", "#bark", "#end");
            // Moss over the top, hanging down its sides.
            box(model, 2.6F, 12.6F, 0.7F, 13.4F, 13.6F, 15.3F, "#moss");
            box(model, 1.0F, 10.6F, 1.6F, 3.4F, 12.9F, 14.2F, "#moss");
            box(model, 12.6F, 9.4F, 2.4F, 15.0F, 12.9F, 15.1F, "#moss");
            box(model, 0.2F, 6.6F, 3.0F, 1.6F, 10.9F, 8.5F, "#moss");
            box(model, 14.4F, 5.8F, 8.5F, 15.8F, 10.4F, 13.0F, "#moss");
            // Shelves of fungus up one side, and a fern or two.
            for (float[] shelf : new float[][] {{15.3F, 5.2F, 2.6F, 17.4F, 6.6F}, {15.3F, 7.4F, 4.2F, 16.9F, 7.4F}, {15.3F, 3.2F, 4.6F, 17.0F, 7.8F}}) {
                box(model, shelf[0], shelf[1], shelf[2], shelf[3], shelf[1] + 1.0F, shelf[4], "#fungus");
            }
            box(model, -0.9F, 4.4F, 10.0F, 0.7F, 5.4F, 13.2F, "#fungus");
            for (float angle : new float[] {45.0F, -45.0F}) {
                model.element().from(-1.0F, 13.3F, 10.5F).to(9.0F, 21.3F, 10.5F).rotation().origin(4.0F, 13.3F, 10.5F).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                        .face(Direction.NORTH).texture("#fern").uvs(0, 0, 16, 16).end().face(Direction.SOUTH).texture("#fern").uvs(0, 0, 16, 16).end().end();
                model.element().from(7.5F, 13.3F, 4.5F).to(14.5F, 19.0F, 4.5F).rotation().origin(11.0F, 13.3F, 4.5F).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                        .face(Direction.NORTH).texture("#fern").uvs(0, 0, 16, 16).end().face(Direction.SOUTH).texture("#fern").uvs(0, 0, 16, 16).end().end();
            }
            provider.getVariantBuilder(CaveAnimals.SALAMANDER_LOG.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(model)
                    .rotationY(state.getValue(SalamanderLogBlock.AXIS) == Direction.Axis.X ? 90 : 0).build());
            provider.simpleBlockItem(CaveAnimals.SALAMANDER_LOG.get(), model);
        }

        /** Glowworms: a scatter of small worms in silk on the ceiling, each with two or three beaded threads under it, longer as they grow. */
        private void glowworms() {
            BlockModelBuilder[][] models = new BlockModelBuilder[2][GlowwormBlock.LONGEST];
            for (int lit = 0; lit < 2; lit++) {
                String look = lit == 1 ? "lit" : "dark";
                for (int length = 1; length <= GlowwormBlock.LONGEST; length++) {
                    BlockModelBuilder model = start("glowworms_" + look + "_" + length, "threads", "glowworms_threads_" + look, "worm", "glowworms_worm_" + look).renderType("cutout");
                    curtain(model, lit == 1, length);
                    models[lit][length - 1] = model;
                }
            }
            provider.getVariantBuilder(CaveAnimals.GLOWWORMS.get()).forAllStates(state -> {
                BlockModelBuilder model = models[state.getValue(GlowwormBlock.LIT) ? 1 : 0][state.getValue(GlowwormBlock.THREADS) - 1];
                List<ConfiguredModel> turned = new ArrayList<>();
                for (int turn = 0; turn < 360; turn += 90) {
                    turned.add(new ConfiguredModel(model, 0, turn, false));
                }
                return turned.toArray(ConfiguredModel[]::new);
            });
        }

        private static void curtain(BlockModelBuilder model, boolean lit, int length) {
            Random random = new Random(41);
            for (int worm = 0; worm < 9; worm++) {
                float x = 1.6F + (worm % 3) * 4.9F + random.nextFloat() * 2.0F;
                float z = 1.6F + (worm / 3) * 4.9F + random.nextFloat() * 2.0F;
                boolean along = random.nextBoolean();
                float w = along ? 2.6F : 0.8F;
                float d = along ? 0.8F : 2.6F;
                glowing(model.element().from(x - w / 2, 15.0F, z - d / 2).to(x + w / 2, 15.9F, z + d / 2).allFaces((side, face) ->
                        face.texture("#worm").uvs(side.getAxis() == Direction.Axis.Y ? 4 : 11, 2, side.getAxis() == Direction.Axis.Y ? 14 : 15, 6)), lit);
                for (int thread = 0; thread < 2 + worm % 2; thread++) {
                    float off = -1.0F + thread;
                    float tx = along ? x + off : x;
                    float tz = along ? z : z + off;
                    float reach = Math.min(14.0F, 1.6F + length * (1.7F + random.nextFloat() * 2.6F));
                    int column = random.nextInt(4) * 4 + 1;
                    float down = 15.0F - reach;
                    for (float angle : new float[] {45.0F, -45.0F}) {
                        var plane = model.element().from(tx - 0.5F, down, tz).to(tx + 0.5F, 15.0F, tz).rotation().origin(tx, 15.0F, tz).axis(Direction.Axis.Y).angle(angle).end();
                        plane.face(Direction.NORTH).texture("#threads").uvs(column, 0, column + 2, reach).end().face(Direction.SOUTH).texture("#threads").uvs(column, 0, column + 2, reach).end();
                        glowing(plane, lit);
                    }
                    // The biggest drop hangs at the bottom.
                    glowing(model.element().from(tx - 0.4F, down - 0.6F, tz - 0.4F).to(tx + 0.4F, down + 0.3F, tz + 0.4F)
                            .allFaces((side, face) -> face.texture("#worm").uvs(12, 8, 15, 11)), lit);
                }
            }
        }

        /** Lit ones shine whatever the light round them. */
        private static void glowing(BlockModelBuilder.ElementBuilder element, boolean lit) {
            element.shade(false);
            if (lit) {
                element.faces((side, face) -> face.emissivity(15, 15).ao(false));
            }
        }

        private void facing(Block block, BlockModelBuilder model) {
            provider.getVariantBuilder(block).forAllStatesExcept(state -> ConfiguredModel.builder().modelFile(model)
                    .rotationY(((int) state.getValue(BirdHomeBlock.FACING).toYRot() + 180) % 360).build(), BirdHomeBlock.WATERLOGGED);
        }
    }
}
