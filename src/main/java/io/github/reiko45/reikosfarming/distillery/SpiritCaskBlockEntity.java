package io.github.reiko45.reikosfarming.distillery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.Objects;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The spirit in a Spirit Cask: one kind at a time, up to {@code spiritCaskCapacity} bottles. A young spirit (one in data
 * map {@link Distilling#AGES_INTO}) ages into what that map says in {@code spiritAgingTime} ticks, twice as fast in the
 * dark ({@code caskCellarMaxLight}) and faster again in a root cellar ({@code rootCellarAgingSpeed}), and faster or slower
 * for the cask's {@link CaskWood wood}. More of the same young spirit can go in while it ages, but it waters the age down:
 * the cask's age is shared out over all its bottles.
 *
 * <p>Once it has aged, the spirit carries the cask's wood as its finish, and every bottle drawn off has it. Madeira (and
 * anything else in {@link CaskWoods#AGES_WARM}) only ages while the cask is {@link CaskWoods#isWarm warm}.
 */
public class SpiritCaskBlockEntity extends BlockEntity {
    private static final int INTERVAL = 20;

    /** The spirit in the cask, air when it's empty. */
    private Item spirit = Items.AIR;
    private int bottles;
    /** Ticks it has aged, sped up in the dark and in a root cellar. */
    private float progress;
    /**
     * The quality of the bottles in it, added up: 1 for each silver bottle and 2 for each gold one. Each bottle drawn off gets
     * the average (rounded down), so a cask keeps what went in.
     */
    private int qualityPoints;
    /** The wood the spirit took its finish from: this cask's once it has aged here, or what was poured in. Null for none. */
    @Nullable
    private CaskWood finish;
    private int clock;

    public SpiritCaskBlockEntity(BlockPos pos, BlockState state) {
        super(Distilling.SPIRIT_CASK_BLOCK_ENTITY.get(), pos, state);
    }

    public Item getSpirit() {
        return spirit;
    }

    public int getBottles() {
        return bottles;
    }

    public float getProgress() {
        return progress;
    }

    /** The quality of the next bottle drawn off: the average of what went in, rounded down. Null for plain. */
    @Nullable
    public Quality getQuality() {
        return bottles <= 0 ? null : DrinkQuality.ofLevel(qualityPoints / bottles);
    }

    /** The finish the next bottle drawn off has: the wood it aged in. Null if it hasn't aged (or was mixed). */
    @Nullable
    public CaskWood getFinish() {
        return bottles <= 0 ? null : finish;
    }

    /** The wood this cask is coopered from. */
    public CaskWood wood() {
        return getBlockState().getBlock() instanceof SpiritCaskBlock cask ? cask.wood() : CaskWood.OAK;
    }

    /** Most bottles a cask holds. */
    public static int capacity() {
        return Math.max(1, Config.SPIRIT_CASK_CAPACITY.get());
    }

    public static int agingTime() {
        return Math.max(1, Config.SPIRIT_AGING_TIME.get());
    }

    /** Empty, a young spirit ageing, or a spirit that's done ageing. */
    public SpiritCaskBlock.Stage getStage() {
        if (bottles <= 0 || spirit == Items.AIR) {
            return SpiritCaskBlock.Stage.EMPTY;
        }
        return Distilling.agesInto(spirit) != null ? SpiritCaskBlock.Stage.AGEING : SpiritCaskBlock.Stage.AGED;
    }

    /** Why a bottle can't go in, or {@link Refusal#NONE} if it can. */
    public Refusal refusal(ItemStack bottle) {
        if (!Distilling.ages(bottle)) {
            return Refusal.NOT_YOUNG;
        }
        if (bottles > 0 && bottle.getItem() != spirit) {
            return Refusal.OTHER_SPIRIT;
        }
        return bottles + 1 > capacity() ? Refusal.FULL : Refusal.NONE;
    }

    /** Why a bottle of spirit can't go into a cask. */
    public enum Refusal {
        NONE,
        /** It isn't a young spirit that ages. */
        NOT_YOUNG,
        /** There's another spirit (or this one, aged) in the cask. */
        OTHER_SPIRIT,
        /** The cask is full. */
        FULL
    }

    /**
     * Pours in a bottle of young spirit, if it can: true if it did. The cask's age is shared out over the new bottle too, so
     * topping a cask up keeps it from being older than its spirit is.
     */
    public boolean addSpirit(ItemStack bottle) {
        if (refusal(bottle) != Refusal.NONE) {
            return false;
        }
        progress = bottles <= 0 ? 0 : progress * bottles / (bottles + 1);
        qualityPoints = (bottles <= 0 ? 0 : qualityPoints) + DrinkQuality.level(bottle);
        // A bottle keeps its finish in an empty cask; bottles of different finishes mix into none.
        CaskWood poured = CaskWoods.finishOf(bottle);
        finish = bottles <= 0 || Objects.equals(finish, poured) ? poured : null;
        spirit = bottle.getItem();
        bottles++;
        changed();
        return true;
    }

    /** Draws off a bottle of what's in the cask, young or aged: the bottle, or empty if it's empty. The caller supplies the glass. */
    public ItemStack drawOff() {
        if (bottles <= 0 || spirit == Items.AIR) {
            return ItemStack.EMPTY;
        }
        Quality quality = getQuality();
        ItemStack drawn = CaskWoods.withFinish(DrinkQuality.withQuality(new ItemStack(spirit), quality), finish);
        qualityPoints = Math.max(0, qualityPoints - DrinkQuality.level(quality));
        if (--bottles <= 0) {
            empty();
        }
        changed();
        return drawn;
    }

    private void empty() {
        bottles = 0;
        spirit = Items.AIR;
        progress = 0;
        qualityPoints = 0;
        finish = null;
    }

    // --- Ageing

    /** Whether it's dark enough here to count as a cellar. Daylight always counts as bright. */
    public boolean inCellar() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.CASK_CELLAR_MAX_LIGHT.get();
    }

    /** Whether the cask stands in a working root cellar. */
    public boolean inRootCellar() {
        return level != null && RootCellars.isInCellar(level, worldPosition);
    }

    /** How many times as fast it ages here: twice in the dark, faster again in a root cellar, and as fast as its wood ages. */
    public double speed() {
        return level == null ? 1.0 : (inCellar() ? 2 : 1) * RootCellars.agingSpeed(level, worldPosition) * wood().speed();
    }

    /** Whether what's in it only ages somewhere warm (Madeira), and the cask isn't. */
    public boolean tooCool() {
        return level != null && bottles > 0 && CaskWoods.agesWarm(new ItemStack(spirit)) && !CaskWoods.isWarm(level, worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritCaskBlockEntity cask) {
        if (++cask.clock >= INTERVAL) {
            cask.clock = 0;
            cask.age(INTERVAL);
        }
    }

    /** Lets {@code ticks} pass: a young spirit ages that long times {@link #speed}, and turns once it has had its time. */
    public void age(int ticks) {
        Item next = getStage() == SpiritCaskBlock.Stage.AGEING ? Distilling.agesInto(spirit) : null;
        if (next == null || tooCool()) {
            return;
        }
        progress += (float) (ticks * speed());
        if (progress >= agingTime()) {
            spirit = next;
            progress = 0;
            finish = wood();
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 0.5F);
                serverLevel.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9,
                        worldPosition.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0.0);
            }
        }
        changed();
    }

    /** How far the spirit is from being aged, from 0 to 1. */
    public float fraction() {
        return switch (getStage()) {
            case AGEING -> Mth.clamp(progress / agingTime(), 0.0F, 1.0F);
            case AGED -> 1.0F;
            default -> 0.0F;
        };
    }

    public SpiritContents contents() {
        return getStage() == SpiritCaskBlock.Stage.EMPTY ? SpiritContents.EMPTY : new SpiritContents(spirit, bottles, progress, qualityPoints,
                Optional.ofNullable(finish));
    }

    private void load(SpiritContents contents) {
        if (contents.isEmpty()) {
            empty();
            return;
        }
        spirit = contents.spirit();
        bottles = Math.min(contents.bottles(), capacity());
        progress = contents.progress();
        qualityPoints = Math.min(contents.quality(), bottles * DrinkQuality.level(Quality.GOLD));
        finish = contents.finish().orElse(null);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        SpiritCaskBlock.Stage stage = getStage();
        if (state.hasProperty(SpiritCaskBlock.STAGE) && state.getValue(SpiritCaskBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(SpiritCaskBlock.STAGE, stage), Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (spirit != Items.AIR && bottles > 0) {
            tag.putString("Spirit", BuiltInRegistries.ITEM.getKey(spirit).toString());
            tag.putInt("Bottles", bottles);
            tag.putFloat("Progress", progress);
            tag.putInt("Quality", qualityPoints);
            if (finish != null) {
                tag.putString("Finish", finish.getSerializedName());
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Spirit"));
        Item loaded = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        load(new SpiritContents(loaded, tag.getInt("Bottles"), tag.getFloat("Progress"), tag.getInt("Quality"),
                Optional.ofNullable(CaskWood.CODEC.byName(tag.getString("Finish")))));
    }

    // --- Keeping the spirit in the cask's item when it's broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        load(input.getOrDefault(Distilling.SPIRIT_CONTENTS.get(), SpiritContents.EMPTY));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        SpiritContents contents = contents();
        if (!contents.isEmpty()) {
            components.set(Distilling.SPIRIT_CONTENTS.get(), contents);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Spirit");
        tag.remove("Bottles");
        tag.remove("Progress");
        tag.remove("Quality");
        tag.remove("Finish");
    }
}
