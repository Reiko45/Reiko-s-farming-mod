package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cleanup.CarrionSlabBlock;
import io.github.reiko45.reikosfarming.cleanup.CleanupCrew;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.showybird.NestHollowBlock;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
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
 * Recipes, tags, loot, spawns and models for the showy birds ({@link ShowyBirds}: hornbills, cockatoos, kookaburras, lyrebirds and birds
 * of paradise) and the cleanup crew ({@link CleanupCrew}: vultures, the secretary bird and dung beetles). Kept apart from the providers so
 * they stay readable; they call its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ShowyCleanupData extends RecipeProvider {
    /** What leaves nothing behind: the birds drop what they're carrying. (Dung beetles, like all garden insects, have no loot at all.) */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(ShowyBirds.HORNBILL, ShowyBirds.COCKATOO, ShowyBirds.KOOKABURRA, ShowyBirds.LYREBIRD,
            ShowyBirds.PARADISE_BIRD, CleanupCrew.VULTURE, CleanupCrew.SECRETARY_BIRD);
    static final List<Supplier<? extends Block>> DROP_THEMSELVES = List.of(ShowyBirds.NEST_HOLLOW, ShowyBirds.BIRD_STAGE, CleanupCrew.CARRION_SLAB, CleanupCrew.THORN_NEST);

    private ShowyCleanupData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return EMPTY_HANDED.stream().map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Nest Hollow: a hollow piece of trunk with a few feathers left in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ShowyBirds.NEST_HOLLOW_ITEM.get())
                .pattern("L L")
                .pattern("LFL")
                .pattern("LLL")
                .define('L', ItemTags.LOGS)
                .define('F', Tags.Items.FEATHERS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);
        // A Bird Stage: earth heaped up and raked, dead leaves round it and a bare branch over it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ShowyBirds.BIRD_STAGE_ITEM.get())
                .pattern(" S ")
                .pattern("LLL")
                .pattern("DDD")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('L', ItemTags.LEAVES)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_leaves", has(ItemTags.LEAVES))
                .save(output);
        // A Lyre: two of a lyrebird's plumes with strings between them.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ShowyBirds.LYRE.get())
                .pattern("PSP")
                .pattern("WSW")
                .pattern(" W ")
                .define('P', ShowyBirds.LYRE_PLUME.get())
                .define('S', Tags.Items.STRINGS)
                .define('W', ItemTags.PLANKS)
                .unlockedBy("has_lyre_plume", has(ShowyBirds.LYRE_PLUME.get()))
                .save(output);
        // A Carrion Slab: flat stones with a couple of bones on them, so there's no mistaking what it's for.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CleanupCrew.CARRION_SLAB_ITEM.get())
                .pattern("BRB")
                .pattern("SSS")
                .define('B', Tags.Items.BONES)
                .define('R', Items.ROTTEN_FLESH)
                .define('S', Ingredient.of(Tags.Items.STONES))
                .unlockedBy("has_rotten_flesh", has(Items.ROTTEN_FLESH))
                .save(output);
        // A Thorn Nest: a platform of sticks, prickles outward, with a bed of grass.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CleanupCrew.THORN_NEST_ITEM.get())
                .pattern("TGT")
                .pattern("DTD")
                .pattern("TTT")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('G', Ingredient.of(Items.SHORT_GRASS, Items.WHEAT, Items.TALL_GRASS))
                .define('D', Ingredient.of(Items.DEAD_BUSH, Items.CACTUS, Items.SWEET_BERRIES))
                .unlockedBy("has_stick", has(Tags.Items.RODS_WOODEN))
                .save(output);
        // The quills behind its ear are for writing with, and they fletch a good many arrows.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.WRITABLE_BOOK)
                .requires(Items.BOOK)
                .requires(Items.INK_SAC)
                .requires(CleanupCrew.SECRETARY_QUILL.get())
                .unlockedBy("has_secretary_quill", has(CleanupCrew.SECRETARY_QUILL.get()))
                .save(output, ReikosFarming.id("writable_book_from_secretary_quill"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Items.ARROW, 12)
                .pattern("F")
                .pattern("S")
                .pattern("Q")
                .define('F', Items.FLINT)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('Q', CleanupCrew.SECRETARY_QUILL.get())
                .unlockedBy("has_secretary_quill", has(CleanupCrew.SECRETARY_QUILL.get()))
                .save(output, ReikosFarming.id("arrows_from_secretary_quill"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(ShowyBirds.HORNBILL_FOOD).addTag(Jungles.FRUIT).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE);
        tag.apply(ShowyBirds.PARADISE_BIRD_FOOD).addTag(ShowyBirds.HORNBILL_FOOD);
        tag.apply(ShowyBirds.COCKATOO_FOOD).addTag(Tags.Items.SEEDS).addOptionalTag(common("nuts")).addOptionalTag(common("crops/peanut"));
        tag.apply(ShowyBirds.KOOKABURRA_FOOD).add(Soils.EARTHWORM.get()).addTag(Tags.Items.FOODS_RAW_MEAT).addOptionalTag(common("rawmeats"));
        tag.apply(ShowyBirds.LYREBIRD_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE);
        tag.apply(CleanupCrew.CARRION).add(Items.ROTTEN_FLESH).addTag(Tags.Items.FOODS_RAW_MEAT).addOptionalTag(common("rawmeats"));
        tag.apply(CleanupCrew.SECRETARY_BIRD_FOOD).add(Items.CHICKEN, Items.RABBIT, Items.RABBIT_FOOT, Soils.EARTHWORM.get());
        // For a hat: one arm of a lyre, or a golden spray.
        tag.apply(Peafowl.PLUMES).add(ShowyBirds.LYRE_PLUME.get(), ShowyBirds.PARADISE_PLUME.get());
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(ShowyBirds.NEST_HOLLOW.get(), CleanupCrew.THORN_NEST.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(ShowyBirds.BIRD_STAGE.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(CleanupCrew.CARRION_SLAB.get());
        tag.apply(ShowyBirds.PERCHES).addTags(BlockTags.LOGS, BlockTags.LEAVES, BlockTags.FENCES, BlockTags.WALLS)
                .add(ShowyBirds.NEST_HOLLOW.get(), CleanupCrew.CARRION_SLAB.get(), CleanupCrew.THORN_NEST.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(ShowyBirds.KOOKABURRA_PREY).add(Mice.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE);
        // Not the garden snake: that one's a farmer's friend.
        tag.apply(CleanupCrew.SECRETARY_BIRD_PREY).add(DesertAnimals.RATTLESNAKE.get(), Mice.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE, EntityType.SPIDER,
                EntityType.CAVE_SPIDER);
        tag.apply(DesertAnimals.SNAKE_HUNTERS).add(CleanupCrew.SECRETARY_BIRD.get());
        tag.apply(CleanupCrew.SNAKES).add(DesertAnimals.RATTLESNAKE.get(), Reptiles.GARDEN_SNAKE.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Yellow-billed hornbills in the savanna, the big ones in the jungle.
        tag.apply(ShowyBirds.HORNBILLS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA);
        tag.apply(ShowyBirds.COCKATOOS_SPAWN_IN).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS).add(Biomes.FOREST, Biomes.SPARSE_JUNGLE);
        tag.apply(ShowyBirds.KOOKABURRAS_SPAWN_IN).addTag(BiomeTags.IS_SAVANNA).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.FLOWER_FOREST, Biomes.SPARSE_JUNGLE);
        tag.apply(ShowyBirds.LYREBIRDS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.FOREST, Biomes.DARK_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        tag.apply(ShowyBirds.PARADISE_BIRDS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        // Vultures nearly everywhere that isn't cold: turkey vultures over the plains and swamps, griffons over the hills, and so on.
        tag.apply(CleanupCrew.VULTURES_SPAWN_IN).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_HILL)
                .add(Biomes.DESERT, Biomes.PLAINS, Biomes.SWAMP, Biomes.MEADOW, Biomes.STONY_PEAKS);
        tag.apply(CleanupCrew.SECRETARY_BIRDS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.SUNFLOWER_PLAINS);
        tag.apply(CleanupCrew.SECRETARY_BIRDS_NEST_IN).addTag(CleanupCrew.SECRETARY_BIRDS_SPAWN_IN).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS)
                .add(Biomes.PLAINS, Biomes.DESERT, Biomes.MEADOW);
    }

    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(ShowyBirds.LYRE_PLUME.get(), 14);
        worth.accept(ShowyBirds.PARADISE_PLUME.get(), 16);
        worth.accept(ShowyBirds.LYRE.get(), 40);
        worth.accept(CleanupCrew.SECRETARY_QUILL.get(), 6);
    }

    // --- What they find

    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // Fruit for a hen behind her wall.
            output.accept(ShowyBirds.HORNBILL_FORAGING, LootTable.lootTable().withPool(one(item(Items.SWEET_BERRIES, 4), item(Items.GLOW_BERRIES, 3), item(Items.APPLE, 3),
                    item(Items.MELON_SLICE, 2))));
            // What she has thrown out of the hole by the time she's done: the pips of everything she has eaten.
            output.accept(ShowyBirds.HORNBILL_MIDDEN, LootTable.lootTable()
                    .withPool(one(item(Items.MELON_SEEDS, 10, 1, 3), item(Items.PUMPKIN_SEEDS, 10, 1, 3), item(Items.SWEET_BERRIES, 8, 1, 3), item(Items.COCOA_BEANS, 8, 1, 3),
                            item(Items.OAK_SAPLING, 5), item(Items.JUNGLE_SAPLING, 5), item(Items.ACACIA_SAPLING, 5), item(Items.CHERRY_SAPLING, 2), item(Items.TORCHFLOWER_SEEDS, 1))
                            .setRolls(UniformGenerator.between(3.0F, 5.0F)))
                    .withPool(one(item(Items.BONE_MEAL, 1, 2, 4))));
            output.accept(ShowyBirds.COCKATOO_TWIGS, LootTable.lootTable().withPool(one(item(Items.STICK, 40, 1, 3), item(Items.OAK_SAPLING, 10), item(Items.BIRCH_SAPLING, 7),
                    item(Items.ACACIA_SAPLING, 7), item(Items.JUNGLE_SAPLING, 7), item(Items.DARK_OAK_SAPLING, 7), item(Items.APPLE, 16), item(Items.FEATHER, 6))));
            output.accept(ShowyBirds.LYREBIRD_RAKING, LootTable.lootTable().withPool(one(item(Soils.EARTHWORM.get(), 34, 1, 2), item(Items.WHEAT_SEEDS, 14, 1, 3),
                    item(Items.BEETROOT_SEEDS, 8, 1, 2), item(Items.BROWN_MUSHROOM, 10), item(Items.RED_MUSHROOM, 8), item(Items.OAK_SAPLING, 6), item(Items.MOSS_CARPET, 8, 1, 2),
                    item(Items.FLINT, 7), item(Items.BONE, 4), item(Items.GOLD_NUGGET, 1))));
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
        spawn(context, biomes, ShowyBirds.HORNBILLS_SPAWN_IN, ShowyBirds.HORNBILL, 5, 2, 2);
        spawn(context, biomes, ShowyBirds.COCKATOOS_SPAWN_IN, ShowyBirds.COCKATOO, 5, 3, 5);
        spawn(context, biomes, ShowyBirds.KOOKABURRAS_SPAWN_IN, ShowyBirds.KOOKABURRA, 4, 2, 3);
        spawn(context, biomes, ShowyBirds.LYREBIRDS_SPAWN_IN, ShowyBirds.LYREBIRD, 4, 2, 3);
        spawn(context, biomes, ShowyBirds.PARADISE_BIRDS_SPAWN_IN, ShowyBirds.PARADISE_BIRD, 6, 2, 3);
        spawn(context, biomes, CleanupCrew.VULTURES_SPAWN_IN, CleanupCrew.VULTURE, 3, 2, 3);
        spawn(context, biomes, CleanupCrew.SECRETARY_BIRDS_SPAWN_IN, CleanupCrew.SECRETARY_BIRD, 4, 2, 2);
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
            nestHollow();
            birdStage();
            carrionSlab();
            thornNest();
            for (var item : List.of(ShowyBirds.LYRE_PLUME, ShowyBirds.PARADISE_PLUME, CleanupCrew.SECRETARY_QUILL, CleanupCrew.CAUGHT_SACRED_SCARAB, CleanupCrew.CAUGHT_RAINBOW_SCARAB,
                    CleanupCrew.CAUGHT_GAZELLE_BEETLE)) {
                provider.itemModels().basicItem(item.get());
            }
            provider.itemModels().basicItem(ShowyBirds.LYRE.get());
            Stream.concat(ShowyBirds.SPAWN_EGGS.stream(), CleanupCrew.SPAWN_EGGS.stream()).forEach(egg ->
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
            return box(model, x1, y1, z1, x2, y2, z2, texture, texture);
        }

        /** A box with each face cut from its texture where it lies in the block: its sides, and its top and bottom. */
        private static BlockModelBuilder.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String sides, String top) {
            float w = Math.min(16, x2 - x1);
            float h = Math.min(16, y2 - y1);
            float d = Math.min(16, z2 - z1);
            float x = wrap(x1, w);
            float y = wrap(16 - y2, h);
            float z = wrap(z1, d);
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(top).uvs(x, z, x + w, z + d);
                    case NORTH, SOUTH -> face.texture(sides).uvs(x, y, x + w, y + h);
                    default -> face.texture(sides).uvs(z, y, z + d, y + h);
                }
            });
        }

        private static void turn(BlockModelBuilder.ElementBuilder element, float x, float y, float z, Direction.Axis axis, float angle) {
            element.rotation().origin(x, y, z).axis(axis).angle(angle).end();
        }

        /** The Nest Hollow, its hole to the north: a stump of old trunk, a ragged top, a stub of branch to land on; walled up, only a slit and a bill. */
        private void nestHollow() {
            BlockModelBuilder[] models = new BlockModelBuilder[2];
            for (int sealed = 0; sealed < 2; sealed++) {
                BlockModelBuilder model = start(sealed == 1 ? "nest_hollow_sealed" : "nest_hollow", "bark", "nest_hollow_bark", "end", "nest_hollow_end", "inside", "nest_hollow_inside",
                        "mud", "nest_hollow_mud", "bill", "nest_hollow_bill", "moss", "salamander_log_moss");
                // The trunk, nearly round, with a hole between y 5 and 13.
                box(model, 3, 0, 1, 13, 4.6F, 15, "#bark", "#end");
                box(model, 3, 13, 1, 13, 15, 15, "#bark", "#end");
                box(model, 1, 0, 3, 3, 15, 13, "#bark", "#end");
                box(model, 13, 0, 3, 15, 15.4F, 13, "#bark", "#end");
                box(model, 1.7F, 0, 1.7F, 4.4F, 14.6F, 4.4F, "#bark", "#end");
                box(model, 11.6F, 0, 1.7F, 14.3F, 15.7F, 4.4F, "#bark", "#end");
                box(model, 1.7F, 0, 11.6F, 4.4F, 15.8F, 14.3F, "#bark", "#end");
                box(model, 11.6F, 0, 11.6F, 14.3F, 14.8F, 14.3F, "#bark", "#end");
                box(model, 4.4F, 4.6F, 13, 11.6F, 13, 15, "#bark", "#end");
                // The dark inside it.
                box(model, 4.2F, 4.5F, 7.5F, 11.8F, 13.1F, 13.1F, "#inside");
                box(model, 3.2F, 4.5F, 3, 4.6F, 13.1F, 8, "#inside");
                box(model, 11.4F, 4.5F, 3, 12.8F, 13.1F, 8, "#inside");
                // A lip round the hole, worn smooth, and a stub of a branch under it.
                box(model, 4.0F, 3.9F, 0.3F, 12.0F, 5.2F, 2.4F, "#bark", "#end");
                box(model, 4.4F, 12.4F, 0.5F, 11.6F, 13.5F, 2.4F, "#bark", "#end");
                box(model, 7.2F, 1.8F, -3.4F, 8.8F, 3.4F, 1.4F, "#bark", "#bark");
                // Splinters where the top broke off, and moss.
                box(model, 2.6F, 14.8F, 2.4F, 4.8F, 16, 6.0F, "#bark", "#end");
                box(model, 9.6F, 14.8F, 12.0F, 13.2F, 16, 13.8F, "#bark", "#end");
                box(model, 5.2F, 14.7F, 8.2F, 12.8F, 15.5F, 14.4F, "#moss");
                box(model, 0.6F, 9.0F, 8.0F, 1.6F, 14.7F, 12.6F, "#moss");
                box(model, 14.5F, 0, 5.0F, 15.4F, 6.2F, 9.4F, "#moss");
                if (sealed == 1) {
                    box(model, 4.3F, 5.0F, 1.6F, 7.2F, 12.8F, 3.4F, "#mud");
                    box(model, 8.8F, 5.0F, 1.6F, 11.7F, 12.8F, 3.4F, "#mud");
                    box(model, 7.1F, 5.0F, 1.7F, 8.9F, 6.6F, 3.4F, "#mud");
                    box(model, 7.1F, 11.4F, 1.7F, 8.9F, 12.8F, 3.4F, "#mud");
                    box(model, 5.0F, 6.0F, 1.1F, 6.9F, 11.6F, 1.9F, "#mud");
                    box(model, 9.2F, 5.6F, 1.1F, 11.0F, 10.8F, 1.9F, "#mud");
                    // The tip of her bill, waiting.
                    turn(box(model, 7.55F, 8.6F, -1.6F, 8.45F, 9.7F, 3.6F, "#bill"), 8, 9, 3, Direction.Axis.X, -22.5F);
                    turn(box(model, 7.6F, 7.7F, -0.9F, 8.4F, 8.4F, 3.6F, "#bill"), 8, 8, 3, Direction.Axis.X, -22.5F);
                }
                models[sealed] = model;
            }
            provider.getVariantBuilder(ShowyBirds.NEST_HOLLOW.get()).forAllStatesExcept(state -> facing(state.getValue(BirdHomeBlock.FACING), models[state.getValue(NestHollowBlock.SEALED) ? 1 : 0]),
                    BirdHomeBlock.WATERLOGGED);
            provider.simpleBlockItem(ShowyBirds.NEST_HOLLOW.get(), models[0]);
        }

        /** The Bird Stage: a low round mound, raked in rings, dead leaves banked round its foot, and a bare branch bent over the back of it. */
        private void birdStage() {
            BlockModelBuilder model = start("bird_stage", "earth", "bird_stage_earth", "raked", "bird_stage_raked", "litter", "bird_stage_litter", "branch", "bird_stage_branch");
            box(model, 0, 0, 2, 16, 1.6F, 14, "#litter");
            box(model, 2, 0, 0, 14, 1.6F, 16, "#litter");
            box(model, 0.8F, 0, 0.8F, 15.2F, 1.2F, 15.2F, "#litter");
            box(model, 1.4F, 0.4F, 2.8F, 14.6F, 3.4F, 13.2F, "#earth", "#raked");
            box(model, 2.8F, 0.4F, 1.4F, 13.2F, 3.4F, 14.6F, "#earth", "#raked");
            box(model, 2.6F, 3.2F, 3.8F, 13.4F, 5.0F, 12.2F, "#earth", "#raked");
            box(model, 3.8F, 3.2F, 2.6F, 12.2F, 5.0F, 13.4F, "#earth", "#raked");
            // Leaves that blew up against it.
            Random random = new Random(31);
            for (int i = 0; i < 9; i++) {
                float angle = i * 0.7F + random.nextFloat() * 0.3F;
                float x = 8 + (float) Math.cos(angle) * 6.9F;
                float z = 8 + (float) Math.sin(angle) * 6.9F;
                float y = 1.55F + random.nextFloat() * 0.5F;
                turn(box(model, x - 1, y, z - 0.8F, x + 1, y + 0.25F, z + 0.8F, "#litter"), x, y, z, Direction.Axis.Y, (random.nextInt(3) - 1) * 22.5F);
            }
            // The branch: out of the ground behind, up, and over.
            box(model, 1.2F, 0, 14.2F, 2.4F, 11, 15.4F, "#branch");
            turn(box(model, 1.3F, 10.4F, 14.3F, 2.3F, 18.0F, 15.3F, "#branch"), 1.8F, 10.6F, 14.8F, Direction.Axis.Z, -45.0F);
            turn(box(model, 6.8F, 15.4F, 14.35F, 13.6F, 16.3F, 15.25F, "#branch"), 6.8F, 15.8F, 14.8F, Direction.Axis.Z, 22.5F);
            turn(box(model, 1.4F, 6.4F, 14.4F, 2.1F, 10.8F, 15.1F, "#branch"), 1.8F, 6.6F, 14.8F, Direction.Axis.Z, 45.0F);
            turn(box(model, 9.4F, 16.2F, 14.45F, 9.9F, 19.4F, 14.95F, "#branch"), 9.6F, 16.4F, 14.7F, Direction.Axis.Z, 22.5F);
            facing(ShowyBirds.BIRD_STAGE.get(), model);
            provider.simpleBlockItem(ShowyBirds.BIRD_STAGE.get(), model);
        }

        /** The Carrion Slab: a flat boulder on two others, stained on top, with bones about it, and up to four lumps of meat. */
        private void carrionSlab() {
            BlockModelBuilder[] models = new BlockModelBuilder[CarrionSlabBlock.MAX_MEAT + 1];
            float[][] lumps = {{3.0F, 4.0F, 7.2F, 7.4F}, {8.6F, 3.0F, 12.6F, 6.8F}, {4.2F, 8.6F, 8.6F, 12.4F}, {9.6F, 8.0F, 13.2F, 11.8F}};
            for (int meat = 0; meat <= CarrionSlabBlock.MAX_MEAT; meat++) {
                BlockModelBuilder model = start("carrion_slab" + (meat == 0 ? "" : "_" + meat), "stone", "carrion_slab_stone", "top", "carrion_slab_top", "meat", "carrion_slab_meat",
                        "bone", "carrion_slab_bone");
                box(model, 1.6F, 0, 3.0F, 6.0F, 3.6F, 13.0F, "#stone");
                box(model, 10.2F, 0, 2.4F, 14.2F, 3.6F, 12.4F, "#stone");
                box(model, 0.2F, 3.4F, 1.2F, 15.8F, 6.6F, 14.8F, "#stone", "#top");
                box(model, 1.4F, 3.2F, 0.2F, 14.4F, 6.3F, 15.8F, "#stone", "#top");
                box(model, 1.6F, 6.5F, 2.6F, 14.0F, 7.0F, 13.6F, "#stone", "#top");
                // A thighbone across a corner, a rib or two standing at the foot.
                turn(box(model, 1.0F, 7.0F, 13.0F, 6.0F, 7.8F, 13.8F, "#bone"), 3.5F, 7.0F, 13.4F, Direction.Axis.Y, 22.5F);
                turn(box(model, 0.5F, 6.95F, 12.6F, 1.5F, 7.95F, 14.2F, "#bone"), 3.5F, 7.0F, 13.4F, Direction.Axis.Y, 22.5F);
                for (float z : new float[] {4.4F, 6.2F, 8.0F}) {
                    turn(box(model, 14.9F, 0, z, 15.5F, 5.2F, z + 0.6F, "#bone"), 15.2F, 0, z, Direction.Axis.Z, -22.5F);
                }
                for (int i = 0; i < meat; i++) {
                    float[] at = lumps[i];
                    box(model, at[0], 6.9F, at[1], at[2], 8.7F + i % 2 * 0.5F, at[3], "#meat");
                    box(model, at[0] + 0.8F, 8.5F, at[1] + 0.7F, at[2] - 0.9F, 9.6F + i % 2 * 0.5F, at[3] - 0.8F, "#meat");
                }
                if (meat > 0) {
                    turn(box(model, 5.0F, 7.6F, 1.8F, 5.8F, 8.4F, 5.0F, "#bone"), 5.4F, 8.0F, 4.0F, Direction.Axis.X, -22.5F);
                }
                models[meat] = model;
            }
            provider.getVariantBuilder(CleanupCrew.CARRION_SLAB.get()).forAllStatesExcept(state -> facing(state.getValue(BirdHomeBlock.FACING), models[CarrionSlabBlock.meatOn(state)]),
                    BirdHomeBlock.WATERLOGGED);
            provider.simpleBlockItem(CleanupCrew.CARRION_SLAB.get(), models[2]);
        }

        /** The Thorn Nest: a broad flat saucer of thorny twigs that stick out all round it, and a bed of dry grass. */
        private void thornNest() {
            BlockModelBuilder model = start("thorn_nest", "twigs", "thorn_nest_twigs", "grass", "thorn_nest_grass");
            box(model, 2.4F, 0, 2.4F, 13.6F, 1.6F, 13.6F, "#twigs");
            box(model, 0.4F, 1.2F, 0.4F, 15.6F, 3.8F, 15.6F, "#twigs");
            box(model, 1.8F, 3.6F, 1.8F, 14.2F, 4.4F, 14.2F, "#grass");
            box(model, -0.6F, 3.2F, -0.6F, 16.6F, 5.8F, 2.0F, "#twigs");
            box(model, -0.6F, 3.2F, 14.0F, 16.6F, 5.8F, 16.6F, "#twigs");
            box(model, -0.6F, 3.2F, 2.0F, 2.0F, 5.8F, 14.0F, "#twigs");
            box(model, 14.0F, 3.2F, 2.0F, 16.6F, 5.8F, 14.0F, "#twigs");
            Random random = new Random(37);
            for (int i = 0; i < 22; i++) {
                // Out from the rim, a little up or a little down.
                boolean alongX = i % 2 == 0;
                boolean far = i % 4 < 2;
                float at = 0.6F + random.nextFloat() * 14.4F;
                float low = 1.4F + random.nextFloat() * 3.8F;
                float long1 = 2.6F + random.nextFloat() * 2.2F;
                float from = far ? 14.6F : 1.4F - long1;
                float tilt = (random.nextBoolean() ? 22.5F : 0.0F) * (far ? 1 : -1) * (alongX ? 1 : -1);
                float thick = 0.5F + random.nextFloat() * 0.25F;
                if (alongX) {
                    turn(box(model, from, low, at, from + long1, low + thick, at + thick, "#twigs"), far ? 14.6F : 1.4F, low, at, Direction.Axis.Z, tilt);
                } else {
                    turn(box(model, at, low, from, at + thick, low + thick, from + long1, "#twigs"), at, low, far ? 14.6F : 1.4F, Direction.Axis.X, tilt);
                }
            }
            facing(CleanupCrew.THORN_NEST.get(), model);
            provider.simpleBlockItem(CleanupCrew.THORN_NEST.get(), model);
        }

        private void facing(Block block, BlockModelBuilder model) {
            provider.getVariantBuilder(block).forAllStatesExcept(state -> facing(state.getValue(BirdHomeBlock.FACING), model), BirdHomeBlock.WATERLOGGED);
        }

        private static ConfiguredModel[] facing(Direction way, BlockModelBuilder model) {
            return ConfiguredModel.builder().modelFile(model).rotationY(((int) way.toYRot() + 180) % 360).build();
        }
    }
}
