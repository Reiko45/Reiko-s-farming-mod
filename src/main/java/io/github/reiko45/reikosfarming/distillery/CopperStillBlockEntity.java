package io.github.reiko45.reikosfarming.distillery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in a Copper Still: up to {@value #MAX_WASH} of one wash (wine, mash or a spirit to run again) waiting in the pot, up
 * to {@value #MAX_BOTANICALS} of one botanical in the basket in its neck (Charcoal, Gin Botanicals, spices), and the young
 * spirit it has run off, up to {@value #SPIRIT_CAPACITY} bottles of one kind. Over a fire, each {@link DistillingRecipe}'s
 * count of wash (and one botanical, if it takes one) boils down into its spirit in {@code stillTime} ticks. The spirit waits in
 * the still until it's drawn off with a glass bottle, or runs into a Spirit Cask standing beside the still.
 */
public class CopperStillBlockEntity extends BlockEntity {
    /** Most wash the pot holds. */
    public static final int MAX_WASH = 16;
    /** Most of one botanical the basket holds. */
    public static final int MAX_BOTANICALS = 16;
    /** Most bottles of spirit it keeps waiting. */
    public static final int SPIRIT_CAPACITY = 8;
    private static final int INTERVAL = 20;

    private final ItemStackHandler wash = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return distils(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_WASH;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler basket = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isBotanical(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_BOTANICALS;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** The spirit waiting in the still, air when there's none. */
    private Item spirit = Items.AIR;
    private int spiritBottles;
    /** The waiting spirit's quality: the wash's, so silver wine gives silver Brandy. Null for plain. */
    @Nullable
    private Quality spiritQuality;
    /** How long the batch has boiled, in ticks. */
    private int progress;
    private int clock;

    public CopperStillBlockEntity(BlockPos pos, BlockState state) {
        super(Distilling.COPPER_STILL_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getWash() {
        return wash.getStackInSlot(0);
    }

    /** What's in the basket: Charcoal, Gin Botanicals, spices, or nothing. */
    public ItemStack getBotanicals() {
        return basket.getStackInSlot(0);
    }

    public Item getSpirit() {
        return spirit;
    }

    public int getSpiritBottles() {
        return spiritBottles;
    }

    /** The waiting spirit's quality, or null for plain (or none). */
    @Nullable
    public Quality getSpiritQuality() {
        return spiritQuality;
    }

    /** A bottle of the waiting spirit, with its quality. */
    private ItemStack spiritBottle() {
        return DrinkQuality.withQuality(new ItemStack(spirit), spiritQuality);
    }

    public static int distilTime() {
        return Math.max(1, Config.STILL_TIME.get());
    }

    // --- Recipes

    private Stream<DistillingRecipe> recipes() {
        return level == null ? Stream.empty()
                : level.getRecipeManager().getAllRecipesFor(Distilling.DISTILLING_TYPE.get()).stream().map(RecipeHolder::value);
    }

    /**
     * The recipe that distils {@code wash} with {@code botanical} in the basket, if any: one that uses the botanical if there is
     * one, otherwise one that needs none.
     */
    public Optional<DistillingRecipe> recipeFor(ItemStack wash, ItemStack botanical) {
        if (level == null || wash.isEmpty()) {
            return Optional.empty();
        }
        DistillingRecipe.Input input = new DistillingRecipe.Input(wash, botanical);
        return recipes().filter(recipe -> recipe.matches(input, level))
                .max(Comparator.comparing(recipe -> recipe.botanical().isPresent()));
    }

    /** The recipe that distils what's in the pot with what's in the basket, if any. */
    public Optional<DistillingRecipe> currentRecipe() {
        return recipeFor(getWash(), getBotanicals());
    }

    /** Whether {@code stack} distils into anything, with the right botanical in the basket. */
    public boolean distils(ItemStack stack) {
        return !stack.isEmpty() && recipes().anyMatch(recipe -> recipe.takesWash(stack));
    }

    /** Whether {@code stack} goes in the basket: some recipe takes it as its botanical (and it isn't itself a wash). */
    public boolean isBotanical(ItemStack stack) {
        return !stack.isEmpty() && !distils(stack) && recipes().anyMatch(recipe -> recipe.takesBotanical(stack));
    }

    /**
     * What the wash in the pot needs in the basket when nothing distils it as it is: the botanical of the first recipe that takes
     * it, or empty.
     */
    public Optional<Ingredient> neededBotanical() {
        ItemStack inPot = getWash();
        return recipes().filter(recipe -> recipe.takesWash(inPot) && recipe.botanical().isPresent()).findFirst()
                .flatMap(DistillingRecipe::botanical);
    }

    // --- Filling and emptying

    /**
     * Puts as much of {@code stack}, wine or mash, in as fits: only something that distils, the same kind as what's in the pot.
     * Doesn't change {@code stack}: returns how many were (or, simulating, would be) taken.
     */
    public int addWash(ItemStack stack, boolean simulate) {
        if (!distils(stack)) {
            return 0;
        }
        ItemStack left = wash.insertItem(0, stack.copy(), simulate);
        int taken = stack.getCount() - left.getCount();
        if (taken > 0 && !simulate) {
            changed(false);
        }
        return taken;
    }

    /**
     * Puts as much of {@code stack}, a botanical, in the basket as fits, the same kind as what's there. Doesn't change
     * {@code stack}: returns how many were (or, simulating, would be) taken.
     */
    public int addBotanical(ItemStack stack, boolean simulate) {
        if (!isBotanical(stack)) {
            return 0;
        }
        ItemStack left = basket.insertItem(0, stack.copy(), simulate);
        int taken = stack.getCount() - left.getCount();
        if (taken > 0 && !simulate) {
            changed(false);
        }
        return taken;
    }

    /** Takes the botanicals back out of the basket. */
    public ItemStack takeBotanicals() {
        ItemStack taken = basket.extractItem(0, getBotanicals().getCount(), false);
        changed(false);
        return taken;
    }

    /** Takes the wash back out of the pot. The spirit stays. */
    public ItemStack takeWash() {
        ItemStack taken = wash.extractItem(0, getWash().getCount(), false);
        progress = 0;
        changed(false);
        return taken;
    }

    /** Draws off a bottle of the spirit, if there is some: the bottle, or empty. The caller supplies the glass. */
    public ItemStack drawOff() {
        if (spiritBottles <= 0 || spirit == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack drawn = spiritBottle();
        if (--spiritBottles <= 0) {
            spiritBottles = 0;
            spirit = Items.AIR;
            spiritQuality = null;
        }
        changed(false);
        return drawn;
    }

    // --- Distilling

    /** What distilling did. */
    public enum Distil {
        /** Nothing in the pot. */
        EMPTY,
        /** Not enough wash in the pot for a bottle. */
        NEEDS_MORE,
        /** The wash only distils with a botanical in the basket ({@link #neededBotanical}), and it isn't there. */
        NEEDS_BOTANICAL,
        /** Spirit of another kind is waiting, or the still is full of it: draw it off, or stand a Spirit Cask beside it. */
        SPIRIT_WAITING,
        /** No fire under it. */
        COLD,
        /** It boiled, but the bottle isn't done yet. */
        DISTILLING,
        /** A bottle of spirit ran off. */
        DISTILLED
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CopperStillBlockEntity still) {
        if (++still.clock >= INTERVAL) {
            still.clock = 0;
            still.pourIntoCask();
            still.distil(INTERVAL);
        }
    }

    /** Boils for {@code ticks} ticks, if there's a fire under it and enough wash in it. */
    public Distil distil(int ticks) {
        Distil result = distilOnce(ticks);
        changed(result == Distil.DISTILLING || result == Distil.DISTILLED);
        if (result == Distil.DISTILLED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return result;
    }

    /** What's stopping the next bottle, if anything, before the fire and the time it takes. */
    public Distil missing() {
        ItemStack inPot = getWash();
        if (!distils(inPot)) {
            return Distil.EMPTY;
        }
        Optional<DistillingRecipe> recipe = currentRecipe();
        if (recipe.isEmpty()) {
            return Distil.NEEDS_BOTANICAL;
        }
        if (inPot.getCount() < recipe.get().count()) {
            return Distil.NEEDS_MORE;
        }
        ItemStack result = recipe.get().result();
        if (spiritBottles > 0 && (result.getItem() != spirit || CropQuality.get(inPot) != spiritQuality
                || spiritBottles + result.getCount() > SPIRIT_CAPACITY)) {
            return Distil.SPIRIT_WAITING;
        }
        return Distil.DISTILLING;
    }

    private Distil distilOnce(int ticks) {
        Distil missing = missing();
        if (missing != Distil.DISTILLING) {
            if (progress != 0 && missing != Distil.SPIRIT_WAITING) {
                progress = 0;
                setChanged();
            }
            return missing;
        }
        if (level == null || !isHeated(level, worldPosition)) {
            return Distil.COLD;
        }
        progress += HotFires.heat(level, worldPosition, 1, ticks); // a Charcoal Brazier heats faster than a campfire
        setChanged();
        if (progress < distilTime()) {
            return Distil.DISTILLING;
        }
        DistillingRecipe recipe = currentRecipe().orElseThrow();
        progress = 0;
        spiritQuality = CropQuality.get(getWash());
        wash.extractItem(0, recipe.count(), false);
        if (recipe.botanical().isPresent()) {
            basket.extractItem(0, 1, false);
        }
        spirit = recipe.result().getItem();
        spiritBottles += recipe.result().getCount();
        return Distil.DISTILLED;
    }

    /** How far the bottle distilling now is, from 0 to 1. */
    public float progressFraction() {
        return Mth.clamp((float) progress / distilTime(), 0.0F, 1.0F);
    }

    /** Whether something in {@link Distilling#STILL_HEAT_SOURCES} (a lit campfire, fire, magma, lava) is right under {@code pos}. */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Distilling.STILL_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /**
     * Lets a bottle of spirit run into a Spirit Cask standing right beside the still, the one its spout faces first, if one
     * takes it. Returns whether it did.
     */
    public boolean pourIntoCask() {
        if (spiritBottles <= 0 || level == null) {
            return false;
        }
        BlockState state = getBlockState();
        Direction spout = state.hasProperty(CopperStillBlock.FACING) ? state.getValue(CopperStillBlock.FACING) : Direction.NORTH;
        for (int turn = 0; turn < 4; turn++) {
            BlockPos next = worldPosition.relative(spout);
            spout = spout.getClockWise();
            if (level.isLoaded(next) && level.getBlockEntity(next) instanceof SpiritCaskBlockEntity cask && cask.addSpirit(spiritBottle())) {
                if (--spiritBottles <= 0) {
                    spiritBottles = 0;
                    spirit = Items.AIR;
                    spiritQuality = null;
                }
                changed(false);
                level.playSound(null, next, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 0.8F);
                return true;
            }
        }
        return false;
    }

    /** Shows the steam and drips while it runs. */
    private void changed(boolean distilling) {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(CopperStillBlock.DISTILLING) && state.getValue(CopperStillBlock.DISTILLING) != distilling) {
            level.setBlock(worldPosition, state.setValue(CopperStillBlock.DISTILLING, distilling), Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Wash", wash.serializeNBT(registries));
        tag.put("Botanicals", basket.serializeNBT(registries));
        if (spirit != Items.AIR && spiritBottles > 0) {
            tag.putString("Spirit", BuiltInRegistries.ITEM.getKey(spirit).toString());
            tag.putInt("SpiritBottles", spiritBottles);
            if (spiritQuality != null) {
                tag.putString("SpiritQuality", spiritQuality.getSerializedName());
            }
        }
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        wash.deserializeNBT(registries, tag.getCompound("Wash"));
        if (tag.contains("Botanicals")) {
            basket.deserializeNBT(registries, tag.getCompound("Botanicals"));
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Spirit"));
        spirit = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        spiritBottles = spirit == Items.AIR ? 0 : Math.min(tag.getInt("SpiritBottles"), SPIRIT_CAPACITY);
        spiritQuality = spiritBottles > 0 ? DrinkQuality.byName(tag.getString("SpiritQuality")) : null;
        progress = tag.getInt("Progress");
    }

    /**
     * Hoppers put wine or mash in the pot (slot 0) and botanicals in the basket (slot 1); nothing comes out, as the spirit needs
     * a bottle.
     */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? getWash() : getBotanicals();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return stack;
            }
            int taken = slot == 0 ? addWash(stack, simulate) : addBotanical(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? MAX_WASH : MAX_BOTANICALS;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? distils(stack) : isBotanical(stack);
        }
    }
}
