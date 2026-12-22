package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.jungle.SlothEntity;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for sloths: up a tree and under a branch, down again in their own good time; moss brushed out of them; one carried about on
 * somebody's back; and a baby holding on to its mother. They run in a {@link JungleHunterYard}, in a batch of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlothTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "sloths";
    /** A leafy branch in the middle of the yard, six blocks up. */
    private static final BlockPos BRANCH = MIDDLE.above(5);
    private static long timeBefore;

    private SlothTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MORNING);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 2400)
    public static void aSlothOnTheGroundClimbsATreeAndHangsInIt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(8, 8, 6);
        SlothEntity sloth = yard.put(Jungles.SLOTH, new BlockPos(11, 1, 11));
        helper.assertTrue(sloth.getState() == SlothEntity.State.GROUND, "it starts out on the ground");
        boolean[] climbed = new boolean[1];

        helper.onEachTick(() -> climbed[0] |= sloth.getState() == SlothEntity.State.CLIMBING);
        helper.succeedWhen(() -> {
            helper.assertTrue(sloth.isHanging() && climbed[0], "it should climb the tree and hang from a branch, it's " + sloth.getState() + ", "
                    + yard.doing(sloth));
            helper.assertTrue(yard.height(sloth) > 3.5 && SlothEntity.isPerch(yard.level, BlockPos.containing(sloth.getX(),
                    sloth.getY() + sloth.getBbHeight() + 0.1, sloth.getZ())), "right under the leaves");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 800)
    public static void itComesDownInItsOwnGoodTime(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.leaves(BRANCH);
        yard.leaves(BRANCH.east(6));
        SlothEntity sloth = yard.put(Jungles.SLOTH, MIDDLE);
        sloth.hangFrom(yard.abs(BRANCH));
        sloth.setDownIn(20);
        SlothEntity unlucky = yard.put(Jungles.SLOTH, MIDDLE.east(6));
        unlucky.hangFrom(yard.abs(BRANCH.east(6)));

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(sloth.isHanging() && unlucky.isHanging(), "they hang there");
                    helper.setBlock(BRANCH.east(6), Blocks.AIR);
                })
                .thenExecuteAfter(40, () -> helper.assertTrue(sloth.getState() == SlothEntity.State.LOWERING
                        && unlucky.getState() == SlothEntity.State.LOWERING && yard.height(sloth) > 1.0 && yard.height(unlucky) > 1.0,
                        "one with an errand, and one whose branch is gone, let themselves down slowly"))
                .thenWaitUntil(() -> helper.assertTrue(sloth.onGround() && unlucky.onGround() && yard.lying(Composting.MANURE.get()) == 1,
                        "the one on an errand leaves manure under its tree, " + yard.doing(sloth)))
                .thenExecute(() -> {
                    helper.assertTrue(sloth.getHealth() == sloth.getMaxHealth() && unlucky.getHealth() == unlucky.getMaxHealth()
                            && !unlucky.isNoGravity(), "and nobody's hurt");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void mossGrowsOnItAndBrushesOut(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SlothEntity sloth = yard.still(Jungles.SLOTH, MIDDLE);
        sloth.setLook(SlothEntity.Kind.TWO_TOED, true);
        sloth.setMoss(SlothEntity.MAX_MOSS + 5);
        CompoundTag saved = new CompoundTag();
        sloth.saveWithoutId(saved);
        SlothEntity copy = Jungles.SLOTH.get().create(yard.level);
        helper.assertTrue(copy != null, "a sloth can be made");
        copy.load(saved);
        helper.assertTrue(copy.getKind() == SlothEntity.Kind.TWO_TOED && copy.isFemale() && copy.getMoss() == SlothEntity.MAX_MOSS,
                "it's the same sloth after it's been saved");

        ItemStack brush = new ItemStack(AnimalCare.GROOMING_BRUSH.get());
        Player player = yard.hand(brush);
        sloth.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(sloth.getMoss() == 0 && yard.lying(Items.MOSS_CARPET) == 4, "brushed, it gives four Moss Carpets");
        sloth.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(yard.lying(Items.MOSS_CARPET) == 4, "and no more till it's grown again");
        sloth.setMoss(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        sloth.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(yard.lying(Items.MOSS_CARPET) == 6 && player.getMainHandItem().getDamageValue() == 1, "shears do too");
        yard.done();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void oneRidesOnYourBackAndIsHungFromABranch(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.leaves(BRANCH);
        SlothEntity sloth = yard.still(Jungles.SLOTH, MIDDLE);
        SlothEntity other = yard.still(Jungles.SLOTH, MIDDLE.east(2));
        FakePlayer player = yard.person(MIDDLE.south(), ItemStack.EMPTY);
        sloth.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(SlothEntity.carriedBy(player) == null, "it isn't picked up by accident");
        player.setShiftKeyDown(true);
        sloth.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(SlothEntity.carriedBy(player) == sloth && sloth.getVehicle() == player, "crouching with an empty hand picks it up");
        helper.assertFalse(other.climbOnto(player), "one's enough");

        BlockPos branch = yard.abs(BRANCH);
        helper.assertTrue(sloth.setDown(new BlockHitResult(Vec3.atBottomCenterOf(branch), Direction.DOWN, branch, false)), "there's room for it there");
        helper.assertTrue(sloth.isHanging() && !sloth.isPassenger() && sloth.isNoGravity()
                && Math.abs(sloth.getY() + sloth.getBbHeight() - branch.getY()) < 0.01, "it hangs from the branch it's put on");
        helper.assertTrue(SlothEntity.carriedBy(player) == null, "off their back");

        helper.assertTrue(sloth.climbOnto(player), "and up again, straight off the branch");
        BlockPos ground = yard.abs(MIDDLE.below());
        yard.set(MIDDLE, Blocks.STONE);
        helper.assertFalse(sloth.setDown(new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)), "it doesn't fit inside a stone");
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertTrue(sloth.setDown(new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false))
                && sloth.getState() == SlothEntity.State.GROUND && !sloth.isPassenger() && yard.height(sloth) < 0.1, "on the ground is fine too");
        yard.done();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true, timeoutTicks = 300)
    public static void aBabyHoldsOnToItsMother(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.leaves(BRANCH);
        yard.leaves(BRANCH.east(4));
        SlothEntity mother = yard.still(Jungles.SLOTH, MIDDLE);
        SlothEntity father = yard.still(Jungles.SLOTH, MIDDLE.east(4));
        mother.hangFrom(yard.abs(BRANCH));
        father.hangFrom(yard.abs(BRANCH.east(4)));
        helper.assertTrue(mother.isFood(new ItemStack(Items.JUNGLE_LEAVES)) && !mother.isFood(new ItemStack(Items.APPLE)), "leaves are what they like");
        mother.setInLove(null);
        father.setInLove(null);

        helper.succeedWhen(() -> {
            List<SlothEntity> babies = yard.level.getEntitiesOfClass(SlothEntity.class, new AABB(yard.abs(MIDDLE)).inflate(10.0), SlothEntity::isBaby);
            helper.assertTrue(babies.size() == 1, "two of them fed leaves have a baby, not " + babies.size());
            helper.assertTrue(babies.getFirst().getVehicle() instanceof SlothEntity parent && parent.isHanging(), "that clings on where they hang");
            helper.assertFalse(mother.isInLove() || father.isInLove(), "and that's that");
            yard.clear();
        });
    }
}
