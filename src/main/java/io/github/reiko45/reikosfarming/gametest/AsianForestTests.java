package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.asianforest.GharialEntity;
import io.github.reiko45.reikosfarming.asianforest.GharialNestBlock;
import io.github.reiko45.reikosfarming.asianforest.GibbonEntity;
import io.github.reiko45.reikosfarming.asianforest.SnowMonkeyEntity;
import io.github.reiko45.reikosfarming.asianforest.SunBearEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.hotspring.HotSpringFeature;
import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the Asian forests and their hot springs: gibbons that swing, sing and bring fruit; sun bears after honey; gharials
 * at their fishing, and their eggs in the sand; snow monkeys in the bath, at their snowballs and washing up; and the hot water itself.
 *
 * <p>They run in a {@link JungleHunterYard}. Those that wait for an animal to do something are each a batch of their own, or share one only
 * with tests that leave each other alone.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AsianForestTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String AT_ONCE = "asian_forests";
    private static final String DAY = "asian_forests_day";
    private static final String DAWN = "asian_forests_dawn";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private AsianForestTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void quickly(ServerLevel level) {
        begin(level, 4000L);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterwards(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, 3200L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = DAWN)
    public static void atDawn(ServerLevel level) {
        begin(level, 23300L);
    }

    @AfterBatch(batch = DAWN)
    public static void afterDawn(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    /** Raises the yard's ground a block, with a pool in the middle of it seven blocks across, and a Hot Spring Vent on its bottom if it's {@code hot}. */
    private static void pool(JungleHunterYard yard, Block ground, boolean hot) {
        for (int x = 0; x < 25; x++) {
            for (int z = 0; z < 25; z++) {
                boolean wet = Math.abs(x - 12) <= 3 && Math.abs(z - 12) <= 3;
                yard.set(new BlockPos(x, 1, z), wet ? Blocks.WATER : ground);
            }
        }
        yard.set(new BlockPos(12, 0, 12), hot ? HotSprings.VENT.get() : Blocks.DIRT);
    }

    /** A roof of leaves on four trunks, nine blocks by five, its underside {@code height} blocks up. */
    private static void canopy(JungleHunterYard yard, int height) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(4, height, 9), new BlockPos(20, height, 15))) {
            yard.leaves(pos.immutable());
        }
        for (int x : new int[] {4, 20}) {
            for (int z : new int[] {9, 15}) {
                yard.trunk(x, z, height - 1);
            }
        }
    }

    /** Somebody really there in the water, who can be hurt and healed, and stays where they are. */
    private static Player bather(JungleHunterYard yard, BlockPos pos) {
        Player player = yard.helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(yard.abs(pos));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setNoGravity(true);
        yard.level.addFreshEntity(player);
        yard.mind(player);
        return player;
    }

    private static <T extends Mob> T settled(T mob) {
        mob.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        return mob;
    }

    private static BlockState nest(int honey) {
        return Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, honey).setValue(BeehiveBlock.FACING, Direction.NORTH);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void eachLivesInItsOwnCountry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(turnsUpIn(level, AsianForests.GIBBON.get(), Biomes.BAMBOO_JUNGLE), "gibbons in the bamboo jungle");
        helper.assertTrue(turnsUpIn(level, AsianForests.SUN_BEAR.get(), Biomes.JUNGLE), "sun bears in the jungle");
        helper.assertTrue(turnsUpIn(level, AsianForests.GHARIAL.get(), Biomes.RIVER), "gharials by a river");
        for (var biome : List.of(Biomes.SNOWY_TAIGA, Biomes.CHERRY_GROVE)) {
            helper.assertTrue(turnsUpIn(level, AsianForests.SNOW_MONKEY.get(), biome), "snow monkeys in " + biome.location());
            ResourceKey<PlacedFeature> spring = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("hot_spring"));
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getGenerationSettings().features()
                    .get(GenerationStep.Decoration.LAKES.ordinal()).stream().anyMatch(feature -> feature.is(spring)), "and hot springs for them in " + biome.location());
        }
        helper.assertFalse(turnsUpIn(level, AsianForests.SNOW_MONKEY.get(), Biomes.JUNGLE), "but none where it's never cold");
        helper.succeed();
    }

    // ---- Gibbons

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void whatAGibbonHoldsOnTo(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GibbonEntity gibbon = yard.still(AsianForests.GIBBON, MIDDLE);
        BlockPos leaves = new BlockPos(12, 5, 12);
        yard.leaves(leaves);
        yard.leaves(new BlockPos(15, 5, 12));
        yard.set(new BlockPos(12, 5, 6), Blocks.CHAIN);
        yard.set(new BlockPos(6, 5, 12), Blocks.STONE);
        helper.assertTrue(gibbon.isHold(yard.abs(leaves)) && gibbon.isHold(yard.abs(new BlockPos(12, 5, 6))), "leaves will do, and so will a chain");
        helper.assertFalse(gibbon.isHold(yard.abs(new BlockPos(6, 5, 12))), "not bare stone");
        helper.assertTrue(yard.abs(leaves).equals(gibbon.findFirstHold()), "it jumps for the nearest");
        helper.assertTrue(yard.abs(new BlockPos(15, 5, 12)).equals(gibbon.findNextHold(yard.abs(leaves), null)), "and three blocks to the next is no distance");
        yard.set(new BlockPos(15, 3, 12), Blocks.STONE);
        helper.assertTrue(gibbon.findNextHold(yard.abs(leaves), null) == null, "but there has to be room to hang there");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aFrightenedGibbonGoesOffHandOverHand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        canopy(yard, 5);
        GibbonEntity gibbon = yard.put(AsianForests.GIBBON, new BlockPos(6, 1, 12));
        Vec3 start = gibbon.position();
        boolean[] hung = new boolean[1];
        double[] far = new double[1];
        helper.onEachTick(() -> {
            helper.assertFalse(gibbon.isInWall(), "it swings clear of the trunks: " + yard.doing(gibbon));
            if (gibbon.isHanging()) {
                hung[0] |= yard.height(gibbon) > 2.0;
                far[0] = Math.max(far[0], gibbon.position().subtract(start).horizontalDistance());
            }
        });
        helper.startSequence()
                .thenExecuteAfter(5, () -> gibbon.takeFright(start.add(-2.0, 0.0, 0.0)))
                .thenWaitUntil(() -> helper.assertTrue(gibbon.swings() >= 3 && far[0] > 4.0, "off it goes under the leaves: " + yard.doing(gibbon)))
                .thenWaitUntil(() -> helper.assertTrue(!gibbon.isHanging() && gibbon.onGround(), "and down again in the end: " + yard.doing(gibbon)))
                .thenExecute(() -> {
                    helper.assertTrue(hung[0], "its feet were well clear of the ground");
                    helper.assertTrue(!gibbon.isNoGravity() && gibbon.getHealth() == gibbon.getMaxHealth(), "it lands on its feet: " + gibbon.getHealth() + (gibbon.isNoGravity() ? " and afloat, " : ", ") + gibbon.getLastDamageSource());
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAWN, skyAccess = true, timeoutTicks = 900)
    public static void aFamilySingsAtDawn(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        List<GibbonEntity> family = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            GibbonEntity gibbon = settled(yard.put(AsianForests.GIBBON, new BlockPos(9 + i * 3, 1, 12)));
            gibbon.setCoat("siamang");
            gibbon.setTrusting(true);
            family.add(gibbon);
        }
        Cow cow = (Cow) yard.still(EntityType.COW, new BlockPos(12, 1, 18));
        AnimalCare.setMood(cow, 40.0F);
        boolean[] together = new boolean[1];
        helper.assertFalse(AsianForests.isGibbonGround(yard.level, yard.abs(MIDDLE)), "nobody's ground yet");
        helper.onEachTick(() -> together[0] |= family.stream().allMatch(one -> one.getAction() == Action.SING));
        helper.succeedWhen(() -> {
            helper.assertTrue(together[0], "they should all sing: " + yard.doing(family.getFirst()));
            helper.assertTrue(family.stream().allMatch(one -> one.getAction() != Action.SING && one.holdsGround()), "till they've finished");
            helper.assertTrue(AsianForests.isGibbonGround(yard.level, yard.abs(MIDDLE)), "and now no monkey comes here");
            helper.assertTrue(AnimalCare.state(cow).mood() > 42.0F, "the cow liked it: " + AnimalCare.state(cow).mood());
            family.forEach(one -> one.setTrusting(false));
            helper.assertFalse(AsianForests.isGibbonGround(yard.level, yard.abs(MIDDLE)), "a wild one sings for itself");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1600)
    public static void aGibbonThatTrustsYouBringsFruitToTheTable(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        canopy(yard, 5);
        BlockPos where = new BlockPos(12, 1, 4);
        yard.set(where, Jungles.FRUIT_TABLE.get());
        FruitTableBlockEntity table = (FruitTableBlockEntity) yard.level.getBlockEntity(yard.abs(where));
        GibbonEntity gibbon = settled(yard.put(AsianForests.GIBBON, new BlockPos(12, 1, 12)));
        gibbon.setTrusting(true);
        boolean[] brought = new boolean[1];
        helper.onEachTick(() -> brought[0] |= !gibbon.gift().isEmpty() && !gibbon.getCarried().isEmpty());
        helper.succeedWhen(() -> {
            helper.assertTrue(brought[0], "it should find something up there: " + yard.doing(gibbon));
            helper.assertTrue(gibbon.gift().isEmpty(), "and bring it: " + yard.doing(gibbon));
            boolean dropped = !yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), item -> gibbon.distanceTo(item) < 6.0F).isEmpty();
            helper.assertTrue(table != null && table.count() > 0 || dropped, "to the table, or beside it if it isn't fruit");
            yard.clear();
        });
    }

    // ---- Sun bears

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aSunBearLicksOutAWildNest(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.trunk(12, 15, 3);
        BlockPos nest = new BlockPos(12, 2, 14);
        yard.set(nest, nest(BeehiveBlock.MAX_HONEY_LEVELS));
        BlockPos hive = new BlockPos(6, 1, 12);
        yard.set(hive, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        SunBearEntity bear = settled(yard.put(AsianForests.SUN_BEAR, new BlockPos(12, 1, 8)));
        bear.setNextTree(Long.MAX_VALUE);
        helper.succeedWhen(() -> {
            helper.assertTrue(bear.nests() == 1, "it should have the honey out: " + yard.doing(bear));
            helper.assertTrue(helper.getBlockState(nest).getValue(BeehiveBlock.HONEY_LEVEL) == 0 && yard.lying(Items.HONEYCOMB) == 1, "and a piece of comb falls out");
            helper.assertTrue(helper.getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS, "somebody's hive it leaves alone");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void aTameSunBearLeadsYouToBees(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.trunk(21, 12, 3);
        BlockPos nest = new BlockPos(20, 2, 12);
        yard.set(nest, nest(0));
        FakePlayer owner = yard.person(new BlockPos(9, 1, 12), new ItemStack(Items.HONEY_BOTTLE));
        SunBearEntity bear = settled(yard.put(AsianForests.SUN_BEAR, new BlockPos(10, 1, 12)));
        bear.befriend(owner);
        bear.setNextTree(Long.MAX_VALUE);
        helper.assertTrue(bear.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction() && owner.getMainHandItem().is(Items.GLASS_BOTTLE),
                "it licks the bottle clean and gives it back");
        helper.assertTrue(yard.abs(nest).equals(bear.guidingTo()), "and knows where there's more: " + bear.guidingTo());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bear.guidingTo() == null || bear.distanceTo(owner) > 5.0F, "off it goes: " + yard.doing(bear)))
                .thenExecute(() -> owner.setPos(Vec3.atBottomCenterOf(yard.abs(new BlockPos(15, 1, 12)))))
                .thenWaitUntil(() -> helper.assertTrue(bear.guidingTo() == null, "till it has shown you: " + yard.doing(bear)))
                .thenExecute(() -> {
                    helper.assertTrue(bear.distanceToSqr(Vec3.atCenterOf(yard.abs(nest))) < 6.0 * 6.0, "right by the nest: " + yard.doing(bear));
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "asian_forests_hollow", skyAccess = true, timeoutTicks = 1600)
    public static void aSunBearClawsAHollowInATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        Settings settings = new Settings().hold(Config.SUN_BEAR_HOLLOW_CHANCE, 1.0);
        yard.tree(12, 15, 6);
        SunBearEntity bear = settled(yard.put(AsianForests.SUN_BEAR, new BlockPos(12, 1, 11)));
        bear.setNextTree(0L);
        helper.succeedWhen(() -> {
            helper.assertTrue(bear.hollows() == 1, "up it goes, and claws: " + yard.doing(bear));
            int found = 0;
            for (int y = 2; y <= 6; y++) {
                found += helper.getBlockState(new BlockPos(12, y, 15)).is(ShowyBirds.NEST_HOLLOW.get()) ? 1 : 0;
            }
            helper.assertTrue(found == 1, "there's a hole in the trunk for a pair of hornbills");
            settings.back();
            yard.clear();
        });
    }

    // ---- Gharials

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void gharialsDriveFishIntoTraps(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, Blocks.SAND, false);
        BlockPos trap = yard.abs(new BlockPos(12, 1, 10));
        helper.assertTrue(GharialEntity.trapPace(yard.level, trap) == 1.0, "nobody there to help");
        for (int i = 0; i < 4; i++) {
            GharialEntity gharial = yard.still(AsianForests.GHARIAL, new BlockPos(10 + i, 1, 13));
            gharial.baseTick(); // it notices it's in the water
            double want = 1.0 - GharialEntity.TRAP_HELP * Math.min(GharialEntity.TRAP_MOST, i + 1);
            helper.assertTrue(Math.abs(GharialEntity.trapPace(yard.level, trap) - want) < 1.0E-6, i + 1 + " of them: " + GharialEntity.trapPace(yard.level, trap));
        }
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1000)
    public static void aGharialSnapsUpAFish(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, Blocks.SAND, false);
        GharialEntity gharial = yard.put(AsianForests.GHARIAL, new BlockPos(10, 1, 12));
        gharial.setNextMeal(0L);
        gharial.setBasking(0); // it has just been out in the sun, and won't go again for a while
        Mob fish = yard.still(EntityType.SALMON, new BlockPos(14, 1, 12));
        Mob cow = yard.still(EntityType.COW, new BlockPos(12, 2, 8));
        helper.succeedWhen(() -> {
            helper.assertTrue(gharial.fish() == 1 && !fish.isAlive(), "a fish is what it's after: " + yard.doing(gharial));
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth() && gharial.getTarget() == null, "and nothing bigger");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1600)
    public static void aGharialBuriesHerEggsInTheSand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, Blocks.SAND, false);
        GharialEntity mother = yard.put(AsianForests.GHARIAL, new BlockPos(12, 1, 12));
        mother.setMale(false);
        mother.setTrusting(true);
        mother.setWithEggs(true);
        mother.setNextMeal(Long.MAX_VALUE);
        helper.succeedWhen(() -> {
            BlockPos found = null;
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(24, 2, 24))) {
                found = helper.getBlockState(pos).is(AsianForests.GHARIAL_NEST.get()) ? pos.immutable() : found;
            }
            helper.assertTrue(found != null, "she should dig a nest: " + yard.doing(mother));
            helper.assertTrue(!mother.isWithEggs() && helper.getBlockState(found).getValue(GharialNestBlock.TRUSTING), "and leave the eggs in it");
            helper.getLevel().removeBlock(yard.abs(found), false);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 400)
    public static void hatchlingsRideOnTheirFathersBack(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos nest = new BlockPos(12, 1, 12);
        yard.set(nest.below(), Blocks.SAND);
        yard.set(nest, AsianForests.GHARIAL_NEST.get().defaultBlockState().setValue(GharialNestBlock.TRUSTING, true));
        GharialEntity father = yard.still(AsianForests.GHARIAL, new BlockPos(12, 1, 13));
        father.setMale(true);
        GharialEntity mother = yard.still(AsianForests.GHARIAL, new BlockPos(12, 1, 10));
        mother.setMale(false);
        helper.assertTrue(father.hasGhara() && !mother.hasGhara(), "only he has the pot on his nose");
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    BlockPos at = yard.abs(nest);
                    for (int stage = 0; stage < 2; stage++) {
                        helper.assertTrue(GharialNestBlock.warm(yard.level.getBlockState(at), yard.level, at).isEmpty(), "not yet, at " + stage);
                    }
                    List<GharialEntity> young = GharialNestBlock.warm(yard.level.getBlockState(at), yard.level, at);
                    young.forEach(yard::mind);
                    helper.assertTrue(young.size() >= GharialNestBlock.FEWEST && young.size() <= GharialNestBlock.MOST, "out they come: " + young.size());
                    helper.assertTrue(young.stream().allMatch(one -> one.isBaby() && one.isTrusting()) && helper.getBlockState(nest).isAir(), "small, and not afraid of you");
                })
                .thenWaitUntil(() -> helper.assertTrue(father.getPassengers().size() >= 3, "and up on their father's back: " + father.getPassengers().size()))
                .thenExecute(() -> {
                    helper.assertTrue(mother.getPassengers().isEmpty(), "not their mother's");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- Snow monkeys

    @GameTest(template = YARD, batch = "asian_forests_bath", skyAccess = true, timeoutTicks = 1200)
    public static void aSnowMonkeySharesItsBath(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.APE_TRUST_CHANCE, 1.0);
        pool(yard, Blocks.DIRT, true);
        SnowMonkeyEntity monkey = yard.put(AsianForests.SNOW_MONKEY, new BlockPos(12, 2, 5));
        monkey.setSnowy(true);
        bather(yard, new BlockPos(12, 1, 12));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(monkey.isSoaking() && monkey.isInWater(), "it should get in: " + yard.doing(monkey)))
                .thenExecute(() -> helper.assertFalse(monkey.isSnowy(), "that's the snow off its fur"))
                .thenWaitUntil(() -> helper.assertTrue(monkey.isTrusting(), "whoever sits quietly beside it is a friend: " + monkey.bathers().size()))
                .thenWaitUntil(() -> helper.assertTrue(monkey.soaks() == 1 && !monkey.isSoaking(), "and in the end it gets out: " + monkey.soaks() + " baths, " + yard.doing(monkey)))
                .thenExecute(() -> {
                    helper.assertTrue(monkey.isAlive() && monkey.getHealth() == monkey.getMaxHealth() && monkey.hasSoakedWithin(100L), "none the worse for it");
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aSnowMonkeyThrowsOneBack(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SnowMonkeyEntity monkey = settled(yard.put(AsianForests.SNOW_MONKEY, MIDDLE));
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, -1, -2), MIDDLE.offset(2, -1, 2))) {
            yard.set(pos.immutable(), Blocks.SNOW_BLOCK);
        }
        Mob golem = yard.still(EntityType.SNOW_GOLEM, new BlockPos(12, 1, 6));
        Snowball ball = new Snowball(yard.level, golem);
        helper.assertFalse(monkey.hurt(yard.level.damageSources().thrown(ball, golem), 1.0F), "a snowball doesn't hurt");
        helper.assertTrue(monkey.rival() == golem && !monkey.isAlarmed(), "it's a game");
        helper.succeedWhen(() -> {
            helper.assertTrue(monkey.throwsMade() >= 1, "and here's one back: " + yard.doing(monkey));
            yard.clear();
        });
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void washedRootsAreBetter(GameTestHelper helper) {
        RandomSource random = RandomSource.create(5L);
        ItemStack potatoes = new ItemStack(Items.POTATO, 6);
        helper.assertTrue(SnowMonkeyEntity.canWash(potatoes) && !SnowMonkeyEntity.canWash(new ItemStack(Items.BREAD)), "potatoes, not bread");
        List<ItemStack> clean = SnowMonkeyEntity.wash(potatoes, 1.0, random);
        helper.assertTrue(clean.size() == 1 && clean.getFirst().getCount() == 6 && CropQuality.get(clean.getFirst()) == Quality.SILVER, "plain ones come up silver");
        clean = SnowMonkeyEntity.wash(clean.getFirst(), 1.0, random);
        helper.assertTrue(CropQuality.get(clean.getFirst()) == Quality.GOLD && !SnowMonkeyEntity.canWash(clean.getFirst()), "silver ones gold, and that's the best there is");
        clean = SnowMonkeyEntity.wash(potatoes, 0.0, random);
        helper.assertTrue(clean.size() == 1 && clean.getFirst().getCount() == 6 && CropQuality.get(clean.getFirst()) == null, "or they're only clean");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "asian_forests_washing", skyAccess = true, timeoutTicks = 900)
    public static void aSnowMonkeyWashesYourPotatoes(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.SNOW_MONKEY_WASH_CHANCE, 1.0);
        pool(yard, Blocks.DIRT, false);
        ItemStack potatoes = new ItemStack(Items.POTATO, 10);
        FakePlayer friend = yard.person(new BlockPos(12, 2, 4), potatoes);
        SnowMonkeyEntity monkey = settled(yard.put(AsianForests.SNOW_MONKEY, new BlockPos(12, 2, 5)));
        monkey.setTrusting(true);
        helper.assertTrue(monkey.mobInteract(friend, InteractionHand.MAIN_HAND).consumesAction() && potatoes.getCount() == 2, "it takes eight");
        boolean[] washed = new boolean[1];
        helper.onEachTick(() -> washed[0] |= monkey.getAction() == Action.WASH);
        helper.succeedWhen(() -> {
            helper.assertTrue(washed[0] && monkey.laundry().isEmpty(), "to the water and back: " + yard.doing(monkey));
            List<ItemEntity> back = yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), item -> item.getItem().is(Items.POTATO));
            helper.assertTrue(back.stream().mapToInt(item -> item.getItem().getCount()).sum() == SnowMonkeyEntity.WASH_MOST, "all eight of them");
            helper.assertTrue(back.stream().allMatch(item -> CropQuality.get(item.getItem()) == Quality.SILVER && item.distanceTo(friend) < 5.0F), "clean, and put down by you");
            settings.back();
            yard.clear();
        });
    }

    // ---- Hot springs

    @GameTest(template = YARD, batch = "asian_forests_soak", skyAccess = true, timeoutTicks = 1200)
    public static void aSoakWarmsAndMendsAndCooksEggs(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.HOT_SPRING_HEAL_TIME, 40);
        pool(yard, Blocks.DIRT, true);
        Player player = bather(yard, new BlockPos(12, 1, 12));
        player.setHealth(10.0F);
        Vec3 at = Vec3.atCenterOf(yard.abs(new BlockPos(14, 1, 14)));
        ItemEntity eggs = new ItemEntity(yard.level, at.x, at.y, at.z, new ItemStack(Items.EGG, 4), 0.0, 0.0, 0.0);
        yard.level.addFreshEntity(eggs);
        helper.succeedWhen(() -> {
            helper.assertTrue(player.hasEffect(Knitting.WARMTH) && player.getHealth() >= 12.0F, "it does you good: " + player.getHealth());
            helper.assertTrue(eggs.getItem().is(HotSprings.ONSEN_EGG.get()) && eggs.getItem().getCount() == 4, "and the eggs are done");
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "asian_forests_ice", skyAccess = true)
    public static void hotWaterDoesntFreeze(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, Blocks.DIRT, true);
        yard.set(new BlockPos(22, 1, 22), Blocks.WATER);
        Runnable back = ColdAndSaltYard.biome(helper, Biomes.SNOWY_TAIGA, 6);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    var cold = yard.level.getBiome(yard.abs(MIDDLE)).value();
                    helper.assertTrue(cold.shouldFreeze(yard.level, yard.abs(new BlockPos(22, 1, 22)), false), "a puddle over there does");
                    helper.assertFalse(cold.shouldFreeze(yard.level, yard.abs(new BlockPos(9, 1, 12)), false), "the hot water doesn't");
                    helper.assertTrue(cold.shouldSnow(yard.level, yard.abs(new BlockPos(3, 2, 3))) && !cold.shouldSnow(yard.level, yard.abs(new BlockPos(8, 2, 12))),
                            "and no snow lies beside it");
                    helper.assertTrue(HotSprings.isHot(yard.level, yard.abs(new BlockPos(9, 1, 9))) && !HotSprings.isHot(yard.level, yard.abs(new BlockPos(22, 1, 22))),
                            "four blocks is as far as it goes");
                    back.run();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aHotSpringOfItsOwnAccord(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(24, 4, 24))) {
            yard.set(pos.immutable(), Blocks.DIRT);
        }
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 5, 0), new BlockPos(24, 6, 24))) {
            yard.mind(pos.immutable()); // it puts a stone or two on the rim
        }
        helper.assertTrue(HotSpringFeature.place(yard.level, RandomSource.create(77L), yard.abs(new BlockPos(12, 5, 12))), "there's room for one");
        int water = 0;
        int vents = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(24, 6, 24))) {
            BlockState state = helper.getBlockState(pos);
            vents += state.is(HotSprings.VENT.get()) ? 1 : 0;
            if (state.is(Blocks.WATER)) {
                water++;
                helper.assertTrue(HotSprings.isHot(yard.level, yard.abs(pos)) || pos.distManhattan(new BlockPos(12, pos.getY(), 12)) > 4, "hot, at " + pos);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    helper.assertFalse(helper.getBlockState(pos.relative(side)).isAir(), "nowhere for it to run out, at " + pos);
                }
                helper.assertFalse(helper.getBlockState(pos.below()).isAir(), "nor through the bottom");
            }
        }
        helper.assertTrue(water >= 20 && vents >= 1, water + " water and " + vents + " vents");
        yard.set(new BlockPos(12, 5, 12), Blocks.OAK_LOG);
        helper.assertFalse(HotSpringFeature.place(yard.level, RandomSource.create(77L), yard.abs(new BlockPos(12, 5, 12))), "and never where there's something already");
        yard.done();
    }

    // ---- Keeping it all

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theyKeepWhatTheyHave(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (PrimateEntity one : List.of(yard.still(AsianForests.GIBBON, new BlockPos(4, 1, 4)), yard.still(AsianForests.SNOW_MONKEY, new BlockPos(8, 1, 4)))) {
            for (String coat : one.coats()) {
                one.setCoat(coat);
                helper.assertTrue(one.getCoat().equals(coat), "a coat called " + coat);
            }
        }
        SnowMonkeyEntity monkey = yard.still(AsianForests.SNOW_MONKEY, new BlockPos(12, 1, 4));
        monkey.setTrusting(true);
        monkey.setSnowy(true);
        FakePlayer friend = yard.person(new BlockPos(12, 1, 5), new ItemStack(Items.CARROT, 3));
        monkey.mobInteract(friend, InteractionHand.MAIN_HAND);
        SnowMonkeyEntity same = AsianForests.SNOW_MONKEY.get().create(yard.level);
        helper.assertTrue(same != null, "another");
        same.load(monkey.saveWithoutId(new CompoundTag()));
        helper.assertTrue(same.isTrusting() && same.isSnowy() && same.laundry().is(Items.CARROT) && same.laundry().getCount() == 3, "its trust, its snow and your carrots");

        GharialEntity gharial = yard.still(AsianForests.GHARIAL, new BlockPos(16, 1, 4));
        gharial.setCoat("slate");
        gharial.setWithEggs(true);
        GharialEntity her = AsianForests.GHARIAL.get().create(yard.level);
        helper.assertTrue(her != null, "another");
        her.load(gharial.saveWithoutId(new CompoundTag()));
        helper.assertTrue(her.getCoat().equals("slate") && her.isWithEggs(), "her coat and her eggs");

        SunBearEntity bear = yard.still(AsianForests.SUN_BEAR, new BlockPos(20, 1, 4));
        bear.setCoat("horseshoe");
        bear.befriend(new FakePlayer(yard.level, new GameProfile(UUID.randomUUID(), "bear-friend")));
        SunBearEntity him = AsianForests.SUN_BEAR.get().create(yard.level);
        helper.assertTrue(him != null, "another");
        him.load(bear.saveWithoutId(new CompoundTag()));
        helper.assertTrue(him.coat().equals("horseshoe") && him.isTame() && him.isPersistenceRequired(), "the mark on its chest, and whose it is");
        yard.done();
    }
}
