package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brew;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.brewing.CaskContents;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for mead: honey fermenting in the crock, and mead ageing in the Ale Cask. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MeadTests {
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos CASK = new BlockPos(3, 1, 2);
    private static final int LONG_ENOUGH = 20_000;

    private MeadTests() {
    }

    @GameTest(template = "empty")
    public static void honeyFermentsIntoMeadInTheCrock(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HONEY_BOTTLE, 4));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getContents().is(Items.HONEY_BOTTLE) && crock.getContents().getCount() == 4, "the honey should go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_BRINE, "honey needs water, got " + crock.status());
        crock.fillWithWater();
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with water it should ferment");
        crock.ferment(20);
        helper.assertFalse(crock.isFinished(), "a second isn't long enough");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.isFinished() && crock.getContents().is(Brewing.MEAD.get()) && crock.getContents().getCount() == 4,
                "four honey bottles should turn into four Mead, got " + crock.getContents());
        helper.assertTrue(crock.getWater() == 0, "the water is used up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meadAgesInAnAleCaskIntoAgedMead(GameTestHelper helper) {
        AleCaskBlockEntity cask = placeCask(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.MEAD.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "pouring the mead should give the bottle back");
        helper.assertTrue(cask.isMead() && cask.getStage() == AleCaskBlock.Stage.ALE && cask.getBottles() == 1,
                "the cask should hold a bottle of mead, ageing");
        helper.assertBlockProperty(CASK, AleCaskBlock.BREW, Brew.MEAD);
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.ALE);
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(cask.addMead(), "more mead goes in while it's young");
        }

        cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.AGED, "the mead should have aged, is " + cask.getStage());
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.AGED);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Brewing.AGED_MEAD.get()), "a bottle should fill with Aged Mead");
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(cask.drawOff().is(Brewing.AGED_MEAD.get()), "the rest should be Aged Mead too");
        }
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.EMPTY && !cask.isMead(), "the last bottle empties the cask");
        helper.assertBlockProperty(CASK, AleCaskBlock.BREW, Brew.ALE);
        helper.assertTrue(cask.addWort(), "an emptied mead cask takes wort again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCaskHoldsAleOrMeadButNotBoth(GameTestHelper helper) {
        AleCaskBlockEntity cask = placeCask(helper);
        cask.addWort();
        helper.assertFalse(cask.addMead(), "no mead on top of wort");
        cask.ferment(ticksFor(cask, 2 * AleCaskBlockEntity.fermentTime()));
        helper.assertFalse(cask.addMead(), "no mead on top of ale");
        for (int i = 0; i < AleCaskBlockEntity.BOTTLES_PER_BUCKET; i++) {
            cask.drawOff();
        }

        helper.assertTrue(cask.addMead(), "an empty cask takes mead");
        helper.assertFalse(cask.addWort(), "no wort on top of mead");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.WORT_BUCKET.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Brewing.WORT_BUCKET.get()), "the wort should stay in its bucket");

        // Topping up shares the cask's age out over the new bottle.
        cask.ferment(100);
        float before = cask.getProgress();
        cask.addMead();
        helper.assertTrue(Math.abs(cask.getProgress() - before / 2) < 0.01, "a second bottle should halve the age, got " + cask.getProgress());
        cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
        helper.assertFalse(cask.addMead(), "no fresh mead on top of aged mead");
        helper.assertFalse(cask.canTakeMead(), "the aged mead must be drawn off first");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrokenCaskKeepsItsMead(GameTestHelper helper) {
        AleCaskBlockEntity cask = placeCask(helper);
        for (int i = 0; i < 5; i++) {
            cask.addMead();
        }
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CASK);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, cask);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Brewing.ALE_CASK_ITEM.get()), "a cask should drop itself, got " + drops);
        CaskContents kept = drops.get(0).get(Brewing.CASK_CONTENTS.get());
        helper.assertTrue(kept != null && kept.mead() && kept.bottles() == 5, "the cask should keep its 5 bottles of mead, got " + kept);

        BlockPos ground = new BlockPos(0, 1, 0);
        helper.setBlock(ground, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack carried = drops.get(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
        BlockPos groundAbs = helper.absolutePos(ground);
        carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(groundAbs).add(0, 0.5, 0), Direction.UP, groundAbs, false)));
        BlockPos placed = ground.above();
        helper.assertBlockProperty(placed, AleCaskBlock.BREW, Brew.MEAD);
        AleCaskBlockEntity moved = helper.getBlockEntity(placed);
        helper.assertTrue(moved.isMead() && moved.getBottles() == 5 && moved.drawOff().is(Brewing.MEAD.get()),
                "the placed cask should still hold mead");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meadGivesExtraHeartsAndTheBottleBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack left = new ItemStack(Brewing.MEAD.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking mead should leave the bottle, got " + left);
        helper.assertTrue(player.hasEffect(MobEffects.HEALTH_BOOST), "mead should give Health Boost");

        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        new ItemStack(Brewing.AGED_MEAD.get()).finishUsingItem(helper.getLevel(), other);
        helper.assertTrue(other.hasEffect(MobEffects.HEALTH_BOOST) && other.hasEffect(MobEffects.REGENERATION),
                "aged mead gives Health Boost and Regeneration");
        helper.assertTrue(other.getEffect(MobEffects.HEALTH_BOOST).getDuration() > player.getEffect(MobEffects.HEALTH_BOOST).getDuration(),
                "aged mead's Health Boost should last longer");

        ItemStack mead = new ItemStack(Brewing.MEAD.get());
        helper.assertTrue(mead.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/mead"))), "mead is in c:drinks/mead");
        helper.assertTrue(mead.is(IceHouse.CHILLABLE_DRINKS), "an Ice Box chills mead");
        helper.assertTrue(new ItemStack(Items.HONEY_BOTTLE).is(Brewing.MEAD_HONEYS), "honey bottles make mead");
        helper.succeed();
    }

    // --- Helpers

    private static AleCaskBlockEntity placeCask(GameTestHelper helper) {
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        return helper.getBlockEntity(CASK);
    }

    /** Ticks that make {@code time} at the cask's speed where it stands. */
    private static int ticksFor(AleCaskBlockEntity cask, int time) {
        return (int) Math.ceil(time / cask.speed()) + 1;
    }
}
