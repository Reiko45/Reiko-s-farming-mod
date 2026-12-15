package io.github.reiko45.reikosfarming.denim;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The cotton in a Cotton Gin's hopper, and the lint and seed it has cleaned. Each batch takes up to {@value #BATCH} bolls: the saws
 * pull the fiber through the ribs and leave the seeds behind, so each boll gives a Cotton Lint, and with
 * {@code cottonGinSeedChance} a cotton seed as well (from the same mod as the boll: HarvestCraft's for its cotton).
 */
public class CottonGinBlockEntity extends CrankMachineBlockEntity {
    public static final int COTTON = 0;
    public static final int LINT = 1;
    public static final int SEEDS = 2;
    /** Bolls ginned in one batch. */
    public static final int BATCH = 4;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != COTTON || isCotton(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updateLook();
        }
    };
    private final IItemHandler automation = new AutomationHandler();

    public CottonGinBlockEntity(BlockPos pos, BlockState state) {
        super(Denim.COTTON_GIN_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put cotton in from any side and take lint and seed out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getCotton() {
        return items.getStackInSlot(COTTON);
    }

    public ItemStack getLint() {
        return items.getStackInSlot(LINT);
    }

    public ItemStack getSeeds() {
        return items.getStackInSlot(SEEDS);
    }

    /** Whether a gin cleans {@code stack}: a raw cotton boll. */
    public static boolean isCotton(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Denim.SEED_COTTON);
    }

    /** Puts as much of {@code stack} in the hopper as fits. Doesn't change {@code stack}: returns how many were taken. */
    public int addCotton(ItemStack stack) {
        if (!isCotton(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(COTTON, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes out the lint and seed it has cleaned. */
    public List<ItemStack> takeOutput() {
        ItemStack lint = items.extractItem(LINT, getLint().getCount(), false);
        ItemStack seeds = items.extractItem(SEEDS, getSeeds().getCount(), false);
        return List.of(lint, seeds);
    }

    /** The cotton seed a boll of {@code cotton} gives back: from the boll's own mod if it has one, else the one grass gives. */
    public static Item seedFor(ItemStack cotton) {
        String mod = BuiltInRegistries.ITEM.getKey(cotton.getItem()).getNamespace();
        Optional<HolderSet.Named<Item>> seeds = BuiltInRegistries.ITEM.getTag(Denim.COTTON_SEEDS);
        if (seeds.isPresent()) {
            for (Holder<Item> holder : seeds.get()) {
                if (holder.unwrapKey().map(key -> key.location().getNamespace().equals(mod)).orElse(false)) {
                    return holder.value();
                }
            }
        }
        return FiberKind.COTTON.wildSeeds();
    }

    @Override
    protected int batchTime() {
        return Math.max(1, Config.COTTON_GIN_TIME.get());
    }

    @Override
    public int handTurns() {
        return Math.max(1, Config.COTTON_GIN_HAND_TURNS.get());
    }

    /** How many bolls the next batch takes. */
    private int batchSize() {
        return Math.min(BATCH, getCotton().getCount());
    }

    @Override
    public Turn ready() {
        ItemStack cotton = getCotton();
        if (cotton.isEmpty()) {
            return Turn.EMPTY;
        }
        int bolls = batchSize();
        boolean lintFits = fits(getLint(), new ItemStack(Denim.COTTON_LINT.get()), bolls);
        boolean seedsFit = fits(getSeeds(), new ItemStack(seedFor(cotton)), bolls);
        return lintFits && seedsFit ? Turn.TURNED : Turn.FULL;
    }

    /** Whether {@code count} more of {@code made} fit with {@code there}. */
    private static boolean fits(ItemStack there, ItemStack made, int count) {
        return there.isEmpty()
                || ItemStack.isSameItemSameComponents(there, made) && there.getCount() + count <= there.getMaxStackSize();
    }

    @Override
    protected void finish() {
        ItemStack cotton = getCotton();
        int bolls = batchSize();
        Item seed = seedFor(cotton);
        int seeds = 0;
        double chance = Config.COTTON_GIN_SEED_CHANCE.get();
        for (int boll = 0; boll < bolls; boll++) {
            if (level.getRandom().nextDouble() < chance) {
                seeds++;
            }
        }
        items.extractItem(COTTON, bolls, false);
        items.insertItem(LINT, new ItemStack(Denim.COTTON_LINT.get(), bolls), false);
        if (seeds > 0) {
            items.insertItem(SEEDS, new ItemStack(seed, seeds), false);
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Denim.COTTON_LINT.get())),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 8, 0.25, 0.15, 0.25, 0.02);
        }
        level.playSound(null, worldPosition, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 0.9F);
    }

    @Override
    protected void playCrankSound() {
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.6F, 1.1F);
        }
    }

    /** Shows cotton in the hopper and lint in the lint box when there is some. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(CottonGinBlock.COTTON)) {
            return;
        }
        BlockState updated = state.setValue(CottonGinBlock.COTTON, !getCotton().isEmpty()).setValue(CottonGinBlock.LINT, !getLint().isEmpty());
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getCotton(), getLint(), getSeeds());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
    }

    /** Cotton goes in, lint and seed come out; never the other way round. */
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
            return slot == COTTON ? items.insertItem(COTTON, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == COTTON ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == COTTON && isCotton(stack);
        }
    }
}
