package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.den.BurrowBlock;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Generated data for the animals of the mountains ({@link CragAnimals}) and the desert ({@link DesertAnimals}), and what comes of
 * them. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities}, {@link #biomes}, {@link #spawns}, {@link #dataMaps}, {@link #marketValues} and {@link #models}. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 */
final class MountainDesertData extends RecipeProvider {
    /** How much yarn one tuft of Mountain Goat Wool spins into. */
    static final int YARN_PER_WOOL = 2;
    /** How many tufts weave into a Woolen Cloth on the loom. */
    static final int WOOL_PER_CLOTH = 2;
    /** How many tufts make a block of wool. */
    static final int WOOL_PER_BLOCK = 4;

    private MountainDesertData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Shepherd's Horn: the tip of a ram's horn with a copper mouthpiece, on a leather strap.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, CragAnimals.SHEPHERDS_HORN.get())
                .pattern("CH")
                .pattern(" L")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('H', CragAnimals.BIGHORN_HORN.get())
                .define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_bighorn_horn", has(CragAnimals.BIGHORN_HORN.get()))
                .save(output);
        // Mountain Goat Wool spins, weaves and makes blocks of wool like the other fibers.
        Item wool = CragAnimals.MOUNTAIN_GOAT_WOOL.get();
        output.accept(ReikosFarming.id("spinning/mountain_goat_yarn"), new SpinningRecipe(Ingredient.of(wool), 1,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.MOUNTAIN_GOAT_YARN.get(), YARN_PER_WOOL)), null);
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_mountain_goat_wool"), new WeavingRecipe(Ingredient.of(wool),
                WOOL_PER_CLOTH, WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .requires(wool, WOOL_PER_BLOCK)
                .group("wool")
                .unlockedBy("has_mountain_goat_wool", has(wool))
                .save(output, ReikosFarming.id("white_wool_from_mountain_goat_wool"));
        // A Marmot Burrow: stones and earth heaped round a flower.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CragAnimals.MARMOT_BURROW_ITEM.get())
                .pattern("CFC")
                .pattern("DDD")
                .define('C', Tags.Items.COBBLESTONES)
                .define('F', CragAnimals.MARMOT_FOOD)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_cobblestone", has(Tags.Items.COBBLESTONES))
                .save(output);
        // A Meerkat Burrow: sand heaped up over hard-packed sandstone, with something to eat in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, DesertAnimals.MEERKAT_BURROW_ITEM.get())
                .pattern("SFS")
                .pattern("RRR")
                .define('S', Tags.Items.SANDS)
                .define('F', DesertAnimals.MEERKAT_FOOD)
                .define('R', Tags.Items.SANDSTONE_BLOCKS)
                .unlockedBy("has_sand", has(Tags.Items.SANDS))
                .save(output);
        // Antivenom: a snake's or a scorpion's venom stirred into honey, in the venom's own bottle (the honey's comes back).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BREWING, DesertAnimals.ANTIVENOM.get())
                .requires(io.github.reiko45.reikosfarming.crawly.Crawlies.VENOMS)
                .requires(Items.HONEY_BOTTLE)
                .unlockedBy("has_snake_venom", has(DesertAnimals.SNAKE_VENOM.get()))
                .unlockedBy("has_scorpion_venom", has(io.github.reiko45.reikosfarming.crawly.Crawlies.SCORPION_VENOM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Bighorns graze; mountain goats eat whatever will grow up there.
        tag.apply(CragAnimals.BIGHORN_FOOD).add(Items.WHEAT, Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN);
        tag.apply(CragAnimals.MOUNTAIN_GOAT_FOOD).add(Items.WHEAT, Items.FERN, Items.LARGE_FERN, Items.MOSS_BLOCK, Items.MOSS_CARPET)
                .addTag(ItemTags.LEAVES);
        // Marmots like flowers best of all.
        tag.apply(CragAnimals.MARMOT_FOOD).addTag(ItemTags.SMALL_FLOWERS).add(Items.CARROT);
        // Meerkats eat grubs, spiders and eggs, and fruit for the water in it.
        tag.apply(DesertAnimals.MEERKAT_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE, Items.MELON_SLICE).addTag(Tags.Items.EGGS);
        // Roadrunners eat anything that moves, and raw meat from a hand.
        tag.apply(DesertAnimals.ROADRUNNER_FOOD).add(Soils.EARTHWORM.get(), Items.SPIDER_EYE, Items.CHICKEN, Items.RABBIT, Items.BEEF);
        // Tortoises eat their greens, and cactus.
        tag.apply(DesertAnimals.TORTOISE_FOOD).add(Items.DANDELION, Items.CACTUS, Items.MELON_SLICE, Items.CARROT, Items.BEETROOT)
                .addTag(Sandwiches.LETTUCE);
        // A rattlesnake takes a rabbit, a chicken or an egg.
        tag.apply(DesertAnimals.RATTLESNAKE_FOOD).add(Items.RABBIT, Items.CHICKEN).addTag(Tags.Items.EGGS);
        // Wool keeps in Produce Crates like the other fibers.
        tag.apply(ModTags.Items.CRATE_STORABLE).add(CragAnimals.MOUNTAIN_GOAT_WOOL.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What a mountain goat rubs its winter wool off on.
        tag.apply(CragAnimals.GOATS_RUB_ON).addTag(BlockTags.LOGS).addTag(BlockTags.LEAVES).addTag(BlockTags.FENCES)
                .addTag(Hedgerows.HEDGES_TAG).add(Blocks.SWEET_BERRY_BUSH);
        // Up on the mountain there's more stone, gravel and snow than grass.
        tag.apply(CragAnimals.SPAWNABLE_ON).addTag(BlockTags.GOATS_SPAWNABLE_ON).addTag(BlockTags.BASE_STONE_OVERWORLD)
                .addTag(BlockTags.TERRACOTTA).add(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.CALCITE);
        tag.apply(CragAnimals.MARMOT_DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL,
                Blocks.GRAVEL);
        // What meerkats scratch in for grubs, and dig a home in.
        tag.apply(DesertAnimals.MEERKAT_DIGGABLE).add(Blocks.SAND, Blocks.RED_SAND, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT,
                Blocks.GRAVEL);
        // The weeds a tortoise keeps down (never a crop).
        tag.apply(DesertAnimals.TORTOISE_GRAZES).add(Blocks.SHORT_GRASS, Blocks.FERN, Blocks.DEAD_BUSH, Blocks.DANDELION);
        tag.apply(DesertAnimals.SPAWNABLE_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON).addTag(BlockTags.SAND).addTag(BlockTags.TERRACOTTA)
                .add(Blocks.COARSE_DIRT, Blocks.SANDSTONE, Blocks.RED_SANDSTONE);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(CragAnimals.MARMOT_BURROW.get(), DesertAnimals.MEERKAT_BURROW.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> bighorn = CragAnimals.BIGHORN.get();
        EntityType<?> mountainGoat = CragAnimals.MOUNTAIN_GOAT.get();
        EntityType<?> marmot = CragAnimals.MARMOT.get();
        EntityType<?> leopard = CragAnimals.SNOW_LEOPARD.get();
        EntityType<?> meerkat = DesertAnimals.MEERKAT.get();
        EntityType<?> roadrunner = DesertAnimals.ROADRUNNER.get();
        EntityType<?> tortoise = DesertAnimals.TORTOISE.get();
        EntityType<?> rattlesnake = DesertAnimals.RATTLESNAKE.get();
        EntityType<?>[] dogs = {FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get()};

        // A bighorn or mountain goat that's been won over is farm stock like the deer: fed at troughs, herded by the dog, cared
        // for, grazing paddocks, leaving manure, and riding in a livestock trailer.
        for (EntityType<?> type : List.of(bighorn, mountainGoat)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(type);
            tag.apply(FarmDogs.HERDS).add(type);
            tag.apply(AnimalCare.CARED_FOR).add(type);
            tag.apply(Composting.MAKES_MANURE).add(type);
            tag.apply(RotationalGrazing.GRAZERS).add(type);
            tag.apply(Tanning.HIDE_ANIMALS).add(type);
            tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(type);
        }
        // They'd walk a long way for salt.
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(bighorn, mountainGoat, marmot);
        // The small ones go in a Wicker Carrier, to bring home to a burrow of your own. (Not a rattlesnake!)
        tag.apply(MiniAnimals.CARRIABLE).add(marmot, meerkat, roadrunner, tortoise);

        // What sends the sheep and goats up the mountain. Not dogs: they're herded.
        tag.apply(CragAnimals.THREATS).add(EntityType.WOLF, EntityType.POLAR_BEAR, Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(),
                Predators.COYOTE.get(), Predators.BOBCAT.get(), leopard);
        // What marmots whistle at, eagles overhead first of all.
        tag.apply(CragAnimals.MARMOT_THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.CAT, EntityType.OCELOT, EntityType.POLAR_BEAR,
                Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(), leopard, Badgers.ENTITY.get(),
                Ferrets.ENTITY.get(), Raptors.HAWK.get(), Raptors.EAGLE.get()).add(dogs);
        // What a snow leopard hunts: whatever lives up there, and any sheep or goat within its reach.
        tag.apply(CragAnimals.SNOW_LEOPARD_PREY).add(bighorn, mountainGoat, marmot, EntityType.SHEEP, EntityType.GOAT, EntityType.RABBIT,
                MiniAnimals.MINI_GOAT.get(), Deer.ENTITY.get(), GameBirds.PHEASANT.get(), GameBirds.PARTRIDGE.get());
        // It's kept off the way the other hunters are: by guard animals, the Farm Dog, geese and guinea fowl, and Bear Spray.
        tag.apply(Predators.LIVESTOCK_PREDATORS).add(leopard);
        tag.apply(FarmDogs.CHASES).add(leopard);
        tag.apply(GuineaFowl.INTRUDERS).add(leopard);
        tag.apply(Geese.INTRUDERS).add(leopard);
        tag.apply(Bears.SPRAY_REPELS).add(leopard);
        tag.apply(GameBirds.FLUSHES).add(leopard);
        // Coyotes and bobcats go for the lambs and kids.
        tag.apply(Predators.YOUNG_PREY).add(bighorn, mountainGoat);
        // The grazing stock that comes to a Shepherd's Horn. (Vanilla goats think with a brain of their own, and won't be led.)
        tag.apply(CragAnimals.ANSWERS_HORN).add(EntityType.SHEEP, EntityType.COW, EntityType.MOOSHROOM, MiniAnimals.MINI_COW.get(),
                MiniAnimals.MINI_GOAT.get(), Alpacas.ENTITY.get(), Yaks.ENTITY.get(), Bison.ENTITY.get(), WaterBuffaloes.ENTITY.get(),
                Oxen.ENTITY.get(), MuskOxen.ENTITY.get(), Reindeer.ENTITY.get(), bighorn, mountainGoat);

        // What a meerkat on watch barks at; and what the whole gang goes for.
        tag.apply(DesertAnimals.MEERKAT_THREATS).add(EntityType.WOLF, EntityType.FOX, EntityType.CAT, EntityType.OCELOT, Predators.COYOTE.get(),
                Predators.BOBCAT.get(), Badgers.ENTITY.get(), Ferrets.ENTITY.get(), Raptors.HAWK.get(), Raptors.EAGLE.get(), rattlesnake).add(dogs);
        // Two or more together aren't afraid of these.
        tag.apply(DesertAnimals.MEERKATS_MOB).add(rattlesnake, EntityType.SILVERFISH, EntityType.ENDERMITE, EntityType.CAVE_SPIDER);
        // Roadrunners run from anything that would have them for its dinner, a coyote first of all, and hunt snakes, mice and bugs.
        tag.apply(DesertAnimals.ROADRUNNER_THREATS).add(Predators.COYOTE.get(), Predators.BOBCAT.get(), EntityType.WOLF, EntityType.FOX,
                EntityType.CAT, EntityType.OCELOT, NightCritters.RACCOON.get(), Raptors.HAWK.get(), Raptors.EAGLE.get()).add(dogs);
        tag.apply(DesertAnimals.ROADRUNNER_PREY).add(rattlesnake, Mice.ENTITY.get(), EntityType.SILVERFISH, EntityType.ENDERMITE);
        tag.apply(DesertAnimals.SNAKE_HUNTERS).add(roadrunner);
        tag.apply(DesertAnimals.TORTOISE_THREATS).add(EntityType.WOLF, EntityType.FOX, Predators.COYOTE.get(), Predators.BOBCAT.get(),
                Badgers.ENTITY.get(), NightCritters.RACCOON.get(), Raptors.EAGLE.get()).add(dogs);
        // Any wild raider knows what a rattle means, and so do rabbits.
        tag.apply(DesertAnimals.RATTLE_SCARES).addTag(Bears.SPRAY_REPELS).add(EntityType.RABBIT);
        // The small animals of the open ground keep out of a rattlesnake's way.
        for (var threats : List.of(Chipmunks.THREATS, PrairieDogs.THREATS)) {
            tag.apply(threats).add(rattlesnake);
        }
        // A roadrunner takes lizards and small snakes, too.
        tag.apply(Reptiles.THREATS).add(roadrunner);
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Bighorns keep to the rocky slopes below the snow and the badlands' ledges; mountain goats live above the trees.
        tag.apply(CragAnimals.BIGHORNS_SPAWN_IN).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST,
                Biomes.STONY_PEAKS, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
        tag.apply(CragAnimals.MOUNTAIN_GOATS_SPAWN_IN).add(Biomes.SNOWY_SLOPES, Biomes.JAGGED_PEAKS, Biomes.FROZEN_PEAKS, Biomes.STONY_PEAKS);
        // Marmots like a high meadow with flowers in it.
        tag.apply(CragAnimals.MARMOTS_SPAWN_IN).add(Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.WINDSWEPT_HILLS, Biomes.STONY_PEAKS);
        tag.apply(CragAnimals.SNOW_LEOPARDS_SPAWN_IN).add(Biomes.GROVE, Biomes.SNOWY_SLOPES, Biomes.JAGGED_PEAKS, Biomes.FROZEN_PEAKS);
        // Meerkats live in the desert and on the dry savanna, with the tortoises; roadrunners and rattlesnakes in the desert and
        // the badlands.
        tag.apply(DesertAnimals.MEERKATS_SPAWN_IN).add(Biomes.DESERT, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(DesertAnimals.TORTOISES_SPAWN_IN).add(Biomes.DESERT, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag.apply(DesertAnimals.ROADRUNNERS_SPAWN_IN).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);
        tag.apply(DesertAnimals.RATTLESNAKES_SPAWN_IN).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);
    }

    // --- Where they spawn

    /** One kind's place in the world: how often it comes up against the others there, and how many together. */
    private record Spawn(String name, TagKey<Biome> biomes, EntityType<?> type, int weight, int min, int max) {
        ResourceKey<BiomeModifier> key() {
            return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(name + "_spawns"));
        }
    }

    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        Stream.of(new Spawn("bighorn_sheep", CragAnimals.BIGHORNS_SPAWN_IN, CragAnimals.BIGHORN.get(), 5, 3, 5),
                new Spawn("mountain_goat", CragAnimals.MOUNTAIN_GOATS_SPAWN_IN, CragAnimals.MOUNTAIN_GOAT.get(), 5, 2, 4),
                new Spawn("marmot", CragAnimals.MARMOTS_SPAWN_IN, CragAnimals.MARMOT.get(), 4, 2, 4),
                new Spawn("snow_leopard", CragAnimals.SNOW_LEOPARDS_SPAWN_IN, CragAnimals.SNOW_LEOPARD.get(), 1, 1, 1),
                new Spawn("meerkat", DesertAnimals.MEERKATS_SPAWN_IN, DesertAnimals.MEERKAT.get(), 3, 3, 6),
                new Spawn("roadrunner", DesertAnimals.ROADRUNNERS_SPAWN_IN, DesertAnimals.ROADRUNNER.get(), 3, 1, 2),
                new Spawn("tortoise", DesertAnimals.TORTOISES_SPAWN_IN, DesertAnimals.TORTOISE.get(), 2, 1, 2),
                new Spawn("rattlesnake", DesertAnimals.RATTLESNAKES_SPAWN_IN, DesertAnimals.RATTLESNAKE.get(), 2, 1, 1))
                .forEach(spawn -> context.register(spawn.key(), BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(spawn.biomes), new MobSpawnSettings.SpawnerData(spawn.type, spawn.weight, spawn.min, spawn.max))));
    }

    // --- Loot

    /** What meerkats turn up in the sand, and what roadrunners bring to whoever feeds them. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(DesertAnimals.MEERKAT_DIGGING, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(16))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(14))
                    .add(LootItem.lootTableItem(Items.STICK).setWeight(12))
                    .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(12))
                    .add(LootItem.lootTableItem(Soils.EARTHWORM.get()).setWeight(12))
                    .add(LootItem.lootTableItem(Items.BEETROOT_SEEDS).setWeight(8))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(8)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.ARCHER_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.PRIZE_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.SKULL_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.EMERALD).setWeight(1))));
            output.accept(DesertAnimals.ROADRUNNER_GIFT, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.FEATHER).setWeight(18))
                    .add(LootItem.lootTableItem(Items.STRING).setWeight(14))
                    .add(LootItem.lootTableItem(Items.STICK).setWeight(10))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(10))
                    .add(LootItem.lootTableItem(DesertAnimals.SNAKE_RATTLE.get()).setWeight(10))
                    .add(LootItem.lootTableItem(Items.IRON_NUGGET).setWeight(8)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 4.0F))))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(6)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Items.TURTLE_SCUTE).setWeight(2))
                    .add(LootItem.lootTableItem(Items.EMERALD).setWeight(1))));
        }
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(CragAnimals.MOUNTAIN_GOAT_WOOL, new Compostable(0.3F), false);
    }

    static void marketValues(BiConsumer<Item, Integer> value) {
        // Mountain goat wool is all gathered by hand off the bushes, and dearer than qiviut for it; horns go to the horn makers.
        value.accept(CragAnimals.MOUNTAIN_GOAT_WOOL.get(), 16);
        value.accept(CragAnimals.BIGHORN_HORN.get(), 20);
        value.accept(CragAnimals.SHEPHERDS_HORN.get(), 45);
        // Snake venom goes to the doctors, and Antivenom to anyone off to the desert.
        value.accept(DesertAnimals.SNAKE_VENOM.get(), 25);
        value.accept(DesertAnimals.ANTIVENOM.get(), 45);
        value.accept(DesertAnimals.SNAKE_RATTLE.get(), 12);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        burrow(provider, "marmot_burrow", CragAnimals.MARMOT_BURROW.get());
        burrow(provider, "meerkat_burrow", DesertAnimals.MEERKAT_BURROW.get());
        var items = provider.itemModels();
        for (var item : List.of(CragAnimals.BIGHORN_HORN, CragAnimals.MOUNTAIN_GOAT_WOOL, DesertAnimals.SNAKE_RATTLE,
                DesertAnimals.SNAKE_VENOM, DesertAnimals.ANTIVENOM)) {
            items.basicItem(item.get());
        }
        // The horn is held up to the lips like a goat horn, by way of vanilla's own model.
        items.withExistingParent("shepherds_horn_blown", provider.mcLoc("item/tooting_goat_horn"))
                .texture("layer0", provider.modLoc("item/shepherds_horn"));
        items.withExistingParent("shepherds_horn", provider.mcLoc("item/goat_horn"))
                .texture("layer0", provider.modLoc("item/shepherds_horn"))
                .override().predicate(ReikosFarming.id("tooting"), 1.0F)
                .model(items.getExistingFile(provider.modLoc("item/shepherds_horn_blown"))).end();
        Stream.concat(CragAnimals.SPAWN_EGGS.stream(), DesertAnimals.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }

    /** A family burrow: a low heap, stepped up to a rim round a dark hole, sunk a little below it. */
    private static void burrow(BlockStateProvider provider, String name, Block block) {
        BlockModelBuilder model = provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/" + name + "_side"))
                .texture("side", provider.modLoc("block/" + name + "_side"))
                .texture("top", provider.modLoc("block/" + name + "_top"));
        box(model, 0, 0, 0, 16, 2, 16);
        box(model, 2, 2, 2, 14, BurrowBlock.TOP - 1, 14);
        // The rim, round the hole.
        float top = BurrowBlock.TOP;
        box(model, 3, top - 1, 3, 13, top, 5);
        box(model, 3, top - 1, 11, 13, top, 13);
        box(model, 3, top - 1, 5, 5, top, 11);
        box(model, 11, top - 1, 5, 13, top, 11);
        provider.simpleBlockWithItem(block, model);
    }

    /** A box with each face cut from its texture where it lies in the block. */
    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((face, uvs) -> {
            if (face == Direction.UP) {
                uvs.texture("#top").uvs(x1, z1, x2, z2);
            } else if (face == Direction.DOWN) {
                uvs.texture("#side").uvs(x1, z1, x2, z2);
            } else if (face.getAxis() == Direction.Axis.Z) {
                uvs.texture("#side").uvs(x1, 16 - y2, x2, 16 - y1);
            } else {
                uvs.texture("#side").uvs(z1, 16 - y2, z2, 16 - y1);
            }
        }).end();
    }
}
