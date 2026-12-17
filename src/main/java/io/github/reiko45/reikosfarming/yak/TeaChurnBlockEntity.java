package io.github.reiko45.reikosfarming.yak;

import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's in a Tea Churn: cups of tea poured in, the Yak Butter and salt added to them, how far they've been churned, and the
 * bowls of Butter Tea churned and waiting to be poured out.
 *
 * <p>Up to {@value #CAPACITY} cups of tea go in at a time, with one Yak Butter and one salt for the lot. Each plunge of the
 * dasher (a click, or a redstone pulse) churns them; after {@code teaChurnPlunges} the tea has turned into as many bowls of
 * Butter Tea as there were cups. Nothing more goes in until they've all been poured out.
 */
public class TeaChurnBlockEntity extends BlockEntity {
    /** Cups of tea a churn holds, and so bowls of Butter Tea it churns at once. */
    public static final int CAPACITY = 4;

    /** What a plunge did. */
    public enum Result {
        /** No tea to churn (or Butter Tea waiting to be poured out first). */
        NO_TEA,
        /** Tea, but no butter in it yet. */
        NO_BUTTER,
        /** Tea and butter, but no salt yet. */
        NO_SALT,
        /** A plunge, with more to go. */
        CHURNING,
        /** The last plunge: it's Butter Tea now. */
        CHURNED
    }

    /** Cups of tea poured in, waiting to be churned. */
    private int tea;
    private boolean butter;
    private boolean salt;
    /** Plunges so far on the tea in the churn. */
    private int plunges;
    /** Bowls of Butter Tea churned and waiting to be poured out. */
    private int butterTea;

    public TeaChurnBlockEntity(BlockPos pos, BlockState state) {
        super(Yaks.TEA_CHURN_BLOCK_ENTITY.get(), pos, state);
    }

    public int tea() {
        return tea;
    }

    public boolean hasButter() {
        return butter;
    }

    public boolean hasSalt() {
        return salt;
    }

    public int plunges() {
        return plunges;
    }

    /** Plunges a batch takes. */
    public int plungesNeeded() {
        return Math.max(1, Yaks.churnPlunges());
    }

    public int butterTea() {
        return butterTea;
    }

    // --- Filling it

    /** Pours in a cup of tea, if there's room and no Butter Tea waiting. Returns whether it went in. */
    public boolean pourTea() {
        if (butterTea > 0 || tea >= CAPACITY) {
            return false;
        }
        tea++;
        changed();
        return true;
    }

    /** Adds the Yak Butter, if it hasn't any yet and no Butter Tea is waiting. Returns whether it went in. */
    public boolean addButter() {
        if (butterTea > 0 || butter) {
            return false;
        }
        butter = true;
        changed();
        return true;
    }

    /** Adds the salt, if it hasn't any yet and no Butter Tea is waiting. Returns whether it went in. */
    public boolean addSalt() {
        if (butterTea > 0 || salt) {
            return false;
        }
        salt = true;
        changed();
        return true;
    }

    // --- Churning

    /**
     * One plunge of the dasher. With tea, butter and salt in, it churns; on the last plunge the tea turns into as many bowls of
     * Butter Tea, and the butter and salt are used up. Otherwise nothing happens. Returns which it was.
     */
    public Result plunge() {
        if (tea == 0 || butterTea > 0) {
            return Result.NO_TEA;
        }
        if (!butter) {
            return Result.NO_BUTTER;
        }
        if (!salt) {
            return Result.NO_SALT;
        }
        toggleDasher();
        if (++plunges < plungesNeeded()) {
            setChanged();
            return Result.CHURNING;
        }
        butterTea = tea;
        tea = 0;
        butter = false;
        salt = false;
        plunges = 0;
        changed();
        return Result.CHURNED;
    }

    // --- Pouring it out

    /**
     * A bowl of Butter Tea poured into {@code container}: a bowl ({@code reikosfarming:tea_churn_bowls}) gets the bowl of tea,
     * a Teacup a Cup of Butter Tea. Empty if there's none waiting, or it isn't something to pour it into.
     */
    public ItemStack pourOut(ItemStack container) {
        if (butterTea <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack poured;
        if (container.is(Yaks.CHURN_BOWLS)) {
            poured = new ItemStack(Yaks.BUTTER_TEA.get());
        } else if (container.is(TeaHouse.TEACUP.get())) {
            poured = Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(Yaks.BUTTER_TEA.get()));
        } else {
            return ItemStack.EMPTY;
        }
        if (!poured.isEmpty()) {
            butterTea--;
            changed();
        }
        return poured;
    }

    /** Whether {@code container} is something Butter Tea can be poured into. */
    public static boolean isContainer(ItemStack container) {
        return container.is(Yaks.CHURN_BOWLS) || container.is(TeaHouse.TEACUP.get());
    }

    /** What's left in the churn that can be picked back up when it's broken: its butter and salt, not yet churned. */
    public List<ItemStack> leftovers() {
        List<ItemStack> left = new ArrayList<>();
        if (butter) {
            left.add(new ItemStack(Yaks.YAK_BUTTER.get()));
        }
        if (salt) {
            left.add(new ItemStack(io.github.reiko45.reikosfarming.preserve.HerbPreserves.SALT.get()));
        }
        return left;
    }

    // --- The block's look

    private void toggleDasher() {
        if (level != null) {
            BlockState state = getBlockState();
            level.setBlock(worldPosition, state.setValue(TeaChurnBlock.PLUNGED, !state.getValue(TeaChurnBlock.PLUNGED)), Block.UPDATE_CLIENTS);
        }
    }

    /** Saves, and shows what's in it at the top of the churn. */
    private void changed() {
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            TeaChurnBlock.Liquid liquid = butterTea > 0 ? TeaChurnBlock.Liquid.BUTTER_TEA : tea > 0 ? TeaChurnBlock.Liquid.TEA : TeaChurnBlock.Liquid.NONE;
            if (state.getValue(TeaChurnBlock.LIQUID) != liquid) {
                level.setBlock(worldPosition, state.setValue(TeaChurnBlock.LIQUID, liquid), Block.UPDATE_CLIENTS);
            }
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Tea", tea);
        tag.putBoolean("Butter", butter);
        tag.putBoolean("Salt", salt);
        tag.putInt("Plunges", plunges);
        tag.putInt("ButterTea", butterTea);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tea = Math.clamp(tag.getInt("Tea"), 0, CAPACITY);
        butter = tag.getBoolean("Butter");
        salt = tag.getBoolean("Salt");
        plunges = Math.max(0, tag.getInt("Plunges"));
        butterTea = Math.clamp(tag.getInt("ButterTea"), 0, CAPACITY);
    }
}
