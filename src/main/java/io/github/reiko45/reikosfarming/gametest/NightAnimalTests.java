package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.nocturnal.AardvarkEntity;
import io.github.reiko45.reikosfarming.nocturnal.BushbabyEntity;
import io.github.reiko45.reikosfarming.nocturnal.CucumberVineBlock;
import io.github.reiko45.reikosfarming.nocturnal.FruitBatEntity;
import io.github.reiko45.reikosfarming.nocturnal.GliderWatch;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.nocturnal.PangolinEntity;
import io.github.reiko45.reikosfarming.nocturnal.SugarGliderEntity;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals that are up at night: aardvarks, their burrows and the cucumbers only they can plant; pangolins that roll up,
 * and roll away; sugar gliders on the wing, on the job and on a shoulder; bushbabies after gum; and fruit bats, hanging about by day
 * and off with your fruit at night.
 *
 * <p>They run in a {@link JungleHunterYard}, in batches of their own for the time of day.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NightAnimalTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "night_animals_by_day";
    private static final String NIGHT = "night_animals";
    /** One with a hungry fruit bat in it that shouldn't find the next yard's Fruit Table, and one with no other bats about. */
    private static final String HAND = "night_animals_hand";
    private static final String ARRIVALS = "night_animals_arrivals";
    private static final String GUANO = "night_animals_guano";
    private static final long MORNING = 2500L;
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private NightAnimalTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, MORNING);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = HAND)
    public static void atNightWithAFruit(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = HAND)
    public static void afterTheFruit(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = GUANO)
    public static void beforeBedtime(ServerLevel level) {
        begin(level, MORNING);
    }

    @AfterBatch(batch = GUANO)
    public static void afterBedtime(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    /** Where {@code pos} in the world is in the yard. (GameTestHelper.relativePos turns it half round.) */
    private static BlockPos inYard(JungleHunterYard yard, BlockPos pos) {
        return pos.subtract(yard.abs(BlockPos.ZERO));
    }

    // ---- aardvarks

    private static DenBlockEntity burrow(JungleHunterYard yard) {
        yard.set(MIDDLE, Nocturnals.AARDVARK_BURROW.get().defaultBlockState().setValue(MouthedDenBlock.FACING, Direction.SOUTH));
        return yard.helper.getBlockEntity(MIDDLE);
    }

    private static BlockState vine(int age) {
        return Nocturnals.CUCUMBER_VINE.get().defaultBlockState().setValue(CucumberVineBlock.AGE, age);
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void anAardvarkEmptiesATermiteMound(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.mound(MIDDLE);
        AardvarkEntity aardvark = yard.put(Nocturnals.AARDVARK, new BlockPos(16, 1, 14));
        aardvark.setTrusting(true); // so it isn't off digging
        boolean[] lapped = new boolean[1];
        helper.onEachTick(() -> lapped[0] |= aardvark.isLapping());
        helper.succeedWhen(() -> {
            helper.assertTrue(aardvark.laps() == TermiteMoundBlock.FULL && lapped[0], "it should lap up every termite, " + yard.doing(aardvark));
            helper.assertTrue(TermiteMoundBlock.termites(yard.level, yard.abs(MIDDLE)) == 0, "there's nobody home now");
            helper.assertTrue(!aardvark.isLapping(), "and it's had enough");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 900)
    public static void anAardvarkDigsUpARipeCucumber(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, vine(CucumberVineBlock.RIPE));
        yard.set(new BlockPos(9, 1, 12), vine(2));
        AardvarkEntity aardvark = yard.put(Nocturnals.AARDVARK, new BlockPos(16, 1, 14));
        aardvark.setTrusting(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(aardvark.isFull(), "it should find the cucumber, " + yard.doing(aardvark));
            helper.assertBlockProperty(MIDDLE, CucumberVineBlock.AGE, 1); // and there'll be more
            helper.assertTrue(helper.getBlockState(new BlockPos(9, 1, 12)).getValue(CucumberVineBlock.AGE) >= 2, "it leaves one that isn't ripe");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void cucumberSeedsComeUpAfterAnAardvark(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        AardvarkEntity aardvark = yard.still(Nocturnals.AARDVARK, MIDDLE);
        aardvark.setCoat("dusky");
        Player player = yard.hand(new ItemStack(Nocturnals.AARDVARK_CUCUMBER.get(), 2));
        helper.assertTrue(!aardvark.isFull() && aardvark.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "it has a cucumber out of your hand");
        helper.assertTrue(aardvark.isFull() && player.getMainHandItem().getCount() == 1, "seeds and all");

        AardvarkEntity saved = Nocturnals.AARDVARK.get().create(yard.level);
        saved.load(aardvark.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.isFull() && saved.getCoat().equals("dusky"), "it's the same aardvark after it's been saved");

        BlockPos at = aardvark.leaveSeeds(yard.level);
        helper.assertTrue(at != null && yard.level.getBlockState(at).equals(vine(0)) && aardvark.planted() == 1, "a vine comes up: " + at);
        helper.assertTrue(!aardvark.isFull() && yard.lying(Composting.MANURE.get()) == 1, "in some manure");
        yard.level.setBlockAndUpdate(at, vine(CucumberVineBlock.RIPE));
        helper.useBlock(inYard(yard, at), player);
        int picked = yard.lying(Nocturnals.AARDVARK_CUCUMBER.get());
        helper.assertTrue(picked >= 2 && picked <= 3 && yard.level.getBlockState(at).getValue(CucumberVineBlock.AGE) == 1, "ripe, it's picked by hand: " + picked);
        helper.assertTrue(new ItemStack(Nocturnals.AARDVARK_CUCUMBER.get()).is(ModTags.Items.crop("cucumber")), "and it's a cucumber like any other");
        yard.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 2400)
    public static void anAardvarkDigsABurrowAwayFromTheField(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (int x = 0; x < 25; x++) {
            yard.set(new BlockPos(x, 0, 8), Blocks.FARMLAND);
        }
        AardvarkEntity aardvark = yard.put(Nocturnals.AARDVARK, new BlockPos(12, 1, 15));
        helper.succeedWhen(() -> {
            BlockPos den = aardvark.getDenPos();
            helper.assertTrue(den != null && yard.level.getBlockState(den).is(Nocturnals.AARDVARK_BURROW), "it should dig, " + yard.doing(aardvark));
            helper.assertTrue(yard.level.getBlockEntity(den) instanceof DenBlockEntity burrow && burrow.isResident(aardvark.getUUID()), "and live there");
            helper.assertTrue(Math.abs(inYard(yard, den).getZ() - 8) > 2, "well away from the field: " + inYard(yard, den));
            yard.level.setBlockAndUpdate(den, Blocks.AIR.defaultBlockState());
            for (int x = 0; x < 25; x++) {
                helper.setBlock(new BlockPos(x, 0, 8), Blocks.DIRT);
            }
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 400)
    public static void anAardvarkBoltsDownItsBurrow(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DenBlockEntity burrow = burrow(yard);
        AardvarkEntity aardvark = yard.put(Nocturnals.AARDVARK, new BlockPos(12, 1, 17));
        helper.startSequence()
                .thenExecuteAfter(5, () -> yard.still(EntityType.SPIDER, new BlockPos(12, 1, 21)))
                .thenWaitUntil(() -> helper.assertTrue(burrow.isInside(aardvark.getUUID()), "at the sight of a spider it should be gone, " + yard.doing(aardvark)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 2400)
    public static void anAardvarkAndAPangolinShareABurrow(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DenBlockEntity burrow = burrow(yard);
        AardvarkEntity aardvark = yard.put(Nocturnals.AARDVARK, new BlockPos(12, 1, 15));
        PangolinEntity pangolin = yard.put(Nocturnals.PANGOLIN, new BlockPos(14, 1, 15));
        helper.assertTrue(burrow.settle(aardvark) && burrow.settle(pangolin), "there's room for both");
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.isInside(aardvark.getUUID()), "the aardvark should be in bed, " + yard.doing(aardvark));
            helper.assertTrue(burrow.isInside(pangolin.getUUID()), "and so should the pangolin, " + yard.doing(pangolin));
            yard.clear();
        });
    }

    // ---- pangolins

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void nothingGetsThroughAPangolinsScales(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PangolinEntity pangolin = yard.still(Nocturnals.PANGOLIN, MIDDLE);
        Mob zombie = yard.still(EntityType.HUSK, new BlockPos(12, 1, 14));
        helper.assertTrue(!pangolin.isBall() && pangolin.canBeSeenAsEnemy() && !pangolin.isHidden(), "it's out for a walk");
        pangolin.startle(zombie.position(), 100);
        helper.assertTrue(pangolin.isRolled() && pangolin.isBall() && !pangolin.isFleeing(), "it doesn't run, it rolls up");
        helper.assertTrue(!pangolin.canBeSeenAsEnemy() && pangolin.isHidden(), "and nothing wants anything of a ball");
        zombie.setTarget(pangolin);
        float before = pangolin.getHealth();
        pangolin.hurt(yard.level.damageSources().mobAttack(zombie), 8.0F);
        float lost = before - pangolin.getHealth();
        helper.assertTrue(lost > 0.0F && lost < 0.9F, "a tenth of it gets through, not " + lost);
        helper.assertTrue(zombie.getTarget() == null, "and whoever it was gives up");
        pangolin.unroll();
        helper.assertTrue(!pangolin.isBall() && pangolin.slips(yard.still(BigCats.LION, new BlockPos(6, 1, 6))) && pangolin.isRolled(),
                "a lion gets a mouthful of scales");
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 600)
    public static void aPangolinUnrollsWhenTheCoastIsClear(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PangolinEntity pangolin = yard.put(Nocturnals.PANGOLIN, MIDDLE);
        Mob spider = yard.still(EntityType.SPIDER, new BlockPos(12, 1, 15));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(pangolin.isRolled(), "a spider's enough to roll it up, " + yard.doing(pangolin)))
                .thenExecuteAfter(160, () -> {
                    helper.assertTrue(pangolin.isRolled(), "and it stays that way as long as it's there");
                    spider.discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(!pangolin.isRolled() && pangolin.getHealth() == pangolin.getMaxHealth(), "then it comes out again"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 300)
    public static void aBallRollsAwayDownhill(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (int step = 0; step < 6; step++) {
            for (int y = 1; y <= 6 - step; y++) {
                for (int z = 10; z <= 14; z++) {
                    yard.set(new BlockPos(5 + step, y, z), Blocks.DIRT);
                }
            }
        }
        PangolinEntity pangolin = yard.put(Nocturnals.PANGOLIN, new BlockPos(5, 7, 12));
        double top = yard.height(pangolin);
        pangolin.roll(100);
        helper.succeedWhen(() -> {
            helper.assertTrue(top - yard.height(pangolin) > 4.5, "it should be at the bottom of the hill, " + yard.doing(pangolin));
            helper.assertTrue(pangolin.isAlive() && pangolin.getHealth() == pangolin.getMaxHealth(), "without a scratch");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 400)
    public static void aPupRidesOnATailAndInsideTheBall(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PangolinEntity mother = yard.put(Nocturnals.PANGOLIN, MIDDLE);
        mother.setMale(false);
        PangolinEntity pup = yard.put(Nocturnals.PANGOLIN, MIDDLE.east());
        pup.setAge(-24000);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(pup.getVehicle() == mother, "it should get up on its mother's tail, " + yard.doing(pup)))
                .thenExecute(() -> {
                    mother.roll(100);
                    helper.assertTrue(pup.isRolled(), "they roll up together");
                    helper.assertFalse(pup.hurt(yard.level.damageSources().mobAttack(mother), 5.0F), "and nothing gets at it in there");
                    pup.setAge(0);
                })
                .thenWaitUntil(() -> helper.assertTrue(!pup.isPassenger(), "a big one walks by itself"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1500)
    public static void aPangolinHasTheSilverfishOutOfStone(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Blocks.INFESTED_STONE_BRICKS);
        Mob silverfish = yard.still(EntityType.SILVERFISH, new BlockPos(9, 1, 9));
        PangolinEntity pangolin = yard.put(Nocturnals.PANGOLIN, new BlockPos(15, 1, 13));
        helper.succeedWhen(() -> {
            helper.assertTrue(!silverfish.isAlive() && pangolin.verminEaten() == 1, "it should eat the silverfish, " + yard.doing(pangolin));
            helper.assertBlockPresent(Blocks.STONE_BRICKS, MIDDLE);
            helper.assertTrue(pangolin.stonesCleaned() == 1, "and have the rest out of the stone");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 900)
    public static void aPangolinLicksTheBugsOffACrop(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE.below(), Blocks.FARMLAND);
        yard.set(MIDDLE, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.assertTrue(CropDiseases.infect(yard.level, yard.abs(MIDDLE), Affliction.PESTS), "the wheat has bugs");
        PangolinEntity pangolin = yard.put(Nocturnals.PANGOLIN, new BlockPos(16, 1, 13));
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(yard.level, yard.abs(MIDDLE)) != Affliction.PESTS && pangolin.cropsCleaned() == 1,
                    "it should clean the wheat, " + yard.doing(pangolin));
            helper.assertBlockPresent(Blocks.WHEAT, MIDDLE);
            helper.setBlock(MIDDLE.below(), Blocks.DIRT);
            yard.clear();
        });
    }

    // ---- sugar gliders

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 2400)
    public static void aSugarGliderGlidesFromTreeToTree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.trunk(7, 12, 7);
        yard.trunk(16, 12, 7);
        SugarGliderEntity glider = yard.put(Nocturnals.SUGAR_GLIDER, new BlockPos(9, 1, 12));
        boolean[] spread = new boolean[1];
        helper.onEachTick(() -> spread[0] |= glider.isGliding());
        helper.succeedWhen(() -> {
            helper.assertTrue(glider.glides() >= 1 && spread[0], "it should go from one trunk to the other, " + yard.doing(glider));
            helper.assertTrue(glider.getHealth() == glider.getMaxHealth(), "in one piece");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 300)
    public static void aSugarGliderNeverFalls(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SugarGliderEntity glider = yard.put(Nocturnals.SUGAR_GLIDER, new BlockPos(12, 14, 12));
        boolean[] spread = new boolean[1];
        helper.onEachTick(() -> spread[0] |= glider.isGliding());
        helper.succeedWhen(() -> {
            helper.assertTrue(glider.onGround() && spread[0], "it should sail down, " + yard.doing(glider));
            helper.assertTrue(glider.getHealth() == glider.getMaxHealth() && !glider.isGliding(), "and land softly");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true)
    public static void sugarGlidersPollinateInTheDark(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos crop = yard.abs(MIDDLE);
        helper.assertFalse(Pollination.isPollinated(yard.level, crop), "there's nobody at the flowers");
        SugarGliderEntity glider = yard.still(Nocturnals.SUGAR_GLIDER, new BlockPos(14, 1, 14));
        helper.assertTrue(Pollination.isPollinated(yard.level, crop), "it's after the nectar");
        glider.setAsleep(true);
        helper.assertFalse(Pollination.isPollinated(yard.level, crop), "not in its sleep");
        glider.setAsleep(false);
        glider.moveTo(yard.abs(new BlockPos(21, 1, 21)), 0.0F, 0.0F);
        helper.assertFalse(Pollination.isPollinated(yard.level, crop), "nor from the other end of the garden");
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true)
    public static void aSugarGliderKeepsWatchFromYourShoulder(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FakePlayer owner = yard.person(MIDDLE, ItemStack.EMPTY);
        Mob near = yard.still(EntityType.ZOMBIE, new BlockPos(12, 1, 20));
        LivingEntity cow = yard.still(EntityType.COW, new BlockPos(8, 1, 12));
        helper.assertTrue(GliderWatch.keepWatch(owner) == 0 && !near.hasEffect(MobEffects.GLOWING), "nobody's keeping watch");

        SugarGliderEntity glider = yard.still(Nocturnals.SUGAR_GLIDER, MIDDLE.east());
        glider.setCoat("leucistic");
        helper.assertFalse(glider.climbOnto(owner), "a wild one doesn't get on anybody's shoulder");
        glider.befriend(owner);
        helper.assertTrue(glider.climbOnto(owner) && glider.isRemoved(), "yours does");
        CompoundTag shoulder = owner.getShoulderEntityLeft();
        helper.assertTrue(GliderWatch.isGlider(shoulder) && shoulder.getString("Coat").equals("leucistic"), "there it sits, just as white as it was");
        int seen = GliderWatch.keepWatch(owner);
        helper.assertTrue(seen >= 1 && near.hasEffect(MobEffects.GLOWING) && !cow.hasEffect(MobEffects.GLOWING), "it gives the zombie away, and not the cow: " + seen);
        helper.assertTrue(GliderWatch.keepWatch(owner) == 0, "once is enough");

        SugarGliderEntity again = (SugarGliderEntity) EntityType.create(shoulder, yard.level).orElseThrow();
        helper.assertTrue(again.isTame() && again.isOwnedBy(owner) && again.getCoat().equals("leucistic"), "and it's the same one when it gets down");
        owner.discard();
        yard.done();
    }

    // ---- bushbabies

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void aTameBushbabyBringsYouGum(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (int y = 1; y <= 4; y++) {
            yard.set(new BlockPos(12, y, 12), Blocks.ACACIA_LOG);
        }
        BushbabyEntity bushbaby = yard.put(Nocturnals.BUSHBABY, new BlockPos(17, 1, 14));
        bushbaby.befriend(yard.person(new BlockPos(19, 1, 15), ItemStack.EMPTY)); // with nobody home, it'd sit and wait
        boolean[] licked = new boolean[1];
        helper.onEachTick(() -> licked[0] |= bushbaby.isLicking());
        helper.succeedWhen(() -> {
            helper.assertTrue(bushbaby.lumps() == 1 && licked[0], "it should scrape off a lump of gum, " + yard.doing(bushbaby));
            helper.assertTrue(yard.lying(Nocturnals.ACACIA_GUM.get()) == 1 && !bushbaby.isLicking(), "and that'll do for tonight");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true)
    public static void aWildBushbabySometimesLeavesGum(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BushbabyEntity bushbaby = yard.still(Nocturnals.BUSHBABY, MIDDLE);
        int left = 0;
        for (int night = 0; night < 80; night++) {
            left += bushbaby.finishGum(yard.level, yard.abs(MIDDLE.east())) ? 1 : 0;
        }
        helper.assertTrue(left > 0 && left < 60 && left == yard.lying(Nocturnals.ACACIA_GUM.get()), "now and then, not " + left + " nights in 80");
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 400)
    public static void aBushbabyNeverWalksWhereItCanJump(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BushbabyEntity bushbaby = yard.put(Nocturnals.BUSHBABY, new BlockPos(4, 1, 12));
        bushbaby.removeAllGoals(goal -> true);
        Vec3 there = Vec3.atBottomCenterOf(yard.abs(new BlockPos(18, 1, 12)));
        helper.startSequence()
                .thenExecuteAfter(10, () -> bushbaby.getNavigation().moveTo(there.x, there.y, there.z, 1.0))
                .thenWaitUntil(() -> helper.assertTrue(bushbaby.position().distanceTo(there) < 1.5 && bushbaby.leaps() >= 3,
                        "it should get there in leaps, not " + bushbaby.leaps() + ", " + yard.doing(bushbaby)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    // ---- fruit bats

    private static FruitTableBlockEntity table(JungleHunterYard yard) {
        yard.set(MIDDLE, Jungles.FRUIT_TABLE.get());
        return yard.helper.getBlockEntity(MIDDLE);
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void fruitBatsHangUpsideDownByDay(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(12, 12, 7);
        FruitBatEntity bat = yard.put(Nocturnals.FRUIT_BAT, new BlockPos(16, 4, 16));
        FruitBatEntity other = yard.put(Nocturnals.FRUIT_BAT, new BlockPos(8, 4, 16));
        bat.setRange(yard.abs(MIDDLE)); // so they don't end up in the next yard, with whatever's in that
        other.setRange(yard.abs(MIDDLE));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bat.isHanging() && bat.isResting() && other.isHanging(), "they should be hung up for the day, "
                        + yard.doing(bat) + "; " + yard.doing(other)))
                .thenExecute(() -> {
                    BlockPos roof = BlockPos.containing(bat.getX(), bat.getBoundingBox().maxY + 0.2, bat.getZ());
                    helper.assertTrue(yard.level.getBlockState(roof).is(Blocks.JUNGLE_LEAVES), "under the leaves");
                    bat.scareCamp(Vec3.atBottomCenterOf(yard.abs(MIDDLE)));
                    helper.assertTrue(!bat.isHanging() && !other.isHanging() && other.isScared(), "one goes up, and they all go up");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1500)
    public static void aFruitBatPlantsATreeFromYourTable(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FruitTableBlockEntity table = table(yard);
        table.add(new ItemStack(Items.APPLE, 2));
        yard.tree(17, 17, 7);
        FruitBatEntity bat = yard.put(Nocturnals.FRUIT_BAT, new BlockPos(7, 5, 7));
        bat.setHome(yard.abs(MIDDLE));
        boolean[] hung = new boolean[1];
        helper.onEachTick(() -> hung[0] |= bat.isHanging() && bat.getFruit().is(Items.APPLE));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bat.getFruit().is(Items.APPLE) && table.taken() == 1, "it should help itself to an apple, " + yard.doing(bat)))
                .thenWaitUntil(() -> helper.assertTrue(bat.getFruit().isEmpty() && hung[0], "and eat it hanging up, " + yard.doing(bat)))
                .thenExecute(() -> {
                    helper.assertFalse(bat.isHungry(), "that was a good apple");
                    FruitBatEntity saved = Nocturnals.FRUIT_BAT.get().create(yard.level);
                    saved.load(bat.saveWithoutId(new CompoundTag()));
                    helper.assertTrue(saved.kindName().equals(bat.kindName()) && !saved.isHungry(), "it's the same bat after it's been saved");
                    BlockPos sapling = bat.dropSeed(yard.level, 1.0);
                    helper.assertTrue(sapling != null && yard.level.getBlockState(sapling).is(Blocks.OAK_SAPLING) && bat.planted() == 1, "an oak comes up: " + sapling);
                    yard.level.setBlockAndUpdate(sapling, Blocks.AIR.defaultBlockState());
                    helper.assertTrue(bat.dropSeed(yard.level, 0.0) == null && bat.dropSeed(yard.level, 1.0) == null, "two seeds, and that's all there were");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = HAND, skyAccess = true, timeoutTicks = 900)
    public static void aFruitBatTakesAFruitOutOfYourHand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FakePlayer person = yard.person(MIDDLE, new ItemStack(Items.APPLE, 2));
        FruitBatEntity bat = yard.put(Nocturnals.FRUIT_BAT, new BlockPos(17, 4, 15));
        helper.succeedWhen(() -> {
            helper.assertTrue(bat.getFruit().is(Items.APPLE), "it should come for the apple, " + yard.doing(bat));
            helper.assertTrue(person.getMainHandItem().getCount() == 1, "and take just the one");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = GUANO, skyAccess = true, timeoutTicks = 1200)
    public static void theresGuanoUnderWhereABatSlept(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, MORNING);
        double chance = Config.FRUIT_BAT_GUANO_CHANCE.get();
        Config.FRUIT_BAT_GUANO_CHANCE.set(1.0);
        yard.tree(12, 12, 7);
        FruitBatEntity bat = yard.put(Nocturnals.FRUIT_BAT, new BlockPos(16, 4, 16));
        bat.setRange(yard.abs(MIDDLE));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bat.isResting(), "it should be asleep, " + yard.doing(bat)))
                .thenExecute(() -> JungleHunterYard.atTime(yard.level, JungleHunterYard.MIDNIGHT))
                .thenWaitUntil(() -> helper.assertTrue(yard.lying(BatHouses.BAT_GUANO.get()) == 1 && !bat.isResting(), "good for the garden"))
                .thenExecute(() -> {
                    Config.FRUIT_BAT_GUANO_CHANCE.set(chance);
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = ARRIVALS, skyAccess = true)
    public static void fruitBatsFindAFruitTable(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FruitTableBlockEntity table = table(yard);
        RandomSource random = yard.level.getRandom();
        List<FruitBatEntity> camp = new ArrayList<>();
        for (int tries = 0; tries < 40 && camp.size() < Nocturnals.CAMP; tries++) {
            FruitBatEntity bat = Nocturnals.arrive(yard.level, table, random);
            if (bat != null) {
                bat.setNoAi(true);
                yard.mind(bat);
                camp.add(bat);
                helper.assertTrue(yard.abs(MIDDLE).equals(bat.getHome()), "it has come for the table");
                bat.moveTo(yard.abs(new BlockPos(12, 6, 12 + camp.size())), 0.0F, 0.0F);
            }
        }
        helper.assertTrue(camp.size() == Nocturnals.CAMP, "three should come, not " + camp.size());
        for (int tries = 0; tries < 20; tries++) {
            helper.assertTrue(Nocturnals.arrive(yard.level, table, random) == null, "and no more than that");
        }
        yard.done();
    }

    // ---- where they live, and what they're good for

    @GameTest(template = YARD, batch = ARRIVALS, skyAccess = true)
    public static void whereTheNightAnimalsLive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(Nocturnals.AARDVARK.get(), Nocturnals.PANGOLIN.get(), Nocturnals.BUSHBABY.get())) {
            helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.SAVANNA), type), type + " should live on the savanna");
            helper.assertFalse(RatiteTests.spawns(biome(level, Biomes.PLAINS), type), type + " shouldn't live on the plains");
        }
        helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.FOREST), Nocturnals.SUGAR_GLIDER.get()), "sugar gliders live in the woods");
        helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.JUNGLE), Nocturnals.FRUIT_BAT.get())
                && RatiteTests.spawns(biome(level, Biomes.MANGROVE_SWAMP), Nocturnals.FRUIT_BAT.get()), "fruit bats live in jungles and mangroves");
        var patch = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_aardvark_cucumbers")));
        helper.assertTrue(biome(level, Biomes.SAVANNA).getGenerationSettings().hasFeature(patch), "and the cucumbers where the aardvarks are");
        for (Mob animal : List.of(Nocturnals.AARDVARK.get().create(level), Nocturnals.FRUIT_BAT.get().create(level), Nocturnals.SUGAR_GLIDER.get().create(level))) {
            helper.assertTrue(animal != null && animal.getMaxHealth() > 0.0F, "each can be made");
        }
        helper.assertTrue(Plains.CHEETAH.get().is(Nocturnals.THREATS), "a cheetah's a threat to them");
        helper.succeed();
    }

    private static Biome biome(ServerLevel level, ResourceKey<Biome> key) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key);
    }

    @GameTest(template = YARD, batch = ARRIVALS, skyAccess = true)
    public static void whatGumIsGoodFor(GameTestHelper helper) {
        ItemStack gum = new ItemStack(Nocturnals.ACACIA_GUM.get());
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack none = ItemStack.EMPTY;
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack dirt = new ItemStack(Items.DIRT);
        assertCrafts(helper, List.of(string, string, none, string, gum, none, none, none, string), Items.LEAD, 2);
        assertCrafts(helper, List.of(gum, none, none, new ItemStack(Items.PISTON), none, none, none, none, none), Items.STICKY_PISTON, 1);
        assertCrafts(helper, List.of(gum, sugar, none, sugar, new ItemStack(Items.APPLE), none, none, none, none), Nocturnals.GUMDROPS.get(), 6);
        assertCrafts(helper, List.of(dirt, dirt, dirt, dirt, new ItemStack(Nocturnals.AARDVARK_CUCUMBER.get()), dirt, none, none, none),
                Nocturnals.AARDVARK_BURROW_ITEM.get(), 1);
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, List<ItemStack> grid, Item made, int count) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> ((CraftingRecipe) recipe.value()).assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(made) && result.getCount() == count, grid + " should make " + count + " " + made + ", not " + result);
    }
}
