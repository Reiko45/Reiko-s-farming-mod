package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.cave.CaveAnimals;
import io.github.reiko45.reikosfarming.coralreef.CoralReef;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the voices of the small and wet animals: those that are silent in real life say nothing on their own, and those
 * that bark, grunt or chirp when they are caught do it here too.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WildVoiceTests {
    private WildVoiceTests() {
    }

    /** What an animal of this kind says while something happens to it. */
    private static List<ResourceLocation> heard(GameTestHelper helper, EntityType<? extends Mob> type, Consumer<Mob> what) {
        Mob animal = helper.spawnWithNoFreeWill(type, new BlockPos(2, 1, 2));
        AABB here = animal.getBoundingBox().inflate(1.0);
        List<ResourceLocation> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ears = event -> {
            if (event.getLevel() == helper.getLevel() && here.contains(event.getPosition()) && event.getSound() != null) {
                heard.add(event.getSound().value().getLocation());
            }
        };
        NeoForge.EVENT_BUS.addListener(ears);
        try {
            what.accept(animal);
        } finally {
            NeoForge.EVENT_BUS.unregister(ears);
            animal.discard();
        }
        return heard;
    }

    @GameTest(template = "empty", batch = "quiet_animals")
    public static void silentAnimalsSayNothingOnTheirOwn(GameTestHelper helper) {
        List<Supplier<? extends EntityType<? extends Mob>>> silent = List.of(CaveAnimals.SALAMANDER, BigReptiles.PYTHON, BigReptiles.IGUANA,
                BigReptiles.CHAMELEON, DesertAnimals.RATTLESNAKE, CoralReef.CLEANER_SHRIMP, DeepSea.LOBSTER, ReefLife.HERMIT_CRAB);
        for (Supplier<? extends EntityType<? extends Mob>> type : silent) {
            List<ResourceLocation> heard = heard(helper, type.get(), Mob::playAmbientSound);
            helper.assertTrue(heard.isEmpty(), "A silent animal shouldn't say anything, but " + EntityType.getKey(type.get()) + " said " + heard);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "caught_animals")
    public static void piranhasCatfishAndHermitCrabsComplainWhenHurt(GameTestHelper helper) {
        complains(helper, RiverLife.PIRANHA.get(), RiverLife.PIRANHA_BARK.getId());
        complains(helper, WarmWaterFish.CATFISH.get(), WarmWaterFish.CATFISH_GRUNT.getId());
        complains(helper, ReefLife.HERMIT_CRAB.get(), ReefLife.CRAB_CHIRP.getId());
        helper.succeed();
    }

    private static void complains(GameTestHelper helper, EntityType<? extends Mob> type, ResourceLocation voice) {
        List<ResourceLocation> heard = heard(helper, type, animal -> animal.hurt(animal.damageSources().generic(), 0.5F));
        helper.assertTrue(!heard.isEmpty() && heard.getFirst().equals(voice), EntityType.getKey(type) + " should say " + voice + " first when it is hurt, not " + heard);
    }
}
