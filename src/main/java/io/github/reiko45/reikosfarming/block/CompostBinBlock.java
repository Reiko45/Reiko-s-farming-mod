package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * A bin that turns crop scraps into Fertilizer. It works like the vanilla composter: each item has
 * a chance to raise the compost a level, and seven levels later (plus a second to rot) it is
 * ready. Then right-click it, or let a hopper underneath empty it, to get the Fertilizer.
 *
 * <p>It takes everything the vanilla composter takes, at the same chances, and every crop, seed,
 * fruit and vegetable in the {@code reikosfarming:crate_storable} tag (HarvestCraft's included),
 * which count like a carrot.
 */
public class CompostBinBlock extends Block {
    public static final MapCodec<CompostBinBlock> CODEC = simpleCodec(CompostBinBlock::new);
    public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL_COMPOSTER;
    public static final int MAX_LEVEL = 7;
    public static final int READY = 8;
    /** Chance for crops that the vanilla composter does not know about. Same as a carrot. */
    public static final float CROP_CHANCE = 0.65F;

    private static final VoxelShape OUTER_SHAPE = Shapes.block();
    private static final VoxelShape[] SHAPES = new VoxelShape[READY + 1];

    static {
        for (int level = 0; level <= MAX_LEVEL; level++) {
            SHAPES[level] = Shapes.join(OUTER_SHAPE,
                    Block.box(2.0, Math.max(2, 1 + level * 2), 2.0, 14.0, 16.0, 14.0), BooleanOp.ONLY_FIRST);
        }
        SHAPES[READY] = SHAPES[MAX_LEVEL];
    }

    public CompostBinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.compost_bin.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    /** The chance that {@code stack} raises the compost one level, or 0 if the bin does not take it. */
    public static float compostChance(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        Compostable compostable = stack.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES);
        if (compostable != null) {
            return compostable.chance();
        }
        return stack.is(ModTags.Items.CRATE_STORABLE) ? CROP_CHANCE : 0.0F;
    }

    // --- Shape: a box you can see into, like the composter

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LEVEL)];
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return OUTER_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[0];
    }

    // --- Filling and emptying

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int fill = state.getValue(LEVEL);
        if (fill >= READY || compostChance(stack) <= 0.0F) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (fill < MAX_LEVEL && !level.isClientSide()) {
            BlockState after = addItem(player, state, level, pos, stack);
            playFillEffects(level, pos, after != state);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LEVEL) != READY) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            Vec3 at = Vec3.atLowerCornerWithOffset(pos, 0.5, 1.01, 0.5).offsetRandom(level.getRandom(), 0.7F);
            ItemEntity drop = new ItemEntity(level, at.x(), at.y(), at.z(), new ItemStack(ModRegistries.FERTILIZER.get()));
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
            empty(player, state, level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Rolls the item's chance; on success raises the level, and at the top level starts the last second of rotting. */
    public static BlockState addItem(@Nullable Entity entity, BlockState state, Level level, BlockPos pos, ItemStack stack) {
        int fill = state.getValue(LEVEL);
        float chance = compostChance(stack);
        // Like the composter, the first item into an empty bin always counts.
        if (fill != 0 && level.getRandom().nextDouble() >= chance) {
            return state;
        }
        BlockState after = state.setValue(LEVEL, fill + 1);
        level.setBlock(pos, after, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, after));
        if (fill + 1 == MAX_LEVEL) {
            level.scheduleTick(pos, state.getBlock(), 20);
        }
        return after;
    }

    public static BlockState empty(@Nullable Entity entity, BlockState state, Level level, BlockPos pos) {
        BlockState after = state.setValue(LEVEL, 0);
        level.setBlock(pos, after, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, after));
        level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        return after;
    }

    private static void playFillEffects(Level level, BlockPos pos, boolean rose) {
        level.playSound(null, pos, rose ? SoundEvents.COMPOSTER_FILL_SUCCESS : SoundEvents.COMPOSTER_FILL,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                    10, 0.3, 0.1, 0.3, 0.0);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (state.getValue(LEVEL) == MAX_LEVEL) {
            level.scheduleTick(pos, state.getBlock(), 20);
        }
        if (!oldState.is(this)) {
            level.invalidateCapabilities(pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock())) {
            level.invalidateCapabilities(pos);
        }
    }

    /** One second after the last level, the compost is ready. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LEVEL) == MAX_LEVEL) {
            level.setBlock(pos, state.setValue(LEVEL, READY), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    // --- Hoppers: in from the top, Fertilizer out of the bottom

    /** The item handler hoppers and pipes see on {@code side}, or null for the sides. */
    @Nullable
    public static IItemHandler itemHandler(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
        if (side == Direction.UP) {
            return new Input(level, pos);
        }
        if (side == Direction.DOWN) {
            return new Output(level, pos);
        }
        return null;
    }

    private record Input(Level level, BlockPos pos) implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CompostBinBlock) || state.getValue(LEVEL) >= MAX_LEVEL || compostChance(stack) <= 0.0F) {
                return stack;
            }
            if (!simulate) {
                BlockState after = addItem(null, state, level, pos, stack);
                playFillEffects(level, pos, after != state);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return compostChance(stack) > 0.0F;
        }
    }

    private record Output(Level level, BlockPos pos) implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            BlockState state = level.getBlockState(pos);
            return state.getBlock() instanceof CompostBinBlock && state.getValue(LEVEL) == READY
                    ? new ItemStack(ModRegistries.FERTILIZER.get()) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack ready = getStackInSlot(slot);
            if (ready.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                empty(null, level.getBlockState(pos), level, pos);
            }
            return ready;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
