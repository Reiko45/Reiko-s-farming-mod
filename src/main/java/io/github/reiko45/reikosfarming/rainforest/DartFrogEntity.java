package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A poison dart frog: the size of a thumb, and as bright as a sweet, so nobody eats it by mistake.
 *
 * <ul>
 *   <li>It's poisonous to the touch: hit one, or pet one, with your bare hands and you'll feel it. Rub arrows on its back
 *       instead, up to {@value #ARROWS} at a time every {@code dartFrogArrowTime}, for Arrows of Poison. It isn't hurt.</li>
 *   <li>The poison comes from what it eats: one hatched on a farm isn't poisonous until it's had its first ants and termites.</li>
 *   <li>It licks the bugs off crops near it ({@code dartFrogPestRadius}).</li>
 *   <li>A pair fed termites has one tadpole. It rides on its parent's back until there's a {@linkplain BromeliadBlock Bromeliad} with
 *       room to leave it in.</li>
 * </ul>
 */
public class DartFrogEntity extends Animal {
    /** How many arrows can be rubbed on it at a time. */
    public static final int ARROWS = 4;
    /** How far off it goes for a Bromeliad, in blocks. */
    public static final int NURSERY_SEARCH = 14;
    /** How long it waits between hops, in ticks, at the least. */
    private static final int HOP_REST = 9;

    /** The kinds of them, and how many seconds of poison one's worth. */
    public enum Kind {
        /** Sky blue, with black spots down its back. */
        BLUE(5),
        /** Yellow all over: the most poisonous of them all. */
        GOLDEN(12),
        /** Red, in blue jeans. */
        STRAWBERRY(4),
        /** Mint green and black. */
        GREEN(4),
        /** Black, with broad yellow bands. */
        BUMBLEBEE(6);

        public static final int COUNT = values().length;
        private final int seconds;

        Kind(int seconds) {
            this.seconds = seconds;
        }

        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** How long somebody who has touched one is ill, in ticks. */
        public int poisonTime() {
            return seconds * 20;
        }

        public static Kind byId(int id) {
            return values()[Mth.clamp(id, 0, COUNT - 1)];
        }

        public static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getName().equals(name)) {
                    return kind;
                }
            }
            return BLUE;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(DartFrogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TADPOLE = SynchedEntityData.defineId(DartFrogEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(DartFrogEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean toxic = true;
    /** When arrows can be rubbed on it again: a game time. */
    private long arrowsAt;
    private int hopIn;
    /** How many crops it has licked clean. Not saved. */
    private int eaten;
    /** Client side: how far it's stretched out in a hop, and gone to sleep. */
    private final Ease leap = new Ease(0.34F);
    private final Ease sleep = new Ease(0.08F);

    public DartFrogEntity(EntityType<? extends DartFrogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new SleepGoal());
        goalSelector.addGoal(3, new NurseryGoal());
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(6, new PestGoal(this, Rainforest::frogPestRadius, () -> !isAsleep() && !isLeashed(), () -> { }, this::eatBug));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_TADPOLE, false);
        builder.define(DATA_ASLEEP, false);
    }

    // --- Looks

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, kind.ordinal());
    }

    /** Whether it's carrying a tadpole on its back. Works on the client too. */
    public boolean hasTadpole() {
        return entityData.get(DATA_TADPOLE);
    }

    public void setTadpole(boolean tadpole) {
        entityData.set(DATA_TADPOLE, tadpole);
    }

    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    // --- Poison

    /** Whether it's poisonous: those that have had ants and termites to eat are. */
    public boolean isToxic() {
        return toxic;
    }

    public void setToxic(boolean toxic) {
        this.toxic = toxic;
    }

    /** It has had some bugs: they're what it makes its poison of. */
    public void eatBug() {
        toxic = true;
        eaten++;
        heal(1.0F);
        playSound(SoundEvents.FROG_TONGUE, 0.5F, 1.6F);
    }

    /** How many crops it has licked clean. Not saved. */
    public int eaten() {
        return eaten;
    }

    /** {@code toucher} has touched its skin. Returns whether that did them any harm. */
    public boolean poison(LivingEntity toucher) {
        return toxic && Rainforest.dartFrogsPoison() && toucher.addEffect(new MobEffectInstance(MobEffects.POISON, getKind().poisonTime()), this);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            // With a sword or a stick you never touch it.
            if (source.isDirect() && source.getDirectEntity() instanceof LivingEntity attacker && attacker.getMainHandItem().isEmpty()) {
                poison(attacker);
            }
        }
        return hurt;
    }

    /** Whether there's poison enough on its back to rub arrows in. */
    public boolean hasPoisonToSpare() {
        return toxic && !isBaby() && level().getGameTime() >= arrowsAt;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.ARROW)) {
            if (level().isClientSide()) {
                return InteractionResult.CONSUME;
            }
            if (!hasPoisonToSpare()) {
                playSound(Rainforest.FROG_PEEP.get(), 0.6F, getVoicePitch() * 0.8F);
                return InteractionResult.CONSUME;
            }
            int arrows = Math.min(ARROWS, held.getCount());
            held.consume(arrows, player);
            ItemStack poisoned = new ItemStack(Items.TIPPED_ARROW, arrows);
            poisoned.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.POISON));
            if (!player.getInventory().add(poisoned)) {
                player.drop(poisoned, false);
            }
            arrowsAt = level().getGameTime() + Rainforest.frogArrowTime();
            playSound(SoundEvents.HONEYCOMB_WAX_ON, 0.6F, 1.5F);
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                poison(player);
                playSound(Rainforest.FROG_PEEP.get(), 0.7F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        if (isFood(stack)) {
            toxic = true; // that's where it comes from
        }
        super.usePlayerItem(player, hand, stack);
    }

    // --- Tadpoles

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Rainforest.DART_FROG_FOOD);
    }

    @Override
    public boolean canFallInLove() {
        return !hasTadpole() && super.canFallInLove();
    }

    /** There's no froglet yet: just a tadpole, that climbs up on this one's back. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        finalizeSpawnChildFromBreeding(level, mate, null);
        setTadpole(true);
        setPersistenceRequired();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        DartFrogEntity froglet = Rainforest.DART_FROG.get().create(level);
        if (froglet != null) {
            froglet.setKind(getKind());
        }
        return froglet;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            leap.tick(!onGround() && !isInWater() && !isPassenger());
            sleep.tick(isAsleep());
            if (toxic && random.nextInt(120) == 0 && !isAsleep()) {
                level().addParticle(ParticleTypes.EFFECT, getRandomX(0.4), getY() + 0.25, getRandomZ(0.4), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (hopIn > 0) {
            hopIn--;
        } else if (onGround() && !isInWater() && getNavigation().isInProgress() && zza > 0.0F) {
            hop();
        }
    }

    /** It hops the way it's going. */
    private void hop() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double far = getSpeed() > 0.2F ? 0.32 : 0.2;
        setDeltaMovement(forward.x * far, 0.24, forward.z * far);
        hasImpulse = true;
        hopIn = HOP_REST + random.nextInt(getSpeed() > 0.2F ? 3 : 12);
    }

    /** How far it's stretched out in a hop, 0 to 1. Client side. */
    public float getLeap(float partialTick) {
        return leap.at(partialTick);
    }

    /** How far gone it is, 0 (wide awake) to 1 (asleep). Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    // --- The rest

    /** A little party of them is all of one kind. */
    private static final class PartyData extends AgeableMob.AgeableMobGroupData {
        private final Kind kind;

        PartyData(Kind kind) {
            super(0.0F);
            this.kind = kind;
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        PartyData party = groupData instanceof PartyData data ? data : new PartyData(Kind.byId(random.nextInt(Kind.COUNT)));
        setKind(party.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, party);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Rainforest.FROG_PEEP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.0F + (random.nextFloat() - random.nextFloat()) * 0.15F + (isBaby() ? 0.4F : 0.0F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.FROG_STEP, 0.08F, 1.6F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getName());
        tag.putBoolean("Tadpole", hasTadpole());
        tag.putBoolean("Toxic", toxic);
        tag.putLong("ArrowsAt", arrowsAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setTadpole(tag.getBoolean("Tadpole"));
        toxic = !tag.contains("Toxic") || tag.getBoolean("Toxic");
        arrowsAt = tag.getLong("ArrowsAt");
    }

    // --- Goals

    /** It's up and about by day. */
    private final class SleepGoal extends Goal {
        SleepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && !isInWater() && !isInLove() && random.nextInt(reducedTickDelay(80)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && !isInWater() && isAsleep();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }

    /** It takes the tadpole on its back to the nearest Bromeliad with room in it. */
    private final class NurseryGoal extends Goal {
        private static final int GIVE_UP_TIME = 400;

        @Nullable
        private BlockPos bromeliad;
        @Nullable
        private Path path;
        private int ticks;
        private int nextLook;

        NurseryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean hasRoom(BlockPos pos) {
            BlockState state = level().getBlockState(pos);
            return state.getBlock() instanceof BromeliadBlock && state.getValue(BromeliadBlock.TADPOLE) == 0;
        }

        @Override
        public boolean canUse() {
            if (!hasTadpole() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(80);
            List<BlockPos> found = new ArrayList<>();
            BlockPos at = blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-NURSERY_SEARCH, -4, -NURSERY_SEARCH), at.offset(NURSERY_SEARCH, 5, NURSERY_SEARCH))) {
                if (hasRoom(pos)) {
                    found.add(pos.immutable());
                }
            }
            found.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
            for (BlockPos pos : found.subList(0, Math.min(4, found.size()))) {
                Path way = WayThere.plan(DartFrogEntity.this, pos, 0);
                if (way != null && way.canReach()) {
                    bromeliad = pos;
                    path = way;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return hasTadpole() && bromeliad != null && ticks < GIVE_UP_TIME && hasRoom(bromeliad);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().moveTo(path, 1.1);
        }

        @Override
        public void tick() {
            if (bromeliad == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(bromeliad);
            getLookControl().setLookAt(middle);
            if (distanceToSqr(middle) <= 1.1 * 1.1) {
                if (BromeliadBlock.putIn(level, bromeliad, getKind())) {
                    setTadpole(false);
                }
                bromeliad = null;
            } else if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, 1.0);
            }
        }

        @Override
        public void stop() {
            bromeliad = null;
            path = null;
            getNavigation().stop();
        }
    }
}
