package io.github.reiko45.reikosfarming.brewing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ale in an Ale Cask. Wort poured in ferments into Ale in {@code aleFermentTime} ticks, and the Ale then ages into
 * Aged Ale in {@code aleAgingTime} more. Both go twice as fast in the dark ({@code caskCellarMaxLight}) and faster again
 * in a root cellar ({@code rootCellarAgingSpeed}). Each bucket of wort fills {@value #BOTTLES_PER_BUCKET} bottles; wort
 * can be topped up while it's still fermenting, but not once it has turned to ale.
 */
public class AleCaskBlockEntity extends BlockEntity {
    public static final int BOTTLES_PER_BUCKET = 4;
    private static final int INTERVAL = 20;

    private AleCaskBlock.Stage stage = AleCaskBlock.Stage.EMPTY;
    /** Bottles of wort or ale in the cask. */
    private int bottles;
    /** Ticks it has fermented (or, once it's ale, aged), sped up in the dark and in a root cellar. */
    private float progress;
    private int clock;

    public AleCaskBlockEntity(BlockPos pos, BlockState state) {
        super(Brewing.ALE_CASK_BLOCK_ENTITY.get(), pos, state);
    }

    public AleCaskBlock.Stage getStage() {
        return stage;
    }

    public int getBottles() {
        return bottles;
    }

    public float getProgress() {
        return progress;
    }

    /** Most bottles a cask holds: {@code aleCaskCapacity} buckets' worth. */
    public static int capacity() {
        return Math.max(1, Config.ALE_CASK_CAPACITY.get()) * BOTTLES_PER_BUCKET;
    }

    public static int fermentTime() {
        return Math.max(1, Config.ALE_FERMENT_TIME.get());
    }

    public static int agingTime() {
        return Math.max(1, Config.ALE_AGING_TIME.get());
    }

    /** Whether a bucket of wort can go in: the cask is empty, or still fermenting, and has room. */
    public boolean canTakeWort() {
        return (stage == AleCaskBlock.Stage.EMPTY || stage == AleCaskBlock.Stage.FERMENTING) && bottles + BOTTLES_PER_BUCKET <= capacity();
    }

    /** Pours in a bucket of wort, if it can: true if it did. */
    public boolean addWort() {
        if (!canTakeWort()) {
            return false;
        }
        if (stage == AleCaskBlock.Stage.EMPTY) {
            progress = 0;
        }
        stage = AleCaskBlock.Stage.FERMENTING;
        bottles += BOTTLES_PER_BUCKET;
        changed();
        return true;
    }

    /**
     * Draws off a bottle of Ale (or Aged Ale), if it's ready: the bottle, or empty if there's none to draw yet. The caller
     * supplies the glass bottle.
     */
    public ItemStack drawOff() {
        if (bottles <= 0 || (stage != AleCaskBlock.Stage.ALE && stage != AleCaskBlock.Stage.AGED)) {
            return ItemStack.EMPTY;
        }
        ItemStack ale = new ItemStack(stage == AleCaskBlock.Stage.AGED ? Brewing.AGED_ALE.get() : Brewing.ALE.get());
        if (--bottles <= 0) {
            bottles = 0;
            stage = AleCaskBlock.Stage.EMPTY;
            progress = 0;
        }
        changed();
        return ale;
    }

    // --- Fermenting and ageing

    /** Whether it's dark enough here to count as a cellar. Daylight always counts as bright. */
    public boolean inCellar() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.CASK_CELLAR_MAX_LIGHT.get();
    }

    /** Whether the cask stands in a working root cellar. */
    public boolean inRootCellar() {
        return level != null && RootCellars.isInCellar(level, worldPosition);
    }

    /** How many times as fast it ferments and ages here: twice in the dark, and faster again in a root cellar. */
    public double speed() {
        return level == null ? 1.0 : (inCellar() ? 2 : 1) * RootCellars.agingSpeed(level, worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AleCaskBlockEntity cask) {
        if (++cask.clock >= INTERVAL) {
            cask.clock = 0;
            cask.ferment(INTERVAL);
        }
    }

    /** Lets {@code ticks} pass: wort ferments into ale, and ale ages, that long times {@link #speed}. */
    public void ferment(int ticks) {
        if (stage != AleCaskBlock.Stage.FERMENTING && stage != AleCaskBlock.Stage.ALE) {
            return;
        }
        progress += (float) (ticks * speed());
        int needed = stage == AleCaskBlock.Stage.FERMENTING ? fermentTime() : agingTime();
        if (progress >= needed) {
            stage = stage == AleCaskBlock.Stage.FERMENTING ? AleCaskBlock.Stage.ALE : AleCaskBlock.Stage.AGED;
            progress = 0;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 0.6F);
                serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9,
                        worldPosition.getZ() + 0.5, 6, 0.2, 0.02, 0.2, 0.0);
            }
        }
        changed();
    }

    /** How far the wort is from turning to ale (or the ale from being aged), from 0 to 1. */
    public float fraction() {
        return switch (stage) {
            case FERMENTING -> Mth.clamp(progress / fermentTime(), 0.0F, 1.0F);
            case ALE -> Mth.clamp(progress / agingTime(), 0.0F, 1.0F);
            case AGED -> 1.0F;
            default -> 0.0F;
        };
    }

    public CaskContents contents() {
        return stage == AleCaskBlock.Stage.EMPTY ? CaskContents.EMPTY : new CaskContents(stage, bottles, progress);
    }

    private void load(CaskContents contents) {
        stage = contents.isEmpty() ? AleCaskBlock.Stage.EMPTY : contents.stage();
        bottles = contents.isEmpty() ? 0 : Math.min(contents.bottles(), capacity());
        progress = contents.isEmpty() ? 0 : contents.progress();
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(AleCaskBlock.STAGE) && state.getValue(AleCaskBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(AleCaskBlock.STAGE, stage), Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Stage", stage.getSerializedName());
        tag.putInt("Bottles", bottles);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        AleCaskBlock.Stage loaded = AleCaskBlock.Stage.EMPTY;
        for (AleCaskBlock.Stage candidate : AleCaskBlock.Stage.values()) {
            if (candidate.getSerializedName().equals(tag.getString("Stage"))) {
                loaded = candidate;
            }
        }
        load(new CaskContents(loaded, tag.getInt("Bottles"), tag.getFloat("Progress")));
    }

    // --- Keeping the ale in the cask's item when it's broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        load(input.getOrDefault(Brewing.CASK_CONTENTS.get(), CaskContents.EMPTY));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        CaskContents contents = contents();
        if (!contents.isEmpty()) {
            components.set(Brewing.CASK_CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Stage");
        tag.remove("Bottles");
        tag.remove("Progress");
    }
}
