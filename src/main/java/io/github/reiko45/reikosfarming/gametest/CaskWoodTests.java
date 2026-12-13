package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlockEntity;
import io.github.reiko45.reikosfarming.distillery.SpiritContents;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Spirit Casks of other woods, the finish a spirit takes from its cask, and Madeira that ages only somewhere warm. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CaskWoodTests {
    private static final BlockPos CASK = new BlockPos(2, 2, 2);
    private static final BlockPos BESIDE = new BlockPos(3, 2, 2);
    private static final Map<CaskWood, Item> LOGS = Map.of(CaskWood.SPRUCE, Items.SPRUCE_LOG, CaskWood.BIRCH, Items.BIRCH_LOG,
            CaskWood.CHERRY, Items.CHERRY_LOG, CaskWood.ACACIA, Items.ACACIA_LOG, CaskWood.DARK_OAK, Items.DARK_OAK_LOG);

    private CaskWoodTests() {
    }

    @GameTest(template = "empty")
    public static void everyWoodMakesACaskThatAgesAtItsOwnPace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity oak = helper.getBlockEntity(CASK);
        helper.assertTrue(oak.wood() == CaskWood.OAK, "the old Spirit Cask is oak");
        double oakSpeed = oak.speed();
        for (CaskWood wood : CaskWood.values()) {
            helper.setBlock(CASK, Blocks.AIR);
            helper.setBlock(CASK, CaskWoods.cask(wood).get());
            SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
            helper.assertTrue(cask.wood() == wood, "the " + wood + " cask should be " + wood + ", is " + cask.wood());
            helper.assertTrue(Math.abs(cask.speed() - oakSpeed * wood.speed()) < 1.0E-6,
                    wood + " should age " + wood.speed() + " times as fast as oak, got " + cask.speed() / oakSpeed);
            if (wood == CaskWood.OAK) {
                continue;
            }
            NonNullList<ItemStack> grid = NonNullList.withSize(6, ItemStack.EMPTY);
            grid.set(0, new ItemStack(Items.IRON_NUGGET));
            grid.set(1, new ItemStack(Items.CHARCOAL));
            grid.set(2, new ItemStack(Items.IRON_NUGGET));
            grid.set(3, new ItemStack(LOGS.get(wood)));
            grid.set(4, new ItemStack(Items.BARREL));
            grid.set(5, new ItemStack(LOGS.get(wood)));
            CraftingInput input = CraftingInput.of(3, 2, grid);
            ItemStack crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(crafted.is(CaskWoods.cask(wood).get().asItem()), wood + " logs and a barrel should make its cask, got " + crafted);
        }
        helper.assertTrue(CaskWood.CHERRY.speed() > 1 && CaskWood.DARK_OAK.speed() < 1, "cherry is quick and dark oak slow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSpiritTakesTheFinishOfTheCaskItAgedIn(GameTestHelper helper) {
        SpiritCaskBlockEntity cask = placeCask(helper, CaskWood.CHERRY);
        helper.assertTrue(cask.addSpirit(new ItemStack(Spirits.WHITE_RUM.get())) && cask.addSpirit(new ItemStack(Spirits.WHITE_RUM.get())),
                "White Rum should go in a cherry cask");
        helper.assertTrue(cask.getFinish() == null, "young rum has no finish yet");
        ItemStack young = cask.drawOff();
        helper.assertTrue(CaskWoods.finishOf(young) == null, "nor does a bottle drawn off young");
        cask.addSpirit(young);
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == Spirits.DARK_RUM.get() && cask.getFinish() == CaskWood.CHERRY,
                "it should age into cherry-finished Dark Rum, is " + cask.getSpirit() + " " + cask.getFinish());
        ItemStack rum = cask.drawOff();
        helper.assertTrue(rum.is(Spirits.DARK_RUM.get()) && CaskWoods.finishOf(rum) == CaskWood.CHERRY, "the bottle keeps the finish: " + rum);

        // Drunk, cherry adds Regeneration on top of the rum's own effects.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        drink(player, rum, helper);
        helper.assertTrue(player.hasEffect(MobEffects.DOLPHINS_GRACE) && player.hasEffect(MobEffects.WATER_BREATHING),
                "the rum's own effects");
        MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getDuration() == CaskWood.CHERRY.ticks(), "and the cherry finish's Regeneration: " + regen);

        // Broken, the cask keeps its last bottle and its finish.
        SpiritContents contents = cask.contents();
        helper.assertTrue(contents.finish().orElse(null) == CaskWood.CHERRY, "the contents remember the finish");
        clearItems(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(CASK), true);
        ItemStack dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CASK)).inflate(2)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(CaskWoods.cask(CaskWood.CHERRY).get().asItem())).findFirst()
                .orElse(ItemStack.EMPTY);
        SpiritContents kept = dropped.get(Distilling.SPIRIT_CONTENTS.get());
        helper.assertTrue(kept != null && kept.bottles() == 1 && kept.finish().orElse(null) == CaskWood.CHERRY,
                "a broken cherry cask should drop itself with its finished rum, got " + kept);
        clearItems(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void finishesMixAwayAndAgeingAgainTakesTheNewCask(GameTestHelper helper) {
        SpiritCaskBlockEntity cask = placeCask(helper, CaskWood.SPRUCE);
        ItemStack cherry = CaskWoods.withFinish(new ItemStack(Spirits.TEQUILA_REPOSADO.get()), CaskWood.CHERRY);
        ItemStack darkOak = CaskWoods.withFinish(new ItemStack(Spirits.TEQUILA_REPOSADO.get()), CaskWood.DARK_OAK);
        helper.assertTrue(cask.addSpirit(cherry.copy()) && cask.getFinish() == CaskWood.CHERRY, "a finished bottle keeps its finish in a cask");
        helper.assertTrue(CaskWoods.finishOf(cask.drawOff()) == CaskWood.CHERRY, "and drawn straight back out");
        cask.addSpirit(cherry.copy());
        cask.addSpirit(darkOak.copy());
        helper.assertTrue(cask.getFinish() == null, "two finishes mix into none");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == Spirits.TEQUILA_ANEJO.get() && cask.getFinish() == CaskWood.SPRUCE,
                "aged on into Anejo it takes the spruce cask's finish, got " + cask.getSpirit() + " " + cask.getFinish());
        helper.assertTrue(cask.refusal(new ItemStack(Spirits.VODKA.get())) == SpiritCaskBlockEntity.Refusal.NOT_YOUNG,
                "a spirit that doesn't age can't be finished");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyFinishAddsItsWoodsEffect(GameTestHelper helper) {
        for (CaskWood wood : CaskWood.values()) {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack brandy = CaskWoods.withFinish(new ItemStack(Distilling.AGED_BRANDY.get()), wood);
            drink(player, brandy, helper);
            int ownRegen = brandy.get(DataComponents.FOOD).effects().get(0).effect().getDuration();
            if (wood == CaskWood.OAK) {
                MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
                helper.assertTrue(regen != null && regen.getDuration() == Math.round(ownRegen * CaskWood.OAK_LONGER),
                        "an oak finish should make the brandy's effects last a quarter longer, got " + regen);
                helper.assertTrue(player.getActiveEffects().size() == 2, "and add nothing else");
                continue;
            }
            MobEffectInstance extra = player.getEffect(wood.effect());
            helper.assertTrue(extra != null && extra.getDuration() >= Math.min(wood.ticks(), ownRegen) && extra.getAmplifier() == 0,
                    wood + " should add " + wood.effect().getRegisteredName() + ", got " + extra);
        }

        // A gold bottle's finish is boosted like its own effects.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack gold = CaskWoods.withFinish(CropQuality.withQuality(new ItemStack(Spirits.DARK_RUM.get()), Quality.GOLD), CaskWood.DARK_OAK);
        drink(player, gold, helper);
        MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        helper.assertTrue(strength != null && strength.getAmplifier() == 1 && strength.getDuration() == CaskWood.DARK_OAK.ticks() * 2,
                "a gold dark-oak rum should give Strength II for twice as long, got " + strength);
        helper.assertFalse(CaskWoods.applyFinish(player, new ItemStack(Spirits.DARK_RUM.get())), "a bottle without a finish adds nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void madeiraAgesOnlyWhereItIsWarm(GameTestHelper helper) {
        SpiritCaskBlockEntity cask = placeCask(helper, CaskWood.OAK);
        helper.assertFalse(CaskWoods.isWarm(helper.getLevel(), helper.absolutePos(CASK)), "the test plains aren't warm");
        helper.assertTrue(cask.addSpirit(new ItemStack(FortifiedWines.MADEIRA.get())), "Madeira goes in a Spirit Cask");
        helper.assertTrue(cask.tooCool(), "it's too cool here for Madeira");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == FortifiedWines.MADEIRA.get() && cask.getProgress() == 0, "so it doesn't age at all");
        Component status = SpiritCaskBlock.status(cask);
        helper.assertTrue(status.getContents() instanceof TranslatableContents text && text.getKey().endsWith(".too_cool"),
                "the cask should say it's too cool: " + status.getString());

        // An unlit furnace beside it doesn't help; a lit one does.
        helper.setBlock(BESIDE, Blocks.FURNACE);
        helper.assertTrue(cask.tooCool(), "a cold furnace doesn't warm it");
        helper.setBlock(BESIDE, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.LIT, true));
        helper.assertFalse(cask.tooCool(), "a lit furnace beside it does");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == FortifiedWines.VINTAGE_MADEIRA.get(), "it should age into Vintage Madeira, is " + cask.getSpirit());
        helper.setBlock(BESIDE, Blocks.AIR);

        // Port and sherry don't need the warmth.
        cask.drawOff();
        cask.addSpirit(new ItemStack(FortifiedWines.RUBY_PORT.get()));
        helper.assertFalse(cask.tooCool(), "port doesn't mind the cool");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == FortifiedWines.TAWNY_PORT.get(), "Ruby Port should age into Tawny Port, is " + cask.getSpirit());
        cask.drawOff();

        // With madeiraNeedsWarmth off, Madeira ages anywhere.
        Config.MADEIRA_NEEDS_WARMTH.set(false);
        try {
            cask.addSpirit(new ItemStack(FortifiedWines.MADEIRA.get()));
            cask.age(ticksFor(cask));
            helper.assertTrue(cask.getSpirit() == FortifiedWines.VINTAGE_MADEIRA.get(), "with the config off Madeira ages in the cool");
        } finally {
            Config.MADEIRA_NEEDS_WARMTH.set(true);
        }
        helper.succeed();
    }

    // --- Helpers

    private static SpiritCaskBlockEntity placeCask(GameTestHelper helper, CaskWood wood) {
        helper.setBlock(CASK, CaskWoods.cask(wood).get());
        return helper.getBlockEntity(CASK);
    }

    /** Ticks that age a spirit once at the cask's speed where it stands. */
    private static int ticksFor(SpiritCaskBlockEntity cask) {
        return (int) Math.ceil(SpiritCaskBlockEntity.agingTime() / cask.speed()) + 1;
    }

    /** Drinks {@code drink} the way a player does, through the events that add quality and finish. */
    private static void drink(Player player, ItemStack drink, GameTestHelper helper) {
        ItemStack copy = drink.copy();
        ItemStack left = drink.copy().finishUsingItem(helper.getLevel(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CASK)).inflate(3)).forEach(ItemEntity::discard);
    }
}
