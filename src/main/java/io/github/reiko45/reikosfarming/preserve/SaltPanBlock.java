package io.github.reiko45.reikosfarming.preserve;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

/**
 * A shallow clay pan where water dries in the sun into salt.
 *
 * <ul>
 *   <li>Right-click with a bucket of water to fill it. Out under the open sky, by day and when it isn't raining, the water dries
 *       away a step at a time ({@code saltPanDryingChance} each random tick, twice that in hot, dry country like deserts,
 *       savannas and badlands) until only a crust of salt is left.</li>
 *   <li>Right-click the crust to rake it up: {@code saltPanYield} salt, one more by the sea (in a beach or ocean biome). Then fill
 *       it again.</li>
 * </ul>
 */
public class SaltPanBlock extends Block {
    public static final MapCodec<SaltPanBlock> CODEC = simpleCodec(SaltPanBlock::new);
    /** 0 empty, 1 full of water, 2 and 3 drying down, 4 a crust of salt to rake up. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
    public static final int EMPTY = 0;
    public static final int FULL = 1;
    public static final int SALTED = 4;

    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 3, 16);
    private static final String KEY = "block.reikosfarming.salt_pan.";

    public SaltPanBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, EMPTY));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // --- Drying

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        int stage = state.getValue(STAGE);
        return stage >= FULL && stage < SALTED;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (canDry(level, pos) && random.nextFloat() < dryingChance(level, pos)) {
            dry(level, pos, state);
        }
    }

    /** Whether the pan at {@code pos} is drying now: in the daytime, under open sky, and not rained on. */
    public static boolean canDry(Level level, BlockPos pos) {
        return level.isDay() && level.canSeeSky(pos.above()) && !level.isRainingAt(pos.above());
    }

    /** The chance each random tick dries the pan a step: {@code saltPanDryingChance}, twice that in hot, dry country. */
    public static float dryingChance(Level level, BlockPos pos) {
        float chance = Config.SALT_PAN_DRYING_CHANCE.get().floatValue();
        return isHotAndDry(level.getBiome(pos)) ? Math.min(1.0F, chance * 2.0F) : chance;
    }

    /** Whether {@code biome} is hot and dry: no rain falls there (deserts, savannas, badlands). */
    public static boolean isHotAndDry(Holder<Biome> biome) {
        return !biome.value().hasPrecipitation() && biome.value().getBaseTemperature() > 1.0F;
    }

    /** Dries the pan at {@code pos} a step. Returns the new state. */
    public static BlockState dry(Level level, BlockPos pos, BlockState state) {
        int stage = state.getValue(STAGE);
        if (stage < FULL || stage >= SALTED) {
            return state;
        }
        BlockState dried = state.setValue(STAGE, stage + 1);
        level.setBlock(pos, dried, Block.UPDATE_ALL);
        if (stage + 1 == SALTED) {
            level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
        }
        return dried;
    }

    /** How much salt the pan at {@code pos} gives: {@code saltPanYield}, one more by the sea. */
    public static int saltYield(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        return Config.SALT_PAN_YIELD.get() + (biome.is(Tags.Biomes.IS_BEACH) || biome.is(Tags.Biomes.IS_OCEAN) ? 1 : 0);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int stage = state.getValue(STAGE);
        if (stage == SALTED) {
            return rake(state, level, pos, player) == InteractionResult.PASS ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!stack.is(Items.WATER_BUCKET)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stage != EMPTY) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            level.setBlock(pos, state.setValue(STAGE, FULL), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) == SALTED) {
            return rake(state, level, pos, player);
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Rakes up the salt in a dried pan, leaving it empty to fill again. */
    private static InteractionResult rake(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            popResourceFromFace(level, pos, Direction.UP, new ItemStack(HerbPreserves.salt(), saltYield(level, pos)));
            level.setBlock(pos, state.setValue(STAGE, EMPTY), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the pan tells a player: fill it, it's drying, or why it isn't. */
    public static Component status(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(STAGE) == EMPTY) {
            return Component.translatable(KEY + "empty");
        }
        if (canDry(level, pos)) {
            return Component.translatable(KEY + "drying");
        }
        return Component.translatable(KEY + (!level.canSeeSky(pos.above()) ? "no_sky" : "waiting"));
    }

    // --- Comparators: the stage it's at, 15 for salt

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        int stage = state.getValue(STAGE);
        return stage == SALTED ? 15 : stage * 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
