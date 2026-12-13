package io.github.reiko45.reikosfarming.silk;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The silkworms on a Silkworm Tray, the Mulberry Leaves laid out for them, the eggs kept for the next batch and the
 * cocoons they spun.
 *
 * <p>A batch goes: a lot of Silkworm Eggs hatches ({@code silkwormHatchTime}); the silkworms eat one of the leaves on the
 * tray every {@code silkwormEatTime} ticks, waiting when there are none, and grow; once they've eaten
 * {@code silkwormLeavesToSpin} they spin ({@code silkwormSpinTime}) into {@code silkwormCocoons} Silk Cocoons. A few
 * moths hatch first and lay the eggs for the next batch (and now and then a second lot, {@code silkwormExtraEggsChance}),
 * which wait with the tray's spare eggs. Once the cocoons are taken off, by hand or by a hopper, the next batch starts.
 */
public class SilkwormTrayBlockEntity extends BlockEntity {
    public static final int LEAVES = 0;
    public static final int EGGS = 1;
    public static final int COCOONS = 2;
    /** The most leaves a tray holds, and the most spare eggs. */
    public static final int MAX_LEAVES = 16;
    public static final int MAX_EGGS = 16;
    private static final int INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public int getSlotLimit(int slot) {
            return switch (slot) {
                case LEAVES -> MAX_LEAVES;
                case EGGS -> MAX_EGGS;
                default -> 64;
            };
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case LEAVES -> isFood(stack);
                case EGGS -> isEggs(stack);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                if (slot == COCOONS && stage == TrayStage.COCOONS && getCocoons().isEmpty()) {
                    stage = TrayStage.EMPTY;
                }
                if (stage == TrayStage.EMPTY) {
                    startBatch();
                }
                show();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private TrayStage stage = TrayStage.EMPTY;
    /** Ticks into the current step: hatching, the leaf being eaten, or spinning. */
    private int timer;
    /** Leaves this batch has eaten. */
    private int eaten;
    private int clock;

    public SilkwormTrayBlockEntity(BlockPos pos, BlockState state) {
        super(Sericulture.SILKWORM_TRAY_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers lay leaves and eggs on the tray from any side and take the cocoons off. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public TrayStage getStage() {
        return stage;
    }

    public ItemStack getLeaves() {
        return items.getStackInSlot(LEAVES);
    }

    public ItemStack getEggs() {
        return items.getStackInSlot(EGGS);
    }

    public ItemStack getCocoons() {
        return items.getStackInSlot(COCOONS);
    }

    /** Leaves this batch has eaten so far. */
    public int getEaten() {
        return eaten;
    }

    public static boolean isFood(ItemStack stack) {
        return stack.is(Sericulture.SILKWORM_FOOD);
    }

    public static boolean isEggs(ItemStack stack) {
        return stack.is(Sericulture.SILKWORM_EGGS.get());
    }

    public static int leavesToSpin() {
        return Math.max(1, Config.SILKWORM_LEAVES_TO_SPIN.get());
    }

    /** Lays as many of {@code stack} on the tray as fit: leaves, or eggs. Doesn't change {@code stack}: returns how many went. */
    public int add(ItemStack stack) {
        int slot = isFood(stack) ? LEAVES : isEggs(stack) ? EGGS : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the cocoons off the tray, which starts the next batch. */
    public ItemStack takeCocoons() {
        return items.extractItem(COCOONS, getCocoons().getCount(), false);
    }

    /** Takes the spare eggs off the tray, or if there are none, the leaves. The batch on it stays. */
    public ItemStack takeSpares() {
        int slot = getEggs().isEmpty() ? LEAVES : EGGS;
        return items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SilkwormTrayBlockEntity tray) {
        if (++tray.clock >= INTERVAL) {
            tray.clock = 0;
            tray.advance(INTERVAL);
        }
    }

    /** Moves the batch on by {@code ticks}: hatching, eating, spinning. */
    public void advance(int ticks) {
        TrayStage before = stage;
        int eatenBefore = eaten;
        switch (stage) {
            case EMPTY -> startBatch();
            case EGGS -> {
                timer += ticks;
                if (timer >= Math.max(1, Config.SILKWORM_HATCH_TIME.get())) {
                    stage = TrayStage.SMALL;
                    timer = 0;
                }
            }
            case SMALL, LARGE -> eat(ticks);
            case SPINNING -> {
                timer += ticks;
                if (timer >= Math.max(1, Config.SILKWORM_SPIN_TIME.get())) {
                    finishSpinning();
                }
            }
            case COCOONS -> {
                if (getCocoons().isEmpty()) {
                    stage = TrayStage.EMPTY;
                    startBatch();
                }
            }
        }
        if (ticks > 0) {
            setChanged();
        }
        if (stage != before || eaten != eatenBefore) {
            show();
        }
    }

    /** The silkworms eat what leaves there are, one every {@code silkwormEatTime} ticks, and spin once they've had enough. */
    private void eat(int ticks) {
        int eatTime = Math.max(1, Config.SILKWORM_EAT_TIME.get());
        int need = leavesToSpin();
        if (getLeaves().isEmpty()) {
            return; // they wait for leaves, and the leaf they'd started on is gone with the last one
        }
        timer += ticks;
        while (timer >= eatTime && eaten < need && !getLeaves().isEmpty()) {
            timer -= eatTime;
            eaten++;
            items.getStackInSlot(LEAVES).shrink(1);
            if (level != null) {
                level.playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.25F, 1.8F);
            }
        }
        if (getLeaves().isEmpty()) {
            items.setStackInSlot(LEAVES, ItemStack.EMPTY);
            timer = 0;
        }
        if (eaten >= need) {
            stage = TrayStage.SPINNING;
            timer = 0;
        } else {
            stage = eaten * 2 >= need ? TrayStage.LARGE : TrayStage.SMALL;
        }
    }

    /** The cocoons are spun: they wait on the tray, and the eggs the moths laid join the spare eggs. */
    private void finishSpinning() {
        ItemStack cocoons = new ItemStack(Sericulture.SILK_COCOON.get(), Math.max(1, Config.SILKWORM_COCOONS.get()));
        stage = TrayStage.COCOONS;
        timer = 0;
        eaten = 0;
        int eggs = 1;
        if (level != null && level.getRandom().nextDouble() < Config.SILKWORM_EXTRA_EGGS_CHANCE.get()) {
            eggs++;
        }
        // The stage is set first, so taking the cocoons (not putting them there) is what starts the next batch.
        items.insertItem(COCOONS, cocoons.copy(), false);
        items.insertItem(EGGS, new ItemStack(Sericulture.SILKWORM_EGGS.get(), eggs), false);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            serverLevel.sendParticles(ParticleTypes.WHITE_ASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.3,
                    worldPosition.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.0);
            FarmLedger.recordGoods(serverLevel, Vec3.atCenterOf(worldPosition), null, cocoons);
        }
    }

    /** Starts a batch from the spare eggs, if the tray is empty and there are some. */
    private void startBatch() {
        if (stage != TrayStage.EMPTY || !getCocoons().isEmpty() || getEggs().isEmpty()) {
            return;
        }
        items.getStackInSlot(EGGS).shrink(1);
        if (getEggs().isEmpty()) {
            items.setStackInSlot(EGGS, ItemStack.EMPTY);
        }
        stage = TrayStage.EGGS;
        timer = 0;
        eaten = 0;
        setChanged();
        show();
    }

    /** Puts the batch's stage and whether there are leaves on the tray in the block state, for the model. */
    private void show() {
        BlockState state = getBlockState();
        if (level == null || level.isClientSide() || !state.hasProperty(SilkwormTrayBlock.STAGE)) {
            return;
        }
        BlockState shown = state.setValue(SilkwormTrayBlock.STAGE, stage).setValue(SilkwormTrayBlock.LEAVES, !getLeaves().isEmpty());
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
    }

    /** Everything on it that can be picked up, for dropping when it's broken: the batch on it is lost. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            contents.add(items.getStackInSlot(slot));
        }
        return contents;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putString("Stage", stage.getSerializedName());
        tag.putInt("Timer", timer);
        tag.putInt("Eaten", eaten);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        stage = TrayStage.byName(tag.getString("Stage"));
        timer = tag.getInt("Timer");
        eaten = tag.getInt("Eaten");
    }

    /** Leaves and eggs go on, cocoons come off; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == COCOONS ? stack : items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == COCOONS ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != COCOONS && items.isItemValid(slot, stack);
        }
    }
}
