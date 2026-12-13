package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import io.github.reiko45.reikosfarming.textiles.LoomCloth;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlock;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for llama fiber: shearing llamas by hand and with a Shearing Station, the fiber's colour, the fleece growing back,
 * animal care, the Farm Ledger, and what the fiber makes on the Weaving Loom, in the Dye Vat and in the crafting grid.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LlamaFiberTests {
    private static final BlockPos LLAMA = new BlockPos(1, 1, 1);
    private static final BlockPos SPOT = new BlockPos(3, 1, 3);

    private LlamaFiberTests() {
    }

    @GameTest(template = "empty")
    public static void shearsOnAWildLlamaGiveFiberInItsColour(GameTestHelper helper) {
        Llama llama = llama(helper, Llama.Variant.BROWN);
        Player player = playerWith(helper, new ItemStack(Items.SHEARS));

        player.interactOn(llama, InteractionHand.MAIN_HAND);

        List<ItemStack> fiber = drops(helper);
        int count = fiber.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(!fiber.isEmpty() && fiber.stream().allMatch(stack -> stack.is(LlamaFleece.LLAMA_FIBER.get())
                        && Dyeing.colorOf(stack) == DyeColor.BROWN),
                "a brown llama should give brown Llama Fiber, got " + fiber);
        helper.assertTrue(count >= LlamaFleece.MIN_FIBER && count <= LlamaFleece.MIN_FIBER + LlamaFleece.EXTRA_FIBER,
                "2 to 4 fiber, got " + count);
        helper.assertTrue(LlamaFleece.looksShorn(llama), "the llama should be shorn");
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "shearing should wear the shears");
        helper.assertFalse(llama.isTamed(), "and nothing else happens to a wild llama");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void creamAndWhiteLlamasGiveNaturalFiberAndGreyOnesGrey(GameTestHelper helper) {
        for (Llama.Variant variant : Llama.Variant.values()) {
            Llama llama = llama(helper, variant);
            List<ItemStack> fiber = ((IShearable) llama).onSheared(null, new ItemStack(Items.SHEARS), helper.getLevel(), llama.blockPosition());
            DyeColor expected = switch (variant) {
                case BROWN -> DyeColor.BROWN;
                case GRAY -> DyeColor.GRAY;
                default -> null;
            };
            helper.assertTrue(fiber.size() == 1 && Dyeing.colorOf(fiber.getFirst()) == expected,
                    "a " + variant.getSerializedName() + " llama should give " + (expected == null ? "natural" : expected.getName())
                            + " fiber, got " + fiber);
            llama.discard();
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aShornLlamaGrowsItsFleeceBackWithHay(GameTestHelper helper) {
        Llama llama = llama(helper, Llama.Variant.CREAMY);
        Player player = playerWith(helper, new ItemStack(Items.SHEARS));
        player.interactOn(llama, InteractionHand.MAIN_HAND);
        int first = drops(helper).stream().mapToInt(ItemStack::getCount).sum();

        helper.assertValueEqual(LlamaFleece.ticksUntilFleece(llama), (long) Config.LLAMA_FLEECE_REGROW_TIME.get(),
                "the fleece should grow back by itself in llamaFleeceRegrowTime");
        player.interactOn(llama, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(drops(helper).stream().mapToInt(ItemStack::getCount).sum(), first, "a shorn llama gives no more fiber");
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "and the shears aren't worn for nothing");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HAY_BLOCK, 2));
        player.interactOn(llama, InteractionHand.MAIN_HAND);
        helper.assertTrue(LlamaFleece.hasFleece(llama), "a hay bale should grow its fleece back");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "one hay bale should be eaten");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aTroughGrowsAShornLlamasFleeceBack(GameTestHelper helper) {
        helper.setBlock(SPOT, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(SPOT);
        trough.setFeed(10);
        Llama llama = llama(helper, Llama.Variant.WHITE);
        AnimalCare.setFullness(llama, 100.0F);

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null, "a full llama with its fleece needs nothing");
        LlamaFleece.shear(llama, null);
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == llama, "the trough lets the shorn llama graze");
        helper.assertTrue(LlamaFleece.hasFleece(llama), "grazing grows its fleece back");
        trough.setFeed(0);
        helper.setBlock(SPOT, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theShearingStationShearsLlamas(GameTestHelper helper) {
        helper.setBlock(SPOT, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(SPOT);
        station.putShears(new ItemStack(Items.SHEARS));
        Llama llama = llama(helper, Llama.Variant.GRAY);

        LivingEntity sheared = station.shearOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(sheared == llama && LlamaFleece.looksShorn(llama), "the station should shear the llama");
        helper.assertTrue(station.wool().stream().allMatch(stack -> stack.is(LlamaFleece.LLAMA_FIBER.get())
                && Dyeing.colorOf(stack) == DyeColor.GRAY) && station.woolCount() >= LlamaFleece.MIN_FIBER,
                "grey fiber should land in its bin, got " + station.wool());
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "a shorn llama has nothing more to give");
        station.takeShears();
        station.takeWool();
        helper.setBlock(SPOT, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void babiesAndSickLlamasAreNotShorn(GameTestHelper helper) {
        Llama baby = llama(helper, Llama.Variant.CREAMY);
        baby.setAge(AgeableMob.BABY_START_AGE);
        Llama sick = helper.spawnWithNoFreeWill(EntityType.LLAMA, SPOT);
        AnimalCare.setSick(sick, true);

        helper.assertFalse(LlamaFleece.canShear(baby), "a baby llama has no fleece to shear yet");
        helper.assertFalse(LlamaFleece.canShear(sick), "a sick llama grows no fleece to shear");
        Player player = playerWith(helper, new ItemStack(Items.SHEARS));
        player.interactOn(sick, InteractionHand.MAIN_HAND);
        helper.assertTrue(drops(helper).isEmpty(), "shearing a sick llama gives nothing");

        AnimalCare.cure(sick);
        helper.assertTrue(LlamaFleece.canShear(sick), "once it's well it can be shorn");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void veryHappyLlamasGiveMoreFiber(GameTestHelper helper) {
        Llama llama = llama(helper, Llama.Variant.CREAMY);
        AnimalCare.setFullness(llama, 100.0F);
        AnimalCare.setMood(llama, 100.0F);

        List<ItemStack> fiber = LlamaFleece.shear(llama, null);

        int count = fiber.getFirst().getCount();
        helper.assertTrue(count >= LlamaFleece.MIN_FIBER + 2, "a very happy llama gives two more fiber, got " + count);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void llamasAreFarmAnimalsThatEatByHand(GameTestHelper helper) {
        Llama llama = llama(helper, Llama.Variant.CREAMY);
        helper.assertTrue(AnimalCare.isCaredFor(llama), "llamas should be farm animals for animal care");
        llama.setTamed(true);
        AnimalCare.setFullness(llama, 20.0F);
        Player player = playerWith(helper, new ItemStack(Items.WHEAT, 2));

        player.interactOn(llama, InteractionHand.MAIN_HAND);

        helper.assertTrue(AnimalCare.state(llama).fullness() >= 20.0F + AnimalCare.SNACK - 1.0F,
                "a hungry tame llama should eat wheat as a snack, now " + AnimalCare.state(llama).fullness());
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "one wheat should be eaten");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void shearingGoesInTheShearersLedger(GameTestHelper helper) {
        Llama llama = llama(helper, Llama.Variant.WHITE);
        Player player = playerWith(helper, new ItemStack(Items.SHEARS));
        FarmLedger.of(player).clear();

        player.interactOn(llama, InteractionHand.MAIN_HAND);

        int count = drops(helper).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.GOODS, BuiltInRegistries.ITEM.getKey(LlamaFleece.LLAMA_FIBER.get())),
                (long) count, "the fiber should go in the shearer's Farm Ledger");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theLoomWeavesFiberIntoLlamaClothOfItsColour(GameTestHelper helper) {
        helper.setBlock(SPOT, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = helper.getBlockEntity(SPOT);
        ItemStack brown = Dyeing.dyed(new ItemStack(LlamaFleece.LLAMA_FIBER.get(), 4), DyeColor.BROWN);

        helper.assertTrue(loom.canWeave(brown), "the loom should take Llama Fiber");
        loom.addFiber(brown);
        for (int pass = 0; pass < loom.passesNeeded(); pass++) {
            loom.pass();
        }
        ItemStack cloth = loom.getCloth();
        helper.assertTrue(cloth.is(LlamaFleece.LLAMA_CLOTH.get()) && Dyeing.colorOf(cloth) == DyeColor.BROWN,
                "two brown fiber should weave into brown Llama Cloth, got " + cloth);
        helper.assertValueEqual(loom.getFiber().getCount(), 4 - LlamaFleece.FIBER_PER_CLOTH, "two fiber should be used");
        helper.assertTrue(LoomCloth.of(cloth) == LoomCloth.LLAMA, "the loom shows llama cloth on its warp");
        helper.assertTrue(helper.getBlockState(SPOT).getValue(WeavingLoomBlock.CLOTH) == LoomCloth.LLAMA
                        || helper.getBlockState(SPOT).getValue(WeavingLoomBlock.CLOTH) == LoomCloth.NONE,
                "the loom's look should be llama cloth (or bare once it's done)");
        loom.takeAll();
        helper.setBlock(SPOT, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theDyeVatDyesFiberAndClothAndFourFiberMakeWool(GameTestHelper helper) {
        helper.assertTrue(Dyeing.isDyeable(new ItemStack(LlamaFleece.LLAMA_FIBER.get())), "the Dye Vat should dye Llama Fiber");
        helper.assertTrue(Dyeing.isDyeable(new ItemStack(LlamaFleece.LLAMA_CLOTH.get())), "and Llama Cloth");
        helper.assertTrue(new ItemStack(LlamaFleece.LLAMA_CLOTH.get()).is(Textiles.CLOTH_TAG), "Llama Cloth is cloth");

        ItemStack white = craft(helper, new ArrayList<>(Collections.nCopies(4, new ItemStack(LlamaFleece.LLAMA_FIBER.get()))));
        helper.assertTrue(white.is(Items.WHITE_WOOL), "four natural fiber make white wool, got " + white);
        ItemStack fiber = Dyeing.dyed(new ItemStack(LlamaFleece.LLAMA_FIBER.get()), DyeColor.BROWN);
        ItemStack brown = craft(helper, new ArrayList<>(Collections.nCopies(4, fiber)));
        helper.assertTrue(brown.is(Items.BROWN_WOOL), "four brown fiber make brown wool, got " + brown);
        ItemStack blueCloth = Dyeing.dyed(new ItemStack(LlamaFleece.LLAMA_CLOTH.get()), DyeColor.BLUE);
        List<ItemStack> banner = new ArrayList<>(Collections.nCopies(6, blueCloth));
        banner.add(ItemStack.EMPTY);
        banner.add(new ItemStack(Items.STICK));
        ItemStack made = craft(helper, banner);
        helper.assertTrue(made.is(Items.BLUE_BANNER), "dyed Llama Cloth makes a banner like wool, got " + made);
        helper.succeed();
    }

    // --- helpers

    private static Llama llama(GameTestHelper helper, Llama.Variant variant) {
        Llama llama = helper.spawnWithNoFreeWill(EntityType.LLAMA, LLAMA);
        llama.setVariant(variant);
        return llama;
    }

    private static Player playerWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** The items lying in the test's area. */
    private static List<ItemStack> drops(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem).toList();
    }

    /** What the crafting grid makes of {@code items} laid out in a 3x3 grid, or empty. */
    private static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, items);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
