package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for silver and gold crop quality. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CropQualityTests {
    private static final BlockPos CROP = new BlockPos(2, 1, 2);

    private CropQualityTests() {
    }

    @GameTest(template = "empty")
    public static void ripeCropsSometimesDropQualityProduce(GameTestHelper helper) {
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, carrots.getStateForAge(carrots.getMaxAge()));
        BlockState ripe = helper.getBlockState(CROP);
        BlockPos pos = helper.absolutePos(CROP);

        int plain = 0;
        int silver = 0;
        int gold = 0;
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : Block.getDrops(ripe, helper.getLevel(), pos, null)) {
                Quality quality = CropQuality.get(stack);
                if (quality == null) {
                    plain += stack.getCount();
                } else if (quality == Quality.SILVER) {
                    silver += stack.getCount();
                } else {
                    gold += stack.getCount();
                }
            }
        }
        // About 1,000 carrots: roughly 15% silver and 5% gold by default.
        int total = plain + silver + gold;
        helper.assertTrue(silver > total / 20 && gold > 0 && plain > total / 2,
                "expected mostly plain carrots with some silver and gold, got " + plain + " / " + silver + " / " + gold);

        // Unripe crops never give quality.
        BlockState young = carrots.getStateForAge(3);
        for (int i = 0; i < 100; i++) {
            for (ItemStack stack : Block.getDrops(young, helper.getLevel(), pos, null)) {
                helper.assertTrue(CropQuality.get(stack) == null, "unripe carrots should not have quality");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyPlainSafeFoodGetsQuality(GameTestHelper helper) {
        helper.assertTrue(CropQuality.canHaveQuality(new ItemStack(Items.CARROT)), "carrots can have quality");
        helper.assertTrue(CropQuality.canHaveQuality(new ItemStack(Items.BEETROOT)), "beetroot can have quality");
        helper.assertFalse(CropQuality.canHaveQuality(new ItemStack(Items.WHEAT)), "wheat is not food");
        helper.assertFalse(CropQuality.canHaveQuality(new ItemStack(Items.WHEAT_SEEDS)), "seeds are not food");
        helper.assertFalse(CropQuality.canHaveQuality(new ItemStack(Items.POISONOUS_POTATO)), "poisonous potatoes stay as they are");
        ItemStack named = new ItemStack(Items.CARROT);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Carl"));
        helper.assertFalse(CropQuality.canHaveQuality(named), "items with other data stay as they are");

        List<ItemStack> allGold = CropQuality.roll(new ItemStack(Items.POTATO, 5), helper.getLevel().getRandom(), 0.0, 1.0);
        helper.assertTrue(allGold.size() == 1 && allGold.getFirst().getCount() == 5 && CropQuality.get(allGold.getFirst()) == Quality.GOLD,
                "a 100% gold chance should make all 5 potatoes gold, got " + allGold);
        List<ItemStack> none = CropQuality.roll(new ItemStack(Items.POTATO, 5), helper.getLevel().getRandom(), 0.0, 0.0);
        helper.assertTrue(none.size() == 1 && CropQuality.get(none.getFirst()) == null, "0% chances should change nothing");

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            ItemStack tomato = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoitem")));
            helper.assertTrue(CropQuality.canHaveQuality(tomato), "HarvestCraft tomatoes can have quality");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void qualityFoodFillsYouUpMore(GameTestHelper helper) {
        ItemStack silver = CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.SILVER);
        ItemStack gold = CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.GOLD);
        FoodProperties plainFood = new ItemStack(Items.CARROT).get(DataComponents.FOOD);
        helper.assertTrue(plainFood.nutrition() == 3, "a plain carrot gives 3");
        helper.assertTrue(silver.get(DataComponents.FOOD).nutrition() == 4, "a silver carrot should give 4");
        helper.assertTrue(gold.get(DataComponents.FOOD).nutrition() == 5, "a gold carrot should give 5");
        helper.assertTrue(gold.get(DataComponents.FOOD).saturation() > plainFood.saturation(), "gold should give more saturation");

        // Even tiny foods get better: a potato (1) becomes 2 for silver and 3 for gold.
        helper.assertTrue(CropQuality.withQuality(new ItemStack(Items.POTATO), Quality.SILVER).get(DataComponents.FOOD).nutrition() == 2,
                "a silver potato should give 2");
        helper.assertTrue(CropQuality.withQuality(new ItemStack(Items.POTATO), Quality.GOLD).get(DataComponents.FOOD).nutrition() == 3,
                "a gold potato should give 3");

        // Eating really uses the better food.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(0);
        player.getFoodData().setSaturation(0.0F);
        gold.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 5, "eating a gold carrot should fill 5, got " + player.getFoodData().getFoodLevel());

        // The same kind and quality stack together; different qualities don't.
        ItemStack gold2 = CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.GOLD);
        helper.assertTrue(ItemStack.isSameItemSameComponents(gold2, CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.GOLD)),
                "gold carrots should stack");
        helper.assertFalse(ItemStack.isSameItemSameComponents(gold2, silver), "gold and silver should not stack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cratesKeepQualityProduce(GameTestHelper helper) {
        helper.setBlock(CROP, ModRegistries.PRODUCE_CRATE.get().defaultBlockState().setValue(ProduceCrateBlock.FACING, Direction.NORTH));
        ProduceCrateBlockEntity crate = helper.getBlockEntity(CROP);
        ItemStack gold = CropQuality.withQuality(new ItemStack(Items.CARROT, 20), Quality.GOLD);

        helper.assertTrue(crate.insert(gold, false) == 20, "a crate should take gold carrots");
        helper.assertTrue(crate.insert(new ItemStack(Items.CARROT, 5), false) == 0, "plain carrots are a different kind");
        ItemStack named = CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.GOLD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Carl"));
        helper.assertFalse(ProduceCrateBlockEntity.isStorable(named), "a named carrot should not go in a crate");

        // Saved and loaded, the carrots are still gold.
        CompoundTag saved = crate.saveCustomOnly(helper.getLevel().registryAccess());
        ProduceCrateBlockEntity copy = new ProduceCrateBlockEntity(crate.getBlockPos(), crate.getBlockState());
        copy.loadCustomOnly(saved, helper.getLevel().registryAccess());
        helper.assertTrue(copy.contents().equals(crate.contents()), "contents should survive saving, got " + copy.contents());

        // On the crate item too (when the crate is broken).
        BulkContents contents = crate.contents();
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        BulkContents decoded = BulkContents.CODEC.parse(ops, BulkContents.CODEC.encodeStart(ops, contents).getOrThrow()).getOrThrow();
        helper.assertTrue(decoded.equals(contents), "the crate item should keep gold carrots, got " + decoded);

        ItemStack out = crate.extract(64, false);
        helper.assertTrue(out.getCount() == 20 && CropQuality.get(out) == Quality.GOLD && out.get(DataComponents.FOOD).nutrition() == 5,
                "the crate should give back 20 gold carrots, got " + out);
        helper.succeed();
    }
}
