package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfitItem;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the scarecrow's outfits. A dressed scarecrow reaches past this test's own plot, up to
 * 16 blocks, and other tests run right next to it. So each test sets its scarecrow up, checks
 * everything and takes it away again within one tick, before any other test gets to run.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScarecrowOutfitTests {
    private static final BlockPos SCARECROW = new BlockPos(0, 1, 0);

    private ScarecrowOutfitTests() {
    }

    @GameTest(template = "empty")
    public static void outfitsGoOnAndComeOff(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "scarecrow-test"));
        try {
            helper.setBlock(SCARECROW, ModRegistries.SCARECROW.get());

            ItemStack strawHats = new ItemStack(ScarecrowOutfits.STRAW_HAT.get(), 2);
            helper.assertTrue(use(helper, player, strawHats).consumesAction(), "a Straw Hat should go on");
            helper.assertTrue(hat(helper) == ScarecrowOutfits.Hat.STRAW_HAT, "the scarecrow should wear the Straw Hat");
            helper.assertTrue(strawHats.getCount() == 1, "putting the hat on should use one up");
            helper.assertTrue(use(helper, player, strawHats) == ItemInteractionResult.FAIL, "it already wears a Straw Hat");
            helper.assertTrue(strawHats.getCount() == 1, "nothing should be used when it already wears one");

            helper.assertTrue(use(helper, player, new ItemStack(ScarecrowOutfits.LANTERN_HAT.get())).consumesAction(), "a Lantern Hat should go on");
            helper.assertTrue(hat(helper) == ScarecrowOutfits.Hat.LANTERN_HAT, "the Lantern Hat should take the Straw Hat's place");
            helper.assertTrue(player.getInventory().contains(new ItemStack(ScarecrowOutfits.STRAW_HAT.get())),
                    "the Straw Hat it wore should come back to the player");
            helper.assertTrue(helper.getBlockState(SCARECROW).getLightEmission() == 15, "a scarecrow in a Lantern Hat should shine like a lantern");

            helper.assertTrue(use(helper, player, new ItemStack(ScarecrowOutfits.PEST_PONCHO.get())).consumesAction(), "a Pest Poncho should go on");
            helper.assertTrue(hat(helper) == ScarecrowOutfits.Hat.LANTERN_HAT && coat(helper) == ScarecrowOutfits.Coat.PEST_PONCHO,
                    "the scarecrow should wear its hat and coat together");

            // Breaking it drops the scarecrow and what it wears.
            ServerLevel level = helper.getLevel();
            List<Item> drops = Block.getDrops(helper.getBlockState(SCARECROW), level, helper.absolutePos(SCARECROW), null)
                    .stream().map(ItemStack::getItem).toList();
            helper.assertTrue(drops.contains(ModRegistries.SCARECROW_ITEM.get()) && drops.contains(ScarecrowOutfits.LANTERN_HAT.get())
                    && drops.contains(ScarecrowOutfits.PEST_PONCHO.get()) && drops.size() == 3,
                    "a broken scarecrow should drop itself, its hat and its coat, not " + drops);

            // Sneaking with an empty hand takes the coat off, then the hat, then nothing more.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            helper.assertTrue(undress(helper, player), "sneaking should take the coat off");
            helper.assertTrue(coat(helper) == ScarecrowOutfits.Coat.NONE && hat(helper) == ScarecrowOutfits.Hat.LANTERN_HAT,
                    "the coat should come off first");
            helper.assertTrue(player.getInventory().contains(new ItemStack(ScarecrowOutfits.PEST_PONCHO.get())), "the poncho should come back");
            helper.assertTrue(undress(helper, player), "sneaking again should take the hat off");
            helper.assertTrue(hat(helper) == ScarecrowOutfits.Hat.FELT_HAT, "the scarecrow should be back in its felt hat");
            helper.assertTrue(helper.getBlockState(SCARECROW).getLightEmission() == 0, "without the Lantern Hat it gives no light");
            helper.assertFalse(undress(helper, player), "there should be nothing more to take off");
            List<Item> plain = Block.getDrops(helper.getBlockState(SCARECROW), level, helper.absolutePos(SCARECROW), null)
                    .stream().map(ItemStack::getItem).toList();
            helper.assertTrue(plain.equals(List.of(ModRegistries.SCARECROW_ITEM.get())), "a plain scarecrow drops just itself, not " + plain);
        } finally {
            helper.setBlock(SCARECROW, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aStrawHatGuardsTwiceAsFar(GameTestHelper helper) {
        int radius = Config.SCARECROW_RADIUS.get();
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(SCARECROW).offset(radius + 1, 0, 0);
        BlockPos near = helper.absolutePos(SCARECROW).offset(radius - 1, 0, 0);
        try {
            helper.setBlock(SCARECROW, ModRegistries.SCARECROW.get());
            helper.assertTrue(Scarecrows.isGuarded(level, near), "a plain scarecrow should guard " + (radius - 1) + " blocks away");
            helper.assertFalse(Scarecrows.isGuarded(level, far), "a plain scarecrow should not guard " + (radius + 1) + " blocks away");
            dress(helper, ScarecrowOutfits.STRAW_HAT.get());
            helper.assertTrue(Scarecrows.reach(helper.getBlockState(SCARECROW)) == radius * 2, "a Straw Hat should double the reach");
            helper.assertTrue(Scarecrows.isGuarded(level, far), "in a Straw Hat it should guard " + (radius + 1) + " blocks away");
            helper.assertFalse(Scarecrows.isGuarded(level, far.offset(radius, 0, 0)), "even a Straw Hat has its limit");
        } finally {
            helper.setBlock(SCARECROW, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPestPonchoKeepsPestsAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos crop = new BlockPos(2, 1, 2);
        BlockPos at = helper.absolutePos(crop);
        try {
            helper.setBlock(crop.below(), Blocks.FARMLAND);
            helper.setBlock(crop, Blocks.WHEAT);

            // A plain scarecrow doesn't stop pests.
            helper.setBlock(SCARECROW, ModRegistries.SCARECROW.get());
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "pests should settle near a scarecrow without a poncho");

            // Pests already on the crop leave once the scarecrow wears a Pest Poncho, and the crop grows again.
            dress(helper, ScarecrowOutfits.PEST_PONCHO.get());
            BlockState wheat = helper.getBlockState(crop);
            helper.assertFalse(CropDiseases.tick(level, at, wheat, level.random, 0.0), "the crop should be free to grow");
            helper.assertTrue(CropDiseases.getAffliction(level, at) == null, "the pests should have left");
            helper.assertBlockState(crop, state -> state.getBlock() instanceof CropBlock, () -> "the wheat should still be there");

            // And new pests can't settle there, though blight still can: that takes a sprayer.
            helper.assertFalse(CropDiseases.infect(level, at, Affliction.PESTS), "pests should not settle near a Pest Poncho");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.BLIGHT), "a Pest Poncho does nothing about blight");
        } finally {
            CropDiseases.forget(level, at);
            helper.setBlock(SCARECROW, Blocks.AIR);
            helper.setBlock(crop, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSpookyCloakStopsMonstersWreckingTheFarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            helper.succeed(); // nothing grieves anyway
            return;
        }
        Mob creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 1, 2));
        Mob enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(3, 1, 1));
        Mob sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(1, 1, 3));
        BlockPos melon = new BlockPos(3, 1, 3);
        try {
            helper.setBlock(melon, Blocks.MELON);
            helper.assertTrue(EventHooks.canEntityGrief(level, creeper), "without a scarecrow, creepers blow up blocks as usual");

            helper.setBlock(SCARECROW, ModRegistries.SCARECROW.get());
            helper.assertTrue(EventHooks.canEntityGrief(level, creeper), "a plain scarecrow doesn't scare creepers");

            dress(helper, ScarecrowOutfits.SPOOKY_CLOAK.get());
            helper.assertFalse(EventHooks.canEntityGrief(level, creeper), "a creeper near a Spooky Cloak should not break blocks");
            helper.assertFalse(EventHooks.canEntityGrief(level, enderman), "an enderman near a Spooky Cloak should not pick up blocks");
            helper.assertTrue(EventHooks.canEntityGrief(level, sheep), "sheep should still eat grass");

            // A creeper going off there leaves the melon be.
            Vec3 blast = creeper.position();
            level.explode(creeper, blast.x, blast.y, blast.z, 2.0F, Level.ExplosionInteraction.MOB);
            helper.assertBlockPresent(Blocks.MELON, melon);

            // Undressed, the next look picks up that it is gone.
            helper.setBlock(SCARECROW, ModRegistries.SCARECROW.get());
            helper.assertTrue(EventHooks.canEntityGrief(level, enderman), "without the cloak, endermen grief again");
        } finally {
            helper.setBlock(SCARECROW, Blocks.AIR);
        }
        helper.succeed();
    }

    // --- Helpers

    private static ScarecrowOutfits.Hat hat(GameTestHelper helper) {
        return ScarecrowOutfits.hat(helper.getBlockState(SCARECROW));
    }

    private static ScarecrowOutfits.Coat coat(GameTestHelper helper) {
        return ScarecrowOutfits.coat(helper.getBlockState(SCARECROW));
    }

    /** Puts {@code outfit} on the scarecrow directly. */
    private static void dress(GameTestHelper helper, ScarecrowOutfitItem outfit) {
        helper.setBlock(SCARECROW, outfit.putOn(helper.getBlockState(SCARECROW)));
    }

    private static BlockHitResult hit(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(SCARECROW);
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    }

    private static ItemInteractionResult use(GameTestHelper helper, FakePlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return helper.getBlockState(SCARECROW).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));
    }

    private static boolean undress(GameTestHelper helper, FakePlayer player) {
        return helper.getBlockState(SCARECROW).useWithoutItem(helper.getLevel(), player, hit(helper)).consumesAction();
    }
}
