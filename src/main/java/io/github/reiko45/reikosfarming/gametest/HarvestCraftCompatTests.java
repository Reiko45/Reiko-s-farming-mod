package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-game tests, run with {@code ./gradlew runGameTestServer}. They are only registered when the
 * {@code neoforge.enabledGameTestNamespaces} property includes this mod, which the dev runs set,
 * so players never see them.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HarvestCraftCompatTests {
    private HarvestCraftCompatTests() {
    }

    /** HarvestCraft 2 crops and seeds show up in the shared c: tags this mod reads. */
    @GameTest(template = "empty")
    public static void harvestCraftCropsAreTagged(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.crop("tomato")) > 0,
                "c:crops/tomato should contain HarvestCraft's tomato");
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.seed("tomato")) > 0,
                "c:seeds/tomato should contain HarvestCraft's tomato seeds");
        helper.succeed();
    }

    /** HarvestCraft 2 Food Core cooking tools show up in their c: tags. */
    @GameTest(template = "empty")
    public static void harvestCraftToolsAreTagged(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            helper.succeed();
            return;
        }
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.TOOL_CUTTING_BOARD) > 0,
                "c:tool_cuttingboard should contain HarvestCraft's cutting board");
        helper.succeed();
    }
}
