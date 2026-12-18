package io.github.reiko45.reikosfarming.butchery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The meat lying on a Butchery Block, up to {@code butcheryBlockCapacity} pieces of one kind, and how far the top piece is
 * chopped. Each chop of a {@link Butchery#BUTCHERING_TOOLS butchering tool} counts one, a cleaver's two; once the piece has
 * had its {@link ButcheringRecipe#chops() chops} it falls apart into its cuts, which pop out on top, and the tool wears a
 * little.
 */
public class ButcheryBlockEntity extends BlockEntity {
    private final ItemStackHandler meat = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canCut(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return Config.BUTCHERY_BLOCK_CAPACITY.get();
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    /** Chops the top piece has had so far. */
    private int chops;
    private final IItemHandler itemHandler = new MeatItemHandler();

    public ButcheryBlockEntity(BlockPos pos, BlockState state) {
        super(Butchery.BUTCHERY_BLOCK_ENTITY.get(), pos, state);
    }

    /** The meat on the block. Don't change the stack. */
    public ItemStack meat() {
        return meat.getStackInSlot(0);
    }

    /** Chops the top piece has had so far. */
    public int chops() {
        return chops;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The recipe that cuts {@code stack}, if any. */
    public Optional<RecipeHolder<ButcheringRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(Butchery.BUTCHERING_TYPE.get(), new SingleRecipeInput(stack), level);
    }

    /** Whether {@code stack} is something the block cuts up. */
    public boolean canCut(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** Lays as much of {@code stack} on the block as fits, if it's meat of the same kind, and returns what didn't. Doesn't change {@code stack}. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        return canCut(stack) ? meat.insertItem(0, stack.copy(), simulate) : stack;
    }

    /** Takes all the meat off the block, and starts over on the chopping. */
    public ItemStack takeAll() {
        ItemStack taken = meat.extractItem(0, meat().getCount(), false);
        chops = 0;
        changed();
        return taken;
    }

    /** How many chops {@code tool} gives: two with a cleaver, one with any other butchering tool, none with anything else. */
    public static int chopsWith(ItemStack tool) {
        if (tool.is(Butchery.CLEAVERS)) {
            return 2;
        }
        return tool.is(Butchery.BUTCHERING_TOOLS) ? 1 : 0;
    }

    /**
     * Chops the top piece once with {@code tool}, held by {@code user} in {@code slot}. When that finishes it, the piece is
     * cut up, the cuts pop out on top and the tool wears a little (not in creative); they're returned too. Empty when
     * nothing was cut (yet).
     */
    public List<ItemStack> chop(ServerLevel level, ItemStack tool, LivingEntity user, EquipmentSlot slot) {
        Optional<RecipeHolder<ButcheringRecipe>> recipe = recipeFor(meat());
        int strength = chopsWith(tool);
        if (recipe.isEmpty() || strength == 0) {
            return List.of();
        }
        ItemStack piece = meat().copyWithCount(1);
        chops += strength;
        level.playSound(null, worldPosition, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.8F, 1.1F + level.random.nextFloat() * 0.3F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, piece), worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
                worldPosition.getZ() + 0.5, 6, 0.15, 0.05, 0.15, 0.08);
        if (chops < recipe.get().value().chops()) {
            setChanged();
            return List.of();
        }
        chops = 0;
        meat.extractItem(0, 1, false);
        List<ItemStack> cuts = withQualityOf(piece, recipe.get().value().roll(level.random));
        for (ItemStack cut : cuts) {
            ItemEntity item = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05, worldPosition.getZ() + 0.5, cut.copy());
            item.setDeltaMovement(level.random.triangle(0.0, 0.08), 0.2, level.random.triangle(0.0, 0.08));
            item.setPickUpDelay(10);
            level.addFreshEntity(item);
        }
        level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.6F, 0.8F);
        tool.hurtAndBreak(1, user, slot);
        return cuts;
    }

    /**
     * {@code cuts}, the food among them as good as {@code piece} was: silver prosciutto slices into silver slices, and Prime beef
     * cuts into Prime ribeye ({@link io.github.reiko45.reikosfarming.beef.BeefGrades}).
     */
    private static List<ItemStack> withQualityOf(ItemStack piece, List<ItemStack> cuts) {
        if (io.github.reiko45.reikosfarming.beef.BeefGrades.get(piece) != null) {
            return cuts.stream().map(cut -> io.github.reiko45.reikosfarming.beef.BeefGrades.carryGrade(piece, cut)).toList();
        }
        Quality quality = CropQuality.get(piece);
        if (quality == null) {
            return cuts;
        }
        List<ItemStack> better = new ArrayList<>(cuts.size());
        for (ItemStack cut : cuts) {
            better.add(cut.has(DataComponents.FOOD) && cut.isComponentsPatchEmpty() ? CropQuality.withQuality(cut, quality) : cut);
        }
        return better;
    }

    /** Saves, and tells players nearby so the block shows the meat on it. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Meat", meat.serializeNBT(registries));
        tag.putInt("Chops", chops);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Meat")) {
            meat.deserializeNBT(registries, tag.getCompound("Meat"));
        }
        chops = tag.getInt("Chops");
    }

    /** Players nearby only need to know what lies on the block, to draw it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Meat", meat.serializeNBT(registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The meat slot: hoppers and pipes can lay meat on the block, but not take it off. */
    private final class MeatItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return meat.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return meat.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return meat.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return meat.isItemValid(slot, stack);
        }
    }
}
