package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.grain.Grains;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import io.github.reiko45.reikosfarming.quality.Quality;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for grain quality: bronze, silver and gold wheat, rye, barley, oats and spelt, and their flour, dough and bread. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrainQualityTests {
    private static final BlockPos MILL = new BlockPos(2, 1, 2);
    private static final BlockPos TABLE = new BlockPos(1, 1, 1);

    private GrainQualityTests() {
    }

    @GameTest(template = "empty")
    public static void grainComesOutBronzeSilverOrGold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (Quality quality : Quality.values()) {
            List<ItemStack> rolled = GrainQuality.roll(new ItemStack(Items.WHEAT, 8), level.getRandom(),
                    quality == Quality.BRONZE ? 1 : 0, quality == Quality.SILVER ? 1 : 0, quality == Quality.GOLD ? 1 : 0);
            helper.assertTrue(rolled.size() == 1 && rolled.get(0).getCount() == 8 && CropQuality.get(rolled.get(0)) == quality,
                    "a sure " + quality + " roll should make all 8 wheat " + quality + ", got " + rolled);
            helper.assertFalse(rolled.get(0).has(DataComponents.FOOD), "quality doesn't make wheat food");
        }

        // Every grain's harvest rolls: each kind, from wheat to spelt, comes out with some quality among 64.
        List<Item> grains = new java.util.ArrayList<>(List.of(Items.WHEAT));
        Grains.GRAINS.forEach(grain -> grains.add(grain.grain().get()));
        BlockState wheat = ((CropBlock) Blocks.WHEAT).getStateForAge(((CropBlock) Blocks.WHEAT).getMaxAge());
        for (Item grain : grains) {
            ObjectArrayList<ItemStack> loot = new ObjectArrayList<>(List.of(new ItemStack(grain, 64), new ItemStack(Items.WHEAT_SEEDS, 2)));
            ObjectArrayList<ItemStack> harvest = CropQualityModifier.improveHarvest(loot, level, null, wheat, level.getRandom());
            int total = 0;
            boolean anyQuality = false;
            for (ItemStack stack : harvest) {
                if (stack.is(grain)) {
                    total += stack.getCount();
                    anyQuality |= CropQuality.get(stack) != null;
                } else {
                    helper.assertTrue(stack.is(Items.WHEAT_SEEDS) && CropQuality.get(stack) == null, "seeds stay plain, got " + stack);
                }
            }
            helper.assertTrue(total == 64, "all 64 " + grain + " should still be there, got " + harvest);
            helper.assertTrue(anyQuality, "some of 64 " + grain + " should come out bronze, silver or gold, got " + harvest);
        }

        // Other crops still come out silver or gold only: never bronze.
        BlockState carrots = ((CropBlock) Blocks.CARROTS).getStateForAge(((CropBlock) Blocks.CARROTS).getMaxAge());
        ObjectArrayList<ItemStack> carrotLoot = new ObjectArrayList<>(List.of(new ItemStack(Items.CARROT, 64)));
        for (ItemStack stack : CropQualityModifier.improveHarvest(carrotLoot, level, null, carrots, level.getRandom())) {
            helper.assertTrue(CropQuality.get(stack) != Quality.BRONZE, "carrots are never bronze, got " + stack);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theMillGrindsQualityGrainIntoQualityFlour(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        ItemStack goldWheat = CropQuality.withQuality(new ItemStack(Items.WHEAT, 2), Quality.GOLD);
        helper.assertTrue(mill.addGrain(goldWheat) == 2, "gold wheat should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, "gold wheat should grind");
        helper.assertTrue(mill.getFlour().is(MillTests.flour()) && CropQuality.get(mill.getFlour()) == Quality.GOLD,
                "gold wheat should grind into gold flour, got " + mill.getFlour());

        // Plain wheat waits for the gold flour to be taken out: the tray holds one quality at a time.
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, "the second gold wheat grinds too");
        helper.assertTrue(mill.getFlour().getCount() == 2 * mill.recipeFor(goldWheat).orElseThrow().value().result().getCount(),
                "gold flour stacks with gold flour, got " + mill.getFlour());
        mill.takeAll();
        helper.assertTrue(mill.addGrain(new ItemStack(Items.WHEAT, 2)) == 2, "plain wheat should go in");
        mill.grind(GrainMillBlockEntity.grindTime());
        helper.assertTrue(CropQuality.get(mill.getFlour()) == null, "plain wheat grinds into plain flour, got " + mill.getFlour());
        helper.assertTrue(mill.addGrain(CropQuality.withQuality(new ItemStack(Items.WHEAT), Quality.SILVER)) == 0,
                "silver wheat doesn't go in on top of plain wheat");

        // Rye, barley, oats and spelt keep their quality in their flours too.
        mill.takeAll();
        ItemStack silverRye = CropQuality.withQuality(new ItemStack(Grains.RYE.grain().get()), Quality.SILVER);
        helper.assertTrue(mill.addGrain(silverRye) == 1, "silver rye should go in");
        mill.grind(GrainMillBlockEntity.grindTime());
        helper.assertTrue(mill.getFlour().is(Grains.RYE.flour().get()) && CropQuality.get(mill.getFlour()) == Quality.SILVER,
                "silver rye should grind into silver Rye Flour, got " + mill.getFlour());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftingKeepsTheGrainsQuality(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Through the crafting table: two gold wheat and a plain one average to silver bread, which fills more.
        // A fake player: the crafting grid sends its result to a server player, but a mock one joining the level sets other mods off.
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "grain-quality-test"));
        player.getInventory().clearContent();
        CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(level, helper.absolutePos(TABLE)));
        ItemStack gold = CropQuality.withQuality(new ItemStack(Items.WHEAT), Quality.GOLD);
        menu.getSlot(1).set(gold.copy());
        menu.getSlot(2).set(gold.copy());
        menu.getSlot(3).set(new ItemStack(Items.WHEAT));
        ItemStack bread = menu.getSlot(0).getItem();
        helper.assertTrue(bread.is(Items.BREAD) && CropQuality.get(bread) == Quality.SILVER,
                "2 gold wheat and 1 plain should craft silver bread, got " + bread);
        helper.assertTrue(bread.get(DataComponents.FOOD).nutrition() > Items.BREAD.components().get(DataComponents.FOOD).nutrition(),
                "silver bread should fill more than plain bread");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> stack.is(Items.BREAD) && CropQuality.get(stack) == Quality.SILVER),
                "shift-clicking should take the silver bread");
        menu.getSlot(1).set(new ItemStack(Items.WHEAT));
        menu.getSlot(2).set(new ItemStack(Items.WHEAT));
        menu.getSlot(3).set(new ItemStack(Items.WHEAT));
        helper.assertTrue(CropQuality.get(menu.getSlot(0).getItem()) == null, "plain wheat crafts plain bread");

        // Flour carries its quality into dough, by the average: bronze, silver and gold flour make silver dough.
        Item flour = MillTests.flour();
        CraftingInput mixed = CraftingInput.of(2, 2, List.of(CropQuality.withQuality(new ItemStack(flour), Quality.BRONZE),
                CropQuality.withQuality(new ItemStack(flour), Quality.SILVER), CropQuality.withQuality(new ItemStack(flour), Quality.GOLD),
                new ItemStack(Items.WATER_BUCKET)));
        ItemStack dough = GrainQuality.crafted(new ItemStack(BakeryOvenTests.dough(), 3), mixed);
        helper.assertTrue(CropQuality.get(dough) == Quality.SILVER && dough.getCount() == 3, "should make 3 silver dough, got " + dough);
        // Something that doesn't take grain quality (a hay bale) stays plain.
        CraftingInput goldWheat = CraftingInput.of(1, 1, List.of(CropQuality.withQuality(new ItemStack(Items.WHEAT), Quality.GOLD)));
        helper.assertTrue(CropQuality.get(GrainQuality.crafted(new ItemStack(Items.HAY_BLOCK), goldWheat)) == null, "a hay bale has no quality");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void qualityFlourBakesBetterBread(GameTestHelper helper) {
        ItemStack goldFlour = CropQuality.withQuality(new ItemStack(MillTests.flour(), 2), Quality.GOLD);
        // A flatbread of plain flour isn't bread to the oven, but one of gold flour is: +3 for its flour, and +2 in a roaring oven.
        helper.assertFalse(BreadQuality.judge(List.of(new ItemStack(MillTests.flour(), 2)), 1.0F).bread(), "plain flour alone isn't bread");
        BreadQuality.Judgement cold = BreadQuality.judge(List.of(goldFlour), 0.0F);
        helper.assertTrue(cold.bread() && cold.ingredients() == 3 && cold.quality() == Quality.SILVER, "gold flour in a cold oven bakes silver, got " + cold);
        BreadQuality.Judgement roaring = BreadQuality.judge(List.of(goldFlour), 1.0F);
        helper.assertTrue(roaring.quality() == Quality.GOLD, "gold flour in a roaring oven bakes gold, got " + roaring);

        // Gold dough counts like any other gold ingredient; plain dough still counts for nothing.
        ItemStack goldDough = CropQuality.withQuality(new ItemStack(BakeryOvenTests.dough()), Quality.GOLD);
        helper.assertTrue(BreadQuality.judge(List.of(goldDough), 0.0F).ingredients() == 3, "gold dough is worth 3");
        helper.assertTrue(BreadQuality.judge(List.of(new ItemStack(BakeryOvenTests.dough())), 0.0F).ingredients() == 0, "plain dough is worth 0");
        helper.succeed();
    }
}
