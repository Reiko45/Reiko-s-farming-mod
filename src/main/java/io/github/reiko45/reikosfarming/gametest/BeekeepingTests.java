package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beekeeping.BeeSmoke;
import io.github.reiko45.reikosfarming.beekeeping.BeeSmokerItem;
import io.github.reiko45.reikosfarming.beekeeping.BeekeeperSuitItem;
import io.github.reiko45.reikosfarming.beekeeping.Beekeeping;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingMenu;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the beekeeper's gear: loading and puffing the Bee Smoker, smoke calming bees and making hives safe to harvest (as
 * a campfire under them does), and the veil, jacket and trousers stopping stings.
 *
 * <p>Like the other bee tests, every test that has bees sets them up, checks and takes them away again in one go, so they
 * never fly off into another test.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeekeepingTests {
    private static final BlockPos HIVE = new BlockPos(0, 1, 0);
    private static final BlockPos FAR_HIVE = new BlockPos(4, 1, 4);
    private static final int STINGS = 1000;

    private BeekeepingTests() {
    }

    // --- The smoker

    @GameTest(template = "empty")
    public static void aSmokerLoadsWithSticksPaperWheatOrKelp(GameTestHelper helper) {
        ItemStack smoker = new ItemStack(Beekeeping.BEE_SMOKER.get());
        helper.assertTrue(BeeSmokerItem.fuel(smoker) == 0, "a new smoker is empty");
        for (var fuel : List.of(Items.STICK, Items.PAPER, Items.WHEAT, Items.DRIED_KELP)) {
            helper.assertTrue(BeeSmokerItem.isFuel(new ItemStack(fuel)), fuel + " should burn in a smoker");
        }
        helper.assertFalse(BeeSmokerItem.isFuel(new ItemStack(Items.DIRT)), "dirt shouldn't");
        ItemStack dirt = new ItemStack(Items.DIRT, 4);
        helper.assertTrue(BeeSmokerItem.load(smoker, dirt) == 0 && dirt.getCount() == 4, "and doesn't load");

        ItemStack sticks = new ItemStack(Items.STICK, 10);
        int loaded = BeeSmokerItem.load(smoker, sticks);
        helper.assertTrue(loaded == BeeSmokerItem.MAX_FUEL / BeeSmokerItem.PUFFS_PER_FUEL, "it takes sticks till it's full, took " + loaded);
        helper.assertTrue(sticks.getCount() == 10 - loaded, "using those up");
        helper.assertTrue(BeeSmokerItem.fuel(smoker) == BeeSmokerItem.MAX_FUEL, "each good for " + BeeSmokerItem.PUFFS_PER_FUEL + " puffs");
        helper.assertTrue(BeeSmokerItem.load(smoker, sticks) == 0, "a full smoker takes no more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPuffBurnsFuelAndCalmsTheBeesItReaches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 eye = helper.absoluteVec(new Vec3(0.5, 1.0, 2.5));
        player.moveTo(eye.x, eye.y, eye.z, -90.0F, 0.0F); // facing east, along the test
        Bee near = helper.spawnWithNoFreeWill(EntityType.BEE, new Vec3(3.5, 2.0, 2.5));
        Bee far = helper.spawnWithNoFreeWill(EntityType.BEE, new Vec3(0.5, 1.0, 2.5).add(-10.0, 0.0, 0.0));
        try {
            near.setRemainingPersistentAngerTime(400);
            far.setRemainingPersistentAngerTime(400);
            ItemStack smoker = new ItemStack(Beekeeping.BEE_SMOKER.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, smoker);
            helper.assertTrue(smoker.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                    "an empty smoker puffs nothing");
            helper.assertTrue(near.isAngry(), "so the bee stays angry");

            BeeSmokerItem.setFuel(smoker, BeeSmokerItem.PUFFS_PER_FUEL);
            helper.assertTrue(smoker.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "a loaded one puffs");
            helper.assertTrue(BeeSmokerItem.fuel(smoker) == BeeSmokerItem.PUFFS_PER_FUEL - 1, "burning one puff of fuel");
            helper.assertFalse(near.isAngry(), "the bee in the smoke calms down");
            helper.assertTrue(BeeSmoke.isCalm(near), "and stays calm for a while");
            helper.assertTrue(far.isAngry() && !BeeSmoke.isCalm(far), "a bee out of reach of the smoke doesn't");
        } finally {
            near.discard();
            far.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCalmBeeWontPickAnyoneToStingTillTheSmokeClears(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Bee bee = helper.spawnWithNoFreeWill(EntityType.BEE, new Vec3(2.5, 2.0, 2.5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        try {
            BeeSmoke.Puff puff = BeeSmoke.puff(level, bee.position());
            helper.assertTrue(puff.bees() == 1, "one puff reaches the bee, reached " + puff.bees());
            bee.setTarget(cow);
            helper.assertTrue(bee.getTarget() == null, "a smoked bee won't go for anything");
            bee.setData(Beekeeping.SMOKED_UNTIL, level.getGameTime());
            helper.assertFalse(BeeSmoke.isCalm(bee), "once the smoke wears off");
            bee.setTarget(cow);
            helper.assertTrue(bee.getTarget() == cow, "it can again");
        } finally {
            bee.discard();
            cow.discard();
        }
        helper.succeed();
    }

    // --- Smoked hives

    @GameTest(template = "empty")
    public static void aSmokedHiveIsAsSafeAsOneOverACampfire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(HIVE, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.FACING, Direction.SOUTH));
        BeehiveBlockEntity hive = helper.getBlockEntity(HIVE);
        BlockPos at = helper.absolutePos(HIVE);
        helper.assertFalse(CampfireBlock.isSmokeyPos(level, at) || hive.isSedated(), "a hive isn't smoked to start with");
        BeeSmoke.Puff puff = BeeSmoke.puff(level, Vec3.atCenterOf(at));
        helper.assertTrue(puff.hives() == 1, "the puff smokes the hive");
        helper.assertTrue(BeeSmoke.isSmoked(level, at), "the hive is smoked");
        helper.assertTrue(CampfireBlock.isSmokeyPos(level, at), "as if there were a campfire under it");
        helper.assertTrue(hive.isSedated(), "so its bees are sedated");
        hive.setData(Beekeeping.SMOKED_UNTIL, level.getGameTime());
        helper.assertFalse(CampfireBlock.isSmokeyPos(level, at) || hive.isSedated(), "till the smoke clears");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestingASmokedHiveLeavesTheBeesIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            BeehiveBlockEntity smoked = fullHive(helper, HIVE);
            BeehiveBlockEntity bare = fullHive(helper, FAR_HIVE);
            BeeSmoke.Puff puff = BeeSmoke.puff(level, Vec3.atCenterOf(helper.absolutePos(HIVE)));
            helper.assertTrue(puff.hives() == 1, "the smoke reaches only the near hive");

            shear(helper, HIVE, player);
            helper.assertTrue(helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "the smoked hive is harvested");
            helper.assertTrue(smoked.getOccupantCount() == 1, "and its bee stays in, calm");

            shear(helper, FAR_HIVE, player);
            helper.assertTrue(helper.getBlockState(FAR_HIVE).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "the bare hive is harvested too");
            helper.assertTrue(bare.getOccupantCount() == 0, "but its bee comes boiling out");
        } finally {
            AABB area = helper.getBounds().inflate(3);
            level.getEntitiesOfClass(Bee.class, area).forEach(Bee::discard);
            level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beesFromASmokedHiveDontGoForTheBeekeeper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            BeehiveBlockEntity smoked = fullHive(helper, HIVE);
            BeehiveBlockEntity bare = fullHive(helper, FAR_HIVE);
            BeeSmoke.puff(level, Vec3.atCenterOf(helper.absolutePos(HIVE)));

            Vec3 nearSmoked = helper.absoluteVec(new Vec3(0.5, 1.0, 1.5));
            player.moveTo(nearSmoked.x, nearSmoked.y, nearSmoked.z);
            smoked.emptyAllLivingFromHive(player, helper.getBlockState(HIVE), BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            List<Bee> calm = level.getEntitiesOfClass(Bee.class, new AABB(helper.absolutePos(HIVE)).inflate(2));
            helper.assertTrue(calm.size() == 1 && calm.getFirst().getTarget() == null, "a bee let out of a smoked hive leaves you be");
            calm.forEach(Bee::discard);

            Vec3 nearBare = helper.absoluteVec(new Vec3(4.5, 1.0, 3.5));
            player.moveTo(nearBare.x, nearBare.y, nearBare.z);
            bare.emptyAllLivingFromHive(player, helper.getBlockState(FAR_HIVE), BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            List<Bee> angry = level.getEntitiesOfClass(Bee.class, new AABB(helper.absolutePos(FAR_HIVE)).inflate(2));
            helper.assertTrue(angry.size() == 1 && angry.getFirst().getTarget() == player, "one from a bare hive goes for you");
        } finally {
            level.getEntitiesOfClass(Bee.class, helper.getBounds().inflate(3)).forEach(Bee::discard);
        }
        helper.succeed();
    }

    // --- The suit

    @GameTest(template = "empty")
    public static void theWholeSuitStopsEveryStingAndEachPieceSome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Bee bee = helper.spawnWithNoFreeWill(EntityType.BEE, new Vec3(2.5, 2.0, 2.5));
        try {
            helper.assertTrue(stopped(player, bee) == 0, "without a suit every sting gets through");

            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Beekeeping.BEEKEEPER_VEIL.get()));
            helper.assertTrue(Math.abs(BeekeeperSuitItem.stingProtection(player) - BeekeeperSuitItem.VEIL_SHARE) < 1.0E-4F, "the veil alone stops some");
            int byVeil = stopped(player, bee);
            helper.assertTrue(byVeil > STINGS * 0.33 && byVeil < STINGS * 0.47, "about 40% of stings, stopped " + byVeil + " of " + STINGS);
            helper.assertFalse(BeekeeperSuitItem.wearsWholeSuit(player), "a veil isn't the whole suit");

            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Beekeeping.BEEKEEPER_JACKET.get()));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Beekeeping.BEEKEEPER_TROUSERS.get()));
            helper.assertTrue(BeekeeperSuitItem.wearsWholeSuit(player), "veil, jacket and trousers make the whole suit");
            helper.assertTrue(stopped(player, bee) == STINGS, "which stops every sting");
            helper.assertFalse(CommonHooks.onEntityIncomingDamage(player, new DamageContainer(level.damageSources().generic(), 1.0F)),
                    "but nothing else");
        } finally {
            bee.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGearIsMadeOnTheFarm(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(ReikosFarming.id("bee_smoker")).isPresent(), "the smoker has a crafting recipe");
        for (String piece : List.of("beekeeper_veil", "beekeeper_jacket", "beekeeper_trousers")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id("sewing/" + piece)).isPresent(), piece + " is sewn at the Sewing Table");
        }
        helper.assertTrue(new ItemStack(Beekeeping.BEEKEEPER_VEIL.get()).is(ItemTags.HEAD_ARMOR), "the veil goes on your head");
        helper.assertTrue(new ItemStack(Beekeeping.BEEKEEPER_JACKET.get()).is(ItemTags.CHEST_ARMOR), "the jacket on your chest");
        helper.assertTrue(new ItemStack(Beekeeping.BEEKEEPER_TROUSERS.get()).is(ItemTags.LEG_ARMOR), "the trousers on your legs");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(new BlockPos(2, 1, 2), Sewing.SEWING_TABLE.get());
        SewingMenu menu = new SewingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(),
                helper.absolutePos(new BlockPos(2, 1, 2))));
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.COTTON_CLOTH.get(), 5));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 2));
        int jacket = -1;
        for (int i = 0; i < menu.getRecipes().size(); i++) {
            if (menu.getRecipes().get(i).value().result().is(Beekeeping.BEEKEEPER_JACKET.get())) {
                jacket = i;
            }
        }
        helper.assertTrue(jacket >= 0 && menu.canSew(jacket), "five cloth and two thread sew a Beekeeper's Jacket");
        menu.clickMenuButton(player, jacket);
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(SewingMenu.RESULT, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Beekeeping.BEEKEEPER_JACKET.get()), "and off it comes, got " + menu.getCarried());
        helper.succeed();
    }

    // --- Helpers

    /** How many of {@value #STINGS} stings from {@code bee} the player's suit stops. */
    private static int stopped(Player player, Bee bee) {
        int stopped = 0;
        for (int i = 0; i < STINGS; i++) {
            if (CommonHooks.onEntityIncomingDamage(player, new DamageContainer(player.damageSources().sting(bee), 1.0F))) {
                stopped++;
            }
        }
        return stopped;
    }

    /** A beehive full of honey with one bee in it. */
    private static BeehiveBlockEntity fullHive(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.FACING, Direction.SOUTH)
                .setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        BeehiveBlockEntity hive = helper.getBlockEntity(pos);
        Bee bee = helper.spawnWithNoFreeWill(EntityType.BEE, pos.south());
        hive.addOccupant(bee);
        helper.assertTrue(hive.getOccupantCount() == 1, "the bee should be in the hive");
        return hive;
    }

    private static void shear(GameTestHelper helper, BlockPos at, Player player) {
        BlockPos pos = helper.absolutePos(at);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false);
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        helper.getBlockState(at).useItemOn(shears, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }
}
