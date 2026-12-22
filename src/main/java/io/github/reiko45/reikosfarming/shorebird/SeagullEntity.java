package io.github.reiko45.reikosfarming.shorebird;

import io.github.reiko45.reikosfarming.island.Islands;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A seagull (see {@link Shorebirds}): loud, bold, and always hungry.
 *
 * <ul>
 *   <li>It swoops down and snatches one piece of food out of your hand, or off the ground ({@link StealGoal}, {@code gullsStealFood}),
 *       and flies off with it. Run up to it before it has eaten, or hit it, and it drops it. It won't if you're crouching over your
 *       food or there's a roof over you, and one you've fed is too polite to.</li>
 *   <li>Give one an oyster or a mussel and it flies up with it and drops it to crack it open ({@link CrackGoal}). It eats the meat; the
 *       shell, and now and then a pearl ({@code gullPearlChance}), is yours.</li>
 *   <li>A {@link HawkKiteBlock Hawk Kite} keeps them well away ({@code hawkKiteRadius}).</li>
 * </ul>
 */
public class SeagullEntity extends ShoreBird {
    /** How far off it sees food, in blocks. */
    public static final double SIGHT = 14.0;
    /** How long after it lands with food it eats it, in ticks: time enough to chase it. */
    public static final int EAT_AFTER = 100;
    /** How close you have to come to make it drop what it stole, in blocks. */
    public static final double SCARE = 4.0;
    /** How high it takes a shell before it lets it drop, in blocks. */
    public static final double DROP_HEIGHT = 7.0;

    /** A kind of seagull. */
    public enum Kind {
        /** A herring gull: grey back, white head, pink legs, and a red spot on its yellow bill. */
        HERRING("herring", 1.0F),
        /** A laughing gull: smaller, with a black hood and a dark red bill. */
        LAUGHING("laughing", 0.85F),
        /** A great black-backed gull: the biggest of them, with a black back. */
        GREAT_BLACK_BACKED("great_black_backed", 1.18F);

        private final String name;
        private final float scale;

        Kind(String name, float scale) {
            this.name = name;
            this.scale = scale;
        }

        public String getSerializedName() {
            return name;
        }

        /** How big it is, against a herring gull. */
        public float scale() {
            return scale;
        }

        public static Kind byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : HERRING;
        }

