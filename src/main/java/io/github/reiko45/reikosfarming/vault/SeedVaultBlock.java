package io.github.reiko45.reikosfarming.vault;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A wooden cabinet of little labelled drawers that stores seeds, lots of every kind.
 *
 * <ul>
 *   <li>Right-click to open it. The screen lists every seed inside by name, sorted and grouped by
 *       where it comes from (hybrids, Minecraft, HarvestCraft and so on), with a search box.</li>
 *   <li>Shift-click seeds in your inventory, or press "Store all", to put them in.</li>
 *   <li>Hoppers and pipes can fill and empty it. Broken, it keeps its seeds, like a shulker box.</li>
 * </ul>
 */
public class SeedVaultBlock extends BaseEntityBlock {
    public static final MapCodec<SeedVaultBlock> CODEC = simpleCodec(SeedVaultBlock::new);
    /** The drawers face the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public SeedVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SeedVaultBlockEntity(pos, state);
    }

    /** Right-click, with or without something in hand, opens the vault. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SeedVaultBlockEntity vault)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new SeedVaultMenu(id, inventory, vault),
                    state.getBlock().getName()), pos);
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.6F,
                    0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SeedVaultContents contents = stack.getOrDefault(SeedVaults.CONTENTS.get(), SeedVaultContents.EMPTY);
        if (!contents.isEmpty()) {
            tooltip.add(Component.translatable("block.reikosfarming.seed_vault.holds",
                    SeedVaultMenu.formatCount(contents.total()), contents.kinds()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("block.reikosfarming.seed_vault.hint").withStyle(ChatFormatting.GRAY));
    }
}
