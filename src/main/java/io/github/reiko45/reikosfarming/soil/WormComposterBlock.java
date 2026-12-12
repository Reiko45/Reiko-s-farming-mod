package io.github.reiko45.reikosfarming.soil;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Worm Composter: a wooden bin of bedding where Earthworms turn crops and plant scraps into
 * Vermicompost (see {@link WormComposterBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with Earthworms to put one in, and with crops or scraps (anything a composter
 *       takes) to feed them.</li>
 *   <li>Right-click with an empty hand to take out the Vermicompost, or to see how it's doing.
 *       Sneak to take a worm out instead, to start another bin.</li>
 *   <li>Hoppers put worms and scraps in, and take Vermicompost out of the bottom. Comparators read
 *       how much Vermicompost is waiting.</li>
 * </ul>
 */
public class WormComposterBlock extends BaseEntityBlock {
    public static final MapCodec<WormComposterBlock> CODEC = simpleCodec(WormComposterBlock::new);
    /** How full of scraps it looks: 0 (just bedding) to 3. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 3);
    /** Whether Vermicompost is waiting to be taken out: the top looks dark and crumbly. */
    public static final BooleanProperty READY = BooleanProperty.create("ready");
    /** Whether it has worms in it: you can see them wriggling in the top. */
    public static final BooleanProperty WORMS = BooleanProperty.create("worms");
    /** Height of the bedding's top, in pixels, at each fill level. */
    public static final int[] CONTENTS_HEIGHT = {5, 8, 11, 14};

    private static final VoxelShape[] SHAPES = new VoxelShape[CONTENTS_HEIGHT.length];

    static {
        for (int fill = 0; fill < CONTENTS_HEIGHT.length; fill++) {
            SHAPES[fill] = Shapes.join(Shapes.block(), Block.box(2.0, CONTENTS_HEIGHT[fill], 2.0, 14.0, 16.0, 14.0), BooleanOp.ONLY_FIRST);
        }
    }

    public WormComposterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0).setValue(READY, false).setValue(WORMS, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL, READY, WORMS);
    }

    /** The state that shows these contents. */
    public static BlockState showing(BlockState state, int worms, int scraps, int vermicompost) {
        int fill = scraps <= 0 ? 0 : 1 + (scraps - 1) * 3 / WormComposterBlockEntity.MAX_SCRAPS;
        return state.setValue(FILL, Math.min(3, fill)).setValue(READY, vermicompost > 0).setValue(WORMS, worms > 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.worm_composter.hint").withStyle(ChatFormatting.GRAY));
    }

    // --- Shape: an open bin, like the composter

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FILL)];
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // --- The worms

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WormComposterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Soils.WORM_COMPOSTER_BLOCK_ENTITY.get(), WormComposterBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WormComposterBlockEntity composter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Soils.EARTHWORM.get())) {
            if (!level.isClientSide()) {
                if (composter.addWorms(1) > 0) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.worm_composter.full_of_worms"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (WormComposterBlockEntity.scrapValue(stack) > 0) {
            if (!level.isClientSide()) {
                if (composter.addScraps(stack)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 0.9F);
                    ((ServerLevel) level).sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                            6, 0.3, 0.1, 0.3, 0.0);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.worm_composter.full_of_scraps"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WormComposterBlockEntity composter)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            // Sneaking: take a worm out, to start another bin with.
            if (composter.takeWorm()) {
                give(player, new ItemStack(Soils.EARTHWORM.get()));
                level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
        } else if (composter.getVermicompost() > 0) {
            Block.popResourceFromFace(level, pos, Direction.UP, composter.takeVermicompost(WormComposterBlockEntity.MAX_VERMICOMPOST));
            level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        player.displayClientMessage(status(level, composter), true);
        return InteractionResult.CONSUME;
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** What's in the composter and what the worms are doing, shown above the hotbar. */
    public static Component status(Level level, WormComposterBlockEntity composter) {
        Component contents = Component.translatable("block.reikosfarming.worm_composter.contents", composter.getWorms(),
                composter.getScraps(), WormComposterBlockEntity.MAX_SCRAPS, composter.getVermicompost());
        Component doing;
        if (composter.isWorking()) {
            doing = Component.translatable("block.reikosfarming.worm_composter.working",
                    StringUtil.formatTickDuration(composter.ticksToNext(), level.tickRateManager().tickrate()));
        } else if (composter.getWorms() == 0) {
            doing = Component.translatable("block.reikosfarming.worm_composter.needs_worms");
        } else if (composter.getVermicompost() >= WormComposterBlockEntity.MAX_VERMICOMPOST) {
            doing = Component.translatable("block.reikosfarming.worm_composter.full");
        } else {
            doing = Component.translatable("block.reikosfarming.worm_composter.needs_scraps");
        }
        return Component.translatable("block.reikosfarming.worm_composter.status", contents, doing);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WormComposterBlockEntity composter) {
            // The worms and Vermicompost come out; the half-eaten scraps are lost.
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Soils.EARTHWORM.get(), composter.getWorms()));
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                    new ItemStack(Soils.VERMICOMPOST.get(), composter.getVermicompost()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Now and then the worms stir the top of a working bin. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WORMS) || state.getValue(FILL) == 0 || random.nextInt(4) != 0) {
            return;
        }
        double top = pos.getY() + CONTENTS_HEIGHT[state.getValue(FILL)] / 16.0 + 0.02;
        level.addParticle(ParticleTypes.COMPOSTER, pos.getX() + 0.2 + random.nextDouble() * 0.6, top,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.0, 0.0);
    }

    // --- Comparators read how much Vermicompost is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WormComposterBlockEntity composter) || composter.getVermicompost() <= 0) {
            return 0;
        }
        return 1 + (composter.getVermicompost() - 1) * 14 / (WormComposterBlockEntity.MAX_VERMICOMPOST - 1);
    }
}
