package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.heirloom.HeirloomTrait;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.insect.BugNetItem;
import io.github.reiko45.reikosfarming.insect.ButterflyEntity;
import io.github.reiko45.reikosfarming.insect.ButterflyKind;
import io.github.reiko45.reikosfarming.insect.CaughtInsectItem;
import io.github.reiko45.reikosfarming.insect.FireflyEntity;
import io.github.reiko45.reikosfarming.insect.FireflyJarBlock;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.insect.InsectSpawning;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for butterflies and fireflies: which beds draw them, butterflies pollinating crops, catching them with a Bug Net and
 * letting them go, and the Firefly Jar.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GardenInsectTests {
    /** The middle of the 5×5 bed. */
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);
    private static final List<BlockPos> BED = List.of(new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(0, 1, 4), new BlockPos(4, 1, 4),
            new BlockPos(2, 1, 0), new BlockPos(0, 1, 2), new BlockPos(4, 1, 2), new BlockPos(2, 1, 4), new BlockPos(1, 1, 1), new BlockPos(3, 1, 3));

    private GardenInsectTests() {
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void insectsComeToFlowerBedsInTheWarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos spot = helper.absolutePos(SPOT);
        if (level.getBiome(spot).value().getBaseTemperature() < Config.INSECT_MIN_TEMPERATURE.get()) {
            helper.succeed(); // too cold a test world for them
            return;
        }
        int needed = Config.INSECT_FLOWERS.get();
        if (needed > BED.size()) {
            helper.succeed(); // more flowers needed than this bed has room for, in this world's config
            return;
        }
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        // Long grass draws fireflies, but not butterflies.
        for (BlockPos pos : BED.subList(0, needed)) {
            helper.setBlock(pos, Blocks.SHORT_GRASS);
        }
        helper.assertTrue(InsectSpawning.spawnAt(level, spot, spot, true) == null, "grass alone doesn't draw butterflies");
        int butterflyLimit = Config.BUTTERFLY_LIMIT.get();
        int fireflyLimit = Config.FIREFLY_LIMIT.get();
        double warmth = Config.INSECT_MIN_TEMPERATURE.get();
        try {
            Config.FIREFLY_LIMIT.set(InsectSpawning.wildNear(level, spot, FireflyEntity.class) + 1);
            GardenInsect firefly = InsectSpawning.spawnAt(level, spot, spot, false);
            helper.assertTrue(firefly instanceof FireflyEntity, "long grass draws fireflies");
            helper.assertFalse(firefly.isReleased(), "a wild firefly isn't kept");
            helper.assertTrue(InsectSpawning.spawnAt(level, spot, spot, false) == null, "no more than fireflyLimit about");

            // One flower short of a bed, then a bed.
            for (BlockPos pos : BED.subList(0, needed - 1)) {
                helper.setBlock(pos, Blocks.POPPY);
            }
            for (BlockPos pos : BED.subList(needed - 1, needed)) {
                helper.setBlock(pos, Blocks.AIR);
            }
            Config.BUTTERFLY_LIMIT.set(InsectSpawning.wildNear(level, spot, ButterflyEntity.class) + 1);
            helper.assertTrue(InsectSpawning.spawnAt(level, spot, spot, true) == null, "a flower short, no butterflies");
            helper.setBlock(BED.get(needed - 1), Blocks.CORNFLOWER);
            helper.assertTrue(InsectSpawning.countPlants(level, spot, GardenInsects.BUTTERFLY_FLOWERS) == needed, "the bed has its flowers");
            // Not in the cold.
            Config.INSECT_MIN_TEMPERATURE.set(2.0);
            helper.assertTrue(InsectSpawning.spawnAt(level, spot, spot, true) == null, "no butterflies where it's too cold");
            Config.INSECT_MIN_TEMPERATURE.set(warmth);

            GardenInsect butterfly = InsectSpawning.spawnAt(level, spot, spot, true);
            helper.assertTrue(butterfly instanceof ButterflyEntity, "a flower bed draws a butterfly");
            helper.assertTrue(butterfly.getHome().equals(butterfly.blockPosition()), "it makes its home where it came");
            helper.assertTrue(InsectSpawning.spawnAt(level, spot, spot, true) == null, "no more than butterflyLimit about");
        } finally {
            Config.BUTTERFLY_LIMIT.set(butterflyLimit);
            Config.FIREFLY_LIMIT.set(fireflyLimit);
            Config.INSECT_MIN_TEMPERATURE.set(warmth);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void butterfliesPollinateCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(SPOT.below(), Blocks.FARMLAND);
        helper.setBlock(SPOT, Blocks.WHEAT);
        BlockPos crop = helper.absolutePos(SPOT);
        helper.assertFalse(GardenInsects.butterflyNear(level, crop, 1), "no butterflies yet");
        ButterflyEntity butterfly = butterfly(helper, SPOT.east(), ButterflyKind.CABBAGE_WHITE);
        boolean pollinating = Config.BUTTERFLY_POLLINATION.get();
        try {
            Config.BUTTERFLY_POLLINATION.set(true);
            helper.assertTrue(GardenInsects.butterflyNear(level, crop, 1), "a butterfly beside it");
            helper.assertTrue(Pollination.isPollinated(level, crop), "a butterfly pollinates the crop like a bee");
            helper.assertTrue(Heirlooms.favours(level, crop, HeirloomTrait.FLAVOR, List.of()), "which makes for flavorful heirloom seed");
            Config.BUTTERFLY_POLLINATION.set(false);
            helper.assertFalse(GardenInsects.butterflyNear(level, crop, 1), "unless butterflyPollination is off");
        } finally {
            Config.BUTTERFLY_POLLINATION.set(pollinating);
            butterfly.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bugNetCatchesThemAndTheyStayWhereTheyAreLetGo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "bug-catcher"));
        ItemStack net = new ItemStack(GardenInsects.BUG_NET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, net);
        try {
            // Netted, a Peacock comes into the inventory as a Peacock Butterfly, and the net wears a little.
            ButterflyEntity peacock = butterfly(helper, SPOT, ButterflyKind.PEACOCK);
            BugNetItem.catchInsect(player, peacock, InteractionHand.MAIN_HAND);
            helper.assertTrue(peacock.isRemoved(), "the butterfly is caught");
            CaughtInsectItem peacockItem = GardenInsects.butterflyItem(ButterflyKind.PEACOCK);
            helper.assertTrue(player.getInventory().countItem(peacockItem) == 1, "and in the inventory as a Peacock Butterfly");
            helper.assertTrue(net.getDamageValue() == 1, "the net wears a little");

            // Swinging the net at one catches it instead of hurting it.
            FireflyEntity firefly = GardenInsects.FIREFLY_ENTITY.get().create(level);
            firefly.moveTo(Vec3.atCenterOf(helper.absolutePos(SPOT)));
            level.addFreshEntity(firefly);
            helper.assertFalse(firefly.hurt(level.damageSources().playerAttack(player), 1.0F), "a net doesn't hurt it");
            helper.assertTrue(firefly.isRemoved() && player.getInventory().countItem(GardenInsects.FIREFLY.get()) == 1, "it catches it");
            // Hit with anything else it's only a bug.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            FireflyEntity swatted = GardenInsects.FIREFLY_ENTITY.get().create(level);
            swatted.moveTo(Vec3.atCenterOf(helper.absolutePos(SPOT)));
            level.addFreshEntity(swatted);
            swatted.hurt(level.damageSources().playerAttack(player), 1.0F);
            helper.assertTrue(player.getInventory().countItem(GardenInsects.FIREFLY.get()) == 1, "a bare hand doesn't catch it");
            swatted.discard();

            // Let go on a block, it stays round there for good, still a Peacock.
            helper.setBlock(SPOT.below(), Blocks.GRASS_BLOCK);
            ItemStack caught = new ItemStack(peacockItem);
            player.setItemInHand(InteractionHand.MAIN_HAND, caught);
            BlockPos ground = helper.absolutePos(SPOT.below());
            caught.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
            helper.assertTrue(caught.isEmpty(), "the butterfly is let go");
            List<ButterflyEntity> released = level.getEntitiesOfClass(ButterflyEntity.class, new AABB(helper.absolutePos(SPOT)).inflate(1));
            helper.assertTrue(released.size() == 1, "one butterfly let go, found " + released.size());
            ButterflyEntity again = released.getFirst();
            helper.assertTrue(again.getKind() == ButterflyKind.PEACOCK, "it's still a Peacock, not " + again.getKind());
            helper.assertTrue(again.isReleased() && !again.removeWhenFarAway(1000.0), "a butterfly let go stays");
            helper.assertTrue(again.getHome().equals(helper.absolutePos(SPOT)), "round where it was let go");

            // It keeps its kind and home when the world is saved.
            CompoundTag saved = again.saveWithoutId(new CompoundTag());
            ButterflyEntity loaded = GardenInsects.BUTTERFLY.get().create(level);
            loaded.load(saved);
            helper.assertTrue(loaded.getKind() == ButterflyKind.PEACOCK && loaded.getHome().equals(again.getHome()) && loaded.isReleased(),
                    "a saved butterfly keeps its kind and home");
            helper.assertTrue(ButterflyKind.byName(ButterflyKind.BRIMSTONE.getSerializedName()) == ButterflyKind.BRIMSTONE, "kinds by name");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fireflyJarGlowsAndLetsThemGo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack firefly = new ItemStack(GardenInsects.FIREFLY.get());
        ItemStack jar = HotPepperTests.craft(level, List.of(new ItemStack(Items.GLASS_BOTTLE), firefly, firefly, firefly));
        helper.assertTrue(jar.is(GardenInsects.FIREFLY_JAR_ITEM.get()), "three fireflies in a glass bottle make a Firefly Jar, got " + jar);

        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, GardenInsects.FIREFLY_JAR.get());
        BlockState state = helper.getBlockState(SPOT);
        helper.assertTrue(state.getLightEmission() == FireflyJarBlock.LIGHT, "a Firefly Jar is a little lantern");
        helper.assertFalse(state.getValue(FireflyJarBlock.HANGING), "standing");
        BlockState hanging = state.setValue(FireflyJarBlock.HANGING, true);
        helper.setBlock(SPOT.above(), Blocks.STONE);
        helper.assertTrue(hanging.canSurvive(level, helper.absolutePos(SPOT)), "it can hang under a block");
        helper.setBlock(SPOT.above(), Blocks.AIR);
        helper.assertFalse(hanging.canSurvive(level, helper.absolutePos(SPOT)), "but not from nothing");

        // Opened, the fireflies fly out to stay, and the bottle comes back.
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "jar-opener"));
        try {
            BlockPos pos = helper.absolutePos(SPOT);
            state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            helper.assertBlockNotPresent(GardenInsects.FIREFLY_JAR.get(), SPOT);
            helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the glass bottle comes back");
            List<FireflyEntity> out = level.getEntitiesOfClass(FireflyEntity.class, new AABB(pos).inflate(1));
            helper.assertTrue(out.size() == FireflyJarBlock.FIREFLIES, "three fireflies fly out, found " + out.size());
            helper.assertTrue(out.stream().allMatch(GardenInsect::isReleased), "and stay");
            // They blink: never brighter than full, and dark while resting.
            FireflyEntity one = out.getFirst();
            for (int tick = 0; tick < FireflyEntity.BLINK; tick++) {
                float glow = one.glow(tick);
                helper.assertTrue(glow >= 0.0F && glow <= 1.0F, "glow stays between 0 and 1, was " + glow);
            }
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    /** A butterfly of {@code kind} let go at {@code at}, as if from a net. */
    private static ButterflyEntity butterfly(GameTestHelper helper, BlockPos at, ButterflyKind kind) {
        ServerLevel level = helper.getLevel();
        ButterflyEntity butterfly = GardenInsects.BUTTERFLY.get().create(level);
        butterfly.moveTo(Vec3.atCenterOf(helper.absolutePos(at)));
        butterfly.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(at)), MobSpawnType.SPAWN_EGG, null);
        butterfly.setKind(kind);
        butterfly.setHome(helper.absolutePos(at));
        butterfly.setPersistenceRequired();
        level.addFreshEntity(butterfly);
        return butterfly;
    }

    private static void clear(GameTestHelper helper) {
        AABB area = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(GardenInsect.class, area).forEach(GardenInsect::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
