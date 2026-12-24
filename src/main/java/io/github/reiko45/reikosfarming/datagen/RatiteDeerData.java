package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.deer.AntlerHaftingRecipe;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the big birds (ostriches and emus, their Giant Eggs, plumes and meat, and the Feather Duster),
 * for the deer farm (fallow deer, venison, shed antlers, Antler Handles, the Antler Mount and the Antler Chandelier) and for the
 * Game Fence they need to keep them in. Kept apart from the providers so they stay readable; they call {@link #recipes},
 * {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 */
final class RatiteDeerData extends RecipeProvider {
    /** How many feathers an ostrich plume splits into. */
    static final int FEATHERS_PER_PLUME = 2;
    /** How many Antler Handles a shed antler is cut into. */
    static final int HANDLES_PER_ANTLER = 2;
    /** How much bone meal a shed antler mills into. */
    static final int BONE_MEAL_PER_ANTLER = 4;

    private RatiteDeerData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        gameFence(output);
        ratites(output);
        deer(output);
    }

    private static void gameFence(RecipeOutput output) {
        // Log posts with iron mesh strung between them, twice the height of a fence.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GameFences.GAME_FENCE_ITEM.get(), 4)
                .pattern("LBL")
                .pattern("LBL")
                .define('L', ItemTags.LOGS)
                .define('B', Items.IRON_BARS)
                .unlockedBy("has_iron_bars", has(Items.IRON_BARS))
                .save(output);
        // A gate of mesh in a log frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, GameFences.GAME_FENCE_GATE_ITEM.get())
                .pattern("BLB")
                .pattern("BLB")
                .define('L', ItemTags.LOGS)
                .define('B', Items.IRON_BARS)
                .unlockedBy("has_game_fence", has(GameFences.GAME_FENCE_ITEM.get()))
                .save(output);
    }

    private static void ratites(RecipeOutput output) {
        // Steaks from the big birds, cooked like any meat.
        cook(output, Ratites.RAW_OSTRICH.get(), Ratites.OSTRICH_STEAK.get(), "has_raw_ostrich");
        cook(output, Ratites.RAW_EMU.get(), Ratites.EMU_STEAK.get(), "has_raw_emu");
        // One giant egg (as much as two dozen hen's eggs) makes an omelette for the whole farm.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Ratites.GIANT_OMELETTE.get())
                .requires(Ratites.GIANT_EGGS)
                .requires(ModTags.Items.MILK)
                .requires(Items.BOWL)
                .unlockedBy("has_giant_egg", has(Ratites.GIANT_EGGS))
                .save(output);
        // An ostrich plume pulls apart into feathers, or ties onto a stick as a Feather Duster (as a rhea's feathers do too).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.FEATHER, FEATHERS_PER_PLUME)
                .requires(Ratites.OSTRICH_PLUME.get())
                .unlockedBy("has_ostrich_plume", has(Ratites.OSTRICH_PLUME.get()))
                .save(output, ReikosFarming.id("feathers_from_ostrich_plume"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Ratites.FEATHER_DUSTER.get())
                .pattern("PPP")
                .pattern(" T ")
                .pattern(" S ")
                .define('P', io.github.reiko45.reikosfarming.ratite.Rheas.DUSTER_PLUMES)
                .define('T', Tags.Items.STRINGS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_ostrich_plume", has(Ratites.OSTRICH_PLUME.get()))
                .unlockedBy("has_rhea_feather", has(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA_FEATHER.get()))
                .save(output);
    }

    private static void deer(RecipeOutput output) {
        cook(output, Deer.RAW_VENISON.get(), Deer.VENISON_STEAK.get(), "has_raw_venison");
        Ingredient venison = Ingredient.of(Deer.RAW_VENISON.get());
        output.accept(ReikosFarming.id("smokehouse/smoked_venison"),
                new SmokehouseRecipe("", CookingBookCategory.FOOD, venison, new ItemStack(Deer.SMOKED_VENISON.get()), 0.0F, 2400), null);
        output.accept(ReikosFarming.id("drying/venison_jerky"),
                new DryingRecipe("", CookingBookCategory.FOOD, venison, new ItemStack(Deer.VENISON_JERKY.get()), 0.0F, 3600), null);
        // A hunter's stew of venison, roots and mushrooms.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Deer.VENISON_STEW.get())
                .requires(Deer.VENISON_STEAK.get())
                .requires(Tags.Items.CROPS_POTATO)
                .requires(Tags.Items.CROPS_CARROT)
                .requires(Tags.Items.MUSHROOMS)
                .requires(Items.BOWL)
                .unlockedBy("has_venison_steak", has(Deer.VENISON_STEAK.get()))
                .save(output);

        // A shed antler (a fallow deer's or a reindeer's) is cut into handles, or ground down in the Grain Mill for bone meal.
        TagKey<Item> antlers = io.github.reiko45.reikosfarming.reindeer.Reindeer.ANTLERS;
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Deer.ANTLER_HANDLE.get(), HANDLES_PER_ANTLER)
                .requires(antlers)
                .unlockedBy("has_shed_antler", has(antlers))
                .save(output);
        output.accept(ReikosFarming.id("milling/bone_meal_from_shed_antler"),
                new MillingRecipe(Ingredient.of(antlers), 1, new ItemStack(Items.BONE_MEAL, BONE_MEAL_PER_ANTLER)), null);
        // An Antler Handle fitted to a tool (in the crafting grid, the handle and the tool) makes it last longer.
        SpecialRecipeBuilder.special(AntlerHaftingRecipe::new).save(output, ReikosFarming.id("antler_hafting"));

        // A pair of antlers on a wooden shield, for the wall (elk and moose antlers make mounts of their own: see ElkFerretData).
        TagKey<Item> mountAntlers = io.github.reiko45.reikosfarming.elk.ElkMoose.MOUNT_ANTLERS;
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Deer.ANTLER_MOUNT_ITEM.get())
                .pattern("A A")
                .pattern(" S ")
                .define('A', mountAntlers)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_shed_antler", has(antlers))
                .save(output);
        // Antlers bound into a ring, hung from a chain, with a candle on each point.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Deer.ANTLER_CHANDELIER_ITEM.get())
                .pattern("KCK")
                .pattern("AAA")
                .pattern("K K")
                .define('K', ItemTags.CANDLES)
                .define('C', Items.CHAIN)
                .define('A', antlers)
                .unlockedBy("has_shed_antler", has(antlers))
                .save(output);
    }

    /** A meat cooked in a furnace, a smoker or over a campfire. */
    private static void cook(RecipeOutput output, Item raw, Item cooked, String unlock) {
        Ingredient ingredient = Ingredient.of(raw);
        String name = BuiltInRegistries.ITEM.getKey(cooked).getPath();
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy(unlock, has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What the big birds eat: grain, roots and fruit. Deer browse fruit and roots.
        tag.apply(Ratites.FOOD).add(Items.WHEAT, Items.BEETROOT, Items.MELON_SLICE, Items.SWEET_BERRIES);
        tag.apply(Deer.FOOD).add(Items.APPLE, Items.CARROT, Items.SWEET_BERRIES, Items.GLOW_BERRIES);

        // Giant eggs are eggs, wherever eggs go (HarvestCraft reads c:egg).
        Item ostrichEgg = Ratites.OSTRICH_EGG.get();
        Item emuEgg = Ratites.EMU_EGG.get();
        tag.apply(Ratites.GIANT_EGGS).add(ostrichEgg, emuEgg);
        tag.apply(Tags.Items.EGGS).add(ostrichEgg, emuEgg);
        tag.apply(common("egg")).add(ostrichEgg, emuEgg);
        tag.apply(Tags.Items.FEATHERS).add(Ratites.OSTRICH_PLUME.get());

        // The meats, raw and cooked, under the names other mods look for them by.
        meat(tag, "ostrich", Ratites.RAW_OSTRICH.get(), Ratites.OSTRICH_STEAK.get());
        meat(tag, "emu", Ratites.RAW_EMU.get(), Ratites.EMU_STEAK.get());
        meat(tag, "venison", Deer.RAW_VENISON.get(), Deer.VENISON_STEAK.get());
        tag.apply(ItemTags.MEAT).add(Deer.SMOKED_VENISON.get(), Deer.VENISON_JERKY.get());
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(Deer.SMOKED_VENISON.get());
        tag.apply(common("cookedvenison")).add(Deer.SMOKED_VENISON.get());
        tag.apply(Tags.Items.FOODS_SOUP).add(Deer.VENISON_STEW.get());
        tag.apply(Tags.Items.FOODS).add(Ratites.GIANT_OMELETTE.get(), Deer.VENISON_JERKY.get(), Deer.VENISON_STEW.get());

        tag.apply(Tags.Items.TOOLS).add(Ratites.FEATHER_DUSTER.get());
        // Tools an Antler Handle fits: anything with a haft or a hilt.
        tag.apply(Deer.HAFTABLE).addTag(ItemTags.AXES).addTag(ItemTags.PICKAXES).addTag(ItemTags.SHOVELS).addTag(ItemTags.HOES)
                .addTag(ItemTags.SWORDS).addOptionalTag(common("tools/knife"));
        tag.apply(ItemTags.WOODEN_FENCES).add(GameFences.GAME_FENCE_ITEM.get());
        tag.apply(ItemTags.FENCES).add(GameFences.GAME_FENCE_ITEM.get());
        tag.apply(ItemTags.FENCE_GATES).add(GameFences.GAME_FENCE_GATE_ITEM.get());
    }

    private static void meat(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag, String name,
            Item raw, Item cooked) {
        tag.apply(ItemTags.MEAT).add(raw, cooked);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(cooked);
        tag.apply(common("rawmeats/raw" + name)).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/raw" + name));
        tag.apply(common("raw" + name)).add(raw);
        tag.apply(common("cooked" + name)).add(cooked);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        Block fence = GameFences.GAME_FENCE.get();
        Block gate = GameFences.GAME_FENCE_GATE.get();
        // The Game Fence is a wooden fence (so fences join it and pens count it) too tall to jump; its gate is a fence gate.
        tag.apply(BlockTags.FENCES).add(fence);
        tag.apply(BlockTags.WOODEN_FENCES).add(fence);
        tag.apply(BlockTags.FENCE_GATES).add(gate);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(fence, gate, Deer.ANTLER_MOUNT.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Deer.ANTLER_CHANDELIER.get());
        // What a frightened ostrich, emu or deer can leap: a fence, a wall or a shut gate, one block high. Not a Game Fence.
        tag.apply(GameFences.LEAPABLE).addTag(BlockTags.FENCES).addTag(BlockTags.WALLS).addTag(BlockTags.FENCE_GATES);
        tag.apply(GameFences.LEAP_PROOF).add(fence, gate);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> ostrich = Ratites.OSTRICH.get();
        EntityType<?> emu = Ratites.EMU.get();
        EntityType<?> deer = Deer.ENTITY.get();
        // All three leap ordinary fences when they're frightened, and are farm stock: fed at troughs, herded by the dog, cared
        // for and leaving manure, and they ride in a livestock trailer. Deer graze paddocks and leave a Raw Hide like a cow.
        tag.apply(GameFences.LEAPERS).add(ostrich, emu, deer);
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(ostrich, emu, deer);
        tag.apply(FarmDogs.HERDS).add(ostrich, emu, deer);
        tag.apply(AnimalCare.CARED_FOR).add(ostrich, emu, deer);
        tag.apply(Composting.MAKES_MANURE).add(ostrich, emu, deer);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(ostrich, emu, deer);
        tag.apply(RotationalGrazing.GRAZERS).add(deer);
        tag.apply(io.github.reiko45.reikosfarming.leather.Tanning.HIDE_ANIMALS).add(deer);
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
            gameFence();
            gameFenceGate();
            antlerMount();
            antlerChandelier();
            var items = provider.itemModels();
            for (var egg : List.of(Ratites.OSTRICH_SPAWN_EGG, Ratites.EMU_SPAWN_EGG, Deer.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : Ratites.GOODS) {
                items.basicItem(item.get());
            }
            items.handheldItem(Ratites.FEATHER_DUSTER.get());
            for (var item : Deer.GOODS) {
                items.basicItem(item.get());
            }
            items.basicItem(GameFences.GAME_FENCE_ITEM.get());
            items.basicItem(GameFences.GAME_FENCE_GATE_ITEM.get());
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * A box with each face cut from its texture where it lies in the block (a box taller than a block repeats the
         * texture, cut where it lies in its own block).
         */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            float v1 = 16 - (y2 > 16 ? y2 - 16 : y2);
            float v2 = 16 - (y1 >= 16 ? y1 - 16 : y1);
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, v1, x2, v2);
                    default -> face.texture(texture).uvs(z1, v1, z2, v2);
                }
            }).end();
        }

        /** A box two blocks tall, in two halves so each half's sides take the whole of the texture. */
        private static void tallBox(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
                String texture) {
            box(model, x1, y1, z1, x2, Math.min(y2, 16), z2, texture);
            box(model, x1, Math.max(y1, 16), z1, x2, y2, z2, texture);
        }

        /**
         * The Game Fence: a log post two blocks tall, and to each side a panel of iron mesh under a top rail. The mesh is see-through
         * ({@code cutout}).
         */
        private void gameFence() {
            BlockModelBuilder post = model("game_fence_post")
                    .texture("particle", provider.mcLoc("block/spruce_log"))
                    .texture("post", provider.mcLoc("block/spruce_log"))
                    .texture("top", provider.mcLoc("block/spruce_log_top"));
            for (int y : new int[] {0, 16}) {
                post.element().from(6, y, 6).to(10, y + 16, 10).allFaces((side, face) -> {
                    if (side.getAxis().isVertical()) {
                        face.texture("#top").uvs(6, 6, 10, 10);
                    } else {
                        face.texture("#post").uvs(6, 0, 10, 16);
                    }
                }).end();
            }
            BlockModelBuilder side = model("game_fence_side").renderType("cutout")
                    .texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("rail", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("mesh", provider.modLoc("block/game_fence_mesh"));
            tallBox(side, 7.5F, 0, 0, 8.5F, 29, 6, "#mesh");
            box(side, 7, 29, 0, 9, 31, 6, "#rail");
            box(side, 7, 1, 0, 9, 2, 6, "#rail");
            provider.fourWayBlock(GameFences.GAME_FENCE.get(), post, side);
        }

        /**
         * The Game Fence Gate: two tall log stiles and a mesh panel between them (along x, facing south, as vanilla's gate
         * models are). Open, the panel splits into two leaves swung back against the stiles. In a wall it stays as it is.
         */
        private void gameFenceGate() {
            BlockModelBuilder closed = gateModel("game_fence_gate");
            for (float x : new float[] {0, 14}) {
                tallBox(closed, x, 0, 7, x + 2, 32, 9, "#post");
            }
            tallBox(closed, 2, 0, 7.5F, 14, 29, 8.5F, "#mesh");
            box(closed, 2, 29, 7, 14, 31, 9, "#rail");
            box(closed, 2, 1, 7, 14, 3, 9, "#rail");
            BlockModelBuilder open = gateModel("game_fence_gate_open");
            for (float x : new float[] {0, 14}) {
                tallBox(open, x, 0, 7, x + 2, 32, 9, "#post");
                tallBox(open, x + 0.5F, 0, 9, x + 1.5F, 29, 15, "#mesh");
                box(open, x, 29, 9, x + 2, 31, 15, "#rail");
                box(open, x, 1, 9, x + 2, 3, 15, "#rail");
            }
            provider.fenceGateBlock(GameFences.GAME_FENCE_GATE.get(), closed, open, closed, open);
        }

        private BlockModelBuilder gateModel(String name) {
            return model(name).renderType("cutout")
                    .texture("particle", provider.mcLoc("block/spruce_log"))
                    .texture("post", provider.mcLoc("block/spruce_log"))
                    .texture("rail", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("mesh", provider.modLoc("block/game_fence_mesh"));
        }

        /**
         * The Antler Mount, facing north (its back to a wall on the south): a dark oak shield, a bony brow, and two antlers rising
         * and spreading from it, each a beam with a brow tine and a flat palm.
         */
        private void antlerMount() {
            BlockModelBuilder mount = model("antler_mount")
                    .texture("particle", provider.mcLoc("block/dark_oak_planks"))
                    .texture("shield", provider.mcLoc("block/dark_oak_planks"))
                    .texture("antler", provider.modLoc("block/antler"));
            box(mount, 4, 3, 15, 12, 12, 16, "#shield");
            box(mount, 5, 2, 15, 11, 3, 16, "#shield");
            box(mount, 6, 6, 13, 10, 9, 15, "#antler");
            for (int sign : new int[] {-1, 1}) {
                float x = sign < 0 ? 5 : 10;
                box(mount, x, 7, 12, x + 1, 13, 14, "#antler");
                float outer = sign < 0 ? 2 : 11;
                box(mount, outer, 12, 11, outer + 3, 13, 14, "#antler");
                float tip = sign < 0 ? 1 : 13;
                box(mount, tip, 12, 10, tip + 2, 16, 13, "#antler");
                box(mount, x, 9, 10, x + 1, 10, 12, "#antler");
            }
            provider.horizontalBlock(Deer.ANTLER_MOUNT.get(), mount);
            provider.simpleBlockItem(Deer.ANTLER_MOUNT.get(), mount);
        }

        /**
         * The Antler Chandelier: a chain stem down to a bony hub, two antler beams across with a third between them, tines rising
         * from the beams, and a candle in a cup at each corner (where its flames are drawn; see the block).
         */
        private void antlerChandelier() {
            BlockModelBuilder chandelier = model("antler_chandelier")
                    .texture("particle", provider.modLoc("block/antler"))
                    .texture("antler", provider.modLoc("block/antler"))
                    .texture("candle", provider.mcLoc("block/candle"))
                    .texture("chain", provider.mcLoc("block/chain"));
            box(chandelier, 7.5F, 7, 7.5F, 8.5F, 16, 8.5F, "#chain");
            box(chandelier, 6.5F, 4, 6.5F, 9.5F, 7, 9.5F, "#antler");
            box(chandelier, 2, 5, 2, 14, 6.5F, 4, "#antler");
            box(chandelier, 2, 5, 12, 14, 6.5F, 14, "#antler");
            box(chandelier, 7, 5, 4, 9, 6.5F, 12, "#antler");
            for (float x : new float[] {6, 9.5F}) {
                box(chandelier, x, 6.5F, 2.5F, x + 1, 8.5F, 3.5F, "#antler");
                box(chandelier, x, 6.5F, 12.5F, x + 1, 8.5F, 13.5F, "#antler");
            }
            for (float x : new float[] {2, 12}) {
                for (float z : new float[] {2, 12}) {
                    box(chandelier, x, 6.5F, z, x + 2, 7, z + 2, "#antler");
                    // A candle cut from vanilla's candle texture (its body is the 2 x 6 strip at the bottom left, its top above).
                    chandelier.element().from(x + 0.5F, 7, z + 0.5F).to(x + 1.5F, 9, z + 1.5F).allFaces((side, face) -> {
                        if (side.getAxis().isVertical()) {
                            face.texture("#candle").uvs(0, 6, 1, 7);
                        } else {
                            face.texture("#candle").uvs(0, 8, 1, 10);
                        }
                    }).end();
                }
            }
            provider.simpleBlock(Deer.ANTLER_CHANDELIER.get(), chandelier);
            provider.simpleBlockItem(Deer.ANTLER_CHANDELIER.get(), chandelier);
        }
    }
}
