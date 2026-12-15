package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * An ostrich: the biggest bird there is, on long bare legs with a long bare neck. Cocks are black with white wing and tail
 * plumes, hens a soft grey-brown. It lives wild on the savanna and breeds on wheat, beetroot, melon and sweet berries.
 *
 * <ul>
 *   <li>A hen lays a cream Ostrich Egg every day or two ({@code giantEggTime}).</li>
 *   <li>It sheds an Ostrich Plume now and then.</li>
 *   <li>It kicks back at whatever hurts it (hard), for five seconds, then lets it go; a chick only runs.</li>
 *   <li>Spooked or unhappy, it bounds over an ordinary fence.</li>
 * </ul>
 */
public class OstrichEntity extends RatiteEntity {
    private static final EntityDimensions CHICK_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.8F).withEyeHeight(0.7F);
    public OstrichEntity(EntityType<? extends OstrichEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new KickGoal());
        goalSelector.addGoal(2, new FenceLeapGoal(this, this::fenceLeaper, () -> null));
        goalSelector.addGoal(3, new PanicGoal(this, 1.6));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(Ratites.FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected int nextEggTime(RandomSource random) {
        int time = Ratites.giantEggTime();
        return time + random.nextInt(time + 1);
    }

    @Override
    protected ItemStack egg() {
        return new ItemStack(Ratites.OSTRICH_EGG.get());
    }

    @Override
    protected ItemStack feathers(int count) {
        return new ItemStack(Ratites.OSTRICH_PLUME.get(), count);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CHICK_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // It goes for whatever hurt it in the last five seconds (while it remembers it), and then lets it go.
        if (!level().isClientSide()) {
            LivingEntity attacker = getLastHurtByMob();
            if (!isBaby() && attacker != null && attacker.isAlive() && canAttack(attacker)) {
                if (getTarget() != attacker) {
                    setTarget(attacker);
                }
            } else if (getTarget() != null) {
                setTarget(null);
            }
        }
    }

    /** A kick: a hiss, then its attack damage. */
    @Override
    public boolean doHurtTarget(Entity target) {
        playSound(Ratites.OSTRICH_HISS.get(), 1.0F, getVoicePitch());
        return super.doHurtTarget(target);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        OstrichEntity chick = Ratites.OSTRICH.get().create(level);
        if (chick != null) {
            chick.setHen(random.nextBoolean());
        }
        return chick;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Ratites.OSTRICH_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Ratites.OSTRICH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Ratites.OSTRICH_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.6F : super.getVoicePitch();
    }

    /** A grown ostrich kicks at whatever hurt it; a chick only runs. */
    private final class KickGoal extends MeleeAttackGoal {
        KickGoal() {
            super(OstrichEntity.this, 1.3, true);
        }

        @Override
        public boolean canUse() {
            return !isBaby() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isBaby() && super.canContinueToUse();
        }
    }
}
