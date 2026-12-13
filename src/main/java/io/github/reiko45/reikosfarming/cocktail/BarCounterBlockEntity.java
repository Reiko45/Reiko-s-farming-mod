package io.github.reiko45.reikosfarming.cocktail;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Unit;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's on a Bar Counter: up to {@value CocktailRecipe#MAX_INGREDIENTS} ingredients on the mixing board (one item each), a
 * garnish, the ice in its bucket (counted in drinks it cools), and the cocktail mixed last, waiting to be poured into Cocktail
 * Glasses.
 *
 * <p>Mixing a {@link CocktailRecipe} uses the ingredients up. A cocktail's quality is the {@link DrinkQuality#blend blend} of
 * its ingredients', a step better with a garnish; one shaken with ice comes out chilled.
 */
public class BarCounterBlockEntity extends BlockEntity {
    /** Most drinks' worth of ice the counter's bucket holds. */
    public static final int MAX_ICE = 64;

    private final NonNullList<ItemStack> ingredients = NonNullList.withSize(CocktailRecipe.MAX_INGREDIENTS, ItemStack.EMPTY);
    private ItemStack garnish = ItemStack.EMPTY;
    /** Drinks' worth of ice in the bucket. */
    private int ice;
    /** The cocktail waiting to be poured, its count the glasses left. */
    private ItemStack mixed = ItemStack.EMPTY;

    public BarCounterBlockEntity(BlockPos pos, BlockState state) {
        super(Cocktails.BAR_COUNTER_BLOCK_ENTITY.get(), pos, state);
    }

