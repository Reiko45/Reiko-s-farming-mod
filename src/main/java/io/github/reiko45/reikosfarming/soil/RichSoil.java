package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Rich soil: farmland with Vermicompost worked into it, for {@code vermicompostHarvests} harvests
 * of the crop on top. It is a little of everything, and adds to whatever fertilizer the farmland
 * has, since it is kept in the soil's memory rather than in the block:
 *
 * <ul>
 *   <li>crops on it grow faster ({@code richSoilGrowthChance});</li>
 *   <li>their silver and gold quality chances are multiplied by {@code richSoilQualityMultiplier};</li>
 *   <li>they never catch blight or pests ({@code richSoilKeepsCropsHealthy}).</li>
 * </ul>
 */
public final class RichSoil {
    /** Vermicompost covers the 3×3 of farmland around the block it is used on, like fertilizer. */
    public static final int RADIUS = 1;

    private RichSoil() {
    }

    /** Harvests that Vermicompost lasts. */
    public static int harvests() {
        return Config.VERMICOMPOST_HARVESTS.get();
    }

    /** Whether the farmland at {@code soil} has Vermicompost in it. */
    public static boolean isRich(Level level, BlockPos soil) {
        return Soils.get(level, soil).rich() > 0;
    }

    /**
     * The farmland Vermicompost used on {@code clicked} goes into: the block itself if it is
     * farmland, or the farmland under it if it is a crop. Null if neither.
     */
    @Nullable
    public static BlockPos soilFor(BlockGetter level, BlockPos clicked) {
        if (Soils.isFarmland(level.getBlockState(clicked))) {
            return clicked;
        }
        return Soils.isFarmland(level.getBlockState(clicked.below())) ? clicked.below() : null;
    }

    /**
     * Works Vermicompost into the 3×3 of farmland around {@code center}, topping each block up to
     * {@code vermicompostHarvests} harvests. Returns whether any farmland changed (and so whether
     * the Vermicompost should be used up).
     */
    public static boolean enrich(ServerLevel level, BlockPos center, @Nullable Player player) {
        int harvests = harvests();
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            BlockPos soil = pos.immutable();
            if (!Soils.isFarmland(level.getBlockState(soil)) || player != null && !level.mayInteract(player, soil)) {
                continue;
            }
            SoilMemory.Entry entry = Soils.get(level, soil);
            if (entry.rich() >= harvests) {
                continue;
            }
            Soils.set(level, soil, entry.withRich(harvests));
            level.sendParticles(ParticleTypes.COMPOSTER, soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5,
                    4, 0.3, 0.05, 0.3, 0.0);
            any = true;
        }
        if (any) {
            level.playSound(null, center, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        return any;
    }

    /** How much rich soil multiplies a harvest's silver and gold quality chances. */
    public static double qualityMultiplier() {
        return Config.RICH_SOIL_QUALITY_MULTIPLIER.get();
    }

    /** Whether the crop at {@code crop} is kept safe from blight and pests by rich soil under it. */
    public static boolean keepsCropHealthy(Level level, BlockPos crop) {
        return Config.RICH_SOIL_KEEPS_CROPS_HEALTHY.get() && isRich(level, crop.below());
    }

    /** Fired when a plant is about to roll whether it grows this tick: rich soil gives it another chance. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        BlockPos soil = SoilFertilizers.soilUnder(level, event.getPos(), state);
        if (soil != null && isRich(level, soil) && level.getRandom().nextDouble() < Config.RICH_SOIL_GROWTH_CHANCE.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }
}
