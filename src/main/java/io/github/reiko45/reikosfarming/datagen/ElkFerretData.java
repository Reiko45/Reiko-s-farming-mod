package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for elk and moose (their antlers and Antler Mounts) and for working ferrets (the Ferret Box). Kept
 * apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ElkFerretData extends RecipeProvider {
    private ElkFerretData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A pair of elk (or moose) antlers on a wooden shield, for the wall. A fallow deer's or a reindeer's make the plain one.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ElkMoose.ELK_ANTLER_MOUNT_ITEM.get())
                .pattern("A A")
                .pattern(" S ")
                .define('A', ElkMoose.ELK_ANTLER.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_elk_antler", has(ElkMoose.ELK_ANTLER.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ElkMoose.MOOSE_ANTLER_MOUNT_ITEM.get())
                .pattern("A A")
                .pattern(" S ")
                .define('A', ElkMoose.MOOSE_ANTLER.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_moose_antler", has(ElkMoose.MOOSE_ANTLER.get()))
                .save(output);

        // A Ferret Box: a plank box with a trapdoor lid full of air holes, and a string strap over the top.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Ferrets.FERRET_BOX.get())
                .pattern(" S ")
                .pattern("PTP")
                .pattern("PPP")
                .define('S', Tags.Items.STRINGS)
                .define('T', ItemTags.WOODEN_TRAPDOORS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_trapdoor", has(ItemTags.WOODEN_TRAPDOORS))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Elk eat what fallow deer do, and wheat; a moose browses leaves, willow, water lilies, apples and berries.
        tag.apply(ElkMoose.ELK_FOOD).addTag(Deer.FOOD).add(Items.WHEAT);
        tag.apply(ElkMoose.MOOSE_FOOD).addTag(ItemTags.LEAVES)
                .add(Items.LILY_PAD, Items.APPLE, Items.SWEET_BERRIES, Basketry.WILLOW_WITHY.get());
        // Elk and moose antlers are cut into handles, ground for bone meal and hung in chandeliers like the others; the plain
        // Antler Mount takes a fallow deer's or a reindeer's, since elk and moose antlers have mounts of their own.
        tag.apply(Reindeer.ANTLERS).add(ElkMoose.ELK_ANTLER.get(), ElkMoose.MOOSE_ANTLER.get());
        tag.apply(ElkMoose.MOUNT_ANTLERS).add(Deer.SHED_ANTLER.get(), Reindeer.REINDEER_ANTLER.get());
        // A ferret eats raw meat and eggs.
        tag.apply(Ferrets.FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.EGGS);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(ElkMoose.ELK_ANTLER_MOUNT.get(), ElkMoose.MOOSE_ANTLER_MOUNT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> elk = ElkMoose.ELK.get();
        EntityType<?> moose = ElkMoose.MOOSE.get();
        // Elk and moose are farm stock like the deer: fed at troughs, herded by the dog, cared for, grazing paddocks, leaving
        // manure and picking up ticks. Too big for a livestock trailer. An elk leaps an ordinary fence; a moose's hide makes
        // two Raw Hides.
        tag.apply(GameFences.LEAPERS).add(elk);
        for (EntityType<?> type : List.of(elk, moose)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(type);
            tag.apply(FarmDogs.HERDS).add(type);
            tag.apply(AnimalCare.CARED_FOR).add(type);
            tag.apply(Composting.MAKES_MANURE).add(type);
            tag.apply(RotationalGrazing.GRAZERS).add(type);
            tag.apply(Tanning.HIDE_ANIMALS).add(type);
            tag.apply(Ticks.GETS_TICKS).add(type);
        }
        tag.apply(Tanning.BIG_HIDE_ANIMALS).add(moose);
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
            elkMount();
            mooseMount();
            var items = provider.itemModels();
            for (var egg : List.of(ElkMoose.ELK_SPAWN_EGG, ElkMoose.MOOSE_SPAWN_EGG, Ferrets.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : ElkMoose.ANTLERS) {
                items.basicItem(item.get());
            }
            items.basicItem(Ferrets.FERRET_BOX.get());
        }

        private BlockModelBuilder model(String name, String shield) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/" + shield))
                    .texture("shield", provider.mcLoc("block/" + shield))
                    .texture("antler", provider.modLoc("block/antler"));
        }

        /** A box on the left ({@code sign} -1) as given, or mirrored to the right ({@code sign} 1), as seen from the front. */
        private static void xBox(BlockModelBuilder model, int sign, float x1, float y1, float z1, float x2, float y2, float z2) {
            box(model, sign < 0 ? x1 : 16 - x2, y1, z1, sign < 0 ? x2 : 16 - x1, y2, z2, "#antler");
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Elk Antler Mount, facing north (its back to a wall on the south): a spruce shield, a bony brow, and two long beams
         * sweeping up and out from it in a wide V, each with its tines reaching forward.
         */
        private void elkMount() {
            BlockModelBuilder mount = model("elk_antler_mount", "spruce_planks");
            box(mount, 4, 3, 15, 12, 11, 16, "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield");
            box(mount, 6, 5, 13, 10, 8, 15, "#antler");
            for (int sign : new int[] {-1, 1}) {
                // The beam, as a run of short pieces (x from the left edge as seen from the front, y up), out of the brow and
                // sweeping up and outward in a wide V; mirrored for the right side.
                float[][] beam = {{4, 7, 6, 9}, {3, 8, 4, 12}, {2, 11, 3, 15}, {1, 14, 2, 16}};
                for (float[] piece : beam) {
                    xBox(mount, sign, piece[0], piece[1], 13, piece[2], piece[3], 14);
                }
                // The tines, reaching forward off the beam: brow, bez, trez and royal, the top ones tipped up.
                xBox(mount, sign, 4, 8, 10, 5, 9, 13);
                xBox(mount, sign, 3, 10, 11, 4, 11, 13);
                xBox(mount, sign, 2, 12, 11, 3, 13, 13);
                xBox(mount, sign, 3, 13, 12, 4, 15, 13);
            }
            provider.horizontalBlock(ElkMoose.ELK_ANTLER_MOUNT.get(), mount);
            provider.simpleBlockItem(ElkMoose.ELK_ANTLER_MOUNT.get(), mount);
        }

        /**
         * The Moose Antler Mount, facing north: a dark oak shield and two broad, flat palms spreading out sideways from the brow,
         * each with a fringe of short points along its top and a brow point forward.
         */
        private void mooseMount() {
            BlockModelBuilder mount = model("moose_antler_mount", "dark_oak_planks");
            box(mount, 4, 3, 15, 12, 11, 16, "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield");
            box(mount, 6, 6, 13, 10, 9, 15, "#antler");
            for (int sign : new int[] {-1, 1}) {
                // The short beam out of the brow.
                box(mount, sign < 0 ? 4 : 10, 8, 13, sign < 0 ? 6 : 12, 10, 14, "#antler");
                // The palm: broad and flat, held a little forward of the shield.
                box(mount, sign < 0 ? 0 : 11, 9, 12, sign < 0 ? 5 : 16, 13, 13, "#antler");
                // Its points along the top and the outer edge.
                for (int point = 0; point < 3; point++) {
                    float x = sign < 0 ? point * 2 : 15 - point * 2;
                    box(mount, x, 13, 12, x + 1, 15, 13, "#antler");
                }
                box(mount, sign < 0 ? 0 : 15, 8, 12, sign < 0 ? 1 : 16, 9, 13, "#antler");
                // A brow point forward.
                box(mount, sign < 0 ? 4 : 11, 9, 10, sign < 0 ? 5 : 12, 10, 12, "#antler");
            }
            provider.horizontalBlock(ElkMoose.MOOSE_ANTLER_MOUNT.get(), mount);
            provider.simpleBlockItem(ElkMoose.MOOSE_ANTLER_MOUNT.get(), mount);
        }
    }
}
