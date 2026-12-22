package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bamboo.BambooGroves;
import io.github.reiko45.reikosfarming.bear.BearEntity;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlock;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlockEntity;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.smallhunter.RedPandaEntity;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.smallhunter.WeaselEntity;
import io.github.reiko45.reikosfarming.smallhunter.WolverineEntity;
import io.github.reiko45.reikosfarming.squirrel.NutCaches;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for weasels, wolverines and red pandas: a war dance and the end of a mouse; a weasel in the woodpile keeping mice out of a silo;
 * an egg carried home, and a fence round the rest; an ermine in the snow; a wolverine seeing off a bear, robbing a rack of jerky, and
 * staying with somebody who's fed it; a red panda standing up to a wolf, eating bamboo, and napping. They run in a
 * {@link JungleHunterYard}, in batches of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmallHunterTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "small_hunters";
    private static final String NIGHT = "small_hunters_night";
    private static long timeBefore;

    private SmallHunterTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MORNING);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    // ---- weasels

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void aWeaselDancesForAMouseAndPounces(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        MouseEntity mouse = yard.put(Mice.ENTITY, new BlockPos(8, 1, 8));
        LivingEntity named = yard.still(EntityType.RABBIT, new BlockPos(18, 1, 6));
        named.setCustomName(net.minecraft.network.chat.Component.literal("Clover"));
        helper.assertTrue(SmallHunters.isWeaselPrey(mouse) && !SmallHunters.isWeaselPrey(named), "a mouse is prey, a rabbit with a name isn't");
        WeaselEntity weasel = yard.put(SmallHunters.WEASEL, new BlockPos(16, 1, 16));
        helper.assertTrue(weasel.isOut() && weasel.isHunting(), "a weasel's about at night");
        boolean[] danced = new boolean[1];

        helper.onEachTick(() -> danced[0] |= weasel.isDancing());
        helper.succeedWhen(() -> {
            helper.assertTrue(!mouse.isAlive() && weasel.caught() == 1, "it should catch the mouse, " + yard.doing(weasel));
            helper.assertTrue(danced[0], "after its war dance");
            helper.assertTrue(named.isAlive() && !weasel.isHunting(), "and have a rest");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWeaselInTheWoodpileKeepsMiceOutOfTheSilo(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        BlockPos pile = new BlockPos(8, 1, 12);
        SiloBlockEntity silo = MiceTests.placeSilo(helper, MIDDLE);
        silo.setContents(10, 0);
        yard.set(pile, Woodlot.FIREWOOD_PILE.get());
        BlockPos store = yard.abs(MIDDLE);
        helper.assertTrue(SmallHunters.weaselHomesNear(level, store, SmallHunters.PILE_SEARCH).contains(yard.abs(pile)), "there's a woodpile near the silo");
        if (Mice.enabled()) {
            MouseEntity mouse = Mice.tryMoveIn(level, store, level.getRandom(), 1.0);
            helper.assertTrue(mouse != null, "with no weasel, a mouse moves in");
            mouse.discard();
        }
        WeaselEntity weasel = SmallHunters.moveIn(level, yard.abs(pile), level.getRandom());
        helper.assertTrue(weasel != null && yard.abs(pile).equals(weasel.home()) && weasel.isPersistenceRequired(), "a weasel moves into the woodpile");
        yard.mind(weasel);
        helper.assertTrue(SmallHunters.weaselWatches(level, store), "and the silo's in its hunting ground");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "so no mouse moves in");
        if (Mice.enabled()) {
            helper.assertTrue(Mice.statusNote(level, store).getContents() instanceof TranslatableContents note
                    && note.getKey().equals("mice.reikosfarming.weasel_watch"), "the silo says why");
        }
        helper.assertFalse(SmallHunters.WEASEL.get().is(FarmDogs.CHASES) || SmallHunters.WOLVERINE.get().is(FarmDogs.CHASES),
                "and dogs leave it to its work");
        CompoundTag saved = new CompoundTag();
        weasel.saveWithoutId(saved);
        WeaselEntity copy = SmallHunters.WEASEL.get().create(level);
        helper.assertTrue(copy != null, "a weasel can be made");
        copy.load(saved);
        helper.assertTrue(yard.abs(pile).equals(copy.home()), "it remembers its home");
        helper.setBlock(MIDDLE, Blocks.AIR);
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1500)
    public static void aWeaselCarriesOneEggHomeUnlessTheresAFence(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos pile = new BlockPos(5, 1, 12);
        yard.set(pile, Woodlot.FIREWOOD_PILE.get());
        yard.set(MIDDLE, ChickenCoop.NESTING_BOX.get());
        yard.fence(1);
        NestingBoxBlockEntity box = helper.getBlockEntity(MIDDLE);
        box.lay(new ItemStack(Items.EGG));
        box.lay(new ItemStack(Items.EGG));
        WeaselEntity outside = yard.put(SmallHunters.WEASEL, new BlockPos(7, 1, 12));
        WeaselEntity[] thief = new WeaselEntity[1];
        boolean[] carried = new boolean[1];

        helper.onEachTick(() -> carried[0] |= thief[0] != null && thief[0].getCarried().is(Items.EGG));
        helper.startSequence()
                .thenExecuteAfter(200, () -> {
                    helper.assertTrue(outside.wantsEgg() && box.eggCount() == 2, "a fence keeps the eggs safe, " + yard.doing(outside));
                    outside.discard();
                    for (int i = -1; i <= 1; i++) {
                        helper.setBlock(MIDDLE.offset(-3, 0, i), Blocks.AIR);
                    }
                    thief[0] = yard.put(SmallHunters.WEASEL, new BlockPos(7, 1, 14));
                    thief[0].setHome(yard.abs(pile));
                })
                .thenWaitUntil(() -> helper.assertTrue(carried[0] && box.eggCount() == 1, "through a gap, it has one, " + yard.doing(thief[0])))
                .thenWaitUntil(() -> helper.assertTrue(thief[0].getCarried().isEmpty(), "and eats it"))
                .thenExecute(() -> {
                    helper.assertTrue(thief[0].isCover(thief[0].blockPosition()), "at home by its woodpile, " + yard.doing(thief[0]));
                    helper.assertTrue(yard.lying(Items.EGG) == 0 && !thief[0].wantsEgg() && box.eggCount() == 1, "one a night's enough");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whereItSnowsAWeaselIsAnErmineAndAnEggBaitsATrap(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        helper.assertTrue(born(yard).variantName().equals("brown"), "on the plains a weasel's brown");
        Holder<Biome> before = level.getBiome(yard.abs(MIDDLE));
        fillBiome(helper, level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.SNOWY_TAIGA));
        WeaselEntity ermine = born(yard);
        fillBiome(helper, before);
        helper.assertTrue(ermine.variantName().equals("ermine"), "in the snow it's an ermine");

        yard.set(MIDDLE, NightCritters.LIVE_TRAP.get().defaultBlockState().setValue(LiveTrapBlock.FACING, Direction.NORTH));
        LiveTrapBlockEntity trap = helper.getBlockEntity(MIDDLE);
        helper.assertTrue(LiveTrapBlockEntity.isBait(new ItemStack(Items.EGG)) && ermine.isBait(new ItemStack(Items.EGG)), "it goes for an egg");
        trap.setBait(new ItemStack(Items.EGG));
        ermine.moveTo(yard.abs(MIDDLE.north(3)).getCenter());
        level.addFreshEntity(ermine);
        yard.mind(ermine);
        helper.assertTrue(trap.catchAnimal(ermine) && trap.animalType() == SmallHunters.WEASEL.get(), "into a Live Trap");
        Entity out = trap.release(null);
        helper.assertTrue(out instanceof WeaselEntity freed && freed.variantName().equals("ermine"), "and comes out as it went in");
        yard.mind(out);
        yard.done();
    }

    // ---- wolverines

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 800)
    public static void aWolverineSeesOffABearAndACoyote(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BearEntity bear = yard.still(Bears.GRIZZLY_BEAR, new BlockPos(6, 1, 12));
        CoyoteEntity coyote = yard.still(Predators.COYOTE, new BlockPos(18, 1, 12));
        Wolf pet = yard.still(EntityType.WOLF, new BlockPos(12, 1, 18));
        helper.assertTrue(SmallHunters.isSeenOffByWolverines(pet), "a wild wolf isn't welcome");
        pet.setTame(true, false);
        pet.setOwnerUUID(UUID.randomUUID());
        helper.assertFalse(SmallHunters.isSeenOffByWolverines(pet), "somebody's pet is left alone");
        WolverineEntity wolverine = yard.put(SmallHunters.WOLVERINE, MIDDLE);
        helper.assertTrue(wolverine.findIntruder() == bear || wolverine.findIntruder() == coyote, "a wolverine won't have a bear about, or a coyote");
        boolean[] fled = new boolean[2];

        helper.onEachTick(() -> {
            fled[0] |= bear.isFleeing();
            fled[1] |= coyote.isSeenOff();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(fled[0] && fled[1] && wolverine.seenOff() >= 2, "it should see off both of them, " + yard.doing(wolverine));
            helper.assertTrue(wolverine.getHealth() == wolverine.getMaxHealth() && bear.isAlive() && coyote.isAlive() && pet.isAlive(),
                    "and nobody's hurt");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 2400)
    public static void aWolverineEatsOnePieceOfJerkyAndBuriesAnother(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DryingRackBlockEntity rack = rackOfJerky(yard);
        WolverineEntity wolverine = yard.put(SmallHunters.WOLVERINE, new BlockPos(17, 1, 17));
        helper.assertTrue(wolverine.raidsLeft() == WolverineEntity.RAIDS_PER_NIGHT, "it's a new night");

        helper.succeedWhen(() -> {
            helper.assertTrue(wolverine.buried() == 1 && wolverine.getCarried().isEmpty(), "it should bury its second piece, " + yard.doing(wolverine));
            helper.assertTrue(rack.driedCount() == 2 && wolverine.raidsLeft() == 0, "two of the four are gone, and that's all for tonight: "
                    + rack.driedCount());
            NutCaches caches = NutCaches.get(yard.level);
            int buried = 0;
            for (BlockPos pos : BlockPos.betweenClosed(yard.abs(new BlockPos(0, 0, 0)), yard.abs(new BlockPos(24, 0, 24)))) {
                if (caches.at(pos) != null) {
                    buried += caches.dig(pos.immutable()).is(SmallHunters.WOLVERINE_FOOD) ? 1 : 0;
                }
            }
            helper.assertTrue(buried == 1, "it's there for whoever digs it up");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void fedAWolverineLeavesTheRacksAloneAndDigsThingsUp(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DryingRackBlockEntity rack = rackOfJerky(yard);
        WolverineEntity wolverine = yard.put(SmallHunters.WOLVERINE, new BlockPos(15, 1, 15));
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        Player friend = yard.hand(beef);
        wolverine.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(beef.getCount() == 1 && wolverine.trusts(friend) && wolverine.fedAt() != null, "fed, it stays with whoever fed it");
        helper.assertTrue(wolverine.raidsLeft() == 0, "and leaves their racks alone");
        CompoundTag saved = new CompoundTag();
        wolverine.saveWithoutId(saved);
        WolverineEntity copy = SmallHunters.WOLVERINE.get().create(yard.level);
        helper.assertTrue(copy != null, "a wolverine can be made");
        copy.load(saved);
        helper.assertTrue(copy.trusts(friend) && wolverine.fedAt().equals(copy.fedAt()), "it doesn't forget a friend");
        wolverine.setNextFind(0L);

        helper.succeedWhen(() -> {
            helper.assertTrue(wolverine.found() >= 1, "now and then it digs something up, " + yard.doing(wolverine));
            helper.assertFalse(yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "and leaves it lying");
            helper.assertTrue(rack.driedCount() == 4, "all the jerky's still there");
            wolverine.hurt(yard.level.damageSources().playerAttack(friend), 1.0F);
            helper.assertTrue(!wolverine.trusts() && wolverine.getTarget() == friend && wolverine.isSnarling(), "but it doesn't take a blow from anybody");
            yard.clear();
        });
    }

    // ---- red pandas

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aStartledRedPandaStandsUpAndThenIsUpATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(8, 8, 7);
        RedPandaEntity panda = yard.put(SmallHunters.RED_PANDA, new BlockPos(11, 1, 11));
        Wolf wolf = yard.still(EntityType.WOLF, new BlockPos(14, 1, 14));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(panda.isStanding(), "a wolf, and it's up on its hind legs, " + yard.doing(panda)))
                .thenWaitUntil(() -> helper.assertTrue(!panda.isStanding() && panda.isClimbing() && yard.height(panda) >= RedPandaEntity.SAFE_HEIGHT - 0.2,
                        "that didn't help, so it's up the tree, " + yard.doing(panda)))
                .thenExecute(wolf::discard)
                .thenWaitUntil(() -> helper.assertTrue(panda.onGround() && yard.height(panda) < 0.6, "till the wolf's gone, " + yard.doing(panda)))
                .thenExecute(() -> {
                    helper.assertTrue(panda.getHealth() == panda.getMaxHealth(), "none the worse");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aRedPandaEatsBambooAndAShootComesUp(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos foot : new BlockPos[] {MIDDLE, MIDDLE.east(2), MIDDLE.south(2), MIDDLE.offset(2, 0, 2)}) {
            for (int up = 0; up < BambooGroves.GROWN_HEIGHT + 1; up++) {
                yard.set(foot.above(up), Blocks.BAMBOO);
            }
        }
        RedPandaEntity panda = yard.put(SmallHunters.RED_PANDA, new BlockPos(18, 1, 18));
        boolean[] ate = new boolean[1];

        helper.onEachTick(() -> ate[0] |= panda.isEating());
        helper.succeedWhen(() -> {
            helper.assertTrue(panda.meals() == 1 && ate[0], "it should sit down to a meal of bamboo, " + yard.doing(panda));
            double chance = Config.RED_PANDA_SHOOT_CHANCE.get();
            Config.RED_PANDA_SHOOT_CHANCE.set(1.0);
            try {
                int before = panda.shoots();
                for (int i = 0; i < 10 && panda.shoots() == before; i++) {
                    panda.finishMeal(yard.level, yard.abs(MIDDLE));
                }
                helper.assertTrue(panda.shoots() == before + 1, "a shoot comes up in the grove where it ate");
            } finally {
                Config.RED_PANDA_SHOOT_CHANCE.set(chance);
            }
            boolean shoot = BlockPos.betweenClosedStream(MIDDLE.offset(-4, 0, -4), MIDDLE.offset(4, 1, 4))
                    .anyMatch(pos -> helper.getBlockState(pos).is(BambooGrove.BAMBOO_SHOOT_BLOCK.get()));
            helper.assertTrue(shoot, "a real one");
            for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-4, 0, -4), MIDDLE.offset(4, 1, 4))) {
                if (helper.getBlockState(pos).is(BambooGrove.BAMBOO_SHOOT_BLOCK.get())) {
                    helper.setBlock(pos, Blocks.AIR);
                }
            }
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void aRedPandaIsWonOverWithBambooAndNapsInTheSmallHours(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        RedPandaEntity panda = yard.put(SmallHunters.RED_PANDA, MIDDLE);
        ItemStack bamboo = new ItemStack(Items.BAMBOO, 64);
        FakePlayer friend = yard.person(MIDDLE.north(), bamboo);
        for (int i = 0; i < 64 && !panda.isTame(); i++) {
            panda.mobInteract(friend, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(panda.isTame() && panda.isOwnedBy(friend) && bamboo.getCount() < 64, "with enough bamboo it's theirs");
        friend.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        RedPandaEntity cub = (RedPandaEntity) panda.getBreedOffspring(yard.level, panda);
        helper.assertTrue(cub != null && cub.isTame() && friend.getUUID().equals(cub.getOwnerUUID()), "and so are its cubs");

        helper.succeedWhen(() -> {
            helper.assertTrue(panda.isNapTime() && panda.isAsleep(), "it should nap in the small hours, " + yard.doing(panda));
            panda.hurt(yard.level.damageSources().generic(), 1.0F);
            helper.assertFalse(panda.isAsleep(), "till something wakes it");
            yard.clear();
        });
    }

    // ---- helpers

    /** A weasel that's just come into the world in the middle of the yard, not in it yet. */
    private static WeaselEntity born(JungleHunterYard yard) {
        WeaselEntity weasel = SmallHunters.WEASEL.get().create(yard.level);
        yard.helper.assertTrue(weasel != null, "a weasel can be made");
        weasel.moveTo(yard.abs(MIDDLE).getCenter());
        weasel.finalizeSpawn(yard.level, yard.level.getCurrentDifficultyAt(weasel.blockPosition()), MobSpawnType.NATURAL, null);
        return weasel;
    }

    /** A Drying Rack in the middle of the yard with four pieces of jerky on it, dry and ready to take. */
    private static DryingRackBlockEntity rackOfJerky(JungleHunterYard yard) {
        yard.set(MIDDLE, Drying.DRYING_RACK.get());
        DryingRackBlockEntity rack = yard.helper.getBlockEntity(MIDDLE);
        for (int i = 0; i < 4; i++) {
            yard.helper.assertTrue(rack.place(new ItemStack(Bison.RAW_BISON.get())), "bison goes on a rack to dry");
        }
        for (int i = 0; i < 20 && rack.driedCount() < 4; i++) {
            rack.dry(20000);
        }
        yard.helper.assertTrue(rack.driedCount() == 4 && rack.items().get(0).is(SmallHunters.WOLVERINE_FOOD), "it's dried to jerky: " + rack.items());
        return rack;
    }

    private static void fillBiome(GameTestHelper helper, Holder<Biome> biome) {
        AABB bounds = helper.getBounds();
        FillBiomeCommand.fill(helper.getLevel(), BlockPos.containing(bounds.minX, bounds.minY - 4, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.minY + 6, bounds.maxZ), biome).ifRight(error -> {
            throw new IllegalStateException("couldn't change the biome: " + error.getMessage());
        });
    }
}
