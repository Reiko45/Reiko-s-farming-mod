package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import io.github.reiko45.reikosfarming.woodland.Birdsong;
import io.github.reiko45.reikosfarming.woodland.CuckooClockBlock;
import io.github.reiko45.reikosfarming.woodland.CuckooClockBlockEntity;
import io.github.reiko45.reikosfarming.woodland.CuckooEntity;
import io.github.reiko45.reikosfarming.woodland.DeerCallItem;
import io.github.reiko45.reikosfarming.woodland.DormouseEntity;
import io.github.reiko45.reikosfarming.woodland.NightingaleEntity;
import io.github.reiko45.reikosfarming.woodland.PineMartenEntity;
import io.github.reiko45.reikosfarming.woodland.RoeDeerEntity;
import io.github.reiko45.reikosfarming.woodland.SleepBoxBlock;
import io.github.reiko45.reikosfarming.woodland.SleepBoxBlockEntity;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the animals of the woods: roe deer that bark at monsters, run rings and come to a call; dormice nothing wakes; pine martens
 * after grey squirrels and berries; the boxes the two of them sleep in; cuckoos, what they bring and what they leave behind; the Cuckoo
 * Clock; and nightingales.
 *
 * <p>They run in a {@link JungleHunterYard}. Whatever sees, hears or hunts further than its own yard has a batch to itself.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodlandTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "woodland_by_day";
    private static final long MORNING = 2000L;
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private WoodlandTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, MORNING);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    /** A yard by itself, at {@code time}. */
    private static JungleHunterYard yardAt(GameTestHelper helper, long time) {
        JungleHunterYard.atTime(helper.getLevel(), time);
        return new JungleHunterYard(helper);
    }

    // ---- roe deer

    @GameTest(template = YARD, batch = "woodland_bark", skyAccess = true, timeoutTicks = 400)
    public static void aRoeDeerBarksAtAMonster(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        RoeDeerEntity watchdog = yard.put(Woodlands.ROE_DEER, new BlockPos(8, 1, 12));
        RoeDeerEntity wild = yard.put(Woodlands.ROE_DEER, new BlockPos(6, 1, 16));
        watchdog.setTrusting(true);
        wild.setTrusting(false);
        Husk husk = yard.still(EntityType.HUSK, new BlockPos(18, 1, 12));
        boolean[] ran = new boolean[1];
        helper.onEachTick(() -> ran[0] |= wild.isFleeing());
        helper.succeedWhen(() -> {
            helper.assertTrue(watchdog.barks() > 0, "it should bark at the husk, " + yard.doing(watchdog));
            helper.assertTrue(husk.hasEffect(MobEffects.GLOWING), "which shows it up");
            helper.assertTrue(ran[0], "and the wild one runs for it, " + yard.doing(wild));
            helper.assertFalse(watchdog.isFleeing(), "but one that trusts you stands its ground");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aBucksAntlersGrowAndComeOff(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        RoeDeerEntity buck = yard.still(Woodlands.ROE_DEER, MIDDLE);
        buck.setMale(true);
        buck.setAntlers(RoeDeerEntity.Antlers.NONE);
        helper.assertTrue(buck.nextAntlers() == 0 && buck.getAntlers() == RoeDeerEntity.Antlers.VELVET, "first they're in velvet");
        helper.assertTrue(buck.nextAntlers() == 0 && buck.getAntlers() == RoeDeerEntity.Antlers.HARD, "then they're hard");
        RoeDeerEntity saved = Woodlands.ROE_DEER.get().create(yard.level);
        saved.load(buck.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.isMale() && saved.getAntlers() == RoeDeerEntity.Antlers.HARD && saved.getCoat().equals(buck.getCoat()), "it's the same buck after it's been saved");
        helper.assertTrue(buck.nextAntlers() == 2 && buck.getAntlers() == RoeDeerEntity.Antlers.NONE, "and off they come");
        helper.assertTrue(yard.lying(Woodlands.ROE_ANTLER.get()) == 2, "for you to pick up");
        buck.setMale(false);
        buck.setAntlers(RoeDeerEntity.Antlers.HARD);
        helper.assertTrue(buck.getAntlers() == RoeDeerEntity.Antlers.NONE && buck.nextAntlers() == 0, "a doe has none");
        yard.done();
    }

    @GameTest(template = YARD, batch = "woodland_rings", skyAccess = true, timeoutTicks = 900)
    public static void aRingOfFlowersComesUpWhereRoeDeerHaveRun(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        yard.trunk(12, 12, 5);
        RoeDeerEntity buck = yard.put(Woodlands.ROE_DEER, new BlockPos(16, 1, 12));
        RoeDeerEntity doe = yard.put(Woodlands.ROE_DEER, new BlockPos(16, 1, 14));
        buck.setMale(true);
        doe.setMale(false);
        buck.setAntlers(RoeDeerEntity.Antlers.HARD);
        BlockPos tree = yard.abs(MIDDLE);
        helper.runAfterDelay(5, () -> {
            BlockPos found = buck.findRingPlace();
            helper.assertTrue(tree.equals(found), "there's room to run round the tree: " + found);
            if (!buck.isRinging()) {
                buck.chase(doe, tree);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(buck.rings() == 1, "round they go, " + yard.doing(buck) + "; " + yard.doing(doe));
            helper.assertFalse(buck.isRinging() || doe.isRinging() || buck.isRutting(), "once a day's enough");
            int plants = 0;
            for (BlockPos pos : BlockPos.betweenClosed(tree.offset(-6, 0, -6), tree.offset(6, 1, 6))) {
                if (yard.level.getBlockState(pos).is(Woodlands.RING_PLANTS)) {
                    plants++;
                    yard.mind(pos.subtract(yard.abs(BlockPos.ZERO)));
                }
            }
            helper.assertTrue(plants >= 4, "flowers come up in the ring: " + plants);
            helper.assertTrue(RoeDeerEntity.sowRing(yard.level, tree, RandomSource.create(5L)).size() <= 3, "but not without end");
            for (BlockPos pos : BlockPos.betweenClosed(tree.offset(-6, 0, -6), tree.offset(6, 1, 6))) {
                yard.mind(pos.subtract(yard.abs(BlockPos.ZERO)));
            }
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "woodland_call", skyAccess = true, timeoutTicks = 500)
    public static void deerComeToADeerCall(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        RoeDeerEntity deer = yard.put(Woodlands.ROE_DEER, new BlockPos(2, 1, 4));
        deer.setTrusting(false);
        ItemStack call = new ItemStack(Woodlands.DEER_CALL.get());
        FakePlayer hunter = yard.person(new BlockPos(20, 1, 20), call);
        double[] nearest = {Double.MAX_VALUE};
        helper.onEachTick(() -> nearest[0] = Math.min(nearest[0], deer.distanceTo(hunter)));
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertFalse(DeerCallItem.isCurious(deer), "it has nothing to be curious about");
                    helper.assertTrue(call.use(yard.level, hunter, InteractionHand.MAIN_HAND).getResult().consumesAction() && call.getDamageValue() == 1, "you blow it");
                    helper.assertTrue(DeerCallItem.isCurious(deer), "it hears that");
                })
                .thenWaitUntil(() -> helper.assertTrue(nearest[0] < 8.0, "and comes to see: " + nearest[0] + ", " + yard.doing(deer)))
                .thenExecute(() -> {
                    helper.assertFalse(deer.isTrusting(), "it's still a wild deer");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aFawnLiesLow(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        RoeDeerEntity fawn = yard.still(Woodlands.ROE_DEER, MIDDLE);
        fawn.setBaby(true);
        fawn.startle(fawn.position().add(4.0, 0.0, 0.0), 100);
        helper.assertTrue(fawn.isHidden() && !fawn.isFleeing(), "it drops flat");
        RoeDeerEntity grown = yard.still(Woodlands.ROE_DEER, new BlockPos(9, 1, 9));
        grown.startle(grown.position().add(4.0, 0.0, 0.0), 100);
        helper.assertTrue(!grown.isHidden() && grown.isFleeing(), "a grown one runs");
        yard.done();
    }

    // ---- dormice

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 200)
    public static void aSleepingDormouseGoesInYourPocket(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DormouseEntity dormouse = yard.put(Woodlands.DORMOUSE, MIDDLE);
        dormouse.setCustomName(Component.literal("Dora"));
        Player player = yard.hand(ItemStack.EMPTY);
        helper.assertTrue(DormouseEntity.sleepsNow(yard.level, dormouse.blockPosition()), "it's bedtime");
        dormouse.setAsleep(true);
        helper.assertTrue(dormouse.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && dormouse.isRemoved(), "you can pick it up");
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.is(Woodlands.SLEEPING_DORMOUSE.get()) && held.getHoverName().getString().equals("Dora"), "it's in your hand: " + held);

        // Not the teapot.
        BlockPos pot = new BlockPos(8, 1, 8);
        yard.set(pot, TeaHouse.TEAPOT.get());
        helper.assertTrue(held.onItemUseFirst(on(yard, player, pot)).consumesAction() && !held.isEmpty(), "it won't go in the teapot");

        helper.assertTrue(held.useOn(on(yard, player, MIDDLE.below())).consumesAction() && held.isEmpty(), "and down it goes");
        List<DormouseEntity> down = yard.level.getEntitiesOfClass(DormouseEntity.class, helper.getBounds());
        helper.assertTrue(down.size() == 1 && down.getFirst().hasCustomName() && down.getFirst().getCoat().equals(dormouse.getCoat()), "the same one: " + down);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(down.getFirst().isAsleep(), "still asleep, " + yard.doing(down.getFirst()));
            yard.done();
        });
    }

    private static UseOnContext on(JungleHunterYard yard, Player player, BlockPos pos) {
        BlockPos at = yard.abs(pos);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false));
    }

    /** A box on the side of a trunk, {@code high} blocks up. */
    private static SleepBoxBlockEntity box(JungleHunterYard yard, SleepBoxBlock block, int high) {
        yard.trunk(12, 12, high + 2);
        BlockPos at = new BlockPos(12, high, 11);
        yard.set(at, block.defaultBlockState().setValue(SleepBoxBlock.FACING, Direction.NORTH));
        return yard.helper.getBlockEntity(at);
    }

    @GameTest(template = YARD, batch = "woodland_dormouse_box", skyAccess = true, timeoutTicks = 1200)
    public static void aDormouseGoesHomeToItsBox(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.SLEEP_BOX_LARDER_CHANCE, 1.0);
        JungleHunterYard yard = yardAt(helper, MORNING);
        SleepBoxBlockEntity box = box(yard, Woodlands.DORMOUSE_BOX.get(), 4);
        BlockPos at = new BlockPos(12, 4, 11);
        DormouseEntity dormouse = yard.put(Woodlands.DORMOUSE, new BlockPos(7, 1, 7));
        Player player = yard.hand(ItemStack.EMPTY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(box.isOccupied(), "it should go to bed in the box, " + yard.doing(dormouse)))
                .thenExecute(() -> {
                    helper.assertTrue(dormouse.isRemoved() && helper.getBlockState(at).getValue(SleepBoxBlock.OCCUPIED), "there's no more to be seen of it but its tail");
                    helper.assertTrue(box.larderCount() > 0, "it has brought something home");
                    int signal = helper.getBlockState(at).getAnalogOutputSignal(yard.level, yard.abs(at));
                    helper.assertTrue(signal == 8 + box.larderCount(), "a comparator can tell: " + signal);
                    IItemHandler hopper = yard.level.getCapability(Capabilities.ItemHandler.BLOCK, yard.abs(at), Direction.DOWN);
                    helper.assertTrue(hopper != null && !hopper.extractItem(0, 64, true).isEmpty() && !hopper.insertItem(0, new ItemStack(Items.STICK), true).isEmpty(), "a hopper can have it");
                    helper.useBlock(at, player);
                    helper.assertTrue(box.larderCount() == 0 && !player.getInventory().isEmpty() && box.isOccupied(), "which you may have");
                    player.getInventory().clearContent();
                    helper.useBlock(at, player);
                    helper.assertTrue(box.isOccupied(), "it isn't pulled out of bed by mistake");
                    player.setShiftKeyDown(true);
                    helper.useBlock(at, player);
                    helper.assertTrue(player.getMainHandItem().is(Woodlands.SLEEPING_DORMOUSE.get()) && !box.isOccupied(), "but sneak, and you've got the dormouse");
                    player.setShiftKeyDown(false);
                    helper.useBlock(at, player);
                    helper.assertTrue(player.getMainHandItem().isEmpty() && box.isOccupied(), "and back it goes");
                    JungleHunterYard.atTime(yard.level, JungleHunterYard.MIDNIGHT);
                })
                .thenWaitUntil(() -> helper.assertTrue(!box.isOccupied() && yard.level.getEntitiesOfClass(DormouseEntity.class, helper.getBounds()).size() == 1, "at night it's up and about"))
                .thenExecute(() -> {
                    helper.assertTrue(box.isLivedIn(), "it still lives there");
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWildOneMovesIntoABoxInTheWoods(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SleepBoxBlockEntity box = box(yard, Woodlands.DORMOUSE_BOX.get(), 3);
        helper.assertFalse(box.moveIn(yard.level), "there are no dormice out on the plains");
        Runnable back = ColdAndSaltYard.biome(helper, Biomes.FOREST, 8);
        helper.assertTrue(box.moveIn(yard.level) && box.isOccupied() && box.isLivedIn(), "in the woods there are");
        helper.assertFalse(box.moveIn(yard.level), "one to a box");
        for (SleepBoxBlock.Kind kind : SleepBoxBlock.Kind.values()) {
            for (int i = 0; i < 10; i++) {
                helper.assertFalse(Woodlands.roll(yard.level, kind.larder(), Vec3.atCenterOf(yard.abs(MIDDLE)), yard.hand(ItemStack.EMPTY)).isEmpty(), "there's always something in a " + kind + "'s larder");
            }
        }
        back.run();
        yard.done();
    }

    @GameTest(template = YARD, batch = "woodland_bed", skyAccess = true)
    public static void youSleepWellNextToADormouse(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, JungleHunterYard.MIDNIGHT);
        Player player = yard.hand(ItemStack.EMPTY);
        player.setSleepingPos(yard.abs(MIDDLE));
        NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, false));
        helper.assertFalse(player.hasEffect(MobEffects.ABSORPTION), "you slept well enough by yourself");
        player.getInventory().add(new ItemStack(Woodlands.SLEEPING_DORMOUSE.get()));
        NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, true));
        helper.assertFalse(player.hasEffect(MobEffects.ABSORPTION), "getting up in the night doesn't count");
        NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, false));
        helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION) && player.getEffect(MobEffects.ABSORPTION).getDuration() == Config.DORMOUSE_REST_TIME.get(), "but with one in your pocket!");
        player.removeAllEffects();
        player.getInventory().clearContent();
        DormouseEntity dormouse = yard.still(Woodlands.DORMOUSE, new BlockPos(15, 1, 12));
        dormouse.setAsleep(true);
        NeoForge.EVENT_BUS.post(new PlayerWakeUpEvent(player, false, false));
        helper.assertTrue(player.hasEffect(MobEffects.ABSORPTION), "or by your bed");
        yard.done();
    }

    // ---- pine martens

    @GameTest(template = YARD, batch = "woodland_hunt", skyAccess = true, timeoutTicks = 900)
    public static void aPineMartenHuntsGreySquirrelsAndTheRedOnesComeBack(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.RED_SQUIRREL_RETURN_CHANCE, 1.0);
        JungleHunterYard yard = yardAt(helper, MORNING);
        PineMartenEntity marten = yard.put(Woodlands.PINE_MARTEN, new BlockPos(6, 1, 12));
        SquirrelEntity red = yard.still(Squirrels.ENTITY, new BlockPos(9, 1, 12));
        red.setCoat(SquirrelEntity.Coat.RED);
        SquirrelEntity grey = yard.still(Squirrels.ENTITY, new BlockPos(17, 1, 12));
        grey.setCoat(SquirrelEntity.Coat.GREY);
        SquirrelEntity somebodys = yard.still(Squirrels.ENTITY, new BlockPos(12, 1, 6));
        somebodys.setCoat(SquirrelEntity.Coat.GREY);
        somebodys.setCustomName(Component.literal("Nutkin"));
        helper.assertTrue(PineMartenEntity.isPrey(grey) && !PineMartenEntity.isPrey(red) && !PineMartenEntity.isPrey(somebodys), "it knows what it wants");
        helper.assertTrue(PineMartenEntity.isPrey(yard.still(Mice.ENTITY.get(), new BlockPos(2, 1, 22))), "mice too");
        helper.succeedWhen(() -> {
            helper.assertTrue(marten.greysCaught() + marten.miceCaught() == 1, "it should catch something, " + yard.doing(marten));
            if (marten.greysCaught() == 0) {
                helper.assertTrue(marten.redComesBack(yard.level, marten.blockPosition()) != null, "a red one comes back when it's asked to");
            }
            helper.assertTrue(red.isAlive() && somebodys.isAlive(), "but not those");
            helper.assertFalse(marten.wantsToHunt(), "and that'll do for now");
            long reds = yard.level.getEntitiesOfClass(SquirrelEntity.class, helper.getBounds().inflate(16.0), squirrel -> squirrel.getCoat() == SquirrelEntity.Coat.RED).stream().peek(yard::mind).count();
            helper.assertTrue(reds == 2, "and a red squirrel moves in: " + reds);
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "woodland_berries", skyAccess = true, timeoutTicks = 900)
    public static void aPineMartenPlantsBerryBushes(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        yard.set(MIDDLE, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        PineMartenEntity marten = yard.put(Woodlands.PINE_MARTEN, new BlockPos(6, 1, 12));
        float health = marten.getMaxHealth();
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(MIDDLE, SweetBerryBushBlock.AGE, 1);
            helper.assertTrue(marten.getHealth() == health, "the prickles don't bother it");
            marten.moveTo(Vec3.atBottomCenterOf(yard.abs(new BlockPos(4, 1, 4))));
            helper.assertFalse(marten.sow(yard.level, 0.0), "they don't always come up");
            helper.assertTrue(marten.sow(yard.level, 1.0) && marten.sown() == 1, "but there's a new bush");
            helper.assertBlockPresent(Blocks.SWEET_BERRY_BUSH, new BlockPos(4, 1, 4));
            yard.mind(new BlockPos(4, 1, 4));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "woodland_marten_box", skyAccess = true, timeoutTicks = 1200)
    public static void aPineMartenHasANapInItsBox(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, 5000L);
        SleepBoxBlockEntity box = box(yard, Woodlands.MARTEN_DEN_BOX.get(), 5);
        PineMartenEntity marten = yard.put(Woodlands.PINE_MARTEN, new BlockPos(18, 1, 6));
        DormouseEntity dormouse = yard.still(Woodlands.DORMOUSE, new BlockPos(3, 1, 3));
        helper.assertFalse(box.tuckIn(dormouse, false), "it's no box for a dormouse");
        // (Somebody who's really there: with its owner gone, a tame animal sits and waits.)
        Player player = yard.person(new BlockPos(20, 1, 20), new ItemStack(Items.HONEY_BOTTLE));
        helper.assertTrue(marten.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && player.getMainHandItem().isEmpty(), "it likes honey");
        marten.befriend(player);
        helper.assertTrue(marten.isTame(), "enough of it, and it's yours");
        helper.succeedWhen(() -> {
            helper.assertTrue(box.isOccupied(), "it should climb up to the box, " + yard.doing(marten));
            helper.assertTrue(box.letOut(helper.getBlockState(new BlockPos(12, 5, 11))) instanceof PineMartenEntity out && out.isTame(), "and it's still yours when it comes out");
            yard.clear();
        });
    }

    // ---- cuckoos

    @GameTest(template = YARD, batch = "woodland_cuckoo", skyAccess = true)
    public static void theFirstCuckooOfTheDayBringsLuck(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        CuckooEntity cock = yard.still(Woodlands.CUCKOO, MIDDLE);
        cock.setFemale(false);
        FakePlayer rich = yard.person(new BlockPos(8, 1, 8), new ItemStack(Items.EMERALD));
        FakePlayer poor = yard.person(new BlockPos(9, 1, 8), ItemStack.EMPTY);
        cock.sayIt();
        helper.assertTrue(cock.calls() == 1, "cuck-oo");
        helper.assertTrue(rich.hasEffect(MobEffects.LUCK) && rich.getMainHandItem().getCount() == 1, "with money in your pocket it brings luck");
        helper.assertFalse(poor.hasEffect(MobEffects.LUCK), "without it, it doesn't");
        rich.removeAllEffects();
        poor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD));
        helper.assertFalse(CuckooEntity.firstCuckoo(yard.level, rich) || CuckooEntity.firstCuckoo(yard.level, poor), "and only the first one counts");
        yard.level.setDayTime(yard.level.getDayTime() + 24000L);
        helper.assertTrue(CuckooEntity.firstCuckoo(yard.level, poor), "but there's always tomorrow");
        yard.level.setDayTime(yard.level.getDayTime() - 24000L);
        yard.done();
    }

    @GameTest(template = YARD, batch = "woodland_cuckoo_egg", skyAccess = true, timeoutTicks = 1200)
    public static void aCuckooLeavesHerEggToSomebodyElse(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, MORNING);
        yard.set(MIDDLE, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(MIDDLE);
        helper.assertFalse(CuckooEntity.isGoodNest(box), "an empty nest won't do");
        box.lay(new ItemStack(Items.EGG));
        box.lay(new ItemStack(Items.EGG));
        CuckooEntity hen = yard.put(Woodlands.CUCKOO, new BlockPos(6, 1, 12));
        ShowyBirdTests.stays(hen);
        hen.setFemale(true);
        hen.setNextEgg(0L);
        Chicken chicken = yard.still(EntityType.CHICKEN, new BlockPos(14, 1, 12));
        CuckooEntity[] chick = new CuckooEntity[1];
        int[] age = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hen.laid() == 1, "she should be in and out of the nest, " + yard.doing(hen)))
                .thenExecute(() -> {
                    helper.assertTrue(box.contents().stream().anyMatch(egg -> egg.is(Woodlands.CUCKOO_EGG.get())) && box.eggCount() == 2, "there are as many eggs as before: " + box.contents());
                    helper.assertFalse(CuckooEntity.isGoodNest(box), "one to a nest");
                    hen.discard();
                    chick[0] = Woodlands.hatch(yard.level, yard.abs(MIDDLE), box);
                    helper.assertTrue(chick[0] != null && chick[0].isBaby() && chick[0].isTrusting() && box.eggCount() == 1, "it hatches");
                    yard.mind(chick[0]);
                    helper.assertTrue(chick[0].findFoster() == chicken, "and has found a mother");
                    age[0] = chick[0].getAge();
                })
                .thenIdle(480)
                .thenExecute(() -> {
                    int grown = chick[0].getAge() - age[0];
                    helper.assertTrue(grown >= 480 + 290 && chick[0].distanceTo(chicken) < 4.0, "who feeds it for two: it has grown " + grown + ", " + yard.doing(chick[0]));
                    helper.assertTrue(Woodlands.hatch(yard.level, yard.abs(MIDDLE), box) == null, "there was only the one");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "woodland_caterpillars", skyAccess = true)
    public static void aCuckooEatsTheCaterpillars(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.CUCKOO_PEST_CHANCE, 1.0).hold(Config.CUCKOO_FEATHER_CHANCE, 1.0);
        JungleHunterYard yard = yardAt(helper, MORNING);
        helper.assertFalse(Woodlands.cuckooEats(yard.level, yard.abs(MIDDLE)), "there's no cuckoo about");
        CuckooEntity cuckoo = yard.still(Woodlands.CUCKOO, new BlockPos(6, 1, 12));
        helper.assertTrue(Woodlands.cuckooEats(yard.level, yard.abs(MIDDLE)), "now there is");
        helper.assertFalse(Woodlands.cuckooEats(yard.level, yard.abs(MIDDLE).offset(40, 0, 0)), "but not that far off");
        JungleHunterYard.atTime(yard.level, JungleHunterYard.MIDNIGHT);
        helper.assertFalse(Woodlands.cuckooEats(yard.level, yard.abs(MIDDLE)), "nor at night");
        JungleHunterYard.atTime(yard.level, MORNING);
        Player player = yard.hand(new ItemStack(Items.SPIDER_EYE, 2));
        helper.assertTrue(cuckoo.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && cuckoo.isTrusting(), "it likes the hairy ones");
        helper.assertTrue(yard.lying(Woodlands.CUCKOO_FEATHER.get()) == 1, "and leaves a feather for it");
        settings.back();
        yard.done();
    }

    @GameTest(template = YARD, batch = "woodland_clock", skyAccess = true, timeoutTicks = 400)
    public static void aCuckooClockCallsTheHour(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, 8950L);
        BlockPos at = new BlockPos(12, 2, 11);
        for (int y = 1; y <= 3; y++) {
            yard.set(new BlockPos(12, y, 12), Blocks.OAK_PLANKS);
        }
        BlockPos lamp = new BlockPos(12, 2, 13);
        yard.set(at, Woodlands.CUCKOO_CLOCK.get().defaultBlockState().setValue(CuckooClockBlock.FACING, Direction.NORTH));
        yard.set(lamp, Blocks.REDSTONE_LAMP);
        CuckooClockBlockEntity clock = helper.getBlockEntity(at);
        Player player = yard.hand(ItemStack.EMPTY);
        ShoreYard.assertSays(helper, CuckooClockBlock.time(yard.level), "block.reikosfarming.cuckoo_clock.time.pm", "it's nearly three");
        helper.assertTrue(CuckooClockBlock.strikes(0) == 12 && CuckooClockBlock.strikes(12) == 12 && CuckooClockBlock.strikes(15) == 3, "three o'clock is three");
        boolean[] lit = new boolean[1];
        helper.onEachTick(() -> lit[0] |= yard.level.hasNeighborSignal(yard.abs(new BlockPos(12, 2, 12))) && helper.getBlockState(at).getValue(CuckooClockBlock.POWERED)
                && helper.getBlockState(lamp).getValue(RedstoneLampBlock.LIT));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(clock.called() == 3 && clock.left() == 0 && !helper.getBlockState(at).getValue(CuckooClockBlock.POWERED),
                        "it should call three times: " + clock.called()))
                .thenExecute(() -> {
                    helper.assertTrue(lit[0], "with a redstone signal through the wall");
                    int signal = helper.getBlockState(at).getAnalogOutputSignal(yard.level, yard.abs(at));
                    helper.assertTrue(signal == 3, "a comparator reads the hour: " + signal);
                    player.setShiftKeyDown(true);
                    helper.useBlock(at, player);
                    helper.assertTrue(helper.getBlockState(at).getValue(CuckooClockBlock.SILENT), "it can be told to be quiet");
                    JungleHunterYard.atTime(yard.level, 9990L);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(clock.called() == 3 && clock.left() == 0, "and then it is");
                    yard.set(new BlockPos(12, 2, 12), Blocks.AIR);
                    helper.assertBlockNotPresent(Woodlands.CUCKOO_CLOCK.get(), at);
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- nightingales

    @GameTest(template = YARD, batch = "woodland_song", skyAccess = true)
    public static void aNightingaleSingsTheNightBetter(GameTestHelper helper) {
        JungleHunterYard yard = yardAt(helper, JungleHunterYard.MIDNIGHT);
        Birdsong.forget(yard.level);
        NightingaleEntity bird = yard.still(Woodlands.NIGHTINGALE, MIDDLE);
        ServerPlayer player = WetlandBirdTests.present(helper, 8.5, 8.5);
        player.setHealth(6.0F);
        Vec3 here = bird.position();
        helper.assertTrue(bird.isOut() && !bird.hasSungLately() && !NightingaleEntity.keepsPhantomsOff(yard.level, here), "it hasn't begun yet");
        bird.singPhrase(yard.level);
        helper.assertTrue(bird.hasSungLately() && NightingaleEntity.keepsPhantomsOff(yard.level, here), "no phantom comes near while it sings");
        helper.assertFalse(NightingaleEntity.keepsPhantomsOff(yard.level, here.add(60.0, 0.0, 0.0)), "or not that near");
        helper.assertTrue(Birdsong.heardNear(yard.level, yard.abs(new BlockPos(6, 1, 12))) && !Birdsong.heardNear(yard.level, yard.abs(MIDDLE).offset(60, 0, 0)), "the animals hear it");
        helper.assertFalse(player.hasEffect(MobEffects.REGENERATION), "a wild one sings for itself");
        helper.assertTrue(bird.mobInteract(yard.hand(new ItemStack(Items.SPIDER_EYE)), InteractionHand.MAIN_HAND).consumesAction() && bird.isTrusting(), "feed it");
        bird.singPhrase(yard.level);
        helper.assertTrue(player.hasEffect(MobEffects.REGENERATION) && bird.healed() == 1, "and it sings for you");
        Birdsong.forget(yard.level);
        WetlandBirdTests.gone(yard.level, player);
        yard.done();
    }
}
