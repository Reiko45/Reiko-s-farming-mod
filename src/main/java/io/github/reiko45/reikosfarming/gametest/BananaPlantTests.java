package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.fruit.BananaPlantBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Potted Banana Plant: bananas without HarvestCraft Trees. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BananaPlantTests {
    private static final BlockPos POT = new BlockPos(2, 1, 2);

    private BananaPlantTests() {
    }

    @GameTest(template = "empty")
    public static void aSuckerPotsUpAndFruitsAgainAndAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(POT, GreenhouseFruits.CITRUS_POT.get());
        BlockPos pos = helper.absolutePos(POT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sucker = new ItemStack(GreenhouseFruits.BANANA_SUCKER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sucker);
        helper.getBlockState(POT).useItemOn(sucker, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertBlockPresent(GreenhouseFruits.POTTED_BANANA_PLANT.get(), POT);
        helper.assertBlockProperty(POT, BananaPlantBlock.AGE, 0);
        helper.assertTrue(sucker.isEmpty(), "potting up should use the sucker");
        helper.assertTrue(GreenhouseFruits.isGreenhouseFruit(level.getBlockState(pos)), "a banana plant is greenhouse fruit");

        // It grows, flowers and fruits; cut, it gives three to five bananas and rests, grown, to fruit again.
        BananaPlantBlock block = GreenhouseFruits.POTTED_BANANA_PLANT.get();
        for (int i = 0; i < BananaPlantBlock.MAX_AGE; i++) {
            helper.assertFalse(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "not in fruit yet at stage " + i);
            block.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        }
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a plant in fruit should be ready to pick");
        List<ItemStack> picked = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add),
                "the bunch should come off");
        Item banana = BananaPlantBlock.produce();
        int bananas = count(picked, banana);
        helper.assertTrue(bananas >= 3 && bananas <= 5, "a bunch should be 3 to 5 " + banana + ", got " + picked);
        helper.assertTrue(picked.stream().allMatch(stack -> stack.is(banana) || stack.is(GreenhouseFruits.BANANA_SUCKER.get())),
                "only bananas and now and then a sucker come off, got " + picked);
        helper.assertBlockProperty(POT, BananaPlantBlock.AGE, BananaPlantBlock.GROWN_AGE);

        // This mod's bananas are bananas to HarvestCraft's recipes and Banana Bread.
        helper.assertTrue(new ItemStack(GreenhouseFruits.BANANA.get()).is(Pastries.BANANAS), "bananas are in c:crops/banana");

        // Broken, it gives back the Citrus Pot and a sucker.
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        helper.assertTrue(count(drops, GreenhouseFruits.CITRUS_POT_ITEM.get()) == 1 && count(drops, GreenhouseFruits.BANANA_SUCKER.get()) == 1,
                "a broken banana plant should drop the pot and a sucker, dropped " + drops);

        // Wandering traders sell suckers.
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom())).filter(offer -> offer != null)
                .anyMatch(offer -> offer.getResult().is(GreenhouseFruits.BANANA_SUCKER.get())), "wandering traders should sell banana suckers");
        helper.succeed();
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
