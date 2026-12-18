package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.genetics.AnimalTrait;
import io.github.reiko45.reikosfarming.genetics.Genes;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.genetics.Lineage;
import io.github.reiko45.reikosfarming.herd.Herd;
import io.github.reiko45.reikosfarming.herd.HerdBookPayload;
import io.github.reiko45.reikosfarming.herd.HerdBooks;
import io.github.reiko45.reikosfarming.herd.HerdEntry;
import io.github.reiko45.reikosfarming.herd.HerdTag;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for animal genetics (where genes come from, how young inherit them, what each trait does) and for Ear Tags, Name
 * Collars and the Herd Book. Every test removes its animals and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GeneticsHerdTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final int SAMPLES = 400;

    private GeneticsHerdTests() {
    }

    // --- Where genes come from

    @GameTest(template = "empty")
    public static void newAnimalsHaveNoStarsButSpawnedAndOldOnesHaveAFew(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow fresh = helper.spawn(EntityType.COW, ANIMAL);
        helper.assertTrue(fresh.hasData(Genetics.GENES) && Genetics.storedGenes(fresh).equals(Genes.NONE),
                "a cow added to the world by the mod (or a test) should have no stars");

        // One from a spawn egg goes through finalizeSpawn, and gets a few.
        Sheep spawned = EntityType.SHEEP.create(level);
        spawned.moveTo(helper.absoluteVec(ANIMAL.getCenter()));
        EventHooks.finalizeMobSpawn(spawned, level, level.getCurrentDifficultyAt(spawned.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        helper.assertTrue(spawned.hasData(Genetics.GENES), "a spawned sheep should have its genes set");
        spawned.discard();

        // A chicken from an old save, loaded without genes, gets them the same way.
        Chicken old = EntityType.CHICKEN.create(level);
        Genetics.onEntityJoinLevel(new EntityJoinLevelEvent(old, level, true));
        helper.assertTrue(old.hasData(Genetics.GENES), "an old chicken should get genes when it's loaded");
        old.discard();

        // Found animals have a few stars here and there: most none or one, never more than three.
        RandomSource random = RandomSource.create(7L);
        int some = 0;
        for (int i = 0; i < SAMPLES; i++) {
            Genes genes = Genetics.roll(random);
            for (AnimalTrait trait : AnimalTrait.values()) {
                helper.assertTrue(genes.stars(trait) <= 3, "a found animal shouldn't have more than three stars: " + genes);
            }
            some += genes.total() > 0 ? 1 : 0;
        }
        helper.assertTrue(some > SAMPLES / 2 && some < SAMPLES, "most found animals have a star or two, not all: " + some);

        // Not a farm animal: no genes.
        helper.assertFalse(Genetics.carriesGenes(helper.spawn(EntityType.WOLF, ANIMAL)), "a wolf isn't a farm animal");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void genesAndLineageAreSavedWithTheAnimal(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        Genes genes = new Genes(5, 1, 3, 2);
        Genetics.setGenes(cow, genes);
        Lineage lineage = new Lineage(Optional.of(cow.getUUID()), Optional.empty(), 4, 12L);
        cow.setData(Genetics.LINEAGE, lineage);
        CompoundTag saved = new CompoundTag();
        helper.assertTrue(cow.save(saved), "the cow should save");
        cow.discard();
        Entity loaded = EntityType.loadEntityRecursive(saved, helper.getLevel(), entity -> entity);
        helper.assertTrue(loaded instanceof Cow loadedCow && Genetics.storedGenes(loadedCow).equals(genes)
                && Genetics.lineage(loadedCow).equals(lineage), "the cow should load with its genes and lineage");
        helper.assertTrue(new Genes(9, -2, 0, 0).equals(new Genes(Genes.MAX, 0, 0, 0)), "stars stay between 0 and 5");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void youngTakeEachTraitFromAParentAndSometimesDoBetter(GameTestHelper helper) {
        RandomSource random = RandomSource.create(11L);
        Genes a = new Genes(4, 0, 2, 1);
        Genes b = new Genes(2, 0, 2, 5);
        int better = 0;
        int worse = 0;
        for (int i = 0; i < SAMPLES; i++) {
            Genes young = Genetics.inherit(a, b, false, random);
            for (AnimalTrait trait : AnimalTrait.values()) {
                int stars = young.stars(trait);
                int fromA = a.stars(trait);
                int fromB = b.stars(trait);
                helper.assertTrue(Math.abs(stars - fromA) <= 1 || Math.abs(stars - fromB) <= 1,
                        "a young one's " + trait + " should be a parent's, give or take a star: " + young);
            }
            better += young.growth() == 3 ? 1 : 0;
            worse += young.growth() == 1 ? 1 : 0;
        }
        helper.assertTrue(better > worse * 3 / 2, "young should come out better more often than worse: " + better + " vs " + worse);

        // Breeding the best to the best, generation after generation, raises a line.
        Genes first = Genes.NONE;
        Genes second = Genes.NONE;
        for (int generation = 0; generation < 20; generation++) {
            List<Genes> young = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                young.add(Genetics.inherit(first, second, true, random));
            }
            young.sort(Comparator.comparingInt(Genes::yield).reversed());
            first = young.get(0);
            second = young.get(1);
        }
        helper.assertTrue(first.yield() >= 4, "twenty generations bred for Yield should reach four stars or more: " + first);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void youngBornToTaggedAnimalsAreEnteredWithTheirParents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = playerWith(helper, ItemStack.EMPTY);
        Cow mother = helper.spawn(EntityType.COW, ANIMAL);
        Cow father = helper.spawn(EntityType.COW, ANIMAL.east());
        Genetics.setGenes(mother, new Genes(5, 0, 0, 0));
        Genetics.setGenes(father, new Genes(5, 0, 0, 0));
        int blue = 0x3AB3DA;
        int one = HerdBooks.tag(level, mother, player.getUUID(), blue);
        int two = HerdBooks.tag(level, father, player.getUUID(), HerdBooks.DEFAULT_TAG_COLOR);
        helper.assertTrue(one == 1 && two == 2, "the first two tags should be #1 and #2, got " + one + " and " + two);

        mother.spawnChildFromBreeding(level, father);
        List<Cow> calves = level.getEntitiesOfClass(Cow.class, helper.getBounds(), Cow::isBaby);
        helper.assertTrue(calves.size() == 1, "one calf should be born, found " + calves.size());
        Cow calf = calves.getFirst();
        helper.assertTrue(Genetics.storedGenes(calf).yield() >= 4, "two five-star parents' calf should have four or five stars");
        Lineage lineage = Genetics.lineage(calf);
        helper.assertTrue(lineage.parentA().equals(Optional.of(mother.getUUID())) && lineage.parentB().equals(Optional.of(father.getUUID()))
                && lineage.generation() == 2 && lineage.bornDay() == FarmLedger.today(level), "the calf should remember its parents: " + lineage);

        HerdTag tag = HerdBooks.tagOf(calf);
        helper.assertTrue(tag.number() == 3 && tag.color() == blue && tag.owner().equals(Optional.of(player.getUUID())),
                "the calf should be tagged #3 into the same book in its mother's tag colour: " + tag);
        HerdEntry entry = HerdBooks.herd(level, player.getUUID()).get(calf.getUUID());
        helper.assertTrue(entry != null && entry.isChildOf(mother.getUUID()) && entry.isChildOf(father.getUUID()) && entry.young
                && entry.generation == 2, "the calf's page should name its parents");
        cleanUp(helper);
    }

    // --- What genes do

    @GameTest(template = "empty")
    public static void yieldGivesMoreEggsWoolAndRicherMilk(GameTestHelper helper) {
        Chicken plainHen = helper.spawn(EntityType.CHICKEN, ANIMAL);
        Chicken goodHen = helper.spawn(EntityType.CHICKEN, ANIMAL);
        Sheep plainSheep = helper.spawn(EntityType.SHEEP, ANIMAL);
        Sheep goodSheep = helper.spawn(EntityType.SHEEP, ANIMAL);
        Cow plainCow = helper.spawn(EntityType.COW, ANIMAL);
        Cow goodCow = helper.spawn(EntityType.COW, ANIMAL);
        Genes yield = new Genes(Genes.MAX, 0, 0, 0);
        Genetics.setGenes(goodHen, yield);
        Genetics.setGenes(goodSheep, yield);
        Genetics.setGenes(goodCow, yield);
        int plainEggs = 0;
        int goodEggs = 0;
        int plainWool = 0;
        int goodWool = 0;
        int richMilk = 0;
        for (int i = 0; i < SAMPLES; i++) {
            plainEggs += AnimalCare.eggsToLay(plainHen);
            goodEggs += AnimalCare.eggsToLay(goodHen);
            plainWool += AnimalCare.extraWool(plainSheep);
            goodWool += AnimalCare.extraWool(goodSheep);
            helper.assertTrue(AnimalCare.milkQuality(plainCow) == null, "a content cow of no stars gives plain milk");
            Quality quality = AnimalCare.milkQuality(goodCow);
            helper.assertTrue(quality == null || quality == Quality.SILVER, "five stars of Yield make milk a step richer at most");
            richMilk += quality == Quality.SILVER ? 1 : 0;
        }
        helper.assertTrue(plainEggs == SAMPLES && plainWool == 0, "a hen and sheep of no stars give the usual");
        helper.assertTrue(goodEggs > SAMPLES * 13 / 10 && goodEggs < SAMPLES * 17 / 10,
                "a five-star hen should lay an extra egg about half the time, laid " + goodEggs + " in " + SAMPLES);
        helper.assertTrue(goodWool > SAMPLES * 3 / 10 && goodWool < SAMPLES * 7 / 10,
                "a five-star sheep should give an extra wool about half the time: " + goodWool);
        helper.assertTrue(richMilk > SAMPLES * 3 / 10 && richMilk < SAMPLES * 7 / 10,
                "a five-star cow's milk should be silver about half the time: " + richMilk);

        AnimalCare.setSick(goodHen, true);
        if (AnimalCare.isSick(goodHen)) {
            helper.assertTrue(AnimalCare.eggsToLay(goodHen) == 0, "a sick hen lays nothing, however good her genes");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void hardinessTemperAndGrowth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow plain = helper.spawn(EntityType.COW, ANIMAL);
        Cow hardy = helper.spawn(EntityType.COW, ANIMAL);
        Genetics.setGenes(hardy, new Genes(0, Genes.MAX, 0, Genes.MAX));
        helper.assertTrue(Genetics.sicknessFactor(plain) == 1.0 && Math.abs(Genetics.sicknessFactor(hardy) - 0.25) < 0.001,
                "five stars of Hardiness should make sickness a quarter as likely");
        float lift = AnimalCare.moodTarget(level, hardy) - AnimalCare.moodTarget(level, plain);
        helper.assertTrue(Math.abs(lift - Genes.MAX * Genetics.TEMPER_PER_STAR) < 0.01,
                "five stars of Temper should lift the mood it settles at by " + Genes.MAX * Genetics.TEMPER_PER_STAR + ", got " + lift);

        Cow calf = helper.spawn(EntityType.COW, ANIMAL);
        calf.setAge(-24000);
        Cow fast = helper.spawn(EntityType.COW, ANIMAL);
        fast.setAge(-24000);
        Genetics.setGenes(fast, new Genes(0, 0, Genes.MAX, 0));
        helper.assertFalse(Genetics.growUp(calf, 0.0), "a calf of no stars grows up at the usual pace");
        helper.assertTrue(Genetics.growUp(fast, 0.99) && fast.getAge() == -24000 + Genetics.GROWTH_INTERVAL,
                "a five-star calf should be sped along every time, now " + fast.getAge());
        cleanUp(helper);
    }

    // --- Ear Tags, Name Collars and the Herd Book

    @GameTest(template = "empty")
    public static void earTagsNumberAnimalsIntoTheBook(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack tags = new ItemStack(HerdBooks.EAR_TAG.get(), 4);
        Player player = playerWith(helper, tags);
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        HerdTag tag = HerdBooks.tagOf(cow);
        helper.assertTrue(tag.number() == 1 && tag.color() == HerdBooks.DEFAULT_TAG_COLOR, "the cow should be tagged #1 in yellow: " + tag);
        helper.assertTrue(cow.getCustomName() != null && cow.getCustomName().getString().equals("#1"), "its tag number shows as its name");
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "one tag should be used");
        HerdEntry entry = HerdBooks.herd(level, player.getUUID()).get(cow.getUUID());
        helper.assertTrue(entry != null && entry.number == 1 && entry.name.isEmpty() && entry.inHerd()
                && entry.type.equals(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.COW)), "the cow should have a page in the book");

        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(HerdBooks.tagOf(cow).number() == 1 && player.getMainHandItem().getCount() == 3,
                "a tagged cow isn't tagged again");

        // Dyed tags tag in their colour; and a horse is tagged too, rather than ridden.
        ItemStack blue = new ItemStack(HerdBooks.EAR_TAG.get(), 2);
        blue.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3AB3DA, true));
        player.setItemInHand(InteractionHand.MAIN_HAND, blue);
        Horse horse = helper.spawn(EntityType.HORSE, ANIMAL.east());
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(HerdBooks.tagOf(horse).number() == 2 && HerdBooks.tagOf(horse).color() == 0x3AB3DA,
                "the horse should be tagged #2 in blue: " + HerdBooks.tagOf(horse));
        helper.assertFalse(player.isPassenger(), "tagging a horse shouldn't mount it");
        helper.assertTrue(blue.is(ItemTags.DYEABLE) && new ItemStack(HerdBooks.NAME_COLLAR.get()).is(ItemTags.DYEABLE),
                "Ear Tags and Name Collars dye like leather");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void nameCollarsNameAnimalsAndShearsTakeThemOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = playerWith(helper, new ItemStack(HerdBooks.NAME_COLLAR.get(), 2));
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        HerdBooks.tag(level, cow, player.getUUID(), HerdBooks.DEFAULT_TAG_COLOR);
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        String name = cow.getCustomName() == null ? "" : cow.getCustomName().getString();
        helper.assertTrue(HerdBooks.FARM_NAMES.contains(name), "an unnamed collar should give a farm name, got " + name);
        helper.assertTrue(HerdBooks.collarOf(cow).worn() && HerdBooks.collarOf(cow).color() == HerdBooks.DEFAULT_COLLAR_COLOR,
                "the cow should wear a red collar");
        helper.assertTrue(name.equals(HerdBooks.herd(level, player.getUUID()).get(cow.getUUID()).name), "its page should have its name");
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a collared cow doesn't take a second collar");

        ItemStack named = new ItemStack(HerdBooks.NAME_COLLAR.get());
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Bluebell"));
        player.setItemInHand(InteractionHand.MAIN_HAND, named);
        Sheep sheep = helper.spawn(EntityType.SHEEP, ANIMAL.east());
        player.interactOn(sheep, InteractionHand.MAIN_HAND);
        helper.assertTrue(sheep.getCustomName() != null && sheep.getCustomName().getString().equals("Bluebell"),
                "a collar named at an anvil names the sheep");

        // Sneaking with shears: the collar comes off first (the name stays), then the ear tag.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.setShiftKeyDown(true);
        player.interactOn(sheep, InteractionHand.MAIN_HAND);
        helper.assertFalse(HerdBooks.collarOf(sheep).worn(), "the sheep's collar should come off");
        helper.assertFalse(sheep.isSheared(), "taking a collar off doesn't shear the sheep");
        helper.assertTrue(sheep.getCustomName() != null && sheep.getCustomName().getString().equals("Bluebell"), "it keeps its name");
        Cow tagged = helper.spawn(EntityType.COW, ANIMAL.east());
        int number = HerdBooks.tag(level, tagged, player.getUUID(), HerdBooks.DEFAULT_TAG_COLOR);
        player.interactOn(tagged, InteractionHand.MAIN_HAND);
        helper.assertFalse(HerdBooks.tagOf(tagged).isTagged(), "the ear tag should come out");
        helper.assertTrue(tagged.getCustomName() == null, "its tag number shouldn't stay as its name");
        HerdEntry entry = HerdBooks.herd(level, player.getUUID()).get(tagged.getUUID());
        helper.assertTrue(entry != null && entry.status == HerdEntry.Status.UNTAGGED, "its page should stay, marked untagged");
        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2));
        helper.assertTrue(dropped.stream().anyMatch(item -> item.getItem().is(HerdBooks.NAME_COLLAR.get()))
                && dropped.stream().anyMatch(item -> item.getItem().is(HerdBooks.EAR_TAG.get())), "the collar and tag should be given back");

        // Tagged again, it gets its old number and page back.
        helper.assertTrue(HerdBooks.tag(level, tagged, player.getUUID(), HerdBooks.DEFAULT_TAG_COLOR) == number && entry.inHerd(),
                "a re-tagged animal gets its old number back");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theBookRecordsWhatAnimalsGiveAndWhenTheyDie(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = playerWith(helper, ItemStack.EMPTY);
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        Genetics.setGenes(cow, new Genes(3, 2, 1, 0));
        HerdBooks.tag(level, cow, player.getUUID(), HerdBooks.DEFAULT_TAG_COLOR);
        FarmLedger.recordGoods(cow, player, new ItemStack(Items.MILK_BUCKET));
        FarmLedger.recordGoods(cow, null, new ItemStack(Items.MILK_BUCKET));
        Herd herd = HerdBooks.herd(level, player.getUUID());
        HerdEntry entry = herd.get(cow.getUUID());
        helper.assertTrue(entry.output.getOrDefault(BuiltInRegistries.ITEM.getKey(Items.MILK_BUCKET), 0) == 2,
                "the cow's page should count two pails of milk: " + entry.output);
        helper.assertTrue(entry.genes.equals(new Genes(3, 2, 1, 0)), "its page should show its genes");

        // The book: the herd, opened at the cow's page; or looking over a sheep that isn't in it.
        HerdBookPayload open = HerdBookPayload.of(level, player, cow);
        helper.assertTrue(open.focus().equals(Optional.of(cow.getUUID())) && open.lookedOver().isEmpty()
                && Herd.fromTag(open.herd()).get(cow.getUUID()) != null, "the book should open at the cow's page");
        Sheep stranger = helper.spawn(EntityType.SHEEP, ANIMAL.east());
        Genetics.setGenes(stranger, new Genes(1, 1, 1, 1));
        HerdBookPayload look = HerdBookPayload.of(level, player, stranger);
        helper.assertTrue(look.focus().isEmpty() && HerdEntry.fromTag(look.lookedOver()).genes.equals(new Genes(1, 1, 1, 1))
                && HerdEntry.fromTag(look.lookedOver()).number == 0, "an animal not in the book is looked over, genes and all");

        cow.kill();
        helper.assertTrue(entry.status == HerdEntry.Status.DIED && entry.statusDay == FarmLedger.today(level),
                "the cow's page should say it died, and stay in the book");
        helper.assertTrue(HerdBooks.entryOf(level, cow) == null, "a dead cow's output isn't written in any more");
        cleanUp(helper);
    }

    // --- Helpers

    private static Player playerWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Wolf.class, bounds).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
