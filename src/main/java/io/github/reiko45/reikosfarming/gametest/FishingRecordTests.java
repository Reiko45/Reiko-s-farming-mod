package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.BassEntity;
import io.github.reiko45.reikosfarming.gamefish.FishCatch;
import io.github.reiko45.reikosfarming.gamefish.FishRecords;
import io.github.reiko45.reikosfarming.gamefish.FishRecordsPayload;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import io.github.reiko45.reikosfarming.gamefish.GameFish;
import io.github.reiko45.reikosfarming.gamefish.GameFishing;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlock;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlock.Quarter;
import io.github.reiko45.reikosfarming.gamefish.RecordBoardBlockEntity;
import io.github.reiko45.reikosfarming.gamefish.TrophyMountBlock;
import io.github.reiko45.reikosfarming.gamefish.TrophyMountBlockEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the fishing records, the board they're on, and the mount for a trophy. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FishingRecordTests {
    private static final String BATCH = "fishing_records";

    private FishingRecordTests() {
    }

    // ---- The records

    @GameTest(template = "empty", batch = BATCH)
    public static void theBiggestGoesOnTheBoard(GameTestHelper helper) {
        FishRecords book = new FishRecords();
        UUID ann = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        Item bass = GameFish.RAW_BASS.get();
        helper.assertTrue(book.put(ann, bass, new FishCatch(1.0F, "Ann", 1)) == FishRecords.Standing.FIRST, "somebody has to be first");
        helper.assertTrue(book.put(ann, bass, new FishCatch(0.8F, "Ann", 1)) == FishRecords.Standing.ORDINARY, "a smaller one changes nothing");
        helper.assertTrue(book.put(bob, bass, new FishCatch(0.5F, "Bob", 2)) == FishRecords.Standing.ORDINARY, "nor does somebody else's");
        helper.assertTrue(book.put(bob, bass, new FishCatch(0.9F, "Bob", 2)) == FishRecords.Standing.PERSONAL_BEST, "but Bob's getting better");
        helper.assertTrue(book.put(bob, bass, new FishCatch(1.6F, "Bob", 3)) == FishRecords.Standing.RECORD, "and there it is");
        CompoundTag saved = book.save(new CompoundTag(), helper.getLevel().registryAccess());
        FishRecords read = FishRecords.load(saved, helper.getLevel().registryAccess());
        helper.assertTrue(new FishCatch(1.6F, "Bob", 3).equals(read.record(bass)), "the record's kept: " + read.record(bass));
        helper.assertTrue(read.own(ann, bass).best().weight() == 1.0F && read.own(ann, bass).count() == 2 && read.own(bob, bass).count() == 3, "with everybody's own");
        List<FishRecordsPayload.Row> rows = read.rows(ann);
        helper.assertTrue(rows.size() == 1 && rows.getFirst().own().orElseThrow().weight() == 1.0F && rows.getFirst().record().angler().equals("Bob"), "and Ann sees hers by Bob's: " + rows);
        List<Item> kinds = FishRecords.kinds();
        helper.assertTrue(kinds.size() == 11 && kinds.getFirst() == bass && kinds.contains(Items.COD), "the board has a line for each kind: " + kinds);
        helper.assertTrue(kinds.stream().allMatch(fish -> FishSize.of(fish) != null && FishSize.of(fish).entity().isPresent()), "and all of them can be weighed and hung up");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whatYouCatchIsWeighed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Settings settings = new Settings().hold(Config.WEIGH_FISH, true);
        Player angler = helper.makeMockPlayer(GameType.SURVIVAL);
        BassEntity bass = GameFish.BASS.get().create(level);
        bass.setWeight(5.0F);
        ItemStack caught = new ItemStack(GameFish.RAW_BASS.get());
        GameFishing.weigh(level, angler, List.of(caught), bass);
        FishCatch prize = FishCatch.of(caught);
        helper.assertTrue(prize != null && prize.weight() == 5.0F && prize.angler().equals(angler.getScoreboardName()), "a big one's a trophy: " + prize);
        helper.assertTrue(caught.getMaxStackSize() == 1 && !caught.getHoverName().equals(new ItemStack(caught.getItem()).getHoverName()), "and called one: " + caught.getHoverName());
        helper.assertTrue(FishRecords.get(level.getServer()).own(angler.getUUID(), caught.getItem()).best().equals(prize), "it's in the records");
        ItemStack ordinary = new ItemStack(GameFish.RAW_BASS.get());
        bass.setWeight(1.0F);
        GameFishing.weigh(level, angler, List.of(ordinary), bass);
        helper.assertTrue(ItemStack.isSameItemSameComponents(ordinary, new ItemStack(GameFish.RAW_BASS.get())), "an ordinary one stacks with the rest");
        helper.assertTrue(FishRecords.get(level.getServer()).own(angler.getUUID(), caught.getItem()).count() == 2, "though it counts");
        helper.assertTrue(MarketPrices.fairValue(caught, 0) >= MarketPrices.fairValue(ordinary, 0) * 8, "and the trophy fetches far more: " + MarketPrices.fairValue(caught, 0));
        ItemStack boot = new ItemStack(Items.LEATHER_BOOTS);
        ItemStack salmon = new ItemStack(Items.SALMON);
        GameFishing.weigh(level, angler, List.of(boot, salmon), null);
        helper.assertTrue(FishCatch.of(boot) == null && FishRecords.get(level.getServer()).own(angler.getUUID(), Items.SALMON).count() == 1, "salmon are weighed too, and boots aren't");
        settings.hold(Config.WEIGH_FISH, false);
        GameFishing.weigh(level, angler, List.of(new ItemStack(Items.SALMON)), null);
        helper.assertTrue(FishRecords.get(level.getServer()).own(angler.getUUID(), Items.SALMON).count() == 1, "it can be turned off");
        settings.back();
        helper.succeed();
    }

    // ---- The board

    @GameTest(template = ShoreYard.YARD, batch = BATCH)
    public static void theBoardGoesUpAndComesDownInOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A wall three wide and three high, with the player to the north of it.
        for (int x = 10; x <= 12; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 13), Blocks.STONE);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos right = new BlockPos(12, 1, 12);
        // From the north, x goes down to the right: this is the wall's lower left corner.
        BlockPos corner = hang(helper, player, right);
        helper.assertTrue(corner != null, "up it goes");
        BlockState state = helper.getBlockState(right);
        helper.assertTrue(state.getValue(RecordBoardBlock.FACING) == Direction.NORTH && state.getValue(RecordBoardBlock.QUARTER) == Quarter.LOWER_LEFT, "from the corner: " + state);
        for (Quarter quarter : Quarter.values()) {
            BlockPos at = RecordBoardBlock.quarterAt(state, helper.absolutePos(right), quarter);
            helper.assertTrue(level.getBlockState(at).equals(state.setValue(RecordBoardBlock.QUARTER, quarter)), "all four quarters of it: " + quarter);
            helper.assertTrue(level.getBlockEntity(at) instanceof RecordBoardBlockEntity == (quarter == Quarter.LOWER_LEFT), "written on once");
        }
        helper.assertTrue(helper.getBlockState(new BlockPos(11, 2, 12)).is(GameFish.RECORD_BOARD.get()), "up and to the right");
        level.destroyBlock(helper.absolutePos(new BlockPos(11, 2, 12)), true);
        helper.assertTrue(boards(helper) == 0, "all of it comes down");
        helper.assertTrue(dropped(helper) == 1, "as one board: " + dropped(helper));

        // In the other corner, it goes the other way.
        helper.assertTrue(hang(helper, player, new BlockPos(10, 1, 12)) != null, "it fits itself in");
        helper.assertTrue(helper.getBlockState(new BlockPos(10, 1, 12)).getValue(RecordBoardBlock.QUARTER) == Quarter.LOWER_RIGHT && boards(helper) == 4, "with that for its right side");
        helper.setBlock(new BlockPos(11, 2, 13), Blocks.AIR);
        helper.assertTrue(boards(helper) == 0 && dropped(helper) == 2, "and falls without its wall: " + boards(helper));
        helper.assertTrue(hang(helper, player, right) == null, "there's no room for it now");
        clear(helper);
        helper.succeed();
    }

    // ---- The mount

    @GameTest(template = ShoreYard.YARD, batch = BATCH)
    public static void aTrophyGoesOnTheWall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(12, 2, 12);
        helper.setBlock(pos.south(), Blocks.STONE);
        helper.setBlock(pos, GameFish.TROPHY_MOUNT.get().defaultBlockState().setValue(TrophyMountBlock.FACING, Direction.NORTH));
        TrophyMountBlockEntity mount = helper.getBlockEntity(pos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        use(helper, player, pos, new ItemStack(GameFish.RAW_PIKE.get(), 3));
        helper.assertTrue(mount.getFish().isEmpty() && player.getMainHandItem().getCount() == 3, "any old pike won't do");
        ItemStack trophy = new FishCatch(12.0F, "Gwen", 7).onto(new ItemStack(GameFish.RAW_PIKE.get()));
        use(helper, player, pos, trophy.copy());
        helper.assertTrue(ItemStack.isSameItemSameComponents(mount.getFish(), trophy) && player.getMainHandItem().isEmpty(), "a trophy goes up");
        helper.assertTrue(mount.shown() != null && mount.shown().getScale() > 1.3F && mount.shown().getScale() < Math.cbrt(12.0 / 2.5), "a big one, though not as big as life: " + mount.shown());
        CompoundTag saved = mount.saveWithoutMetadata(level.registryAccess());
        TrophyMountBlockEntity again = new TrophyMountBlockEntity(mount.getBlockPos(), mount.getBlockState());
        again.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(ItemStack.isSameItemSameComponents(again.getFish(), trophy), "and stays there");
        use(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(mount.getFish().isEmpty() && player.getInventory().contains(trophy), "an empty hand takes it down");
        helper.assertFalse(mount.getUpdateTag(level.registryAccess()).isEmpty(), "and whoever's looking is told");
        use(helper, player, pos, trophy.copy());
        level.destroyBlock(helper.absolutePos(pos), true);
        List<ItemStack> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(2.0)).stream().map(ItemEntity::getItem).toList();
        helper.assertTrue(drops.size() == 2 && drops.stream().anyMatch(stack -> FishCatch.of(stack) != null) && drops.stream().anyMatch(stack -> stack.is(GameFish.TROPHY_MOUNT_ITEM)),
                "broken, it gives both back: " + drops);
        clear(helper);
        helper.succeed();
    }

    // ---- helpers

    /** Uses a board on the wall behind {@code pos}. Returns where it went, or null if it didn't. */
    private static BlockPos hang(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos wall = helper.absolutePos(pos.south());
        player.moveTo(helper.absoluteVec(new Vec3(pos.getX() + 0.5, 1.0, pos.getZ() - 2.0)));
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        ItemStack board = new ItemStack(GameFish.RECORD_BOARD_ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, board);
        board.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall).add(0.0, 0.0, -0.5), Direction.NORTH, wall, false)));
        return helper.getBlockState(pos).is(GameFish.RECORD_BOARD.get()) ? pos : null;
    }

    private static int boards(GameTestHelper helper) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(8, 1, 11), new BlockPos(14, 5, 13))) {
            found += helper.getBlockState(pos).is(GameFish.RECORD_BOARD.get()) ? 1 : 0;
        }
        return found;
    }

    private static int dropped(GameTestHelper helper) {
        return ColdAndSaltYard.lying(helper, GameFish.RECORD_BOARD_ITEM.get(), 6.0);
    }

    private static void use(GameTestHelper helper, Player player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false);
        BlockState state = helper.getLevel().getBlockState(at);
        if (!state.useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }

    private static void clear(GameTestHelper helper) {
        ColdAndSaltYard.lying(helper, 8.0).forEach(ItemEntity::discard);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(8, 1, 11), new BlockPos(14, 5, 13))) {
            helper.setBlock(pos, Blocks.AIR);
        }
    }
}
