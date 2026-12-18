package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.vet.Vet;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the vet station: the Vet Bench, the Stethoscope and the vet's supplies, and what wounds an
 * animal. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #damageTypes} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class VetData extends RecipeProvider {
    private VetData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Vet Bench: a wool-padded top on an iron-braced table, with a chest for the medicine cabinet.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Vet.VET_BENCH_ITEM.get())
                .pattern("WWW")
                .pattern("ICI")
                .pattern("P P")
                .define('W', Items.WHITE_WOOL)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_animal_tonic", has(AnimalCare.ANIMAL_TONIC.get()))
                .save(output);
        // A Stethoscope: two earpieces and a tube of string, down to an iron chest piece.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Vet.STETHOSCOPE.get())
                .pattern("S S")
                .pattern(" S ")
                .pattern(" I ")
                .define('S', Tags.Items.STRINGS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .save(output);
        // Four Bandages: two cloths, torn into strips, with honey to keep a wound clean (the bottle comes back).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Vet.BANDAGE.get(), 4)
                .requires(Textiles.CLOTH_TAG)
                .requires(Textiles.CLOTH_TAG)
                .requires(Items.HONEY_BOTTLE)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output);
        // A Splint: two sticks bound with a bandage.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Vet.SPLINT.get())
                .requires(Items.STICK, 2)
                .requires(Vet.BANDAGE.get())
                .unlockedBy("has_bandage", has(Vet.BANDAGE.get()))
                .save(output);
        // A Dewormer: wormwood (fresh or dried) and pumpkin seeds, the old cures for worms, in a bottle.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Vet.DEWORMER.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(Ingredient.of(FortifiedWines.WORMWOOD.get(), FortifiedWines.DRIED_WORMWOOD.get()))
                .requires(Items.PUMPKIN_SEEDS)
                .unlockedBy("has_wormwood", has(FortifiedWines.WORMWOOD.get()))
                .save(output);
        // Two Animal Vaccines: an Animal Tonic with a fermented spider eye to weaken what makes animals sick, shared between two
        // bottles (the tonic's own bottle comes back).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Vet.ANIMAL_VACCINE.get(), 2)
                .requires(AnimalCare.ANIMAL_TONIC.get())
                .requires(Items.FERMENTED_SPIDER_EYE)
                .requires(Items.GLASS_BOTTLE, 2)
                .unlockedBy("has_animal_tonic", has(AnimalCare.ANIMAL_TONIC.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(Vet.BANDAGES).add(Vet.BANDAGE.get());
        tag.apply(Vet.SPLINTS).add(Vet.SPLINT.get());
        tag.apply(Vet.DEWORMERS).add(Vet.DEWORMER.get());
        tag.apply(Vet.VACCINES).add(Vet.ANIMAL_VACCINE.get());
        // The cabinet holds the supplies, animal medicine (the Animal Tonic and the Herbal Remedy) and brushes for ticks.
        tag.apply(Vet.VET_SUPPLIES).addTag(Vet.BANDAGES).addTag(Vet.SPLINTS).addTag(Vet.DEWORMERS).addTag(Vet.VACCINES)
                .addTag(AnimalCare.MEDICINE).addTag(AnimalCare.BRUSHES);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Vet.VET_BENCH.get());
    }

    static void damageTypes(Function<TagKey<DamageType>, TagsProvider.TagAppender<DamageType>> tag) {
        // What wounds a farm animal hit hard enough: teeth and claws, blows, arrows, tridents and other things thrown, stings and
        // blasts. (Falls lame it instead; prickles and burns are too slight to wound.)
        tag.apply(Vet.WOUNDING).add(DamageTypes.MOB_ATTACK, DamageTypes.MOB_ATTACK_NO_AGGRO, DamageTypes.PLAYER_ATTACK,
                DamageTypes.ARROW, DamageTypes.TRIDENT, DamageTypes.MOB_PROJECTILE, DamageTypes.THROWN, DamageTypes.STING,
                DamageTypes.EXPLOSION, DamageTypes.PLAYER_EXPLOSION);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        items.basicItem(Vet.STETHOSCOPE.get());
        items.basicItem(Vet.BANDAGE.get());
        items.basicItem(Vet.SPLINT.get());
        items.basicItem(Vet.DEWORMER.get());
        items.basicItem(Vet.ANIMAL_VACCINE.get());
        vetBench(provider);
    }

    /**
     * The Vet Bench, facing north: a birch table on four legs with a shelf below (two bottles on it), its top padded at the
     * front, a white medicine cabinet with a red cross at the back left, and a rolled bandage at the back right.
     */
    private static void vetBench(BlockStateProvider provider) {
        ResourceLocation wood = provider.mcLoc("block/birch_planks");
        BlockModelBuilder bench = provider.models().getBuilder("block/vet_bench")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", wood)
                .texture("wood", wood)
                .texture("top", provider.modLoc("block/vet_bench_top"))
                .texture("cabinet", provider.modLoc("block/vet_bench_cabinet"));
        // The table: its top (padded where the animal's looked over), legs and shelf.
        bench.element().from(0, 12, 0).to(16, 15, 16).allFaces((side, face) -> {
            switch (side) {
                case UP -> face.texture("#top").uvs(0, 0, 16, 16);
                case DOWN -> face.texture("#wood").uvs(0, 0, 16, 16);
                default -> face.texture("#wood").uvs(0, 1, 16, 4);
            }
        }).end();
        box(bench, 1, 15, 1, 15, 16, 9, "top", 1, 1);
        box(bench, 1, 0, 1, 3, 12, 3, "wood", -1, -1);
        box(bench, 13, 0, 1, 15, 12, 3, "wood", -1, -1);
        box(bench, 1, 0, 13, 3, 12, 15, "wood", -1, -1);
        box(bench, 13, 0, 13, 15, 12, 15, "wood", -1, -1);
        box(bench, 1, 3, 1, 15, 4, 15, "wood", -1, -1);
        // The medicine cabinet: its door (a red cross on white) faces the front.
        bench.element().from(2, 15, 10).to(10, 23, 15).allFaces((side, face) -> {
            face.texture("#cabinet");
            switch (side) {
                case NORTH -> face.uvs(0, 0, 8, 8);
                case SOUTH -> face.uvs(0, 8, 8, 16);
                case UP, DOWN -> face.uvs(0, 8, 8, 13);
                default -> face.uvs(8, 0, 13, 8);
            }
        }).end();
        // Two bottles on the shelf, and the bandage roll on top.
        part(bench, 4, 4, 5, 6, 7, 7, 8, 8, 10, 11);
        part(bench, 7, 4, 6, 9, 8, 8, 10, 8, 12, 12);
        part(bench, 11, 15, 11, 14, 17, 13, 12, 8, 15, 10);
        provider.horizontalBlock(Vet.VET_BENCH.get(), bench);
        provider.itemModels().withExistingParent(Vet.VET_BENCH_ITEM.getId().getPath(), provider.modLoc("block/vet_bench"));
    }

    /**
     * A box whose faces take the bit of {@code texture} where they lie in the block; or, given a {@code sideU}/{@code sideV} of 0
     * or more, whose sides all take a strip from there (for the pad's edge).
     */
    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
            float sideU, float sideV) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
            face.texture("#" + texture);
            switch (side) {
                case UP, DOWN -> face.uvs(x1, z1, x2, z2);
                case NORTH, SOUTH -> {
                    if (sideU >= 0) {
                        face.uvs(sideU, sideV, sideU + (x2 - x1), sideV + (y2 - y1));
                    } else {
                        face.uvs(x1, 16 - y2, x2, 16 - y1);
                    }
                }
                default -> {
                    if (sideU >= 0) {
                        face.uvs(sideU, sideV, sideU + (z2 - z1), sideV + (y2 - y1));
                    } else {
                        face.uvs(z1, 16 - y2, z2, 16 - y1);
                    }
                }
            }
            if (side == Direction.DOWN && y1 == 0) {
                face.cullface(Direction.DOWN);
            }
        }).end();
    }

    /** A small part drawn all over from one bit of the cabinet texture, (u1, v1) to (u2, v2). */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, float u1, float v1,
            float u2, float v2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture("#cabinet").uvs(u1, v1, u2, v2)).end();
    }
}
