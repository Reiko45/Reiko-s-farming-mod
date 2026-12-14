package io.github.reiko45.reikosfarming.worldbread;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The four spots of one tier of a Bamboo Steamer. It steams while it sits on a cauldron of water over something hot and lit (see
 * {@link WorldBreads#STEAMER_HEAT_SOURCES}), or on other steamers that do, up to {@link #MAX_TIERS} high. Every
 * {@code steamerWaterUse} things steamed boil a level of the cauldron's water away.
 */
public class SteamerBlockEntity extends CookSpotsBlockEntity<SteamingRecipe> {
    /** How many steamers stack on one pot and still steam. */
    public static final int MAX_TIERS = 3;

    /** Things steamed since the last level of water boiled away. */
    private int steamed;

    public SteamerBlockEntity(BlockPos pos, BlockState state) {
        super(WorldBreads.BAMBOO_STEAMER_BLOCK_ENTITY.get(), pos, state, WorldBreads.STEAMING_TYPE.get());
    }

    @Override
    public boolean isWorking() {
        return level != null && steamSource(level, worldPosition) != null;
    }

    @Override
    protected void showWorking(boolean working) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(SteamerBlock.STEAMING) && state.getValue(SteamerBlock.STEAMING) != working) {
            level.setBlock(worldPosition, state.setValue(SteamerBlock.STEAMING, working), Block.UPDATE_ALL);
        }
    }

    /** Steaming boils the pot's water away, a level every {@code steamerWaterUse} things. */
    @Override
    protected void onCooked(int count) {
        int perLevel = waterUse();
        if (level == null || perLevel <= 0) {
            return;
        }
        steamed += count;
        BlockPos pot = steamSource(level, worldPosition);
        while (steamed >= perLevel && pot != null) {
            steamed -= perLevel;
            BlockState water = level.getBlockState(pot);
            if (water.is(Blocks.WATER_CAULDRON)) {
                LayeredCauldronBlock.lowerFillLevel(water, level, pot);
            }
            pot = steamSource(level, worldPosition);
        }
        setChanged();
    }

    /** Things a level of a cauldron's water steams, or 0 if steaming never uses any. */
    public static int waterUse() {
        return Config.SPEC.isLoaded() ? Config.STEAMER_WATER_USE.get() : Config.STEAMER_WATER_USE.getDefault();
    }

    /**
     * Where the steam for a steamer at {@code pos} comes from: the cauldron of water under it (or under the steamers it stands
     * on, at most {@link #MAX_TIERS} in all), if something hot and lit is right below that. Nothing if there is no steam.
     */
    @Nullable
    public static BlockPos steamSource(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        int tiers = 1;
        while (level.getBlockState(below).is(WorldBreads.BAMBOO_STEAMER.get())) {
            if (++tiers > MAX_TIERS) {
                return null;
            }
            below = below.below();
        }
        if (!level.getBlockState(below).is(Blocks.WATER_CAULDRON)) {
            return null;
        }
        BlockState fire = level.getBlockState(below.below());
        boolean lit = fire.is(WorldBreads.STEAMER_HEAT_SOURCES)
                && (!fire.hasProperty(BlockStateProperties.LIT) || fire.getValue(BlockStateProperties.LIT));
        return lit ? below : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Steamed", steamed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        steamed = Math.max(0, tag.getInt("Steamed"));
    }
}
