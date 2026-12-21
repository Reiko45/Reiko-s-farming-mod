package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.frog.FrogHunting;
import io.github.reiko45.reikosfarming.frog.FrogPonds;
import io.github.reiko45.reikosfarming.frog.PondLampBlock;
import io.github.reiko45.reikosfarming.frog.PondLampBlockEntity;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.mixin.TadpoleAccessor;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spread.Spreads;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for frog ponds: frog legs from frogs and the dishes made of them, Earthworms as frog food, frogs eating the bugs on crops,
 * and the Pond Lamp feeding tadpoles and bringing frogs into breeding condition.
 *
 * <p>Each test does all its work in the tick it starts and clears its frogs and tadpoles away before it finishes, so neither the
 * frogs' own wandering nor frogs from neighbouring tests get in the way.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FrogPondTests {
    /** The lamp, on the bank at the pond's west edge. */
    private static final BlockPos LAMP = new BlockPos(0, 3, 2);

    private FrogPondTests() {
    }

    @GameTest(template = "empty")
    public static void frogsGiveFrogLegsCookedIfTheyDiedOnFire(GameTestHelper helper) {
        buildPond(helper);
        Frog frog = helper.spawn(EntityType.FROG, new BlockPos(1, 3, 0));
        List<ItemStack> drops = roll(helper.getLevel(), frog);
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(FrogPonds.RAW_FROG_LEGS.get())), "a frog should drop Raw Frog Legs, got " + drops);
        frog.setRemainingFireTicks(100);
        List<ItemStack> burnt = roll(helper.getLevel(), frog);
        helper.assertTrue(burnt.stream().anyMatch(stack -> stack.is(FrogPonds.COOKED_FROG_LEGS.get())),
                "a frog that died on fire should drop Cooked Frog Legs, got " + burnt);
        helper.assertTrue(new ItemStack(Soils.EARTHWORM.get()).is(ItemTags.FROG_FOOD) && frog.isFood(new ItemStack(Soils.EARTHWORM.get())),
                "frogs should breed on Earthworms");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void frogLegsCookFryAndMakeProvencale(GameTestHelper helper) {
        var level = helper.getLevel();
        SingleRecipeInput raw = new SingleRecipeInput(new ItemStack(FrogPonds.RAW_FROG_LEGS.get()));
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            ItemStack cooked = level.getRecipeManager().getRecipeFor(type, raw, level)
                    .map(recipe -> recipe.value().assemble(raw, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(cooked.is(FrogPonds.COOKED_FROG_LEGS.get()), "raw frog legs should cook (" + type + "), got " + cooked);
        }
        var fried = level.getRecipeManager().byKey(ReikosFarming.id("frying/fried_frog_legs"));
        helper.assertTrue(fried.isPresent() && fried.get().value() instanceof FryingRecipe frying
                        && frying.matches(raw, level) && frying.getResultItem(level.registryAccess()).is(FrogPonds.FRIED_FROG_LEGS.get()),
                "raw frog legs should fry into Fried Frog Legs");

        ItemStack cookedLegs = new ItemStack(FrogPonds.COOKED_FROG_LEGS.get());
        CraftingInput input = CraftingInput.of(2, 2, List.of(cookedLegs, cookedLegs.copy(), new ItemStack(Spreads.GARLIC_BUTTER.get()),
                new ItemStack(KitchenHerbs.PARSLEY.herb().get())));
        ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(FrogPonds.FROG_LEGS_PROVENCALE.get()),
                "two cooked frog legs, garlic butter and parsley should make Frog Legs Provençale, got " + made);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void frogsGoAfterAndEatTheBugsOnCrops(GameTestHelper helper) {
        if (!CropDiseases.enabled() || FrogPonds.pestRadius() < 4) {
            helper.succeed(); // crop diseases are off (or frogs barely look) in this config: nothing to eat
            return;
        }
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        BlockPos crop = new BlockPos(4, 2, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3));
        BlockPos cropAt = helper.absolutePos(crop);
        helper.assertTrue(CropDiseases.infect(level, cropAt, Affliction.PESTS), "bugs should get on the wheat");

        Frog frog = helper.spawn(EntityType.FROG, new BlockPos(0, 1, 2));
        FrogHunting.tick(frog, level);
        helper.assertTrue(frog.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                        .map(target -> target.getTarget().currentBlockPosition().equals(cropAt)).orElse(false),
                "a frog four blocks off should set off for the buggy wheat");
        helper.assertTrue(CropDiseases.getAffliction(level, cropAt) == Affliction.PESTS, "it can't reach the bugs from there yet");

        frog.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 2.5)));
        FrogHunting.tick(frog, level);
        helper.assertTrue(CropDiseases.getAffliction(level, cropAt) == null, "within reach of its tongue, the frog should eat the bugs");
        helper.assertTrue(frog.getPose() == Pose.USING_TONGUE, "it should use its tongue");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void thePondLampFeedsTadpolesAndBringsFrogsIntoBreeding(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PondLampBlockEntity lamp = buildPondWithLamp(helper);
        Tadpole tadpole = helper.spawn(EntityType.TADPOLE, new BlockPos(2, 1, 2));
        int before = ((TadpoleAccessor) tadpole).reikosfarming$ticksLeftUntilAdult();
        Frog first = helper.spawn(EntityType.FROG, new BlockPos(1, 3, 0));
        Frog second = helper.spawn(EntityType.FROG, new BlockPos(3, 3, 4));

        PondLampBlockEntity.Feeding fed = lamp.feed(level);
        helper.assertTrue(fed.tadpoles() == 1, "the lamp should feed the tadpole, fed " + fed.tadpoles());
        int after = ((TadpoleAccessor) tadpole).reikosfarming$ticksLeftUntilAdult();
        helper.assertTrue(after < before, "a fed tadpole should grow faster: " + before + " ticks to go before, " + after + " after");
        for (int i = 0; i < 40 && !(first.isInLove() && second.isInLove()); i++) {
            lamp.feed(level);
        }
        helper.assertTrue(first.isInLove() && second.isInLove(), "fed again and again, both frogs should come into breeding condition");
        helper.assertTrue(lamp.status(level).getContents() instanceof TranslatableContents status && !status.getKey().endsWith("_full"),
                "with three in the pond it shouldn't be full");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void thePondLampStopsBreedingFrogsWhenThePondIsFull(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PondLampBlockEntity lamp = buildPondWithLamp(helper);
        List<Frog> frogs = new ArrayList<>();
        int max = FrogPonds.lampMaxFrogs();
        for (int i = 0; i < max; i++) {
            // Round the bank, clear of the lamp.
            frogs.add(helper.spawn(EntityType.FROG, new BlockPos(1 + i % 4, 3, i / 4 % 2 == 0 ? 0 : 4)));
        }
        for (int i = 0; i < 20; i++) {
            lamp.feed(level);
        }
        helper.assertTrue(frogs.stream().noneMatch(Frog::isInLove), "with " + max + " frogs the pond is full: none should breed");
        helper.assertTrue(lamp.status(level).getContents() instanceof TranslatableContents status && status.getKey().endsWith("_full"),
                "the lamp should say the pond is full");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void thePondLampLightsAtNightAndFeedsAfterDark(GameTestHelper helper) {
        PondLampBlockEntity lamp = buildPondWithLamp(helper);
        Tadpole tadpole = helper.spawn(EntityType.TADPOLE, new BlockPos(2, 1, 2));
        int before = ((TadpoleAccessor) tadpole).reikosfarming$ticksLeftUntilAdult();
        lamp.step(20, false);
        helper.assertFalse(helper.getBlockState(LAMP).getValue(PondLampBlock.LIT), "by day the lamp should be dark");
        lamp.step(FrogPonds.lampFeedTime() * 2, false);
        helper.assertTrue(((TadpoleAccessor) tadpole).reikosfarming$ticksLeftUntilAdult() == before, "by day it shouldn't feed the pond");

        lamp.step(20, true);
        helper.assertTrue(helper.getBlockState(LAMP).getValue(PondLampBlock.LIT), "by night the lamp should light");
        lamp.step(FrogPonds.lampFeedTime(), true);
        helper.assertTrue(((TadpoleAccessor) tadpole).reikosfarming$ticksLeftUntilAdult() < before, "after dark it should feed the tadpole");
        cleanUp(helper);
    }

    // --- Helpers

    /** What {@code frog} would drop, killed now. */
    private static List<ItemStack> roll(ServerLevel level, Entity frog) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(((Frog) frog).getLootTable());
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, frog)
                .withParameter(LootContextParams.ORIGIN, frog.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(LootContextParamSets.ENTITY);
        return table.getRandomItems(params);
    }

    /** Lays a 3x3 pond two deep in a stone basin, the bank round it at y 3. */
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

    /** The test pond with a Pond Lamp on its west bank, facing the water. */
    private static PondLampBlockEntity buildPondWithLamp(GameTestHelper helper) {
        buildPond(helper);
        helper.setBlock(LAMP, FrogPonds.POND_LAMP.get().defaultBlockState()
                .setValue(PondLampBlock.FACING, net.minecraft.core.Direction.EAST).setValue(PondLampBlock.LIT, false));
        return helper.getBlockEntity(LAMP);
    }

    /** Takes the frogs, tadpoles, items and lamp away, so nothing carries on into other tests. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(2.0);
        helper.getLevel().getEntitiesOfClass(Frog.class, bounds).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(Tadpole.class, bounds).forEach(Entity::discard);
        if (helper.getBlockState(LAMP).getBlock() instanceof PondLampBlock) {
            helper.setBlock(LAMP, Blocks.AIR);
        }
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
