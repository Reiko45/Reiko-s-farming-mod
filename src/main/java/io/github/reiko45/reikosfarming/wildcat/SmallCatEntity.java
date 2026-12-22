package io.github.reiko45.reikosfarming.wildcat;

import io.github.reiko45.reikosfarming.crawly.CrawlyEntity;
import io.github.reiko45.reikosfarming.critter.Lounger;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.predator.PouncingCatEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What servals, caracals, lynx, Pallas's cats and sand cats have in common. See {@link WildCats}.
 *
 * <ul>
 *   <li>Each hunts small game of its own at night, creeping up on it and springing. The bigger ones take poultry too, as a bobcat does, as
 *       long as {@code wildCatsTakePoultry} is on.</li>
 *   <li>Crouch, and hold out raw meat or fish: it may trust you ({@code wildCatTrustChance}). One that has played with a
 *       {@link FeatherLureItem Feather Lure} first is easier won. It settles where it was won over, never touches livestock again, and keeps
 *       hunting.</li>
 *   <li>One that trusts you sits and stands when you touch it, makes its home where you had it sit, and can be bred with raw meat.</li>
 * </ul>
 */
public abstract class SmallCatEntity extends PouncingCatEntity implements Lounger {
    /** How far from where it lives it goes, in blocks. */
    public static final int RANGE = 16;
    /** How long it plays after a lure's been twitched, in ticks, and how close it comes to it. */
    public static final int PLAY_TIME = 60;
    private static final double PLAY_NEAR = 3.2;
    /** How much each time it has played adds to the chance of winning it over, and for how many times that counts. */
    public static final double PLAY_BONUS = 0.15;
    public static final int MOST_PLAYS = 4;
    /** How much sooner a kitten that plays grows up, in ticks. */
    private static final int KITTEN_GROWS = 200;
    /** How long one that trusts people rests after a kill, in ticks. */
    public static final int HUNT_REST = 400;
    private static final byte WON_OVER = 18;
    private static final byte STILL_WARY = 6;
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(SmallCatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SITTING = SynchedEntityData.defineId(SmallCatEntity.class, EntityDataSerializers.BOOLEAN);

    /** Where it has settled, or null. */
    @Nullable
    private BlockPos home;
    /** How often it has played with a lure. */
    private int plays;
    private long playUntil;
    @Nullable
    private Player playmate;
    private long nextHunt;
    /** Client side: how far it is into each pose. */
    private final Ease sleeping = new Ease(0.05F);
    private final Ease sitting = new Ease(0.1F);
    private final Ease crouching = new Ease(0.12F);
    private final Ease springing = new Ease(0.34F);

    protected SmallCatEntity(EntityType<? extends SmallCatEntity> type, Level level) {
        super(type, level);
    }

    // --- What each kind says about itself

    /** The small game it hunts, tame or wild. */
    protected abstract TagKey<EntityType<?>> smallGame();

    /** Whether it takes poultry and the like while it's wild. */
    protected boolean isPoacher() {
        return WildCats.takePoultry();
    }

    /** Whether it can be won over at all. */
    public boolean canBeWon() {
        return true;
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(0, new SitGoal());
        goals.addGoal(1, new PlayGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRUSTING, false);
        builder.define(DATA_SITTING, false);
    }

    // --- Trust, and a home

    /** Whether it has been won over, or was born to one that had. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
    }

    /** Whether it's sitting where it was told to. Works on the client too. */
    public boolean isSitting() {
        return entityData.get(DATA_SITTING);
    }

    public void setSitting(boolean sit) {
        entityData.set(DATA_SITTING, sit);
        if (sit) {
            setStalking(false);
            getNavigation().stop();
        }
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** It settles at {@code pos}, and won't wander far from there; or nowhere, for null. */
    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            restrictTo(home, RANGE);
        } else {
            clearRestriction();
        }
    }

