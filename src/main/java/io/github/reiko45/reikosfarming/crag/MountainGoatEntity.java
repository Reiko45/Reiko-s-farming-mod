package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A mountain goat: shaggy and white, humped at the shoulder, bearded, with short black horns like daggers. See {@link CragAnimals}.
 *
 * <p>When its winter wool is ready to come away ({@code mountainGoatWoolTime}; twice as fast the day it's had its salt at a Salt Lick)
 * it finds a bush, a tree trunk or a fence post and rubs, and leaves tufts of Mountain Goat Wool there. Nobody shears a mountain goat;
 * but one that trusts you will stand to be brushed. Powder snow doesn't trouble it.
 */
public class MountainGoatEntity extends CragAnimal {
    /** How long it rubs, in ticks. */
    public static final int RUB_TIME = 70;
    /** How far off it looks for something to rub on. */
    public static final int RUB_SEARCH = 8;
    private static final List<String> COATS = List.of("white", "cream", "snowy");
    private static final EntityDataAccessor<Boolean> DATA_WOOLLY = SynchedEntityData.defineId(MountainGoatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RUBBING = SynchedEntityData.defineId(MountainGoatEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks till its wool is ready to come away. */
    private int woolTime;

    public MountainGoatEntity(EntityType<? extends MountainGoatEntity> type, Level level) {
        super(type, level);
        woolTime = CragAnimals.woolTime();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseAttributes().add(Attributes.MAX_HEALTH, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(6, new RubGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WOOLLY, true);
        builder.define(DATA_RUBBING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : 2;
    }

    // --- Wool

    /** Whether it's in its full, shaggy coat, ready to come away. Works on the client too. */
    public boolean isWoolly() {
        return entityData.get(DATA_WOOLLY);
    }

    public void setWoolly(boolean woolly) {
        entityData.set(DATA_WOOLLY, woolly);
        woolTime = woolly ? 0 : CragAnimals.woolTime();
    }

    public boolean isRubbing() {
        return entityData.get(DATA_RUBBING);
    }

    /** Its wool comes away: a tuft or two, there where it stands. Returns what it left. */
    public ItemStack shedWool(@Nullable Player brusher) {
        ItemStack wool = new ItemStack(CragAnimals.MOUNTAIN_GOAT_WOOL.get(), 1 + random.nextInt(2));
        setWoolly(false);
        FarmLedger.recordGoods(this, brusher, wool);
        spawnAtLocation(wool.copy(), 0.6F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, wool), getX(), getY(0.6), getZ(), 8, 0.3, 0.2, 0.3, 0.03);
        }
        return wool;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && !isWoolly() && !isBaby()) {
            woolTime -= RangeGame.saltedToday(this) ? 2 : 1;
            if (woolTime <= 0) {
                setWoolly(true);
            }
        }
    }

    /** One that trusts you stands to be brushed when its wool's ready; so nobody has to follow it up a mountain. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(AnimalCare.BRUSHES) && isTame() && !isBaby() && isWoolly()) {
            if (!level().isClientSide()) {
                shedWool(player);
                playSound(SoundEvents.BRUSH_GENERIC, 0.8F, 1.1F);
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(CragAnimals.MOUNTAIN_GOAT_FOOD);
    }

    /** Thick wool keeps the cold out. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return CragAnimals.MOUNTAIN_GOAT_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CragAnimals.MOUNTAIN_GOAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CragAnimals.MOUNTAIN_GOAT_DEATH.get();
    }

    @Override
    protected SoundEvent leapSound() {
        return SoundEvents.GOAT_LONG_JUMP;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Woolly", isWoolly());
        tag.putInt("WoolTime", woolTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Woolly")) {
            setWoolly(tag.getBoolean("Woolly"));
            woolTime = tag.getInt("WoolTime");
        }
    }

    /** Its wool itching to come away, it goes up to a bush, a trunk or a post and rubs against it. */
    private final class RubGoal extends Goal {
        @Nullable
        private BlockPos post;
        @Nullable
        private BlockPos beside;
        private int ticks;
        private int rubbed;

        RubGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isWoolly() || isBaby() || isBolting() || isLeashed() || isInLove() || random.nextInt(reducedTickDelay(200)) != 0) {
                return false;
            }
            return findPost();
        }

        /** The nearest thing to rub on it can stand beside. */
        private boolean findPost() {
            BlockPos at = blockPosition();
            double best = Double.MAX_VALUE;
            post = null;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-RUB_SEARCH, -2, -RUB_SEARCH), at.offset(RUB_SEARCH, 2, RUB_SEARCH))) {
                double distance = pos.distSqr(at);
                if (distance >= best || !level().getBlockState(pos).is(CragAnimals.GOATS_RUB_ON)) {
                    continue;
                }
                for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos next = pos.relative(side);
                    if (level().getBlockState(next).getCollisionShape(level(), next).isEmpty() && !level().getFluidState(next).is(FluidTags.WATER)
                            && !level().getBlockState(next.below()).getCollisionShape(level(), next.below()).isEmpty()) {
                        best = distance;
                        post = pos.immutable();
                        beside = next;
                        break;
                    }
                }
            }
            if (post == null) {
                return false;
            }
            var path = io.github.reiko45.reikosfarming.critter.WayThere.plan(MountainGoatEntity.this, beside, 0);
            return path != null && path.canReach();
        }

        @Override
        public boolean canContinueToUse() {
            return post != null && isWoolly() && !isBolting() && ticks < 400 && level().getBlockState(post).is(CragAnimals.GOATS_RUB_ON);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            rubbed = 0;
        }

        @Override
        public void stop() {
            entityData.set(DATA_RUBBING, false);
            post = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (post == null || beside == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 spot = Vec3.atBottomCenterOf(beside);
            double away = position().distanceToSqr(spot);
            if (rubbed == 0 && away > 0.6 && !(away < 2.6 && ticks > 10 && getNavigation().isDone())) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(beside, 0), 1.0);
                }
                return;
            }
            if (rubbed++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_RUBBING, true);
            }
            // Side on to it.
            Vec3 to = Vec3.atBottomCenterOf(post).subtract(position());
            float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI);
            setYRot(yaw);
            yBodyRot = yaw;
            if (rubbed % 14 == 1) {
                var rubbedOn = level.getBlockState(post);
                playSound(rubbedOn.getSoundType(level, post, MountainGoatEntity.this).getHitSound(), 0.5F, 0.8F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, rubbedOn), post.getX() + 0.5, getY(0.6), post.getZ() + 0.5, 5,
                        0.25, 0.2, 0.25, 0.02);
            }
            if (rubbed >= RUB_TIME) {
                shedWool(null);
            }
        }
    }
}
