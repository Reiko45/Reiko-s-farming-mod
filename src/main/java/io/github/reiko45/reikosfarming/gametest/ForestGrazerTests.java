package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.TigerEntity;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.forest.BongoEntity;
import io.github.reiko45.reikosfarming.forest.DuikerEntity;
import io.github.reiko45.reikosfarming.forest.ForestGrazer;
import io.github.reiko45.reikosfarming.forest.ForestGrazers;
import io.github.reiko45.reikosfarming.forest.OkapiEntity;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the forest's grazers: an okapi's ears, its tongue, its calf and what it makes of charcoal; bongos in the mud, and the red
 * that comes off them; duikers that dive into the ferns, and the mushrooms that come up after them.
 *
 * <p>They run in a {@link JungleHunterYard}, in batches of their own for the time of day.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForestGrazerTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "forest_grazers";
    /** One where charcoal doesn't take so long. */
    private static final String EARTH = "forest_grazers_earth";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;
    private static int earthTimeBefore;

    private ForestGrazerTests() {
    }

    /** In the heat of the day: time for a bongo's mud bath, and for nobody's bed. */
    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, 4500L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = EARTH)
    public static void quickly(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, 4500L);
        earthTimeBefore = Config.OKAPI_EARTH_TIME.get();
        Config.OKAPI_EARTH_TIME.set(40);
    }

    @AfterBatch(batch = EARTH)
    public static void afterTheEarth(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
        Config.OKAPI_EARTH_TIME.set(earthTimeBefore);
    }

    // ---- okapi

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void anOkapiHearsWhatItCantSee(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(8, 1, 14), new BlockPos(16, 3, 14))) {
            yard.set(pos.immutable(), Blocks.STONE);
        }
        OkapiEntity okapi = yard.still(ForestGrazers.OKAPI, new BlockPos(12, 1, 10));
        HerdAnimal bongo = yard.still(ForestGrazers.BONGO, new BlockPos(10, 1, 10));
        TigerEntity tiger = yard.still(BigCats.TIGER, new BlockPos(12, 1, 20));
        helper.assertTrue(bongo.seesHunter() == null, "there's a wall in the way");
        helper.assertTrue(okapi.seesHunter() == tiger, "but an okapi has heard it");
        OkapiEntity further = yard.still(ForestGrazers.OKAPI, new BlockPos(12, 1, 3));
        helper.assertTrue(further.seesHunter() == null, "not from the far end of the wood");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whenAnOkapiRunsTheyAllRun(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        OkapiEntity okapi = yard.still(ForestGrazers.OKAPI, MIDDLE);
        HerdAnimal zebra = yard.still(Savanna.ZEBRA, new BlockPos(6, 1, 12));
        HerdAnimal bongo = yard.still(ForestGrazers.BONGO, new BlockPos(18, 1, 12));
        int ran = okapi.alarmHerd(Vec3.atBottomCenterOf(yard.abs(new BlockPos(12, 1, 20))));
        helper.assertTrue(okapi.isFleeing() && zebra.isFleeing() && bongo.isFleeing() && ran >= 2, "everybody takes its word for it");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void anOkapiCalfDropsFlat(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        OkapiEntity calf = yard.put(ForestGrazers.OKAPI, MIDDLE);
        calf.setAge(-24000);
        TigerEntity tiger = yard.still(BigCats.TIGER, new BlockPos(12, 1, 20));
        int[] lay = new int[1];
        helper.onEachTick(() -> lay[0] += calf.isHidden() ? 1 : 0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(calf.onGround(), "it's standing there"))
                .thenExecute(() -> {
                    tiger.setTarget(calf);
                    calf.startle(tiger.position(), 100);
                    helper.assertTrue(calf.isHidden() && calf.isLying() && !calf.isFleeing() && !calf.canBeSeenAsEnemy(), "it drops where it is");
                    helper.assertTrue(tiger.getTarget() == null, "and the tiger can't think where it went");
                })
                .thenWaitUntil(() -> helper.assertTrue(!calf.isHidden() && !calf.isLying(), "it should get up again"))
                .thenExecute(() -> {
                    helper.assertTrue(lay[0] >= ForestGrazer.HIDE_TIME - 5, "after a good while, not " + lay[0]);
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 3600)
    public static void anOkapiPullsLeavesOffATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.trunk(12, 12, 4);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(11, 3, 11), new BlockPos(13, 4, 13))) {
            if (pos.getX() != 12 || pos.getZ() != 12) {
                yard.leaves(pos.immutable());
            }
        }
        OkapiEntity okapi = yard.put(ForestGrazers.OKAPI, new BlockPos(16, 1, 12));
        BlockPos leaf = yard.abs(new BlockPos(11, 3, 11));
        for (int i = 0; i < 6; i++) {
            okapi.browse(yard.level, leaf, 1.0); // jungle leaves don't give much away
        }
        long shaken = yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0, 6.0, 1.0)).size();
        helper.assertTrue(shaken >= 1, "it shakes something down");
        helper.assertTrue(yard.level.getBlockState(leaf).is(BlockTags.LEAVES), "the leaves grow back");
        boolean[] reached = new boolean[1];
        helper.onEachTick(() -> reached[0] |= okapi.isBrowsing());
        helper.succeedWhen(() -> {
            helper.assertTrue(okapi.browsed() >= 7 && reached[0], "it should go for some by itself, " + yard.doing(okapi));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = EARTH, skyAccess = true, timeoutTicks = 300)
    public static void anOkapiTurnsCharcoalIntoDarkEarth(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        OkapiEntity okapi = yard.still(ForestGrazers.OKAPI, MIDDLE);
        Player player = yard.hand(new ItemStack(Items.CHARCOAL, 3));
        okapi.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!okapi.isFull() && player.getMainHandItem().getCount() == 3, "it doesn't take charcoal from strangers");
        okapi.setTrusting(true);
        okapi.mobInteract(player, InteractionHand.MAIN_HAND);
        okapi.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(okapi.isFull() && player.getMainHandItem().getCount() == 2, "from a friend it does: one piece");
        OkapiEntity saved = ForestGrazers.OKAPI.get().create(yard.level);
        saved.load(okapi.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.isFull() && saved.isTrusting() && saved.getCoat().equals(okapi.getCoat()), "it's the same okapi after it's been saved");
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.lying(ForestGrazers.DARK_EARTH.get()) == OkapiEntity.EARTH && !okapi.isFull(), "a while later there's Dark Earth");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void darkEarthFeedsAField(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
            yard.set(pos.immutable(), Blocks.FARMLAND);
        }
        ItemStack earth = new ItemStack(ForestGrazers.DARK_EARTH.get(), 2);
        Player player = yard.hand(earth);
        BlockPos field = yard.abs(MIDDLE);
        earth.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(field).add(0.0, 0.5, 0.0), Direction.UP, field, false)));
        helper.assertTrue(SoilFertilizers.get(yard.level, field) == FertilizerType.QUALITY
                && SoilFertilizers.get(yard.level, field.offset(1, 0, 1)) == FertilizerType.QUALITY, "it's as good as Quality Fertilizer");
        helper.assertTrue(earth.getCount() == 1, "and one's enough");
        yard.done();
    }

    // ---- bongos

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1500)
    public static void aBongoWallowsInTheHeatOfTheDay(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, -1, -1), MIDDLE.offset(1, -1, 1))) {
            helper.setBlock(pos.immutable(), Blocks.MUD);
        }
        BongoEntity bongo = yard.put(ForestGrazers.BONGO, new BlockPos(17, 1, 12));
        boolean[] rolled = new boolean[1];
        helper.onEachTick(() -> rolled[0] |= bongo.isWallowing());
        helper.succeedWhen(() -> {
            helper.assertTrue(bongo.isMuddy() && rolled[0], "it should have a roll in the mud, " + yard.doing(bongo));
            helper.assertTrue(!bongo.wantsMud(), "and that's enough for one day");
            for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, -1, -1), MIDDLE.offset(1, -1, 1))) {
                helper.setBlock(pos.immutable(), Blocks.DIRT);
            }
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWetBongosColourComesOff(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BongoEntity bongo = yard.still(ForestGrazers.BONGO, MIDDLE);
        bongo.setTrusting(true);
        bongo.getMuddy();
        Player player = yard.hand(new ItemStack(Items.WHITE_WOOL, 6));
        bongo.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.WHITE_WOOL) && player.getMainHandItem().getCount() == 6, "a dry one's no use");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        bongo.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET) && bongo.isWet() && !bongo.isMuddy(), "it's had a shower");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHITE_WOOL, 6));
        for (int i = 0; i < 6; i++) {
            bongo.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        int red = player.getInventory().countItem(Items.RED_WOOL);
        helper.assertTrue(red == ForestGrazers.bongoDyeUses() && bongo.dyeLeft() == 0, "its colour comes off on the wool, but only so often: " + red);
        helper.assertTrue(player.getInventory().countItem(Items.WHITE_WOOL) == 6 - red, "the rest stays white");
        helper.assertTrue(BongoEntity.reddened(new ItemStack(Items.WHITE_CARPET)).is(Items.RED_CARPET)
                && BongoEntity.reddened(new ItemStack(Items.BLUE_WOOL)).isEmpty(), "carpet will do as well, but blue's blue");

        BongoEntity saved = ForestGrazers.BONGO.get().create(yard.level);
        saved.load(bongo.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.dyeLeft() == 0 && saved.isWet(), "it doesn't get its colour back by being saved");
        yard.done();
    }

    // ---- duikers

    /** A thicket of ferns three blocks across, round {@code middle}. */
    private static void ferns(JungleHunterYard yard, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            yard.set(pos.immutable(), Blocks.FERN);
        }
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 400)
    public static void aDuikerDivesIntoTheFerns(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ferns(yard, new BlockPos(6, 1, 12));
        DuikerEntity duiker = yard.put(ForestGrazers.DUIKER, new BlockPos(13, 1, 12));
        TigerEntity tiger = yard.still(BigCats.TIGER, new BlockPos(21, 1, 12));
        boolean[] headFirst = new boolean[1];
        helper.onEachTick(() -> headFirst[0] |= duiker.isDiving());
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    tiger.setTarget(duiker);
                    duiker.bolt(tiger.position());
                })
                .thenWaitUntil(() -> helper.assertTrue(duiker.isHidden() && duiker.dives() == 1 && headFirst[0], "in it goes, head first, " + yard.doing(duiker)))
                .thenExecute(() -> {
                    helper.assertTrue(yard.level.getBlockState(duiker.blockPosition()).is(ForestGrazers.DUIKER_COVER), "among the ferns");
                    helper.assertTrue(tiger.getTarget() == null, "and the tiger has lost it");
                    tiger.moveTo(duiker.position().add(1.5, 0.0, 0.0));
                })
                .thenWaitUntil(() -> helper.assertTrue(!duiker.isHidden() && duiker.isFleeing(), "it's off again if it's all but trodden on"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void nobodyHuntsWhatTheyCantFind(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        List<DuikerEntity> duikers = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            duikers.add(yard.still(ForestGrazers.DUIKER, new BlockPos(10 + i, 1, 12)));
        }
        TigerEntity tiger = yard.still(BigCats.TIGER, new BlockPos(12, 1, 18));
        tiger.setOnGround(true);
        helper.assertTrue(tiger.findPrey() instanceof DuikerEntity found && duikers.contains(found), "there they are");
        duikers.forEach(ForestGrazer::hide);
        helper.assertTrue(tiger.findPrey() == null, "and now they aren't");
        duikers.forEach(ForestGrazer::comeOut);
        helper.assertTrue(tiger.findPrey() instanceof DuikerEntity, "till they come out");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void mushroomsComeUpAfterADuiker(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-5, -1, -5), MIDDLE.offset(5, -1, 5))) {
            helper.setBlock(pos.immutable(), Blocks.PODZOL);
        }
        yard.set(MIDDLE, Blocks.BROWN_MUSHROOM);
        DuikerEntity duiker = yard.put(ForestGrazers.DUIKER, new BlockPos(17, 1, 13));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(duiker.nibbled() == 1, "it should find the mushroom, " + yard.doing(duiker)))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.BROWN_MUSHROOM, MIDDLE); // it doesn't mind
                    int before = duiker.sown();
                    BlockPos grown = duiker.nibble(yard.level, yard.abs(MIDDLE), 1.0);
                    helper.assertTrue(grown != null && yard.level.getBlockState(grown).is(Blocks.BROWN_MUSHROOM) && duiker.sown() == before + 1,
                            "another of the same comes up: " + grown);
                    for (int i = 0; i < 20; i++) {
                        duiker.nibble(yard.level, yard.abs(MIDDLE), 1.0);
                    }
                    helper.assertTrue(duiker.sown() <= DuikerEntity.MUSHROOMS_FULL && duiker.sown() >= DuikerEntity.MUSHROOMS_FULL - 1, "till there are enough: " + duiker.sown());
                    for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-5, 0, -5), MIDDLE.offset(5, 1, 5))) {
                        if (helper.getBlockState(pos).is(Blocks.BROWN_MUSHROOM)) {
                            helper.setBlock(pos.immutable(), Blocks.AIR);
                        }
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-5, -1, -5), MIDDLE.offset(5, -1, 5))) {
                        helper.setBlock(pos.immutable(), Blocks.DIRT);
                    }
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- where they live, and how they're won over

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void theForestsGrazersAreWonOverByHand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        List<ForestGrazer> all = List.of(yard.still(ForestGrazers.OKAPI, new BlockPos(6, 1, 12)), yard.still(ForestGrazers.BONGO, MIDDLE),
                yard.still(ForestGrazers.DUIKER, new BlockPos(18, 1, 12)));
        List<ItemStack> likes = List.of(new ItemStack(Items.OAK_LEAVES, 64), new ItemStack(Items.CARROT, 64), new ItemStack(Items.RED_MUSHROOM, 64));
        for (int i = 0; i < all.size(); i++) {
            ForestGrazer animal = all.get(i);
            Player player = yard.hand(likes.get(i));
            helper.assertTrue(!animal.isTrusting() && animal.scares(yard.hand(ItemStack.EMPTY)) && !animal.scares(player), animal + " is shy, but not of food");
            for (int meal = 0; meal < 64 && !animal.isTrusting(); meal++) {
                animal.mobInteract(player, InteractionHand.MAIN_HAND);
            }
            helper.assertTrue(animal.isTrusting() && !animal.scares(yard.hand(ItemStack.EMPTY)), animal + " comes round in the end");
            helper.assertTrue(animal.getType().is(RangeGame.SALT_LICK_VISITORS), animal + " likes a Salt Lick");
        }
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whereTheForestsGrazersLive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(ForestGrazers.OKAPI.get(), ForestGrazers.BONGO.get(), ForestGrazers.DUIKER.get())) {
            helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.SPARSE_JUNGLE), type), type + " should live at the jungle's edge");
            helper.assertFalse(RatiteTests.spawns(biome(level, Biomes.PLAINS), type), type + " shouldn't live on the plains");
        }
        helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.JUNGLE), ForestGrazers.OKAPI.get()), "okapi live deep in it too");
        helper.succeed();
    }

    private static Biome biome(ServerLevel level, ResourceKey<Biome> key) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key);
    }
}
