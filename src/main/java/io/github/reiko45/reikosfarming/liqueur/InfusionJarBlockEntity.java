package io.github.reiko45.reikosfarming.liqueur;

import io.github.reiko45.reikosfarming.cocktail.BarCounterBlockEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in an Infusion Jar: up to {@value #MAX_BOTTLES} bottles of one spirit, a flavour and a sweetener, up to
 * {@value #MAX_BOTTLES} of each. Once every bottle has its flavour and sweetener and an {@link InfusingRecipe} takes them, the
 * jar steeps: after the recipe's time (half that in the dark) all the spirit has turned into liqueur, which waits in the jar
 * until it's taken out. Each bottle used up one flavour and one sweetener; what's left over stays.
 *
 * <p>A liqueur's quality is the {@link DrinkQuality#blend blend} of its spirit's and its flavour's: gold whiskey with plain
 * cocoa gives a silver liqueur.
 */
public class InfusionJarBlockEntity extends BlockEntity {
    public static final int SPIRIT = 0;
    public static final int FLAVOR = 1;
    public static final int SWEETENER = 2;
    /** Most bottles of spirit (and flavours, and sweeteners) a jar holds. */
    public static final int MAX_BOTTLES = 4;
    private static final int INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public int getSlotLimit(int slot) {
            return MAX_BOTTLES;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == SPIRIT && getStackInSlot(SPIRIT).isEmpty()) {
                finished = false;
            }
            progress = 0;
            changed();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** Ticks it has steeped, sped up in the dark. */
    private float progress;
    /** Whether the spirit slot holds the liqueur the batch made, waiting to be taken out. */
    private boolean finished;
    private int clock;

    public InfusionJarBlockEntity(BlockPos pos, BlockState state) {
        super(Liqueurs.INFUSION_JAR_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getSpirit() {
        return items.getStackInSlot(SPIRIT);
    }

    public ItemStack getFlavor() {
        return items.getStackInSlot(FLAVOR);
    }

    public ItemStack getSweetener() {
        return items.getStackInSlot(SWEETENER);
    }

    public boolean isFinished() {
        return finished;
    }

    // --- Recipes

    private List<RecipeHolder<InfusingRecipe>> allRecipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(Liqueurs.INFUSING_TYPE.get());
    }

    /**
     * The recipe for what's in the jar now, if there is one. Liqueur that's done steeps no further. With a sweetener in, a recipe
     * that takes one beats one that doesn't (Sweet Vermouth over Dry).
     */
    public Optional<InfusingRecipe> currentRecipe() {
        if (finished || getSpirit().isEmpty() || level == null) {
            return Optional.empty();
        }
        InfusingRecipe.Input input = new InfusingRecipe.Input(getSpirit(), getFlavor(), getSweetener());
        // The narrowest match wins, so a liqueur of one spirit and one fruit (Sloe Gin) beats one of any spirit and any berry.
        List<InfusingRecipe> matching = allRecipes().stream().map(RecipeHolder::value).filter(recipe -> recipe.matches(input, level))
                .sorted(Comparator.comparingInt(recipe -> recipe.spirit().getItems().length + recipe.flavor().getItems().length))
                .toList();
        return matching.stream().filter(recipe -> recipe.sweetener().isPresent()).findFirst().or(() -> matching.stream().findFirst());
    }

    /** Whether {@code stack} is a spirit that some liqueur is steeped from. */
    public boolean isSpirit(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream().anyMatch(holder -> holder.value().spirit().test(stack));
    }

    /** Whether {@code stack} flavours some liqueur. */
    public boolean isFlavor(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream().anyMatch(holder -> holder.value().flavor().test(stack));
    }

    /** Whether {@code stack} sweetens some liqueur. */
    public boolean isSweetener(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream()
                .anyMatch(holder -> holder.value().sweetener().map(sweetener -> sweetener.test(stack)).orElse(false));
    }

    // --- Filling and emptying

    /** Where a stack went when it was put in the jar, or why it didn't. */
    public enum Added {
        SPIRIT,
        FLAVOR,
        SWEETENER,
        /** Nothing steeps from it. */
        NOT_USED,
        /** The liqueur is done: take it out first. */
        FINISHED,
        /** There's something else (or as much as fits) in the slot it would go in. */
        NO_ROOM
    }

    /** Puts one of {@code stack} in, where it goes: a spirit, a flavour or a sweetener. Doesn't change {@code stack}. */
    public Added add(ItemStack stack, boolean simulate) {
        if (finished) {
            return Added.FINISHED;
        }
        boolean used = false;
        if (isSpirit(stack)) {
            used = true;
            if (insert(SPIRIT, stack, simulate)) {
                return Added.SPIRIT;
            }
        }
        if (isFlavor(stack)) {
            used = true;
            if (insert(FLAVOR, stack, simulate)) {
                return Added.FLAVOR;
            }
        }
        if (isSweetener(stack)) {
            used = true;
            if (insert(SWEETENER, stack, simulate)) {
                return Added.SWEETENER;
            }
        }
        return used ? Added.NO_ROOM : Added.NOT_USED;
    }

    private boolean insert(int slot, ItemStack stack, boolean simulate) {
        return items.insertItem(slot, stack.copyWithCount(1), simulate).isEmpty();
    }

    /** Takes out the liqueur the jar made. Empty while it's still steeping. */
    public ItemStack takeLiqueur() {
        if (!finished) {
            return ItemStack.EMPTY;
        }
        return items.extractItem(SPIRIT, getSpirit().getCount(), false);
    }

    /** Takes everything out: the spirit (or liqueur), the flavour and the sweetener. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {SPIRIT, FLAVOR, SWEETENER}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        finished = false;
        progress = 0;
        changed();
        return taken;
    }

    // --- Steeping

    /** How the jar is doing, for its look and for telling the player. */
    public enum Status {
        EMPTY,
        /** No spirit yet, only flavour or sweetener. */
        NEEDS_SPIRIT,
        /** Spirit and something that doesn't make a liqueur with it yet. */
        WAITING,
        /** A recipe, but fewer flavours (or sweeteners) than bottles. */
        NEEDS_MORE,
        STEEPING,
        /** The liqueur is done. */
        READY
    }

    public Status status() {
        if (finished) {
            return Status.READY;
        }
        if (getSpirit().isEmpty()) {
            return getFlavor().isEmpty() && getSweetener().isEmpty() ? Status.EMPTY : Status.NEEDS_SPIRIT;
        }
        Optional<InfusingRecipe> recipe = currentRecipe();
        if (recipe.isEmpty()) {
            return Status.WAITING;
        }
        int bottles = getSpirit().getCount();
        boolean enough = getFlavor().getCount() >= bottles
                && (recipe.get().sweetener().isEmpty() || getSweetener().getCount() >= bottles);
        return enough ? Status.STEEPING : Status.NEEDS_MORE;
    }

    /** How far the batch is, from 0 to 1. */
    public float fraction() {
        if (finished) {
            return 1.0F;
        }
        return currentRecipe().map(recipe -> Mth.clamp(progress / recipe.steepTime(), 0.0F, 1.0F)).orElse(0.0F);
    }

    /** Whether it's dark enough here to steep twice as fast. Daylight always counts as bright. */
    public boolean inCellar() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.CASK_CELLAR_MAX_LIGHT.get();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, InfusionJarBlockEntity jar) {
        if (++jar.clock >= INTERVAL) {
            jar.clock = 0;
            jar.steep(INTERVAL);
        }
    }

    /** Lets {@code ticks} pass: the batch steeps that long (twice that in the dark), and turns once it's had its time. */
    public void steep(int ticks) {
        if (status() != Status.STEEPING) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }
        InfusingRecipe recipe = currentRecipe().orElseThrow();
        progress += ticks * (inCellar() ? 2 : 1);
        if (progress >= recipe.steepTime()) {
            finish(recipe);
        }
        setChanged();
    }

    private void finish(InfusingRecipe recipe) {
        ItemStack spirit = getSpirit();
        int bottles = spirit.getCount();
        ItemStack liqueur = DrinkQuality.withQuality(recipe.result().copyWithCount(bottles),
                DrinkQuality.blend(List.of(spirit, getFlavor())));
        // The honey and milk bottles (and any other the flavours came in) pop out of the top.
        ItemStack empty = BarCounterBlockEntity.emptyOf(getFlavor());
        if (!empty.isEmpty() && level != null) {
            Block.popResource(level, worldPosition.above(), empty.copyWithCount(bottles));
        }
        // The spirit goes last, and the finished flag after it, as emptying the spirit slot would clear the flag.
        items.setStackInSlot(FLAVOR, getFlavor().copyWithCount(getFlavor().getCount() - bottles));
        if (recipe.sweetener().isPresent()) {
            items.setStackInSlot(SWEETENER, getSweetener().copyWithCount(getSweetener().getCount() - bottles));
        }
        items.setStackInSlot(SPIRIT, liqueur);
        finished = true;
        progress = 0;
        changed();
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 1.3F);
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, worldPosition.getX() + 0.5, worldPosition.getY() + 0.85,
                    worldPosition.getZ() + 0.5, 6, 0.12, 0.02, 0.12, 0.0);
        }
    }

    /** The colour the liquid in the jar shows: the liqueur's while it steeps or once it's done, clear spirit before that. */
    public LiqueurColor color() {
        if (getSpirit().isEmpty()) {
            return LiqueurColor.NONE;
        }
        if (finished) {
            return allRecipes().stream().map(RecipeHolder::value)
                    .filter(recipe -> recipe.result().is(getSpirit().getItem()))
                    .map(InfusingRecipe::color).findFirst().orElse(LiqueurColor.AMBER);
        }
        Status status = status();
        return status == Status.STEEPING || status == Status.NEEDS_MORE ? currentRecipe().map(InfusingRecipe::color).orElse(LiqueurColor.CLEAR)
                : LiqueurColor.CLEAR;
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(InfusionJarBlock.FILL) && state.hasProperty(InfusionJarBlock.COLOR)) {
            int fill = Math.min(MAX_BOTTLES, getSpirit().getCount());
            LiqueurColor color = color();
            if (state.getValue(InfusionJarBlock.FILL) != fill || state.getValue(InfusionJarBlock.COLOR) != color) {
                level.setBlock(worldPosition, state.setValue(InfusionJarBlock.FILL, fill).setValue(InfusionJarBlock.COLOR, color),
                        Block.UPDATE_CLIENTS);
            }
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putFloat("Progress", progress);
        tag.putBoolean("Finished", finished);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getFloat("Progress");
        finished = tag.getBoolean("Finished") && !getSpirit().isEmpty();
    }

    /** Hoppers put spirit, flavours and sweeteners in, and take out only finished liqueur. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return stack;
            }
            Added added = add(stack, simulate);
            boolean took = added == Added.SPIRIT || added == Added.FLAVOR || added == Added.SWEETENER;
            return took ? stack.copyWithCount(stack.getCount() - 1) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SPIRIT || !finished || amount <= 0) {
                return ItemStack.EMPTY;
            }
            return items.extractItem(SPIRIT, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_BOTTLES;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SPIRIT -> isSpirit(stack);
                case FLAVOR -> isFlavor(stack);
                default -> isSweetener(stack);
            };
        }
    }
}
