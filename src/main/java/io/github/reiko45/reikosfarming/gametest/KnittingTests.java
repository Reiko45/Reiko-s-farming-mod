package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.KnittingNeedlesItem;
import io.github.reiko45.reikosfarming.knitting.KnitwearItem;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for knitting: the four pieces, their yarn and colour, the needles wearing out, warmth, and powder snow. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KnittingTests {
    private KnittingTests() {
    }

    @GameTest(template = "empty")
    public static void aSweaterKnitsFromEightYarnInTheirColourAndTheNeedlesWear(GameTestHelper helper) {
        ItemStack blue = yarn(Knitting.WOOL_YARN.get(), DyeColor.BLUE);
        ItemStack needles = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        CraftingInput input = grid(3, blue, needles, blue, blue, blue, blue, blue, blue, blue);
        ItemStack sweater = craft(helper, input);
        helper.assertTrue(sweater.is(Knitting.SWEATER.get()), "eight yarn round the needles knit a sweater, got " + sweater);
        helper.assertTrue(sweater.get(Knitting.KNIT_YARN.get()) == YarnKind.WOOL, "a wool sweater");
        helper.assertTrue(colorOf(sweater) == (DyeColor.BLUE.getTextureDiffuseColor() & 0xFFFFFF), "as blue as its yarn");
        helper.assertTrue(((KnitwearItem) sweater.getItem()).getEquipmentSlot() == EquipmentSlot.CHEST, "a sweater is worn on the chest");

        // The needles stay in the grid, a use more worn; worn out, they break.
        NonNullList<ItemStack> left = remaining(helper, input);
        helper.assertTrue(left.get(1).is(Knitting.KNITTING_NEEDLES.get()) && left.get(1).getDamageValue() == 1,
                "the needles stay behind, a little worn, got " + left.get(1));
        helper.assertTrue(left.get(0).isEmpty(), "the yarn is used up");
        ItemStack wornOut = needles.copy();
        wornOut.setDamageValue(KnittingNeedlesItem.DURABILITY - 1);
        NonNullList<ItemStack> afterLast = remaining(helper, grid(3, blue, wornOut, blue, blue, blue, blue, blue, blue, blue));
        helper.assertTrue(afterLast.get(1).isEmpty(), "worn-out needles break");

        // Plain yarn knits a plain, natural-coloured piece; without needles, nothing.
        ItemStack plain = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack plainSweater = craft(helper, grid(3, plain, needles, plain, plain, plain, plain, plain, plain, plain));
        helper.assertTrue(colorOf(plainSweater) == YarnKind.WOOL.naturalColor(), "undyed wool knits a cream sweater");
        helper.assertTrue(craft(helper, grid(3, plain, plain, plain, plain, plain, plain, plain, plain, plain)).isEmpty(),
                "no needles, no knitting");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachPatternKnitsItsPiece(GameTestHelper helper) {
        ItemStack y = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack o = ItemStack.EMPTY;
        assertKnits(helper, grid(3, y, y, y, y, n, y), Knitting.KNIT_CAP.get(), EquipmentSlot.HEAD);
        assertKnits(helper, grid(3, y, y, y, o, n, o), Knitting.SCARF.get(), EquipmentSlot.HEAD);
        assertKnits(helper, grid(3, y, n, y, y, o, y), Knitting.SOCKS.get(), EquipmentSlot.FEET);
        assertKnits(helper, grid(3, y, n, y, y, y, y, y, y, y), Knitting.SWEATER.get(), EquipmentSlot.CHEST);
        for (var piece : Knitting.CLOTHES) {
            helper.assertTrue(new ItemStack(piece.get()).is(Knitting.KNITWEAR), piece.getId() + " should be knitwear");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mixedColoursBlendButMixedYarnsDont(GameTestHelper helper) {
        ItemStack red = yarn(Knitting.WOOL_YARN.get(), DyeColor.RED);
        ItemStack yellow = yarn(Knitting.WOOL_YARN.get(), DyeColor.YELLOW);
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());

        // A cap of three red and two yellow yarn.
        ItemStack cap = craft(helper, grid(3, red, yellow, red, yellow, n, red));
        helper.assertTrue(cap.is(Knitting.KNIT_CAP.get()), "mixed colours still knit, got " + cap);
        int expected = average(List.of(red, yellow, red, yellow, red));
        helper.assertTrue(colorOf(cap) == expected, "into the colours mixed: expected " + Integer.toHexString(expected)
                + ", got " + Integer.toHexString(colorOf(cap)));

        // Wool and llama yarn don't knit together.
        ItemStack llama = new ItemStack(Knitting.LLAMA_YARN.get());
        helper.assertTrue(craft(helper, grid(3, red, llama, red, red, n, red)).isEmpty(), "wool and llama yarn don't mix");
        ItemStack silk = new ItemStack(Knitting.SILK_YARN.get());
        helper.assertTrue(craft(helper, grid(3, silk, silk, silk, llama, n, silk)).isEmpty(), "nor do silk and llama");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void llamaYarnKnitsWarmerAndSilkLastsLonger(GameTestHelper helper) {
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack wool = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack llama = new ItemStack(Knitting.LLAMA_YARN.get());
        ItemStack silk = new ItemStack(Knitting.SILK_YARN.get());
        ItemStack woolSweater = craft(helper, grid(3, wool, n, wool, wool, wool, wool, wool, wool, wool));
        ItemStack llamaSweater = craft(helper, grid(3, llama, n, llama, llama, llama, llama, llama, llama, llama));
        ItemStack silkSweater = craft(helper, grid(3, silk, n, silk, silk, silk, silk, silk, silk, silk));

        // Warmth, by the data map: a sweater 2, one of llama yarn 3; caps, scarves and socks 1; leather 1 a piece.
        helper.assertTrue(ColdWeather.warmthOf(woolSweater) == 2, "a wool sweater has warmth 2, not " + ColdWeather.warmthOf(woolSweater));
        helper.assertTrue(ColdWeather.warmthOf(llamaSweater) == 3, "a llama sweater 3, not " + ColdWeather.warmthOf(llamaSweater));
        helper.assertTrue(ColdWeather.warmthOf(silkSweater) == 2, "a silk sweater 2");
        for (Item piece : List.of(Knitting.KNIT_CAP.get(), Knitting.SCARF.get(), Knitting.SOCKS.get(), Items.LEATHER_HELMET,
                Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS)) {
            helper.assertTrue(ColdWeather.warmthOf(new ItemStack(piece)) == 1, piece + " should have warmth 1");
        }
        helper.assertTrue(ColdWeather.warmthOf(new ItemStack(Items.IRON_CHESTPLATE)) == 0, "iron isn't warm");
        helper.assertTrue(ColdWeather.warmthOf(new ItemStack(Knitting.LLAMA_YARN.get())) == 0, "nor is yarn you can't wear");

        // Silk lasts twice as long as wool.
        helper.assertTrue(silkSweater.getMaxDamage() == 2 * woolSweater.getMaxDamage(), "silk should last twice as long: "
                + silkSweater.getMaxDamage() + " vs " + woolSweater.getMaxDamage());
        helper.assertTrue(woolSweater.getMaxDamage() == woolSweater.getItem().getDefaultInstance().getMaxDamage(), "wool lasts as usual");

        // Names say the yarn: "Wool Sweater", "Llama Sweater", "Silk Sweater".
        helper.assertTrue(yarnKey(woolSweater).equals("yarn.reikosfarming.wool"), "a wool sweater is named for its wool");
        helper.assertTrue(yarnKey(llamaSweater).equals("yarn.reikosfarming.llama"), "a llama sweater for its llama yarn");
        helper.assertTrue(yarnKey(silkSweater).equals("yarn.reikosfarming.silk"), "a silk sweater for its silk");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void knitwearDyesLikeLeatherAndKeepsPowderSnowOff(GameTestHelper helper) {
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack llama = new ItemStack(Knitting.LLAMA_YARN.get());
        ItemStack socks = craft(helper, grid(3, llama, n, llama, llama, ItemStack.EMPTY, llama));
        helper.assertTrue(socks.is(Knitting.SOCKS.get()), "llama yarn knits socks, got " + socks);

        // Socks and a red dye: red socks, still of llama yarn.
        ItemStack red = craft(helper, CraftingInput.of(2, 1, List.of(socks, new ItemStack(Items.RED_DYE))));
        helper.assertTrue(red.is(Knitting.SOCKS.get()), "knitwear dyes in the crafting grid, got " + red);
        helper.assertTrue(colorOf(red) != colorOf(socks), "into another colour");
        helper.assertTrue(red.get(Knitting.KNIT_YARN.get()) == YarnKind.LLAMA, "and stays llama yarn");

        // Anyone wearing a knitted piece doesn't freeze in powder snow, like leather.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(player.canFreeze(), "a player in nothing can freeze");
        for (var piece : Knitting.CLOTHES) {
            ItemStack worn = new ItemStack(piece.get());
            EquipmentSlot slot = player.getEquipmentSlotForItem(worn);
            player.setItemSlot(slot, worn);
            helper.assertFalse(player.canFreeze(), "wearing " + piece.getId() + " keeps powder snow off");
            helper.assertTrue(ColdWeather.clothingWarmth(player) == ColdWeather.warmthOf(worn), "and keeps them warm");
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    // --- Helpers

    private static ItemStack yarn(Item yarn, DyeColor color) {
        return Dyeing.dyed(new ItemStack(yarn), color);
    }

    /** A crafting grid {@code width} wide, filled row by row with {@code items}. */
    private static CraftingInput grid(int width, ItemStack... items) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack item : items) {
            list.add(item.copyWithCount(1));
        }
        return CraftingInput.of(width, items.length / width, list);
    }

    private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
    }

    /** What {@code input} crafts, or empty. */
    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        return recipe(helper, input).map(holder -> holder.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** What's left in the grid after crafting {@code input}. */
    private static NonNullList<ItemStack> remaining(GameTestHelper helper, CraftingInput input) {
        return recipe(helper, input).orElseThrow(() -> new IllegalStateException("nothing crafts from " + input))
                .value().getRemainingItems(input);
    }

    private static void assertKnits(GameTestHelper helper, CraftingInput input, Item piece, EquipmentSlot slot) {
        ItemStack made = craft(helper, input);
        helper.assertTrue(made.is(piece), "expected " + piece + ", got " + made);
        helper.assertTrue(((KnitwearItem) made.getItem()).getEquipmentSlot() == slot, piece + " should be worn in " + slot);
    }

    private static int colorOf(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed == null ? -1 : dyed.rgb() & 0xFFFFFF;
    }

    private static int average(List<ItemStack> yarns) {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (ItemStack yarn : yarns) {
            int color = SpinningWheelBlockEntity.colorOf(yarn);
            red += color >> 16 & 0xFF;
            green += color >> 8 & 0xFF;
            blue += color & 0xFF;
        }
        int count = yarns.size();
        return red / count << 16 | green / count << 8 | blue / count;
    }

    /** The translation key of the yarn named in {@code piece}'s name. */
    private static String yarnKey(ItemStack piece) {
        Component name = piece.getHoverName();
        if (name.getContents() instanceof TranslatableContents contents && contents.getArgs().length > 0
                && contents.getArgs()[0] instanceof Component yarn && yarn.getContents() instanceof TranslatableContents yarnContents) {
            return yarnContents.getKey();
        }
        return "";
    }
}
