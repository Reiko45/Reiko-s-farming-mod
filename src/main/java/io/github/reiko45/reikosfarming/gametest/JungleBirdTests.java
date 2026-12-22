package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.jungle.FruitPicking;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlock;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.jungle.MacawEntity;
import io.github.reiko45.reikosfarming.jungle.MacawTalk;
import io.github.reiko45.reikosfarming.jungle.MonkeyEntity;
import io.github.reiko45.reikosfarming.jungle.ToucanEntity;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Fruit Table, who comes to it, toucans and macaws: what goes on a table and off again; the jungle's animals finding
 * it, near a jungle and not far from one; a toucan tossing fruit back and planting its tree; a macaw won over with nuts, cracking them,
 * nibbling clay, moulting, riding on a shoulder and telling tales. They run in a {@link JungleHunterYard}, in the morning, in a batch
 * of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JungleBirdTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "jungle_birds";
    private static long timeBefore;

    private JungleBirdTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MORNING);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    // ---- the Fruit Table

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void aFruitTableHoldsFiveHeapsOfFruitAndNuts(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FruitTableBlockEntity table = table(yard);
        ItemStack apples = new ItemStack(Items.APPLE, 40);
        Player player = yard.hand(apples);
        use(yard, player);
        helper.assertTrue(apples.isEmpty() && table.count() == 40 && table.heaps().get(0).getCount() == FruitTableBlockEntity.HEAP_SIZE,
                "forty apples go on it, sixteen to a heap: " + table.heaps());
        helper.assertTrue(table.add(new ItemStack(Items.DIAMOND)) == 0 && table.add(new ItemStack(Items.BREAD)) == 0, "but only fruit and nuts");
        helper.assertTrue(table.add(new ItemStack(Squirrels.ACORN.get(), 64)) == 32, "two heaps of acorns fill it");

        IItemHandler hopper = yard.level.getCapability(Capabilities.ItemHandler.BLOCK, yard.abs(MIDDLE), Direction.UP);
        helper.assertTrue(hopper != null && hopper.insertItem(2, new ItemStack(Items.APPLE, 10), false).getCount() == 2, "a hopper tops it up");
        helper.assertTrue(hopper.extractItem(0, 1, false).isEmpty(), "and takes nothing off");
        helper.assertTrue(table.count() == 80 && helper.getBlockState(MIDDLE).getAnalogOutputSignal(yard.level, yard.abs(MIDDLE)) == 15,
                "it's full now");

        ItemStack taken = table.take(FruitPicking::isFruit);
        helper.assertTrue(taken.is(Items.APPLE) && taken.getCount() == 1 && table.taken() == 1 && table.count() == 79,
                "a monkey or a toucan takes one fruit, and no nuts");
        table.setChanged();
        FruitTableBlockEntity copy = new FruitTableBlockEntity(yard.abs(MIDDLE), helper.getBlockState(MIDDLE));
        copy.loadWithComponents(table.saveWithoutMetadata(yard.level.registryAccess()), yard.level.registryAccess());
        helper.assertTrue(copy.count() == 79 && copy.taken() == 1, "it's all there after it's been saved");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        use(yard, player);
        helper.assertTrue(table.count() == 0 && player.getInventory().countItem(Items.APPLE) == 47
                && player.getInventory().countItem(Squirrels.ACORN.get()) == 32, "crouching with an empty hand clears it");
        table.add(new ItemStack(Items.MELON_SLICE, 5));
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertTrue(yard.lying(Items.MELON_SLICE) == 5, "and broken, it drops what was on it");
        yard.done();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void nearAJungleTheAnimalsComeToAStockedTable(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        FruitTableBlockEntity table = table(yard);
        table.add(new ItemStack(Items.APPLE, 5));
        helper.assertTrue(Jungles.arrive(level, table, level.getRandom()).isEmpty(), "with no jungle near, nobody comes");
        yard.trunk(12, 18, 4);
        helper.assertTrue(Jungles.isJungle(level, yard.abs(MIDDLE)), "a jungle tree near by will do");
        helper.assertTrue(Jungles.tablesNear(level, yard.abs(new BlockPos(18, 1, 18)), 12).contains(table), "and the table's easy to find");

        boolean[] came = new boolean[3];
        for (int i = 0; i < 60 && !(came[0] && came[1] && came[2]); i++) {
            List<Mob> arrived = Jungles.arrive(level, table, level.getRandom());
            helper.assertTrue(!arrived.isEmpty() && arrived.size() <= 3, "one, two or three come: " + arrived);
            Mob first = arrived.getFirst();
            helper.assertTrue(arrived.stream().allMatch(mob -> mob.getType() == first.getType()), "all of a kind: " + arrived);
            if (first instanceof MonkeyEntity monkey) {
                helper.assertTrue(arrived.stream().allMatch(mob -> ((MonkeyEntity) mob).getKind() == monkey.getKind()), "a troop's one family");
            }
            came[0] |= first instanceof MonkeyEntity;
            came[1] |= first instanceof ToucanEntity;
            came[2] |= first instanceof MacawEntity;
            arrived.forEach(Mob::discard);
        }
        helper.assertTrue(came[0] && came[1] && came[2], "monkeys, toucans and macaws all come for apples");

        table.clear();
        table.add(new ItemStack(Squirrels.ACORN.get(), 5));
        List<Mob> forNuts = Jungles.arrive(level, table, level.getRandom());
        helper.assertTrue(!forNuts.isEmpty() && forNuts.stream().allMatch(MacawEntity.class::isInstance), "only macaws come for nuts: " + forNuts);
        forNuts.forEach(Mob::discard);
        for (int i = 0; i < Jungles.CROWD; i++) {
            yard.still(Jungles.TOUCAN, new BlockPos(5 + i, 1, 5));
        }
        helper.assertTrue(Jungles.arrive(level, table, level.getRandom()).isEmpty(), "and when there are plenty about, no more come");
        yard.done();
    }

    // ---- toucans

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 1200)
    public static void aToucanTossesAFruitBackAndPlantsItsTree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FruitTableBlockEntity table = table(yard);
        table.add(new ItemStack(Items.APPLE, 3));
        ToucanEntity toucan = yard.put(Jungles.TOUCAN, new BlockPos(15, 2, 15));
        toucan.setKind(ToucanEntity.Kind.KEEL_BILLED);
        toucan.setHome(yard.abs(MIDDLE));
        helper.assertTrue(toucan.isHungry() && toucan.table() == table, "a hungry toucan has found a table");
        boolean[] tossed = new boolean[1];

        helper.onEachTick(() -> tossed[0] |= toucan.getInBill().is(Items.APPLE) && toucan.tossAmount(0.0F) > 0.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(table.taken() == 1 && toucan.getInBill().isEmpty() && !toucan.isHungry(),
                        "it should fly down and have an apple, " + yard.doing(toucan)))
                .thenExecute(() -> {
                    helper.assertTrue(tossed[0], "tossed back off the tip of its bill");
                    BlockPos sapling = toucan.plantSeed(yard.level, 1.0);
                    helper.assertTrue(sapling != null && yard.level.getBlockState(sapling).is(Blocks.OAK_SAPLING) && toucan.planted() == 1,
                            "an oak comes up from the apple's seed: " + sapling);
                    helper.assertTrue(Math.abs(sapling.getX() - toucan.getX()) <= ToucanEntity.SEED_RADIUS + 1, "near by");
                    helper.assertTrue(toucan.plantSeed(yard.level, 1.0) == null, "one seed's one tree");
                    yard.level.setBlockAndUpdate(sapling, Blocks.AIR.defaultBlockState());
                    toucan.toss(new ItemStack(Items.APPLE));
                })
                .thenWaitUntil(() -> helper.assertTrue(toucan.getInBill().isEmpty(), "that goes down too"))
                .thenExecute(() -> {
                    helper.assertTrue(toucan.plantSeed(yard.level, 0.0) == null && toucan.planted() == 1, "not every seed comes up");
                    CompoundTag saved = new CompoundTag();
                    toucan.saveWithoutId(saved);
                    ToucanEntity copy = Jungles.TOUCAN.get().create(yard.level);
                    helper.assertTrue(copy != null, "a toucan can be made");
                    copy.load(saved);
                    helper.assertTrue(copy.getKind() == ToucanEntity.Kind.KEEL_BILLED && copy.planted() == 1 && !copy.isHungry(),
                            "it's the same toucan after it's been saved");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- macaws

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void aMacawIsWonOverWithNuts(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        MacawEntity macaw = yard.still(Jungles.MACAW, MIDDLE);
        macaw.setKind(MacawEntity.Kind.HYACINTH);
        ItemStack apples = new ItemStack(Items.APPLE, 64);
        FakePlayer friend = yard.person(MIDDLE.north(), apples);
        macaw.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(apples.getCount() == 64 && !macaw.isTame(), "apples won't do it");
        friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Squirrels.ACORN.get(), 64));
        for (int i = 0; i < 64 && !macaw.isTame(); i++) {
            macaw.mobInteract(friend, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(macaw.isTame() && macaw.isOwnedBy(friend), "with enough nuts it's theirs");
        MacawEntity mate = yard.still(Jungles.MACAW, new BlockPos(13, 1, 12));
        mate.setKind(MacawEntity.Kind.MILITARY);
        mate.befriend(friend);
        macaw.setInLove(friend);
        mate.setInLove(friend);
        helper.assertTrue(macaw.canMate(mate), "two of them can raise a chick");
        MacawEntity chick = (MacawEntity) macaw.getBreedOffspring(yard.level, mate);
        helper.assertTrue(chick != null && chick.isTame() && (chick.getKind() == MacawEntity.Kind.HYACINTH
                || chick.getKind() == MacawEntity.Kind.MILITARY), "that takes after one of them");

        for (MacawEntity.Kind kind : MacawEntity.Kind.values()) {
            macaw.setKind(kind);
            macaw.moult();
            ItemStack feather = new ItemStack(kind.feather());
            helper.assertTrue(yard.lying(kind.feather()) == 1 && feather.is(Jungles.MACAW_FEATHER), "a " + kind + " moults its own feather");
        }
        yard.done();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 1200)
    public static void aMacawCracksNutsAtATable(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FruitTableBlockEntity table = table(yard);
        table.add(new ItemStack(Items.APPLE, 4));
        table.add(new ItemStack(Squirrels.ACORN.get(), 4));
        MacawEntity macaw = yard.put(Jungles.MACAW, new BlockPos(17, 1, 12));
        boolean[] cracking = new boolean[1];

        helper.onEachTick(() -> cracking[0] |= macaw.getCarried().is(Squirrels.ACORN.get()));
        helper.succeedWhen(() -> {
            helper.assertTrue(table.taken() == 1 && !macaw.isHungry() && macaw.getCarried().isEmpty(), "it should have a nut, " + yard.doing(macaw));
            helper.assertTrue(cracking[0] && table.count() == 7 && table.has(FruitPicking::isFruit), "a nut before a fruit");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 1200)
    public static void ofAMorningAMacawNibblesClay(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        helper.setBlock(new BlockPos(16, 0, 14), Blocks.CLAY);
        MacawEntity macaw = yard.put(Jungles.MACAW, MIDDLE);
        macaw.setFeatherIn(20000);
        boolean[] nibbled = new boolean[1];

        helper.onEachTick(() -> nibbled[0] |= macaw.isNibbling());
        helper.succeedWhen(() -> {
            helper.assertTrue(macaw.featherIn() <= 10000, "a morning at the clay should bring on its next feather, " + yard.doing(macaw));
            helper.assertTrue(nibbled[0], "after a good nibble");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 600)
    public static void aMacawRidesOnAShoulderAndTellsWhatItsSeen(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FakePlayer owner = yard.person(MIDDLE, ItemStack.EMPTY);
        MacawEntity macaw = yard.put(Jungles.MACAW, MIDDLE);
        macaw.setKind(MacawEntity.Kind.SCARLET);
        helper.assertTrue(MacawTalk.speaker(owner) == null, "a wild one has nothing to say to them");
        macaw.befriend(owner);
        helper.assertTrue(MacawTalk.speaker(owner) != null, "theirs does");
        helper.onEachTick(() -> {
            if (!macaw.isRemoved()) {
                macaw.setPos(owner.position()); // it lands on a shoulder it bumps into, and needn't take all day to find it
            }
        });

        helper.succeedWhen(() -> {
            helper.assertTrue(macaw.isRemoved() && (MacawTalk.isMacaw(owner.getShoulderEntityLeft())
                    || MacawTalk.isMacaw(owner.getShoulderEntityRight())), "it should hop up on its owner's shoulder, " + yard.doing(macaw));
            helper.assertTrue(MacawTalk.speaker(owner) != null, "and it talks from there as well");
            RaccoonEntity raccoon = yard.still(NightCritters.RACCOON, new BlockPos(18, 1, 12));
            LivingEntity thief = MacawTalk.thiefNear(yard.level, owner);
            helper.assertTrue(thief == raccoon, "it spots a raccoon");
            MacawTalk.forget(owner);
            helper.assertTrue(MacawTalk.speak(owner) == MacawTalk.Topic.THIEF, "and says so");
            helper.assertTrue(MacawTalk.speak(owner) != MacawTalk.Topic.THIEF, "once is enough");
            rainComes(yard, owner);
            yard.clear();
        });
    }

    /** With rain due in half a minute, a macaw feels it coming, and says so. */
    private static void rainComes(JungleHunterYard yard, FakePlayer owner) {
        GameTestHelper helper = yard.helper;
        ServerLevelData weather = (ServerLevelData) yard.level.getLevelData();
        int clear = weather.getClearWeatherTime();
        int rain = weather.getRainTime();
        helper.assertFalse(yard.level.isRaining(), "it's a dry morning");
        try {
            weather.setClearWeatherTime(0);
            weather.setRainTime(MacawTalk.RAIN_WARNING * 5);
            helper.assertFalse(MacawTalk.isRainComing(yard.level), "rain hours away is nothing to talk about");
            weather.setRainTime(600);
            helper.assertTrue(MacawTalk.isRainComing(yard.level) && MacawTalk.speak(owner) == MacawTalk.Topic.RAIN, "half a minute off, it is");
        } finally {
            weather.setClearWeatherTime(clear);
            weather.setRainTime(rain);
        }
    }

    // ---- helpers

    private static FruitTableBlockEntity table(JungleHunterYard yard) {
        yard.set(MIDDLE, Jungles.FRUIT_TABLE.get());
        return yard.helper.getBlockEntity(MIDDLE);
    }

    /** {@code player} right-clicks the table in the middle of the yard with what's in their hand. */
    private static void use(JungleHunterYard yard, Player player) {
        BlockPos pos = yard.abs(MIDDLE);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0.0, FruitTableBlock.TOP - 0.5, 0.0), Direction.UP, pos, false);
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            yard.level.getBlockState(pos).useWithoutItem(yard.level, player, hit);
        } else {
            yard.level.getBlockState(pos).useItemOn(held, yard.level, player, InteractionHand.MAIN_HAND, hit);
        }
    }
}
