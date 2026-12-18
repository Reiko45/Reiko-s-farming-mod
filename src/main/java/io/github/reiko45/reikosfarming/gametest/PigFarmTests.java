package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.pigfarm.PigFarming;
import io.github.reiko45.reikosfarming.pigfarm.PigWallowGoal;
import io.github.reiko45.reikosfarming.pigfarm.PigstyBlock;
import io.github.reiko45.reikosfarming.pigfarm.PigstyBlockEntity;
import io.github.reiko45.reikosfarming.pigfarm.SwillTroughBlock;
import io.github.reiko45.reikosfarming.pigfarm.SwillTroughBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for pig farming: litters of piglets (and twin kids), the Swill Trough, the Pigsty and pigs wallowing in mud. Every
 * test removes its animals and drops before it ends, so neighbours aren't crowded.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PigFarmTests {
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);
    private static final BlockPos PEN = new BlockPos(1, 1, 1);
    private static final int TRIES = 40;

    private PigFarmTests() {
    }

    // --- Litters

    @GameTest(template = "empty")
    public static void pigsHaveLittersThatTakeAfterThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Pig mother = pig(helper, AnimalBreed.BERKSHIRE, PEN);
        Pig father = pig(helper, AnimalBreed.BERKSHIRE, PEN.east());
        mother.spawnChildFromBreeding(level, father);
        List<Pig> piglets = level.getEntitiesOfClass(Pig.class, helper.getBounds(), Pig::isBaby);
        int min = Config.PIG_LITTER_MIN.get();
        int max = Math.max(min, Config.PIG_LITTER_MAX.get());
        helper.assertTrue(piglets.size() >= min && piglets.size() <= max,
                "two pigs should have " + min + " to " + max + " piglets, had " + piglets.size());
        helper.assertTrue(piglets.stream().allMatch(piglet -> Breeds.breed(piglet) == AnimalBreed.BERKSHIRE),
                "every piglet of two Berkshires should be a Berkshire");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void largeWhitesAndStyPigsHaveBiggerLitters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int min = Config.PIG_LITTER_MIN.get();
        int max = Math.max(min, Config.PIG_LITTER_MAX.get());
        Pig plain = pig(helper, AnimalBreed.COMMON, PEN);
        Pig boar = pig(helper, AnimalBreed.COMMON, PEN.east());
        Pig largeWhite = pig(helper, AnimalBreed.LARGE_WHITE, PEN.south());
        for (int i = 0; i < TRIES; i++) {
            int common = Litters.litterSize(plain, boar, level.getRandom());
            helper.assertTrue(common >= min && common <= max, "a plain litter should be " + min + " to " + max + ", was " + common);
            int bigger = Litters.litterSize(largeWhite, boar, level.getRandom());
            helper.assertTrue(bigger >= min + 1 && bigger <= max + 1, "a Large White's litter should be a piglet bigger, was " + bigger);
        }
        // A sow living at a bedded Pigsty farrows a piglet more too.
        PigstyBlockEntity sty = placeSty(helper, 10);
        sty.lookRound(level, PigstyBlockEntity.HOUSE_INTERVAL);
        helper.assertTrue(PigFarming.isHoused(plain), "the sow should live at the sty");
        for (int i = 0; i < TRIES; i++) {
            int housed = Litters.litterSize(plain, boar, level.getRandom());
            helper.assertTrue(housed >= min + 1 && housed <= max + 1, "a sty sow's litter should be a piglet bigger, was " + housed);
        }
        // Cows don't have litters.
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));
        helper.assertValueEqual(Litters.litterSize(cow, cow, level.getRandom()), 1, "a cow has one calf");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void boerGoatsOftenHaveTwins(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Goat boer = helper.spawn(EntityType.GOAT, PEN);
        Breeds.setBreed(boer, AnimalBreed.BOER);
        Goat billy = helper.spawn(EntityType.GOAT, PEN.east());
        boolean twins = false;
        boolean single = false;
        for (int i = 0; i < TRIES; i++) {
            int kids = Litters.litterSize(boer, billy, level.getRandom());
            helper.assertTrue(kids == 1 || kids == 2, "a Boer has one kid or twins, not " + kids);
            twins |= kids == 2;
            single |= kids == 1;
            helper.assertValueEqual(Litters.litterSize(billy, billy, level.getRandom()), 1, "a goat of no breed has one kid");
        }
        helper.assertTrue(twins && single, "a Boer should have twins about half the time");
        cleanUp(helper);
    }

    // --- The Swill Trough

    @GameTest(template = "empty")
    public static void swillTroughTakesScrapsAndFattensPigs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BLOCK, PigFarming.SWILL_TROUGH.get());
        SwillTroughBlockEntity trough = helper.getBlockEntity(BLOCK);
        IItemHandler handler = trough.getItemHandler();
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.STONE, 4), false).getCount() == 4, "stone isn't swill");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.CARROT, 3), false).isEmpty(), "carrots are swill");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.BREAD), false).isEmpty(), "bread is swill");
        helper.assertValueEqual(trough.swill(), 4, "four servings should be in the trough");
        helper.assertTrue(helper.getBlockState(BLOCK).getValue(SwillTroughBlock.FILL) == 1, "the trough should look a quarter full");

        Pig first = pig(helper, AnimalBreed.COMMON, PEN);
        Pig second = pig(helper, AnimalBreed.COMMON, PEN.east());
        Animal fed = trough.feedOne(level, helper.getBounds());
        helper.assertTrue(fed != null && fed.isInLove(), "a pig with a partner should be fed to breed");
        helper.assertTrue(PigFarming.isSwillFed(fed), "a pig that ate from the trough is swill-fed");
        helper.assertValueEqual(trough.swill(), 3, "one serving should be eaten");
        Animal other = fed == first ? second : first;
        helper.assertFalse(PigFarming.isSwillFed(other), "the other pig hasn't eaten yet");
        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(hasReason(fed, "care.reikosfarming.reason.swill"), "a swill-fed pig's status should say so");
        }

        // A swill-fed pig gives more pork; one that wasn't, the usual.
        int pork = Config.SWILL_FED_PORK.get();
        helper.assertValueEqual(porkchops(helper, fed), pork, "a swill-fed pig should give " + pork + " more pork");
        helper.assertValueEqual(porkchops(helper, other), 0, "a pig fed otherwise gives the usual pork");
        cleanUp(helper);
    }

    // --- The Pigsty

    @GameTest(template = "empty")
    public static void pigstyHousesPigsAndNeedsMuckingOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BLOCK, PigFarming.PIGSTY.get());
        PigstyBlockEntity sty = helper.getBlockEntity(BLOCK);
        Pig sow = pig(helper, AnimalBreed.COMMON, PEN);
        Pig piglet = pig(helper, AnimalBreed.COMMON, PEN.east());
        piglet.setAge(AgeableMob.BABY_START_AGE);
        Cow cow = helper.spawn(EntityType.COW, PEN.south());

        // Unbedded, nobody lives there.
        helper.assertValueEqual(sty.lookRound(level, PigstyBlockEntity.HOUSE_INTERVAL), 0, "an unbedded sty houses no pigs");
        helper.assertFalse(PigFarming.isHoused(sow), "the sow shouldn't live at an unbedded sty");

        // Wheat is one straw, a hay bale nine; stone isn't bedding.
        IItemHandler handler = sty.getItemHandler();
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.STONE), false).getCount() == 1, "stone isn't bedding");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT), false).isEmpty(), "wheat is bedding");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.HAY_BLOCK), false).isEmpty(), "a hay bale is bedding");
        helper.assertValueEqual(sty.bedding(), 1 + PigstyBlockEntity.STRAW_PER_BALE, "wheat and a hay bale should be ten straw");
        helper.assertTrue(helper.getBlockState(BLOCK).getValue(PigstyBlock.BEDDED), "the sty should show its straw");

        helper.assertTrue(sty.lookRound(level, PigstyBlockEntity.HOUSE_INTERVAL) >= 1, "the sow should live at the bedded sty");
        helper.assertTrue(PigFarming.isHoused(sow) && PigFarming.isHoused(piglet), "the sow and her piglet should live there");
        helper.assertFalse(PigFarming.isHoused(cow), "a cow doesn't live in a pigsty");
        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(hasReason(sow, "care.reikosfarming.reason.sty"), "the sow's status should say she lives in a sty");
        }

        // Pigs foul a straw into Manure every pigstyBeddingTime.
        sty.lookRound(level, Config.PIGSTY_BEDDING_TIME.get());
        helper.assertValueEqual(sty.bedding(), PigstyBlockEntity.STRAW_PER_BALE, "a straw should be fouled");
        helper.assertValueEqual(sty.manure(), 1, "into a Manure");
        ItemStack mucked = handler.extractItem(0, 64, false);
        helper.assertTrue(mucked.is(Composting.MANURE.get()) && mucked.getCount() == 1, "a hopper should take the Manure out, got " + mucked);

        // Too much Manure and it's too filthy to live in, until it's mucked out with a shovel.
        sty.setManure(PigstyBlockEntity.MANURE_CAPACITY);
        helper.assertFalse(sty.isLivable(), "a sty full of Manure is too filthy to live in");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        helper.useBlock(BLOCK, player);
        helper.assertValueEqual(sty.manure(), 0, "the shovel should muck the sty out");
        helper.assertTrue(sty.isLivable(), "a mucked-out, bedded sty is livable again");
        helper.assertTrue(player.getMainHandItem().getDamageValue() > 0, "mucking out wears the shovel");
        cleanUp(helper);
    }

    // --- Wallowing

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pigsRollInMudAndAreHappierForIt(GameTestHelper helper) {
        helper.setBlock(PEN.below(), Blocks.MUD);
        helper.setBlock(BLOCK.below(), Blocks.MUD);
        BlockPos mud = PigWallowGoal.findMud(helper.getLevel(), helper.absolutePos(BLOCK.east()));
        helper.assertTrue(mud != null, "a pig should find the mud close by");
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, PEN);
        Breeds.setBreed(pig, AnimalBreed.COMMON);
        helper.assertFalse(PigFarming.hadAWallowToday(pig), "a new pig hasn't wallowed yet");
        helper.succeedWhen(() -> {
            helper.assertTrue(PigFarming.hadAWallowToday(pig), "a pig standing in mud should roll in it");
            helper.assertTrue(PigFarming.isMuddy(pig), "and come out muddy");
            if (Config.ANIMAL_CARE.get()) {
                helper.assertTrue(hasReason(pig, "care.reikosfarming.reason.wallowed"), "its status should say it had a wallow");
            }
            discardAll(helper);
        });
    }

    // --- Helpers

    private static Pig pig(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, pos);
        Breeds.setBreed(pig, breed);
        return pig;
    }

    /** A bedded Pigsty with {@code straw} bedding in the middle of the test. */
    private static PigstyBlockEntity placeSty(GameTestHelper helper, int straw) {
        helper.setBlock(BLOCK, PigFarming.PIGSTY.get());
        PigstyBlockEntity sty = helper.getBlockEntity(BLOCK);
        sty.setBedding(straw);
        return sty;
    }

    private static boolean hasReason(Animal animal, String key) {
        return AnimalCare.reasons(animal).stream()
                .anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    /** How many porkchops the mod adds to what {@code pig} drops when it dies (beyond its loot table's). */
    private static int porkchops(GameTestHelper helper, Animal pig) {
        List<ItemEntity> drops = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(pig, helper.getLevel().damageSources().generic(), drops, false));
        return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.PORKCHOP)).mapToInt(ItemStack::getCount).sum();
    }

    private static void discardAll(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        discardAll(helper);
        helper.succeed();
    }
}
