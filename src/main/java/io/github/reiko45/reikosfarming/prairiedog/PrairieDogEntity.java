package io.github.reiko45.reikosfarming.prairiedog;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A prairie dog: a stout, sandy ground squirrel with tiny ears, a short black-tipped tail and a loud voice. See {@link PrairieDogs}.
 */
public class PrairieDogEntity extends Animal implements DenDweller {
    /** How long a fright lasts if it can't get down a hole, in ticks. */
    public static final int FRIGHT_TIME = 160;
    /** How long it stays down after a fright, at the least, in ticks. */
    public static final int HIDE_TIME = 120;
    /** The least time between barks, in ticks. */
    public static final int BARK_AGAIN = 60;
    /** How long a bark and a jump-yip take, in ticks. */
    public static final int BARK_TIME = 30;
    public static final int YIP_TIME = 24;
    /** The least time between one yip and the next, in ticks. */
    public static final int YIP_AGAIN = 200;
    /** How long it stands sentry, in ticks, at the most. */
    public static final int WATCH_TIME = 900;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(PrairieDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(PrairieDogEntity.class, EntityDataSerializers.BYTE);

    /** What it's up to. */
    public enum Action {
        NONE, SENTRY, BARKING, JUMP_YIP, GRAZING, KISSING, DIGGING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }

        /** Whether it stands up on its hind legs for it. */
        public boolean isUpright() {
            return this == SENTRY || this == BARKING || this == JUMP_YIP || this == KISSING;
        }
    }

    /** A prairie dog's fur. */
    public enum Coat {
        SANDY("sandy"), GREY("grey"),
        /** A rare white one. */
        WHITE("white");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : SANDY;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return SANDY;
        }

