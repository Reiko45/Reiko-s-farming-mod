package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.crawly.ClimbingBootsItem;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.CrawlyEntity;
import io.github.reiko45.reikosfarming.crawly.CrawlyItem;
import io.github.reiko45.reikosfarming.crawly.FlatStoneBlock;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import io.github.reiko45.reikosfarming.crawly.StickInsectEggItem;
import io.github.reiko45.reikosfarming.crawly.StickInsectEntity;
import io.github.reiko45.reikosfarming.crawly.Surfaces;
import io.github.reiko45.reikosfarming.crawly.TarantulaEntity;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for tarantulas, scorpions and stick insects: where each kind lives, their dens, what they do about a stranger and what they do
 * for a friend, and what comes of keeping them. The leafcutter ants and the glass tanks are in {@link AntAndTankTests}.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrawlyTests {
    private static final String DAY = "crawly_day";
    private static final String NIGHT = "crawly_night";
    private static long timeBefore;

    private CrawlyTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, 3000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, 14500L);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    /** One of kind {@code kind} that stands where it is. */
    private static <T extends CrawlyEntity> T still(JungleHunterYard yard, EntityType<T> type, BlockPos pos, int kind) {
        T crawly = yard.still(type, pos);
        crawly.setKind(kind);
        return crawly;
    }

    private static void use(CrawlyEntity crawly, Player player) {
        crawly.mobInteract(player, InteractionHand.MAIN_HAND);
    }

    /** Somebody who can be hurt, as other pretend players can't, and keeps count of it. */
    private static final class Stranger extends FakePlayer {
        private int hurts;

        Stranger(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "stranger"));
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            hurts++;
            return true;
        }
    }

    private static Stranger stranger(JungleHunterYard yard, BlockPos pos) {
        return yard.welcome(new Stranger(yard.level), pos, ItemStack.EMPTY);
    }

    /** It stays where it is, but still minds who comes near. */
    private static void rooted(CrawlyEntity crawly) {
        crawly.goalSelector.removeAllGoals(goal -> !goal.getClass().getSimpleName().equals("StandGoal"));
    }

    static BlockHitResult hit(BlockPos pos, Direction side) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5)), side, pos, false);
    }

    static ItemStack craft(GameTestHelper helper, int wide, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(wide, grid.length / wide, List.of(grid));
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = DAY)
    public static void eachKindHasItsOwnCountry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var biome : List.of(Biomes.JUNGLE, Biomes.SAVANNA, Biomes.DESERT, Biomes.BADLANDS)) {
            helper.assertTrue(turnsUpIn(level, Crawlies.TARANTULA.get(), biome) && turnsUpIn(level, Crawlies.SCORPION.get(), biome), "tarantulas and scorpions in " + biome.location());
        }
        helper.assertFalse(turnsUpIn(level, Crawlies.SCORPION.get(), Biomes.SNOWY_PLAINS), "but no scorpions in the snow");
        helper.assertTrue(turnsUpIn(level, Crawlies.STICK_INSECT.get(), Biomes.FOREST) && !turnsUpIn(level, Crawlies.STICK_INSECT.get(), Biomes.DESERT), "stick insects where there are trees");
        for (int kind : new int[] {TarantulaEntity.GOLIATH, TarantulaEntity.PINK_TOE, TarantulaEntity.COBALT_BLUE}) {
            helper.assertTrue(lives(level, kind, Biomes.JUNGLE, TarantulaEntity::kindIn), TarantulaEntity.KINDS.get(kind) + " in the jungle");
        }
        helper.assertTrue(lives(level, TarantulaEntity.RED_KNEE, Biomes.DESERT, TarantulaEntity::kindIn) && lives(level, TarantulaEntity.ROSE_HAIR, Biomes.SAVANNA, TarantulaEntity::kindIn),
                "red knees in the desert, rose hairs on the savanna");
        helper.assertTrue(lives(level, ScorpionEntity.EMPEROR, Biomes.SAVANNA, ScorpionEntity::kindIn) && !lives(level, ScorpionEntity.EMPEROR, Biomes.DESERT, ScorpionEntity::kindIn)
                && lives(level, ScorpionEntity.DEATHSTALKER, Biomes.DESERT, ScorpionEntity::kindIn) && lives(level, ScorpionEntity.BARK, Biomes.BADLANDS, ScorpionEntity::kindIn),
                "emperors where it's green, deathstalkers on the sand, bark scorpions among the red rocks");
        helper.assertTrue(lives(level, StickInsectEntity.LEAF, Biomes.JUNGLE, StickInsectEntity::kindIn) && !lives(level, StickInsectEntity.LEAF, Biomes.FOREST, StickInsectEntity::kindIn)
                && lives(level, StickInsectEntity.TWIG, Biomes.FOREST, StickInsectEntity::kindIn), "leaf insects in the jungle, twigs in the woods");
        helper.assertTrue(growsIn(level, "leafcutter_nest", Biomes.JUNGLE) && !growsIn(level, "leafcutter_nest", Biomes.TAIGA), "nests in the jungle and not in the taiga");
        helper.assertTrue(growsIn(level, "flat_stones", Biomes.DESERT), "flat stones in the desert");
        helper.succeed();
    }

    private static boolean lives(ServerLevel level, int kind, ResourceKey<Biome> biome, java.util.function.ToIntBiFunction<Holder<Biome>, RandomSource> kindIn) {
        Holder<Biome> where = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome);
        RandomSource random = RandomSource.create(11L);
        for (int i = 0; i < 200; i++) {
            if (kindIn.applyAsInt(where, random) == kind) {
                return true;
            }
        }
        return false;
    }

    private static boolean growsIn(ServerLevel level, String feature, ResourceKey<Biome> biome) {
        var features = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getGenerationSettings().features();
        return features.get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()).stream()
                .anyMatch(placed -> placed.is(ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id(feature))));
    }

    // ---- In the hand

    @GameTest(template = YARD, batch = DAY)
    public static void youCanPickUpOneThatTrustsYou(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.CRAWLY_TRUST_CHANCE, 1.0);
        TarantulaEntity spider = still(yard, Crawlies.TARANTULA.get(), MIDDLE, TarantulaEntity.GOLIATH);
        Player player = yard.hand(ItemStack.EMPTY);
        use(spider, player);
        helper.assertTrue(spider.isAlive() && player.getInventory().isEmpty(), "a stranger's hand it keeps out of");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHICKEN));
        use(spider, player);
        helper.assertTrue(spider.isTrusting() && player.getMainHandItem().isEmpty() && spider.meals() == 1, "fed, it comes to trust you");
        spider.setCustomName(Component.literal("Boris"));
        spider.setBald(true);
        use(spider, player);
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(spider.isRemoved() && held.is(Crawlies.TARANTULA_ITEMS.get(TarantulaEntity.GOLIATH).get()), "and gets up on your hand");

        held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(yard.abs(MIDDLE.below()), Direction.UP)));
        List<TarantulaEntity> out = yard.level.getEntitiesOfClass(TarantulaEntity.class, helper.getBounds());
        helper.assertTrue(out.size() == 1 && held.isEmpty(), "put down, there it is again");
        TarantulaEntity boris = out.get(0);
        helper.assertTrue(boris.getKind() == TarantulaEntity.GOLIATH && boris.isTrusting() && boris.isBald() && boris.meals() == 1 && boris.getName().getString().equals("Boris"),
                "just as it was");
        boris.discard();

        ScorpionEntity wild = still(yard, Crawlies.SCORPION.get(), MIDDLE, ScorpionEntity.BARK);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.reiko45.reikosfarming.insect.GardenInsects.BUG_NET.get()));
        player.interactOn(wild, InteractionHand.MAIN_HAND);
        helper.assertTrue(wild.isRemoved() && player.getInventory().contains(new ItemStack(Crawlies.SCORPION_ITEMS.get(ScorpionEntity.BARK).get())), "a Bug Net catches any of them");
        StickInsectEntity twig = still(yard, Crawlies.STICK_INSECT.get(), MIDDLE, StickInsectEntity.SPECTRE);
        player.getInventory().clearContent();
        use(twig, player);
        helper.assertTrue(twig.isRemoved() && player.getMainHandItem().is(Crawlies.STICK_INSECT_ITEMS.get(StickInsectEntity.SPECTRE).get()), "and a stick insect anyone can pick up");
        settings.back();
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void spidersKeepAwayFromATarantula(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Mob spider = yard.still(EntityType.SPIDER, MIDDLE.east(3));
        Mob zombie = yard.still(EntityType.HUSK, MIDDLE.west(3));
        Player player = yard.hand(new ItemStack(Crawlies.TARANTULA_ITEMS.get(0).get()));
        spider.setTarget(player);
        zombie.setTarget(player);
        helper.assertTrue(spider.getTarget() == null && zombie.getTarget() == player, "a spider won't go for you, and a husk doesn't care");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        spider.setTarget(player);
        helper.assertTrue(spider.getTarget() == player, "without it you're on your own");
        yard.done();
    }

    // ---- Tarantulas

    @GameTest(template = YARD, batch = "crawly_burrow", timeoutTicks = 1200, skyAccess = true)
    public static void aTarantulaDigsABurrowAndSitsInIt(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE);
        Player[] visitor = new Player[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(spider.isSheltered() && spider.getDen() != null, "it should be in a burrow, " + yard.doing(spider)))
                .thenExecute(() -> {
                    helper.assertTrue(yard.level.getBlockState(spider.getDen()).is(Crawlies.TARANTULA_BURROW.get()) && !spider.isWithdrawn(), "of its own digging, with its legs out");
                    visitor[0] = yard.person(new BlockPos(3, 1, 3), ItemStack.EMPTY);
                    Vec3 near = Vec3.atBottomCenterOf(spider.getDen()).add(1.5, 0.0, 0.0);
                    visitor[0].setPos(near.x, near.y, near.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(spider.isWithdrawn(), "it feels you coming, and it's gone"))
                .thenExecute(() -> {
                    helper.assertTrue(spider.isSheltered() && !spider.isAlarmed(), "down its hole, not up on its hind legs");
                    visitor[0].setShiftKeyDown(true);
                })
                .thenWaitUntil(() -> helper.assertFalse(spider.isWithdrawn(), "creep, and it comes up again"))
                .thenExecute(() -> ShoreYard.setTime(yard.level, 14000L))
                .thenWaitUntil(() -> helper.assertFalse(spider.isSheltered(), "at night it comes out, " + yard.doing(spider)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "crawly_empty_burrow", timeoutTicks = 800, skyAccess = true)
    public static void anEmptyBurrowDoesJustAsWell(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.TARANTULAS_DIG, false);
        BlockPos hole = MIDDLE.offset(5, 0, 3);
        yard.set(hole, Crawlies.TARANTULA_BURROW.get());
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE.west(3));
        helper.succeedWhen(() -> {
            helper.assertTrue(spider.isSheltered() && yard.abs(hole).equals(spider.getDen()), "it should have moved in, " + yard.doing(spider));
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400, skyAccess = true)
    public static void crowdATarantulaAndYouItch(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE);
        spider.setKind(TarantulaEntity.RED_KNEE);
        rooted(spider);
        Stranger stranger = stranger(yard, MIDDLE.east());
        Mob cow = yard.still(EntityType.COW, MIDDLE.west(2));
        stranger.setShiftKeyDown(true);
        helper.startSequence()
                .thenIdle(60)
                .thenExecute(() -> {
                    helper.assertTrue(!spider.isAlarmed() && !spider.isBald(), "creep up on it, and it doesn't mind");
                    stranger.setPos(spider.getX() + 1.0, spider.getY(), spider.getZ());
                    stranger.setShiftKeyDown(false);
                })
                .thenWaitUntil(() -> helper.assertTrue(spider.isAlarmed(), "stride up, and it's on its hind legs, " + yard.doing(spider)))
                .thenExecute(() -> helper.assertFalse(spider.isBald(), "that's a warning, to begin with"))
                .thenWaitUntil(() -> helper.assertTrue(spider.isBald(), "then it kicks its hairs at you, " + yard.doing(spider)))
                .thenExecute(() -> {
                    helper.assertTrue(cow.hasEffect(Crawlies.ITCHY), "and everyone round it itches");
                    helper.assertTrue(stranger.hurts == 0 && cow.getHealth() == cow.getMaxHealth(), "which doesn't hurt");
                    TarantulaEntity cobalt = still(yard, Crawlies.TARANTULA.get(), MIDDLE.north(8), TarantulaEntity.COBALT_BLUE);
                    helper.assertFalse(cobalt.hasItchyHairs(), "a cobalt blue has none that itch");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400, skyAccess = true)
    public static void aCobaltBlueBites(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE);
        spider.setKind(TarantulaEntity.COBALT_BLUE);
        rooted(spider);
        Stranger stranger = stranger(yard, MIDDLE.east());
        helper.succeedWhen(() -> {
            helper.assertTrue(stranger.hurts == 1 && stranger.hasEffect(MobEffects.POISON) && !stranger.hasEffect(Crawlies.ITCHY) && !spider.isBald(), "it should have bitten, " + yard.doing(spider));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1000, skyAccess = true)
    public static void everyFourMealsItShedsItsSkin(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE);
        spider.setTrusting(true);
        spider.setBald(true);
        Player player = yard.hand(new ItemStack(Items.CHICKEN, 16));
        for (int i = 0; i < TarantulaEntity.MEALS_PER_MOLT; i++) {
            spider.setHungry();
            spider.setInLoveTime(0);
            use(spider, player);
        }
        spider.setInLoveTime(0);
        helper.assertTrue(spider.meals() == TarantulaEntity.MEALS_PER_MOLT, "four meals, not " + spider.meals());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(spider.isMolting(), "it should lie down, " + yard.doing(spider)))
                .thenWaitUntil(() -> helper.assertTrue(yard.lying(Crawlies.TARANTULA_MOLT.get()) == 1, "and climb out of its skin, " + yard.doing(spider)))
                .thenExecute(() -> helper.assertTrue(!spider.isBald() && spider.meals() == 0, "as good as new"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "crawly_eggs", timeoutTicks = 1200, skyAccess = true)
    public static void aPairMakesAnEggSac(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.fence(2);
        Settings settings = new Settings().hold(Config.TARANTULA_EGG_TIME, 200);
        TarantulaEntity one = yard.put(Crawlies.TARANTULA, MIDDLE);
        TarantulaEntity other = yard.put(Crawlies.TARANTULA, MIDDLE.east());
        for (TarantulaEntity spider : List.of(one, other)) {
            spider.setKind(TarantulaEntity.PINK_TOE);
            spider.setTrusting(true);
            spider.setInLove(null);
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(one.hasEggs() || other.hasEggs(), "one of them should have a sac of eggs, " + yard.doing(one)))
                .thenExecute(() -> {
                    TarantulaEntity mother = one.hasEggs() ? one : other;
                    helper.assertTrue(mother.asItem().has(net.minecraft.core.component.DataComponents.CUSTOM_DATA), "she takes it with her in your pocket");
                })
                .thenWaitUntil(() -> {
                    List<TarantulaEntity> little = yard.level.getEntitiesOfClass(TarantulaEntity.class, helper.getBounds().inflate(1.0), TarantulaEntity::isBaby);
                    helper.assertTrue(little.size() >= 2 && !one.hasEggs() && !other.hasEggs(), "till the little ones come out");
                    helper.assertTrue(little.stream().allMatch(spider -> spider.getKind() == TarantulaEntity.PINK_TOE), "of their own kind");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- What they do for a farm

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1200, skyAccess = true)
    public static void atNightTheyClearCropsOfPests(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos crop = MIDDLE.east(4);
        for (BlockPos pos : BlockPos.betweenClosed(crop.offset(-1, 0, -1), crop.offset(1, 0, 1))) {
            yard.set(pos.below(), Blocks.FARMLAND);
            yard.set(pos.immutable(), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        }
        helper.assertTrue(CropDiseases.infect(yard.level, yard.abs(crop), Affliction.PESTS), "the wheat has bugs");
        ScorpionEntity scorpion = yard.put(Crawlies.SCORPION, MIDDLE.west(2));
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(yard.level, yard.abs(crop)) == null, "it should have eaten them, " + yard.doing(scorpion));
            helper.assertTrue(scorpion.pestsTonight() == 1, "and it counts");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 800, skyAccess = true)
    public static void theyHuntSilverfish(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Mob silverfish = yard.still(EntityType.SILVERFISH, MIDDLE.east(4));
        Mob pet = yard.still(EntityType.SILVERFISH, MIDDLE.west(4));
        pet.setCustomName(Component.literal("Nibbles"));
        TarantulaEntity spider = yard.put(Crawlies.TARANTULA, MIDDLE);
        helper.succeedWhen(() -> {
            helper.assertTrue(!silverfish.isAlive(), "it should have the silverfish, " + yard.doing(spider));
            helper.assertTrue(pet.isAlive() && !spider.isHungry() && spider.meals() == 1, "not somebody's pet, and that'll do it for now");
            yard.clear();
        });
    }

    // ---- Scorpions

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 500, skyAccess = true)
    public static void aDeathstalkerStingsAndAnEmperorPinches(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ScorpionEntity stalker = yard.put(Crawlies.SCORPION, MIDDLE);
        stalker.setKind(ScorpionEntity.DEATHSTALKER);
        rooted(stalker);
        Stranger stranger = stranger(yard, MIDDLE.east());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(stalker.isAlarmed(), "up goes its tail, " + yard.doing(stalker)))
                .thenExecute(() -> helper.assertFalse(stranger.hasEffect(MobEffects.POISON), "that's a warning"))
                .thenWaitUntil(() -> helper.assertTrue(stranger.hasEffect(MobEffects.POISON) && stranger.hasEffect(MobEffects.WEAKNESS), "and stung, " + yard.doing(stalker)))
                .thenExecute(() -> {
                    ScorpionEntity emperor = still(yard, Crawlies.SCORPION.get(), MIDDLE.north(5), ScorpionEntity.EMPEROR);
                    Player other = yard.hand(ItemStack.EMPTY);
                    other.setPos(emperor.getX() + 1.0, emperor.getY(), emperor.getZ());
                    emperor.sting(other);
                    helper.assertTrue(other.getHealth() < other.getMaxHealth() && !other.hasEffect(MobEffects.POISON), "the emperor only pinches");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "crawly_stone", timeoutTicks = 900, skyAccess = true)
    public static void byDayAScorpionLiesUnderAStone(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos stone = MIDDLE.offset(4, 0, -3);
        yard.set(stone, Crawlies.FLAT_STONE.get());
        ScorpionEntity scorpion = yard.put(Crawlies.SCORPION, MIDDLE.west(3));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(scorpion.isHidden(), "it should have got in under the stone, " + yard.doing(scorpion)))
                .thenExecute(() -> {
                    BlockPos pos = yard.abs(stone);
                    helper.assertTrue(FlatStoneBlock.turn(yard.level, pos, yard.level.getBlockState(pos)) == scorpion, "turn it over, and there it is");
                    helper.assertTrue(yard.level.getBlockState(pos).getValue(FlatStoneBlock.TURNED) && !scorpion.isHidden() && scorpion.isAlive(), "for all to see");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "crawly_stones")
    public static void whatsUnderAStone(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.FLAT_STONE_RESTOCK_CHANCE, 1.0).hold(Config.FLAT_STONE_SCORPION_CHANCE, 1.0);
        yard.set(MIDDLE, Crawlies.FLAT_STONE.get());
        BlockPos pos = yard.abs(MIDDLE);
        helper.assertTrue(FlatStoneBlock.turn(yard.level, pos, yard.level.getBlockState(pos)) == null && ColdAndSaltYard.lying(helper, 2.0).isEmpty(), "nothing under a new one");
        FlatStoneBlock.turn(yard.level, pos, yard.level.getBlockState(pos));
        helper.assertFalse(yard.level.getBlockState(pos).getValue(FlatStoneBlock.TURNED), "down it goes again");
        yard.level.getBlockState(pos).randomTick(yard.level, pos, yard.level.getRandom());
        helper.assertTrue(yard.level.getBlockState(pos).getValue(FlatStoneBlock.STOCKED), "and something moves in");

        Runnable back = ColdAndSaltYard.biome(helper, Biomes.PLAINS, 4);
        FlatStoneBlock.turn(yard.level, pos, yard.level.getBlockState(pos));
        helper.assertTrue(ColdAndSaltYard.lying(helper, 2.0).size() == 1, "in the plains, a cricket or a worm or the like");
        helper.assertFalse(yard.level.getBlockState(pos).getValue(FlatStoneBlock.STOCKED), "and that's all there was");
        back.run();
        back = ColdAndSaltYard.biome(helper, Biomes.DESERT, 4);
        ScorpionEntity found = FlatStoneBlock.turn(yard.level, pos, yard.level.getBlockState(pos).setValue(FlatStoneBlock.TURNED, false).setValue(FlatStoneBlock.STOCKED, true));
        helper.assertTrue(found != null && found.getKind() != ScorpionEntity.EMPEROR, "in the desert, a scorpion");
        back.run();
        settings.back();
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aDropOfVenom(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ScorpionEntity scorpion = still(yard, Crawlies.SCORPION.get(), MIDDLE, ScorpionEntity.EMPEROR);
        Player player = yard.hand(new ItemStack(Items.GLASS_BOTTLE, 3));
        use(scorpion, player);
        helper.assertTrue(player.getHealth() < player.getMaxHealth() && player.getMainHandItem().getCount() == 3, "it won't have a stranger near its sting");
        scorpion.setTrusting(true);
        use(scorpion, player);
        use(scorpion, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 2 && player.getInventory().countItem(Crawlies.SCORPION_VENOM.get()) == 1 && !scorpion.hasVenom(),
                "from a friend there's one drop, and then no more for a while");

        ItemStack venom = new ItemStack(Crawlies.SCORPION_VENOM.get());
        ItemStack arrow = new ItemStack(Items.ARROW);
        ItemStack poisoned = craft(helper, 3, arrow, arrow, arrow, arrow, venom, arrow, arrow, arrow, arrow);
        helper.assertTrue(poisoned.is(Items.TIPPED_ARROW) && poisoned.getCount() == 8, "it poisons eight arrows");
        helper.assertTrue(craft(helper, 2, venom, new ItemStack(Items.HONEY_BOTTLE)).is(DesertAnimals.ANTIVENOM.get()), "makes Antivenom");
        helper.assertTrue(craft(helper, 2, new ItemStack(DesertAnimals.SNAKE_VENOM.get()), new ItemStack(Items.HONEY_BOTTLE)).is(DesertAnimals.ANTIVENOM.get()), "as a snake's still does");
        helper.assertTrue(craft(helper, 2, venom, PotionContents.createItemStack(Items.POTION, Potions.WATER)).is(ModRegistries.CROP_SPRAY.get()), "and Crop Spray");
        yard.done();
    }

    @GameTest(template = YARD, batch = "crawly_dance", timeoutTicks = 1200, skyAccess = true)
    public static void scorpionsDanceAndCarryTheirYoung(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.fence(2);
        Settings settings = new Settings().hold(Config.SCORPION_YOUNG_TIME, 100);
        ScorpionEntity one = yard.put(Crawlies.SCORPION, MIDDLE.west());
        ScorpionEntity other = yard.put(Crawlies.SCORPION, MIDDLE.east());
        for (ScorpionEntity scorpion : List.of(one, other)) {
            scorpion.setKind(ScorpionEntity.BARK);
            scorpion.setTrusting(true);
            scorpion.setInLove(null);
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(one.isDancing() && other.isDancing(), "they should take each other by the claws, " + yard.doing(one)))
                .thenWaitUntil(() -> helper.assertTrue(one.getYoung() + other.getYoung() >= 3, "and the young get up on their mother's back, " + yard.doing(one)))
                .thenExecute(() -> helper.assertTrue(!one.isDancing() || !other.isInLove(), "that's the dance over"))
                .thenWaitUntil(() -> {
                    List<ScorpionEntity> little = yard.level.getEntitiesOfClass(ScorpionEntity.class, helper.getBounds().inflate(1.0), ScorpionEntity::isBaby);
                    helper.assertTrue(little.size() == ScorpionEntity.YOUNG_THAT_STAY && one.getYoung() + other.getYoung() == 0, "till they're big enough to get down: " + little.size());
                    helper.assertTrue(little.stream().allMatch(scorpion -> scorpion.getKind() == ScorpionEntity.BARK), "of their own kind");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 200, skyAccess = true)
    public static void theyGlowInTheMoonlight(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ScorpionEntity out = still(yard, Crawlies.SCORPION.get(), MIDDLE.west(4), ScorpionEntity.EMPEROR);
        ScorpionEntity in = still(yard, Crawlies.SCORPION.get(), MIDDLE.east(4), ScorpionEntity.EMPEROR);
        yard.set(MIDDLE.east(4).above(2), Blocks.STONE);
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(out.isGlowing(), "out in the moonlight it glows");
                    helper.assertFalse(in.isGlowing(), "and under a roof it doesn't");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    // ---- Stick insects

    @GameTest(template = YARD, batch = "crawly_sticks", timeoutTicks = 1600, skyAccess = true)
    public static void aStickInsectClimbsATreeAndDropsWhenKnocked(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(12, 12, 3);
        StickInsectEntity insect = yard.put(Crawlies.STICK_INSECT, new BlockPos(12, 1, 9));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(insect.isClinging() && insect.getFace() != Direction.DOWN, "it should be up the tree, " + yard.doing(insect)))
                .thenWaitUntil(() -> helper.assertTrue(yard.height(insect) > 1.0, "and higher than that, " + yard.height(insect)))
                .thenExecute(() -> {
                    helper.assertTrue(insect.isNoGravity() && insect.isAlive(), "holding on");
                    insect.hurt(yard.level.damageSources().generic(), 1.0F);
                    helper.assertTrue(insect.isPlayingDead() && !insect.isClinging(), "knocked, it lets go and plays dead");
                })
                .thenWaitUntil(() -> helper.assertTrue(insect.onGround() && insect.isPlayingDead() && insect.getHealth() == insect.getMaxHealth() - 1.0F, "down on the ground, and none the worse"))
                .thenWaitUntil(() -> helper.assertTrue(insect.isClinging(), "when it's quiet it climbs up again, " + yard.doing(insect)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "crawly_frass", timeoutTicks = 400, skyAccess = true)
    public static void whatAStickInsectLeavesIsGoodForCrops(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), 1000L);
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.STICK_INSECT_FRASS_TIME, 20);
        yard.tree(12, 12, 2);
        yard.person(new BlockPos(4, 1, 4), ItemStack.EMPTY).setShiftKeyDown(true);
        StickInsectEntity insect = yard.put(Crawlies.STICK_INSECT, new BlockPos(12, 1, 11));
        insect.clingTo(new Surfaces.Foothold(yard.abs(new BlockPos(12, 1, 11)), Direction.SOUTH), 0.0F);
        helper.assertTrue(insect.isClinging(), "it's on the trunk");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(yard.lying(Crawlies.FRASS.get()) > 0, "there should be Frass under it, " + yard.doing(insect)))
                .thenExecute(() -> {
                    BlockPos soil = new BlockPos(20, 0, 20);
                    yard.set(soil, Blocks.FARMLAND);
                    Player player = yard.hand(new ItemStack(Crawlies.FRASS.get(), 2));
                    player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(yard.abs(soil), Direction.UP)));
                    helper.assertTrue(player.getMainHandItem().getCount() == 1, "it goes on the soil like any fertilizer");
                    ItemStack egg = StickInsectEggItem.of(StickInsectEntity.LEAF);
                    helper.assertTrue(StickInsectEggItem.kindIn(egg) == StickInsectEntity.LEAF && ChickenCoop.hatchesInto(egg) == Crawlies.STICK_INSECT.get(), "its eggs hatch in an Incubator");
                    StickInsectEntity little = yard.still(Crawlies.STICK_INSECT, MIDDLE.north(6));
                    StickInsectEggItem.hatchedFrom(egg, little);
                    helper.assertTrue(little.getKind() == StickInsectEntity.LEAF, "into one like the one that laid it");
                })
                .thenExecute(() -> {
                    settings.back();
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- Climbing Boots

    @GameTest(template = YARD, batch = DAY)
    public static void climbingBootsHoldOnToAWall(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ItemStack molt = new ItemStack(Crawlies.TARANTULA_MOLT.get());
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack boots = craft(helper, 3, molt, string, molt, molt, new ItemStack(Items.LEATHER_BOOTS), molt, ItemStack.EMPTY, string, ItemStack.EMPTY);
        helper.assertTrue(boots.is(Crawlies.CLIMBING_BOOTS.get()), "four molts, string and leather boots");
        Player player = yard.hand(ItemStack.EMPTY);
        player.horizontalCollision = true;
        helper.assertFalse(ClimbingBootsItem.grips(player), "barefoot, you're only standing by a wall");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots);
        helper.assertTrue(ClimbingBootsItem.grips(player), "with them on, you've got hold of it");
        Vec3 falling = new Vec3(0.0, -0.8, 0.0);
        helper.assertTrue(ClimbingBootsItem.climbing(falling, true, false).y == ClimbingBootsItem.CLIMB, "walk into it and up you go");
        helper.assertTrue(ClimbingBootsItem.climbing(falling, false, false).y == -ClimbingBootsItem.SLIDE, "stand still, and you slide down slowly");
        helper.assertTrue(ClimbingBootsItem.climbing(falling, true, true).y == 0.0, "crouch, and you stay put");
        helper.assertTrue(ClimbingBootsItem.climbing(new Vec3(0.0, 0.42, 0.0), true, false).y == 0.42, "and a jump's still a jump");
        player.horizontalCollision = false;
        helper.assertFalse(ClimbingBootsItem.grips(player), "away from the wall they're just boots");
        yard.done();
    }
}
