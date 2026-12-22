package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.predator.PouncingCatEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A snow leopard: smoky white with open black rosettes, pale green eyes, great furry paws and a tail as long as itself, that it
 * wraps round its nose to sleep. See {@link CragAnimals}.
 *
 * <p>It hunts at night as a bobcat does, and goes over an ordinary fence as easily (a Game Fence or a roof stops it), but it's after
 * bigger game: sheep and goats, tame or wild, and marmots. Having crept near enough it springs, {@value #POUNCE_FAR} blocks at a
 * bound, uphill or down. One kill does it for {@code snowLeopardHuntDays} days. It's a ghost: it never harms people, and it's off if
 * a dog, a guard animal or a marmot's whistle gives it away.
 */
public class SnowLeopardEntity extends PouncingCatEntity {
    /** From how near, and how far, it springs on its prey, in blocks. */
    public static final double POUNCE_NEAR = 2.5;
    public static final double POUNCE_FAR = 7.0;
    private static final List<String> COATS = List.of("smoke", "pale", "golden");

    /** The day of its last kill. */
    private long lastKillDay = Long.MIN_VALUE;

    public SnowLeopardEntity(EntityType<? extends SnowLeopardEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 14.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Smoky grey mostly, some paler, a few with gold in it. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 12 ? 2 : roll < 40 ? 1 : 0;
    }

    @Override
    public int getMaxFallDistance() {
        return CragAnimal.DROP;
    }

    // --- Hunting

    @Override
    public boolean isPrey(LivingEntity entity) {
        return Predators.isFairGame(entity) && entity.getType().is(CragAnimals.SNOW_LEOPARD_PREY);
    }

    /** Not again till it's hungry: every {@code snowLeopardHuntDays} days. */
    @Override
    public boolean hunts() {
        return super.hunts() && (lastKillDay == Long.MIN_VALUE || Badgers.dayOf(level()) - lastKillDay >= CragAnimals.leopardHuntDays());
    }

    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        lastKillDay = Badgers.dayOf(level());
    }

    @Override
    protected double pounceNear() {
        return POUNCE_NEAR;
    }

    @Override
    protected double pounceFar() {
        return POUNCE_FAR;
    }

    /** Far too big for a Live Trap, and too canny. */
    @Override
    public boolean isBait(ItemStack stack) {
        return false;
    }

    // --- The rest

    @Override
    protected SoundEvent getAlarmSound() {
        return CragAnimals.SNOW_LEOPARD_CHUFF.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : CragAnimals.SNOW_LEOPARD_CHUFF.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return CragAnimals.SNOW_LEOPARD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CragAnimals.SNOW_LEOPARD_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lastKillDay != Long.MIN_VALUE) {
            tag.putLong("LastKillDay", lastKillDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastKillDay = tag.contains("LastKillDay") ? tag.getLong("LastKillDay") : Long.MIN_VALUE;
    }
}
