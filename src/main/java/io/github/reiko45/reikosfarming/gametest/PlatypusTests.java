package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.platypus.PlatypusBurrowBlock;
import io.github.reiko45.reikosfarming.platypus.PlatypusBurrowBlockEntity;
import io.github.reiko45.reikosfarming.platypus.PlatypusEntity;
import io.github.reiko45.reikosfarming.platypus.Platypuses;
import io.github.reiko45.reikosfarming.shore.Shores;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for platypuses: digging into the bank, nosing about the bottom and what they turn up, eggs laid in the burrow and hatching
 * there, a male's spurs, the glow of their fur, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a pool in the middle, in the evening, when platypuses are about. Each looks for a burrow
 * up to 24 blocks away, so those at their business have a batch each.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlatypusTests {
    private static final String BATCH = "platypuses";
    private static final String DIGGING = "platypuses_digging";
    private static final String FORAGING = "platypuses_foraging";
    private static final String EGGS = "platypuses_eggs";
    private static final long EVENING = 13000L;
    private static final int POOL_FROM = 9;
    private static final int POOL_TO = 15;
    private static long timeBefore;
    private static int configBefore;

    private PlatypusTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void before(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, EVENING);
    }

    @AfterBatch(batch = BATCH)
    public static void after(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = DIGGING)
    public static void beforeDigging(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, EVENING);
    }

    @AfterBatch(batch = DIGGING)
    public static void afterDigging(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = FORAGING)
    public static void beforeForaging(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, EVENING);
        configBefore = Config.PLATYPUS_FORAGE_TIME.get();
        Config.PLATYPUS_FORAGE_TIME.set(100);
    }

    @AfterBatch(batch = FORAGING)
    public static void afterForaging(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.PLATYPUS_FORAGE_TIME.set(configBefore);
    }

    @BeforeBatch(batch = EGGS)
    public static void beforeEggs(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, EVENING);
        configBefore = Config.PLATYPUS_EGG_TIME.get();
        Config.PLATYPUS_EGG_TIME.set(200);
    }

    @AfterBatch(batch = EGGS)
    public static void afterEggs(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.PLATYPUS_EGG_TIME.set(configBefore);
    }

    // ---- at home

    @GameTest(template = ShoreYard.YARD, batch = DIGGING, timeoutTicks = 2400, skyAccess = true)
    public static void aPlatypusDigsIntoTheBankFacingTheWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.pool(helper, Blocks.GRASS_BLOCK, POOL_FROM, POOL_TO, 2);
        PlatypusEntity platypus = platypus(helper, new BlockPos(6, 2, 12), true);
        helper.succeedWhen(() -> {
            BlockPos pos = platypus.getDenPos();
            helper.assertTrue(pos != null && level.getBlockState(pos).is(Platypuses.BURROW), "it digs a burrow: " + AnimalWatch.whatItIsDoing(helper, platypus));
            Direction mouth = level.getBlockState(pos).getValue(PlatypusBurrowBlock.FACING);
            boolean water = false;
            for (int away = 1; away <= Platypuses.BANK_WIDTH; away++) {
                water |= Shores.isWater(level, pos.relative(mouth, away).below());
            }
            helper.assertTrue(water, "that opens onto the water");
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            platypus.discard();
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = EGGS, timeoutTicks = 2400)
    public static void aPlatypusLaysItsEggsInTheBurrowAndTheyHatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.pool(helper, Blocks.GRASS_BLOCK, POOL_FROM, POOL_TO, 2);
        BlockPos home = new BlockPos(POOL_FROM - 2, 2, 12);
        PlatypusBurrowBlockEntity burrow = burrow(helper, home);
        PlatypusEntity mother = platypus(helper, new BlockPos(6, 2, 9), false);
        PlatypusEntity father = platypus(helper, new BlockPos(6, 2, 15), true);
        helper.assertTrue(burrow.settle(mother) && burrow.settle(father), "they live here");
        father.spawnChildFromBreeding(level, mother);
        helper.assertTrue(mother.eggsToLay() > 0 && father.eggsToLay() == 0, "she has eggs to lay, no young: " + mother.eggsToLay());
        int eggs = mother.eggsToLay();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(burrow.eggs() == eggs, "she lays them in the burrow: " + AnimalWatch.whatItIsDoing(helper, mother)))
                .thenWaitUntil(() -> helper.assertTrue(burrow.eggs() == 0 && burrow.residentCount() == 2 + eggs, "and they hatch: " + burrow.residentCount()))
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(PlatypusEntity.class, helper.getBounds().inflate(4.0),
                        PlatypusEntity::isBaby).size() == eggs, "and out come the young"))
                .thenExecute(() -> {
                    helper.setBlock(home, Blocks.AIR);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- foraging

    @GameTest(template = ShoreYard.YARD, batch = FORAGING, timeoutTicks = 2400)
    public static void aPlatypusTurnsThingsUpOnTheBottom(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.CLAY, POOL_FROM, POOL_TO, 2);
        PlatypusEntity platypus = platypus(helper, new BlockPos(12, 1, 12), false);
        burrow(helper, new BlockPos(POOL_FROM - 2, 2, 12)).settle(platypus);
        helper.succeedWhen(() -> {
            helper.assertTrue(platypus.foraged() >= 2, "it noses about in the mud: " + platypus.foraged() + ", " + AnimalWatch.whatItIsDoing(helper, platypus));
            helper.setBlock(new BlockPos(POOL_FROM - 2, 2, 12), Blocks.AIR);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void whatItFindsIsWormsCrayfishAndNowAndThenSomethingShiny(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.CLAY, POOL_FROM, POOL_TO, 2);
        PlatypusEntity platypus = platypus(helper, new BlockPos(12, 1, 12), false);
        platypus.setNoAi(true);
        Set<Item> found = new HashSet<>();
        int eaten = 0;
        for (int i = 0; i < 400; i++) {
            List<ItemStack> finds = platypus.findOnBottom(helper.getLevel());
            helper.assertTrue(!finds.isEmpty(), "there's always something");
            finds.forEach(stack -> found.add(stack.getItem()));
            eaten += finds.stream().anyMatch(platypus::isFood) ? 1 : 0;
        }
        helper.assertTrue(found.contains(Items.CLAY_BALL) && found.contains(Items.IRON_NUGGET) && found.contains(Items.FLINT), "it turns up " + found);
        helper.assertTrue(eaten > 120 && eaten < 300, "half of it's good to eat: " + eaten + " in 400");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- what else is odd about it

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void aMaleSpursWhoeverLaysHandsOnHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PlatypusEntity male = platypus(helper, new BlockPos(12, 2, 12), true);
        PlatypusEntity female = platypus(helper, new BlockPos(14, 2, 12), false);
        male.setNoAi(true);
        female.setNoAi(true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(female.position().add(0.0, 0.0, 1.0));
        female.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(player.getActiveEffects().isEmpty(), "a female has no spurs");
        boolean venom = Config.PLATYPUS_VENOM.get();
        try {
            Config.PLATYPUS_VENOM.set(false);
            player.setPos(male.position().add(0.0, 0.0, 1.0));
            male.hurt(level.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(player.getActiveEffects().isEmpty(), "nor a male, with platypusVenom off");
            Config.PLATYPUS_VENOM.set(true);
            male.invulnerableTime = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            male.hurt(level.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(player.getActiveEffects().isEmpty(), "with a stick, you're out of its reach");
            male.invulnerableTime = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            male.hurt(level.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(player.hasEffect(MobEffects.POISON) && player.hasEffect(MobEffects.WEAKNESS), "bare hands, and he spurs you: "
                    + player.getActiveEffects());
        } finally {
            Config.PLATYPUS_VENOM.set(venom);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void itsFurGlowsUnderTheRightLight(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PlatypusEntity platypus = platypus(helper, new BlockPos(12, 2, 12), true);
        platypus.setNoAi(true);
        helper.setBlock(new BlockPos(14, 2, 12), Blocks.TORCH);
        helper.assertFalse(platypus.isUnderGlowLight(), "not under a torch");
        helper.setBlock(new BlockPos(14, 2, 12), Blocks.SOUL_TORCH);
        helper.assertTrue(platypus.isUnderGlowLight(), "but by a soul torch it glows");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void platypusesKeepTheirBurrowsAndEggsWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.pool(helper, Blocks.GRASS_BLOCK, POOL_FROM, POOL_TO, 2);
        BlockPos home = new BlockPos(POOL_FROM - 2, 2, 12);
        PlatypusBurrowBlockEntity burrow = burrow(helper, home);
        PlatypusEntity platypus = platypus(helper, new BlockPos(6, 2, 9), false);
        platypus.setNoAi(true);
        burrow.settle(platypus);
        platypus.setCoat(2);
        platypus.setEggsToLay(2, 1);
        PlatypusEntity loaded = Platypuses.ENTITY.get().create(level);
        loaded.load(platypus.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.getCoat() == 2 && !loaded.isMale() && loaded.eggsToLay() == 2 && loaded.eggCoat() == 1, "a golden one, with eggs to lay");
        helper.assertTrue(helper.absolutePos(home).equals(loaded.getDenPos()), "that knows its burrow: " + loaded.getDenPos());
        helper.assertTrue(burrow.lay(2, 1) && !burrow.lay(1, 1), "one clutch at a time");
        PlatypusBurrowBlockEntity again = new PlatypusBurrowBlockEntity(burrow.getBlockPos(), burrow.getBlockState());
        again.loadWithComponents(burrow.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(again.eggs() == 2 && again.isResident(platypus.getUUID()), "the eggs are kept too: " + again.eggs());
        helper.setBlock(home, Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static PlatypusEntity platypus(GameTestHelper helper, BlockPos pos, boolean male) {
        PlatypusEntity platypus = helper.spawn(Platypuses.ENTITY.get(), pos);
        platypus.setBaby(false);
        platypus.setMale(male);
        return platypus;
    }

    /** An empty burrow at {@code pos}, west of the pool, its mouth to the water. */
    private static PlatypusBurrowBlockEntity burrow(GameTestHelper helper, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        ServerLevel level = helper.getLevel();
        Direction mouth = Platypuses.mouthSide(level, at);
        helper.assertTrue(mouth != null, "there's water to open onto");
        BlockState state = Platypuses.BURROW.get().defaultBlockState().setValue(PlatypusBurrowBlock.FACING, mouth);
        level.setBlockAndUpdate(at, state);
        return helper.getBlockEntity(pos);
    }
}
