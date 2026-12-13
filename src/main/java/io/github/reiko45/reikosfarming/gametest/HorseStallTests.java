package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.stable.HorseStallBlock;
import io.github.reiko45.reikosfarming.stable.HorseStallBlockEntity;
import io.github.reiko45.reikosfarming.stable.Stables;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Horse Stall: horses living at one, the manger, the brush hook, happy horses' stride and stable-bred
 * foals.
 *
 * <p>They run on the 25 by 25 dog yard, in a batch of their own, with the stall in the middle, so a stall never takes in
 * another test's horses. Tests call {@link HorseStallBlockEntity#lookIn} themselves rather than wait for the stall's own
 * timer.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HorseStallTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "horse_stall";
    private static final BlockPos STALL = new BlockPos(12, 1, 12);

    private HorseStallTests() {
    }

    // ---- living at a stall

    @GameTest(template = YARD, batch = BATCH)
    public static void tamedHorsesMoveIntoAStallAndWildOnesDont(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse wild = horse(helper, STALL.east(1), false);
        AbstractHorse tame = horse(helper, STALL.west(2), true);
        AbstractHorse resident = stall.lookIn(helper.getLevel());
        BlockPos at = helper.absolutePos(STALL);

        helper.assertTrue(resident == tame, "the tamed horse should move in, even with a wild one closer");
        helper.assertTrue(at.equals(Stables.home(tame)) && Stables.isStalled(tame), "the tamed horse should live at the stall");
        helper.assertTrue(tame.hasRestriction() && tame.getRestrictCenter().equals(at) && tame.getRestrictRadius() == Stables.radius(),
                "it should stay in its stall");
        helper.assertFalse(Stables.isStalled(wild), "the wild horse stays wild");
        helper.assertValueEqual(stall.horseName(), tame.getName().getString(), "the name plate should show its name");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void donkeysAndMulesLiveInStallsButLlamasDont(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse llama = tame(helper.spawnWithNoFreeWill(EntityType.LLAMA, STALL.east(1)));
        AbstractHorse donkey = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, STALL.west(2)));
        helper.assertTrue(stall.lookIn(helper.getLevel()) == donkey, "a tamed donkey should move in");
        helper.assertFalse(Stables.isStabled(llama), "llamas don't live in stalls");

        BlockPos second = STALL.north(5);
        helper.setBlock(second, Stables.HORSE_STALL.get());
        HorseStallBlockEntity other = (HorseStallBlockEntity) helper.getBlockEntity(second);
        AbstractHorse mule = tame(helper.spawnWithNoFreeWill(EntityType.MULE, second.north(1)));
        helper.assertTrue(other.lookIn(helper.getLevel()) == mule, "and so should a tamed mule");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aStallHoldsOneHorseAndAHorseOneStall(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse first = horse(helper, STALL.east(1), true);
        AbstractHorse second = horse(helper, STALL.west(2), true);
        stall.lookIn(helper.getLevel());
        stall.lookIn(helper.getLevel());
        helper.assertTrue(stall.isHome(first) && Stables.home(second) == null, "only the nearer horse should move in");

        BlockPos next = STALL.west(4);
        helper.setBlock(next, Stables.HORSE_STALL.get());
        HorseStallBlockEntity other = (HorseStallBlockEntity) helper.getBlockEntity(next);
        helper.assertTrue(other.lookIn(helper.getLevel()) == second, "the next stall takes the other horse, not the first one again");
        helper.assertTrue(helper.absolutePos(STALL).equals(Stables.home(first)), "the first horse stays at its own stall");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void foalsDontMoveIn(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse foal = horse(helper, STALL.east(1), true);
        foal.setBaby(true);
        helper.assertTrue(stall.lookIn(helper.getLevel()) == null && !stall.isTaken(), "a foal is too young for a stall of its own");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aHorseFarFromItsStallRoamsFree(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse far = horse(helper, new BlockPos(24, 1, 24), true);
        stall.take(far);
        helper.assertTrue(helper.absolutePos(STALL).equals(Stables.home(far)), "it still lives at the stall");
        helper.assertFalse(far.hasRestriction(), "but more than " + Stables.RECALL_RANGE + " blocks off, it isn't pulled back");
        far.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(STALL.east(6))));
        stall.lookIn(helper.getLevel());
        helper.assertTrue(far.hasRestriction() && far.getRestrictCenter().equals(helper.absolutePos(STALL)), "back nearby, it walks home");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void horsesLeaveWhenTheirStallIsBroken(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        stall.lookIn(helper.getLevel());
        stall.setMeals(20);
        stall.hangBrush(new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        helper.setBlock(STALL, Blocks.AIR);

        helper.assertTrue(Stables.home(horse) == null && !horse.hasRestriction(), "with the stall gone the horse is free again");
        helper.assertItemEntityCountIs(Items.HAY_BLOCK, STALL, 2.0, 2);
        helper.assertItemEntityCountIs(ModRegistries.ANIMAL_FEED.get(), STALL, 2.0, 2);
        helper.assertItemEntityPresent(AnimalCare.GROOMING_BRUSH.get(), STALL, 2.0);
        helper.assertBlockNotPresent(Stables.HORSE_STALL.get(), STALL);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void sneakingTakesTheBrushThenMovesTheHorseOut(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        stall.lookIn(helper.getLevel());
        stall.hangBrush(new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        helper.assertTrue(helper.getBlockState(STALL).getValue(HorseStallBlock.BRUSH), "the brush should show on its hook");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        click(helper, player);
        helper.assertTrue(player.getInventory().countItem(AnimalCare.GROOMING_BRUSH.get()) == 1 && stall.brush().isEmpty(),
                "sneaking with an empty hand should take the brush down first");
        helper.assertTrue(stall.isHome(horse), "and leave the horse be");
        click(helper, player);
        helper.assertTrue(!stall.isTaken() && Stables.home(horse) == null, "the next time it moves the horse out");
        helper.succeed();
    }

    // ---- the manger

    @GameTest(template = YARD, batch = BATCH)
    public static void theMangerTakesHayFeedAndWheatButNotCarrots(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        helper.assertTrue(stall.insertFood(new ItemStack(Items.HAY_BLOCK), false) == 1 && stall.meals() == 9, "a hay bale is nine meals");
        helper.assertTrue(stall.insertFood(new ItemStack(ModRegistries.ANIMAL_FEED.get(), 3), false) == 3 && stall.meals() == 12,
                "Animal Feed is one meal each");
        helper.assertTrue(stall.insertFood(new ItemStack(Items.WHEAT, 2), false) == 2 && stall.meals() == 14, "and so is wheat");
        helper.assertTrue(stall.insertFood(new ItemStack(Items.CARROT, 4), false) == 0, "carrots aren't manger food");
        helper.assertValueEqual(helper.getBlockState(STALL).getValue(HorseStallBlock.HAY), HorseStallBlock.hayLevel(14), "the hay should show");

        stall.setMeals(60);
        helper.assertTrue(stall.insertFood(new ItemStack(Items.HAY_BLOCK), false) == 0, "only whole bales go in");
        helper.assertTrue(stall.insertFood(new ItemStack(Items.WHEAT, 10), false) == 4 && stall.meals() == HorseStallBlockEntity.CAPACITY,
                "wheat tops it up");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void hoppersFillTheMangerWithBales(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STALL), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the manger");
        ItemStack left = handler.insertItem(0, new ItemStack(Items.HAY_BLOCK, 8), false);
        helper.assertTrue(left.getCount() == 1 && stall.meals() == 63, "seven bales fit in a 64-meal manger, got " + stall.meals());
        helper.assertTrue(handler.getStackInSlot(0).isEmpty(), "the slot always looks empty, so hoppers keep trying");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "nothing comes out of a manger");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rightClickingWithHayFillsTheManger(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HAY_BLOCK, 3));
        BlockPos pos = helper.absolutePos(STALL);
        helper.getBlockState(STALL).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        helper.assertTrue(stall.meals() == 27 && player.getMainHandItem().isEmpty(), "three bales should go in, got " + stall.meals());
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void theMangerFeedsAHungryHorseButNotAFullOne(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        stall.setMeals(9);
        AnimalCare.setFullness(horse, 30.0F);
        stall.lookIn(helper.getLevel());
        float fed = AnimalCare.state(horse).fullness();
        helper.assertTrue(fed >= 30.0F + AnimalCare.MEAL - 1.0F && stall.meals() == 8, "a hungry horse should eat a meal, fullness " + fed);
        stall.lookIn(helper.getLevel());
        helper.assertTrue(stall.meals() == 8, "a well-fed horse leaves the rest");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMealHealsAHurtHorse(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(horse, 30.0F);
        }
        stall.setMeals(5);
        horse.setHealth(horse.getMaxHealth() - 6.0F);
        stall.lookIn(helper.getLevel());
        helper.assertTrue(horse.getHealth() == horse.getMaxHealth() - 6.0F + HorseStallBlockEntity.MEAL_HEALING,
                "a meal should heal a hurt horse a little, health " + horse.getHealth());
        helper.assertTrue(stall.meals() == 4, "it should come out of the manger");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aHorseOutOfItsStallDoesntEatFromIt(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        stall.lookIn(helper.getLevel());
        horse.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(STALL.east(9))));
        horse.setHealth(horse.getMaxHealth() - 6.0F);
        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(horse, 30.0F);
        }
        stall.setMeals(5);
        stall.lookIn(helper.getLevel());
        helper.assertTrue(stall.meals() == 5, "a horse out in the field can't reach its manger");
        helper.succeed();
    }

    // ---- the brush

    @GameTest(template = YARD, batch = BATCH)
    public static void aHungBrushGroomsTheHorseOnceADay(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        stall.hangBrush(new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        stall.lookIn(helper.getLevel());
        helper.assertTrue(AnimalCare.brushedToday(horse), "the stall's brush should groom the horse");
        helper.assertValueEqual(stall.brush().getDamageValue(), 1, "it wears the brush a little");
        stall.lookIn(helper.getLevel());
        helper.assertValueEqual(stall.brush().getDamageValue(), 1, "but only once a day");
        helper.assertFalse(stall.hangBrush(new ItemStack(AnimalCare.GROOMING_BRUSH.get())), "one brush hangs on the hook at a time");
        helper.succeed();
    }

    // ---- happy horses

    @GameTest(template = YARD, batch = BATCH)
    public static void aStallMakesItsHorseHappier(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse kept = horse(helper, STALL.east(2), true);
        AbstractHorse loose = horse(helper, new BlockPos(22, 1, 22), true);
        stall.lookIn(helper.getLevel());
        careFor(kept, 80.0F, 60.0F);
        careFor(loose, 80.0F, 60.0F);
        float keptMood = AnimalCare.moodTarget(helper.getLevel(), kept);
        float looseMood = AnimalCare.moodTarget(helper.getLevel(), loose);
        helper.assertTrue(AnimalCare.isCaredFor(kept), "horses are farm animals now");
        helper.assertTrue(keptMood > looseMood, "a horse with a stall should be happier: " + keptMood + " vs " + looseMood);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void happyHorsesRunFasterAndSickOnesSlower(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        AbstractHorse horse = horse(helper, STALL.east(2), true);
        double base = horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        careFor(horse, 80.0F, 60.0F);
        AnimalCare.updateStride(horse);
        helper.assertTrue(Math.abs(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 1.0E-6, "a content horse runs as fast as ever");
        careFor(horse, 80.0F, 80.0F);
        AnimalCare.updateStride(horse);
        double happy = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Math.abs(happy - base * (1 + Stables.HAPPY_STRIDE_PERCENT / 100.0)) < 1.0E-6, "a happy horse runs 5% faster, got " + happy);
        careFor(horse, 90.0F, 95.0F);
        AnimalCare.updateStride(horse);
        double veryHappy = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Math.abs(veryHappy - base * (1 + Stables.VERY_HAPPY_STRIDE_PERCENT / 100.0)) < 1.0E-6,
                "a very happy horse runs 10% faster, got " + veryHappy);
        if (Config.ANIMAL_SICKNESS.get()) {
            AnimalCare.setSick(horse, true);
            helper.assertTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) < base, "a sick horse is slower, however happy it was");
        }
        helper.succeed();
    }

    // ---- stable-bred foals

    @GameTest(template = YARD, batch = BATCH)
    public static void stableBredFoalsTakeTheBetterOfTwoRolls(GameTestHelper helper) {
        AbstractHorse mother = horse(helper, STALL.east(2), true);
        AbstractHorse father = horse(helper, STALL.west(2), true);
        speed(mother, 0.2);
        speed(father, 0.25);
        careFor(mother, 80.0F, 60.0F);
        careFor(father, 80.0F, 60.0F);
        RandomSource random = RandomSource.create(45L);
        double vanilla = 0.0;
        double stable = 0.0;
        int rolls = 2000;
        for (int i = 0; i < rolls; i++) {
            double rolled = Stables.offspringSpeed(0.2, 0.25, random);
            double bred = Stables.stableBredSpeed(rolled, mother, father, random);
            helper.assertTrue(bred >= rolled && bred <= Stables.MAX_SPEED, "a stable-bred foal is never slower than its first roll");
            vanilla += rolled;
            stable += bred;
        }
        vanilla /= rolls;
        stable /= rolls;
        helper.assertTrue(Math.abs(vanilla - 0.225) < 0.003, "the first roll lands halfway between the parents on average, got " + vanilla);
        helper.assertTrue(stable > vanilla + 0.005, "stable-bred foals should be faster on average: " + stable + " vs " + vanilla);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void happyParentsHaveFasterFoals(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        AbstractHorse mother = horse(helper, STALL.east(2), true);
        AbstractHorse father = horse(helper, STALL.west(2), true);
        speed(mother, Stables.MIN_SPEED);
        speed(father, Stables.MIN_SPEED);
        careFor(mother, 90.0F, 95.0F);
        careFor(father, 90.0F, 95.0F);
        double bonus = 2 * Stables.VERY_HAPPY_PARENT_BONUS * (Stables.MAX_SPEED - Stables.MIN_SPEED);
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 200; i++) {
            double bred = Stables.stableBredSpeed(Stables.MIN_SPEED, mother, father, random);
            helper.assertTrue(bred >= Stables.MIN_SPEED + bonus - 1.0E-9, "two very happy parents add " + bonus + ", got " + bred);
        }
        speed(mother, Stables.MAX_SPEED);
        speed(father, Stables.MAX_SPEED);
        helper.assertTrue(Stables.stableBredSpeed(Stables.MAX_SPEED, mother, father, random) <= Stables.MAX_SPEED,
                "no foal is faster than the fastest horse vanilla can breed");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void breedingAtAStallGivesAStableBredFoal(GameTestHelper helper) {
        HorseStallBlockEntity stall = stall(helper);
        AbstractHorse mother = horse(helper, STALL.east(2), true);
        AbstractHorse father = horse(helper, new BlockPos(18, 1, 12), true);
        stall.lookIn(helper.getLevel());
        speed(mother, Stables.MIN_SPEED);
        speed(father, Stables.MIN_SPEED);
        careFor(mother, 90.0F, 95.0F);
        careFor(father, 90.0F, 95.0F);
        mother.spawnChildFromBreeding(helper.getLevel(), father);

        List<Horse> foals = helper.getLevel().getEntitiesOfClass(Horse.class, new AABB(helper.absolutePos(STALL)).inflate(8), Horse::isBaby);
        helper.assertTrue(!foals.isEmpty(), "a foal should be born");
        double least = AnimalCare.enabled() ? Stables.MIN_SPEED + 2 * Stables.VERY_HAPPY_PARENT_BONUS * (Stables.MAX_SPEED - Stables.MIN_SPEED)
                : Stables.MIN_SPEED;
        for (Horse foal : foals) {
            double speed = foal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
            helper.assertTrue(speed >= least - 1.0E-9 && speed <= Stables.MAX_SPEED, "the foal's speed should be at least " + least + ", got " + speed);
            helper.assertTrue(Stables.home(foal) == null, "a foal has no stall of its own yet");
        }
        helper.succeed();
    }

    // ---- hand-feeding

    @GameTest(template = YARD, batch = BATCH)
    public static void aHungryTameHorseEatsWheatFromYourHand(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed();
            return;
        }
        AbstractHorse hungry = horse(helper, STALL.east(2), true);
        AbstractHorse full = horse(helper, STALL.west(2), true);
        careFor(hungry, 20.0F, 60.0F);
        careFor(full, 99.0F, 60.0F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 4));
        player.interactOn(hungry, InteractionHand.MAIN_HAND);
        helper.assertTrue(AnimalCare.state(hungry).fullness() > 20.0F, "a hungry horse at full health should still eat wheat");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 3, "the wheat should be eaten");
        player.interactOn(full, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 3, "a full horse at full health turns wheat down, as in vanilla");
        helper.succeed();
    }

    // ---- helpers

    private static HorseStallBlockEntity stall(GameTestHelper helper) {
        for (int x = 0; x < 25; x++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        helper.setBlock(STALL, Stables.HORSE_STALL.get());
        return (HorseStallBlockEntity) helper.getBlockEntity(STALL);
    }

    private static AbstractHorse horse(GameTestHelper helper, BlockPos pos, boolean tamed) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, pos);
        horse.setTamed(tamed);
        return horse;
    }

    private static <T extends AbstractHorse> T tame(T horse) {
        horse.setTamed(true);
        return horse;
    }

    private static void speed(AbstractHorse horse, double speed) {
        horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
    }

    /** Right-clicks the stall with {@code player}'s empty hand. */
    private static void click(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(STALL);
        helper.getBlockState(STALL).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** Sets how full and how happy {@code horse} is, when animal care is on. */
    private static void careFor(AbstractHorse horse, float fullness, float mood) {
        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(horse, fullness);
            AnimalCare.setMood(horse, mood);
        }
    }
}
