package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.smallpet.Aviaries;
import io.github.reiko45.reikosfarming.smallpet.AviaryFeederBlock;
import io.github.reiko45.reikosfarming.smallpet.AviaryFeederBlockEntity;
import io.github.reiko45.reikosfarming.smallpet.BudgieEntity;
import io.github.reiko45.reikosfarming.smallpet.SmallPets;
import io.github.reiko45.reikosfarming.woodland.Birdsong;
import io.github.reiko45.reikosfarming.woodland.Woodlands;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Tests for the aviary: which rooms are one, that birds stay in it, and what the Aviary Feeder does for them. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AviaryTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final long MORNING = 2000L;
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    /** From the feeder to the wall. */
    private static final int REACH = 4;
    private static final BlockPos DOOR = MIDDLE.north(REACH);

    private AviaryTests() {
    }

    /** An aviary of mesh, seven blocks across and five high inside, with a feeder in the middle and a door in the north side. */
    private static AviaryFeederBlockEntity aviary(JungleHunterYard yard) {
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-REACH, 0, -REACH), MIDDLE.offset(REACH, 5, REACH))) {
            boolean wall = Math.abs(pos.getX() - MIDDLE.getX()) == REACH || Math.abs(pos.getZ() - MIDDLE.getZ()) == REACH || pos.getY() == MIDDLE.getY() + 5;
            if (wall && !pos.equals(DOOR) && !pos.equals(DOOR.above())) {
                yard.set(pos, SmallPets.AVIARY_MESH.get());
            }
        }
        BlockState door = SmallPets.AVIARY_DOOR.get().defaultBlockState();
        yard.set(DOOR, door);
        yard.set(DOOR.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        yard.set(MIDDLE, SmallPets.AVIARY_FEEDER.get());
        return yard.helper.getBlockEntity(MIDDLE);
    }

    @GameTest(template = YARD, batch = "aviary_walls", skyAccess = true)
    public static void aClosedRoomIsAnAviaryAndAHoleIsFound(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        AviaryFeederBlockEntity feeder = aviary(yard);
        Player player = yard.hand(ItemStack.EMPTY);
        feeder.lookRound(yard.level);
        helper.assertTrue(feeder.aviary() != null && feeder.aviary().size() == 7 * 7 * 5 - 1, "it's closed all round: " + (feeder.aviary() == null ? feeder.hole() : feeder.aviary().size()));
        ShoreYard.assertSays(helper, feeder.status(player), "block.reikosfarming.aviary_feeder.ready", "it says so");

        DoorBlock door = SmallPets.AVIARY_DOOR.get();
        door.setOpen(null, yard.level, helper.getBlockState(DOOR), yard.abs(DOOR), true);
        feeder.lookRound(yard.level);
        BlockPos hole = feeder.hole();
        helper.assertTrue(feeder.aviary() == null && hole != null && (hole.equals(yard.abs(DOOR)) || hole.equals(yard.abs(DOOR.above()))), "somebody left the door open: " + hole + ", not " + yard.abs(DOOR));
        ShoreYard.assertSays(helper, feeder.status(player), "block.reikosfarming.aviary_feeder.hole", "it says where");
        door.setOpen(null, yard.level, helper.getBlockState(DOOR), yard.abs(DOOR), false);

        BlockPos gone = MIDDLE.offset(4, 3, 1);
        yard.set(gone, Blocks.AIR);
        feeder.lookRound(yard.level);
        helper.assertTrue(yard.abs(gone).equals(feeder.hole()), "a hole in the side: " + feeder.hole() + ", not " + yard.abs(gone));
        yard.set(gone, Blocks.GLASS_PANE);
        BlockPos roof = MIDDLE.offset(-1, 5, 2);
        yard.set(roof, Blocks.AIR);
        feeder.lookRound(yard.level);
        helper.assertTrue(yard.abs(roof).equals(feeder.hole()), "and in the roof: " + feeder.hole() + ", not " + yard.abs(roof));
        yard.set(roof, Blocks.GLASS);
        feeder.lookRound(yard.level);
        helper.assertTrue(feeder.aviary() != null, "glass will do to mend it");
        yard.done();
    }

    @GameTest(template = YARD, batch = "aviary_cage", skyAccess = true)
    public static void aCupboardIsNoAviary(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 2, 1))) {
            yard.set(pos, Blocks.GLASS);
        }
        yard.set(MIDDLE.above(), Blocks.AIR);
        yard.set(MIDDLE, SmallPets.AVIARY_FEEDER.get());
        AviaryFeederBlockEntity feeder = helper.getBlockEntity(MIDDLE);
        feeder.lookRound(yard.level);
        helper.assertTrue(feeder.aviary() == null, "there's no room to fly in there");
        ShoreYard.assertSays(helper, feeder.status(yard.hand(ItemStack.EMPTY)), "block.reikosfarming.aviary_feeder.small", "it says that");
        yard.done();
    }

    @GameTest(template = YARD, batch = "aviary_birds", skyAccess = true, timeoutTicks = 900)
    public static void birdsStayInTheirAviary(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        AviaryFeederBlockEntity feeder = aviary(yard);
        feeder.lookRound(yard.level);
        List<ShoreBird> birds = List.of(yard.put(SmallPets.BUDGIE, MIDDLE.offset(2, 0, 2)), yard.put(SmallPets.CANARY, MIDDLE.offset(-2, 0, 2)),
                yard.put(Woodlands.NIGHTINGALE, MIDDLE.offset(2, 0, -2)), yard.put(Woodlands.CUCKOO, MIDDLE.offset(-2, 0, -2)));
        int[] flights = new int[birds.size()];
        int[] sat = new int[birds.size()];
        boolean[] flying = new boolean[birds.size()];
        helper.onEachTick(() -> {
            for (int i = 0; i < flying.length; i++) {
                ShoreBird bird = birds.get(i);
                if (bird.isFlying() && !flying[i]) {
                    flights[i]++;
                } else if (!bird.isFlying()) {
                    sat[i]++;
                }
                flying[i] = bird.isFlying();
            }
        });
        for (int when = 100; when < 800; when += 100) {
            // Somebody frightens them.
            helper.runAfterDelay(when, () -> birds.forEach(bird -> {
                if (!bird.isFlying()) {
                    bird.flush(bird.position().add(1.0, 0.0, 0.0));
                }
            }));
        }
        helper.runAfterDelay(880, () -> {
            for (int i = 0; i < flying.length; i++) {
                ShoreBird bird = birds.get(i);
                helper.assertTrue(bird.isAlive() && Aviaries.around(bird) == feeder.aviary(), "it should still be in there, " + yard.doing(bird));
                helper.assertTrue(flights[i] >= 3 && sat[i] > 100, "it flies about and comes down again: " + flights[i] + " times, sitting for " + sat[i] + ", " + yard.doing(bird));
            }
            helper.assertTrue(feeder.birdCount() == 4 && feeder.kindCount() == 4, "the feeder has counted them: " + feeder.birdCount());
            Birdsong.forget(yard.level);
            yard.done();
        });
    }

    @GameTest(template = YARD, batch = "aviary_nests", skyAccess = true)
    public static void birdsInAnAviaryAreFedAndNest(GameTestHelper helper) {
        Settings settings = new Settings().hold(Config.AVIARY_BREED_CHANCE, 1.0).hold(Config.AVIARY_FEATHER_CHANCE, 1.0);
        JungleHunterYard.atTime(helper.getLevel(), MORNING);
        JungleHunterYard yard = new JungleHunterYard(helper);
        AviaryFeederBlockEntity feeder = aviary(yard);
        BudgieEntity one = yard.still(SmallPets.BUDGIE, MIDDLE.offset(2, 0, 2));
        BudgieEntity other = yard.still(SmallPets.BUDGIE, MIDDLE.offset(-2, 0, 2));
        one.setKind(BudgieEntity.BLUE);
        other.setKind(BudgieEntity.BLUE);
        feeder.lookRound(yard.level);
        helper.assertTrue(feeder.birdCount() == 2 && feeder.hasRoom(), "there's room for more: " + feeder.birdCount());
        feeder.care(yard.level);
        helper.assertTrue(yard.lying(Items.FEATHER) == 1, "a feather on the floor");
        helper.assertTrue(yard.level.getEntitiesOfClass(BudgieEntity.class, helper.getBounds()).size() == 2, "nobody nests on an empty stomach");

        Player player = yard.hand(new ItemStack(Items.WHEAT_SEEDS, 20));
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && feeder.seeds().getCount() >= 18, "seeds in the feeder, but for what they've had already: " + feeder.seeds());
        IItemHandler hopper = yard.level.getCapability(Capabilities.ItemHandler.BLOCK, yard.abs(MIDDLE), Direction.UP);
        helper.assertTrue(hopper != null && ItemHandlerHelper.insertItem(hopper, new ItemStack(Items.WHEAT_SEEDS, 20), false).isEmpty(), "a hopper can do that");
        helper.assertBlockProperty(MIDDLE, AviaryFeederBlock.SEED, 2);
        feeder.lookRound(yard.level);
        helper.assertTrue(!one.isHungry() && !other.isHungry(), "they've eaten");
        int seeds = feeder.seeds().getCount();
        feeder.care(yard.level);
        List<BudgieEntity> all = yard.level.getEntitiesOfClass(BudgieEntity.class, helper.getBounds());
        helper.assertTrue(all.size() == 3 && all.stream().filter(BudgieEntity::isBaby).count() == 1 && all.stream().allMatch(bird -> bird.getKind().equals(BudgieEntity.BLUE)), "and there's a chick: " + all);
        helper.assertTrue(feeder.seeds().getCount() == seeds - 4, "it takes seeds to raise one");
        settings.back();
        yard.done();
    }

    @GameTest(template = YARD, batch = "aviary_chorus", skyAccess = true)
    public static void threeKindsOfBirdSingTheSunUp(GameTestHelper helper) {
        JungleHunterYard.atTime(helper.getLevel(), 200L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        Birdsong.forget(yard.level);
        ServerPlayer player = WetlandBirdTests.present(helper, 3.5, 3.5);
        AviaryFeederBlockEntity feeder = aviary(yard);
        yard.still(SmallPets.BUDGIE, MIDDLE.offset(2, 0, 2));
        yard.still(SmallPets.CANARY, MIDDLE.offset(-2, 0, 2));
        feeder.lookRound(yard.level);
        helper.assertTrue(feeder.kindCount() == 2 && !player.hasEffect(MobEffects.DIG_SPEED), "two are no choir");
        yard.still(Woodlands.NIGHTINGALE, MIDDLE.offset(2, 0, -2));
        feeder.lookRound(yard.level);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED) && Birdsong.heardNear(yard.level, yard.abs(MIDDLE)), "three are");
        ShoreYard.assertSays(helper, feeder.status(player), "block.reikosfarming.aviary_feeder.choir", "it says so");
        player.removeAllEffects();
        feeder.lookRound(yard.level);
        helper.assertFalse(player.hasEffect(MobEffects.DIG_SPEED), "once a morning");
        Birdsong.forget(yard.level);
        WetlandBirdTests.gone(yard.level, player);
        yard.done();
    }
}
