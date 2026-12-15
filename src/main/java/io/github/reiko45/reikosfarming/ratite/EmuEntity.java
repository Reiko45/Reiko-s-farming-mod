package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * An emu: a shaggy grey-brown bird a head shorter than an ostrich, with a bare blue neck and a deep drumming call. It lives
 * wild in the windswept savanna and the badlands' scrub, and breeds on wheat, beetroot, melon and sweet berries.
 *
 * <ul>
 *   <li>A hen lays a dark green Emu Egg a quarter more often than an ostrich hen.</li>
 *   <li>It drops a feather now and then.</li>
 *   <li>It's curious and gentle: hurt, it runs (fast) rather than kicking, and comes a long way for food.</li>
 *   <li>Spooked or unhappy, it bounds over an ordinary fence.</li>
 * </ul>
 */
public class EmuEntity extends RatiteEntity {
    private static final EntityDimensions CHICK_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.7F).withEyeHeight(0.6F);

    public EmuEntity(EntityType<? extends EmuEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FenceLeapGoal(this, this::fenceLeaper, () -> null));
        goalSelector.addGoal(2, new PanicGoal(this, 2.0));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, stack -> stack.is(Ratites.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected int nextEggTime(RandomSource random) {
        int time = Ratites.giantEggTime() * 3 / 4;
        return time + random.nextInt(time + 1);
    }

    @Override
    protected ItemStack egg() {
        return new ItemStack(Ratites.EMU_EGG.get());
    }

    @Override
    protected ItemStack feathers(int count) {
        return new ItemStack(Items.FEATHER, count);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CHICK_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        EmuEntity chick = Ratites.EMU.get().create(level);
        if (chick != null) {
            chick.setHen(random.nextBoolean());
        }
        return chick;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Ratites.EMU_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Ratites.EMU_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Ratites.EMU_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.7F : super.getVoicePitch();
    }
}
