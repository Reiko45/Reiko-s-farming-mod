package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.boar.WildBoarEntity;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for wild boar: rooting the grass up (and what it turns up), raiding ripe crops at night but not a fenced field, not by
 * day and not when tame, charging whoever hurts one, a sow guarding her piglets, taming a piglet from the hand (a grown one
 * won't come), tame boar breeding tame piglets, tusks, meat and bristles, the Farm Dog chasing them, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor, by day, and the raids at night in a batch of their own. The boars
 * that think for themselves are tusked boars, which keep to themselves and don't go looking for a sounder in another test.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WildBoarTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "wild_boar";
    private static final String NIGHT = "wild_boar_night";
    private static final BlockPos CROP = new BlockPos(12, 1, 6);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private WildBoarTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- raids

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightAWildBoarEatsARipeCropRootsAndAll(GameTestHelper helper) {
        ground(helper);
        plant(helper, CROP, 7);
        BlockPos unripe = new BlockPos(16, 1, 6);
        plant(helper, unripe, 3);
        WildBoarEntity boar = boar(helper, new BlockPos(12, 1, 14), true);
        helper.assertTrue(boar.raids(), "at night a wild boar is out raiding");
        helper.succeedWhen(() -> {
            helper.assertBlockState(CROP, state -> state.isAir(), () -> "the boar should eat the ripe wheat");
            helper.assertTrue(boar.meals() == 1, "and count the meal");
            helper.assertTrue(boar.mealsLeft() == WildBoars.appetite() - 1, "with that much less appetite tonight");
            helper.assertBlockState(unripe, state -> state.is(Blocks.WHEAT), () -> "it leaves the unripe wheat");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 500)
    public static void aFencedFieldIsSafeFromWildBoar(GameTestHelper helper) {
        ground(helper);
        plant(helper, CROP, 7);
        for (int x = CROP.getX() - 2; x <= CROP.getX() + 2; x++) {
            for (int z = CROP.getZ() - 2; z <= CROP.getZ() + 2; z++) {
                if (Math.abs(x - CROP.getX()) == 2 || Math.abs(z - CROP.getZ()) == 2) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.OAK_FENCE);
                }
            }
        }
        WildBoarEntity boar = boar(helper, new BlockPos(12, 1, 16), true);
        helper.runAtTickTime(400, () -> {
            helper.assertBlockState(CROP, state -> state.is(Blocks.WHEAT), () -> "the fence should keep the boar off the wheat");
            helper.assertTrue(boar.meals() == 0, "it has eaten nothing");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void wildBoarDontRaidByDayNorWhenTame(GameTestHelper helper) {
        ground(helper);
        WildBoarEntity wild = boar(helper, new BlockPos(8, 1, 12), false);
        helper.assertFalse(wild.raids(), "by day a wild boar keeps to the woods");
        WildBoarEntity tame = boar(helper, new BlockPos(16, 1, 12), false);
        tame.setTame(true);
        long time = helper.getLevel().getDayTime();
        try {
            atTime(helper.getLevel(), MIDNIGHT);
            helper.assertTrue(wild.raids(), "at night it would raid");
            helper.assertFalse(tame.raids(), "a tame boar never does");
            WildBoarEntity piglet = boar(helper, new BlockPos(12, 1, 16), false);
            piglet.setBaby(true);
            helper.assertFalse(piglet.raids(), "nor does a piglet");
        } finally {
            atTime(helper.getLevel(), time);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- rooting

    @GameTest(template = YARD, batch = DAY)
    public static void aWildBoarRootsTheGrassUpAndSometimesFindsSomething(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos grass = new BlockPos(12, 0, 12);
        helper.setBlock(grass, Blocks.GRASS_BLOCK);
        WildBoarEntity boar = boar(helper, grass.above(), false);
        boar.setOnGround(true);
        helper.assertTrue(boar.root(level), "it roots in the grass");
        helper.assertBlockState(grass, state -> state.is(Blocks.DIRT), () -> "turning it over to dirt");
        helper.assertFalse(boar.root(level), "bare dirt has nothing more for it");
        helper.assertTrue(boar.rootings() == 1, "it counts its rooting");
        helper.assertTrue(boar.dig(level).size() == 1, "rooting turns up a find");
        WildBoarEntity piglet = boar(helper, new BlockPos(4, 1, 4), false);
        helper.setBlock(new BlockPos(4, 0, 4), Blocks.GRASS_BLOCK);
        piglet.setBaby(true);
        piglet.setOnGround(true);
        helper.assertFalse(piglet.root(level), "a piglet just follows its mother");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- charging

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void aGrownWildBoarChargesWhoeverHurtsItButATameOneDoesNot(GameTestHelper helper) {
        ground(helper);
        WildBoarEntity wild = helper.spawn(WildBoars.ENTITY.get(), new BlockPos(8, 1, 12));
        wild.setMale(true);
        WildBoarEntity tame = helper.spawn(WildBoars.ENTITY.get(), new BlockPos(16, 1, 12));
        tame.setMale(true);
        tame.setTame(true);
        // A husk, as it doesn't burn by day; not invulnerable, as nothing turns on what can't be hurt.
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 1, 18));
        helper.assertTrue(wild.charges() && !tame.charges(), "only a wild one charges");
        // Hurt a few ticks in: a blow on a mob's very first tick has the same time stamp a hurt-by goal starts with.
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    wild.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
                    tame.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(wild.getTarget() == zombie, "the wild boar should charge whoever hurt it");
                    helper.assertTrue(tame.getTarget() == null, "the tame one doesn't");
                })
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aWildSowGuardsHerPiglets(GameTestHelper helper) {
        ground(helper);
        WildBoarEntity sow = boar(helper, new BlockPos(12, 1, 12), false);
        WildBoarEntity piglet = boar(helper, new BlockPos(14, 1, 12), false);
        piglet.setBaby(true);
        WildBoarEntity boar = boar(helper, new BlockPos(6, 1, 6), true);
        Player near = helper.makeMockPlayer(GameType.SURVIVAL);
        near.moveTo(helper.absoluteVec(new Vec3(16.5, 1.0, 12.5)));
        Player far = helper.makeMockPlayer(GameType.SURVIVAL);
        far.moveTo(helper.absoluteVec(new Vec3(24.5, 1.0, 24.5)));
        helper.assertTrue(sow.piglets().contains(piglet), "the piglet is hers");
        helper.assertTrue(sow.threatAmong(List.of(near, far)) == near, "she turns on the one who comes near her piglet");
        helper.assertTrue(sow.threatAmong(List.of(far)) == null, "not on one keeping away");
        helper.assertTrue(boar.threatAmong(List.of(near)) == null, "a boar has no piglets to guard");
        sow.setTame(true);
        helper.assertTrue(sow.threatAmong(List.of(near)) == null, "and a tame sow trusts you");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- taming and breeding

    @GameTest(template = YARD, batch = DAY)
    public static void aWildPigletTamesFromTheHandButAGrownBoarWont(GameTestHelper helper) {
        if (WildBoars.tameChance() <= 0.0) {
            helper.succeed(); // wild boar can't be tamed in this world's config
            return;
        }
        ground(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack carrots = new ItemStack(Items.CARROT, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, carrots);
        WildBoarEntity grown = boar(helper, new BlockPos(8, 1, 12), false);
        helper.assertTrue(grown.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "the grown boar snorts at you");
        helper.assertTrue(carrots.getCount() == 64 && !grown.isTame(), "and won't take the carrot");
        WildBoarEntity piglet = boar(helper, new BlockPos(16, 1, 12), false);
        piglet.setBaby(true);
        for (int i = 0; i < 60 && !piglet.isTame(); i++) {
            piglet.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(piglet.isTame(), "fed from the hand, a piglet is won over");
        helper.assertTrue(player.getUUID().equals(piglet.getOwnerUUID()), "it's yours");
        helper.assertTrue(carrots.getCount() < 64, "it eats the carrots");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void tameWildBoarBreedTamePigletsButWildOnesDont(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        UUID owner = UUID.randomUUID();
        WildBoarEntity sow = boar(helper, new BlockPos(10, 1, 12), false);
        WildBoarEntity boar = boar(helper, new BlockPos(14, 1, 12), true);
        helper.assertFalse(sow.canFallInLove(), "a wild boar won't breed for you");
        sow.setTame(true);
        sow.setOwnerUUID(owner);
        boar.setTame(true);
        boar.setOwnerUUID(owner);
        helper.assertTrue(sow.isFood(new ItemStack(Items.CARROT)) && sow.canFallInLove(), "a tame one breeds on carrots");
        WildBoarEntity piglet = (WildBoarEntity) sow.getBreedOffspring(level, boar);
        helper.assertTrue(piglet != null && piglet.isTame(), "its piglet is born tame");
        helper.assertTrue(owner.equals(piglet.getOwnerUUID()), "and yours");
        piglet.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- what they give

    @GameTest(template = YARD, batch = DAY)
    public static void aBoarGivesTusksMeatAndBristlesAndASowNoTusks(GameTestHelper helper) {
        ground(helper);
        WildBoarEntity boar = boar(helper, new BlockPos(6, 1, 12), true);
        WildBoarEntity sow = boar(helper, new BlockPos(18, 1, 12), false);
        helper.assertTrue(boar.hasTusks() && !sow.hasTusks(), "only a grown boar has tusks");
        boar.kill();
        sow.kill();
        AABB boarSpot = new AABB(helper.absolutePos(new BlockPos(6, 1, 12))).inflate(3);
        AABB sowSpot = new AABB(helper.absolutePos(new BlockPos(18, 1, 12))).inflate(3);
        helper.assertTrue(count(helper, boarSpot, WildBoars.BOAR_TUSK.get().getDefaultInstance()) >= 1
                && count(helper, boarSpot, WildBoars.BOAR_TUSK.get().getDefaultInstance()) <= 2, "a boar gives one or two tusks");
        helper.assertTrue(count(helper, sowSpot, WildBoars.BOAR_TUSK.get().getDefaultInstance()) == 0, "a sow none");
        helper.assertTrue(count(helper, boarSpot, WildBoars.RAW_WILD_BOAR.get().getDefaultInstance()) >= 1, "and its meat");
        helper.assertTrue(WildBoars.RAW_WILD_BOAR.get().getDefaultInstance().is(Tags.Items.FOODS_RAW_MEAT), "meat like any other");
        helper.assertTrue(WildBoars.ENTITY.get().is(FarmDogs.CHASES), "the Farm Dog sees wild boar off the crops");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aWildBoarKeepsItsCoatSexAndOwnerWhenSaved(GameTestHelper helper) {
        ground(helper);
        WildBoarEntity boar = boar(helper, new BlockPos(12, 1, 12), true);
        boar.setCoat(WildBoarEntity.Coat.BLOND);
        boar.setTame(true);
        UUID owner = UUID.randomUUID();
        boar.setOwnerUUID(owner);
        WildBoarEntity copy = WildBoars.ENTITY.get().create(helper.getLevel());
        copy.load(boar.saveWithoutId(new CompoundTag()));
        helper.assertTrue(copy.getCoat() == WildBoarEntity.Coat.BLOND, "the coat is kept");
        helper.assertTrue(copy.isMale() && copy.hasTusks(), "and its sex");
        helper.assertTrue(copy.isTame() && owner.equals(copy.getOwnerUUID()), "and whose it is");
        copy.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static void plant(GameTestHelper helper, BlockPos pos, int age) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, ((CropBlock) Blocks.WHEAT).getStateForAge(age));
    }

    /**
     * A grown wild boar ({@code male}) or sow. A boar with a will of its own is a tusked boar, which keeps to itself; the rest
     * have none.
     */
    private static WildBoarEntity boar(GameTestHelper helper, BlockPos pos, boolean male) {
        WildBoarEntity boar = male ? helper.spawn(WildBoars.ENTITY.get(), pos) : helper.spawnWithNoFreeWill(WildBoars.ENTITY.get(), pos);
        boar.setMale(male);
        boar.setCoat(WildBoarEntity.Coat.BROWN);
        return boar;
    }

    private static int count(GameTestHelper helper, AABB area, ItemStack kind) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, item -> ItemStack.isSameItem(item.getItem(), kind))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** Removes the test's boars, zombies and drops, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB around = helper.getBounds().inflate(4);
        level.getEntitiesOfClass(WildBoarEntity.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Zombie.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
    }
}
