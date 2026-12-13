package io.github.reiko45.reikosfarming.keg;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.quality.Quality;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The drink in a Keg: one kind at a time (an Ale, a Cider, a Red Wine...), up to {@code kegCapacity} servings of it, all at the
 * same quality. It keeps; it doesn't age.
 *
 * <p>Bottles are poured in by hand (a whole stack at once), by a hopper or pipe (their empty bottles wait inside for a hopper
 * underneath to take), or racked straight from an Ale Cask ({@link KegItem}). It's poured out by hand or from a Keg Tap above
 * it, into a glass bottle or into the glass that drink is served in. A keg that's kept cold ({@link #isCold}) pours its drinks
 * chilled, as an Ice Box would.
 */
public class KegBlockEntity extends BlockEntity {
    /** Most empty bottles that wait in the keg for a hopper to take before it stops taking more from one. */
    public static final int MAX_EMPTIES = 64;

    private Item drink = Items.AIR;
    private int servings;
    private float qualityPoints;
    private int empties;
    private final IItemHandler itemHandler = new KegItemHandler();

    public KegBlockEntity(BlockPos pos, BlockState state) {
        super(Kegs.KEG_BLOCK_ENTITY.get(), pos, state);
    }

    /** Most servings a keg holds. */
    public static int capacity() {
        return Math.max(1, Config.KEG_CAPACITY.get());
    }

