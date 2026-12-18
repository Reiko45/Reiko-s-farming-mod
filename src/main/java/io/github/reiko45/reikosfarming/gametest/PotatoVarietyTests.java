package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.fryer.FryerBlockEntity;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.potato.ChittingTrayBlockEntity;
import io.github.reiko45.reikosfarming.potato.PotatoCropBlock;
import io.github.reiko45.reikosfarming.potato.PotatoDishes;
import io.github.reiko45.reikosfarming.potato.PotatoVariety;
import io.github.reiko45.reikosfarming.potato.Potatoes;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for potato varieties: the russet, red and purple plants and what they drop, plain potatoes now and then turning up a
 * variety, chitting seed potatoes on a Chitting Tray (light, dark, hoppers) and the head start they give, and dishes made with
 * only the variety best for them coming out silver (crafted, fried, baked).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PotatoVarietyTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos TRAY = new BlockPos(2, 1, 2);

    private PotatoVarietyTests() {
    }

    private static List<ItemStack> drops(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.setBlock(pos.below(), Blocks.FARMLAND);
        helper.setBlock(pos, state);
        return Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), null);
    }

    private static int count(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty")
    public static void eachVarietyGrowsLikeAPotatoAndGivesItselfBack(GameTestHelper helper) {
        for (PotatoVariety variety : PotatoVariety.values()) {
            PotatoCropBlock crop = variety.crop();
            helper.assertTrue(variety.potato().getDefaultInstance().is(Tags.Items.CROPS_POTATO), variety + " potatoes are c:crops/potato");
            helper.assertTrue(crop.defaultBlockState().is(net.minecraft.tags.BlockTags.CROPS), variety + " is a crop");
            helper.assertTrue(PotatoVariety.of(new ItemStack(variety.potato())) == variety, "a " + variety + " potato is one");
            helper.assertTrue(PotatoVariety.of(new ItemStack(variety.chitted())) == variety, "and so is its chitted seed potato");
            // Unripe, you get back what you planted; ripe, a crop of them.
            List<ItemStack> unripe = drops(helper, FIELD, crop.getStateForAge(3));
            helper.assertTrue(count(unripe, variety.potato()) == 1, "an unripe plant gives its potato back, got " + unripe);
            List<ItemStack> ripe = drops(helper, FIELD, crop.getStateForAge(crop.getMaxAge()));
            helper.assertTrue(count(ripe, variety.potato()) >= 1 && count(ripe, Items.POTATO) == 0,
                    "a ripe plant gives " + variety + " potatoes and no plain ones, got " + ripe);
            helper.assertTrue(crop.getCloneItemStack(helper.getLevel(), helper.absolutePos(FIELD), crop.defaultBlockState()).is(variety.potato()),
                    "picking the plant gives its own potato");
        }
        helper.assertTrue(PotatoCropBlock.stage(0) == 0 && PotatoCropBlock.stage(2) == 1 && PotatoCropBlock.stage(5) == 2
                && PotatoCropBlock.stage(7) == 3, "the stages follow vanilla's potatoes");
        helper.assertTrue(PotatoVariety.of(new ItemStack(Items.POTATO)) == null, "a plain potato is no variety");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void liftingPlainPotatoesNowAndThenTurnsUpAVariety(GameTestHelper helper) {
        double was = Config.POTATO_VARIETY_CHANCE.get();
        BlockState ripe = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE);
        try {
            Config.POTATO_VARIETY_CHANCE.set(1.0);
            List<ItemStack> lifted = drops(helper, FIELD, ripe);
            int varieties = 0;
            for (PotatoVariety variety : PotatoVariety.values()) {
                varieties += count(lifted, variety.potato());
            }
            helper.assertTrue(varieties == 1, "with potatoVarietyChance 1 a ripe plant always turns up one, got " + lifted);
            List<ItemStack> young = drops(helper, FIELD, Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 3));
            helper.assertTrue(young.stream().noneMatch(stack -> PotatoVariety.of(stack) != null), "but not from an unripe one, got " + young);
            Config.POTATO_VARIETY_CHANCE.set(0.0);
            List<ItemStack> none = drops(helper, FIELD, ripe);
            helper.assertTrue(none.stream().noneMatch(stack -> PotatoVariety.of(stack) != null), "with 0, never, got " + none);
        } finally {
            Config.POTATO_VARIETY_CHANCE.set(was);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aChittingTraySproutsSeedPotatoesInTheLightOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A dark shed: the tray walled in and roofed over with stone.
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
                if (x != 2 || z != 2) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                }
            }
        }
        helper.setBlock(TRAY, Potatoes.CHITTING_TRAY.get());
        // Light spreads over a tick or two, so wait for the shed to go dark, then for the lamp to light it.
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.getMaxLocalRawBrightness(helper.absolutePos(TRAY)) == 0, "waiting for the dark"))
                .thenExecute(() -> {
                    ChittingTrayBlockEntity tray = helper.getBlockEntity(TRAY);
                    helper.assertTrue(tray.add(new ItemStack(Items.POTATO), false) == 1, "a potato goes in");
                    helper.assertTrue(tray.spot() == ChittingTrayBlockEntity.Spot.TOO_DARK, "in the dark shed it's too dark, got " + tray.spot());
                    helper.assertTrue(tray.grow(Potatoes.chittingTime() * 2) == 0 && tray.ready() == 0, "nothing sprouts in the dark");
                    helper.assertTrue(tray.take(true).size() == 1, "sneaking takes it back out");
                    // A lamp set into the wall beside it.
                    helper.setBlock(TRAY.north(), Blocks.GLOWSTONE);
                })
                .thenWaitUntil(() -> helper.assertTrue(level.getMaxLocalRawBrightness(helper.absolutePos(TRAY)) >= Potatoes.chittingLight(),
                        "waiting for the lamplight"))
                .thenExecute(() -> {
                    // Now they sprout, in chittingTime.
                    ChittingTrayBlockEntity tray = helper.getBlockEntity(TRAY);
                    helper.assertTrue(tray.spot() == ChittingTrayBlockEntity.Spot.GOOD, "by lamplight it's good, got " + tray.spot());
                    ItemStack seed = new ItemStack(Potatoes.RUSSET_POTATO.get(), 2);
                    helper.assertTrue(tray.add(seed, false) == 1 && seed.getCount() == 1, "one goes in at a time");
                    helper.assertTrue(tray.add(new ItemStack(Items.POTATO, 10), true) == ChittingTrayBlockEntity.CUPS - 1,
                            "sneaking fills every empty cup");
                    helper.assertTrue(tray.add(new ItemStack(Items.POTATO), false) == 0, "a full tray takes no more");
                    helper.assertTrue(tray.add(new ItemStack(Items.CARROT), false) == 0, "and carrots don't chit");

                    helper.assertTrue(tray.grow(Potatoes.chittingTime() - 1) == 0, "not a tick early");
                    helper.assertTrue(tray.grow(1) == ChittingTrayBlockEntity.CUPS, "then all six sprout at once");
                    helper.assertTrue(tray.items().get(0).is(Potatoes.CHITTED_RUSSET_POTATO.get())
                            && tray.items().get(1).is(Potatoes.CHITTED_POTATO.get()),
                            "a russet sprouts into a chitted russet, a plain one into a chitted potato, got " + tray.items());
                    helper.assertTrue(tray.grow(Potatoes.chittingTime()) == 0, "a chitted potato doesn't sprout again");

                    // Hoppers: chitted ones come out, and fresh potatoes go into the empty cups.
                    IItemHandler handler = tray.getItemHandler();
                    ItemStack out = handler.extractItem(0, 1, false);
                    helper.assertTrue(out.is(Potatoes.CHITTED_RUSSET_POTATO.get()), "a hopper takes a chitted potato out, got " + out);
                    helper.assertTrue(handler.insertItem(0, new ItemStack(Items.CARROT), false).getCount() == 1, "it can't put a carrot in");
                    helper.assertTrue(handler.insertItem(0, new ItemStack(Potatoes.RED_POTATO.get(), 3), false).getCount() == 2,
                            "it puts one red potato in the empty cup");
                    helper.assertTrue(handler.extractItem(0, 1, true).isEmpty(), "and won't take it out again till it's sprouted");
                    helper.assertTrue(handler.insertItem(1, new ItemStack(Items.POTATO), false).getCount() == 1, "nor put one in a full cup");

                    // An empty hand takes the chitted ones; sneaking takes everything.
                    List<ItemStack> taken = tray.take(false);
                    helper.assertTrue(taken.size() == ChittingTrayBlockEntity.CUPS - 1 && tray.sprouting() == 1,
                            "the five chitted come out, got " + taken);
                    helper.assertTrue(tray.take(true).size() == 1 && tray.items().stream().allMatch(ItemStack::isEmpty),
                            "sneaking takes the last one");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void aChittedSeedPotatoComesUpWithAHeadStart(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int start = Potatoes.headStart();
        helper.assertTrue(start == 2, "two steps by default, is " + start);
        BlockPos[] spots = {new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(1, 1, 3)};
        ItemStack[] seeds = {new ItemStack(Potatoes.CHITTED_PURPLE_POTATO.get()), new ItemStack(Potatoes.CHITTED_POTATO.get()),
                new ItemStack(Potatoes.PURPLE_POTATO.get())};
        Block[] crops = {Potatoes.PURPLE_POTATO_CROP.get(), Blocks.POTATOES, Potatoes.PURPLE_POTATO_CROP.get()};
        int[] ages = {start, start, 0};
        for (int i = 0; i < spots.length; i++) {
            helper.setBlock(spots[i], Blocks.FARMLAND);
            BlockPos ground = helper.absolutePos(spots[i]);
            player.setItemInHand(InteractionHand.MAIN_HAND, seeds[i]);
            seeds[i].useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
            BlockState planted = helper.getBlockState(spots[i].above());
            helper.assertTrue(planted.is(crops[i]) && planted.getValue(CropBlock.AGE) == ages[i],
                    "planting " + seeds[i].getItem() + " comes up as " + crops[i] + " at age " + ages[i] + ", got " + planted);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDishMadeWithOnlyTheBestPotatoForItComesOutSilver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        // Chips: a potato, oil and salt. A purple potato is best for them.
        ItemStack oil = new ItemStack(OilPressing.COOKING_OIL.get());
        ItemStack salt = new ItemStack(HerbPreserves.SALT.get());
        ItemStack purpleChips = craft(helper, CraftingInput.of(3, 1, List.of(new ItemStack(Potatoes.PURPLE_POTATO.get()), oil, salt)));
        helper.assertTrue(PotatoDishes.bestFor(purpleChips) == PotatoVariety.PURPLE, "chips are best from purple potatoes, got " + purpleChips);
        helper.assertTrue(foodCore || purpleChips.is(PotatoDishes.POTATO_CHIPS.get()), "they make Potato Chips, got " + purpleChips);
        helper.assertTrue(CropQuality.get(purpleChips) == Quality.SILVER, "chips from a purple potato come out silver");
        ItemStack redChips = craft(helper, CraftingInput.of(3, 1, List.of(new ItemStack(Potatoes.RED_POTATO.get()), oil, salt)));
        helper.assertTrue(CropQuality.get(redChips) == null, "from a red one they're plain");
        ItemStack plainChips = craft(helper, CraftingInput.of(3, 1, List.of(new ItemStack(Items.POTATO), oil, salt)));
        helper.assertTrue(CropQuality.get(plainChips) == null, "and from a plain potato");

        // A salad wants two red potatoes; one russet among them spoils it.
        ItemStack red = new ItemStack(Potatoes.RED_POTATO.get());
        ItemStack egg = new ItemStack(Items.EGG);
        ItemStack bowl = new ItemStack(Items.BOWL);
        ItemStack salad = craft(helper, CraftingInput.of(3, 2, List.of(bowl, red, red, egg, oil, ItemStack.EMPTY)));
        helper.assertTrue(CropQuality.get(salad) == Quality.SILVER, "potato salad from two red potatoes is silver, got " + salad);
        ItemStack mixed = craft(helper, CraftingInput.of(3, 2, List.of(bowl, red, new ItemStack(Potatoes.RUSSET_POTATO.get()), egg, oil,
                ItemStack.EMPTY)));
        helper.assertTrue(CropQuality.get(mixed) == null, "with a russet in it, it's plain");

        // Russets bake silver, and two baked russets mash into silver Mashed Potatoes; baked red ones don't.
        ItemStack bakedRusset = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(Potatoes.RUSSET_POTATO.get())), level)
                .map(recipe -> recipe.value().assemble(new SingleRecipeInput(new ItemStack(Potatoes.RUSSET_POTATO.get())), level.registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(bakedRusset.is(Items.BAKED_POTATO) && PotatoVariety.of(bakedRusset) == PotatoVariety.RUSSET
                && CropQuality.get(bakedRusset) == Quality.SILVER, "a russet bakes into a silver baked russet, got " + bakedRusset.getComponents());
        ItemStack bakedRed = PotatoDishes.bakedPotato(PotatoVariety.RED);
        helper.assertTrue(PotatoVariety.of(bakedRed) == PotatoVariety.RED && CropQuality.get(bakedRed) == null, "a baked red potato is plain");
        ItemStack butter = new ItemStack(io.github.reiko45.reikosfarming.dairy.Dairy.BUTTER.get());
        ItemStack milk = new ItemStack(io.github.reiko45.reikosfarming.parlor.MilkingParlor.MILK_BOTTLE.get());
        ItemStack mash = craft(helper, CraftingInput.of(3, 2, List.of(bowl, bakedRusset, bakedRusset, butter, milk, ItemStack.EMPTY)));
        helper.assertTrue(CropQuality.get(mash) == Quality.SILVER, "mash from two baked russets is silver, got " + mash);
        ItemStack redMash = craft(helper, CraftingInput.of(3, 2, List.of(bowl, bakedRed, bakedRed, butter, milk, ItemStack.EMPTY)));
        helper.assertTrue(CropQuality.get(redMash) == null, "from baked red potatoes it's plain");

        // With potatoDishBonus off, no bonus.
        boolean was = Config.POTATO_DISH_BONUS.get();
        try {
            Config.POTATO_DISH_BONUS.set(false);
            ItemStack off = craft(helper, CraftingInput.of(3, 1, List.of(new ItemStack(Potatoes.PURPLE_POTATO.get()), oil, salt)));
            helper.assertTrue(CropQuality.get(off) == null, "with potatoDishBonus off chips are plain");
        } finally {
            Config.POTATO_DISH_BONUS.set(was);
        }
        helper.succeed();
    }

    /** The crafting result for {@code input}, as the crafting grid gives it (with the potato dish rule). */
    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        ServerLevel level = helper.getLevel();
        RecipeHolder<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
        helper.assertTrue(recipe != null, "no recipe for " + input.items());
        return PotatoDishes.crafted(recipe.value().assemble(input, level.registryAccess()), input);
    }

    @GameTest(template = "empty")
    public static void russetsFrySilverFriesAndOthersPlainOnes(GameTestHelper helper) {
        BlockPos fryerPos = new BlockPos(2, 2, 2);
        helper.setBlock(fryerPos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(fryerPos, Frying.FRYER.get());
        FryerBlockEntity fryer = helper.getBlockEntity(fryerPos);
        ItemStack fromRusset = fryer.cookedForm(new ItemStack(Potatoes.RUSSET_POTATO.get()));
        helper.assertTrue(PotatoDishes.bestFor(fromRusset) == PotatoVariety.RUSSET,
                "a russet fries into fries, got " + fromRusset);
        helper.assertTrue(CropQuality.get(fromRusset) == Quality.SILVER, "silver ones");
        helper.assertTrue(CropQuality.get(fryer.cookedForm(new ItemStack(Potatoes.PURPLE_POTATO.get()))) == null, "fries from a purple potato are plain");
        helper.assertTrue(CropQuality.get(fryer.cookedForm(new ItemStack(Items.POTATO))) == null, "and from a plain potato");
        helper.succeed();
    }
}
