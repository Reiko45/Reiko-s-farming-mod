package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.kelpcoast.CuttleboneItem;
import io.github.reiko45.reikosfarming.kelpcoast.CuttlefishEntity;
import io.github.reiko45.reikosfarming.kelpcoast.KelpCoast;
import io.github.reiko45.reikosfarming.kelpcoast.SeaLionEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SeaOtterEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinItem;
import io.github.reiko45.reikosfarming.kelpcoast.SunfishEntity;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the kelp coast: sea otters, that crack urchins on their bellies, hold paws and wrap themselves in kelp; sea lions,
 * and their act with the ball; cuttlefish, their colours and their ink; sea urchins, and what they do to kelp and to bare hands; and the
 * sunfish, that itches.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KelpCoastTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "kelpcoast";
    private static final String DIVING = "kelpcoast_otter_dive";
    private static final String BY_NIGHT = "kelpcoast_otter_night";
    private static final String PUP = "kelpcoast_otter_pup";
    private static final String BASKING = "kelpcoast_sunfish_bask";
    private static long timeBefore;

    private KelpCoastTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = DIVING)
    public static void divingByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = DIVING)
    public static void afterTheDive(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BY_NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = BY_NIGHT)
    public static void afterTheNight(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = PUP)
    public static void pupByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = PUP)
    public static void afterThePup(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BASKING)
    public static void baskingByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = BASKING)
    public static void afterTheSun(ServerLevel level) {
        afterTheDay(level);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theyreFoundOnTheRightCoasts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(turnsUpIn(level, KelpCoast.SEA_OTTER.get(), Biomes.COLD_OCEAN) && !turnsUpIn(level, KelpCoast.SEA_OTTER.get(), Biomes.WARM_OCEAN), "sea otters like it cold");
        helper.assertTrue(turnsUpIn(level, KelpCoast.SEA_LION.get(), Biomes.BEACH) && !turnsUpIn(level, KelpCoast.SEA_LION.get(), Biomes.SNOWY_BEACH), "sea lions lie on beaches");
        helper.assertTrue(turnsUpIn(level, KelpCoast.CUTTLEFISH.get(), Biomes.WARM_OCEAN) && turnsUpIn(level, KelpCoast.CUTTLEFISH.get(), Biomes.COLD_OCEAN), "cuttlefish are all over");
        helper.assertTrue(turnsUpIn(level, KelpCoast.SEA_URCHIN.get(), Biomes.OCEAN) && !turnsUpIn(level, KelpCoast.SEA_URCHIN.get(), Biomes.RIVER), "sea urchins live in the sea");
        helper.assertTrue(turnsUpIn(level, KelpCoast.SUNFISH.get(), Biomes.DEEP_OCEAN) && !turnsUpIn(level, KelpCoast.SUNFISH.get(), Biomes.FROZEN_OCEAN), "sunfish live out in the open");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theirThingsCanBeMade(GameTestHelper helper) {
        for (String recipe : List.of("uni_nigiri", "black_pasta", "beach_ball", "brown_dye_from_sepia", "bone_meal_from_cuttlebone", "cooked_lionfish",
                "cooked_lionfish_from_campfire_cooking", "cooked_lionfish_from_smoking", "poison_arrows_from_lionfish_spine", "pink_dye_from_sea_anemone")) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id(recipe)).isPresent(), "there's a recipe for " + recipe);
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theyRememberWhoTheyAre(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SeaOtterEntity otter = ColdAndSaltYard.put(helper, KelpCoast.SEA_OTTER.get(), 8.5, 2.0, 8.5, true);
        otter.setTrusting(true);
        SeaLionEntity lion = ColdAndSaltYard.put(helper, KelpCoast.SEA_LION.get(), 11.5, 2.0, 8.5, true);
        lion.setKind(SeaLionEntity.Kind.STELLER);
        lion.setBull(true);
        CuttlefishEntity cuttlefish = ColdAndSaltYard.put(helper, KelpCoast.CUTTLEFISH.get(), 14.5, 2.0, 8.5, true);
        cuttlefish.setKind(CuttlefishEntity.Kind.FLAMBOYANT);
        SunfishEntity sunfish = ColdAndSaltYard.put(helper, KelpCoast.SUNFISH.get(), 12.5, 2.0, 14.5, true);
        sunfish.setItchy(true);
        helper.assertTrue(again(otter, KelpCoast.SEA_OTTER.get(), level).isTrusting(), "the otter knows who fed it");
        SeaLionEntity sameLion = again(lion, KelpCoast.SEA_LION.get(), level);
        helper.assertTrue(sameLion.getKind() == SeaLionEntity.Kind.STELLER && sameLion.isBull(), "the sea lion is still a Steller's bull");
        helper.assertTrue(again(cuttlefish, KelpCoast.CUTTLEFISH.get(), level).getKind() == CuttlefishEntity.Kind.FLAMBOYANT, "the cuttlefish is still flamboyant");
        helper.assertTrue(again(sunfish, KelpCoast.SUNFISH.get(), level).isItchy(), "and the sunfish still itches");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Sea otters

    @GameTest(template = YARD, batch = DIVING, timeoutTicks = 2400, skyAccess = true)
    public static void aSeaOtterDivesForAnUrchinAndCracksItOnItsBelly(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        SeaUrchinEntity urchin = tank.put(KelpCoast.SEA_URCHIN.get(), 14.5, 1.0, 12.5);
        SeaOtterEntity otter = tank.put(KelpCoast.SEA_OTTER.get(), 11.5, 5.0, 12.5);
        boolean[] seen = new boolean[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(urchin.isRemoved() && !otter.getCarried().isEmpty(), "it fetches the urchin: " + doing(helper, otter)))
                .thenWaitUntil(() -> {
                    seen[0] |= otter.getAction() == SeaOtterEntity.Action.CRACKING && otter.isAtSurface();
                    helper.assertTrue(otter.cracked() == 1, "it breaks it open: " + doing(helper, otter));
                })
                .thenExecute(() -> {
                    helper.assertTrue(seen[0], "on its back, at the top of the water");
                    helper.assertTrue(!otter.isHungry() && otter.getCarried().isEmpty(), "and eats it");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aSeaOtterThatTrustsYouSharesItsShellfish(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        Settings settings = new Settings().hold(Config.SEA_OTTER_SHARE_CHANCE, 1.0);
        Diver friend = Diver.ashore(helper, 14.5, 2.0, 12.5);
        SeaOtterEntity otter = ColdAndSaltYard.put(helper, KelpCoast.SEA_OTTER.get(), 12.5, 2.0, 12.5, true);
        ItemStack full = new ItemStack(KelpCoast.urchinItem(SeaUrchinEntity.Kind.PURPLE));
        SeaUrchinItem.setMeals(full, SeaUrchinEntity.FULL);
        otter.carry(full);
        otter.crack();
        helper.assertTrue(otter.cracked() == 1 && otter.shared() == 0 && lying(helper, KelpCoast.UNI.get(), 8.0) == 0, "it eats what it finds itself");
        ItemStack left = friend.give(otter, new ItemStack(KelpCoast.urchinItem(SeaUrchinEntity.Kind.PURPLE), 2));
        helper.assertTrue(otter.isTrusting() && left.getCount() == 1, "one from your hand, and it trusts you");
        otter.carry(full);
        otter.crack();
        helper.assertTrue(otter.shared() == 1 && lying(helper, KelpCoast.UNI.get(), 8.0) == SeaUrchinItem.ROE_WHEN_FULL, "after that you have a share");
        friend.leave();
        settings.back();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BY_NIGHT, timeoutTicks = 3000, skyAccess = true)
    public static void seaOttersSleepPawInPawWrappedInKelp(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        for (int x = 10; x <= 14; x++) {
            for (int z = 10; z <= 14; z++) {
                kelp(helper, x, z, 3);
            }
        }
        SeaOtterEntity one = tank.put(KelpCoast.SEA_OTTER.get(), 11.5, 3.2, 12.5);
        SeaOtterEntity other = tank.put(KelpCoast.SEA_OTTER.get(), 13.5, 3.2, 12.5);
        for (SeaOtterEntity otter : List.of(one, other)) {
            otter.fed(); // or it'd rather dive
        }
        helper.startSequence()
                .thenWaitUntil(() -> {
                    String how = doing(helper, one) + " and " + doing(helper, other);
                    helper.assertTrue(one.getAction() == SeaOtterEntity.Action.SLEEPING && other.getAction() == SeaOtterEntity.Action.SLEEPING, "they both sleep: " + how);
                    helper.assertTrue(one.isWrapped() && other.isWrapped(), "in kelp: " + how);
                    helper.assertTrue(one.getPartner() == other && other.getPartner() == one, "holding paws: " + how);
                })
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = PUP, timeoutTicks = 3000, skyAccess = true)
    public static void aSeaOtterPupRidesOnItsMother(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        SeaOtterEntity mother = tank.put(KelpCoast.SEA_OTTER.get(), 12.5, 2.2, 12.5);
        mother.fed();
        SeaOtterEntity pup = tank.put(KelpCoast.SEA_OTTER.get(), 14.5, 2.2, 12.5);
        pup.setBaby(true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(pup.getVehicle() == mother, "it climbs on her belly: " + doing(helper, pup) + ", she " + doing(helper, mother)))
                .thenExecute(() -> {
                    helper.assertTrue(mother.getAction().isOnBack(), "while she floats on her back");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void kelpGrowsWhereSeaOttersLive(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        kelp(helper, 12, 12, 1);
        BlockPos middle = helper.absolutePos(new BlockPos(10, 5, 12));
        helper.assertTrue(KelpCoast.tendKelp(tank.level, middle, tank.level.getRandom()), "there's kelp to tend");
        helper.assertBlockPresent(Blocks.KELP_PLANT, 12, 1, 12);
        helper.assertBlockPresent(Blocks.KELP, 12, 2, 12);
        Settings settings = new Settings().hold(Config.SEA_OTTER_KELP_RADIUS, 0);
        helper.assertFalse(KelpCoast.tendKelp(tank.level, middle, tank.level.getRandom()), "unless that's switched off");
        settings.back();
        tank.empty();
        helper.succeed();
    }

    // ---- Sea lions

    @GameTest(template = YARD, batch = "kelpcoast_sea_lion_ball", timeoutTicks = 1200, skyAccess = true)
    public static void aSeaLionBalancesABallAndTheVillagersPay(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        Settings settings = new Settings().hold(Config.SEA_LION_TIP_CHANCE, 1.0);
        ServerLevel level = helper.getLevel();
        SeaLionEntity lion = ColdAndSaltYard.put(helper, KelpCoast.SEA_LION.get(), 12.5, 2.0, 12.5, false);
        Diver keeper = Diver.ashore(helper, 12.5, 2.0, 15.5);
        for (int i = 0; i < 2; i++) {
            ColdAndSaltYard.put(helper, EntityType.VILLAGER, 10.5 + i * 4.0, 2.0, 9.5, true);
        }
        ItemStack ball = new ItemStack(KelpCoast.BEACH_BALL.get());
        keeper.give(lion, ball);
        helper.assertTrue(ball.getCount() == 1 && lion.getCarried().isEmpty(), "it won't play with just anybody");
        keeper.give(lion, new ItemStack(Items.COD));
        helper.assertTrue(lion.isTrusting() && keeper.getMainHandItem().isEmpty(), "a fish, and you're friends");
        keeper.give(lion, ball);
        helper.assertTrue(ball.isEmpty() && lion.getCarried().is(KelpCoast.BEACH_BALL.get()), "now it takes the ball");
        boolean[] balanced = new boolean[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    balanced[0] |= lion.getAction() == SeaLionEntity.Action.BALANCING;
                    helper.assertTrue(lion.shows() == 1, "it puts on a show: " + doing(helper, lion));
                })
                .thenExecute(() -> {
                    helper.assertTrue(balanced[0], "with the ball on its nose");
                    helper.assertTrue(lying(helper, KelpCoast.BEACH_BALL.get(), 8.0) == 1 && lion.getCarried().isEmpty(), "and the ball comes back");
                    helper.assertTrue(lion.tips() == 2 && lying(helper, Items.EMERALD, 8.0) == 2, "both of them pay: " + lion.tips());
                    helper.assertTrue(lion.passTheHat(level, lion.position()) == 0, "but nobody pays twice in a day");
                    keeper.leave();
                    settings.back();
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "kelpcoast_sea_lion_leap", timeoutTicks = 1200, skyAccess = true)
    public static void aSeaLionLeapsOutOfTheWaterAndIsNoneTheWorse(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        SeaLionEntity lion = tank.put(KelpCoast.SEA_LION.get(), 12.5, 3.5, 12.5);
        lion.fed();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    lion.leap();
                    helper.assertTrue(lion.leaps() == 1, "it leaps: " + doing(helper, lion));
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.relativeVec(lion.position()).y > tank.top(), "clear of the water: " + doing(helper, lion)))
                .thenWaitUntil(() -> helper.assertTrue(lion.isInWater(), "and back in"))
                .thenExecute(() -> {
                    helper.assertTrue(lion.getHealth() == lion.getMaxHealth(), "without hurting itself");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Cuttlefish

    @GameTest(template = YARD, batch = "kelpcoast_cuttlefish_hunt", timeoutTicks = 2400, skyAccess = true)
    public static void aCuttlefishMakesAFishsHeadSpin(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        CuttlefishEntity cuttlefish = tank.put(KelpCoast.CUTTLEFISH.get(), 12.0, 2.0, 12.0);
        cuttlefish.setKind(CuttlefishEntity.Kind.COMMON);
        Cod cod = tank.put(EntityType.COD, 14.5, 2.0, 12.0);
        boolean[] spun = new boolean[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    spun[0] |= cuttlefish.getAction() == CuttlefishEntity.Action.HYPNOTIZING;
                    helper.assertTrue(cuttlefish.catches() == 1, "it catches it: " + doing(helper, cuttlefish) + ", the cod " + doing(helper, cod));
                })
                .thenExecute(() -> {
                    helper.assertTrue(spun[0] && cod.isRemoved() && !cuttlefish.isHungry(), "once its head's spinning");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "kelpcoast_cuttlefish_colours", timeoutTicks = 600, skyAccess = true)
    public static void aCuttlefishTurnsTheColourOfWhatsUnderItOrInYourHand(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        for (int x = 10; x <= 14; x++) {
            for (int z = 10; z <= 14; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.RED_WOOL);
            }
        }
        CuttlefishEntity cuttlefish = tank.still(KelpCoast.CUTTLEFISH.get(), 12.5, 1.5, 12.5);
        cuttlefish.setKind(CuttlefishEntity.Kind.COMMON);
        Diver friend = Diver.in(helper, 14.0, 1.0, 12.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cuttlefish.getColour() == MapColor.COLOR_RED.col, "red over red wool: " + Integer.toHexString(cuttlefish.getColour())))
                .thenExecute(() -> {
                    ItemStack bottles = new ItemStack(Items.GLASS_BOTTLE, 2);
                    friend.give(cuttlefish, bottles);
                    helper.assertTrue(bottles.getCount() == 2, "it has no ink for a stranger");
                    friend.give(cuttlefish, new ItemStack(io.github.reiko45.reikosfarming.shellfish.Shellfish.MUSSEL.get()));
                    helper.assertTrue(cuttlefish.isTrusting(), "a mussel, and you're friends");
                    friend.give(cuttlefish, bottles);
                    helper.assertTrue(bottles.getCount() == 1 && friend.getInventory().countItem(KelpCoast.SEPIA.get()) == 1, "it fills a bottle for you");
                    friend.give(cuttlefish, bottles);
                    helper.assertTrue(bottles.getCount() == 1 && !cuttlefish.hasInk(), "and then it has none left for a while");
                    friend.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LIME_DYE));
                })
                .thenWaitUntil(() -> helper.assertTrue(cuttlefish.getColour() == (DyeColor.LIME.getTextureDiffuseColor() & 0xFFFFFF), "it copies what a friend shows it"))
                .thenExecute(() -> cuttlefish.hurt(tank.level.damageSources().playerAttack(friend), 1.0F))
                .thenWaitUntil(() -> helper.assertTrue(cuttlefish.getColour() == CuttlefishEntity.CROSS, "hurt it, and it goes dark"))
                .thenExecute(() -> {
                    helper.assertTrue(!cuttlefish.isTrusting() && friend.hasEffect(MobEffects.BLINDNESS), "and you're in a cloud of ink");
                    friend.leave();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aCuttleboneHasHensLayAndPutsBirdsRight(GameTestHelper helper) {
        Diver farmer = Diver.ashore(helper, 12.5, 2.0, 10.5);
        ItemStack bones = new ItemStack(KelpCoast.CUTTLEBONE.get(), 3);
        farmer.setItemInHand(InteractionHand.MAIN_HAND, bones);
        Chicken hen = ColdAndSaltYard.put(helper, EntityType.CHICKEN, 11.5, 2.0, 12.5, true);
        hen.eggTime = 5000;
        bones.interactLivingEntity(farmer, hen, InteractionHand.MAIN_HAND);
        helper.assertTrue(hen.eggTime <= CuttleboneItem.LAY_WITHIN && bones.getCount() == 2, "she'll lay before long: " + hen.eggTime);
        bones.interactLivingEntity(farmer, hen, InteractionHand.MAIN_HAND);
        helper.assertTrue(bones.getCount() == 2, "one's enough");
        Parrot parrot = ColdAndSaltYard.put(helper, EntityType.PARROT, 13.5, 2.0, 12.5, true);
        parrot.setHealth(1.0F);
        bones.interactLivingEntity(farmer, parrot, InteractionHand.MAIN_HAND);
        helper.assertTrue(parrot.getHealth() == 5.0F && bones.getCount() == 1, "and a parrot's the better for it: " + parrot.getHealth());
        farmer.leave();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Sea urchins

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aSeaUrchinPricksWhoeverIsntCareful(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        Diver diver = Diver.ashore(helper, 12.5, 2.0, 10.5);
        ItemStack stack = new ItemStack(KelpCoast.urchinItem(SeaUrchinEntity.Kind.LONG_SPINED));
        SeaUrchinItem.setMeals(stack, 2);
        diver.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = helper.absolutePos(new BlockPos(12, 1, 12));
        stack.useOn(new UseOnContext(level, diver, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false)));
        List<SeaUrchinEntity> there = level.getEntitiesOfClass(SeaUrchinEntity.class, helper.getBounds());
        helper.assertTrue(there.size() == 1 && stack.isEmpty(), "it holds on where you put it");
        SeaUrchinEntity urchin = there.getFirst();
        helper.assertTrue(urchin.getKind() == SeaUrchinEntity.Kind.LONG_SPINED && urchin.meals() == 2, "the same one");
        diver.give(urchin, new ItemStack(Items.KELP));
        helper.assertTrue(urchin.isFull() && diver.getMainHandItem().isEmpty(), "a bit of kelp, and it's full");
        diver.give(urchin, ItemStack.EMPTY);
        helper.assertTrue(urchin.pricks() == 1 && diver.hurts() == 1 && urchin.isAlive(), "grab it, and it pricks");
        diver.setShiftKeyDown(true);
        ItemStack picked = diver.give(urchin, ItemStack.EMPTY);
        helper.assertTrue(urchin.isRemoved() && diver.hurts() == 1 && picked.is(KelpCoast.urchinItem(SeaUrchinEntity.Kind.LONG_SPINED)), "with care, it comes away");
        helper.assertTrue(SeaUrchinItem.opened(picked).getFirst().getCount() == SeaUrchinItem.ROE_WHEN_FULL, "full of roe");
        helper.assertTrue(SeaUrchinItem.opened(new ItemStack(picked.getItem())).getFirst().getCount() == SeaUrchinItem.ROE, "where a hungry one has hardly any");
        diver.leave();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "kelpcoast_urchins", timeoutTicks = 1200, skyAccess = true)
    public static void seaUrchinsMowKelpAndMultiply(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.SEA_URCHIN_GRAZE_TIME, 20);
        kelp(helper, 12, 12, 3);
        SeaUrchinEntity urchin = tank.put(KelpCoast.SEA_URCHIN.get(), 13.4, 1.0, 12.5);
        SeaUrchinEntity other = tank.put(KelpCoast.SEA_URCHIN.get(), 14.4, 1.0, 13.5);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(urchin.meals() + other.meals() > 0, "they graze: " + doing(helper, urchin));
                    helper.assertBlockPresent(Blocks.WATER, 12, 1, 12);
                    helper.assertBlockPresent(Blocks.WATER, 12, 3, 12);
                })
                .thenExecute(() -> {
                    helper.assertTrue(urchin.brood(tank.level) == null || other.isFull(), "they have to be full first");
                    urchin.setMeals(SeaUrchinEntity.FULL);
                    other.setMeals(SeaUrchinEntity.FULL);
                    SeaUrchinEntity little = urchin.brood(tank.level);
                    helper.assertTrue(little != null && urchin.meals() == 0 && other.meals() == 0, "two full ones side by side, and there's a third");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Sunfish

    @GameTest(template = YARD, batch = "kelpcoast_sunfish_brush", timeoutTicks = 600, skyAccess = true)
    public static void brushingASunfishIsGoodLuck(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.SUNFISH_ITCH_TIME, 40).hold(Config.SUNFISH_LUCK_TIME, 600);
        SunfishEntity sunfish = tank.still(KelpCoast.SUNFISH.get(), 12.5, 2.0, 12.5);
        sunfish.setItchy(true);
        Diver diver = Diver.in(helper, 14.5, 2.0, 12.5);
        diver.give(sunfish, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        helper.assertTrue(!sunfish.isItchy() && sunfish.cleanings() == 1 && sunfish.isTrusting(), "that's better");
        helper.assertTrue(diver.hasEffect(MobEffects.LUCK), "and it brings you luck");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sunfish.isItchy(), "in time they're back"))
                .thenExecute(() -> {
                    diver.leave();
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BASKING, timeoutTicks = 2400, skyAccess = true)
    public static void aColdSunfishComesUpToBask(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        SunfishEntity sunfish = tank.put(KelpCoast.SUNFISH.get(), 12.5, 1.5, 12.5);
        sunfish.setCold();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sunfish.getAction() == SunfishEntity.Action.BASKING, "it lies in the sun: " + doing(helper, sunfish)))
                .thenIdle(40)
                .thenExecute(() -> {
                    double middle = helper.relativeVec(sunfish.position()).y + sunfish.getBbHeight() / 2.0;
                    helper.assertTrue(Math.abs(middle - tank.top()) < 0.4, "just awash: " + middle + " of " + tank.top());
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- helpers

    /** A strand of kelp {@code high} blocks tall, on the bottom of the tank. */
    private static void kelp(GameTestHelper helper, int x, int z, int high) {
        for (int y = 1; y < high; y++) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.KELP_PLANT);
        }
        helper.setBlock(new BlockPos(x, high, z), Blocks.KELP);
    }

    private static <T extends LivingEntity> T again(T one, EntityType<T> type, ServerLevel level) {
        CompoundTag saved = new CompoundTag();
        one.saveWithoutId(saved);
        T same = type.create(level);
        same.load(saved);
        return same;
    }

    static String doing(GameTestHelper helper, LivingEntity animal) {
        Vec3 at = helper.relativeVec(animal.position());
        String what = animal instanceof SeaOtterEntity otter ? otter.getAction() + " carrying " + otter.getCarried() + " wrapped " + otter.isWrapped() + " paw " + otter.getPaw()
                : animal instanceof SeaLionEntity lion ? lion.getAction() + " carrying " + lion.getCarried() : animal instanceof CuttlefishEntity cuttlefish
                ? cuttlefish.getAction().toString() : animal instanceof SunfishEntity sunfish ? sunfish.getAction() + " itchy " + sunfish.isItchy()
                : animal instanceof SeaUrchinEntity urchin ? "meals " + urchin.meals() : animal.isAlive() ? "alive" : "gone";
        return String.format("%s at %.1f %.1f %.1f", what, at.x, at.y, at.z);
    }
}
