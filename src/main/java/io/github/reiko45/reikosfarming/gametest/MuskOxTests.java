package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.muskox.MuskOxEntity;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for musk oxen: combing out their qiviut, its growing back and shedding, Qiviut Yarn, and the herd's ring. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MuskOxTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);

    private MuskOxTests() {
    }

    // ---- qiviut

    @GameTest(template = "empty")
    public static void aQiviutCombCombsQiviutIntoYourInventoryOnceAndShearsDont(GameTestHelper helper) {
        MuskOxEntity muskOx = muskOx(helper, ANIMAL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(muskOx, InteractionHand.MAIN_HAND);
        helper.assertFalse(muskOx.isCombed() || player.getInventory().countItem(MuskOxen.QIVIUT.get()) > 0,
                "shears only cut the guard hair: no qiviut");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MuskOxen.QIVIUT_COMB.get()));
        player.interactOn(muskOx, InteractionHand.MAIN_HAND);
        int combed = player.getInventory().countItem(MuskOxen.QIVIUT.get());
        helper.assertTrue(combed >= MuskOxEntity.MIN_QIVIUT && combed <= MuskOxEntity.MIN_QIVIUT + MuskOxEntity.EXTRA_QIVIUT,
                "combing it gives one to three Qiviut straight into the inventory, got " + combed);
        helper.assertTrue(muskOx.isCombed() && player.getMainHandItem().getDamageValue() == 1, "it's combed out, and the comb wears");
        player.interactOn(muskOx, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(MuskOxen.QIVIUT.get()) == combed, "a combed musk ox gives no more");

        MuskOxEntity calf = muskOx(helper, new BlockPos(0, 1, 0));
        calf.setAge(-24000);
        helper.assertTrue(calf.comb(player).isEmpty() && !calf.isCombed(), "a calf is too young to comb");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void qiviutGrowsBackFasterInTheColdAndNotInTheHeat(GameTestHelper helper) {
        MuskOxEntity muskOx = muskOx(helper, ANIMAL);
        helper.assertFalse(muskOx.comb(null).isEmpty(), "it should comb");
        int seconds = MuskOxen.qiviutRegrowTime() / 40;
        for (int i = 0; i < seconds * 4; i++) {
            muskOx.growCoat(Yaks.Climate.HOT);
        }
        helper.assertTrue(muskOx.isCombed() && muskOx.qiviutGrowth() == 0, "it doesn't grow back at all in the heat");
        for (int i = 0; i < seconds - 1; i++) {
            muskOx.growCoat(Yaks.Climate.COLD);
        }
        helper.assertTrue(muskOx.isCombed(), "not quite back yet");
        muskOx.growCoat(Yaks.Climate.COLD);
        helper.assertFalse(muskOx.isCombed(), "back in half a day where it snows");

        muskOx.comb(null);
        for (int i = 0; i < seconds; i++) {
            muskOx.growCoat(Yaks.Climate.MILD);
        }
        helper.assertTrue(muskOx.isCombed() && muskOx.ticksUntilQiviut() == MuskOxen.qiviutRegrowTime() / 2,
                "half as fast where it's mild, " + muskOx.ticksUntilQiviut() + " ticks to go");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aMuskOxShedsATuftOfQiviutAndKeepsItsCoatThroughASave(GameTestHelper helper) {
        MuskOxEntity muskOx = muskOx(helper, ANIMAL);
        ItemStack tuft = muskOx.shed();
        helper.assertTrue(tuft.is(MuskOxen.QIVIUT.get()) && muskOx.isCombed(), "shedding drops a tuft of qiviut and leaves it combed");
        AABB around = new AABB(helper.absolutePos(ANIMAL)).inflate(2.0);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, item -> item.getItem().is(MuskOxen.QIVIUT.get()))
                .size() == 1, "the tuft lies on the ground");
        helper.assertTrue(muskOx.shed().isEmpty(), "and there's nothing left to shed");

        CompoundTag tag = muskOx.saveWithoutId(new CompoundTag());
        MuskOxEntity copy = MuskOxen.ENTITY.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.isCombed(), "it should still be combed after a save");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void qiviutSpinsIntoTwiceAsMuchOfTheWarmestYarn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack qiviut = new ItemStack(MuskOxen.QIVIUT.get());
        var spun = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), new SingleRecipeInput(qiviut), level);
        helper.assertTrue(spun.isPresent(), "Qiviut spins on the Spinning Wheel");
        ItemStack yarn = spun.get().value().assemble(new SingleRecipeInput(qiviut), level.registryAccess());
        helper.assertTrue(yarn.is(Knitting.QIVIUT_YARN.get()) && yarn.getCount() == MuskOxen.YARN_PER_QIVIUT,
                "one Qiviut spins into two Qiviut Yarn, got " + yarn);
        helper.assertTrue(YarnKind.of(yarn) == YarnKind.QIVIUT && yarn.is(Knitting.YARN), "it's qiviut yarn");
        helper.assertTrue(SpinningWheelBlockEntity.colorOf(yarn) == MuskOxen.NATURAL_QIVIUT_COLOR, "in qiviut's own soft brown");
        ItemStack red = spun.get().value().assemble(new SingleRecipeInput(Dyeing.dyed(qiviut.copy(), DyeColor.RED)), level.registryAccess());
        helper.assertTrue(Dyeing.colorOf(red) == DyeColor.RED, "dyed qiviut spins dyed yarn, got " + red);
        helper.assertTrue(qiviut.is(Dyeing.VAT_DYEABLE), "the Dye Vat takes Qiviut");

        ItemStack y = new ItemStack(Knitting.QIVIUT_YARN.get());
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack sweater = craft(helper, Arrays.asList(y, n, y, y, y, y, y, y, y));
        helper.assertTrue(sweater.is(Knitting.SWEATER.get()) && sweater.get(Knitting.KNIT_YARN.get()) == YarnKind.QIVIUT,
                "qiviut yarn knits a qiviut sweater, got " + sweater);
        helper.assertTrue(ColdWeather.warmthOf(sweater) == 5, "a qiviut sweater has warmth 5 (2, and 3 for qiviut), not "
                + ColdWeather.warmthOf(sweater));
        var color = sweater.get(DataComponents.DYED_COLOR);
        helper.assertTrue(color != null && color.rgb() == MuskOxen.NATURAL_QIVIUT_COLOR, "it's qiviut brown, got " + color);
        helper.succeed();
    }

    // ---- the ring

    @GameTest(template = "empty")
    public static void withMuskOxRingOffAnAlarmDoesNothing(GameTestHelper helper) {
        MuskOxEntity muskOx = muskOx(helper, ANIMAL);
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        boolean before = Config.MUSK_OX_RING.get();
        try {
            Config.MUSK_OX_RING.set(false);
            muskOx.alarm(stranger);
            helper.assertFalse(muskOx.isRingedUp(), "with muskOxRing off they don't ring up");
        } finally {
            Config.MUSK_OX_RING.set(before);
        }
        helper.assertFalse(MuskOxEntity.isPredator(stranger), "a player isn't a predator");
        cleanUp(helper);
    }

    /** In a batch of its own, so no other test's musk oxen are near enough to join its ring. */
    @GameTest(template = "empty", batch = "musk_ox_ring", timeoutTicks = 300)
    public static void hurtOneAndTheGrownOnesRingUpRoundTheirCalf(GameTestHelper helper) {
        if (!MuskOxen.rings()) {
            cleanUp(helper);
            return;
        }
        List<MuskOxEntity> grown = new ArrayList<>();
        for (BlockPos pos : List.of(new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(1, 1, 3))) {
            grown.add(helper.spawn(MuskOxen.ENTITY.get(), pos));
        }
        MuskOxEntity calf = helper.spawn(MuskOxen.ENTITY.get(), ANIMAL);
        calf.setAge(-24000);
        // The one that hurts them stands off outside the ring, so it isn't in the way of a place in it.
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 9));
        // Hurt a little after they're spawned (a hurt in a mob's first tick has the same timestamp its goals start from).
        helper.runAfterDelay(10, () -> grown.get(0).hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F));
        helper.succeedWhen(() -> {
            helper.assertTrue(calf.isRingedUp(), "the calf is in the ring");
            double radius = MuskOxEntity.ringRadius(grown.get(0).ring());
            for (MuskOxEntity ox : grown) {
                helper.assertTrue(ox.isRingedUp() && ox.threat() == golem, "every grown one rings up against what hurt the first");
                double distance = Math.sqrt(ox.distanceToSqr(calf.getX(), ox.getY(), calf.getZ()));
                helper.assertTrue(Math.abs(distance - radius) < 0.9, "each stands round the calf, " + distance + " from it");
            }
            helper.getLevel().getEntitiesOfClass(IronGolem.class, helper.getBounds().inflate(8.0)).forEach(IronGolem::discard);
            discardAll(helper);
        });
    }

    /** In a batch of its own, so its wolf alarms no other test's musk oxen. */
    @GameTest(template = "empty", batch = "musk_ox_wolf", timeoutTicks = 200)
    public static void aWolfNearTheHerdRingsItUpAndGetsButted(GameTestHelper helper) {
        if (!MuskOxen.rings()) {
            cleanUp(helper);
            return;
        }
        MuskOxEntity muskOx = helper.spawn(MuskOxen.ENTITY.get(), ANIMAL);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 1, 3));
        helper.assertTrue(MuskOxEntity.isPredator(wolf), "a wild wolf is a predator");
        helper.succeedWhen(() -> {
            helper.assertTrue(muskOx.isRingedUp() && muskOx.threat() == wolf, "the wolf should ring it up");
            helper.assertTrue(wolf.getHealth() < wolf.getMaxHealth(), "and get a butt from its horns");
            discardAll(helper);
        });
    }

    // ---- helpers

    /** A grown musk ox at {@code pos}, with its AI off. */
    private static MuskOxEntity muskOx(GameTestHelper helper, BlockPos pos) {
        MuskOxEntity muskOx = helper.spawn(MuskOxen.ENTITY.get(), pos);
        muskOx.setNoAi(true);
        return muskOx;
    }

    private static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    private static void discardAll(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(8.0);
        helper.getLevel().getEntitiesOfClass(Entity.class, bounds, entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Entity.class, bounds, entity -> !(entity instanceof Player)).forEach(Entity::discard);
        helper.succeed();
    }
}