    /** Whether {@code stack} is a drink that goes in a keg: beer, cider, mead, wine or sake ({@code reikosfarming:keg_drinks}). */
    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Kegs.KEG_DRINKS) && stack.has(DataComponents.FOOD) && Drinkware.kindOf(stack) == null;
    }

    /** The drink in the keg, or air. */
    public Item getDrink() {
        return drink;
    }

    public int getServings() {
        return servings;
    }

    public int getEmpties() {
        return empties;
    }

    public boolean isEmpty() {
        return servings <= 0;
    }

    /** The quality it pours at, or null for plain. */
    @Nullable
    public Quality quality() {
        return KegContents.quality(servings, qualityPoints);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Filling

    /** How many of {@code stack} would go in: none if it's the wrong drink, else as many as there's room for. */
    public int room(ItemStack stack) {
        if (!accepts(stack) || (servings > 0 && !stack.is(drink))) {
            return 0;
        }
        return Math.max(0, Math.min(stack.getCount(), capacity() - servings));
    }

    /**
     * Pours in as many of {@code stack} as fit (their bottles aren't taken care of: the caller hands them back). Returns how
     * many went in.
     */
    public int pourIn(ItemStack stack, boolean simulate) {
        int count = room(stack);
        if (count > 0 && !simulate) {
            add(stack.getItem(), count, DrinkQuality.level(stack) * count);
        }
        return count;
    }

    /** Adds {@code count} servings of {@code item} sharing {@code points} of quality. The caller checks they fit. */
    void add(Item item, int count, float points) {
        if (servings <= 0) {
            drink = item;
            qualityPoints = 0;
            servings = 0;
        }
        servings += count;
        qualityPoints += points;
        changed();
    }

    // --- Pouring

    /** What pouring into a glass came to. */
    public enum Pour {
        /** It was poured. */
        POURED,
        /** There's nothing in the keg. */
        EMPTY,
        /** That glass isn't for this drink (ale into a Wine Glass). */
        WRONG_GLASS,
        /** That isn't something to pour into. */
        NOT_A_GLASS
    }

    /** What was poured, and how it went. */
    public record Poured(Pour pour, ItemStack drink) {
        static final Poured EMPTY = new Poured(Pour.EMPTY, ItemStack.EMPTY);
        static final Poured WRONG_GLASS = new Poured(Pour.WRONG_GLASS, ItemStack.EMPTY);
        static final Poured NOT_A_GLASS = new Poured(Pour.NOT_A_GLASS, ItemStack.EMPTY);
    }

    /** Whether {@code stack} is something a keg pours into: a glass bottle, or a Mug, Wine Glass or Shot Glass. */
    public static boolean isVessel(ItemStack stack) {
        if (stack.is(Items.GLASS_BOTTLE)) {
            return true;
        }
        DrinkwareKind kind = Drinkware.kindOf(stack);
        return kind != null && kind.isPouredInto() && Drinkware.isEmptyGlass(stack);
    }

    /**
     * Pours a serving into {@code vessel} (one of the stack): a glass bottle gets a bottle of the drink, a glass the drink served
     * in it. Unless {@code simulate}, the serving is taken from the keg; the caller takes the empty vessel from the player.
     */
    public Poured pour(ItemStack vessel, boolean simulate) {
        if (!isVessel(vessel)) {
            return Poured.NOT_A_GLASS;
        }
        if (servings <= 0) {
            return Poured.EMPTY;
        }
        ItemStack poured = bottle();
        if (!vessel.is(Items.GLASS_BOTTLE)) {
            DrinkwareKind kind = Drinkware.kindOf(vessel);
            if (kind == null || !Drinkware.fits(kind, poured)) {
                return Poured.WRONG_GLASS;
            }
            poured = Drinkware.fill(kind, poured);
        }
        if (!simulate) {
            takeOne();
        }
        return new Poured(Pour.POURED, poured);
    }

    /** A bottle of what's in the keg, at its quality, chilled if the keg is kept cold. Empty if there's none. */
    public ItemStack bottle() {
        if (servings <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack bottle = DrinkQuality.withQuality(new ItemStack(drink), quality());
        return chills() && ChilledDrinks.isChillable(bottle) ? ChilledDrinks.chilled(bottle) : bottle;
    }

    /** Takes one serving out, leaving the others at the quality they shared. */
    private void takeOne() {
        qualityPoints -= qualityPoints / servings;
        if (--servings <= 0) {
            servings = 0;
            qualityPoints = 0;
            drink = Items.AIR;
        }
        changed();
    }

    // --- Keeping cold

    /**
     * Whether the keg is kept cold: in a root cellar, in a biome cold enough to snow, or with ice, snow or an Ice Box (anything
     * that keeps a lager cold, {@code reikosfarming:lager_chillers}) right beside, above or below it.
     */
    public boolean isCold() {
        return level != null && isCold(level, worldPosition);
    }

    /** {@link #isCold} for a keg at {@code pos}. */
    public static boolean isCold(Level level, BlockPos pos) {
        if (RootCellars.isInCellar(level, pos) || level.getBiome(pos).value().coldEnoughToSnow(pos)) {
            return true;
        }
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (level.isLoaded(next) && level.getBlockState(next).is(Brewing.LAGER_CHILLERS)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the keg pours its drinks chilled: it's {@link #isCold kept cold}, and {@code kegChills} is on. */
    public boolean chills() {
        return Config.KEG_CHILLS.get() && isCold();
    }

    // --- Saving

    public KegContents contents() {
        return servings <= 0 ? KegContents.EMPTY : new KegContents(drink, servings, qualityPoints);
    }

    private void load(KegContents contents) {
        if (contents.isEmpty()) {
            drink = Items.AIR;
            servings = 0;
            qualityPoints = 0;
        } else {
            drink = contents.drink();
            servings = Math.min(contents.servings(), capacity());
            qualityPoints = Math.max(0, Math.min(contents.qualityPoints(), servings * 2.0F));
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (servings > 0) {
            tag.putString("Drink", BuiltInRegistries.ITEM.getKey(drink).toString());
            tag.putInt("Servings", servings);
            tag.putFloat("QualityPoints", qualityPoints);
        }
        tag.putInt("Empties", empties);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Drink"));
        Item loaded = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        load(new KegContents(loaded, tag.getInt("Servings"), tag.getFloat("QualityPoints")));
        empties = Math.max(0, Math.min(MAX_EMPTIES, tag.getInt("Empties")));
    }

    // --- Keeping the drink in the keg's item when it's broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        load(input.getOrDefault(Kegs.KEG_CONTENTS.get(), KegContents.EMPTY));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        KegContents contents = contents();
        if (!contents.isEmpty()) {
            components.set(Kegs.KEG_CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Drink");
        tag.remove("Servings");
        tag.remove("QualityPoints");
    }

    /** The empty bottles hoppers left, given back when the keg is broken. */
    public ItemStack takeEmpties() {
        ItemStack bottles = empties > 0 ? new ItemStack(Items.GLASS_BOTTLE, empties) : ItemStack.EMPTY;
        empties = 0;
        return bottles;
    }

    /**
     * Hoppers and pipes pour bottles in through the first slot, a bottle at a time if it takes them, and the empties wait in the
     * second for a hopper underneath to take.
     */
    private final class KegItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 1 && empties > 0 ? new ItemStack(Items.GLASS_BOTTLE, empties) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0) {
                return stack;
            }
            FoodProperties food = stack.get(DataComponents.FOOD);
            boolean bottled = food != null && food.usingConvertsTo().map(container -> container.is(Items.GLASS_BOTTLE)).orElse(false);
            int count = room(stack);
            if (bottled) {
                count = Math.min(count, MAX_EMPTIES - empties);
            }
            if (count <= 0) {
                return stack;
            }
            if (!simulate) {
                pourIn(stack.copyWithCount(count), false);
                if (bottled) {
                    empties += count;
                }
            }
            return stack.copyWithCount(stack.getCount() - count);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || amount <= 0 || empties <= 0) {
                return ItemStack.EMPTY;
            }
            int count = Math.min(amount, empties);
            if (!simulate) {
                empties -= count;
                setChanged();
            }
            return new ItemStack(Items.GLASS_BOTTLE, count);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? Item.ABSOLUTE_MAX_STACK_SIZE : MAX_EMPTIES;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && accepts(stack);
        }
    }
}
