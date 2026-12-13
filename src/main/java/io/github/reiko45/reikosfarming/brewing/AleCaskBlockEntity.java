package io.github.reiko45.reikosfarming.brewing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.tavern.RareYeast;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * The beer, mead or sake in an Ale Cask.
 *
 * <p>Wort poured in ferments into its beer in {@code aleFermentTime} ticks, and the beer then ages in {@code aleAgingTime}
 * more. Both go twice as fast in the dark ({@code caskCellarMaxLight}) and faster again in a root cellar
 * ({@code rootCellarAgingSpeed}). Each bucket of wort fills {@value #BOTTLES_PER_BUCKET} bottles; wort of the same kind can
 * be topped up while it's still fermenting, but not once it has turned to beer.
 *
 * <p>Wort left alone ferments with wild yeast into an ale (Ale, Wheat Beer, Porter or Stout, by the wort). Pitching Brewer's
 * Yeast into it makes it ferment {@code brewersYeastSpeed} times as fast; pitching Lager Yeast instead makes a lager (Lager,
 * Dark Lager or Black Lager), which ferments and ages only somewhere cold ({@link #isCold}). Each bucket of wort that finishes
 * fermenting leaves a yeast behind to skim off for the next batch: Lager Yeast from a lager, Brewer's Yeast from an ale.
 * Abbey or Heirloom Yeast from the Barkeep ({@link RareYeast}) goes into fermenting wort beside those, and every bottle drawn
 * off that batch, young or aged, is a quality step (or two) better.
 *
 * <p>Mead from the Fermentation Crock goes in by the bottle, already fermented, and ages into Aged Mead in
 * {@code aleAgingTime} ticks, sped up the same way. More mead can go in while it ages, but it waters the age down: the
 * cask's age is shared out over all its bottles. Rice Wine goes in by the bottle too, and settles into clear Sake as wort
 * ferments into beer, then ages into Aged Sake.
 */
public class AleCaskBlockEntity extends BlockEntity {
    public static final int BOTTLES_PER_BUCKET = 4;
    /** Most yeast of each kind left waiting to be skimmed off. */
    public static final int MAX_YEAST = 16;
    private static final int INTERVAL = 20;

    private AleCaskBlock.Stage stage = AleCaskBlock.Stage.EMPTY;
    /** Bottles of wort, beer, mead or sake in the cask. */
    private int bottles;
    /** Ticks it has fermented (or, once it's ready, aged), sped up in the dark and in a root cellar. */
    private float progress;
    /** The beer it's brewing, or mead or sake (mead is never {@link AleCaskBlock.Stage#FERMENTING}: it comes fermented). */
    private Brew brew = Brew.ALE;
    /** Whether yeast was pitched into the wort. */
    private boolean pitched;
    private int brewersYeast;
    private int lagerYeast;
    /** Quality steps the rare yeast pitched into the wort adds to each bottle drawn off: 0 for none. */
    private int yeastSteps;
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

    /** The beer, mead or sake in the cask (ale when it's empty). */
    public Brew getBrew() {
        return brew;
    }

    /** Whether the cask holds mead rather than beer or sake. */
    public boolean isMead() {
        return brew == Brew.MEAD;
    }

    /** Whether yeast was pitched into the wort in the cask. */
    public boolean isPitched() {
        return pitched;
    }

    public int getBrewersYeast() {
        return brewersYeast;
    }

    public int getLagerYeast() {
        return lagerYeast;
    }

    /** Quality steps the rare yeast pitched into this batch adds to each bottle drawn off: 0 for none. */
    public int getYeastSteps() {
        return yeastSteps;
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

    // --- Filling

    /** Whether a bucket of pale wort can go in. */
    public boolean canTakeWort() {
        return canTakeWort(Wort.PALE);
    }

    /** Whether a bucket of {@code wort} can go in: the cask is empty, or still fermenting the same wort, and has room. */
    public boolean canTakeWort(Wort wort) {
        return (stage == AleCaskBlock.Stage.EMPTY || stage == AleCaskBlock.Stage.FERMENTING && brew.wort() == wort)
                && bottles + BOTTLES_PER_BUCKET <= capacity();
    }

    /** Pours in a bucket of pale wort, if it can: true if it did. */
    public boolean addWort() {
        return addWort(Wort.PALE);
    }

    /** Pours in a bucket of {@code wort}, if it can: true if it did. It keeps any yeast already pitched. */
    public boolean addWort(Wort wort) {
        if (!canTakeWort(wort)) {
            return false;
        }
        if (stage == AleCaskBlock.Stage.EMPTY) {
            progress = 0;
            brew = Brew.ale(wort);
            pitched = false;
            yeastSteps = 0;
        }
        stage = AleCaskBlock.Stage.FERMENTING;
        bottles += BOTTLES_PER_BUCKET;
        changed();
        return true;
    }

    /** Whether a bottle of young mead can go in: the cask is empty, or holds mead that's still ageing, and has room. */
    public boolean canTakeMead() {
        return (stage == AleCaskBlock.Stage.EMPTY || stage == AleCaskBlock.Stage.ALE && brew == Brew.MEAD) && bottles + 1 <= capacity();
    }

    /**
     * Pours in a bottle of young mead, if it can: true if it did. The cask's age is shared out over the new bottle too, so
     * topping a cask up keeps it from being older than its mead is.
     */
    public boolean addMead() {
        if (!canTakeMead()) {
            return false;
        }
        progress = stage == AleCaskBlock.Stage.EMPTY ? 0 : progress * bottles / (bottles + 1);
        stage = AleCaskBlock.Stage.ALE;
        brew = Brew.MEAD;
        pitched = false;
        yeastSteps = 0;
        bottles++;
        changed();
        return true;
    }

    /** Whether a bottle of Rice Wine can go in: the cask is empty, or holds rice wine still settling, and has room. */
    public boolean canTakeRiceWine() {
        return (stage == AleCaskBlock.Stage.EMPTY || stage == AleCaskBlock.Stage.FERMENTING && brew == Brew.SAKE)
                && bottles + 1 <= capacity();
    }

    /** Pours in a bottle of Rice Wine to settle into Sake, if it can: true if it did. */
    public boolean addRiceWine() {
        if (!canTakeRiceWine()) {
            return false;
        }
        if (stage == AleCaskBlock.Stage.EMPTY) {
            progress = 0;
        }
        stage = AleCaskBlock.Stage.FERMENTING;
        brew = Brew.SAKE;
        pitched = false;
        yeastSteps = 0;
        bottles++;
        changed();
        return true;
    }

    // --- Yeast

    /** What pitching yeast into the cask did. */
    public enum Pitch {
        /** The yeast went in. */
        PITCHED,
        /** There's no wort fermenting to pitch it into. */
        NOT_FERMENTING,
        /** It holds mead or sake, which need no yeast. */
        NOT_WORT,
        /** Yeast was pitched into this wort already. */
        ALREADY,
        /** Lager Yeast into wheat wort: there's no wheat lager. */
        NO_LAGER
    }

    /**
     * Pitches a yeast into the wort: Brewer's Yeast makes it ferment faster, Lager Yeast makes it a lager. The caller takes the
     * yeast from the player when it {@link Pitch#PITCHED went in}.
     */
    public Pitch pitch(boolean lager) {
        if (stage != AleCaskBlock.Stage.FERMENTING || bottles <= 0) {
            return Pitch.NOT_FERMENTING;
        }
        if (!brew.isBeer()) {
            return Pitch.NOT_WORT;
        }
        if (pitched) {
            return Pitch.ALREADY;
        }
        if (lager) {
            Brew lagered = brew.lagered();
            if (lagered == null) {
                return Pitch.NO_LAGER;
            }
            brew = lagered;
        }
        pitched = true;
        changed();
        return Pitch.PITCHED;
    }

    /**
     * Pitches a rare yeast into the wort, beside any Brewer's or Lager Yeast: every bottle drawn off this batch will be
     * {@link RareYeast#steps} better. The caller takes the yeast from the player when it {@link RareYeast.Pitch#PITCHED went in}.
     */
    public RareYeast.Pitch pitchRareYeast(RareYeast yeast) {
        if (stage != AleCaskBlock.Stage.FERMENTING || bottles <= 0 || !brew.isBeer()) {
            return RareYeast.Pitch.NOTHING_FERMENTING;
        }
        if (!yeast.suitsWort()) {
            return RareYeast.Pitch.WRONG_BATCH;
        }
        if (yeastSteps > 0) {
            return RareYeast.Pitch.ALREADY;
        }
        yeastSteps = yeast.steps();
        changed();
        return RareYeast.Pitch.PITCHED;
    }

    /** Skims off the yeast waiting in the cask: Brewer's Yeast, then Lager Yeast. Empty if there's none. */
    public List<ItemStack> skimYeast() {
        List<ItemStack> skimmed = new ArrayList<>();
        if (brewersYeast > 0) {
            skimmed.add(new ItemStack(Brewing.BREWERS_YEAST.get(), brewersYeast));
        }
        if (lagerYeast > 0) {
            skimmed.add(new ItemStack(Brewing.LAGER_YEAST.get(), lagerYeast));
        }
        if (!skimmed.isEmpty()) {
            brewersYeast = 0;
            lagerYeast = 0;
            changed();
        }
        return skimmed;
    }

    // --- Drawing off

    /**
     * Draws off a bottle of what's in the cask, young or aged, if it's ready: the bottle, or empty if there's none to draw yet.
     * The caller supplies the glass bottle.
     */
    public ItemStack drawOff() {
        if (bottles <= 0 || (stage != AleCaskBlock.Stage.ALE && stage != AleCaskBlock.Stage.AGED)) {
            return ItemStack.EMPTY;
        }
        ItemStack drawn = new ItemStack(stage == AleCaskBlock.Stage.AGED ? brew.aged() : brew.young());
        drawn = DrinkQuality.withQuality(drawn, DrinkQuality.ofLevel(yeastSteps));
        if (--bottles <= 0) {
            bottles = 0;
            stage = AleCaskBlock.Stage.EMPTY;
            progress = 0;
            brew = Brew.ALE;
            pitched = false;
            yeastSteps = 0;
        }
        changed();
        return drawn;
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

    /**
     * Whether it's cold enough here for lager: in a root cellar, in a biome cold enough to snow, or with ice or snow (anything
     * in {@link Brewing#LAGER_CHILLERS}, an Ice Box too) right beside, above or below the cask.
     */
    public boolean isCold() {
        if (level == null) {
            return false;
        }
        if (inRootCellar() || level.getBiome(worldPosition).value().coldEnoughToSnow(worldPosition)) {
            return true;
        }
        for (Direction side : Direction.values()) {
            BlockPos next = worldPosition.relative(side);
            if (level.isLoaded(next) && level.getBlockState(next).is(Brewing.LAGER_CHILLERS)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a lager here is waiting for the cold before it does anything. */
    public boolean tooWarm() {
        return brew.isLager() && Config.LAGER_NEEDS_COLD.get() && !isCold();
    }

    /** How many times as fast it ferments and ages here: twice in the dark, and faster again in a root cellar. */
    public double speed() {
        return level == null ? 1.0 : (inCellar() ? 2 : 1) * RootCellars.agingSpeed(level, worldPosition);
    }

    /** How many times as fast the yeast makes it ferment: Brewer's Yeast speeds up an ale. */
    public double yeastSpeed() {
        return stage == AleCaskBlock.Stage.FERMENTING && pitched && brew.isBeer() && !brew.isLager()
                ? Config.BREWERS_YEAST_SPEED.get() : 1.0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AleCaskBlockEntity cask) {
        if (++cask.clock >= INTERVAL) {
            cask.clock = 0;
            cask.ferment(INTERVAL);
        }
    }

    /**
     * Lets {@code ticks} pass: wort ferments into beer (or rice wine settles into sake), and the beer, mead or sake ages, that
     * long times {@link #speed} (and {@link #yeastSpeed}). A lager does nothing while it's {@link #tooWarm too warm}.
     */
    public void ferment(int ticks) {
        if (stage != AleCaskBlock.Stage.FERMENTING && stage != AleCaskBlock.Stage.ALE) {
            syncState();
            return;
        }
        if (tooWarm()) {
            syncState();
            return;
        }
        progress += (float) (ticks * speed() * yeastSpeed());
        int needed = stage == AleCaskBlock.Stage.FERMENTING ? fermentTime() : agingTime();
        if (progress >= needed) {
            if (stage == AleCaskBlock.Stage.FERMENTING && brew.isBeer()) {
                leaveYeast();
            }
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

    /** A finished batch of wort leaves a yeast per bucket: Lager Yeast from a lager, Brewer's Yeast from an ale. */
    private void leaveYeast() {
        int buckets = Math.max(1, bottles / BOTTLES_PER_BUCKET);
        if (brew.isLager()) {
            lagerYeast = Math.min(MAX_YEAST, lagerYeast + buckets);
        } else {
            brewersYeast = Math.min(MAX_YEAST, brewersYeast + buckets);
        }
    }

    /** How far the wort is from turning to beer (or the beer from being aged), from 0 to 1. */
    public float fraction() {
        return switch (stage) {
            case FERMENTING -> Mth.clamp(progress / fermentTime(), 0.0F, 1.0F);
            case ALE -> Mth.clamp(progress / agingTime(), 0.0F, 1.0F);
            case AGED -> 1.0F;
            default -> 0.0F;
        };
    }

    public CaskContents contents() {
        CaskContents contents = new CaskContents(stage, bottles, progress, brew, pitched, brewersYeast, lagerYeast, yeastSteps);
        return contents.isEmpty() ? CaskContents.EMPTY : contents;
    }

    private void load(CaskContents contents) {
        boolean dry = contents.isDry();
        stage = dry ? AleCaskBlock.Stage.EMPTY : contents.stage();
        bottles = dry ? 0 : Math.min(contents.bottles(), capacity());
        progress = dry ? 0 : contents.progress();
        brew = dry ? Brew.ALE : contents.brew();
        if (brew == Brew.MEAD && stage == AleCaskBlock.Stage.FERMENTING) {
            brew = Brew.ALE; // mead never ferments in the cask
        }
        pitched = !dry && contents.pitched();
        brewersYeast = Mth.clamp(contents.brewersYeast(), 0, MAX_YEAST);
        lagerYeast = Mth.clamp(contents.lagerYeast(), 0, MAX_YEAST);
        yeastSteps = dry ? 0 : Mth.clamp(contents.yeastSteps(), 0, 2);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        syncState();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    /** Shows the stage and brew on the cask head (casks from before there were brews may still show ale). */
    private void syncState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(AleCaskBlock.STAGE) && (state.getValue(AleCaskBlock.STAGE) != stage || state.getValue(AleCaskBlock.BREW) != brew)) {
            level.setBlock(worldPosition, state.setValue(AleCaskBlock.STAGE, stage).setValue(AleCaskBlock.BREW, brew), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Stage", stage.getSerializedName());
        tag.putInt("Bottles", bottles);
        tag.putFloat("Progress", progress);
        tag.putBoolean("Mead", brew == Brew.MEAD);
        tag.putString("Brew", brew.getSerializedName());
        tag.putBoolean("Pitched", pitched);
        tag.putInt("BrewersYeast", brewersYeast);
        tag.putInt("LagerYeast", lagerYeast);
        tag.putInt("RareYeastSteps", yeastSteps);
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
        // Casks saved before there were other brews say only whether they hold mead.
        Brew loadedBrew = tag.getBoolean("Mead") ? Brew.MEAD : Brew.ALE;
        for (Brew candidate : Brew.values()) {
            if (candidate.getSerializedName().equals(tag.getString("Brew"))) {
                loadedBrew = candidate;
            }
        }
        load(new CaskContents(loaded, tag.getInt("Bottles"), tag.getFloat("Progress"), loadedBrew, tag.getBoolean("Pitched"),
                tag.getInt("BrewersYeast"), tag.getInt("LagerYeast"), tag.getInt("RareYeastSteps")));
    }

    // --- Keeping the brew in the cask's item when it's broken and placed again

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
        tag.remove("Mead");
        tag.remove("Brew");
        tag.remove("Pitched");
        tag.remove("BrewersYeast");
        tag.remove("LagerYeast");
        tag.remove("RareYeastSteps");
    }
}
