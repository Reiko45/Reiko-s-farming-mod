package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A mason bee: a small, quick, solitary bee in dark metallic blue, the orchard bee of early spring. It never flies far from home,
 * so it pollinates the trees and bushes right round its {@link MasonBeeHouseBlockEntity Mason Bee House} all the better.
 *
 * <p>It flies on fine days, and is in out of the rain. Like honeybees it finds its way by the open sky, so it's no use under glass.
 */
public class MasonBeeEntity extends WildBee {
    public MasonBeeEntity(EntityType<? extends MasonBeeEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return 0.11;
    }

    @Override
    protected int forageRange() {
        return Config.MASON_BEE_RADIUS.get();
    }

    /** Out by day, and only when it's dry (or it's under a roof). */
    @Override
    public boolean isFlyingWeather() {
        return level().isDay() && !(level().isRaining() && level().canSeeSky(blockPosition()));
    }

    @Override
    protected boolean isNest(BlockEntity blockEntity) {
        return blockEntity instanceof MasonBeeHouseBlockEntity;
    }

    @Override
    protected void enterNest(BlockEntity nest) {
        ((MasonBeeHouseBlockEntity) nest).foragerHome();
    }

    @Override
    protected void lostFromNest(BlockEntity nest) {
        ((MasonBeeHouseBlockEntity) nest).adultLost();
    }

    @Override
    protected ItemStack caughtStack() {
        return new ItemStack(WildBees.MASON_BEE.get());
    }

    @Override
    protected int tripLength() {
        return 8;
    }

    /** A thin, high whine. */
    @Override
    public float getVoicePitch() {
        return 1.5F + (random.nextFloat() - random.nextFloat()) * 0.1F;
    }
}
