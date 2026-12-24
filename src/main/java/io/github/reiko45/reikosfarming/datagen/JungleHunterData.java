package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.curing.Curing;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.jungle.MacawEntity;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import java.util.Map;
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
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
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
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.data.DataMapProvider;

/**
 * Recipes, tags, loot and models for the jungle's animals (monkeys, toucans, macaws, sloths and the Fruit Table) and the small hunters
 * (weasels, wolverines and red pandas). Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items},
 * {@link #blocks}, {@link #entities}, {@link #dataMaps} and {@link #models}, and {@link Finds} writes what a wolverine digs up. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 */
final class JungleHunterData extends RecipeProvider {
    /** HarvestCraft's fruit trees: {@code pamhc2trees:pam<fruit>} hangs on them, and {@code <fruit>item} plants {@code <fruit>_sapling}. */
    private static final List<String> HARVESTCRAFT_FRUITS = List.of("apple", "apricot", "avocado", "breadfruit", "cherry", "dragonfruit",
            "durian", "fig", "gooseberry", "grapefruit", "guava", "jackfruit", "lemon", "lime", "lychee", "mango", "olive", "orange",
            "papaya", "passionfruit", "pawpaw", "peach", "pear", "persimmon", "plum", "pomegranate", "rambutan", "soursop", "starfruit",
            "tamarind", "banana", "coconut", "date");
    /** Its berry crops, by what's between "pam" and "crop" in their names. */
    private static final List<String> HARVESTCRAFT_BERRIES = List.of("blackberry", "raspberry", "blueberry", "elderberry", "huckleberry",
            "mulberry", "strawberry", "cantaloupe", "grape", "kiwi", "pineapple");
    /** The dye in each macaw's feather. */
    private static final Map<MacawEntity.Kind, Item> DYES = Map.of(MacawEntity.Kind.SCARLET, Items.RED_DYE,
            MacawEntity.Kind.BLUE_AND_GOLD, Items.LIGHT_BLUE_DYE, MacawEntity.Kind.HYACINTH, Items.BLUE_DYE,
            MacawEntity.Kind.MILITARY, Items.LIME_DYE);

