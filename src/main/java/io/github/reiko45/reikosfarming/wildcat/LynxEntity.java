package io.github.reiko45.reikosfarming.wildcat;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lynx: a big grey cat of the northern woods, high behind, with black tufts on its ears, a barred ruff, a bob of a tail dipped in black and
 * paws like snowshoes. See {@link WildCats}.
 *
 * <ul>
 *   <li>It walks on powder snow as if it were stone, and goes faster over snow than off it. It's after hares.</li>
 *   <li>Foxes, coyotes, bobcats and the like want nothing to do with it: awake, it keeps them {@code lynxGuardRadius} blocks off. One that
 *       trusts you does that for the whole farm.</li>
 * </ul>
 */
public class LynxEntity extends SmallCatEntity {
    private static final List<String> COATS = List.of("winter", "summer", "pale");
    private static final ResourceLocation SNOWSHOES = ReikosFarming.id("lynx_snowshoes");

    public LynxEntity(EntityType<? extends LynxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 9.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Silver-grey in the snow, redder and spotted where there's none, and now and then a pale one. */
    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(8) == 0 ? 2 : level().getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition()) ? 0 : 1;
    }

    @Override
    protected TagKey<EntityType<?>> smallGame() {
        return WildCats.LYNX_PREY;
    }

    @Override
    protected double pounceNear() {
        return 2.0;
    }

    @Override
    protected double pounceFar() {
        return 6.0;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    /** Whether it's awake, grown and minding its patch. */
    public boolean isMindingItsPatch() {
        return !isAsleep() && !isBaby() && !isFleeing() && !isPassenger() && !isLeashed() && WildCats.lynxGuardRadius() > 0;
    }

    /** Every other hunter near its patch thinks better of it. Returns how many. */
    public int seeOffRivals() {
        int radius = WildCats.lynxGuardRadius();
        int gone = 0;
        for (PathfinderMob rival : level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(radius, 8.0, radius),
                other -> other != this && other.isAlive() && other.getType().is(WildCats.LYNX_RIVALS)
                        && !(other instanceof SmallCatEntity cat && cat.isTrusting()) && distanceToSqr(other) <= (double) radius * radius)) {
            if (rival instanceof PredatorEntity predator) {
                if (predator.isAsleep() || predator.isSeenOff() && predator.isFleeing()) {
                    continue;
                }
                predator.seeOff(position());
            } else {
                Herding.scare(rival, position());
            }
            gone++;
        }
        if (gone > 0) {
            playSound(WildCats.LYNX_CALL.get(), 1.2F, getVoicePitch());
        }
        return gone;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if ((tickCount + getId()) % 40 == 0 && isMindingItsPatch()) {
            seeOffRivals();
        }
        if ((tickCount + getId()) % 10 == 0) {
            AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                if (isOnSnow()) {
                    speed.addOrUpdateTransientModifier(new AttributeModifier(SNOWSHOES, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                } else {
                    speed.removeModifier(SNOWSHOES);
                }
            }
        }
    }

    /** Whether there's snow under its paws. */
    public boolean isOnSnow() {
        BlockPos at = blockPosition();
        BlockState in = getInBlockState();
        return in.is(BlockTags.SNOW) || level().getBlockState(at.below()).is(BlockTags.SNOW);
    }

    /** Nothing it would run from but a pack of dogs or a bear. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !entity.getType().is(WildCats.LYNX_RIVALS) && super.isThreat(entity, range);
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return WildCats.CAT_HISS.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : isTrusting() ? WildCats.CAT_PURR.get() : WildCats.LYNX_CALL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildCats.CAT_YOWL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildCats.CAT_YOWL.get();
    }
}
