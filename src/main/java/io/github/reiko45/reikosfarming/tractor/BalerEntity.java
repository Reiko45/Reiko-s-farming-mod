package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Hay Baler on a Farm Tractor: a pick-up reel with spring tines in front, and a bale chamber behind it with a plunger
 * that packs what the reel picks up into hay bales. Lowered, it cuts the grass and ferns it passes over (anything in
 * {@code reikosfarming:baler_cuts}; tall grass and large ferns count twice) and harvests and replants the ripe wheat
 * (and HarvestCraft's barley, oats and rye), three rows at a time, five with wings. Every
 * {@value #BALE_SIZE} cuttings or grain make a hay bale. It also picks up the {@link HayRowBlock rows of hay} the
 * {@link MowerEntity Mower} leaves, once they've dried, and cured hay packs twice as tight: a row's cuttings count double.
 *
 * <p>The bales (and any seeds the grain gave) go into its chamber of nine slots; once that's full, into the
 * {@link FarmTrailerEntity Farm Trailer} towed behind it, and then the tractor's toolbox, like a harvester's crops. When
 * there's nowhere left for another bale it stops and says so. The bales are vanilla hay bales: see {@link HayBaling} for
 * what they're worth at a trough, a silo or a stall.
 */
public class BalerEntity extends StorageAttachmentEntity {
    public static final int ROWS = 1;
    /** How many cuttings (or grain) make one hay bale: as many wheat as craft into one. */
    public static final int BALE_SIZE = 9;
    /**
     * How many times as tight a row of dry hay from the {@link MowerEntity Mower} packs as grass cut green: each cutting in it
     * counts this many towards a bale.
     */
    public static final int CURED_HAY_PACKS = 2;
    /** The pick-up reel's radius, in blocks. */
    private static final float REEL_RADIUS = 4.0F / 16.0F;

    /** How many hay bales are in its chamber, as players nearby see it: a few show on its back. */
    private static final EntityDataAccessor<Integer> DATA_BALES = SynchedEntityData.defineId(BalerEntity.class, EntityDataSerializers.INT);

    /** How many cuttings are packed in the chamber towards the next bale. */
    private int packed;
    /** Set once the driver's been told there's no room for more bales, so it isn't said every tick. */
    private boolean saidFull;
    /** Set once the driver's been told the rows of hay here are still too green to bale, until it next picks one up. */
    private boolean saidGreen;

    public BalerEntity(EntityType<? extends BalerEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                entityData.set(DATA_BALES, container.countItem(Items.HAY_BLOCK));
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BALES, 0);
    }

    @Override
    public Item item() {
        return HayBaling.BALER.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return HayBaling.BALER_MENU.get();
    }

    /** Nothing goes into the chamber by hand: bales only come out. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.baler.lowered");
    }

    /** Lowering or raising it again lets it say once more that the hay's still green. */
    @Override
    public void toggle(Player player) {
        saidGreen = false;
        super.toggle(player);
    }

    /** On the back of the bale chute. */
    @Override
    public double rearHitch() {
        return 22.0 / 16.0;
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / REEL_RADIUS;
    }

    /** How many hay bales are in its chamber, as this side sees it. */
    public int bales() {
        return entityData.get(DATA_BALES);
    }

    /** How many cuttings are packed towards the next bale, 0 to {@value #BALE_SIZE} - 1. */
    public int packed() {
        return packed;
    }

    /** Whether another hay bale would fit somewhere: its chamber, the Farm Trailer behind, or the tractor's toolbox. */
    private boolean hasRoom() {
        ItemStack bale = new ItemStack(Items.HAY_BLOCK);
        ToolboxEntity toolbox = toolbox();
        FarmTrailerEntity trailer = trailer();
        return fits(storage(), bale) || trailer != null && fits(trailer.bed(), bale) || toolbox != null && fits(toolbox.storage(), bale);
    }

    /** Whether {@code stack} would fit in {@code container}: an empty slot, or room on a stack of the same. */
    static boolean fits(Container container, ItemStack stack) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack in = container.getItem(slot);
            if (in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() < in.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean canWork(Player driver) {
        if (!hasRoom()) {
            if (!saidFull) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.baler.full"), true);
                saidFull = true;
            }
            return false;
        }
        saidFull = false;
        return true;
    }

    /**
     * Cuts the grass on {@code ground}, or harvests and replants the ripe grain there, and packs it into the chamber.
     */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos plant = ground.above();
        BlockState state = level.getBlockState(plant);
        if (state.is(HayBaling.BALER_CUTS)) {
            if (!hasRoom() || !mayChange(level, plant, driver)) {
                return false;
            }
            cut(level, plant, state, driver);
            return true;
        }
        if (HayRowBlock.isRow(state)) {
            return pickUp(level, plant, state, driver);
        }
        if (state.is(HayBaling.BALER_CROPS) && RightClickHarvest.isRipeHarvestableCrop(state)) {
            if (!hasRoom() || !mayChange(level, plant, driver)) {
                return false;
            }
            return RightClickHarvest.harvest(level, plant, state, driver, ItemStack.EMPTY, stack -> {
                if (stack.is(HayBaling.BALED_CROPS)) {
                    pack(level, stack.getCount());
                } else {
                    stow(level, stack); // the seeds the grain gave, besides the one it replanted with
                }
            });
        }
        return false;
    }

    /**
     * Picks up the row of hay at {@code pos}, if it's dry, and packs it: cured hay packs {@value #CURED_HAY_PACKS} times as tight
     * as fresh grass, so each cutting in it counts that many times. A row that's still green is left to dry, and the driver's
     * told so, once.
     */
    private boolean pickUp(ServerLevel level, BlockPos pos, BlockState row, Player driver) {
        if (!HayRowBlock.isDry(row)) {
            if (!saidGreen) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.baler.green"), true);
                saidGreen = true;
            }
            return false;
        }
        if (!hasRoom() || !mayChange(level, pos, driver)) {
            return false;
        }
        saidGreen = false;
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(row));
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(driver, row));
        pack(level, row.getValue(HayRowBlock.CUTTINGS) * CURED_HAY_PACKS);
        return true;
    }

    /** Cuts down the grass or fern at {@code pos} (both halves of a tall one) and packs it: two cuttings for a tall one. */
    private void cut(ServerLevel level, BlockPos pos, BlockState state, Player driver) {
        boolean tall = state.getBlock() instanceof DoublePlantBlock;
        BlockPos bottom = pos;
        if (tall && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            bottom = pos.below();
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, bottom, Block.getId(state));
        // Taking away the lower half takes the upper half with it, without dropping anything.
        level.setBlock(bottom, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_DESTROY, bottom, GameEvent.Context.of(driver, state));
        pack(level, tall ? 2 : 1);
    }

    /** Packs {@code amount} cuttings or grain into the chamber, and ties off a hay bale for every {@value #BALE_SIZE}. */
    void pack(ServerLevel level, int amount) {
        packed += amount;
        while (packed >= BALE_SIZE) {
            packed -= BALE_SIZE;
            stow(level, new ItemStack(Items.HAY_BLOCK));
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 0.6F);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    /**
     * Puts {@code stack} in its chamber, or else the Farm Trailer behind it, or else the tractor's toolbox; the last few
     * that fit nowhere drop out of its back.
     */
    private void stow(ServerLevel level, ItemStack stack) {
        ItemStack left = storage().addItem(stack);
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

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        packed = Math.max(0, Math.min(BALE_SIZE - 1, tag.getInt("Packed")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (packed > 0) {
            tag.putInt("Packed", packed);
        }
    }
}