    private JungleHunterData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Fruit Table: split bamboo on four bamboo legs, with a big leaf for a cloth.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Jungles.FRUIT_TABLE_ITEM.get())
                .pattern(" L ")
                .pattern("SSS")
                .pattern("B B")
                .define('L', ItemTags.LEAVES)
                .define('S', Items.BAMBOO_SLAB)
                .define('B', Items.BAMBOO)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output);
        // A macaw's feather is bright enough to make dye of.
        for (MacawEntity.Kind kind : MacawEntity.Kind.values()) {
            Item feather = Jungles.MACAW_FEATHERS.get(kind).get();
            Item dye = DYES.get(kind);
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, dye, 2)
                    .requires(feather)
                    .group(BuiltInRegistries.ITEM.getKey(dye).getPath())
                    .unlockedBy("has_feather", has(feather))
                    .save(output, ReikosFarming.id(BuiltInRegistries.ITEM.getKey(dye).getPath() + "_from_" + kind.getSerializedName()
                            + "_macaw_feather"));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The fruit monkeys and toucans eat: any fruit or berry, citrus, and cocoa for the sweet pulp round the beans.
        tag.apply(Jungles.FRUIT).addTag(Distilling.MASH_FRUITS).addTag(Cocktails.CITRUS).add(Items.COCOA_BEANS);
        // What goes on a Fruit Table: that, and nuts for the macaws.
        tag.apply(Jungles.FRUIT_TABLE_FOOD).addTag(Jungles.FRUIT).addTag(Squirrels.FOOD);
        // Macaw feathers do for any feather, and look very fine on a hat.
        var feathers = tag.apply(Jungles.MACAW_FEATHER);
        Jungles.MACAW_FEATHERS.values().forEach(feather -> feathers.add(feather.get()));
        tag.apply(Tags.Items.FEATHERS).addTag(Jungles.MACAW_FEATHER);
        tag.apply(Peafowl.PLUMES).addTag(Jungles.MACAW_FEATHER);
        tag.apply(Jungles.SLOTH_FOOD).addTag(ItemTags.LEAVES).add(Items.VINE);
        // The small hunters: eggs, chicken and rabbit for a weasel, any meat for a wolverine (off the rack too), bamboo for a red panda.
        tag.apply(SmallHunters.WEASEL_FOOD).addTag(Tags.Items.EGGS).add(Items.CHICKEN, Items.RABBIT);
        var meat = tag.apply(SmallHunters.WOLVERINE_FOOD).addTag(ItemTags.MEAT).addTag(Tags.Items.FOODS_RAW_MEAT)
                .addTag(Tags.Items.FOODS_COOKED_MEAT).addTag(Curing.CURED_MEATS);
        for (String jerky : List.of("beef", "chicken", "mutton", "pork", "rabbit", "fish")) {
            meat.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, jerky + "jerkyitem"));
        }
        tag.apply(SmallHunters.RED_PANDA_FOOD).add(Items.BAMBOO, BambooGrove.BAMBOO_SHOOT.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // The plants monkeys pick: berry bushes and hedges, strawberries, vines, potted citrus and bananas, cocoa, and HarvestCraft's
        // fruit trees and berry crops.
        var plants = tag.apply(Jungles.FRUIT_PLANTS);
        plants.add(Blocks.SWEET_BERRY_BUSH, Blocks.COCOA, GreenhouseFruits.STRAWBERRY_PLANT.get(), Sericulture.MULBERRY_BUSH.get(),
                Vineyard.GRAPE_TRELLIS.get(), BambooGrove.BAMBOO_TRELLIS.get(), GreenhouseFruits.CITRUS_POT.get(),
                GreenhouseFruits.POTTED_BANANA_PLANT.get());
        plants.addTag(Hedgerows.HEDGES_TAG);
        for (String fruit : HARVESTCRAFT_FRUITS) {
            plants.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "pam" + fruit));
        }
        for (String berry : HARVESTCRAFT_BERRIES) {
            plants.addOptional(ResourceLocation.fromNamespaceAndPath("pamhc2crops", "pam" + berry + "crop"));
        }
        tag.apply(Jungles.SLOTH_PERCHES).addTag(BlockTags.LEAVES).addTag(BlockTags.LOGS);
        tag.apply(Jungles.CLAY_LICKS).add(Blocks.CLAY, Blocks.MUD).addTag(BlockTags.TERRACOTTA);
        tag.apply(SmallHunters.WEASEL_HOMES).add(Woodlot.FIREWOOD_PILE.get());
        tag.apply(SmallHunters.WOLVERINE_RAIDS).add(Drying.DRYING_RACK.get(), Curing.CURING_RACK.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Jungles.FRUIT_TABLE.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> monkey = Jungles.MONKEY.get();
        EntityType<?> weasel = SmallHunters.WEASEL.get();
        EntityType<?> wolverine = SmallHunters.WOLVERINE.get();
        // What sends the jungle's animals (and red pandas) up a tree: dogs, wolves, wild cats, bears, alligators and eagles.
        for (var threats : List.of(Jungles.THREATS, SmallHunters.RED_PANDA_THREATS)) {
            tag.apply(threats).add(EntityType.WOLF, EntityType.OCELOT, FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(),
                    HerdingDogs.CORGI.get(), Predators.COYOTE.get(), Predators.BOBCAT.get(), Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(),
                    Alligators.ENTITY.get(), Raptors.EAGLE.get(), wolverine);
        }
        // What a macaw calls out about: whatever comes to a farm for the crops, the birds or the stores.
        tag.apply(Jungles.MACAW_ALARMS).add(EntityType.FOX, NightCritters.RACCOON.get(), NightCritters.SKUNK.get(),
                NightCritters.OPOSSUM.get(), Badgers.ENTITY.get(), WildBoars.ENTITY.get(), Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(),
                Predators.COYOTE.get(), Predators.BOBCAT.get(), monkey, weasel, wolverine);
        tag.apply(SmallHunters.WEASEL_PREY).add(Mice.ENTITY.get(), EntityType.RABBIT);
        // A wolverine backs down from nothing, and everything backs down from it.
        tag.apply(SmallHunters.WOLVERINE_SEES_OFF).add(Predators.COYOTE.get(), Predators.BOBCAT.get(), EntityType.WOLF, EntityType.FOX,
                Bears.BLACK_BEAR.get(), Bears.GRIZZLY_BEAR.get(), EntityType.POLAR_BEAR, NightCritters.RACCOON.get(), WildBoars.ENTITY.get());
        // The Farm Dog sees monkeys off the fruit. It leaves weasels be, as it does a barn cat, and thinks better of a wolverine.
        tag.apply(FarmDogs.CHASES).add(monkey);
        tag.apply(Bears.SPRAY_REPELS).add(monkey, wolverine);
        // The small animals keep clear of them.
        for (var threats : List.of(Squirrels.THREATS, Chipmunks.THREATS)) {
            tag.apply(threats).add(weasel, wolverine);
        }
        tag.apply(Beavers.THREATS).add(wolverine);
        tag.apply(Songbirds.PREDATORS).add(weasel);
        // A young monkey or a red panda goes in a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(SmallHunters.RED_PANDA.get(), monkey);
    }

    // --- Data maps

    /** What comes up from the seeds a toucan drops: an apple's tree is an oak, and HarvestCraft's fruits grow their own. */
    static void dataMaps(DataMapProvider.Builder<Squirrels.Sprout, Item> sprouts) {
        sprouts.add(BuiltInRegistries.ITEM.wrapAsHolder(Items.APPLE), new Squirrels.Sprout(Blocks.OAK_SAPLING), false);
        sprouts.add(BuiltInRegistries.ITEM.wrapAsHolder(Items.COCOA_BEANS), new Squirrels.Sprout(Blocks.JUNGLE_SAPLING), false);
        sprouts.add(Sericulture.MULBERRIES, new Squirrels.Sprout(Sericulture.MULBERRY_BUSH.get()), false);
        for (String fruit : HARVESTCRAFT_FRUITS) {
            Block sapling = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, fruit + "_sapling"));
            ResourceLocation item = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, fruit + "item");
            if (sapling != Blocks.AIR && BuiltInRegistries.ITEM.containsKey(item)) {
                sprouts.add(item, new Squirrels.Sprout(sapling), false, new ModLoadedCondition(HarvestCraftCompat.TREES));
            }
        }
    }

    // --- Loot

    /** What a wolverine that's staying with somebody digs up for them: old bones and antlers, now and then something better. */
    record Finds(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(SmallHunters.FINDS, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(Deer.SHED_ANTLER.get()).setWeight(4))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(3))
                    .add(LootItem.lootTableItem(MushroomFarm.BLACK_TRUFFLE.get()).setWeight(2))
                    .add(LootItem.lootTableItem(Items.RAW_IRON).setWeight(2))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(2)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))));
        }
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        fruitTable(provider);
        var items = provider.itemModels();
        for (var eggs : List.of(Jungles.SPAWN_EGGS, SmallHunters.SPAWN_EGGS)) {
            for (var egg : eggs) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
        }
        Jungles.MACAW_FEATHERS.values().forEach(feather -> items.basicItem(feather.get()));
    }

    /**
     * The Fruit Table: a slatted top with a leaf laid on it, a cane rail round it to keep the fruit on, and four cane legs with a rung
     * between each pair.
     */
    private static void fruitTable(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("fruit_table")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/fruit_table_cane"))
                .texture("top", provider.modLoc("block/fruit_table_top"))
                .texture("cane", provider.modLoc("block/fruit_table_cane"))
                .texture("rail", provider.modLoc("block/fruit_table_rail"));
        model.element().from(1, 9, 1).to(15, 10.5F, 15)
                .face(Direction.UP).texture("#top").uvs(1, 1, 15, 15).end()
                .face(Direction.DOWN).texture("#rail").uvs(1, 1, 15, 15).end().end();
        // The rail: its canes cross at the corners, and stick out a little past them.
        rail(model, 0, 9, 0.25F, 16, 11, 1.75F);
        rail(model, 0, 9, 14.25F, 16, 11, 15.75F);
        rail(model, 0.25F, 9.25F, 0, 1.75F, 10.75F, 16);
        rail(model, 14.25F, 9.25F, 0, 15.75F, 10.75F, 16);
        for (int x : new int[] {1, 13}) {
            for (int z : new int[] {1, 13}) {
                leg(model, x, 0, z, 9);
                // The joint partway up.
                model.element().from(x - 0.2F, 5, z - 0.2F).to(x + 2.2F, 5.6F, z + 2.2F)
                        .allFaces((side, face) -> face.texture("#cane").uvs(0, 3, 2, 4)).end();
            }
        }
        // The rungs.
        rail(model, 3, 3, 1.5F, 13, 4, 2.5F);
        rail(model, 3, 3, 13.5F, 13, 4, 14.5F);
        rail(model, 1.5F, 2, 3, 2.5F, 3, 13);
        rail(model, 13.5F, 2, 3, 14.5F, 3, 13);
        provider.simpleBlock(Jungles.FRUIT_TABLE.get(), model);
        provider.simpleBlockItem(Jungles.FRUIT_TABLE.get(), model);
    }

    /** An upright cane two pixels thick. */
    private static void leg(BlockModelBuilder model, float x, float y, float z, float height) {
        model.element().from(x, y, z).to(x + 2, y + height, z + 2).allFaces((side, face) -> {
            if (side.getAxis() == Direction.Axis.Y) {
                face.texture("#cane").uvs(0, 3, 2, 5);
            } else {
                face.texture("#cane").uvs(2, 16 - y - height, 4, 16 - y);
            }
        }).end();
    }

    /** A cane lying along x or z, whichever it's longer in, its grain running along it. */
    private static void rail(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        boolean alongX = x2 - x1 > z2 - z1;
        float length = alongX ? x2 - x1 : z2 - z1;
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
            boolean end = side.getAxis() == (alongX ? Direction.Axis.X : Direction.Axis.Z);
            boolean flat = side.getAxis() == Direction.Axis.Y;
            if (end) {
                face.texture("#rail").uvs(0, 4, 2, 6);
            } else if (flat && !alongX) {
                face.texture("#cane").uvs(4, 0, 6, length);
            } else {
                face.texture("#rail").uvs(0, 4, length, 6);
            }
        }).end();
    }
}
