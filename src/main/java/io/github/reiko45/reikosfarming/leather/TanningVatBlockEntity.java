package io.github.reiko45.reikosfarming.leather;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What's in a Tanning Vat: its liquor and how strong it still is (both also in the block state), and the hides soaking in it,
 * each with how long it's soaked.
 */
public class TanningVatBlockEntity extends BlockEntity {
    /** How many hides soak at once. */
    public static final int HIDES = 4;
    private static final int INTERVAL = 20;

    private VatLiquor liquor = VatLiquor.EMPTY;
    /** How many more hides the liquor can do. */
    private int strength;
    private final List<Soak> soaking = new ArrayList<>();
    private int clock;

    /** A hide in the vat and how long it's soaked, in ticks. */
    private static final class Soak {
        ItemStack hide;
        int time;

        Soak(ItemStack hide, int time) {
            this.hide = hide;
            this.time = time;
        }
    }

    public TanningVatBlockEntity(BlockPos pos, BlockState state) {
        super(Tanning.TANNING_VAT_BLOCK_ENTITY.get(), pos, state);
    }

    /** Ticks a hide soaks to be done. */
    public static int soakTime() {
        return Math.max(1, Config.VAT_SOAK_MINUTES.get()) * 1200;
    }

    /** Whether {@code stack} is a hide that goes in a vat at all: a scraped or dehaired one, or an alligator's. */
    public static boolean isHide(ItemStack stack) {
        return stack.is(Tanning.SCRAPED_HIDE.get()) || stack.is(Tanning.DEHAIRED_HIDE.get()) || stack.is(Tanning.RAW_HIDE.get())
                || stack.is(io.github.reiko45.reikosfarming.alligator.Alligators.RAW_ALLIGATOR_HIDE.get());
    }

    public VatLiquor liquor() {
        return liquor;
    }

    public int strength() {
        return strength;
    }

    /** The hides in it, as they are now. */
    public List<ItemStack> soaking() {
        return soaking.stream().map(soak -> soak.hide).toList();
    }

    /** How many of the hides in it are done: nothing more will happen to them in this liquor. */
    public int finishedCount() {
        return (int) soaking.stream().filter(soak -> isDone(soak.hide)).count();
    }

    private boolean isDone(ItemStack hide) {
        return liquor.result(hide) == null;
    }

    /** Fills it with {@code liquor} of {@code strength}: {@link VatLiquor#EMPTY} empties it. */
    public void fill(VatLiquor liquor, int strength) {
        this.liquor = liquor;
        this.strength = liquor.works() ? strength : 0;
        changed();
    }

    /**
     * Why {@code stack} (an agent or a hide) can't go in right now, or null if it can: a vat needs water first, lime and bark
     * don't mix, a liquor only gets so strong, a hide has to belong in it, and only {@value #HIDES} fit.
     */
    @Nullable
    public Component whyNot(ItemStack stack) {
        VatLiquor makes = VatLiquor.madeBy(stack);
        if (makes != null) {
            if (liquor == VatLiquor.EMPTY) {
                return Component.translatable("block.reikosfarming.tanning_vat.needs_water");
            } else if (liquor != VatLiquor.WATER && liquor != makes) {
                return Component.translatable("block.reikosfarming.tanning_vat.mixed", liquor.displayName());
            } else if (strength >= VatLiquor.MAX_STRENGTH) {
                return Component.translatable("block.reikosfarming.tanning_vat.strong", liquor.displayName());
            }
            return null;
        }
        if (stack.is(Tanning.RAW_HIDE.get())) {
            return Component.translatable("block.reikosfarming.tanning_vat.scrape_first");
        } else if (!liquor.works()) {
            return Component.translatable("block.reikosfarming.tanning_vat.needs_liquor");
        } else if (liquor.result(stack) == null) {
            return Component.translatable("block.reikosfarming.tanning_vat.wrong_liquor", stack.getHoverName(), liquor.displayName());
        } else if (soaking.size() >= HIDES) {
            return Component.translatable("block.reikosfarming.tanning_vat.full", HIDES);
        }
        return null;
    }

    /** Stirs one of the agent {@code stack} into the water: the liquor it makes gets stronger. */
    public void addAgent(ItemStack stack) {
        VatLiquor makes = VatLiquor.madeBy(stack);
        if (makes == null) {
            return;
        }
        liquor = makes;
        strength = Math.min(VatLiquor.MAX_STRENGTH, strength + VatLiquor.strengthOf(stack));
        changed();
    }

    /** Puts {@code hide} (one) in to soak. */
    public void soak(ItemStack hide) {
        soaking.add(new Soak(hide.copyWithCount(1), 0));
        changed();
    }

