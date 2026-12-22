package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.gone;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.present;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.highland.ChaccuRopeBlock;
import io.github.reiko45.reikosfarming.highland.ChinchillaEntity;
import io.github.reiko45.reikosfarming.highland.CondorEntity;
import io.github.reiko45.reikosfarming.highland.CondorGliderItem;
import io.github.reiko45.reikosfarming.highland.DustBathBlock;
import io.github.reiko45.reikosfarming.highland.Highlands;
import io.github.reiko45.reikosfarming.highland.SpectacledBearEntity;
import io.github.reiko45.reikosfarming.highland.VicunaEntity;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the high mountains: condors that circle over a cow that's failing and pay for a meal in plumes, and the glider
 * made of those; vicuñas that take a rope with rags on it for a wall and stand to be shorn inside it; chinchillas that leave whoever grabs
 * them holding a tuft of fur, and roll in the dust; and spectacled bears that shake a tree for its fruit, and plant the next one.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for an animal to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HighlandTests {
    private static final String AT_ONCE = "highlands";
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private HighlandTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Condors

    /** Keeps the country round the yard loaded too, so that what flies out over it doesn't hang there. Returns what it added. */
    private static List<ChunkPos> keepLoadedAround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos middle = new ChunkPos(helper.absolutePos(MIDDLE));
        List<ChunkPos> kept = ChunkPos.rangeClosed(middle, 3).filter(chunk -> !level.getForcedChunks().contains(chunk.toLong())).toList();
        kept.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        return kept;
    }

    @GameTest(template = YARD, batch = "highlands_circling", timeoutTicks = 1600, skyAccess = true)
    public static void aCondorCirclesOverACowThatsFailing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<ChunkPos> kept = keepLoadedAround(helper);
        CondorEntity condor = helper.spawn(Highlands.CONDOR.get(), new BlockPos(5, 2, 5));
        condor.setTrusting(true);
        condor.fed(); // or it might go off after something of another test's
        Cow well = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 2, 18));
        helper.assertTrue(condor.findFailing() == null, "a cow that's well is nothing to it");
        AnimalCare.setSick(well, true);
        helper.assertTrue(condor.findFailing() == well, "one that's sick is something");
        AnimalCare.setSick(well, false);
        Cow hurt = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(17, 2, 15));
        hurt.setHealth(2.0F);
        helper.assertTrue(condor.findFailing() == hurt, "so is one that's badly hurt");
        int radius = Config.CONDOR_WATCH_RADIUS.get();
        Config.CONDOR_WATCH_RADIUS.set(0);
        helper.assertTrue(condor.findFailing() == null, "unless that's switched off");
        Config.CONDOR_WATCH_RADIUS.set(radius);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(condor.isCircling() && condor.watching() == hurt && condor.getY() > hurt.getY() + 8.0,
                            "it goes round high over the cow: " + PlainsYard.doing(helper, condor));
                    helper.assertTrue(hurt.hasEffect(MobEffects.GLOWING) && !well.hasEffect(MobEffects.GLOWING), "and one that trusts you shows you which");
                })
                .thenExecute(() -> hurt.setHealth(hurt.getMaxHealth()))
                .thenWaitUntil(() -> helper.assertTrue(condor.watching() == null, "till the cow's better: " + PlainsYard.doing(helper, condor)))
                .thenExecute(() -> {
                    condor.discard();
                    kept.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "highlands_scavenging", timeoutTicks = 1600, skyAccess = true)
    public static void aCondorComesDownToMeatAndLeavesAPlume(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        double chance = Config.CONDOR_PLUME_CHANCE.get();
        Config.CONDOR_PLUME_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer farmer = present(helper, 21.5, 21.5);
        CondorEntity condor = helper.spawn(Highlands.CONDOR.get(), new BlockPos(3, 2, 3));
        ShoreYard.keepsToTheYard(condor); // it only looks for meat once a second, and could be gone by then
        ItemEntity meat = helper.spawnItem(Items.ROTTEN_FLESH, new Vec3(10.5, 2.0, 7.5));
        meat.setItem(new ItemStack(Items.ROTTEN_FLESH, 3));
        meat.setThrower(farmer);
        meat.setUnlimitedLifetime();
        meat.setNeverPickUp();
        helper.succeedWhen(() -> {
            helper.assertTrue(condor.meals() == 1, "it comes down and eats: " + PlainsYard.doing(helper, condor));
            helper.assertTrue(meat.isAlive() && meat.getItem().getCount() == 2, "one piece of it");
            helper.assertTrue(condor.plumes() == 1 && PlainsYard.lying(helper, Highlands.CONDOR_PLUME.get()) == 1, "and leaves a plume behind");
            helper.assertTrue(condor.isTrusting() && !condor.isHungry(), "it knows who threw it");
            Config.CONDOR_PLUME_CHANCE.set(chance);
            condor.discard();
            gone(level, farmer);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aCondorFedByHandAndAYoungOnesBrownFeathers(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        CondorEntity condor = helper.spawnWithNoFreeWill(Highlands.CONDOR.get(), MIDDLE);
        condor.setMale(true);
        condor.setBrownFor(0);
        helper.assertTrue(condor.coat().equals("condor/male"), "a he: " + condor.coat());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF, 4));
        double chance = Config.CONDOR_PLUME_CHANCE.get();
        try {
            Config.CONDOR_PLUME_CHANCE.set(0.0);
            helper.assertTrue(condor.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && condor.isTrusting(), "beef wins it over");
            helper.assertTrue(player.getMainHandItem().getCount() == 3 && condor.meals() == 1 && condor.plumes() == 0, "for one piece, and no plume that time");
        } finally {
            Config.CONDOR_PLUME_CHANCE.set(chance);
        }
        CondorEntity chick = helper.spawnWithNoFreeWill(Highlands.CONDOR.get(), new BlockPos(9, 2, 9));
        chick.setBaby(true);
        helper.assertTrue(chick.coat().equals("condor/chick"), "a chick's all down");
        chick.setAge(0);
        helper.assertTrue(chick.isBrown() && chick.coat().equals("condor/young"), "grown, it's brown for a while: " + chick.coat());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aCondorGliderCarriesYouDownGentlyAndUpOverAFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer player = present(helper, 12.5, 12.5);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(player.getX(), player.getY() + 12.0, player.getZ(), 0.0F, 0.0F);
        ItemStack glider = new ItemStack(Highlands.CONDOR_GLIDER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glider);
        player.setOnGround(true);
        glider.inventoryTick(level, player, 0, true);
        helper.assertFalse(CondorGliderItem.isGliding(player), "it's no use on the ground");
        player.setOnGround(false);
        player.fallDistance = 5.0F;
        Vec3 motion = new Vec3(0.0, -1.4, 0.0);
        for (int tick = 0; tick < 30; tick++) {
            player.tickCount++;
            player.setDeltaMovement(motion);
            glider.inventoryTick(level, player, 0, true);
            motion = player.getDeltaMovement();
            if (tick < 29) {
                motion = new Vec3(motion.x * 0.91, (motion.y - 0.08) * 0.98, motion.z * 0.91); // what falling does to it
            }
        }
        helper.assertTrue(CondorGliderItem.isGliding(player) && player.fallDistance == 0.0F, "in the air it opens, and it isn't a fall any more");
        helper.assertTrue(Math.abs(motion.y - CondorGliderItem.SINK) < 1.0E-3, "it comes down slowly: " + motion.y);
        helper.assertTrue(motion.z > 0.2 && Math.abs(motion.x) < 1.0E-3, "and goes along the way they look: " + motion);
        helper.assertTrue(glider.getDamageValue() == 1, "it wears a little: " + glider.getDamageValue());
        helper.assertFalse(player.hasEffect(MobEffects.LEVITATION), "nothing lifts it here");

        helper.setBlock(MIDDLE, Blocks.CAMPFIRE);
        helper.assertTrue(CondorGliderItem.isOverWarmAir(level, player.blockPosition()), "there's warm air over a fire");
        player.tickCount = 35;
        glider.inventoryTick(level, player, 0, true);
        helper.assertTrue(player.hasEffect(MobEffects.LEVITATION), "and it takes them up");
        helper.setBlock(MIDDLE.above(3), Blocks.STONE);
        helper.assertFalse(CondorGliderItem.isOverWarmAir(level, player.blockPosition()), "but not through a roof");
        player.setShiftKeyDown(true);
        helper.assertFalse(CondorGliderItem.canGlide(player), "and whoever crouches drops");
        gone(level, player);
        PlainsYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Vicuñas

    /** A square of Chaccu Rope round the middle of the yard, {@code reach} blocks from it, each stick tied to the next. */
    private static void ropeRound(GameTestHelper helper, int reach) {
        List<BlockPos> sticks = new ArrayList<>();
        for (int i = -reach; i <= reach; i++) {
            sticks.addAll(List.of(MIDDLE.offset(i, 0, -reach), MIDDLE.offset(i, 0, reach), MIDDLE.offset(-reach, 0, i), MIDDLE.offset(reach, 0, i)));
        }
        for (int pass = 0; pass < 2; pass++) {
            for (BlockPos stick : sticks) {
                BlockPos at = helper.absolutePos(stick);
                helper.getLevel().setBlockAndUpdate(at, Block.updateFromNeighbourShapes(Highlands.CHACCU_ROPE.get().defaultBlockState(), helper.getLevel(), at));
            }
        }
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void insideARingOfRopeAWildVicunaStandsForTheShears(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        VicunaEntity free = helper.spawnWithNoFreeWill(Highlands.VICUNA.get(), new BlockPos(3, 2, 3));
        helper.assertFalse(free.isRoundedUp() || free.canShear(), "out in the open a wild one can't be shorn");
        free.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(free.isFleeced() && PlainsYard.lying(helper, Highlands.VICUNA_FIBER.get()) == 0, "nor is it");
        free.discard();

        ropeRound(helper, 5);
        VicunaEntity vicuna = helper.spawnWithNoFreeWill(Highlands.VICUNA.get(), MIDDLE);
        helper.assertTrue(vicuna.isRoundedUp(), "with the rope all round it, it knows it's beaten");
        double chance = Config.VICUNA_CALM_CHANCE.get();
        int time = Config.VICUNA_WOOL_TIME.get();
        try {
            Config.VICUNA_CALM_CHANCE.set(1.0);
            Config.VICUNA_WOOL_TIME.set(20);
            vicuna.mobInteract(player, InteractionHand.MAIN_HAND);
        } finally {
            Config.VICUNA_CALM_CHANCE.set(chance);
            Config.VICUNA_WOOL_TIME.set(time);
        }
        helper.assertTrue(PlainsYard.lying(helper, Highlands.VICUNA_FIBER.get()) == 2, "it gives one more fiber than it would in a pen: "
                + PlainsYard.lying(helper, Highlands.VICUNA_FIBER.get()));
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the shears wear");
        helper.assertTrue(vicuna.isTame() && !vicuna.canShear(), "it doesn't mind people so much now, and has nothing left to shear");
        helper.succeedWhen(() -> {
            helper.assertTrue(vicuna.isFleeced(), "its fleece grows back");
            PlainsYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "highlands_rope", timeoutTicks = 700, skyAccess = true)
    public static void theRopeHoldsAVicunaAndNothingElse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ropeRound(helper, 4);
        BlockPos stick = helper.absolutePos(MIDDLE.offset(1, 0, 4));
        BlockState rope = level.getBlockState(stick);
        helper.assertTrue(rope.getValue(ChaccuRopeBlock.EAST) && rope.getValue(ChaccuRopeBlock.WEST) && !rope.getValue(ChaccuRopeBlock.NORTH), "each is tied to the next: " + rope);
        VicunaEntity vicuna = helper.spawn(Highlands.VICUNA.get(), MIDDLE);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, MIDDLE.offset(2, 0, 2));
        helper.assertFalse(rope.getCollisionShape(level, stick, CollisionContext.of(vicuna)).isEmpty(), "it stops a vicuña");
        helper.assertTrue(rope.getCollisionShape(level, stick, CollisionContext.of(pig)).isEmpty(), "but not a pig");
        Vec3 out = Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE.offset(9, 0, 2)));
        Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE));
        helper.onEachTick(() -> {
            if (helper.getTick() % 40 == 1 && vicuna.isAlive()) {
                vicuna.bolt(middle);
                pig.getNavigation().moveTo(out.x, out.y, out.z, 1.2);
            }
        });
        helper.runAfterDelay(500, () -> {
            helper.assertTrue(vicuna.position().distanceTo(middle) < 6.0 && Math.abs(vicuna.getX() - middle.x) < 4.1 && Math.abs(vicuna.getZ() - middle.z) < 4.1,
                    "whatever frightens it, it stays inside: " + PlainsYard.doing(helper, vicuna));
            helper.assertTrue(pig.position().distanceTo(out) < 3.0, "and the pig walks out: " + PlainsYard.doing(helper, pig));
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = "highlands_heap", timeoutTicks = 900, skyAccess = true)
    public static void yourVicunasUseOneDungHeap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos heap = helper.absolutePos(new BlockPos(16, 2, 8));
        List<VicunaEntity> herd = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            VicunaEntity vicuna = helper.spawn(Highlands.VICUNA.get(), new BlockPos(6 + i * 3, 2, 14));
            vicuna.setTame(true);
            vicuna.setDungTime(0);
            herd.add(vicuna);
        }
        herd.getFirst().setHeap(heap);
        helper.succeedWhen(() -> {
            helper.assertTrue(PlainsYard.lying(helper, Composting.MANURE.get()) == 2, "both go and leave their manure: " + PlainsYard.doing(helper, herd.getLast()));
            helper.assertTrue(heap.equals(herd.getLast().getHeap()), "the one where the other does");
            level.getEntitiesOfClass(ItemEntity.class, helper.getBounds(), item -> item.getItem().is(Composting.MANURE.get()))
                    .forEach(item -> helper.assertTrue(item.position().distanceTo(Vec3.atBottomCenterOf(heap)) < 3.5, "all in one place"));
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Chinchillas and the dust bath

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aChinchillaSlipsOutOfItsFur(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        ChinchillaEntity chinchilla = helper.spawnWithNoFreeWill(Highlands.CHINCHILLA.get(), MIDDLE);
        LivingEntity fox = helper.spawnWithNoFreeWill(EntityType.FOX, MIDDLE.offset(1, 0, 0));
        helper.assertFalse(chinchilla.hurt(level.damageSources().mobAttack(fox), 3.0F), "whoever grabs it");
        helper.assertTrue(chinchilla.getHealth() == chinchilla.getMaxHealth() && !chinchilla.isFurry() && chinchilla.slips() == 1, "is left with a tuft of fur");
        helper.assertTrue(PlainsYard.lying(helper, Highlands.CHINCHILLA_FUR.get()) == 1 && chinchilla.isFleeing() && chinchilla.getDeltaMovement().y > 0.3, "and it's off");
        helper.assertTrue(chinchilla.hurt(level.damageSources().mobAttack(fox), 1.0F), "it can't do that twice");
        ChinchillaEntity other = helper.spawnWithNoFreeWill(Highlands.CHINCHILLA.get(), MIDDLE.offset(4, 0, 0));
        Config.CHINCHILLAS_SLIP_FUR.set(false);
        try {
            helper.assertTrue(other.hurt(level.damageSources().mobAttack(fox), 1.0F) && other.isFurry(), "nor at all if that's switched off");
        } finally {
            Config.CHINCHILLAS_SLIP_FUR.set(true);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "highlands_dust_night", timeoutTicks = 1600, skyAccess = true)
    public static void aChinchillaRollsInTheDustAtNightAndItsFurIsTheBetterForIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, 18000L);
        ShoreYard.land(helper, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        ChinchillaEntity wild = helper.spawnWithNoFreeWill(Highlands.CHINCHILLA.get(), new BlockPos(20, 2, 20));
        wild.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(wild.isFurry(), "a wild one won't be brushed");
        wild.setTrusting(true);
        wild.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!wild.isFurry() && PlainsYard.lying(helper, Highlands.CHINCHILLA_FUR.get()) == 1, "one that trusts you will");

        BlockPos bath = MIDDLE;
        helper.setBlock(bath, Highlands.DUST_BATH.get());
        ItemStack brush = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SAND));
        helper.useBlock(bath, player);
        helper.assertBlockProperty(bath, DustBathBlock.DUST, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        ChinchillaEntity chinchilla = helper.spawn(Highlands.CHINCHILLA.get(), new BlockPos(7, 2, 9));
        chinchilla.setTrusting(true);
        boolean[] rolled = {false};
        helper.onEachTick(() -> rolled[0] |= chinchilla.isBathing());
        helper.succeedWhen(() -> {
            helper.assertTrue(chinchilla.isClean(), "it finds the bath: " + PlainsYard.doing(helper, chinchilla));
            helper.assertTrue(rolled[0], "and rolls in it");
            helper.assertBlockProperty(bath, DustBathBlock.DUST, 1);
            chinchilla.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(PlainsYard.lying(helper, Highlands.CHINCHILLA_FUR.get()) == 3, "clean, it gives two: "
                    + PlainsYard.lying(helper, Highlands.CHINCHILLA_FUR.get()));
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "highlands_dust_day", timeoutTicks = 1600, skyAccess = true)
    public static void aHenIsTheHappierForADustBath(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        level.setBlockAndUpdate(helper.absolutePos(MIDDLE), Highlands.DUST_BATH.get().defaultBlockState().setValue(DustBathBlock.DUST, DustBathBlock.FULL));
        Chicken hen = helper.spawn(EntityType.CHICKEN, new BlockPos(8, 2, 12));
        AnimalCare.setMood(hen, 40.0F);
        helper.succeedWhen(() -> {
            helper.assertTrue(Highlands.bathedToday(hen), "she has a bath: " + PlainsYard.doing(helper, hen));
            helper.assertBlockProperty(MIDDLE, DustBathBlock.DUST, DustBathBlock.FULL - 1);
            helper.assertTrue(AnimalCare.state(hen).mood() > 43.0F, "and is the happier for it: " + AnimalCare.state(hen).mood());
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void furEarmuffsAreAsWarmAsASweater(GameTestHelper helper) {
        helper.assertTrue(ColdWeather.warmthOf(new ItemStack(Highlands.FUR_EARMUFFS.get())) == 3, "they're as warm as they come: "
                + ColdWeather.warmthOf(new ItemStack(Highlands.FUR_EARMUFFS.get())));
        helper.succeed();
    }

    // ---- Spectacled bears

    /** An oak seven blocks high with its foot at {@code foot}. */
    private static void oak(GameTestHelper helper, BlockPos foot) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 4; y <= 6; y++) {
                    helper.setBlock(foot.offset(x, y, z), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
        for (int y = 0; y <= 5; y++) {
            helper.setBlock(foot.above(y), Blocks.OAK_LOG);
        }
    }

    private static int saplings(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(ShoreYard.SIZE - 1, 2, ShoreYard.SIZE - 1))) {
            count += helper.getBlockState(pos).is(net.minecraft.tags.BlockTags.SAPLINGS) || helper.getBlockState(pos).is(Blocks.SWEET_BERRY_BUSH) ? 1 : 0;
        }
        return count;
    }

    @GameTest(template = YARD, batch = "highlands_shaking", timeoutTicks = 3000, skyAccess = true)
    public static void aSpectacledBearShakesFruitOutOfATreeAndPlantsAnother(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, 1000L);
        double chance = Config.SPECTACLED_BEAR_SEED_CHANCE.get();
        Config.SPECTACLED_BEAR_SEED_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos foot = new BlockPos(15, 2, 12);
        oak(helper, foot);
        SpectacledBearEntity bear = helper.spawn(Highlands.SPECTACLED_BEAR.get(), new BlockPos(9, 2, 9));
        int leaves = bear.leavesOf(helper.absolutePos(foot)).size();
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            seen[0] |= bear.onGround() && helper.absolutePos(foot).equals(bear.findFruitTree());
            seen[1] |= bear.getAction() == SpectacledBearEntity.Action.EATING && !bear.getMeal().isEmpty();
            if (bear.shakes() > 0 && bear.meals() == 0 && bear.getAction() == SpectacledBearEntity.Action.NONE) {
                bear.setNextShake(0L); // nothing but a stick came down: it has another go
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(bear.shakes() >= 1, "it gets up against the tree and shakes it: " + PlainsYard.doing(helper, bear));
            helper.assertTrue(bear.meals() == 1, "sits down to what falls: " + PlainsYard.doing(helper, bear));
            helper.assertTrue(seen[0] && seen[1], "with it in its paws");
            helper.assertTrue(bear.leavesOf(helper.absolutePos(foot)).size() == leaves, "the leaves stay where they are");
            helper.assertTrue(bear.saplings() == 1 && saplings(helper) == 1, "and something comes up where it ate: " + bear.saplings() + ", " + saplings(helper));
            Config.SPECTACLED_BEAR_SEED_CHANCE.set(chance);
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "highlands_treed", timeoutTicks = 900, skyAccess = true)
    public static void aSpectacledBearGoesUpATreeFromAWolf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, 1000L);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        oak(helper, new BlockPos(15, 2, 12));
        SpectacledBearEntity bear = helper.spawn(Highlands.SPECTACLED_BEAR.get(), new BlockPos(11, 2, 12));
        bear.setNextShake(Long.MAX_VALUE);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(7, 2, 12));
        helper.assertTrue(bear.isScary(wolf), "it's no fighter");
        double ground = helper.absolutePos(MIDDLE).getY();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bear.getY() > ground + 1.5, "up the tree with it: " + PlainsYard.doing(helper, bear)))
                .thenExecute(wolf::discard)
                .thenWaitUntil(() -> helper.assertTrue(bear.getY() < ground + 0.1 && bear.onGround(), "and down when it's quiet: " + PlainsYard.doing(helper, bear)))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    PlainsYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void fruitWinsASpectacledBearOver(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        SpectacledBearEntity bear = helper.spawnWithNoFreeWill(Highlands.SPECTACLED_BEAR.get(), MIDDLE);
        ServerPlayer player = present(helper, 13.5, 12.5);
        player.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(bear.isScary(player), "it's shy of strangers");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF));
        helper.assertFalse(bear.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "it eats no meat");
        int apples = 0;
        while (!bear.isTame() && apples++ < 200) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
            bear.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(bear.isTame() && bear.isOwnedBy(player) && !bear.isScary(player), "apples make a friend of it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        bear.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(bear.isOrderedToSit(), "and it sits when it's told");
        gone(helper.getLevel(), player);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Where they live

    /** Each kind is on the list of what's born in every biome of its tag, and there's at least one such biome. */
    static void livesWhereItsTagSays(GameTestHelper helper, Map<EntityType<? extends Mob>, TagKey<Biome>> homes) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        homes.forEach((type, tag) -> {
            var home = biomes.getTag(tag).orElse(null);
            helper.assertTrue(home != null && home.size() > 0, tag.location() + " shouldn't be empty");
            home.forEach(biome -> helper.assertTrue(biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
                    .anyMatch(spawn -> spawn.type == type), type + " should live in " + biome.getRegisteredName()));
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theHighlandAnimalsLiveInTheMountains(GameTestHelper helper) {
        livesWhereItsTagSays(helper, Map.of(Highlands.CONDOR.get(), Highlands.CONDORS_SPAWN_IN, Highlands.VICUNA.get(), Highlands.VICUNAS_SPAWN_IN,
                Highlands.CHINCHILLA.get(), Highlands.CHINCHILLAS_SPAWN_IN, Highlands.SPECTACLED_BEAR.get(), Highlands.SPECTACLED_BEARS_SPAWN_IN));
        helper.succeed();
    }
}
