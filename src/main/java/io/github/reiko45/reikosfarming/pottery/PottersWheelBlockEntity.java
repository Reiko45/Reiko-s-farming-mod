package io.github.reiko45.reikosfarming.pottery;

import io.github.reiko45.reikosfarming.Config;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The clay on a Potter's Wheel, the shape it's to be thrown into, and how far along the throwing is.
 *
 * <p>Put on clay balls, up to {@link #MAX_CLAY}. Choose a shape (a {@link PotteryRecipe}): the wheel starts on the smallest. Each
 * right-click kicks the wheel round once; after {@code pottersWheelTurns} turns, with enough clay on the wheel, the pot is
 * thrown and handed to whoever kicked it, and its clay is used up.
 */
public class PottersWheelBlockEntity extends BlockEntity {
    /** The most clay balls the wheel holds. */
    public static final int MAX_CLAY = 8;
    /** A block of clay is four balls. */
    public static final int CLAY_PER_BLOCK = 4;
    /** Block event that spins the wheel on the client. */
    public static final int SPIN_EVENT = 1;
    /** How far the wheel head turns each tick while it spins, and how far one kick spins it. */
    private static final float SPIN_DEGREES = 24.0F;
    private static final float KICK_DEGREES = 720.0F;

    private int clay;
    @Nullable
    private ResourceLocation shape;
    private int turns;

    // Client only: the wheel head's angle, and how far it has still to spin.
    private float angle;
    private float lastAngle;
    private float spinLeft;

    public PottersWheelBlockEntity(BlockPos pos, BlockState state) {
        super(Pottery.POTTERS_WHEEL_BLOCK_ENTITY.get(), pos, state);
    }

    public static int turnsNeeded() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.POTTERS_WHEEL_TURNS.get() : Config.POTTERS_WHEEL_TURNS.getDefault());
    }

    public int getClay() {
        return clay;
    }

    public int getTurns() {
        return turns;
    }

    /** How much clay {@code stack} is worth, a ball at a time: 1 for a ball, 4 for a block, 0 for anything else. */
    public static int clayValue(ItemStack stack) {
        if (stack.is(Items.CLAY_BALL)) {
            return 1;
        }
        return stack.is(Items.CLAY) ? CLAY_PER_BLOCK : 0;
    }

    /**
     * Puts clay from {@code stack} on the wheel: one ball or block, or as many as fit if {@code all}. Doesn't change
     * {@code stack}: returns how many of it were taken.
     */
    public int addClay(ItemStack stack, boolean all) {
        int value = clayValue(stack);
        if (value == 0) {
            return 0;
        }
        int fits = (MAX_CLAY - clay) / value;
        int taken = Math.min(all ? stack.getCount() : 1, Math.min(fits, stack.getCount()));
        if (taken > 0) {
            clay += taken * value;
            changed();
        }
        return taken;
    }

    /** Every shape the wheel can throw, smallest first. */
    public static List<RecipeHolder<PotteryRecipe>> shapes(Level level) {
        return level.getRecipeManager().getAllRecipesFor(Pottery.POTTERY_TYPE.get()).stream()
                .sorted(Comparator.<RecipeHolder<PotteryRecipe>>comparingInt(holder -> holder.value().clay())
                        .thenComparing(holder -> holder.id().toString()))
                .toList();
    }

    /** The shape the wheel is set to throw: the one chosen, or the smallest if none is (or it's gone). Empty if there are none. */
    public Optional<RecipeHolder<PotteryRecipe>> currentShape() {
        if (level == null) {
            return Optional.empty();
        }
        List<RecipeHolder<PotteryRecipe>> shapes = shapes(level);
        if (shape != null) {
            for (RecipeHolder<PotteryRecipe> holder : shapes) {
                if (holder.id().equals(shape)) {
                    return Optional.of(holder);
                }
            }
        }
        return shapes.isEmpty() ? Optional.empty() : Optional.of(shapes.getFirst());
    }

    /** Sets the wheel to throw the next shape, starting over if it was half thrown. Returns the shape it's set to now. */
    public Optional<RecipeHolder<PotteryRecipe>> nextShape() {
        if (level == null) {
            return Optional.empty();
        }
        List<RecipeHolder<PotteryRecipe>> shapes = shapes(level);
        if (shapes.isEmpty()) {
            return Optional.empty();
        }
        int index = currentShape().map(shapes::indexOf).orElse(-1);
        RecipeHolder<PotteryRecipe> next = shapes.get((index + 1) % shapes.size());
        shape = next.id();
        turns = 0;
        changed();
        return Optional.of(next);
    }

    /** Sets the wheel to throw {@code shape}, if the wheel can. */
    public boolean setShape(ResourceLocation shape) {
        if (level == null || shapes(level).stream().noneMatch(holder -> holder.id().equals(shape))) {
            return false;
        }
        this.shape = shape;
        turns = 0;
        changed();
        return true;
    }

    /**
     * Kicks the wheel round once. If there's enough clay for the shape it's set to, the throwing goes on, and once it has had its
     * turns the pot is thrown: returns it, with its clay used up. Otherwise (or until then) returns an empty stack.
     */
    public ItemStack turn() {
        Optional<RecipeHolder<PotteryRecipe>> current = currentShape();
        if (level == null || current.isEmpty() || clay < current.get().value().clay()) {
            return ItemStack.EMPTY;
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), SPIN_EVENT, 0);
        turns++;
        if (turns < turnsNeeded()) {
            changed();
            return ItemStack.EMPTY;
        }
        turns = 0;
        clay -= current.get().value().clay();
        changed();
        return current.get().value().result().copy();
    }

    /** What drops when the wheel is broken: the clay on it. */
    public ItemStack clayDrop() {
        return clay > 0 ? new ItemStack(Items.CLAY_BALL, clay) : ItemStack.EMPTY;
    }

    /** How far the pot being thrown has come, from 0 (not started) to 1. */
    public float progress() {
        return Math.min(1.0F, (float) turns / turnsNeeded());
    }

    // --- The wheel head spinning, on the client

    public static void clientTick(Level level, BlockPos pos, BlockState state, PottersWheelBlockEntity wheel) {
        wheel.lastAngle = wheel.angle;
        if (wheel.spinLeft > 0.0F) {
            // It slows as it runs down.
            float step = Math.max(4.0F, Math.min(SPIN_DEGREES, wheel.spinLeft / 8.0F));
            step = Math.min(step, wheel.spinLeft);
            wheel.angle += step;
            wheel.spinLeft -= step;
        }
        if (wheel.angle >= 360.0F) {
            wheel.angle -= 360.0F;
            wheel.lastAngle -= 360.0F;
        }
    }

    /** The wheel head's angle, in degrees. */
    public float getAngle(float partialTick) {
        return lastAngle + (angle - lastAngle) * partialTick;
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == SPIN_EVENT) {
            spinLeft = Math.min(spinLeft + KICK_DEGREES, KICK_DEGREES * 2);
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // --- Saving and syncing

    /** Saves, and sends the clay and shape to the client for the wheel to draw. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Clay", clay);
        tag.putInt("Turns", turns);
        if (shape != null) {
            tag.putString("Shape", shape.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        clay = tag.getInt("Clay");
        turns = tag.getInt("Turns");
        shape = tag.contains("Shape") ? ResourceLocation.tryParse(tag.getString("Shape")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
