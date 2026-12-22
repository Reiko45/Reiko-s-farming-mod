package io.github.reiko45.reikosfarming.reptile;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.DenBlock;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Rock Pile: a heap of field stones with gaps for lizards and garden snakes to live in, and a flat one on top to bask on. Set it
 * in the sun by the crops or the stores. See {@link RockPileBlockEntity}.
 */
public class RockPileBlock extends DenBlock {
    public static final MapCodec<RockPileBlock> CODEC = simpleCodec(RockPileBlock::new);
    /** How high the flat stone on top is, in sixteenths of a block. */
    public static final int TOP = 9;
    private static final VoxelShape SHAPE = Shapes.or(box(1.0, 0.0, 1.0, 15.0, 5.0, 15.0), box(3.0, 5.0, 3.0, 13.0, TOP, 13.0));

    public RockPileBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<RockPileBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RockPileBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Reptiles.ROCK_PILE_BLOCK_ENTITY.get(), RockPileBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (!(den instanceof RockPileBlockEntity pile)) {
            return Component.empty();
        }
        if (pile.residentCount() == 0) {
            BlockPos pos = pile.getBlockPos();
            return Component.translatable(level.getBiome(pos).value().coldEnoughToSnow(pos) ? "block.reikosfarming.rock_pile.cold"
                    : !level.canSeeSky(pos.above()) ? "block.reikosfarming.rock_pile.shaded" : "block.reikosfarming.rock_pile.empty");
        }
        return Component.translatable("block.reikosfarming.rock_pile.lived_in", pile.residentCount(Reptiles.LIZARD.get()),
                pile.residentCount(Reptiles.GARDEN_SNAKE.get()), pile.bugsEaten(), pile.miceCaught());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.rock_pile.hint").withStyle(ChatFormatting.GRAY));
    }
}
