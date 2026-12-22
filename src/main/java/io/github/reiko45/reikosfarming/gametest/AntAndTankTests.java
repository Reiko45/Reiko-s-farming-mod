package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.CrawlyTests.craft;
import static io.github.reiko45.reikosfarming.gametest.CrawlyTests.hit;
import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.AntColonyBlockEntity;
import io.github.reiko45.reikosfarming.crawly.AntFarmBlock;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.LeafcutterAntEntity;
import io.github.reiko45.reikosfarming.crawly.LeafcutterNestBlock;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import io.github.reiko45.reikosfarming.crawly.StickInsectEggItem;
import io.github.reiko45.reikosfarming.crawly.StickInsectEntity;
import io.github.reiko45.reikosfarming.crawly.Surfaces;
import io.github.reiko45.reikosfarming.crawly.TarantulaEntity;
import io.github.reiko45.reikosfarming.crawly.TerrariumBlock;
import io.github.reiko45.reikosfarming.crawly.TerrariumBlockEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the leafcutter ants, out of doors and behind glass, and for the Terrarium and whoever lives in it. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AntAndTankTests {
    private static final String DAY = "ant_day";
    private static long timeBefore;

    private AntAndTankTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, 3000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    /** A nest in the middle of the yard, with someone to see what goes on in it: with no one near, they stay at home. */
    private static AntColonyBlockEntity nest(JungleHunterYard yard) {
        ShoreYard.setTime(yard.level, 1000L);
        yard.set(MIDDLE, Crawlies.LEAFCUTTER_NEST.get());
        return yard.helper.getBlockEntity(MIDDLE);
    }

    private static AntColonyBlockEntity farm(JungleHunterYard yard, BlockPos pos) {
        yard.set(pos, Crawlies.ANT_FARM.get().defaultBlockState().setValue(AntFarmBlock.COLONY, true));
        return yard.helper.getBlockEntity(pos);
    }

    private static void use(JungleHunterYard yard, BlockPos pos, Player player) {
        ItemStack held = player.getMainHandItem();
        BlockState state = yard.level.getBlockState(yard.abs(pos));
        var result = state.useItemOn(held, yard.level, player, InteractionHand.MAIN_HAND, hit(yard.abs(pos), Direction.UP));
        if (!result.consumesAction()) {
            state.useWithoutItem(yard.level, player, hit(yard.abs(pos), Direction.UP));
        }
    }

    private static int signal(JungleHunterYard yard, BlockPos pos) {
        return yard.level.getBlockState(yard.abs(pos)).getAnalogOutputSignal(yard.level, yard.abs(pos));
    }

    private static IItemHandler handler(JungleHunterYard yard, BlockPos pos) {
        return yard.level.getCapability(Capabilities.ItemHandler.BLOCK, yard.abs(pos), Direction.DOWN);
    }

    // ---- The nest

    @GameTest(template = YARD, batch = "ants_out", timeoutTicks = 2400, skyAccess = true)
    public static void antsCarryLeavesHomeAndGrowFungusOnThem(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.ANT_FUNGUS_TIME, 40);
        AntColonyBlockEntity nest = nest(yard);
        yard.person(new BlockPos(2, 1, 2), ItemStack.EMPTY);
        yard.tree(16, 12, 2);
        boolean[] seen = new boolean[3];
        helper.onEachTick(() -> {
            for (LeafcutterAntEntity ant : nest.out()) {
                seen[0] |= ant.isCutting();
                seen[1] |= ant.getLoad() != null && ant.getLoad().is(Blocks.JUNGLE_LEAVES);
                seen[2] |= ant.getUp() != Direction.UP;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(nest.fungus() >= 1, "there should be fungus, out of " + nest.leaves() + " leaves, " + nest.out().size() + " ants out, trail " + nest.trail());
            helper.assertTrue(seen[0] && seen[1] && seen[2], "cut by the ants, up the tree, and carried home: " + seen[0] + seen[1] + seen[2]);
            helper.assertTrue(yard.level.getBlockState(yard.abs(MIDDLE)).getValue(LeafcutterNestBlock.FUNGUS) > 0, "you can see it in the nest");
            helper.assertBlockPresent(Blocks.JUNGLE_LEAVES, new BlockPos(15, 2, 12));
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "ants_in_the_crops", timeoutTicks = 1600, skyAccess = true)
    public static void withNothingElseTheyStartOnTheCrops(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.LEAFCUTTERS_CUT_CROPS, false);
        AntColonyBlockEntity nest = nest(yard);
        yard.person(new BlockPos(2, 1, 2), ItemStack.EMPTY);
        BlockPos wheat = MIDDLE.east(4);
        yard.set(wheat.below(), Blocks.FARMLAND);
        yard.set(wheat, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
        helper.assertTrue(nest.lookRound(yard.level) == null, "told to leave the crops alone, they find nothing");
        settings.hold(Config.LEAFCUTTERS_CUT_CROPS, true);
        Surfaces.Trail way = nest.lookRound(yard.level);
        helper.assertTrue(way != null && way.end().cell().equals(yard.abs(wheat)), "with nothing else, it's the wheat");
        BlockPos flower = MIDDLE.offset(-6, 0, 2);
        yard.set(flower, Blocks.POPPY);
        for (int i = 0; i < 8; i++) {
            way = nest.lookRound(yard.level);
            helper.assertTrue(way != null && way.end().cell().equals(yard.abs(flower)), "but they'd sooner have a flower");
        }
        yard.set(flower, Blocks.AIR);
        helper.succeedWhen(() -> {
            BlockState now = yard.level.getBlockState(yard.abs(wheat));
            helper.assertTrue(now.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(now) == 4, "a cut sets it back a little, and doesn't kill it: " + now);
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "ants_roused", timeoutTicks = 500, skyAccess = true)
    public static void disturbThemAndOutComeTheSoldiers(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        AntColonyBlockEntity nest = nest(yard);
        Player barefoot = yard.hand(ItemStack.EMPTY);
        barefoot.setPos(barefoot.position().add(2.0, 0.0, 0.0));
        nest.stock(0, 3, 0, 4);
        barefoot.setShiftKeyDown(true);
        use(yard, MIDDLE, barefoot);
        helper.assertTrue(barefoot.getInventory().countItem(Crawlies.ANT_FUNGUS.get()) == 3 && nest.out().isEmpty(), "gently does it, and they don't mind");
        barefoot.getInventory().clearContent();
        barefoot.setShiftKeyDown(false);
        nest.stock(0, 3, 0, 4);
        use(yard, MIDDLE, barefoot);
        helper.assertTrue(nest.out().size() == AntColonyBlockEntity.SOLDIERS && nest.out().stream().allMatch(LeafcutterAntEntity::isSoldier), "in a hurry, and out they come");
        helper.succeedWhen(() -> {
            helper.assertTrue(barefoot.getHealth() < barefoot.getMaxHealth(), "they should have bitten someone with no boots on");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "ants_booted", timeoutTicks = 500, skyAccess = true)
    public static void bootsKeepTheSoldiersOut(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        AntColonyBlockEntity nest = nest(yard);
        Player booted = yard.hand(ItemStack.EMPTY);
        booted.setPos(booted.position().add(1.0, 0.0, 0.0));
        booted.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        yard.level.getBlockState(yard.abs(MIDDLE)).attack(yard.level, yard.abs(MIDDLE), booted);
        helper.assertTrue(nest.out().size() == AntColonyBlockEntity.SOLDIERS, "hit the heap, and out they come");
        nest.out().get(0).hurt(yard.level.damageSources().playerAttack(booted), 1.0F);
        helper.assertTrue(nest.out().size() == AntColonyBlockEntity.SOLDIERS - 1, "one little ant");
        helper.startSequence()
                .thenIdle(120)
                .thenExecute(() -> helper.assertTrue(booted.getHealth() == booted.getMaxHealth(), "they can't get through boots"))
                .thenWaitUntil(() -> helper.assertTrue(nest.out().isEmpty(), "and in the end they go back in"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theQueenStartsAgainSomewhereElse(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Crawlies.LEAFCUTTER_NEST.get());
        BlockState nest = yard.level.getBlockState(yard.abs(MIDDLE));
        helper.assertTrue(Block.getDrops(nest, yard.level, yard.abs(MIDDLE), yard.helper.getBlockEntity(MIDDLE)).stream().anyMatch(stack -> stack.is(Crawlies.QUEEN.get())),
                "dig up the nest, and there's the queen");
        yard.set(MIDDLE.west(4).below(), Blocks.STONE);
        Player player = yard.hand(new ItemStack(Crawlies.QUEEN.get(), 3));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(yard.abs(MIDDLE.west(4).below()), Direction.UP)));
        helper.assertBlockPresent(Blocks.AIR, MIDDLE.west(4));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(yard.abs(MIDDLE.east(4).below()), Direction.UP)));
        yard.mind(MIDDLE.east(4));
        helper.assertBlockPresent(Crawlies.LEAFCUTTER_NEST.get(), MIDDLE.east(4));
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "she digs in where there's earth, and not on stone");

        BlockPos glass = MIDDLE.north(4);
        yard.set(glass, Crawlies.ANT_FARM.get());
        AntColonyBlockEntity farm = helper.getBlockEntity(glass);
        helper.assertFalse(farm.isLivedIn() || farm.addLeaves(1), "an Ant Farm's empty to begin with");
        use(yard, glass, player);
        helper.assertTrue(farm.isLivedIn() && player.getMainHandItem().getCount() == 1, "till there's a queen in it");
        helper.assertTrue(Block.getDrops(yard.level.getBlockState(yard.abs(glass)), yard.level, yard.abs(glass), farm).stream().anyMatch(stack -> stack.is(Crawlies.QUEEN.get())),
                "and she comes out of it again");
        yard.done();
    }

    @GameTest(template = YARD, batch = "ants_and_eggs", timeoutTicks = 1200, skyAccess = true)
    public static void antsMindAStickInsectsEgg(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.STICK_INSECT_HATCH_TIME, 40);
        AntColonyBlockEntity nest = nest(yard);
        yard.person(new BlockPos(2, 1, 2), ItemStack.EMPTY).setShiftKeyDown(true);
        Vec3 at = Vec3.atBottomCenterOf(yard.abs(MIDDLE.offset(4, 0, 1)));
        ItemEntity egg = new ItemEntity(yard.level, at.x, at.y, at.z, StickInsectEggItem.of(StickInsectEntity.SPECTRE), 0.0, 0.0, 0.0);
        egg.setNoPickUpDelay();
        yard.level.addFreshEntity(egg);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(nest.eggs() == 1 && !egg.isAlive(), "an ant should have fetched it in"))
                .thenWaitUntil(() -> {
                    List<StickInsectEntity> little = yard.level.getEntitiesOfClass(StickInsectEntity.class, helper.getBounds());
                    helper.assertTrue(little.size() == 1 && little.get(0).isBaby() && little.get(0).getKind() == StickInsectEntity.SPECTRE, "and minded it till it hatched");
                    helper.assertTrue(nest.eggs() == 0, "which it does once");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- Behind glass

    @GameTest(template = YARD, batch = "ant_farm", timeoutTicks = 400, skyAccess = true)
    public static void anAntFarmGrowsFungusOnWhatItsFed(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.ANT_FUNGUS_TIME, 10);
        AntColonyBlockEntity farm = farm(yard, MIDDLE);
        IItemHandler hopper = handler(yard, MIDDLE);
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.COBBLESTONE), false).getCount() == 1, "stones are no good to them");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.OAK_LEAVES, 6), false).isEmpty(), "a hopper feeds them leaves");
        Player player = yard.hand(new ItemStack(Items.DANDELION, 2));
        use(yard, MIDDLE, player);
        use(yard, MIDDLE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && farm.leaves() == 16, "and you can give them flowers yourself, " + farm.leaves());
        int workers = farm.workers();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(farm.fungus() == 4, "four pieces to a fungus, " + farm.fungus()))
                .thenExecute(() -> {
                    helper.assertTrue(farm.refuse() == 2 && farm.workers() == workers + 2 && farm.leaves() == 0 && farm.out().isEmpty(), "with Humus to spare, and more ants to do it");
                    helper.assertTrue(signal(yard, MIDDLE) == 7, "half full, says a comparator, " + signal(yard, MIDDLE));
                    CompoundTag saved = farm.saveWithoutMetadata(yard.level.registryAccess());
                    AntColonyBlockEntity again = new AntColonyBlockEntity(farm.getBlockPos(), farm.getBlockState());
                    again.loadWithComponents(saved, yard.level.registryAccess());
                    helper.assertTrue(again.fungus() == 4 && again.refuse() == 2 && again.workers() == farm.workers(), "it all keeps");
                    helper.assertTrue(hopper.extractItem(0, 64, false).isEmpty() && hopper.extractItem(1, 3, false).is(Crawlies.ANT_FUNGUS.get()) && farm.fungus() == 1,
                            "a hopper takes the fungus");
                    use(yard, MIDDLE, player);
                    use(yard, MIDDLE, player);
                    helper.assertTrue(player.getInventory().countItem(Crawlies.ANT_FUNGUS.get()) == 1 && player.getInventory().countItem(Greywater.HUMUS.get()) == 2, "or you do");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- The Terrarium

    private static TerrariumBlockEntity tank(JungleHunterYard yard, BlockPos pos, Item guest) {
        yard.set(pos, Crawlies.TERRARIUM.get());
        if (guest != null) {
            use(yard, pos, yard.hand(new ItemStack(guest)));
        }
        return yard.helper.getBlockEntity(pos);
    }

    private static void assertGuest(JungleHunterYard yard, BlockPos pos, TerrariumBlock.Guest guest) {
        yard.helper.assertTrue(yard.level.getBlockState(yard.abs(pos)).getValue(TerrariumBlock.GUEST) == guest, "there should be " + guest + " in it");
    }

    @GameTest(template = YARD, batch = "tank_tarantula", timeoutTicks = 400)
    public static void aTarantulaInATankSpinsAndFeelsFootsteps(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Mob[] cow = new Mob[1];
        Settings settings = new Settings().hold(Config.TERRARIUM_MEAL_TIME, 10).hold(Config.TERRARIUM_SENSE_RADIUS, 8);
        TerrariumBlockEntity tank = tank(yard, MIDDLE, Crawlies.TARANTULA_ITEMS.get(TarantulaEntity.GOLIATH).get());
        assertGuest(yard, MIDDLE, TerrariumBlock.Guest.TARANTULA);
        helper.assertTrue(signal(yard, MIDDLE) == 0, "all's quiet");
        IItemHandler hopper = handler(yard, MIDDLE);
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.OAK_LEAVES), true).getCount() == 1 && hopper.insertItem(0, new ItemStack(Items.CHICKEN, 3), false).isEmpty(),
                "it eats meat, not leaves");
        helper.assertTrue(hopper.extractItem(0, 1, true).isEmpty(), "a hopper doesn't take its food away");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tank.meals() == TerrariumBlockEntity.MEALS_PER_MOLT, "it should have had its three meals"))
                .thenExecute(() -> {
                    Player player = yard.hand(ItemStack.EMPTY);
                    use(yard, MIDDLE, player);
                    helper.assertTrue(player.getInventory().countItem(Items.STRING) >= 3 && player.getInventory().countItem(Crawlies.TARANTULA_MOLT.get()) == 1, "that's String, and a Molt");
                    helper.assertTrue(tank.empty().isEmpty(), "and that's all there is");
                    cow[0] = yard.still(EntityType.COW, MIDDLE.east(3));
                })
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(signal(yard, MIDDLE) == 0, "it can't feel a cow that's standing still"))
                .thenWaitUntil(() -> {
                    cow[0].setDeltaMovement(0.0, -0.08, 0.1); // down as well, or it isn't standing on anything
                    helper.assertTrue(signal(yard, MIDDLE) >= 8, "but it feels one walking by, " + signal(yard, MIDDLE));
                })
                .thenExecute(() -> {
                    Player player = yard.hand(ItemStack.EMPTY);
                    player.setShiftKeyDown(true);
                    use(yard, MIDDLE, player);
                    helper.assertTrue(player.getMainHandItem().is(Crawlies.TARANTULA_ITEMS.get(TarantulaEntity.GOLIATH).get()), "crouch, and it's yours again");
                    assertGuest(yard, MIDDLE, TerrariumBlock.Guest.EMPTY);
                    helper.assertTrue(signal(yard, MIDDLE) == 0, "an empty tank feels nothing");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "tank_scorpion", timeoutTicks = 300, skyAccess = true)
    public static void aScorpionInATankGivesVenomAndLight(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 15000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.TERRARIUM_MEAL_TIME, 10);
        TerrariumBlockEntity tank = tank(yard, MIDDLE, Crawlies.SCORPION_ITEMS.get(ScorpionEntity.BARK).get());
        assertGuest(yard, MIDDLE, TerrariumBlock.Guest.SCORPION);
        Player player = yard.hand(new ItemStack(Items.GLASS_BOTTLE, 2));
        use(yard, MIDDLE, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "there's no venom till it's been fed");
        use(yard, MIDDLE, yard.hand(new ItemStack(Items.CHICKEN)));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tank.hasVenom() && signal(yard, MIDDLE) == 15, "there should be a drop of venom"))
                .thenExecute(() -> {
                    use(yard, MIDDLE, player);
                    helper.assertTrue(player.getInventory().countItem(Crawlies.SCORPION_VENOM.get()) == 1 && !tank.hasVenom() && signal(yard, MIDDLE) == 0, "and into the bottle with it");
                })
                .thenWaitUntil(() -> {
                    BlockState state = yard.level.getBlockState(yard.abs(MIDDLE));
                    helper.assertTrue(state.getValue(TerrariumBlock.GLOWING) && state.getLightEmission(yard.level, yard.abs(MIDDLE)) == TerrariumBlock.GLOW_LIGHT,
                            "in the moonlight it glows, and lights the place up");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "tank_stick_insect", timeoutTicks = 400)
    public static void aStickInsectInATankLaysAndFeedsTheGarden(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.TERRARIUM_MEAL_TIME, 2);
        ItemStack named = new ItemStack(Crawlies.STICK_INSECT_ITEMS.get(StickInsectEntity.GREEN).get());
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Twiglet"));
        TerrariumBlockEntity tank = tank(yard, MIDDLE, null);
        tank.moveIn(named);
        assertGuest(yard, MIDDLE, TerrariumBlock.Guest.STICK_INSECT);
        helper.assertTrue(!tank.eats(new ItemStack(Items.CHICKEN)) && handler(yard, MIDDLE).insertItem(0, new ItemStack(Items.OAK_LEAVES, 16), false).isEmpty(), "leaves for a stick insect");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tank.meals() >= 15, "it should have got through them, " + tank.meals()))
                .thenExecute(() -> {
                    helper.assertTrue(signal(yard, MIDDLE) == 15, "a comparator counts what there is to take, " + signal(yard, MIDDLE));
                    CompoundTag saved = tank.saveWithoutMetadata(yard.level.registryAccess());
                    TerrariumBlockEntity again = new TerrariumBlockEntity(tank.getBlockPos(), tank.getBlockState());
                    again.loadWithComponents(saved, yard.level.registryAccess());
                    helper.assertTrue(again.meals() == tank.meals() && again.signal() == 15 && again.guest().getHoverName().getString().equals("Twiglet"), "it all keeps");
                    yard.level.destroyBlock(yard.abs(MIDDLE), true);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(yard.lying(Crawlies.FRASS.get()) >= 15, "break the tank and the Frass comes out, " + yard.lying(Crawlies.FRASS.get()));
                    helper.assertTrue(yard.lying(Crawlies.STICK_INSECT_ITEMS.get(StickInsectEntity.GREEN).get()) == 1 && yard.lying(Crawlies.TERRARIUM_ITEM.get()) == 1, "and the stick insect, and the tank");
                    helper.assertTrue(craft(helper, 3, bars(), bars(), bars(), glass(), ItemStack.EMPTY, glass(), planks(), new ItemStack(Items.SAND), planks())
                            .is(Crawlies.TERRARIUM_ITEM.get()), "it's made of bars, glass, sand and planks");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    private static ItemStack bars() {
        return new ItemStack(Items.IRON_BARS);
    }

    private static ItemStack glass() {
        return new ItemStack(Items.GLASS);
    }

    private static ItemStack planks() {
        return new ItemStack(Items.OAK_PLANKS);
    }
}
