package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.hutch.RabbitHutchBlock;
import io.github.reiko45.reikosfarming.hutch.RabbitHutchBlockEntity;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Rabbit Hutch, Rabbit Fur, and rabbits as farm animals.
 *
 * <p>They run on the 25 by 25 dog yard, in a batch of their own, with the hutch in the middle, so a hutch never takes in
 * another test's rabbits. Tests call {@link RabbitHutchBlockEntity#keepRabbits} and {@link RabbitHutchBlockEntity#shed}
 * themselves rather than wait for the hutch's own timers.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RabbitHutchTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "rabbit_hutch";
    private static final BlockPos HUTCH = new BlockPos(12, 1, 12);
    private static final java.util.function.Supplier<ResourceLocation> FUR_ID =
            () -> BuiltInRegistries.ITEM.getKey(RabbitHutches.RABBIT_FUR.get());

    private RabbitHutchTests() {
    }

    // ---- living at a hutch

    @GameTest(template = YARD, batch = BATCH)
    public static void rabbitsNearAHutchMoveInAndStayClose(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit near = rabbit(helper, HUTCH.east(2));
        Rabbit far = rabbit(helper, HUTCH.east(RabbitHutches.radius() + 4));
        List<Rabbit> residents = hutch.keepRabbits(helper.getLevel());
        BlockPos at = helper.absolutePos(HUTCH);

        helper.assertTrue(residents.contains(near) && !residents.contains(far), "only rabbits within reach move in");
        helper.assertTrue(at.equals(RabbitHutches.home(near)) && RabbitHutches.isKept(near), "the near rabbit should live at the hutch");
        helper.assertTrue(near.hasRestriction() && near.getRestrictCenter().equals(at) && near.getRestrictRadius() == RabbitHutches.radius(),
                "it should stay within reach of the hutch");
        helper.assertFalse(RabbitHutches.isKept(far), "the far rabbit stays wild");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aRabbitLivesAtOnlyOneHutch(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        BlockPos second = HUTCH.west(4);
        helper.setBlock(second, RabbitHutches.RABBIT_HUTCH.get());
        RabbitHutchBlockEntity other = (RabbitHutchBlockEntity) helper.getBlockEntity(second);
        Rabbit rabbit = rabbit(helper, HUTCH.west(2));
        hutch.keepRabbits(helper.getLevel());
        List<Rabbit> theirs = other.keepRabbits(helper.getLevel());
        helper.assertTrue(theirs.isEmpty(), "a rabbit that lives at one hutch shouldn't move to the next");
        helper.assertTrue(helper.absolutePos(HUTCH).equals(RabbitHutches.home(rabbit)), "it should stay at its own");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rabbitsLeaveWhenTheirHutchIsBroken(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit rabbit = rabbit(helper, HUTCH.east(2));
        hutch.keepRabbits(helper.getLevel());
        hutch.shed(helper.getLevel(), List.of(rabbit));
        helper.setBlock(HUTCH, Blocks.AIR);
        helper.assertFalse(RabbitHutches.isKept(rabbit), "with the hutch gone the rabbit is wild again");
        helper.assertFalse(rabbit.hasRestriction(), "and free to wander");
        if (AnimalCare.produce(rabbit) != AnimalCare.Produce.NONE) {
            helper.assertItemEntityCountIs(RabbitHutches.RABBIT_FUR.get(), HUTCH, 2.0, 1);
        }
        helper.succeed();
    }

    // ---- fur

    @GameTest(template = YARD, batch = BATCH)
    public static void hutchRabbitsShedFurIntoTheHutch(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit one = rabbit(helper, HUTCH.east(2));
        Rabbit two = rabbit(helper, HUTCH.west(2));
        Rabbit kit = rabbit(helper, HUTCH.north(2));
        kit.setBaby(true);
        careFor(one, 80.0F, 60.0F);
        careFor(two, 80.0F, 60.0F);
        int added = hutch.shed(helper.getLevel(), hutch.keepRabbits(helper.getLevel()));

        helper.assertTrue(added == 2 && hutch.furCount() == 2, "two content grown rabbits shed a fur each, the kit none; got " + added);
        helper.assertTrue(helper.getBlockState(HUTCH).getValue(RabbitHutchBlock.FUR), "the fur should show in the straw");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void happyRabbitsShedMoreAndSickOnesNone(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit happy = rabbit(helper, HUTCH.east(2));
        careFor(happy, 90.0F, 95.0F);
        int best = hutch.shed(helper.getLevel(), List.of(happy));
        hutch.takeAll();
        Rabbit sick = rabbit(helper, HUTCH.west(2));
        careFor(sick, 90.0F, 60.0F);
        AnimalCare.setSick(sick, true);
        int none = hutch.shed(helper.getLevel(), List.of(sick));

        helper.assertTrue(best == 2, "a very happy rabbit sheds two fur, got " + best);
        if (Config.ANIMAL_SICKNESS.get()) {
            helper.assertTrue(none == 0, "a sick rabbit sheds none, got " + none);
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void onlySoManyRabbitsFitInAHutch(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        int limit = RabbitHutches.rabbitsPerHutch();
        for (int i = 0; i < limit + 2; i++) {
            Rabbit rabbit = rabbit(helper, new BlockPos(9 + i % 7, 1, 10 + i / 7 * 4));
            careFor(rabbit, 80.0F, 60.0F);
        }
        List<Rabbit> residents = hutch.keepRabbits(helper.getLevel());
        int added = hutch.shed(helper.getLevel(), residents);
        helper.assertTrue(residents.size() == limit + 2, "all the rabbits nearby should live there, got " + residents.size());
        helper.assertTrue(added == limit, "only " + limit + " leave fur in one hutch, got " + added);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void anEmptyHandOrAHopperTakesTheFur(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        List<Rabbit> rabbits = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Rabbit rabbit = rabbit(helper, HUTCH.offset(i - 1, 0, 2));
            careFor(rabbit, 80.0F, 60.0F);
            rabbits.add(rabbit);
        }
        hutch.keepRabbits(helper.getLevel());
        hutch.shed(helper.getLevel(), rabbits);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HUTCH), Direction.DOWN);
        helper.assertTrue(handler != null, "hoppers should reach the hutch's fur");
        ItemStack out = handler.extractItem(0, 1, false);
        helper.assertTrue(out.is(RabbitHutches.RABBIT_FUR.get()), "a hopper should take fur out, got " + out);
        helper.assertTrue(handler.insertItem(1, new ItemStack(RabbitHutches.RABBIT_FUR.get()), false).getCount() == 1, "nothing goes in by hopper");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(HUTCH);
        helper.getBlockState(HUTCH).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        int held = player.getInventory().countItem(RabbitHutches.RABBIT_FUR.get());
        helper.assertTrue(held == 2 && hutch.furCount() == 0, "an empty hand should collect the rest, got " + held);
        helper.assertFalse(helper.getBlockState(HUTCH).getValue(RabbitHutchBlock.FUR), "the straw should be empty again");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void brushingARabbitGivesFur(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        Rabbit rabbit = rabbit(helper, HUTCH);
        careFor(rabbit, 80.0F, 60.0F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        player.interactOn(rabbit, InteractionHand.MAIN_HAND);
        helper.assertTrue(AnimalCare.brushedToday(rabbit), "the rabbit should be brushed");
        helper.assertItemEntityPresent(RabbitHutches.RABBIT_FUR.get(), HUTCH, 2.0);
        if (FarmLedger.enabled()) {
            helper.assertValueEqual(FarmLedger.of(player).total(Kind.GOODS, FUR_ID.get()), 1L, "the brushed fur should go in the player's Farm Ledger");
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void shedFurGoesInTheNearestFarmersLedger(GameTestHelper helper) {
        if (!FarmLedger.enabled() || Config.FARM_LEDGER_RANGE.get() < 4) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit rabbit = rabbit(helper, HUTCH.east(2));
        careFor(rabbit, 80.0F, 60.0F);
        hutch.keepRabbits(level);
        FakePlayer farmer = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "hutch-farmer"));
        Vec3 at = helper.absoluteVec(Vec3.atCenterOf(HUTCH.south(2)));
        farmer.moveTo(at.x, at.y, at.z);
        FarmLedger.of(farmer).clear();
        level.players().add(farmer);
        int added;
        try {
            added = hutch.shed(level, hutch.residents(level));
        } finally {
            level.players().remove(farmer); // out again before anything's checked, so it's never left there
        }
        helper.assertTrue(added > 0, "the rabbit should shed some fur");
        helper.assertValueEqual(FarmLedger.of(farmer).total(Kind.GOODS, FUR_ID.get()), (long) added,
                "fur shed by itself should go in the nearest farmer's Farm Ledger");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rabbitFurFeltsIntoWoolAndWeavesIntoCloth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(4, ItemStack.EMPTY);
        for (int i = 0; i < 4; i++) {
            grid.set(i, new ItemStack(RabbitHutches.RABBIT_FUR.get()));
        }
        CraftingInput input = CraftingInput.of(2, 2, grid);
        ItemStack wool = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(wool.is(Items.WHITE_WOOL), "four fur should felt into white wool, got " + wool);

        SingleRecipeInput fur = new SingleRecipeInput(new ItemStack(RabbitHutches.RABBIT_FUR.get()));
        ItemStack cloth = level.getRecipeManager().getRecipeFor(Textiles.WEAVING_TYPE.get(), fur, level)
                .map(recipe -> recipe.value().assemble(fur, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(cloth.is(Textiles.WOOLEN_CLOTH.get()), "fur should weave into Woolen Cloth, got " + cloth);
        helper.succeed();
    }

    // ---- rabbits as farm animals

    @GameTest(template = YARD, batch = BATCH)
    public static void aHutchCheersItsRabbitsUp(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit kept = rabbit(helper, HUTCH.east(2));
        Rabbit wild = rabbit(helper, new BlockPos(22, 1, 22));
        hutch.keepRabbits(helper.getLevel());
        careFor(kept, 80.0F, 60.0F);
        careFor(wild, 80.0F, 60.0F);
        float keptMood = AnimalCare.moodTarget(helper.getLevel(), kept);
        float wildMood = AnimalCare.moodTarget(helper.getLevel(), wild);
        helper.assertTrue(AnimalCare.isCaredFor(kept), "rabbits are farm animals now");
        helper.assertTrue(keptMood > wildMood, "a rabbit with a hutch should be happier: " + keptMood + " vs " + wildMood);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void veryHappyRabbitsGiveMoreMeatAndHide(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        Rabbit rabbit = rabbit(helper, HUTCH);
        careFor(rabbit, 90.0F, 95.0F);
        rabbit.kill();
        AABB around = new AABB(helper.absolutePos(HUTCH)).inflate(3);
        int meat = 0;
        int hide = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
            if (item.getItem().is(Items.RABBIT) || item.getItem().is(Items.COOKED_RABBIT)) {
                meat += item.getItem().getCount();
            } else if (item.getItem().is(Items.RABBIT_HIDE)) {
                hide += item.getItem().getCount();
            }
            item.discard();
        }
        helper.assertTrue(meat >= 1 && hide >= 1, "a very happy rabbit always gives at least one meat and one hide, got "
                + meat + " meat and " + hide + " hide");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void happyHutchRabbitsHaveTwinsThatLiveThereToo(GameTestHelper helper) {
        RabbitHutchBlockEntity hutch = hutch(helper);
        Rabbit mother = rabbit(helper, HUTCH.east(2));
        Rabbit father = rabbit(helper, HUTCH.east(3));
        hutch.keepRabbits(helper.getLevel());
        careFor(mother, 90.0F, 95.0F);
        careFor(father, 90.0F, 95.0F);
        mother.spawnChildFromBreeding(helper.getLevel(), father);
        List<Rabbit> kits = helper.getLevel().getEntitiesOfClass(Rabbit.class, new AABB(helper.absolutePos(HUTCH)).inflate(8), Rabbit::isBaby);
        boolean allHome = kits.stream().allMatch(kit -> helper.absolutePos(HUTCH).equals(RabbitHutches.home(kit)));
        int expected = Config.ANIMAL_CARE.get() ? 2 : 1;
        helper.assertTrue(kits.size() == expected, "very happy hutch rabbits should have " + expected + " kits, got " + kits.size());
        helper.assertTrue(allHome, "the kits should live at their parents' hutch");
        helper.succeed();
    }

    // ---- helpers

    private static RabbitHutchBlockEntity hutch(GameTestHelper helper) {
        for (int x = 0; x < 25; x++) {
            for (int z = 0; z < 25; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        helper.setBlock(HUTCH, RabbitHutches.RABBIT_HUTCH.get());
        return (RabbitHutchBlockEntity) helper.getBlockEntity(HUTCH);
    }

    private static Rabbit rabbit(GameTestHelper helper, BlockPos pos) {
        Rabbit rabbit = helper.spawnWithNoFreeWill(EntityType.RABBIT, pos);
        rabbit.setVariant(Rabbit.Variant.BROWN);
        return rabbit;
    }

    /** Sets how full and how happy {@code rabbit} is, when animal care is on. */
    private static void careFor(Rabbit rabbit, float fullness, float mood) {
        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(rabbit, fullness);
            AnimalCare.setMood(rabbit, mood);
        }
    }
}
