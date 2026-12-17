package io.github.reiko45.reikosfarming.curing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The four hooks of a Curing Rack, what hangs on each and how far along it is. Meat cures like herbs dry on a Drying Hook, by
 * {@link CuringRecipe}s, but only where it's cool and dark (see {@link Curing#spot}). In a root cellar it cures faster and comes
 * out silver, and once cured it goes on ageing there, a quality every {@code curedMeatAgingTime}, until it's gold. Until then
 * the rack keeps it: a plain right-click and hoppers only take down what's finished.
 */
public class CuringRackBlockEntity extends DryingRackBlockEntity {
    /** Ticks each cured piece has aged in a root cellar since it last went up a quality. */
    private final int[] aging = new int[SLOTS];
    /** What the spot was like when last looked at, and the game time then: hoppers ask often, and it only changes slowly. */
    private Curing.Spot spot = Curing.Spot.TOO_BRIGHT;
    private long spotTime = Long.MIN_VALUE;

    public CuringRackBlockEntity(BlockPos pos, BlockState state) {
        super(Curing.CURING_RACK_BLOCK_ENTITY.get(), Curing.CURING_TYPE.get(), pos, state);
    }

    @Override
    public int currentSpeed() {
        return level == null ? 0 : Curing.speed(spot());
    }

    /** What this rack's spot is like for curing meat, looked at once a tick at most. */
    public Curing.Spot spot() {
        if (level == null) {
            return Curing.Spot.TOO_BRIGHT;
        }
        if (spotTime != level.getGameTime()) {
            spot = Curing.spot(level, worldPosition);
            spotTime = level.getGameTime();
        }
        return spot;
    }

    /** Looks at the spot afresh next time, even within the same tick (after the room around the rack has changed, say). */
    public void lookAgain() {
        spotTime = Long.MIN_VALUE;
    }

    /** Whether the piece on {@code slot} is cured but still ageing, because it hangs in a root cellar and isn't gold yet. */
    public boolean isAging(int slot) {
        return isDried(slot) && Curing.canAge(items().get(slot)) && spot() == Curing.Spot.ROOT_CELLAR;
    }

    /** Whether the piece on {@code slot} is finished: cured, and not ageing any more. */
    public boolean isReady(int slot) {
        return isDried(slot) && !isAging(slot);
    }

    /** How many pieces are finished and waiting to be taken down. */
    public int readyCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isReady(slot)) {
                count++;
            }
        }
        return count;
    }

    /** How many cured pieces are still ageing. */
    public int agingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isAging(slot)) {
                count++;
            }
        }
        return count;
    }

    /** Ticks until the ageing piece closest to it goes up a quality, or 0 if none is ageing. */
    public int shortestAgingLeft() {
        int shortest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isAging(slot)) {
                int left = Math.max(1, Config.CURED_MEAT_AGING_TIME.get() - aging[slot]);
                shortest = shortest == 0 ? left : Math.min(shortest, left);
            }
        }
        return shortest;
    }

    /** Hoppers and pipes only take down finished pieces, so meat ageing in a root cellar hangs on until it's gold. */
    @Override
    protected boolean canTakeOut(int slot) {
        return isReady(slot);
    }

    /** Takes every finished piece down and returns them. Pieces still ageing in a root cellar stay. */
    public List<ItemStack> takeReady() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isReady(slot)) {
                // A cured piece has no curing time or progress left to clear.
                taken.add(items().get(slot));
                items().set(slot, ItemStack.EMPTY);
                aging[slot] = 0;
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /**
     * Cures what's hanging, then ages what's cured: in a root cellar, a piece that has just cured comes out a quality better (silver),
     * and cured meat goes up a quality every {@code curedMeatAgingTime} ticks it hangs there, until it's gold.
     */
    @Override
    public void dry(int ticks) {
        if (level == null) {
            return;
        }
        boolean[] wasCuring = new boolean[SLOTS];
        boolean any = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            wasCuring[slot] = isDrying(slot);
            any |= !items().get(slot).isEmpty();
        }
        if (!any) {
            return;
        }
        super.dry(ticks);
        boolean rootCellar = spot() == Curing.Spot.ROOT_CELLAR;
        boolean better = false;
        boolean aged = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items().get(slot);
            if (stack.isEmpty() || isDrying(slot)) {
                aging[slot] = 0;
            } else if (wasCuring[slot]) {
                aging[slot] = 0;
                if (rootCellar && stack.is(Curing.CURED_MEATS)) {
                    items().set(slot, Curing.betterQuality(stack));
                    better = true;
                }
            } else if (rootCellar && Curing.canAge(stack)) {
                aging[slot] += ticks;
                aged = true;
                if (aging[slot] >= Config.CURED_MEAT_AGING_TIME.get()) {
                    items().set(slot, Curing.betterQuality(stack));
                    aging[slot] = 0;
                    better = true;
                }
            }
        }
        if (better) {
            changed();
        } else if (aged) {
            setChanged();
        }
    }

    /** Saves (which also updates comparators), and tells players nearby so the rack shows what hangs on it. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("Aging", aging);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] saved = tag.getIntArray("Aging");
        for (int slot = 0; slot < SLOTS; slot++) {
            aging[slot] = slot < saved.length ? Math.max(0, saved[slot]) : 0;
        }
    }
}
