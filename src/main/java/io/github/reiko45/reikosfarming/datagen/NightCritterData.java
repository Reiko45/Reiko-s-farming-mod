package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlock;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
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
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for raccoons, skunks and opossums, the Live Trap and Skunk Wash. Kept apart from the providers so
 * they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's
 * a recipe provider only to share its helpers; it's never run on its own.)
 */
final class NightCritterData extends RecipeProvider {
    private NightCritterData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Live Trap: a cage of iron bars round a heavy pressure plate (the treadle that drops the door), a nugget handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, NightCritters.LIVE_TRAP_ITEM.get())
                .pattern(" N ")
                .pattern("BBB")
                .pattern("BPB")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('B', Items.IRON_BARS)
                .define('P', Items.HEAVY_WEIGHTED_PRESSURE_PLATE)
                .unlockedBy("has_iron_bars", has(Items.IRON_BARS))
                .save(output);
        // Skunk Wash: vinegar and wood ash (lye) shaken up in a bottle, two to a batch; each gives its bottle back.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, NightCritters.SKUNK_WASH.get(), 2)
                .requires(common("vinegar"))
                .requires(Woodlot.WOOD_ASH.get())
                .requires(Items.GLASS_BOTTLE)
                .unlockedBy("has_wood_ash", has(Woodlot.WOOD_ASH.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What a raccoon takes from a store: anything a mouse would (crops, seeds, fruit, bread, cheese, corn), and eggs, meat
        // and fish too.
        tag.apply(NightCritters.RACCOON_FOOD).addTag(Mice.MOUSE_FOOD).addTag(Tags.Items.EGGS).addOptionalTag(common("egg"))
                .addTag(Tags.Items.FOODS_RAW_MEAT).addTag(Tags.Items.FOODS_COOKED_MEAT).addTag(Tags.Items.FOODS_RAW_FISH)
                .addTag(Tags.Items.FOODS_COOKED_FISH).addTag(Tags.Items.FOODS_COOKIE).addTag(Tags.Items.FOODS_CANDY);
        // What tempts (and breeds) raccoons, and baits a trap for one: sweet things, corn, eggs and fish.
        tag.apply(NightCritters.RACCOON_TREATS).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES, CornDrying.CORN_KERNELS.get())
                .addOptionalTag(common("crops/corn")).addTag(Tags.Items.EGGS).addTag(ItemTags.FISHES);
        // A skunk's: grubs and worms first, then eggs and berries.
        tag.apply(NightCritters.SKUNK_FOOD).add(Soils.EARTHWORM.get(), Items.SWEET_BERRIES).addTag(Tags.Items.EGGS);
        // An opossum's: fruit and eggs.
        tag.apply(NightCritters.OPOSSUM_FOOD).add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES).addTag(Tags.Items.EGGS);
        // What an opossum cleans up off the ground: rotten flesh and rotten eggs.
        tag.apply(NightCritters.OPOSSUM_SCAVENGES).add(Items.ROTTEN_FLESH, Basketry.ROTTEN_EGG.get());
        // What covers a Live Trap: wool, a carpet, canvas.
        tag.apply(NightCritters.TRAP_COVERS).addTag(ItemTags.WOOL).addTag(ItemTags.WOOL_CARPETS).add(Papermaking.CANVAS.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // The stores a raccoon raids at night: crates, nesting boxes, pantry, cellar and bread shelves, drying racks, corn cribs.
        IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block> raids = tag.apply(NightCritters.RACCOON_RAIDS)
                .add(ModRegistries.PRODUCE_CRATE.get(), ChickenCoop.NESTING_BOX.get(), RootCellars.SHELF.get(),
                        Drying.DRYING_RACK.get(), CornDrying.CORN_CRIB.get());
        Pantry.SHELVES.forEach(shelf -> raids.add(shelf.get()));
        BakeShop.SHELVES.forEach(shelf -> raids.add(shelf.get()));
        // Those with a lid it pries off, unless something sits on top: crates.
        tag.apply(NightCritters.LIDDED_STORES).add(ModRegistries.PRODUCE_CRATE.get());
        // Where they sleep the day away: anywhere a hedgehog would, and by logs (a hollow log, a woodpile).
        tag.apply(NightCritters.DEN_COVER).addTag(Hedgehogs.COVER).addTag(BlockTags.LOGS);
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(NightCritters.LIVE_TRAP.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What sends them off (a skunk stamps and sprays, an opossum plays dead, a raccoon drops what it took and runs): dogs,
        // cats, foxes, wolves, ferrets, bears and alligators.
        tag.apply(NightCritters.THREATS).add(EntityType.WOLF, EntityType.CAT, EntityType.OCELOT, EntityType.FOX, EntityType.POLAR_BEAR,
                FarmDogs.ENTITY.get(), HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get(), Ferrets.ENTITY.get(),
                Alligators.ENTITY.get());
        // The Farm Dog sees them off its fields; guinea fowl and geese raise the alarm at them.
        EntityType<?>[] critters = {NightCritters.RACCOON.get(), NightCritters.SKUNK.get(), NightCritters.OPOSSUM.get()};
        tag.apply(FarmDogs.CHASES).add(critters);
        tag.apply(GuineaFowl.INTRUDERS).add(critters);
        tag.apply(Geese.INTRUDERS).add(critters);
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
            liveTrap();
            for (var egg : NightCritters.SPAWN_EGGS) {
                provider.itemModels().withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            provider.itemModels().basicItem(NightCritters.SKUNK_WASH.get());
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

        /** A flat sheet of mesh, seen from both sides, square to {@code axis}. */
        private static void sheet(BlockModelBuilder model, Direction.Axis axis, float x1, float y1, float z1, float x2, float y2, float z2,
                String texture) {
            var element = model.element().from(x1, y1, z1).to(x2, y2, z2);
            switch (axis) {
                case X -> {
                    element.face(Direction.WEST).texture(texture).uvs(z1, 16 - y2, z2, 16 - y1).end();
                    element.face(Direction.EAST).texture(texture).uvs(z1, 16 - y2, z2, 16 - y1).end();
                }
                case Y -> {
                    element.face(Direction.UP).texture(texture).uvs(x1, z1, x2, z2).end();
                    element.face(Direction.DOWN).texture(texture).uvs(x1, z1, x2, z2).end();
                }
                default -> {
                    element.face(Direction.NORTH).texture(texture).uvs(x1, 16 - y2, x2, 16 - y1).end();
                    element.face(Direction.SOUTH).texture(texture).uvs(x1, 16 - y2, x2, 16 - y1).end();
                }
            }
            element.end();
        }

        /**
         * The Live Trap, its door to the north: a long wire-mesh cage on a steel tray, a treadle plate at the back and a handle
         * on top. Set, its door's swung up inside under the roof; sprung, it hangs shut across the front. Covered, a cloth lies
         * over its top, sides and back. Turned to face the way it was placed.
         */
        private void liveTrap() {
            ModelFile[] models = new ModelFile[4];
            for (int i = 0; i < 4; i++) {
                boolean set = (i & 1) == 0;
                boolean covered = (i & 2) != 0;
                String name = "live_trap" + (set ? "" : "_shut") + (covered ? "_covered" : "");
                BlockModelBuilder model = provider.models().getBuilder(name)
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .renderType("cutout")
                        .ao(false)
                        .texture("particle", ReikosFarming.id("block/live_trap_tray"))
                        .texture("mesh", ReikosFarming.id("block/live_trap_mesh"))
                        .texture("door", ReikosFarming.id("block/live_trap_door"))
                        .texture("tray", ReikosFarming.id("block/live_trap_tray"))
                        .texture("plate", ReikosFarming.id("block/live_trap_plate"))
                        .texture("cover", ReikosFarming.id("block/live_trap_cover"));
                // The tray and the treadle plate on it.
                box(model, 3, 0, 1, 13, 0.5F, 15, "#tray");
                box(model, 5, 0.5F, 9, 11, 1, 13, "#plate");
                // The mesh sides, roof and back.
                sheet(model, Direction.Axis.X, 3, 0.5F, 1, 3, 10, 15, "#mesh");
                sheet(model, Direction.Axis.X, 13, 0.5F, 1, 13, 10, 15, "#mesh");
                sheet(model, Direction.Axis.Y, 3, 10, 1, 13, 10, 15, "#mesh");
                sheet(model, Direction.Axis.Z, 3, 0.5F, 15, 13, 10, 15, "#mesh");
                // The frame round the door, and the handle.
                box(model, 2.75F, 0, 0.75F, 3.25F, 10.25F, 1.25F, "#tray");
                box(model, 12.75F, 0, 0.75F, 13.25F, 10.25F, 1.25F, "#tray");
                box(model, 2.75F, 9.75F, 0.75F, 13.25F, 10.25F, 1.25F, "#tray");
                box(model, 7, 10, 6, 9, 11.5F, 6.5F, "#tray");
                box(model, 7, 10, 9.5F, 9, 11.5F, 10, "#tray");
                box(model, 7, 11.5F, 6, 9, 12, 10, "#tray");
                // The door: up under the roof, or down across the front.
                if (set) {
                    sheet(model, Direction.Axis.Y, 3.25F, 9.5F, 1.25F, 12.75F, 9.5F, 10.5F, "#door");
                } else {
                    sheet(model, Direction.Axis.Z, 3.25F, 0.5F, 1.25F, 12.75F, 9.75F, 1.25F, "#door");
                }
                if (covered) {
                    box(model, 2.5F, 10.25F, 1.5F, 13.5F, 10.75F, 15.5F, "#cover");
                    box(model, 2.25F, 2, 1.5F, 2.75F, 10.75F, 15.5F, "#cover");
                    box(model, 13.25F, 2, 1.5F, 13.75F, 10.75F, 15.5F, "#cover");
                    box(model, 2.75F, 2, 15.25F, 13.25F, 10.25F, 15.75F, "#cover");
                }
                models[i] = model;
            }
            provider.getVariantBuilder(NightCritters.LIVE_TRAP.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[(state.getValue(LiveTrapBlock.SET) ? 0 : 1) + (state.getValue(LiveTrapBlock.COVERED) ? 2 : 0)])
                    .rotationY(yRotation(state.getValue(LiveTrapBlock.FACING)))
                    .build());
            provider.simpleBlockItem(NightCritters.LIVE_TRAP.get(), models[0]);
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
