package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.woodland.Birdsong;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A canary: yellow, mostly, and a singer.
 *
 * <ul>
 *   <li>It sings all day long, and the farm animals that hear it are the happier for it.</li>
 *   <li>It goes quiet when something's wrong. In its cage, on the wall or in your pack, it warns you of monsters within
 *       {@code canaryAlarmRadius} blocks, whatever's in between, and of lava close by. That's what miners took them down for.</li>
 *   <li>Fed on carrots or peppers for a while (item tag {@code canary_color_food}) it turns orange, till it moults
 *       ({@code canaryColorTime}).</li>
 * </ul>
 */
public class CanaryEntity extends CageBird {
    public static final String YELLOW = "yellow";
    public static final String VARIEGATED = "variegated";
    public static final String WILD = "wild";
    public static final String WHITE = "white";
    public static final String ORANGE = "orange";
    public static final List<String> KINDS = List.of(YELLOW, VARIEGATED, WILD, WHITE);
    public static final int SONG_TIME = 200;
    public static final int PHRASE_TIME = 66;
    /** How near lava has to be before it feels the heat, in blocks. */
    public static final int LAVA_RANGE = 5;
    /** How many carrots it takes. */
    public static final int COLOR_MEALS = 3;

    private static final EntityDataAccessor<Boolean> DATA_ORANGE = SynchedEntityData.defineId(CanaryEntity.class, EntityDataSerializers.BOOLEAN);

    private int colorMeals;
    private long orangeUntil;
    private int songs;
    private boolean uneasy;

    public CanaryEntity(EntityType<? extends CanaryEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SongGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ORANGE, false);
    }

    // --- What it is

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    /** Streaky green, half of them, as they were to begin with; a white one's a rare thing. */
    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        int roll = random.nextInt(20);
        return roll == 0 ? WHITE : roll < 9 ? WILD : roll < 13 ? VARIEGATED : YELLOW;
    }

    @Override
    public String coat() {
        return isBaby() ? "chick" : isOrange() ? ORANGE : getKind();
    }

    /** Whether it has turned orange. Works on the client too. */
    public boolean isOrange() {
        return entityData.get(DATA_ORANGE);
    }

    /** Whether there's any yellow in it to turn. */
    private boolean canTurn() {
        return getKind().equals(YELLOW) || getKind().equals(VARIEGATED);
    }

    @Override
    protected SoundEvent call() {
        return SmallPets.CANARY_CHIRP.get();
    }

    // --- Carrots

    @Override
    public boolean isFood(ItemStack stack) {
        return super.isFood(stack) || stack.is(SmallPets.CANARY_COLOR_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isTrusting() && !isBaby() && stack.is(SmallPets.CANARY_COLOR_FOOD)) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                playSound(SoundEvents.PARROT_EAT, 0.8F, 1.2F);
                eatColour();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It has had one more carrot. Returns whether it's orange now. */
    public boolean eatColour() {
        fed();
        heal(1.0F);
        if (canTurn() && ++colorMeals >= COLOR_MEALS) {
            colorMeals = COLOR_MEALS;
            orangeUntil = level().getGameTime() + SmallPets.canaryColorTime();
            entityData.set(DATA_ORANGE, true);
        }
        return isOrange();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && (tickCount + getId()) % 20 == 0) {
            if (isOrange() && level.getGameTime() >= orangeUntil) {
                colorMeals = 0;
                entityData.set(DATA_ORANGE, false);
                spawnAtLocation(new ItemStack(Items.FEATHER));
            }
            boolean danger = !isBaby() && danger(level, blockPosition()) != Danger.NONE;
            if (danger && !uneasy && isTrusting()) {
                playSound(SmallPets.CANARY_ALARM.get(), 1.4F, 1.0F);
            }
            uneasy = danger;
        }
    }

    // --- Danger

    /** What's the matter. */
    public enum Danger {
        NONE,
        MONSTER,
        LAVA
    }

    /** What a canary at {@code pos} doesn't like the feel of: a monster on the move, however many walls there are between, or lava. */
    public static Danger danger(Level level, BlockPos pos) {
        if (nearestMonster(level, pos) >= 0.0) {
            return Danger.MONSTER;
        }
        for (BlockPos at : BlockPos.withinManhattan(pos, LAVA_RANGE, LAVA_RANGE, LAVA_RANGE)) {
            if (at.distSqr(pos) <= LAVA_RANGE * LAVA_RANGE && level.isLoaded(at) && level.getFluidState(at).is(FluidTags.LAVA)) {
                return Danger.LAVA;
            }
        }
        return Danger.NONE;
    }

    /** How far off the nearest monster is, or -1 if there's none within {@code canaryAlarmRadius}. */
    public static double nearestMonster(Level level, BlockPos pos) {
        int radius = SmallPets.canaryAlarmRadius();
        if (radius <= 0) {
            return -1.0;
        }
        Vec3 here = Vec3.atCenterOf(pos);
        double nearest = Double.MAX_VALUE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(radius), mob -> mob instanceof Enemy && mob.isAlive() && !mob.isNoAi())) {
            nearest = Math.min(nearest, mob.position().distanceToSqr(here));
        }
        return nearest <= (double) radius * radius ? Math.sqrt(nearest) : -1.0;
    }

    // --- Its song

    public int songs() {
        return songs;
    }

    /** One phrase, sung at {@code pos}. */
    private void singPhrase(ServerLevel level, Vec3 where) {
        level.playSound(null, where.x, where.y, where.z, SmallPets.CANARY_SONG.get(), SoundSource.NEUTRAL, 1.4F, getVoicePitch());
        level.sendParticles(ParticleTypes.NOTE, where.x, where.y + 0.35, where.z, 1, 0.15, 0.1, 0.15, 1.0);
        Birdsong.heardAt(level, BlockPos.containing(where));
    }

    @Override
    public void performCaged(ServerLevel level, BlockPos cage, int tick) {
        if (tick % PHRASE_TIME == 0) {
            singPhrase(level, Vec3.atCenterOf(cage));
        }
    }

    @Override
    public int performanceTime() {
        return PHRASE_TIME * 3;
    }

    private final class SongGoal extends Goal {
        private int ticks;

        SongGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !uneasy && isIdle() && isOut() && onGround() && random.nextInt(reducedTickDelay(isPerched() ? 500 : 1400)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < SONG_TIME && !uneasy && !isFlying() && getAction() == Action.CALLING;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            songs++;
            getNavigation().stop();
            setAction(Action.CALLING);
        }

        @Override
        public void tick() {
            if (ticks++ % PHRASE_TIME == 0 && level() instanceof ServerLevel level) {
                singPhrase(level, position().add(0.0, getEyeHeight(), 0.0));
            }
        }

        @Override
        public void stop() {
            CanaryEntity.this.stop(Action.CALLING);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ColorMeals", colorMeals);
        if (isOrange()) {
            tag.putLong("OrangeUntil", orangeUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        colorMeals = tag.getInt("ColorMeals");
        orangeUntil = tag.getLong("OrangeUntil");
        entityData.set(DATA_ORANGE, tag.contains("OrangeUntil"));
    }
}
