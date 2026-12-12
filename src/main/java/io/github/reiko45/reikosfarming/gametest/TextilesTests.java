package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.textiles.FiberCropBlock;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.textiles.HarvestSackItem;
import io.github.reiko45.reikosfarming.textiles.LoomCloth;
import io.github.reiko45.reikosfarming.textiles.RopeBlock;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlock;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for flax and cotton, the Weaving Loom, rope and the Harvest Sack. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TextilesTests {
    private static final BlockPos LOOM = new BlockPos(2, 1, 2);
    /** Fiber a batch of cloth takes, and the passes of the shuttle it takes. */
    private static final int FIBER_PER_BATCH = 3;
    private static final int PASSES = 4;

    private TextilesTests() {
    }

    // --- The crops

    @GameTest(template = "empty")
    public static void fiberCropsAreCropsThatGiveFiberAndSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (FiberCropBlock crop : Textiles.cropBlocks()) {
            BlockState ripe = crop.getStateForAge(CropBlock.MAX_AGE);
            helper.assertTrue(ripe.is(BlockTags.CROPS) && ripe.is(BlockTags.MAINTAINS_FARMLAND), crop + " should be a crop");
            helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(ripe), "ripe " + crop + " should be right-click harvestable");
            helper.assertTrue(new ItemStack(crop.kind().seeds()).getItem() instanceof net.minecraft.world.item.BlockItem block
                    && block.getBlock() == crop, crop.kind().getName() + " seeds should plant " + crop);
            int fiber = 0;
            int seeds = 0;
            for (int i = 0; i < 20; i++) {
                for (ItemStack stack : Block.getDrops(ripe, level, pos, null)) {
                    if (stack.is(crop.kind().fiber())) {
                        fiber += stack.getCount();
                        helper.assertTrue(CropQuality.get(stack) == null, "fiber isn't food, so it never comes out silver or gold");
                    } else if (stack.is(crop.kind().seeds())) {
                        seeds += stack.getCount();
                    } else {
                        helper.fail("a ripe " + crop + " dropped " + stack);
                    }
                }
            }
            helper.assertTrue(fiber >= 20 && fiber <= 60, "20 ripe " + crop + " should give 1 to 3 fiber each, gave " + fiber);
            helper.assertTrue(seeds > 0, "ripe " + crop + " should give seeds too");
            List<ItemStack> young = Block.getDrops(crop.getStateForAge(2), level, pos, null);
            helper.assertTrue(young.size() == 1 && young.getFirst().is(crop.kind().seeds()) && young.getFirst().getCount() == 1,
                    "an unripe " + crop + " should give back its seed, gave " + young);
            // The shared tags: the Seed Maker turns the fiber back into this mod's seeds, and the fiber is c:fiber.
            helper.assertTrue(SeedMaking.seedFor(new ItemStack(crop.kind().fiber())) == crop.kind().seeds(),
                    "the Seed Maker should turn " + crop.kind().getName() + " into its seeds");
            helper.assertTrue(new ItemStack(crop.kind().fiber()).is(Textiles.FIBER), crop.kind().getName() + " should be fiber");
            helper.assertTrue(new ItemStack(crop.kind().seeds()).is(net.minecraft.tags.ItemTags.CHICKEN_FOOD),
                    crop.kind().getName() + " seeds should feed chickens");
        }
        helper.assertTrue(FiberCropBlock.stage(0) == 0 && FiberCropBlock.stage(3) == 1 && FiberCropBlock.stage(6) == 2
                && FiberCropBlock.stage(7) == 3, "eight ages should be drawn in four stages");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grassSometimesDropsFiberSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        Item flax = FiberKind.FLAX.wildSeeds();
        Item cotton = FiberKind.COTTON.wildSeeds();
        int flaxSeeds = 0;
        int cottonSeeds = 0;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null)) {
                if (stack.is(flax)) {
                    flaxSeeds += stack.getCount();
                } else if (stack.is(cotton)) {
                    cottonSeeds += stack.getCount();
                }
            }
        }
        // About 25 of each in 1000 at the default 5%.
        helper.assertTrue(flaxSeeds > 0 && cottonSeeds > 0,
                "1000 grass should give both flax and cotton seeds, got " + flaxSeeds + " and " + cottonSeeds);
        helper.assertTrue(flaxSeeds + cottonSeeds < 150, "too many fiber seeds from grass: " + (flaxSeeds + cottonSeeds));
        // Shears cut the grass itself and give no seeds.
        for (int i = 0; i < 200; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null, null, new ItemStack(Items.SHEARS))) {
                helper.assertFalse(stack.is(flax) || stack.is(cotton), "sheared grass shouldn't drop fiber seeds");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestCraftFlaxAndCottonTakeOver(GameTestHelper helper) {
        boolean replaced = FiberKind.harvestCraftReplaces();
        helper.assertTrue(replaced == HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS),
                "with the integration on, HarvestCraft's crops should replace this mod's exactly when HarvestCraft Crops is there");
        List<Almanac.Entry> almanac = Almanac.entries(helper.getLevel());
        boolean ownFlaxListed = almanac.stream().anyMatch(entry -> entry.seed() == Textiles.FLAX_SEEDS.get());
        helper.assertTrue(ownFlaxListed != replaced, replaced ? "this mod's flax should be left out of the Almanac, for HarvestCraft's"
                : "this mod's flax should have an Almanac page");
        if (!replaced) {
            Almanac.Entry cotton = almanac.stream().filter(entry -> entry.seed() == Textiles.COTTON_SEEDS.get()).findFirst().orElseThrow();
            helper.assertTrue(cotton.produce() == Textiles.COTTON.get() && cotton.kind() == Almanac.Kind.FIELD && cotton.stages() == 8,
                    "cotton's page should show cotton bolls, 8 stages");
            helper.assertTrue(FiberKind.FLAX.wildSeeds() == Textiles.FLAX_SEEDS.get(), "grass should give this mod's flax seeds");
            helper.succeed();
            return;
        }
        Item harvestCraftFlax = item(HarvestCraftCompat.CROPS, "flaxitem");
        Item harvestCraftFlaxSeeds = item(HarvestCraftCompat.CROPS, "flaxseeditem");
        helper.assertTrue(FiberKind.FLAX.wildSeeds() == harvestCraftFlaxSeeds, "grass should give HarvestCraft's flax seeds");
        helper.assertTrue(FiberKind.COTTON.wildSeeds() == item(HarvestCraftCompat.CROPS, "cottonseeditem"),
                "grass should give HarvestCraft's cotton seeds");
        helper.assertTrue(almanac.stream().anyMatch(entry -> entry.seed() == harvestCraftFlaxSeeds && entry.produce() == harvestCraftFlax),
                "HarvestCraft's flax should keep its page, with its own flax as the produce");
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(harvestCraftFlax)) == harvestCraftFlaxSeeds,
                "the Seed Maker should turn HarvestCraft's flax into HarvestCraft's seeds");
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(Textiles.FLAX.get())) == Textiles.FLAX_SEEDS.get(),
                "and this mod's flax into this mod's seeds");
        // HarvestCraft's flax and jute are fiber to the loom and to rope.
        WeavingLoomBlockEntity loom = placeLoom(helper);
        helper.assertTrue(loom.addFiber(new ItemStack(harvestCraftFlax, FIBER_PER_BATCH)) == FIBER_PER_BATCH,
                "HarvestCraft's flax should go on the loom");
        weaveBatch(helper, loom);
        helper.assertTrue(loom.getCloth().is(Textiles.LINEN.get()), "HarvestCraft's flax should weave into Linen");
        helper.assertTrue(new ItemStack(item(HarvestCraftCompat.CROPS, "juteitem")).is(Textiles.FIBER), "jute should be fiber");
        helper.succeed();
    }

    // --- The Weaving Loom

    @GameTest(template = "empty")
    public static void loomWeavesFlaxAndCotton(GameTestHelper helper) {
        WeavingLoomBlockEntity loom = placeLoom(helper);
        helper.assertFalse(loom.canWeave(new ItemStack(Items.DIRT)), "dirt doesn't weave");
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.EMPTY, "an empty loom has nothing to weave");
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.CLOTH, LoomCloth.NONE);

        helper.assertTrue(loom.addFiber(new ItemStack(Textiles.FLAX.get(), 5)) == 5, "five flax should go on");
        helper.assertTrue(loom.addFiber(new ItemStack(Textiles.COTTON.get(), 1)) == 0, "cotton shouldn't go on with flax");
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.CLOTH, LoomCloth.LINEN);
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.PROGRESS, 1);
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.PASSED && loom.getPasses() == 1, "a pass should go across");
        for (int i = 1; i < PASSES - 1; i++) {
            loom.pass();
        }
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.PROGRESS, WeavingLoomBlock.MAX_PROGRESS);
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.WOVEN, "the " + PASSES + "th pass should finish the cloth");
        helper.assertTrue(loom.getCloth().is(Textiles.LINEN.get()) && loom.getCloth().getCount() == 1, "three flax should weave one Linen");
        helper.assertTrue(loom.getFiber().getCount() == 5 - FIBER_PER_BATCH, "a batch should use " + FIBER_PER_BATCH + " flax");
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.NOT_ENOUGH, "two flax aren't enough for a batch");

        // Cotton weaves into Cotton Cloth, and shows white on the warp.
        loom.takeAll();
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.CLOTH, LoomCloth.NONE);
        loom.addFiber(new ItemStack(Textiles.COTTON.get(), FIBER_PER_BATCH));
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.CLOTH, LoomCloth.COTTON);
        weaveBatch(helper, loom);
        helper.assertTrue(loom.getCloth().is(Textiles.COTTON_CLOTH.get()), "cotton should weave into Cotton Cloth");
        helper.assertTrue(new ItemStack(Textiles.LINEN.get()).is(Textiles.CLOTH_TAG) && loom.getCloth().is(Textiles.CLOTH_TAG),
                "both should be cloth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClicksLoadWeaveAndTakeTheCloth(GameTestHelper helper) {
        WeavingLoomBlockEntity loom = placeLoom(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Textiles.COTTON.get(), FIBER_PER_BATCH));
        helper.useBlock(LOOM, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && loom.getFiber().getCount() == FIBER_PER_BATCH,
                "a click with cotton should load it all");

        // An empty hand throws the shuttle, a pass a click, then takes the cloth.
        for (int i = 0; i < PASSES; i++) {
            helper.useBlock(LOOM, player);
        }
        helper.assertTrue(loom.getCloth().is(Textiles.COTTON_CLOTH.get()), "four clicks should weave the cloth");
        helper.useBlock(LOOM, player);
        helper.assertTrue(loom.getCloth().isEmpty() && player.getInventory().countItem(Textiles.COTTON_CLOTH.get()) == 1,
                "the next click should take the cloth");

        // Sneaking takes back fiber that's waiting.
        player.getInventory().clearContent();
        loom.addFiber(new ItemStack(Textiles.COTTON.get(), 2));
        player.setShiftKeyDown(true);
        helper.useBlock(LOOM, player);
        helper.assertTrue(loom.getFiber().isEmpty() && player.getInventory().countItem(Textiles.COTTON.get()) == 2,
                "sneaking should take the cotton back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneAndHoppersWorkTheLoom(GameTestHelper helper) {
        WeavingLoomBlockEntity loom = placeLoom(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(LOOM), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the loom");
        helper.assertTrue(handler.insertItem(WeavingLoomBlockEntity.FIBER, new ItemStack(Textiles.FLAX.get(), FIBER_PER_BATCH), false).isEmpty(),
                "flax should go in");
        helper.assertTrue(handler.insertItem(WeavingLoomBlockEntity.FIBER, new ItemStack(Items.DIRT), false).getCount() == 1,
                "dirt shouldn't go in");
        helper.assertTrue(handler.extractItem(WeavingLoomBlockEntity.FIBER, 64, false).isEmpty(), "hoppers shouldn't take the fiber");

        BlockPos beside = LOOM.east();
        for (int i = 0; i < PASSES; i++) {
            helper.setBlock(beside, Blocks.REDSTONE_BLOCK);
            helper.assertBlockProperty(LOOM, WeavingLoomBlock.POWERED, true);
            helper.setBlock(beside, Blocks.AIR);
        }
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOOM);
        helper.assertTrue(level.getBlockState(pos).getAnalogOutputSignal(level, pos) > 0, "a comparator should see the cloth");
        ItemStack cloth = handler.extractItem(WeavingLoomBlockEntity.CLOTH, 64, false);
        helper.assertTrue(cloth.is(Textiles.LINEN.get()) && cloth.getCount() == 1, "four redstone pulses should weave a Linen, got " + cloth);
        helper.succeed();
    }

    // --- Rope

    @GameTest(template = "empty")
    public static void ropeHangsLengthensAndFalls(GameTestHelper helper) {
        BlockPos beam = new BlockPos(2, 4, 2);
        BlockPos top = beam.below();
        helper.setBlock(beam, Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        ServerLevel level = helper.getLevel();
        RopeBlock rope = Textiles.ROPE.get();
        helper.assertTrue(rope.defaultBlockState().canSurvive(level, helper.absolutePos(top)), "rope should hang under a block");
        helper.assertFalse(rope.defaultBlockState().canSurvive(level, helper.absolutePos(new BlockPos(0, 2, 0))),
                "rope shouldn't hang in the air");
        helper.setBlock(top, rope.defaultBlockState());
        helper.assertTrue(helper.getBlockState(top).is(BlockTags.CLIMBABLE), "rope should be climbable");

        // Right-clicking with rope lengthens it at the bottom, down to the stone.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Textiles.ROPE_ITEM.get(), 5));
        helper.useBlock(top, player);
        helper.useBlock(top, player);
        helper.assertBlockPresent(rope, new BlockPos(2, 2, 2));
        helper.assertBlockPresent(rope, new BlockPos(2, 1, 2));
        helper.useBlock(top, player);
        helper.assertBlockNotPresent(rope, top.north());
        helper.assertTrue(player.getMainHandItem().getCount() == 3,
                "two lengths should be used, and none once it reaches the ground, has " + player.getMainHandItem().getCount());
        helper.assertBlockProperty(top, RopeBlock.END, false);
        helper.assertBlockProperty(new BlockPos(2, 1, 2), RopeBlock.END, true);

        // Cut it at the top and the rest falls, dropping itself.
        level.destroyBlock(helper.absolutePos(top), true);
        helper.assertBlockNotPresent(rope, new BlockPos(2, 2, 2));
        helper.assertBlockNotPresent(rope, new BlockPos(2, 1, 2));
        helper.assertItemEntityCountIs(Textiles.ROPE_ITEM.get(), new BlockPos(2, 2, 2), 3, 3);
        helper.succeed();
    }

    // --- The Harvest Sack

    @GameTest(template = "empty")
    public static void harvestSackPicksUpProduceButNotSeeds(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        ItemStack sack = new ItemStack(Textiles.HARVEST_SACK.get());
        player.getInventory().setItem(5, sack);

        ItemEntity carrots = pickUp(helper, player, new ItemStack(Items.CARROT, 20));
        helper.assertFalse(carrots.isAlive(), "the carrots should be picked up");
        ItemStack held = player.getInventory().getItem(5);
        helper.assertTrue(HarvestSackItem.count(held) == 20 && player.getInventory().countItem(Items.CARROT) == 0,
                "the carrots should go into the open sack, not the inventory");
        pickUp(helper, player, new ItemStack(Items.WHEAT_SEEDS, 4));
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT_SEEDS) == 4 && HarvestSackItem.count(held) == 20,
                "seeds should go to the inventory for replanting");
        // Silver carrots are carrots too, kept apart from plain ones.
        pickUp(helper, player, CropQuality.withQuality(new ItemStack(Items.CARROT, 3), Quality.SILVER));
        helper.assertTrue(HarvestSackItem.getContents(held).size() == 2 && HarvestSackItem.count(held) == 23,
                "silver carrots should go in, as their own stack");

        // Tied shut, it leaves produce to the inventory.
        HarvestSackItem.setOpen(held, false);
        pickUp(helper, player, new ItemStack(Items.POTATO, 5));
        helper.assertTrue(player.getInventory().countItem(Items.POTATO) == 5 && HarvestSackItem.count(held) == 23,
                "a tied sack shouldn't pick anything up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullSackLeavesTheRestToTheInventory(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sack = new ItemStack(Textiles.HARVEST_SACK.get());
        int almostFull = HarvestSackItem.STACKS * 64 - 4;
        helper.assertTrue(HarvestSackItem.add(sack, new ItemStack(Items.BEETROOT, almostFull)) == almostFull, "beetroots should go in");
        helper.assertTrue(HarvestSackItem.add(sack, new ItemStack(Items.CARROT)) == 0, "a full sack has no slot for carrots");
        helper.assertFalse(HarvestSackItem.canHold(new ItemStack(Items.DIRT)), "dirt isn't produce");
        helper.assertFalse(HarvestSackItem.canHold(new ItemStack(Items.WHEAT_SEEDS)), "seeds aren't produce");
        helper.assertTrue(HarvestSackItem.canHold(new ItemStack(Textiles.FLAX.get())), "flax is produce");
        player.getInventory().setItem(0, sack);
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        pickUp(helper, player, new ItemStack(Items.BEETROOT, 10));
        helper.assertTrue(HarvestSackItem.count(player.getInventory().getItem(0)) == HarvestSackItem.STACKS * 64
                && player.getInventory().countItem(Items.BEETROOT) == 6, "4 should top up the sack and 6 go to the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestSackEmptiesIntoAChest(GameTestHelper helper) {
        BlockPos chest = new BlockPos(2, 1, 2);
        helper.setBlock(chest, Blocks.CHEST);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sack = new ItemStack(Textiles.HARVEST_SACK.get());
        HarvestSackItem.add(sack, new ItemStack(Items.CARROT, 40));
        HarvestSackItem.add(sack, new ItemStack(Textiles.COTTON.get(), 12));
        player.setItemInHand(InteractionHand.MAIN_HAND, sack);

        BlockPos pos = helper.absolutePos(chest);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setShiftKeyDown(true);
        sack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(HarvestSackItem.getContents(sack).isEmpty(), "sneak-clicking a chest should empty the sack into it");
        IItemHandler storage = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        int carrots = 0;
        int cotton = 0;
        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack stack = storage.getStackInSlot(i);
            carrots += stack.is(Items.CARROT) ? stack.getCount() : 0;
            cotton += stack.is(Textiles.COTTON.get()) ? stack.getCount() : 0;
        }
        helper.assertTrue(carrots == 40 && cotton == 12, "the chest should hold 40 carrots and 12 cotton, has " + carrots + " and " + cotton);
        // Right-clicking in the air ties it shut, and again opens it.
        player.setShiftKeyDown(false);
        sack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(HarvestSackItem.isOpen(sack), "a right-click should tie the sack shut");
        sack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(HarvestSackItem.isOpen(sack), "another should open it");
        helper.succeed();
    }

    // --- Recipes

    @GameTest(template = "empty")
    public static void ropeStringAndSackRecipesExist(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("rope", "lead_from_rope", "harvest_sack", "painting_from_cloth", "weaving_loom", "weaving/linen",
                "weaving/cotton_cloth")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should be there");
        }
        // HarvestCraft 2 Crops has its own "two fiber make a string" recipe.
        helper.assertTrue(recipes.byKey(ReikosFarming.id("string_from_fiber")).isPresent() != HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS),
                "this mod's string recipe should only be there without HarvestCraft Crops");
        helper.succeed();
    }

    // --- Helpers

    private static WeavingLoomBlockEntity placeLoom(GameTestHelper helper) {
        helper.setBlock(LOOM, Textiles.WEAVING_LOOM.get());
        if (!(helper.getBlockEntity(LOOM) instanceof WeavingLoomBlockEntity loom)) {
            throw new IllegalStateException("no loom block entity");
        }
        return loom;
    }

    /** Throws the shuttle until a batch is woven. */
    private static void weaveBatch(GameTestHelper helper, WeavingLoomBlockEntity loom) {
        for (int i = 0; i < PASSES; i++) {
            WeavingLoomBlockEntity.Pass pass = loom.pass();
            helper.assertTrue(pass == (i == PASSES - 1 ? WeavingLoomBlockEntity.Pass.WOVEN : WeavingLoomBlockEntity.Pass.PASSED),
                    "pass " + (i + 1) + " did " + pass);
        }
    }

    /** Drops {@code stack} at the player's feet and has them walk over it. */
    private static ItemEntity pickUp(GameTestHelper helper, Player player, ItemStack stack) {
        ItemEntity entity = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), stack);
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        entity.playerTouch(player);
        return entity;
    }

    private static Item item(String modId, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(modId, path));
    }
}
