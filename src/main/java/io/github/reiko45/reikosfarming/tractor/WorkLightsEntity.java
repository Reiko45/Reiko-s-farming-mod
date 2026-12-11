package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.car.HeadlightGlowBlock;
import com.reiko.cars.car.Headlights;
import com.reiko.cars.config.CarsConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Work Lights for a Farm Tractor: a bar of four floodlights along the back of its roof, and one on each side. The
 * tractor's own headlights (from the car mod) light the road ahead; these light the field around it, where the work is:
 * behind it, over whatever it's pulling, and to either side. In the dark, while the engine runs, they put light on the
 * ground there ({@link WorkLightBlock}: real light, so crops and mobs see it too) and move it along as the tractor goes.
 * Their lamps glow whenever the engine runs.
 *
 * <p>Right-click them to switch them off or on. They follow the car mod's {@code realHeadlights} setting: with it off,
 * the lamps only glow.
 */
public class WorkLightsEntity extends TractorPartEntity {
    /** How often the light moves, in ticks: light is slow to move (the world relights around it). */
    public static final int UPDATE_EVERY = 4;
    /** Where it sits: on the roof, at its back edge, in blocks (x to the tractor's left, z ahead). */
    private static final Vec3 PLACE = new Vec3(0.0, CabEntity.ROOF_TOP, -20.0 / 16.0);
    /** Where the light falls, in blocks from the tractor's middle: behind it, over the attachment, and to each side. */
    static final Vec3[] SPOTS = {new Vec3(0.0, 0.0, -4.5), new Vec3(3.0, 0.0, -0.5), new Vec3(-3.0, 0.0, -0.5)};
    /** How bright each spot is. */
    static final int[] BRIGHTNESS = {15, 13, 13};
    /** Where each spot's lamp is, in blocks from the tractor's middle at its foot: on the roof's back edge and sides. */
    private static final Vec3[] LAMPS = {new Vec3(0.0, 2.8, -1.3), new Vec3(0.85, 2.8, -0.3), new Vec3(-0.85, 2.8, -0.3)};
    /** A light this close to where it should be (squared) stays put. */
    private static final double SLACK_SQ = 6.0;
    /** How far from a tractor its lights can be, for the glow's check that it still has an owner. */
    private static final double OWNER_REACH = 16.0;

    private static final EntityDataAccessor<Boolean> DATA_ON = SynchedEntityData.defineId(WorkLightsEntity.class, EntityDataSerializers.BOOLEAN);

    /** Where its lights are now, on the server: one for each spot, null for none. */
    private final BlockPos[] lights = new BlockPos[SPOTS.length];
    private boolean dark;