        /** A wild one's coat: sandy mostly, grey one in four, white one in sixty. */
        public static Coat wild(RandomSource random) {
            return random.nextInt(60) == 0 ? WHITE : random.nextInt(4) == 0 ? GREY : SANDY;
        }
    }

    @Nullable
    private BlockPos den;
    private int frightened;
    private int barking;
    private int barkedAgo = BARK_AGAIN;
    private int yipping;
    private int yippedAgo = YIP_AGAIN;
    /** Ticks till it answers someone else's yip, or -1. */
    private int answerIn = -1;
    /** Whether it's on its mound keeping watch. */
    private boolean onWatch;
    private int kissing;
    /** How many times it has barked and yipped. Not saved. */
    private int barks;
    private int yips;
    /** Client side: how far up on its hind legs it is, 0 to 1, and ticks since its action changed. */
    private float upright;
    private float uprightO;
    private int actionTicks;
    private Action shownAction = Action.NONE;

    public PrairieDogEntity(EntityType<? extends PrairieDogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnterDenGoal<>(this, this::isFrightened, this::nearestHole, () -> 1.9,
                () -> level().getGameTime() + HIDE_TIME + random.nextInt(HIDE_TIME)));
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, (float) PrairieDogs.SIGHT, 1.4, 1.8, this::isScary));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(PrairieDogs.FOOD), false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, () -> !level().isDay(), this::den, () -> 1.2, () -> 0L));
        goalSelector.addGoal(7, new SentryGoal());
        goalSelector.addGoal(8, new MoundGoal());
        goalSelector.addGoal(9, new KissGoal());
        goalSelector.addGoal(10, new GrazeGoal());
        goalSelector.addGoal(11, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.SANDY.ordinal());
        builder.define(DATA_ACTION, (byte) 0);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    // --- Its mound

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
        if (den != null) {
            restrictTo(den, 16);
        } else {
            clearRestriction();
        }
    }

    /** The nearest hole with room down it to dive into: any mound of the town will do. */
    @Nullable
    private DenBlockEntity nearestHole() {
        return level() instanceof ServerLevel level
                ? PrairieDogs.moundsNear(level, blockPosition(), PrairieDogs.TOWN_REACH).stream().filter(mound -> mound.canAdmit(this)).findFirst().orElse(null)
                : null;
    }

    // --- Danger

    /** Whether {@code entity} is a danger: a dog, wolf, fox or the like, any monster, or a player who isn't treading softly (or trusted). */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            boolean trusted = den() instanceof PrairieDogMoundBlockEntity mound && mound.isTrusting();
            return Dens.isFrightening(player, this, PrairieDogs.FOOD, trusted ? 0.0 : 5.0);
        }
        return entity instanceof Enemy || entity.getType().is(PrairieDogs.THREATS);
    }

    /** Whether a monster is about {@code pos}: no one comes up there. */
    static boolean isMonsterNear(ServerLevel level, Vec3 pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pos, 2 * Dens.WATCH_RANGE, Dens.WATCH_RANGE, 2 * Dens.WATCH_RANGE),
                entity -> entity instanceof Enemy && entity.isAlive()).isEmpty();
    }

    /** The nearest danger it can see: a sentry sees a good deal further than the rest. */
    @Nullable
    public LivingEntity seeDanger() {
        double sight = onWatch ? PrairieDogs.SENTRY_SIGHT : PrairieDogs.SIGHT;
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(sight, 5.0, sight), this::isScary).stream()
                .filter(entity -> distanceToSqr(entity) <= sight * sight && hasLineOfSight(entity))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Whether it's running for a hole. */
    public boolean isFrightened() {
        return frightened > 0;
    }

    /** Someone barked at {@code danger}: down the nearest hole! */
    public void frighten(LivingEntity danger) {
        frightened = FRIGHT_TIME;
    }

    /** It's up again, and over it. */
    void calm() {
        frightened = 0;
    }

    /** Whether it's standing sentry on a mound. */
    public boolean isOnWatch() {
        return onWatch;
    }

    /** It barks the alarm. */
    void bark() {
        barking = BARK_TIME;
        barkedAgo = 0;
        barks++;
        setAction(Action.BARKING);
        playSound(PrairieDogs.BARK.get(), 1.4F, getVoicePitch());
    }

    public int barks() {
        return barks;
    }

    public int yips() {
        return yips;
    }

    /** All clear: it throws itself back with a yip, and those round it take it up, one after another. */
    public void jumpYip() {
        if (yippedAgo < YIP_AGAIN || isFrightened()) {
            return;
        }
        yippedAgo = 0;
        yipping = YIP_TIME;
        yips++;
        setAction(Action.JUMP_YIP);
        playSound(PrairieDogs.YIP.get(), 1.0F, getVoicePitch());
        for (PrairieDogEntity dog : level().getEntitiesOfClass(PrairieDogEntity.class, getBoundingBox().inflate(16.0), dog -> dog != this)) {
            if (dog.yippedAgo >= YIP_AGAIN && dog.answerIn < 0) {
                dog.answerIn = 6 + (int) (distanceTo(dog) * 2.0F);
            }
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            uprightO = upright;
            upright = Mth.approach(upright, getAction().isUpright() ? 1.0F : 0.0F, 0.2F);
            Action action = getAction();
            actionTicks = action == shownAction ? actionTicks + 1 : 0;
            shownAction = action;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        frightened = Math.max(0, frightened - 1);
        barkedAgo++;
        yippedAgo++;
        if (answerIn >= 0 && --answerIn < 0) {
            jumpYip();
        }
        if (barking > 0 && --barking == 0 || yipping > 0 && --yipping == 0) {
            setAction(onWatch ? Action.SENTRY : Action.NONE);
        }
        if (barkedAgo >= BARK_AGAIN && (tickCount + getId()) % 10 == 0 && !isBaby() && level() instanceof ServerLevel level) {
            LivingEntity danger = seeDanger();
            if (danger != null) {
                PrairieDogs.alarm(level, this, danger);
            }
        }
    }

    /** Client side: how far up on its hind legs it is, 0 to 1. */
    public float getUpright(float partialTick) {
        return Mth.lerp(partialTick, uprightO, upright);
    }

    /** Client side: how many ticks it has been doing what it's doing. */
    public int getActionTicks() {
        return actionTicks;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    // --- Players, breeding and spawning

    /** Fed by hand, it's glad of it, and the whole town trusts people for a day. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = stack.is(PrairieDogs.FOOD);
        InteractionResult result = super.mobInteract(player, hand);
        if (food && level() instanceof ServerLevel level) {
            if (!result.consumesAction()) {
                // Not hungry for a family just now: it eats it all the same.
                usePlayerItem(player, hand, stack);
                heal(1.0F);
                playSound(PrairieDogs.CHIRP.get(), 0.8F, getVoicePitch());
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.0), getZ(), 3, 0.2, 0.2, 0.2, 0.0);
            }
            PrairieDogs.trust(level, blockPosition());
        }
        return food ? InteractionResult.sidedSuccess(level().isClientSide()) : result;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(PrairieDogs.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PrairieDogEntity pup = PrairieDogs.ENTITY.get().create(level);
        if (pup != null) {
            pup.setCoat(otherParent instanceof PrairieDogEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return PrairieDogs.CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return PrairieDogs.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PrairieDogs.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.5F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setDenPos(NbtUtils.readBlockPos(tag, "Den").orElse(null));
    }

    // --- Goals

    /** With no one on watch, it climbs onto a mound and stands bolt upright, looking about. */
    private final class SentryGoal extends Goal {
        @Nullable
        private DenBlockEntity post;
        private int ticks;
        private int watch;
        private int cooldown;

        SentryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 20 + random.nextInt(20);
            if (isBaby() || isInLove() || !level().isDay() || isFrightened() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            post = den();
            return post != null && !PrairieDogs.hasSentry(level, blockPosition(), PrairieDogs.SENTRY_SIGHT, PrairieDogEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return post != null && !post.isRemoved() && level().isDay() && !isFrightened() && !isInLove() && watch > 0 && ticks < 300;
        }

        @Override
        public void start() {
            ticks = 0;
            watch = WATCH_TIME / 2 + random.nextInt(WATCH_TIME / 2);
            // It's the sentry from now, so no one else sets off to be it too.
            onWatch = true;
            walk();
        }

        @Override
        public void stop() {
            onWatch = false;
            post = null;
            cooldown = 200 + random.nextInt(400);
            if (getAction() == Action.SENTRY) {
                setAction(Action.NONE);
            }
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (post != null) {
                getNavigation().moveTo(getNavigation().createPath(post.getBlockPos(), 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (post == null) {
                return;
            }
            Vec3 top = post.doorway();
            double away = Mth.square(getX() - top.x) + Mth.square(getZ() - top.z);
            if (away > 0.5 && !(getNavigation().isDone() && away < 1.6)) {
                ticks++;
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            ticks = 0;
            getNavigation().stop();
            watch--;
            if (getAction() == Action.NONE) {
                setAction(Action.SENTRY);
            }
            if (watch % 50 == 0) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                getLookControl().setLookAt(getX() + Mth.cos(angle) * 8.0, getEyeY(), getZ() + Mth.sin(angle) * 8.0);
            }
        }
    }

    /** Homeless, it moves into a mound with room or digs one; crowded out, it digs the town another. */
    private final class MoundGoal extends DigDenGoal<PrairieDogEntity> {
        MoundGoal() {
            super(PrairieDogEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            if (!level.isDay() || !PrairieDogs.dig() || isFrightened() || PrairieDogs.townAt(level, blockPosition()).size() >= PrairieDogs.townSize()) {
                return false;
            }
            DenBlockEntity home = den();
            return home == null || !home.hasRoomFor(getType()) && random.nextInt(8) == 0;
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return PrairieDogs.townAt(level, blockPosition()).stream().filter(mound -> mound.hasRoomFor(getType())).findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            BlockPos centre = den != null ? den : blockPosition();
            for (int tries = 0; tries < 16; tries++) {
                int x = centre.getX() + random.nextInt(17) - 8;
                int z = centre.getZ() + random.nextInt(17) - 8;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        /** In open ground, a few steps from the next mound. */
        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            if (!Dens.canDigAt(level, pos, PrairieDogs.DIGGABLE)) {
                return false;
            }
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
                if (level.getBlockState(near).is(PrairieDogs.MOUND.get())) {
                    return false;
                }
            }
            return true;
        }

        @Override
        protected BlockState newDen() {
            return PrairieDogs.MOUND.get().defaultBlockState();
        }

        @Override
        protected SoundEvent digSound() {
            return Squirrels.DIG.get();
        }

        @Override
        protected void setDigging(boolean digging) {
            setAction(digging ? Action.DIGGING : Action.NONE);
        }
    }

    /** Now and then it runs up to another and they press their noses together: a prairie dog's kiss, to see who's who. */
    private final class KissGoal extends Goal {
        @Nullable
        private PrairieDogEntity friend;
        private int ticks;

        KissGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (kissing > 0 || random.nextInt(reducedTickDelay(400)) != 0 || isFrightened() || onWatch) {
                return false;
            }
            List<PrairieDogEntity> near = level().getEntitiesOfClass(PrairieDogEntity.class, getBoundingBox().inflate(6.0, 2.0, 6.0),
                    dog -> dog != PrairieDogEntity.this && dog.getAction() == Action.NONE && !dog.onWatch);
            friend = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
            return friend != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && ticks < 200 && kissing < 30 && !isFrightened() && !friend.isFrightened();
        }

        @Override
        public void start() {
            ticks = 0;
            kissing = 0;
        }

        @Override
        public void stop() {
            if (friend != null && friend.getAction() == Action.KISSING) {
                friend.setAction(Action.NONE);
            }
            if (getAction() == Action.KISSING) {
                setAction(Action.NONE);
            }
            friend = null;
            kissing = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (friend == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(friend);
            if (kissing == 0 && distanceToSqr(friend) > 0.8) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(friend, 1.2);
                }
                return;
            }
            if (kissing++ == 0) {
                getNavigation().stop();
                friend.getNavigation().stop();
                setAction(Action.KISSING);
                friend.setAction(Action.KISSING);
                playSound(PrairieDogs.CHIRP.get(), 0.6F, getVoicePitch() * 1.1F);
            }
            friend.getLookControl().setLookAt(PrairieDogEntity.this);
        }
    }

    /** It grazes: tall grass is bitten off short, and short grass right by a mound is cleared, so the sentry can see. */
    private final class GrazeGoal extends Goal {
        @Nullable
        private BlockPos grass;
        private int ticks;
        private int eating;
        private boolean done;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(300)) != 0 || !level().isDay() || isFrightened()) {
                return false;
            }
            for (int tries = 0; tries < 12; tries++) {
                BlockPos at = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
                BlockState state = level().getBlockState(at);
                if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                        && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                    grass = at;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && grass != null && ticks < 300 && !isFrightened();
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
            done = false;
        }

        @Override
        public void stop() {
            grass = null;
            if (getAction() == Action.GRAZING) {
                setAction(Action.NONE);
            }
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (grass == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(grass);
            getLookControl().setLookAt(at);
            if (eating == 0 && distanceToSqr(at) > 1.2 && !(getNavigation().isDone() && ticks > 5 && distanceToSqr(at) < 2.6)) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(grass, 0), 1.0);
                }
                return;
            }
            if (eating++ == 0) {
                getNavigation().stop();
                setAction(Action.GRAZING);
            }
            if (eating >= 50) {
                graze(level, grass);
                done = true;
            }
        }
    }

    /** It bites off the grass at {@code pos}: tall grass is left short, and short grass within 3 blocks of a mound is cleared. */
    public void graze(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.2, 0.1,
                0.2, 0.05);
        heal(1.0F);
        if (!EventHooks.canEntityGrief(level, this)) {
            return;
        }
        if (state.is(Blocks.TALL_GRASS)) {
            BlockPos lower = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                    ? pos.below() : pos;
            level.setBlock(lower.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(lower, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
        } else if (state.is(Blocks.SHORT_GRASS) && !PrairieDogs.moundsNear(level, pos, 3).isEmpty()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
