package io.github.reiko45.reikosfarming.plow;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A plow hitched to the tow ball of a Farm Tractor from Reiko's Car Mod. It isn't a passenger (the tractor has one
 * seat, and a passenger that isn't a player would stop anyone driving it): it follows the tractor by itself, on both
 * sides, rigidly behind the ball. Lowered, it tills a strip three blocks wide into farmland as the tractor is driven
 * forward.
 */
public class PlowEntity extends Entity {
    /** How far behind the tow ball the plow's middle sits, in blocks. */
    public static final double DRAWBAR = 1.25;
    /** Half the width of the strip it tills: three blocks wide. */
    public static final double HALF_WIDTH = 1.0;
    /** How far forward (in blocks) the plow must move in a tick for its blades to bite. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not driving: nothing is plowed along it. */
    public static final double MAX_MOVE = 4.0;
    /** Ticks a plow waits for its tractor (once the chunks around it are loaded) before it comes off. */
    public static final int LOST_TICKS = 20;
    /** How far the tractor can be from its plow, for the chunks that must be loaded before the plow gives up on it. */
    private static final double TRACTOR_REACH = 3.5;

    private static final EntityDataAccessor<Integer> DATA_TRACTOR = SynchedEntityData.defineId(PlowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(PlowEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID tractorId;
    private int lostTicks;
    /** Where the plow was last tick, on the server, so it knows what it has passed over. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** How far up the plow is, on the client, 0 lowered to 1 raised, for its animation. */
    private float lift = 1.0F;
    private float liftO = 1.0F;

    public PlowEntity(EntityType<? extends PlowEntity> type, Level level) {
        super(type, level);
    }

    /** A new plow on {@code tractor}'s tow ball, raised. Add it to the level to hitch it. */
    public static PlowEntity on(Level level, CarEntity tractor) {
        PlowEntity plow = new PlowEntity(ModRegistries.PLOW_ENTITY.get(), level);
        plow.tractorId = tractor.getUUID();
        plow.entityData.set(DATA_TRACTOR, tractor.getId());
        plow.follow(tractor);
        plow.xo = plow.getX();
        plow.yo = plow.getY();
        plow.zo = plow.getZ();
        plow.yRotO = plow.getYRot();
        return plow;
    }

    /** Whether {@code car} is a Farm Tractor, the vehicle a plow hitches to. */
    public static boolean isTractor(Entity entity) {
        return entity instanceof CarEntity car && car.carType() == CarType.FARM_TRACTOR;
    }

    /** The plow on {@code tractor}, if it has one. */
    @Nullable
    public static PlowEntity of(CarEntity tractor) {
        List<PlowEntity> plows = tractor.level().getEntitiesOfClass(PlowEntity.class, tractor.getBoundingBox().inflate(6.0),
                plow -> plow.isAlive() && plow.isHitchedTo(tractor));
        return plows.isEmpty() ? null : plows.get(0);
    }

    /** Where a plow on a tractor at {@code tractorPos}, heading {@code yaw}, sits: its middle, on the ground. */
    public static Vec3 poseFor(Vec3 tractorPos, float yaw, CarType type) {
        double radians = -yaw * Mth.DEG_TO_RAD;
        Vec3 ball = type.hitchOffset().yRot((float) radians);
        Vec3 back = new Vec3(0.0, 0.0, -DRAWBAR).yRot((float) radians);
        return new Vec3(tractorPos.x + ball.x + back.x, tractorPos.y, tractorPos.z + ball.z + back.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TRACTOR, -1);
        builder.define(DATA_LOWERED, false);
    }

    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
    }

    public boolean isHitchedTo(CarEntity tractor) {
        return tractor.getUUID().equals(tractorId) || level().isClientSide && entityData.get(DATA_TRACTOR) == tractor.getId();
    }

    /** The tractor it's hitched to, if that's loaded. */
    @Nullable
    public CarEntity tractor() {
        Entity entity;
        if (level() instanceof ServerLevel serverLevel) {
            entity = tractorId == null ? null : serverLevel.getEntity(tractorId);
        } else {
            entity = level().getEntity(entityData.get(DATA_TRACTOR));
        }
        return entity instanceof CarEntity car && car.isAlive() && isTractor(car) ? car : null;
    }

    /** 0 when lowered, 1 when raised, smoothly between, for drawing it. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftO, lift);
    }

    private void follow(CarEntity tractor) {
        Vec3 at = poseFor(tractor.position(), tractor.getYRot(), tractor.carType());
        setPos(at.x, at.y, at.z);
        setYRot(tractor.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        CarEntity tractor = tractor();
        if (level().isClientSide) {
            liftO = lift;
            lift = Mth.approach(lift, isLowered() ? 0.0F : 1.0F, 0.15F);
            if (tractor != null) {
                follow(tractor);
            }
            return;
        }
        if (tractor == null) {
            lastPos = null;
            if (tractorChunksLoaded() && ++lostTicks >= LOST_TICKS) {
                comeOff(null); // its tractor's gone: picked up, broken, or off to another dimension
            }
            return;
        }
        lostTicks = 0;
        if (entityData.get(DATA_TRACTOR) != tractor.getId()) {
            entityData.set(DATA_TRACTOR, tractor.getId());
        }
        follow(tractor);
        plow(tractor);
    }

    /** Whether every chunk the tractor could be in has its entities loaded, so a missing tractor really is gone. */
    private boolean tractorChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                BlockPos corner = BlockPos.containing(getX() + dx * TRACTOR_REACH, getY(), getZ() + dz * TRACTOR_REACH);
                if (!level.areEntitiesLoaded(ChunkPos.asLong(corner))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Tills what the plow passed over since last tick, if it's down and the tractor's being driven forward. */
    private void plow(CarEntity tractor) {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (!isLowered() || before == null || !(tractor.getControllingPassenger() instanceof Player driver)) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or backing up: the blades only bite going forward
        }
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int tilled = 0;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos ground = BlockPos.containing(x + side.x * s, getY() - 0.5, z + side.z * s);
                if (seen.add(ground.asLong()) && till(ground, driver)) {
                    tilled++;
                }
            }
        }
        if (tilled > 0 && soundCooldown == 0) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.HOE_TILL, SoundSource.BLOCKS, 0.8F,
                    0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    /** Turns the ground at {@code pos} into farmland, clearing grass and flowers off it, if it can and may. */
    boolean till(BlockPos pos, Player driver) {
        ServerLevel level = (ServerLevel) level();
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState ground = level.getBlockState(pos);
        if (!ground.is(ModTags.Blocks.PLOWABLE)) {
            return false;
        }
        BlockPos above = pos.above();
        BlockState cover = level.getBlockState(above);
        boolean plowUnder = !cover.isAir();
        if (plowUnder && !isPlowedUnder(cover)) {
            return false; // crops, saplings, anything solid: left alone
        }
        if (!mayChange(level, pos, driver) || plowUnder && !mayChange(level, above, driver)) {
            return false;
        }
        if (plowUnder) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState();
        level.setBlock(pos, farmland, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(driver, farmland));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), pos.getX() + 0.5, pos.getY() + 1.0,
                pos.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        return true;
    }

    /** Plants a plow turns under: grass, ferns and small flowers. Never crops. */
    public static boolean isPlowedUnder(BlockState cover) {
        if (!cover.getFluidState().isEmpty() || cover.hasBlockEntity()) {
            return false;
        }
        return cover.is(BlockTags.SMALL_FLOWERS)
                || cover.canBeReplaced() && !cover.is(Blocks.LIGHT) && !cover.is(BlockTags.FIRE) && !cover.is(Blocks.STRUCTURE_VOID);
    }

    /** Whether the driver may change the block at {@code pos}: not spawn protection, nor a claim (any mod that cancels it). */
    private static boolean mayChange(ServerLevel level, BlockPos pos, Player driver) {
        if (!level.mayInteract(driver, pos) || !driver.mayBuild()) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(), level, pos),
                level.getBlockState(pos.below()), driver)).isCanceled();
    }

    /**
     * Takes the plow off: into {@code player}'s inventory if there's one and there's room, otherwise it drops where it
     * is (except for a player in creative, whose inventory's full: it's just gone).
     */
    public void comeOff(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ItemStack stack = new ItemStack(ModRegistries.PLOW.get());
        if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.9F);
        discard();
    }

    /** Lowers a raised plow or raises a lowered one, and tells {@code player} which. */
    public void toggle(Player player) {
        setLowered(!isLowered());
        playSound(isLowered() ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.5F, 1.4F);
        player.displayClientMessage(Component.translatable(isLowered() ? "plow.reikosfarming.lowered" : "plow.reikosfarming.raised"), true);
    }

    /** Right-click to lower or raise it; sneak and right-click to take it off. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player)) {
            player.displayClientMessage(Component.translatable("plow.reikosfarming.locked"), true);
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            comeOff(player);
            player.displayClientMessage(Component.translatable("plow.reikosfarming.unhitched"), true);
        } else {
            toggle(player);
        }
        return InteractionResult.CONSUME;
    }

    /** A player's hit knocks it off its tractor, as an item (none in creative). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like don't knock a plow off
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player)) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            comeOff(null);
        }
        return true;
    }

    /** On the client, a hitched plow places itself behind its tractor every tick; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (tractor() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModRegistries.PLOW.get());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        tractorId = tag.hasUUID("Tractor") ? tag.getUUID("Tractor") : null;
        setLowered(tag.getBoolean("Lowered"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (tractorId != null) {
            tag.putUUID("Tractor", tractorId);
        }
        tag.putBoolean("Lowered", isLowered());
    }
}
