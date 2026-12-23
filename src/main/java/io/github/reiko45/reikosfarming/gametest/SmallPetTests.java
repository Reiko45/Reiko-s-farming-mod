package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.growlight.GrowLightNetwork;
import io.github.reiko45.reikosfarming.growlight.GrowLights;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.smallpet.BirdcageBlock;
import io.github.reiko45.reikosfarming.smallpet.BirdcageBlockEntity;
import io.github.reiko45.reikosfarming.smallpet.BirdcageItem;
import io.github.reiko45.reikosfarming.smallpet.BudgieEntity;
import io.github.reiko45.reikosfarming.smallpet.CageBird;
import io.github.reiko45.reikosfarming.smallpet.CanaryEntity;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlock;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlockEntity;
import io.github.reiko45.reikosfarming.smallpet.HamsterEntity;
import io.github.reiko45.reikosfarming.smallpet.PocketHamsterItem;
import io.github.reiko45.reikosfarming.smallpet.SmallPets;
import io.github.reiko45.reikosfarming.woodland.Birdsong;
import io.github.reiko45.reikosfarming.woodland.NightingaleEntity;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Tests for the small pets: hamsters, their cheeks and the wheel that lights the Grow Lights; budgies, their colours and the tunes they
 * learn; canaries that feel trouble coming; and the Birdcage. The aviary has its own ({@link AviaryTests}).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmallPetTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "small_pets_by_day";
    private static final String NIGHT = "small_pets_by_night";
    private static final long MORNING = 2000L;
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private SmallPetTests() {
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

    @BeforeBatch(batch = NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    private static UseOnContext on(JungleHunterYard yard, Player player, BlockPos pos) {
        BlockPos at = yard.abs(pos);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false));
    }

    // ---- hamsters

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 900)
    public static void aHamsterStuffsItsCheeks(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        HamsterEntity hamster = yard.put(SmallPets.HAMSTER, new BlockPos(8, 1, 12));
        hamster.setTrusting(true);
        hamster.setVariant(HamsterEntity.COATS.indexOf("cream"));
        Player player = yard.hand(ItemStack.EMPTY);
        ItemEntity seeds = helper.spawnItem(Items.WHEAT_SEEDS, new BlockPos(14, 1, 12));
        seeds.setItem(new ItemStack(Items.WHEAT_SEEDS, 40));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hamster.getCheeks().getCount() == HamsterEntity.CHEEKS, "it should be after the seeds, " + yard.doing(hamster)))
                .thenExecute(() -> {
                    helper.assertTrue(yard.lying(Items.WHEAT_SEEDS) == 8, "it leaves what it can't carry");
                    HamsterEntity saved = SmallPets.HAMSTER.get().create(yard.level);
                    saved.load(hamster.saveWithoutId(new CompoundTag()));
                    helper.assertTrue(saved.getCheeks().getCount() == 32 && saved.isTrusting(), "and keeps it");
                    hamster.mobInteract(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(hamster.getCheeks().isEmpty() && player.getInventory().countItem(Items.WHEAT_SEEDS) == 32, "you may have them");
                    player.getInventory().clearContent();
                    hamster.mobInteract(player, InteractionHand.MAIN_HAND);
                    ItemStack held = player.getMainHandItem();
                    helper.assertTrue(hamster.isRemoved() && held.is(SmallPets.POCKET_HAMSTER.get()) && PocketHamsterItem.coat(held) == 1, "and then the hamster: " + held);
                    held.useOn(on(yard, player, MIDDLE.below()));
                    List<HamsterEntity> down = yard.level.getEntitiesOfClass(HamsterEntity.class, helper.getBounds());
                    helper.assertTrue(down.size() == 1 && down.getFirst().isTrusting() && down.getFirst().getVariant() == 1, "it's the same one when it's down again: " + down);
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "small_pets_wheel", skyAccess = true, timeoutTicks = 300)
    public static void aHamsterInItsWheelLightsGrowLights(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), JungleHunterYard.MIDNIGHT);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, SmallPets.HAMSTER_CAGE.get());
        yard.set(MIDDLE.east(), Blocks.REDSTONE_LAMP);
        for (int i = 1; i <= 10; i++) {
            yard.set(MIDDLE.west(i), GrowLights.GROW_LIGHT.get());
        }
        HamsterCageBlockEntity cage = helper.getBlockEntity(MIDDLE);
        BlockPos pos = yard.abs(MIDDLE);
        Player player = yard.hand(new ItemStack(Items.WHEAT_SEEDS, 3));
        ShoreYard.assertSays(helper, HamsterCageBlock.status(cage), "block.reikosfarming.hamster_cage.empty", "there's no hamster yet");
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && cage.seeds().getCount() == 3, "seeds in the bowl");
        IItemHandler hopper = yard.level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(hopper != null && ItemHandlerHelper.insertItem(hopper, new ItemStack(Items.WHEAT_SEEDS, 2), false).isEmpty() && cage.seeds().getCount() == 5, "a hopper can do it too");
        helper.assertTrue(ItemHandlerHelper.insertItem(hopper, new ItemStack(Items.BREAD), false).getCount() == 1, "but not with bread");
        player.setItemInHand(InteractionHand.MAIN_HAND, PocketHamsterItem.of("grey"));
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && cage.hasHamster(), "in goes the hamster");
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(cage.isRunning() && cage.seeds().getCount() == 4, "it eats a seed, and off it goes");
                    ShoreYard.assertSays(helper, HamsterCageBlock.status(cage), "block.reikosfarming.hamster_cage.running", "it says so");
                    helper.assertBlockProperty(MIDDLE.east(), RedstoneLampBlock.LIT, true);
                    GrowLightNetwork.Survey survey = GrowLightNetwork.survey(yard.level, yard.abs(MIDDLE.west()));
                    int most = Config.GROW_LIGHTS_PER_MILL.get() / 2;
                    helper.assertTrue(survey.source() == MillPower.Source.HAMSTER && survey.lit().size() == Math.min(10, most) && survey.switchedOff() == 0, "and it lights Grow Lights, half as many as a mill: " + survey);
                    JungleHunterYard.atTime(yard.level, MORNING);
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(!cage.isRunning() && cage.hasHamster(), "it sleeps by day");
                    ShoreYard.assertSays(helper, HamsterCageBlock.status(cage), "block.reikosfarming.hamster_cage.asleep", "and it says that");
                    player.setShiftKeyDown(true);
                    helper.useBlock(MIDDLE, player);
                    helper.assertTrue(!cage.hasHamster() && PocketHamsterItem.coat(player.getMainHandItem()) == 3, "out it comes, as grey as it went in: " + player.getMainHandItem());
                    player.setShiftKeyDown(false);
                    helper.useBlock(MIDDLE, player);
                    helper.assertTrue(cage.hasHamster(), "in again");
                    yard.level.destroyBlock(pos, true);
                    helper.assertTrue(yard.level.getEntitiesOfClass(HamsterEntity.class, helper.getBounds()).size() == 1 && yard.lying(Items.WHEAT_SEEDS) == 4
                            && yard.lying(SmallPets.HAMSTER_CAGE_ITEM.get()) == 1, "and nothing's lost when the cage breaks");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- budgies

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void budgiesComeInColoursTheirParentsHide(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42L);
        Set<String> wild = new HashSet<>();
        Set<String> young = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            BudgieEntity.Genes mother = BudgieEntity.Genes.wild(random);
            BudgieEntity.Genes father = BudgieEntity.Genes.wild(random);
            wild.add(mother.colour());
            young.add(BudgieEntity.Genes.mix(mother, father, random).colour());
        }
        helper.assertTrue(wild.equals(Set.of(BudgieEntity.GREEN)), "wild ones are green: " + wild);
        helper.assertTrue(young.contains(BudgieEntity.YELLOW) && young.contains(BudgieEntity.BLUE), "their young aren't all: " + young);
        for (String colour : BudgieEntity.KINDS) {
            helper.assertTrue(BudgieEntity.Genes.of(colour).colour().equals(colour), colour + " is " + colour);
        }
        BudgieEntity.Genes blue = BudgieEntity.Genes.of(BudgieEntity.BLUE);
        BudgieEntity.Genes yellow = BudgieEntity.Genes.of(BudgieEntity.YELLOW);
        BudgieEntity.Genes both = BudgieEntity.Genes.mix(blue, yellow, random);
        helper.assertTrue(BudgieEntity.Genes.mix(blue, blue, random).colour().equals(BudgieEntity.BLUE) && both.colour().equals(BudgieEntity.GREEN), "two blues make a blue, a blue and a yellow a green");
        Set<String> grandchildren = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            grandchildren.add(BudgieEntity.Genes.mix(both, both, random).colour());
        }
        helper.assertTrue(grandchildren.contains(BudgieEntity.WHITE), "and their young may be white: " + grandchildren);

        JungleHunterYard yard = new JungleHunterYard(helper);
        BudgieEntity bird = yard.still(SmallPets.BUDGIE, MIDDLE);
        BudgieEntity mate = yard.still(SmallPets.BUDGIE, MIDDLE.east());
        bird.setKind(BudgieEntity.WHITE);
        mate.setKind(BudgieEntity.WHITE);
        helper.assertTrue(bird.getBreedOffspring(yard.level, mate) instanceof BudgieEntity chick && chick.getKind().equals(BudgieEntity.WHITE), "white birds breed true");
        BudgieEntity saved = SmallPets.BUDGIE.get().create(yard.level);
        bird.setGenes(both);
        saved.load(bird.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.genes().equals(both), "it keeps what it carries: " + saved.genes());
        yard.done();
    }

    @GameTest(template = YARD, batch = "small_pets_tune", skyAccess = true, timeoutTicks = 500)
    public static void aBudgieLearnsATuneFromANoteBlock(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Blocks.NOTE_BLOCK);
        BlockPos hung = new BlockPos(14, 1, 12);
        yard.set(hung, SmallPets.BIRDCAGE.get());
        BirdcageBlockEntity cage = helper.getBlockEntity(hung);
        cage.putIn(BirdcageItem.birdIn(BirdcageItem.with(SmallPets.BUDGIE.get(), BudgieEntity.BLUE)));
        BudgieEntity bird = yard.put(SmallPets.BUDGIE, new BlockPos(10, 1, 14));
        BudgieEntity wild = yard.put(SmallPets.BUDGIE, new BlockPos(10, 1, 10));
        ShowyBirdTests.stays(bird);
        ShowyBirdTests.stays(wild);
        // one that has just dozed off has its nap out before it whistles, and that can take longer than the test does
        bird.goalSelector.removeAllGoals(goal -> goal instanceof LandBird.NapGoal);
        bird.setTrusting(true);
        wild.setTrusting(false);
        Player player = yard.hand(ItemStack.EMPTY);
        helper.startSequence()
                .thenExecuteAfter(5, () -> helper.useBlock(MIDDLE, player))
                .thenExecuteAfter(10, () -> helper.useBlock(MIDDLE, player))
                .thenExecuteAfter(20, () -> helper.useBlock(MIDDLE, player))
                .thenWaitUntil(() -> helper.assertTrue(bird.tune().notes().equals(List.of(1, 2, 3)) && bird.whistles() > 0, "it should have the tune: " + bird.tune().notes() + ", " + yard.doing(bird)))
                .thenExecute(() -> {
                    helper.assertTrue(bird.tune().noteAt(0) == 1 && bird.tune().length() >= 30 && bird.tune().length() <= 42, "in time, too: " + bird.tune().length());
                    helper.assertTrue(cage.guest() instanceof BudgieEntity caged && caged.tune().notes().equals(List.of(1, 2, 3)) && cage.performances() >= 1, "so has the one in the cage");
                    helper.assertTrue(wild.tune().isEmpty(), "a wild one isn't interested");
                    ItemStack full = new ItemStack(SmallPets.BIRDCAGE_ITEM.get());
                    BirdcageItem.putIn(full, cage.birdTag());
                    CageBird out = KeptAnimal.unpack(yard.level, BirdcageItem.birdIn(full), CageBird.class);
                    helper.assertTrue(out instanceof BudgieEntity same && same.tune().size() == 3 && same.getKind().equals(BudgieEntity.BLUE), "and it doesn't forget");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- the Birdcage

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 200)
    public static void aBirdGoesInItsCageAndOutAgain(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CanaryEntity canary = yard.still(SmallPets.CANARY, MIDDLE);
        canary.setKind(CanaryEntity.VARIEGATED);
        canary.setTrusting(false);
        Player player = yard.hand(new ItemStack(SmallPets.BIRDCAGE_ITEM.get()));
        ItemStack cage = player.getMainHandItem();
        cage.interactLivingEntity(player, canary, InteractionHand.MAIN_HAND);
        helper.assertTrue(canary.isAlive() && BirdcageItem.birdIn(cage) == null, "a wild bird won't have it");
        NightingaleEntity nightingale = yard.still(Woodlands.NIGHTINGALE, new BlockPos(9, 1, 9));
        nightingale.setTrusting(true);
        cage.interactLivingEntity(player, nightingale, InteractionHand.MAIN_HAND);
        helper.assertTrue(nightingale.isAlive() && BirdcageItem.birdIn(cage) == null, "nor will a nightingale, ever");
        Player feeder = yard.hand(new ItemStack(Items.WHEAT_SEEDS));
        helper.assertTrue(canary.mobInteract(feeder, InteractionHand.MAIN_HAND).consumesAction() && canary.isTrusting(), "seeds win it over");
        cage.interactLivingEntity(player, canary, InteractionHand.MAIN_HAND);
        ItemStack full = player.getMainHandItem();
        helper.assertTrue(canary.isRemoved() && BirdcageItem.birdIn(full) != null, "then in it goes: " + full);

        BlockPos stand = new BlockPos(6, 1, 6);
        helper.assertTrue(full.useOn(on(yard, player, stand.below())).consumesAction() && player.getMainHandItem().isEmpty(), "you can put it down");
        yard.mind(stand);
        BirdcageBlockEntity there = helper.getBlockEntity(stand);
        helper.assertTrue(there.guest() instanceof CanaryEntity same && same.getKind().equals(CanaryEntity.VARIEGATED), "with the bird in it: " + there.birdTag());
        helper.assertTrue(yard.level.getEntitiesOfClass(CanaryEntity.class, helper.getBounds()).isEmpty(), "and not beside it");
        ShoreYard.assertSays(helper, there.status(), "block.reikosfarming.birdcage.sings", "it's awake");
        helper.assertTrue(there.perform() && there.performances() == 1 && !there.perform(), "it sings when it's asked, once at a time");
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(stand), yard.level, yard.abs(stand), there);
        helper.assertTrue(drops.size() == 1 && BirdcageItem.birdIn(drops.getFirst()) != null, "broken, it's one cage with a bird in it: " + drops);
        player.setShiftKeyDown(true);
        helper.useBlock(stand, player);
        List<CanaryEntity> out = yard.level.getEntitiesOfClass(CanaryEntity.class, helper.getBounds());
        helper.assertTrue(!there.hasBird() && out.size() == 1 && out.getFirst().isTrusting() && out.getFirst().getKind().equals(CanaryEntity.VARIEGATED), "and out it comes: " + out);
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 200)
    public static void redstoneHasACagedBirdSing(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos hook = new BlockPos(12, 3, 12);
        yard.set(hook.above(), Blocks.OAK_PLANKS);
        yard.set(hook, SmallPets.BIRDCAGE.get().defaultBlockState().setValue(BirdcageBlock.HANGING, true));
        BirdcageBlockEntity cage = helper.getBlockEntity(hook);
        cage.putIn(BirdcageItem.birdIn(BirdcageItem.with(SmallPets.CANARY.get(), CanaryEntity.YELLOW)));
        int before = cage.performances();
        yard.set(hook.east(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(cage.performances() == before + 1, "a signal sets it off: " + cage.performances());
            yard.level.setBlockAndUpdate(yard.abs(hook.above()), Blocks.AIR.defaultBlockState());
            helper.assertBlockNotPresent(SmallPets.BIRDCAGE.get(), hook);
            helper.assertTrue(yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds(), item -> BirdcageItem.birdIn(item.getItem()) != null).size() == 1, "with nothing to hang from it falls, bird and all");
            Birdsong.forget(yard.level);
            yard.done();
        });
    }

    // ---- canaries

    @GameTest(template = YARD, batch = "small_pets_alarm", skyAccess = true, timeoutTicks = 300)
    public static void aCanaryWarnsOfMonstersAndLava(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, SmallPets.BIRDCAGE.get());
        BirdcageBlockEntity cage = helper.getBlockEntity(MIDDLE);
        ItemStack carried = BirdcageItem.with(SmallPets.CANARY.get(), CanaryEntity.YELLOW);
        cage.putIn(BirdcageItem.birdIn(carried));
        Player miner = yard.hand(carried);
        BlockPos pos = yard.abs(MIDDLE);
        helper.assertTrue(BirdcageItem.warn(yard.level, miner) == CanaryEntity.Danger.NONE && cage.danger() == CanaryEntity.Danger.NONE, "all's well");
        for (int y = 1; y <= 3; y++) {
            for (int z = 9; z <= 15; z++) {
                yard.set(new BlockPos(15, y, z), Blocks.STONE);
            }
        }
        Husk[] husk = {yard.still(EntityType.HUSK, new BlockPos(18, 1, 12))};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cage.danger() == CanaryEntity.Danger.MONSTER, "it should feel the husk behind the wall"))
                .thenExecute(() -> {
                    helper.assertBlockProperty(MIDDLE, BirdcageBlock.ALARMED, true);
                    helper.assertTrue(yard.level.hasNeighborSignal(pos.north()), "it gives a signal");
                    int signal = helper.getBlockState(MIDDLE).getAnalogOutputSignal(yard.level, pos);
                    helper.assertTrue(signal >= 8 && signal <= 11, "and a comparator reads how near it is: " + signal);
                    helper.assertFalse(cage.perform(), "it's in no mood to sing");
                    ShoreYard.assertSays(helper, cage.status(), "block.reikosfarming.birdcage.monster", "it says so");
                    helper.assertTrue(BirdcageItem.warn(yard.level, miner) == CanaryEntity.Danger.MONSTER, "so does the one you carry");
                    husk[0].discard();
                    yard.set(new BlockPos(14, 0, 12), Blocks.LAVA);
                })
                .thenWaitUntil(() -> helper.assertTrue(cage.danger() == CanaryEntity.Danger.LAVA, "it should feel the lava"))
                .thenExecute(() -> {
                    helper.assertTrue(BirdcageItem.warn(yard.level, miner) == CanaryEntity.Danger.LAVA, "that too");
                    yard.level.setBlockAndUpdate(yard.abs(new BlockPos(14, 0, 12)), Blocks.DIRT.defaultBlockState());
                })
                .thenWaitUntil(() -> helper.assertBlockProperty(MIDDLE, BirdcageBlock.ALARMED, false))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "small_pets_orange", skyAccess = true, timeoutTicks = 200)
    public static void carrotsTurnACanaryOrange(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.CANARY_COLOR_TIME, 40);
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        CanaryEntity yellow = yard.still(SmallPets.CANARY, MIDDLE);
        CanaryEntity white = yard.still(SmallPets.CANARY, new BlockPos(9, 1, 9));
        yellow.setKind(CanaryEntity.YELLOW);
        white.setKind(CanaryEntity.WHITE);
        yellow.setTrusting(true);
        white.setTrusting(true);
        Player player = yard.hand(new ItemStack(Items.CARROT, 6));
        for (int i = 0; i < CanaryEntity.COLOR_MEALS; i++) {
            helper.assertFalse(yellow.isOrange(), "not at once");
            yellow.mobInteract(player, InteractionHand.MAIN_HAND);
            white.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(yellow.isOrange() && yellow.coat().equals(CanaryEntity.ORANGE) && player.getMainHandItem().isEmpty(), "it takes three");
        helper.assertFalse(white.isOrange(), "a white one stays white");
        CanaryEntity saved = SmallPets.CANARY.get().create(yard.level);
        saved.load(yellow.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.isOrange(), "it lasts");
        helper.succeedWhen(() -> {
            helper.assertTrue(!yellow.isOrange() && yard.lying(Items.FEATHER) == 1, "until it moults");
            settings.back();
            yard.clear();
        });
    }
}
