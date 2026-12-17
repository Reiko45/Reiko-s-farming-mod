package io.github.reiko45.reikosfarming.softcheese;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import java.util.List;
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

/**
 * The bread in a Mold Jar, and the mold growing on it. Left somewhere dark ({@code cheeseCellarMaxLight} or darker), bread grows
 * Blue Mold in {@code moldJarTime} ticks; with White Mold (or a wedge of Brie or Camembert) put in with it, White Mold instead.
 * Rye breads ({@link SoftCheeses#QUICK_MOLDING_BREADS}) mold twice as fast, and a root cellar speeds it up again. The molded
 * bread gives {@value #MOLD_PER_JAR} mold.
 */
public class MoldJarBlockEntity extends BlockEntity {
    /** How much mold a molded slice gives. */
    public static final int MOLD_PER_JAR = 2;
    /** How often the jar looks at how dark it is, in ticks. */
    private static final int INTERVAL = 20;

    private ItemStack bread = ItemStack.EMPTY;
    /** White Mold put in with the bread: it grows white instead of blue. */
    private boolean white;
    /** How far the mold has grown, in ticks at normal speed. */
    private float growth;
    private boolean molded;
    private int clock;

    public MoldJarBlockEntity(BlockPos pos, BlockState state) {
        super(SoftCheeses.MOLD_JAR_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStack getBread() {
        return bread;
    }

    public boolean isWhite() {
        return white;
    }

    public boolean isMolded() {
        return molded;
    }

    /** How far the mold has grown, 0 to 100. */
    public int percent() {
        return molded ? 100 : Math.min(99, (int) (growth * 100 / moldTime()));
    }

    private static int moldTime() {
        return Math.max(1, Config.MOLD_JAR_TIME.get());
    }

    /** Puts a slice of {@code stack} (bread) in the empty jar. Doesn't change the stack. Returns whether it went in. */
    public boolean addBread(ItemStack stack) {
        if (!bread.isEmpty() || !stack.is(SoftCheeses.MOLD_BREADS)) {
            return false;
        }
        bread = stack.copyWithCount(1);
        white = false;
        growth = 0;
        molded = false;
        changed();
        return true;
    }

    /** Puts White Mold (or a wedge of a white-rinded cheese) in with the bread, so it grows white. Returns whether it was wanted. */
    public boolean seedWhite(ItemStack stack) {
        if (bread.isEmpty() || white || molded || !stack.is(SoftCheeses.WHITE_MOLD_STARTERS)) {
            return false;
        }
        white = true;
        growth = 0;
        changed();
        return true;
    }

    /** Takes the mold out of a jar that has molded, and empties it. Returns nothing if it hasn't. */
    public ItemStack takeMold() {
        if (!molded) {
            return ItemStack.EMPTY;
        }
        ItemStack mold = new ItemStack(white ? SoftCheeses.WHITE_MOLD.get() : SoftCheeses.BLUE_MOLD.get(), MOLD_PER_JAR);
        clear();
        return mold;
    }

    /** Takes back bread that hasn't molded yet (any White Mold with it is lost). */
    public ItemStack takeBread() {
        if (molded || bread.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = bread;
        clear();
        return taken;
    }

    /** What's in it, for dropping when it's broken: the bread, or the mold grown on it. */
    public List<ItemStack> contents() {
        if (molded) {
            return List.of(new ItemStack(white ? SoftCheeses.WHITE_MOLD.get() : SoftCheeses.BLUE_MOLD.get(), MOLD_PER_JAR));
        }
        return bread.isEmpty() ? List.of() : List.of(bread.copy());
    }

    private void clear() {
        bread = ItemStack.EMPTY;
        white = false;
        growth = 0;
        molded = false;
        changed();
    }

    /** How fast the mold grows here: not at all in the light, twice as fast on rye bread and again in a root cellar. */
    public double speed() {
        if (level == null || bread.isEmpty() || molded || !CheeseWheelBlock.isInCellar(level, worldPosition)) {
            return 0.0;
        }
        double speed = RootCellars.agingSpeed(level, worldPosition);
        return bread.is(SoftCheeses.QUICK_MOLDING_BREADS) ? speed * 2 : speed;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MoldJarBlockEntity jar) {
        if (++jar.clock < INTERVAL) {
            return;
        }
        jar.clock = 0;
        double speed = jar.speed();
        if (speed <= 0) {
            return;
        }
        jar.growth += (float) (INTERVAL * speed);
        if (jar.growth >= moldTime()) {
            jar.molded = true;
            level.playSound(null, pos, SoundEvents.FUNGUS_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            jar.changed();
        } else {
            jar.setChanged();
        }
    }

    /** What the jar's doing, for a right-click with nothing else to do. */
    public Component status() {
        String key = "block.reikosfarming.mold_jar.";
        if (bread.isEmpty()) {
            return Component.translatable(key + "empty");
        }
        if (molded) {
            return Component.translatable(key + (white ? "molded_white" : "molded_blue"));
        }
        if (speed() <= 0) {
            return Component.translatable(key + "needs_dark");
        }
        return Component.translatable(key + (white ? "growing_white" : "growing_blue"), percent());
    }

    /** The look of the jar, from what's in it. */
    public MoldJarBlock.Look look() {
        if (bread.isEmpty()) {
            return MoldJarBlock.Look.EMPTY;
        }
        if (!molded) {
            return MoldJarBlock.Look.BREAD;
        }
        return white ? MoldJarBlock.Look.WHITE : MoldJarBlock.Look.BLUE;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            if (state.hasProperty(MoldJarBlock.LOOK) && state.getValue(MoldJarBlock.LOOK) != look()) {
                level.setBlock(worldPosition, state.setValue(MoldJarBlock.LOOK, look()), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!bread.isEmpty()) {
            tag.put("Bread", bread.save(registries));
        }
        tag.putBoolean("White", white);
        tag.putFloat("Growth", growth);
        tag.putBoolean("Molded", molded);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bread = tag.contains("Bread") ? ItemStack.parseOptional(registries, tag.getCompound("Bread")) : ItemStack.EMPTY;
        white = tag.getBoolean("White");
        growth = tag.getFloat("Growth");
        molded = tag.getBoolean("Molded");
    }
}
