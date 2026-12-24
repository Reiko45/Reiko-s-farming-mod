package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.client.WoodPetClient;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.smallpet.AviaryFeederBlock;
import io.github.reiko45.reikosfarming.smallpet.BirdcageBlock;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlock;
import io.github.reiko45.reikosfarming.smallpet.HamsterEntity;
import io.github.reiko45.reikosfarming.smallpet.SmallPets;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.woodland.CuckooClockBlock;
import io.github.reiko45.reikosfarming.woodland.SleepBoxBlock;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, loot, spawns and models for the woodland animals ({@link Woodlands}: roe deer, dormice, pine martens, cuckoos and
 * nightingales) and the small pets ({@link SmallPets}: hamsters, budgies and canaries, their cages and the aviary). Kept apart from the
 * providers so they stay readable; they call its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class WoodPetData extends RecipeProvider {
    /** What leaves nothing behind but what it's carrying. */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(Woodlands.DORMOUSE, Woodlands.PINE_MARTEN, Woodlands.CUCKOO, Woodlands.NIGHTINGALE,
            SmallPets.HAMSTER, SmallPets.BUDGIE, SmallPets.CANARY);
    static final List<Supplier<? extends Block>> DROP_THEMSELVES = List.of(Woodlands.DORMOUSE_BOX, Woodlands.MARTEN_DEN_BOX, Woodlands.CUCKOO_CLOCK, SmallPets.HAMSTER_CAGE,
            SmallPets.AVIARY_MESH, SmallPets.AVIARY_FEEDER);

    private WoodPetData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(Stream.of(Woodlands.ROE_DEER.get()), EMPTY_HANDED.stream().map(Supplier::get));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Deer Call: a point of a roebuck's antler to hold it by, a reed to blow through and a string to hang it on.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, Woodlands.DEER_CALL.get())
                .requires(Woodlands.ROE_ANTLER.get())
                .requires(Items.SUGAR_CANE)
                .requires(Tags.Items.STRINGS)
                .unlockedBy("has_roe_antler", has(Woodlands.ROE_ANTLER.get()))
                .save(output);
        // A Dormouse Box has leaves in it to make a nest of; a Marten Den Box is roomier, on logs, and lined with wool.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Woodlands.DORMOUSE_BOX_ITEM.get())
                .pattern("SSS")
                .pattern("PLP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('L', ItemTags.LEAVES)
                .unlockedBy("has_leaves", has(ItemTags.LEAVES))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Woodlands.MARTEN_DEN_BOX_ITEM.get())
                .pattern("SSS")
                .pattern("PWP")
                .pattern("LLL")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('W', ItemTags.WOOL)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Woodlands.CUCKOO_CLOCK_ITEM.get())
                .pattern("PFP")
                .pattern("PCP")
                .pattern("NLN")
                .define('P', ItemTags.PLANKS)
                .define('F', Woodlands.CUCKOO_FEATHER.get())
                .define('C', Items.CLOCK)
                .define('N', Items.CHAIN)
                .define('L', ItemTags.LEAVES)
                .unlockedBy("has_cuckoo_feather", has(Woodlands.CUCKOO_FEATHER.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SmallPets.HAMSTER_CAGE_ITEM.get())
                .pattern("BBB")
                .pattern("BIB")
                .pattern("PPP")
                .define('B', Items.IRON_BARS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_iron_bars", has(Items.IRON_BARS))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SmallPets.BIRDCAGE_ITEM.get())
                .pattern(" G ")
                .pattern("BSB")
                .pattern("GPG")
                .define('G', Tags.Items.NUGGETS_GOLD)
                .define('B', Items.IRON_BARS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('P', Items.PAPER)
                .unlockedBy("has_iron_bars", has(Items.IRON_BARS))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, SmallPets.AVIARY_MESH_ITEM.get(), 8)
                .pattern("SNS")
                .pattern("NSN")
                .pattern("SNS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_iron_nugget", has(Tags.Items.NUGGETS_IRON))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, SmallPets.AVIARY_DOOR_ITEM.get(), 3)
                .pattern("MM")
                .pattern("MM")
                .pattern("MM")
                .define('M', SmallPets.AVIARY_MESH_ITEM.get())
                .unlockedBy("has_aviary_mesh", has(SmallPets.AVIARY_MESH_ITEM.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SmallPets.AVIARY_FEEDER_ITEM.get())
                .pattern("SBS")
                .pattern("PPP")
                .pattern(" F ")
                .define('S', SmallPets.BIRDSEED)
                .define('B', Items.BOWL)
                .define('P', ItemTags.PLANKS)
                .define('F', ItemTags.WOODEN_FENCES)
                .unlockedBy("has_aviary_mesh", has(SmallPets.AVIARY_MESH_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(Woodlands.ROE_DEER_FOOD).add(Items.APPLE, Items.SWEET_BERRIES, Items.ROSE_BUSH, Items.POPPY, Items.DANDELION).addOptionalTag(Squirrels.ACORNS);
        tag.apply(Woodlands.DORMOUSE_FOOD).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES, Squirrels.ACORN.get()).addOptionalTag(common("nuts"));
        tag.apply(Woodlands.PINE_MARTEN_FOOD).add(Canning.BERRY_JAM.get(), Canning.FRUIT_JAM.get(), Items.SWEET_BERRIES, Items.HONEY_BOTTLE, Items.EGG, Items.CHICKEN, Items.RABBIT);
        tag.apply(Woodlands.CUCKOO_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE);
        tag.apply(Woodlands.NIGHTINGALE_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE, Items.SWEET_BERRIES);
        // Whatever turns over in your pocket.
        tag.apply(Woodlands.LUCKY_COINS).add(Items.EMERALD, Items.GOLD_INGOT, Items.GOLD_NUGGET).addOptionalTag(common("coins"));
        tag.apply(SmallPets.BIRDSEED).addTag(Tags.Items.SEEDS);
        tag.apply(SmallPets.HAMSTER_GATHERS).addTag(Tags.Items.SEEDS).add(Squirrels.ACORN.get()).addOptionalTag(common("nuts"));
        tag.apply(SmallPets.HAMSTER_FOOD).addTag(SmallPets.HAMSTER_GATHERS).add(Items.CARROT, Items.APPLE);
        tag.apply(SmallPets.CANARY_COLOR_FOOD).add(Items.CARROT, Items.GOLDEN_CARROT).addOptionalTag(ItemTags.create(ReikosFarming.id("hot_peppers")))
                .addOptionalTag(common("crops/bellpepper"));
        tag.apply(Peafowl.PLUMES).add(Woodlands.CUCKOO_FEATHER.get());
        tag.apply(Tags.Items.FEATHERS).add(Woodlands.CUCKOO_FEATHER.get());
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Woodlands.DORMOUSE_BOX.get(), Woodlands.MARTEN_DEN_BOX.get(), Woodlands.CUCKOO_CLOCK.get(), SmallPets.AVIARY_MESH.get(),
                SmallPets.AVIARY_DOOR.get(), SmallPets.AVIARY_FEEDER.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(SmallPets.HAMSTER_CAGE.get(), SmallPets.BIRDCAGE.get());
        tag.apply(BlockTags.WOODEN_DOORS).add(SmallPets.AVIARY_DOOR.get());
        tag.apply(Woodlands.RING_PLANTS).add(Blocks.DANDELION, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.AZURE_BLUET, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);
        tag.apply(SmallPets.AVIARY_WALLS).add(SmallPets.AVIARY_MESH.get(), Blocks.IRON_BARS).addTag(Tags.Blocks.GLASS_BLOCKS).addTag(Tags.Blocks.GLASS_PANES);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Whatever has antlers comes to have a look.
        tag.apply(Woodlands.COMES_TO_DEER_CALL).add(Woodlands.ROE_DEER.get()).addOptional(ReikosFarming.id("fallow_deer")).addOptional(ReikosFarming.id("mule_deer"))
                .addOptional(ReikosFarming.id("elk")).addOptional(ReikosFarming.id("moose")).addOptional(ReikosFarming.id("reindeer"));
        tag.apply(Woodlands.PINE_MARTEN_PREY).add(Mice.ENTITY.get()).addOptional(ReikosFarming.id("squirrel"));
        tag.apply(Woodlands.FOSTERS_CUCKOOS).add(EntityType.CHICKEN).addOptional(ReikosFarming.id("duck")).addOptional(ReikosFarming.id("goose"))
                .addOptional(ReikosFarming.id("turkey")).addOptional(ReikosFarming.id("quail")).addOptional(ReikosFarming.id("guinea_fowl"))
                .addOptional(ReikosFarming.id("peafowl")).addOptional(ReikosFarming.id("pigeon"));
        TagKey<EntityType<?>> birds = SmallPets.AVIARY_BIRDS;
        tag.apply(birds).add(SmallPets.BUDGIE.get(), SmallPets.CANARY.get(), Woodlands.NIGHTINGALE.get(), Woodlands.CUCKOO.get(), EntityType.PARROT);
        for (String bird : List.of("quail", "pigeon", "partridge", "pheasant", "peafowl", "guinea_fowl", "cockatoo", "kookaburra", "hornbill", "lyrebird", "bird_of_paradise", "toucan",
                "macaw", "hummingbird")) {
            tag.apply(birds).addOptional(ReikosFarming.id(bird));
        }
        tag.apply(SmallPets.NESTS_IN_AVIARIES).add(SmallPets.BUDGIE.get(), SmallPets.CANARY.get(), Woodlands.NIGHTINGALE.get());
        // Nightingales sing for emperors, but not from a cage; nor does a cuckoo sit in one for long.
        tag.apply(SmallPets.PINES_IN_A_CAGE).add(Woodlands.NIGHTINGALE.get(), Woodlands.CUCKOO.get());
        tag.apply(entity("squirrel_threats")).add(Woodlands.PINE_MARTEN.get());
        tag.apply(entity("leaps_fences")).add(Woodlands.ROE_DEER.get());
        tag.apply(entity("predator_prey")).add(Woodlands.DORMOUSE.get(), SmallPets.HAMSTER.get());
        tag.apply(entity("big_cat_prey")).add(Woodlands.ROE_DEER.get());
    }

    private static TagKey<EntityType<?>> entity(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        tag.apply(Woodlands.ROE_DEER_SPAWN_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.FLOWER_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.MEADOW);
        tag.apply(Woodlands.DORMICE_SPAWN_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST);
        tag.apply(Woodlands.PINE_MARTENS_SPAWN_IN).addTag(BiomeTags.IS_TAIGA).add(Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        tag.apply(Woodlands.CUCKOOS_SPAWN_IN).add(Biomes.FOREST, Biomes.MEADOW, Biomes.PLAINS, Biomes.BIRCH_FOREST);
        tag.apply(Woodlands.NIGHTINGALES_SPAWN_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.DARK_FOREST);
        tag.apply(SmallPets.HAMSTERS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        tag.apply(SmallPets.BUDGIES_SPAWN_IN).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS).add(Biomes.DESERT);
        tag.apply(SmallPets.CANARIES_SPAWN_IN).add(Biomes.FLOWER_FOREST, Biomes.CHERRY_GROVE);
    }

    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(Woodlands.ROE_ANTLER.get(), 6);
        worth.accept(Woodlands.CUCKOO_FEATHER.get(), 4);
        worth.accept(Woodlands.CUCKOO_CLOCK_ITEM.get(), 40);
    }

    // --- What they find

    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // Nuts and what goes with them, one night's worth.
            output.accept(Woodlands.DORMOUSE_LARDER, LootTable.lootTable().withPool(one(item(Squirrels.ACORN.get(), 30, 1, 3), item(Items.SWEET_BERRIES, 20, 1, 2),
                    item(Items.WHEAT_SEEDS, 12, 1, 3), item(Items.OAK_SAPLING, 6), item(Items.BIRCH_SAPLING, 6), item(Items.HONEYCOMB, 5), item(Items.GLOW_BERRIES, 4),
                    item(Items.STRING, 4), item(Items.GOLD_NUGGET, 1))));
            output.accept(Woodlands.MARTEN_LARDER, LootTable.lootTable().withPool(one(item(Items.FEATHER, 20, 1, 3), item(Items.SWEET_BERRIES, 18, 1, 3), item(Items.EGG, 12),
                    item(Items.RABBIT_HIDE, 10), item(Items.HONEYCOMB, 8, 1, 2), item(Items.BONE, 8), item(Items.RABBIT_FOOT, 3), item(Woodlands.CUCKOO_FEATHER.get(), 2))));
        }

        private static LootPool.Builder one(LootPoolSingletonContainer.Builder<?>... entries) {
            LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
            for (var entry : entries) {
                pool.add(entry);
            }
            return pool;
        }

        private static LootPoolSingletonContainer.Builder<?> item(ItemLike item, int weight) {
            return LootItem.lootTableItem(item).setWeight(weight);
        }

        private static LootPoolSingletonContainer.Builder<?> item(ItemLike item, int weight, int fewest, int most) {
            return item(item, weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(fewest, most)));
        }
    }

    // --- Spawns

    static void biomeModifiers(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, Woodlands.ROE_DEER_SPAWN_IN, Woodlands.ROE_DEER, 5, 2, 3);
        spawn(context, biomes, Woodlands.DORMICE_SPAWN_IN, Woodlands.DORMOUSE, 4, 1, 2);
        spawn(context, biomes, Woodlands.PINE_MARTENS_SPAWN_IN, Woodlands.PINE_MARTEN, 3, 1, 1);
        spawn(context, biomes, Woodlands.CUCKOOS_SPAWN_IN, Woodlands.CUCKOO, 3, 1, 2);
        spawn(context, biomes, Woodlands.NIGHTINGALES_SPAWN_IN, Woodlands.NIGHTINGALE, 4, 1, 2);
        spawn(context, biomes, SmallPets.HAMSTERS_SPAWN_IN, SmallPets.HAMSTER, 3, 1, 2);
        spawn(context, biomes, SmallPets.BUDGIES_SPAWN_IN, SmallPets.BUDGIE, 4, 4, 7);
        spawn(context, biomes, SmallPets.CANARIES_SPAWN_IN, SmallPets.CANARY, 5, 2, 4);
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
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
            dormouseBox();
            martenDenBox();
            cuckooClock();
            hamsterCage();
            birdcage();
            aviary();
            for (var item : List.of(Woodlands.ROE_ANTLER, Woodlands.DEER_CALL, Woodlands.SLEEPING_DORMOUSE, Woodlands.CUCKOO_EGG, Woodlands.CUCKOO_FEATHER, SmallPets.AVIARY_DOOR_ITEM)) {
                provider.itemModels().basicItem(item.get());
            }
            // A hamster in its own colours, and a cage with whoever's in it.
            var hamster = provider.itemModels().withExistingParent("hamster", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/hamster_golden"));
            for (int coat = 1; coat < HamsterEntity.COATS.size(); coat++) {
                String name = "hamster_" + HamsterEntity.COATS.get(coat);
                hamster.override().predicate(WoodPetClient.KIND, WoodPetClient.kindProperty(coat))
                        .model(provider.itemModels().withExistingParent(name, provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/" + name))).end();
            }
            var cage = provider.itemModels().withExistingParent("birdcage", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/birdcage"));
            for (int bird = 0; bird < WoodPetClient.CAGED.size(); bird++) {
                String name = "birdcage_" + WoodPetClient.CAGED.get(bird);
                cage.override().predicate(WoodPetClient.KIND, WoodPetClient.kindProperty(bird + 1))
                        .model(provider.itemModels().withExistingParent(name, provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/" + name))).end();
            }
            Stream.concat(Woodlands.SPAWN_EGGS.stream(), SmallPets.SPAWN_EGGS.stream()).forEach(egg ->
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

        /** A box with each face cut from its texture where it lies in the block. */
        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            float w = Math.min(16, x2 - x1);
            float h = Math.min(16, y2 - y1);
            float d = Math.min(16, z2 - z1);
            float x = wrap(x1, w);
            float y = wrap(16 - y2, h);
            float z = wrap(z1, d);
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x, z, x + w, z + d);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x, y, x + w, y + h);
                    default -> face.texture(texture).uvs(z, y, z + d, y + h);
                }
            });
        }

        private static void turn(BlockModelBuilder.ElementBuilder element, float x, float y, float z, Direction.Axis axis, float angle) {
            element.rotation().origin(x, y, z).axis(axis).angle(angle).end();
        }

        /** A sheet of bars, seen from both sides: across x at {@code z}, or if {@code alongZ}, across z at x = {@code at}. */
        private static void sheet(BlockModelBuilder model, boolean alongZ, float at, float from, float low, float to, float high, String texture) {
            var element = alongZ ? model.element().from(at, low, from).to(at, high, to) : model.element().from(from, low, at).to(to, high, at);
            for (Direction side : alongZ ? new Direction[] {Direction.EAST, Direction.WEST} : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
                element.face(side).texture(texture).uvs(from, 16 - high, to, 16 - low).end();
            }
        }

        private static ConfiguredModel[] facing(Direction way, BlockModelBuilder model) {
            return ConfiguredModel.builder().modelFile(model).rotationY(((int) way.toYRot() + 180) % 360).build();
        }

        /** A little box with a mossy lid that slopes, a round hole, and if there's somebody in, the end of a tail. */
        private void dormouseBox() {
            BlockModelBuilder[] models = new BlockModelBuilder[2];
            for (int in = 0; in < 2; in++) {
                BlockModelBuilder model = start(in == 1 ? "dormouse_box_occupied" : "dormouse_box", "boards", "sleep_box_boards", "bark", "sleep_box_bark", "dark", "sleep_box_dark", "moss",
                        "sleep_box_moss", "tail", "dormouse_tail");
                box(model, 7.0F, 1.0F, 15.0F, 9.0F, 15.5F, 16.0F, "#bark");
                // As high as the lid over it: each step's corners are hidden in the lid.
                box(model, 4.4F, 2.4F, 9.0F, 11.6F, 12.0F, 11.2F, "#boards");
                box(model, 4.4F, 2.4F, 11.2F, 11.6F, 12.9F, 13.2F, "#boards");
                box(model, 4.4F, 2.4F, 13.2F, 11.6F, 13.7F, 15.2F, "#boards");
                box(model, 4.0F, 2.0F, 8.6F, 12.0F, 3.0F, 15.4F, "#bark");
                box(model, 4.0F, 3.0F, 8.7F, 4.9F, 11.7F, 9.6F, "#bark");
                box(model, 11.1F, 3.0F, 8.7F, 12.0F, 11.7F, 9.6F, "#bark");
                // The lid, sloping to the front, with moss on it.
                turn(box(model, 3.4F, 13.7F, 7.4F, 12.6F, 14.7F, 15.6F, "#bark"), 8, 14.1F, 15.5F, Direction.Axis.X, -22.5F);
                turn(box(model, 4.4F, 14.6F, 9.0F, 9.0F, 15.1F, 15.0F, "#moss"), 8, 14.1F, 15.5F, Direction.Axis.X, -22.5F);
                // The hole, and a twig under it.
                box(model, 6.4F, 6.4F, 8.85F, 9.6F, 9.6F, 9.1F, "#dark");
                box(model, 6.8F, 6.0F, 8.8F, 9.2F, 10.0F, 9.1F, "#dark");
                box(model, 7.6F, 4.2F, 6.6F, 8.4F, 5.0F, 9.1F, "#bark");
                if (in == 1) {
                    box(model, 7.2F, 5.4F, 7.4F, 8.8F, 7.9F, 9.0F, "#tail");
                    box(model, 7.4F, 3.6F, 7.1F, 8.6F, 5.8F, 8.4F, "#tail");
                }
                models[in] = model;
            }
            provider.getVariantBuilder(Woodlands.DORMOUSE_BOX.get()).forAllStates(state -> facing(state.getValue(SleepBoxBlock.FACING), models[state.getValue(SleepBoxBlock.OCCUPIED) ? 1 : 0]));
            provider.simpleBlockItem(Woodlands.DORMOUSE_BOX.get(), models[0]);
        }

        /** A big rough box of old boards under a slab of bark, with two holes, and a dark tail hanging out of one when it's lived in. */
        private void martenDenBox() {
            BlockModelBuilder[] models = new BlockModelBuilder[2];
            for (int in = 0; in < 2; in++) {
                BlockModelBuilder model = start(in == 1 ? "marten_den_box_occupied" : "marten_den_box", "boards", "marten_den_box_boards", "bark", "sleep_box_bark", "dark", "sleep_box_dark",
                        "moss", "sleep_box_moss", "tail", "marten_tail");
                float[] steps = {5.0F, 11.4F, 7.8F, 12.6F, 10.6F, 13.7F, 13.4F, 14.8F, 16.0F};
                for (int i = 0; i + 2 < steps.length; i += 2) {
                    box(model, 2.4F, 1.4F, steps[i], 13.6F, steps[i + 1], steps[i + 2], "#boards");
                }
                box(model, 2.0F, 0.0F, 4.6F, 14.0F, 1.6F, 16.0F, "#bark");
                for (float x : new float[] {2.0F, 12.6F}) {
                    box(model, x, 1.6F, 4.6F, x + 1.4F, 10.9F, 6.0F, "#bark");
                }
                turn(box(model, 1.2F, 14.6F, 2.0F, 14.8F, 16.0F, 16.0F, "#bark"), 8, 15.2F, 16.0F, Direction.Axis.X, -22.5F);
                turn(box(model, 6.0F, 15.9F, 6.0F, 13.4F, 16.4F, 15.0F, "#moss"), 8, 15.2F, 16.0F, Direction.Axis.X, -22.5F);
                box(model, 4.2F, 5.4F, 4.85F, 7.8F, 8.6F, 5.1F, "#dark");
                box(model, 4.7F, 5.0F, 4.8F, 7.3F, 9.0F, 5.1F, "#dark");
                box(model, 9.4F, 2.6F, 4.85F, 12.0F, 5.2F, 5.1F, "#dark");
                box(model, 3.6F, 3.4F, 2.6F, 8.6F, 4.4F, 5.1F, "#bark");
                if (in == 1) {
                    box(model, 4.9F, 4.3F, 3.0F, 7.1F, 7.2F, 5.0F, "#tail");
                    box(model, 5.0F, 0.6F, 2.2F, 7.0F, 4.9F, 4.0F, "#tail");
                }
                models[in] = model;
            }
            provider.getVariantBuilder(Woodlands.MARTEN_DEN_BOX.get()).forAllStates(state -> facing(state.getValue(SleepBoxBlock.FACING), models[state.getValue(SleepBoxBlock.OCCUPIED) ? 1 : 0]));
            provider.simpleBlockItem(Woodlands.MARTEN_DEN_BOX.get(), models[0]);
        }

        /** A carved house with a steep roof, a dial and a doorway over it; two fir cones on chains. What moves in it is drawn apart. */
        private void cuckooClock() {
            BlockModelBuilder model = start("cuckoo_clock", "wood", "cuckoo_clock_wood", "roof", "cuckoo_clock_shingles", "leaf", "cuckoo_clock_leaves", "cone", "cuckoo_clock_cone", "brass",
                    "cuckoo_clock_brass", "dial", "cuckoo_clock_dial", "dark", "sleep_box_dark");
            box(model, 4.0F, 4.6F, 10.4F, 12.0F, 11.6F, 16.0F, "#wood");
            box(model, 3.4F, 4.0F, 9.6F, 12.6F, 5.0F, 16.0F, "#wood");
            box(model, 5.4F, 11.4F, 10.4F, 10.6F, 13.4F, 16.0F, "#wood");
            box(model, 6.6F, 13.0F, 10.4F, 9.4F, 14.4F, 16.0F, "#wood");
            turn(box(model, 8.0F, 14.4F, 9.0F, 15.0F, 15.4F, 16.0F, "#roof"), 8, 15.2F, 12, Direction.Axis.Z, -45.0F);
            turn(box(model, 1.0F, 14.4F, 9.0F, 8.0F, 15.4F, 16.0F, "#roof"), 8, 15.2F, 12, Direction.Axis.Z, 45.0F);
            // The dial in its ring, and the way out over it.
            model.element().from(5.6F, 4.6F, 9.9F).to(10.4F, 9.4F, 10.5F).face(Direction.NORTH).texture("#dial").uvs(0, 0, 16, 16).end()
                    .face(Direction.UP).texture("#brass").uvs(0, 0, 5, 1).end().face(Direction.DOWN).texture("#brass").uvs(0, 0, 5, 1).end()
                    .face(Direction.EAST).texture("#brass").uvs(0, 0, 1, 5).end().face(Direction.WEST).texture("#brass").uvs(0, 0, 1, 5).end();
            box(model, 6.75F, 9.75F, 10.2F, 9.25F, 12.85F, 10.5F, "#dark");
            box(model, 6.3F, 9.5F, 9.7F, 6.8F, 13.0F, 10.5F, "#wood");
            box(model, 9.2F, 9.5F, 9.7F, 9.7F, 13.0F, 10.5F, "#wood");
            box(model, 6.3F, 12.8F, 9.5F, 9.7F, 13.4F, 10.5F, "#wood");
            // Leaves carved up both sides, and where the roof meets.
            for (int side = -1; side <= 1; side += 2) {
                float x = 8 + side * 4.3F;
                turn(box(model, x - 0.7F, 4.4F, 9.3F, x + 0.7F, 7.2F, 10.2F, "#leaf"), x, 5.8F, 9.8F, Direction.Axis.Z, side * 22.5F);
                turn(box(model, x - 0.6F, 6.8F, 9.4F, x + 0.6F, 9.2F, 10.2F, "#leaf"), x, 8.0F, 9.8F, Direction.Axis.Z, side * -22.5F);
                turn(box(model, x - 0.6F, 8.8F, 9.3F, x + 0.6F, 11.0F, 10.1F, "#leaf"), x, 9.8F, 9.8F, Direction.Axis.Z, side * 22.5F);
                turn(box(model, 8 + side * 1.6F - 1.2F, 14.6F, 8.6F, 8 + side * 1.6F + 1.2F, 15.7F, 9.4F, "#leaf"), 8 + side * 1.6F, 15.0F, 9.0F, Direction.Axis.Z, side * -22.5F);
                // A fir cone on a chain, one lower than the other.
                float low = side < 0 ? 0.2F : 1.6F;
                box(model, 8 + side * 2.6F - 0.15F, low + 2.0F, 11.6F, 8 + side * 2.6F + 0.15F, 4.2F, 11.9F, "#brass");
                box(model, 8 + side * 2.6F - 0.7F, low, 11.0F, 8 + side * 2.6F + 0.7F, low + 2.2F, 12.4F, "#cone");
                box(model, 8 + side * 2.6F - 0.45F, low - 0.2F, 11.25F, 8 + side * 2.6F + 0.45F, low + 2.6F, 12.15F, "#cone");
            }
            box(model, 7.3F, 14.8F, 8.5F, 8.7F, 16.4F, 9.4F, "#leaf");
            provider.getVariantBuilder(Woodlands.CUCKOO_CLOCK.get()).forAllStatesExcept(state -> facing(state.getValue(CuckooClockBlock.FACING), model), CuckooClockBlock.POWERED,
                    CuckooClockBlock.SILENT);
            // In a slot it's seen from the front: its face is all there is to it.
            provider.itemModels().withExistingParent("cuckoo_clock", provider.modLoc("block/cuckoo_clock")).guiLight(BlockModel.GuiLight.FRONT)
                    .transforms().transform(ItemDisplayContext.GUI).rotation(12, 200, 0).translation(0, 0.5F, 0).scale(1.0F).end().end();
        }

        /** A deep tray of shavings under a cage of bars, with a little red house and a bowl. The wheel and the hamster are drawn apart. */
        private void hamsterCage() {
            BlockModelBuilder model = start("hamster_cage", "tray", "hamster_cage_tray", "shavings", "hamster_cage_shavings", "bars", "hamster_cage_bars", "wire", "hamster_cage_wire", "house",
                    "hamster_cage_house", "seeds", "hamster_cage_seeds", "dark", "sleep_box_dark").renderType(provider.mcLoc("cutout"));
            box(model, 0.5F, 0, 0.5F, 15.5F, 1.0F, 15.5F, "#tray");
            box(model, 0.5F, 1.0F, 0.5F, 15.5F, 3.6F, 1.3F, "#tray");
            box(model, 0.5F, 1.0F, 14.7F, 15.5F, 3.6F, 15.5F, "#tray");
            box(model, 0.5F, 1.0F, 1.3F, 1.3F, 3.6F, 14.7F, "#tray");
            box(model, 14.7F, 1.0F, 1.3F, 15.5F, 3.6F, 14.7F, "#tray");
            box(model, 1.3F, 1.0F, 1.3F, 14.7F, 2.6F, 14.7F, "#shavings");
            box(model, 1.6F, 2.5F, 6.0F, 6.0F, 3.1F, 14.2F, "#shavings");
            sheet(model, false, 0.95F, 1, 3.4F, 15, 13.2F, "#bars");
            sheet(model, false, 15.05F, 1, 3.4F, 15, 13.2F, "#bars");
            sheet(model, true, 0.95F, 1, 3.4F, 15, 13.2F, "#bars");
            sheet(model, true, 15.05F, 1, 3.4F, 15, 13.2F, "#bars");
            var roof = model.element().from(1, 13.2F, 1).to(15, 13.2F, 15);
            roof.face(Direction.UP).texture("#bars").uvs(1, 1, 15, 15).end().face(Direction.DOWN).texture("#bars").uvs(1, 1, 15, 15).end();
            for (float[] at : new float[][] {{0.6F, 0.6F, 15.4F, 1.2F}, {0.6F, 14.8F, 15.4F, 15.4F}, {0.6F, 1.2F, 1.2F, 14.8F}, {14.8F, 1.2F, 15.4F, 14.8F}}) {
                box(model, at[0], 12.9F, at[1], at[2], 13.5F, at[3], "#wire");
            }
            for (float x : new float[] {0.6F, 14.8F}) {
                for (float z : new float[] {0.6F, 14.8F}) {
                    box(model, x, 3.6F, z, x + 0.6F, 12.9F, z + 0.6F, "#wire");
                }
            }
            // A handle.
            box(model, 5.4F, 13.5F, 7.7F, 6.0F, 14.6F, 8.3F, "#tray");
            box(model, 10.0F, 13.5F, 7.7F, 10.6F, 14.6F, 8.3F, "#tray");
            box(model, 5.4F, 14.6F, 7.7F, 10.6F, 15.2F, 8.3F, "#tray");
            // The house at the back on the left, the bowl in front of it.
            box(model, 10.4F, 2.6F, 9.6F, 14.4F, 6.0F, 14.4F, "#house");
            box(model, 10.0F, 6.0F, 9.2F, 14.6F, 6.6F, 14.5F, "#house");
            box(model, 11.4F, 2.6F, 9.5F, 13.4F, 4.8F, 9.7F, "#dark");
            box(model, 10.8F, 2.5F, 2.6F, 14.0F, 3.6F, 5.8F, "#house");
            box(model, 11.2F, 3.2F, 3.0F, 13.6F, 3.8F, 5.4F, "#seeds");
            // What the wheel turns on.
            box(model, 5.4F, 2.6F, 12.0F, 6.2F, 7.9F, 12.6F, "#wire");
            provider.getVariantBuilder(SmallPets.HAMSTER_CAGE.get()).forAllStatesExcept(state -> facing(state.getValue(HamsterCageBlock.FACING), model), HamsterCageBlock.RUNNING);
            provider.simpleBlockItem(SmallPets.HAMSTER_CAGE.get(), model);
        }

        /** A brass cage, waisted at the top, with a perch across it and paper on its floor: standing on its foot, or hung up by its ring. */
        private void birdcage() {
            BlockModelBuilder[] models = new BlockModelBuilder[2];
            for (int hung = 0; hung < 2; hung++) {
                float up = hung;
                BlockModelBuilder model = start(hung == 1 ? "birdcage_hanging" : "birdcage", "brass", "birdcage_brass", "wires", "birdcage_wires", "paper", "birdcage_paper", "perch",
                        "birdcage_perch").renderType(provider.mcLoc("cutout"));
                box(model, 2.8F, up, 2.8F, 13.2F, up + 1.0F, 13.2F, "#brass");
                box(model, 3.3F, up + 0.9F, 3.3F, 12.7F, up + 1.3F, 12.7F, "#paper");
                sheet(model, false, 3.2F, 3, up + 0.8F, 13, up + 10.6F, "#wires");
                sheet(model, false, 12.8F, 3, up + 0.8F, 13, up + 10.6F, "#wires");
                sheet(model, true, 3.2F, 3, up + 0.8F, 13, up + 10.6F, "#wires");
                sheet(model, true, 12.8F, 3, up + 0.8F, 13, up + 10.6F, "#wires");
                for (float[] ring : new float[][] {{3.0F, 0.4F, 10.4F}, {4.4F, 0.5F, 12.0F}, {6.0F, 0.6F, 13.2F}}) {
                    float a = ring[0];
                    float b = 16 - a;
                    float y = up + ring[2];
                    float t = ring[1];
                    box(model, a, y, a, b, y + t, a + 0.5F, "#brass");
                    box(model, a, y, b - 0.5F, b, y + t, b, "#brass");
                    box(model, a, y, a + 0.5F, a + 0.5F, y + t, b - 0.5F, "#brass");
                    box(model, b - 0.5F, y, a + 0.5F, b, y + t, b - 0.5F, "#brass");
                }
                // The bars bend in over the shoulders, and again up to the crown.
                for (float at : new float[] {5.6F, 8.0F, 10.4F}) {
                    turn(box(model, at - 0.2F, up + 10.6F, 3.0F, at + 0.2F, up + 12.6F, 3.4F, "#brass"), at, up + 10.6F, 3.2F, Direction.Axis.X, 45.0F);
                    turn(box(model, at - 0.2F, up + 10.6F, 12.6F, at + 0.2F, up + 12.6F, 13.0F, "#brass"), at, up + 10.6F, 12.8F, Direction.Axis.X, -45.0F);
                    turn(box(model, 3.0F, up + 10.6F, at - 0.2F, 3.4F, up + 12.6F, at + 0.2F, "#brass"), 3.2F, up + 10.6F, at, Direction.Axis.Z, -45.0F);
                    turn(box(model, 12.6F, up + 10.6F, at - 0.2F, 13.0F, up + 12.6F, at + 0.2F, "#brass"), 12.8F, up + 10.6F, at, Direction.Axis.Z, 45.0F);
                }
                for (float at : new float[] {6.4F, 8.0F, 9.6F}) {
                    turn(box(model, at - 0.2F, up + 12.2F, 4.4F, at + 0.2F, up + 14.2F, 4.8F, "#brass"), at, up + 12.2F, 4.6F, Direction.Axis.X, 45.0F);
                    turn(box(model, at - 0.2F, up + 12.2F, 11.2F, at + 0.2F, up + 14.2F, 11.6F, "#brass"), at, up + 12.2F, 11.4F, Direction.Axis.X, -45.0F);
                    turn(box(model, 4.4F, up + 12.2F, at - 0.2F, 4.8F, up + 14.2F, at + 0.2F, "#brass"), 4.6F, up + 12.2F, at, Direction.Axis.Z, -45.0F);
                    turn(box(model, 11.2F, up + 12.2F, at - 0.2F, 11.6F, up + 14.2F, at + 0.2F, "#brass"), 11.4F, up + 12.2F, at, Direction.Axis.Z, 45.0F);
                }
                box(model, 6.2F, up + 13.4F, 6.2F, 9.8F, up + 13.9F, 9.8F, "#brass");
                // The ring it hangs by.
                box(model, 7.7F, up + 13.9F, 7.7F, 8.3F, hung == 1 ? 16.0F : 14.8F, 8.3F, "#brass");
                if (hung == 0) {
                    box(model, 7.0F, 14.6F, 7.7F, 7.6F, 16.0F, 8.3F, "#brass");
                    box(model, 8.4F, 14.6F, 7.7F, 9.0F, 16.0F, 8.3F, "#brass");
                    box(model, 7.0F, 15.8F, 7.7F, 9.0F, 16.4F, 8.3F, "#brass");
                }
                box(model, 3.2F, up + 3.6F, 7.7F, 12.8F, up + 4.2F, 8.3F, "#perch");
                models[hung] = model;
            }
            provider.getVariantBuilder(SmallPets.BIRDCAGE.get()).forAllStatesExcept(state ->
                    ConfiguredModel.builder().modelFile(models[state.getValue(BirdcageBlock.HANGING) ? 1 : 0]).build(), BirdcageBlock.ALARMED);
        }

        private void aviary() {
            var mesh = provider.models().cubeAll("aviary_mesh", provider.modLoc("block/aviary_mesh")).renderType(provider.mcLoc("cutout"));
            provider.simpleBlock(SmallPets.AVIARY_MESH.get(), mesh);
            provider.simpleBlockItem(SmallPets.AVIARY_MESH.get(), mesh);
            provider.doorBlockWithRenderType(SmallPets.AVIARY_DOOR.get(), provider.modLoc("block/aviary_door_bottom"), provider.modLoc("block/aviary_door_top"), "cutout");
            // A tray on a post, with a rail round it to sit on, and as much seed as there is.
            BlockModelBuilder[] models = new BlockModelBuilder[3];
            for (int seed = 0; seed < 3; seed++) {
                BlockModelBuilder model = start(seed == 0 ? "aviary_feeder" : "aviary_feeder_" + seed, "wood", "aviary_feeder_wood", "seed", "aviary_feeder_seed", "bark", "sleep_box_bark");
                box(model, 6.8F, 0, 6.8F, 9.2F, 10.0F, 9.2F, "#bark");
                box(model, 5.4F, 0, 5.4F, 10.6F, 1.0F, 10.6F, "#bark");
                box(model, 2.4F, 10.0F, 2.4F, 13.6F, 10.8F, 13.6F, "#wood");
                box(model, 2.0F, 10.4F, 2.0F, 14.0F, 13.0F, 2.8F, "#wood");
                box(model, 2.0F, 10.4F, 13.2F, 14.0F, 13.0F, 14.0F, "#wood");
                box(model, 2.0F, 10.4F, 2.8F, 2.8F, 13.0F, 13.2F, "#wood");
                box(model, 13.2F, 10.4F, 2.8F, 14.0F, 13.0F, 13.2F, "#wood");
                for (int i = 0; i < 4; i++) {
                    float x = i % 2 == 0 ? 5.0F : 10.4F;
                    float z = i < 2 ? 5.0F : 10.4F;
                    box(model, x, 8.0F, z, x + 0.6F, 10.0F, z + 0.6F, "#bark");
                }
                // A branch stuck up at one corner.
                box(model, 12.2F, 12.6F, 12.2F, 13.0F, 16.0F, 13.0F, "#bark");
                turn(box(model, 8.4F, 15.4F, 12.3F, 13.4F, 16.0F, 12.9F, "#bark"), 12.6F, 15.7F, 12.6F, Direction.Axis.Z, -22.5F);
                if (seed > 0) {
                    float high = seed == 1 ? 11.4F : 12.4F;
                    box(model, 2.8F, 10.6F, 2.8F, 13.2F, high, 13.2F, "#seed");
                    box(model, 4.6F, high - 0.1F, 5.0F, 11.0F, high + 0.4F, 10.8F, "#seed");
                }
                models[seed] = model;
            }
            provider.getVariantBuilder(SmallPets.AVIARY_FEEDER.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(models[state.getValue(AviaryFeederBlock.SEED)]).build());
            provider.simpleBlockItem(SmallPets.AVIARY_FEEDER.get(), models[2]);
        }
    }
}
