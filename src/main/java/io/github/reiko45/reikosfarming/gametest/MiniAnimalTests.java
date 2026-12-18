package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mini.MiniCowEntity;
import io.github.reiko45.reikosfarming.mini.MiniGoatEntity;
import io.github.reiko45.reikosfarming.mini.MiniKind;
import io.github.reiko45.reikosfarming.mini.MiniPigEntity;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for mini cows, goats and pigs: their size and their breeding true, petting and following, the mini goat's good manners,
 * the Wicker Carrier, eating and crowding less, the mini pig's rooting, mini babies from full-size parents, bottle milking,
 * and keeping their coat and friendship through a save.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiniAnimalTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);

    private MiniAnimalTests() {
    }

    @GameTest(template = "empty")
    public static void minisAreSmallAndOnlyBreedMinisInTheirParentsCoats(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MiniCowEntity mother = helper.spawnWithNoFreeWill(MiniAnimals.MINI_COW.get(), ANIMAL);
        MiniCowEntity father = helper.spawnWithNoFreeWill(MiniAnimals.MINI_COW.get(), new BlockPos(0, 1, 0));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4));
        helper.assertTrue(Math.abs(mother.getScale() - MiniAnimals.SCALE) < 0.01 && mother.getBbHeight() < cow.getBbHeight() * 0.7F,
                "a mini cow is about six tenths the size of a cow, got scale " + mother.getScale());
        helper.assertTrue(mother.getAttributeValue(Attributes.MAX_HEALTH) < cow.getAttributeValue(Attributes.MAX_HEALTH),
                "and has less health");

        // A mini only mates with a mini of its own kind.
        mother.setInLove(null);
        father.setInLove(null);
        cow.setInLove(null);
        helper.assertTrue(mother.canMate(father) && !mother.canMate(cow), "a mini cow mates with a mini cow, not a full-size one");

        int belted = MiniKind.COW.coatId("belted");
        mother.setCoat(belted);
        father.setCoat(belted);
        int same = 0;
        for (int i = 0; i < 24; i++) {
            MiniCowEntity calf = mother.getBreedOffspring(level, father);
            helper.assertTrue(calf != null, "two minis have a mini calf");
            same += calf.getCoat() == belted ? 1 : 0;
        }
        helper.assertTrue(same >= 14, "calves of two belted minis are mostly belted, got " + same + " of 24");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void pettingAMiniCheersItUpAndItFollowsYouAbout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MiniGoatEntity goat = helper.spawnWithNoFreeWill(MiniAnimals.MINI_GOAT.get(), ANIMAL);
        AnimalCare.setFullness(goat, 100.0F);
        float before = AnimalCare.moodTarget(level, goat);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Sneaking with an empty hand looks the animal over, as for any farm animal; it isn't petting.
        player.setShiftKeyDown(true);
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertFalse(MiniAnimals.pettedToday(goat), "a sneaking look isn't a pet");
        player.setShiftKeyDown(false);
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(MiniAnimals.pettedToday(goat), "an empty hand pets it");
        helper.assertTrue(AnimalCare.moodTarget(level, goat) > before,
                "a mini petted today is happier, from " + before + " to " + AnimalCare.moodTarget(level, goat));
        helper.assertTrue(player.getUUID().equals(goat.friendship().friend)
                        && goat.friendship().followUntil == level.getGameTime() + MiniAnimals.FOLLOW_TIME,
                "it'll follow its friend about for a minute");
        // A full-size cow's empty-hand click isn't petting.
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 0));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertFalse(MiniAnimals.pettedToday(cow), "only minis are petted");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void miniGoatsNeverRamOrScream(GameTestHelper helper) {
        MiniGoatEntity goat = helper.spawn(MiniAnimals.MINI_GOAT.get(), ANIMAL);
        goat.setScreamingGoat(true);
        helper.assertFalse(goat.isScreamingGoat(), "a mini goat never screams");
        helper.assertTrue(goat.getAttributeValue(Attributes.ATTACK_DAMAGE) == 0.0, "and does no harm");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(goat.getBrain().getMemory(MemoryModuleType.RAM_COOLDOWN_TICKS).orElse(0) > 0,
                    "its ram is always cooling down, so it never rams");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aWickerCarrierPicksUpAMiniAndLetsItOutAsItWas(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MiniPigEntity piglet = helper.spawnWithNoFreeWill(MiniAnimals.MINI_PIG.get(), ANIMAL);
        piglet.setCoat(MiniKind.PIG.coatId("spotted"));
        piglet.setAge(AgeableMob.BABY_START_AGE);
        piglet.setCustomName(Component.literal("Truffle"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MiniAnimals.WICKER_CARRIER.get()));
        player.interactOn(piglet, InteractionHand.MAIN_HAND);
        ItemStack carrier = player.getMainHandItem();
        helper.assertTrue(piglet.isRemoved() && WickerCarrierItem.isFull(carrier)
                        && WickerCarrierItem.carriedType(carrier) == MiniAnimals.MINI_PIG.get() && WickerCarrierItem.carriesBaby(carrier),
                "the carrier takes the piglet in");

        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 0));
        helper.assertFalse(WickerCarrierItem.canCarry(cow), "a full-size cow is too big to carry");

        Entity out = WickerCarrierItem.release(level, carrier, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))), 0.0F, player);
        helper.assertTrue(out instanceof MiniPigEntity pig && pig.getCoat() == MiniKind.PIG.coatId("spotted") && pig.isBaby()
                        && pig.hasCustomName() && "Truffle".equals(pig.getCustomName().getString()),
                "it comes out the same spotted piglet, name and all, got " + out);
        helper.assertFalse(WickerCarrierItem.isFull(carrier), "and the carrier is empty again");

        // A carrier from the wandering trader holds a new mini of its kind.
        ItemStack bought = WickerCarrierItem.holding(MiniAnimals.MINI_COW.get());
        Entity fresh = WickerCarrierItem.release(level, bought, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 4))), 0.0F, null);
        helper.assertTrue(fresh instanceof MiniCowEntity && !((MiniCowEntity) fresh).isBaby(), "a trader's carrier lets out a grown mini");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void minisEatHalfAsMuchAndTakeHalfTheRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MiniCowEntity mini = helper.spawnWithNoFreeWill(MiniAnimals.MINI_COW.get(), ANIMAL);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 0));
        AnimalCare.setFullness(mini, 80.0F);
        AnimalCare.setFullness(cow, 80.0F);
        AnimalCare.checkOn(level, mini);
        AnimalCare.checkOn(level, cow);
        float miniAte = 80.0F - AnimalCare.state(mini).fullness();
        float cowAte = 80.0F - AnimalCare.state(cow).fullness();
        helper.assertTrue(cowAte > 0.0F && Math.abs(miniAte - cowAte * MiniAnimals.HUNGER_RATE) < 0.001F,
                "a mini gets hungry half as fast: " + miniAte + " against " + cowAte);

        // As many minis as the crowd limit round a cow are only half a crowd; as many cows are a whole one.
        BlockPos middle = new BlockPos(4, 1, 4);
        Cow penned = helper.spawnWithNoFreeWill(EntityType.COW, middle);
        int limit = Config.ANIMAL_CROWD_LIMIT.get();
        for (int i = 0; i < limit; i++) {
            helper.spawnWithNoFreeWill(MiniAnimals.MINI_PIG.get(), middle);
        }
        helper.assertFalse(AnimalCare.isCrowded(level, penned), "minis take half the room");
        for (int i = 0; i < limit; i++) {
            helper.spawnWithNoFreeWill(EntityType.COW, middle);
        }
        helper.assertTrue(AnimalCare.isCrowded(level, penned), "full-size cows crowd it");
        // And a mini in the crush never minds.
        MiniPigEntity squashed = helper.spawnWithNoFreeWill(MiniAnimals.MINI_PIG.get(), middle);
        AnimalCare.setFullness(squashed, 100.0F);
        float crowded = AnimalCare.moodTarget(level, squashed);
        helper.assertTrue(AnimalCare.isCrowded(level, squashed), "the mini is in a crowd");
        squashed.teleportTo(helper.absolutePos(new BlockPos(0, 1, 4)).getX() + 0.5, squashed.getY(),
                helper.absolutePos(new BlockPos(0, 1, 4)).getZ() + 0.5);
        helper.assertTrue(!AnimalCare.isCrowded(level, squashed) && AnimalCare.moodTarget(level, squashed) == crowded,
                "but it's no unhappier for it");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void miniPigsRootUpGrassAndNowAndThenDigSomethingUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = new BlockPos(2, 0, 2);
        helper.setBlock(ground, Blocks.GRASS_BLOCK);
        MiniPigEntity pig = helper.spawnWithNoFreeWill(MiniAnimals.MINI_PIG.get(), ANIMAL);
        pig.setOnGround(true);
        helper.assertTrue(pig.root(level), "a mini pig roots in grass");
        helper.assertBlockPresent(Blocks.DIRT, ground);
        helper.assertFalse(pig.root(level), "but not in the bare dirt it leaves");

        Set<net.minecraft.world.item.Item> finds = Set.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.POTATO, Items.CARROT,
                Items.BROWN_MUSHROOM, Items.FLINT, Items.BONE, Items.GOLD_NUGGET);
        for (int i = 0; i < 8; i++) {
            List<ItemStack> dug = pig.dig(level);
            helper.assertTrue(!dug.isEmpty() && dug.stream().allMatch(stack -> finds.contains(stack.getItem())),
                    "it digs up seeds, roots, a mushroom, flint, a bone or a nugget, got " + dug);
        }
        helper.setBlock(ground, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void twoCowsSometimesHaveAMiniCalf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow mother = helper.spawnWithNoFreeWill(EntityType.COW, ANIMAL);
        Cow father = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 0));
        Breeds.setBreed(mother, AnimalBreed.COMMON);
        Breeds.setBreed(father, AnimalBreed.COMMON);
        double chance = Config.MINI_BABY_CHANCE.get();
        try {
            Config.MINI_BABY_CHANCE.set(1.0);
            mother.setInLove(null);
            father.setInLove(null);
            mother.spawnChildFromBreeding(level, father);
            List<MiniCowEntity> calves = level.getEntitiesOfClass(MiniCowEntity.class, helper.getBounds());
            helper.assertTrue(calves.size() == 1 && calves.get(0).isBaby(), "with the chance at 1, two cows have a mini calf");
            helper.assertTrue(Genetics.lineage(calves.get(0)).parentA().equals(Optional.of(mother.getUUID())),
                    "the mini calf, not the calf it took the place of, is the one entered as the cows' young");
            // A breed's young always take after it: two Jerseys never have a mini.
            Cow jersey = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
            Cow bull = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 2));
            Breeds.setBreed(jersey, AnimalBreed.JERSEY);
            Breeds.setBreed(bull, AnimalBreed.JERSEY);
            for (int i = 0; i < 3; i++) {
                jersey.setInLove(null);
                bull.setInLove(null);
                jersey.spawnChildFromBreeding(level, bull);
            }
            helper.assertTrue(level.getEntitiesOfClass(MiniCowEntity.class, helper.getBounds()).size() == 1,
                    "two Jersey cows have only Jersey calves, never a mini");
            AgeableMob kid = MiniAnimals.newBaby(level, MiniKind.GOAT);
            helper.assertTrue(kid instanceof MiniGoatEntity && kid.isBaby(), "a mini baby of each kind can be made");
        } finally {
            Config.MINI_BABY_CHANCE.set(chance);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void miniCowsAndGoatsFillABottleOfMilk(GameTestHelper helper) {
        MiniCowEntity cow = helper.spawnWithNoFreeWill(MiniAnimals.MINI_COW.get(), ANIMAL);
        MiniGoatEntity goat = helper.spawnWithNoFreeWill(MiniAnimals.MINI_GOAT.get(), new BlockPos(0, 1, 0));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 3));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(MilkingParlor.MILK_BOTTLE.get()) == 1, "a mini cow fills a Milk Bottle");
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(MilkingParlor.GOAT_MILK_BOTTLE.get()) == 1, "a mini goat a Goat Milk Bottle");
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(MilkingParlor.GOAT_MILK_BOTTLE.get()) == 1
                && player.getMainHandItem().getCount() == 1, "a milked mini goat has no more till it grazes");
        helper.assertTrue(cow.getType().is(MilkingParlor.MILKS) && goat.getType().is(MilkingParlor.MILKS), "the Milking Machine milks them");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aMiniKeepsItsCoatAndItsFriendThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MiniPigEntity pig = helper.spawnWithNoFreeWill(MiniAnimals.MINI_PIG.get(), ANIMAL);
        pig.setCoat(MiniKind.PIG.coatId("ginger"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.interactOn(pig, InteractionHand.MAIN_HAND);
        CompoundTag saved = pig.saveWithoutId(new CompoundTag());
        MiniPigEntity loaded = MiniAnimals.MINI_PIG.get().create(level);
        helper.assertTrue(loaded != null, "a mini pig can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getCoat() == MiniKind.PIG.coatId("ginger") && player.getUUID().equals(loaded.friendship().friend)
                        && loaded.friendship().lastPetted == pig.friendship().lastPetted, "the coat and the petting are kept");
        helper.assertFalse(loaded.isSaddleable(), "a mini pig is too small to saddle");
        cleanUp(helper);
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
