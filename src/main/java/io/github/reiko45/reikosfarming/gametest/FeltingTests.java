package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.felt.FeltClothingItem;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.felt.FeltingTableBlock;
import io.github.reiko45.reikosfarming.felt.FeltingTableBlockEntity;
import io.github.reiko45.reikosfarming.felt.SaddlePads;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for wool felting: the Felting Table, felt goods and what they do, and the Saddle Pad. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FeltingTests {
    private static final BlockPos TABLE = new BlockPos(1, 1, 1);

    private FeltingTests() {
    }

    private static FeltingTableBlockEntity placeTable(GameTestHelper helper) {
        helper.setBlock(TABLE, Felting.FELTING_TABLE.get());
        return helper.getBlockEntity(TABLE);
    }

    @GameTest(template = "empty")
    public static void woolOnAWetTableRollsIntoFeltOfItsColour(GameTestHelper helper) {
        FeltingTableBlockEntity table = placeTable(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_WOOL, 2));
        helper.useBlock(TABLE, player);
        helper.assertTrue(table.getFiber().is(Items.BLUE_WOOL) && table.getFiber().getCount() == 2, "the wool goes on the mat");
        helper.assertTrue(table.problem() == FeltingTableBlockEntity.Problem.DRY, "dry wool won't felt, " + table.problem());

        // Rolling it dry does nothing.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TABLE, player);
        helper.assertTrue(table.handTurnsDone() == 0 && table.getFelt().isEmpty(), "rolling dry wool does nothing");

        // A water bucket wets four batches, and the mat shows it.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(TABLE, player);
        helper.assertTrue(table.getWater() == FeltingTableBlockEntity.CAPACITY && player.getMainHandItem().is(Items.BUCKET),
                "the water goes on and the bucket comes back");
        helper.assertTrue(helper.getBlockState(TABLE).getValue(FeltingTableBlock.WET), "the mat looks wet");

        // Rolled by hand, a batch felts on the last roll.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int rolls = table.handTurns();
        for (int roll = 1; roll < rolls; roll++) {
            helper.useBlock(TABLE, player);
            helper.assertTrue(table.getFelt().isEmpty(), "no felt before the last roll, roll " + roll);
        }
        helper.useBlock(TABLE, player);
        ItemStack felt = table.getFelt();
        helper.assertTrue(felt.is(Felting.WOOL_FELT.get()) && felt.getCount() == 2, "a block of wool felts into two Wool Felt, got " + felt);
        helper.assertTrue(Dyeing.colorOf(felt) == DyeColor.BLUE, "blue wool makes blue felt");
        helper.assertTrue(table.getFiber().getCount() == 1, "one wool used");
        helper.assertTrue(table.getWater() == FeltingTableBlockEntity.CAPACITY - FeltingTableBlockEntity.WATER_PER_BATCH,
                "a batch soaks up a bottle's worth, left " + table.getWater());

        // An empty hand takes the felt.
        helper.useBlock(TABLE, player);
        helper.assertTrue(table.getFelt().isEmpty() && player.getInventory().countItem(Felting.WOOL_FELT.get()) == 2,
                "the felt comes off into the player's inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fiberFeltsTwoAtATimeAndHoppersAndPipesWorkTheTable(GameTestHelper helper) {
        FeltingTableBlockEntity table = placeTable(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(TABLE);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        IFluidHandler water = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(items != null && water != null, "the table takes items and water from automation");

        helper.assertTrue(items.insertItem(FeltingTableBlockEntity.FIBER, new ItemStack(Items.DIRT), false).getCount() == 1,
                "dirt doesn't felt");
        items.insertItem(FeltingTableBlockEntity.FIBER, new ItemStack(LlamaFleece.LLAMA_FIBER.get()), false);
        helper.assertTrue(table.problem() == FeltingTableBlockEntity.Problem.NOT_ENOUGH, "one Llama Fiber isn't enough, " + table.problem());
        items.insertItem(FeltingTableBlockEntity.FIBER, new ItemStack(LlamaFleece.LLAMA_FIBER.get(), 3), false);
        helper.assertTrue(water.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE) == 250, "a pipe wets it");
        helper.assertTrue(water.fill(new FluidStack(Fluids.LAVA, 250), IFluidHandler.FluidAction.EXECUTE) == 0, "but not with lava");
        helper.assertTrue(table.problem() == FeltingTableBlockEntity.Problem.NONE, "ready to felt, " + table.problem());

        // Mill power works a batch in feltingTableTime ticks.
        table.turn(table.handTurn() * table.handTurns());
        ItemStack felt = items.extractItem(FeltingTableBlockEntity.FELT, 64, false);
        helper.assertTrue(felt.is(Felting.LLAMA_FELT.get()) && felt.getCount() == 1, "two Llama Fiber felt into one Llama Felt, got " + felt);
        helper.assertTrue(items.extractItem(FeltingTableBlockEntity.FIBER, 64, false).isEmpty(), "hoppers can't take the fiber");
        helper.assertTrue(table.problem() == FeltingTableBlockEntity.Problem.DRY, "the water is used up");

        // A water bottle wets one more batch.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        helper.useBlock(TABLE, player);
        helper.assertTrue(table.getWater() == FeltingTableBlockEntity.WATER_PER_BATCH && player.getMainHandItem().is(Items.GLASS_BOTTLE),
                "a bottle wets a batch");

        // Black yak fiber felts black Yak Felt; bison wool, Bison Felt.
        table.takeAll();
        table.addFiber(Dyeing.dyed(new ItemStack(Yaks.YAK_FIBER.get(), 2), DyeColor.BLACK));
        table.turn(table.handTurn() * table.handTurns());
        helper.assertTrue(table.getFelt().is(Felting.YAK_FELT.get()) && Dyeing.colorOf(table.getFelt()) == DyeColor.BLACK,
                "black yak fiber felts black Yak Felt, got " + table.getFelt());
        helper.assertTrue(table.recipeFor(new ItemStack(Bison.BISON_WOOL.get(), 2)).map(r -> r.value().result().is(Felting.BISON_FELT.get()))
                .orElse(false), "bison wool felts into Bison Felt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void camelHairFeltsIntoTawnyCamelFeltForWarmLongLastingClothes(GameTestHelper helper) {
        FeltingTableBlockEntity table = placeTable(helper);
        helper.assertTrue(table.canFelt(new ItemStack(Camels.CAMEL_HAIR.get())), "camel hair goes on the table");
        table.addFiber(new ItemStack(Camels.CAMEL_HAIR.get(), 2));
        table.addWater(FeltingTableBlockEntity.WATER_PER_BATCH);
        helper.assertTrue(table.problem() == FeltingTableBlockEntity.Problem.NONE, "ready to felt, " + table.problem());
        table.turn(table.handTurn() * table.handTurns());
        ItemStack felt = table.getFelt();
        helper.assertTrue(felt.is(Felting.CAMEL_FELT.get()) && felt.getCount() == 1, "two Camel Hair felt into one Camel Felt, got " + felt);
        helper.assertTrue(felt.is(Felting.FELT), "Camel Felt is felt");
        helper.assertTrue(Felting.colorOf(felt) == YarnKind.CAMEL.naturalColor(), "undyed, it's camel coloured");

        // A camel felt hat is warmer and lasts twice as long, like camel hair yarn.
        ItemStack camel = new ItemStack(Felting.CAMEL_FELT.get());
        ItemStack o = ItemStack.EMPTY;
        ItemStack hat = craft(helper, grid(3, o, camel, o, camel, camel, camel));
        helper.assertTrue(hat.is(Felting.FELT_HAT.get()) && Felting.fiberOf(hat) == YarnKind.CAMEL, "a camel felt hat, got " + hat);
        helper.assertTrue(colorOf(hat) == YarnKind.CAMEL.naturalColor(), "in camel colour, " + Integer.toHexString(colorOf(hat)));
        helper.assertTrue(ColdWeather.warmthOf(hat) == 2, "a felt hat is warmth 1, and camel felt 1 more: " + ColdWeather.warmthOf(hat));
        helper.assertTrue(hat.getMaxDamage() == new ItemStack(Felting.FELT_HAT.get()).getMaxDamage() * 2, "it lasts twice as long");
        helper.assertTrue(nameKey(hat, 0).equals("yarn.reikosfarming.camel"), "its name starts with its felt, " + nameKey(hat, 0));
        helper.assertTrue(craft(helper, grid(3, o, camel, o, new ItemStack(Felting.WOOL_FELT.get()), camel, camel)).isEmpty(),
                "camel and wool felt don't mix");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feltGoodsTakeTheirFeltsColourAndKind(GameTestHelper helper) {
        ItemStack red = Dyeing.dyed(new ItemStack(Felting.WOOL_FELT.get()), DyeColor.RED);
        ItemStack o = ItemStack.EMPTY;
        ItemStack hat = craft(helper, grid(3, o, red, o, red, red, red));
        helper.assertTrue(hat.is(Felting.FELT_HAT.get()), "four felt make a hat, got " + hat);
        helper.assertTrue(Felting.fiberOf(hat) == YarnKind.WOOL && colorOf(hat) == (DyeColor.RED.getTextureDiffuseColor() & 0xFFFFFF),
                "a red wool felt hat");
        helper.assertTrue(((FeltClothingItem) hat.getItem()).getEquipmentSlot() == EquipmentSlot.HEAD, "worn on the head");
        helper.assertTrue(nameKey(hat, 0).equals("yarn.reikosfarming.wool"), "its name starts with its felt");

        // Felt of different kinds won't go together.
        ItemStack llama = new ItemStack(Felting.LLAMA_FELT.get());
        helper.assertTrue(craft(helper, grid(3, o, red, o, llama, red, red)).isEmpty(), "wool and llama felt don't mix");

        // Yak felt boots are warmer; bison felt slippers last twice as long.
        ItemStack yak = new ItemStack(Felting.YAK_FELT.get());
        ItemStack boots = craft(helper, grid(3, yak, o, yak, yak, o, yak));
        helper.assertTrue(boots.is(Felting.FELT_BOOTS.get()) && Felting.fiberOf(boots) == YarnKind.YAK, "yak felt boots, got " + boots);
        helper.assertTrue(ColdWeather.warmthOf(boots) == 4, "felt boots are warmth 2, and yak felt 2 more: " + ColdWeather.warmthOf(boots));
        ItemStack bison = new ItemStack(Felting.BISON_FELT.get());
        ItemStack slippers = craft(helper, grid(3, bison, o, bison));
        ItemStack plainSlippers = new ItemStack(Felting.FELT_SLIPPERS.get());
        helper.assertTrue(slippers.is(Felting.FELT_SLIPPERS.get()) && slippers.getMaxDamage() == plainSlippers.getMaxDamage() * 2,
                "bison felt slippers last twice as long, " + slippers.getMaxDamage());
        ItemStack w = new ItemStack(Felting.WOOL_FELT.get());
        helper.assertTrue(craft(helper, grid(3, w, w, w, w, o, w)).is(Felting.SADDLE_PAD.get()), "five felt make a Saddle Pad");
        helper.assertTrue(hat.is(ItemTags.DYEABLE) && hat.is(ItemTags.FREEZE_IMMUNE_WEARABLES), "felt clothes are dyeable and keep out the freeze");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bootsTreadPowderSnowSlippersStepQuietlyAndTheHatShedsSnow(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(PowderSnowBlock.canEntityWalkOnPowderSnow(player), "barefoot, you sink in powder snow");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Felting.FELT_BOOTS.get()));
        helper.assertTrue(PowderSnowBlock.canEntityWalkOnPowderSnow(player), "felt boots walk over it");
        helper.assertFalse(FeltClothingItem.stepsQuietly(player), "boots aren't silent");
        helper.assertTrue(heard(helper, player, GameEvent.STEP), "steps in boots are heard");

        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Felting.FELT_SLIPPERS.get()));
        helper.assertTrue(FeltClothingItem.stepsQuietly(player), "slippers are");
        helper.assertTrue(!heard(helper, player, GameEvent.STEP) && !heard(helper, player, GameEvent.HIT_GROUND),
                "sculk sensors don't hear steps or landings in slippers");
        helper.assertTrue(heard(helper, player, GameEvent.BLOCK_PLACE), "but they still hear everything else");
        helper.assertTrue(new ItemStack(Felting.FELT_HAT.get()).is(Felting.SHEDS_SNOW), "a felt hat sheds snow");
        helper.assertTrue(ColdWeather.warmthOf(new ItemStack(Felting.FELT_HAT.get())) == 1, "a wool felt hat is warmth 1");
        helper.succeed();
    }

    /** Whether a sculk sensor would hear {@code event} from {@code player}: it isn't hushed. */
    private static boolean heard(GameTestHelper helper, Player player, net.minecraft.core.Holder<GameEvent> event) {
        VanillaGameEvent vanilla = new VanillaGameEvent(helper.getLevel(), event, player.position(), GameEvent.Context.of(player));
        return !NeoForge.EVENT_BUS.post(vanilla).isCanceled();
    }

    @GameTest(template = "empty")
    public static void aSaddlePadMakesATameHorseHappierAndComesBackOff(GameTestHelper helper) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(2, 1, 2));
        ItemStack pad = new ItemStack(Felting.SADDLE_PAD.get());
        pad.set(DataComponents.DYED_COLOR, new DyedItemColor(0xB02E26, false));

        helper.assertFalse(SaddlePads.putOn(horse, pad), "an untamed horse won't take a pad");
        helper.assertFalse(SaddlePads.putOn(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4)), pad), "nor a cow");
        horse.setTamed(true);
        float before = AnimalCare.moodTarget(helper.getLevel(), horse);
        helper.assertTrue(SaddlePads.putOn(horse, pad) && SaddlePads.isPadded(horse), "a tame horse takes one");
        helper.assertFalse(SaddlePads.putOn(horse, pad), "but only one");
        helper.assertTrue(SaddlePads.padOf(horse).color() == 0xB02E26, "in its colour");
        float after = AnimalCare.moodTarget(helper.getLevel(), horse);
        helper.assertTrue(after > before, "a padded horse is happier: " + before + " -> " + after);
        helper.assertTrue(AnimalCare.reasons(horse).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("care.reikosfarming.reason.saddle_pad")), "and says why");

        ItemStack off = SaddlePads.takeOff(horse);
        helper.assertTrue(off.is(Felting.SADDLE_PAD.get()) && Felting.pieceColor(off) == 0xB02E26 && !SaddlePads.isPadded(horse),
                "it comes off again, still red");

        SaddlePads.putOn(horse, pad);
        horse.kill();
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, horse.getBoundingBox().inflate(3.0),
                item -> item.getItem().is(Felting.SADDLE_PAD.get()));
        helper.assertTrue(dropped.size() == 1, "a horse that dies drops its pad, dropped " + dropped.size());
        helper.succeed();
    }

    // --- Crafting helpers

    private static CraftingInput grid(int width, ItemStack... items) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack item : items) {
            list.add(item.copyWithCount(1));
        }
        return CraftingInput.of(width, items.length / width, list);
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static int colorOf(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed == null ? -1 : dyed.rgb() & 0xFFFFFF;
    }

    /** The translation key of argument {@code index} of {@code piece}'s name. */
    private static String nameKey(ItemStack piece, int index) {
        Component name = piece.getHoverName();
        if (name.getContents() instanceof TranslatableContents contents && contents.getArgs().length > index
                && contents.getArgs()[index] instanceof Component arg && arg.getContents() instanceof TranslatableContents argContents) {
            return argContents.getKey();
        }
        return "";
    }
}
