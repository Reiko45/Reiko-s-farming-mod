package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.put;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.AlicornCupItem;
import io.github.reiko45.reikosfarming.arctic.ArcticHareEntity;
import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.arctic.BelugaEntity;
import io.github.reiko45.reikosfarming.arctic.NarwhalEntity;
import io.github.reiko45.reikosfarming.arctic.OwlHummockBlock;
import io.github.reiko45.reikosfarming.arctic.SnowyOwlEntity;
import io.github.reiko45.reikosfarming.arctic.WalrusEntity;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for walruses, narwhals, belugas, arctic hares and snowy owls: digging for shellfish, hauling out and squaring up; breaking holes
 * in the ice, crossing tusks, stunning a shoal and leading a boat; fetching and blowing bubble rings; moulting, thumping, digging in the
 * snow and huddling; hunting by day, nesting on a hummock and keeping mice away; and what an Alicorn Cup is good for.
 *
 * <p>The ones in the sea are each in an aquarium of their own (see {@link SeaTank}). A test that waits for an animal to do something of
 * its own accord is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcticTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "arctic";
    private static final String BOLT = "arctic_hares_bolt";
    private static final String SNOW = "arctic_hare_digs";
    private static final String HUDDLE = "arctic_hares_huddle";
    private static final String HUNT = "arctic_owl_hunts";
    private static final String BROOD = "arctic_owl_broods";
    private static final String HAUL = "arctic_walrus_hauls_out";
    private static long timeBefore;

    private ArcticTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = BOLT)
    public static void bolting(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = BOLT)
    public static void bolted(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = SNOW)
    public static void digging(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = SNOW)
    public static void dug(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = HUDDLE)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = HUDDLE)
    public static void afterTheNight(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = HUNT)
    public static void hunting(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = HUNT)
    public static void hunted(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BROOD)
    public static void brooding(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = BROOD)
    public static void brooded(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = HAUL)
    public static void hauling(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = HAUL)
    public static void hauled(ServerLevel level) {
        afterTheDay(level);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theyreFoundUpNorth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(ArcticLife.WALRUS.get(), ArcticLife.NARWHAL.get(), ArcticLife.BELUGA.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.FROZEN_OCEAN), type + " in the frozen sea");
            helper.assertFalse(turnsUpIn(level, type, Biomes.WARM_OCEAN), "but no " + type + " on a coral reef");
        }
        helper.assertTrue(turnsUpIn(level, ArcticLife.BELUGA.get(), Biomes.COLD_OCEAN), "belugas come further south");
        helper.assertFalse(turnsUpIn(level, ArcticLife.NARWHAL.get(), Biomes.COLD_OCEAN), "than narwhals do");
        for (EntityType<?> type : List.of(ArcticLife.ARCTIC_HARE.get(), ArcticLife.SNOWY_OWL.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.SNOWY_PLAINS), type + " in the snow");
            helper.assertFalse(turnsUpIn(level, type, Biomes.PLAINS), "but no " + type + " where there's none");
        }
        helper.succeed();
    }

    // ---- Walruses

    @GameTest(template = YARD, batch = "arctic_walrus_digs", timeoutTicks = 1200, skyAccess = true)
    public static void aWalrusRootsUpShellfishAndSomeFloatToTheTop(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        Settings settings = new Settings().hold(Config.WALRUS_SHARE_CHANCE, 1.0);
        WalrusEntity walrus = tank.put(ArcticLife.WALRUS.get(), 12.0, 4.0, 12.0);
        helper.succeedWhen(() -> {
            helper.assertTrue(walrus.digs() == 1, "a hungry walrus goes down and digs: " + doing(helper, walrus));
            helper.assertFalse(walrus.isHungry(), "and has had enough");
            helper.assertFalse(lying(helper, 10.0).isEmpty(), "and some of it gets away");
            settings.back();
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "arctic_walrus_breathes", timeoutTicks = 600, skyAccess = true)
    public static void aWalrusOutOfBreathComesUpThroughTheIce(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        ice(helper, 6, 1, Blocks.ICE);
        WalrusEntity walrus = tank.put(ArcticLife.WALRUS.get(), 12.0, 2.0, 12.0);
        walrus.fed();
        walrus.setAirSupply(300);
        helper.succeedWhen(() -> {
            helper.assertTrue(walrus.getAirSupply() == walrus.getMaxAirSupply(), "it breaks a hole and breathes: " + walrus.getAirSupply() + ", " + doing(helper, walrus));
            helper.assertTrue(walrus.getHealth() == walrus.getMaxHealth(), "in good time");
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = HAUL, timeoutTicks = 3000, skyAccess = true)
    public static void aFedWalrusHaulsOutByTheOthersPaleFromTheCold(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.SNOW_BLOCK, 5, 19, 2);
        WalrusEntity asleep = put(helper, ArcticLife.WALRUS.get(), 2.5, 2.0, 12.0, false);
        asleep.fed();
        asleep.bask(20000);
        WalrusEntity swimmer = put(helper, ArcticLife.WALRUS.get(), 12.0, 0.2, 12.0, false);
        swimmer.fed();
        String[] coat = {""};
        helper.onEachTick(() -> {
            if (swimmer.haulOuts() == 0) {
                coat[0] = swimmer.coat();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(swimmer.haulOuts() == 1 && swimmer.getAction() == WalrusEntity.Action.BASKING, "it hauls itself out: " + doing(helper, swimmer));
            helper.assertTrue(swimmer.distanceTo(asleep) < 9.0F, "next to the one that's lying there: " + doing(helper, swimmer));
            helper.assertTrue(coat[0].equals("walrus/pale"), "it came out of the water pale: " + coat[0]);
            helper.assertTrue(asleep.coat().equals("walrus/rosy"), "the one in the sun has gone pink: " + asleep.getFlush());
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "arctic_walruses_spar", timeoutTicks = 900, skyAccess = true)
    public static void twoBullsSquareUpAndNoOnesHurt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        WalrusEntity one = put(helper, ArcticLife.WALRUS.get(), 9.0, 2.0, 12.0, false);
        WalrusEntity other = put(helper, ArcticLife.WALRUS.get(), 15.0, 2.0, 12.0, false);
        WalrusEntity cow = put(helper, ArcticLife.WALRUS.get(), 12.0, 2.0, 15.0, false);
        one.setBull(true);
        other.setBull(true);
        one.setEager(true);
        boolean[] squared = {false};
        helper.onEachTick(() -> squared[0] |= one.getAction() == WalrusEntity.Action.SPARRING && other.getAction() == WalrusEntity.Action.SPARRING);
        helper.succeedWhen(() -> {
            helper.assertTrue(one.spars() == 1 && other.spars() == 1, "they square up to each other: " + doing(helper, one));
            helper.assertTrue(squared[0], "both at once");
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "and neither's the worse for it");
            helper.assertTrue(cow.spars() == 0, "the cow keeps out of it");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "arctic_walruses_fight", timeoutTicks = 400, skyAccess = true)
    public static void theHerdStandsByOneThatsHurt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        Settings settings = new Settings().hold(Config.WALRUSES_FIGHT, false);
        WalrusEntity hurt = put(helper, ArcticLife.WALRUS.get(), 8.0, 2.0, 12.0, false);
        WalrusEntity other = put(helper, ArcticLife.WALRUS.get(), 15.0, 2.0, 15.0, false);
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(12.0, 2.0, 8.0));
        hurt.hurt(hurt.damageSources().playerAttack(player), 1.0F);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(hurt.getTarget() == null && other.getTarget() == null, "with the setting off, they let it go");
                    settings.back();
                    hurt.hurt(hurt.damageSources().playerAttack(player), 1.0F);
                })
                .thenWaitUntil(() -> helper.assertTrue(hurt.getTarget() == player && other.getTarget() == player, "with it on, they all come after you: " + doing(helper, other)))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "tusks first: " + doing(helper, hurt)))
                .thenExecute(() -> {
                    player.discard();
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aFedWalrusWhistlesForYou(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        WalrusEntity walrus = put(helper, ArcticLife.WALRUS.get(), 12.0, 2.0, 12.0, true);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.0, 2.0, 9.5));
        walrus.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(walrus.getAction() == WalrusEntity.Action.NONE, "a wild one won't whistle for just anyone");
        ItemStack oysters = new ItemStack(Shellfish.OYSTER.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, oysters);
        helper.assertTrue(walrus.interact(player, InteractionHand.MAIN_HAND).consumesAction() && oysters.getCount() == 1, "it takes an oyster");
        helper.assertTrue(walrus.isTrusting() && !walrus.isHungry(), "and knows you now");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        walrus.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(walrus.getAction() == WalrusEntity.Action.WHISTLING, "so it whistles if you ask it");
        walrus.setFlush(0);
        helper.assertTrue(walrus.coat().equals("walrus/pale"), "it's pale when it's cold");
        walrus.setFlush(50);
        helper.assertTrue(walrus.coat().equals("walrus/brown"), "brown when it isn't");
        walrus.setFlush(100);
        helper.assertTrue(walrus.coat().equals("walrus/rosy"), "and pink when it's hot");
        CompoundTag saved = HighAndDryYard.saved(walrus);
        WalrusEntity again = ArcticLife.WALRUS.get().create(helper.getLevel());
        again.load(saved);
        helper.assertTrue(again.isTrusting() && again.getFlush() == 100 && !again.isHungry(), "all of which it remembers");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Narwhals

    @GameTest(template = YARD, batch = "arctic_breathing_hole", timeoutTicks = 900, skyAccess = true)
    public static void aNarwhalBreaksAHoleInTheIceToBreathe(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        ice(helper, 7, 1, Blocks.ICE);
        NarwhalEntity narwhal = narwhal(tank, 12.0, 2.0, 12.0, true);
        narwhal.setBreath(0);
        helper.succeedWhen(() -> {
            helper.assertTrue(narwhal.holes() >= 1, "it breaks the ice: " + doing(helper, narwhal));
            helper.assertTrue(narwhal.blows() >= NarwhalEntity.BREATHS, "and breathes: " + narwhal.blows());
            helper.assertTrue(narwhal.getAirSupply() > 0, "in good time");
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void onlyTheSeasOwnIceBreaksAndOnlyIfItMay(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings();
        try {
            ServerLevel level = helper.getLevel();
            NarwhalEntity narwhal = tank.still(ArcticLife.NARWHAL.get(), 12.0, 1.0, 12.0);
            BlockPos ice = helper.absolutePos(new BlockPos(8, 3, 8));
            level.setBlockAndUpdate(ice, Blocks.PACKED_ICE.defaultBlockState());
            helper.assertFalse(ArcticLife.breakIce(level, ice, narwhal), "packed ice is too much for it");
            level.setBlockAndUpdate(ice, Blocks.ICE.defaultBlockState());
            settings.hold(Config.ARCTIC_ANIMALS_BREAK_ICE, false);
            helper.assertFalse(ArcticLife.breakIce(level, ice, narwhal), "with the setting off, it leaves the ice alone");
            settings.back();
            helper.assertTrue(ArcticLife.breakIce(level, ice, narwhal) && level.getBlockState(ice).is(Blocks.WATER), "with it on, there's a hole in it");
        } finally {
            settings.back();
            tank.empty();
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "arctic_tusking", timeoutTicks = 1200, skyAccess = true)
    public static void narwhalsCrossTusksAndTheTipOfOneSnapsOff(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        Settings settings = new Settings().hold(Config.NARWHAL_TUSK_CHANCE, 1.0);
        NarwhalEntity one = narwhal(tank, 6.0, 3.0, 12.0, true);
        NarwhalEntity other = narwhal(tank, 18.0, 3.0, 12.0, true);
        NarwhalEntity cow = narwhal(tank, 12.0, 2.0, 18.0, false);
        one.setEager(true);
        cow.setEager(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(one.tuskings() == 1 && other.tuskings() == 1, "they cross tusks: " + doing(helper, one));
            helper.assertTrue(cow.tuskings() == 0, "one without a tusk has nothing to cross");
            helper.assertTrue(lying(helper, ArcticLife.TUSK_TIP.get(), 10.0) == 1, "and the tip of one's floating there");
            helper.assertTrue(one.hasTusk() && other.hasTusk(), "there's plenty of tusk left");
            settings.back();
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "arctic_shoal", timeoutTicks = 100)
    public static void aJabOfATuskStunsTheShoal(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        NarwhalEntity narwhal = tank.still(ArcticLife.NARWHAL.get(), 12.0, 2.0, 12.0);
        Mob near = tank.still(EntityType.COD, 13.5, 2.0, 12.0);
        Mob far = tank.still(EntityType.COD, 20.0, 2.0, 12.0);
        Mob pet = tank.still(EntityType.SALMON, 12.0, 2.0, 13.5);
        pet.setCustomName(net.minecraft.network.chat.Component.literal("Finn"));
        helper.startSequence()
                .thenIdle(3) // till they've noticed they're in the water
                .thenExecute(() -> {
                    helper.assertTrue(narwhal.stunShoal() == 1, "one jab, and the fish close by is stunned: " + narwhal.stunned());
                    helper.assertTrue(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it hangs there");
                    helper.assertFalse(far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "one further off gets away");
                    helper.assertFalse(pet.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and one with a name is let be");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "arctic_boat", timeoutTicks = 900, skyAccess = true)
    public static void aNarwhalYouveFedBreaksAWayForYourBoat(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        ice(helper, 6, 8, Blocks.ICE);
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(12.5, tank.top(), 5.5));
        Boat boat = new Boat(level, at.x, at.y, at.z);
        boat.setYRot(0.0F); // to the south, where the ice is
        level.addFreshEntity(boat);
        Player friend = tank.swimmer(12.5, tank.top() + 0.5, 5.5);
        friend.startRiding(boat, true);
        NarwhalEntity narwhal = narwhal(tank, 12.0, 2.0, 17.0, true);
        narwhal.setTrusting(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(narwhal.holes() >= 5, "it breaks the ice in the boat's way: " + narwhal.holes() + ", " + doing(helper, narwhal));
            helper.assertBlockPresent(Blocks.WATER, new BlockPos(12, 6, 8));
            helper.assertBlockPresent(Blocks.ICE, new BlockPos(19, 6, 9));
            friend.stopRiding();
            tank.empty();
        });
    }

    // ---- Belugas

    @GameTest(template = YARD, batch = "arctic_fetch", timeoutTicks = 900, skyAccess = true)
    public static void aBelugaYouveFedBringsBackWhatFellIn(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        Player friend = tank.swimmer(19.0, 4.0, 12.0);
        BelugaEntity beluga = tank.put(ArcticLife.BELUGA.get(), 9.0, 3.0, 9.0);
        beluga.setBreath(20000);
        beluga.setTrusting(true);
        Vec3 at = helper.absoluteVec(new Vec3(5.0, 3.0, 5.0));
        ItemEntity hoe = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND_HOE), 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(hoe);
        boolean[] carried = {false};
        helper.onEachTick(() -> carried[0] |= beluga.getCarried().is(Items.DIAMOND_HOE));
        helper.succeedWhen(() -> {
            helper.assertTrue(beluga.fetched() == 1 && carried[0], "it brings it in its mouth: " + doing(helper, beluga));
            helper.assertTrue(beluga.getCarried().isEmpty() && !hoe.isAlive(), "and lets go of it");
            helper.assertTrue(friend.getInventory().contains(new ItemStack(Items.DIAMOND_HOE)) || lying(helper, 10.0).stream()
                    .anyMatch(item -> item.getItem().is(Items.DIAMOND_HOE) && item.distanceTo(friend) < 5.0F), "right by you");
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "arctic_bubble_ring", timeoutTicks = 600, skyAccess = true)
    public static void aBelugasBubbleRingIsABreathOfAir(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        Player swimmer = tank.swimmer(15.0, 2.5, 12.0);
        swimmer.removeEffect(MobEffects.WATER_BREATHING);
        swimmer.setAirSupply(200);
        BelugaEntity beluga = tank.put(ArcticLife.BELUGA.get(), 10.5, 3.0, 12.0);
        beluga.setBreath(20000);
        beluga.fed();
        beluga.setEager(true);
        int[] air = {200, 0};
        helper.onEachTick(() -> {
            air[1] = Math.max(air[1], swimmer.getAirSupply() - air[0]);
            if (swimmer.getAirSupply() < 60) {
                swimmer.setAirSupply(100);
            }
            air[0] = swimmer.getAirSupply();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(beluga.rings() >= 1, "it blows a ring: " + doing(helper, beluga));
            helper.assertTrue(air[1] > BelugaEntity.RING_AIR / 2, "and there's a breath in it: " + air[1] + ", " + doing(helper, beluga));
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void belugaCalvesGoWhiteAsTheyGrow(GameTestHelper helper) {
        BelugaEntity beluga = ArcticLife.BELUGA.get().create(helper.getLevel());
        beluga.setAge(AgeableMob.BABY_START_AGE);
        helper.assertTrue(beluga.coat().equals("beluga/calf"), "a new calf's slate grey");
        beluga.setAge(AgeableMob.BABY_START_AGE / 4);
        helper.assertTrue(beluga.coat().equals("beluga/grey"), "it goes paler");
        beluga.setAge(0);
        helper.assertTrue(beluga.coat().equals("beluga/white"), "and is white when it's grown");
        helper.succeed();
    }

    // ---- Arctic hares

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void anArcticHaresCoatGoesByTheGround(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(6, 1, 6), Blocks.SNOW_BLOCK);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ArcticHareEntity.isSnowy(level, helper.absolutePos(new BlockPos(6, 2, 6))), "there's snow there");
        helper.assertFalse(ArcticHareEntity.isSnowy(level, helper.absolutePos(new BlockPos(12, 2, 12))), "and none here");
        ArcticHareEntity hare = put(helper, ArcticLife.ARCTIC_HARE.get(), 12.5, 2.0, 12.5, true);
        hare.setCoat(ArcticHareEntity.Coat.WHITE);
        hare.moultTowards(ArcticHareEntity.Coat.GREY);
        helper.assertTrue(hare.getCoat() == ArcticHareEntity.Coat.MOULTING, "it goes patchy first");
        hare.moultTowards(ArcticHareEntity.Coat.GREY);
        helper.assertTrue(hare.getCoat() == ArcticHareEntity.Coat.GREY && lying(helper, RabbitHutches.RABBIT_FUR.get(), 2.0) == 1, "then grey, and leaves a tuft");
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 10.5));
        ItemStack brush = new ItemStack(AnimalCare.GROOMING_BRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        hare.setCoat(ArcticHareEntity.Coat.MOULTING);
        hare.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hare.getCoat() == ArcticHareEntity.Coat.MOULTING, "a wild one won't be brushed");
        hare.setTrusting(true);
        hare.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hare.getCoat() == ArcticHareEntity.Coat.GREY, "one that knows you will");
        int fur = lying(helper, RabbitHutches.RABBIT_FUR.get(), 2.0);
        helper.assertTrue(fur >= 3 && fur <= 4 && brush.getDamageValue() == 1, "and there's more in the brush: " + fur);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BOLT, timeoutTicks = 600, skyAccess = true)
    public static void oneHareThumpsAndTheyAllBolt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        List<ArcticHareEntity> hares = List.of(put(helper, ArcticLife.ARCTIC_HARE.get(), 9.5, 2.0, 12.5, false),
                put(helper, ArcticLife.ARCTIC_HARE.get(), 7.5, 2.0, 10.5, false), put(helper, ArcticLife.ARCTIC_HARE.get(), 6.5, 2.0, 14.5, false));
        hares.forEach(hare -> hare.setTrusting(true)); // which doesn't make a fox any better
        Mob fox = put(helper, EntityType.FOX, 14.5, 2.0, 12.5, true);
        boolean[] bolted = {false};
        helper.onEachTick(() -> bolted[0] |= hares.stream().allMatch(ArcticHareEntity::isBolting));
        helper.succeedWhen(() -> {
            helper.assertTrue(hares.stream().mapToInt(ArcticHareEntity::thumps).sum() >= 1, "one of them sees the fox, and thumps: " + doing(helper, hares.getFirst()));
            helper.assertTrue(bolted[0], "and they're all off at once");
            helper.assertTrue(hares.stream().allMatch(hare -> hare.distanceTo(fox) > 8.0F), "well away from it: " + doing(helper, hares.getFirst()));
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = SNOW, timeoutTicks = 600, skyAccess = true)
    public static void aHareDigsThroughTheSnow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        for (int x = 0; x < ShoreYard.SIZE; x++) {
            for (int z = 0; z < ShoreYard.SIZE; z++) {
                helper.setBlock(new BlockPos(x, 2, z), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));
            }
        }
        Settings settings = new Settings().hold(Config.ARCTIC_HARE_FIND_CHANCE, 1.0);
        ArcticHareEntity hare = put(helper, ArcticLife.ARCTIC_HARE.get(), 12.5, 2.3, 12.5, false);
        hare.setHungry();
        helper.succeedWhen(() -> {
            helper.assertTrue(hare.digs() == 1, "it digs down through the snow: " + doing(helper, hare));
            helper.assertTrue(BlockPos.betweenClosedStream(helper.getBounds()).map(helper.getLevel()::getBlockState)
                    .filter(state -> state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 2).count() == 1, "there's a dip where it dug");
            helper.assertFalse(lying(helper, 2.0).isEmpty(), "and it has turned something up");
            settings.back();
            ColdAndSaltYard.layer(helper, 2, Blocks.AIR);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = HUDDLE, timeoutTicks = 900, skyAccess = true)
    public static void haresHuddleAtNight(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        List<ArcticHareEntity> hares = List.of(put(helper, ArcticLife.ARCTIC_HARE.get(), 9.5, 2.0, 12.5, false),
                put(helper, ArcticLife.ARCTIC_HARE.get(), 14.5, 2.0, 12.5, false), put(helper, ArcticLife.ARCTIC_HARE.get(), 11.5, 2.0, 16.5, false));
        helper.succeedWhen(() -> {
            for (ArcticHareEntity hare : hares) {
                helper.assertTrue(hare.getAction() == ArcticHareEntity.Action.SITTING, "they sit down for the night: " + doing(helper, hare));
                helper.assertTrue(hare.distanceTo(hares.getFirst()) < 2.5F, "all together: " + doing(helper, hare));
            }
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Snowy owls

    @GameTest(template = YARD, batch = HUNT, timeoutTicks = 900, skyAccess = true)
    public static void aSnowyOwlHuntsByDay(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        Settings settings = new Settings().hold(Config.SNOWY_OWL_PELLET_CHANCE, 1.0);
        MouseEntity pet = put(helper, Mice.ENTITY.get(), 9.5, 2.0, 8.5, true);
        pet.setCustomName(net.minecraft.network.chat.Component.literal("Pip"));
        MouseEntity mouse = put(helper, Mice.ENTITY.get(), 18.5, 2.0, 15.5, true);
        SnowyOwlEntity owl = put(helper, ArcticLife.SNOWY_OWL.get(), 5.5, 2.0, 8.5, false);
        // Its roaming and strolling come from here on: it may be off behind the edge of the yard before it has looked for a mouse.
        owl.goalSelector.getAvailableGoals().removeIf(goal -> goal.getPriority() >= 8);
        helper.succeedWhen(() -> {
            helper.assertTrue(owl.kills() == 1 && !mouse.isAlive(), "it comes down on the mouse: " + doing(helper, owl));
            helper.assertTrue(pet.isAlive(), "but leaves one with a name");
            helper.assertFalse(owl.isHungry(), "it's had its fill");
            helper.assertTrue(lying(helper, BarnOwls.OWL_PELLET.get(), 8.0) == 1, "and leaves a pellet");
            settings.back();
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "arctic_owl_nest", timeoutTicks = 200, skyAccess = true)
    public static void aPairComesToAHummockAndRaisesOwlets(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        Settings settings = new Settings().hold(Config.SNOWY_OWL_EGG_CHANCE, 1.0).hold(Config.SNOWY_OWL_ARRIVAL_CHANCE, 0.0);
        BlockPos hummock = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(hummock, ArcticLife.OWL_HUMMOCK.get().defaultBlockState());
        ShoreYard.assertSays(helper, OwlHummockBlock.status(level, hummock), "block.reikosfarming.owl_hummock.warm", "it's too warm for them on the plains");
        Runnable backToThePlains = ColdAndSaltYard.biome(helper, Biomes.SNOWY_PLAINS, 8);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(OwlHummockBlock.isGoodSpot(level, hummock), "it's cold and open there now"))
                .thenExecute(() -> {
                    ShoreYard.assertSays(helper, OwlHummockBlock.status(level, hummock), "block.reikosfarming.owl_hummock.empty", "so they may come");
                    RandomSource random = RandomSource.create(7L);
                    List<SnowyOwlEntity> pair = ArcticLife.owlsArrive(level, hummock, random);
                    helper.assertTrue(pair.size() == 2 && pair.get(0).isMale() != pair.get(1).isMale(), "a pair of them flies in");
                    helper.assertTrue(pair.stream().noneMatch(SnowyOwlEntity::isBaby) && OwlHummockBlock.residents(level, hummock).size() == 2, "both grown, to live there");
                    helper.assertTrue(ArcticLife.owlsArrive(level, hummock, random).isEmpty(), "and no more after that");
                    for (int eggs = 1; eggs <= OwlHummockBlock.MAX_EGGS; eggs++) {
                        OwlHummockBlock.morning(level, hummock, random);
                        helper.assertTrue(level.getBlockState(hummock).getValue(OwlHummockBlock.EGGS) == eggs, "she lays an egg each morning: " + eggs);
                    }
                    ShoreYard.assertSays(helper, OwlHummockBlock.status(level, hummock), "block.reikosfarming.owl_hummock.eggs", "it says there are eggs");
                    OwlHummockBlock.morning(level, hummock, random);
                    List<SnowyOwlEntity> owlets = level.getEntitiesOfClass(SnowyOwlEntity.class, helper.getBounds().inflate(4.0), SnowyOwlEntity::isBaby);
                    helper.assertTrue(owlets.size() == OwlHummockBlock.MAX_EGGS && level.getBlockState(hummock).getValue(OwlHummockBlock.EGGS) == 0, "and then they hatch: " + owlets.size());
                    helper.assertTrue(owlets.stream().allMatch(SnowyOwlEntity::isTrusting), "used to people already");
                    pair.forEach(SnowyOwlEntity::discard);
                    settings.back();
                    backToThePlains.run();
                    level.setBlockAndUpdate(hummock, Blocks.AIR.defaultBlockState());
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BROOD, timeoutTicks = 900, skyAccess = true)
    public static void sheSitsOnHerEggsAndHissesAtWhoeverComes(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        BlockPos hummock = new BlockPos(12, 2, 12);
        helper.setBlock(hummock, ArcticLife.OWL_HUMMOCK.get().defaultBlockState().setValue(OwlHummockBlock.EGGS, 2));
        SnowyOwlEntity owl = put(helper, ArcticLife.SNOWY_OWL.get(), 6.5, 2.0, 7.5, false);
        owl.setMale(false);
        owl.setHome(helper.absolutePos(hummock));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(owl.isOnNest() && owl.getAction() == SnowyOwlEntity.Action.BROODING, "she settles on her eggs: " + doing(helper, owl)))
                .thenExecute(() -> {
                    helper.assertFalse(owl.flush(owl.position().add(2.0, 0.0, 0.0)), "she won't leave them for anyone");
                    helper.assertTrue(owl.getAction() == SnowyOwlEntity.Action.THREATENING, "she spreads her wings and hisses");
                })
                .thenWaitUntil(() -> helper.assertTrue(owl.getAction() == SnowyOwlEntity.Action.BROODING, "and then settles down again: " + doing(helper, owl)))
                .thenExecute(() -> {
                    helper.setBlock(hummock, Blocks.AIR);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "arctic_owl_guard", timeoutTicks = 100)
    public static void noMouseMovesInNearSnowyOwls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        BlockPos hummock = new BlockPos(12, 2, 12);
        BlockPos silo = helper.absolutePos(new BlockPos(18, 2, 12));
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        helper.setBlock(hummock, ArcticLife.OWL_HUMMOCK.get());
        SnowyOwlEntity owl = put(helper, ArcticLife.SNOWY_OWL.get(), 9.5, 2.0, 12.5, true);
        helper.startSequence()
                .thenIdle(2) // points of interest count a tick after they're set down
                .thenExecute(() -> {
                    helper.assertFalse(ArcticLife.owlsWatchOver(level, silo), "a hummock with no one on it frightens nobody");
                    owl.setHome(helper.absolutePos(hummock));
                    helper.assertTrue(ArcticLife.owlsWatchOver(level, silo), "one with owls on it does");
                    ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
                    helper.assertFalse(ArcticLife.owlsWatchOver(level, silo), "but only by day");
                    ShoreYard.setTime(level, before);
                    helper.setBlock(hummock, Blocks.AIR);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- The Alicorn Cup

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void anAlicornCupCuresWhateverAilsYou(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.SAND, 10, 14, 2);
        ServerLevel level = helper.getLevel();
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 8.5));
        ItemStack cup = new ItemStack(ArcticLife.ALICORN_CUP.get());
        cup.setDamageValue(10);
        player.setItemInHand(InteractionHand.MAIN_HAND, cup);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(new Vec3(12.5, 1.8, 11.2)));
        ItemStack full = cup.use(level, player, InteractionHand.MAIN_HAND).getObject();
        helper.assertTrue(full.is(ArcticLife.ALICORN_CUP_OF_WATER.get()) && full.getDamageValue() == 10, "it's dipped full, as worn as it was: " + full);
        player.setItemInHand(InteractionHand.MAIN_HAND, full);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 2000));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 2000));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000));
        ItemStack empty = full.finishUsingItem(level, player);
        helper.assertFalse(player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.WEAKNESS), "whatever ailed them's gone");
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "whatever did them good isn't");
        helper.assertTrue(empty.is(ArcticLife.ALICORN_CUP.get()) && empty.getDamageValue() == 11, "and the cup's a drink more worn: " + empty);
        ItemStack last = AlicornCupItem.as(empty, ArcticLife.ALICORN_CUP_OF_WATER.get());
        last.setDamageValue(AlicornCupItem.USES - 1);
        helper.assertTrue(last.finishUsingItem(level, player).isEmpty(), "till there's none left in it");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static NarwhalEntity narwhal(SeaTank tank, double x, double y, double z, boolean tusk) {
        NarwhalEntity narwhal = tank.put(ArcticLife.NARWHAL.get(), x, y, z);
        narwhal.setTusk(tusk);
        narwhal.setBreath(20000);
        narwhal.fed();
        return narwhal;
    }

    /** {@code ice} over the tank's water at {@code y}, from {@code fromZ} on. */
    private static void ice(GameTestHelper helper, int y, int fromZ, Block ice) {
        for (int x = 1; x < SeaTank.SIZE - 1; x++) {
            for (int z = fromZ; z < SeaTank.SIZE - 1; z++) {
                helper.setBlock(new BlockPos(x, y, z), ice);
            }
        }
    }

    private static String doing(GameTestHelper helper, Mob mob) {
        return AnimalWatch.whatItIsDoing(helper, mob);
    }
}
