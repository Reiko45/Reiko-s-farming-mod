package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A hamster: a round golden thing with cheeks. It's asleep all day.
 *
 * <ul>
 *   <li>At night it goes about stuffing its cheek pouches with whatever seeds it finds lying about, up to {@value #CHEEKS} of them, until
 *       it's twice as wide as it was. One that trusts you empties them into your hand.</li>
 *   <li>With nothing in its cheeks, it's off in your pocket ({@linkplain SmallPets#POCKET_HAMSTER a hamster in the hand}), and into a
 *       {@linkplain HamsterCageBlock Hamster Cage}, where there's a wheel.</li>
 *   <li>Wild ones are golden. The other coats turn up when you breed them.</li>
 * </ul>
 */
public class HamsterEntity extends NightCritter {
    public static final List<String> COATS = List.of("golden", "cream", "banded", "grey", "white");
    /** How many seeds go into its cheeks. */
    public static final int CHEEKS = 32;
    /** How far off it smells a seed, in blocks. */
    public static final double SMELL = 10.0;
    private static final byte WON_OVER = 7;
    private static final byte STILL_WARY = 6;
    /** One in how many of its young have a coat neither parent has. */
    private static final int NEW_COAT = 4;

    private static final EntityDataAccessor<ItemStack> DATA_CHEEKS = SynchedEntityData.defineId(HamsterEntity.class, EntityDataSerializers.ITEM_STACK);

    private boolean trusting;
    /** Client side: how full its cheeks look, and how far curled up it is. */
    private final Ease sleep = new Ease(0.06F);
    private float cheeks;
    private float oldCheeks;

    public HamsterEntity(EntityType<? extends HamsterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new GatherGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHEEKS, ItemStack.EMPTY);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return 0;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof HamsterEntity pup) {
            pup.setTrusting(true);
            if (random.nextInt(NEW_COAT) == 0) {
                pup.setVariant(1 + random.nextInt(COATS.size() - 1));
            }
        }
        return young;
    }

    // --- Trust

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(trusting && entity instanceof Player) && super.isThreat(entity, range);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SmallPets.HAMSTER_FOOD);
    }

    // --- Its cheeks

    /** What it has in its cheeks. Works on the client too. Don't change the stack. */
    public ItemStack getCheeks() {
        return entityData.get(DATA_CHEEKS);
    }

    public void setCheeks(ItemStack stack) {
        entityData.set(DATA_CHEEKS, stack);
    }

    /** Stuffs as many of {@code stack} into its cheeks as go in. Doesn't change {@code stack}: returns how many went in. */
    public int stuff(ItemStack stack) {
        ItemStack there = getCheeks();
        if (isBaby() || !stack.is(SmallPets.HAMSTER_GATHERS) || !there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), CHEEKS - there.getCount());
        if (taken > 0) {
            setCheeks(stack.copyWithCount(there.getCount() + taken));
            playSound(SmallPets.HAMSTER_STUFF.get(), 0.7F, 0.9F + random.nextFloat() * 0.3F);
        }
        return Math.max(0, taken);
    }

    /** Out with the lot. */
    public ItemStack emptyCheeks() {
        ItemStack out = getCheeks().copy();
        setCheeks(ItemStack.EMPTY);
        return out;
    }

    /** How full they are, 0 to 1. Client side. */
    public float getFullness(float partialTick) {
        return oldCheeks + (cheeks - oldCheeks) * partialTick;
    }

    /** How far curled up asleep it is, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    /** A tick of it in its cage, for drawing it there. Client side. */
    public void poseCaged(boolean asleep) {
        tickCount++;
        sleep.tick(asleep);
        cheeks = getCheeks().getCount() / (float) CHEEKS;
        oldCheeks = cheeks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleep.tick(isAsleep());
            oldCheeks = cheeks;
            cheeks += (getCheeks().getCount() / (float) CHEEKS - cheeks) * 0.15F;
        }
    }

    // --- People

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (!trusting && isFood(stack)) {
            if (!client) {
                setAsleep(false);
                usePlayerItem(player, hand, stack);
                boolean won = random.nextInt(3) == 0;
                if (won) {
                    trusting = true;
                    setPersistenceRequired();
                }
                playSound(SmallPets.HAMSTER_STUFF.get(), 0.7F, 1.2F);
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (trusting && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!client) {
                if (!getCheeks().isEmpty()) {
                    ItemStack seeds = emptyCheeks();
                    playSound(SmallPets.HAMSTER_STUFF.get(), 0.8F, 0.7F);
                    player.getInventory().placeItemBackInInventory(seeds);
                } else {
                    pickUp(player);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    /** Into {@code player}'s pocket. */
    public void pickUp(Player player) {
        ItemStack stack = asItem();
        playSound(SmallPets.HAMSTER_SQUEAK.get(), 0.6F, 1.1F);
        discard();
        player.getInventory().placeItemBackInInventory(stack);
    }

    /** It, in the hand. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(SmallPets.POCKET_HAMSTER.get());
        KeptAnimal.putOn(stack, KeptAnimal.pack(this), getCustomName());
        return stack;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WON_OVER || id == STILL_WARY) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(id == WON_OVER ? ParticleTypes.HEART : ParticleTypes.SMOKE, getRandomX(0.9), getRandomY() + 0.2, getRandomZ(0.9),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- The rest

    /** What's in its cheeks isn't lost with it. */
    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!getCheeks().isEmpty()) {
            spawnAtLocation(emptyCheeks());
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SmallPets.HAMSTER_SQUEAK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SmallPets.HAMSTER_SQUEAK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SmallPets.HAMSTER_SQUEAK.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.02F, 1.8F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        if (!getCheeks().isEmpty()) {
            tag.put("Cheeks", getCheeks().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        setCheeks(tag.contains("Cheeks") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Cheeks")) : ItemStack.EMPTY);
    }

    /** Seeds on the ground: it can't leave them there. */
    private final class GatherGoal extends Goal {
        @Nullable
        private ItemEntity seeds;
        private int ticks;

        GatherGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wants(ItemEntity item) {
            ItemStack stack = item.getItem();
            return item.isAlive() && !item.hasPickUpDelay() && stack.is(SmallPets.HAMSTER_GATHERS)
                    && (getCheeks().isEmpty() || ItemStack.isSameItemSameComponents(getCheeks(), stack) && getCheeks().getCount() < CHEEKS);
        }

        private boolean isUpForIt() {
            return !isBaby() && isOut() && !isAsleep() && !isFleeing() && !isInLove() && SmallPets.hamstersGather();
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 20 > 1 || !isUpForIt()) {
                return false;
            }
            seeds = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SMELL, 3.0, SMELL), this::wants)
                    .stream().min(Comparator.comparingDouble(HamsterEntity.this::distanceToSqr)).orElse(null);
            return seeds != null;
        }

        @Override
        public boolean canContinueToUse() {
            return seeds != null && ticks < 240 && wants(seeds) && isUpForIt();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (seeds == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(seeds);
            if (ticks++ % 10 == 0) {
                getNavigation().moveTo(seeds, 1.2);
            }
            if (getNavigation().isDone()) {
                // A path ends in the middle of a block, which can be just out of reach of seeds in its corner: the last step it takes without one.
                getMoveControl().setWantedPosition(seeds.getX(), seeds.getY(), seeds.getZ(), 1.2);
            }
            if (distanceToSqr(seeds) < 1.1) {
                ItemStack stack = seeds.getItem();
                int taken = stuff(stack);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), getX(), getY() + 0.2, getZ(), 3, 0.1, 0.05, 0.1, 0.02);
                take(seeds, taken);
                if (taken >= stack.getCount()) {
                    seeds.discard();
                } else {
                    seeds.setItem(stack.copyWithCount(stack.getCount() - taken));
                }
                seeds = null;
            }
        }

        @Override
        public void stop() {
            seeds = null;
            getNavigation().stop();
        }
    }
}
