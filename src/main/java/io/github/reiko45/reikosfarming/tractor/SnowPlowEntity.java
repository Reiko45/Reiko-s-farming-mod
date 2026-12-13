package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Snow Plow on a Farm Tractor: an orange blade three blocks wide on a push frame bolted to the tractor's nose, set at an
 * angle so the snow it pushes slides off one end. It clears roads (where snow costs Reiko's Car Mod's cars nearly half their
 * grip) and farm tracks, and fields before they're plowed.
 *
 * <p>The driver's key ({@code B} unless they change it, the Front Loader's key: a tractor takes one or the other) lowers and
 * raises it. With the blade down, driving forward pushes the snow in its way ({@link SnowPlows#CLEARS}: fallen snow and powder
 * snow, at the height of the wheels and a block above, or a deep drift just under them) off a strip three blocks wide and
 * heaps it in a bank beside the strip, on the side the blade throws to, up to two blocks high. Where the bank's full (or can't
 * go: against a wall, over water) the blade pushes the snow along until there's room, up to a blade-full; more than that is
 * packed away under it. It never touches anything but snow.
 *
 * <p>Right-click the blade to angle it the other way, to throw the snow to the left instead of the right (or back again);
 * sneak and right-click to take it off.
 */
public class SnowPlowEntity extends TractorPartEntity {
    /** How far ahead of the tractor's middle the blade's middle is, in blocks: past its nose and a Front Tank. */
    public static final double AHEAD = 60.0 / 16.0;
    /** How far ahead of the blade's middle its cutting edge is, in blocks. */
    public static final double EDGE = 4.0 / 16.0;
    /** Half the width of the strip it clears: three blocks wide. */
    public static final double HALF_WIDTH = 1.0;
    /** How far to the side of the tractor's line the bank goes, in blocks: just past the cleared strip. */
    public static final double BANK_OUT = HALF_WIDTH + 1.0;
    /** How high the bank may be heaped, in blocks above the ground the tractor's on. */
    public static final int BANK_HEIGHT = 2;
    /** How many blocks high it clears, from the height of the wheels up. */
    public static final int CLEAR_HEIGHT = 2;
    /** How far forward (in blocks) it must move in a tick to push anything. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not driving: nothing is cleared along it. */
    public static final double MAX_MOVE = 4.0;
    /** How many layers of fallen snow make a block of it. */
    private static final int FULL = SnowLayerBlock.MAX_HEIGHT;
    /**
     * The most snow the blade pushes along in front of it, in layers, when the bank beside it is full: what's over is packed
     * away under the bank. A blade-full, three blocks wide and two high.
     */
    public static final int MAX_CARRIED = 6 * SnowLayerBlock.MAX_HEIGHT;

    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(SnowPlowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_THROWS_LEFT = SynchedEntityData.defineId(SnowPlowEntity.class, EntityDataSerializers.BOOLEAN);

    /** Where the blade was last tick, on the server, so it knows what it has passed through. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** Snow the blade's pushing along because the bank beside it was full, in layers: it goes in the bank further on. */
    private int carried;
    /** On the client, for drawing it: how far up the blade is, 0 down to 1 raised, and its angle, -1 throwing left to 1 right. */
    private float lift = 1.0F;
    private float liftO = 1.0F;
    private float angle = 1.0F;
    private float angleO = 1.0F;

    public SnowPlowEntity(EntityType<? extends SnowPlowEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return SnowPlows.ITEM.get();
    }

    /** The blade's middle, on the ground in front of the tractor. */
    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, new Vec3(0.0, 0.0, AHEAD));
    }

    /** The Front Loader takes the same place on the tractor's nose. */
    @Override
    public Class<? extends TractorPartEntity> sharesPlaceWith() {
        return FrontLoaderEntity.class;
    }

    /** The Snow Plow on {@code tractor}, if it has one. */
    @Nullable
    public static SnowPlowEntity of(CarEntity tractor) {
        return find(tractor, SnowPlowEntity.class);
    }

    /** Whether the blade pushes {@code state} aside. */
    public static boolean clears(BlockState state) {
        return state.is(SnowPlows.CLEARS);
    }

    /** How many layers of snow {@code state} is: its layers for fallen snow, a whole block's worth for anything else. */
    public static int layersOf(BlockState state) {
        return state.hasProperty(SnowLayerBlock.LAYERS) ? state.getValue(SnowLayerBlock.LAYERS) : FULL;
    }

    // ---- the blade

    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
        lastPos = null;
        carried = 0; // what it was pushing along is left behind
    }

    /** Whether the blade's angled to throw snow to the left of the tractor; otherwise it throws it to the right. */
    public boolean throwsLeft() {
        return entityData.get(DATA_THROWS_LEFT);
    }

    public void setThrowsLeft(boolean left) {
        entityData.set(DATA_THROWS_LEFT, left);
    }

    private Component sideName() {
        return Component.translatable(throwsLeft() ? "snow_plow.reikosfarming.left" : "snow_plow.reikosfarming.right");
    }

    /** The driver's key: lowers the blade if it's up, or raises it, and tells {@code driver} which. */
    public void toggle(Player driver) {
        setLowered(!isLowered());
        playSound(isLowered() ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.5F, 1.3F);
        driver.displayClientMessage(isLowered()
                ? Component.translatable("snow_plow.reikosfarming.lowered", sideName(), Component.keybind(FrontLoaders.KEY_NAME))
                : Component.translatable("snow_plow.reikosfarming.raised"), true);
    }

    /** Right-click the blade to swing it round to throw snow the other way. */
    @Override
    protected void use(Player player, InteractionHand hand) {
        setThrowsLeft(!throwsLeft());
        playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.8F, 0.8F);
        player.displayClientMessage(Component.translatable("snow_plow.reikosfarming.angled", sideName()), true);
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    // ---- clearing

    @Override
    protected void serverTick(CarEntity tractor) {
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (!isLowered() || before == null || !(tractor.getControllingPassenger() instanceof Player driver)) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or backing up: it only pushes going forward
        }
        clearAlong(before, now, forward, driver);
    }

    @Override
    protected void tractorMissing() {
        lastPos = null;
        carried = 0;
    }

    /**
     * Pushes aside the snow the blade's cutting edge went through between {@code from} and {@code to}, banking it beside the
     * strip as it goes.
     */
    private void clearAlong(Vec3 from, Vec3 to, Vec3 forward, Player driver) {
        ServerLevel level = (ServerLevel) level();
        Vec3 left = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 out = throwsLeft() ? left : left.reverse();
        Vec3 edge = forward.scale(EDGE);
        int ground = Mth.floor(getY() + 0.5);
        int steps = Math.max(1, Mth.ceil(from.distanceTo(to) / 0.5));
        LongSet seen = new LongOpenHashSet();
        int cleared = 0;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, from.x, to.x) + edge.x;
            double z = Mth.lerp(t, from.z, to.z) + edge.z;
            int layers = 0;
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos foot = BlockPos.containing(x + left.x * s, ground, z + left.z * s);
                // A drift deep enough to drive on top of starts under the wheels; otherwise from the wheels up.
                for (int up = -1; up < CLEAR_HEIGHT; up++) {
                    BlockPos pos = foot.above(up);
                    if (!seen.add(pos.asLong()) || !level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (!clears(state) || !AttachmentEntity.mayChange(level, pos, driver)) {
                        continue;
                    }
                    layers += layersOf(state);
                    level.removeBlock(pos, false);
                    level.gameEvent(driver, GameEvent.BLOCK_DESTROY, pos);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()),
                            pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 3, 0.3, 0.1, 0.3, 0.0);
                    cleared++;
                }
            }
            // What the blade pushed off this bit of the strip goes in the bank beside it, with any it's still pushing along
            // from where the bank was full.
            int pushing = layers + carried;
            if (pushing > 0) {
                BlockPos bank = BlockPos.containing(x + out.x * BANK_OUT, ground, z + out.z * BANK_OUT);
                carried = Math.min(MAX_CARRIED, bank(level, bank, pushing, driver));
                if (carried < pushing) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE, bank.getX() + 0.5, bank.getY() + 0.8, bank.getZ() + 0.5, 4,
                            0.3, 0.3, 0.3, 0.02);
                }
            }
        }
        if (cleared > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F + random.nextFloat() * 0.2F);
            soundCooldown = 4;
        }
    }

    /**
     * Heaps {@code layers} layers of snow onto the bank at {@code column} (at the height of the ground the tractor's on): it
     * drops down through the air (and grass) to whatever's there, no more than two blocks down, tops up any fallen snow it
     * lands on and lays more on top, up to {@value #BANK_HEIGHT} blocks above the tractor's ground. Snow never lands on water,
     * farmland or anything else snow won't lie on. Returns how many layers didn't fit.
     */
    public static int bank(ServerLevel level, BlockPos column, int layers, Player driver) {
        int top = column.getY() + BANK_HEIGHT - 1;
        BlockPos pos = column.atY(top);
        if (!level.isLoaded(pos) || !holdsSnow(level.getBlockState(pos)) && !level.getBlockState(pos).is(Blocks.SNOW)) {
            return layers; // a wall or the like in the way
        }
        while (pos.getY() > column.getY() - 2 && holdsSnow(level.getBlockState(pos.below()))) {
            pos = pos.below();
        }
        BlockState under = level.getBlockState(pos.below());
        if (under.is(Blocks.SNOW) && under.getValue(SnowLayerBlock.LAYERS) < FULL) {
            pos = pos.below(); // top up the snow that's already there
        }
        for (; pos.getY() <= top && layers > 0; pos = pos.above()) {
            BlockState state = level.getBlockState(pos);
            int have = state.is(Blocks.SNOW) ? state.getValue(SnowLayerBlock.LAYERS) : 0;
            if (have >= FULL) {
                continue;
            }
            if (have == 0 && !holdsSnow(state)) {
                break;
            }
            int add = Math.min(FULL - have, layers);
            BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, have + add);
            if (!snow.canSurvive(level, pos) || !AttachmentEntity.mayChange(level, pos, driver)) {
                break;
            }
            level.setBlock(pos, snow, Block.UPDATE_ALL);
            level.gameEvent(driver, have == 0 ? GameEvent.BLOCK_PLACE : GameEvent.BLOCK_CHANGE, pos);
            layers -= add;
        }
        return layers;
    }

    /** Whether snow can be heaped where {@code state} is: in the air, or over grass and the like, but never into water. */
    private static boolean holdsSnow(BlockState state) {
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty() && !state.hasBlockEntity()
                && !state.is(Blocks.LIGHT) && !state.is(Blocks.STRUCTURE_VOID) && !state.is(net.minecraft.tags.BlockTags.FIRE);
    }

    // ---- drawing

    /** 0 with the blade down, 1 raised, smoothly between, for drawing it. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftO, lift);
    }

    /** The blade's angle, from -1 (throwing left) to 1 (throwing right), smoothly between, for drawing it. */
    public float angle(float partialTick) {
        return Mth.lerp(partialTick, angleO, angle);
    }

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        liftO = lift;
        lift = Mth.approach(lift, isLowered() ? 0.0F : 1.0F, 0.12F);
        angleO = angle;
        angle = Mth.approach(angle, throwsLeft() ? -1.0F : 1.0F, 0.2F);
    }

    /** It's drawn well beyond its hitbox: its push frame reaches back to the tractor's nose, and the blade is three blocks wide. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.5, 1.5, 2.5);
    }

    // ---- saving

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOWERED, false);
        builder.define(DATA_THROWS_LEFT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_THROWS_LEFT.equals(key) && firstTick) {
            // A blade that comes into sight is drawn at its angle straight away, not swinging round to it.
            angle = angleO = throwsLeft() ? -1.0F : 1.0F;
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setLowered(tag.getBoolean("Lowered"));
        setThrowsLeft(tag.getBoolean("ThrowsLeft"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isLowered()) {
            tag.putBoolean("Lowered", true);
        }
        if (throwsLeft()) {
            tag.putBoolean("ThrowsLeft", true);
        }
    }
}
