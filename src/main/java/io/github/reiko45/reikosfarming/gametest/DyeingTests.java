package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.DyeCropBlock;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlock;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlockEntity;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.dyeing.VatDye;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.textiles.HarvestSackItem;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the dye crops (indigo, madder, weld) and the Dye Vat. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DyeingTests {
    private static final BlockPos VAT = new BlockPos(2, 1, 2);

    private DyeingTests() {
    }

    // --- The crops

    @GameTest(template = "empty")
    public static void dyeCropsAreCropsThatGiveDyeStuffAndSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        List<Almanac.Entry> almanac = Almanac.entries(level);
        for (DyeCropBlock crop : Dyeing.cropBlocks()) {
            DyePlant plant = crop.plant();
            BlockState ripe = crop.getStateForAge(CropBlock.MAX_AGE);
            helper.assertTrue(ripe.is(BlockTags.CROPS) && ripe.is(BlockTags.MAINTAINS_FARMLAND), crop + " should be a crop");
            helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(ripe), "ripe " + crop + " should be right-click harvestable");
            helper.assertTrue(new ItemStack(plant.seeds()).getItem() instanceof BlockItem block && block.getBlock() == crop,
                    plant.getName() + " seeds should plant " + crop);
            int produce = 0;
            int seeds = 0;
            for (int i = 0; i < 20; i++) {
                for (ItemStack stack : Block.getDrops(ripe, level, pos, null)) {
                    if (stack.is(plant.produce())) {
                        produce += stack.getCount();
                        helper.assertTrue(CropQuality.get(stack) == null, "dye plants aren't food, so they never come out silver or gold");
                    } else if (stack.is(plant.seeds())) {
                        seeds += stack.getCount();
                    } else {
                        helper.fail("a ripe " + crop + " dropped " + stack);
                    }
                }
            }
            helper.assertTrue(produce >= 20 && produce <= 60, "20 ripe " + crop + " should give 1 to 3 each, gave " + produce);
            helper.assertTrue(seeds > 0, "ripe " + crop + " should give seeds too");
            List<ItemStack> young = Block.getDrops(crop.getStateForAge(2), level, pos, null);
            helper.assertTrue(young.size() == 1 && young.getFirst().is(plant.seeds()) && young.getFirst().getCount() == 1,
                    "an unripe " + crop + " should give back its seed, gave " + young);

            helper.assertTrue(SeedMaking.seedFor(new ItemStack(plant.produce())) == plant.seeds(),
                    "the Seed Maker should turn " + plant.getName() + " into its seeds");
            helper.assertTrue(new ItemStack(plant.seeds()).is(ItemTags.CHICKEN_FOOD), plant.getName() + " seeds should feed chickens");
            helper.assertTrue(almanac.stream().anyMatch(entry -> entry.seed() == plant.seeds() && entry.produce() == plant.produce()),
                    plant.getName() + " should have an Almanac page");

            // Crafted, it makes two dye; in a vat it counts as two dyes of its colour.
            VatDye dye = Dyeing.vatDye(new ItemStack(plant.produce()));
            helper.assertTrue(dye != null && dye.color() == plant.color() && dye.dyes() == 2,
                    plant.getName() + " should be two " + plant.color() + " dyes to a vat, is " + dye);
            ItemStack crafted = craft(helper, 1, 1, List.of(new ItemStack(plant.produce())));
            helper.assertTrue(crafted.is(dyeItem(plant.color())) && crafted.getCount() == 2,
                    plant.getName() + " should craft into two " + plant.color() + " dye, made " + crafted);
        }
        helper.assertTrue(DyeCropBlock.stage(0) == 0 && DyeCropBlock.stage(3) == 1 && DyeCropBlock.stage(6) == 2
                && DyeCropBlock.stage(7) == 3, "eight ages should be drawn in four stages");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flowersSometimesGiveDyeSeeds(GameTestHelper helper) {
        checkFlowerSeeds(helper, Blocks.CORNFLOWER, DyePlant.INDIGO);
        checkFlowerSeeds(helper, Blocks.BLUE_ORCHID, DyePlant.INDIGO);
        checkFlowerSeeds(helper, Blocks.POPPY, DyePlant.MADDER);
        checkFlowerSeeds(helper, Blocks.DANDELION, DyePlant.WELD);
        // Other flowers give none (but a cut flower's seeds now and then, see FlowerFarmingTests).
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.OXEYE_DAISY.defaultBlockState(), helper.getLevel(), helper.absolutePos(VAT), null)) {
                helper.assertTrue(stack.is(Items.OXEYE_DAISY) || isCutFlowerSeed(stack), "an oxeye daisy should only drop itself, dropped " + stack);
            }
        }
        helper.succeed();
    }

    /** Whether {@code stack} is the seeds, bulb or tuber of a cut flower, which wild flowers also give now and then. */
    private static boolean isCutFlowerSeed(ItemStack stack) {
        return io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS.stream().anyMatch(flower -> stack.is(flower.seeds().get()));
    }

    /** Picks {@code flower} 300 times: it always drops itself, and now and then {@code plant}'s seeds (10%). */
    private static void checkFlowerSeeds(GameTestHelper helper, Block flower, DyePlant plant) {
        int flowers = 0;
        int seeds = 0;
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : Block.getDrops(flower.defaultBlockState(), helper.getLevel(), helper.absolutePos(VAT), null)) {
                if (stack.is(flower.asItem())) {
                    flowers += stack.getCount();
                } else if (stack.is(plant.seeds())) {
                    seeds += stack.getCount();
                } else if (!isCutFlowerSeed(stack)) {
                    helper.fail(flower + " dropped " + stack);
                }
            }
        }
        helper.assertTrue(flowers == 300, flower + " should still drop itself every time, dropped " + flowers);
        helper.assertTrue(seeds > 0 && seeds < 100, "300 " + flower + " should give about 30 " + plant.getName() + " seeds, gave " + seeds);
    }

    // --- The Dye Vat

    @GameTest(template = "empty")
    public static void vatDyesClothTheColorOfItsBath(GameTestHelper helper) {
        DyeVatBlockEntity vat = placeVat(helper);
        ItemStack linen = new ItemStack(Textiles.LINEN.get(), 8);
        ItemStack blueDye = new ItemStack(Items.BLUE_DYE);
        helper.assertTrue(vat.dyeRefusal(blueDye) == DyeVatBlockEntity.Refusal.NO_WATER, "dye needs water first");
        helper.assertTrue(vat.clothRefusal(linen) == DyeVatBlockEntity.Refusal.NO_WATER, "cloth needs water first");
        helper.assertTrue(vat.addWater(DyeVatBlockEntity.BOTTLE), "a bottle of water should go in");
        helper.assertTrue(vat.dyeRefusal(blueDye) == DyeVatBlockEntity.Refusal.NO_WATER, "a bottle isn't enough to dye in");
        helper.assertBlockProperty(VAT, DyeVatBlock.LEVEL, 1);
        helper.assertTrue(vat.fillWithWater() && vat.isFull(), "a bucket should fill it");
        helper.assertBlockProperty(VAT, DyeVatBlock.LEVEL, DyeVatBlock.MAX_LEVEL);

        // One dye colours four cloth.
        int perDye = Dyeing.clothPerDye();
        helper.assertTrue(vat.addDye(blueDye, false) == 1 && vat.getColor() == DyeColor.BLUE && vat.getCharges() == perDye,
                "a blue dye should make a bath for " + perDye + ", has " + vat.getCharges());
        helper.assertBlockProperty(VAT, DyeVatBlock.DYED, true);
        helper.assertBlockProperty(VAT, DyeVatBlock.COLOR, DyeColor.BLUE);
        helper.assertTrue(vat.dyeRefusal(new ItemStack(Items.RED_DYE)) == DyeVatBlockEntity.Refusal.OTHER_COLOR,
                "red dye shouldn't go in a blue bath");
        helper.assertFalse(vat.dyeRefusal(new ItemStack(Items.DIRT)) == DyeVatBlockEntity.Refusal.NONE, "dirt isn't a dye");
        helper.assertTrue(vat.addCloth(linen, false) == perDye, "the dye should stretch to " + perDye + " linen");
        helper.assertTrue(vat.getCharges() == 0 && vat.isSoaking(), "all the dye should go into the linen");
        helper.assertTrue(vat.takeResults().isEmpty(), "nothing comes out before it's done");

        vat.soak(DyeVatBlockEntity.soakTime());
        helper.assertTrue(vat.isDone(), "the linen should be done after " + DyeVatBlockEntity.soakTime() + " ticks");
        ItemStack blue = vat.takeResults();
        helper.assertTrue(blue.is(Textiles.LINEN.get()) && blue.getCount() == perDye && Dyeing.colorOf(blue) == DyeColor.BLUE,
                perDye + " linen should come out blue, got " + blue + " " + Dyeing.colorOf(blue));
        Component name = blue.get(DataComponents.ITEM_NAME);
        helper.assertTrue(name != null && name.getContents() instanceof TranslatableContents named
                && named.getKey().equals("item.reikosfarming.dyed"), "blue linen should be named for its colour");
        helper.assertTrue(blue.is(Textiles.CLOTH_TAG), "dyed linen is still cloth");
        helper.assertBlockProperty(VAT, DyeVatBlock.DYED, false);
        helper.assertTrue(vat.isFull(), "dyeing doesn't use up the water");

        // A dye plant from the field is two dyes; a bath of another colour dyes blue cloth over.
        helper.assertTrue(vat.addDye(new ItemStack(Dyeing.MADDER_ROOT.get()), false) == 1 && vat.getColor() == DyeColor.RED
                && vat.getCharges() == 2 * perDye, "a madder root should make a red bath for " + 2 * perDye);
        helper.assertTrue(vat.addCloth(blue.copyWithCount(2), false) == 2, "blue linen should go in a red bath");
        vat.soak(DyeVatBlockEntity.soakTime());
        ItemStack red = vat.takeResults();
        helper.assertTrue(Dyeing.colorOf(red) == DyeColor.RED && red.getCount() == 2, "it should come out red, got " + Dyeing.colorOf(red));
        helper.assertTrue(vat.clothRefusal(red) == DyeVatBlockEntity.Refusal.SAME_COLOR, "red linen needs no more red");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clearWaterWashesDyeOut(GameTestHelper helper) {
        DyeVatBlockEntity vat = placeVat(helper);
        vat.fillWithWater();
        ItemStack plain = new ItemStack(Textiles.COTTON_CLOTH.get(), 3);
        helper.assertTrue(vat.clothRefusal(plain) == DyeVatBlockEntity.Refusal.NOT_DYED, "clear water has nothing to wash out of plain cloth");
        ItemStack green = Dyeing.dyed(plain, DyeColor.GREEN);
        helper.assertTrue(vat.addCloth(green, false) == 3, "green cotton should go in to wash");
        helper.assertTrue(vat.dyeRefusal(new ItemStack(Items.GREEN_DYE)) == DyeVatBlockEntity.Refusal.WASHING,
                "no dye while it's washing");
        vat.soak(DyeVatBlockEntity.soakTime());
        ItemStack washed = vat.takeResults();
        helper.assertTrue(washed.getCount() == 3 && Dyeing.colorOf(washed) == null && ItemStack.isSameItemSameComponents(washed, plain),
                "the dye should wash out, leaving plain cotton that stacks with the rest, got " + washed);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestSacksKeepWhatsInThem(GameTestHelper helper) {
        DyeVatBlockEntity vat = placeVat(helper);
        vat.fillWithWater();
        vat.addDye(new ItemStack(Dyeing.WELD_FLOWERS.get()), false);
        ItemStack sack = new ItemStack(Textiles.HARVEST_SACK.get());
        HarvestSackItem.add(sack, new ItemStack(Items.CARROT, 30));
        helper.assertTrue(vat.addCloth(sack, false) == 1, "a Harvest Sack should go in");
        helper.assertTrue(vat.clothRefusal(new ItemStack(Textiles.HARVEST_SACK.get())) == DyeVatBlockEntity.Refusal.BUSY,
                "one sack at a time: it holds things, so it doesn't stack");
        vat.soak(DyeVatBlockEntity.soakTime());
        ItemStack yellow = vat.takeResults();
        helper.assertTrue(yellow.is(Textiles.HARVEST_SACK.get()) && Dyeing.colorOf(yellow) == DyeColor.YELLOW,
                "the sack should come out yellow");
        helper.assertTrue(HarvestSackItem.count(yellow) == 30, "the carrots should still be in it, has " + HarvestSackItem.count(yellow));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClicksFillDyeAndEmptyTheVat(GameTestHelper helper) {
        DyeVatBlockEntity vat = placeVat(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(VAT, player);
        helper.assertTrue(vat.isFull() && player.getMainHandItem().is(Items.BUCKET), "a water bucket should fill the vat");

        // Dye goes in one at a time.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LIME_DYE, 3));
        helper.useBlock(VAT, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 2 && vat.getColor() == DyeColor.LIME
                && vat.getCharges() == Dyeing.clothPerDye(), "a click should stir in one lime dye");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Textiles.LINEN.get(), 2));
        helper.useBlock(VAT, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && vat.getSoaking().getCount() == 2, "a click with linen should put it in");
        // Sneaking takes it out early, plain, and puts its dye back in the bath.
        player.setShiftKeyDown(true);
        helper.useBlock(VAT, player);
        helper.assertTrue(vat.getSoaking().isEmpty() && player.getInventory().countItem(Textiles.LINEN.get()) == 2
                && vat.getCharges() == Dyeing.clothPerDye(), "sneaking should take the linen back and leave the dye in the bath");
        player.setShiftKeyDown(false);

        // Soaked through, any click takes it out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        vat.addCloth(new ItemStack(Textiles.LINEN.get(), 2), false);
        vat.soak(DyeVatBlockEntity.soakTime());
        helper.useBlock(VAT, player);
        int lime = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            lime += stack.is(Textiles.LINEN.get()) && Dyeing.colorOf(stack) == DyeColor.LIME ? stack.getCount() : 0;
        }
        helper.assertTrue(lime == 2 && vat.getSoaking().isEmpty(), "a click should take out the lime linen, took " + lime);

        // An empty bucket scoops out the bath, dye and all.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(VAT, player);
        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET) && vat.getWater() == 0 && vat.getColor() == null,
                "a bucket should scoop the whole bath out");
        helper.assertBlockProperty(VAT, DyeVatBlock.LEVEL, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersAndPipesWorkTheVat(GameTestHelper helper) {
        DyeVatBlockEntity vat = placeVat(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(VAT);
        IFluidHandler water = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(water != null, "pipes should reach the vat");
        helper.assertTrue(water.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava shouldn't go in");
        helper.assertTrue(water.fill(new FluidStack(Fluids.WATER, 1500), IFluidHandler.FluidAction.EXECUTE) == DyeVatBlockEntity.FULL,
                "a bucket's worth of water should go in");
        helper.assertTrue(water.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "nothing drains out");

        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(items != null, "hoppers should reach the vat");
        ItemStack leftDye = items.insertItem(1, new ItemStack(Dyeing.INDIGO_LEAVES.get(), 10), false);
        int perPlant = 2 * Dyeing.clothPerDye();
        int fits = DyeVatBlockEntity.MAX_CHARGES / perPlant;
        helper.assertTrue(leftDye.getCount() == 10 - fits && vat.getCharges() == fits * perPlant,
                "the bath should take " + fits + " indigo, left " + leftDye.getCount());
        ItemStack leftCloth = items.insertItem(0, new ItemStack(Textiles.COTTON_CLOTH.get(), 16), false);
        helper.assertTrue(leftCloth.getCount() == 16 - DyeVatBlockEntity.CAPACITY, "the vat should soak " + DyeVatBlockEntity.CAPACITY + " at a time");
        helper.assertTrue(items.extractItem(0, 64, false).isEmpty(), "hoppers shouldn't take cloth that's still soaking");
        helper.assertTrue(level.getBlockState(pos).getAnalogOutputSignal(level, pos) > 0, "a comparator should see it soaking");
        vat.soak(DyeVatBlockEntity.soakTime());
        helper.assertTrue(level.getBlockState(pos).getAnalogOutputSignal(level, pos) == 15, "a comparator should read 15 when it's done");
        ItemStack out = items.extractItem(0, 64, false);
        helper.assertTrue(out.getCount() == DyeVatBlockEntity.CAPACITY && Dyeing.colorOf(out) == DyeColor.BLUE,
                "hoppers should take the blue cotton out, took " + out);
        helper.succeed();
    }

    // --- What dyed cloth makes

    @GameTest(template = "empty")
    public static void dyedClothMakesBannersAndBeds(GameTestHelper helper) {
        for (DyeColor color : DyeColor.values()) {
            ItemStack cloth = Dyeing.dyed(new ItemStack(color.ordinal() % 2 == 0 ? Textiles.LINEN.get() : Textiles.COTTON_CLOTH.get()), color);
            List<ItemStack> banner = new ArrayList<>(Collections.nCopies(6, cloth));
            banner.addAll(List.of(ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY));
            ItemStack made = craft(helper, 3, 3, banner);
            helper.assertTrue(made.is(bannerOf(color)), "six " + color + " cloth over a stick should make a " + color + " banner, made " + made);
            List<ItemStack> bed = new ArrayList<>(Collections.nCopies(3, cloth));
            bed.addAll(Collections.nCopies(3, new ItemStack(Items.OAK_PLANKS)));
            made = craft(helper, 3, 2, bed);
            helper.assertTrue(made.is(bedOf(color)), "three " + color + " cloth on planks should make a " + color + " bed, made " + made);
        }
        // Plain cloth, or cloth of two colours, makes neither.
        List<ItemStack> plain = new ArrayList<>(Collections.nCopies(6, new ItemStack(Textiles.LINEN.get())));
        plain.addAll(List.of(ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY));
        helper.assertTrue(craft(helper, 3, 3, plain).isEmpty(), "plain linen shouldn't make a banner");
        List<ItemStack> mixed = new ArrayList<>(List.of(Dyeing.dyed(new ItemStack(Textiles.LINEN.get()), DyeColor.RED),
                Dyeing.dyed(new ItemStack(Textiles.LINEN.get()), DyeColor.BLUE), Dyeing.dyed(new ItemStack(Textiles.LINEN.get()), DyeColor.RED)));
        mixed.addAll(Collections.nCopies(3, new ItemStack(Items.OAK_PLANKS)));
        helper.assertTrue(craft(helper, 3, 2, mixed).isEmpty(), "red and blue linen shouldn't make a bed");
        helper.succeed();
    }

    // --- Helpers

    private static DyeVatBlockEntity placeVat(GameTestHelper helper) {
        helper.setBlock(VAT, Dyeing.DYE_VAT.get());
        if (!(helper.getBlockEntity(VAT) instanceof DyeVatBlockEntity vat)) {
            throw new IllegalStateException("no dye vat block entity");
        }
        return vat;
    }

    /** What a crafting grid of {@code width} x {@code height} holding {@code items} makes, or empty. */
    private static ItemStack craft(GameTestHelper helper, int width, int height, List<ItemStack> items) {
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(width, height, items);
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        return recipe.map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static Item dyeItem(DyeColor color) {
        return net.minecraft.world.item.DyeItem.byColor(color);
    }

    private static Item bannerOf(DyeColor color) {
        return net.minecraft.world.level.block.BannerBlock.byColor(color).asItem();
    }

    private static Item bedOf(DyeColor color) {
        return switch (color) {
            case WHITE -> Items.WHITE_BED;
            case ORANGE -> Items.ORANGE_BED;
            case MAGENTA -> Items.MAGENTA_BED;
            case LIGHT_BLUE -> Items.LIGHT_BLUE_BED;
            case YELLOW -> Items.YELLOW_BED;
            case LIME -> Items.LIME_BED;
            case PINK -> Items.PINK_BED;
            case GRAY -> Items.GRAY_BED;
            case LIGHT_GRAY -> Items.LIGHT_GRAY_BED;
            case CYAN -> Items.CYAN_BED;
            case PURPLE -> Items.PURPLE_BED;
            case BLUE -> Items.BLUE_BED;
            case BROWN -> Items.BROWN_BED;
            case GREEN -> Items.GREEN_BED;
            case RED -> Items.RED_BED;
            case BLACK -> Items.BLACK_BED;
        };
    }
}
