package io.github.reiko45.reikosfarming.woodlot;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Charcoal burns hotter and cleaner than wood. A lit Charcoal Brazier under a Smokehouse, Sap Boiler, Brew Kettle or Copper
 * Still makes it work {@code brazierHeatBonus} faster than a campfire would; charcoal in the firebox of a Canning Stove or
 * Bakery Oven ({@code #reikosfarming:hot_fuels}) makes it work {@code charcoalStoveBonus} faster than wood or coal would.
 */
public final class HotFires {
    private HotFires() {
    }

    public static double brazierBonus() {
        return Config.SPEC.isLoaded() ? Config.BRAZIER_HEAT_BONUS.get() : Config.BRAZIER_HEAT_BONUS.getDefault();
    }

    public static double stoveBonus() {
        return Config.SPEC.isLoaded() ? Config.CHARCOAL_STOVE_BONUS.get() : Config.CHARCOAL_STOVE_BONUS.getDefault();
    }

    /** Whether a lit Charcoal Brazier stands one to {@code reach} blocks below {@code pos}. */
    public static boolean brazierBelow(Level level, BlockPos pos, int reach) {
        for (int down = 1; down <= reach; down++) {
            BlockState state = level.getBlockState(pos.below(down));
            if (state.getBlock() instanceof BrazierBlock && state.getValue(BrazierBlock.LIT)) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@code ticks} of work done over a fire, plus the brazier's bonus if a lit brazier one to {@code reach} blocks below
     * {@code pos} is the fire.
     */
    public static int heat(Level level, BlockPos pos, int reach, int ticks) {
        return brazierBelow(level, pos, reach) ? ticks + extra(level.getGameTime(), ticks, brazierBonus()) : ticks;
    }

    /** Whether {@code fuel} burns hot in a stove's firebox: charcoal. */
    public static boolean isHotFuel(ItemStack fuel) {
        return fuel.is(Woodlot.HOT_FUELS);
    }

    /**
     * The extra ticks a {@code bonus} (0.25 for a quarter as fast again) adds to {@code ticks} of work done up to {@code time}, a
     * clock that counts up a tick at a time (the game time, or how long the fuel has burned). Whole ticks only, spread over time
     * so the fractions add up: a bonus of 0.25 adds one tick in every four.
     */
    public static int extra(long time, int ticks, double bonus) {
        if (bonus <= 0.0 || ticks <= 0) {
            return 0;
        }
        return (int) (Math.floor(time * bonus) - Math.floor((time - ticks) * bonus));
    }
}
