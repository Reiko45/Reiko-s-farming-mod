package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.gone;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.present;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.dune.Dunes;
import io.github.reiko45.reikosfarming.dune.FennecFoxEntity;
import io.github.reiko45.reikosfarming.dune.JerboaEntity;
import io.github.reiko45.reikosfarming.dune.OryxEntity;
import io.github.reiko45.reikosfarming.dune.SidewinderEntity;
import io.github.reiko45.reikosfarming.dune.TsammaVineBlock;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the dunes: fennec foxes that hear what's buried and come along with you, jerboas that sow the seeds in their
 * cheeks, oryx that face hunters down, smell water and live on Tsamma Melons, and sidewinders under the sand.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for an animal to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DuneTests {
    private static final String AT_ONCE = "dunes";
    private static final long MIDNIGHT = ShoreYard.MIDNIGHT;
    private static final long MORNING = 1500L;
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private DuneTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    private static Player handing(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** The yard's cleared, and the time is what it was. */
    private static void end(GameTestHelper helper, long before) {
        ShoreYard.setTime(helper.getLevel(), before);
        ShoreYard.cleanUp(helper);
    }

    private static void farmland(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
    }

    /** The other yards must not find a melon, or whatever was buried here. */
    private static void clearAbove(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(ShoreYard.SIZE - 1, 4, ShoreYard.SIZE - 1))) {
            if (!helper.getBlockState(pos).isAir()) {
                helper.setBlock(pos, Blocks.AIR);
            }
        }
    }

    // ---- The country

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theDunesHaveAnimalsAndMelonsOfTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var type : List.of(Dunes.FENNEC_FOX, Dunes.JERBOA, Dunes.ORYX, Dunes.SIDEWINDER)) {
            helper.assertTrue(turnsUpIn(level, type.get(), Biomes.DESERT) && !turnsUpIn(level, type.get(), Biomes.PLAINS), type.getId() + " in the desert and not on the plains");
        }
        helper.assertTrue(turnsUpIn(level, Dunes.ORYX.get(), Biomes.SAVANNA) && turnsUpIn(level, Dunes.ORYX.get(), Biomes.BADLANDS), "oryx on the savanna and in the badlands too");
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.SAVANNA).is(Dunes.HAS_GEMSBOK) && biomes.getHolderOrThrow(Biomes.BADLANDS).is(Dunes.HAS_SCIMITAR_ORYX), "each of its own kind");
        helper.assertTrue(growsIn(level, "wild_tsamma_melons", Biomes.DESERT) && !growsIn(level, "wild_tsamma_melons", Biomes.PLAINS), "and melons on the sand");
        helper.succeed();
    }

    private static boolean growsIn(ServerLevel level, String feature, ResourceKey<Biome> biome) {
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id(feature));
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getGenerationSettings().features()
                .get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()).stream().anyMatch(placed -> placed.is(key));
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theyAllKeepWhatTheyKnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SAND);
        FennecFoxEntity fennec = helper.spawnWithNoFreeWill(Dunes.FENNEC_FOX.get(), MIDDLE);
        fennec.setTrusting(true);
        Player player = handing(helper, ItemStack.EMPTY);
        fennec.goWith(player);
        FennecFoxEntity fox = copy(level, fennec);
        helper.assertTrue(fox.isTrusting() && fox.isOutWithSomebody() && fox.getHome() == null, "a fennec that's out with you");
        fennec.goWith(null);
        helper.assertTrue(fennec.blockPosition().equals(copy(level, fennec).getHome()) && !copy(level, fennec).isOutWithSomebody(), "or at home");

        JerboaEntity jerboa = helper.spawnWithNoFreeWill(Dunes.JERBOA.get(), MIDDLE);
        jerboa.setTrusting(true);
        jerboa.setPouch(new ItemStack(Items.BEETROOT_SEEDS, 7));
        JerboaEntity mouse = copy(level, jerboa);
        helper.assertTrue(mouse.isTrusting() && mouse.pouch().is(Items.BEETROOT_SEEDS) && mouse.pouch().getCount() == 7, "a jerboa's cheeks");

        OryxEntity oryx = helper.spawnWithNoFreeWill(Dunes.ORYX.get(), MIDDLE);
        oryx.setTrusting(true);
        oryx.setCoat("scimitar");
        helper.assertTrue(copy(level, oryx).isTrusting() && copy(level, oryx).getCoat().equals("scimitar"), "which kind of oryx it is");

        SidewinderEntity snake = helper.spawnWithNoFreeWill(Dunes.SIDEWINDER.get(), MIDDLE);
        snake.setCoat(1);
        helper.assertTrue(copy(level, snake).coatName().equals("red"), "and a sidewinder's colour");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> T copy(ServerLevel level, T entity) {
        T again = (T) entity.getType().create(level);
        again.load(HighAndDryYard.saved(entity));
        return again;
    }

    // ---- Fennec foxes

    @GameTest(template = YARD, batch = "dunes_fennec_follows", timeoutTicks = 1200, skyAccess = true)
    public static void aFennecComesAlongWithYou(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        FennecFoxEntity fennec = helper.spawn(Dunes.FENNEC_FOX.get(), new BlockPos(4, 2, 12));
        ServerPlayer player = present(helper, 5.5, 12.5);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SWEET_BERRIES, 2));
        Settings settings = new Settings().hold(Config.FENNEC_TRUST_CHANCE, 0.0);
        try {
            fennec.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!fennec.isTrusting() && player.getMainHandItem().getCount() == 1, "not yet");
            settings.hold(Config.FENNEC_TRUST_CHANCE, 1.0);
            fennec.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(fennec.isTrusting() && player.getMainHandItem().isEmpty() && fennec.getHome() != null, "a berry, and it trusts you");
        } finally {
            settings.back();
        }
        player.setShiftKeyDown(false);
        fennec.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(fennec.companion() == player, "touched, it comes along");
        Vec3 there = helper.absoluteVec(new Vec3(20.5, 2.0, 12.5));
        player.moveTo(there.x, there.y, there.z);
        ShoreYard.setTime(level, ShoreYard.NOON);
        helper.succeedWhen(() -> {
            helper.assertTrue(fennec.distanceTo(player) < 4.0F && !fennec.isAsleep(), "right across the yard, by day too: " + PlainsYard.doing(helper, fennec));
            fennec.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!fennec.isOutWithSomebody() && fennec.blockPosition().equals(fennec.getHome()), "and touched again it stays");
            gone(level, player);
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = "dunes_fennec_hears", timeoutTicks = 1600, skyAccess = true)
    public static void aFennecShowsYouWhatsUnderTheSand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        BlockPos buried = new BlockPos(18, 1, 14);
        helper.setBlock(buried, Blocks.SUSPICIOUS_SAND);
        FennecFoxEntity wild = helper.spawnWithNoFreeWill(Dunes.FENNEC_FOX.get(), new BlockPos(3, 2, 3));
        FennecFoxEntity fennec = helper.spawn(Dunes.FENNEC_FOX.get(), new BlockPos(8, 2, 10));
        fennec.setTrusting(true);
        fennec.setHome(helper.absolutePos(MIDDLE));
        fennec.setOnGround(true);
        helper.assertTrue(helper.absolutePos(buried).equals(fennec.hears()), "it hears something at " + buried + ": " + fennec.hears());
        Settings settings = new Settings().hold(Config.FENNEC_HEARING, 6);
        helper.assertTrue(fennec.hears() == null, "within six blocks there's nothing");
        settings.back();
        boolean[] listened = {false};
        helper.onEachTick(() -> listened[0] |= fennec.isListening());
        helper.succeedWhen(() -> {
            helper.assertTrue(fennec.pointed() == 1, "it digs at it till you come: " + PlainsYard.doing(helper, fennec));
            helper.assertTrue(listened[0] && fennec.distanceToSqr(Vec3.atCenterOf(helper.absolutePos(buried))) < 9.0, "having pricked up its ears, and there it sits");
            helper.assertTrue(fennec.hears() == null && wild.pointed() == 0, "it tells you only once");
            helper.assertBlockPresent(Blocks.SUSPICIOUS_SAND, buried);
            helper.setBlock(buried, Blocks.SMOOTH_SANDSTONE);
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = "dunes_fennec_digs", timeoutTicks = 1200, skyAccess = true)
    public static void aFennecDigsSomethingUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SAND);
        FennecFoxEntity fennec = helper.spawn(Dunes.FENNEC_FOX.get(), MIDDLE);
        fennec.setOnGround(true);
        helper.assertFalse(fennec.canDigUp(), "a wild one digs for itself");
        fennec.setTrusting(true);
        Settings settings = new Settings().hold(Config.FENNEC_DIG_TIME, 200);
        helper.succeedWhen(() -> {
            helper.assertTrue(fennec.finds() == 1, "it digs something up: " + PlainsYard.doing(helper, fennec));
            helper.assertTrue(!level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "and there it is");
            helper.assertFalse(fennec.canDigUp(), "that's all for a while");
            settings.back();
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = "dunes_fennec_hunts", timeoutTicks = 1600, skyAccess = true)
    public static void aFennecCatchesMiceAndEatsTheBugsOffACrop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        FennecFoxEntity fennec = helper.spawn(Dunes.FENNEC_FOX.get(), new BlockPos(8, 2, 12));
        fennec.setHome(helper.absolutePos(MIDDLE));
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(16, 2, 12));
        BlockPos buggy = new BlockPos(12, 2, 9);
        boolean bugs = CropDiseases.enabled();
        if (bugs) {
            farmland(helper, buggy);
            helper.setBlock(buggy, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
            helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(fennec.caught() == 1 && !mouse.isAlive(), "it catches the mouse: " + PlainsYard.doing(helper, fennec));
            helper.assertTrue(!bugs || CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "and eats the bugs: " + PlainsYard.doing(helper, fennec));
            clearAbove(helper);
            end(helper, before);
        });
    }

    // ---- Jerboas

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aJerboaStuffsItsCheeksAndGivesThemBack(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        JerboaEntity jerboa = helper.spawnWithNoFreeWill(Dunes.JERBOA.get(), MIDDLE);
        Player player = handing(helper, new ItemStack(Items.WHEAT_SEEDS, 20));
        Settings settings = new Settings().hold(Config.JERBOA_TRUST_CHANCE, 1.0);
        jerboa.mobInteract(player, InteractionHand.MAIN_HAND);
        settings.back();
        helper.assertTrue(jerboa.isTrusting() && jerboa.pouch().getCount() == JerboaEntity.POUCH && player.getMainHandItem().getCount() == 4, "sixteen seeds, and it's yours");
        helper.assertTrue(jerboa.roomFor(player.getMainHandItem()) == 0 && jerboa.roomFor(new ItemStack(Items.CARROT)) == 0, "its cheeks are full");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        jerboa.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(jerboa.pouch().isEmpty() && PlainsYard.lying(helper, Items.WHEAT_SEEDS) == 16, "it gives them back");
        helper.assertTrue(jerboa.roomFor(new ItemStack(Items.CARROT)) > 0 && jerboa.roomFor(new ItemStack(Items.STICK)) == 0, "anything you can sow will do");
        ShoreYard.cleanUp(helper);

        JerboaEntity unlucky = helper.spawnWithNoFreeWill(Dunes.JERBOA.get(), MIDDLE);
        unlucky.setPouch(new ItemStack(Items.WHEAT_SEEDS, 5));
        unlucky.hurt(helper.getLevel().damageSources().generic(), 100.0F);
        helper.assertTrue(PlainsYard.lying(helper, Items.WHEAT_SEEDS) == 5, "nothing's lost");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "dunes_jerboa_sows", timeoutTicks = 2400, skyAccess = true)
    public static void aJerboaPicksUpSeedsAndSowsThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        List<BlockPos> field = List.of(new BlockPos(15, 2, 12), new BlockPos(15, 2, 13), new BlockPos(16, 2, 12));
        field.forEach(pos -> farmland(helper, pos));
        JerboaEntity jerboa = helper.spawn(Dunes.JERBOA.get(), new BlockPos(9, 2, 12));
        jerboa.setHome(helper.absolutePos(MIDDLE));
        Vec3 spot = helper.absoluteVec(new Vec3(11.5, 2.0, 10.5));
        level.addFreshEntity(new ItemEntity(level, spot.x, spot.y, spot.z, new ItemStack(Items.WHEAT_SEEDS, 5), 0.0, 0.0, 0.0));
        helper.succeedWhen(() -> {
            long grows = field.stream().filter(pos -> helper.getBlockState(pos).is(Blocks.WHEAT)).count();
            helper.assertTrue(grows == 3 && jerboa.sown() == 3, "it sows all three: " + grows + ", with " + jerboa.pouch() + " in its cheeks: " + PlainsYard.doing(helper, jerboa));
            helper.assertTrue(jerboa.pouch().getCount() == 2 && jerboa.findPlot() == null, "and keeps the other two for later");
            clearAbove(helper);
            end(helper, before);
        });
    }

    // ---- Oryx

    @GameTest(template = YARD, batch = "dunes_oryx_horns", timeoutTicks = 1200, skyAccess = true)
    public static void anOryxFacesDownAHunter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        OryxEntity oryx = helper.spawn(Dunes.ORYX.get(), new BlockPos(9, 2, 12));
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(15, 2, 12));
        helper.assertTrue(oryx.hornRange() == OryxEntity.WILD_RANGE, "a wild one looks after itself");
        oryx.setTrusting(true);
        helper.assertTrue(oryx.hornRange() >= Predators.guardRadius(), "yours looks after the farm");
        boolean[] warned = {false};
        helper.onEachTick(() -> warned[0] |= oryx.isWarning());
        helper.succeedWhen(() -> {
            helper.assertTrue(oryx.sawOff() == 1 && coyote.isSeenOff(), "it sees the coyote off: " + PlainsYard.doing(helper, oryx));
            helper.assertTrue(warned[0] && coyote.getHealth() < coyote.getMaxHealth(), "horns down first, and then through");
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void anOryxOnALeadSmellsWater(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        OryxEntity oryx = helper.spawnWithNoFreeWill(Dunes.ORYX.get(), MIDDLE);
        Player player = handing(helper, ItemStack.EMPTY);
        int table = io.github.reiko45.reikosfarming.well.Wells.waterTable(helper.getLevel(), oryx.blockPosition());
        int down = Math.max(0, oryx.blockPosition().getY() - table);
        helper.assertTrue(oryx.smellsWater() == down, "the water's " + down + " down, and it says " + oryx.smellsWater());
        helper.assertTrue(oryx.sniff(player) == down && oryx.isPawing(), "it paws the ground for you");
        Settings settings = new Settings().hold(Config.ORYX_WATER_DEPTH, 0);
        helper.assertTrue(oryx.smellsWater() == -1, "not if that's off");
        settings.back();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "dunes_oryx_melons", timeoutTicks = 2400, skyAccess = true)
    public static void anOryxEatsAMelonAndLeavesTheSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MORNING);
        ShoreYard.land(helper, Blocks.SAND);
        BlockPos melon = new BlockPos(15, 2, 12);
        helper.setBlock(melon, Dunes.TSAMMA_VINE.get().defaultBlockState().setValue(TsammaVineBlock.AGE, TsammaVineBlock.RIPE));
        OryxEntity oryx = helper.spawn(Dunes.ORYX.get(), new BlockPos(9, 2, 12));
        oryx.setTrusting(true);
        Settings settings = new Settings().hold(Config.ORYX_SOW_CHANCE, 1.0);
        helper.succeedWhen(() -> {
            helper.assertTrue(oryx.melons() == 1, "it goes for the melon: " + PlainsYard.doing(helper, oryx));
            helper.assertBlockPresent(Dunes.TSAMMA_VINE.get(), melon);
            helper.assertFalse(TsammaVineBlock.isRipe(helper.getBlockState(melon)), "the vine's still there, and the melon isn't");
            int vines = 0;
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(11, 1, 8), new BlockPos(19, 4, 16))) {
                vines += helper.getBlockState(pos).is(Dunes.TSAMMA_VINE.get()) ? 1 : 0;
            }
            helper.assertTrue(vines == 2, "and there's a new one near it: " + vines);
            settings.back();
            clearAbove(helper);
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theSeedsFindTheOnlySandThereIs(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        BlockPos only = MIDDLE.offset(2, 0, -3);
        helper.setBlock(MIDDLE.below(), Blocks.SAND);
        helper.setBlock(only.below(), Blocks.SAND);
        helper.setBlock(MIDDLE, Dunes.TSAMMA_VINE.get().defaultBlockState().setValue(TsammaVineBlock.AGE, TsammaVineBlock.RIPE));
        OryxEntity oryx = helper.spawnWithNoFreeWill(Dunes.ORYX.get(), new BlockPos(9, 2, 12));
        Settings settings = new Settings().hold(Config.ORYX_SOW_CHANCE, 1.0);
        BlockPos came = oryx.eatMelon(helper.getLevel(), helper.absolutePos(MIDDLE));
        settings.back();
        helper.assertTrue(helper.absolutePos(only).equals(came), "one spot in reach will do, and the vine comes up there: " + came);
        helper.assertBlockPresent(Dunes.TSAMMA_VINE.get(), only);
        clearAbove(helper);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aTsammaVineGrowsOnBareSand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SAND);
        BlockPos pos = helper.absolutePos(MIDDLE);
        Player player = handing(helper, new ItemStack(Dunes.TSAMMA_SEEDS.get(), 2));
        Vec3 there = Vec3.atBottomCenterOf(pos.north(2));
        player.moveTo(there.x, there.y, there.z, 0.0F, 0.0F);
        BlockHitResult sand = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0.0, 0.5, 0.0), Direction.UP, pos.below(), false);
        player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, sand));
        helper.assertBlockPresent(Dunes.TSAMMA_VINE.get(), MIDDLE);
        TsammaVineBlock vine = Dunes.TSAMMA_VINE.get();
        for (int i = 0; i < 3 && !TsammaVineBlock.isRipe(level.getBlockState(pos)); i++) {
            helper.assertTrue(vine.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "it takes bone meal");
            vine.performBonemeal(level, level.random, pos, level.getBlockState(pos));
        }
        helper.assertTrue(TsammaVineBlock.isRipe(level.getBlockState(pos)), "it's ripe: " + level.getBlockState(pos));
        level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        int melons = PlainsYard.lying(helper, Dunes.TSAMMA_MELON.get());
        helper.assertTrue(melons >= 1 && melons <= 2 && level.getBlockState(pos).getValue(TsammaVineBlock.AGE) == 1, "one or two melons, and the vine grows on: " + melons);
        helper.assertTrue(CrawlyTests.craft(helper, 1, new ItemStack(Dunes.TSAMMA_MELON.get())).is(Dunes.TSAMMA_SEEDS.get()), "with seeds in them");
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        new ItemStack(Dunes.TSAMMA_MELON.get()).finishUsingItem(level, player);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER), "and one settles your hunger");
        clearAbove(helper);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Sidewinders

    @GameTest(template = YARD, batch = "dunes_sidewinder", timeoutTicks = 1200, skyAccess = true)
    public static void aSidewinderDigsItselfInByDay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MORNING);
        ShoreYard.land(helper, Blocks.SAND);
        SidewinderEntity snake = helper.spawn(Dunes.SIDEWINDER.get(), MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(snake.isBuried(), "it shuffles down into the sand: " + PlainsYard.doing(helper, snake)))
                .thenExecuteAfter(40, () -> helper.assertTrue(snake.isBuried() && snake.canBury(), "and stays there"))
                .thenExecute(() -> ShoreYard.setTime(level, MIDNIGHT))
                .thenWaitUntil(() -> helper.assertFalse(snake.isBuried(), "at night it comes up"))
                .thenExecute(() -> {
                    snake.setBuried(true);
                    snake.hurt(level.damageSources().generic(), 1.0F);
                    helper.assertFalse(snake.isBuried(), "or if it's hurt");
                    end(helper, before);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aSidewinderIsASnakeOfItsOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        for (int i = 0; i < 40; i++) {
            RattlesnakeEntity snake = DesertAnimals.RATTLESNAKE.get().create(level);
            snake.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
            snake.finalizeSpawn(level, level.getCurrentDifficultyAt(snake.blockPosition()), MobSpawnType.NATURAL, null);
            helper.assertFalse(snake.coatName().equals("sidewinder"), "no rattlesnake turns up in a sidewinder's skin any more");
        }
        SidewinderEntity sidewinder = helper.spawnWithNoFreeWill(Dunes.SIDEWINDER.get(), MIDDLE);
        LivingEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), MIDDLE.east(4));
        helper.assertFalse(sidewinder.canBury(), "it can't dig itself into stone");
        helper.assertTrue(sidewinder.getType().is(DesertAnimals.ROADRUNNER_PREY) && sidewinder.getType().is(DesertAnimals.MEERKATS_MOB), "roadrunners and meerkats know what it is");
        helper.assertTrue(mouse.isAlive() && !sidewinder.isBuried(), "and there it lies");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }
}
