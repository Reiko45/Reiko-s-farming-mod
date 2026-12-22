package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.RiverTests.use;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.AnglerCapItem;
import io.github.reiko45.reikosfarming.deepsea.AnglerfishEntity;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.GiantSquidEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterBuoyBlock;
import io.github.reiko45.reikosfarming.deepsea.LobsterEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterItem;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotBlock;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotBlockEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotItem;
import io.github.reiko45.reikosfarming.deepsea.MorayDenBlock;
import io.github.reiko45.reikosfarming.deepsea.MorayEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.sealife.WhaleEntity;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Tests for the animals of the deep sea and what goes with them: an anglerfish and her light, which shears take off her and which you can wear
 * yourself; a giant squid that turns on whoever hurts it, and the whale that eats it; a moray in its den; and lobsters, in the hand, under the
 * sea and in a pot on the end of a rope.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeepSeaTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "deepsea";
    private static final String BY_DAY = "deepsea_moray";
    private static long timeBefore;

    private DeepSeaTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = BY_DAY)
    public static void morayByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = BY_DAY)
    public static void afterTheMoray(ServerLevel level) {
        afterTheDay(level);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theyreFoundInTheRightSeas(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(DeepSea.ANGLERFISH.get(), DeepSea.GIANT_SQUID.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.DEEP_OCEAN) && turnsUpIn(level, type, Biomes.DEEP_FROZEN_OCEAN), type + " in the deep ocean");
            helper.assertFalse(turnsUpIn(level, type, Biomes.OCEAN), "but no " + type + " in the shallows");
        }
        helper.assertTrue(turnsUpIn(level, DeepSea.MORAY.get(), Biomes.WARM_OCEAN) && !turnsUpIn(level, DeepSea.MORAY.get(), Biomes.COLD_OCEAN), "morays like it warm");
        helper.assertTrue(turnsUpIn(level, DeepSea.LOBSTER.get(), Biomes.COLD_OCEAN) && turnsUpIn(level, DeepSea.LOBSTER.get(), Biomes.WARM_OCEAN), "lobsters live in every sea");
        helper.assertFalse(turnsUpIn(level, DeepSea.LOBSTER.get(), Biomes.RIVER), "but in no river");
        helper.succeed();
    }

    // ---- Anglerfish

    @GameTest(template = YARD, batch = "deepsea_angler_lure", timeoutTicks = 2400, skyAccess = true)
    public static void anAnglerfishsLightDrawsHerDinner(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        AnglerfishEntity angler = tank.put(DeepSea.ANGLERFISH.get(), 12.0, 2.0, 12.0);
        Cod cod = tank.put(EntityType.COD, 16.0, 3.0, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(angler.snaps() == 1, "a fish comes to look at it: " + doing(helper, angler) + ", the cod " + doing(helper, cod)))
                .thenExecute(() -> {
                    helper.assertTrue(cod.isRemoved() && !angler.isHungry(), "and that's the end of it");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_angler_shears", timeoutTicks = 500, skyAccess = true)
    public static void shearsTakeHerLightAndItGrowsBack(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.GLOWING_LURE_TIME, 60).hold(Config.ANGLERFISH_MATE_CHANCE, 1.0);
        ServerLevel level = helper.getLevel();
        AnglerfishEntity angler = tank.still(DeepSea.ANGLERFISH.get(), 12.0, 2.0, 12.0);
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "angler-shears-test"));
        player.setPos(helper.absoluteVec(new Vec3(12.0, 2.0, 10.0)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(angler, InteractionHand.MAIN_HAND);
        helper.assertTrue(!angler.hasLure() && lying(helper, DeepSea.GLOWING_LURE.get(), 8.0) == 1, "it comes off with a snip");
        player.interactOn(angler, InteractionHand.MAIN_HAND);
        helper.assertTrue(lying(helper, DeepSea.GLOWING_LURE.get(), 8.0) == 1, "once");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(angler.hasLure(), "and in time it's back"))
                .thenExecute(() -> {
                    ItemStack fish = new ItemStack(Items.COD, 2);
                    player.setItemInHand(InteractionHand.MAIN_HAND, fish);
                    angler.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(fish.getCount() == 1 && angler.isTrusting() && angler.hasMate(), "a fish, and before long there's a little mate on her side");
                    angler.interact(player, InteractionHand.MAIN_HAND);
                    long young = level.getEntitiesOfClass(AnglerfishEntity.class, helper.getBounds(), AnglerfishEntity::isBaby).size();
                    helper.assertTrue(young >= 1 && young <= 3, "another, and there's young: " + young);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
                    angler.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(angler.isRemoved() && player.getMainHandItem().is(DeepSea.ANGLERFISH_BUCKET.get()), "she goes in a bucket");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_angler_cap", timeoutTicks = 200, skyAccess = true)
    public static void anAnglerCapLightsYourWayUnderWater(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Player diver = tank.swimmer(12.0, 1.5, 12.0);
        ItemStack cap = new ItemStack(DeepSea.ANGLER_CAP.get());
        diver.setItemSlot(EquipmentSlot.HEAD, cap);
        Player ashore = HighAndDryYard.playerAt(helper, new Vec3(12.0, 10.0, 12.0));
        ItemStack dry = cap.copy();
        ashore.setItemSlot(EquipmentSlot.HEAD, dry);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(AnglerCapItem.light(cap, diver) || diver.hasEffect(MobEffects.NIGHT_VISION), "under water you see as she does"))
                .thenExecute(() -> {
                    helper.assertFalse(AnglerCapItem.light(dry, ashore), "but on land it's just a cap");
                    helper.assertFalse(AnglerCapItem.light(dry, diver), "and so it is anywhere but on your head");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Giant squid

    @GameTest(template = YARD, batch = "deepsea_squid_grab", timeoutTicks = 900, skyAccess = true)
    public static void aGiantSquidGetsHoldOfWhoeverHurtsIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 9);
        Settings settings = new Settings().hold(Config.GIANT_SQUIDS_GRAB, true).hold(Config.OCTOPUS_INK, true).hold(Config.SQUID_BEAK_CHANCE, 1.0);
        GiantSquidEntity squid = tank.put(DeepSea.GIANT_SQUID.get(), 8.0, 4.0, 12.0);
        Player player = tank.swimmer(14.0, 4.0, 12.0);
        helper.startSequence()
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(squid.getHeld() == null, "it leaves you be if you leave it be");
                    squid.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
                })
                .thenWaitUntil(() -> helper.assertTrue(squid.getHeld() == player, "hurt it, and it has you: " + doing(helper, squid)))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "in a tight squeeze: " + doing(helper, squid)))
                .thenExecute(() -> {
                    helper.assertTrue(squid.isArmsFirst(), "it swims arms first to do it");
                    for (int hit = 0; hit < GiantSquidEntity.LETS_GO_AFTER; hit++) {
                        helper.assertTrue(squid.getHeld() == player, "it doesn't let go for " + hit);
                        squid.invulnerableTime = 0;
                        squid.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
                    }
                    helper.assertTrue(squid.getHeld() == null && squid.clouds() == 1, "but fight hard enough, and it's gone in a cloud of ink");
                    helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "in which you can't see a thing");
                    squid.invulnerableTime = 0;
                    squid.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
                    helper.assertTrue(lying(helper, DeepSea.RAW_CALAMARI.get(), 14.0) >= 6 && lying(helper, Items.INK_SAC, 14.0) >= 3, "there's a lot of calamari in one");
                    helper.assertTrue(lying(helper, DeepSea.SQUID_BEAK.get(), 14.0) == 1, "and a beak");
                    Squid small = tank.still(EntityType.SQUID, 12.0, 3.0, 12.0);
                    int before = lying(helper, DeepSea.RAW_CALAMARI.get(), 14.0);
                    small.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
                    helper.assertTrue(lying(helper, DeepSea.RAW_CALAMARI.get(), 14.0) > before, "a common squid has a little too");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_squid_whale", timeoutTicks = 4000, skyAccess = true)
    public static void aSpermWhaleFightsAGiantSquid(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 10);
        Settings settings = new Settings().hold(Config.AMBERGRIS_CHANCE, 0.0);
        WhaleEntity whale = tank.put(SeaLife.SPERM_WHALE.get(), 6.0, 4.0, 12.0);
        GiantSquidEntity squid = tank.put(DeepSea.GIANT_SQUID.get(), 17.0, 4.0, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(squid.isAlive(), "it beats it in the end: the whale " + doing(helper, whale) + ", the squid " + doing(helper, squid)))
                .thenExecute(() -> {
                    helper.assertTrue(whale.isAlive() && whale.getHealth() > whale.getMaxHealth() * 0.4F, "with a few scars to show for it: " + whale.getHealth());
                    helper.assertTrue(lying(helper, SeaLife.AMBERGRIS.get(), 16.0) == 1, "and what it can't digest turns to ambergris");
                    Player player = HighAndDryYard.playerAt(helper, new Vec3(12.0, 10.0, 4.0));
                    ItemStack beak = new ItemStack(DeepSea.SQUID_BEAK.get(), 2);
                    player.setItemInHand(InteractionHand.MAIN_HAND, beak);
                    whale.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(beak.getCount() == 2, "a wild one takes no beaks from anybody");
                    whale.setTrusting(true);
                    whale.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(beak.getCount() == 1 && lying(helper, SeaLife.AMBERGRIS.get(), 16.0) == 2, "but one that knows you makes ambergris of them");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Morays

    @GameTest(template = YARD, batch = BY_DAY, timeoutTicks = 1600, skyAccess = true)
    public static void aMorayMovesIntoItsDenAndBitesTheHandThatDoesntFeedIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        ServerLevel level = helper.getLevel();
        BlockPos den = new BlockPos(12, 1, 14);
        den(helper, den);
        BlockPos at = helper.absolutePos(den);
        MorayEntity moray = tank.put(DeepSea.MORAY.get(), 8.0, 2.0, 7.0);
        Player player = tank.swimmer(12.5, 1.5, 11.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(at.equals(moray.getHome()) && moray.isDenned(), "it finds the den and goes in: " + doing(helper, moray)))
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(moray.isDenned() && moray.position().distanceTo(MorayDenBlock.inside(level, at)) < 0.2, "and sits in it, looking out: " + doing(helper, moray));
                    helper.assertTrue(moray.getHealth() == moray.getMaxHealth(), "the rock does it no harm");
                    int bites = moray.bites();
                    use(helper, den, player, ItemStack.EMPTY);
                    helper.assertTrue(moray.bites() == bites + 1 && player.getHealth() < player.getMaxHealth(), "put your hand in, and it bites");
                    use(helper, den, player, new ItemStack(Items.COD));
                    helper.assertTrue(moray.isTrusting() && player.getMainHandItem().isEmpty(), "with a fish in it, it bites the fish");
                    player.setHealth(player.getMaxHealth());
                    use(helper, den, player, ItemStack.EMPTY);
                    helper.assertTrue(player.getHealth() == player.getMaxHealth(), "and knows you from then on");
                    ShoreYard.assertSays(helper, MorayDenBlock.look(level, at), "block.reikosfarming.moray_den.in", "it's in");
                    MorayEntity other = tank.still(DeepSea.MORAY.get(), 14.0, 2.0, 12.0);
                    helper.assertFalse(MorayDenBlock.takeIn(level, at, other), "there's no room for two");
                    helper.setBlock(den, Blocks.WATER);
                })
                .thenWaitUntil(() -> helper.assertTrue(moray.getHome() == null && !moray.isDenned(), "take the den away, and it's off"))
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_den", timeoutTicks = 200, skyAccess = true)
    public static void aMorayComesToADenInTheSeaAndGuardsThePots(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.MORAY_ARRIVAL_CHANCE, 0.0).hold(Config.MORAY_POT_BONUS, 0.5);
        ServerLevel level = helper.getLevel();
        BlockPos den = new BlockPos(12, 1, 14);
        den(helper, den);
        BlockPos at = helper.absolutePos(den);
        tank.biome(Biomes.PLAINS);
        ShoreYard.assertSays(helper, MorayDenBlock.look(level, at), "block.reikosfarming.moray_den.inland", "none comes to a pond");
        helper.assertFalse(MorayDenBlock.isGoodSpot(level, at), "it's no place for one");
        tank.biome(Biomes.WARM_OCEAN);
        ShoreYard.assertSays(helper, MorayDenBlock.look(level, at), "block.reikosfarming.moray_den.empty", "but in the sea one might");
        helper.assertTrue(MorayDenBlock.isGoodSpot(level, at), "that's the place");
        helper.assertTrue(DeepSea.denPace(level, at.east(4)) == 1.0, "an empty den keeps no octopuses off");
        MorayEntity moray = DeepSea.morayArrives(level, at, level.getRandom());
        helper.assertTrue(moray != null && at.equals(moray.getHome()) && !moray.isBaby(), "one comes");
        helper.assertTrue(DeepSea.morayArrives(level, at, level.getRandom()) == null, "and no more than one");
        helper.assertTrue(DeepSea.denPace(level, at.east(4)) == 0.5, "pots near it fill sooner");
        helper.setBlock(den.north(), Blocks.STONE);
        moray.discard();
        ShoreYard.assertSays(helper, MorayDenBlock.look(level, at), "block.reikosfarming.moray_den.shut", "it wants its door clear");
        settings.back();
        tank.empty();
        helper.succeed();
    }

    private static void den(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, DeepSea.MORAY_DEN.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.WATERLOGGED, true));
    }

    // ---- Lobsters

    @GameTest(template = YARD, batch = "deepsea_lobster_hand", timeoutTicks = 500, skyAccess = true)
    public static void aLobsterPinchesUnlessYouPickItUpFromBehind(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        ServerLevel level = helper.getLevel();
        LobsterEntity lobster = tank.still(DeepSea.LOBSTER.get(), 12.5, 1.0, 12.5);
        lobster.setVariant(LobsterEntity.Variant.BLUE);
        lobster.setBerried(LobsterEntity.Variant.GOLD);
        Player player = tank.swimmer(12.5, 1.0, 10.5);
        LobsterEntity[] back = {null};
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    lobster.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(lobster.pinches() == 1 && player.getHealth() < player.getMaxHealth() && player.getMainHandItem().isEmpty(), "grab at it, and it pinches");
                    player.setShiftKeyDown(true);
                    lobster.interact(player, InteractionHand.MAIN_HAND);
                    ItemStack picked = player.getMainHandItem();
                    helper.assertTrue(lobster.isRemoved() && picked.is(DeepSea.LOBSTER_ITEM.get()), "go about it quietly, and you have it");
                    helper.assertTrue(LobsterItem.variant(picked) == LobsterEntity.Variant.BLUE && LobsterItem.isBerried(picked), "blue as it was, with its eggs");
                    BlockPos floor = helper.absolutePos(new BlockPos(14, 0, 12));
                    picked.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, picked, new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false)));
                    List<LobsterEntity> there = level.getEntitiesOfClass(LobsterEntity.class, helper.getBounds());
                    helper.assertTrue(there.size() == 1 && picked.isEmpty(), "and you can put it back");
                    back[0] = there.getFirst();
                    helper.assertTrue(back[0].getVariant() == LobsterEntity.Variant.BLUE && back[0].isBerried() && back[0].getFather() == LobsterEntity.Variant.GOLD, "the same one");
                    back[0].hatchSoon();
                })
                .thenWaitUntil(() -> helper.assertFalse(back[0].isBerried(), "her eggs hatch"))
                .thenExecute(() -> {
                    long young = level.getEntitiesOfClass(LobsterEntity.class, helper.getBounds(), LobsterEntity::isBaby).size();
                    helper.assertTrue(young == 2 || young == 3, "two or three of them: " + young);
                    back[0].hurt(level.damageSources().playerAttack(player), 1.0F);
                    helper.assertTrue(back[0].getAction() == LobsterEntity.Action.FLICKING, "hit her, and she's off with a flick of her tail");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_lobster_pot", timeoutTicks = 300, skyAccess = true)
    public static void aLobsterPotIsLetDownAndHauledUp(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 8);
        Settings settings = new Settings().hold(Config.LOBSTER_POT_ROPE, 5).hold(Config.LOBSTER_POT_CAPACITY, 3).hold(Config.LOBSTER_POT_TIME, 1000).hold(Config.RARE_LOBSTER_CHANCE, 0.0);
        ServerLevel level = helper.getLevel();
        tank.biome(Biomes.PLAINS);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 9.5, 10.5));
        LobsterPotItem item = DeepSea.LOBSTER_POT_ITEM.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
        BlockPos water = helper.absolutePos(new BlockPos(12, 8, 12));
        BlockPos bottom = helper.absolutePos(new BlockPos(12, 1, 12));
        helper.assertTrue(LobsterPotItem.bottomUnder(level, water).equals(bottom), "down to the bottom it goes");
        helper.assertTrue(item.drop(level, player, InteractionHand.MAIN_HAND, water) == InteractionResult.FAIL && player.getMainHandItem().getCount() == 2, "if the rope's long enough");
        settings.hold(Config.LOBSTER_POT_ROPE, 40);
        helper.assertTrue(item.drop(level, player, InteractionHand.MAIN_HAND, water).consumesAction() && player.getMainHandItem().getCount() == 1, "and now it is");
        helper.assertTrue(level.getBlockState(bottom).is(DeepSea.LOBSTER_POT.get()), "there's the pot");
        helper.assertTrue(water.equals(LobsterPotBlock.buoyOver(level, bottom)) && bottom.equals(LobsterBuoyBlock.potUnder(level, water)), "with its buoy over it");
        helper.assertTrue(level.getBlockState(water).getValue(LobsterBuoyBlock.COLOUR) == LobsterPotBlock.coloursOf(player), "in your own colour");
        BlockPos buoy = new BlockPos(12, 8, 12);
        use(helper, buoy, player, new ItemStack(Items.RED_DYE));
        helper.assertTrue(level.getBlockState(water).getValue(LobsterBuoyBlock.COLOUR) == DyeColor.RED, "or any other");

        LobsterPotBlockEntity pot = (LobsterPotBlockEntity) level.getBlockEntity(bottom);
        ShoreYard.assertSays(helper, LobsterPotBlock.status(pot), "block.reikosfarming.lobster_pot.not_sea", "there are no lobsters in a pond");
        tank.biome(Biomes.COLD_OCEAN);
        ShoreYard.assertSays(helper, LobsterPotBlock.status(pot), "block.reikosfarming.lobster_pot.no_bait", "nor without bait");
        helper.assertTrue(!pot.isFishing() && pot.catchSomething().isEmpty(), "nothing walks in");
        use(helper, buoy, player, new ItemStack(Items.COD, 5));
        helper.assertTrue(pot.bait().getCount() == 5 && player.getMainHandItem().isEmpty(), "bait goes in from the top");
        ShoreYard.assertSays(helper, LobsterPotBlock.status(pot), "block.reikosfarming.lobster_pot.status", "now it's fishing");
        pot.step(200);
        helper.assertTrue(pot.catchCount() == 0, "it takes a while");
        for (int i = 0; i < 40 && pot.catchCount() == 0; i++) {
            pot.step(200);
        }
        helper.assertTrue(pot.catchCount() == 1 && pot.bait().getCount() == 4, "something walks in, and eats a bait");
        pot.catchSomething();
        pot.catchSomething();
        helper.assertTrue(pot.isFull() && pot.catchSomething().isEmpty() && pot.bait().getCount() == 2, "until it's full");
        ShoreYard.assertSays(helper, LobsterPotBlock.status(pot), "block.reikosfarming.lobster_pot.full", "as it says");
        helper.assertTrue(level.getBlockState(bottom).getAnalogOutputSignal(level, bottom) == 15, "a comparator knows too");
        use(helper, buoy, player, ItemStack.EMPTY);
        helper.assertTrue(pot.catchCount() == 0 && !player.getInventory().isEmpty(), "up it all comes, and down goes the pot again");

        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, bottom, Direction.UP);
        helper.assertTrue(handler != null && ItemHandlerHelper.insertItem(handler, new ItemStack(Items.COD), false).isEmpty() && pot.bait().getCount() == 3, "a hopper can bait it");
        helper.assertTrue(ItemHandlerHelper.insertItem(handler, new ItemStack(Items.SALMON), false).getCount() == 1, "with one kind at a time");
        pot.catchSomething();
        int out = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            out += handler.extractItem(slot, 64, false).getCount();
        }
        helper.assertTrue(out == 1 && pot.bait().getCount() == 2, "and take out the catch, but not the bait");
        level.destroyBlock(water, true);
        helper.assertTrue(level.getBlockState(bottom).is(Blocks.WATER), "break the buoy, and you've hauled in the pot");
        helper.assertTrue(lying(helper, item, 14.0) == 1 && lying(helper, Items.COD, 14.0) == 2, "with what was in it: " + lying(helper, 14.0));
        settings.back();
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "deepsea_lobster_walks_in", timeoutTicks = 3600, skyAccess = true)
    public static void aLobsterWalksIntoThePot(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.LOBSTER_POT_TIME, 1000000);
        ServerLevel level = helper.getLevel();
        tank.biome(Biomes.COLD_OCEAN);
        BlockPos at = new BlockPos(14, 1, 12);
        helper.setBlock(at, DeepSea.LOBSTER_POT.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        LobsterPotBlockEntity pot = (LobsterPotBlockEntity) level.getBlockEntity(helper.absolutePos(at));
        pot.addBait(new ItemStack(Items.COD, 2), false);
        LobsterEntity lobster = tank.put(DeepSea.LOBSTER.get(), 9.0, 1.0, 12.0);
        lobster.setVariant(LobsterEntity.Variant.CALICO);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(pot.catchCount() == 1, "it smells the bait: " + doing(helper, lobster)))
                .thenExecute(() -> {
                    ItemStack caught = pot.catches().stream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
                    helper.assertTrue(lobster.isRemoved() && LobsterItem.variant(caught) == LobsterEntity.Variant.CALICO, "and it's the one you catch: " + caught);
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "deepsea_lobster_march", timeoutTicks = 2400, skyAccess = true)
    public static void spinyLobstersMarchInLineWhenItRains(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        ServerLevel level = helper.getLevel();
        List<LobsterEntity> spiny = List.of(tank.put(DeepSea.LOBSTER.get(), 10.0, 1.0, 11.0), tank.put(DeepSea.LOBSTER.get(), 12.0, 1.0, 13.0), tank.put(DeepSea.LOBSTER.get(), 14.0, 1.0, 11.0));
        spiny.forEach(one -> one.setVariant(LobsterEntity.Variant.SPINY));
        level.setWeatherParameters(0, 24000, true, false);
        level.setRainLevel(1.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(spiny.stream().filter(one -> one.getAhead() != null).count() == 2,
                        "two of them fall in behind the first: " + spiny.stream().map(one -> doing(helper, one)).toList()))
                .thenWaitUntil(() -> helper.assertTrue(spiny.stream().filter(one -> one.getAhead() != null).allMatch(one -> one.distanceTo(one.getAhead()) < 2.0F),
                        "each close behind the next: " + spiny.stream().map(one -> doing(helper, one)).toList()))
                .thenExecute(() -> level.setWeatherParameters(24000, 0, false, false))
                .thenWaitUntil(() -> helper.assertTrue(spiny.stream().allMatch(one -> one.getAhead() == null), "and when it clears up, they fall out"))
                .thenExecute(() -> {
                    HighAndDryYard.weather(level, 24000, 0);
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void aFishermanPaysWellForABlueLobster(GameTestHelper helper) {
        ItemStack blue = LobsterItem.of(LobsterEntity.Variant.BLUE, null);
        ItemStack brown = LobsterItem.of(LobsterEntity.Variant.BROWN, null);
        boolean[] buys = new boolean[2];
        for (int rank = 1; rank <= 5; rank++) {
            for (VillagerTrades.ItemListing listing : VillagerTrades.TRADES.get(VillagerProfession.FISHERMAN).get(rank)) {
                if (!(listing.getClass().getName().contains("DeepSea"))) {
                    continue;
                }
                var offer = listing.getOffer(null, helper.getLevel().getRandom());
                helper.assertTrue(offer != null && offer.getResult().is(Items.EMERALD), "he pays in emeralds");
                buys[0] |= offer.getItemCostA().test(brown);
                buys[1] |= offer.getItemCostA().test(blue) && !offer.getItemCostA().test(brown) && offer.getResult().getCount() > 1;
            }
        }
        helper.assertTrue(buys[0], "he buys lobsters");
        helper.assertTrue(buys[1], "and pays more for a blue one");
        helper.succeed();
    }

    private static String doing(GameTestHelper helper, LivingEntity animal) {
        Vec3 at = helper.relativeVec(animal.position());
        String what = animal instanceof AnglerfishEntity angler ? angler.getAction() + " snaps " + angler.snaps() : animal instanceof GiantSquidEntity squid
                ? squid.getAction() + " clouds " + squid.clouds() : animal instanceof MorayEntity moray ? moray.getAction() + " home " + moray.getHome()
                : animal instanceof LobsterEntity lobster ? lobster.getAction() + " ahead " + (lobster.getAhead() != null) : "";
        return String.format("%s at %.1f %.1f %.1f, in water %s, health %.1f", what, at.x, at.y, at.z, animal.isInWater(), animal.getHealth());
    }
}
