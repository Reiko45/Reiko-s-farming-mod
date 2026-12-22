package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.put;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.reef.ConchItem;
import io.github.reiko45.reikosfarming.reef.FindsBlock;
import io.github.reiko45.reikosfarming.reef.FindsBlockEntity;
import io.github.reiko45.reikosfarming.reef.HermitCrabEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishBucketItem;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishLampBlock;
import io.github.reiko45.reikosfarming.reef.OctopusEntity;
import io.github.reiko45.reikosfarming.reef.OctopusPotBlock;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.reef.ShellWindChimeBlock;
import io.github.reiko45.reikosfarming.reef.ShellWindChimeBlockEntity;
import io.github.reiko45.reikosfarming.reef.StarfishEntity;
import io.github.reiko45.reikosfarming.reef.StingrayEntity;
import io.github.reiko45.reikosfarming.reef.TidePoolBlock;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for octopuses, jellyfish, stingrays, starfish and hermit crabs, and for what goes with them: an octopus at home in its pot,
 * changing colour and squirting ink; jellyfish that sting and light a lamp; a stingray under the sand; starfish on the wall, with an arm
 * short; hermit crabs moving house; what the tide leaves in a pool; the conch, the wind chime and the poison arrows.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReefTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "reef";
    private static long timeBefore;

    private ReefTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theyreFoundOnReefsAndBeaches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(ReefLife.OCTOPUS.get(), ReefLife.STINGRAY.get(), ReefLife.JELLYFISH.get(), ReefLife.STARFISH.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.WARM_OCEAN), type + " on a coral reef");
            helper.assertFalse(turnsUpIn(level, type, Biomes.RIVER), "but no " + type + " in a river");
        }
        helper.assertTrue(turnsUpIn(level, ReefLife.JELLYFISH.get(), Biomes.FROZEN_OCEAN), "jellyfish don't mind the cold");
        helper.assertTrue(turnsUpIn(level, ReefLife.HERMIT_CRAB.get(), Biomes.BEACH), "hermit crabs live on the beach");
        helper.assertFalse(turnsUpIn(level, ReefLife.HERMIT_CRAB.get(), Biomes.DESERT), "and not on just any sand");
        helper.succeed();
    }

    // ---- Octopuses

    @GameTest(template = YARD, batch = "reef_octopus_pot", timeoutTicks = 3600, skyAccess = true)
    public static void anOctopusMovesIntoAPotAndLeavesYouWhatItFinds(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 6);
        Settings settings = new Settings().hold(Config.OCTOPUS_FIND_CHANCE, 1.0).hold(Config.OCTOPUS_POT_CHANCE, 0.0);
        BlockPos pot = pot(tank, 12, 12);
        OctopusEntity octopus = tank.put(ReefLife.OCTOPUS.get(), 7.0, 3.0, 7.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(octopus.getAction() == OctopusEntity.Action.DENNED && octopus.isIn(), "it moves into the pot: " + doing(helper, octopus)))
                .thenExecute(() -> {
                    ShoreYard.assertSays(helper, OctopusPotBlock.look(helper.getLevel(), pot), "block.reikosfarming.octopus_pot.in", "you can see it's in");
                    octopus.setRestless();
                })
                .thenWaitUntil(() -> helper.assertTrue(octopus.trips() == 1, "it goes out and comes home again: " + doing(helper, octopus)))
                .thenWaitUntil(() -> helper.assertTrue(octopus.isIn(), "down into its pot: " + doing(helper, octopus)))
                .thenExecute(() -> {
                    FindsBlockEntity finds = (FindsBlockEntity) helper.getLevel().getBlockEntity(pot);
                    helper.assertTrue(finds.count() >= 1, "with something for you");
                    helper.assertTrue(octopus.getHealth() == octopus.getMaxHealth(), "and the walls of the pot don't hurt it");
                    Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 11.0));
                    BlockState state = helper.getLevel().getBlockState(pot);
                    helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), pot) == 5 * finds.count(), "a comparator sees how much");
                    state.useWithoutItem(helper.getLevel(), player, hit(pot));
                    helper.assertTrue(finds.count() == 0 && !player.getInventory().isEmpty(), "an empty hand takes it out");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aPotInTheSeaDrawsAnOctopus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos dry = helper.absolutePos(new BlockPos(12, 1, 12));
        level.setBlockAndUpdate(dry, ReefLife.OCTOPUS_POT.get().defaultBlockState());
        ShoreYard.assertSays(helper, OctopusPotBlock.look(level, dry), "block.reikosfarming.octopus_pot.dry", "no one lives in a pot on dry land");
        SeaTank tank = new SeaTank(helper, 5);
        BlockPos pot = pot(tank, 12, 12);
        ShoreYard.assertSays(helper, OctopusPotBlock.look(level, pot), "block.reikosfarming.octopus_pot.inland", "nor in one in a pond");
        helper.assertFalse(OctopusPotBlock.isGoodSpot(level, pot), "it's no use there");
        tank.biome(Biomes.LUKEWARM_OCEAN);
        helper.assertTrue(OctopusPotBlock.isGoodSpot(level, pot), "in the sea it is");
        ShoreYard.assertSays(helper, OctopusPotBlock.look(level, pot), "block.reikosfarming.octopus_pot.empty", "there it's only a matter of time");
        OctopusEntity octopus = ReefLife.octopusArrives(level, pot, RandomSource.create(3L));
        helper.assertTrue(octopus != null && pot.equals(octopus.getHome()), "one comes, and it's home");
        helper.assertTrue(ReefLife.octopusArrives(level, pot, RandomSource.create(4L)) == null, "there's only room for the one");
        ShoreYard.assertSays(helper, OctopusPotBlock.look(level, pot), "block.reikosfarming.octopus_pot.out", "it isn't in just yet");
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void anOctopusGoesTheColourOfWhateverItsOn(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        ServerLevel level = helper.getLevel();
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(6, 1, 6)), Blocks.BRAIN_CORAL_BLOCK.defaultBlockState());
        OctopusEntity onSand = tank.still(ReefLife.OCTOPUS.get(), 12.5, 1.0, 12.5);
        OctopusEntity onCoral = tank.still(ReefLife.OCTOPUS.get(), 6.5, 2.0, 6.5);
        helper.assertTrue(onSand.colourOfPlace() == Blocks.SAND.defaultMapColor().col, "sand on sand");
        helper.assertTrue(onCoral.colourOfPlace() == Blocks.BRAIN_CORAL_BLOCK.defaultMapColor().col, "pink on pink coral");
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "reef_ink", timeoutTicks = 100)
    public static void aFrightenedOctopusSquirtsInk(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.OCTOPUS_INK, false);
        OctopusEntity octopus = tank.still(ReefLife.OCTOPUS.get(), 12.0, 1.5, 12.0);
        octopus.setTrusting(true);
        Player player = tank.swimmer(13.5, 1.5, 12.0);
        helper.startSequence()
                .thenIdle(3) // till it's noticed it's in the water
                .thenExecute(() -> {
                    octopus.hurt(octopus.damageSources().playerAttack(player), 0.5F);
                    helper.assertTrue(octopus.clouds() == 1 && !octopus.isTrusting(), "a cloud of ink, and it won't forget who did it");
                    helper.assertFalse(player.hasEffect(MobEffects.BLINDNESS), "with the setting off, you can see through it");
                    settings.back();
                    octopus.ink();
                    helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "with it on, you can't see a thing");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Jellyfish

    @GameTest(template = YARD, batch = "reef_jellyfish", timeoutTicks = 200)
    public static void jellyfishStingEachInTheirOwnWay(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        Settings settings = new Settings().hold(Config.JELLYFISH_STING, false);
        Mob one = tank.still(EntityType.VILLAGER, 5.0, 2.0, 5.0);
        Mob other = tank.still(EntityType.VILLAGER, 5.0, 2.0, 19.0);
        JellyfishEntity moon = jellyfish(tank, 19.0, 2.0, 5.0, JellyfishEntity.Kind.MOON);
        JellyfishEntity mane = jellyfish(tank, 19.0, 2.0, 19.0, JellyfishEntity.Kind.LIONS_MANE);
        moon.sting(one);
        helper.assertTrue(one.getHealth() == one.getMaxHealth() && one.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "you'd hardly feel a moon jelly");
        mane.sting(other);
        helper.assertTrue(other.getHealth() < other.getMaxHealth() && other.hasEffect(MobEffects.POISON), "a lion's mane is another matter");
        Player swimmer = tank.swimmer(12.0, 2.0, 12.0);
        JellyfishEntity nettle = jellyfish(tank, 12.0, 2.2, 12.0, JellyfishEntity.Kind.SEA_NETTLE);
        helper.startSequence()
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertTrue(mane.getBbWidth() > moon.getBbWidth() * 1.5F, "a lion's mane is by far the bigger");
                    helper.assertTrue(nettle.stings() == 0 && swimmer.getHealth() == swimmer.getMaxHealth(), "with the setting off, they don't sting");
                    settings.back();
                })
                .thenWaitUntil(() -> {
                    nettle.setPos(swimmer.position().add(0.0, 0.2, 0.0)); // it drifts off
                    helper.assertTrue(nettle.stings() >= 1 && swimmer.hasEffect(MobEffects.POISON), "with it on, you're stung if you touch one");
                })
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "reef_drifting", timeoutTicks = 1500, skyAccess = true)
    public static void jellyfishDriftUpAndDownInTheWater(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 7);
        JellyfishEntity jellyfish = jellyfish(tank, 12.0, 3.0, 12.0, JellyfishEntity.Kind.MOON);
        double[] height = {99.0, 0.0};
        helper.onEachTick(() -> {
            double y = helper.relativeVec(jellyfish.position()).y;
            height[0] = Math.min(height[0], y);
            height[1] = Math.max(height[1], y);
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(height[1] - height[0] > 2.0, "it goes up and down: from " + height[0] + " to " + height[1]))
                .thenExecute(() -> {
                    helper.assertTrue(height[1] + jellyfish.getBbHeight() < tank.top() + 0.2, "never out of the water: " + height[1]);
                    helper.assertTrue(jellyfish.isAlive() && jellyfish.isInWater(), "and is none the worse for it");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aJellyfishGoesFromTheSeaIntoALampAndBack(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        ServerLevel level = helper.getLevel();
        Player player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("jellyfish".getBytes()), "jellyfish"));
        JellyfishEntity jellyfish = jellyfish(tank, 12.0, 1.5, 12.0, JellyfishEntity.Kind.CRYSTAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(jellyfish.interact(player, InteractionHand.MAIN_HAND).consumesAction() && jellyfish.isRemoved(), "it's scooped up in a bucket");
        ItemStack bucket = player.getMainHandItem();
        helper.assertTrue(bucket.is(ReefLife.JELLYFISH_BUCKET.get()) && JellyfishBucketItem.kindIn(bucket) == JellyfishEntity.Kind.CRYSTAL, "a crystal jelly in it: " + bucket);
        tank.empty();

        BlockPos lamp = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(lamp, ReefLife.JELLYFISH_LAMP.get().defaultBlockState());
        helper.assertTrue(level.getBlockState(lamp).getLightEmission(level, lamp) == 0, "an empty lamp's dark");
        level.getBlockState(lamp).useItemOn(bucket, level, player, InteractionHand.MAIN_HAND, hit(lamp));
        BlockState lit = level.getBlockState(lamp);
        helper.assertTrue(lit.getValue(JellyfishLampBlock.GUEST) == JellyfishLampBlock.Guest.CRYSTAL && lit.getLightEmission(level, lamp) == 15, "it lights up with the jellyfish in it");
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "and the bucket's empty");
        List<ItemStack> drops = Block.getDrops(lit, level, lamp, null);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().get(DataComponents.BLOCK_STATE).get(JellyfishLampBlock.GUEST) == JellyfishLampBlock.Guest.CRYSTAL,
                "broken, it keeps its jellyfish: " + drops);
        ItemStack moon = JellyfishBucketItem.of(JellyfishEntity.Kind.MOON);
        player.setItemInHand(InteractionHand.MAIN_HAND, moon);
        lit.useItemOn(moon, level, player, InteractionHand.MAIN_HAND, hit(lamp));
        helper.assertTrue(level.getBlockState(lamp) == lit && player.getMainHandItem() == moon, "there's no room for two");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        lit.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit(lamp));
        helper.assertTrue(level.getBlockState(lamp).getValue(JellyfishLampBlock.GUEST) == JellyfishLampBlock.Guest.EMPTY
                && JellyfishBucketItem.kindIn(player.getMainHandItem()) == JellyfishEntity.Kind.CRYSTAL, "and a bucket takes it out again");
        player.getInventory().clearContent();
        level.setBlockAndUpdate(lamp, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    // ---- Stingrays

    @GameTest(template = YARD, batch = "reef_stingray_buried", timeoutTicks = 900, skyAccess = true)
    public static void aStingrayBuriesItselfAndStingsWhoeverTreadsOnIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        StingrayEntity ray = tank.put(ReefLife.STINGRAY.get(), 12.0, 2.5, 12.0);
        ray.fed();
        ray.setTired();
        Player[] careless = {null};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ray.isBuried() && helper.relativeVec(ray.position()).y < 1.2, "it settles into the sand: " + doing(helper, ray)))
                .thenExecute(() -> {
                    Player careful = HighAndDryYard.playerAt(helper, helper.relativeVec(ray.position()));
                    careful.setShiftKeyDown(true);
                    ray.treadOn(careful);
                    helper.assertTrue(ray.stings() == 0 && !careful.hasEffect(MobEffects.POISON) && !ray.isBuried(), "shuffle your feet, and it's off without stinging");
                    ray.setAction(StingrayEntity.Action.NONE);
                    ray.setTired();
                })
                .thenWaitUntil(() -> helper.assertTrue(ray.isBuried() && helper.relativeVec(ray.position()).y < 1.2, "it settles down again: " + doing(helper, ray)))
                .thenExecute(() -> {
                    Vec3 at = helper.relativeVec(ray.position());
                    careless[0] = tank.swimmer(at.x, at.y + 0.1, at.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(ray.stings() == 1 && careless[0].hasEffect(MobEffects.POISON), "tread on it, and you're stung: " + doing(helper, ray)))
                .thenExecute(() -> {
                    helper.assertFalse(ray.isBuried(), "and it's off");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "reef_stingray_digs", timeoutTicks = 900, skyAccess = true)
    public static void aHungryStingrayTurnsUpShells(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.STINGRAY_SPINE_CHANCE, 0.0);
        StingrayEntity ray = tank.put(ReefLife.STINGRAY.get(), 12.0, 2.5, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ray.digs() == 1 && !ray.isHungry(), "it digs shellfish out of the sand: " + doing(helper, ray)))
                .thenExecute(() -> {
                    helper.assertFalse(ray.newDay(), "it doesn't shed its spine every day");
                    settings.hold(Config.STINGRAY_SPINE_CHANCE, 1.0);
                    helper.assertTrue(ray.newDay() && lying(helper, ReefLife.STINGRAY_SPINE.get(), 8.0) == 1, "but some days it does");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "reef_conch", timeoutTicks = 600, skyAccess = true)
    public static void aConchCallsTheAnimalsThatKnowYou(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        StingrayEntity friend = tank.put(ReefLife.STINGRAY.get(), 4.0, 2.0, 4.0);
        friend.fed();
        friend.setTrusting(true);
        StingrayEntity stranger = tank.put(ReefLife.STINGRAY.get(), 20.0, 2.0, 4.0);
        stranger.fed();
        Player player = tank.swimmer(12.0, 3.0, 20.0);
        List<SeaAnimal> coming = ConchItem.blow(helper.getLevel(), player);
        helper.assertTrue(coming.contains(friend) && !coming.contains(stranger), "one that knows you comes, and one that doesn't goes its own way");
        helper.succeedWhen(() -> {
            helper.assertTrue(friend.isComing() && friend.distanceTo(player) < 5.0F, "all the way to you: " + doing(helper, friend));
            helper.assertFalse(stranger.isComing(), "and only the one");
            tank.empty();
        });
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void aSpineMakesEightArrowsPoisonous(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ItemStack> grid = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            grid.add(new ItemStack(slot == 4 ? ReefLife.STINGRAY_SPINE.get() : Items.ARROW));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ItemStack arrows = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(arrows.is(Items.TIPPED_ARROW) && arrows.getCount() == 8, "eight tipped arrows: " + arrows);
        boolean[] poison = {false};
        arrows.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).forEachEffect(effect -> poison[0] |= effect.is(MobEffects.POISON));
        helper.assertTrue(poison[0], "with poison on them");
        helper.succeed();
    }

    // ---- Starfish

    @GameTest(template = YARD, batch = "reef_starfish", timeoutTicks = 800)
    public static void aStarfishHoldsOnToAWallAndGrowsItsArmBack(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        Settings settings = new Settings().hold(Config.STARFISH_ARM_TIME, 200);
        ServerLevel level = helper.getLevel();
        BlockPos rock = new BlockPos(12, 3, 12);
        helper.setBlock(rock, Blocks.STONE);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 9.5));
        ItemStack stack = new ItemStack(ReefLife.starfishItem(StarfishEntity.Colour.BLUE), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = helper.absolutePos(rock);
        stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(at).add(0.45, 0.0, -0.5), Direction.NORTH, at, false)));
        List<StarfishEntity> there = level.getEntitiesOfClass(StarfishEntity.class, helper.getBounds());
        helper.assertTrue(there.size() == 1 && stack.getCount() == 1, "one of them's on the wall");
        StarfishEntity starfish = there.getFirst();
        Vec3 put = starfish.position();
        helper.assertTrue(starfish.getColour() == StarfishEntity.Colour.BLUE && starfish.getFace() == Direction.SOUTH, "a blue one, holding on to the rock behind it");
        starfish.hurt(starfish.damageSources().generic(), 1.0F);
        helper.assertTrue(starfish.arms() == 4, "hit it, and it lets go of an arm");
        starfish.heal(4.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(starfish.arms() == 5, "which grows back: " + starfish.arms()))
                .thenExecute(() -> {
                    helper.assertTrue(starfish.position().distanceTo(put) < 0.01, "out of the water it stays where it's put");
                    helper.assertTrue(starfish.getHealth() == starfish.getMaxHealth(), "and it can breathe with its back to a wall: " + starfish.getHealth());
                    starfish.setArms(0b00111);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    starfish.interact(player, InteractionHand.MAIN_HAND);
                    ItemStack picked = player.getMainHandItem();
                    helper.assertTrue(picked.is(ReefLife.starfishItem(StarfishEntity.Colour.BLUE)) && starfish.isRemoved(), "an empty hand picks it off");
                    picked.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, picked, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false)));
                    StarfishEntity again = level.getEntitiesOfClass(StarfishEntity.class, helper.getBounds()).getFirst();
                    helper.assertTrue(again.arms() == 3 && again.getFace() == Direction.DOWN, "and it has as many arms when it's put down again: " + again.arms());
                    helper.setBlock(rock, Blocks.AIR);
                })
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(StarfishEntity.class, helper.getBounds()).stream()
                        .allMatch(one -> Math.abs(helper.relativeVec(one.position()).y - 2.0) < 0.05), "take the rock away, and it drops to the sand"))
                .thenExecute(() -> {
                    settings.back();
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Hermit crabs

    @GameTest(template = YARD, batch = "reef_crab_shell", timeoutTicks = 600)
    public static void aHermitCrabMovesIntoABetterShellAndTheNextIntoIts(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        HermitCrabEntity big = crab(helper, 9.5, 12.5, 3, HermitCrabEntity.Shell.WHELK);
        HermitCrabEntity small = crab(helper, 15.5, 14.5, 2, HermitCrabEntity.Shell.TURBAN);
        helper.assertFalse(small.isBetter(HermitCrabEntity.Shell.CONCH), "a conch is no use to a small one");
        Vec3 at = helper.absoluteVec(new Vec3(12.5, 2.1, 12.5));
        helper.getLevel().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(ReefLife.MOON_SHELL.get()), 0.0, 0.0, 0.0));
        helper.succeedWhen(() -> {
            helper.assertTrue(big.getShell() == HermitCrabEntity.Shell.MOON && big.moves() == 1, "the big one moves into the bigger shell: " + doing(helper, big));
            helper.assertTrue(small.getShell() == HermitCrabEntity.Shell.WHELK || small.getShell() == HermitCrabEntity.Shell.MOON, "and the small one into the one that's left: " + doing(helper, small));
            helper.assertTrue(lying(helper, ReefLife.TURBAN_SHELL.get(), 2.0) == 1, "which leaves the smallest over");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "reef_crab_crumbs", timeoutTicks = 600)
    public static void aHermitCrabClearsUpAndHidesInItsShell(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        HermitCrabEntity crab = crab(helper, 9.5, 12.5, 2, HermitCrabEntity.Shell.WHELK);
        crab.hide(20);
        helper.assertTrue(crab.isHiding(), "it's in its shell");
        crab.hurt(crab.damageSources().playerAttack(HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 9.5))), 4.0F);
        helper.assertTrue(crab.getHealth() > crab.getMaxHealth() - 1.0F, "where next to nothing can hurt it: " + crab.getHealth());
        Vec3 at = helper.absoluteVec(new Vec3(12.5, 2.1, 12.5));
        net.minecraft.world.entity.item.ItemEntity bread = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.BREAD, 3), 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(bread);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bread.getItem().getCount() == 2, "it comes out again, and has a piece of the bread: " + doing(helper, crab)))
                .thenExecute(() -> {
                    helper.assertFalse(crab.isHiding(), "with its shell open");
                    for (int meal = 1; meal < HermitCrabEntity.MEALS_TO_GROW; meal++) {
                        helper.assertTrue(crab.getSize() == 2, "it's no bigger yet");
                        crab.feed(new ItemStack(Items.BREAD));
                    }
                    helper.assertTrue(crab.getSize() == 3, "but it grows on it");
                    Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 9.5));
                    ItemStack shell = new ItemStack(ReefLife.MOON_SHELL.get());
                    player.setItemInHand(InteractionHand.MAIN_HAND, shell);
                    crab.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(crab.getShell() == HermitCrabEntity.Shell.MOON && crab.isTrusting(), "and takes a bigger shell from your hand");
                    helper.assertTrue(player.getInventory().contains(new ItemStack(ReefLife.WHELK_SHELL.get())), "for its old one");
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Tide pools

    @GameTest(template = YARD, batch = "reef_tide_pool", timeoutTicks = 200, skyAccess = true)
    public static void theTideFillsAPoolAndThingsComeToLiveInIt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        ServerLevel level = helper.getLevel();
        Settings settings = new Settings().hold(Config.TIDE_POOL_FIND_CHANCE, 1.0).hold(Config.TIDE_POOL_ARRIVAL_CHANCE, 0.0);
        BlockPos pool = helper.absolutePos(new BlockPos(12, 1, 12));
        BlockState dry = ReefLife.TIDE_POOL.get().defaultBlockState();
        level.setBlockAndUpdate(pool, dry);
        level.setBlockAndUpdate(pool.east(), dry);
        helper.assertTrue(level.getBlockState(pool).getValue(TidePoolBlock.EAST) && !level.getBlockState(pool).getValue(TidePoolBlock.NORTH), "two side by side are one pool");
        ShoreYard.assertSays(helper, TidePoolBlock.look(level, pool), "block.reikosfarming.tide_pool.inland", "there's no tide on the plains");
        Runnable inland = ColdAndSaltYard.biome(helper, Biomes.BEACH, 8);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(TidePoolBlock.isGoodSpot(level, pool), "it's a beach now"))
                .thenExecute(() -> {
                    RandomSource random = RandomSource.create(11L);
                    helper.assertTrue(TidePoolBlock.arrive(level, pool, random) == null, "nothing comes to live in a dry one");
                    List<ItemStack> left = TidePoolBlock.tide(level, pool, random);
                    BlockState full = level.getBlockState(pool);
                    helper.assertTrue(full.getValue(FindsBlock.WATERLOGGED) && !left.isEmpty() && full.getValue(FindsBlock.FINDS) >= 1, "the tide fills it, and leaves something: " + left);
                    IItemHandler hopper = level.getCapability(Capabilities.ItemHandler.BLOCK, pool, Direction.DOWN);
                    helper.assertTrue(hopper != null && !hopper.extractItem(0, 64, false).isEmpty(), "a hopper can have it");
                    helper.assertFalse(hopper.insertItem(0, new ItemStack(Items.DIRT), true).isEmpty(), "but puts nothing in");
                    for (int i = 0; i < TidePoolBlock.CROWD; i++) {
                        helper.assertTrue(TidePoolBlock.arrive(level, pool, random) != null, "starfish and hermit crabs come to it");
                    }
                    helper.assertTrue(TidePoolBlock.arrive(level, pool, random) == null, "till it's crowded");
                    ((FindsBlockEntity) level.getBlockEntity(pool)).empty();
                    ShoreYard.assertSays(helper, TidePoolBlock.look(level, pool), "block.reikosfarming.tide_pool.lived_in", "and it says so");
                    settings.back();
                    inland.run();
                    level.setBlockAndUpdate(pool, Blocks.SAND.defaultBlockState());
                    level.setBlockAndUpdate(pool.east(), Blocks.SAND.defaultBlockState());
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    /** The world the tests run in is flat, two blocks over its sea: so that's where the beach is laid for this one. */
    @GameTest(template = YARD, batch = "reef_tide_pools_laid", timeoutTicks = 100)
    public static void tidePoolsLieInRockAndSandByTheSea(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(new BlockPos(12, 0, 12)).atY(level.getSeaLevel() + 2);
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-9, -2, -9), middle.offset(9, 3, 9))) {
            before.put(pos.immutable(), level.getBlockState(pos));
            int up = pos.getY() - middle.getY();
            level.setBlock(pos, (up > 0 ? Blocks.AIR : up == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.assertFalse(lay(level, middle, 1L), "there are none in a meadow");
        BlockPos.betweenClosed(middle.offset(-9, 0, -9), middle.offset(9, 0, 9)).forEach(pos -> level.setBlock(pos, Blocks.SAND.defaultBlockState(), Block.UPDATE_CLIENTS));
        helper.assertTrue(lay(level, middle, 1L), "but on a beach there are");
        List<BlockPos> pools = BlockPos.betweenClosedStream(middle.offset(-9, -2, -9), middle.offset(9, 3, 9)).map(BlockPos::immutable)
                .filter(pos -> level.getBlockState(pos).is(ReefLife.TIDE_POOL.get())).toList();
        helper.assertTrue(pools.size() >= 3 && pools.size() <= 8, "a few blocks of them: " + pools.size());
        for (BlockPos pos : pools) {
            BlockState state = level.getBlockState(pos);
            helper.assertTrue(pos.getY() == middle.getY() && state.getValue(FindsBlock.WATERLOGGED), "level with the sand, and full");
            helper.assertTrue(TidePoolBlock.joined(state, level, pos) == state, "and all one pool");
        }
        helper.assertFalse(lay(level, middle.above(20), 1L), "there are none up a mountain");
        level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(middle).inflate(12.0), mob -> mob instanceof StarfishEntity || mob instanceof HermitCrabEntity).forEach(Mob::discard);
        before.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    private static boolean lay(ServerLevel level, BlockPos ground, long seed) {
        return ReefLife.TIDE_POOL_FEATURE.get().place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(), RandomSource.create(seed), ground.above());
    }

    // ---- The wind chime

    @GameTest(template = YARD, batch = "reef_chime")
    public static void aShellWindChimeKnowsWhenRainsComing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        int clear = weather.getClearWeatherTime();
        int rain = weather.getRainTime();
        GameRules.BooleanValue cycle = level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        boolean cycles = cycle.get();
        try {
            cycle.set(true, level.getServer());
            HighAndDryYard.weather(level, 0, ShellWindChimeBlock.NOTICE * 2);
            helper.assertTrue(ShellWindChimeBlock.restlessness(level) == 0.0F, "it's still on a fine day");
            HighAndDryYard.weather(level, 0, ShellWindChimeBlock.NOTICE / 4);
            float soon = ShellWindChimeBlock.restlessness(level);
            helper.assertTrue(soon > 0.7F && soon < 0.8F, "and restless when it's going to rain: " + soon);
            helper.assertTrue(ShellWindChimeBlockEntity.nextIn(soon, 0.5F) < ShellWindChimeBlockEntity.nextIn(0.0F, 0.5F) / 2, "so it chimes a good deal oftener");
        } finally {
            HighAndDryYard.weather(level, clear, rain);
            cycle.set(cycles, level.getServer());
        }
        BlockPos chime = new BlockPos(12, 2, 12);
        helper.setBlock(chime.above(), Blocks.OAK_PLANKS);
        helper.setBlock(chime, ReefLife.SHELL_WIND_CHIME.get());
        helper.assertBlockPresent(ReefLife.SHELL_WIND_CHIME.get(), chime);
        helper.setBlock(chime.above(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, chime);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static BlockPos pot(SeaTank tank, int x, int z) {
        BlockPos pos = tank.helper.absolutePos(new BlockPos(x, 1, z));
        tank.level.setBlockAndUpdate(pos, ReefLife.OCTOPUS_POT.get().defaultBlockState().setValue(FindsBlock.WATERLOGGED, true));
        return pos;
    }

    private static JellyfishEntity jellyfish(SeaTank tank, double x, double y, double z, JellyfishEntity.Kind kind) {
        JellyfishEntity jellyfish = tank.put(ReefLife.JELLYFISH.get(), x, y, z);
        jellyfish.setKind(kind);
        return jellyfish;
    }

    /** One on the sand that isn't shy of the test. */
    private static HermitCrabEntity crab(GameTestHelper helper, double x, double z, int size, HermitCrabEntity.Shell shell) {
        HermitCrabEntity crab = put(helper, ReefLife.HERMIT_CRAB.get(), x, 2.0, z, false);
        crab.setSize(size);
        crab.setShell(shell);
        return crab;
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }

    private static String doing(GameTestHelper helper, Mob mob) {
        return AnimalWatch.whatItIsDoing(helper, mob);
    }
}
