package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for camels on the farm: camel milk by hand and from the Milking Machine (and grazing it back), Shubat from the crock,
 * shearing their soft hair (by hand and at the Shearing Station) and shedding it where it's warm, Camel Yarn and its knitwear,
 * saddlebags, how they take to heat and cold, cactus by hand, and keeping it all through a save.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CamelTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);
    private static final BlockPos BLOCK = new BlockPos(0, 1, 4);

    private CamelTests() {
    }

    private static Camel camel(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityType.CAMEL, ANIMAL);
    }

    // ---- milk

    @GameTest(template = "empty", skyAccess = true)
    public static void aCamelGivesCamelMilkThatGrazingBringsBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Camel camel = camel(helper);
        AnimalCare.setFullness(camel, 100.0F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(camel, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Camels.CAMEL_MILK_BUCKET.get()),
                "a bucket on a camel fills with camel milk, got " + player.getMainHandItem());
        helper.assertTrue(!Camels.hasMilk(camel) && Camels.ticksUntilMilk(camel) == Config.CAMEL_MILK_REFILL_TIME.get(),
                "a milked camel has no more for a while");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(camel, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a milked camel gives no more milk");
        helper.assertTrue(player.getVehicle() == null, "and a bucket in hand doesn't climb on it");

        // The Milking Machine milks camels too, and sees a milked one has none.
        helper.assertTrue(MilkingParlor.isMilkable(camel), "the Milking Machine milks camels");
        helper.assertFalse(MilkingParlor.hasMilk(camel), "it sees the camel was milked");
        helper.assertTrue(MilkingParlor.milkFrom(camel, 0).is(Camels.CAMEL_MILK_BUCKET.get())
                && MilkingParlor.milkFrom(camel, 2).is(Camels.CAMEL_MILK_BOTTLE.get()), "it milks camel milk into buckets and bottles");

        // A graze at a Feeding Trough brings the milk back.
        BlockPos troughPos = new BlockPos(4, 1, 4);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setFeed(10);
        Animal fed = trough.feedOne(level, helper.getBounds());
        helper.assertTrue(fed == camel && Camels.hasMilk(camel), "a milked camel grazes at the trough and has milk again");
        trough.setFeed(0);
        helper.setBlock(troughPos, Blocks.AIR);
        MilkingParlor.rest(camel);
        helper.assertTrue(!Camels.hasMilk(camel) && !MilkingParlor.isResting(camel), "the machine milking it leaves it without milk");

        // Camel milk is milk to recipes and drinks, but it won't churn into butter.
        ItemStack bucket = new ItemStack(Camels.CAMEL_MILK_BUCKET.get());
        ItemStack bottle = new ItemStack(Camels.CAMEL_MILK_BOTTLE.get());
        helper.assertTrue(bucket.is(Tags.Items.BUCKETS_MILK) && bucket.is(ModTags.Items.MILK) && bottle.is(Camels.CAMEL_MILK),
                "camel milk works where milk does");
        helper.assertTrue(level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(bucket), level).isEmpty(),
                "camel milk doesn't churn");
        helper.assertTrue(level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(new ItemStack(Items.MILK_BUCKET)),
                level).isPresent(), "cow's milk still does");
        ItemStack bottles = craft(helper, Arrays.asList(bucket, new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE),
                new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(bottles.is(Camels.CAMEL_MILK_BOTTLE.get()) && bottles.getCount() == MilkingParlor.BOTTLES_PER_BUCKET,
                "a bucket of camel milk pours into four bottles, got " + bottles);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void camelMilkSoursIntoShubatInTheCrock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BLOCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(BLOCK);
        ItemStack milk = new ItemStack(Camels.CAMEL_MILK_BOTTLE.get(), 4);
        Optional<FermentingRecipe> wild = crock.recipeFor(milk, ItemStack.EMPTY);
        helper.assertTrue(wild.isPresent() && wild.get().result().is(Camels.SHUBAT.get()), "bottles of camel milk sour into Shubat");
        Optional<FermentingRecipe> cultured = crock.recipeFor(milk, new ItemStack(Camels.SHUBAT.get()));
        helper.assertTrue(cultured.isPresent() && cultured.get().result().is(Camels.SHUBAT.get()) && cultured.get().culture(),
                "a bottle of Shubat kept back starts the next batch, and stays in the crock");
        helper.assertTrue(cultured.get().time() * 4 == wild.get().time(), "four times as fast: " + cultured.get().time()
                + " against " + wild.get().time());

        // Fizzy and sour: it fills you up and settles Hunger and Poison, and the bottle comes back.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        ItemStack left = new ItemStack(Camels.SHUBAT.get()).finishUsingItem(level, player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "Shubat gives its bottle back, left " + left);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER) || player.hasEffect(MobEffects.POISON), "Shubat settles Hunger and Poison");
        helper.setBlock(BLOCK, Blocks.AIR);
        helper.succeed();
    }

    // ---- hair

    @GameTest(template = "empty", skyAccess = true)
    public static void shearingACamelGivesSoftCamelHair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Camel camel = camel(helper);
        helper.assertTrue(camel instanceof IShearable && Camels.canShear(camel), "a grown camel can be shorn");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(camel, InteractionHand.MAIN_HAND);
        AABB around = camel.getBoundingBox().inflate(3.0);
        int hair = count(helper, around, Camels.CAMEL_HAIR.get());
        helper.assertTrue(hair >= Camels.MIN_HAIR && hair <= Camels.MIN_HAIR + Camels.EXTRA_HAIR + 1,
                "shears on a camel give one to three Camel Hair (more if it's happy), got " + hair);
        helper.assertTrue(Camels.looksShorn(camel) && !Camels.canShear(camel) && player.getMainHandItem().getDamageValue() == 1,
                "the camel is shorn and the shears worn");
        helper.assertTrue(Camels.ticksUntilHair(camel) == Config.CAMEL_HAIR_REGROW_TIME.get(), "until its hair grows back");
        player.interactOn(camel, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1 && count(helper, around, Camels.CAMEL_HAIR.get()) == hair,
                "shears do nothing to a shorn camel");
        helper.assertTrue(player.getVehicle() == null, "and shears in hand don't climb on it");

        Camel calf = helper.spawnWithNoFreeWill(EntityType.CAMEL, new BlockPos(0, 1, 0));
        calf.setAge(-24000);
        helper.assertFalse(Camels.canShear(calf) || Camels.looksShorn(calf), "a calf has no hair to shear yet");
        if (Config.ANIMAL_CARE.get() && Config.ANIMAL_SICKNESS.get()) {
            Camel sick = helper.spawnWithNoFreeWill(EntityType.CAMEL, new BlockPos(4, 1, 0));
            AnimalCare.setSick(sick, true);
            helper.assertFalse(Camels.canShear(sick), "a sick camel isn't shorn");
            sick.discard();
        }

        // A graze grows the hair back at once.
        Camels.graze(camel);
        helper.assertTrue(Camels.canShear(camel) && !Camels.looksShorn(camel), "grazing grows its hair back");
        cleanUp(helper);
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void theShearingStationShearsCamels(GameTestHelper helper) {
        helper.setBlock(BLOCK, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(BLOCK);
        station.putShears(new ItemStack(Items.SHEARS));
        Camel camel = camel(helper);
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == camel && Camels.looksShorn(camel),
                "the station shears the camel");
        helper.assertTrue(!station.wool().isEmpty() && station.wool().stream().allMatch(stack -> stack.is(Camels.CAMEL_HAIR.get())),
                "Camel Hair lands in its bin, got " + station.wool());
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "a shorn camel has nothing more to give");
        station.takeShears();
        station.takeWool();
        helper.setBlock(BLOCK, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void camelHairSpinsIntoSoftYarnThatLastsTwiceAsLong(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack hair = new ItemStack(Camels.CAMEL_HAIR.get(), 2);
        var spun = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), new SingleRecipeInput(hair), level);
        helper.assertTrue(spun.isPresent(), "Camel Hair spins on the Spinning Wheel");
        ItemStack yarn = spun.get().value().assemble(new SingleRecipeInput(hair), level.registryAccess());
        helper.assertTrue(yarn.is(Knitting.CAMEL_YARN.get()) && yarn.getCount() == 2 && yarn.is(Knitting.YARN),
                "two Camel Hair spin into two Camel Yarn, got " + yarn);
        helper.assertTrue(YarnKind.of(yarn) == YarnKind.CAMEL, "it's camel yarn");

        // A camel sweater: one warmer than a wool one (2 + 1), and it lasts twice as long.
        ItemStack c = new ItemStack(Knitting.CAMEL_YARN.get());
        ItemStack w = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack camelSweater = craft(helper, Arrays.asList(c, n, c, c, c, c, c, c, c));
        ItemStack woolSweater = craft(helper, Arrays.asList(w, n, w, w, w, w, w, w, w));
        helper.assertTrue(camelSweater.is(Knitting.SWEATER.get()) && camelSweater.get(Knitting.KNIT_YARN.get()) == YarnKind.CAMEL,
                "camel yarn knits a camel sweater, got " + camelSweater);
        helper.assertTrue(ColdWeather.warmthOf(camelSweater) == ColdWeather.warmthOf(woolSweater) + 1,
                "a camel sweater is one warmer than a wool one: " + ColdWeather.warmthOf(camelSweater));
        helper.assertTrue(camelSweater.getMaxDamage() == woolSweater.getMaxDamage() * 2,
                "a camel sweater lasts twice as long: " + camelSweater.getMaxDamage() + " against " + woolSweater.getMaxDamage());

        // Four hairs make a block of brown wool (or the colour they were dyed); two weave a Woolen Cloth.
        ItemStack brown = craft(helper, new ArrayList<>(Collections.nCopies(4, new ItemStack(Camels.CAMEL_HAIR.get()))));
        helper.assertTrue(brown.is(Items.BROWN_WOOL), "four natural Camel Hair make brown wool, got " + brown);
        ItemStack blue = craft(helper, new ArrayList<>(Collections.nCopies(4, Dyeing.dyed(new ItemStack(Camels.CAMEL_HAIR.get()), DyeColor.BLUE))));
        helper.assertTrue(blue.is(Items.BLUE_WOOL), "four blue Camel Hair make blue wool, got " + blue);
        helper.assertTrue(new ItemStack(Camels.CAMEL_HAIR.get()).is(Dyeing.VAT_DYEABLE), "Camel Hair takes dye in the Dye Vat");
        var woven = level.getRecipeManager().getRecipeFor(Textiles.WEAVING_TYPE.get(), new SingleRecipeInput(hair), level);
        helper.assertTrue(woven.isPresent() && woven.get().value().assemble(new SingleRecipeInput(hair), level.registryAccess())
                .is(Textiles.WOOLEN_CLOTH.get()), "Camel Hair weaves into Woolen Cloth");
        helper.succeed();
    }

    // ---- packs, shedding and care

    @GameTest(template = "empty", skyAccess = true)
    public static void aCamelCarriesSaddlebagsAndShedsHairWhereItsWarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Camel camel = camel(helper);
        helper.assertTrue(PackAnimals.isPackAnimal(camel) && PackAnimals.whyNoBags(camel) == null, "a camel can carry saddlebags");
        helper.assertTrue(PackAnimals.putOn(camel, new ItemStack(PackAnimals.SADDLEBAGS_ITEM.get())) && PackAnimals.hasBags(camel),
                "the bags go on");
        IItemHandler handler = camel.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, null);
        helper.assertTrue(handler != null && handler.getSlots() == PackAnimals.BAG_SLOTS, "a hopper reaches the bags' 18 slots");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.POTATO, 16), false).isEmpty(), "and fills them");
        ItemStack off = PackAnimals.takeOff(camel);
        helper.assertTrue(off.is(PackAnimals.SADDLEBAGS_ITEM.get()) && !PackAnimals.hasBags(camel), "the bags come off, packed");
        helper.assertTrue(new ItemStack(Camels.CAMEL_HAIR.get()).is(PackAnimals.PICKUP), "a led camel picks up tufts of its hair");

        // It sheds tufts of hair where it's warm, but not in the snow, and not once it's shorn.
        helper.assertTrue(Camels.shedChance() > 0.0, "camels shed now and then");
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertTrue(Camels.canShed(level, camel), "a camel sheds in the desert"));
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> helper.assertFalse(Camels.canShed(level, camel),
                "but keeps its coat in the snow"));
        ItemEntity tuft = Camels.shed(level, camel);
        helper.assertTrue(tuft.getItem().is(Camels.CAMEL_HAIR.get()) && tuft.getItem().getCount() >= 1, "a shed tuft is Camel Hair");
        Camels.shear(camel, null);
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertFalse(Camels.canShed(level, camel),
                "a shorn camel has nothing to shed"));
        cleanUp(helper);
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void camelsLoveTheHeatAndEatCactusByHand(GameTestHelper helper) {
        if (!AnimalCare.enabled()) {
            helper.succeed(); // animal care is off in this world
            return;
        }
        ServerLevel level = helper.getLevel();
        Camel camel = camel(helper);
        helper.assertTrue(AnimalCare.isCaredFor(camel), "animal care looks after camels");
        AnimalCare.setFullness(camel, 100.0F);
        float[] mood = new float[3];
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> mood[0] = AnimalCare.moodTarget(level, camel));
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> mood[1] = AnimalCare.moodTarget(level, camel));
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> mood[2] = AnimalCare.moodTarget(level, camel));
        helper.assertTrue(mood[1] > mood[0] && mood[2] < mood[0], "happier in the desert and glummer in the snow than on the plains: "
                + Arrays.toString(mood));

        // Cactus by hand: a snack, even for a camel that wouldn't eat it to breed.
        AnimalCare.setFullness(camel, 50.0F);
        camel.setAge(6000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CACTUS, 2));
        player.interactOn(camel, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the camel eats a cactus");
        helper.assertTrue(Math.abs(AnimalCare.state(camel).fullness() - (50.0F + AnimalCare.SNACK)) < 0.01F,
                "a cactus is a snack, fullness " + AnimalCare.state(camel).fullness());
        cleanUp(helper);
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void aCamelKeepsItsMilkingAndShearingThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Camel camel = camel(helper);
        Camels.milk(camel);
        Camels.shear(camel, null);
        long milkWait = Camels.ticksUntilMilk(camel);
        long hairWait = Camels.ticksUntilHair(camel);
        helper.assertTrue(milkWait > 0 && hairWait > 0, "the camel is milked and shorn");
        CompoundTag saved = camel.saveWithoutId(new CompoundTag());
        Camel loaded = EntityType.CAMEL.create(level);
        helper.assertTrue(loaded != null, "a camel can be made");
        loaded.load(saved);
        helper.assertTrue(Camels.ticksUntilMilk(loaded) == milkWait && Camels.ticksUntilHair(loaded) == hairWait,
                "when its milk and hair are back are kept");
        helper.assertTrue(new ItemStack(Camels.CAMEL_MILK_BUCKET.get()).is(Camels.CAMEL_MILK)
                && EntityType.CAMEL.is(MilkingParlor.MILKS) && EntityType.CAMEL.is(Shearing.SHEARS), "camels are milked and shorn by machine");
        helper.assertTrue(Yaks.climate(level, camel.blockPosition()) != null, "the climate is known where it stands");
        cleanUp(helper);
    }

    // --- Helpers

    private static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    private static int count(GameTestHelper helper, AABB around, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, entity -> entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
