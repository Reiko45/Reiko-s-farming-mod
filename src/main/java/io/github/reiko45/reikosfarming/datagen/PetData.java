package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.wildcat.WildCats;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, loot and models for the pet breeds of dog ({@link PetDogs}) and cat ({@link PetCats}). They have no spawns: they don't live in
 * the wild. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class PetData extends RecipeProvider {
    private PetData() {
        super(null, null);
    }

    /** All of them, and none of them leaves anything behind. */
    static Stream<EntityType<?>> animals() {
        return Stream.of(dogs(), cats()).flatMap(Stream::of);
    }

    private static EntityType<?>[] dogs() {
        return PetDogs.BREEDS.stream().map(breed -> breed.get()).toArray(EntityType<?>[]::new);
    }

    private static EntityType<?>[] cats() {
        return PetCats.BREEDS.stream().map(breed -> breed.get()).toArray(EntityType<?>[]::new);
    }

    // --- Recipes

    /** The Ball and the Dog Sled. (The Cat Sweater is knitted: see {@link ModRecipeProvider}.) */
    static void recipes(RecipeOutput output) {
        // Two Balls: wool, stitched up tight in leather.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, PetDogs.BALL.get(), 2)
                .requires(ItemTags.WOOL)
                .requires(Items.LEATHER)
                .unlockedBy("has_leather", has(Items.LEATHER))
                .save(output);
        // The Dog Sled: a frame of bent sticks with a basket in it, a line out in front, and iron-shod runners.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, PetDogs.DOG_SLED_ITEM.get())
                .pattern("LSS")
                .pattern("SCS")
                .pattern("I I")
                .define('L', Items.LEAD)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_lead", has(Items.LEAD))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Whatever warms you to your boots.
        tag.apply(PetDogs.KEG_DRINKS).addTag(Distilling.SPIRITS).addTag(Liqueurs.LIQUEURS)
                .addTag(TeaAndCoffee.COFFEE_DRINKS).addTag(TeaAndCoffee.TEA_DRINKS).add(ChocolateMaking.HOT_COCOA.get());
        tag.apply(Geese.DOWN).add(PetCats.CAT_FLUFF.get());
        tag.apply(ItemTags.DYEABLE).add(PetCats.CAT_SWEATER.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?>[] dogs = dogs();
        EntityType<?>[] cats = cats();
        tag.apply(PetDogs.PULLS_SLED).add(PetDogs.HUSKY.get(), PetDogs.SAINT_BERNARD.get(), PetDogs.GERMAN_SHEPHERD.get(), WorkingDogs.GREAT_PYRENEES.get());
        // Snow is what these two are for. Broad runners carry the sled over it.
        tag.apply(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS).add(PetDogs.HUSKY.get(), PetDogs.SAINT_BERNARD.get(), PetDogs.DOG_SLED.get());
        tag.apply(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES).add(PetDogs.HUSKY.get(), PetDogs.SAINT_BERNARD.get());
        // Small enough to go in a basket.
        tag.apply(MiniAnimals.CARRIABLE).add(cats).add(PetDogs.PUG.get(), PetDogs.DACHSHUND.get());
        tag.apply(WildCats.PLAYS_WITH_LURE).add(cats);
        // Whatever keeps clear of a Farm Dog keeps clear of these.
        for (var threats : List.of(ArcticLife.HARE_THREATS, Beavers.THREATS, BigReptiles.THREATS, Chipmunks.THREATS, GameBirds.FLUSHES, Hedgehogs.THREATS,
                Jungles.THREATS, CragAnimals.MARMOT_THREATS, Marsupials.THREATS, DesertAnimals.MEERKAT_THREATS, NightCritters.THREATS, Otters.THREATS,
                Porcupines.THREATS, PrairieDogs.THREATS, Predators.THREATS, SmallHunters.RED_PANDA_THREATS, DesertAnimals.ROADRUNNER_THREATS, Shores.THREATS,
                Squirrels.THREATS, DesertAnimals.TORTOISE_THREATS)) {
            tag.apply(threats).add(dogs);
        }
        // And whatever keeps clear of any other cat, keeps clear of these.
        for (var threats : List.of(NightCritters.THREATS, Swans.AFRAID_OF_SWANS, DesertAnimals.ROADRUNNER_THREATS, Hedgehogs.THREATS, Chipmunks.THREATS, Squirrels.THREATS,
                DesertAnimals.MEERKAT_THREATS, GameBirds.FLUSHES, Songbirds.PREDATORS, CragAnimals.MARMOT_THREATS, Swans.POND_PREDATORS, BigReptiles.THREATS,
                PrairieDogs.THREATS, Reptiles.THREATS)) {
            tag.apply(threats).add(cats);
        }
    }

    // --- What a Scottish Fold finds you in the night

    record Presents(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(PetCats.FOLD_GIFTS, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.PHANTOM_MEMBRANE).setWeight(12)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.STRING).setWeight(12)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F))))
                    .add(LootItem.lootTableItem(Items.FEATHER).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F))))
                    .add(LootItem.lootTableItem(Items.SALMON).setWeight(10))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 5.0F))))
                    .add(LootItem.lootTableItem(Items.LAPIS_LAZULI).setWeight(8)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .add(LootItem.lootTableItem(PetDogs.BALL.get()).setWeight(6)) // so that's where it went
                    .add(LootItem.lootTableItem(Items.RABBIT_FOOT).setWeight(5))
                    .add(LootItem.lootTableItem(Items.ENDER_PEARL).setWeight(4))
                    .add(LootItem.lootTableItem(Items.EMERALD).setWeight(4))));
        }
    }

    // --- Data maps

    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(PetCats.CAT_FLUFF, new Compostable(0.3F), false);
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void market(BiConsumer<Item, Integer> worth) {
        worth.accept(PetCats.CAT_FLUFF.get(), 25);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var item : List.of(PetDogs.BALL, PetDogs.DOG_SLED_ITEM, PetCats.CAT_FLUFF, PetCats.CAT_SWEATER)) {
            items.basicItem(item.get());
        }
        Stream.concat(PetDogs.SPAWN_EGGS.stream(), PetCats.SPAWN_EGGS.stream()).forEach(egg ->
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
    }
}