    public WorkLightsEntity(EntityType<? extends WorkLightsEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return TractorUpgrades.WORK_LIGHTS.get();
    }

    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, PLACE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ON, true);
    }

    /** Whether they're switched on (they still need the engine running, and the dark, to light anything). */
    public boolean isOn() {
        return entityData.get(DATA_ON);
    }

    public void setOn(boolean on) {
        entityData.set(DATA_ON, on);
    }

    /** Whether the lamps glow, on either side: switched on, on a tractor whose engine runs. */
    public boolean lampsLit() {
        CarEntity tractor = tractor();
        return isOn() && tractor != null && tractor.isEngineRunning();
    }

    /** Whether they light the field: their lamps glow, it's dark, and the server lets lights cast real light. */
    public boolean shining() {
        return lampsLit() && dark && CarsConfig.get(CarsConfig.REAL_HEADLIGHTS);
    }

    /** Where its lights are now (on the server). */
    public BlockPos[] lights() {
        return lights.clone();
    }

    @Override
    protected void serverTick(CarEntity tractor) {
        if (tickCount % UPDATE_EVERY == 0) {
            updateLights(tractor);
        }
    }

    @Override
    protected void tractorMissing() {
        clearLights();
    }

    /** Works out whether it's dark at the tractor, and moves the lights to where they should be (or takes them away). */
    public void updateLights(CarEntity tractor) {
        updateLights(tractor, Headlights.isDark(level(), BlockPos.containing(tractor.getX(), tractor.getY() + CabEntity.ROOF_TOP, tractor.getZ()), dark));
    }

    /** Moves the lights to where they should be with it {@code isDark} or not (or takes them away). Tests call it directly. */
    public void updateLights(CarEntity tractor, boolean isDark) {
        Level level = level();
        dark = isDark;
        BlockPos[] want = new BlockPos[SPOTS.length];
        if (shining()) {
            for (int i = 0; i < SPOTS.length; i++) {
                want[i] = spot(level, tractor, i);
            }
        }
        move(level, want);
    }

    /**
     * Where spot {@code i}'s light goes: on the ground (just over the crops) where its lamp points, short of any wall or
     * fence in the way, so light doesn't leak into a barn.
     */
    @Nullable
    private BlockPos spot(Level level, CarEntity tractor, int i) {
        Vec3 lamp = offsetFrom(tractor.position(), tractor.getYRot(), LAMPS[i]);
        Vec3 aim = offsetFrom(tractor.position(), tractor.getYRot(), SPOTS[i]).add(0.0, 0.5, 0.0);
        BlockHitResult hit = level.clip(new ClipContext(lamp, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, tractor));
        Vec3 end = aim;
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 back = aim.subtract(lamp).normalize().scale(0.7);
            end = hit.getLocation().subtract(back);
            if (end.distanceToSqr(lamp) < 1.0) {
                return null; // right up against something
            }
        }
        return settle(level, BlockPos.containing(end));
    }

    /** Up a step if the ground climbs (or a crop's in the way), and down to the ground if it falls away. */
    @Nullable
    private static BlockPos settle(Level level, BlockPos pos) {
        if (!free(level, pos)) {
            pos = pos.above();
            if (!free(level, pos)) {
                return null;
            }
        }
        for (int i = 0; i < 2 && free(level, pos.below()); i++) {
            pos = pos.below();
        }
        return pos;
    }

    /** Whether a light can go at {@code pos}: air, still water, or a work light already. */
    static boolean free(Level level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof HeadlightGlowBlock) {
            return false; // a car's headlights light it already
        }
        return state.isAir() || state.getBlock() instanceof WorkLightBlock || state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    /** Moves the lights to {@code want} (null for none), leaving any that are near enough where they are. */
    private void move(Level level, BlockPos[] want) {
        if (level.isClientSide) {
            return;
        }
        for (int i = 0; i < SPOTS.length; i++) {
            if (want[i] != null && lights[i] != null && lights[i].distSqr(want[i]) <= SLACK_SQ
                    && level.getBlockState(lights[i]).getBlock() instanceof WorkLightBlock) {
                want[i] = lights[i];
            }
        }
        // Out with the lights that are going...
        for (BlockPos old : lights) {
            if (old != null && !contains(want, old)) {
                BlockState state = level.getBlockState(old);
                if (state.getBlock() instanceof WorkLightBlock) {
                    level.setBlock(old, WorkLightBlock.leaves(state), WorkLightBlock.QUIET);
                }
            }
        }
        // ...and in with the new.
        BlockPos[] next = new BlockPos[SPOTS.length];
        for (int i = 0; i < SPOTS.length; i++) {
            BlockPos pos = want[i];
            if (pos == null || contains(next, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof WorkLightBlock) {
                if (!contains(lights, pos)) {
                    continue; // another tractor's light: it lights the spot already
                }
                if (state.getValue(WorkLightBlock.LEVEL) != BRIGHTNESS[i]) {
                    level.setBlock(pos, state.setValue(WorkLightBlock.LEVEL, BRIGHTNESS[i]), WorkLightBlock.QUIET);
                }
                next[i] = pos;
            } else if (state.isAir() || state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                level.setBlock(pos, TractorUpgrades.WORK_LIGHT.get().defaultBlockState()
                        .setValue(WorkLightBlock.LEVEL, BRIGHTNESS[i])
                        .setValue(WorkLightBlock.WATERLOGGED, !state.isAir()), WorkLightBlock.QUIET);
                next[i] = pos;
            }
        }
        System.arraycopy(next, 0, lights, 0, SPOTS.length);
    }

    /** Takes its lights away at once. */
    public void clearLights() {
        move(level(), new BlockPos[SPOTS.length]);
    }

    /** Whether one of its lights is at {@code pos}. */
    public boolean holds(BlockPos pos) {
        return contains(lights, pos);
    }

    /** Whether some tractor's work lights nearby still have a light at {@code pos}. */
    static boolean owned(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(WorkLightsEntity.class, new AABB(pos).inflate(OWNER_REACH),
                lights -> lights.isAlive() && lights.holds(pos)).isEmpty();
    }

    private static boolean contains(BlockPos[] positions, BlockPos pos) {
        for (BlockPos p : positions) {
            if (pos.equals(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            clearLights(); // taken off, or its tractor's gone (one unloading with the chunk leaves its lights to go out by themselves)
        }
        super.remove(reason);
    }

    /** Anyone may switch them on or off, as with a car's lights; taking them off needs the tractor's key. */
    @Override
    protected boolean openToAll(Player player, InteractionHand hand) {
        return !player.isSecondaryUseActive();
    }

    /** It's drawn well beyond its hitbox: along the back of the roof and out to its sides. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 1.5, getY() - 2.0, getZ() - 1.5, getX() + 1.5, getY() + 0.5, getZ() + 1.5);
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    /** Right-click to switch them off or on. */
    @Override
    protected void use(Player player, InteractionHand hand) {
        setOn(!isOn());
        playSound(SoundEvents.LEVER_CLICK, 0.6F, isOn() ? 0.7F : 0.6F);
        player.displayClientMessage(Component.translatable(isOn() ? "upgrade.reikosfarming.work_lights.on" : "upgrade.reikosfarming.work_lights.off"), true);
        CarEntity tractor = tractor();
        if (tractor != null) {
            updateLights(tractor);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setOn(!tag.contains("On") || tag.getBoolean("On"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("On", isOn());
    }
}
