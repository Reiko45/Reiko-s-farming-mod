package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A yellow perch: small, striped, and never alone. They're the easiest of all to catch, and hatch two at a time and grow fast in a pond.
 * With a pike about, or anyone else it doesn't like the look of, up goes the spiny fin on its back, and as often as not whatever has it in
 * its mouth spits it out.
 */
public class PerchEntity extends GameFishEntity {
    /** How near trouble has to be for it to bristle, and how long it goes on once it's gone. */
    private static final double BRISTLES = 5.0;
    private static final int COOLS_OFF = 50;

    private int bristling;
    /** How far up its fin is, on the client. */
    private float sail;
    private float sailO;

    public PerchEntity(EntityType<? extends PerchEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GameFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 3.0);
    }

    @Override
    public Item asFish() {
        return GameFish.RAW_PERCH.get();
    }

    @Override
    public int getMaxSchoolSize() {
        return 9;
    }

    /** Small fish grow up on less. */
    @Override
    public int fryMeals() {
        return Math.max(1, super.fryMeals() * 2 / 3);
    }

    @Override
    public int clutch() {
        return 2;
    }

    /** Always hungry. */
    @Override
    protected double keenness() {
        return level().isNight() ? 0.35 : 0.85;
    }

    /** Over weed, half way down. */
    @Override
    protected double likes(BlockPos pos) {
        double weed = GameFish.isWeedy(level(), pos) ? 0.8 : 0.0;
        return weed - 0.1 * Math.abs(SeaAnimal.surfaceOver(level(), pos) - pos.getY() - 2.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sailO = sail;
            sail += ((isBristling() ? 1.0F : 0.0F) - sail) * 0.4F;
            return;
        }
        bristling = Math.max(0, bristling - 1);
        if ((tickCount + getId()) % 10 == 0 && !isFry() && isInWater()) {
            boolean trouble = !level().getEntitiesOfClass(PikeEntity.class, getBoundingBox().inflate(BRISTLES), pike -> pike.isAlive() && !pike.isFry()).isEmpty()
                    || !level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SHY), player -> EntitySelector.NO_SPECTATORS.test(player) && !player.isCrouching()).isEmpty();
            if (trouble) {
                bristling = COOLS_OFF;
            }
        }
        setMood(bristling > 0 ? Mood.BRISTLING : Mood.CALM);
    }

    public boolean isBristling() {
        return getMood() == Mood.BRISTLING;
    }

    /** How far up the fin on its back is, from 0 to 1. */
    public float getSail(float partialTick) {
        return Mth.lerp(partialTick, sailO, sail);
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(GameFish.PERCH_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(GameFish.PERCH_FRY_BUCKET.get());
    }
}
