package io.github.reiko45.reikosfarming.teahouse;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's in a Teapot, and its tea steeping.
 *
 * <p>It takes one helping of loose tea (anything a {@link SteepingRecipe} steeps), then hot water from a Tea Kettle. The tea steeps
 * for the recipe's time, then the leaves are spent and the pot holds the tea: as many cups as the recipe makes. Tea whose recipe
 * has a stewed form, left sitting {@code teaStewTime} ticks more, stews. Each cup poured takes one. Whoever poured the water in
 * is the host the pot's guests thank ({@link TeaGuests}).
 */
public class TeapotBlockEntity extends BlockEntity {
    private ItemStack leaves = ItemStack.EMPTY;
    private boolean water;
    private int steeped;
    private ItemStack tea = ItemStack.EMPTY;
    private ItemStack stewed = ItemStack.EMPTY;
    private int sitting;
    @Nullable
    private UUID host;

    // Not saved: the villager called over for a cup, and when.
    @Nullable
    private UUID guest;
    private long guestCalledAt;
    private int clock;

    public TeapotBlockEntity(BlockPos pos, BlockState state) {
        super(TeaHouse.TEAPOT_BLOCK_ENTITY.get(), pos, state);
    }

    /** How the pot is doing. */
    public enum Status {
        /** Nothing in it. */
        EMPTY,
        /** Loose tea in it, waiting for hot water. */
        LEAVES,
        /** Steeping. */
        STEEPING,
        /** Tea ready to pour. */
        READY
    }

    public Status status() {
        if (!tea.isEmpty()) {
            return Status.READY;
        }
        if (leaves.isEmpty()) {
            return Status.EMPTY;
        }
        return water ? Status.STEEPING : Status.LEAVES;
    }

    public ItemStack getLeaves() {
        return leaves;
    }

    /** The tea in the pot, one for each cup left (empty while it steeps). */
    public ItemStack getTea() {
        return tea;
    }

    /** How many cups are left in the pot. */
    public int cups() {
        return tea.getCount();
    }

    @Nullable
    public UUID host() {
        return host;
    }

    public void setHost(@Nullable UUID host) {
        this.host = host;
        setChanged();
    }

    // --- Recipes

    /** The recipe that steeps {@code stack}, if there is one. */
    public static Optional<SteepingRecipe> recipeFor(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return level.getRecipeManager().getRecipeFor(TeaHouse.STEEPING_TYPE.get(), input, level).map(RecipeHolder::value);
    }

    /** Whether {@code stack} is loose tea a teapot steeps. */
    public boolean isLooseTea(ItemStack stack) {
        return level != null && recipeFor(level, stack).isPresent();
    }

    /** How far the tea has steeped, from 0 to 1 (1 once it's ready). */
    public float fraction() {
        if (status() == Status.READY) {
            return 1.0F;
        }
        if (level == null || status() != Status.STEEPING) {
            return 0.0F;
        }
        return recipeFor(level, leaves).map(recipe -> Math.min(1.0F, steeped / (float) recipe.steepTime())).orElse(0.0F);
    }

    // --- Filling and pouring

    /** Puts a helping of {@code stack} in as the loose tea, if the pot's empty and it steeps. Doesn't change {@code stack}. */
    public boolean addLeaves(ItemStack stack) {
        if (status() != Status.EMPTY || !isLooseTea(stack)) {
            return false;
        }
        leaves = stack.copyWithCount(1);
        water = false;
        steeped = 0;
        changed();
        return true;
    }

    /** Pours hot water on the loose tea, for {@code pouredBy} (the host). Returns false if there's no tea in it waiting. */
    public boolean addHotWater(@Nullable UUID pouredBy) {
        if (status() != Status.LEAVES) {
            return false;
        }
        water = true;
        steeped = 0;
        host = pouredBy;
        changed();
        return true;
    }

    /** Takes the loose tea back out, before the water's on it. */
    public ItemStack takeLeaves() {
        if (status() != Status.LEAVES) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = leaves;
        leaves = ItemStack.EMPTY;
        changed();
        return taken;
    }