        public static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return HERRING;
        }

        static Kind wild(RandomSource random) {
            int roll = random.nextInt(10);
            return roll < 5 ? HERRING : roll < 8 ? LAUGHING : GREAT_BLACK_BACKED;
        }
    }

    /** What it's doing: nothing in particular, or throwing its head back to call. */
    public enum Action {
        NONE, CALLING
    }

    private int eatTicks;
    private int callTicks;
    /** Not saved. */
    private int thefts;
    private int cracked;

    public SeagullEntity(EntityType<? extends SeagullEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new CrackGoal());
        goalSelector.addGoal(3, new StealGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new SoarGoal(1600));
        goalSelector.addGoal(7, new RoamGoal(900));
        goalSelector.addGoal(8, new PaddleGoal());
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.9, 100));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    public Kind getKind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    public Action getAction() {
        return actionId() == 1 ? Action.CALLING : Action.NONE;
    }

    @Override
    protected int hungerTime() {
        return 1600;
    }

    @Override
    protected double flushRadius() {
        return 2.5;
    }

    @Override
    protected double cruise() {
        return 0.4;
    }

    @Override
    protected SoundEvent call() {
        return getKind() == Kind.LAUGHING ? Shorebirds.GULL_LAUGH.get() : Shorebirds.GULL_CALL.get();
    }

    @Override
    protected boolean avoids(ServerLevel level, BlockPos pos) {
        return Shorebirds.isKiteNear(level, pos);
    }

    public int thefts() {
        return thefts;
    }

    public int cracked() {
        return cracked;
    }

    // --- Food

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shorebirds.GULL_FOOD);
    }

    /** Whether it would steal {@code stack}: anything you could eat. */
    public static boolean isTempting(ItemStack stack) {
        return !stack.isEmpty() && (stack.has(DataComponents.FOOD) || stack.is(Shorebirds.GULL_FOOD)) && !stack.is(Shorebirds.GULLS_LEAVE);
    }

    /** The hand {@code player} has food in that it could snatch now, or null. */
    @Nullable
    public InteractionHand canRob(Player player) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || player.isShiftKeyDown() || !level().canSeeSky(player.blockPosition().above())
                || level() instanceof ServerLevel level && Shorebirds.isKiteNear(level, player.blockPosition())) {
            return null;
        }
        InteractionHand hand = isTempting(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : isTempting(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        return hand == null || Islands.keepsGullsOff(level(), player.blockPosition()) ? null : hand;
    }

    /** It takes one piece of what {@code player} has in {@code hand}, laughs about it, and makes off. */
    public void rob(Player player, InteractionHand hand) {
        carry(player.getItemInHand(hand).split(1));
        thefts++;
        makeOff(player.position());
    }

    private void makeOff(Vec3 from) {
        eatTicks = 0;
        level().playSound(null, blockPosition(), Shorebirds.GULL_LAUGH.get(), getSoundSource(), 1.4F, getVoicePitch());
        Vec3 to = landingAwayFrom(from);
        if (to != null) {
            flyTo(to, 6.0);
        }
    }

    @Override
    protected Vec3 lookOut() {
        if (!getCarried().isEmpty() && !Shorebirds.isShellfish(getCarried())) {
            Player chaser = level().getNearestPlayer(getX(), getY(), getZ(), SCARE, player -> !player.isSpectator());
            if (chaser != null) {
                dropCarried(); // caught red-handed
                return chaser.position();
            }
        }
        return super.lookOut();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (!getCarried().isEmpty() && !Shorebirds.isShellfish(getCarried()) && !isFlying() && ++eatTicks >= EAT_AFTER) {
            eatCarried();
            eatTicks = 0;
        }
        if (callTicks > 0 && --callTicks == 0) {
            setActionId(0);
        }
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (!level().isClientSide() && !isFlying() && !isBaby()) {
            setActionId(Action.CALLING.ordinal());
            callTicks = 40;
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (Shorebirds.isShellfish(stack) && canFly() && getCarried().isEmpty()) {
            if (!level().isClientSide()) {
                carry(stack);
                usePlayerItem(player, hand, stack);
                setTrusting(true);
                playSound(call(), 0.8F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            setTrusting(true);
            playSound(net.minecraft.sounds.SoundEvents.PARROT_EAT, 0.8F, 0.8F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SeagullEntity chick = Shorebirds.SEAGULL.get().create(level);
        if (chick != null) {
            chick.setKind(otherParent instanceof SeagullEntity other && random.nextBoolean() ? other.getKind() : getKind());
            chick.setTrusting(true);
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        // A flock's all of a feather.
        FlockData flock = groupData instanceof FlockData data ? data : new FlockData(Kind.wild(level.getRandom()));
        setKind(flock.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, flock);
    }

    private static final class FlockData extends AgeableMob.AgeableMobGroupData {
        private final Kind kind;

        FlockData(Kind kind) {
            super(0.1F);
            this.kind = kind;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
    }

    // --- Goals

    /** Hungry, it swoops on food in someone's hand, or lying about, and takes a piece of it. */
    private final class StealGoal extends Goal {
        @Nullable
        private Player victim;
        @Nullable
        private ItemEntity scraps;
        private int ticks;

        StealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || !isHungry() || !isOut() || isInLove() || !getCarried().isEmpty() || (tickCount + getId()) % 20 > 1
                    || !(level() instanceof ServerLevel level) || !Shorebirds.gullsStealFood() || Shorebirds.isKiteNear(level, blockPosition())) {
                return false;
            }
            victim = null;
            scraps = null;
            if (!isTrusting()) {
                for (Player player : level.players()) {
                    if (distanceToSqr(player) < SIGHT * SIGHT && canRob(player) != null && (victim == null || distanceToSqr(player) < distanceToSqr(victim))) {
                        victim = player;
                    }
                }
            }
            if (victim == null) {
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SIGHT, 6.0, SIGHT), this::isScraps)) {
                    if (scraps == null || distanceToSqr(item) < distanceToSqr(scraps)) {
                        scraps = item;
                    }
                }
            }
            return victim != null || scraps != null;
        }

        private boolean isScraps(ItemEntity item) {
            return item.isAlive() && item.getAge() > 40 && isTempting(item.getItem()) && level().canSeeSky(item.blockPosition().above())
                    && !(level() instanceof ServerLevel level && Shorebirds.isKiteNear(level, item.blockPosition()));
        }

        @Override
        public boolean canContinueToUse() {
            return isFlying() && ticks < 200 && (victim != null && canRob(victim) != null && distanceToSqr(victim) < 900.0
                    || scraps != null && isScraps(scraps));
        }

        @Override
        public void start() {
            ticks = 0;
            takeOff();
            playSound(call(), 1.2F, getVoicePitch());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 to = victim != null ? victim.position().add(0.0, victim.getBbHeight() * 0.65, 0.0) : scraps.position().add(0.0, 0.1, 0.0);
            double flat = to.subtract(position()).horizontalDistance();
            // Up, over, and down on it in a stoop.
            boolean over = ticks < 25 && getY() < to.y + 3.0;
            steer(over ? to.add(0.0, 4.5, 0.0) : to, over ? 0.3 : flat > 5.0 ? 0.42 : 0.5);
            if (over || position().distanceToSqr(to) > 1.5) {
                return;
            }
            if (victim != null) {
                InteractionHand hand = canRob(victim);
                if (hand != null) {
                    rob(victim, hand);
                }
            } else {
                carry(scraps.getItem().split(1));
                if (scraps.getItem().isEmpty()) {
                    scraps.discard();
                } else {
                    scraps.setItem(scraps.getItem().copy());
                }
                makeOff(position().add(random.nextGaussian(), 0.0, random.nextGaussian()));
            }
            victim = null;
            scraps = null;
        }

        @Override
        public void stop() {
            victim = null;
            scraps = null;
            if (getLanding() == null) {
                release();
            }
        }
    }

    /** With a shellfish in its bill it flies up over the ground, lets it drop, and comes down to see what's in it. */
    private final class CrackGoal extends Goal {
        private Vec3 ground = Vec3.ZERO;
        @Nullable
        private ItemEntity falling;
        private ItemStack shell = ItemStack.EMPTY;
        private int ticks;
        private int dropped;

        CrackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || !Shorebirds.isShellfish(getCarried()) || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            Vec3 spot = landingNear(position(), 2.0, 7.0, pos -> !Shores.isWater(level(), pos));
            if (spot == null) {
                return false;
            }
            ground = spot;
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dropped = 0;
            falling = null;
            shell = getCarried().copy();
            takeOff();
        }

        @Override
        public boolean canContinueToUse() {
            return isFlying() && ticks < 400 && (falling == null ? !getCarried().isEmpty() : dropped < 100);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 up = ground.add(0.0, DROP_HEIGHT, 0.0);
            steer(up.add(Math.cos(ticks * 0.1) * 0.6, 0.0, Math.sin(ticks * 0.1) * 0.6), 0.32);
            if (falling == null) {
                if (position().distanceToSqr(up) < 1.4 || ticks > 160) {
                    falling = new ItemEntity(level(), getX(), getY() - 0.3, getZ(), shell.copy(), 0.0, -0.1, 0.0);
                    falling.setPickUpDelay(200);
                    level().addFreshEntity(falling);
                    carry(ItemStack.EMPTY);
                }
                return;
            }
            dropped++;
            if (falling.onGround() || falling.isInWater() || !falling.isAlive()) {
                if (falling.isAlive() && falling.onGround() && level() instanceof ServerLevel level) {
                    Vec3 at = falling.position();
                    falling.discard();
                    crack(level, at, shell);
                }
                falling = null;
                shell = ItemStack.EMPTY;
                flyTo(ground, 0.0);
            }
        }

        @Override
        public void stop() {
            if (falling != null) {
                falling.setDefaultPickUpDelay();
                falling = null;
            }
            if (getLanding() == null) {
                release();
            }
        }
    }

    /** {@code shell} breaks open at {@code at}: the meat's the gull's, and what's left lies there. */
    public void crack(ServerLevel level, Vec3 at, ItemStack shell) {
        cracked++;
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shell), at.x, at.y + 0.1, at.z, 14, 0.2, 0.1, 0.2, 0.08);
        level.playSound(null, at.x, at.y, at.z, Shorebirds.SHELL_CRACK.get(), getSoundSource(), 1.0F, 1.0F);
        if (shell.is(Shellfish.OYSTER.get())) {
            level.addFreshEntity(new ItemEntity(level, at.x, at.y + 0.1, at.z, new ItemStack(Shellfish.OYSTER_SHELL.get())));
            if (random.nextDouble() < Shorebirds.pearlChance()) {
                level.addFreshEntity(new ItemEntity(level, at.x, at.y + 0.1, at.z, new ItemStack(Shellfish.PEARL.get())));
            }
        } else {
            level.addFreshEntity(new ItemEntity(level, at.x, at.y + 0.1, at.z, new ItemStack(net.minecraft.world.item.Items.BONE_MEAL)));
        }
        fed();
        heal(2.0F);
    }

    /** How far its head's thrown back to call, from 0 to 1. Client side. */
    public float callAmount(float partialTick) {
        return getAction() == Action.CALLING ? Mth.sin(Mth.clamp(actionTicks(partialTick) / 40.0F, 0.0F, 1.0F) * Mth.PI) : 0.0F;
    }
}
