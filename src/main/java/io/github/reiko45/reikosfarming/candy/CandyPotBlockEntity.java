package io.github.reiko45.reikosfarming.candy;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What's boiling in a Candy Pot, and how hot it is.
 *
 * <p>Things go in one at a time ({@link #put}). Once what's in it is exactly what a {@link CandyRecipe} needs, and there's a fire
 * right under it ({@link Candy#CANDY_HEAT_SOURCES}), it heats: quickly up to boiling, then a degree a second (as the water boils
 * off, the way sugar syrup does), faster over a Charcoal Brazier. Poured ({@link #pour}) within four degrees of the candy's
 * temperature, it fills a Candy Tray beside the pot; the closer, the better ({@link #qualityAt}). Ten degrees past, it burns, and
 * has to be scraped out.
 *
 * <p>Temperatures are kept in tenths of a degree (Celsius).
 */
public class CandyPotBlockEntity extends BlockEntity {
    /** A cold pot: 20 degrees. */
    public static final int AMBIENT = 200;
    /** Water boils at 100 degrees: past it, syrup heats slowly. */
    public static final int BOILING = 1000;
    /** Heating up to boiling, in tenths of a degree a tick. */
    private static final double FAST_RATE = 5.0;
    /** Heating past boiling, in tenths of a degree a tick: a degree a second. */
    private static final double SLOW_RATE = 0.5;
    /** How fast a pot off the fire cools, in tenths of a degree a tick. */
    private static final int COOL_RATE = 2;
    /** Under this (40 degrees) what went in can still come out. */
    public static final int TAKE_BACK_BELOW = 400;
    /** Degrees short of the candy's temperature it can be poured at, at the earliest. */
    public static final int EARLY = 4;
    /** Degrees past the candy's temperature it burns at. */
    public static final int BURNS_PAST = 10;
    /** Within this many degrees of the candy's temperature, it pours gold. */
    public static final double GOLD_WITHIN = 1.0;
    /** Within this many, silver. */
    public static final double SILVER_WITHIN = 2.5;
    /** Within this many, bronze (and it can't be poured further short than this). */
    public static final double BRONZE_WITHIN = EARLY;

    private final List<ItemStack> contents = new ArrayList<>();
    private int heat = AMBIENT;
    /** Fractions of a tenth of a degree, carried from tick to tick. */
    private double heatCarry;
    private boolean burnt;
    /** The temperature the candy in it pours at, or 0 if it isn't a candy yet. Kept for the client's thermometer. */
    private int target;
    /** The heat last sent to the client, in whole degrees. */
    private int shownDegrees = AMBIENT / 10;
    private int lastSignal;
    /** The candy what's in it makes, worked out again whenever what's in it changes. */
    @Nullable
    private Optional<RecipeHolder<CandyRecipe>> cachedRecipe;

    public CandyPotBlockEntity(BlockPos pos, BlockState state) {
        super(Candy.CANDY_POT_BLOCK_ENTITY.get(), pos, state);
    }

    // --- What's in it

    /** What's in it, in the order it went in. */
    public List<ItemStack> contents() {
        return List.copyOf(contents);
    }

    public boolean isEmpty() {
        return contents.isEmpty() && !burnt;
    }

    public boolean isBurnt() {
        return burnt;
    }

    /** How hot it is, in degrees. */
    public double temperature() {
        return heat / 10.0;
    }

    /** How hot it is, in tenths of a degree. */
    public int heat() {
        return heat;
    }

    /** The temperature the candy in it pours at, or 0 if it isn't one yet (as the client knows it). */
    public int target() {
        return target;
    }

    /** Whether {@code stack} goes in any candy at all. */
    public boolean isIngredient(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        return level.getRecipeManager().getAllRecipesFor(Candy.CANDY_TYPE.get()).stream().anyMatch(holder -> holder.value().uses(stack));
    }

    /** Puts one of {@code stack} in, if it goes in candy and there's room. Returns whether it went in. */
    public boolean put(ItemStack stack) {
        if (burnt || contents.size() >= CandyRecipe.MAX_INGREDIENTS || !isIngredient(stack)) {
            return false;
        }
        contents.add(stack.copyWithCount(1));
        changed(true);
        return true;
    }

    /**
     * Takes back the last thing put in, while the pot is still cool. Things that came in a bucket or bottle (milk, honey) are
     * mixed in for good. Returns what came out, or nothing.
     */
    public ItemStack takeBack() {
        if (burnt || contents.isEmpty() || heat >= TAKE_BACK_BELOW) {
            return ItemStack.EMPTY;
        }
        ItemStack last = contents.get(contents.size() - 1);
        if (last.hasCraftingRemainingItem()) {
            return ItemStack.EMPTY;
        }
        contents.remove(contents.size() - 1);
        changed(true);
        return last;
    }

    /** Scrapes burnt candy out. Returns whether there was any. */
    public boolean scrape() {
        if (!burnt) {
            return false;
        }
        burnt = false;
        heat = AMBIENT;
        heatCarry = 0.0;
        changed(true);
        return true;
    }

    /** The candy what's in it makes, if it's exactly what one needs: the one with the most ingredients, then by name. */
    public Optional<RecipeHolder<CandyRecipe>> recipe() {
        if (level == null || contents.isEmpty() || burnt) {
            return Optional.empty();
        }
        if (cachedRecipe == null) {
            CandyRecipe.Input input = new CandyRecipe.Input(List.copyOf(contents));
            cachedRecipe = level.getRecipeManager().getAllRecipesFor(Candy.CANDY_TYPE.get()).stream()
                    .filter(holder -> holder.value().matches(input, level))
                    .min(Comparator.<RecipeHolder<CandyRecipe>>comparingInt(holder -> -holder.value().ingredients().size())
                            .thenComparing(holder -> holder.id().toString()));
        }
        return cachedRecipe;
    }

    // --- Heat

    /** Whether something hot and lit is right below {@code pos} (see {@link Candy#CANDY_HEAT_SOURCES}). */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Candy.CANDY_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    public boolean isOverAFire() {
        return level != null && isHeated(level, worldPosition);
    }

    /** How fast the pot heats ({@code candyPotHeatRate}): 1 is a degree a second past boiling. */
    public static double heatRate() {
        return Config.SPEC.isLoaded() ? Config.CANDY_POT_HEAT_RATE.get() : Config.CANDY_POT_HEAT_RATE.getDefault();
    }

    /** Whether it's boiling away: a candy in it, over a fire, past boiling. */
    public boolean isBoiling() {
        return target > 0 && heat >= BOILING && isOverAFire();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CandyPotBlockEntity pot) {
        pot.boil(1);
    }

    /** {@code ticks} ticks of the fire heating it (if it's a candy over a fire), or of it cooling. */
    public void boil(int ticks) {
        if (level == null) {
            return;
        }
        for (int i = 0; i < ticks; i++) {
            Optional<RecipeHolder<CandyRecipe>> recipe = recipe();
            target = recipe.map(holder -> holder.value().temperature()).orElse(0);
            if (recipe.isPresent() && isOverAFire()) {
                int fireTicks = HotFires.heat(level, worldPosition, 1, 1);
                heatCarry += fireTicks * heatRate() * (heat < BOILING ? FAST_RATE : SLOW_RATE);
                int whole = (int) heatCarry;
                heatCarry -= whole;
                heat = heat < BOILING ? Math.min(heat + whole, BOILING + (heat + whole - BOILING) / 10) : heat + whole;
                if (heat > (target + BURNS_PAST) * 10) {
                    burn();
                    return;
                }
            } else if (heat > AMBIENT) {
                heat = Math.max(AMBIENT, heat - COOL_RATE);
                heatCarry = 0.0;
            }
        }
        changed(false);
    }

    /** It's burnt: what's in it is ruined, and smokes. */
    private void burn() {
        contents.clear();
        burnt = true;
        target = 0;
        heatCarry = 0.0;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        changed(true);
    }

    /** How good candy poured at {@code temperature} is, for a candy that pours at {@code target}; null for plain. */
    @Nullable
    public static Quality qualityAt(double temperature, int target) {
        double off = Math.abs(temperature - target);
        if (off <= GOLD_WITHIN) {
            return Quality.GOLD;
        }
        if (off <= SILVER_WITHIN) {
            return Quality.SILVER;
        }
        return off <= BRONZE_WITHIN ? Quality.BRONZE : null;
    }

    /** Whether it's hot enough to pour the candy in it yet. */
    public boolean isReady() {
        Optional<RecipeHolder<CandyRecipe>> recipe = recipe();
        return recipe.isPresent() && temperature() >= recipe.get().value().temperature() - EARLY;
    }

    /** What a comparator reads: 15 while it would pour gold, 10 silver, 5 bronze, 1 when it would pour plain, else 0. */
    public int signal() {
        Optional<RecipeHolder<CandyRecipe>> recipe = recipe();
        if (recipe.isEmpty() || !isReady()) {
            return 0;
        }
        Quality quality = qualityAt(temperature(), recipe.get().value().temperature());
        if (quality == null) {
            return 1;
        }
        return switch (quality) {
            case GOLD -> 15;
            case SILVER -> 10;
            case BRONZE -> 5;
        };
    }

    // --- Pouring

    public enum Pour {
        /** It poured into a tray. */
        POURED,
        /** There's nothing in it, or it's burnt. */
        EMPTY,
        /** What's in it isn't a candy (yet). */
        NOT_CANDY,
        /** It isn't hot enough yet. */
        NOT_READY,
        /** There's no empty Candy Tray beside it. */
        NO_TRAY
    }

    /** The first empty Candy Tray beside the pot, or null. */
    @Nullable
    public CandyTrayBlockEntity trayBeside() {
        if (level == null) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof CandyTrayBlockEntity tray && tray.isEmpty()) {
                return tray;
            }
        }
        return null;
    }

    /** Pours the candy into an empty Candy Tray beside the pot, if it's ready, with the quality its temperature gives it. */
    public Pour pour() {
        if (level == null || contents.isEmpty() || burnt) {
            return Pour.EMPTY;
        }
        Optional<RecipeHolder<CandyRecipe>> found = recipe();
        if (found.isEmpty()) {
            return Pour.NOT_CANDY;
        }
        CandyRecipe recipe = found.get().value();
        if (!isReady()) {
            return Pour.NOT_READY;
        }
        CandyTrayBlockEntity tray = trayBeside();
        if (tray == null) {
            return Pour.NO_TRAY;
        }
        ItemStack candy = recipe.assemble(new CandyRecipe.Input(List.copyOf(contents)), level.registryAccess());
        Quality quality = qualityAt(temperature(), recipe.temperature());
        if (quality != null) {
            candy = CropQuality.withQuality(candy, quality);
        }
        tray.fill(candy, recipe.look());
        contents.clear();
        heat = AMBIENT;
        heatCarry = 0.0;
        target = 0;
        level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 1.0F, 0.8F);
        changed(true);
        return Pour.POURED;
    }

    // --- Showing it

    /** Saves, shows bubbling on the block, updates comparators, and tells the client when what it shows has changed. */
    private void changed(boolean always) {
        if (always) {
            cachedRecipe = null;
        }
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(CandyPotBlock.BUBBLING) && state.getValue(CandyPotBlock.BUBBLING) != isBoiling()) {
            level.setBlock(worldPosition, state.setValue(CandyPotBlock.BUBBLING, isBoiling()), Block.UPDATE_ALL);
            state = getBlockState();
        }
        int signal = signal();
        if (signal != lastSignal) {
            lastSignal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
        if (always || heat / 10 != shownDegrees) {
            shownDegrees = heat / 10;
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag items = new ListTag();
        for (ItemStack stack : contents) {
            items.add(stack.save(registries));
        }
        tag.put("Contents", items);
        tag.putInt("Heat", heat);
        tag.putBoolean("Burnt", burnt);
        tag.putInt("Target", target);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents.clear();
        ListTag items = tag.getList("Contents", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size() && contents.size() < CandyRecipe.MAX_INGREDIENTS; i++) {
            ItemStack.parse(registries, items.getCompound(i)).ifPresent(contents::add);
        }
        heat = tag.contains("Heat") ? tag.getInt("Heat") : AMBIENT;
        burnt = tag.getBoolean("Burnt");
        target = tag.getInt("Target");
        cachedRecipe = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
