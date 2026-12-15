package io.github.reiko45.reikosfarming.buffalo;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * A Paddy Field: mud ploughed by a water buffalo and flooded, for growing rice. It's farmland that's always wet: it never dries
 * out or turns back to dirt, and trampling it does no harm. Only paddy crops ({@link WaterBuffaloes#PADDY_CROPS}: rice) grow in
 * it, and they grow faster there, {@code paddyGrowthChance} of the times they wouldn't have. Covered over, it turns back to
 * mud.
 */
public class PaddyFieldBlock extends FarmBlock {
    public static final MapCodec<FarmBlock> CODEC = simpleCodec(PaddyFieldBlock::new);

    public PaddyFieldBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MOISTURE, MAX_MOISTURE));
    }

    @Override
    public MapCodec<FarmBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return !defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                ? Blocks.MUD.defaultBlockState() : defaultBlockState();
    }

    /** Covered over, it settles back into mud. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            toMud(level, pos, state, null);
        }
    }

    /** It never dries out. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MOISTURE) < MAX_MOISTURE) {
            level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), Block.UPDATE_CLIENTS);
        }
    }

    /** Trampling a paddy only splashes about in it. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 1.0F, entity.damageSources().fall());
    }

    /** Turns the paddy at {@code pos} back into mud. */
    public static void toMud(Level level, BlockPos pos, BlockState state, Entity entity) {
        BlockState mud = pushEntitiesUp(state, Blocks.MUD.defaultBlockState(), level, pos);
        level.setBlockAndUpdate(pos, mud);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, mud));
    }

    /** Rice grows in it; nothing else can be planted there. */
    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        if (facing != Direction.UP) {
            return TriState.DEFAULT;
        }
        return plant.is(WaterBuffaloes.PADDY_CROPS) ? TriState.TRUE : TriState.FALSE;
    }

    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Rice in a paddy grows {@code paddyGrowthChance} of the times it otherwise wouldn't. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        BlockState crop = event.getState();
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !crop.is(WaterBuffaloes.PADDY_CROPS)
                || !(event.getLevel().getBlockState(event.getPos().below()).getBlock() instanceof PaddyFieldBlock)) {
            return;
        }
        if (event.getLevel().getRandom().nextDouble() < WaterBuffaloes.paddyGrowthChance()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
