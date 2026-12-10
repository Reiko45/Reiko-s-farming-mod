package io.github.reiko45.reikosfarming.crossbreeding;

import io.github.reiko45.reikosfarming.Config;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rare mutations. When a hybrid sprouts on Crop Sticks there is a small chance
 * ({@code mutationChance}) that it comes up as the hybrid's shiny form instead. Each shiny parent
 * of the cross doubles that chance.
 *
 * <p>A shiny crop is better than a plain one in every way:
 * <ul>
 *   <li>it sparkles, and glows a little once ripe ({@link HybridCropBlock});</li>
 *   <li>it grows twice as fast ({@link HybridCropBlock#randomTick});</li>
 *   <li>it gives one more crop a harvest, and its seeds are shiny too (its loot table);</li>
 *   <li>its silver and gold quality chances are multiplied by {@code shinyQualityMultiplier}
 *       ({@link io.github.reiko45.reikosfarming.quality.CropQualityModifier});</li>
 *   <li>it never gets blight or pests (it is left out of {@code reikosfarming:disease_prone}).</li>
 * </ul>
 * In crossbreeding a shiny crop counts as its plain self, so shiny parents make the same crosses.
 */
public final class Mutations {
    /** Shiny parents past this many don't raise the chance any more: a cross has two parents. */
    public static final int MAX_SHINY_PARENTS = 2;

    private Mutations() {
    }

    /** Whether a block is a hybrid's shiny form. */
    public static boolean isShiny(BlockState state) {
        return state.getBlock() instanceof HybridCropBlock crop && crop.isShiny();
    }

    /** A shiny crop as its plain form at the same age, for matching crosses. Anything else is returned as it is. */
    public static BlockState plainForm(BlockState state) {
        if (!isShiny(state)) {
            return state;
        }
        HybridCropBlock shiny = (HybridCropBlock) state.getBlock();
        return HybridCrops.of(shiny).map(hybrid -> hybrid.crop().get().getStateForAge(shiny.getAge(state))).orElse(state);
    }

    /** The shiny form of a crop, if it is a hybrid that has one. */
    public static Optional<CropBlock> shinyForm(Block crop) {
        return HybridCrops.of(crop).map(hybrid -> hybrid.shinyCrop().get());
    }

    /** "Shiny Sunroot": a shiny crop's name, from its plain form's produce. */
    public static Component shinyName(Block shinyCrop) {
        Block plain = HybridCrops.of(shinyCrop).<Block>map(hybrid -> hybrid.crop().get()).orElse(shinyCrop);
        return Component.translatable("mutation.reikosfarming.shiny", Crossbreeding.cropName(plain));
    }

    /** The chance that a sprout mutates, at the configured base chance. */
    public static double chance(int shinyParents) {
        return chance(Config.MUTATION_CHANCE.get(), shinyParents);
    }

    /** {@code baseChance}, doubled for each shiny parent (at most two), and never more than 1. */
    public static double chance(double baseChance, int shinyParents) {
        int doublings = Math.max(0, Math.min(MAX_SHINY_PARENTS, shinyParents));
        return Math.min(1.0, baseChance * (1 << doublings));
    }

    /** How much a shiny crop multiplies its harvest's quality chances. */
    public static double qualityMultiplier() {
        return Config.SHINY_QUALITY_MULTIPLIER.get();
    }
}
