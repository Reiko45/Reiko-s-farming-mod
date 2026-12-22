package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.showybird.BirdStageBlock;
import io.github.reiko45.reikosfarming.showybird.CockatooEntity;
import io.github.reiko45.reikosfarming.showybird.HollowBird;
import io.github.reiko45.reikosfarming.showybird.HornbillEntity;
import io.github.reiko45.reikosfarming.showybird.KookaburraEntity;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.showybird.LyrebirdEntity;
import io.github.reiko45.reikosfarming.showybird.NestHollowBlock;
import io.github.reiko45.reikosfarming.showybird.NestHollowBlockEntity;
import io.github.reiko45.reikosfarming.showybird.ParadiseBirdEntity;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import io.github.reiko45.reikosfarming.showybird.StageBird;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the showy birds: a hen hornbill who walls herself up while her mate feeds her; cockatoos that dance to music and snip twigs;
 * kookaburras that laugh together, know when rain is coming, whack their supper and steal other people's; lyrebirds that copy what they
 * hear; the show on a Bird Stage and what it does for whoever watches; and the Lyre.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a bird to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShowyBirdTests {
    private static final String AT_ONCE = "showy_birds";
    private static final ResourceLocation GROWL = SoundEvents.WOLF_GROWL.getLocation();
    private static long timeBefore;

    private ShowyBirdTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- The Nest Hollow

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aHollowUpHighBringsAPairOfOneKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos low = helper.absolutePos(new BlockPos(5, 2, 12));
        level.setBlockAndUpdate(low, ShowyBirds.NEST_HOLLOW.get().defaultBlockState());
        says(helper, low, "nest_hollow.too_low");
        helper.assertTrue(ShowyBirds.moveIn(level, low, RandomSource.create(1L)).isEmpty(), "nothing nests on the ground");
        BlockPos high = hollow(helper, 12, 12);
        says(helper, high, "nest_hollow.empty");
        List<HollowBird> pair = ShowyBirds.moveIn(level, high, RandomSource.create(2L));
        helper.assertTrue(pair.size() == 2 && pair.get(0).getType() == pair.get(1).getType() && pair.get(0).getKind().equals(pair.get(1).getKind()), "a pair of one kind: " + pair);
        helper.assertTrue(pair.get(0).isFemale() != pair.get(1).isFemale(), "a cock and a hen");
        helper.assertTrue(pair.stream().allMatch(bird -> bird.isFlying() && high.equals(bird.getHome())), "flies in to stay");
        says(helper, high, "nest_hollow.lived_in");
        helper.assertTrue(ShowyBirds.moveIn(level, high, RandomSource.create(3L)).isEmpty(), "and that's enough");
        clear(helper, 12, 12);
        level.setBlockAndUpdate(low, Blocks.AIR.defaultBlockState());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Hornbills

    @GameTest(template = YARD, batch = "showy_birds_nest", timeoutTicks = 4000, skyAccess = true)
    public static void aHenHornbillWallsHerselfUpAndHerMateFeedsHer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, 1000L);
        int meals = Config.HORNBILL_BROOD_MEALS.get();
        int time = Config.HORNBILL_BROOD_TIME.get();
        int forage = Config.HORNBILL_FORAGE_TIME.get();
        Config.HORNBILL_BROOD_MEALS.set(2);
        Config.HORNBILL_BROOD_TIME.set(40);
        Config.HORNBILL_FORAGE_TIME.set(20);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos nest = hollow(helper, 12, 12);
        BlockPos table = new BlockPos(12, 2, 17);
        helper.setBlock(table, Jungles.FRUIT_TABLE.get());
        FruitTableBlockEntity fruit = helper.getBlockEntity(table);
        fruit.add(new ItemStack(Items.APPLE, 8));
        HornbillEntity hen = spawnHere(helper, ShowyBirds.HORNBILL.get(), new BlockPos(12, 5, 12));
        HornbillEntity cock = spawnHere(helper, ShowyBirds.HORNBILL.get(), new BlockPos(12, 5, 11));
        hen.setKind(HornbillEntity.GREAT);
        cock.setKind(HornbillEntity.GREAT);
        hen.setFemale(true);
        cock.setFemale(false);
        hen.setHome(nest);
        cock.setHome(nest);
        helper.assertFalse(hen.wantsToNest(level), "wild birds that nobody has ever fed won't");
        hen.setTrusting(true);
        cock.setTrusting(true);
        helper.assertTrue(hen.wantsToNest(level) && !cock.wantsToNest(level), "but once they've been fed she'll brood, and he won't");
        NestHollowBlockEntity hollow = NestHollowBlock.at(level, nest);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hollow.isSealed(), "she goes in and walls up the hole: " + doing(helper, hen)))
                .thenExecute(() -> {
                    says(helper, nest, "nest_hollow.sealed");
                    helper.assertTrue(hen.isRemoved() && level.getBlockState(nest).getValue(NestHollowBlock.SEALED), "and there's no more to be seen of her");
                })
                .thenWaitUntil(() -> helper.assertTrue(!hollow.isSealed(), "he brings her fruit till the chick is ready: " + hollow.meals() + " meals, " + doing(helper, cock)))
                .thenExecute(() -> {
                    List<HornbillEntity> family = level.getEntitiesOfClass(HornbillEntity.class, helper.getBounds().inflate(4.0));
                    helper.assertTrue(fruit.taken() >= 2, "off the Fruit Table: " + fruit.taken());
                    helper.assertTrue(family.size() == 3 && family.stream().filter(LandBird::isBaby).count() == 1, "out she comes with a chick: " + family);
                    helper.assertTrue(lying(helper, Items.BONE_MEAL) > 0, "and out falls everything that has piled up in there");
                    helper.assertFalse(hollow.isReady(level), "that'll do for a while");
                    Config.HORNBILL_BROOD_MEALS.set(meals);
                    Config.HORNBILL_BROOD_TIME.set(time);
                    Config.HORNBILL_FORAGE_TIME.set(forage);
                    helper.setBlock(table, Blocks.AIR);
                    clear(helper, 12, 12);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void youCanFeedAWalledUpHenAndBreakingTheHollowLetsHerOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos nest = hollow(helper, 12, 12);
        NestHollowBlockEntity hollow = NestHollowBlock.at(level, nest);
        HornbillEntity hen = helper.spawnWithNoFreeWill(ShowyBirds.HORNBILL.get(), new BlockPos(12, 5, 12));
        hen.setKind(HornbillEntity.RHINOCEROS);
        hen.setFemale(true);
        helper.assertTrue(hollow.seal(level, hen) && hen.isRemoved(), "in she goes");
        Player player = playerAt(helper, 12.5, 9.5);
        helper.assertTrue(use(level, nest, player, new ItemStack(Items.APPLE, 2)) == 1 && hollow.meals() == 1, "she takes an apple through the slit: " + hollow.meals());
        helper.assertTrue(use(level, nest, player, new ItemStack(Items.BEEF, 2)) == 2 && hollow.meals() == 1, "but no beef");
        CompoundTag saved = hollow.saveWithFullMetadata(level.registryAccess());
        NestHollowBlockEntity copy = new NestHollowBlockEntity(nest, level.getBlockState(nest));
        copy.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(copy.isSealed() && copy.meals() == 1, "it's all still there after a night's sleep");
        level.destroyBlock(nest, false);
        List<HornbillEntity> out = level.getEntitiesOfClass(HornbillEntity.class, helper.getBounds());
        helper.assertTrue(out.size() == 1 && out.getFirst().isFemale() && out.getFirst().getKind().equals(HornbillEntity.RHINOCEROS), "break it open and out she comes, none the worse: " + out);
        clear(helper, 12, 12);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Cockatoos

    @GameTest(template = YARD, batch = "showy_birds_music", timeoutTicks = 1200, skyAccess = true)
    public static void aCockatooDancesToMusicAndCheersTheCowsUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        CockatooEntity cockatoo = spawnHere(helper, ShowyBirds.COCKATOO.get(), new BlockPos(12, 2, 12));
        cockatoo.setKind(CockatooEntity.SULPHUR_CRESTED);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(16, 2, 12));
        AnimalCare.setMood(cow, 20.0F);
        Vec3 music = helper.absoluteVec(new Vec3(12.5, 2.5, 8.5));
        boolean[] playing = {true};
        boolean[] danced = {false};
        helper.onEachTick(() -> {
            if (playing[0] && level.getGameTime() % 20 == 0) {
                level.gameEvent(GameEvent.NOTE_BLOCK_PLAY, BlockPos.containing(music), GameEvent.Context.of(Blocks.NOTE_BLOCK.defaultBlockState()));
            }
            danced[0] |= cockatoo.getAction() == LandBird.Action.DANCING;
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cockatoo.cheers() >= 1, "it dances till the cow feels better: " + doing(helper, cockatoo)))
                .thenExecute(() -> {
                    helper.assertTrue(danced[0] && AnimalCare.state(cow).mood() > 20.0F, "and so she does: " + AnimalCare.state(cow).mood());
                    playing[0] = false;
                })
                .thenWaitUntil(() -> helper.assertTrue(!cockatoo.hearsMusic() && cockatoo.getAction() != LandBird.Action.DANCING, "no music, no dancing: " + doing(helper, cockatoo)))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "showy_birds_twigs", timeoutTicks = 1500, skyAccess = true)
    public static void aCockatooInATreeSnipsOffTwigs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        int time = Config.COCKATOO_TWIG_TIME.get();
        Config.COCKATOO_TWIG_TIME.set(20);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockPos.betweenClosed(2, 2, 2, 22, 2, 22).forEach(pos -> helper.setBlock(pos, leaves));
        CockatooEntity cockatoo = spawnHere(helper, ShowyBirds.COCKATOO.get(), new BlockPos(12, 3, 12));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "down comes a twig: " + doing(helper, cockatoo)))
                .thenExecute(() -> {
                    Config.COCKATOO_TWIG_TIME.set(time);
                    BlockPos.betweenClosed(2, 2, 2, 22, 2, 22).forEach(pos -> {
                        helper.assertTrue(helper.getBlockState(pos).is(Blocks.OAK_LEAVES), "the leaves are none the worse for it: " + pos);
                        level.setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), 2);
                    });
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Kookaburras

    @GameTest(template = YARD, batch = "showy_birds_laugh", timeoutTicks = 600, skyAccess = true)
    public static void kookaburrasLaughTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.STONE);
        KookaburraEntity first = helper.spawnWithNoFreeWill(ShowyBirds.KOOKABURRA.get(), new BlockPos(8, 2, 12));
        KookaburraEntity second = helper.spawnWithNoFreeWill(ShowyBirds.KOOKABURRA.get(), new BlockPos(16, 2, 12));
        KookaburraEntity chick = helper.spawnWithNoFreeWill(ShowyBirds.KOOKABURRA.get(), new BlockPos(12, 2, 16));
        chick.setBaby(true);
        first.laugh();
        helper.assertTrue(first.laughs() == 1 && first.getAction() == LandBird.Action.CALLING && second.laughs() == 0, "one starts");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(second.laughs() == 1, "and then the other can't help it either"))
                .thenExecute(() -> {
                    helper.assertTrue(chick.laughs() == 0, "the chick hasn't got the joke yet");
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void kookaburrasKnowWhenRainIsComingAndEatGrubs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        GameRules.BooleanValue cycle = level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        int clear = weather.getClearWeatherTime();
        int rain = weather.getRainTime();
        boolean changes = cycle.get();
        double pests = Config.KOOKABURRA_PEST_CHANCE.get();
        BlockPos crop = helper.absolutePos(new BlockPos(12, 2, 12));
        try {
            cycle.set(false, level.getServer());
            helper.assertTrue(ShowyBirds.ticksToRain(level) == -1, "where the weather never changes there's nothing to say");
            cycle.set(true, level.getServer());
            weather.setClearWeatherTime(0);
            weather.setRainTime(700);
            helper.assertTrue(ShowyBirds.ticksToRain(level) == 700, "rain in 35 seconds: " + ShowyBirds.ticksToRain(level));
            weather.setClearWeatherTime(900);
            helper.assertTrue(ShowyBirds.ticksToRain(level) == 900, "or whenever the fair weather's over: " + ShowyBirds.ticksToRain(level));
            Config.KOOKABURRA_PEST_CHANCE.set(1.0);
            helper.assertFalse(ShowyBirds.kookaburraEats(level, crop), "no kookaburra, no help with the grubs");
            KookaburraEntity bird = helper.spawnWithNoFreeWill(ShowyBirds.KOOKABURRA.get(), new BlockPos(8, 2, 12));
            helper.assertTrue(ShowyBirds.kookaburraEats(level, crop), "with one near by, they're gone");
            Config.KOOKABURRA_PEST_CHANCE.set(0.0);
            helper.assertFalse(ShowyBirds.kookaburraEats(level, crop), "unless that's switched off");
            ServerPlayer farmer = present(helper, 10.5, 10.5);
            ShowyBirds.warnOfRain(level);
            helper.assertTrue(bird.laughs() == 1, "it laughs for whoever's near enough to hear");
            gone(level, farmer);
        } finally {
            Config.KOOKABURRA_PEST_CHANCE.set(pests);
            weather.setClearWeatherTime(clear);
            weather.setRainTime(rain);
            cycle.set(changes, level.getServer());
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "showy_birds_supper", timeoutTicks = 1500, skyAccess = true)
    public static void aKookaburraWhacksItsSupperAndHuntsSilverfish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.STONE);
        KookaburraEntity bird = spawnHere(helper, ShowyBirds.KOOKABURRA.get(), new BlockPos(9, 2, 12));
        bird.setOnGround(true);
        Player player = playerAt(helper, 9.5, 10.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHICKEN, 2));
        helper.assertTrue(bird.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && bird.getCarried().is(Items.CHICKEN) && bird.isTrusting(), "it takes the chicken crosswise");
        boolean[] whacked = {false};
        helper.onEachTick(() -> whacked[0] |= bird.getAction() == LandBird.Action.WHACKING);
        LivingEntity[] pest = {null};
        KookaburraEntity[] hunter = {null};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bird.getCarried().isEmpty() && whacked[0], "whacks it till it's dead twice over, and swallows it: " + doing(helper, bird)))
                .thenExecute(() -> {
                    helper.assertFalse(bird.isHungry(), "that'll keep it for a while");
                    pest[0] = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(14, 2, 14));
                    hunter[0] = spawnHere(helper, ShowyBirds.KOOKABURRA.get(), new BlockPos(18, 2, 18));
                })
                .thenWaitUntil(() -> helper.assertTrue(!pest[0].isAlive() && hunter[0].kills() == 1, "one nobody feeds drops on a silverfish: " + doing(helper, hunter[0])))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "showy_birds_thief", timeoutTicks = 1500, skyAccess = true)
    public static void aWildKookaburraStealsSausagesOffTheFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos fire = new BlockPos(12, 2, 12);
        helper.setBlock(fire, Blocks.CAMPFIRE);
        CampfireBlockEntity campfire = helper.getBlockEntity(fire);
        campfire.placeFood(null, new ItemStack(Items.PORKCHOP), 100000);
        campfire.placeFood(null, new ItemStack(Items.POTATO), 100000);
        KookaburraEntity thief = spawnHere(helper, ShowyBirds.KOOKABURRA.get(), new BlockPos(8, 2, 8));
        helper.succeedWhen(() -> {
            helper.assertTrue(campfire.getItems().stream().noneMatch(stack -> stack.is(Items.PORKCHOP)), "there goes the pork chop: " + doing(helper, thief));
            helper.assertTrue(campfire.getItems().stream().anyMatch(stack -> stack.is(Items.POTATO)), "it has no use for a potato");
            helper.setBlock(fire, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Lyrebirds

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aLyrebirdCopiesWhatItHearsAndFoxesFallForIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.PODZOL);
        LyrebirdEntity bird = helper.spawnWithNoFreeWill(ShowyBirds.LYREBIRD.get(), new BlockPos(12, 2, 12));
        bird.setKind(LyrebirdEntity.SUPERB);
        bird.setFemale(false);
        bird.overhear(SoundEvents.COW_STEP.getLocation());
        bird.overhear(ShowyBirds.LYREBIRD_SONG.get().getLocation());
        helper.assertTrue(bird.voices().isEmpty(), "it doesn't bother with footsteps, or its own song: " + bird.voices());
        List<ResourceLocation> heard = List.of(SoundEvents.COW_AMBIENT.getLocation(), SoundEvents.SHEEP_AMBIENT.getLocation(), SoundEvents.BELL_BLOCK.getLocation(),
                SoundEvents.ANVIL_USE.getLocation(), SoundEvents.PIG_AMBIENT.getLocation(), SoundEvents.CAT_AMBIENT.getLocation(), GROWL);
        heard.forEach(bird::overhear);
        helper.assertTrue(bird.voices().size() == LyrebirdEntity.MEMORY && bird.voices().getLast().equals(GROWL) && !bird.voices().contains(heard.getFirst()),
                "it knows the last six it heard: " + bird.voices());
        CompoundTag saved = new CompoundTag();
        bird.saveWithoutId(saved);
        LyrebirdEntity copy = ShowyBirds.LYREBIRD.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.voices().equals(bird.voices()), "and doesn't forget them");
        helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(16, 2, 12));
        bird.mimic(level, heard.get(1));
        helper.assertTrue(bird.fooled() == 0, "no fox is afraid of a sheep");
        bird.mimic(level, GROWL);
        helper.assertTrue(bird.fooled() == 1, "but it runs from a wolf");
        boolean mimics = Config.LYREBIRDS_MIMIC.get();
        try {
            Config.LYREBIRDS_MIMIC.set(false);
            for (int i = 0; i < 20; i++) {
                helper.assertTrue(bird.mimic(level) == null, "switched off, it only sings its own song");
            }
        } finally {
            Config.LYREBIRDS_MIMIC.set(mimics);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- The Bird Stage

    @GameTest(template = YARD, batch = "showy_birds_stage", timeoutTicks = 2500, skyAccess = true)
    public static void aCockLyrebirdComesToAStageUnderTreesAndDances(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        double chance = Config.LYRE_PLUME_CHANCE.get();
        Config.LYRE_PLUME_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.PODZOL);
        BlockPos stage = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(stage, ShowyBirds.BIRD_STAGE.get().defaultBlockState());
        says(helper, stage, "bird_stage.no_trees");
        helper.assertTrue(ShowyBirds.comeToStage(level, stage, RandomSource.create(1L)).isEmpty(), "nobody dances in a bare yard");
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        List<BlockPos> hedge = BlockPos.betweenClosedStream(7, 2, 18, 17, 4, 18).map(BlockPos::immutable).toList();
        hedge.forEach(pos -> helper.setBlock(pos, leaves));
        level.setBlockAndUpdate(stage.above(2), Blocks.STONE.defaultBlockState());
        says(helper, stage, "bird_stage.cluttered");
        level.setBlockAndUpdate(stage.above(2), Blocks.AIR.defaultBlockState());
        says(helper, stage, "bird_stage.empty");
        List<StageBird> party = ShowyBirds.comeToStage(level, stage, RandomSource.create(1L));
        helper.assertTrue(party.size() == BirdStageBlock.PARTY && party.stream().filter(bird -> !bird.isFemale()).count() == 1, "a cock and two hens: " + party);
        says(helper, stage, "bird_stage.lived_in");
        StageBird cock = party.stream().filter(bird -> !bird.isFemale()).findFirst().orElseThrow();
        helper.assertTrue(cock instanceof LyrebirdEntity, "lyrebirds, out of the jungle: " + cock);
        party.forEach(ShowyBirdTests::stays);
        cock.callToStage();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cock.getAction() == LandBird.Action.DISPLAYING, "up goes his tail: " + doing(helper, cock)))
                .thenExecute(() -> helper.assertTrue(BirdStageBlock.perch(stage).distanceTo(cock.position()) < 1.2, "on his stage: " + helper.relativeVec(cock.position())))
                .thenWaitUntil(() -> helper.assertTrue(cock.displays() == 1, "he dances to the end: " + doing(helper, cock)))
                .thenExecute(() -> {
                    helper.assertTrue(lying(helper, ShowyBirds.LYRE_PLUME.get()) == 1, "and drops a plume: " + lying(helper, ShowyBirds.LYRE_PLUME.get()));
                    Config.LYRE_PLUME_CHANCE.set(chance);
                    hedge.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
                    level.setBlockAndUpdate(stage, Blocks.AIR.defaultBlockState());
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void whoeverWatchesABirdOfParadiseIsLuckyAndVillagersRestock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ParadiseBirdEntity bird = helper.spawnWithNoFreeWill(ShowyBirds.PARADISE_BIRD.get(), new BlockPos(12, 2, 12));
        bird.setKind(ParadiseBirdEntity.SUPERB);
        bird.setFemale(false);
        ServerPlayer watcher = present(helper, 12.5, 8.5);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(15, 2, 12));
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(2));
        MerchantOffer bread = new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 2, 1, 0.05F);
        MerchantOffers offers = new MerchantOffers();
        offers.add(bread);
        villager.setOffers(offers);
        sellOut(bread);
        double chance = Config.PARADISE_PLUME_CHANCE.get();
        try {
            Config.PARADISE_PLUME_CHANCE.set(0.0);
            bird.finishDisplay(level);
            helper.assertTrue(watcher.hasEffect(MobEffects.LUCK), "what a show: the luck of it");
            helper.assertFalse(bread.isOutOfStock(), "the farmer puts out fresh bread");
            helper.assertTrue(lying(helper, ShowyBirds.PARADISE_PLUME.get()) == 0, "with no chance of a plume there's none");
            sellOut(bread);
            Config.PARADISE_PLUME_CHANCE.set(1.0);
            bird.finishDisplay(level);
            helper.assertTrue(bread.isOutOfStock(), "but only once a day");
            helper.assertTrue(lying(helper, ShowyBirds.PARADISE_PLUME.get()) == 1 && bird.displays() == 2, "and now he drops one");
        } finally {
            Config.PARADISE_PLUME_CHANCE.set(chance);
        }
        gone(level, watcher);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- The Lyre

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aLyreCalmsAnAngryWolfButNoMonster(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = playerAt(helper, 12.5, 12.5);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 12));
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(15, 2, 12));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 2, 9));
        CockatooEntity cockatoo = helper.spawnWithNoFreeWill(ShowyBirds.COCKATOO.get(), new BlockPos(12, 2, 16));
        wolf.setTarget(cow);
        wolf.setRemainingPersistentAngerTime(400);
        husk.setTarget(cow);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ShowyBirds.LYRE.get()));
        ShowyBirds.LYRE.get().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(wolf.getTarget() == null && !wolf.isAngry(), "the wolf thinks better of it");
        helper.assertTrue(husk.getTarget() == cow, "a husk has no ear for music");
        helper.assertTrue(cockatoo.hearsMusic(), "and the cockatoo has");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ShowyBirds.LYRE.get()), "a tune takes a while");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void showyBirdsAreWaryAndKeepTheirKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = playerAt(helper, 6.5, 6.5);
        keepTheirKind(helper, player, List.of(ShowyBirds.HORNBILL.get(), ShowyBirds.COCKATOO.get(), ShowyBirds.KOOKABURRA.get(), ShowyBirds.LYREBIRD.get(), ShowyBirds.PARADISE_BIRD.get()));
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** Each of {@code types} is wary till it has been fed, and is still what it was after it's been saved: its kind, and cock or hen. */
    static void keepTheirKind(GameTestHelper helper, Player player, List<EntityType<? extends LandBird>> types) {
        for (EntityType<? extends LandBird> type : types) {
            LandBird bird = helper.spawnWithNoFreeWill(type, new BlockPos(7, 2, 7));
            helper.assertTrue(bird.isWaryOf(player), type + " is wary of someone right by it");
            bird.setTrusting(true);
            helper.assertFalse(bird.isWaryOf(player), "but not once it trusts people");
            for (String kind : bird.kinds()) {
                for (boolean female : new boolean[] {false, true}) {
                    bird.setKind(kind);
                    bird.setFemale(female);
                    CompoundTag saved = new CompoundTag();
                    bird.saveWithoutId(saved);
                    LandBird same = type.create(helper.getLevel());
                    same.load(saved);
                    helper.assertTrue(same.getKind().equals(kind) && same.isFemale() == female && same.isTrusting() && same.coat().equals(bird.coat()),
                            type + " stays what it is: " + kind + ", " + same.getKind());
                }
            }
            bird.discard();
        }
    }

    /** A Nest Hollow two logs up, its hole to the north. */
    private static BlockPos hollow(GameTestHelper helper, int x, int z) {
        helper.setBlock(new BlockPos(x, 2, z), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(x, 3, z), Blocks.OAK_LOG);
        BlockPos pos = helper.absolutePos(new BlockPos(x, 4, z));
        helper.getLevel().setBlockAndUpdate(pos, ShowyBirds.NEST_HOLLOW.get().defaultBlockState().setValue(BirdHomeBlock.FACING, Direction.NORTH));
        return pos;
    }

    private static void clear(GameTestHelper helper, int x, int z) {
        for (int y = 4; y >= 2; y--) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
    }

    private static void sellOut(MerchantOffer offer) {
        while (!offer.isOutOfStock()) {
            offer.increaseUses();
        }
    }

    /** {@code player} uses {@code stack} on the block at {@code pos}. Returns how many are left. */
    static int use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        return stack.getCount();
    }

    static Player playerAt(GameTestHelper helper, double x, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** Somebody who's really there, for birds that look for people themselves. */
    static ServerPlayer present(GameTestHelper helper, double x, double z) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bird-watcher"));
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    /**
     * One that gets about as it likes, but doesn't take it into its head to fly off to somewhere else: past the edge of the yard the
     * world stands still, and it with it.
     */
    static <T extends LandBird> T spawnHere(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T bird = helper.spawn(type, pos);
        stays(bird);
        return bird;
    }

    static void stays(LandBird bird) {
        bird.goalSelector.removeAllGoals(goal -> goal instanceof LandBird.FlitGoal);
    }

    static void gone(ServerLevel level, ServerPlayer player) {
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    /** What one of the birds' homes says when it's looked at. */
    static void says(GameTestHelper helper, BlockPos pos, String key) {
        BlockState state = helper.getLevel().getBlockState(pos);
        helper.assertTrue(state.getBlock() instanceof BirdHomeBlock, "there's a home at " + pos);
        ShoreYard.assertSays(helper, ((BirdHomeBlock) state.getBlock()).statusOf(helper.getLevel(), pos), "block.reikosfarming." + key, "it says how it is");
    }

    /** How many of {@code item} are lying about in the yard. */
    static int lying(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), entity -> entity.isAlive() && entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    static String doing(GameTestHelper helper, LandBird bird) {
        return (bird.isFlying() ? "flying to " + (bird.getLanding() == null ? "nowhere in particular" : helper.relativeVec(bird.getLanding())) + ", " : "")
                + bird.getAction() + ", " + (bird.isHungry() ? "hungry, " : "") + "carrying " + BuiltInRegistries.ITEM.getKey(bird.getCarried().getItem()) + ", "
                + AnimalWatch.whatItIsDoing(helper, bird);
    }
}
