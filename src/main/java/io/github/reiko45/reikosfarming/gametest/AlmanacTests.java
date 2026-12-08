package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the list of crops in the Farmer's Almanac. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlmanacTests {
    private AlmanacTests() {
    }

    @GameTest(template = "empty")
    public static void almanacListsVanillaCrops(GameTestHelper helper) {
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());

        Almanac.Entry wheat = find(helper, entries, Items.WHEAT_SEEDS);
        helper.assertTrue(wheat.kind() == Almanac.Kind.FIELD && wheat.produce() == Items.WHEAT && wheat.stages() == 8,
                "wheat: plant seeds, get wheat, 8 stages; got " + wheat);
        Almanac.Entry carrot = find(helper, entries, Items.CARROT);
        helper.assertTrue(carrot.produce() == Items.CARROT, "carrots are planted as themselves; got " + carrot);
        Almanac.Entry wart = find(helper, entries, Items.NETHER_WART);
        helper.assertTrue(wart.kind() == Almanac.Kind.SPECIAL, "nether wart has its own page; got " + wart);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void almanacListsHarvestCraftCropsAndFruit(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        Almanac.Entry tomato = find(helper, entries, item(HarvestCraftCompat.CROPS, "tomatoseeditem"));
        helper.assertTrue(tomato.produce() == item(HarvestCraftCompat.CROPS, "tomatoitem"),
                "HarvestCraft tomato seeds should grow tomatoes; got " + tomato);
        long harvestCraftCrops = entries.stream().filter(e -> e.modId().equals(HarvestCraftCompat.CROPS)).count();
        helper.assertTrue(harvestCraftCrops >= 90, "expected all of HarvestCraft's crops, found " + harvestCraftCrops);

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            Almanac.Entry cherry = find(helper, entries, item(HarvestCraftCompat.TREES, "cherryitem"));
            helper.assertTrue(cherry.kind() == Almanac.Kind.TREE && cherry.sapling() == item(HarvestCraftCompat.TREES, "cherry_sapling"),
                    "cherries should be tree fruit from the cherry sapling; got " + cherry);
        }
        helper.succeed();
    }

    private static Almanac.Entry find(GameTestHelper helper, List<Almanac.Entry> entries, Item seed) {
        Optional<Almanac.Entry> entry = entries.stream().filter(e -> e.seed() == seed).findFirst();
        helper.assertTrue(entry.isPresent(), "the almanac should have an entry planted from " + seed);
        return entry.get();
    }

    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
