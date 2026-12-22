package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A cuckoo: slate grey and barred like a hawk below, with a long tail, more often heard than seen.
 *
 * <ul>
 *   <li>The cock says so all spring: cuck-oo. The first one you hear in a day turns over the money in your pocket, if you've any on you
 *       (item tag {@code cuckoo_lucky_coins}): Luck for {@code cuckooLuckTime}.</li>
 *   <li>The hen builds no nest. She slips a {@linkplain Woodlands#CUCKOO_EGG Cuckoo Egg} into a {@link NestingBoxBlockEntity Nesting Box}
 *       with a clutch in it ({@code cuckoosLayInNests}), and has one of yours for her trouble. Left there it hatches, and some poor hen
 *       has an enormous chick at her heels, who grows twice as fast on her cooking.</li>
 *   <li>It eats the hairy caterpillars no other bird will touch, off the crops round it ({@code cuckooPestChance}).</li>
 * </ul>
 */
public class CuckooEntity extends LandBird {
    public static final String GREY = "grey";
    public static final String RUFOUS = "rufous";
    public static final List<String> KINDS = List.of(GREY, RUFOUS);
    public static final int CALL_TIME = 100;
    /** How far off a cuckoo's heard, in blocks. */
    public static final double EARSHOT = 48.0;
    /** How far off she finds a nest. */
    public static final int NEST_SEARCH = 24;
    /** How far a chick looks for somebody to look after it, and how long it takes to be fed again, in ticks. */
    public static final double FOSTER_SEARCH = 16.0;
    public static final int FEED_TIME = 300;
    private static final String FIRST_CUCKOO = "reikosfarming.first_cuckoo";

    private long nextEgg;
    /** Not saved. */
    private int calls;
    private int laid;

    public CuckooEntity(EntityType<? extends CuckooEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new CallGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new LayGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new FosterGoal());
        goalSelector.addGoal(6, new NapGoal());
        goalSelector.addGoal(7, new FlitGoal(500));
        goalSelector.addGoal(8, new ForageGoal(500));
        goalSelector.addGoal(9, new StrollGoal(0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    // --- What it is

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return random.nextInt(3) == 0 ? RUFOUS : GREY;
    }

    /** Only a hen's ever red, and only some of them. */
    @Override
    public String coat() {
        return isBaby() ? "chick" : isFemale() ? getKind() : GREY;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Woodlands.CUCKOO_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 5000;
    }

    @Override
    protected double flushRadius() {
        return 5.0;
    }

    @Override
    protected double cruise() {
        return 0.36;
    }

    @Override
    protected float perchShare() {
        return 0.85F;
    }

    @Override
    protected SoundEvent call() {
        return Woodlands.CUCKOO_CHUCKLE.get();
    }

    /** Now and then one that knows you leaves a feather. */
    @Override
    protected void onFed(ServerLevel level, Player player) {
        if (!isBaby() && random.nextDouble() < Woodlands.cuckooFeatherChance()) {
            spawnAtLocation(new ItemStack(Woodlands.CUCKOO_FEATHER.get()));
        }
    }

    // --- Cuckoo

    /** It droops its wings, cocks its tail and says its name. */
    public void sayIt() {
        if (isBaby() || isFemale() || isFlying() || getAction() != Action.NONE || !(level() instanceof ServerLevel level)) {
            return;
        }
        setAction(Action.CALLING);
        calls++;
        playSound(Woodlands.CUCKOO_CALL.get(), 3.0F, getVoicePitch());
        for (Player player : level.players()) {
            if (player.distanceToSqr(this) <= EARSHOT * EARSHOT) {
                firstCuckoo(level, player);
            }
        }
    }

    public int calls() {
        return calls;
    }

    /** The first cuckoo {@code player} hears today: if there's money in their pocket, it brings luck. Returns whether it did. */
    public static boolean firstCuckoo(ServerLevel level, Player player) {
        long day = level.getDayTime() / 24000L + 1L;
        CompoundTag data = player.getPersistentData();
        int time = Woodlands.cuckooLuckTime();
        if (time <= 0 || player.isSpectator() || data.getLong(FIRST_CUCKOO) == day) {
            return false;
        }
        data.putLong(FIRST_CUCKOO, day);
        if (!player.getInventory().contains(stack -> stack.is(Woodlands.LUCKY_COINS))) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.cuckoo.no_money"), true);
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.LUCK, time, 0));
        player.displayClientMessage(Component.translatable("entity.reikosfarming.cuckoo.luck"), true);
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.5F, 1.4F);
        return true;
    }

    private final class CallGoal extends Goal {
        private int time;

        CallGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getAction() == Action.NONE && !isBaby() && !isFemale() && !isFlying() && onGround() && isOut() && random.nextInt(reducedTickDelay(isPerched() ? 700 : 2400)) == 0) {
                sayIt();
            }
            return getAction() == Action.CALLING;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !isFlying() && getAction() == Action.CALLING;
        }

        @Override
        public void start() {
            time = reducedTickDelay(CALL_TIME);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            CuckooEntity.this.stop(Action.CALLING);
        }
    }

    // --- Somebody else's nest

    public int laid() {
        return laid;
    }

    public void setNextEgg(long time) {
        nextEgg = time;
    }

    /** Whether there's a clutch in {@code box} she can hide hers in. */
    public static boolean isGoodNest(NestingBoxBlockEntity box) {
        return box.eggCount() > 0 && box.contents().stream().noneMatch(stack -> stack.is(Woodlands.CUCKOO_EGG.get()));
    }

    /** The nearest Nesting Box with a clutch in it that hasn't been seen to already, or null. */
    @Nullable
    public BlockPos findNest() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        return Shores.blocksNear(level, ChickenCoop.NESTING_BOX_POI.getKey(), blockPosition(), NEST_SEARCH).stream()
                .filter(pos -> level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box && isGoodNest(box)).findFirst().orElse(null);
    }

    /** One of theirs out, and hers in. Returns whether she managed it. */
    public boolean layIn(ServerLevel level, NestingBoxBlockEntity box) {
        nextEgg = level.getGameTime() + Woodlands.cuckooEggTime();
        if (!isGoodNest(box)) {
            return false;
        }
        for (int slot = 0; slot < box.getItemHandler().getSlots(); slot++) {
            if (!box.getItemHandler().extractItem(slot, 1, false).isEmpty()) {
                break;
            }
        }
        if (!box.lay(new ItemStack(Woodlands.CUCKOO_EGG.get()))) {
            return false;
        }
        laid++;
        fed(); // that was her share
        playSound(Woodlands.CUCKOO_CHUCKLE.get(), 1.2F, getVoicePitch());
        return true;
    }

    /** In, out, and away, in ten seconds. */
    private final class LayGoal extends Goal {
        @Nullable
        private BlockPos nest;
        private int ticks;

        LayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!Woodlands.cuckoosLayInNests() || !isFemale() || isBaby() || !isIdle() || !isOut() || !canFly() || level().getGameTime() < nextEgg
                    || (tickCount + getId()) % 100 > 1) {
                return false;
            }
            nest = findNest();
            return nest != null;
        }

        @Override
        public boolean canContinueToUse() {
            return nest != null && ticks < 240 && isFlying();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            takeOff();
        }

        @Override
        public void tick() {
            if (nest == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 over = Vec3.atCenterOf(nest).add(0.0, 0.5, 0.0);
            steer(position().subtract(over).horizontalDistanceSqr() > 4.0 ? over.add(0.0, 2.0, 0.0) : over, 0.34);
            if (position().distanceToSqr(over) < 1.7) {
                BlockPos at = nest;
                nest = null;
                if (level.getBlockEntity(at) instanceof NestingBoxBlockEntity box) {
                    layIn(level, box);
                }
                flush(Vec3.atCenterOf(at));
            }
        }

        @Override
        public void stop() {
            if (nest != null) {
                nextEgg = Math.max(nextEgg, level().getGameTime() + 1200); // couldn't get at it
            }
            nest = null;
            if (getLanding() == null) {
                release();
            }
        }
    }

    // --- Somebody else's mother

    /** The nearest hen (or other cuckoo, failing that) to take it on, or null. */
    @Nullable
    public Animal findFoster() {
        return level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(FOSTER_SEARCH, 6.0, FOSTER_SEARCH),
                        other -> other.isAlive() && !other.isBaby() && other.getType().is(Woodlands.FOSTERS_CUCKOOS))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** She stuffs something into it, and it's that much bigger. */
    public void fedBy(ServerLevel level, Animal foster) {
        ageUp(FEED_TIME / 20, true);
        foster.getLookControl().setLookAt(this);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getEyeY() + 0.2, getZ(), 2, 0.15, 0.1, 0.15, 0.0);
        playSound(Woodlands.CUCKOO_BEG.get(), 0.8F, getVoicePitch());
    }

    private final class FosterGoal extends Goal {
        @Nullable
        private Animal foster;
        private int ticks;

        FosterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isBaby() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            foster = findFoster();
            return foster != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isBaby() && foster != null && foster.isAlive() && distanceToSqr(foster) < 24.0 * 24.0;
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
            if (foster == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(foster, 30.0F, 30.0F);
            if (distanceToSqr(foster) > 2.6 * 2.6) {
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(foster, 1.3);
                }
            } else {
                getNavigation().stop();
                if (ticks % FEED_TIME == 0 && level() instanceof ServerLevel level) {
                    fedBy(level, foster);
                }
            }
        }

        @Override
        public void stop() {
            foster = null;
            getNavigation().stop();
        }
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Woodlands.CUCKOO_BEG.get() : random.nextInt(3) == 0 ? super.getAmbientSound() : null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextEgg", nextEgg);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextEgg = tag.getLong("NextEgg");
    }
}
