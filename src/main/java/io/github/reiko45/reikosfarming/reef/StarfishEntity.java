package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A starfish: five arms with hundreds of tiny feet under them, which hold it to the floor, a wall or a ceiling ({@link #getFace}) while
 * it creeps along, a few blocks a day (see {@link ReefLife}). Hurt, it lets go of an arm and grows another ({@code starfishArmTime}).
 * Pick one up with an empty hand, and stick it wherever you like.
 */
public class StarfishEntity extends PathfinderMob {
    private static final EntityDataAccessor<Byte> DATA_COLOUR = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Direction> DATA_FACE = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Byte> DATA_ARMS = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_TURN = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.FLOAT);

    public static final int ARMS = 5;
    private static final int ALL_ARMS = 0b11111;
    /** How fast it creeps, in blocks a tick, and how long it rests between two goes at it, in ticks. */
    public static final double PACE = 0.005;
    public static final int REST_TIME = 300;
    /** How deep the water is it lives in, in blocks. */
    private static final int DEEPEST = 24;
    /** Half as wide as it is, and as thick, in blocks. */
    private static final double HALF = 0.24;
    private static final double THICK = 0.16;

    /** The colours they come in. */
    public enum Colour implements StringRepresentable {
        ORANGE, CRIMSON, PURPLE, BLUE, GOLDEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Colour byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : ORANGE;
        }

        public static Colour byName(String name) {
            for (Colour colour : values()) {
                if (colour.getSerializedName().equals(name)) {
                    return colour;
                }
            }
            return ORANGE;
        }

        static Colour wild(RandomSource random) {
            return byId(random.nextInt(values().length));
        }
    }

    /** Ticks till the next arm's whole again. */
    private int armTicks;
    /** Where it's creeping to, or null, and ticks till it next goes anywhere. */
    @Nullable
    private Vec3 creepTo;
    private int restTicks = 100;

    public StarfishEntity(EntityType<? extends StarfishEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.01).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** In the shallows: it goes to the bottom from wherever it's put ({@link #finalizeSpawn}). */
    public static boolean checkStarfishSpawnRules(EntityType<StarfishEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - DEEPEST && Shores.isWater(level, pos)
                && SeaAnimal.waterUnder(level, pos, DEEPEST) < DEEPEST;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, (byte) 0);
        builder.define(DATA_FACE, Direction.DOWN);
        builder.define(DATA_ARMS, (byte) ALL_ARMS);
        builder.define(DATA_TURN, 0.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FACE.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    // --- What it is

    public Colour getColour() {
        return Colour.byId(entityData.get(DATA_COLOUR));
    }

    public void setColour(Colour colour) {
        entityData.set(DATA_COLOUR, (byte) colour.ordinal());
    }

    /** Which way what it's holding on to is: down on the floor, up on a ceiling. */
    public Direction getFace() {
        return entityData.get(DATA_FACE);
    }

    /** How it's turned on the face it's on, in degrees. */
    public float getTurn() {
        return entityData.get(DATA_TURN);
    }

    /** Whether it has arm {@code arm}, from 0 to 4. */
    public boolean hasArm(int arm) {
        return (entityData.get(DATA_ARMS) >> arm & 1) != 0;
    }

    public int arms() {
        return Integer.bitCount(entityData.get(DATA_ARMS) & ALL_ARMS);
    }

    public void setArms(int bits) {
        entityData.set(DATA_ARMS, (byte) (bits & ALL_ARMS));
        armTicks = ReefLife.starfishArmTime();
    }

    // --- Holding on

    /** Sticks it on the face of the block at {@code block} that looks {@code out}, at {@code at}. */
    public void stickTo(Vec3 at, Direction out, float turn) {
        entityData.set(DATA_FACE, out.getOpposite());
        entityData.set(DATA_TURN, turn);
        setPos(at.x, at.y, at.z);
        creepTo = null;
    }

    /** Flat against what it holds on to: its position is the middle of its underside. */
    @Override
    protected AABB makeBoundingBox() {
        Direction out = entityData == null ? Direction.UP : getFace().getOpposite();
        double x = HALF * (1 - Math.abs(out.getStepX()));
        double y = HALF * (1 - Math.abs(out.getStepY()));
        double z = HALF * (1 - Math.abs(out.getStepZ()));
        return new AABB(getX() - x, getY() - y, getZ() - z, getX() + x, getY() + y, getZ() + z)
                .expandTowards(out.getStepX() * THICK, out.getStepY() * THICK, out.getStepZ() * THICK);
    }

    /** Whether there's something behind it to hold on to at {@code at}. */
    private boolean holdsAt(Vec3 at) {
        Direction face = getFace();
        Vec3 behind = at.add(face.getStepX() * 0.06, face.getStepY() * 0.06, face.getStepZ() * 0.06);
        BlockPos pos = BlockPos.containing(behind);
        return level().getBlockState(pos).getCollisionShape(level(), pos).toAabbs().stream().anyMatch(box -> box.move(pos).inflate(0.02).contains(behind));
    }

    /** Whether there's room for it at {@code at}, off what it's holding on to. */
    private boolean fitsAt(Vec3 at) {
        Direction out = getFace().getOpposite();
        Vec3 by = at.subtract(position());
        return level().noCollision(this, getBoundingBox().move(by).move(out.getStepX() * 0.03, out.getStepY() * 0.03, out.getStepZ() * 0.03).deflate(0.02));
    }

    // --- Each tick

    @Override
    public void travel(Vec3 travelVector) {
        // It goes nowhere but where its feet take it, a hair's breadth at a time; or down, if what it was on is gone.
        if (level().isClientSide()) {
            return;
        }
        if (!holdsAt(position())) {
            fall();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (creepTo != null) {
            Vec3 way = creepTo.subtract(position());
            double far = way.length();
            Vec3 next = far <= PACE ? creepTo : position().add(way.scale(PACE / far));
            if (holdsAt(next) && fitsAt(next) && isInWater()) {
                setPos(next.x, next.y, next.z);
            } else {
                creepTo = null;
            }
            if (far <= PACE) {
                creepTo = null;
            }
        }
    }

    private void fall() {
        entityData.set(DATA_FACE, Direction.DOWN);
        creepTo = null;
        setDeltaMovement(0.0, Math.max(isInWater() ? -0.06 : -0.8, getDeltaMovement().y - (isInWater() ? 0.01 : 0.06)), 0.0);
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (arms() < ARMS && --armTicks <= 0) {
            growArm();
        }
        if (creepTo == null && --restTicks <= 0) {
            restTicks = REST_TIME + random.nextInt(REST_TIME * 2);
            if (isInWater()) {
                creepTo = pickPlace();
            }
        }
    }

    /** Somewhere on the same face within half a block or so, or null. */
    @Nullable
    private Vec3 pickPlace() {
        Direction face = getFace();
        for (int tries = 0; tries < 8; tries++) {
            double a = (random.nextDouble() - 0.5) * 1.6;
            double b = (random.nextDouble() - 0.5) * 1.6;
            Vec3 at = switch (face.getAxis()) {
                case X -> position().add(0.0, a, b);
                case Y -> position().add(a, 0.0, b);
                case Z -> position().add(a, b, 0.0);
            };
            if (holdsAt(at) && fitsAt(at)) {
                return at;
            }
        }
        return null;
    }

    private void growArm() {
        for (int arm = 0; arm < ARMS; arm++) {
            if (!hasArm(arm)) {
                setArms(entityData.get(DATA_ARMS) | 1 << arm);
                heal(1.0F);
                return;
            }
        }
    }

    /** Holding on to a wall, it's never in it. */
    @Override
    public boolean isInWall() {
        return false;
    }

    /** It gives up an arm sooner than let itself be eaten. The last one it keeps. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && arms() > 1) {
            int arm = random.nextInt(ARMS);
            while (!hasArm(arm)) {
                arm = (arm + 1) % ARMS;
            }
            setArms(entityData.get(DATA_ARMS) & ~(1 << arm));
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.1, getZ(), 6, 0.15, 0.05, 0.15, 0.05);
            }
        }
        return hurt;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // --- Picked up

    /** An empty hand picks it off. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            player.setItemInHand(hand, asItem());
            playSound(SoundEvents.SLIME_BLOCK_BREAK, 0.4F, 1.6F);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** It, in the hand: with its name, and as many arms as it has. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(ReefLife.starfishItem(getColour()));
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        if (arms() < ARMS) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putByte("Arms", entityData.get(DATA_ARMS)));
        }
        return stack;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ReefLife.starfishItem(getColour()));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setColour(Colour.wild(level.getRandom()));
        entityData.set(DATA_TURN, level.getRandom().nextFloat() * 360.0F);
        if (spawnType == MobSpawnType.NATURAL) {
            int deep = SeaAnimal.waterUnder(level, blockPosition(), DEEPEST);
            setPos(getX(), blockPosition().getY() - deep + 1.0, getZ());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !hasCustomName();
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return level.isUnobstructed(this);
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Colour", getColour().getSerializedName());
        tag.putString("Face", getFace().getSerializedName());
        tag.putFloat("Turn", getTurn());
        tag.putByte("Arms", entityData.get(DATA_ARMS));
        tag.putInt("ArmTicks", armTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColour(Colour.byName(tag.getString("Colour")));
        Direction face = Direction.byName(tag.getString("Face"));
        entityData.set(DATA_FACE, face == null ? Direction.DOWN : face);
        entityData.set(DATA_TURN, tag.getFloat("Turn"));
        entityData.set(DATA_ARMS, tag.contains("Arms") ? tag.getByte("Arms") : (byte) ALL_ARMS);
        armTicks = tag.contains("ArmTicks") ? tag.getInt("ArmTicks") : ReefLife.starfishArmTime();
        setNoGravity(true);
    }
}
