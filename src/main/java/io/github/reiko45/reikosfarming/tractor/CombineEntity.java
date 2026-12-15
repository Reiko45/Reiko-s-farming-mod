package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.grain.GrainSackItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A pull-type grain combine on a Farm Tractor: a wide header in front, with a bat reel turning over a cutter bar and an auger
 * that sweeps the cut grain into the middle, a feeder house up into the threshing drum in the red body behind, a bagging
 * platform on its right side where the clean grain runs into sacks, and a straw spreader at the back.
 *
 * <p>Lowered, it cuts, threshes and replants the ripe grain it drives over (anything in {@code reikosfarming:combine_crops}:
 * wheat, rye, barley, oats and spelt, HarvestCraft's too, rice and sorghum), five rows at a time, seven with a Wing Kit. The
 * threshed grain is bagged in the Grain Sacks on its platform: a sack already holding that grain at that quality first, then a
 * fresh empty sack, so every quality the harvest rolled stays in a sack of its own and none of it is lost. Without empty sacks
 * (or room) the grain is kept loose on the platform, then in the {@link FarmTrailerEntity Farm Trailer} it tows, then the
 * tractor's toolbox, like the seeds the threshing shakes out. The straw is chopped and spread back over the field.
 *
 * <p>Right-click it to open the platform; right-click it with empty sacks to load them.
 */
public class CombineEntity extends StorageAttachmentEntity {
    public static final int ROWS = 2;
    /** Five rows, or seven with wings. */
    public static final double HEADER_HALF_WIDTH = 2.0;
    public static final double WINGED_HEADER_HALF_WIDTH = 3.0;
    /** The bat reel's radius, in blocks. */
    private static final float REEL_RADIUS = 6.0F / 16.0F;
    /** Ticks between puffs of chopped straw out of its back. */
    private static final int STRAW_PUFF_TICKS = 4;

    /** How many full or part-full sacks are on its platform, as players nearby see it: a few show standing there. */
    private static final EntityDataAccessor<Integer> DATA_SACKS = SynchedEntityData.defineId(CombineEntity.class, EntityDataSerializers.INT);

    /** Set once the driver's been told there's no room for more grain, so it isn't said every tick. */
    private boolean saidFull;
    private long lastPuff;

    public CombineEntity(EntityType<? extends CombineEntity> type, Level level) {
        super(type, level, ROWS);
        storage().addListener(container -> {
            if (!level().isClientSide()) {
                entityData.set(DATA_SACKS, filledSacks(container));
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SACKS, 0);
    }

    @Override
    public Item item() {
        return Combines.COMBINE.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return Combines.MENU.get();
    }

    /** What goes on its platform by hand: Grain Sacks, full or empty. */
    public static boolean takes(ItemStack stack) {
        return stack.getItem() instanceof GrainSackItem;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return takes(stack);
    }

    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_HEADER_HALF_WIDTH : HEADER_HALF_WIDTH;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.CROP_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        String key = emptySacks() > 0 ? "attachment.reikosfarming.combine.lowered" : "attachment.reikosfarming.combine.lowered_no_sacks";
        return Component.translatable(key, rows());
    }

    /** Behind the straw spreader at its back. */
    @Override
    public double rearHitch() {
        return 46.0 / 16.0;
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / REEL_RADIUS;
    }

    /** How many full or part-full sacks are on its platform, as this side sees it. */
    public int sacks() {
        return entityData.get(DATA_SACKS);
    }

    private static int filledSacks(Container container) {
        int count = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.getItem() instanceof GrainSackItem && !GrainSackItem.isEmpty(stack)) {
                count++;
            }
        }
        return count;
    }

    /** How many empty sacks are waiting on its platform. */
    public int emptySacks() {
        int count = 0;
        for (ItemStack stack : storage().getItems()) {
            if (stack.getItem() instanceof GrainSackItem && GrainSackItem.isEmpty(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Right-clicking it with empty Grain Sacks loads them onto its platform. */
    @Override
    protected boolean useWith(Player player, InteractionHand hand, ItemStack held) {
        if (!(held.getItem() instanceof GrainSackItem) || !GrainSackItem.isEmpty(held)) {
            return false;
        }
        int before = held.getCount();
        ItemStack left = storage().addItem(held.copy());
        int loaded = before - left.getCount();
        if (loaded > 0) {
            held.shrink(loaded);
            playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.9F);
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.combine.sacks_loaded", loaded, emptySacks()), true);
        } else {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.combine.platform_full"), true);
        }
        return true;
    }

    /** Whether another stack of grain would fit somewhere: a sack, its platform, the Farm Trailer behind, or the toolbox. */
    private boolean hasRoom() {
        for (ItemStack stack : storage().getItems()) {
            if (stack.isEmpty() || stack.getItem() instanceof GrainSackItem && (GrainSackItem.isEmpty(stack)
                    || GrainSackItem.getContents(stack).count() < GrainSackItem.getContents(stack).capacity(GrainSackItem.STACKS, ItemStack.EMPTY))) {
                return true;
            }
        }
        ItemStack grain = new ItemStack(net.minecraft.world.item.Items.WHEAT);
        ToolboxEntity toolbox = toolbox();
        FarmTrailerEntity trailer = trailer();
        return trailer != null && BalerEntity.fits(trailer.bed(), grain) || toolbox != null && BalerEntity.fits(toolbox.storage(), grain);
    }

    @Override
    protected boolean canWork(Player driver) {
        if (!hasRoom()) {
            if (!saidFull) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.combine.full"), true);
                saidFull = true;
            }
            return false;
        }
        saidFull = false;
        return true;
    }

    /** Cuts, threshes and replants the ripe grain on {@code ground}, bagging the grain and keeping the seeds. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos plant = ground.above();
        BlockState state = level.getBlockState(plant);
        if (!state.is(Combines.COMBINE_CROPS) || !RightClickHarvest.isRipeHarvestableCrop(state) || !mayChange(level, plant, driver)) {
            return false;
        }
        boolean harvested = RightClickHarvest.harvest(level, plant, state, driver, ItemStack.EMPTY, stack -> {
            if (GrainSackItem.canHold(stack)) {
                bag(level, stack);
            } else {
                stow(level, stack); // the seeds the grain gave, besides the one it replanted with
            }
        });
        if (harvested) {
            spreadStraw(level);
        }
        return harvested;
    }

    /**
     * Bags {@code grain}: into sacks on its platform already holding the same grain at the same quality, then into fresh empty
     * sacks; what's left over goes loose onto the platform, the trailer or the toolbox.
     */
    public void bag(ServerLevel level, ItemStack grain) {
        ItemStack left = grain.copy();
        for (int slot = 0; slot < storage().getContainerSize() && !left.isEmpty(); slot++) {
            ItemStack sack = storage().getItem(slot);
            if (sack.getItem() instanceof GrainSackItem && !GrainSackItem.isEmpty(sack)) {
                int moved = GrainSackItem.add(sack, left);
                if (moved > 0) {
                    left.shrink(moved);
                    storage().setChanged();
                }
            }
        }
        while (!left.isEmpty() && openSack(left)) {
            // each fresh sack takes what it can; the loop opens another while there's grain and an empty sack
        }
        if (!left.isEmpty()) {
            stow(level, left);
        }
    }

    /** Takes an empty sack from the platform, fills it with as much of {@code grain} as fits, and sets it down. */
    private boolean openSack(ItemStack grain) {
        int emptySlot = -1;
        int freeSlot = -1;
        for (int slot = 0; slot < storage().getContainerSize(); slot++) {
            ItemStack stack = storage().getItem(slot);
            if (emptySlot < 0 && stack.getItem() instanceof GrainSackItem && GrainSackItem.isEmpty(stack)) {
                emptySlot = slot;
            } else if (freeSlot < 0 && stack.isEmpty()) {
                freeSlot = slot;
            }
        }
        if (emptySlot < 0) {
            return false;
        }
        ItemStack empties = storage().getItem(emptySlot);
        int target = empties.getCount() == 1 ? emptySlot : freeSlot;
        if (target < 0) {
            return false; // nowhere to set a filled sack down
        }
        ItemStack sack = empties.split(1);
        int moved = GrainSackItem.add(sack, grain);
        grain.shrink(moved);
        storage().setItem(target, sack);
        storage().setChanged();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.6F, 0.7F);
        return moved > 0;
    }

    /**
     * Puts {@code stack} loose on its platform, or else in the Farm Trailer behind it, or else in the tractor's toolbox; the last
     * few that fit nowhere drop out of its back.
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

    /** A puff of chopped straw out of the spreader at its back, now and then while it works. */
    private void spreadStraw(ServerLevel level) {
        long now = level.getGameTime();
        if (now - lastPuff < STRAW_PUFF_TICKS) {
            return;
        }
        lastPuff = now;
        Vec3 back = position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(rearHitch() - 0.3));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), back.x, getY() + 0.7, back.z,
                10, 0.6, 0.15, 0.2, 0.05);
        level.sendParticles(ParticleTypes.WHITE_ASH, back.x, getY() + 0.9, back.z, 6, 0.8, 0.2, 0.3, 0.01);
    }
}