    /** Pours a cup of the tea: the tea itself, as it is drunk straight from the pot. Empty if there's none. */
    public ItemStack pour() {
        if (tea.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack cup = tea.split(1);
        if (tea.isEmpty()) {
            tea = ItemStack.EMPTY;
            stewed = ItemStack.EMPTY;
            sitting = 0;
        }
        changed();
        return cup;
    }

    /** Pours a cup into a Teacup: the full teacup, or empty if there's no tea (or the teacup doesn't take it). */
    public ItemStack pourIntoTeacup() {
        if (tea.isEmpty() || !Drinkware.fits(DrinkwareKind.TEACUP, tea)) {
            return ItemStack.EMPTY;
        }
        return Drinkware.fill(DrinkwareKind.TEACUP, pour());
    }

    // --- Steeping

    public static void serverTick(Level level, BlockPos pos, BlockState state, TeapotBlockEntity pot) {
        pot.steep(1);
        if (++pot.clock >= TeaGuests.INTERVAL && level instanceof ServerLevel serverLevel) {
            pot.clock = 0;
            TeaGuests.tick(serverLevel, pot, false);
        }
    }

    /** Lets {@code ticks} pass: the tea steeps, and then (if it can) stews as it sits. */
    public void steep(int ticks) {
        if (level == null) {
            return;
        }
        Status status = status();
        if (status == Status.STEEPING) {
            Optional<SteepingRecipe> recipe = recipeFor(level, leaves);
            if (recipe.isEmpty()) {
                return;
            }
            steeped += ticks;
            if (steeped >= recipe.get().steepTime()) {
                brew(recipe.get());
            } else {
                setChanged();
            }
        } else if (status == Status.READY && !stewed.isEmpty()) {
            sitting += ticks;
            if (sitting >= Config.TEA_STEW_TIME.get()) {
                tea = stewed.copyWithCount(tea.getCount());
                stewed = ItemStack.EMPTY;
                changed();
            } else {
                setChanged();
            }
        }
    }

    private void brew(SteepingRecipe recipe) {
        tea = recipe.result().copy();
        stewed = recipe.stewed().map(ItemStack::copy).orElse(ItemStack.EMPTY);
        leaves = ItemStack.EMPTY;
        water = false;
        steeped = 0;
        sitting = 0;
        changed();
    }

    // --- Guests (see TeaGuests)

    @Nullable
    UUID guest() {
        return guest;
    }

    long guestCalledAt() {
        return guestCalledAt;
    }

    void setGuest(@Nullable UUID guest, long calledAt) {
        this.guest = guest;
        this.guestCalledAt = calledAt;
    }

    // --- Item form

    /** Everything in the pot, for its item. */
    public TeapotContents contents() {
        return new TeapotContents(leaves.copy(), water, steeped, tea.copy(), stewed.copy(), sitting);
    }

    private void load(TeapotContents contents) {
        leaves = contents.leaves().copy();
        water = contents.water() && !leaves.isEmpty();
        steeped = Math.max(0, contents.steeped());
        tea = contents.tea().copy();
        stewed = contents.stewed().copy();
        sitting = Math.max(0, contents.sitting());
    }

    /** Saves (which also updates comparators), keeps the block's look in step, and tells players nearby. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            boolean steaming = status() == Status.STEEPING || status() == Status.READY;
            if (state.hasProperty(TeapotBlock.STEAMING) && state.getValue(TeapotBlock.STEAMING) != steaming) {
                level.setBlock(worldPosition, state.setValue(TeapotBlock.STEAMING, steaming), Block.UPDATE_ALL);
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!leaves.isEmpty()) {
            tag.put("Leaves", leaves.save(registries));
        }
        tag.putBoolean("Water", water);
        tag.putInt("Steeped", steeped);
        if (!tea.isEmpty()) {
            tag.put("Tea", tea.save(registries));
        }
        if (!stewed.isEmpty()) {
            tag.put("Stewed", stewed.save(registries));
        }
        tag.putInt("Sitting", sitting);
        if (host != null) {
            tag.putUUID("Host", host);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        leaves = tag.contains("Leaves", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, tag.getCompound("Leaves")) : ItemStack.EMPTY;
        water = tag.getBoolean("Water");
        steeped = tag.getInt("Steeped");
        tea = tag.contains("Tea", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, tag.getCompound("Tea")) : ItemStack.EMPTY;
        stewed = tag.contains("Stewed", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, tag.getCompound("Stewed")) : ItemStack.EMPTY;
        sitting = tag.getInt("Sitting");
        host = tag.hasUUID("Host") ? tag.getUUID("Host") : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Keeping the tea in the teapot's item when it's picked up or broken

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        load(input.getOrDefault(TeaHouse.TEAPOT_CONTENTS.get(), TeapotContents.EMPTY));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        TeapotContents contents = contents();
        if (!contents.isEmpty()) {
            components.set(TeaHouse.TEAPOT_CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Leaves");
        tag.remove("Water");
        tag.remove("Steeped");
        tag.remove("Tea");
        tag.remove("Stewed");
        tag.remove("Sitting");
    }
}
