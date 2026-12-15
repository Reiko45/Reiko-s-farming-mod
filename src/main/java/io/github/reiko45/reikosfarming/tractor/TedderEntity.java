package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A rotary Tedder on a Farm Tractor: a green toolbar with four spinning rotors of spring tines, each on a little wheel, that
 * fluff up and turn the {@link HayRowBlock rows of hay} the {@link MowerEntity Mower} left, five rows at a time (seven with a
 * Wing Kit's two more rotors). Lowered, it works one of two ways, which right-clicking it switches between:
 *
 * <ul>
 *   <li><b>tedding</b>: every row it passes over is shaken out loose, so it dries twice as fast, and a row that was rained on is
 *       shaken dry again;</li>
 *   <li><b>raking</b>: its rotors throw the rows in to the middle, and the windrow board behind lays them in one thick windrow
 *       down its middle, as much as {@value HayRowBlock#MAX_CUTTINGS} cuttings to a block, so the Hay Baler gathers a whole
 *       mown strip in one pass. A windrow dries as slowly as the greenest row raked into it, and isn't turned.</li>
 * </ul>
 */
public class TedderEntity extends AttachmentEntity {
    /** Half the width of the strip it turns: five rows. */
    public static final double TED_HALF_WIDTH = 2.0;
    /** Half the width of the strip it turns with the Wing Kit's two more rotors: seven rows. */
    public static final double WINGED_TED_HALF_WIDTH = 3.0;
    /** How fast the rotors turn once they're up to speed, in radians a tick. */
    public static final float ROTOR_SPEED = 0.45F;
    private static final float ROTOR_SPIN_UP = 0.03F;

    /** Whether it rakes the rows into a windrow, rather than turning them where they lie. */
    private static final EntityDataAccessor<Boolean> DATA_RAKING = SynchedEntityData.defineId(TedderEntity.class, EntityDataSerializers.BOOLEAN);

    /** How far the rotors have turned, on the client, in radians, and how fast they're turning. */
    private float rotors;
    private float rotorsO;
    private float rotorSpeed;
    /** How far down the windrow board is, on the client: 0 up out of the way, 1 down for raking. */
    private float board;
    private float boardO;

    public TedderEntity(EntityType<? extends TedderEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RAKING, false);
    }

    @Override
    public Item item() {
        return HayMaking.TEDDER.get();
    }

    /** Whether it rakes rows into a windrow (true) or turns them where they lie (false). */
    public boolean raking() {
        return entityData.get(DATA_RAKING);
    }

    public void setRaking(boolean raking) {
        entityData.set(DATA_RAKING, raking);
    }

    /** Five rows, or seven with the wings' two more rotors. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_TED_HALF_WIDTH : TED_HALF_WIDTH;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.AZALEA_LEAVES_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable(raking() ? "attachment.reikosfarming.tedder.lowered_raking" : "attachment.reikosfarming.tedder.lowered",
                rows());
    }

    /** The rotors' wheels are three pixels in radius. */
    @Override
    public float spinPerBlock() {
        return 16.0F / 3.0F;
    }

    /** On the back of the toolbar's middle, below the windrow board. */
    @Override
    public double rearHitch() {
        return 18.0 / 16.0;
    }

    /** How far the rotors have turned, in radians, for drawing them. */
    public float rotors(float partialTick) {
        return Mth.lerp(partialTick, rotorsO, rotors);
    }

    /** How far down the windrow board is, 0 to 1, for drawing it. */
    public float board(float partialTick) {
        return Mth.lerp(partialTick, boardO, board);
    }

    /** Right-clicking it switches it between tedding and raking. */
    @Override
    protected void use(Player player) {
        setRaking(!raking());
        playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.6F, raking() ? 0.8F : 1.1F);
        player.displayClientMessage(Component.translatable(raking() ? "attachment.reikosfarming.tedder.raking" : "attachment.reikosfarming.tedder.tedding"),
                true);
    }

    /** Turns the row of hay lying on {@code ground}, or rakes it in to the windrow down its middle. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos pos = ground.above();
        BlockState row = level.getBlockState(pos);
        if (!HayRowBlock.isRow(row)) {
            return false;
        }
        return raking() ? rake(level, pos, row, driver) : ted(level, pos, row, driver);
    }

    /** Shakes the row at {@code pos} out loose, and dry if it was wet. Returns false if there was nothing to do. */
    private boolean ted(ServerLevel level, BlockPos pos, BlockState row, Player driver) {
        if (row.getValue(HayRowBlock.TEDDED) && !row.getValue(HayRowBlock.WET) || !mayChange(level, pos, driver)) {
            return false;
        }
        level.setBlock(pos, row.setValue(HayRowBlock.TEDDED, true).setValue(HayRowBlock.WET, false), Block.UPDATE_ALL);
        toss(level, pos, row);
        return true;
    }

    /**
     * Rakes the row at {@code pos} in to the windrow along the tedder's middle, as much of it as there's room for there. A row
     * on the middle already stays where it is. Returns false if nothing moved.
     */
    private boolean rake(ServerLevel level, BlockPos pos, BlockState row, Player driver) {
        BlockPos target = middleOf(pos);
        if (target.equals(pos) || !level.isLoaded(target) || !mayChange(level, pos, driver) || !mayChange(level, target, driver)) {
            return false;
        }
        int cuttings = row.getValue(HayRowBlock.CUTTINGS);
        BlockState there = level.getBlockState(target);
        BlockState windrow;
        int moved;
        if (HayRowBlock.isRow(there)) {
            moved = Math.min(cuttings, HayRowBlock.MAX_CUTTINGS - there.getValue(HayRowBlock.CUTTINGS));
            if (moved <= 0) {
                return false;
            }
            windrow = there.setValue(HayRowBlock.CUTTINGS, there.getValue(HayRowBlock.CUTTINGS) + moved)
                    .setValue(HayRowBlock.DRYNESS, Math.min(there.getValue(HayRowBlock.DRYNESS), row.getValue(HayRowBlock.DRYNESS)))
                    .setValue(HayRowBlock.WET, there.getValue(HayRowBlock.WET) || row.getValue(HayRowBlock.WET))
                    .setValue(HayRowBlock.TEDDED, false);
        } else if (there.isAir() && row.canSurvive(level, target)) {
            moved = cuttings;
            windrow = row.setValue(HayRowBlock.TEDDED, false);
        } else {
            return false; // grass still standing there, or a fence post: the hay stays put
        }
        level.setBlock(target, windrow, Block.UPDATE_ALL);
        if (moved == cuttings) {
            level.removeBlock(pos, false);
        } else {
            level.setBlock(pos, row.setValue(HayRowBlock.CUTTINGS, cuttings - moved), Block.UPDATE_ALL);
        }
        toss(level, pos, row);
        return true;
    }

    /** The block on the tedder's middle line that's level with {@code pos}: where the windrow goes. */
    BlockPos middleOf(BlockPos pos) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 center = Vec3.atCenterOf(pos);
        double across = (center.x - getX()) * side.x + (center.z - getZ()) * side.z;
        return BlockPos.containing(center.x - side.x * across, center.y, center.z - side.z * across);
    }

    /** Bits of hay thrown up off the tines. */
    private static void toss(ServerLevel level, BlockPos pos, BlockState row) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, row), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                3, 0.35, 0.15, 0.35, 0.05);
    }

    // --- The rotors and the board, on the client

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        rotorsO = rotors;
        boolean running = tractor != null && isLowered() && tractor.getControllingPassenger() != null;
        rotorSpeed = Mth.approach(rotorSpeed, running ? ROTOR_SPEED : 0.0F, ROTOR_SPIN_UP);
        rotors += rotorSpeed;
        if (rotors > Mth.TWO_PI * 64.0F) {
            rotors -= Mth.TWO_PI * 64.0F;
            rotorsO -= Mth.TWO_PI * 64.0F;
        }
        boardO = board;
        board = Mth.approach(board, raking() ? 1.0F : 0.0F, 0.1F);
    }

    // --- Saving

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRaking(tag.getBoolean("Raking"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (raking()) {
            tag.putBoolean("Raking", true);
        }
    }
}
