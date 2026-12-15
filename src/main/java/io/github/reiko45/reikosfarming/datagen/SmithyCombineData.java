package io.github.reiko45.reikosfarming.datagen;

import com.reiko.cars.registry.ModItems;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.smithy.ForgeBlock;
import io.github.reiko45.reikosfarming.smithy.ForgingRecipe;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.tractor.Combines;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the Blacksmith's Forge (steel, horseshoes and the forged tractor parts) and the tractor combine
 * with its Grain Sacks. Kept apart from the providers so they stay readable. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 */
final class SmithyCombineData extends RecipeProvider {
    private SmithyCombineData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The forge: a brick hearth round a campfire, with a leather bellows between two iron fittings on top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Smithy.FORGE_ITEM.get())
                .pattern("ILI")
                .pattern("BCB")
                .pattern("BBB")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', Tags.Items.LEATHERS)
                .define('B', Items.BRICKS)
                .define('C', Items.CAMPFIRE)
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .unlockedBy("has_bricks", has(Items.BRICKS))
                .save(output);

        // Steel: iron worked with coal (or charcoal) in the fire.
        forging(output, "steel_ingot", Ingredient.of(Tags.Items.INGOTS_IRON), 1, Ingredient.of(ItemTags.COALS), 1,
                new ItemStack(Smithy.STEEL_INGOT.get()), ForgingRecipe.DEFAULT_TIME);
        // Horseshoes, a set of four from two ingots.
        forging(output, "iron_horseshoes", Ingredient.of(Tags.Items.INGOTS_IRON), 2, null, 0, new ItemStack(Smithy.IRON_HORSESHOES.get()), 160);
        forging(output, "steel_horseshoes", Ingredient.of(Smithy.STEEL_INGOTS), 2, null, 0, new ItemStack(Smithy.STEEL_HORSESHOES.get()),
                ForgingRecipe.DEFAULT_TIME);
        forging(output, "golden_horseshoes", Ingredient.of(Tags.Items.INGOTS_GOLD), 2, null, 0, new ItemStack(Smithy.GOLDEN_HORSESHOES.get()),
                120);
        // The heavy-duty tractor parts: Reiko's Car Mod's own spares, reworked with steel.
        forging(output, "steel_belted_tires", Ingredient.of(ModItems.TIRE.get()), 1, Ingredient.of(Smithy.STEEL_INGOTS), 2,
                new ItemStack(Smithy.STEEL_BELTED_TIRES.get()), 300);
        forging(output, "forged_crankshaft", Ingredient.of(ModItems.ENGINE_PARTS.get()), 1, Ingredient.of(Smithy.STEEL_INGOTS), 3,
                new ItemStack(Smithy.FORGED_CRANKSHAFT.get()), 400);
        forging(output, "hardened_brake_drums", Ingredient.of(ModItems.BRAKE_PADS.get()), 1, Ingredient.of(Smithy.STEEL_INGOTS), 2,
                new ItemStack(Smithy.HARDENED_BRAKE_DRUMS.get()), 300);
        forging(output, "steel_grille_guard", Ingredient.of(ModItems.BODY_PANEL.get()), 1, Ingredient.of(Smithy.STEEL_INGOTS), 4,
                new ItemStack(Smithy.STEEL_GRILLE_GUARD.get()), 400);

        // A combine: a header of sickles over a piston-driven thresher, steel sides and a chest for the bagging platform.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Combines.COMBINE.get())
                .pattern("SSS")
                .pattern("TPT")
                .pattern("TCT")
                .define('S', ModRegistries.IRON_SICKLE.get())
                .define('T', Smithy.STEEL_INGOTS)
                .define('P', Items.PISTON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_baler", has(HayBaling.BALER.get()))
                .unlockedBy("has_steel_ingot", has(Smithy.STEEL_INGOTS))
                .save(output);
        // Grain Sacks: cloth sewn up with string.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Combines.GRAIN_SACK.get(), 2)
                .pattern("C C")
                .pattern("CSC")
                .define('C', Textiles.CLOTH_TAG)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output);
    }

    /** A forging recipe, saved as {@code forging/<name>}. {@code extra} is null for one that takes only the one metal. */
    private static void forging(RecipeOutput output, String name, Ingredient ingredient, int count, Ingredient extra, int extraCount,
            ItemStack result, int time) {
        output.accept(ReikosFarming.id("forging/" + name),
                new ForgingRecipe(ingredient, count, Optional.ofNullable(extra), extra == null ? 1 : extraCount, result, time), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What the forge burns: coal and charcoal, and blocks of them. Charcoal (a hot fuel) brings it to a white heat.
        tag.apply(Smithy.FORGE_FUELS).addTag(ItemTags.COALS).add(Items.COAL_BLOCK)
                .addOptionalTag(common("storage_blocks/charcoal"))
                .addOptionalTag(common("coal_coke"));
        // What the forge mends tools and armour with: their own ingot or gem (diamond for diamond tools, netherite for netherite).
        tag.apply(Smithy.REPAIR_MATERIALS).addTag(Tags.Items.INGOTS).addTag(Tags.Items.GEMS_DIAMOND);
        // Iron tools that have nothing to mend them with in an anvil.
        tag.apply(Smithy.MENDS_WITH_IRON).add(Items.SHEARS, Items.FLINT_AND_STEEL, IceHouse.ICE_SAW.get());
        tag.apply(Smithy.STEEL_INGOTS).add(Smithy.STEEL_INGOT.get());
        tag.apply(Tags.Items.INGOTS).addTag(Smithy.STEEL_INGOTS);
        // What goes in a Grain Sack: the grains that carry quality, and rice and sorghum (and HarvestCraft's other grains).
        var sackGrains = tag.apply(Combines.SACK_GRAINS).addTag(GrainQuality.QUALITY_GRAINS).add(SakeBrewing.RICE.get())
                .addTag(GrainSpirits.CROPS_SORGHUM);
        for (String grain : new String[] {"rice", "millet", "quinoa", "amaranth"}) {
            sackGrains.addOptionalTag(common("crops/" + grain));
        }
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Smithy.FORGE.get());
        // The combine takes what the Hay Baler harvests, and rice and sorghum (and HarvestCraft's other grains). Never hay.
        var crops = tag.apply(Combines.COMBINE_CROPS).addTag(HayBaling.BALER_CROPS)
                .add(SakeBrewing.RICE_CROP.get(), GrainSpirits.SORGHUM_CROP.get());
        for (String grain : new String[] {"rice", "sorghum", "millet", "quinoa", "amaranth"}) {
            crops.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pam" + grain + "crop"));
        }
    }

    /** The animals a forge can shoe: the ones you ride. */
    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(Smithy.SHOEABLE).add(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Models

    /**
     * The forge, facing north (its front to the north): a firebrick hearth with an iron rim, a bed of coals in a fire pot on the
     * left, an iron tuyere from the bellows on the right blowing into it, and behind them a brick back wall with an iron hood
     * over the fire and a chimney rising half a block above. Lit, the coals and the ash pit in the front glow.
     */
    static void models(BlockStateProvider provider) {
        ModelFile cold = forge(provider, "blacksmith_forge", false);
        ModelFile lit = forge(provider, "blacksmith_forge_lit", true);
        provider.getVariantBuilder(Smithy.FORGE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(ForgeBlock.LIT) ? lit : cold)
                .rotationY(((int) state.getValue(ForgeBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Smithy.FORGE.get(), cold);

        for (ItemLike item : new ItemLike[] {Smithy.STEEL_INGOT.get(), Smithy.IRON_HORSESHOES.get(), Smithy.STEEL_HORSESHOES.get(),
                Smithy.GOLDEN_HORSESHOES.get(), Smithy.STEEL_BELTED_TIRES.get(), Smithy.FORGED_CRANKSHAFT.get(),
                Smithy.HARDENED_BRAKE_DRUMS.get(), Smithy.STEEL_GRILLE_GUARD.get(), Combines.COMBINE.get()}) {
            provider.itemModels().basicItem(item.asItem());
        }
        // A Grain Sack is folded flat until there's grain in it; then it's tied off and plump.
        ItemModelBuilder filled = provider.itemModels().getBuilder("grain_sack_filled")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/grain_sack_filled"));
        provider.itemModels().basicItem(Combines.GRAIN_SACK.get())
                .override().predicate(ReikosFarming.id("filled"), 1).model(filled).end();
    }

    private static ModelFile forge(BlockStateProvider provider, String name, boolean lit) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.modLoc("block/blacksmith_forge_side"))
                .texture("side", provider.modLoc("block/blacksmith_forge_side"))
                .texture("front", provider.modLoc(lit ? "block/blacksmith_forge_front_lit" : "block/blacksmith_forge_front"))
                .texture("coals", provider.modLoc(lit ? "block/blacksmith_forge_coals_lit" : "block/blacksmith_forge_coals"))
                .texture("chimney", provider.modLoc("block/blacksmith_forge_chimney"))
                .texture("bellows", provider.modLoc("block/blacksmith_forge_bellows"))
                .texture("iron", provider.modLoc("block/charcoal_brazier_iron"))
                .texture("wood", provider.mcLoc("block/spruce_planks"));
        // The hearth, with the ash pit in its front.
        part(model, 0, 0, 0, 16, 10, 16, face -> face == Direction.NORTH ? "#front" : "#side", false);
        // The iron rim round the top.
        part(model, 0, 10, 0, 16, 11, 1, face -> "#iron", false);
        part(model, 0, 10, 1, 1, 11, 16, face -> "#iron", false);
        part(model, 15, 10, 1, 16, 11, 16, face -> "#iron", false);
        // The fire pot of coals, and the tuyere blowing into it.
        part(model, 2, 10, 2, 10, 10.75F, 9, face -> "#coals", lit);
        part(model, 10, 10.25F, 4.5F, 11.75F, 11.5F, 6.5F, face -> "#iron", false);
        // The bellows: two boards with the leather between, and a handle to the front.
        part(model, 11.5F, 10, 1.5F, 14.5F, 10.5F, 8.5F, face -> "#wood", false);
        part(model, 11.75F, 10.5F, 2, 14.25F, 12.5F, 8, face -> face.getAxis() == Direction.Axis.Y ? "#wood" : "#bellows", false);
        part(model, 11.5F, 12.5F, 1.5F, 14.5F, 13, 8.5F, face -> "#wood", false);
        part(model, 12.5F, 12.5F, 0.5F, 13.5F, 13.25F, 1.5F, face -> "#wood", false);
        // The back wall, the hood over the fire, and the chimney.
        part(model, 1, 11, 10, 15, 16, 16, face -> "#side", false);
        part(model, 1, 15, 7, 15, 16, 10, face -> "#iron", false);
        part(model, 5, 16, 11, 11, 24, 15, face -> face == Direction.UP ? "#chimney" : "#side", false);
        return model;
    }

    /**
     * A box with the textures {@code texture} picks for each face. Its faces take their pictures from where they are in the block,
     * as vanilla does, but kept within the picture for the parts that stand above it. {@code glowing} lights its top face up.
     */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            Function<Direction, String> texture, boolean glowing) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((face, builder) -> {
                    float[] uv = switch (face) {
                        case UP, DOWN -> new float[] {x1, z1, x2, z2};
                        case NORTH, SOUTH -> new float[] {16 - x2, 0, 16 - x1, 0};
                        case EAST, WEST -> new float[] {16 - z2, 0, 16 - z1, 0};
                    };
                    if (face.getAxis() != Direction.Axis.Y) {
                        float height = y2 - y1;
                        float top = height >= 16 ? 0 : y2 <= 16 ? 16 - y2 : 16 - height;
                        uv[1] = top;
                        uv[3] = Math.min(16, top + height);
                    }
                    builder.texture(texture.apply(face)).uvs(uv[0], uv[1], uv[2], uv[3]);
                    if (glowing && face == Direction.UP) {
                        builder.emissivity(15, 15).ao(false);
                    }
                    boolean onEdge = switch (face) {
                        case DOWN -> y1 == 0;
                        case UP -> y2 == 16;
                        case NORTH -> z1 == 0;
                        case SOUTH -> z2 == 16;
                        case WEST -> x1 == 0;
                        case EAST -> x2 == 16;
                    };
                    if (onEdge && (face.getAxis() == Direction.Axis.Y || y2 <= 16)) {
                        builder.cullface(face);
                    }
                })
                .end();
    }
}
