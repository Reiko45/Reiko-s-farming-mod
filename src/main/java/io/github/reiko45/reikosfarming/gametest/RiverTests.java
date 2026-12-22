package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.growlight.GrowLightNetwork;
import io.github.reiko45.reikosfarming.growlight.GrowLights;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.river.EelTankBlock;
import io.github.reiko45.reikosfarming.river.EelTankBlockEntity;
import io.github.reiko45.reikosfarming.river.ElectricEelEntity;
import io.github.reiko45.reikosfarming.river.ManateeEntity;
import io.github.reiko45.reikosfarming.river.PiranhaEntity;
import io.github.reiko45.reikosfarming.river.RiverDolphinEntity;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.river.SturgeonEntity;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Tests for the river animals and what goes with them: manatees that eat the weed, feed the crops and want their bellies rubbed; river
 * dolphins that help whoever's fishing and bring presents; piranhas, brave in a shoal; electric eels and the tank one lives in; and sturgeon,
 * from fry to caviar.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RiverTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "river";
    private static long timeBefore;

    private RiverTests() {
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
    public static void theyreFoundInRiversAndSwamps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(RiverLife.MANATEE.get(), RiverLife.RIVER_DOLPHIN.get(), RiverLife.STURGEON.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.RIVER), type + " in a river");
        }
        for (EntityType<?> type : List.of(RiverLife.PIRANHA.get(), RiverLife.ELECTRIC_EEL.get(), RiverLife.RIVER_DOLPHIN.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.JUNGLE), type + " in the jungle");
            helper.assertFalse(turnsUpIn(level, type, Biomes.FROZEN_RIVER), "but no " + type + " under the ice");
        }
        helper.assertTrue(turnsUpIn(level, RiverLife.MANATEE.get(), Biomes.WARM_OCEAN), "manatees like the warm shallows too");
        helper.assertTrue(turnsUpIn(level, RiverLife.STURGEON.get(), Biomes.COLD_OCEAN) && !turnsUpIn(level, RiverLife.STURGEON.get(), Biomes.WARM_OCEAN),
                "and sturgeon the cold sea");
        helper.succeed();
    }

    // ---- Manatees

    @GameTest(template = YARD, batch = "river_manatee_grazes", timeoutTicks = 1600, skyAccess = true)
    public static void aManateeEatsTheWeedAndFeedsTheCrops(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.MANATEES_GRAZE, true).hold(Config.MANATEE_FEEDS_CROPS_RADIUS, 12);
        BlockPos weed = new BlockPos(12, 1, 12);
        helper.setBlock(weed, Blocks.SEAGRASS);
        List<BlockPos> crops = new ArrayList<>();
        for (int x = 10; x <= 13; x++) {
            helper.setBlock(new BlockPos(x, 6, 12), Blocks.FARMLAND);
            crops.add(new BlockPos(x, 7, 12));
            helper.setBlock(new BlockPos(x, 7, 12), Blocks.WHEAT);
        }
        ManateeEntity manatee = tank.put(RiverLife.MANATEE.get(), 8.0, 2.0, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(manatee.grazed() == 1, "it eats the weed: " + doing(helper, manatee)))
                .thenExecute(() -> {
                    helper.assertTrue(helper.getBlockState(weed).is(Blocks.WATER), "every bit of it");
                    helper.assertFalse(manatee.isHungry(), "and it has had enough for now");
                    int grown = crops.stream().mapToInt(crop -> helper.getBlockState(crop).getValue(CropBlock.AGE)).sum();
                    helper.assertTrue(grown == RiverLife.DUNG_CROPS, "what it leaves behind feeds the crops on the bank: " + grown);
                    settings.hold(Config.MANATEES_GRAZE, false);
                    helper.setBlock(weed, Blocks.SEAGRASS);
                    manatee.graze(helper.absolutePos(weed));
                    helper.assertTrue(manatee.grazed() == 2 && helper.getBlockState(weed).is(Blocks.SEAGRASS), "it can be told to leave the weed be");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "river_manatee_rub", timeoutTicks = 600, skyAccess = true)
    public static void aManateeIsScrubbedAndHasItsBellyRubbed(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.MANATEE_ALGAE_TIME, 100);
        ManateeEntity manatee = tank.put(RiverLife.MANATEE.get(), 12.0, 2.0, 12.0);
        manatee.setMossy(true);
        manatee.fed();
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.0, 3.0, 10.0));
        ItemStack brush = new ItemStack(Items.BRUSH);
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(manatee.interact(player, InteractionHand.MAIN_HAND).consumesAction() && !manatee.isMossy(), "a brush takes the algae off its back");
                    helper.assertTrue(brush.getDamageValue() == 1 && lying(helper, Swans.POND_ALGAE_ITEM.get(), 8.0) >= 1, "to use for something else");
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    helper.assertFalse(manatee.wantsRub(), "a wild one doesn't turn over for anybody");
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
                    manatee.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(manatee.isTrusting() && player.getMainHandItem().isEmpty(), "but for an apple it's your friend");
                })
                .thenWaitUntil(() -> {
                    if (manatee.getAction() != ManateeEntity.Action.ROLLING) {
                        manatee.interact(player, InteractionHand.MAIN_HAND);
                    }
                    helper.assertTrue(manatee.getAction() == ManateeEntity.Action.ROLLING, "and turns over to have its belly rubbed: " + doing(helper, manatee));
                })
                .thenWaitUntil(() -> helper.assertTrue(manatee.getAction() != ManateeEntity.Action.ROLLING, "until it has had enough"))
                .thenWaitUntil(() -> helper.assertTrue(manatee.isMossy(), "and in time the algae grows back"))
                .thenExecute(() -> {
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- River dolphins

    @GameTest(template = YARD, batch = "river_dolphin_fishing", timeoutTicks = 400, skyAccess = true)
    public static void aRiverDolphinHelpsWhoeverFedIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        Settings settings = new Settings().hold(Config.RIVER_DOLPHIN_CATCH_CHANCE, 1.0).hold(Config.RIVER_DOLPHIN_GIFT_CHANCE, 0.0);
        ServerLevel level = helper.getLevel();
        RiverDolphinEntity dolphin = tank.still(RiverLife.RIVER_DOLPHIN.get(), 12.0, 3.0, 12.0);
        dolphin.setRose(0);
        FakePlayer angler = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "dolphin-angler-test"));
        angler.setPos(helper.absoluteVec(new Vec3(12.0, 6.0, 8.0)));
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    FishingHook hook = new FishingHook(angler, level, 0, 0);
                    hook.setPos(helper.absoluteVec(new Vec3(13.0, 5.5, 14.0)));
                    fish(angler, hook, new ItemStack(Items.COD));
                    helper.assertTrue(lying(helper, Items.COD, 12.0) == 0, "it does nothing for a stranger");
                    angler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON));
                    dolphin.interact(angler, InteractionHand.MAIN_HAND);
                    helper.assertTrue(dolphin.helps(angler) && dolphin.helpsLeft() == RiverDolphinEntity.CATCHES_FOR_A_FISH, "for a fish it's your friend");
                    fish(angler, hook, new ItemStack(Items.COD));
                    helper.assertTrue(lying(helper, Items.COD, 12.0) == 1, "it drives another fish on to your hook: " + lying(helper, Items.COD, 12.0));
                    fish(angler, hook, new ItemStack(Items.BOWL));
                    helper.assertTrue(lying(helper, Items.BOWL, 12.0) == 0 && dolphin.helpsLeft() == RiverDolphinEntity.CATCHES_FOR_A_FISH - 2, "but not another old bowl");
                    for (int meal = 0; meal < RiverDolphinEntity.ROSY_AT; meal++) {
                        dolphin.fed();
                    }
                    helper.assertTrue(dolphin.getRose() >= RiverDolphinEntity.ROSY_AT, "the better it's fed, the pinker it gets: " + dolphin.getRose());
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    private static void fish(Player angler, FishingHook hook, ItemStack caught) {
        ItemFishedEvent event = new ItemFishedEvent(List.of(caught), 1, hook);
        if (event.getEntity() == angler) {
            RiverLife.onItemFished(event);
        }
    }

    @GameTest(template = YARD, batch = "river_dolphin_present", timeoutTicks = 2000, skyAccess = true)
    public static void aRiverDolphinBringsWhatItFinds(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 5);
        RiverDolphinEntity dolphin = tank.put(RiverLife.RIVER_DOLPHIN.get(), 6.0, 3.0, 6.0);
        dolphin.fed();
        dolphin.bringPresent();
        Player player = tank.swimmer(16.0, 4.0, 16.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(dolphin.getCarried().isEmpty(), "it finds something on the bottom: " + doing(helper, dolphin)))
                .thenWaitUntil(() -> helper.assertTrue(dolphin.gifts() == 1, "and brings it: " + doing(helper, dolphin)))
                .thenExecute(() -> {
                    helper.assertTrue(dolphin.getCarried().isEmpty() && dolphin.distanceTo(player) < 7.0F, "right up to you: " + dolphin.distanceTo(player));
                    helper.assertTrue(lying(helper, 12.0).size() + (player.getInventory().isEmpty() ? 0 : 1) >= 1, "to keep");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Piranhas

    @GameTest(template = YARD, batch = "river_piranhas_bite", timeoutTicks = 1200, skyAccess = true)
    public static void aShoalOfPiranhasGoesForWhoeversHurt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.PIRANHAS_BITE, true);
        List<PiranhaEntity> shoal = new ArrayList<>();
        shoal.add(tank.put(RiverLife.PIRANHA.get(), 12.0, 2.0, 12.0));
        Cow cow = tank.still(EntityType.COW, 15.0, 2.0, 12.0);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertFalse(shoal.getFirst().isShoal(), "one's no shoal");
                    helper.assertFalse(shoal.getFirst().wouldBite(cow), "and a cow that's well has nothing to fear");
                    cow.setHealth(cow.getMaxHealth() * 0.6F);
                    helper.assertTrue(shoal.getFirst().wouldBite(cow), "one that's bleeding does");
                })
                .thenIdle(80)
                .thenExecute(() -> {
                    helper.assertTrue(cow.getHealth() == cow.getMaxHealth() * 0.6F, "but no piranha dares by itself");
                    for (int more = 1; more < PiranhaEntity.SHOAL; more++) {
                        shoal.add(tank.put(RiverLife.PIRANHA.get(), 11.0 + more * 0.7, 2.0, 12.0));
                    }
                })
                .thenWaitUntil(() -> helper.assertFalse(cow.isAlive(), "a shoal does: " + cow.getHealth() + " left, " + doing(helper, shoal.getFirst())))
                .thenExecute(() -> {
                    helper.assertTrue(shoal.stream().allMatch(PiranhaEntity::isFull), "and then they've all had enough");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "river_piranhas_players", timeoutTicks = 400, skyAccess = true)
    public static void aRiverDolphinKeepsPiranhasOffYou(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.PIRANHAS_BITE, true);
        PiranhaEntity piranha = tank.still(RiverLife.PIRANHA.get(), 12.0, 2.0, 12.0);
        Player player = tank.swimmer(15.0, 2.0, 12.0);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertFalse(piranha.wouldBite(player), "they leave you be while you're well");
                    player.setHealth(10.0F);
                    helper.assertTrue(piranha.wouldBite(player), "but not when you're hurt");
                    RiverDolphinEntity dolphin = tank.still(RiverLife.RIVER_DOLPHIN.get(), 18.0, 2.0, 12.0);
                    helper.assertFalse(piranha.wouldBite(player), "unless there's a river dolphin with you");
                    dolphin.discard();
                    settings.hold(Config.PIRANHAS_BITE, false);
                    helper.assertFalse(piranha.wouldBite(player), "or they've been told not to");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "river_piranhas_strip", timeoutTicks = 900, skyAccess = true)
    public static void aPiranhaStripsMeatToTheBone(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.PIRANHA_BONE_CHANCE, 1.0);
        PiranhaEntity piranha = tank.put(RiverLife.PIRANHA.get(), 8.0, 2.0, 12.0);
        Vec3 at = helper.absoluteVec(new Vec3(12.0, 2.0, 12.0));
        ItemEntity meat = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.BEEF, 2), 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(meat);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!meat.isAlive(), "it eats the lot: " + doing(helper, piranha)))
                .thenExecute(() -> {
                    helper.assertTrue(lying(helper, Items.BONE, 8.0) == 2, "and leaves the bones: " + lying(helper, Items.BONE, 8.0));
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aPiranhasJawIsAPairOfShears(GameTestHelper helper) {
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(12, 2, 12));
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 10.5));
        ItemStack jaw = new ItemStack(RiverLife.PIRANHA_JAW.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, jaw);
        player.interactOn(sheep, InteractionHand.MAIN_HAND);
        helper.assertTrue(sheep.isSheared() && jaw.getDamageValue() == 1, "it shears a sheep");
        helper.assertTrue(jaw.getMaxDamage() < new ItemStack(Items.SHEARS).getMaxDamage(), "though not for as long as iron ones");
        HighAndDryYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Electric eels

    @GameTest(template = YARD, batch = "river_eel_shocks", timeoutTicks = 700, skyAccess = true)
    public static void anElectricEelWarnsYouAndThenLetsGo(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.ELECTRIC_EELS_SHOCK, true);
        ElectricEelEntity eel = tank.put(RiverLife.ELECTRIC_EEL.get(), 12.0, 1.5, 12.0);
        eel.setCharge(ElectricEelEntity.FULL);
        Player player = tank.swimmer(13.8, 1.2, 12.0);
        Player booted = tank.swimmer(12.0, 1.2, 14.0);
        booted.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(eel.getAction() == ElectricEelEntity.Action.CHARGING, "it hums first: " + doing(helper, eel)))
                .thenExecute(() -> helper.assertTrue(player.getHealth() == player.getMaxHealth(), "before it does you any harm"))
                .thenWaitUntil(() -> helper.assertTrue(eel.shocks() == 1, "stay, and it lets go: " + doing(helper, eel)))
                .thenExecute(() -> {
                    helper.assertTrue(player.getHealth() < player.getMaxHealth() && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "that hurts, and you can hardly move: " + player.getHealth());
                    helper.assertTrue(booted.getHealth() == booted.getMaxHealth() && !booted.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "leather boots keep it out");
                    helper.assertTrue(eel.isFlat(), "and it's flat for a while");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "river_eel_friend", timeoutTicks = 500, skyAccess = true)
    public static void aFedEelLeavesYouAloneAndGoesInABucket(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        ServerLevel level = helper.getLevel();
        ElectricEelEntity eel = tank.still(RiverLife.ELECTRIC_EEL.get(), 12.0, 1.5, 12.0);
        eel.setCharge(ElectricEelEntity.FULL);
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "eel-friend-test"));
        player.setPos(helper.absoluteVec(new Vec3(12.0, 1.2, 10.0)));
        Player swimmer = tank.swimmer(12.0, 1.2, 14.0);
        ElectricEelEntity foe = tank.still(RiverLife.ELECTRIC_EEL.get(), 13.0, 1.5, 12.0);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
                    eel.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(eel.isAlive() && eel.getCharge() == ElectricEelEntity.FULL, "you can't scoop up one that's charged");
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD));
                    eel.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(eel.isTrusting(), "feed it, and it trusts you");
                    eel.shock();
                    helper.assertTrue(swimmer.getHealth() == swimmer.getMaxHealth(), "and won't hurt you if it lets go");
                    helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "nor does one eel mind another");
                    helper.assertTrue(eel.isFlat(), "it's flat now");
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
                    eel.interact(player, InteractionHand.MAIN_HAND);
                    ItemStack bucket = player.getMainHandItem();
                    helper.assertTrue(eel.isRemoved() && bucket.is(RiverLife.EEL_BUCKET.get()), "so into the bucket it goes: " + bucket);
                    helper.assertTrue(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().getBoolean("Trusting"), "still your friend");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void anEelInATankMakesPower(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.EEL_TANK_TIME, 1000);
        ServerLevel level = helper.getLevel();
        BlockPos at = new BlockPos(12, 2, 12);
        BlockPos lamp = at.east();
        BlockPos light = at.west();
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        helper.setBlock(at, RiverLife.EEL_TANK.get());
        helper.setBlock(light, GrowLights.GROW_LIGHT.get());
        helper.setBlock(light.west(), GrowLights.GROW_LIGHT.get());
        BlockPos pos = helper.absolutePos(at);
        EelTankBlockEntity tank = (EelTankBlockEntity) level.getBlockEntity(pos);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 2.0, 10.5));
        use(helper, at, player, ItemStack.EMPTY);
        helper.assertTrue(!tank.hasEel(), "there's no eel in it yet");
        ShoreYard.assertSays(helper, EelTankBlock.status(tank), "block.reikosfarming.eel_tank.empty", "it says so");
        use(helper, at, player, new ItemStack(RiverLife.EEL_BUCKET.get()));
        helper.assertTrue(tank.hasEel() && player.getMainHandItem().is(Items.BUCKET), "in goes the eel");
        helper.assertFalse(tank.isCharged(), "a hungry one makes no power");
        ShoreYard.assertSays(helper, EelTankBlock.status(tank), "block.reikosfarming.eel_tank.flat", "it says that too");

        IItemHandler hopper = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(hopper != null, "a hopper can feed it");
        helper.assertTrue(ItemHandlerHelper.insertItem(hopper, new ItemStack(Items.BREAD), false).getCount() == 1, "with nothing but fish");
        helper.assertTrue(ItemHandlerHelper.insertItem(hopper, new ItemStack(Items.COD, 2), false).isEmpty(), "which it likes");
        tank.pass(1);
        helper.assertTrue(tank.isCharged() && tank.charge() == 1000 && tank.fish().getCount() == 1, "it eats one and it's charged");
        BlockState state = helper.getBlockState(at);
        helper.assertTrue(state.getValue(EelTankBlock.CHARGED) && state.getValue(EelTankBlock.EEL), "you can see it");
        ShoreYard.assertSays(helper, EelTankBlock.status(tank), "block.reikosfarming.eel_tank.charged", "and read it");
        helper.assertTrue(helper.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "a lamp beside it lights up");
        helper.assertTrue(state.getAnalogOutputSignal(level, pos) == 15, "a comparator reads its charge");
        GrowLightNetwork.Survey survey = GrowLightNetwork.survey(level, helper.absolutePos(light));
        helper.assertTrue(survey.source() == MillPower.Source.EEL && survey.lit().size() == 2, "and it runs Grow Lights, which its redstone doesn't switch off: " + survey);

        tank.pass(500);
        helper.assertTrue(state.getAnalogOutputSignal(level, pos) == 8, "the charge runs down");
        tank.pass(500);
        helper.assertTrue(tank.isCharged() && tank.fish().isEmpty(), "and it eats the other fish");
        tank.pass(1000);
        helper.assertFalse(tank.isCharged() || helper.getBlockState(at).getValue(EelTankBlock.CHARGED), "with none left it's flat again");
        use(helper, at, player, new ItemStack(Items.BUCKET));
        helper.assertTrue(player.getMainHandItem().is(RiverLife.EEL_BUCKET.get()) && !tank.hasEel(), "and it comes out in a bucket");
        use(helper, at, player, player.getMainHandItem());
        use(helper, at, player, new ItemStack(Items.SALMON, 3));
        level.destroyBlock(pos, true);
        helper.assertTrue(lying(helper, Items.SALMON, 4.0) == 3, "break it, and the fish are there still");
        helper.assertTrue(level.getEntitiesOfClass(ElectricEelEntity.class, helper.getBounds()).size() == 1, "and so's the eel");
        settings.back();
        for (BlockPos spot : List.of(at, lamp, light, light.west())) {
            helper.setBlock(spot, Blocks.AIR);
        }
        HighAndDryYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Sturgeon

    @GameTest(template = YARD, batch = "river_sturgeon", timeoutTicks = 300, skyAccess = true)
    public static void aSturgeonGrowsUpAndGivesRoe(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.STURGEON_FRY_MEALS, 3).hold(Config.STURGEON_ROE_MEALS, 4);
        SturgeonEntity sturgeon = tank.still(RiverLife.STURGEON.get(), 12.0, 2.0, 12.0);
        sturgeon.setCoat(SturgeonEntity.Coat.values()[0]);
        sturgeon.setFemale(true);
        sturgeon.setFry(true);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.0, 2.0, 10.0));
        ShoreYard.assertSays(helper, sturgeon.describe(), "entity.reikosfarming.sturgeon.female_fry", "it's a she, and small");
        sturgeon.feed(3);
        helper.assertFalse(sturgeon.isFry(), "fish food makes her grow");
        ShoreYard.assertSays(helper, sturgeon.describe(), "entity.reikosfarming.sturgeon.female", "a female");
        helper.assertTrue(sturgeon.wantsFishFood() && sturgeon.takeRoe().isEmpty(), "no roe yet");
        sturgeon.feed(4);
        helper.assertTrue(sturgeon.isRipe() && !sturgeon.wantsFishFood(), "she eats, and she's full of it");
        sturgeon.interact(player, InteractionHand.MAIN_HAND);
        int roe = player.getInventory().countItem(RiverLife.STURGEON_ROE.get());
        helper.assertTrue(roe >= 2 && roe <= 3 && sturgeon.isAlive(), "she gives it, and lives to give more: " + roe);
        helper.assertTrue(!sturgeon.isRipe() && sturgeon.clutches() == 1, "and starts on the next");
        for (Quality quality : Quality.values()) {
            sturgeon.setClutches(quality == Quality.BRONZE ? SturgeonEntity.BRONZE_AFTER : quality == Quality.SILVER ? SturgeonEntity.SILVER_AFTER : SturgeonEntity.GOLD_AFTER);
            sturgeon.setRoeMeals(4);
            helper.assertTrue(CropQuality.get(sturgeon.takeRoe()) == quality, "the older she is, the better it gets: " + quality);
        }
        sturgeon.setFemale(false);
        sturgeon.setRoeMeals(4);
        helper.assertTrue(!sturgeon.isRipe() && !sturgeon.wantsFishFood(), "a male has none");
        settings.back();
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void goodRoeMakesGoodCaviar(GameTestHelper helper) {
        ItemStack salt = new ItemStack(io.github.reiko45.reikosfarming.preserve.HerbPreserves.SALT.get());
        ItemStack plain = craft(helper, List.of(new ItemStack(RiverLife.STURGEON_ROE.get()), salt));
        helper.assertTrue(plain.is(RiverLife.CAVIAR.get()) && CropQuality.get(plain) == null, "roe and salt make caviar: " + plain);
        ItemStack gold = craft(helper, List.of(CropQuality.withQuality(new ItemStack(RiverLife.STURGEON_ROE.get()), Quality.GOLD), salt));
        helper.assertTrue(CropQuality.get(gold) == Quality.GOLD, "golden roe makes golden caviar: " + gold);
        ItemStack blini = new ItemStack(RiverLife.BLINI.get());
        ItemStack cream = new ItemStack(io.github.reiko45.reikosfarming.dairy.CulturedDairy.SOUR_CREAM.get());
        ItemStack plate = craft(helper, List.of(blini, blini, gold, cream));
        helper.assertTrue(plate.is(RiverLife.CAVIAR_BLINI.get()) && CropQuality.get(plate) == Quality.GOLD, "and that's what's on the blini: " + plate);
        helper.succeed();
    }

    // ---- What they have in common

    /** What a crafting table makes of {@code with}. */
    private static ItemStack craft(GameTestHelper helper, List<ItemStack> with) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "caviar-test"));
        CraftingMenu menu = new CraftingMenu(0, player.getInventory(), ContainerLevelAccess.create(level, helper.absolutePos(BlockPos.ZERO)));
        for (int slot = 0; slot < with.size(); slot++) {
            menu.getSlot(slot + 1).set(with.get(slot).copyWithCount(1));
        }
        ItemStack made = menu.getSlot(menu.getResultSlotIndex()).getItem().copy();
        menu.getSlot(1).container.clearContent();
        return made;
    }

    /** {@code player} right-clicks the block at {@code pos} with {@code stack}, or with an empty hand. */
    static void use(GameTestHelper helper, BlockPos pos, Player player, ItemStack stack) {
        BlockPos at = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockState state = helper.getLevel().getBlockState(at);
        if (stack.isEmpty() || !state.useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }

    private static String doing(GameTestHelper helper, LivingEntity animal) {
        Vec3 at = helper.relativeVec(animal.position());
        String what = animal instanceof ManateeEntity manatee ? manatee.getAction() + " grazed " + manatee.grazed() : animal instanceof RiverDolphinEntity dolphin
                ? dolphin.getAction() + " carrying " + dolphin.getCarried() + " gifts " + dolphin.gifts() : animal instanceof PiranhaEntity piranha
                ? "frenzied " + piranha.isFrenzied() + " full " + piranha.isFull() : animal instanceof ElectricEelEntity eel
                ? eel.getAction() + " charge " + eel.getCharge() : "";
        return String.format("%s at %.1f %.1f %.1f, in water %s, health %.1f", what, at.x, at.y, at.z, animal.isInWater(), animal.getHealth());
    }
}
