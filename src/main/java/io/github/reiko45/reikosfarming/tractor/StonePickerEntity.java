package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.fieldstone.FieldStones;
import io.github.reiko45.reikosfarming.fieldstone.FieldStonesBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Stone Picker on a Farm Tractor: a reel of rubber-tipped tines that rolls along the ground in front of a steel bin on two
 * wheels. Lowered, it picks the {@link FieldStonesBlock field stones} off the ground it drives over, three rows at a time (five
 * with a Wing Kit), and tips them into its bin; once that's full they go into the {@link FarmTrailerEntity Farm Trailer} behind,
 * then the tractor's toolbox, and when none has room it stops and says so.
 *
 * <p>Right-click it to open the bin: the stones come out as Field Stones, ready to build dry-stone walls.
 */
public class StonePickerEntity extends StorageAttachmentEntity {
    public static final int ROWS = 2;
    /** The reel's radius, in blocks. */
    private static final float REEL_RADIUS = 5.0F / 16.0F;

    /** How full its bin is, 0 to 1, as players nearby see it: the heap of stones in it rises. */
    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(StonePickerEntity.class, EntityDataSerializers.FLOAT);

    /** Set once the driver's been told there's no room for more stones, so it isn't said every tick. */
    private boolean saidFull;

    public StonePickerEntity(EntityType<? extends StonePickerEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                entityData.set(DATA_FILL, fill(container));
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FILL, 0.0F);
    }

    @Override
    public Item item() {
        return StonePickers.STONE_PICKER.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return StonePickers.MENU.get();
    }

    /** Nothing goes into the bin by hand: stones only come out. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.STONE_PLACE;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.stone_picker.lowered", rows());
    }

    /** On the back of the bin. */
    @Override
    public double rearHitch() {
        return 16.0 / 16.0;
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / REEL_RADIUS;
    }

    /** How full its bin is, from 0 to 1, for drawing the heap of stones in it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    private static float fill(Container bin) {
        int held = 0;
        int room = 0;
        for (int slot = 0; slot < bin.getContainerSize(); slot++) {
            ItemStack stack = bin.getItem(slot);
            held += stack.getCount();
            room += stack.isEmpty() ? 64 : stack.getMaxStackSize();
        }
        return room == 0 ? 0.0F : (float) held / room;
    }

    /** Whether there's room for another stone: in its bin, the Farm Trailer behind, or the tractor's toolbox. */
    private boolean hasRoom() {
        ItemStack stone = new ItemStack(FieldStones.FIELD_STONE.get());
        ToolboxEntity toolbox = toolbox();
        FarmTrailerEntity trailer = trailer();
        return storage().canAddItem(stone) || trailer != null && trailer.bed().canAddItem(stone)
                || toolbox != null && toolbox.storage().canAddItem(stone);
    }

    @Override
    protected boolean canWork(Player driver) {
        if (!hasRoom()) {
            if (!saidFull) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.stone_picker.full"), true);
                saidFull = true;
            }
            return false;
        }
        saidFull = false;
        return true;
    }

    /** Picks the field stones lying on {@code ground}, if there are any and it has room for them. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos spot = ground.above();
        BlockState state = level.getBlockState(spot);
        if (!state.is(FieldStones.FIELD_STONES.get()) || !hasRoom() || !mayChange(level, spot, driver)) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, spot, Block.getId(state));
        level.setBlock(spot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_DESTROY, spot, GameEvent.Context.of(driver, state));
        stow(level, new ItemStack(FieldStones.FIELD_STONE.get(), state.getValue(FieldStonesBlock.STONES)));
        return true;
    }

    /**
     * Tips {@code stones} into its bin, or else into the Farm Trailer behind it, or else the tractor's toolbox; the last few that
     * fit nowhere drop out of its back.
     */
    private void stow(ServerLevel level, ItemStack stones) {
        ItemStack left = storage().addItem(stones);
        FarmTrailerEntity trailer = trailer();
        ToolboxEntity toolbox = toolbox();
        if (!left.isEmpty() && trailer != null) {
            left = trailer.load(left);
        }
        if (!left.isEmpty() && toolbox != null) {
            left = toolbox.storage().addItem(left);
        }
        if (!left.isEmpty()) {
            Vec3 back = position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(rearHitch()));
            Block.popResource(level, BlockPos.containing(back.x, getY() + 0.5, back.z), left);
        }
    }
}
