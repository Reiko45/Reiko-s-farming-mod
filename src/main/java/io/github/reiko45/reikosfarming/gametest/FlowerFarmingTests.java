package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.florist.Arrangement;
import io.github.reiko45.reikosfarming.florist.Bouquets;
import io.github.reiko45.reikosfarming.florist.CutFlowerCropBlock;
import io.github.reiko45.reikosfarming.florist.CutFlowerKind;
import io.github.reiko45.reikosfarming.florist.FloristBenchBlockEntity;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.florist.FlowerFrameBlockEntity;
import io.github.reiko45.reikosfarming.florist.FlowerPressBlock;
import io.github.reiko45.reikosfarming.florist.FlowerPressBlockEntity;
import io.github.reiko45.reikosfarming.florist.FlowerVaseBlockEntity;
import io.github.reiko45.reikosfarming.florist.PressedFlowerItem;
import io.github.reiko45.reikosfarming.florist.WallHangingBlock;
import io.github.reiko45.reikosfarming.florist.WreathBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for flower farming: cut flower crops and shears, the Florist's Bench, bouquets for villagers, vases, wreaths and pressed flowers. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FlowerFarmingTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos BENCH = new BlockPos(2, 1, 2);
    private static final BlockPos WALL = new BlockPos(1, 1, 4);

    private FlowerFarmingTests() {
    }

    @GameTest(template = "empty")
    public static void cutFlowersGrowAndShearsCutTheirBlooms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        for (Floristry.CutFlower flower : Floristry.CUT_FLOWERS) {
            CutFlowerKind kind = flower.kind();
            CutFlowerCropBlock crop = flower.crop().get();
            helper.setBlock(FIELD.below(), Blocks.FARMLAND);
            helper.setBlock(FIELD, crop.getStateForAge(CropBlock.MAX_AGE));

            // Ripe, it gives blooms and its seed; the Almanac lists it.
            List<ItemStack> ripe = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, pos, null);
            helper.assertTrue(count(ripe, flower.bloom().get()) >= 1 && count(ripe, flower.seeds().get()) >= 1,
                    "a ripe " + kind + " should give blooms and seeds, gave " + ripe);
            helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == flower.seeds().get()),
                    "the Almanac should list " + kind);

            // Shears cut three blooms and leave it to flower again; RightClickHarvest leaves it be.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack shears = new ItemStack(Items.SHEARS);
            player.setItemInHand(InteractionHand.MAIN_HAND, shears);
            PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            helper.assertFalse(event.isCanceled(), "right-click harvest shouldn't dig up a cut flower when you hold shears");
            helper.useBlock(FIELD, player);
            helper.assertBlockState(FIELD, state -> state == crop.getStateForAge(CutFlowerCropBlock.CUT_BACK_AGE),
                    () -> kind + " should be cut back to buds");
            helper.assertTrue(shears.getDamageValue() == 1, "cutting wears the shears");
            List<ItemEntity> cut = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            int blooms = cut.stream().filter(item -> item.getItem().is(flower.bloom().get())).mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(blooms == CutFlowerCropBlock.SHEARS_BLOOMS, "shears should cut " + CutFlowerCropBlock.SHEARS_BLOOMS + " "
                    + kind + ", cut " + blooms);
            cut.forEach(ItemEntity::discard);
            // In bud, shears do nothing more.
            helper.useBlock(FIELD, player);
            helper.assertTrue(shears.getDamageValue() == 1, "a plant in bud has nothing to cut");

            // Each bloom is a flower to bees and dyes, and goes on the Florist's Bench.
            ItemStack bloom = new ItemStack(flower.bloom().get());
            helper.assertTrue(bloom.is(ItemTags.FLOWERS) && bloom.is(Floristry.CUT_FLOWERS_TAG) && bloom.is(Floristry.FLORIST_FLOWERS),
                    kind + " should be a flower, a cut flower and a florist's flower");
            helper.assertTrue(Floristry.colorOf(flower.bloom().get()) == kind.color(), kind + " has its own colour in a bouquet");
            ItemStack dye = HotPepperTests.craft(level, List.of(bloom));
            helper.assertTrue(dye.getItem() instanceof DyeItem dyeItem && dyeItem.getDyeColor() == kind.dye(),
                    kind + " should make " + kind.dye() + " dye, made " + dye);
        }
        // Empty-handed, right-click harvest picks a ripe flower and replants it, like any crop.
        CutFlowerCropBlock dahlia = Floristry.DAHLIA.crop().get();
        helper.setBlock(FIELD, dahlia.getStateForAge(CropBlock.MAX_AGE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(event.isCanceled(), "an empty hand harvests ripe dahlias");
        helper.assertBlockState(FIELD, state -> state.is(dahlia) && state.getValue(CropBlock.AGE) == 0, () -> "and replants them");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildFlowersGiveCutFlowerSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        // About 80 times in 1000 at the default 8%.
        int tubers = SakeTests.countDrops(level, pos, Blocks.POPPY, Floristry.DAHLIA.seeds().get(), null, 1000);
        helper.assertTrue(tubers > 0 && tubers < 200, "picking 1000 poppies should give some dahlia tubers, gave " + tubers);
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.CORNFLOWER, Floristry.DELPHINIUM.seeds().get(), null, 1000) > 0,
                "cornflowers give delphinium seeds");
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.OXEYE_DAISY, Floristry.LILY.seeds().get(), null, 1000) > 0,
                "daisies give lily bulbs");
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.POPPY, Floristry.LILY.seeds().get(), null, 1000) == 0,
                "a poppy only gives the red flower's tubers");
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.DANDELION, Floristry.DAHLIA.seeds().get(), null, 500) == 0,
                "dandelions don't give dahlias");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void floristBenchTiesBouquetsAndWreaths(GameTestHelper helper) {
        helper.setBlock(BENCH, Floristry.FLORIST_BENCH.get());
        FloristBenchBlockEntity bench = helper.getBlockEntity(BENCH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item dahlia = Floristry.DAHLIA.bloom().get();
        Item lily = Floristry.LILY.bloom().get();

        // Flowers go on one at a time.
        use(helper, player, new ItemStack(dahlia, 2));
        helper.assertTrue(bench.count() == 1 && player.getMainHandItem().getCount() == 1, "one flower at a time");
        use(helper, player, player.getMainHandItem());
        // Two flowers aren't a bouquet: the paper stays in hand.
        use(helper, player, new ItemStack(Items.PAPER, 2));
        helper.assertTrue(bench.count() == 2 && player.getMainHandItem().getCount() == 2, "two flowers are too few for a bouquet");
        use(helper, player, new ItemStack(lily));
        ItemStack paper = new ItemStack(Items.PAPER, 2);
        use(helper, player, paper);
        helper.assertTrue(bench.count() == 0 && paper.getCount() == 1, "three flowers and a sheet of paper tie a bouquet");
        ItemStack bouquet = find(player, Floristry.BOUQUET.get());
        Arrangement arrangement = bouquet.get(Floristry.ARRANGEMENT.get());
        helper.assertTrue(arrangement != null && arrangement.flowers().equals(List.of(dahlia, dahlia, lily)),
                "the bouquet should hold two dahlias and a lily, held " + arrangement);
        helper.assertTrue(arrangement.colors()[0] == Floristry.colorOf(dahlia), "the most of a flower colours the bouquet first");

        // A wreath takes four, on vines or leaves; vanilla flowers are welcome.
        for (Item flower : List.of(Items.POPPY, Items.CORNFLOWER, Items.OXEYE_DAISY)) {
            use(helper, player, new ItemStack(flower));
        }
        ItemStack vines = new ItemStack(Items.VINE, 2);
        use(helper, player, vines);
        helper.assertTrue(bench.count() == 3 && vines.getCount() == 2, "three flowers are too few for a wreath");
        use(helper, player, new ItemStack(Items.ROSE_BUSH));
        use(helper, player, vines);
        helper.assertTrue(bench.count() == 0 && vines.getCount() == 1, "four flowers on a vine make a wreath");
        ItemStack wreath = find(player, Floristry.WREATH_ITEM.get());
        helper.assertTrue(wreath.getOrDefault(Floristry.ARRANGEMENT.get(), Arrangement.EMPTY).size() == 4, "a wreath of four flowers");

        // Six at most, and an empty hand takes the last one back.
        for (int i = 0; i < Arrangement.MAX; i++) {
            use(helper, player, new ItemStack(Items.ALLIUM));
        }
        ItemStack seventh = new ItemStack(Items.ALLIUM);
        use(helper, player, seventh);
        helper.assertTrue(bench.count() == Arrangement.MAX && seventh.getCount() == 1, "the bench holds six flowers");
        helper.assertFalse(bench.lay(new ItemStack(Items.BREAD)), "only flowers go on the bench");
        player.getInventory().clearContent();
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(bench.count() == Arrangement.MAX - 1 && find(player, Items.ALLIUM).getCount() == 1, "an empty hand takes one back");

        // A wreath hung on a wall keeps its flowers, and drops with them.
        helper.setBlock(WALL, Blocks.STONE);
        BlockPos hung = WALL.relative(Direction.NORTH);
        helper.setBlock(hung, Floristry.WREATH.get().defaultBlockState().setValue(WallHangingBlock.FACING, Direction.NORTH));
        WreathBlockEntity entity = helper.getBlockEntity(hung);
        entity.setArrangement(wreath.get(Floristry.ARRANGEMENT.get()));
        BlockPos at = helper.absolutePos(hung);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(at), helper.getLevel(), at, entity);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Floristry.WREATH_ITEM.get())
                        && wreath.get(Floristry.ARRANGEMENT.get()).equals(drops.get(0).get(Floristry.ARRANGEMENT.get())),
                "a wreath should drop with its flowers, dropped " + drops);
        helper.setBlock(WALL, Blocks.AIR);
        helper.assertBlockNotPresent(Floristry.WREATH.get(), hung);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void villagersLoveABouquetOnceADay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = helper.spawn(EntityType.VILLAGER, FIELD);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack small = bouquet(Items.POPPY, Items.POPPY, Items.DANDELION);
        player.setItemInHand(InteractionHand.MAIN_HAND, small);
        // Handing it over (right-click) gives it to them instead of trading.
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(small.isEmpty(), "the bouquet should be given away");
        int liked = villager.getPlayerReputation(player);
        helper.assertTrue(liked == 3 * Bouquets.GOSSIP_PER_FLOWER, "three flowers should win " + 3 * Bouquets.GOSSIP_PER_FLOWER
                + " reputation, won " + liked);
        helper.assertTrue(Bouquets.hadBouquetToday(villager), "they've had their flowers today");

        // Not another one today.
        ItemStack again = bouquet(Items.POPPY, Items.POPPY, Items.DANDELION);
        helper.assertFalse(Bouquets.give(level, villager, player, again), "one bouquet a day");
        helper.assertTrue(again.getCount() == 1 && villager.getPlayerReputation(player) == liked, "and the second is kept");

        // Tomorrow, a lovely bouquet (five or more flowers of three kinds) is never forgotten.
        villager.getPersistentData().putLong(Bouquets.LAST_BOUQUET_DAY, Bouquets.day(level) - 1);
        ItemStack lovely = bouquet(Floristry.DAHLIA.bloom().get(), Floristry.DAHLIA.bloom().get(), Floristry.LILY.bloom().get(),
                Floristry.LILY.bloom().get(), Floristry.DELPHINIUM.bloom().get());
        helper.assertTrue(Bouquets.give(level, villager, player, lovely), "a new day, a new bouquet");
        int loved = villager.getPlayerReputation(player);
        int lasting = villager.getGossips().getReputation(player.getUUID(), type -> type == GossipType.MAJOR_POSITIVE);
        helper.assertTrue(loved > liked && lasting > 0, "a lovely bouquet should win a lasting good word, reputation " + liked + " -> "
                + loved + ", lasting " + lasting);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vasesHoldFlowersAndPressedFlowersFillFrames(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // A vase takes a bouquet or a single flower, and gives it back.
        helper.setBlock(BENCH, Floristry.FLOWER_VASE.get());
        FlowerVaseBlockEntity vase = helper.getBlockEntity(BENCH);
        ItemStack bread = new ItemStack(Items.BREAD);
        use(helper, player, bread);
        helper.assertTrue(vase.getFlowers().isEmpty() && bread.getCount() == 1, "bread doesn't go in a vase");
        ItemStack bouquet = bouquet(Items.POPPY, Items.POPPY, Items.DANDELION);
        use(helper, player, bouquet);
        helper.assertTrue(vase.getFlowers().is(Floristry.BOUQUET.get()) && bouquet.isEmpty(), "a bouquet stands in the vase");
        ItemStack lily = new ItemStack(Floristry.LILY.bloom().get());
        use(helper, player, lily);
        helper.assertTrue(lily.getCount() == 1, "one thing at a time in a vase");
        player.getInventory().clearContent();
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(vase.getFlowers().isEmpty() && find(player, Floristry.BOUQUET.get()).getCount() == 1, "an empty hand takes it out");
        use(helper, player, lily);
        helper.assertTrue(vase.getFlowers().is(Floristry.LILY.bloom().get()) && lily.isEmpty(), "a single cut flower stands in a vase too");

        // The Flower Press takes up to four of one flower and presses them in half a day.
        BlockPos pressAt = new BlockPos(4, 1, 2);
        helper.setBlock(pressAt, Floristry.FLOWER_PRESS.get());
        FlowerPressBlockEntity press = helper.getBlockEntity(pressAt);
        ItemStack cornflowers = new ItemStack(Items.CORNFLOWER, 5);
        player.setItemInHand(InteractionHand.MAIN_HAND, cornflowers);
        helper.useBlock(pressAt, player);
        helper.assertTrue(press.getContents().getCount() == 4 && cornflowers.getCount() == 1, "four cornflowers go in, one is left");
        helper.assertBlockProperty(pressAt, FlowerPressBlock.LOADED, true);
        ItemStack poppy = new ItemStack(Items.POPPY);
        player.setItemInHand(InteractionHand.MAIN_HAND, poppy);
        helper.useBlock(pressAt, player);
        helper.assertTrue(poppy.getCount() == 1, "one kind of flower at a time");
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pressAt);
        for (int tick = 1; tick < Config.FLOWER_PRESS_TIME.get(); tick++) {
            FlowerPressBlockEntity.serverTick(level, absolute, level.getBlockState(absolute), press);
        }
        helper.assertFalse(press.isPressed(), "not quite pressed yet");
        FlowerPressBlockEntity.serverTick(level, absolute, level.getBlockState(absolute), press);
        helper.assertTrue(press.isPressed() && press.getContents().is(Floristry.PRESSED_FLOWER_ITEM.get())
                        && press.getContents().getCount() == 4 && PressedFlowerItem.flowerOf(press.getContents()) == Items.CORNFLOWER,
                "four Pressed Cornflowers, got " + press.getContents());
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pressAt, player);
        ItemStack pressed = find(player, Floristry.PRESSED_FLOWER_ITEM.get());
        helper.assertTrue(pressed.getCount() == 4 && press.getContents().isEmpty(), "an empty hand takes them out");
        helper.assertBlockProperty(pressAt, FlowerPressBlock.LOADED, false);

        // A Flower Frame hangs on a wall and holds three.
        helper.setBlock(WALL, Blocks.STONE);
        BlockPos frameAt = WALL.relative(Direction.NORTH);
        helper.setBlock(frameAt, Floristry.FLOWER_FRAME.get().defaultBlockState().setValue(WallHangingBlock.FACING, Direction.NORTH));
        FlowerFrameBlockEntity frame = helper.getBlockEntity(frameAt);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, pressed);
        for (int i = 0; i < 4; i++) {
            helper.useBlock(frameAt, player);
        }
        helper.assertTrue(frame.count() == 3 && pressed.getCount() == 1, "a frame holds three pressed flowers");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(frameAt, player);
        helper.assertTrue(frame.count() == 2, "an empty hand takes the last one back");
        helper.succeed();
    }

    private static ItemStack bouquet(Item... flowers) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Item flower : flowers) {
            stacks.add(new ItemStack(flower));
        }
        ItemStack bouquet = new ItemStack(Floristry.BOUQUET.get());
        bouquet.set(Floristry.ARRANGEMENT.get(), Arrangement.of(stacks));
        return bouquet;
    }

    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(BENCH, player);
    }

    private static ItemStack find(Player player, Item item) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
