package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.WallowGoal;
import io.github.reiko45.reikosfarming.savanna.Wallower;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A warthog: warts, whiskers, two pairs of tusks and a tail it runs with straight up in the air. It gets down on its knees to
 * graze.
 *
 * <ul>
 *   <li>A family digs a {@link WarthogBurrowBlock Warthog Burrow} ({@code warthogsDig}) in open ground, away from tilled fields,
 *       and sleeps the night in it.</li>
 *   <li>Frightened, it bolts down the nearest one, and whatever sticks its nose in after it gets the tusks
 *       ({@link WarthogBurrowBlockEntity}). Caught in the open it gores back {@value #GORE_CHANCE} of the time.</li>
 *   <li>In the heat of the day it wallows in mud, and is caked in it after.</li>
 * </ul>
 */
public class WarthogEntity extends HerdAnimal implements DenDweller, Wallower {
    public static final List<String> COATS = List.of("grey", "rusty");
    public static final float SHY_DISTANCE = 8.0F;
    /** How far it looks for a burrow, and how long it stays down one it bolted into, in ticks. */
    public static final int BURROW_SEARCH = 24;
    public static final int HIDE_TIME = 200;
    /** The chance it gores whoever hurts it, and how hard. */
    public static final float GORE_CHANCE = 0.4F;
    public static final float GORE_DAMAGE = 5.0F;
    private static final double GORE_REACH = 2.5;
    /** How far off it goes for mud, how long it wallows, and how long the mud stays on, in ticks. */
    public static final int WALLOW_SEARCH = 14;
    public static final int WALLOW_TIME = 120;
    public static final long MUD_TIME = 12000L;

    private static final EntityDataAccessor<Boolean> DATA_MUDDY = SynchedEntityData.defineId(WarthogEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALLOWING = SynchedEntityData.defineId(WarthogEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(WarthogEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos den;
    /** Until when it's caked in mud: a game time. */
    private long muddyUntil;
    /** Client side: how far it's down in the mud, or on its knees digging. */
    private final Ease wallow = new Ease(0.08F);
    private final Ease digging = new Ease(0.12F);

    public WarthogEntity(EntityType<? extends WarthogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new EnterDenGoal<>(this, this::isFleeing, this::nearestBurrow, () -> 1.8, () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(7, new EnterDenGoal<>(this, this::isBedtime, this::den, () -> 1.1, () -> 0L));
        goalSelector.addGoal(8, new BurrowGoal());
        goalSelector.addGoal(8, new WallowGoal<>(this, WALLOW_SEARCH, WALLOW_TIME));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MUDDY, false);
        builder.define(DATA_WALLOWING, false);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Plains.WARTHOG_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected double runSpeed() {
        return 1.7;
    }

    @Override
    protected int herdFull() {
        return 6;
    }

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
    }

    private boolean isBedtime() {
        return level().isNight() && !isLeashed() && getTarget() == null;
    }

    /** The nearest burrow it can bolt into, its own or not. */
    @Nullable
    private DenBlockEntity nearestBurrow() {
        return level() instanceof ServerLevel level ? Plains.burrowsNear(level, blockPosition(), BURROW_SEARCH).stream()
                .filter(burrow -> burrow.canAdmit(this)).findFirst().orElse(null) : null;
    }

    // --- Its tusks

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && !isBaby() && source.getDirectEntity() instanceof LivingEntity attacker
                && random.nextFloat() < GORE_CHANCE) {
            gore(attacker);
        }
        return hurt;
    }

    /** It turns its tusks on {@code attacker}, if they're close enough. Returns whether it hit. */
    public boolean gore(LivingEntity attacker) {
        if (distanceToSqr(attacker) > GORE_REACH * GORE_REACH) {
            return false;
        }
        blow();
        playSound(Plains.WARTHOG_SQUEAL.get(), 1.0F, getVoicePitch());
        attacker.knockback(0.8, getX() - attacker.getX(), getZ() - attacker.getZ());
        return attacker.hurt(damageSources().mobAttack(this), GORE_DAMAGE);
    }

    // --- Mud

    /** Whether it's caked in mud. Works on the client too. */
    @Override
    public boolean isMuddy() {
        return entityData.get(DATA_MUDDY);
    }

    /** Whether it's rolling in the mud. Works on the client too. */
    public boolean isWallowing() {
        return entityData.get(DATA_WALLOWING);
    }

    @Override
    public void setWallowing(boolean wallowing) {
        entityData.set(DATA_WALLOWING, wallowing);
    }

    @Override
    public void getMuddy() {
        muddyUntil = level().getGameTime() + MUD_TIME;
        entityData.set(DATA_MUDDY, true);
    }

    @Override
    public boolean wantsMud() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !isMuddy() && time > 3500 && time < 11000 && !level().isRaining() && !isFleeing() && !isLeashed();
    }

    /** Whether it's digging a burrow. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            wallow.tick(isWallowing());
            digging.tick(isDigging());
        } else if (isMuddy() && level().getGameTime() >= muddyUntil) {
            entityData.set(DATA_MUDDY, false);
        }
    }

    /** How far down in the mud it is, 0 to 1. Client side. */
    public float getWallow(float partialTick) {
        return wallow.at(partialTick);
    }

    /** How far down on its knees to dig it is, 0 to 1. Client side. */
    public float getDigging(float partialTick) {
        return digging.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Plains.WARTHOG_GRUNT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.WARTHOG_SQUEAL.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Plains.WARTHOG_SQUEAL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.WARTHOG_SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.WARTHOG_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIG_STEP, 0.15F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        if (isMuddy()) {
            tag.putLong("MuddyUntil", muddyUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
        muddyUntil = tag.getLong("MuddyUntil");
        entityData.set(DATA_MUDDY, muddyUntil > level().getGameTime());
    }

    /** With nowhere to live, a wild one moves into a burrow nearby, or digs one. */
    private final class BurrowGoal extends DigDenGoal<WarthogEntity> {
        private Direction mouth = Direction.NORTH;

        BurrowGoal() {
            super(WarthogEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return Plains.warthogsDig() && !isBaby() && !isTrusting() && !isFleeing() && den() == null;
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return Plains.burrowsNear(level, blockPosition(), BURROW_SEARCH).stream().filter(burrow -> burrow.hasRoomFor(getType()))
                    .findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            for (int tries = 0; tries < 16; tries++) {
                int x = getBlockX() + random.nextInt(17) - 8;
                int z = getBlockZ() + random.nextInt(17) - 8;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            if (!Dens.canDigAt(level, pos, Plains.WARTHOG_DIGGABLE)) {
                return false;
            }
            Direction side = Dens.mouthSide(level, pos, getDirection().getOpposite());
            if (side == null) {
                return false;
            }
            mouth = side;
            return true;
        }

        @Override
        protected BlockState newDen() {
            return Plains.WARTHOG_BURROW.get().defaultBlockState().setValue(MouthedDenBlock.FACING, mouth);
        }

        @Override
        protected SoundEvent digSound() {
            return SoundEvents.ROOTED_DIRT_BREAK;
        }

        @Override
        protected void setDigging(boolean digging) {
            entityData.set(DATA_DIGGING, digging);
        }
    }
}
