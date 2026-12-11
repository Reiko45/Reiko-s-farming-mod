package io.github.reiko45.reikosfarming.sign;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A Farm Sign's reading of the row in front of it, taken every couple of seconds on the server and sent to players
 * nearby, who see it on the board. It also keeps how many rows wide it reads, and a name given to the sign in an anvil,
 * which the board shows in place of the crop's.
 */
public class FarmSignBlockEntity extends BlockEntity {
    /** How many rows wide it can read, in the order right-clicking goes through them. */
    public static final int[] WIDTHS = {1, 3, 5};
    /** Ticks between readings. */
    public static final int INTERVAL = 40;

    private int width = 1;
    @Nullable
    private Component customName;
    private CropReading reading = CropReading.NONE;
    /** Set when it should read the row at its next tick, not wait its turn: just placed, or just widened. */
    private boolean readSoon = true;

    public FarmSignBlockEntity(BlockPos pos, BlockState state) {
        super(FarmSigns.BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FarmSignBlockEntity sign) {
        if (sign.readSoon || Math.floorMod(level.getGameTime() + pos.asLong(), INTERVAL) == 0) {
            sign.readSoon = false;
            sign.refresh();
        }
    }

    /** Reads the row now, and tells players nearby (and comparators) if anything's changed. */
    public void refresh() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockState state = getBlockState();
        CropReading next = CropReading.read(serverLevel, worldPosition, state.getValue(FarmSignBlock.FACING),
                state.getValue(FarmSignBlock.HANGING), width, length());
        if (!next.sameAs(reading)) {
            reading = next;
            setChanged(); // comparators read the signal again
            serverLevel.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** How far down the row it reads, in blocks. */
    public static int length() {
        return Mth.clamp(Config.FARM_SIGN_LENGTH.get(), 1, 64);
    }

    public CropReading reading() {
        return reading;
    }

    public int width() {
        return width;
    }

    /** Reads {@code width} rows (1, 3 or 5) from now on. */
    public void setWidth(int width) {
        this.width = width;
        readSoon = true;
        setChanged();
    }

    /** The name it was given in an anvil, if any. */
    @Nullable
    public Component customName() {
        return customName;
    }

    /** Right-clicked: reads the next width round, reads the row again, and tells {@code player}. */
    public void widen(Player player) {
        int next = WIDTHS[0];
        for (int i = 0; i < WIDTHS.length; i++) {
            if (WIDTHS[i] == width) {
                next = WIDTHS[(i + 1) % WIDTHS.length];
            }
        }
        setWidth(next);
        refresh();
        readSoon = false;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        player.displayClientMessage(Component.translatable(width == 1 ? "block.reikosfarming.farm_sign.reads_row"
                : "block.reikosfarming.farm_sign.reads_rows", width, length()), true);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        width = tag.contains("Width") ? tag.getInt("Width") : 1;
        customName = tag.contains("CustomName") ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
        reading = tag.contains("Reading") ? CropReading.load(tag.getCompound("Reading"), registries) : CropReading.NONE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Width", width);
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName, registries));
        }
        tag.put("Reading", reading.save(registries));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // The name from an anvil goes onto the sign when it's placed, and back onto the item when it's broken.

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        customName = input.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(DataComponents.CUSTOM_NAME, customName);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("CustomName");
    }
}
