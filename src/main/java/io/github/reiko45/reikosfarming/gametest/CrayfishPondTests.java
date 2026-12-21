package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
import io.github.reiko45.reikosfarming.crayfish.CrayfishHideBlock;
import io.github.reiko45.reikosfarming.crayfish.CrayfishPonds;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.traps.FishTrapBlock;
import io.github.reiko45.reikosfarming.traps.FishTrapBlockEntity;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for crayfish ponds: the Bucket of Crayfish, Crayfish Hides and the room they give for breeding, by hand or at a Fish Feeder,
 * Fish Traps catching a pond's own crayfish, the colours crayfish come in, and the Crayfish Étouffée.
 *
 * <p>Each test builds a 3x3 pond two deep. A hide only counts once the server has filed it as a point of interest, which it does a
 * moment after it's placed, so tests with hides go on a tick later. They clean up as they finish, so neither crayfish nor hides
 * carry on into other tests.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrayfishPondTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private CrayfishPondTests() {
    }

    @GameTest(template = "empty")
    public static void aBucketKeepsTheCrayfishsColour(GameTestHelper helper) {
        buildPond(helper);
        CrayfishEntity crayfish = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1, 1, 1));
        crayfish.setVariant(CrayfishEntity.Variant.BLUE);
        crayfish.setAge(-1000);
        // What a water bucket does to it (Bucketable.bucketMobPickup), which needs a real server player.
        ItemStack bucket = crayfish.getBucketItemStack();
        crayfish.saveToBucketTag(bucket);
        crayfish.discard();
        helper.assertTrue(bucket.is(CrayfishPonds.CRAYFISH_BUCKET.get()), "scooping a crayfish should give a Bucket of Crayfish, got " + bucket);
        List<Component> tooltip = new ArrayList<>();
        bucket.getItem().appendHoverText(bucket, Item.TooltipContext.of(helper.getLevel()), tooltip, TooltipFlag.NORMAL);
        helper.assertTrue(tooltip.size() == 1 && tooltip.getFirst().getContents() instanceof TranslatableContents young
                        && young.getKey().equals("crayfish.reikosfarming.young")
                        && young.getArgs()[0] instanceof Component colour && colour.getContents() instanceof TranslatableContents name
                        && name.getKey().equals("crayfish.reikosfarming.variant.blue"),
                "the bucket should say it holds a young blue crayfish, says " + tooltip);

        ((MobBucketItem) bucket.getItem()).checkExtraContent(null, helper.getLevel(), bucket, helper.absolutePos(MIDDLE));
        List<CrayfishEntity> back = crayfish(helper);
        helper.assertTrue(back.size() == 1, "emptying the bucket should let one crayfish out, " + back.size());
        CrayfishEntity out = back.getFirst();
        helper.assertTrue(out.getVariant() == CrayfishEntity.Variant.BLUE && out.isBaby(), "it should still be young and blue");
        helper.assertTrue(out.fromBucket() && !out.removeWhenFarAway(1000.0), "a crayfish let out of a bucket should never despawn");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void crayfishBreedOnlyWhileTheirHidesHaveRoom(GameTestHelper helper) {
        buildPond(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        CrayfishEntity first = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1, 1, 1));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 8));
        first.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(first.isInLove(), "with no hide in the pond, a crayfish shouldn't breed");
        helper.assertTrue(player.getMainHandItem().getCount() == 8, "nor eat the wheat");
        first.discard();

        helper.setBlock(MIDDLE, hide());
        helper.runAfterDelay(1, () -> {
            int perHide = Config.CRAYFISH_PER_HIDE.get();
            List<CrayfishEntity> pond = new ArrayList<>();
            for (int i = 0; i < perHide; i++) {
                pond.add(helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1 + i % 3, 1, i < 3 ? 1 : 3)));
            }
            helper.assertFalse(pond.getFirst().hasShelterRoom(), perHide + " crayfish should fill one hide");
            pond.getFirst().interact(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(pond.getFirst().isInLove(), "with the hide full, a crayfish shouldn't breed");
            helper.assertTrue(CrayfishHideBlock.status(helper.getLevel(), helper.absolutePos(MIDDLE)).getContents()
                    instanceof TranslatableContents full && full.getKey().endsWith(".full"), "the hide should say it's full");

            pond.removeLast().discard();
            helper.assertTrue(pond.getFirst().hasShelterRoom(), "with one gone there's room again");
            pond.getFirst().interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(pond.getFirst().isInLove(), "with room in the hide, a crayfish should take the wheat and breed");
            helper.assertTrue(CrayfishPonds.shelterFor(helper.getLevel(), pond.getFirst().blockPosition()) == perHide,
                    "one hide should shelter " + perHide);
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aFishFeederBreedsCrayfishThatHaveAHide(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPondWithFeeder(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        CrayfishEntity mother = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1, 1, 1));
        CrayfishEntity father = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(3, 1, 3));
        mother.setVariant(CrayfishEntity.Variant.SIGNAL);
        father.setVariant(CrayfishEntity.Variant.SIGNAL);
        helper.assertTrue(feeder.feedPond(helper.getLevel(), helper.getBounds()) == null, "without a hide the feeder shouldn't breed them");

        helper.setBlock(new BlockPos(1, 1, 3), hide());
        helper.runAfterDelay(1, () -> {
            Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
            helper.assertTrue(child instanceof CrayfishEntity young && young.isBaby()
                            && EnumSet.of(CrayfishEntity.Variant.SIGNAL, CrayfishEntity.Variant.BLUE).contains(young.getVariant()),
                    "two signal crayfish by a hide should breed a young signal (or blue) crayfish, got " + child);
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aFishTrapCatchesThePondsOwnCrayfishButLeavesAPair(GameTestHelper helper) {
        buildPond(helper);
        helper.setBlock(MIDDLE, FishTraps.FISH_TRAP.get().defaultBlockState().setValue(FishTrapBlock.WATERLOGGED, true));
        FishTrapBlockEntity trap = helper.getBlockEntity(MIDDLE);
        for (BlockPos pos : List.of(new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(1, 1, 3))) {
            helper.spawn(CrayfishPonds.ENTITY.get(), pos);
        }
        CrayfishEntity young = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(3, 1, 3));
        young.setAge(-1000);

        List<ItemStack> caught = CrayfishPonds.trapFromPond(helper.getLevel(), helper.absolutePos(MIDDLE));
        helper.assertTrue(caught.stream().anyMatch(stack -> stack.is(FishTraps.RAW_CRAYFISH.get())),
                "with three grown crayfish, the trap should catch one of them as Raw Crayfish, got " + caught);
        helper.assertTrue(crayfish(helper).size() == 3, "one crayfish should have gone into the trap, " + crayfish(helper).size() + " left");
        helper.assertTrue(CrayfishPonds.trapFromPond(helper.getLevel(), helper.absolutePos(MIDDLE)).isEmpty(),
                "with a grown pair and a young one left, the trap should take none of them");
        trap.catchSomething();
        helper.assertTrue(crayfish(helper).size() == 3 && young.isAlive(), "a trap catch then comes from the water, leaving the pond be");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void crayfishColoursFollowTheClimateAndTheirParents(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        RandomSource random = RandomSource.create(42L);
        Set<CrayfishEntity.Variant> swamp = EnumSet.noneOf(CrayfishEntity.Variant.class);
        Set<CrayfishEntity.Variant> taiga = EnumSet.noneOf(CrayfishEntity.Variant.class);
        for (int i = 0; i < 200; i++) {
            swamp.add(CrayfishEntity.wildVariant(biomes.getHolderOrThrow(Biomes.SWAMP), random));
            taiga.add(CrayfishEntity.wildVariant(biomes.getHolderOrThrow(Biomes.TAIGA), random));
        }
        helper.assertFalse(swamp.contains(CrayfishEntity.Variant.SIGNAL), "warm swamps should have red swamp crayfish, not signal ones");
        helper.assertFalse(taiga.contains(CrayfishEntity.Variant.RED_SWAMP), "cool taiga should have signal crayfish, not red ones");

        buildPond(helper);
        CrayfishEntity mother = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1, 1, 1));
        CrayfishEntity father = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(3, 1, 3));
        CrayfishEntity young = helper.spawn(CrayfishPonds.ENTITY.get(), new BlockPos(1, 1, 3));
        mother.setVariant(CrayfishEntity.Variant.RED_SWAMP);
        father.setVariant(CrayfishEntity.Variant.SIGNAL);
        int blue = 0;
        Set<CrayfishEntity.Variant> seen = EnumSet.noneOf(CrayfishEntity.Variant.class);
        for (int i = 0; i < 1000; i++) {
            young.inheritVariant(mother, father, random);
            seen.add(young.getVariant());
            blue += young.getVariant() == CrayfishEntity.Variant.BLUE ? 1 : 0;
        }
        helper.assertTrue(seen.contains(CrayfishEntity.Variant.RED_SWAMP) && seen.contains(CrayfishEntity.Variant.SIGNAL),
                "young should take either parent's colour, saw " + seen);
        helper.assertTrue(blue > 0 && blue < 60, "now and then a young one should come out blue (about 1 in 50), " + blue + " in 1000");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void crayfishFoodTheEtouffeeAndHides(GameTestHelper helper) {
        var level = helper.getLevel();
        CraftingInput input = CraftingInput.of(3, 2, List.of(new ItemStack(Items.BOWL), new ItemStack(FishTraps.COOKED_CRAYFISH.get()),
                new ItemStack(FishTraps.COOKED_CRAYFISH.get()), new ItemStack(Dairy.BUTTER.get()), new ItemStack(SakeBrewing.RICE.get()),
                ItemStack.EMPTY));
        ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(CrayfishPonds.CRAYFISH_ETOUFFEE.get()), "a bowl, two cooked crayfish, butter and rice should make "
                + "a Crayfish Étouffée, got " + made);

        CraftingInput bricks = CraftingInput.of(3, 2, List.of(new ItemStack(Items.BRICK), new ItemStack(Items.BRICK),
                new ItemStack(Items.BRICK), new ItemStack(Items.BRICK), ItemStack.EMPTY, new ItemStack(Items.BRICK)));
        ItemStack hides = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, bricks, level)
                .map(recipe -> recipe.value().assemble(bricks, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(hides.is(CrayfishPonds.CRAYFISH_HIDE_ITEM.get()) && hides.getCount() == 2,
                "five bricks should make two Crayfish Hides, got " + hides);
        for (Item food : List.of(FishFarming.FISH_FOOD.get(), Soils.EARTHWORM.get(), Items.WHEAT, Items.KELP)) {
            helper.assertTrue(new ItemStack(food).is(CrayfishPonds.FOOD), "crayfish should eat " + food);
        }
        helper.succeed();
    }

    // --- Helpers

    /** A waterlogged Crayfish Hide running north to south. */
    private static BlockState hide() {
        return CrayfishPonds.CRAYFISH_HIDE.get().defaultBlockState().setValue(CrayfishHideBlock.WATERLOGGED, true);
    }

    /** Lays the test pond: 3x3 and two deep, in a stone basin. */
    private static void buildPond(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
    }

    /** The test pond with an empty Fish Feeder in the middle of its top layer. */
    private static FishFeederBlockEntity buildPondWithFeeder(GameTestHelper helper) {
        buildPond(helper);
        BlockPos feeder = new BlockPos(2, 2, 2);
        helper.setBlock(feeder, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
        return helper.getBlockEntity(feeder);
    }

    private static List<CrayfishEntity> crayfish(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CrayfishEntity.class, helper.getBounds().inflate(1.0), CrayfishEntity::isAlive);
    }

    /** Takes the pond's blocks with block entities, its hides, crayfish and items away, so nothing carries on into other tests. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = 1; y <= 2; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!helper.getBlockState(pos).is(Blocks.WATER)) {
                        helper.setBlock(pos, Blocks.AIR);
                    }
                }
            }
        }
        helper.getLevel().getEntitiesOfClass(CrayfishEntity.class, bounds).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
