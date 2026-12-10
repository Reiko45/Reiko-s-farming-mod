package io.github.reiko45.reikosfarming.fertilizer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Farmland with Growth, Quality or Yield Fertilizer worked into it, for a few more harvests.
 *
 * <p>It is ordinary farmland in every other way (it extends the vanilla farmland block): it gets
 * wet near water, dries out, turns back to dirt when trampled or left dry and empty, and every crop
 * that grows on farmland grows on it. Each ripe harvest of the crop on top uses up one of its
 * {@link #HARVESTS}; after the last, it turns back into plain farmland. The specks on top show
 * which fertilizer it has. Right-click it with an empty hand to see how many harvests are left.
 */
public class FertilizedFarmlandBlock extends FarmBlock {
    public static final MapCodec<FertilizedFarmlandBlock> CODEC = simpleCodec(FertilizedFarmlandBlock::new);
    /** Most harvests a fertilizer can last (the {@code fertilizerHarvests} config goes up to this). */
    public static final int MAX_HARVESTS = 5;
    public static final EnumProperty<FertilizerType> FERTILIZER = EnumProperty.create("fertilizer", FertilizerType.class);
    /** Harvests left before the fertilizer is used up. */
    public static final IntegerProperty HARVESTS = IntegerProperty.create("harvests", 1, MAX_HARVESTS);

    public FertilizedFarmlandBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FERTILIZER, FertilizerType.GROWTH).setValue(HARVESTS, 1));
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<FarmBlock> codec() {
        return (MapCodec<FarmBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FERTILIZER, HARVESTS);
    }

    /** Picking it in creative gives plain farmland: the fertilizer is not something to place. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.FARMLAND);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.fertilized_farmland.status",
                    Component.translatable(state.getValue(FERTILIZER).itemKey()), state.getValue(HARVESTS)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