    /**
     * One that trusts people doesn't mind them, nor the dogs and iron golems that go with them; nor does one at play mind whoever has the lure.
     */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        boolean known = entity instanceof Player ? isTrusting() || isPlaying()
                : isTrusting() && (entity instanceof TamableAnimal pet && pet.isTame() || entity instanceof IronGolem);
        return !known && super.isThreat(entity, range);
    }

    /** Only one that trusts whoever holds it out. */
    @Override
    public boolean isFood(ItemStack stack) {
        return isTrusting() && stack.is(WildCats.CAT_FOOD);
    }

    /** The chance that a meal out of someone's hand wins it over just now. */
    public double trustChance() {
        return Math.min(1.0, WildCats.trustChance() + PLAY_BONUS * Math.min(MOST_PLAYS, plays));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTrusting()) {
            if (!stack.is(WildCats.CAT_FOOD) || !canBeWon()) {
                return super.mobInteract(player, hand);
            }
            if (!level().isClientSide()) {
                boolean won = random.nextDouble() < trustChance();
                usePlayerItem(player, hand, stack);
                setAsleep(false);
                playSound(SoundEvents.CAT_EAT, 0.7F, getVoicePitch());
                setPersistenceRequired();
                if (won) {
                    winOver();
                }
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                heal(6.0F);
                playSound(SoundEvents.CAT_EAT, 0.7F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                setAsleep(false);
                setSitting(!isSitting());
                if (isSitting()) {
                    setHome(blockPosition());
                }
                playSound(SoundEvents.CAT_PURR, 0.6F, getVoicePitch());
                player.displayClientMessage(Component.translatable(isSitting() ? "entity.reikosfarming.small_cat.settles" : "entity.reikosfarming.small_cat.roams",
                        getDisplayName(), RANGE), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It trusts people from now on, and lives here. */
    public void winOver() {
        setTrusting(true);
        setPersistenceRequired();
        setHome(blockPosition());
        setStalking(false);
    }

    /** One bred by hand trusts people from the start, and lives where its mother does. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof SmallCatEntity kitten) {
            kitten.setTrusting(isTrusting());
            kitten.setHome(home);
            kitten.setPersistenceRequired();
        }
        return young;
    }

    // --- Playing

    /** {@code player} twitches a lure where it can see it: it comes to play. Returns whether it does. */
    public boolean tease(Player player) {
        if (isAsleep() && !isTrusting() || isSitting() || isFleeing() || isInLove() || isPassenger()) {
            return false;
        }
        setAsleep(false);
        playmate = player;
        playUntil = level().getGameTime() + PLAY_TIME;
        return true;
    }

    /** Whether it's after somebody's lure. */
    public boolean isPlaying() {
        return playmate != null && playmate.isAlive() && level().getGameTime() < playUntil;
    }

    /** How often it has played with a lure. */
    public int plays() {
        return plays;
    }

    /** It has the feathers in its claws for a moment. */
    public void catchLure() {
        plays++;
        if (isBaby()) {
            ageUp(KITTEN_GROWS / 20, true);
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)), getX(), getY() + getBbHeight(), getZ(), 5, 0.2, 0.2, 0.2, 0.05);
            if (plays <= MOST_PLAYS || isTrusting()) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() + 0.2, getZ(), 3, 0.25, 0.15, 0.25, 0.0);
            }
        }
        playSound(SoundEvents.CAT_HISS, 0.2F, 1.8F);
    }

    // --- Hunting

    /** Its own small game; and while it's wild, what a bobcat takes. */
    @Override
    public boolean isPrey(LivingEntity entity) {
        if (entity.getType().is(smallGame())) {
            return Predators.isFairGame(entity) && !(entity instanceof CrawlyEntity crawly && crawly.isTrusting());
        }
        return !isTrusting() && isPoacher() && super.isPrey(entity);
    }

    /** One that trusts people takes no notice of how many it's had, only rests a while after each. */
    @Override
    public int killsLeft() {
        return isTrusting() ? 1 : super.killsLeft();
    }

    @Override
    public boolean hunts() {
        return !isSitting() && !isPlaying() && level().getGameTime() >= nextHunt && super.hunts();
    }

    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        heal(3.0F);
        nextHunt = level().getGameTime() + HUNT_REST;
    }

    /** Small game doesn't stand a chance. */
    @Override
    public void bite(LivingEntity prey) {
        if (prey.getType().is(smallGame()) && prey.getMaxHealth() <= 20.0F) {
            prey.hurt(damageSources().mobAttack(this), prey.getMaxHealth() * 2.0F);
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.FOX_BITE, 0.8F, 1.2F);
            if (!prey.isAlive()) {
                onKill(prey);
            }
            return;
        }
        super.bite(prey);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(WildCats.CAT_FOOD);
    }

    /** One that's at home doesn't walk into traps. */
    @Override
    public boolean wantsBait() {
        return !isTrusting() && super.wantsBait();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setSitting(false);
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleeping.tick(isAsleep());
            sitting.tick(isSitting() && !isAsleep());
            crouching.tick(isStalking() || isLowDown());
            springing.tick(isLeaping());
        }
    }

    /** Whether it's flat to the ground for some reason besides creeping up on something. */
    protected boolean isLowDown() {
        return false;
    }

    @Override
    public float getSleep(float partialTick) {
        return sleeping.at(partialTick);
    }

    @Override
    public float getSitting(float partialTick) {
        return sitting.at(partialTick);
    }

    @Override
    public float getCrouch(float partialTick) {
        return crouching.at(partialTick);
    }

    @Override
    public float getSpring(float partialTick) {
        return springing.at(partialTick);
    }

    // --- The rest

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STILL_WARY) {
            puff(ParticleTypes.SMOKE);
        } else if (id == WON_OVER) {
            puff(ParticleTypes.HEART);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void puff(ParticleOptions particle) {
        for (int i = 0; i < 6; i++) {
            level().addParticle(particle, getRandomX(1.0), getRandomY() + 0.3, getRandomZ(1.0), random.nextGaussian() * 0.02,
                    random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? 1.5F : 0.95F + random.nextFloat() * 0.1F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", isTrusting());
        tag.putBoolean("Sitting", isSitting());
        tag.putInt("Plays", plays);
        tag.putLong("NextHunt", nextHunt);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTrusting(tag.getBoolean("Trusting"));
        setSitting(tag.getBoolean("Sitting"));
        plays = tag.getInt("Plays");
        nextHunt = tag.getLong("NextHunt");
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
    }

    /** Told to sit, it sits. */
    private final class SitGoal extends Goal {
        SitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isSitting() && !isInWater() && !isFleeing() && !isLeaping();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** It creeps up on whoever has the lure, wriggles, and springs at it. */
    private final class PlayGoal extends Goal {
        private int ticks;
        private boolean sprung;

        PlayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isPlaying() && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return isPlaying() || isPouncing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            sprung = false;
            setStalking(true);
        }

        @Override
        public void tick() {
            ticks++;
            if (playmate == null || isPouncing()) {
                return;
            }
            if (sprung) {
                catchLure();
                sprung = false;
                playUntil = Math.min(playUntil, level().getGameTime() + 10);
                return;
            }
            getLookControl().setLookAt(playmate, 40.0F, 40.0F);
            Vec3 lure = playmate.position().add(Vec3.directionFromRotation(0.0F, playmate.getYRot()).scale(1.2));
            double far = position().distanceToSqr(lure);
            if (far > PLAY_NEAR * PLAY_NEAR) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(lure.x, lure.y, lure.z, 1.1);
                }
                return;
            }
            getNavigation().stop();
            if (ticks > 15 && onGround()) {
                setStalking(false);
                Vec3 to = far > 1.0 ? lure : position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.2));
                if (!springTo(to)) {
                    spring(new Vec3(0.0, 0.4, 0.0)); // straight up, then
                }
                sprung = true;
            }
        }

        @Override
        public void stop() {
            if (sprung) {
                catchLure();
            }
            setStalking(false);
            getNavigation().stop();
        }
    }
}
