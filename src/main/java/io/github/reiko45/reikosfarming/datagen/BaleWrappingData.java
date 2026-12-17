package io.github.reiko45.reikosfarming.datagen;

import com.reiko.cars.registry.ModItems;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.tractor.BaleWrapItem;
import io.github.reiko45.reikosfarming.tractor.BaleWrapping;
import io.github.reiko45.reikosfarming.tractor.FermentingBaleBlock;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.WrapColor;
import io.github.reiko45.reikosfarming.tractor.WrappedBaleBlock;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;

/**
 * Recipes, tags, models, loot and data maps for haylage: the Bale Wrapper and Bale Stacker, the rolls of Bale Wrap and the wrapped
 * bales. Kept apart from the providers so they stay readable. (It's a recipe provider only to share its helpers; it's never run on
 * its own.)
 */
final class BaleWrappingData extends RecipeProvider {
    private BaleWrappingData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Bale Wrapper: a piston to swing the arm, iron-bar rollers either side of a stone turntable, on two of Reiko's Car Mod's
        // tires.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BaleWrapping.BALE_WRAPPER.get())
                .pattern("IPI")
                .pattern("BSB")
                .pattern("T T")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
                .define('B', Items.IRON_BARS)
                .define('S', Items.SMOOTH_STONE_SLAB)
                .define('T', ModItems.TIRE.get())
                .unlockedBy("has_baler", has(HayBaling.BALER.get()))
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .save(output);
        // A Bale Stacker: iron posts for the stack to stand against, a slatted bed with a piston to tip it, on two tires.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, BaleWrapping.BALE_STACKER.get())
                .pattern("I I")
                .pattern("BPB")
                .pattern("T T")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.IRON_BARS)
                .define('P', Items.PISTON)
                .define('T', ModItems.TIRE.get())
                .unlockedBy("has_baler", has(HayBaling.BALER.get()))
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .save(output);
        // A roll of Bale Wrap: paper waxed airtight, white as it comes, or dyed black, green or pink.
        for (WrapColor color : WrapColor.values()) {
            BaleWrapItem roll = BaleWrapping.WRAPS.get(color).get();
            ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, roll);
            if (color != WrapColor.WHITE) {
                builder.pattern(" D ").define('D', dye(color));
            }
            builder.pattern("PWP")
                    .define('P', Items.PAPER)
                    .define('W', BaleWrapping.BALE_WRAP_WAXES)
                    .unlockedBy("has_paper", has(Items.PAPER))
                    .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                    .save(output);
        }
    }

    private static TagKey<Item> dye(WrapColor color) {
        return switch (color) {
            case WHITE -> DyeColor.WHITE.getTag();
            case BLACK -> DyeColor.BLACK.getTag();
            case GREEN -> DyeColor.GREEN.getTag();
            case PINK -> DyeColor.PINK.getTag();
        };
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(BaleWrapping.WRAPPABLE_BALES).add(Items.HAY_BLOCK);
        BaleWrapping.WRAPS.values().forEach(roll -> tag.apply(BaleWrapping.BALE_WRAPS).add(roll.get()));
        tag.apply(BaleWrapping.BALE_WRAP_WAXES).add(BeeProducts.BEESWAX.get(), Items.HONEYCOMB, Items.SLIME_BALL);
        // Haylage is a hay bale too, wherever hay bales feed animals, and worth more there.
        tag.apply(BaleWrapping.HAYLAGE_BALES).add(BaleWrapping.HAYLAGE_BALE_ITEM.get());
        tag.apply(HayBaling.HAY_BALES).addTag(BaleWrapping.HAYLAGE_BALES);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BaleWrapping.WRAPPABLE_BLOCKS).add(Blocks.HAY_BLOCK);
        tag.apply(BaleWrapping.STACKER_BALES).add(Blocks.HAY_BLOCK, HarvestDecor.STRAW_BALE.get(), BaleWrapping.WRAPPED_BALE.get(),
                BaleWrapping.HAYLAGE_BALE.get());
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(BaleWrapping.WRAPPED_BALE.get(), BaleWrapping.HAYLAGE_BALE.get());
    }

    // --- Loot

    /** A wrapped bale drops itself, keeping the colour of its wrap and (while it ferments) how far it's got. */
    static void loot(BiConsumer<Block, LootTable.Builder> add) {
        FermentingBaleBlock wrapped = BaleWrapping.WRAPPED_BALE.get();
        add.accept(wrapped, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(ExplosionCondition.survivesExplosion())
                .add(LootItem.lootTableItem(wrapped)
                        .apply(CopyBlockState.copyState(wrapped).copy(WrappedBaleBlock.WRAP).copy(FermentingBaleBlock.AGE)))));
        WrappedBaleBlock haylage = BaleWrapping.HAYLAGE_BALE.get();
        add.accept(haylage, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(ExplosionCondition.survivesExplosion())
                .add(LootItem.lootTableItem(haylage).apply(CopyBlockState.copyState(haylage).copy(WrappedBaleBlock.WRAP)))));
    }

    // --- Data maps

    /** Wrapped bales and haylage compost like hay bales. */
    static void dataMaps(DataMapProvider.Builder<Compostable, Item> compostables) {
        compostables.add(BaleWrapping.WRAPPED_BALE_ITEM, new Compostable(0.85F), false);
        compostables.add(BaleWrapping.HAYLAGE_BALE_ITEM, new Compostable(0.85F), false);
    }

    // --- Models

    /**
     * Wrapped bales: a block of film, tinted the colour of the wrap (tint 0), the same however far it's fermented. A Haylage Bale has
     * a farmer's spray-painted tick on top, to tell it's ready.
     */
    static void models(BlockStateProvider provider) {
        ModelFile wrapped = bale(provider, "wrapped_bale", false);
        ModelFile haylage = bale(provider, "haylage_bale", true);
        provider.getVariantBuilder(BaleWrapping.WRAPPED_BALE.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(wrapped).build());
        provider.getVariantBuilder(BaleWrapping.HAYLAGE_BALE.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(haylage).build());
        provider.itemModels().withExistingParent("wrapped_bale", ReikosFarming.id("block/wrapped_bale"));
        provider.itemModels().withExistingParent("haylage_bale", ReikosFarming.id("block/haylage_bale"));

        // The rolls: the film (layer 0, tinted) round a cardboard core (layer 1).
        for (WrapColor color : WrapColor.values()) {
            provider.itemModels().withExistingParent(BaleWrapping.WRAPS.get(color).getId().getPath(), provider.mcLoc("item/generated"))
                    .texture("layer0", ReikosFarming.id("item/bale_wrap"))
                    .texture("layer1", ReikosFarming.id("item/bale_wrap_core"));
        }
        provider.itemModels().basicItem(BaleWrapping.BALE_WRAPPER.get());
        provider.itemModels().basicItem(BaleWrapping.BALE_STACKER.get());
    }

    private static ModelFile bale(BlockStateProvider provider, String name, boolean marked) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", ReikosFarming.id("block/wrapped_bale_side"))
                .texture("side", ReikosFarming.id("block/wrapped_bale_side"))
                .texture("end", ReikosFarming.id("block/wrapped_bale_top"));
        model.element().from(0, 0, 0).to(16, 16, 16)
                .allFaces((face, builder) -> builder.texture(face.getAxis() == Direction.Axis.Y ? "#end" : "#side").cullface(face).tintindex(0))
                .end();
        if (marked) {
            model.renderType("cutout").texture("mark", ReikosFarming.id("block/haylage_bale_mark"));
            model.element().from(0, 16, 0).to(16, 16, 16)
                    .face(Direction.UP).texture("#mark").cullface(Direction.UP).end()
                    .end();
        }
        return model;
    }
}
