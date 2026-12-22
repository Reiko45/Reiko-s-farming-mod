package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.island.BoobyEntity;
import io.github.reiko45.reikosfarming.island.CoconutCrabEntity;
import io.github.reiko45.reikosfarming.island.CoconutPalms;
import io.github.reiko45.reikosfarming.island.CoconutsBlock;
import io.github.reiko45.reikosfarming.island.FrigatebirdEntity;
import io.github.reiko45.reikosfarming.island.GiantTortoiseEntity;
import io.github.reiko45.reikosfarming.island.Islands;
import io.github.reiko45.reikosfarming.island.PalmFrondBlock;
import io.github.reiko45.reikosfarming.island.TropicalIslandPiece;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the tropical islands and what lives on the ground there: the islands themselves, coconut palms, giant tortoises that grow, sow,
 * argue and carry people, and coconut crabs that climb, steal and tidy up. The sea birds are in {@link IslandBirdTests}.
 *
 * <p>They run in a {@link JungleHunterYard}, but for the island, which is built a long way off from everything else.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IslandTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String AT_ONCE = "islands";
    private static final String DAY = "islands_day";
    private static final String NIGHT = "islands_night";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private IslandTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void quickly(ServerLevel level) {
        begin(level, 1000L);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterwards(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, 1000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, 14000L);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    private static <T extends Mob> T settled(T mob) {
        mob.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        return mob;
    }

    private static ItemEntity drop(JungleHunterYard yard, BlockPos pos, ItemStack stack) {
        Vec3 at = Vec3.atBottomCenterOf(yard.abs(pos));
        ItemEntity item = new ItemEntity(yard.level, at.x, at.y + 0.1, at.z, stack, 0.0, 0.0, 0.0);
        item.setNoPickUpDelay();
        yard.level.addFreshEntity(item);
        return item;
    }

    // ---- The islands

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void islandsLieInWarmSeasAndTheirAnimalsNowhereElse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var island = structures.getHolderOrThrow(Islands.TROPICAL_ISLAND);
        helper.assertTrue(island.is(Islands.TROPICAL_ISLANDS), "a frigatebird knows the way to it");
        List<ResourceKey<Biome>> seas = island.value().biomes().stream().map(Holder::unwrapKey).map(key -> key.orElseThrow()).toList();
        helper.assertTrue(seas.contains(Biomes.WARM_OCEAN) && seas.contains(Biomes.LUKEWARM_OCEAN) && !seas.contains(Biomes.OCEAN) && !seas.contains(Biomes.COLD_OCEAN), "only where it's warm: " + seas);
        var set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(Islands.TROPICAL_ISLANDS_SET);
        helper.assertTrue(set.placement() instanceof RandomSpreadStructurePlacement spread && spread.spacing() > spread.separation() && spread.separation() * 16 > 112,
                "two never run into each other");
        for (EntityType<?> type : List.of(Islands.GIANT_TORTOISE.get(), Islands.COCONUT_CRAB.get(), Islands.BOOBY.get(), Islands.FRIGATEBIRD.get())) {
            helper.assertFalse(turnsUpIn(level, type, Biomes.BEACH) || turnsUpIn(level, type, Biomes.WARM_OCEAN) || turnsUpIn(level, type, Biomes.JUNGLE), type + " doesn't crowd the beaches");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "islands_built", timeoutTicks = 200)
    public static void anIslandComesOutWholeWithEverythingOnIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A chunk at a time, as the world does it, somewhere no other test ever goes.
        BlockPos middle = new BlockPos(4008, level.getMinBuildHeight() + 14, 4008);
        TropicalIslandPiece piece = new TropicalIslandPiece(middle, 77L);
        BoundingBox all = piece.getBoundingBox();
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(all.minX() >> 4, all.minZ() >> 4), new ChunkPos(all.maxX() >> 4, all.maxZ() >> 4)).toList();
        chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        for (ChunkPos chunk : chunks) {
            level.getChunk(chunk.x, chunk.z);
            BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ());
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(chunk.toLong()), box, chunk, middle);
        }
        AABB bounds = AABB.of(all);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(GiantTortoiseEntity.class, bounds).size() >= 2, "giant tortoises: "
                        + level.getEntitiesOfClass(Mob.class, bounds)))
                .thenExecute(() -> {
                    int hearts = 0;
                    int loose = 0;
                    int coconuts = 0;
                    int nests = 0;
                    int hoards = 0;
                    int sand = 0;
                    for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, -4, -24), middle.offset(24, 20, 24))) {
                        BlockState state = level.getBlockState(pos);
                        if (state.is(CoconutPalms.FROND)) {
                            hearts += state.getValue(PalmFrondBlock.PART) == PalmFrondBlock.Part.HEART ? 1 : 0;
                            loose += PalmFrondBlock.isHeld(level, pos, state) ? 0 : 1;
                        } else if (state.is(CoconutPalms.COCONUTS)) {
                            coconuts++;
                        } else if (state.is(Islands.BOOBY_NEST)) {
                            nests++;
                        } else if (state.is(Blocks.SAND)) {
                            sand++;
                        } else if (state.is(Blocks.BARREL)) {
                            helper.assertTrue(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && barrel.getLootTable() == Islands.ROBBER_CRAB_HOARD, "what the crabs have hoarded");
                            helper.assertTrue(!level.getBlockState(pos.above()).isAir(), "is under the sand");
                            hoards++;
                        }
                    }
                    helper.assertTrue(hearts >= 4 && loose == 0, "palms, none of them cut in two: " + hearts + ", " + loose + " loose");
                    helper.assertTrue(coconuts >= hearts * 2 && nests >= 2 && hoards == 1 && sand > 200, "coconuts " + coconuts + ", nests " + nests + ", hoards " + hoards + ", sand " + sand);
                    int boobies = level.getEntitiesOfClass(BoobyEntity.class, bounds).size();
                    helper.assertTrue(boobies == nests * 2, "two boobies to a nest: " + boobies + " at " + nests);
                    helper.assertTrue(level.getEntitiesOfClass(CoconutCrabEntity.class, bounds).size() >= 2, "coconut crabs");
                    helper.assertTrue(!level.getEntitiesOfClass(FrigatebirdEntity.class, bounds).isEmpty(), "frigatebirds");
                    level.getEntitiesOfClass(Entity.class, bounds.inflate(40.0), entity -> !(entity instanceof Player)).forEach(Entity::discard);
                    chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                })
                .thenSucceed();
    }

    // ---- Coconut palms

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aCoconutComesUpAsAPalm(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE.below(), Blocks.SAND);
        yard.set(MIDDLE, CoconutPalms.SPROUTING_COCONUT.get());
        BlockPos base = yard.abs(MIDDLE);
        for (int i = 0; i < 2; i++) {
            BlockState state = yard.level.getBlockState(base);
            helper.assertTrue(state.is(CoconutPalms.SPROUTING_COCONUT), "it takes two steps");
            CoconutPalms.SPROUTING_COCONUT.get().performBonemeal(yard.level, yard.level.random, base, state);
        }
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-4, 0, -4), MIDDLE.offset(4, 12, 4))) {
            if (!helper.getBlockState(pos).isAir()) {
                yard.mind(pos);
            }
        }
        int height = 0;
        while (yard.level.getBlockState(base.above(height)).is(CoconutPalms.TRUNK)) {
            height++;
        }
        BlockPos heart = base.above(height);
        helper.assertTrue(height >= CoconutPalms.SHORTEST && height <= CoconutPalms.TALLEST && yard.level.getBlockState(heart).getValue(PalmFrondBlock.PART) == PalmFrondBlock.Part.HEART,
                "a trunk with its heart on top, " + height + " blocks tall");
        int fronds = 0;
        for (BlockPos pos : BlockPos.betweenClosed(heart.offset(-1, 0, -1), heart.offset(1, 0, 1))) {
            fronds += yard.level.getBlockState(pos).is(CoconutPalms.FROND) && !pos.equals(heart) ? 1 : 0;
        }
        helper.assertTrue(fronds == 8, "eight fronds round it: " + fronds);
        BlockPos bunch = BlockPos.findClosestMatch(heart.below(), 1, 0, pos -> yard.level.getBlockState(pos).is(CoconutPalms.COCONUTS)).orElse(null);
        helper.assertTrue(bunch != null && yard.level.getBlockState(bunch).getValue(CoconutsBlock.AGE) == 0, "and coconuts to come");

        // Picked when they're brown, and not before.
        helper.assertTrue(CoconutsBlock.drop(yard.level, bunch) == 0, "green ones stay where they are");
        yard.level.setBlock(bunch, yard.level.getBlockState(bunch).setValue(CoconutsBlock.AGE, CoconutsBlock.RIPE), 2);
        int picked = CoconutsBlock.drop(yard.level, bunch);
        helper.assertTrue(picked > 0 && yard.lying(CoconutPalms.COCONUT.get()) == picked && yard.level.getBlockState(bunch).getValue(CoconutsBlock.AGE) == 0, "brown ones come off, and more grow");

        // Without its trunk it withers, from the heart out.
        yard.level.removeBlock(heart.below(), false);
        helper.assertTrue(yard.level.getBlockState(bunch).isAir(), "the coconuts go with the trunk");
        BlockPos inner = heart.north();
        yard.level.getBlockState(inner).randomTick(yard.level, inner, yard.level.random);
        helper.assertTrue(yard.level.getBlockState(inner).is(CoconutPalms.FROND), "a frond holds as long as the heart does");
        yard.level.getBlockState(heart).randomTick(yard.level, heart, yard.level.random);
        yard.level.getBlockState(inner).randomTick(yard.level, inner, yard.level.random);
        helper.assertTrue(yard.level.getBlockState(heart).isAir() && yard.level.getBlockState(inner).isAir(), "and then goes too");
        yard.done();
    }

    private static CraftingInput grid(ItemStack... items) {
        return CraftingInput.of(1, items.length, List.of(items));
    }

    private static ItemStack craft(ServerLevel level, CraftingInput input) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void everyBitOfACoconutIsGoodForSomething(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack coconut = new ItemStack(CoconutPalms.COCONUT.get());
        CraftingInput split = grid(coconut);
        ItemStack halves = craft(level, split);
        helper.assertTrue(halves.is(CoconutPalms.COCONUT_HALF.get()) && halves.getCount() == 2, "split, it's two halves");
        helper.assertTrue(level.getRecipeManager().getRemainingItemsFor(RecipeType.CRAFTING, split, level).getFirst().is(CoconutPalms.COIR.get()), "and the husk is left");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        helper.assertTrue(halves.copyWithCount(1).finishUsingItem(level, player).is(CoconutPalms.COCONUT_SHELL.get()) && player.getFoodData().getFoodLevel() == 13, "eaten out, a half is a shell");
        ItemStack coir = new ItemStack(CoconutPalms.COIR.get());
        ItemStack rope = craft(level, grid(coir, coir, coir));
        helper.assertTrue(rope.is(Textiles.ROPE_ITEM.get()) && rope.getCount() == 2, "coir makes rope");
        helper.assertTrue(craft(level, grid(coir, coir)).is(Items.STRING), "and string");
        ItemStack planks = craft(level, grid(new ItemStack(CoconutPalms.TRUNK_ITEM.get())));
        helper.assertTrue(planks.is(Items.JUNGLE_PLANKS) && planks.getCount() == 4, "the trunk makes planks");
        helper.succeed();
    }

    // ---- Giant tortoises

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aTortoiseThatKnowsYouCarriesYou(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GiantTortoiseEntity tortoise = yard.still(Islands.GIANT_TORTOISE, MIDDLE);
        tortoise.setYears(80);
        Player player = yard.hand(ItemStack.EMPTY);
        tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!player.isPassenger() && !tortoise.isTrusting(), "not somebody it has never met");
        player.setShiftKeyDown(true);
        for (int i = 0; i < 5; i++) {
            tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(tortoise.isTall() && !tortoise.isTrusting(), "it stretches its neck out to be scratched, and one scratch is one, however long it goes on");
        ItemStack cactus = new ItemStack(Items.CACTUS, 8);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, cactus);
        tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(tortoise.isTrusting() && cactus.getCount() == 6, "two bites of cactus later it knows you");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        tortoise.setYears(GiantTortoiseEntity.RIDE_YEARS - 1);
        tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.isPassenger(), "a small one can't carry you");
        tortoise.setYears(80);
        tortoise.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getVehicle() == tortoise && tortoise.getControllingPassenger() == null, "a big one can, wherever it likes to go");
        player.setItemInHand(InteractionHand.OFF_HAND, cactus);
        helper.assertTrue(tortoise.getControllingPassenger() == player, "or where you hold out something to eat");
        player.stopRiding();
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void tortoisesGrowAllTheirLives(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GiantTortoiseEntity tortoise = yard.still(Islands.GIANT_TORTOISE, MIDDLE);
        float before = 0.0F;
        for (int years : new int[] {0, 10, 40, 100}) {
            tortoise.setYears(years);
            helper.assertTrue(tortoise.getScale() > before && tortoise.getYears() == years, "bigger at " + years);
            before = tortoise.getScale();
        }
        tortoise.setYears(160);
        helper.assertTrue(tortoise.getScale() == before, "but not for ever");
        GiantTortoiseEntity saddle = yard.still(Islands.GIANT_TORTOISE, new BlockPos(16, 1, 12));
        saddle.setCoat(GiantTortoiseEntity.SADDLEBACK);
        tortoise.setCoat(GiantTortoiseEntity.DOMED);
        saddle.setYears(100);
        helper.assertTrue(saddle.reach() > tortoise.reach(), "a saddleback reaches higher");
        tortoise.setTrusting(true);
        CompoundTag saved = tortoise.saveWithoutId(new CompoundTag());
        GiantTortoiseEntity loaded = Islands.GIANT_TORTOISE.get().create(yard.level);
        helper.assertTrue(loaded != null, "a tortoise can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getYears() == 160 && loaded.getScale() == tortoise.getScale() && loaded.isTrusting() && loaded.getCoat().equals(GiantTortoiseEntity.DOMED), "all of it's kept");
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void tortoisesSowWhatTheyveEaten(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.GIANT_TORTOISE_SEED_CHANCE, 1.0);
        GiantTortoiseEntity tortoise = yard.still(Islands.GIANT_TORTOISE, MIDDLE);
        boolean[] left = {tortoise.ate(yard.level), tortoise.ate(yard.level), tortoise.ate(yard.level)};
        settings.back();
        int plants = 0;
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-3, 0, -3), MIDDLE.offset(3, 1, 3))) {
            if (helper.getBlockState(pos).is(Islands.GIANT_TORTOISE_SOWS)) {
                plants++;
                yard.mind(pos);
            }
        }
        helper.assertTrue(!left[0] && !left[1] && left[2] && yard.lying(Composting.MANURE.get()) == 1, "every third meal it leaves something behind");
        helper.assertTrue(plants == 1 && tortoise.sown() == 1, "and something comes up from it: " + plants);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-4, -1, -4), MIDDLE.offset(4, -1, 4))) {
            yard.set(pos.immutable(), Blocks.SAND);
        }
        BlockPos cactus = tortoise.sow(yard.level);
        helper.assertTrue(cactus != null && yard.level.getBlockState(cactus).is(Blocks.CACTUS), "on sand it's a cactus");
        yard.level.setBlock(cactus, Blocks.AIR.defaultBlockState(), 2);
        yard.done();
    }

    @GameTest(template = YARD, batch = "islands_grazing", skyAccess = true, timeoutTicks = 4000)
    public static void aTortoiseEatsTheTopOffACactus(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        BlockPos cactus = new BlockPos(12, 1, 15);
        yard.set(cactus.below(), Blocks.SAND);
        for (int up = 0; up < 3; up++) {
            yard.set(cactus.above(up), Blocks.CACTUS);
        }
        GiantTortoiseEntity domed = settled(yard.put(Islands.GIANT_TORTOISE, new BlockPos(9, 1, 15)));
        domed.setCoat(GiantTortoiseEntity.DOMED);
        GiantTortoiseEntity saddleback = settled(yard.put(Islands.GIANT_TORTOISE, new BlockPos(12, 1, 10)));
        saddleback.setCoat(GiantTortoiseEntity.SADDLEBACK);
        for (GiantTortoiseEntity one : List.of(domed, saddleback)) {
            one.setMale(false);
        }
        saddleback.setNoAi(true);
        helper.startSequence()
                .thenExecuteFor(200, () -> helper.assertTrue(helper.getBlockState(cactus.above(2)).is(Blocks.CACTUS), "it's over the head of a domed one"))
                .thenExecute(() -> saddleback.setNoAi(false))
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockState(cactus.above(2)).isAir(), "a saddleback gets at it: " + yard.doing(saddleback)))
                .thenExecute(() -> domed.setNoAi(false))
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockState(cactus.above()).isAir(), "and then the other one can reach too: " + yard.doing(domed)))
                .thenExecute(() -> {
                    helper.assertTrue(helper.getBlockState(cactus).is(Blocks.CACTUS), "the rest is left to grow");
                    helper.assertTrue(domed.getHealth() == domed.getMaxHealth() && saddleback.getHealth() == saddleback.getMaxHealth(), "spines don't bother them");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void whoeverHoldsHisHeadHigherWins(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GiantTortoiseEntity big = settled(yard.put(Islands.GIANT_TORTOISE, new BlockPos(9, 1, 12)));
        GiantTortoiseEntity small = settled(yard.put(Islands.GIANT_TORTOISE, new BlockPos(15, 1, 12)));
        for (GiantTortoiseEntity one : List.of(big, small)) {
            one.setMale(true);
            one.setCoat(GiantTortoiseEntity.DOMED);
        }
        big.setYears(90);
        small.setYears(40);
        helper.assertTrue(small.isRival(big), "two males can't agree");
        small.challenge(big);
        boolean[] stretched = new boolean[1];
        helper.onEachTick(() -> stretched[0] |= big.isTall() && small.isTall());
        helper.succeedWhen(() -> {
            helper.assertTrue(stretched[0], "up they go, both of them: " + yard.doing(small));
            helper.assertTrue(big.duelsWon() == 1 && small.duelsWon() == 0 && small.rival() == null, "and the taller one's right: " + yard.doing(big));
            helper.assertTrue(small.getHealth() == small.getMaxHealth(), "without a blow");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aTortoiseShutsItselfUp(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GiantTortoiseEntity tortoise = yard.still(Islands.GIANT_TORTOISE, MIDDLE);
        float whole = tortoise.getHealth();
        tortoise.hurt(tortoise.damageSources().generic(), 10.0F);
        float first = whole - tortoise.getHealth();
        helper.assertTrue(first > 0.0F && tortoise.isTucked(), "it feels the first blow, and pulls its head in");
        tortoise.invulnerableTime = 0;
        whole = tortoise.getHealth();
        tortoise.hurt(tortoise.damageSources().mobAttack(tortoise), 10.0F);
        helper.assertTrue(whole - tortoise.getHealth() < first * 0.25F, "and hardly the next: " + (whole - tortoise.getHealth()) + " after " + first);
        helper.assertTrue(tortoise.isInvulnerableTo(tortoise.damageSources().cactus()), "cactus is only dinner");
        yard.done();
    }

    // ---- Coconut crabs

    /** A palm five blocks tall at {@code at} with ripe coconuts on it. */
    private static void palm(JungleHunterYard yard, BlockPos at) {
        Map<BlockPos, BlockState> parts = CoconutPalms.plan(at, CoconutPalms.SHORTEST, RandomSource.create(3L));
        parts.forEach((pos, state) -> yard.set(pos, state.is(CoconutPalms.COCONUTS) ? state.setValue(CoconutsBlock.AGE, CoconutsBlock.RIPE) : state));
    }

    @GameTest(template = YARD, batch = "islands_climbing", skyAccess = true, timeoutTicks = 2400)
    public static void aCrabClimbsForItsSupper(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 14000L);
        Settings settings = new Settings().hold(Config.COCONUTS_FALL, false);
        palm(yard, new BlockPos(12, 1, 15));
        CoconutCrabEntity crab = settled(yard.put(Islands.COCONUT_CRAB, new BlockPos(12, 1, 9)));
        crab.setHungry(true);
        double[] top = new double[1];
        helper.onEachTick(() -> top[0] = Math.max(top[0], crab.getAction() == CoconutCrabEntity.Action.CLIMBING ? yard.height(crab) : 0.0));
        helper.succeedWhen(() -> {
            helper.assertTrue(top[0] > 3.0 && crab.snipped() >= 1, "up the palm it goes, and snips them off: " + top[0] + " up, " + yard.doing(crab));
            helper.assertTrue(crab.cracked() == 1 && !crab.isHungry(), "comes down after them and cracks one: " + crab.getAction() + ", " + yard.doing(crab));
            helper.assertTrue(yard.lying(CoconutPalms.COCONUT_SHELL.get()) == 1 && yard.lying(CoconutPalms.COIR.get()) == 1, "and leaves the shell and the husk");
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void aWildCrabIsARobber(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoconutCrabEntity crab = settled(yard.put(Islands.COCONUT_CRAB, new BlockPos(9, 1, 9)));
        crab.setHungry(false);
        crab.setHome(yard.abs(new BlockPos(9, 1, 9)));
        ItemEntity dirt = drop(yard, new BlockPos(12, 1, 11), new ItemStack(Items.DIRT));
        ItemEntity spade = drop(yard, new BlockPos(14, 1, 14), new ItemStack(Items.IRON_SHOVEL));
        helper.succeedWhen(() -> {
            helper.assertTrue(crab.getCarried().is(Items.IRON_SHOVEL) && !spade.isAlive() && crab.taken() == 1, "it can't leave a good shovel lying: " + yard.doing(crab));
            helper.assertTrue(crab.distanceToSqr(Vec3.atBottomCenterOf(yard.abs(new BlockPos(9, 1, 9)))) < 9.0, "and takes it home: " + yard.doing(crab));
            helper.assertTrue(dirt.isAlive(), "dirt's nothing to it");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1600)
    public static void aTameCrabTidiesUp(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos chest = new BlockPos(11, 1, 9);
        CoconutCrabEntity crab = settled(yard.put(Islands.COCONUT_CRAB, new BlockPos(9, 1, 9)));
        crab.tame(yard.person(new BlockPos(3, 1, 3), ItemStack.EMPTY));
        crab.setHungry(false);
        crab.setHome(yard.abs(new BlockPos(9, 1, 9)));
        helper.assertTrue(crab.chest() == null, "with nowhere to put things it lets them lie");
        ItemEntity stones = drop(yard, new BlockPos(15, 1, 14), new ItemStack(Items.COBBLESTONE, 20));
        helper.assertFalse(crab.wants(stones), "all of them");
        yard.set(chest, Blocks.CHEST);
        helper.assertTrue(yard.abs(chest).equals(crab.chest()) && crab.wants(stones), "with a chest it's another matter");
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.level.getBlockEntity(yard.abs(chest)) instanceof ChestBlockEntity box && box.countItem(Items.COBBLESTONE) == 20,
                    "everything goes in the chest: " + crab.getCarried() + ", " + yard.doing(crab));
            helper.assertTrue(crab.tidied() == 1 && crab.getCarried().isEmpty(), "in one go");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void coconutsWinACrabOver(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoconutCrabEntity crab = yard.still(Islands.COCONUT_CRAB, MIDDLE);
        Player stranger = yard.hand(ItemStack.EMPTY);
        crab.mobInteract(stranger, InteractionHand.MAIN_HAND);
        helper.assertTrue(stranger.getHealth() < stranger.getMaxHealth() && !crab.isTame(), "touch a wild one and it pinches");
        Player player = yard.person(MIDDLE, ItemStack.EMPTY); // nothing hurts this one
        ItemStack coconuts = new ItemStack(CoconutPalms.COCONUT.get(), 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, coconuts);
        for (int i = 0; i < 60 && !crab.isTame(); i++) {
            crab.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(crab.isTame() && crab.isOwnedBy(player) && coconuts.getCount() < 64, "it can't say no to a coconut for ever");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crab.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(crab.isOrderedToSit() && crab.blockPosition().equals(crab.getHome()), "then it stays where you tell it to");
        crab.setCoat("violet");
        crab.carry(new ItemStack(Items.CLOCK));
        CoconutCrabEntity loaded = Islands.COCONUT_CRAB.get().create(yard.level);
        helper.assertTrue(loaded != null, "a crab can be made");
        loaded.load(crab.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.getCoat().equals("violet") && loaded.getCarried().is(Items.CLOCK) && crab.getHome().equals(loaded.getHome()), "it keeps its colour, its home and your clock");
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true, timeoutTicks = 200)
    public static void crabsComeToAPalmByTheSeaAtNight(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        palm(yard, MIDDLE);
        BlockPos bunch = BlockPos.findClosestMatch(yard.abs(MIDDLE.above(4)), 1, 0, pos -> level.getBlockState(pos).is(CoconutPalms.COCONUTS)).orElseThrow();
        Settings settings = new Settings().hold(Config.COCONUT_CRAB_ARRIVAL_CHANCE, 1.0).hold(Config.COCONUTS_FALL, false);
        GameRules.BooleanValue spawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean before = spawning.get();
        long time = level.getDayTime();
        spawning.set(true, level.getServer());
        AABB about = new AABB(bunch).inflate(10.0);
        int[] came = new int[3];
        JungleHunterYard.atTime(level, 18000L);
        level.getBlockState(bunch).randomTick(level, bunch, level.random);
        came[0] = level.getEntitiesOfClass(CoconutCrabEntity.class, about).size();
        Runnable inland = ColdAndSaltYard.biome(helper, Biomes.BEACH, 12);
        JungleHunterYard.atTime(level, 6000L);
        level.getBlockState(bunch).randomTick(level, bunch, level.random);
        came[1] = level.getEntitiesOfClass(CoconutCrabEntity.class, about).size();
        JungleHunterYard.atTime(level, 18000L);
        for (int i = 0; i < 30; i++) {
            level.getBlockState(bunch).randomTick(level, bunch, level.random);
        }
        came[2] = level.getEntitiesOfClass(CoconutCrabEntity.class, about).size();
        JungleHunterYard.atTime(level, time);
        inland.run();
        spawning.set(before, level.getServer());
        settings.back();
        helper.assertTrue(came[0] == 0, "not inland");
        helper.assertTrue(came[1] == 0, "nor by day");
        helper.assertTrue(came[2] == 2, "but on a warm shore at night one comes, and another, and then that's enough: " + came[2]);
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void whatTheyCarryOffIsWorthDiggingFor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int shiny = 0;
        for (int i = 0; i < 20; i++) {
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(MIDDLE)))
                    .create(LootContextParamSets.CHEST);
            List<ItemStack> hoard = level.getServer().reloadableRegistries().getLootTable(Islands.ROBBER_CRAB_HOARD).getRandomItems(params);
            helper.assertTrue(hoard.stream().anyMatch(stack -> is(stack, CoconutPalms.COCONUT_SHELL.get(), CoconutPalms.COIR.get(), CoconutPalms.COCONUT.get())), "what's left of their suppers");
            shiny += hoard.stream().filter(stack -> stack.is(Islands.COCONUT_CRAB_TREASURES)).mapToInt(ItemStack::getCount).sum();
        }
        helper.assertTrue(shiny > 100, "and everything that shines: " + shiny);
        helper.succeed();
    }

    private static boolean is(ItemStack stack, Item... items) {
        return List.of(items).contains(stack.getItem());
    }
}
