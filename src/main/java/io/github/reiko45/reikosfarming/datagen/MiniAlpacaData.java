package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags, models and loot for mini cows, goats and pigs (the Wicker Carrier, what a mini pig roots up) and alpacas
 * (Alpaca Fiber spun into Alpaca Yarn and woven into cloth). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}, and data generation runs
 * {@link Loot}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class MiniAlpacaData extends RecipeProvider {
    private MiniAlpacaData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Wicker Carrier: a little basket of willow withies with a string latch on its lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, MiniAnimals.WICKER_CARRIER.get())
                .pattern("WSW")
                .pattern("W W")
                .pattern("WWW")
                .define('W', Basketry.WILLOW_WITHY.get())
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_willow_withy", has(Basketry.WILLOW_WITHY.get()))
                .save(output);
        // Alpaca fiber is fine and long: one spins into two Alpaca Yarn, keeping its shade (or its dye).
        Item fiber = Alpacas.ALPACA_FIBER.get();
        output.accept(ReikosFarming.id("spinning/alpaca_yarn"), new SpinningRecipe(Ingredient.of(fiber), 1,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.ALPACA_YARN.get(), Alpacas.YARN_PER_FIBER)), null);
        // Two weave into a Woolen Cloth on the Weaving Loom, like llama fiber.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_alpaca_fiber"), new WeavingRecipe(Ingredient.of(fiber),
                Alpacas.FIBER_PER_CLOTH, WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Alpacas eat wheat and hay (and barley, where it grows).
        tag.apply(Alpacas.FOOD).add(Items.WHEAT, Items.HAY_BLOCK).addOptionalTag(common("crops/barley"));
        // Alpaca Fiber takes dye in the Dye Vat and keeps in Produce Crates, like llama fiber.
        tag.apply(Dyeing.VAT_DYEABLE).add(Alpacas.ALPACA_FIBER.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Alpacas.ALPACA_FIBER.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What a mini pig roots up into bare dirt.
        tag.apply(MiniAnimals.ROOTABLE).add(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> cow = MiniAnimals.MINI_COW.get();
        EntityType<?> goat = MiniAnimals.MINI_GOAT.get();
        EntityType<?> pig = MiniAnimals.MINI_PIG.get();
        EntityType<?> alpaca = Alpacas.ENTITY.get();
        // Minis and alpacas are farm stock: fed at troughs, herded by the dog, cared for, grazing paddocks, leaving manure and
        // riding in a livestock trailer. Mini cows and goats go to the Milking Machine; alpacas to the Shearing Station.
        for (EntityType<?> animal : new EntityType<?>[] {cow, goat, pig, alpaca}) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(animal);
            tag.apply(FarmDogs.HERDS).add(animal);
            tag.apply(AnimalCare.CARED_FOR).add(animal);
            tag.apply(Composting.MAKES_MANURE).add(animal);
            tag.apply(RotationalGrazing.GRAZERS).add(animal);
            tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(animal);
        }
        tag.apply(MilkingParlor.MILKS).add(cow, goat);
        tag.apply(Shearing.SHEARS).add(alpaca);
        // Small enough to pick up and carry in a Wicker Carrier.
        tag.apply(MiniAnimals.CARRIABLE).add(cow, goat, pig);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var egg : MiniAnimals.SPAWN_EGGS) {
            items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }
        items.withExistingParent(Alpacas.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        // Alpaca Fiber, tinted its shade (or its dye) on layer 0.
        items.basicItem(Alpacas.ALPACA_FIBER.get());
        // The Wicker Carrier, with an animal peeping out of it when full.
        ItemModelBuilder full = items.getBuilder("wicker_carrier_full")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/wicker_carrier_full"));
        items.basicItem(MiniAnimals.WICKER_CARRIER.get())
                .override().predicate(ReikosFarming.id("full"), 1.0F).model(full).end();
    }

    // --- Loot

    /**
     * What a mini pig roots up now and then as it turns over the grass: mostly seeds and the odd potato, carrot or mushroom, a
     * flint or a bone. Packs can change it by overriding this loot table.
     */
    record Loot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(MiniAnimals.ROOTING_FINDS, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.WHEAT_SEEDS).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.BEETROOT_SEEDS).setWeight(5))
                    .add(LootItem.lootTableItem(Items.POTATO).setWeight(4))
                    .add(LootItem.lootTableItem(Items.CARROT).setWeight(4))
                    .add(LootItem.lootTableItem(Items.BROWN_MUSHROOM).setWeight(3))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(4))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(3))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(1))));
        }
    }
}
