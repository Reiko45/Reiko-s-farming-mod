package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for fishing ponds: the Fish Feeder breeding the fish in its pond, and fishing there.
 *
 * <p>Each test builds a 3x3 pond two blocks deep on a stone floor, walled in stone (18 water
 * blocks, room for 4 fish), with the feeder standing in the water in the middle of the top layer. Breeding and catching are called
 * with the test's own bounds, and each test cleans up in the same tick, so neither the feeder's
 * timer nor fish from neighbouring tests get in the way.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FishPondTests {
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);
    /** Water blocks in the test pond, the feeder's own block included. */
    private static final int POND_WATER = 18;

    private FishPondTests() {
    }

    @GameTest(template = "empty")
    public static void feederBreedsAPairOfFish(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 10);
        Cod first = helper.spawn(EntityType.COD, new BlockPos(1, 1, 1));
        Cod second = helper.spawn(EntityType.COD, new BlockPos(3, 1, 3));

        Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
        helper.assertTrue(child instanceof Cod, "a pair of cod should hatch a cod, got " + child);
        helper.assertTrue(child.isPersistenceRequired(), "a hatched fish should never despawn");
        helper.assertTrue(fish(helper).size() == 3, "there should be three cod now, " + fish(helper).size());
        helper.assertTrue(feeder.food() == 9, "one food should be used, " + feeder.food() + " left");
        helper.assertTrue(Math.min(child.distanceTo(first), child.distanceTo(second)) < 1.5F, "the new fish should hatch next to a parent");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void feederNeedsTwoOfAKind(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 10);
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.SALMON, new BlockPos(3, 1, 3));

        helper.assertTrue(feeder.feedPond(helper.getLevel(), helper.getBounds()) == null, "a cod and a salmon can't breed");
        helper.assertTrue(feeder.food() == 10, "no food should be used");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void feederStopsWhenThePondIsFull(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 20);
        int capacity = FishFeederBlockEntity.capacity(helper.getLevel(), helper.getBounds());
        helper.assertTrue(capacity == Math.min(POND_WATER / FishFeederBlockEntity.WATER_PER_FISH,
                Config.FISH_POND_MAX_FISH.get()), "18 water blocks should hold 4 fish, not " + capacity);
        helper.spawn(EntityType.SALMON, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.SALMON, new BlockPos(3, 1, 3));

        int hatched = 0;
        while (hatched < 20 && feeder.feedPond(helper.getLevel(), helper.getBounds()) != null) {
            hatched++;
        }
        helper.assertTrue(fish(helper).size() == capacity, "the pond should fill up to " + capacity + " fish, has " + fish(helper).size());
        helper.assertTrue(feeder.food() == 20 - hatched, "only the fish that hatched should use food");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void kindWithFewestFishBreedsFirst(GameTestHelper helper) {
        buildPond(helper, 10);
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 2));
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 3));
        helper.spawn(EntityType.SALMON, new BlockPos(3, 1, 1));
        helper.spawn(EntityType.SALMON, new BlockPos(3, 1, 3));

        List<Mob> pair = PondFishing.choosePair(fish(helper), Vec3.atCenterOf(helper.absolutePos(FEEDER)));
        helper.assertTrue(pair.size() == 2 && pair.stream().allMatch(mob -> mob.getType() == EntityType.SALMON),
                "the salmon, fewer, should breed first, got " + pair);
        Mob spare = PondFishing.catchable(fish(helper), Vec3.atCenterOf(helper.absolutePos(FEEDER)));
        helper.assertTrue(spare != null && spare.getType() == EntityType.COD, "a rod should catch a cod, the kind there are most of");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void tropicalFishMixTheirParentsColours(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 10);
        TropicalFish mother = helper.spawn(EntityType.TROPICAL_FISH, new BlockPos(1, 1, 1));
        TropicalFish father = helper.spawn(EntityType.TROPICAL_FISH, new BlockPos(3, 1, 3));
        paint(mother, TropicalFish.Pattern.KOB, DyeColor.RED, DyeColor.WHITE);
        paint(father, TropicalFish.Pattern.FLOPPER, DyeColor.BLUE, DyeColor.YELLOW);

        Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
        helper.assertTrue(child instanceof TropicalFish, "two tropical fish should hatch a tropical fish");
        TropicalFish baby = (TropicalFish) child;
        helper.assertTrue(baby.getVariant() == TropicalFish.Pattern.KOB || baby.getVariant() == TropicalFish.Pattern.FLOPPER,
                "the pattern should come from a parent, got " + baby.getVariant());
        helper.assertTrue(baby.getBaseColor() == DyeColor.RED || baby.getBaseColor() == DyeColor.BLUE,
                "the base colour should come from a parent, got " + baby.getBaseColor());
        helper.assertTrue(baby.getPatternColor() == DyeColor.WHITE || baby.getPatternColor() == DyeColor.YELLOW,
                "the pattern colour should come from a parent, got " + baby.getPatternColor());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fishingCatchesSpareFishButLeavesAPair(GameTestHelper helper) {
        buildPond(helper, 0);
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.COD, new BlockPos(2, 1, 2));
        helper.spawn(EntityType.COD, new BlockPos(3, 1, 3));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 hook = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));

        List<ItemStack> caught = PondFishing.catchFrom(helper.getLevel(), helper.getBounds(), hook, player);
        helper.assertTrue(caught.stream().anyMatch(stack -> stack.is(Items.COD)), "a spare cod should be caught as raw cod, got " + caught);
        helper.assertTrue(fish(helper).size() == 2, "the caught cod should leave the pond, " + fish(helper).size() + " left");
        helper.assertTrue(PondFishing.catchFrom(helper.getLevel(), helper.getBounds(), hook, player).isEmpty(),
                "the last pair should be left to breed");
        helper.assertTrue(fish(helper).size() == 2, "both cod should still be there");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void hookFindsTheFeedersPond(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 0);
        Vec3 inPond = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        var found = PondFishing.feederCovering(helper.getLevel(), inPond);
        helper.assertTrue(found.isPresent() && found.get() == feeder, "a hook in the pond should find its feeder");
        Vec3 farAway = inPond.add(0, 40, 0);
        helper.assertTrue(PondFishing.feederCovering(helper.getLevel(), farAway).isEmpty(), "a hook far away should find no feeder");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void feederFillsByHandAndFromHoppers(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 0);
        helper.assertFalse(helper.getBlockState(FEEDER).getValue(FishFeederBlock.FILLED), "an empty feeder should look empty");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 40));
        helper.useBlock(FEEDER, player);
        helper.assertTrue(feeder.food() == 40 && player.getMainHandItem().isEmpty(), "the carrots should go into the feeder");
        helper.assertTrue(helper.getBlockState(FEEDER).getValue(FishFeederBlock.FILLED), "a feeder with food should look full");

        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(FEEDER), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the feeder");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT_SEEDS, 10), false).isEmpty(), "seeds should go in beside the carrots");
        helper.assertTrue(handler.insertItem(2, new ItemStack(ModRegistries.ANIMAL_FEED.get(), 5), false).isEmpty(), "Animal Feed should go in");
        helper.assertTrue(handler.insertItem(3, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt is no fish food");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "hoppers should not take the food back out");
        helper.assertTrue(feeder.food() == 55, "the feeder should hold 55 food, has " + feeder.food());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void breakingTheFeederDropsItsFood(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper, 0);
        feeder.insert(new ItemStack(Items.BEETROOT, 12), false);
        helper.getLevel().destroyBlock(helper.absolutePos(FEEDER), true);
        helper.assertItemEntityPresent(Items.BEETROOT, FEEDER, 3.0);
        helper.assertItemEntityPresent(FishPonds.FISH_FEEDER_ITEM.get(), FEEDER, 3.0);
        cleanUp(helper);
    }

    // --- Helpers

    /**
     * Lays a stone floor, walls a 3x3 pond two deep in stone on it, fills it with water, and stands
     * a feeder with {@code wheat} wheat seeds in the middle of the top layer.
     */
    private static FishFeederBlockEntity buildPond(GameTestHelper helper, int wheat) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
        helper.setBlock(FEEDER, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
        FishFeederBlockEntity feeder = helper.getBlockEntity(FEEDER);
        if (wheat > 0) {
            feeder.insert(new ItemStack(Items.WHEAT_SEEDS, wheat), false);
        }
        return feeder;
    }

    private static List<Mob> fish(GameTestHelper helper) {
        return PondFishing.fishIn(helper.getLevel(), helper.getBounds());
    }

    private static void paint(TropicalFish fish, TropicalFish.Pattern pattern, DyeColor base, DyeColor stripes) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TropicalFish.BUCKET_VARIANT_TAG, pattern.getPackedId() & 0xFFFF | (base.getId() & 0xFF) << 16 | (stripes.getId() & 0xFF) << 24);
        fish.loadFromBucketTag(tag);
    }

    /** Takes the pond's feeder, fish and items away, so nothing carries on into other tests. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        if (helper.getLevel().getBlockEntity(helper.absolutePos(FEEDER)) instanceof FishFeederBlockEntity) {
            helper.setBlock(FEEDER, Blocks.AIR);
        }
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds, mob -> mob.getType().is(FishPonds.POND_FISH)).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
