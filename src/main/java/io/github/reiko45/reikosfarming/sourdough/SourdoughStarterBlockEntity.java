package io.github.reiko45.reikosfarming.sourdough;

import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Sourdough Starter in its jar: how long since it was fed, how often it has been, and the name it was given in an anvil.
 *
 * <p>Fed flour, it rises; risen, it gives a scoop of levain (two once it's established). Left a day it turns hungry, and left
 * {@code sourdoughNeglectDays} it dies. Time runs at a quarter speed in a root cellar or a snowy biome, so a starter can be
 * kept there while the farm is left alone. Hoppers can tend it: flour goes in (only when it's ready for a feed and has no
 * levain waiting), and levain comes out.
 */
public class SourdoughStarterBlockEntity extends BlockEntity {
    /** How often it ages, in ticks. */
    static final int INTERVAL = 20;
    /** How much slower time runs for a starter somewhere cold. */
    static final int COLD_SLOWDOWN = 4;

    private StarterState state = StarterState.NEW;
    @Nullable
    private Component customName;
    private int clock;
    private final IItemHandler itemHandler = new StarterItemHandler();

    public SourdoughStarterBlockEntity(BlockPos pos, BlockState blockState) {
        super(Sourdough.STARTER_BLOCK_ENTITY.get(), pos, blockState);
    }

    public StarterState state() {
        return state;
    }

    /** Sets how it's doing, as a test or a command might. */
    public void setState(StarterState state) {
        this.state = state;
        changed();
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The name it was given in an anvil, or null. */
    @Nullable
    public Component customName() {
        return customName;
    }

    /** What to call it in a message: its own name, or "Your starter". */
    public Component displayName() {
        return customName != null ? customName : Component.translatable("block.reikosfarming.sourdough_starter.default_name");
    }

    // --- Tending it

    /** Feeds it, if it can be fed now. Doesn't take the flour: returns whether it ate. */
    public boolean feed() {
        if (!state.canFeed()) {
            return false;
        }
        state = state.fed();
        changed();
        return true;
    }

    /** Takes a scoop of levain, if it's risen and has one left: the levain, or empty. */
    public ItemStack scoop() {
        if (!state.canScoop()) {
            return ItemStack.EMPTY;
        }
        ItemStack levain = levain(1);
        state = state.scooped();
        changed();
        return levain;
    }

    /** {@code count} scoops of the levain it gives now: bronze, silver or gold from a strong starter (see {@link StarterState#vigor}). */
    public ItemStack levain(int count) {
        return DrinkQuality.withQuality(new ItemStack(Sourdough.LEVAIN.get(), count), state.levainQuality());
    }

    /** Lets {@code ticks} pass, at a quarter speed if it's {@code cold}. */
    public void age(int ticks, boolean cold) {
        StarterState older = state.aged(cold ? Math.max(1, ticks / COLD_SLOWDOWN) : ticks);
        if (!older.equals(state)) {
            state = older;
            changed();
        }
    }

    /** Whether it's somewhere cold, where time runs slower for it: a root cellar, or a biome where it snows. */
    public boolean isCold() {
        return level != null && (RootCellars.isInCellar(level, worldPosition) || level.getBiome(worldPosition).value().coldEnoughToSnow(worldPosition));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, SourdoughStarterBlockEntity starter) {
        if (++starter.clock >= INTERVAL) {
            starter.clock = 0;
            starter.age(INTERVAL, starter.isCold());
            starter.updateLook();
        }
    }

    private void changed() {
        setChanged();
        updateLook();
    }

    /** Shows how it's doing in its jar. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState blockState = getBlockState();
        if (blockState.hasProperty(SourdoughStarterBlock.LOOK) && blockState.getValue(SourdoughStarterBlock.LOOK) != state.look()) {
            level.setBlock(worldPosition, blockState.setValue(SourdoughStarterBlock.LOOK, state.look()), Block.UPDATE_ALL);
        }
    }

    // --- Saving, and keeping it on the item

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        StarterState.CODEC.encodeStart(NbtOps.INSTANCE, state).result().ifPresent(saved -> tag.put("Starter", saved));
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName, registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        state = tag.contains("Starter") ? StarterState.CODEC.parse(NbtOps.INSTANCE, tag.get("Starter")).result().orElse(StarterState.NEW)
                : StarterState.NEW;
        customName = tag.contains("CustomName") ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        state = input.getOrDefault(Sourdough.STARTER_STATE.get(), StarterState.NEW);
        customName = input.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Sourdough.STARTER_STATE.get(), state);
        components.set(DataComponents.CUSTOM_NAME, customName);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Starter");
        tag.remove("CustomName");
    }

    /** Slot 0 takes flour, which it eats at once (when it's ready for a feed with no levain waiting); slot 1 gives levain. */
    private final class StarterItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 1 && state.scoopsLeft() > 0 ? levain(state.scoopsLeft()) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || !isItemValid(0, stack) || !state.canFeed() || state.canScoop()) {
                return stack;
            }
            if (!simulate) {
                feed();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || amount <= 0 || !state.canScoop()) {
                return ItemStack.EMPTY;
            }
            return simulate ? levain(1) : scoop();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 1 : 2;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Sourdough.STARTER_FOOD);
        }
    }
}
