package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.leather.RackHide;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.leather.TanningRackBlock;
import io.github.reiko45.reikosfarming.leather.TanningRackBlockEntity;
import io.github.reiko45.reikosfarming.leather.TanningVatBlock;
import io.github.reiko45.reikosfarming.leather.TanningVatBlockEntity;
import io.github.reiko45.reikosfarming.leather.VatLiquor;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for tanning: Raw Hides off cattle, scraping one on the Tanning Rack, the Tanning Vat's lime water and tan liquor, drying
 * on the rack into leather or a Hide Rug, and Tanbark off a stripped log.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TanningTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private TanningTests() {
    }

    @GameTest(template = "empty")
    public static void cattleLeaveARawHideInsteadOfLeather(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        Cow calf = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        calf.setBaby(true);
        cow.kill();
        calf.kill();
        AABB around = new AABB(helper.absolutePos(new BlockPos(-2, 0, -2)).getCenter(), helper.absolutePos(new BlockPos(6, 3, 6)).getCenter());
        helper.assertTrue(count(helper, around, Tanning.RAW_HIDE.get()) == 1, "the cow should leave one Raw Hide, and the calf none");
        helper.assertTrue(count(helper, around, Items.LEATHER) == 0, "neither should leave any leather");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFleshingKnifeScrapesAHideOnTheRack(GameTestHelper helper) {
        helper.setBlock(SPOT, Tanning.TANNING_RACK.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tanning.RAW_HIDE.get()));
        helper.useBlock(SPOT, player);
        helper.assertTrue(hide(helper) == RackHide.RAW, "the Raw Hide should be laced into the rack");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "and taken from the hand");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tanning.FLESHING_KNIFE.get()));
        for (int stroke = 1; stroke < TanningRackBlock.STROKES; stroke++) {
            helper.useBlock(SPOT, player);
            helper.assertTrue(hide(helper) == RackHide.RAW, "it takes " + TanningRackBlock.STROKES + " strokes, not " + stroke);
        }
        helper.useBlock(SPOT, player);
        helper.assertTrue(hide(helper) == RackHide.SCRAPED, "the last stroke should scrape it clean");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == TanningRackBlock.STROKES, "each stroke wears the knife by one");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertTrue(hide(helper) == RackHide.NONE, "an empty hand takes the scraped hide down");
        helper.assertTrue(player.getInventory().countItem(Tanning.SCRAPED_HIDE.get()) == 1, "into the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void limeWaterTakesTheHairOffUntilItIsSpent(GameTestHelper helper) {
        helper.setBlock(SPOT, Tanning.TANNING_VAT.get());
        TanningVatBlockEntity vat = vat(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(vat.whyNot(new ItemStack(SoilAcidity.GARDEN_LIME.get())) != null, "lime needs water to go in");
        use(helper, player, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(vat.liquor() == VatLiquor.WATER && player.getMainHandItem().is(Items.BUCKET), "a bucket of water fills it");
        helper.assertTrue(vat.whyNot(new ItemStack(Tanning.SCRAPED_HIDE.get())) != null, "plain water does nothing to a hide");
        use(helper, player, new ItemStack(SoilAcidity.GARDEN_LIME.get()));
        helper.assertTrue(vat.liquor() == VatLiquor.LIME && vat.strength() == VatLiquor.LIME_STRENGTH, "Garden Lime makes lime water");
        helper.assertTrue(helper.getBlockState(SPOT).getValue(TanningVatBlock.LIQUOR) == VatLiquor.LIME, "and shows it");
        helper.assertTrue(vat.whyNot(new ItemStack(Tanning.TANBARK.get())) != null, "tanbark won't mix with lime water");
        helper.assertTrue(vat.whyNot(new ItemStack(Tanning.RAW_HIDE.get())) != null, "a raw hide has to be scraped first");
        helper.assertTrue(vat.whyNot(new ItemStack(Tanning.DEHAIRED_HIDE.get())) != null, "lime water does nothing more to a dehaired hide");

        for (int i = 0; i < 3; i++) {
            use(helper, player, new ItemStack(Tanning.SCRAPED_HIDE.get()));
        }
        helper.assertTrue(vat.soaking().size() == 3 && helper.getBlockState(SPOT).getValue(TanningVatBlock.SOAKING), "three hides soak");
        helper.assertTrue(vat.work(TanningVatBlockEntity.soakTime()) == 2, "lime water strong enough for two turns two of them");
        helper.assertTrue(vat.strength() == 0 && vat.finishedCount() == 2, "and is spent");
        helper.assertTrue(vat.work(TanningVatBlockEntity.soakTime()) == 0, "a spent vat turns no more");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getInventory().countItem(Tanning.DEHAIRED_HIDE.get()) == 2, "an empty hand takes out the two dehaired hides");
        helper.assertTrue(vat.soaking().size() == 1, "and leaves the one still soaking");
        use(helper, player, new ItemStack(Woodlot.WOOD_ASH.get()));
        helper.assertTrue(vat.strength() == VatLiquor.LIME_STRENGTH, "Wood Ash strengthens lime water too");
        helper.assertTrue(vat.work(TanningVatBlockEntity.soakTime()) == 1, "so the last hide turns");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tanLiquorTansHidesAndPelts(GameTestHelper helper) {
        helper.setBlock(SPOT, Tanning.TANNING_VAT.get());
        TanningVatBlockEntity vat = vat(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        use(helper, player, new ItemStack(Items.WATER_BUCKET));
        use(helper, player, new ItemStack(Tanning.TANBARK.get(), 3));
        helper.assertTrue(vat.liquor() == VatLiquor.TAN && vat.strength() == VatLiquor.BARK_STRENGTH, "Tanbark makes tan liquor");
        for (int i = 1; i < 3; i++) {
            use(helper, player, player.getMainHandItem());
        }
        helper.assertTrue(vat.strength() == 3 * VatLiquor.BARK_STRENGTH, "each piece makes it stronger");
        vat.soak(new ItemStack(Tanning.DEHAIRED_HIDE.get()));
        vat.soak(new ItemStack(Tanning.SCRAPED_HIDE.get()));
        helper.assertTrue(vat.work(TanningVatBlockEntity.soakTime() / 2) == 0, "half the time isn't enough");
        helper.assertTrue(vat.work(TanningVatBlockEntity.soakTime() / 2 + 1) == 2, "the whole time is");
        List<ItemStack> out = vat.takeOut(false);
        helper.assertTrue(count(out, Tanning.TANNED_HIDE.get()) == 1, "the dehaired hide tans into a Tanned Hide");
        helper.assertTrue(count(out, Tanning.TANNED_PELT.get()) == 1, "the scraped one, hair and all, into a Tanned Pelt");
        helper.assertTrue(vat.whyNot(new ItemStack(SoilAcidity.GARDEN_LIME.get())) != null, "lime won't mix with tan liquor");

        // Emptying: a bucket takes the liquor back out once no hides are in it.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(SPOT, player);
        helper.assertTrue(vat.liquor() == VatLiquor.EMPTY, "an empty bucket empties it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tannedHidesDryIntoLeatherAndPeltsIntoRugs(GameTestHelper helper) {
        helper.setBlock(SPOT, Tanning.TANNING_RACK.get());
        TanningRackBlockEntity rack = rack(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tanning.TANNED_HIDE.get()));
        helper.useBlock(SPOT, player);
        helper.assertTrue(rack.hide() == RackHide.TANNED, "a Tanned Hide laces in to dry");
        helper.assertFalse(rack.dry(TanningRackBlockEntity.dryingTime() - 1), "it isn't dry before its time");
        helper.assertTrue(rack.dry(1) && hide(helper) == RackHide.LEATHER, "then it's leather");
        IItemHandler below = TanningRackBlockEntity.itemHandler(rack, Direction.DOWN);
        ItemStack leather = below.extractItem(0, 64, false);
        helper.assertTrue(leather.is(Items.LEATHER) && leather.getCount() == Tanning.leatherPerHide(),
                "a hopper takes " + Tanning.leatherPerHide() + " leather off it, took " + leather);
        helper.assertTrue(rack.hide() == RackHide.NONE, "leaving the rack empty");

        helper.assertTrue(TanningRackBlockEntity.itemHandler(rack, Direction.UP)
                .insertItem(0, new ItemStack(Tanning.TANNED_PELT.get()), false).isEmpty(), "a hopper can lace a pelt in");
        rack.dry(TanningRackBlockEntity.dryingTime());
        helper.assertTrue(rack.hide() == RackHide.RUG, "a pelt dries into a rug");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getInventory().countItem(Tanning.HIDE_RUG_ITEM.get()) == 1, "an empty hand takes the Hide Rug down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void strippingALogGivesTanbark(GameTestHelper helper) {
        helper.setBlock(SPOT, Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.CHERRY_LOG);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        strip(helper, player, SPOT);
        strip(helper, player, new BlockPos(1, 1, 1));
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, SPOT);
        helper.assertBlockPresent(Blocks.STRIPPED_CHERRY_LOG, new BlockPos(1, 1, 1));
        AABB around = new AABB(helper.absolutePos(new BlockPos(-1, 0, -1)).getCenter(), helper.absolutePos(new BlockPos(5, 3, 5)).getCenter());
        helper.assertTrue(count(helper, around, Tanning.TANBARK.get()) == 1, "oak bark is tanbark; cherry bark isn't");
        helper.succeed();
    }

    // ---- helpers

    private static RackHide hide(GameTestHelper helper) {
        return helper.getBlockState(SPOT).getValue(TanningRackBlock.HIDE);
    }

    private static TanningRackBlockEntity rack(GameTestHelper helper) {
        return (TanningRackBlockEntity) helper.getBlockEntity(SPOT);
    }

    private static TanningVatBlockEntity vat(GameTestHelper helper) {
        return (TanningVatBlockEntity) helper.getBlockEntity(SPOT);
    }

    /** Uses {@code stack} on the block at {@link #SPOT} (as the mock player's held item, which the use may change). */
    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(SPOT, player);
    }

    private static void strip(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.5, 0, 0), Direction.EAST, abs, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static int count(GameTestHelper helper, AABB box, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, entity -> entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
