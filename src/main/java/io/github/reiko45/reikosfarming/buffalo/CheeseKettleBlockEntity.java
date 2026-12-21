package io.github.reiko45.reikosfarming.buffalo;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What's in a Cheese Kettle: the milk poured in (up to {@value #CAPACITY} buckets), whether something sour has gone in to set
 * it, how long it's been warming on the fire, and how far the curds have been stretched.
 *
 * <p>Each bucket makes one Mozzarella, or two of buffalo milk; gold quality milk (from a very happy animal) makes one more. Curds
 * of nothing but sheep milk ladle out as Sheep's Milk Curds, for feta and Roquefort.
 */
public class CheeseKettleBlockEntity extends BlockEntity {
    /** Buckets of milk it holds. */
    public static final int CAPACITY = 4;

    private int buckets;
    /** How many of the buckets were sheep milk: when all of them were, the curds ladle out as Sheep's Milk Curds. */
    private int sheepBuckets;
    private int balls;
    private boolean soured;
    private int warmed;
    private boolean curds;
    private int stretches;

    public CheeseKettleBlockEntity(BlockPos pos, BlockState state) {
        super(WaterBuffaloes.CHEESE_KETTLE_BLOCK_ENTITY.get(), pos, state);
    }

    public int buckets() {
        return buckets;
    }

    /** How many Mozzarella the milk in it will make. */
    public int balls() {
        return balls;
    }

    public boolean isSoured() {
        return soured;
    }

    public boolean hasCurds() {
        return curds;
    }

    public int stretches() {
        return stretches;
    }

    /** How far the curds have set, 0 to 100. */
    public int setPercent() {
        return Math.min(100, warmed * 100 / Math.max(1, WaterBuffaloes.curdTime()));
    }

    /** How many Mozzarella a bucket of {@code milk} makes: one, two of buffalo milk, and one more if it's gold quality. */
    public static int ballsFrom(ItemStack milk) {
        int balls = milk.is(WaterBuffaloes.BUFFALO_MILK) ? 2 : 1;
        return AnimalCare.creaminess(milk) >= 2 ? balls + 1 : balls;
    }

    /** Whether a bucket of {@code milk} could go in now. */
    public boolean canPour(ItemStack milk) {
        return milk.is(WaterBuffaloes.KETTLE_MILK) && buckets < CAPACITY && !curds;
    }

    /** Pours a bucket of {@code milk} in. Doesn't change the stack. Returns whether it went in. */
    public boolean pour(ItemStack milk) {
        if (!canPour(milk)) {
            return false;
        }
        buckets++;
        if (milk.is(io.github.reiko45.reikosfarming.dairysheep.DairySheep.SHEEP_MILK)) {
            sheepBuckets++;
        }
        balls += ballsFrom(milk);
        changed();
        return true;
    }

    /** Adds something sour (vinegar, lemon) to set the milk. Returns whether it was wanted. */
    public boolean sour(ItemStack curdler) {
        if (!curdler.is(WaterBuffaloes.CURDLERS) || buckets == 0 || soured || curds) {
            return false;
        }
        soured = true;
        changed();
        return true;
    }

    /** Whether there's something hot and lit right under {@code pos}. */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(WaterBuffaloes.KETTLE_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    public boolean isOverAFire() {
        return level != null && isHeated(level, worldPosition);
    }

    /** Called every tick on the server: soured milk over a fire warms until it sets into curds. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CheeseKettleBlockEntity kettle) {
        if (kettle.buckets == 0 || !kettle.soured || kettle.curds || !isHeated(level, pos)) {
            return;
        }
        kettle.warmed += HotFires.heat(level, pos, 1, 1);
        if (kettle.warmed >= WaterBuffaloes.curdTime()) {
            kettle.curds = true;
            level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 0.6F, 1.0F);
            kettle.changed();
        } else if (kettle.warmed % 100 == 0) {
            kettle.setChanged();
        }
    }

    /**
     * One pull at the curds: stretched {@code cheeseKettleStretches} times over the fire, they come out as Mozzarella, and the
     * kettle is empty again. Returns the Mozzarella when they're done, otherwise nothing.
     */
    public ItemStack stretch() {
        if (!curds) {
            return ItemStack.EMPTY;
        }
        stretches++;
        if (stretches < WaterBuffaloes.stretches()) {
            changed();
            return ItemStack.EMPTY;
        }
        ItemStack mozzarella = new ItemStack(WaterBuffaloes.MOZZARELLA.get(), balls);
        buckets = 0;
        sheepBuckets = 0;
        balls = 0;
        soured = false;
        warmed = 0;
        curds = false;
        stretches = 0;
        changed();
        return mozzarella;
    }

    /**
     * Ladles a bowlful of the curds out instead of stretching them: a Cheese Curds for each Mozzarella they'd have made, and the
     * last bowl empties the kettle. Returns whether there were curds to ladle.
     */
    public boolean ladle() {
        if (!curds || balls <= 0) {
            return false;
        }
        balls--;
        if (balls <= 0) {
            buckets = 0;
            sheepBuckets = 0;
            soured = false;
            warmed = 0;
            curds = false;
            stretches = 0;
        }
        changed();
        return true;
    }

    /** What a bowl ladles out of the curds: Sheep's Milk Curds when all the milk was sheep milk, else Cheese Curds. */
    public ItemStack curdsItem() {
        return new ItemStack(buckets > 0 && sheepBuckets >= buckets ? io.github.reiko45.reikosfarming.dairysheep.DairySheep.SHEEP_MILK_CURDS.get()
                : io.github.reiko45.reikosfarming.softcheese.SoftCheeses.CHEESE_CURDS.get());
    }

    /** What the kettle's doing, for a right-click that has nothing else to do. */
    public Component status() {
        if (buckets == 0) {
            return Component.translatable("block.reikosfarming.cheese_kettle.empty", CAPACITY);
        }
        if (curds) {
            return isOverAFire()
                    ? Component.translatable("block.reikosfarming.cheese_kettle.curds", stretches, WaterBuffaloes.stretches())
                    : Component.translatable("block.reikosfarming.cheese_kettle.curds_cold");
        }
        if (!soured) {
            return Component.translatable("block.reikosfarming.cheese_kettle.needs_souring", buckets, balls);
        }
        if (!isOverAFire()) {
            return Component.translatable("block.reikosfarming.cheese_kettle.needs_fire");
        }
        return Component.translatable("block.reikosfarming.cheese_kettle.setting", setPercent());
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            CheeseKettleBlock.Look look = buckets == 0 ? CheeseKettleBlock.Look.EMPTY : curds ? CheeseKettleBlock.Look.CURDS : CheeseKettleBlock.Look.MILK;
            if (state.getValue(CheeseKettleBlock.LOOK) != look) {
                level.setBlock(worldPosition, state.setValue(CheeseKettleBlock.LOOK, look), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Buckets", buckets);
        tag.putInt("SheepBuckets", sheepBuckets);
        tag.putInt("Balls", balls);
        tag.putBoolean("Soured", soured);
        tag.putInt("Warmed", warmed);
        tag.putBoolean("Curds", curds);
        tag.putInt("Stretches", stretches);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buckets = tag.getInt("Buckets");
        sheepBuckets = tag.getInt("SheepBuckets");
        balls = tag.getInt("Balls");
        soured = tag.getBoolean("Soured");
        warmed = tag.getInt("Warmed");
        curds = tag.getBoolean("Curds");
        stretches = tag.getInt("Stretches");
    }
}
