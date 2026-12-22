package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A walleye, with big pale eyes made for the dark that shine like a cat's. By day it lies low where the water's deepest and won't look at
 * a line; at night, or in the rain, it comes up into the shallows and feeds.
 */
public class WalleyeEntity extends GameFishEntity {
    public WalleyeEntity(EntityType<? extends WalleyeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GameFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 6.0);
    }

    @Override
    public Item asFish() {
        return GameFish.RAW_WALLEYE.get();
    }

    @Override
    public int getMaxSchoolSize() {
        return 4;
    }

    @Override
    protected double keenness() {
        return isDim() ? 0.8 : 0.12;
    }

    @Override
    protected double likes(BlockPos pos) {
        double deep = SeaAnimal.surfaceOver(level(), pos) - pos.getY();
        return isDim() ? -0.5 * Math.abs(deep - 1.5) : 0.5 * Math.min(deep, 12.0);
    }

    @Override
    protected int stay(RandomSource random) {
        return isDim() ? 10 + random.nextInt(40) : 200 + random.nextInt(300);
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(GameFish.WALLEYE_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(GameFish.WALLEYE_FRY_BUCKET.get());
    }
}
