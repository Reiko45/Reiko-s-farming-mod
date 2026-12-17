package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Horse Harrow: a spike-tooth harrow of the lever kind, two square sections of ash bars bristling with iron tines, dragged
 * flat over the ground on chains from an evener behind a horse, donkey, mule or camel. It's hitched, driven and set to work as
 * every {@link HorseImplementEntity horse-drawn tool} is. The lever on each section stands the tines up to bite, or lays them
 * back so it rides over the ground on its bars, leaving it be.
 *
 * <p>With its tines up, going forward with someone riding or leading the animal, it harrows a strip {@code horseHarrowWidth}
 * rows wide: bare farmland (nothing sown in it yet) has its clods broken up into a fine seedbed. The crop sown in a fine seedbed
 * comes on faster ({@code seedbedGrowthChance}, see {@link HorseHarrows}), until it's harvested. Crops already growing, and
 * anything else, it rides over. The animal leans into its traces a little ({@code horseHarrowDrag}) and gets hungry twice as
 * fast.
 */
public class HorseHarrowEntity extends HorseImplementEntity {
    /** How far its front, where the evener hangs on its chains, is ahead of its middle. */
    public static final double NOSE_FORWARD = 24.0 / 16.0;

    public HorseHarrowEntity(EntityType<? extends HorseHarrowEntity> type, Level level) {
        super(type, level);
    }

    /** The harrow {@code animal} is pulling, if it's pulling one. */
    @Nullable
    public static HorseHarrowEntity of(Entity animal) {
        return pulledBy(animal, HorseHarrowEntity.class);
    }

    @Override
    protected String kind() {
        return "harrow";
    }

    @Override
    protected Item implementItem() {
        return HorseHarrows.ITEM.get();
    }

    @Override
    public double noseForward() {
        return NOSE_FORWARD;
    }

    @Override
    public int width() {
        return HorseHarrows.width();
    }

    @Override
    public double drag() {
        return HorseHarrows.drag();
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.ROOTED_DIRT_BREAK;
    }

    @Override
    protected boolean workAt(ServerLevel level, BlockPos ground, Player driver) {
        return harrow(level, ground, driver);
    }

    /**
     * Harrows the farmland at {@code ground} for {@code driver}, if nothing's sown in it yet, it isn't harrowed already, and the
     * driver may change it: its clods break up into a fine seedbed. Returns whether it did.
     */
    public static boolean harrow(ServerLevel level, BlockPos ground, Player driver) {
        BlockState soil = level.getBlockState(ground);
        if (!Soils.isFarmland(soil) || !level.getBlockState(ground.above()).isAir() || HorseHarrows.isSeedbed(level, ground)
                || !AttachmentEntity.mayChange(level, ground, driver)) {
            return false;
        }
        HorseHarrows.makeSeedbed(level, ground);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), ground.getX() + 0.5,
                ground.getY() + 1.0, ground.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        return true;
    }
}
