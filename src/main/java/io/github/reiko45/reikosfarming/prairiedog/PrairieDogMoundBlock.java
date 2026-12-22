package io.github.reiko45.reikosfarming.prairiedog;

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

/** A Prairie Dog Mound: a crater of packed earth round a hole, one door of a prairie dog town. See {@link PrairieDogMoundBlockEntity}. */
public class PrairieDogMoundBlock extends DenBlock {
    public static final MapCodec<PrairieDogMoundBlock> CODEC = simpleCodec(PrairieDogMoundBlock::new);
    /** How high the rim of the crater is, in sixteenths of a block. */
    public static final int TOP = 5;
    private static final VoxelShape SHAPE = Shapes.or(box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0), box(2.0, 0.0, 2.0, 14.0, TOP, 14.0));

    public PrairieDogMoundBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PrairieDogMoundBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrairieDogMoundBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, PrairieDogs.MOUND_BLOCK_ENTITY.get(), PrairieDogMoundBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        List<PrairieDogMoundBlockEntity> town = PrairieDogs.townAt(level, den.getBlockPos());
        int people = town.stream().mapToInt(DenBlockEntity::residentCount).sum();
        if (people == 0) {
            return Component.translatable("block.reikosfarming.prairie_dog_mound.empty");
        }
        return Component.translatable(town.size() > 1 ? "block.reikosfarming.prairie_dog_mound.town" : "block.reikosfarming.prairie_dog_mound.lived_in",
                den.residentCount(), den.insideCount(), people, town.size());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.prairie_dog_mound.hint").withStyle(ChatFormatting.GRAY));
    }
}
