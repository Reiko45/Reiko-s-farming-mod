package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.capybara.CapybaraEntity;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigEntity;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigHutchBlock;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigHutchBlockEntity;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigs;
import io.github.reiko45.reikosfarming.guineapig.NibbleGrassGoal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Tests for guinea pigs and the Guinea Pig Hutch: moving in and staying close, bedding, manure, a dirty hutch and mucking it
 * out (by shovel and hopper), loneliness and company, wheeking together, popcorning, nibbling grass, litters, Guinea Pig Manure
 * on the garden and in a Turning Bin, and keeping it all through a save.
 *
 * <p>They run on the 25 by 25 dog yard in a batch of their own, with the hutch in the middle, so no other test's guinea pigs
 * or capybaras are near enough to count. Tests call {@link GuineaPigHutchBlockEntity#lookIn} themselves rather than wait for
 * the hutch's own timer.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GuineaPigTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "guinea_pigs";
    private static final BlockPos HUTCH = new BlockPos(12, 1, 12);

    private GuineaPigTests() {
    }

    private static GuineaPigEntity pig(GameTestHelper helper, BlockPos pos) {
        GuineaPigEntity pig = helper.spawnWithNoFreeWill(GuineaPigs.ENTITY.get(), pos);
        pig.setCoat(GuineaPigEntity.Coat.AGOUTI);
        return pig;
    }

    private static GuineaPigHutchBlockEntity hutch(GameTestHelper helper) {
        helper.setBlock(HUTCH, GuineaPigs.HUTCH.get().defaultBlockState().setValue(GuineaPigHutchBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(HUTCH);
    }

    private static boolean hasReason(Animal animal, String key) {
        return AnimalCare.reasons(animal).stream()
                .anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    // ---- living at a hutch

    @GameTest(template = YARD, batch = BATCH)
    public static void guineaPigsNearAHutchMoveInAndAreHousedOnceItsBedded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GuineaPigHutchBlockEntity hutch = hutch(helper);
        GuineaPigEntity near = pig(helper, HUTCH.east(2));
        GuineaPigEntity far = pig(helper, HUTCH.west(GuineaPigs.hutchRadius() + 3));
        List<GuineaPigEntity> living = hutch.lookIn(level, 0);
        BlockPos at = helper.absolutePos(HUTCH);

        helper.assertTrue(living.contains(near) && !living.contains(far), "only guinea pigs within reach move in");
        helper.assertTrue(at.equals(near.getHutch()) && far.getHutch() == null, "the near one lives at the hutch, the far one stays wild");
        helper.assertTrue(near.hasRestriction() && near.getRestrictCenter().equals(at) && near.getRestrictRadius() == GuineaPigs.hutchRadius(),
                "it stays within reach of the hutch");
        helper.assertTrue(hutch.residents() == 1 && hutch.grownResidents() == 1, "the hutch counts it");
        helper.assertFalse(near.isHoused() || hutch.isHousing(), "a hutch with no bedding doesn't house it yet");
        helper.assertTrue(helper.getBlockState(HUTCH).getValue(GuineaPigHutchBlock.LITTER) == 0, "the hutch shows bare boards");

        // Bedded with a hay bale (nine straw) and two wheat, it houses them, and they're happier for it.
        float bare = AnimalCare.moodTarget(level, near);
        helper.assertTrue(hutch.insertBedding(new ItemStack(Items.HAY_BLOCK, 3), false) == 2, "two bales fit, the third doesn't");
        helper.assertTrue(hutch.bedding() == GuineaPigHutchBlockEntity.BEDDING_CAPACITY, "two bales fill it");
        helper.assertTrue(hutch.insertBedding(new ItemStack(Items.WHEAT), false) == 0, "and nothing more fits");
        helper.assertTrue(helper.getBlockState(HUTCH).getValue(GuineaPigHutchBlock.LITTER) == 1, "the hutch shows clean straw");
        hutch.lookIn(level, 0);
        helper.assertTrue(near.isHoused() && hasReason(near, "care.reikosfarming.reason.guinea_pig_hutch"), "now it's housed");
        helper.assertTrue(AnimalCare.moodTarget(level, near) > bare, "and happier for it");

        // Carried off too far, it goes wild again.
        near.teleportTo(at.getX() + GuineaPigs.hutchRadius() + GuineaPigHutchBlockEntity.STRAY_SLACK + 2.5, at.getY(), at.getZ() + 0.5);
        helper.assertTrue(near.getHutch() == null && !near.hasRestriction(), "a guinea pig carried off from its hutch is wild again");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aBeddedHutchFillsWithManureAndIsMuckedOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GuineaPigHutchBlockEntity hutch = hutch(helper);
        hutch.setBedding(10);
        GuineaPigEntity one = pig(helper, HUTCH.east(2));
        GuineaPigEntity two = pig(helper, HUTCH.south(2));
        GuineaPigEntity pup = pig(helper, HUTCH.north(2));
        pup.setBaby(true);

        // Every guineaPigHutchTime the grown ones that live there leave manure in the straw, using up a straw.
        List<GuineaPigEntity> living = hutch.lookIn(level, GuineaPigs.hutchTime());
        helper.assertTrue(living.size() == 3 && hutch.grownResidents() == 2, "three live here, two grown");
        helper.assertTrue(hutch.manure() == 2 && hutch.bedding() == 9, "the two grown ones each leave a manure, the pup none, using a "
                + "straw; manure " + hutch.manure() + ", bedding " + hutch.bedding());
        helper.assertTrue(GuineaPigs.manureFrom(pup, level.getRandom()) == 0, "a pup leaves none");
        helper.assertTrue(hutch.lookIn(level, GuineaPigs.hutchTime() / 2) != null && hutch.manure() == 2, "not again before it's time");

        // Very happy ones leave two each.
        for (GuineaPigEntity pig : List.of(one, two)) {
            AnimalCare.setFullness(pig, 100.0F);
            AnimalCare.setMood(pig, 100.0F);
        }
        helper.assertTrue(hasReason(one, "care.reikosfarming.reason.guinea_pig_manure.best"), "a very happy one says so");
        hutch.soil(level, hutch.livingHere(level));
        helper.assertTrue(hutch.manure() == 6, "very happy, they leave two each, has " + hutch.manure());
        helper.assertTrue(helper.getBlockState(HUTCH).getValue(GuineaPigHutchBlock.LITTER) == 1, "a little manure still looks clean");

        // Full of manure it's dirty: it shows soiled straw, houses nobody, and puts them out.
        hutch.setManure(GuineaPigHutchBlockEntity.MANURE_CAPACITY - 1);
        hutch.soil(level, living);
        helper.assertTrue(hutch.manure() == GuineaPigHutchBlockEntity.MANURE_CAPACITY && hutch.isDirty() && !hutch.isHousing(),
                "what doesn't fit is lost, and it's dirty");
        helper.assertTrue(helper.getBlockState(HUTCH).getValue(GuineaPigHutchBlock.LITTER) == 2, "the hutch shows soiled straw");
        helper.assertTrue(one.hasDirtyHutch() && hasReason(one, "care.reikosfarming.reason.guinea_pig_dirty_hutch"),
                "its guinea pigs mind the mess");
        helper.assertTrue(hutch.soil(level, living) == 0, "a dirty hutch gets no more");
        int signal = helper.getBlockState(HUTCH).getAnalogOutputSignal(level, helper.absolutePos(HUTCH));
        helper.assertTrue(signal == 15, "a comparator reads a full hutch, read " + signal);

        // A shovel mucks it out.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        helper.useBlock(HUTCH, player);
        helper.assertTrue(player.getInventory().countItem(GuineaPigs.MANURE.get()) == GuineaPigHutchBlockEntity.MANURE_CAPACITY
                && hutch.manure() == 0 && hutch.isHousing(), "a shovel mucks it all out");

        // A hopper takes manure out and puts bedding in, and nothing else.
        hutch.setManure(5);
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HUTCH), Direction.DOWN);
        helper.assertTrue(handler != null, "a hopper can reach into it");
        ItemStack out = handler.extractItem(0, 64, false);
        helper.assertTrue(out.is(GuineaPigs.MANURE.get()) && out.getCount() == 5 && hutch.manure() == 0, "a hopper takes the manure, took " + out);
        int before = hutch.bedding();
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT, 3), false).isEmpty() && hutch.bedding() == before + 3,
                "and puts wheat in as bedding");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.CARROT), false).getCount() == 1, "but not carrots");
        cleanUp(helper);
    }

    // ---- company

    @GameTest(template = YARD, batch = BATCH)
    public static void aGuineaPigOnItsOwnIsLonelyUnlessItHasCompany(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GuineaPigEntity alone = pig(helper, HUTCH);
        helper.assertTrue(GuineaPigs.isLonely(alone) && hasReason(alone, "care.reikosfarming.reason.guinea_pig_alone"),
                "a guinea pig on its own is lonely");
        float lonely = AnimalCare.moodTarget(level, alone);

        GuineaPigEntity friend = pig(helper, HUTCH.east(3));
        helper.assertFalse(GuineaPigs.isLonely(alone), "with another guinea pig about it isn't");
        helper.assertTrue(AnimalCare.moodTarget(level, alone) > lonely, "and it's happier");
        friend.discard();

        CapybaraEntity capybara = helper.spawnWithNoFreeWill(Capybaras.ENTITY.get(), HUTCH.west(4));
        helper.assertTrue(!GuineaPigs.isLonely(alone) && AnimalCare.moodTarget(level, alone) > lonely,
                "a capybara keeps it company too");
        capybara.discard();

        // Petting cheers it up for the day.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.interactOn(alone, InteractionHand.MAIN_HAND);
        helper.assertTrue(alone.pettedToday() && hasReason(alone, "care.reikosfarming.reason.petted"), "an empty hand pets it");
        helper.assertTrue(AnimalCare.moodTarget(level, alone) > lonely, "and it's happier for it");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void foodNearbyMakesThemWheekTogether(GameTestHelper helper) {
        GuineaPigEntity first = pig(helper, HUTCH);
        GuineaPigEntity second = pig(helper, HUTCH.east(2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(HUTCH.south(3))));
        helper.assertFalse(first.wheekAt(player), "an empty-handed player gets no wheek");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(first.wantsFoodFrom(player), "nor one with a stick");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT));
        helper.assertTrue(first.wheekAt(player) && first.wheeks() == 1, "a carrot in hand: it wheeks");
        helper.assertTrue(second.chorusIn() > 0, "and the other is about to join in");
        helper.assertFalse(first.wheekAt(player), "it won't wheek again straight away");
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(HUTCH.north((int) GuineaPigEntity.WHEEK_RANGE + 3))));
        helper.assertFalse(second.wantsFoodFrom(player), "a player too far off gets no wheek");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(second.wheeks() == 1 && second.chorusIn() == 0, "the other wheeked along, " + second.wheeks());
            helper.assertTrue(first.wheeks() == 1, "and the first didn't wheek twice");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void pupsAndHappyGuineaPigsPopcorn(GameTestHelper helper) {
        GuineaPigEntity pup = pig(helper, HUTCH);
        pup.setBaby(true);
        GuineaPigEntity grown = pig(helper, HUTCH.east(2));
        helper.assertTrue(pup.getAge() == GuineaPigEntity.PUP_AGE, "a pup is born half as young as other babies, is " + pup.getAge());
        helper.assertTrue(pup.feelsLikePopcorning(), "a pup always feels like popcorning");
        helper.assertFalse(grown.feelsLikePopcorning(), "a grown one only when it's happy");
        AnimalCare.setFullness(grown, 100.0F);
        AnimalCare.setMood(grown, 100.0F);
        helper.assertTrue(grown.feelsLikePopcorning(), "and this one is");
        grown.popcorn();
        helper.assertTrue(grown.popcorns() == 1 && grown.getDeltaMovement().y > 0.25, "a popcorn is a leap straight up");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void guineaPigsNibbleGrassDown(GameTestHelper helper) {
        BlockPos at = HUTCH.east(3);
        helper.setBlock(at.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(at, Blocks.SHORT_GRASS);
        GuineaPigEntity pig = pig(helper, at);
        AnimalCare.setFullness(pig, 20.0F);
        float before = AnimalCare.state(pig).fullness();
        BlockPos plant = NibbleGrassGoal.plantToNibble(pig);
        helper.assertTrue(helper.absolutePos(at).equals(plant), "it finds the grass it stands in, found " + plant);
        helper.assertTrue(NibbleGrassGoal.nibble(pig, plant), "and nibbles it");
        helper.assertBlockPresent(Blocks.AIR, at);
        helper.assertBlockPresent(Blocks.GRASS_BLOCK, at.below());
        helper.assertTrue(AnimalCare.state(pig).fullness() > before, "which fills it up a little");
        helper.assertTrue(NibbleGrassGoal.plantToNibble(pig) == null, "and then there's nothing left to nibble");
        helper.setBlock(at.below(), Blocks.DIRT);
        cleanUp(helper);
    }

    // ---- litters

    @GameTest(template = YARD, batch = BATCH)
    public static void guineaPigsHaveBiggerLittersAtABeddedHutch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GuineaPigEntity mother = pig(helper, HUTCH.east(2));
        GuineaPigEntity father = pig(helper, HUTCH.east(3));
        father.setCoat(GuineaPigEntity.Coat.DUTCH);
        for (int i = 0; i < 20; i++) {
            int extra = GuineaPigs.extraPups(mother, father, level.getRandom());
            helper.assertTrue(extra >= 0 && extra <= 1, "wild ones have one or two pups, extra " + extra);
        }
        mother.spawnChildFromBreeding(level, father);
        List<GuineaPigEntity> wild = pups(helper);
        helper.assertTrue(wild.size() >= 1 && wild.size() <= 2, "a wild litter is one or two, was " + wild.size());
        helper.assertTrue(wild.stream().allMatch(pup -> pup.getAge() == GuineaPigEntity.PUP_AGE), "all born as pups");
        wild.forEach(GuineaPigEntity::discard);

        GuineaPigHutchBlockEntity hutch = hutch(helper);
        hutch.setBedding(GuineaPigHutchBlockEntity.BEDDING_CAPACITY);
        hutch.lookIn(level, 0);
        helper.assertTrue(mother.isHoused() && father.isHoused(), "both live at the bedded hutch");
        for (int i = 0; i < 20; i++) {
            int extra = GuineaPigs.extraPups(mother, father, level.getRandom());
            helper.assertTrue(extra >= 1 && extra <= 2, "at a bedded hutch, two or three pups, extra " + extra);
        }
        mother.resetLove();
        mother.setAge(0);
        father.setAge(0);
        mother.spawnChildFromBreeding(level, father);
        List<GuineaPigEntity> housed = pups(helper);
        helper.assertTrue(housed.size() >= 2 && housed.size() <= 3, "a hutch litter is two or three, was " + housed.size());
        BlockPos at = helper.absolutePos(HUTCH);
        helper.assertTrue(housed.stream().allMatch(pup -> at.equals(pup.getHutch())), "and the pups live at their parents' hutch");
        cleanUp(helper);
    }

    private static List<GuineaPigEntity> pups(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(GuineaPigEntity.class, helper.getBounds().inflate(0, 4, 0), GuineaPigEntity::isBaby);
    }

    // ---- the manure

    @GameTest(template = YARD, batch = BATCH)
    public static void guineaPigManureGoesOnTheGardenAndCompostsLikeManure(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GuineaPigs.MANURE.get(), 2));
        helper.useBlock(new BlockPos(2, 0, 2), player);
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.assertBlockState(new BlockPos(x, 0, z), state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                                && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.GROWTH,
                        () -> "guinea pig manure works Growth fertilizer into the 3x3 round it");
            }
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "using one");
        helper.assertTrue(GuineaPigs.MANURE.get() instanceof SoilFertilizerItem, "the Rotary Tiller takes it like fertilizer");
        helper.assertTrue(GuineaPigs.MANURE.get().builtInRegistryHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null,
                "it composts");

        // In a Turning Bin it counts as manure, like barn Manure: worth a whole item and heating the batch.
        ItemStack manure = new ItemStack(GuineaPigs.MANURE.get(), 3);
        helper.assertTrue(manure.is(Composting.MANURES) && new ItemStack(Composting.MANURE.get()).is(Composting.MANURES),
                "both manures are manure to the Turning Bin");
        BlockPos binPos = new BlockPos(6, 1, 6);
        helper.setBlock(binPos, Composting.TURNING_BIN.get());
        TurningBinBlockEntity bin = helper.getBlockEntity(binPos);
        helper.assertTrue(bin.add(manure, false) == 3 && bin.getManure() == 3, "the bin takes it as manure, has " + bin.getManure());
        helper.assertTrue(TurningBinBlockEntity.pointsFor(manure) == TurningBinBlockEntity.POINTS_PER_ITEM, "worth a whole item each");
        cleanUp(helper);
    }

    // ---- saving

    @GameTest(template = YARD, batch = BATCH)
    public static void guineaPigsAndTheirHutchKeepThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GuineaPigHutchBlockEntity hutch = hutch(helper);
        hutch.setBedding(7);
        hutch.setManure(3);
        GuineaPigEntity pig = pig(helper, HUTCH.east(2));
        pig.setCoat(GuineaPigEntity.Coat.HIMALAYAN);
        hutch.lookIn(level, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.interactOn(pig, InteractionHand.MAIN_HAND);

        CompoundTag saved = pig.saveWithoutId(new CompoundTag());
        GuineaPigEntity copy = GuineaPigs.ENTITY.get().create(level);
        helper.assertTrue(copy != null, "a guinea pig can be made");
        copy.load(saved);
        copy.setPos(pig.position());
        helper.assertTrue(copy.getCoat() == GuineaPigEntity.Coat.HIMALAYAN, "it keeps its coat");
        helper.assertTrue(helper.absolutePos(HUTCH).equals(copy.getHutch()), "and its hutch");
        helper.assertTrue(copy.pettedToday(), "and remembers being petted");

        CompoundTag hutchTag = hutch.saveWithoutMetadata(level.registryAccess());
        GuineaPigHutchBlockEntity loaded = new GuineaPigHutchBlockEntity(helper.absolutePos(HUTCH), helper.getBlockState(HUTCH));
        loaded.loadWithComponents(hutchTag, level.registryAccess());
        helper.assertTrue(loaded.bedding() == 7 && loaded.manure() == 3, "the hutch keeps its bedding and manure");
        cleanUp(helper);
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(0, 4, 0);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
