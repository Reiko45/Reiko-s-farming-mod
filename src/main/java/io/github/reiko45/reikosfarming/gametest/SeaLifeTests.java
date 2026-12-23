package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.MantaRayEntity;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.sealife.SeahorseEntity;
import io.github.reiko45.reikosfarming.sealife.SeahorseHotelBlock;
import io.github.reiko45.reikosfarming.sealife.SharkEntity;
import io.github.reiko45.reikosfarming.sealife.WhaleEntity;
import io.github.reiko45.reikosfarming.shellfish.RaftKind;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for whales, sharks, manta rays and seahorses, each in an aquarium of its own (see {@link SeaTank}): a humpback lunging up
 * through krill and feeding the sea, whales coming up to blow and leaping, a sperm whale's ambergris, an orca keeping a friend company,
 * sharks that circle, bite only who they should and keep clear of orcas, a manta ray that lets itself be ridden, seahorses that dance,
 * brood and settle in a Seahorse Hotel, and bait that brings animals in from afar.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeaLifeTests {
    /**
     * For the tests that are over within the tick: their animals never get to notice one another, and a {@link SeaTank}'s settings
     * are back as they were before the next one's filled. A test that waits, even a tick, needs a batch of its own.
     */
    private static final String AT_ONCE = "sea_life";

    private SeaLifeTests() {
    }

    // ---- Whales

    @GameTest(template = YARD, batch = "sea_life_lunge", timeoutTicks = 900, skyAccess = true)
    public static void aHumpbackLungesUpThroughKrillAndTheRaftsGrow(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 10);
        BlockPos raft = helper.absolutePos(new BlockPos(16, 11, 16));
        BlockState mussels = Shellfish.SHELLFISH_RAFT.get().defaultBlockState().setValue(ShellfishRaftBlock.KIND, RaftKind.MUSSEL);
        helper.getLevel().setBlockAndUpdate(raft, mussels);
        WhaleEntity whale = whale(tank, SeaLife.HUMPBACK_WHALE.get(), 6.0, 5.0, 12.0);
        SeaBaitEntity krill = bait(tank, 13.0, 13.0, SeaBaitEntity.Kind.KRILL);
        krill.setServings(WhaleEntity.MOUTHFUL + 2);
        boolean[] gaped = {false};
        helper.onEachTick(() -> gaped[0] |= whale.getAction() == WhaleEntity.Action.LUNGING);
        helper.succeedWhen(() -> {
            helper.assertTrue(whale.lunges() == 1, "the humpback lunges at the krill: " + doing(helper, whale));
            helper.assertTrue(gaped[0], "with its mouth open");
            helper.assertTrue(krill.getServings() == 2, "and takes a mouthful of it: " + krill.getServings());
            helper.assertFalse(whale.isHungry(), "so it's fed");
            helper.assertTrue(helper.getLevel().getBlockState(raft).getValue(ShellfishRaftBlock.STAGE) == 1, "and the mussels on the raft close by come on");
            helper.getLevel().setBlockAndUpdate(raft, Blocks.AIR.defaultBlockState());
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void whatAWhaleLeavesFeedsTheSeagrass(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(new BlockPos(12, 1, 12));
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setBlockAndUpdate(middle.offset(x, 0, z), Blocks.SEAGRASS.defaultBlockState());
            }
        }
        int radius = Config.WHALE_FEEDS_SEA_RADIUS.get();
        try {
            Config.WHALE_FEEDS_SEA_RADIUS.set(0);
            helper.assertTrue(SeaLife.feedSea(level, middle.above(2), RandomSource.create(4L)) == 0, "with the setting off, nothing grows");
            Config.WHALE_FEEDS_SEA_RADIUS.set(6);
            int grown = SeaLife.feedSea(level, middle.above(2), RandomSource.create(4L));
            helper.assertTrue(grown > 8 && grown < 35, "some of the seagrass grows, but not all of it: " + grown);
        } finally {
            Config.WHALE_FEEDS_SEA_RADIUS.set(radius);
        }
        helper.assertTrue(level.getBlockStates(new AABB(middle).inflate(3.0)).anyMatch(state -> state.is(Blocks.TALL_SEAGRASS)), "and stands taller");
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "sea_life_breath", timeoutTicks = 900, skyAccess = true)
    public static void aWhaleComesUpToBlowThenGoesDownAgain(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 10);
        WhaleEntity whale = whale(tank, SeaLife.SPERM_WHALE.get(), 12.0, 3.0, 12.0);
        whale.fed();
        whale.setBreath(0);
        double[] highest = {0.0};
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], helper.relativeVec(whale.position()).y + whale.getBbHeight()));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(whale.blows() >= WhaleEntity.BREATHS, "the whale blows three times: " + whale.blows() + ", " + doing(helper, whale)))
                .thenExecute(() -> helper.assertTrue(highest[0] > tank.top() - 0.2, "with its back out of the water: " + highest[0]))
                .thenWaitUntil(() -> helper.assertTrue(helper.relativeVec(whale.position()).y + whale.getBbHeight() < tank.top() - 2.0,
                        "and goes down again: " + doing(helper, whale)))
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "sea_life_breach", timeoutTicks = 900, skyAccess = true)
    public static void aWhaleLeapsRightOutOfTheWater(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 10);
        WhaleEntity whale = whale(tank, SeaLife.HUMPBACK_WHALE.get(), 12.0, 6.0, 5.0);
        whale.setEager(true);
        double[] highest = {0.0};
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], helper.relativeVec(whale.position()).y));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(whale.breaches() == 1, "the whale leaps: " + doing(helper, whale)))
                .thenWaitUntil(() -> helper.assertTrue(whale.getAction() == WhaleEntity.Action.NONE && whale.isAfloat(), "and comes down again: " + doing(helper, whale)))
                .thenExecute(() -> {
                    helper.assertTrue(highest[0] > tank.top() + 0.5, "all of it was out of the water: " + highest[0]);
                    helper.assertTrue(whale.getHealth() == whale.getMaxHealth(), "and none the worse for it");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "sea_life_ambergris", timeoutTicks = 900, skyAccess = true)
    public static void aSpermWhaleComesToChumAndLeavesAmbergris(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 10);
        WhaleEntity whale = whale(tank, SeaLife.SPERM_WHALE.get(), 5.0, 5.0, 12.0);
        helper.assertFalse(whale.eats(SeaBaitEntity.Kind.KRILL), "a sperm whale has no use for krill");
        bait(tank, 13.0, 12.0, SeaBaitEntity.Kind.CHUM);
        helper.succeedWhen(() -> {
            helper.assertTrue(whale.meals() == 1, "the sperm whale eats the chum: " + doing(helper, whale));
            helper.assertTrue(items(helper, 24.0).stream().anyMatch(item -> item.getItem().is(SeaLife.AMBERGRIS.get())), "and leaves a lump of ambergris");
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "sea_life_squid", timeoutTicks = 900, skyAccess = true)
    public static void aSpermWhaleHuntsSquidButNotOnesWithAName(GameTestHelper helper) {
        // a wild squid is gone at once when the only person there is is far off, such as one that a failed test left behind
        helper.getLevel().players().removeIf(player -> player instanceof FakePlayer);
        SeaTank tank = new SeaTank(helper, 10);
        Entity pet = tank.still(EntityType.SQUID, 10.0, 5.0, 18.0);
        pet.setCustomName(net.minecraft.network.chat.Component.literal("Inky"));
        Entity squid = tank.still(EntityType.SQUID, 17.0, 5.0, 12.0);
        ((net.minecraft.world.entity.Mob) squid).load(withoutPersistence(squid));
        WhaleEntity whale = whale(tank, SeaLife.SPERM_WHALE.get(), 5.0, 5.0, 12.0);
        helper.succeedWhen(() -> {
            helper.assertFalse(squid.isAlive(), "the sperm whale catches the squid: " + doing(helper, whale));
            helper.assertTrue(pet.isAlive(), "but leaves the one with a name alone");
            helper.assertTrue(whale.meals() == 1 && !whale.isHungry(), "and has had enough");
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "sea_life_escort", timeoutTicks = 600, skyAccess = true)
    public static void anOrcaYouHaveFedKeepsYouCompanyAndSpeedsYouUp(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 8);
        Player friend = tank.swimmer(18.0, 6.0, 18.0);
        WhaleEntity orca = whale(tank, SeaLife.ORCA.get(), 6.0, 4.0, 6.0);
        orca.fed();
        ItemStack salmon = new ItemStack(Items.SALMON, 2);
        friend.setItemInHand(InteractionHand.MAIN_HAND, salmon);
        helper.assertFalse(orca.isTrusting(), "a wild orca doesn't know you");
        helper.assertTrue(orca.mobInteract(friend, InteractionHand.MAIN_HAND).consumesAction(), "it takes a fish from the hand");
        helper.assertTrue(orca.isTrusting(), "and knows you now");
        helper.succeedWhen(() -> {
            helper.assertTrue(friend.hasEffect(MobEffects.DOLPHINS_GRACE), "you swim faster with it by you: " + doing(helper, orca));
            helper.assertTrue(orca.distanceTo(friend) < 6.0F, "it keeps you company: " + doing(helper, orca));
            tank.empty();
        });
    }

    // ---- Sharks

    @GameTest(template = YARD, batch = "sea_life_circling", timeoutTicks = 900, skyAccess = true)
    public static void aSharkCirclesASwimmerThenLeavesThem(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        Player swimmer = tank.swimmer(12.0, 6.2, 12.0);
        SharkEntity shark = shark(tank, SeaLife.HAMMERHEAD_SHARK.get(), 5.0, 3.0, 12.0);
        shark.fed();
        float health = swimmer.getHealth();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(shark.getAction() == SharkEntity.Action.CIRCLING, "the shark comes to see who it is: " + doing(helper, shark)))
                .thenWaitUntil(() -> helper.assertTrue(shark.getAction() == SharkEntity.Action.NONE, "and after a few turns it's off again: " + doing(helper, shark)))
                .thenExecute(() -> {
                    helper.assertTrue(shark.circles() == 1 && shark.bites() == 0, "without a bite");
                    helper.assertTrue(swimmer.getHealth() == health, "no one's hurt");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "sea_life_bite", timeoutTicks = 600, skyAccess = true)
    public static void aGreatWhiteBitesASwimmerWhosBadlyHurt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        Player swimmer = tank.swimmer(15.0, 4.0, 12.0);
        swimmer.setHealth(swimmer.getMaxHealth() * 0.45F);
        swimmer.getFoodData().setFoodLevel(10); // too hungry to get better by themselves
        SharkEntity shark = shark(tank, SeaLife.GREAT_WHITE_SHARK.get(), 5.0, 3.0, 12.0);
        shark.fed();
        helper.succeedWhen(() -> {
            helper.assertTrue(shark.bites() >= 1, "the great white bites: " + doing(helper, shark));
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "sea_life_manners")
    public static void sharksKnowWhomToLeaveAlone(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Player swimmer = tank.swimmer(12.0, 2.0, 12.0);
        SharkEntity white = tank.still(SeaLife.GREAT_WHITE_SHARK.get(), 6.0, 2.0, 12.0);
        SharkEntity reef = tank.still(SeaLife.REEF_SHARK.get(), 18.0, 2.0, 12.0);
        boolean bite = Config.SHARKS_BITE.get();
        helper.startSequence()
                .thenIdle(2) // so the swimmer knows they're in the water
                .thenExecute(() -> {
                    helper.assertTrue(swimmer.isInWater(), "somebody's in the water");
                    helper.assertFalse(white.isAfter(swimmer), "a great white leaves a healthy swimmer be");
                    swimmer.setHealth(4.0F);
                    helper.assertTrue(white.isAfter(swimmer), "but not one who's badly hurt");
                    helper.assertFalse(reef.isAfter(swimmer), "a reef shark never bites unasked");
                    try {
                        Config.SHARKS_BITE.set(false);
                        helper.assertFalse(white.isAfter(swimmer), "nor does a great white with the setting off");
                    } finally {
                        Config.SHARKS_BITE.set(bite);
                    }
                    swimmer.getInventory().add(new ItemStack(SeaLife.SHARK_TOOTH_NECKLACE.get()));
                    helper.assertFalse(white.isAfter(swimmer), "a Shark Tooth Necklace keeps it off");
                    swimmer.getInventory().clearContent();
                    reef.hurt(reef.damageSources().playerAttack(swimmer), 1.0F);
                    helper.assertTrue(reef.isAfter(swimmer), "any shark bites back when it's hit");

                    ItemStack chum = new ItemStack(SeaLife.CHUM.get(), 3);
                    swimmer.setItemInHand(InteractionHand.MAIN_HAND, chum);
                    helper.assertTrue(white.mobInteract(swimmer, InteractionHand.MAIN_HAND).consumesAction(), "it takes chum from the hand");
                    helper.assertTrue(white.isTrusting() && !white.isAfter(swimmer), "and leaves you be from then on");
                    helper.assertTrue(teeth(helper) == 1, "shedding a tooth: " + teeth(helper));
                    white.mobInteract(swimmer, InteractionHand.MAIN_HAND);
                    helper.assertTrue(teeth(helper) == 1 && chum.getCount() == 1, "but not another so soon");
                    white.hurt(white.damageSources().playerAttack(swimmer), 1.0F);
                    helper.assertFalse(white.isTrusting(), "and hit it, and that's over");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "sea_life_orca_and_shark", timeoutTicks = 600, skyAccess = true)
    public static void aSharkComesToChumButKeepsClearOfAnOrca(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        SharkEntity shark = shark(tank, SeaLife.REEF_SHARK.get(), 4.0, 3.0, 12.0);
        SeaBaitEntity chum = bait(tank, 12.0, 12.0, SeaBaitEntity.Kind.CHUM);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(chum.getServings() < SeaBaitEntity.HANDFUL || !chum.isAlive(), "the shark feeds on the chum: " + doing(helper, shark)))
                .thenExecute(() -> {
                    chum.discard();
                    tank.still(SeaLife.ORCA.get(), 12.0, 3.0, 12.0);
                })
                .thenWaitUntil(() -> helper.assertTrue(shark.position().distanceTo(helper.absoluteVec(new Vec3(12.0, 3.0, 12.0))) > 8.0,
                        "with an orca about, it's off: " + doing(helper, shark)))
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    // ---- Manta rays

    @GameTest(template = YARD, batch = "sea_life_manta", timeoutTicks = 600, skyAccess = true)
    public static void aMantaRayYouHaveFedLetsYouRide(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        MantaRayEntity manta = tank.put(SeaLife.MANTA_RAY.get(), 5.0, 3.0, 12.0);
        SeaBaitEntity krill = bait(tank, 13.0, 12.0, SeaBaitEntity.Kind.KRILL);
        Player rider = tank.swimmer(20.0, 4.0, 20.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(krill.getServings() < SeaBaitEntity.HANDFUL || !krill.isAlive(), "the manta ray comes to the krill: " + doing(helper, manta)))
                .thenExecute(() -> {
                    helper.assertTrue(manta.mobInteract(rider, InteractionHand.MAIN_HAND).consumesAction() && rider.getVehicle() == null, "a strange one won't be ridden");
                    ItemStack handful = new ItemStack(SeaLife.KRILL.get(), 2);
                    rider.setItemInHand(InteractionHand.MAIN_HAND, handful);
                    manta.mobInteract(rider, InteractionHand.MAIN_HAND);
                    helper.assertTrue(manta.isTrusting() && handful.getCount() == 1, "it takes krill from the hand");
                    rider.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    rider.setAirSupply(100);
                    rider.removeAllEffects();
                    manta.mobInteract(rider, InteractionHand.MAIN_HAND);
                    helper.assertTrue(rider.getVehicle() == manta && manta.getControllingPassenger() == rider, "and then you may ride");
                })
                .thenWaitUntil(() -> helper.assertTrue(rider.hasEffect(MobEffects.WATER_BREATHING), "breathing under water with it"))
                .thenExecute(() -> {
                    rider.stopRiding();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Seahorses

    @GameTest(template = YARD, batch = "sea_life_dawn", timeoutTicks = 2400, skyAccess = true)
    public static void aPairOfSeahorsesDancesAtDawnAndTheFatherHasTheYoung(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, 23200L);
        SeaTank tank = new SeaTank(helper, 5);
        BlockPos hotel = hotel(tank, 12, 12);
        SeahorseEntity male = seahorse(tank, 10.5, 2.0, 12.5, true, SeahorseEntity.Colour.ORANGE);
        SeahorseEntity female = seahorse(tank, 13.8, 2.0, 12.5, false, SeahorseEntity.Colour.VIOLET);
        male.setHome(hotel);
        female.setHome(hotel);
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            seen[0] |= male.getAction() == SeahorseEntity.Action.DANCING && female.getAction() == SeahorseEntity.Action.DANCING;
            seen[1] |= male.isBrooding();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0], "they dance together: " + doing(helper, male) + "; " + doing(helper, female));
            helper.assertTrue(seen[1] && !female.isBrooding(), "and it's the father that carries the eggs");
            List<SeahorseEntity> all = SeahorseHotelBlock.residents(level, hotel);
            long young = all.stream().filter(SeahorseEntity::isBaby).count();
            helper.assertTrue(young >= SeahorseEntity.FEWEST && young <= SeahorseEntity.MOST, "then lets the little ones out: " + young);
            helper.assertTrue(all.size() == young + 2 && male.dances() == 1, "all at home in the hotel, after one dance");
            ShoreYard.setTime(level, before);
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "sea_life_hotel")
    public static void wildSeahorsesSettleInAHotelAndFishTrapsDoBetterForIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SeaTank tank = new SeaTank(helper, 5);
        BlockPos hotel = hotel(tank, 12, 12);
        BlockPos dry = helper.absolutePos(new BlockPos(3, 9, 3));
        level.setBlockAndUpdate(dry, SeaLife.HOTEL.get().defaultBlockState());
        BlockPos trap = hotel.east(4);
        helper.startSequence()
                .thenIdle(1) // points of interest count a tick after they're set down
                .thenExecute(() -> {
                    ShoreYard.assertSays(helper, SeahorseHotelBlock.status(level, dry), "block.reikosfarming.seahorse_hotel.dry", "one out of the water says so");
                    ShoreYard.assertSays(helper, SeahorseHotelBlock.status(level, hotel), "block.reikosfarming.seahorse_hotel.inland", "one in a pond on the plains too");
                    helper.assertFalse(SeahorseHotelBlock.isGoodSpot(level, hotel), "no wild ones come there");
                    tank.biome(Biomes.WARM_OCEAN);
                    helper.assertTrue(SeahorseHotelBlock.isGoodSpot(level, hotel), "but they do in a warm sea");
                    ShoreYard.assertSays(helper, SeahorseHotelBlock.status(level, hotel), "block.reikosfarming.seahorse_hotel.empty", "where it's empty so far");
                    helper.assertTrue(SeaLife.trapPace(level, trap) == 1.0, "an empty hotel does nothing for a Fish Trap");
                    List<SeahorseEntity> pair = SeaLife.arrive(level, hotel, RandomSource.create(8L));
                    helper.assertTrue(pair.size() == 2 && pair.get(0).isMale() != pair.get(1).isMale(), "a pair moves in, one of each");
                    helper.assertTrue(SeaLife.arrive(level, hotel, RandomSource.create(9L)).isEmpty(), "and no more after them");
                    ShoreYard.assertSays(helper, SeahorseHotelBlock.status(level, hotel), "block.reikosfarming.seahorse_hotel.lived_in", "and it says they live there");
                    helper.assertTrue(Math.abs(SeaLife.trapPace(level, trap) - (1.0 - Config.SEAHORSE_TRAP_BONUS.get())) < 1.0E-6, "a Fish Trap by it fills sooner");
                    helper.assertTrue(SeaLife.trapPace(level, hotel.offset(SeaLife.TRAP_REACH + 3, 0, 0)) == 1.0, "but not one further off");
                    level.setBlockAndUpdate(dry, Blocks.AIR.defaultBlockState());
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aSeahorseKeepsItsLooksAndItsEggsInABucketAndWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SeaTank tank = new SeaTank(helper, 3);
        SeahorseEntity father = seahorse(tank, 12.0, 1.5, 12.0, true, SeahorseEntity.Colour.ZEBRA);
        father.startBrood(seahorse(tank, 13.0, 1.5, 12.0, false, SeahorseEntity.Colour.PINK));
        Player player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "seahorse-keeper"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(father.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "a seahorse goes in a bucket");
        ItemStack bucket = player.getMainHandItem();
        helper.assertTrue(bucket.is(SeaLife.SEAHORSE_BUCKET.get()) && !father.isAlive(), "and out of the water");
        SeahorseEntity out = SeaLife.SEAHORSE.get().create(level);
        out.loadFromBucketTag(bucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag());
        helper.assertTrue(out.getColour() == SeahorseEntity.Colour.ZEBRA && out.isMale() && out.isBrooding(), "it comes out as it went in, eggs and all");
        CompoundTag saved = new CompoundTag();
        out.saveWithoutId(saved);
        SeahorseEntity copy = SeaLife.SEAHORSE.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getColour() == SeahorseEntity.Colour.ZEBRA && copy.isMale() && copy.isBrooding(), "and it's the same after a save");

        MantaRayEntity manta = SeaLife.MANTA_RAY.get().create(level);
        manta.setBlack(true);
        manta.setTrusting(true);
        CompoundTag ray = new CompoundTag();
        manta.saveWithoutId(ray);
        MantaRayEntity same = SeaLife.MANTA_RAY.get().create(level);
        same.load(ray);
        helper.assertTrue(same.isBlack() && same.isTrusting(), "a black manta ray stays black, and yours");
        tank.empty();
        helper.succeed();
    }

    // ---- Bait

    @GameTest(template = YARD, batch = "sea_life_bait", skyAccess = true)
    public static void baitBringsInAnimalsFromAfarAndHandfulsGoTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SeaTank tank = new SeaTank(helper, 7);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 over = helper.absoluteVec(new Vec3(3.5, tank.top() + 0.6, 3.5));
        player.moveTo(over.x, over.y, over.z);
        tank.look(player, 4.5, tank.top(), 4.5);
        ItemStack chum = new ItemStack(SeaLife.CHUM.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, chum);
        helper.assertTrue(chum.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "chum is thrown on the water");
        chum.use(level, player, InteractionHand.MAIN_HAND);
        List<SeaBaitEntity> clouds = level.getEntitiesOfClass(SeaBaitEntity.class, helper.getBounds().expandTowards(0.0, 8.0, 0.0));
        helper.assertTrue(clouds.size() == 1 && clouds.getFirst().getKind() == SeaBaitEntity.Kind.CHUM, "two handfuls make one cloud: " + clouds.size());
        helper.assertTrue(clouds.getFirst().getServings() == 2 * SeaBaitEntity.HANDFUL && chum.getCount() == 1, "twice as thick");
        helper.assertTrue(SeaLife.lure(level, clouds.getFirst(), RandomSource.create(1L)) == null, "nothing comes to it on the plains");

        tank.biome(Biomes.WARM_OCEAN);
        RandomSource random = RandomSource.create(11L);
        int came = 0;
        for (int i = 0; i < 40 && came < SeaLife.LURE_CROWD; i++) {
            SeaAnimal animal = SeaLife.lure(level, clouds.getFirst(), random);
            if (animal != null) {
                came++;
                helper.assertTrue(animal.eats(SeaBaitEntity.Kind.CHUM) && animal.getType() != SeaLife.SPERM_WHALE.get(), "what comes likes chum, and there's room for it: " + animal);
                helper.assertTrue(animal.distanceTo(clouds.getFirst()) > SeaLife.LURE_NEAR - 3.0, "it comes from some way off");
            }
        }
        helper.assertTrue(came == SeaLife.LURE_CROWD, "in a warm sea there are takers: " + came);
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(SeaLife.lure(level, clouds.getFirst(), random) == null, "but no more than three");
        }
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void perfumeCharmsVillagersAndTheBottleIsLeft(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack perfume = new ItemStack(SeaLife.PERFUME.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, perfume);
        int puffs = perfume.getMaxDamage();
        ItemStack left = perfume;
        for (int i = 0; i < puffs; i++) {
            helper.assertTrue(left.is(SeaLife.PERFUME.get()), "there's some left after " + i);
            left = left.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject();
        }
        helper.assertTrue(player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE), "villagers take to whoever wears it");
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "and after " + puffs + " puffs it's an empty bottle: " + left);
        helper.succeed();
    }

    // ---- helpers

    private static WhaleEntity whale(SeaTank tank, EntityType<WhaleEntity> type, double x, double y, double z) {
        WhaleEntity whale = tank.put(type, x, y, z);
        whale.setBreath(20000);
        return whale;
    }

    private static SharkEntity shark(SeaTank tank, EntityType<SharkEntity> type, double x, double y, double z) {
        return tank.put(type, x, y, z);
    }

    private static SeahorseEntity seahorse(SeaTank tank, double x, double y, double z, boolean male, SeahorseEntity.Colour colour) {
        SeahorseEntity seahorse = tank.put(SeaLife.SEAHORSE.get(), x, y, z);
        seahorse.setMale(male);
        seahorse.setColour(colour);
        return seahorse;
    }

    /** A handful on the top of the water. */
    private static SeaBaitEntity bait(SeaTank tank, double x, double z, SeaBaitEntity.Kind kind) {
        return SeaBaitEntity.scatter(tank.level, tank.helper.absoluteVec(new Vec3(x, tank.top() - 0.1, z)), kind);
    }

    private static BlockPos hotel(SeaTank tank, int x, int z) {
        BlockPos pos = tank.helper.absolutePos(new BlockPos(x, 1, z));
        tank.level.setBlockAndUpdate(pos, SeaLife.HOTEL.get().defaultBlockState().setValue(SeahorseHotelBlock.WATERLOGGED, true));
        return pos;
    }

    private static List<ItemEntity> items(GameTestHelper helper, double height) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().expandTowards(0.0, height, 0.0));
    }

    private static int teeth(GameTestHelper helper) {
        return items(helper, 8.0).stream().filter(item -> item.getItem().is(SeaLife.SHARK_TOOTH.get())).mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** A wild one, for the tests that need something a whale may eat. */
    private static CompoundTag withoutPersistence(Entity mob) {
        CompoundTag tag = new CompoundTag();
        mob.saveWithoutId(tag);
        tag.putBoolean("PersistenceRequired", false);
        return tag;
    }

    private static String doing(GameTestHelper helper, SeaAnimal animal) {
        return (animal.isHungry() ? "hungry, " : "") + animal.meals() + " meals, " + AnimalWatch.whatItIsDoing(helper, animal);
    }
}
