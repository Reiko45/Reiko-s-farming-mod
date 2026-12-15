package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.fieldstone.FieldStones;
import io.github.reiko45.reikosfarming.fieldstone.FieldStonesBlock;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.leather.HideRugBlock;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.leather.RackHide;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.leather.TanningRackBlock;
import io.github.reiko45.reikosfarming.leather.TanningVatBlock;
import io.github.reiko45.reikosfarming.leather.VatLiquor;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.tractor.StonePickers;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for tanning and leatherwork (the Tanning Rack and Tanning Vat, the hides, the Harness, Leather Apron and
 * Tool Belt) and for field stones (the stones that turn up in new fields, the fieldstone blocks they build and the tractor's Stone
 * Picker). Kept apart from the providers so they stay readable. (It's a recipe provider only to share its helpers; it's never run
 * on its own.)
 */
final class LeatherStoneData extends RecipeProvider {
    private LeatherStoneData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Tanning Rack: two posts and two bars, with string to lace a hide into it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Tanning.TANNING_RACK_ITEM.get())
                .pattern("S S")
                .pattern("STS")
                .pattern("S S")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('T', Tags.Items.STRINGS)
                .unlockedBy("has_raw_hide", has(Tanning.RAW_HIDE.get()))
                .save(output);
        // A Tanning Vat: a wooden tub with iron hoops round its rim.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Tanning.TANNING_VAT_ITEM.get())
                .pattern("I I")
                .pattern("P P")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_raw_hide", has(Tanning.RAW_HIDE.get()))
                .save(output);
        // A Fleshing Knife: a long blade with a handle at each end, drawn down the hide with both hands.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Tanning.FLESHING_KNIFE.get())
                .pattern("SIS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_raw_hide", has(Tanning.RAW_HIDE.get()))
                .save(output);

        // A saddle at last: a leather seat on an iron tree, with iron stirrups.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, Items.SADDLE)
                .pattern("LLL")
                .pattern("LIL")
                .pattern("N N")
                .define('L', Tags.Items.LEATHERS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output, ReikosFarming.id("saddle"));
        // A Harness: a leather collar on iron hames, with traces of leather and string.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Leatherwork.HARNESS.get())
                .pattern("LIL")
                .pattern("L L")
                .pattern("SLS")
                .define('L', Tags.Items.LEATHERS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // A Leather Apron: a bib of leather on string ties.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Leatherwork.LEATHER_APRON.get())
                .pattern("S S")
                .pattern("LLL")
                .pattern("LLL")
                .define('L', Tags.Items.LEATHERS)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // A Tool Belt: a leather belt with an iron buckle, and loops below it.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Leatherwork.TOOL_BELT.get())
                .pattern("LNL")
                .pattern("L L")
                .define('L', Tags.Items.LEATHERS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);

        // Fieldstone: four field stones laid dry, and its stairs, slabs and walls, in the crafting grid or a stonecutter.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, FieldStones.FIELDSTONE_ITEM.get())
                .pattern("SS")
                .pattern("SS")
                .define('S', FieldStones.FIELD_STONE.get())
                .unlockedBy("has_field_stone", has(FieldStones.FIELD_STONE.get()))
                .save(output);
        Item fieldstone = FieldStones.FIELDSTONE_ITEM.get();
        stairBuilder(FieldStones.FIELDSTONE_STAIRS_ITEM.get(), Ingredient.of(fieldstone))
                .unlockedBy("has_fieldstone", has(fieldstone))
                .save(output);
        slab(output, RecipeCategory.BUILDING_BLOCKS, FieldStones.FIELDSTONE_SLAB_ITEM.get(), fieldstone);
        wall(output, RecipeCategory.DECORATIONS, FieldStones.FIELDSTONE_WALL_ITEM.get(), fieldstone);
        stonecutting(output, RecipeCategory.BUILDING_BLOCKS, FieldStones.FIELDSTONE_STAIRS_ITEM.get(), 1);
        stonecutting(output, RecipeCategory.BUILDING_BLOCKS, FieldStones.FIELDSTONE_SLAB_ITEM.get(), 2);
        stonecutting(output, RecipeCategory.DECORATIONS, FieldStones.FIELDSTONE_WALL_ITEM.get(), 1);

        // The Stone Picker: a reel of iron tines that flicks stones up into a bin on wheels.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, StonePickers.STONE_PICKER.get())
                .pattern("BBB")
                .pattern("ICI")
                .define('B', Items.IRON_BARS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_field_stone", has(FieldStones.FIELD_STONE.get()))
                .save(output);
    }

    /** A stonecutter recipe from a Fieldstone block, saved in this mod's namespace as {@code <result>_from_fieldstone_stonecutting}. */
    private static void stonecutting(RecipeOutput output, RecipeCategory category, Item result, int count) {
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(FieldStones.FIELDSTONE_ITEM.get()), category, result, count)
                .unlockedBy("has_fieldstone", has(FieldStones.FIELDSTONE_ITEM.get()))
                .save(output, ReikosFarming.id(getConversionRecipeName(result, FieldStones.FIELDSTONE_ITEM.get()) + "_stonecutting"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What makes lime water in a Tanning Vat, and what makes tan liquor.
        tag.apply(Tanning.TANNING_LIMES).add(SoilAcidity.GARDEN_LIME.get(), Woodlot.WOOD_ASH.get());
        tag.apply(Tanning.TANBARKS).add(Tanning.TANBARK.get());
        // The Leather Apron dyes like leather armour and enchants like a chestplate.
        tag.apply(ItemTags.DYEABLE).add(Leatherwork.LEATHER_APRON.get());
        tag.apply(ItemTags.CHEST_ARMOR).add(Leatherwork.LEATHER_APRON.get());
        // What hangs on a Tool Belt: hand tools and blades, not armour, buckets or blocks.
        tag.apply(Leatherwork.TOOL_BELT_TOOLS).addTag(ItemTags.PICKAXES).addTag(ItemTags.AXES).addTag(ItemTags.SHOVELS)
                .addTag(ItemTags.HOES).addTag(ItemTags.SWORDS).addTag(Tags.Items.TOOLS_SHEAR)
                .add(ModRegistries.IRON_SICKLE.get(), ModRegistries.GOLDEN_SICKLE.get(), ModRegistries.DIAMOND_SICKLE.get(),
                        ModRegistries.NETHERITE_SICKLE.get(), Butchery.CLEAVER.get(), IceHouse.ICE_SAW.get(),
                        Tanning.FLESHING_KNIFE.get());
        Scythes.ALL.forEach(scythe -> tag.apply(Leatherwork.TOOL_BELT_TOOLS).add(scythe.get()));
        tag.apply(ItemTags.STAIRS).add(FieldStones.FIELDSTONE_STAIRS_ITEM.get());
        tag.apply(ItemTags.SLABS).add(FieldStones.FIELDSTONE_SLAB_ITEM.get());
        tag.apply(ItemTags.WALLS).add(FieldStones.FIELDSTONE_WALL_ITEM.get());
        // A Fieldstone block works wherever cobblestone does for stone tools and furnaces.
        tag.apply(ItemTags.STONE_TOOL_MATERIALS).add(FieldStones.FIELDSTONE_ITEM.get());
        tag.apply(ItemTags.STONE_CRAFTING_MATERIALS).add(FieldStones.FIELDSTONE_ITEM.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Tanning.TANNING_RACK.get(), Tanning.TANNING_VAT.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(FieldStones.FIELD_STONES.get(), FieldStones.FIELDSTONE.get(),
                FieldStones.FIELDSTONE_STAIRS.get(), FieldStones.FIELDSTONE_SLAB.get(), FieldStones.FIELDSTONE_WALL.get());
        tag.apply(BlockTags.STAIRS).add(FieldStones.FIELDSTONE_STAIRS.get());
        tag.apply(BlockTags.SLABS).add(FieldStones.FIELDSTONE_SLAB.get());
        tag.apply(BlockTags.WALLS).add(FieldStones.FIELDSTONE_WALL.get());
        // The barks rich in tannin: oak and dark oak, spruce, birch, acacia and mangrove. Stripping one with an axe gives Tanbark.
        tag.apply(Tanning.TANBARK_LOGS).addTag(BlockTags.OAK_LOGS).addTag(BlockTags.DARK_OAK_LOGS).addTag(BlockTags.SPRUCE_LOGS)
                .addTag(BlockTags.BIRCH_LOGS).addTag(BlockTags.ACACIA_LOGS).addTag(BlockTags.MANGROVE_LOGS);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // The animals that leave a Raw Hide instead of leather: cattle, horses and their kin, llamas and goats.
        tag.apply(Tanning.HIDE_ANIMALS).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.HORSE, EntityType.DONKEY, EntityType.MULE,
                EntityType.LLAMA, EntityType.TRADER_LLAMA, EntityType.GOAT);
        // The animals that wear a Harness.
        tag.apply(Leatherwork.HARNESS_ANIMALS).add(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        tanningRack(provider);
        tanningVat(provider);
        hideRug(provider);
        fieldStones(provider);

        for (ItemLike item : new ItemLike[] {Tanning.RAW_HIDE.get(), Tanning.SCRAPED_HIDE.get(), Tanning.DEHAIRED_HIDE.get(),
                Tanning.TANNED_HIDE.get(), Tanning.TANNED_PELT.get(), Tanning.TANBARK.get(), Leatherwork.HARNESS.get(),
                Leatherwork.TOOL_BELT.get(), FieldStones.FIELD_STONE.get(), StonePickers.STONE_PICKER.get()}) {
            provider.itemModels().basicItem(item.asItem());
        }
        provider.itemModels().handheldItem(Tanning.FLESHING_KNIFE.get());
        // The apron dyes like leather armour: its leather is tinted, its ties and stitching are not.
        provider.itemModels().getBuilder("leather_apron")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/leather_apron"))
                .texture("layer1", provider.modLoc("item/leather_apron_overlay"));
    }

    /**
     * The Tanning Rack, facing north: two posts on feet with a bar across the top and the bottom, and the hide laced between them
     * with twine, as it is now (none, raw, scraped, tanned, a pelt, dried leather or a dried pelt).
     */
    private static void tanningRack(BlockStateProvider provider) {
        Map<RackHide, ModelFile> models = new EnumMap<>(RackHide.class);
        for (RackHide hide : RackHide.values()) {
            String name = hide == RackHide.NONE ? "tanning_rack" : "tanning_rack_" + hide.getSerializedName();
            BlockModelBuilder model = provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .texture("particle", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("bar", provider.mcLoc("block/spruce_planks"))
                    .texture("lace", provider.modLoc("block/tanning_rack_lace"));
            part(model, 1, 0, 7, 3, 16, 9, face -> "#post");
            part(model, 13, 0, 7, 15, 16, 9, face -> "#post");
            part(model, 0.5F, 0, 3, 3.5F, 2, 13, face -> "#post");
            part(model, 12.5F, 0, 3, 15.5F, 2, 13, face -> "#post");
            part(model, 3, 13.5F, 7.25F, 13, 15, 8.75F, face -> "#bar");
            part(model, 3, 2, 7.25F, 13, 3.5F, 8.75F, face -> "#bar");
            if (hide != RackHide.NONE) {
                model.texture("hide", provider.modLoc("block/tanning_rack_hide_" + hide.getSerializedName()));
                // The hide, a sheet stretched flat across the frame, seen from both sides.
                model.element().from(3.5F, 4, 8).to(12.5F, 13, 8)
                        .face(Direction.NORTH).texture("#hide").uvs(16, 0, 0, 16).end()
                        .face(Direction.SOUTH).texture("#hide").uvs(0, 0, 16, 16).end()
                        .end();
                // The twine lacing it to the bars and the posts.
                for (float x : new float[] {5, 8, 11}) {
                    part(model, x - 0.25F, 13, 7.85F, x + 0.25F, 13.5F, 8.15F, face -> "#lace");
                    part(model, x - 0.25F, 3.5F, 7.85F, x + 0.25F, 4, 8.15F, face -> "#lace");
                }
                for (float y : new float[] {6, 9, 12}) {
                    part(model, 3, y - 0.25F, 7.85F, 3.5F, y + 0.25F, 8.15F, face -> "#lace");
                    part(model, 12.5F, y - 0.25F, 7.85F, 13, y + 0.25F, 8.15F, face -> "#lace");
                }
            }
            models.put(hide, model);
        }
        provider.getVariantBuilder(Tanning.TANNING_RACK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models.get(state.getValue(TanningRackBlock.HIDE)))
                .rotationY(((int) state.getValue(TanningRackBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Tanning.TANNING_RACK.get(), models.get(RackHide.RAW));
    }

    /**
     * The Tanning Vat: a hooped wooden tub, empty or filled to near the rim with water, milky lime water or dark tan liquor, and
     * with hides soaking a fold of one hangs out over the rim.
     */
    private static void tanningVat(BlockStateProvider provider) {
        Map<String, ModelFile> models = new java.util.HashMap<>();
        for (VatLiquor liquor : VatLiquor.values()) {
            for (boolean soaking : new boolean[] {false, true}) {
                if (soaking && !liquor.works()) {
                    continue;
                }
                String name = "tanning_vat" + (liquor == VatLiquor.EMPTY ? "" : "_" + liquor.getSerializedName())
                        + (soaking ? "_soaking" : "");
                models.put(liquor.getSerializedName() + soaking, vat(provider, name, liquor, soaking));
            }
        }
        provider.getVariantBuilder(Tanning.TANNING_VAT.get()).forAllStates(state -> {
            VatLiquor liquor = state.getValue(TanningVatBlock.LIQUOR);
            boolean soaking = state.getValue(TanningVatBlock.SOAKING) && liquor.works();
            return ConfiguredModel.builder().modelFile(models.get(liquor.getSerializedName() + soaking)).build();
        });
        provider.simpleBlockItem(Tanning.TANNING_VAT.get(), models.get(VatLiquor.TAN.getSerializedName() + false));
    }

    private static ModelFile vat(BlockStateProvider provider, String name, VatLiquor liquor, boolean soaking) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/tanning_vat_side"))
                .texture("side", provider.modLoc("block/tanning_vat_side"))
                .texture("inside", provider.modLoc("block/tanning_vat_inside"))
                .texture("top", provider.modLoc("block/tanning_vat_top"))
                .texture("bottom", provider.modLoc("block/tanning_vat_bottom"));
        // The four walls: staves and hoops outside, bare staves inside, the rim on top.
        part(model, 1, 0, 1, 15, 13, 2, face -> face == Direction.SOUTH ? "#inside" : face.getAxis() == Direction.Axis.Y ? "#top" : "#side");
        part(model, 1, 0, 14, 15, 13, 15, face -> face == Direction.NORTH ? "#inside" : face.getAxis() == Direction.Axis.Y ? "#top" : "#side");
        part(model, 1, 0, 2, 2, 13, 14, face -> face == Direction.EAST ? "#inside" : face.getAxis() == Direction.Axis.Y ? "#top" : "#side");
        part(model, 14, 0, 2, 15, 13, 14, face -> face == Direction.WEST ? "#inside" : face.getAxis() == Direction.Axis.Y ? "#top" : "#side");
        part(model, 2, 0, 2, 14, 1, 14, face -> face == Direction.UP ? "#inside" : "#bottom");
        if (liquor != VatLiquor.EMPTY) {
            model.texture("liquor", provider.modLoc("block/tanning_vat_" + liquor.getSerializedName()));
            model.element().from(2, 11, 2).to(14, 11, 14)
                    .face(Direction.UP).texture("#liquor").uvs(2, 2, 14, 14).end()
                    .end();
        }
        if (soaking) {
            model.texture("hide", provider.modLoc("block/tanning_vat_hide"));
            // The hides, just breaking the surface, and a fold of one draped over the south rim.
            part(model, 4, 10.5F, 5, 10, 11.5F, 10, face -> "#hide");
            part(model, 9, 13, 12.5F, 13, 13.5F, 15.5F, face -> "#hide");
            part(model, 9, 8.5F, 15, 13, 13, 15.5F, face -> "#hide");
        }
        return model;
    }

    /** A Hide Rug: a tanned pelt laid flat on the floor, its head to the way the player faced. */
    private static void hideRug(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("hide_rug")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/hide_rug"))
                .texture("rug", provider.modLoc("block/hide_rug"));
        model.element().from(0, 0, 0).to(16, 0.5F, 16)
                .face(Direction.UP).texture("#rug").uvs(0, 0, 16, 16).end()
                .face(Direction.DOWN).texture("#rug").uvs(0, 16, 16, 0).cullface(Direction.DOWN).end()
                .end();
        provider.getVariantBuilder(Tanning.HIDE_RUG.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(((int) state.getValue(HideRugBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.itemModels().getBuilder("hide_rug")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("block/hide_rug"));
    }

    /**
     * Field stones: one, two or three rounded stones half sunk in the ground (from a pixel down, so they sit on farmland), turned
     * any which way. And the dry-laid Fieldstone, its stairs, slab and wall.
     */
    private static void fieldStones(BlockStateProvider provider) {
        ModelFile[] stones = new ModelFile[FieldStonesBlock.MAX_STONES];
        for (int count = 1; count <= FieldStonesBlock.MAX_STONES; count++) {
            BlockModelBuilder model = provider.models().getBuilder("field_stones_" + count)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/field_stone"))
                    .texture("stone", provider.modLoc("block/field_stone"));
            if (count == 1) {
                part(model, 5, -1, 5.5F, 11, 1.5F, 11, face -> "#stone");
                part(model, 6, 1.5F, 6.5F, 10, 2.5F, 10, face -> "#stone");
            } else {
                part(model, 6, -1, 6.5F, 11, 1.5F, 11.5F, face -> "#stone");
                part(model, 7, 1.5F, 7.5F, 10, 2.5F, 10.5F, face -> "#stone");
                part(model, 2.5F, -1, 2.5F, 6.5F, 1, 6, face -> "#stone");
                part(model, 3.5F, 1, 3.5F, 5.5F, 1.75F, 5, face -> "#stone");
            }
            if (count == 3) {
                part(model, 10.5F, -1, 2.5F, 13.5F, 2, 6.5F, face -> "#stone");
                part(model, 11, 2, 3.5F, 13, 3, 5.5F, face -> "#stone");
            }
            stones[count - 1] = model;
        }
        provider.getVariantBuilder(FieldStones.FIELD_STONES.get()).forAllStates(state ->
                ConfiguredModel.allYRotations(stones[state.getValue(FieldStonesBlock.STONES) - 1], 0, false));

        ResourceLocation texture = provider.modLoc("block/fieldstone");
        provider.simpleBlockWithItem(FieldStones.FIELDSTONE.get(), provider.cubeAll(FieldStones.FIELDSTONE.get()));
        provider.stairsBlock(FieldStones.FIELDSTONE_STAIRS.get(), texture);
        provider.slabBlock(FieldStones.FIELDSTONE_SLAB.get(), texture, texture);
        provider.wallBlock(FieldStones.FIELDSTONE_WALL.get(), texture);
        provider.simpleBlockItem(FieldStones.FIELDSTONE_STAIRS.get(),
                new ModelFile.UncheckedModelFile(provider.modLoc("block/fieldstone_stairs")));
        provider.simpleBlockItem(FieldStones.FIELDSTONE_SLAB.get(),
                new ModelFile.UncheckedModelFile(provider.modLoc("block/fieldstone_slab")));
        provider.itemModels().wallInventory("fieldstone_wall", texture);
    }

    /** A box with the textures {@code texture} picks for each face, taking their pictures from where they are in the block. */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            Function<Direction, String> texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((face, builder) -> {
                    float[] uv = switch (face) {
                        case UP, DOWN -> new float[] {x1, z1, x2, z2};
                        case NORTH, SOUTH -> new float[] {16 - x2, 16 - y2, 16 - x1, 16 - y1};
                        case EAST, WEST -> new float[] {16 - z2, 16 - y2, 16 - z1, 16 - y1};
                    };
                    // Keep parts that stand above or below the block inside the picture.
                    if (uv[1] < 0) {
                        uv[3] -= uv[1];
                        uv[1] = 0;
                    }
                    if (uv[3] > 16) {
                        uv[1] -= uv[3] - 16;
                        uv[3] = 16;
                    }
                    builder.texture(texture.apply(face)).uvs(uv[0], uv[1], uv[2], uv[3]);
                    boolean onEdge = switch (face) {
                        case DOWN -> y1 == 0;
                        case UP -> y2 == 16;
                        case NORTH -> z1 == 0;
                        case SOUTH -> z2 == 16;
                        case WEST -> x1 == 0;
                        case EAST -> x2 == 16;
                    };
                    if (onEdge) {
                        builder.cullface(face);
                    }
                })
                .end();
    }
}
