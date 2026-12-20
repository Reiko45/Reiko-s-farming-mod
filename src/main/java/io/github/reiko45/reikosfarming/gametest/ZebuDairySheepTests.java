package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.CheeseKettleBlockEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.MilkMachineBlockEntity;
import io.github.reiko45.reikosfarming.dairysheep.DairySheep;
import io.github.reiko45.reikosfarming.dairysheep.SheepMilking;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.softcheese.RipeSoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeses;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.yak.Yaks;
import io.github.reiko45.reikosfarming.zebu.HeatStress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the cattle of the hot lands and for dairy sheep: the zebu and Ankole-Watusi breeds (heat tolerance, cows suffering in
 * the hot sun, who spawns where, ticks), sheep milk by hand and by machine (and grazing it back), and the sheep's milk cheeses:
 * Pecorino from the press, Sheep's Milk Curds from the kettle, Feta from the crock, and Roquefort that only ripens in a cave.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZebuDairySheepTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);
    private static final BlockPos BLOCK = new BlockPos(0, 1, 4);

    private ZebuDairySheepTests() {
    }

    private static <T extends Animal> T animal(GameTestHelper helper, EntityType<T> type, AnimalBreed breed, BlockPos at) {
        T animal = helper.spawnWithNoFreeWill(type, at);
        helper.assertTrue(Breeds.setBreed(animal, breed), "a " + type.getDescriptionId() + " can be a " + breed.getSerializedName());
        return animal;
    }

    // ---- zebu and Watusi

    @GameTest(template = "empty")
    public static void zebuAndWatusiAreCowsAtHomeInTheHeat(GameTestHelper helper) {
        AnimalBreed[] hot = {AnimalBreed.BRAHMAN, AnimalBreed.GIR, AnimalBreed.NELORE, AnimalBreed.ANKOLE_WATUSI};
        for (AnimalBreed breed : hot) {
            helper.assertTrue(breed.kind() == AnimalBreed.Kind.COW && Breeds.heatTolerant(breed), breed + " is a cow at home in the heat");
        }
        helper.assertFalse(Breeds.heatTolerant(AnimalBreed.HOLSTEIN) || Breeds.heatTolerant(AnimalBreed.HIGHLAND),
                "the other cows aren't");

        // A cow spawning somewhere hot is of a hot-land breed (or of none); anywhere else, never.
        RandomSource random = RandomSource.create(7L);
        boolean sawEachHot = true;
        List<AnimalBreed> seen = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            AnimalBreed inHeat = Breeds.rollCow(true, random);
            AnimalBreed elsewhere = Breeds.rollCow(false, random);
            helper.assertTrue(inHeat == AnimalBreed.COMMON || Breeds.heatTolerant(inHeat), "a cow somewhere hot rolled " + inHeat);
            helper.assertTrue(inHeat == AnimalBreed.COMMON || inHeat.kind() == AnimalBreed.Kind.COW, "and it's a cow breed");
            helper.assertFalse(Breeds.heatTolerant(elsewhere), "a cow elsewhere rolled " + elsewhere);
            if (!seen.contains(inHeat)) {
                seen.add(inHeat);
            }
        }
        for (AnimalBreed breed : hot) {
            sawEachHot &= seen.contains(breed);
        }
        helper.assertTrue(sawEachHot || Config.BREED_CHANCE.get() == 0.0, "every hot-land breed turns up somewhere hot: " + seen);

        // Their strengths: a big, tough Brahman with more beef, a Gir's rich milk, a hardy Nelore finishing on grass, a Watusi
        // eating half as much; the zebu shrug off ticks, the Watusi doesn't.
        Cow brahman = animal(helper, EntityType.COW, AnimalBreed.BRAHMAN, ANIMAL);
        Cow gir = animal(helper, EntityType.COW, AnimalBreed.GIR, new BlockPos(0, 1, 0));
        Cow nelore = animal(helper, EntityType.COW, AnimalBreed.NELORE, new BlockPos(4, 1, 0));
        Cow watusi = animal(helper, EntityType.COW, AnimalBreed.ANKOLE_WATUSI, new BlockPos(0, 1, 2));
        Cow plain = animal(helper, EntityType.COW, AnimalBreed.COMMON, new BlockPos(4, 1, 2));
        helper.assertTrue(brahman.getAttributeValue(Attributes.MAX_HEALTH) == plain.getAttributeValue(Attributes.MAX_HEALTH)
                + Breeds.BRAHMAN_HEALTH, "a Brahman is tougher: " + brahman.getAttributeValue(Attributes.MAX_HEALTH));
        int beef = Breeds.extraMeat(AnimalBreed.BRAHMAN, random);
        helper.assertTrue(beef >= 1 && beef <= 2, "a Brahman gives one or two more beef, got " + beef);
        helper.assertTrue(Breeds.richMilk(gir) && !Breeds.richMilk(plain), "a Gir gives richer milk");
        helper.assertTrue(Breeds.finishesOnGrass(nelore) && Breeds.sickness(nelore) < Breeds.sickness(plain),
                "a Nelore finishes on grass and is hardy");
        helper.assertTrue(Breeds.appetite(watusi) < Breeds.appetite(plain), "a Watusi eats less");
        helper.assertTrue(Breeds.shrugsOffTicks(brahman) && Breeds.shrugsOffTicks(gir) && Breeds.shrugsOffTicks(nelore)
                && !Breeds.shrugsOffTicks(watusi) && !Breeds.shrugsOffTicks(plain), "the zebu shrug off ticks");
        if (Ticks.enabled() && Ticks.getsTicks(plain)) {
            helper.assertFalse(Ticks.infest(brahman) || Ticks.hasTicks(brahman), "ticks never take hold on a Brahman");
            helper.assertTrue(Ticks.infest(plain) && Ticks.hasTicks(plain), "but they do on an ordinary cow");
            Ticks.remove(plain);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void cowsSufferInTheHotSunAndZebuLoveTheHeat(GameTestHelper helper) {
        Cow plain = animal(helper, EntityType.COW, AnimalBreed.COMMON, ANIMAL);
        Cow brahman = animal(helper, EntityType.COW, AnimalBreed.BRAHMAN, new BlockPos(0, 1, 0));
        Cow holstein = animal(helper, EntityType.COW, AnimalBreed.HOLSTEIN, new BlockPos(4, 1, 0));
        Sheep awassi = animal(helper, EntityType.SHEEP, AnimalBreed.AWASSI, new BlockPos(0, 1, 2));
        boolean heat = HeatStress.enabled();
        // An ordinary cow out in the sun somewhere hot suffers; in shade, or somewhere mild, it doesn't.
        helper.assertTrue(HeatStress.shift(plain, Yaks.Climate.HOT, true) == (heat ? HeatStress.MOOD_HEAT_STRESS : 0.0F)
                && HeatStress.shift(holstein, Yaks.Climate.HOT, true) == HeatStress.shift(plain, Yaks.Climate.HOT, true),
                "a cow in the hot sun suffers");
        helper.assertTrue(HeatStress.shift(plain, Yaks.Climate.HOT, false) == 0.0F && HeatStress.shift(plain, Yaks.Climate.MILD, true) == 0.0F
                && HeatStress.shift(plain, Yaks.Climate.COLD, true) == 0.0F, "but not in the shade, nor somewhere mild or cold");
        // A zebu is happy in the heat, sun or shade, and miserable in the snow; an Awassi ewe loves the heat and minds no cold.
        helper.assertTrue(HeatStress.shift(brahman, Yaks.Climate.HOT, true) == HeatStress.MOOD_AT_HOME
                && HeatStress.shift(brahman, Yaks.Climate.HOT, false) == HeatStress.MOOD_AT_HOME, "a Brahman loves the heat");
        helper.assertTrue(HeatStress.shift(brahman, Yaks.Climate.COLD, false) == HeatStress.MOOD_COLD
                && HeatStress.shift(brahman, Yaks.Climate.MILD, true) == 0.0F, "and feels the cold");
        helper.assertTrue(HeatStress.shift(awassi, Yaks.Climate.HOT, true) == HeatStress.MOOD_AT_HOME
                && HeatStress.shift(awassi, Yaks.Climate.COLD, true) == 0.0F, "an Awassi loves the heat and minds no cold");

        if (Config.ANIMAL_CARE.get()) {
            ServerLevel level = helper.getLevel();
            AnimalCare.setFullness(brahman, 100.0F);
            float[] mood = new float[3];
            List<Component> reasons = new ArrayList<>();
            ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> mood[0] = AnimalCare.moodTarget(level, brahman));
            ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> {
                mood[1] = AnimalCare.moodTarget(level, brahman);
                HeatStress.addReasons(level, brahman, reasons);
            });
            ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> mood[2] = AnimalCare.moodTarget(level, brahman));
            helper.assertTrue(mood[1] > mood[0] && mood[2] < mood[0], "a Brahman is happier in the savanna and glummer in the snow: "
                    + mood[0] + ", " + mood[1] + ", " + mood[2]);
            helper.assertTrue(reasons.size() == 1 && reasons.getFirst().getContents() instanceof TranslatableContents key
                    && key.getKey().equals("care.reikosfarming.reason.at_home_in_heat"), "and says why: " + reasons);
        }
        cleanUp(helper);
    }

    // ---- sheep milk

    @GameTest(template = "empty")
    public static void onlyDairySheepGiveMilkAndAGrazeBringsItBack(GameTestHelper helper) {
        Sheep lacaune = animal(helper, EntityType.SHEEP, AnimalBreed.LACAUNE, ANIMAL);
        Sheep friesian = animal(helper, EntityType.SHEEP, AnimalBreed.EAST_FRIESIAN, new BlockPos(0, 1, 0));
        Sheep merino = animal(helper, EntityType.SHEEP, AnimalBreed.MERINO, new BlockPos(4, 1, 0));
        AnimalCare.setFullness(lacaune, 100.0F);
        AnimalCare.setFullness(friesian, 100.0F);
        helper.assertTrue(SheepMilking.isDairy(lacaune) && SheepMilking.isDairy(friesian) && !SheepMilking.isDairy(merino),
                "East Friesian and Lacaune ewes are dairy sheep, a Merino isn't");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(merino, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a Merino gives no milk");

        player.interactOn(lacaune, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(DairySheep.SHEEP_MILK_BUCKET.get()),
                "a bucket on a dairy ewe fills with sheep milk, got " + player.getMainHandItem());
        int refill = Config.SHEEP_MILK_REFILL_TIME.get();
        helper.assertTrue(!SheepMilking.hasMilk(lacaune) && SheepMilking.ticksUntilMilk(lacaune) == refill,
                "a milked ewe has no more for a while: " + SheepMilking.ticksUntilMilk(lacaune));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(lacaune, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a milked ewe gives no more milk");

        // An East Friesian's milk comes back twice as fast.
        player.interactOn(friesian, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(DairySheep.SHEEP_MILK_BUCKET.get())
                && SheepMilking.ticksUntilMilk(friesian) == refill / 2, "an East Friesian's milk is back in half the time");

        // Eating grass gives her milk back.
        lacaune.ate();
        helper.assertTrue(SheepMilking.hasMilk(lacaune), "a graze gives the milked ewe her milk back");

        // The Milking Machine milks dairy sheep (and only them) into buckets and bottles.
        helper.assertTrue(MilkingParlor.isMilkable(lacaune) && !MilkingParlor.isMilkable(merino), "the machine milks dairy sheep only");
        helper.assertTrue(MilkingParlor.hasMilk(lacaune) && !MilkingParlor.hasMilk(friesian), "it sees which have milk");
        helper.assertTrue(MilkingParlor.milkFrom(lacaune, 0).is(DairySheep.SHEEP_MILK_BUCKET.get())
                && MilkingParlor.milkFrom(lacaune, 2).is(DairySheep.SHEEP_MILK_BOTTLE.get()), "into buckets and bottles");
        MilkingParlor.rest(lacaune);
        helper.assertTrue(!SheepMilking.hasMilk(lacaune) && !MilkingParlor.isResting(lacaune),
                "milked by the machine, she waits for her milk like by hand");

        // It keeps through a save.
        long wait = SheepMilking.ticksUntilMilk(lacaune);
        Sheep loaded = EntityType.SHEEP.create(helper.getLevel());
        helper.assertTrue(loaded != null, "a sheep can be made");
        loaded.load(lacaune.saveWithoutId(new CompoundTag()));
        helper.assertTrue(SheepMilking.ticksUntilMilk(loaded) == wait && Breeds.is(loaded, AnimalBreed.LACAUNE),
                "when her milk is back is kept");

        // Sheep milk is milk wherever milk goes, and four bottles pour into a bucket.
        ItemStack bucket = new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get());
        ItemStack bottle = new ItemStack(DairySheep.SHEEP_MILK_BOTTLE.get());
        helper.assertTrue(bucket.is(Tags.Items.BUCKETS_MILK) && bucket.is(ModTags.Items.MILK) && bucket.is(Dairy.DAIRY_MILK)
                && bottle.is(DairySheep.SHEEP_MILK) && bottle.is(Tags.Items.DRINKS_MILK), "sheep milk works where milk does");
        ItemStack fromBottles = craft(helper, bottle, bottle, bottle, bottle, new ItemStack(Items.BUCKET));
        helper.assertTrue(fromBottles.is(DairySheep.SHEEP_MILK_BUCKET.get()), "four bottles pour into a bucket, got " + fromBottles);
        cleanUp(helper);
    }

    // ---- cheeses

    @GameTest(template = "empty")
    public static void sheepMilkPressesIntoPecorinoThatAgesAndCuts(GameTestHelper helper) {
        helper.setBlock(BLOCK, Dairy.CHEESE_PRESS.get());
        CheesePressBlockEntity press = helper.getBlockEntity(BLOCK);
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            helper.assertTrue(press.pour(new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get())).isPresent(), "sheep milk goes in the press");
        }
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.takeOutput().is(DairySheep.PECORINO_WHEEL_ITEM.get()), "four buckets of sheep milk press a Pecorino Wheel");
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            press.pour(new ItemStack(i == 0 ? Items.MILK_BUCKET : DairySheep.SHEEP_MILK_BUCKET.get()));
        }
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.takeOutput().is(Dairy.CHEESE_WHEEL_ITEM.get()), "mixed milk presses an ordinary Cheese Wheel");

        // A Pecorino Wheel ages into an Aged Pecorino Wheel, which cuts into four slices of Pecorino.
        BlockPos spot = new BlockPos(3, 1, 3);
        helper.setBlock(spot, DairySheep.PECORINO_WHEEL.get());
        for (int stage = 0; stage <= CheeseWheelBlock.MAX_AGE; stage++) {
            CheeseWheelBlock.age(helper.getLevel(), helper.absolutePos(spot), helper.getBlockState(spot));
        }
        helper.assertBlockPresent(DairySheep.AGED_PECORINO_WHEEL.get(), spot);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int slice = 0; slice < AgedCheeseWheelBlock.SLICES; slice++) {
            helper.useBlock(spot, player);
        }
        helper.assertTrue(player.getInventory().countItem(DairySheep.PECORINO.get()) == AgedCheeseWheelBlock.SLICES,
                "an aged wheel cuts into four slices of Pecorino");
        helper.assertTrue(new ItemStack(DairySheep.PECORINO.get()).is(ModTags.Items.CHEESE), "Pecorino is cheese");

        // Cacio e Pepe: pasta, pecorino and black pepper in a bowl.
        ItemStack dish = craft(helper, any(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "pasta"))),
                new ItemStack(DairySheep.PECORINO.get()), any(SpiceGarden.SPICES_BLACK_PEPPER), new ItemStack(Items.BOWL));
        helper.assertTrue(dish.is(DairySheep.CACIO_E_PEPE.get()), "pasta, pecorino and pepper make Cacio e Pepe, got " + dish);
        helper.setBlock(BLOCK, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theKettleLadlesSheepsMilkCurds(GameTestHelper helper) {
        BlockPos kettlePos = new BlockPos(1, 2, 1);
        helper.setBlock(kettlePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(kettlePos, WaterBuffaloes.CHEESE_KETTLE.get());
        CheeseKettleBlockEntity kettle = helper.getBlockEntity(kettlePos);
        kettle.pour(new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get()));
        kettle.pour(new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get()));
        kettle.sour(new ItemStack(Fermentation.VINEGAR.get()));
        // Warm it over the fire tick by tick until it sets (here and now, so no other test's kettle is hurried along).
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(kettlePos);
        for (int tick = 0; tick <= WaterBuffaloes.curdTime() * 2 && !kettle.hasCurds(); tick++) {
            CheeseKettleBlockEntity.serverTick(level, at, level.getBlockState(at), kettle);
        }
        helper.assertTrue(kettle.hasCurds(), "over the fire the sheep milk sets into curds, " + kettle.setPercent() + "%");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int bowl = 0; bowl < 2; bowl++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL));
            helper.useBlock(kettlePos, player);
            helper.assertTrue(player.getMainHandItem().is(DairySheep.SHEEP_MILK_CURDS.get()),
                    "a bowl ladles Sheep's Milk Curds out of a kettle of sheep milk, got " + player.getMainHandItem());
        }
        helper.assertTrue(!kettle.hasCurds() && kettle.buckets() == 0, "two buckets, two bowls, and the kettle is empty");
        // Cow's milk still gives Cheese Curds.
        kettle.pour(new ItemStack(Items.MILK_BUCKET));
        helper.assertTrue(kettle.curdsItem().is(SoftCheeses.CHEESE_CURDS.get()), "cow's milk curds are Cheese Curds");
        helper.setBlock(kettlePos, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curdsAndSaltBrineIntoFeta(GameTestHelper helper) {
        ItemStack curds = new ItemStack(DairySheep.SHEEP_MILK_CURDS.get());
        ItemStack fresh = craft(helper, curds, curds, any(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "salt"))));
        helper.assertTrue(fresh.is(DairySheep.FRESH_FETA.get()), "two Sheep's Milk Curds and salt make a Fresh Feta, got " + fresh);
        helper.setBlock(BLOCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(BLOCK);
        Optional<FermentingRecipe> brine = crock.recipeFor(new ItemStack(DairySheep.FRESH_FETA.get()), ItemStack.EMPTY);
        helper.assertTrue(brine.isPresent() && brine.get().brine() && brine.get().result().is(DairySheep.FETA.get())
                && brine.get().result().getCount() == 2, "a Fresh Feta brines in the crock into two Feta");
        helper.assertTrue(new ItemStack(DairySheep.FETA.get()).is(ModTags.Items.CHEESE), "Feta is cheese");

        // A Greek Salad: feta, olives and two vegetables in a bowl.
        ItemStack vegetable = new ItemStack(Items.CARROT).is(DairySheep.SALAD_VEGETABLES) ? new ItemStack(Items.CARROT)
                : any(DairySheep.SALAD_VEGETABLES);
        ItemStack salad = craft(helper, new ItemStack(DairySheep.FETA.get()), any(Spreads.OLIVES), vegetable, vegetable,
                new ItemStack(Items.BOWL));
        helper.assertTrue(salad.is(DairySheep.GREEK_SALAD.get()), "feta, olives and vegetables make a Greek Salad, got " + salad);
        helper.setBlock(BLOCK, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void roquefortOnlyRipensInACave(GameTestHelper helper) {
        ItemStack curds = new ItemStack(DairySheep.SHEEP_MILK_CURDS.get());
        ItemStack fresh = craft(helper, curds, curds, new ItemStack(SoftCheeses.BLUE_MOLD.get()));
        helper.assertTrue(fresh.is(SoftCheeses.FRESH_ROQUEFORT_ITEM.get()), "Sheep's Milk Curds and Blue Mold make a Fresh Roquefort");

        // Two dark cellars, one floored with stone, the other with planks: it only ripens on the stone.
        BlockPos cave = new BlockPos(1, 2, 1);
        BlockPos cellar = new BlockPos(4, 2, 4);
        wallIn(helper, cave, Blocks.STONE);
        wallIn(helper, cellar, Blocks.OAK_PLANKS);
        helper.setBlock(cave, SoftCheeses.FRESH_ROQUEFORT.get());
        helper.setBlock(cellar, SoftCheeses.FRESH_ROQUEFORT.get());
        ServerLevel level = helper.getLevel();
        double base = Config.SOFT_CHEESE_RIPENING_CHANCE.get();
        helper.succeedWhen(() -> {
            BlockPos at = helper.absolutePos(cave);
            BlockPos planks = helper.absolutePos(cellar);
            helper.assertTrue(CheeseWheelBlock.isInCellar(level, at) && CheeseWheelBlock.isInCellar(level, planks),
                    "waiting for the cellars to go dark");
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, at, level.getBlockState(at)) == base, "on stone in the dark it ripens");
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, planks, level.getBlockState(planks)) == 0,
                    "on planks it doesn't, however dark");
            Component status = SoftCheeseBlock.status(level, planks, level.getBlockState(planks));
            helper.assertTrue(status.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("block.reikosfarming.soft_cheese.needs_cave"), "and says it needs a cave: " + status);
            BlockState blue = SoftCheeses.FRESH_BLUE_CHEESE.get().defaultBlockState();
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, planks, blue) == base, "an ordinary blue doesn't mind the planks");

            // Like any blue, it waits to be pierced, then ripens into a wheel that cuts into wedges of Roquefort.
            level.setBlock(at, level.getBlockState(at).setValue(SoftCheeseBlock.AGE, SoftCheeseBlock.PIERCE_AGE), 3);
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, at, level.getBlockState(at)) == 0, "it waits to be pierced");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoftCheeses.CHEESE_IRON.get()));
            helper.useBlock(cave, player);
            helper.assertTrue(level.getBlockState(at).getValue(SoftCheeseBlock.PIERCED), "a Cheese Iron pierces it");
            for (int stage = 0; stage < SoftCheeseBlock.MAX_AGE; stage++) {
                SoftCheeseBlock.ripen(level, at, level.getBlockState(at));
            }
            helper.assertTrue(level.getBlockState(at).is(SoftCheeses.ROQUEFORT_WHEEL.get()), "it ripens into a Roquefort Wheel");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (int wedge = 0; wedge < RipeSoftCheeseBlock.SLICES; wedge++) {
                helper.useBlock(cave, player);
            }
            helper.assertTrue(player.getInventory().countItem(SoftCheeses.ROQUEFORT.get()) == RipeSoftCheeseBlock.SLICES,
                    "which cuts into " + RipeSoftCheeseBlock.SLICES + " wedges of Roquefort");
            ItemStack wedge = new ItemStack(SoftCheeses.ROQUEFORT.get());
            helper.assertTrue(wedge.is(ModTags.Items.CHEESE) && wedge.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "cheese/blue"))),
                    "Roquefort is a blue cheese");
            ItemStack board = craft(helper, new ItemStack(SoftCheeses.BRIE.get()), new ItemStack(SoftCheeses.CAMEMBERT.get()), wedge,
                    new ItemStack(Items.BREAD), new ItemStack(Items.OAK_SLAB));
            helper.assertTrue(board.is(SoftCheeses.CHEESE_BOARD.get()), "it goes on a Cheese Board as its blue, got " + board);
        });
    }

    // ---- helpers

    /** Walls {@code pos} in with {@code block} on every side, so it's dark. */
    private static void wallIn(GameTestHelper helper, BlockPos pos, Block block) {
        for (Direction side : Direction.values()) {
            helper.setBlock(pos.relative(side), block);
        }
    }

    /** One of the items in {@code tag}. */
    private static ItemStack any(TagKey<Item> tag) {
        ItemStack[] items = Ingredient.of(tag).getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(1);
    }

    /** What a crafting grid holding {@code items} (in a row, three to a line) makes. */
    private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
        List<ItemStack> grid = new ArrayList<>();
        for (ItemStack item : items) {
            grid.add(item.copyWithCount(1));
        }
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
