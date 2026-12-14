package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.paper.LabelBlock;
import io.github.reiko45.reikosfarming.paper.LabelBlockEntity;
import io.github.reiko45.reikosfarming.paper.PaperFrame;
import io.github.reiko45.reikosfarming.paper.PaperPressBlock;
import io.github.reiko45.reikosfarming.paper.PaperPressBlockEntity;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.paper.PressContents;
import io.github.reiko45.reikosfarming.paper.SeedPacketItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for hemp and papermaking: the crop and Canvas, the Paper Press and its three frames, Seed Packets and Labels. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PapermakingTests {
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);

    private PapermakingTests() {
    }

    // --- Hemp

    @GameTest(template = "empty")
    public static void hempGrowsIntoFiberAndSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        BlockPos pos = helper.absolutePos(FIELD);
        CropBlock crop = Papermaking.HEMP_CROP.get();
        helper.assertTrue(crop.defaultBlockState().is(BlockTags.CROPS), "hemp is an ordinary crop");
        int hemp = 0;
        int seeds = 0;
        for (int i = 0; i < 20; i++) {
            for (ItemStack stack : Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, pos, null)) {
                if (stack.is(Papermaking.HEMP.get())) {
                    hemp += stack.getCount();
                } else if (stack.is(Papermaking.HEMP_SEEDS.get())) {
                    seeds += stack.getCount();
                }
            }
        }
        helper.assertTrue(hemp >= 20 && hemp <= 60, "20 ripe hemp plants should give 1 to 3 hemp each, gave " + hemp);
        helper.assertTrue(seeds > 0, "ripe hemp gives seeds too");
        List<ItemStack> young = Block.getDrops(crop.getStateForAge(3), level, pos, null);
        helper.assertTrue(young.size() == 1 && young.getFirst().is(Papermaking.HEMP_SEEDS.get()), "young hemp gives back its seed, gave " + young);
        helper.assertTrue(crop.getStateForAge(CropBlock.MAX_AGE).getBlock() instanceof CropBlock
                && io.github.reiko45.reikosfarming.paper.HempCropBlock.stage(0) == 0
                && io.github.reiko45.reikosfarming.paper.HempCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");

        // The shared tags: fiber (string, rope, the loom), crops, HarvestCraft's paper plants; the seeds are seeds a Seed Bag,
        // Seed Packet and Oil Press take.
        ItemStack stalk = new ItemStack(Papermaking.HEMP.get());
        helper.assertTrue(stalk.is(Textiles.FIBER) && stalk.is(Papermaking.FIBER_HEMP) && stalk.is(Tags.Items.CROPS)
                && stalk.is(Papermaking.CROPS_HEMP) && stalk.is(Papermaking.PAPER_PLANTS), "hemp is c:fiber, c:crops and c:paper_plants");
        ItemStack seed = new ItemStack(Papermaking.HEMP_SEEDS.get());
        helper.assertTrue(seed.is(Tags.Items.SEEDS) && seed.is(ModTags.Items.SEED_BAG_SEEDS) && seed.is(OilPressing.OIL_SEEDS)
                && SeedPacketItem.canHold(seed), "hemp seeds go in seed bags and packets, and press for oil");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildHempGrowsInThePlainsGrass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item seeds = Papermaking.HEMP_SEEDS.get();
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, null, 400) == 0, "desert grass shouldn't drop hemp seeds"));
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, null, 1000);
            // About 40 in 1000 at the default 4%.
            helper.assertTrue(found > 0 && found < 120, "1000 plains grass should give some hemp seeds, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.TAIGA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, null, 1000) > 0, "taiga grass gives hemp seeds too"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hempWeavesIntoCanvasAndTwistsIntoRope(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(PRESS, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = helper.getBlockEntity(PRESS);
        helper.assertTrue(loom.addFiber(new ItemStack(Papermaking.HEMP.get(), 3)) == 3, "hemp should go on the loom");
        int passes = loom.passesNeeded();
        for (int i = 0; i < passes; i++) {
            loom.pass();
        }
        helper.assertTrue(loom.getCloth().is(Papermaking.CANVAS.get()) && loom.getCloth().getCount() == 1,
                "three hemp weave a Canvas, got " + loom.getCloth());
        ItemStack canvas = new ItemStack(Papermaking.CANVAS.get());
        helper.assertTrue(canvas.is(Textiles.CLOTH_TAG) && canvas.is(Dyeing.VAT_DYEABLE), "Canvas is cloth, and dyes in the Dye Vat");

        // Hemp is fiber, so three in a column twist into rope.
        ItemStack hemp = new ItemStack(Papermaking.HEMP.get());
        CraftingInput column = CraftingInput.of(1, 3, List.of(hemp, hemp, hemp));
        ItemStack rope = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, column, level)
                .map(holder -> holder.value().assemble(column, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(rope.is(Textiles.ROPE_ITEM.get()), "three hemp in a column make rope, got " + rope);

        // Four hemp seeds press into cooking oil.
        helper.setBlock(PRESS.east(), OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS.east());
        helper.assertTrue(press.addSeeds(new ItemStack(Papermaking.HEMP_SEEDS.get(), 4)) == 4, "hemp seeds go in the oil press");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.PRESSED, "four of them press");
        helper.assertTrue(press.getOil().is(OilPressTests.cookingOil()), "into cooking oil, got " + press.getOil());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wanderingTradersSellPacketsOfHempSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        boolean sold = generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                .anyMatch(offer -> offer != null && offer.getResult().is(Papermaking.SEED_PACKET.get())
                        && SeedPacketItem.contents(offer.getResult()).item() == Papermaking.HEMP_SEEDS.get());
        helper.assertTrue(sold, "wandering traders should sell a packet of hemp seeds");
        helper.succeed();
    }

    // --- The Paper Press

    @GameTest(template = "empty")
    public static void pressTurnedByHandMakesPaperFromHemp(GameTestHelper helper) {
        helper.setBlock(PRESS, Papermaking.PAPER_PRESS.get());
        PaperPressBlockEntity press = helper.getBlockEntity(PRESS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Papermaking.HEMP.get(), 2));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getPulp().getCount() == 2 && player.getMainHandItem().isEmpty(), "the hemp should go in the vat");
        helper.assertBlockProperty(PRESS, PaperPressBlock.CONTENTS, PressContents.PULP);
        helper.assertTrue(press.turnByHand() == PaperPressBlockEntity.Press.NO_WATER, "it can't make pulp without water");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getWater() == 1000 && player.getMainHandItem().is(Items.BUCKET), "a bucket of water pours into the vat");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(PRESS, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a stick doesn't go in");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = PaperPressBlockEntity.handTurns();
        for (int i = 1; i < turns; i++) {
            helper.useBlock(PRESS, player);
            helper.assertTrue(press.getOutput().isEmpty(), "turn " + i + " of " + turns + " shouldn't press it yet");
            if (i == 1) {
                helper.assertTrue(helper.getBlockState(PRESS).getValue(PaperPressBlock.PRESS) > 0, "the plate comes down as it's turned");
            }
        }
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOutput().is(Items.PAPER) && press.getOutput().getCount() == 3,
                "the last turn presses three Paper from a hemp, has " + press.getOutput());
        helper.assertTrue(press.getPulp().getCount() == 1 && press.getWater() == 750, "one hemp and a quarter bucket are used");
        helper.assertBlockProperty(PRESS, PaperPressBlock.FILLED, true);
        helper.assertBlockProperty(PRESS, PaperPressBlock.PRESS, 0);

        // An empty-handed click takes the paper.
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOutput().isEmpty() && player.getInventory().countItem(Items.PAPER) == 3, "the paper should be taken");
        helper.assertBlockProperty(PRESS, PaperPressBlock.FILLED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void packetFrameSealsSeedsIntoStackingPackets(GameTestHelper helper) {
        helper.setBlock(PRESS, Papermaking.PAPER_PRESS.get());
        PaperPressBlockEntity press = helper.getBlockEntity(PRESS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(PRESS, player);
        helper.assertBlockProperty(PRESS, PaperPressBlock.FRAME, PaperFrame.PACKET);
        int each = PaperPressBlockEntity.seedsPerPacket();

        press.addWater(PaperPressBlockEntity.CAPACITY);
        helper.assertTrue(press.add(new ItemStack(Items.SUGAR_CANE, 3)) == 3, "sugar cane is pulp");
        helper.assertTrue(press.add(new ItemStack(Items.WHEAT_SEEDS, each + 8)) == each + 8, "wheat seeds go in the seed tray");
        helper.assertTrue(press.getSeeds().is(Items.WHEAT_SEEDS), "the seeds aren't pulp");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, "a packet should be pressed");
        ItemStack packets = press.getOutput();
        BulkContents inside = SeedPacketItem.contents(packets);
        helper.assertTrue(packets.is(Papermaking.SEED_PACKET.get()) && packets.getCount() == 1 && inside.item() == Items.WHEAT_SEEDS
                && inside.count() == each, "a packet of " + each + " wheat seeds, got " + packets + " holding " + inside);
        helper.assertTrue(press.getSeeds().getCount() == 8, "the seeds sealed in it come out of the tray");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.NO_SEEDS,
                "eight seeds aren't enough for a packet");
        helper.assertTrue(press.add(new ItemStack(Items.WHEAT_SEEDS, each - 8)) == each - 8, "more wheat seeds go in");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, "then a second packet");
        helper.assertTrue(press.getOutput().getCount() == 2, "packets of the same seeds stack, has " + press.getOutput());
        helper.assertTrue(Component.translatable("item.reikosfarming.seed_packet.of", new ItemStack(Items.WHEAT_SEEDS).getHoverName()).getString()
                .equals(press.getOutput().getHoverName().getString()), "it's called a Packet of Wheat Seeds");

        // A packet of other seeds can't go on top of them.
        helper.assertTrue(press.add(new ItemStack(Items.BEETROOT_SEEDS, each)) == each, "beetroot seeds go in");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.FULL, "the wheat packets are in the way");
        helper.assertTrue(press.takeOutput().getCount() == 2, "the wheat packets come out");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, "then beetroot can be packed");
        helper.assertTrue(SeedPacketItem.contents(press.getOutput()).item() == Items.BEETROOT_SEEDS, "into a packet of beetroot seeds");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void framesPressLabelsAndPaperFromCaneAndBamboo(GameTestHelper helper) {
        helper.setBlock(PRESS, Papermaking.PAPER_PRESS.get());
        PaperPressBlockEntity press = helper.getBlockEntity(PRESS);
        press.addWater(PaperPressBlockEntity.CAPACITY);
        helper.assertTrue(press.swapFrame() == PaperFrame.PACKET && press.swapFrame() == PaperFrame.LABEL, "the frames go sheet, packet, label");
        helper.assertBlockProperty(PRESS, PaperPressBlock.FRAME, PaperFrame.LABEL);
        helper.assertTrue(press.add(new ItemStack(Papermaking.HEMP.get())) == 1, "hemp goes in");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, "labels should be pressed");
        helper.assertTrue(press.getOutput().is(Papermaking.LABEL_ITEM.get()) && press.getOutput().getCount() == 8,
                "a hemp makes eight Labels, got " + press.getOutput());
        press.takeOutput();
        helper.assertTrue(press.swapFrame() == PaperFrame.SHEET, "and back to the sheet frame");

        assertPresses(helper, press, new ItemStack(Items.SUGAR_CANE, 3), new ItemStack(Items.PAPER, 4));
        assertPresses(helper, press, new ItemStack(Items.BAMBOO, 4), new ItemStack(Items.PAPER, 2));
        helper.assertTrue(press.add(new ItemStack(Items.BAMBOO)) == 1, "a bamboo goes in");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.NOT_ENOUGH, "one bamboo isn't enough");
        press.add(new ItemStack(Items.BAMBOO, 3));
        press.press(PaperPressBlockEntity.pressTime());
        press.takeOutput();
        helper.assertTrue(press.add(new ItemStack(Items.STICK)) == 0, "sticks aren't pulp");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "papyrusitem"), 2),
                    new ItemStack(Items.PAPER, 3));
        }
        helper.succeed();
    }

    private static void assertPresses(GameTestHelper helper, PaperPressBlockEntity press, ItemStack pulp, ItemStack expected) {
        helper.assertTrue(press.add(pulp) == pulp.getCount(), pulp + " should go in the vat");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, pulp + " should press");
        ItemStack made = press.takeOutput();
        helper.assertTrue(ItemStack.isSameItem(made, expected) && made.getCount() == expected.getCount(),
                pulp + " should press into " + expected + ", got " + made);
        helper.assertTrue(press.getPulp().isEmpty(), "all of " + pulp + " should be used");
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsThePressAndARainCollectorFillsIt(GameTestHelper helper) {
        helper.setBlock(PRESS, Papermaking.PAPER_PRESS.get());
        helper.setBlock(PRESS.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(PRESS.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        helper.setBlock(PRESS.east(), ModRegistries.RAIN_COLLECTOR.get());
        if (helper.getBlockEntity(PRESS.east()) instanceof RainCollectorBlockEntity collector) {
            collector.setWater(1000);
        }
        PaperPressBlockEntity press = helper.getBlockEntity(PRESS);
        helper.assertTrue(press.add(new ItemStack(Papermaking.HEMP.get())) == 1, "hemp goes in");
        helper.succeedWhen(() -> {
            helper.assertTrue(press.getPower() > 0, "the windmill should be turning the screw");
            helper.assertTrue(press.getOutput().is(Items.PAPER) && press.getOutput().getCount() == 3,
                    "the wind should press paper with water drawn from the collector, has " + press.getOutput() + " and "
                            + press.getWater() + " mB");
        });
    }

    @GameTest(template = "empty")
    public static void hoppersAndPipesFeedThePress(GameTestHelper helper) {
        helper.setBlock(PRESS, Papermaking.PAPER_PRESS.get());
        PaperPressBlockEntity press = helper.getBlockEntity(PRESS);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PRESS);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
        helper.assertTrue(items != null && fluids != null, "hoppers and pipes should reach the press");
        helper.assertTrue(items.insertItem(PaperPressBlockEntity.PULP, new ItemStack(Papermaking.HEMP.get(), 4), false).isEmpty(), "hemp goes in");
        helper.assertTrue(items.insertItem(PaperPressBlockEntity.PULP, new ItemStack(Items.WHEAT_SEEDS), false).getCount() == 1,
                "seeds don't go in the vat");
        helper.assertTrue(items.insertItem(PaperPressBlockEntity.OUTPUT, new ItemStack(Items.PAPER), false).getCount() == 1,
                "nothing goes in where the paper comes out");
        helper.assertTrue(items.extractItem(PaperPressBlockEntity.PULP, 4, false).isEmpty(), "the pulp can't be taken back out");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava shouldn't go in");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 500), IFluidHandler.FluidAction.EXECUTE) == 500, "water should");
        helper.assertTrue(fluids.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "water doesn't come back out");
        helper.assertTrue(press.press(PaperPressBlockEntity.pressTime()) == PaperPressBlockEntity.Press.MADE, "it should press");
        helper.assertTrue(helper.getBlockState(PRESS).getAnalogOutputSignal(level, pos) > 0, "a comparator reads the paper waiting");
        helper.assertTrue(items.extractItem(PaperPressBlockEntity.OUTPUT, 64, false).is(Items.PAPER), "a hopper should take the paper");
        helper.succeed();
    }

    // --- Seed Packets

    @GameTest(template = "empty")
    public static void seedPacketSowsAPatchOrTearsOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        int each = 32;
        ItemStack packets = SeedPacketItem.packet(new ItemStack(Items.WHEAT_SEEDS), each, 2);
        helper.assertTrue(packets.getCount() == 2 && packets.getMaxStackSize() == 64, "packets of the same seeds stack");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, packets);
        BlockPos middle = helper.absolutePos(new BlockPos(2, 0, 2));
        InteractionResult sown = packets.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(middle).add(0, 0.5, 0), Direction.UP, middle, false)));
        helper.assertTrue(sown.consumesAction(), "using a packet on farmland sows it, got " + sown);
        int planted = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.WHEAT)) {
                    planted++;
                }
            }
        }
        helper.assertTrue(planted == 25, "a packet sows the whole 5 by 5 patch, sowed " + planted);
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT_SEEDS) == each - 25, "the seeds left over come back");
        helper.assertTrue(packets.getCount() == 1, "one packet is used");

        // Used again on the sown field, there's no room: the packet stays shut.
        InteractionResult full = packets.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(middle.above()), Direction.UP, middle.above(), false)));
        helper.assertTrue(!full.consumesAction() && packets.getCount() == 1, "a full field leaves the packet shut, got " + full);
        // Right-clicked in the air, it tears open.
        packets.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT_SEEDS) == each - 25 + each && packets.isEmpty(),
                "tearing the packet open gives its seeds back");
        helper.succeed();
    }

    // --- Labels

    @GameTest(template = "empty")
    public static void labelsShowAnItemAndANameOnAChest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos chest = new BlockPos(2, 1, 2);
        BlockPos label = chest.north();
        helper.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack named = new ItemStack(Papermaking.LABEL_ITEM.get(), 2);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Seeds"));
        player.setItemInHand(InteractionHand.MAIN_HAND, named);
        BlockPos chestPos = helper.absolutePos(chest);
        named.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(chestPos).relative(Direction.NORTH, 0.4375), Direction.NORTH, chestPos, false)));
        helper.assertBlockPresent(Papermaking.LABEL.get(), label);
        BlockState state = helper.getBlockState(label);
        helper.assertTrue(state.getValue(LabelBlock.FACE) == AttachFace.WALL && LabelBlock.out(state) == Direction.NORTH,
                "the label sticks on the chest's side, facing out");
        helper.assertTrue(Math.abs(LabelBlock.gap(level, helper.absolutePos(label), state) - 1.0 / 16.0) < 1.0e-6,
                "it sits a pixel in, on the chest's face");
        BlockState onFront = Papermaking.LABEL.get().defaultBlockState().setValue(LabelBlock.FACING, Direction.EAST);
        helper.assertTrue(LabelBlock.gap(level, helper.absolutePos(chest.east()), onFront) == 0.0,
                "on the chest's front it stays out at the edge, over the latch");
        LabelBlockEntity entity = helper.getBlockEntity(label);
        helper.assertTrue(entity.writing() != null && entity.writing().getString().equals("Seeds"), "a name from an anvil is written on it");

        // Right-click with an item to show it; it isn't used up.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 5));
        helper.useBlock(label, player);
        helper.assertTrue(entity.getIcon().is(Items.WHEAT_SEEDS) && entity.getIcon().getCount() == 1
                && player.getMainHandItem().getCount() == 5, "the label shows wheat seeds, and keeps none of them");
        // A dye changes the ink.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE, 2));
        helper.useBlock(label, player);
        helper.assertTrue(entity.getInk() == DyeColor.BLUE && player.getMainHandItem().getCount() == 1, "blue dye inks it blue");
        // With an empty hand, it opens what it's stuck on.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos labelPos = helper.absolutePos(label);
        InteractionResult opened = helper.getBlockState(label).useWithoutItem(level, player,
                new BlockHitResult(Vec3.atCenterOf(labelPos), Direction.NORTH, labelPos, false));
        helper.assertTrue(opened.consumesAction(), "right-clicking the label opens the chest behind it, got " + opened);
        // Sneaking, it takes the item off.
        player.setShiftKeyDown(true);
        helper.useBlock(label, player);
        helper.assertTrue(entity.getIcon().isEmpty(), "sneak-clicking takes the item off");

        // Broken, it keeps its name.
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(label), level, labelPos, entity);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Papermaking.LABEL_ITEM.get())
                && "Seeds".equals(drops.getFirst().getHoverName().getString()), "a label drops itself with its name, dropped " + drops);
        // Take the chest away and it falls off.
        helper.setBlock(chest, Blocks.AIR);
        helper.assertBlockNotPresent(Papermaking.LABEL.get(), label);
        // On top of a block it lies flat; it won't stick to air.
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.BARREL);
        BlockState flat = Papermaking.LABEL.get().defaultBlockState().setValue(LabelBlock.FACE, AttachFace.FLOOR);
        helper.assertTrue(flat.canSurvive(level, helper.absolutePos(new BlockPos(0, 2, 0))), "a label lies on top of a barrel");
        helper.assertFalse(flat.canSurvive(level, helper.absolutePos(new BlockPos(4, 3, 4))), "but not on air");
        helper.succeed();
    }
}
