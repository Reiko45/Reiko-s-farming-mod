package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

/** Tests for the Reiko's Farming creative tab. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CreativeTabTests {
    private CreativeTabTests() {
    }

    @GameTest(template = "empty")
    public static void everyItemIsInTheModsOwnTab(GameTestHelper helper) {
        Set<Item> listed = ModRegistries.creativeTabItems().stream().map(DeferredItem::get).collect(Collectors.toSet());
        for (var entry : ModRegistries.ITEMS.getEntries()) {
            // Fruit wines of HarvestCraft 2 fruit (and perry), and Banana Bread, only show when their fruit is in the game.
            boolean hidden = Winery.hiddenFromTab(entry.get()) || Pastries.hiddenFromTab(entry.get());
            helper.assertTrue(listed.contains(entry.get()) != hidden,
                    entry.getId() + (hidden ? " should stay out of" : " should be in") + " the Reiko's Farming tab");
        }

        var parameters = new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), false,
                helper.getLevel().registryAccess());
        CreativeModeTab tab = ModRegistries.FARMING_TAB.get();
        tab.buildContents(parameters);
        for (Item item : listed) {
            // Full glasses show with a drink in them.
            helper.assertTrue(tab.contains(Drinkware.example(item)), BuiltInRegistries.ITEM.getKey(item) + " should show in the tab");
        }

        // And only there: none of the mod's items are in the vanilla tabs.
        for (var key : java.util.List.of(CreativeModeTabs.TOOLS_AND_UTILITIES, CreativeModeTabs.FUNCTIONAL_BLOCKS,
                CreativeModeTabs.BUILDING_BLOCKS)) {
            CreativeModeTab vanilla = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
            vanilla.buildContents(parameters);
            for (Item item : listed) {
                helper.assertFalse(vanilla.contains(new ItemStack(item)),
                        BuiltInRegistries.ITEM.getKey(item) + " should not be in " + key.location());
            }
        }
        helper.succeed();
    }
}
