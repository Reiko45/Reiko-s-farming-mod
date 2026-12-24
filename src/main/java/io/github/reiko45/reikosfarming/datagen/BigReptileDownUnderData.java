package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.bigreptile.HeatLampBlock;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.downunder.DownUnder;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugs;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.kangaroo.Kangaroos;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.ratite.Rheas;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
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
 * Recipes, tags, spawning and models for the big reptiles (pythons, iguanas, chameleons, Komodo dragons), their Heat Lamp and their eggs,
 * and for Tasmanian devils, echidnas, cassowaries, kiwis and dingoes. Kept apart from the providers so they stay readable; they call
 * its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class BigReptileDownUnderData extends RecipeProvider {
    private BigReptileDownUnderData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Heat Lamp: a copper shade round a red bulb, on a chain.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BigReptiles.HEAT_LAMP_ITEM.get())
                .pattern(" H ")
                .pattern("CRC")
                .pattern(" G ")
                .define('H', Items.CHAIN)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // A python wants something whole; iguanas eat leaves, flowers and fruit, and by the sea, weed; chameleons, insects; a Komodo
        // dragon anything that was ever an animal.
        tag.apply(BigReptiles.PYTHON_FOOD).add(Items.CHICKEN, Items.RABBIT);
        tag.apply(BigReptiles.IGUANA_FOOD).add(Items.MELON_SLICE, Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.DANDELION, Items.POPPY,
                Items.KELP, Items.SEAGRASS);
        tag.apply(BigReptiles.CHAMELEON_FOOD).addTag(GardenBugs.CRICKET_ITEMS).add(Soils.EARTHWORM.get());
        tag.apply(BigReptiles.KOMODO_DRAGON_FOOD).addTag(ItemTags.MEAT).addTag(Tags.Items.FOODS_RAW_FISH).add(Items.ROTTEN_FLESH);

        // Devils clean up after everybody, bones and all, and sweets go to their heads. Echidnas and kiwis are after what's in the
        // ground; a cassowary any fruit there is; a dingo pup its meat.
        tag.apply(DownUnder.DEVIL_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).add(Items.ROTTEN_FLESH);
        tag.apply(DownUnder.DEVIL_SWEETS).addTag(Tags.Items.FOODS_CANDY).add(Items.SUGAR, Items.COOKIE);
        tag.apply(DownUnder.ECHIDNA_FOOD).addTag(GardenBugs.CRICKET_ITEMS).add(Soils.EARTHWORM.get());
        tag.apply(DownUnder.CASSOWARY_FOOD).addTag(Jungles.FRUIT);
        tag.apply(DownUnder.KIWI_FOOD).addTag(GardenBugs.CRICKET_ITEMS).add(Soils.EARTHWORM.get(), Items.SWEET_BERRIES);
        tag.apply(DownUnder.DINGO_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT);

        // A cassowary's egg is a giant egg, for the kitchen as well as the Incubator, and its plume is a feather that dusts as well as
        // an ostrich's. A kiwi's egg is for hatching: there are few enough kiwis.
        Item egg = DownUnder.CASSOWARY_EGG.get();
        tag.apply(Ratites.GIANT_EGGS).add(egg);
        tag.apply(Tags.Items.EGGS).add(egg);
        tag.apply(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "egg"))).add(egg);
        tag.apply(Tags.Items.FEATHERS).add(DownUnder.CASSOWARY_PLUME.get());
        tag.apply(Rheas.DUSTER_PLUMES).add(DownUnder.CASSOWARY_PLUME.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BigReptiles.NESTING_GROUND).addTag(BlockTags.DIRT).addTag(BlockTags.SAND).add(Blocks.GRAVEL, Blocks.CLAY);
        tag.apply(BigReptiles.SEAWEED).add(Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT);
        tag.apply(BigReptiles.SPAWNABLE_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON)
                .add(Blocks.SAND, Blocks.RED_SAND, Blocks.STONE, Blocks.GRAVEL, Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.MUD, Blocks.MOSS_BLOCK);
        tag.apply(DownUnder.SPAWNABLE_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON)
                .add(Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.PODZOL, Blocks.COARSE_DIRT);
        tag.apply(DownUnder.WORMY_GROUND).addTag(BlockTags.DIRT).add(Blocks.FARMLAND);
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(BigReptiles.HEAT_LAMP.get());
        BigReptiles.EGGS.forEach(eggs -> tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(eggs.get()));
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> komodo = BigReptiles.KOMODO_DRAGON.get();
        EntityType<?> dingo = DownUnder.DINGO.get();
        // What they hunt in the wild. (Mice, any python hunts.)
        tag.apply(BigReptiles.PYTHON_PREY).add(EntityType.RABBIT, Squirrels.ENTITY.get(), Chipmunks.ENTITY.get(), Mice.ENTITY.get(), NightCritters.OPOSSUM.get());
        tag.apply(BigReptiles.KOMODO_DRAGON_PREY).add(EntityType.RABBIT, Deer.ENTITY.get(), WildBoars.ENTITY.get(), Capybaras.ENTITY.get(), Jungles.MONKEY.get());
        tag.apply(DownUnder.DINGO_YOUNG_PREY).add(EntityType.SHEEP, EntityType.GOAT, Kangaroos.ENTITY.get(), Wombats.ENTITY.get(),
                Ratites.EMU.get());
        // What an iguana or a chameleon freezes at the sight of.
        tag.apply(BigReptiles.THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.CAT, EntityType.OCELOT, FarmDogs.ENTITY.get(),
                HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(), BigCats.LEOPARD.get(),
                Raptors.HAWK.get(), Raptors.EAGLE.get(), komodo, dingo);
        // What a dingo raised on the farm sees off besides the predators: whatever comes in after the crops.
        tag.apply(DownUnder.DINGO_SEES_OFF).add(EntityType.RABBIT, Deer.ENTITY.get(), WildBoars.ENTITY.get(), Kangaroos.ENTITY.get(), Jungles.MONKEY.get(),
                Badgers.ENTITY.get());

        // Other predators keep clear of a Komodo dragon, and kangaroos of both of them. Livestock guards go for a wild dingo.
        tag.apply(Predators.THREATS).add(komodo);
        tag.apply(Marsupials.THREATS).add(komodo, dingo);
        tag.apply(Predators.LIVESTOCK_PREDATORS).add(dingo);
        // The little ones ride in a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(BigReptiles.IGUANA.get(), BigReptiles.CHAMELEON.get(), DownUnder.ECHIDNA.get(), DownUnder.KIWI.get(),
                DownUnder.TASMANIAN_DEVIL.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Pythons, iguanas and chameleons live in the jungle, pythons and iguanas in the mangroves, and royal pythons on the savanna; black
        // iguanas on the shore; Komodo dragons where the forest opens out into dry grass.
        tag.apply(BigReptiles.PYTHONS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.MANGROVE_SWAMP, Biomes.SAVANNA);
        tag.apply(BigReptiles.IGUANAS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.MANGROVE_SWAMP, Biomes.BEACH, Biomes.STONY_SHORE);
        tag.apply(BigReptiles.MARINE_IGUANAS_SPAWN_IN).add(Biomes.BEACH, Biomes.STONY_SHORE);
        tag.apply(BigReptiles.CHAMELEONS_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        tag.apply(BigReptiles.KOMODO_DRAGONS_SPAWN_IN).add(Biomes.SPARSE_JUNGLE, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        // Devils and echidnas in the cool hill forests, echidnas in the savanna too; cassowaries in the rainforest; kiwis in the deep
        // woods; dingoes on the red desert and the savanna.
        tag.apply(DownUnder.DEVILS_SPAWN_IN).add(Biomes.WINDSWEPT_FOREST, Biomes.DARK_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        tag.apply(DownUnder.ECHIDNAS_SPAWN_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA, Biomes.WINDSWEPT_FOREST,
                Biomes.WOODED_BADLANDS);
        tag.apply(DownUnder.CASSOWARIES_SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        tag.apply(DownUnder.KIWIS_SPAWN_IN).add(Biomes.DARK_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        tag.apply(DownUnder.DINGOES_SPAWN_IN).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
    }

    // --- Spawning

    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, BigReptiles.PYTHONS_SPAWN_IN, BigReptiles.PYTHON.get(), 5, 1, 1);
        spawn(context, biomes, BigReptiles.IGUANAS_SPAWN_IN, BigReptiles.IGUANA.get(), 7, 1, 3);
        spawn(context, biomes, BigReptiles.CHAMELEONS_SPAWN_IN, BigReptiles.CHAMELEON.get(), 7, 1, 2);
        spawn(context, biomes, BigReptiles.KOMODO_DRAGONS_SPAWN_IN, BigReptiles.KOMODO_DRAGON.get(), 3, 1, 1);
        spawn(context, biomes, DownUnder.DEVILS_SPAWN_IN, DownUnder.TASMANIAN_DEVIL.get(), 4, 1, 2);
        spawn(context, biomes, DownUnder.ECHIDNAS_SPAWN_IN, DownUnder.ECHIDNA.get(), 4, 1, 1);
        spawn(context, biomes, DownUnder.CASSOWARIES_SPAWN_IN, DownUnder.CASSOWARY.get(), 4, 1, 2);
        spawn(context, biomes, DownUnder.KIWIS_SPAWN_IN, DownUnder.KIWI.get(), 5, 1, 2);
        spawn(context, biomes, DownUnder.DINGOES_SPAWN_IN, DownUnder.DINGO.get(), 3, 1, 3);
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where, EntityType<?> type, int weight,
            int least, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(EntityType.getKey(type).getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type, weight, least, most)));
    }

    // --- Values

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(DownUnder.CASSOWARY_EGG.get(), 40);
        item.accept(DownUnder.CASSOWARY_PLUME.get(), 12);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        heatLamp(provider);
        // How each one's eggs lie in their scrape: across, along, how wide, and how far they stick up, in sixteenths of a block.
        eggs(provider, "python_eggs", 4, new float[][] {{4, 5}, {7.5F, 4}, {5.5F, 8.5F}, {9, 7.5F}}, new float[] {3.6F, 3.2F, 3.4F, 3.0F});
        eggs(provider, "iguana_eggs", 3, new float[][] {{4, 4.5F}, {7.2F, 3.8F}, {10, 6}, {5, 7.8F}, {8, 7.3F}, {7, 10.3F}}, new float[] {2.4F, 2.0F, 2.2F, 2.0F, 2.6F, 1.8F});
        eggs(provider, "chameleon_eggs", 2, new float[][] {{4.5F, 5}, {6.8F, 4.2F}, {9.2F, 5}, {5.6F, 7.2F}, {8, 6.8F}, {10.3F, 7.4F}, {5, 9.6F}, {7.4F, 9.3F}, {9.7F, 9.7F}},
                new float[] {1.6F, 1.4F, 1.6F, 1.8F, 1.9F, 1.5F, 1.4F, 1.7F, 1.4F});
        eggs(provider, "komodo_dragon_eggs", 5, new float[][] {{3.6F, 4}, {8.2F, 7}}, new float[] {4.2F, 3.8F});
        var items = provider.itemModels();
        for (var eggs : List.of(BigReptiles.SPAWN_EGGS, DownUnder.SPAWN_EGGS)) {
            eggs.forEach(egg -> items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
        }
        DownUnder.ITEMS.forEach(item -> items.basicItem(item.get()));
        BigReptiles.EGGS.forEach(eggs -> items.basicItem(eggs.get().asItem()));
    }

    private static BlockModelBuilder block(BlockStateProvider provider, String name) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
    }

    /** A bulb in a shade of three copper hoops, each wider than the last, on a length of cord. */
    private static void heatLamp(BlockStateProvider provider) {
        BlockModelBuilder[] models = new BlockModelBuilder[2];
        for (int i = 0; i < 2; i++) {
            boolean lit = i == 1;
            BlockModelBuilder model = block(provider, lit ? "heat_lamp_lit" : "heat_lamp").texture("particle", provider.modLoc("block/heat_lamp"))
                    .texture("shade", provider.modLoc("block/heat_lamp")).texture("bulb", provider.modLoc(lit ? "block/heat_lamp_bulb_lit" : "block/heat_lamp_bulb"));
            // The cord and its cap, the shade, and the bulb.
            shade(model, 7.5F, 11, 8.5F, 16, 0);
            shade(model, 6, 9.5F, 10, 11.5F, 2);
            shade(model, 4.5F, 7.5F, 11.5F, 9.5F, 4);
            shade(model, 3, 4.5F, 13, 7.5F, 8);
            model.element().from(6, 1.5F, 6).to(10, 4.5F, 10).allFaces((side, face) -> {
                face.texture("#bulb").uvs(0, side.getAxis() == Direction.Axis.Y ? 8 : 0, 8, side.getAxis() == Direction.Axis.Y ? 16 : 6);
                if (lit) {
                    face.emissivity(15, 15);
                }
            }).end();
            // The glow on the inside of the shade.
            model.element().from(3.2F, 4.45F, 3.2F).to(12.8F, 4.45F, 12.8F).face(Direction.DOWN).texture("#bulb").uvs(8, 0, 16, 8).emissivity(lit ? 15 : 0, lit ? 15 : 0).end().end();
            models[i] = model;
        }
        provider.getVariantBuilder(BigReptiles.HEAT_LAMP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(HeatLampBlock.LIT) ? 1 : 0]).build());
        provider.simpleBlockItem(BigReptiles.HEAT_LAMP.get(), models[1]);
    }

    /** One piece of it, square, its sides painted from row {@code v} of the texture. */
    private static void shade(BlockModelBuilder model, float from, float bottom, float to, float top, int v) {
        float across = Math.min(16.0F, (to - from) * 1.2F);
        model.element().from(from, bottom, from).to(to, top, to).allFaces((side, face) -> {
            if (side.getAxis() == Direction.Axis.Y) {
                face.texture("#shade").uvs(0, 11, 5, 16);
            } else {
                face.texture("#shade").uvs(0, v, across, v + Math.min(3.0F, top - bottom));
            }
        }).end();
    }

    /** A scrape of sand with a clutch lying half out of it. */
    private static void eggs(BlockStateProvider provider, String name, int size, float[][] at, float[] tall) {
        BlockModelBuilder model = block(provider, name).texture("particle", provider.modLoc("block/reptile_nest")).texture("nest", provider.modLoc("block/reptile_nest"))
                .texture("egg", provider.modLoc("block/" + name));
        nest(model, 2, 14, 0.6F);
        nest(model, 3, 13, 1.1F);
        nest(model, 4.5F, 11.5F, 1.6F);
        for (int i = 0; i < at.length; i++) {
            float x = at[i][0];
            float z = at[i][1];
            float y = tall[i];
            float shift = i % 3;
            // An egg's a box with a smaller one standing out of the top of it.
            egg(model, x, 1, z, size, y - 0.6F, shift);
            egg(model, x + size * 0.18F, 1, z + size * 0.18F, size * 0.64F, y, shift);
        }
        provider.getVariantBuilder(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ReikosFarming.id(name))).partialState()
                .setModels(ConfiguredModel.builder().modelFile(model).nextModel().modelFile(model).rotationY(90).nextModel().modelFile(model).rotationY(180)
                        .nextModel().modelFile(model).rotationY(270).build());
    }

    /** A low heap of sand with its corners off, from {@code from} to {@code to} each way. */
    private static void nest(BlockModelBuilder model, float from, float to, float top) {
        nest(model, from, from + 1, to, to - 1, top);
        nest(model, from + 1, from, to - 1, from + 1, top);
        nest(model, from + 1, to - 1, to - 1, to, top);
    }

    private static void nest(BlockModelBuilder model, float x0, float z0, float x1, float z1, float top) {
        model.element().from(x0, 0, z0).to(x1, top, z1).allFaces((side, face) -> {
            switch (side.getAxis()) {
                case Y -> face.texture("#nest").uvs(x0, z0, x1, z1);
                case X -> face.texture("#nest").uvs(z0, 0, z1, top);
                case Z -> face.texture("#nest").uvs(x0, 0, x1, top);
            }
        }).end();
    }

    private static void egg(BlockModelBuilder model, float x, float y, float z, float size, float top, float shift) {
        model.element().from(x, y, z).to(x + size, top, z + size).allFaces((side, face) -> {
            float u = shift * 4;
            if (side.getAxis() == Direction.Axis.Y) {
                face.texture("#egg").uvs(u, 0, u + size, size);
            } else {
                face.texture("#egg").uvs(u, 8, u + size, 8 + top - y);
            }
        }).end();
    }
}
