package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerSettBlock;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mole.MoleTrapBlock;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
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
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags, gameplay loot and models for badgers (the Badger Sett), moles (molehills, the Mole Trap and the Mole Chaser)
 * and wild boar (their meat, bristles and tusks, the Bristle Brush and the Tusk Mount). Kept apart from the providers so they
 * stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities}, {@link #models} and
 * {@link Loot}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class BadgerMoleBoarData extends RecipeProvider {
    private BadgerMoleBoarData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Mole Trap: a tube of iron with a trip in the middle and a wooden flag that pops up when it's sprung.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Moles.MOLE_TRAP_ITEM.get())
                .pattern("N N")
                .pattern("ITI")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', Items.TRIPWIRE_HOOK)
                .unlockedBy("has_molehill_soil", has(Moles.MOLEHILL_SOIL.get()))
                .unlockedBy("has_tripwire_hook", has(Items.TRIPWIRE_HOOK))
                .save(output);
        // A Mole Chaser: a little windmill of paper sails on a stake, its rattle carried down the stake into the ground.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Moles.MOLE_CHASER_ITEM.get())
                .pattern("PNP")
                .pattern(" S ")
                .pattern(" S ")
                .define('P', Items.PAPER)
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_molehill_soil", has(Moles.MOLEHILL_SOIL.get()))
                .save(output);
        // A Bristle Brush: the Grooming Brush with a head of stiff boar bristles instead of straw.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, WildBoars.BRISTLE_BRUSH.get())
                .pattern("B")
                .pattern("P")
                .pattern("S")
                .define('B', WildBoars.BOAR_BRISTLES.get())
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_boar_bristles", has(WildBoars.BOAR_BRISTLES.get()))
                .save(output);
        // A pair of boar's tusks on a wooden shield, for the wall.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WildBoars.TUSK_MOUNT_ITEM.get())
                .pattern("T T")
                .pattern(" S ")
                .define('T', WildBoars.BOAR_TUSK.get())
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_boar_tusk", has(WildBoars.BOAR_TUSK.get()))
                .save(output);
        // Wild boar cooked like any meat.
        Item raw = WildBoars.RAW_WILD_BOAR.get();
        Item cooked = WildBoars.COOKED_WILD_BOAR.get();
        Ingredient ingredient = Ingredient.of(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy("has_raw_wild_boar", has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy("has_raw_wild_boar", has(raw))
                .save(output, ReikosFarming.id("cooked_wild_boar_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy("has_raw_wild_boar", has(raw))
                .save(output, ReikosFarming.id("cooked_wild_boar_from_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Badgers eat (and breed on) earthworms above all, and berries; wild boar root for roots and windfalls.
        tag.apply(Badgers.FOOD).add(Soils.EARTHWORM.get(), Items.SWEET_BERRIES, Items.GLOW_BERRIES);
        tag.apply(WildBoars.FOOD).add(Items.CARROT, Items.POTATO, Items.BEETROOT, Items.APPLE, Items.SWEET_BERRIES);
        // A badger's spoil heap is sifted with a shovel or an archaeologist's brush.
        tag.apply(Badgers.SIFTERS).addTag(ItemTags.SHOVELS).add(Items.BRUSH);
        // The Bristle Brush grooms like the Grooming Brush.
        tag.apply(AnimalCare.BRUSHES).add(WildBoars.BRISTLE_BRUSH.get());
        // The meat, raw and cooked, under the names other mods look for it by.
        Item raw = WildBoars.RAW_WILD_BOAR.get();
        Item cooked = WildBoars.COOKED_WILD_BOAR.get();
        tag.apply(ItemTags.MEAT).add(raw, cooked);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(cooked);
        tag.apply(common("rawmeats/rawpork")).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/rawpork"));
        tag.apply(common("rawpork")).add(raw);
        tag.apply(common("cookedpork")).add(cooked);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Where a badger digs its sett: into soft earth, not rock or sand.
        tag.apply(Badgers.DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT,
                Blocks.MYCELIUM, Blocks.MOSS_BLOCK);
        // Where it scrapes the turf up after grubs: grass.
        tag.apply(Badgers.SCRAPEABLE).add(Blocks.GRASS_BLOCK);
        // What a mole tunnels through: the soil, tilled or not.
        tag.apply(Moles.DIGGABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT,
                Blocks.FARMLAND, Blocks.MYCELIUM, Blocks.MOSS_BLOCK, Blocks.DIRT_PATH);
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Badgers.SETT.get(), Moles.MOLEHILL.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Moles.MOLE_TRAP.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Moles.MOLE_CHASER.get(), WildBoars.TUSK_MOUNT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // A badger is the one animal that will tackle a rolled-up hedgehog.
        tag.apply(Hedgehogs.THREATS).add(Badgers.ENTITY.get());
        // The Farm Dog sees wild boar off the crops.
        tag.apply(FarmDogs.CHASES).add(WildBoars.ENTITY.get());
        // A mole caught above ground goes in a Wicker Carrier, to be let go somewhere it can't do harm.
        tag.apply(MiniAnimals.CARRIABLE).add(Moles.ENTITY.get());
    }

    // --- Gameplay loot

    /** What sifting a sett's spoil heap turns up, and what a wild boar roots up. */
    record Loot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            output.accept(Badgers.SPOIL_FINDS, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(12))
                    .add(LootItem.lootTableItem(Items.CLAY_BALL).setWeight(10)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(8))
                    .add(LootItem.lootTableItem(Soils.EARTHWORM.get()).setWeight(6))
                    .add(LootItem.lootTableItem(Items.IRON_NUGGET).setWeight(5))
                    .add(LootItem.lootTableItem(Items.GOLD_NUGGET).setWeight(3))
                    .add(LootItem.lootTableItem(Items.ARROW).setWeight(2))
                    // Now and then a piece of a pot buried long ago.
                    .add(LootItem.lootTableItem(Items.ARMS_UP_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.SKULL_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.HEART_POTTERY_SHERD).setWeight(1))
                    .add(LootItem.lootTableItem(Items.HOWL_POTTERY_SHERD).setWeight(1))));
            output.accept(WildBoars.ROOTING_FINDS, LootTable.lootTable().withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(Items.WHEAT_SEEDS).setWeight(8))
                    .add(LootItem.lootTableItem(Items.BROWN_MUSHROOM).setWeight(5))
                    .add(LootItem.lootTableItem(Items.RED_MUSHROOM).setWeight(3))
                    .add(LootItem.lootTableItem(Items.POTATO).setWeight(4))
                    .add(LootItem.lootTableItem(Items.CARROT).setWeight(3))
                    .add(LootItem.lootTableItem(Soils.EARTHWORM.get()).setWeight(5))
                    .add(LootItem.lootTableItem(Items.STICK).setWeight(5))
                    .add(LootItem.lootTableItem(Items.FLINT).setWeight(4))
                    .add(LootItem.lootTableItem(Items.BONE).setWeight(2))));
        }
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
            sett();
            molehill();
            moleTrap();
            moleChaser();
            tuskMount();
            var items = provider.itemModels();
            for (var egg : List.of(Badgers.SPAWN_EGG, Moles.SPAWN_EGG, WildBoars.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            items.basicItem(Moles.MOLEHILL_SOIL.get());
            // The chaser is too thin to make out as a block in a slot: it has its own picture.
            items.basicItem(Moles.MOLE_CHASER_ITEM.get());
            for (var item : List.of(WildBoars.RAW_WILD_BOAR, WildBoars.COOKED_WILD_BOAR, WildBoars.BOAR_BRISTLES, WildBoars.BOAR_TUSK)) {
                items.basicItem(item.get());
            }
            items.handheldItem(WildBoars.BRISTLE_BRUSH.get());
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /** A box with each face cut from its texture where it lies in the block, its top from {@code top}. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(top).uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /** A small box painted all over from one patch of a texture (u1, v1 to u2, v2). */
        private static void patch(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                float u1, float v1, float u2, float v2) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture).uvs(u1, v1, u2, v2)).end();
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }

        /**
         * The Badger Sett, facing north: a low mound of earth with roots and leaf litter over it, a dark tunnel mouth in its
         * front with a trodden lip, and in front of it the spoil the clan has dug out, from nothing to a big heap.
         */
        private void sett() {
            ModelFile[] models = new ModelFile[3];
            for (int heap = 0; heap < 3; heap++) {
                BlockModelBuilder model = model("badger_sett" + (heap == 0 ? "" : "_spoil_" + heap))
                        .texture("particle", provider.modLoc("block/badger_sett_earth"))
                        .texture("earth", provider.modLoc("block/badger_sett_earth"))
                        .texture("top", provider.modLoc("block/badger_sett_top"))
                        .texture("front", provider.modLoc("block/badger_sett_front"))
                        .texture("spoil", provider.modLoc("block/badger_sett_spoil"));
                // The mound, its front with the tunnel mouth in it.
                model.element().from(1, 0, 5).to(15, 6, 16).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#front").uvs(1, 10, 15, 16);
                        case UP -> face.texture("#top").uvs(1, 5, 15, 16);
                        case DOWN -> face.texture("#earth").uvs(1, 5, 15, 16);
                        case SOUTH -> face.texture("#earth").uvs(1, 10, 15, 16);
                        default -> face.texture("#earth").uvs(5, 10, 16, 16);
                    }
                }).end();
                box(model, 3, 6, 7, 13, 8, 15, "#earth", "#top");
                box(model, 5, 8, 9, 10, 9, 14, "#earth", "#top");
                // The lip of trodden earth at the tunnel mouth.
                box(model, 5, 0, 2, 11, 1, 5, "#spoil", "#spoil");
                if (heap >= 1) {
                    box(model, 1, 0, 0, 6, 2, 4, "#spoil", "#spoil");
                    box(model, 2, 2, 1, 5, 3, 3, "#spoil", "#spoil");
                }
                if (heap >= 2) {
                    box(model, 10, 0, 0, 15, 2, 4, "#spoil", "#spoil");
                    box(model, 11, 2, 0, 14, 3, 3, "#spoil", "#spoil");
                    box(model, 6, 0, 0, 10, 1, 2, "#spoil", "#spoil");
                }
                models[heap] = model;
            }
            provider.getVariantBuilder(Badgers.SETT.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(BadgerSettBlock.SPOIL)])
                    .rotationY(yRotation(state.getValue(BadgerSettBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Badgers.SETT.get(), models[1]);
        }

        /** A molehill: a little heap of fine, crumbly earth in three steps. */
        private void molehill() {
            BlockModelBuilder model = model("molehill")
                    .texture("particle", provider.modLoc("block/molehill"))
                    .texture("soil", provider.modLoc("block/molehill"));
            box(model, 1, 0, 1, 15, 3, 15, "#soil", "#soil");
            box(model, 3, 3, 3, 13, 5, 13, "#soil", "#soil");
            box(model, 5, 5, 5, 11, 6, 11, "#soil", "#soil");
            provider.getVariantBuilder(Moles.MOLEHILL.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(model).build());
        }

        /**
         * The Mole Trap, running north to south: a galvanized tube with a dark hole at each end and a trip in the middle; once
         * it's caught a mole, a red flag on a wire pops up out of its top.
         */
        private void moleTrap() {
            ModelFile[] models = new ModelFile[2];
            for (int caught = 0; caught < 2; caught++) {
                BlockModelBuilder model = model(caught == 1 ? "mole_trap_caught" : "mole_trap")
                        .texture("particle", provider.modLoc("block/mole_trap"))
                        .texture("trap", provider.modLoc("block/mole_trap"));
                // The tube: its sides from the top rows of the texture, its ends from the hole drawn below them.
                model.element().from(5, 0, 1).to(11, 5, 15).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH, SOUTH -> face.texture("#trap").uvs(0, 6, 6, 11);
                        case UP, DOWN -> face.texture("#trap").uvs(1, 0, 15, 6).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
                        default -> face.texture("#trap").uvs(1, 0, 15, 5);
                    }
                }).end();
                if (caught == 1) {
                    // The flag's wire, and the flag.
                    patch(model, 7.5F, 5, 7.5F, 8.5F, 11, 8.5F, "#trap", 8, 6, 9, 12);
                    patch(model, 8.5F, 8.5F, 7.75F, 12.5F, 11, 8.25F, "#trap", 10, 6, 14, 8.5F);
                } else {
                    // The trip, set: a little peg standing up out of the middle.
                    patch(model, 7.5F, 5, 7.5F, 8.5F, 6.5F, 8.5F, "#trap", 8, 6, 9, 7.5F);
                }
                models[caught] = model;
            }
            provider.getVariantBuilder(Moles.MOLE_TRAP.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(MoleTrapBlock.CAUGHT) ? 1 : 0])
                    .rotationY(yRotation(state.getValue(MoleTrapBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Moles.MOLE_TRAP.get(), models[0]);
        }

        /**
         * The Mole Chaser, facing north: a wooden stake with a little box on top and a tail vane behind (its sails are drawn
         * by its renderer, from {@code mole_chaser_sails}, so they can turn).
         */
        private void moleChaser() {
            BlockModelBuilder model = model("mole_chaser")
                    .texture("particle", provider.mcLoc("block/stripped_oak_log"))
                    .texture("stake", provider.mcLoc("block/stripped_oak_log"))
                    .texture("box", provider.mcLoc("block/oak_planks"))
                    .texture("sail", provider.modLoc("block/mole_chaser_sail"));
            box(model, 7, 0, 7, 9, 12, 9, "#stake", "#stake");
            box(model, 6, 12, 5, 10, 15, 11, "#box", "#box");
            // The tail vane, keeping it into the wind.
            patch(model, 7.75F, 12.5F, 11, 8.25F, 15.5F, 15, "#sail", 0, 12, 4, 15);
            provider.horizontalBlock(Moles.MOLE_CHASER.get(), model);
            // The sails, turning on their hub in front of the box.
            BlockModelBuilder sails = provider.models().getBuilder("mole_chaser_sails")
                    .texture("particle", provider.modLoc("block/mole_chaser_sail"))
                    .texture("sail", provider.modLoc("block/mole_chaser_sail"))
                    .texture("hub", provider.mcLoc("block/iron_block"));
            patch(sails, 7, 12.5F, 3.5F, 9, 14.5F, 5, "#hub", 0, 0, 2, 2);
            // Four paddles round the hub, each turned a quarter from the last: red, with white edges.
            patch(sails, 8, 14.5F, 4.1F, 10.5F, 18.5F, 4.5F, "#sail", 0, 0, 3, 5);
            patch(sails, 9, 11, 4.1F, 13, 13.5F, 4.5F, "#sail", 4, 0, 9, 3);
            patch(sails, 5.5F, 8.5F, 4.1F, 8, 12.5F, 4.5F, "#sail", 0, 6, 3, 11);
            patch(sails, 3, 13.5F, 4.1F, 7, 16, 4.5F, "#sail", 4, 6, 9, 9);
        }

        /**
         * The Boar Tusk Mount, facing north: an oak shield with a patch of bristly hide on it, and two tusks curving up and out
         * of it like a pair of crescents.
         */
        private void tuskMount() {
            BlockModelBuilder mount = model("boar_tusk_mount")
                    .texture("particle", provider.mcLoc("block/oak_planks"))
                    .texture("shield", provider.mcLoc("block/oak_planks"))
                    .texture("hide", provider.modLoc("block/boar_hide"))
                    .texture("tusk", provider.modLoc("block/boar_tusk"));
            box(mount, 4, 3, 15, 12, 11, 16, "#shield", "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield", "#shield");
            box(mount, 5, 4, 14, 11, 10, 15, "#hide", "#hide");
            float[][] tusk = {{6, 4, 7, 6, 13}, {5, 6, 6, 8, 13}, {4, 8, 5, 11, 12}, {5, 11, 6, 12, 12}};
            for (int sign : new int[] {-1, 1}) {
                for (float[] piece : tusk) {
                    float x1 = sign < 0 ? piece[0] : 16 - piece[2];
                    float x2 = sign < 0 ? piece[2] : 16 - piece[0];
                    box(mount, x1, piece[1], piece[4], x2, piece[3], piece[4] + 1, "#tusk", "#tusk");
                }
            }
            provider.horizontalBlock(WildBoars.TUSK_MOUNT.get(), mount);
            provider.simpleBlockItem(WildBoars.TUSK_MOUNT.get(), mount);
        }
    }
}