    /** Takes out the hides that are done, or all of them if {@code all}, and returns them. */
    public List<ItemStack> takeOut(boolean all) {
        List<ItemStack> taken = new ArrayList<>();
        for (Iterator<Soak> it = soaking.iterator(); it.hasNext(); ) {
            Soak soak = it.next();
            if (all || isDone(soak.hide)) {
                taken.add(soak.hide);
                it.remove();
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** How the vat is getting on: its liquor and strength, and how far along the hides are. */
    public Component describe() {
        if (liquor == VatLiquor.EMPTY) {
            return Component.translatable("block.reikosfarming.tanning_vat.empty");
        }
        if (!liquor.works()) {
            return Component.translatable("block.reikosfarming.tanning_vat.just_water");
        }
        if (soaking.isEmpty()) {
            return Component.translatable("block.reikosfarming.tanning_vat.ready", liquor.displayName(), strength);
        }
        int soakTime = soakTime();
        int percent = 0;
        for (Soak soak : soaking) {
            percent += isDone(soak.hide) ? 100 : Math.min(99, soak.time * 100 / soakTime);
        }
        percent /= soaking.size();
        String key = strength <= 0 && finishedCount() < soaking.size() ? "block.reikosfarming.tanning_vat.spent"
                : "block.reikosfarming.tanning_vat.soaking";
        return Component.translatable(key, liquor.displayName(), soaking.size(), percent, strength);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TanningVatBlockEntity vat) {
        if (++vat.clock % INTERVAL == 0) {
            vat.work(INTERVAL);
        }
    }

    /**
     * Soaks the hides for {@code ticks} more. One that's soaked long enough turns into what the liquor makes of it, if the
     * liquor still has the strength for it, and uses a hide's worth of it. Returns how many hides turned.
     */
    public int work(int ticks) {
        if (soaking.isEmpty() || !liquor.works()) {
            return 0;
        }
        int soakTime = soakTime();
        int turned = 0;
        boolean dirty = false;
        for (Soak soak : soaking) {
            Item result = liquor.result(soak.hide);
            if (result == null) {
                continue;
            }
            if (soak.time < soakTime) {
                soak.time = Math.min(soakTime, soak.time + ticks);
                dirty = true;
            }
            if (soak.time >= soakTime && strength > 0) {
                soak.hide = new ItemStack(result);
                soak.time = 0;
                strength--;
                turned++;
            }
        }
        if (turned > 0) {
            changed();
        } else if (dirty) {
            setChanged();
        }
        return turned;
    }

    /** Saves, and shows the liquor and whether there are hides in it in the block state. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(TanningVatBlock.LIQUOR)) {
            return;
        }
        BlockState shown = state.setValue(TanningVatBlock.LIQUOR, liquor).setValue(TanningVatBlock.SOAKING, !soaking.isEmpty());
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Liquor", liquor.getSerializedName());
        tag.putInt("Strength", strength);
        ListTag hides = new ListTag();
        for (Soak soak : soaking) {
            CompoundTag entry = new CompoundTag();
            entry.put("Hide", soak.hide.save(registries));
            entry.putInt("Time", soak.time);
            hides.add(entry);
        }
        tag.put("Hides", hides);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        liquor = VatLiquor.EMPTY;
        for (VatLiquor kind : VatLiquor.values()) {
            if (kind.getSerializedName().equals(tag.getString("Liquor"))) {
                liquor = kind;
            }
        }
        strength = tag.getInt("Strength");
        soaking.clear();
        ListTag hides = tag.getList("Hides", Tag.TAG_COMPOUND);
        for (int i = 0; i < hides.size() && soaking.size() < HIDES; i++) {
            CompoundTag entry = hides.getCompound(i);
            ItemStack hide = ItemStack.parseOptional(registries, entry.getCompound("Hide"));
            if (!hide.isEmpty()) {
                soaking.add(new Soak(hide, entry.getInt("Time")));
            }
        }
    }

    // --- Hoppers

    /**
     * Hoppers and pipes put hides and lime or bark in from the top and sides, and take the finished hides out from below (or
     * from any side, if no side is given).
     */
    @Nullable
    public static IItemHandler itemHandler(TanningVatBlockEntity vat, @Nullable Direction side) {
        return vat.new VatItemHandler(side != Direction.DOWN, side == null || side == Direction.DOWN);
    }

    private final class VatItemHandler implements IItemHandler {
        private final boolean insert;
        private final boolean extract;

        VatItemHandler(boolean insert, boolean extract) {
            this.insert = insert;
            this.extract = extract;
        }

        @Override
        public int getSlots() {
            return HIDES;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < soaking.size() ? soaking.get(slot).hide : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!insert || stack.isEmpty() || whyNot(stack) != null) {
                return stack;
            }
            if (!simulate) {
                if (VatLiquor.madeBy(stack) != null) {
                    addAgent(stack);
                } else {
                    soak(stack);
                }
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!extract || amount <= 0 || slot >= soaking.size() || !isDone(soaking.get(slot).hide)) {
                return ItemStack.EMPTY;
            }
            ItemStack hide = soaking.get(slot).hide;
            if (!simulate) {
                soaking.remove(slot);
                changed();
            }
            return hide.copy();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return insert && whyNot(stack) == null;
        }
    }
}