    /** The ingredients on the board, in the order they went on. Don't change the stacks. */
    public List<ItemStack> ingredients() {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack stack : ingredients) {
            if (!stack.isEmpty()) {
                list.add(stack);
            }
        }
        return list;
    }

    public ItemStack getGarnish() {
        return garnish;
    }

    public int getIce() {
        return ice;
    }

    /** The cocktail waiting to be poured (its count the glasses left), or empty. Don't change it. */
    public ItemStack getMixed() {
        return mixed;
    }

    // --- Recipes

    private List<RecipeHolder<CocktailRecipe>> allRecipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(Cocktails.COCKTAIL_TYPE.get());
    }

    /** The cocktail the ingredients on the board make, if they make one. */
    public Optional<CocktailRecipe> currentRecipe() {
        List<ItemStack> on = ingredients();
        if (on.isEmpty() || level == null) {
            return Optional.empty();
        }
        CocktailRecipe.Input input = new CocktailRecipe.Input(on);
        return allRecipes().stream().map(RecipeHolder::value).filter(recipe -> recipe.matches(input, level)).findFirst();
    }

    /** Whether {@code stack} goes into any cocktail. */
    public boolean isIngredient(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream().anyMatch(holder -> holder.value().uses(stack));
    }

    /** Whether {@code stack} garnishes a cocktail. */
    public static boolean isGarnish(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Cocktails.GARNISHES);
    }

    // --- Putting things on the counter

    /** Where something went when it was put on the counter, or why it didn't. */
    public enum Added {
        INGREDIENT,
        GARNISH,
        ICE,
        /** It doesn't go in any cocktail and isn't a garnish. */
        NOT_USED,
        /** There's a cocktail waiting: pour it first. */
        POUR_FIRST,
        /** The board is full (or it has a garnish already). */
        FULL
    }

    /**
     * Puts one of {@code stack} on the counter: ice into the bucket (as much of the stack as fits), an ingredient on the board,
     * or a garnish. A fruit that's both goes on the board until the ingredients there make a cocktail, then on top as the
     * garnish. Doesn't change {@code stack}: for ice, {@link #iceTaken} says how many of it went in.
     */
    public Added add(ItemStack stack, boolean simulate) {
        if (iceTaken(stack, true) > 0) {
            if (!simulate) {
                ice += iceTaken(stack, false) * iceWorth(stack);
                changed();
            }
            return Added.ICE;
        }
        if (IceHouse.iceValue(stack) > 0) {
            return Added.FULL;
        }
        boolean ingredient = isIngredient(stack);
        boolean garnishes = isGarnish(stack);
        if (!ingredient && !garnishes) {
            return Added.NOT_USED;
        }
        if (!mixed.isEmpty()) {
            return Added.POUR_FIRST;
        }
        int free = ingredients.indexOf(ItemStack.EMPTY);
        boolean garnishNow = garnishes && (!ingredient || free < 0 || currentRecipe().isPresent());
        if (garnishNow) {
            if (!garnish.isEmpty()) {
                return Added.FULL;
            }
            if (!simulate) {
                garnish = stack.copyWithCount(1);
                changed();
            }
            return Added.GARNISH;
        }
        if (free < 0) {
            return Added.FULL;
        }
        if (!simulate) {
            ingredients.set(free, stack.copyWithCount(1));
            changed();
        }
        return Added.INGREDIENT;
    }

    /** How many drinks one of {@code stack} cools: {@code barCounterIce} for a block of ice, nine times that for packed ice. */
    public static int iceWorth(ItemStack stack) {
        return IceHouse.iceValue(stack) * Math.max(1, Config.BAR_COUNTER_ICE.get());
    }

    /**
     * How many of {@code stack} would go into the ice bucket: 0 if it isn't ice or there's no room for one. A packed or blue ice
     * fills an empty bucket on its own, however many drinks it's worth.
     */
    public int iceTaken(ItemStack stack, boolean simulate) {
        int worth = iceWorth(stack);
        if (worth <= 0 || stack.isEmpty()) {
            return 0;
        }
        int fits = Math.min(stack.getCount(), (MAX_ICE - ice) / worth);
        return fits <= 0 && ice == 0 ? 1 : Math.max(0, fits);
    }

    /** Takes back what went on last: the garnish, then the ingredients from the last one on. */
    public ItemStack takeBack() {
        if (!garnish.isEmpty()) {
            ItemStack taken = garnish;
            garnish = ItemStack.EMPTY;
            changed();
            return taken;
        }
        for (int slot = ingredients.size() - 1; slot >= 0; slot--) {
            if (!ingredients.get(slot).isEmpty()) {
                ItemStack taken = ingredients.get(slot);
                ingredients.set(slot, ItemStack.EMPTY);
                changed();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    // --- Mixing and pouring

    /** What mixing did. */
    public enum Mix {
        /** Nothing on the board. */
        EMPTY,
        /** The ingredients don't make any cocktail. */
        NO_RECIPE,
        /** It's shaken with ice, and there's none here or in an Ice Box beside the counter. */
        NEEDS_ICE,
        /** There's a cocktail waiting: pour it first. */
        POUR_FIRST,
        MIXED
    }

    /** The result of {@link #mix}, and what's left of the ingredients' bottles and buckets, for the one mixing. */
    public record Mixed(Mix mix, List<ItemStack> empties) {
    }

    /** Mixes the ingredients on the board into their cocktail, if they make one and there's ice for it if it needs ice. */
    public Mixed mix() {
        if (!mixed.isEmpty()) {
            return new Mixed(Mix.POUR_FIRST, List.of());
        }
        List<ItemStack> on = ingredients();
        if (on.isEmpty()) {
            return new Mixed(Mix.EMPTY, List.of());
        }
        Optional<CocktailRecipe> found = currentRecipe();
        if (found.isEmpty()) {
            return new Mixed(Mix.NO_RECIPE, List.of());
        }
        CocktailRecipe recipe = found.get();
        if (recipe.ice() && !useIce()) {
            return new Mixed(Mix.NEEDS_ICE, List.of());
        }
        Quality quality = DrinkQuality.blend(on);
        ItemStack result = recipe.result().copy();
        if (!garnish.isEmpty()) {
            quality = DrinkQuality.raise(quality);
            result.set(Cocktails.GARNISH.get(), garnish.getItem());
        }
        result = DrinkQuality.withQuality(result, quality);
        if (recipe.ice()) {
            result.set(IceHouse.CHILLED.get(), Unit.INSTANCE);
        }
        List<ItemStack> empties = new ArrayList<>();
        for (ItemStack stack : on) {
            ItemStack empty = emptyOf(stack);
            if (!empty.isEmpty()) {
                empties.add(empty);
            }
        }
        ingredients.replaceAll(stack -> ItemStack.EMPTY);
        garnish = ItemStack.EMPTY;
        mixed = result;
        changed();
        return new Mixed(Mix.MIXED, empties);
    }

    /** What's left of {@code stack} once it's poured in: the glass bottle of a drink, the bucket of milk, or nothing. */
    public static ItemStack emptyOf(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null && food.usingConvertsTo().isPresent()) {
            return food.usingConvertsTo().get().copy();
        }
        return stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem() : ItemStack.EMPTY;
    }

    /** Uses one drink's worth of ice: from the bucket, or a block from an Ice Box beside or under the counter. */
    private boolean useIce() {
        if (ice <= 0 && level != null) {
            for (Direction side : Direction.values()) {
                if (side == Direction.UP) {
                    continue;
                }
                BlockPos next = worldPosition.relative(side);
                if (level.isLoaded(next) && level.getBlockEntity(next) instanceof IceBoxBlockEntity box && box.takeIce()) {
                    ice += Math.max(1, Config.BAR_COUNTER_ICE.get());
                    break;
                }
            }
        }
        if (ice <= 0) {
            return false;
        }
        ice--;
        return true;
    }

    /** Pours a glass of the cocktail waiting: it, or empty if there's none. The caller supplies the glass. */
    public ItemStack pour() {
        if (mixed.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack glass = mixed.copyWithCount(1);
        mixed.shrink(1);
        if (mixed.isEmpty()) {
            mixed = ItemStack.EMPTY;
        }
        changed();
        return glass;
    }

    /** Everything on the counter, to drop when it's broken: the ingredients, the garnish and the cocktail. The ice melts. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>(ingredients());
        if (!garnish.isEmpty()) {
            all.add(garnish);
        }
        if (!mixed.isEmpty()) {
            all.add(mixed);
        }
        return all;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        save(tag, registries);
    }

    private void save(CompoundTag tag, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(tag, ingredients, true, registries);
        if (!garnish.isEmpty()) {
            tag.put("Garnish", garnish.save(registries));
        }
        if (!mixed.isEmpty()) {
            tag.put("Mixed", mixed.save(registries));
        }
        tag.putInt("Ice", ice);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ingredients.replaceAll(stack -> ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, ingredients, registries);
        garnish = ItemStack.parseOptional(registries, tag.getCompound("Garnish"));
        mixed = ItemStack.parseOptional(registries, tag.getCompound("Mixed"));
        ice = Math.max(0, tag.getInt("Ice"));
    }

    /** Players nearby see what's on the counter. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        save(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
