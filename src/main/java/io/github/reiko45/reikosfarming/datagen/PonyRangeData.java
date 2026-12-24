package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.pony.Ponies;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.ranch.SaltLickBlock;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.yak.Yaks;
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
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for ponies (the Pony Cart), and for mule deer and pronghorn (their antlers, horns and mounts) and the
 * Salt Lick. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class PonyRangeData extends RecipeProvider {
    private PonyRangeData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Pony Cart: a plank bed with a chest box at the back, two iron-tyred wheels and the shafts.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, Ponies.CART_ITEM.get())
                .pattern("S C")
                .pattern("PPP")
                .pattern("W W")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('W', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_saddle", has(Items.SADDLE))
                .save(output);
        // A Salt Lick: a block of salt on a fence post.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, RangeGame.SALT_LICK_ITEM.get())
                .pattern("SSS")
                .pattern("SSS")
                .pattern(" F ")
                .define('S', HerbPreserves.C_SALT)
                .define('F', ItemTags.WOODEN_FENCES)
                .unlockedBy("has_salt", has(HerbPreserves.C_SALT))
                .save(output);
        // Mule deer antlers and pronghorn horns on a wooden shield, for the wall.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, RangeGame.MULE_DEER_ANTLER_MOUNT_ITEM.get())
                .pattern("A A")
                .pattern(" S ")
                .define('A', RangeGame.MULE_DEER_ANTLER.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_mule_deer_antler", has(RangeGame.MULE_DEER_ANTLER.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, RangeGame.PRONGHORN_HORN_MOUNT_ITEM.get())
                .pattern("H H")
                .pattern(" S ")
                .define('H', RangeGame.PRONGHORN_HORN.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_pronghorn_horn", has(RangeGame.PRONGHORN_HORN.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Mule deer eat what fallow deer do, and browse sagebrush (dead bushes); pronghorn graze wheat, carrots, berries and
        // the wildflowers of the plains.
        tag.apply(RangeGame.MULE_DEER_FOOD).addTag(Deer.FOOD).add(Items.DEAD_BUSH);
        tag.apply(RangeGame.PRONGHORN_FOOD).add(Items.WHEAT, Items.CARROT, Items.SWEET_BERRIES, Items.DANDELION, Items.CORNFLOWER,
                Items.AZURE_BLUET);
        // Mule deer antlers and pronghorn horns are cut into handles and ground for bone meal (hoof and horn meal) like the
        // others; each has its own mount.
        tag.apply(Reindeer.ANTLERS).add(RangeGame.MULE_DEER_ANTLER.get(), RangeGame.PRONGHORN_HORN.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(RangeGame.MULE_DEER_ANTLER_MOUNT.get(), RangeGame.PRONGHORN_HORN_MOUNT.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(RangeGame.SALT_LICK.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> pony = Ponies.PONY.get();
        EntityType<?> muleDeer = RangeGame.MULE_DEER.get();
        EntityType<?> pronghorn = RangeGame.PRONGHORN.get();
        // Ponies, mule deer and pronghorn are farm stock: fed at troughs, herded by the dog, cared for, grazing paddocks,
        // leaving manure, picking up ticks and giving a hide.
        for (EntityType<?> type : List.of(pony, muleDeer, pronghorn)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(type);
            tag.apply(FarmDogs.HERDS).add(type);
            tag.apply(AnimalCare.CARED_FOR).add(type);
            tag.apply(Composting.MAKES_MANURE).add(type);
            tag.apply(RotationalGrazing.GRAZERS).add(type);
            tag.apply(Tanning.HIDE_ANIMALS).add(type);
            tag.apply(Ticks.GETS_TICKS).add(type);
        }
        // A pony is kept like a horse: stalled, shod, harnessed, and padded under its saddle.
        tag.apply(Stables.STABLED).add(pony);
        tag.apply(Smithy.SHOEABLE).add(pony);
        tag.apply(Leatherwork.HARNESS_ANIMALS).add(pony);
        tag.apply(Felting.SADDLE_PAD_ANIMALS).add(pony);
        // A mule deer leaps an ordinary fence; a pronghorn won't.
        tag.apply(GameFences.LEAPERS).add(muleDeer);
        // The animals that walk to a Salt Lick: the deer and other big grazers, cattle, sheep, horses and ponies. (Goats and
        // camels think with a brain, which a goal can't steer.)
        tag.apply(RangeGame.SALT_LICK_VISITORS).add(Deer.ENTITY.get(), ElkMoose.ELK.get(), ElkMoose.MOOSE.get(), Reindeer.ENTITY.get(),
                muleDeer, pronghorn, Bison.ENTITY.get(), Yaks.ENTITY.get(), pony, EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP,
                EntityType.HORSE, EntityType.DONKEY, EntityType.MULE);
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
            muleDeerMount();
            pronghornMount();
            saltLick();
            var items = provider.itemModels();
            for (var egg : List.of(Ponies.SPAWN_EGG, RangeGame.MULE_DEER_SPAWN_EGG, RangeGame.PRONGHORN_SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : RangeGame.ANTLERS) {
                items.basicItem(item.get());
            }
            items.basicItem(Ponies.CART_ITEM.get());
        }

        private BlockModelBuilder mount(String name, String shield, String horn) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/" + shield))
                    .texture("shield", provider.mcLoc("block/" + shield))
                    .texture("antler", provider.modLoc("block/" + horn));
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
         * The Mule Deer Antler Mount, facing north: an oak shield, the brow, and two beams curving up and out, each forking in
         * two and each branch forking again at the top.
         */
        private void muleDeerMount() {
            BlockModelBuilder mount = mount("mule_deer_antler_mount", "oak_planks", "antler");
            box(mount, 4, 3, 15, 12, 11, 16, "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield");
            box(mount, 6, 5, 13, 10, 8, 15, "#antler");
            for (int sign : new int[] {-1, 1}) {
                // The beam out of the brow, up and out to the fork.
                xBox(mount, sign, 5, 7, 13, 6, 9, 14);
                xBox(mount, sign, 4, 8, 13, 5, 11, 14);
                // A short brow tine forward.
                xBox(mount, sign, 5, 8, 11, 6, 9, 13);
                // The outer branch, out and up, forking at its tip.
                xBox(mount, sign, 2, 10, 13, 4, 11, 14);
                xBox(mount, sign, 1, 11, 13, 2, 15, 14);
                xBox(mount, sign, 2, 13, 12, 3, 16, 13);
                // The inner branch, straight up, forking at its tip.
                xBox(mount, sign, 4, 11, 13, 5, 14, 14);
                xBox(mount, sign, 4, 14, 12, 5, 16, 13);
                xBox(mount, sign, 5, 13, 13, 6, 15, 14);
            }
            provider.horizontalBlock(RangeGame.MULE_DEER_ANTLER_MOUNT.get(), mount);
            provider.simpleBlockItem(RangeGame.MULE_DEER_ANTLER_MOUNT.get(), mount);
        }

        /**
         * The Pronghorn Horn Mount, facing north: a birch shield, and two short black horns standing up from the brow, each with
         * a prong forward and its tip hooked in.
         */
        private void pronghornMount() {
            BlockModelBuilder mount = mount("pronghorn_horn_mount", "birch_planks", "pronghorn_horn");
            box(mount, 4, 3, 15, 12, 11, 16, "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield");
            box(mount, 6, 5, 13, 10, 8, 15, "#shield");
            for (int sign : new int[] {-1, 1}) {
                xBox(mount, sign, 6, 8, 13, 7, 14, 14);
                // The prong, forward from halfway up.
                xBox(mount, sign, 6, 10, 11, 7, 11, 13);
                // The tip, hooked in over the top.
                xBox(mount, sign, 7, 14, 13, 8, 15, 14);
            }
            provider.horizontalBlock(RangeGame.PRONGHORN_HORN_MOUNT.get(), mount);
            provider.simpleBlockItem(RangeGame.PRONGHORN_HORN_MOUNT.get(), mount);
        }

        /** The Salt Lick at each wear: a stripped oak post, an oak board on it, and the salt block on that, smaller as it wears. */
        private void saltLick() {
            int[][] salt = {{3, 16}, {4, 15}, {5, 14}, {6, 12}};
            BlockModelBuilder[] models = new BlockModelBuilder[SaltLickBlock.BARE + 1];
            for (int wear = 0; wear <= SaltLickBlock.BARE; wear++) {
                BlockModelBuilder model = provider.models().getBuilder("salt_lick_" + wear)
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/salt_lick"))
                        .texture("salt", provider.modLoc("block/salt_lick"))
                        .texture("post", provider.mcLoc("block/stripped_oak_log"))
                        .texture("board", provider.mcLoc("block/oak_planks"));
                box(model, 6, 0, 6, 10, 8, 10, "#post");
                box(model, 2, 8, 2, 14, 9, 14, "#board");
                if (wear < SaltLickBlock.BARE) {
                    int lo = salt[wear][0];
                    box(model, lo, 9, lo, 16 - lo, salt[wear][1], 16 - lo, "#salt");
                }
                models[wear] = model;
            }
            provider.getVariantBuilder(RangeGame.SALT_LICK.get()).forAllStates(state ->
                    ConfiguredModel.builder().modelFile(models[state.getValue(SaltLickBlock.WEAR)]).build());
            provider.simpleBlockItem(RangeGame.SALT_LICK.get(), models[0]);
        }
    }
}
