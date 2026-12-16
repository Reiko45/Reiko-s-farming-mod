package io.github.reiko45.reikosfarming.clippings;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.soil.SoilMemory;
import io.github.reiko45.reikosfarming.soil.Soils;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;

/**
 * Mulch on farmland: a layer of chopped clippings over the soil that keeps the damp in. Mulched farmland stays moist with no water
 * near it, as if it were by water, for a few harvests ({@code mulchHarvests}); each ripe harvest of the crop on it uses one up, as
 * with Vermicompost. The soil remembers it (see {@link SoilMemory}), and the soil report shows how many harvests are left. Mulch
 * comes off with the farmland: trampled or dug up, the soil forgets it.
 */
public final class Mulch {
    /** Mulch covers the 3×3 of farmland around the block it's spread on, like fertilizer. */
    public static final int RADIUS = 1;

    private Mulch() {
    }

    /** Harvests that Mulch lasts. */
    public static int harvests() {
        return Config.MULCH_HARVESTS.get();
    }

    /** Whether the farmland at {@code soil} is mulched. */
    public static boolean isMulched(Level level, BlockPos soil) {
        return Soils.get(level, soil).mulch() > 0;
    }

    /**
     * Whether the farmland at {@code soil} keeps moist under its mulch, so it doesn't dry out away from water. Asked by vanilla
     * farmland as it checks for water nearby (see {@link io.github.reiko45.reikosfarming.mixin.FarmBlockMixin}).
     */
    public static boolean keepsMoist(LevelReader level, BlockPos soil) {
        return level instanceof Level real && !real.isClientSide() && isMulched(real, soil);
    }

    /**
     * Spreads Mulch over the 3×3 of farmland around {@code center}, topping each block up to {@code mulchHarvests} harvests. Returns
     * whether any farmland changed (and so whether the Mulch should be used up).
     */
    public static boolean spread(ServerLevel level, BlockPos center, @Nullable Player player) {
        int harvests = harvests();
        if (harvests <= 0) {
            return false;
        }
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            BlockPos soil = pos.immutable();
            if (!Soils.isFarmland(level.getBlockState(soil)) || player != null && !level.mayInteract(player, soil)) {
                continue;
            }
            SoilMemory.Entry entry = Soils.get(level, soil);
            if (entry.mulch() >= harvests) {
                continue;
            }
            Soils.set(level, soil, entry.withMulch(harvests));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                    soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.0);
            any = true;
        }
        if (any) {
            level.playSound(null, center, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 1.1F);
        }
        return any;
    }
}
