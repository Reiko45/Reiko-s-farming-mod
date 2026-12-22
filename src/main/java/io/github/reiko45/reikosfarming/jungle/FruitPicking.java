package io.github.reiko45.reikosfarming.jungle;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;

/** The ripe fruit a monkey can have off a plant ({@link Jungles#FRUIT_PLANTS}), and picking it so that the plant grows more. */
public final class FruitPicking {
    private FruitPicking() {
    }

    /** Whether there's ripe fruit on {@code state}: a crop you could harvest, or a bush, pod or fruit tree's fruit fully grown. */
    public static boolean isRipe(BlockState state) {
        if (!state.is(Jungles.FRUIT_PLANTS)) {
            return false;
        }
        if (RightClickHarvest.isRipeHarvestableCrop(state)) {
            return true;
        }
        IntegerProperty age = age(state);
        return age != null && state.getValue(age) == oldest(age);
    }

    @Nullable
    private static IntegerProperty age(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && age.getName().equals("age")) {
                return age;
            }
        }
        return null;
    }

    private static int oldest(IntegerProperty age) {
        return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    /**
     * Picks what's ripe at {@code pos}, handing each stack to {@code sink}, and leaves the plant to grow more. With an
     * {@code owner} it goes in their Farm Ledger as their harvest; without one it's theft, and doesn't. Returns whether anything was
     * ripe.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, @Nullable Player owner, Consumer<ItemStack> sink) {
        BlockState state = level.getBlockState(pos);
        if (!isRipe(state)) {
            return false;
        }
        if (RightClickHarvest.isRipeHarvestableCrop(state)) {
            return owner != null ? RightClickHarvest.harvest(level, pos, state, owner, ItemStack.EMPTY, sink)
                    : RightClickHarvest.pick(level, pos, state, null, ItemStack.EMPTY, sink);
        }
        IntegerProperty age = age(state);
        if (age == null) {
            return false;
        }
        // A berry bush goes back to a bush, not to a sapling.
        BlockState picked = state.setValue(age, state.getBlock() instanceof SweetBerryBushBlock ? 1 : 0);
        for (ItemStack drop : Block.getDrops(state, level, pos, null)) {
            if (!drop.isEmpty()) {
                sink.accept(drop);
            }
        }
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(picked));
        return true;
    }

    /** Whether {@code stack} is fruit the jungle's animals eat. */
    public static boolean isFruit(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Jungles.FRUIT);
    }

    /** How much good it does an animal to eat {@code stack}: half its nutrition, one heart at the least. */
    public static float heals(ItemStack stack) {
        var food = stack.get(DataComponents.FOOD);
        return food == null ? 2.0F : Math.max(2.0F, food.nutrition() * 0.5F);
    }
}
