package io.github.reiko45.reikosfarming.pack;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Mill Sweep: an upright post with a crown wheel, and a long arm (drawn by its renderer) that a donkey, mule or horse is
 * hitched to. Set it on a Grain Mill, a press, a Pasta Maker, a Chocolate Grinder, a Turning Bin or Grow Lights (or on top of
 * Mill Shafts over one, or under Mill Shafts beneath one), and the animal walking it round turns the machine, with no wind or
 * stream needed.
 *
 * <ul>
 *   <li>Lead a donkey, mule or horse up to it and right-click the sweep to hitch it on.</li>
 *   <li>Sneak and right-click it with an empty hand to unhitch the animal, back on your lead.</li>
 *   <li>Right-click it with an empty hand to see how it's turning.</li>
 * </ul>
 */
public class MillSweepBlock extends BaseEntityBlock {
    public static final MapCodec<MillSweepBlock> CODEC = simpleCodec(MillSweepBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(6, 0, 6, 10, 12, 10), box(3, 12, 3, 13, 16, 13));

    public MillSweepBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MillSweepBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, MillSweeps.MILL_SWEEP_BLOCK_ENTITY.get(), MillSweepBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MillSweepBlockEntity sweep)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && sweep.hasWalker()) {
            Mob animal = sweep.unhitch(player);
            player.displayClientMessage(animal != null
                    ? Component.translatable("block.reikosfarming.mill_sweep.unhitched", animal.getDisplayName())
                    : Component.translatable("block.reikosfarming.mill_sweep.unhitched_away"), true);
            return InteractionResult.CONSUME;
        }
        Mob led = ledWalker(level, pos, player);
        if (led != null) {
            if (sweep.hasWalker() && sweep.walker() != null) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.mill_sweep.taken", sweep.walker().getDisplayName()), true);
            } else {
                if (sweep.hasWalker()) {
                    sweep.unhitch(null); // its old animal is away somewhere: let it go
                }
                sweep.hitch(led);
                player.displayClientMessage(Component.translatable("block.reikosfarming.mill_sweep.hitched", led.getDisplayName()), true);
            }
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(sweep), true);
        return InteractionResult.CONSUME;
    }

    /** A donkey, mule or horse {@code player} is leading near the sweep at {@code pos}, or null. */
    @Nullable
    static Mob ledWalker(Level level, BlockPos pos, Player player) {
        List<Mob> led = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(10.0),
                mob -> mob.isAlive() && MillSweeps.isWalker(mob) && mob.getLeashHolder() == player);
        return led.isEmpty() ? null : led.getFirst();
    }

    /** How the sweep is turning, and what. */
    public static Component status(MillSweepBlockEntity sweep) {
        String key = "block.reikosfarming.mill_sweep.";
        MillSweepBlockEntity.Turn turn = sweep.measure(sweep.walker());
        Mob animal = sweep.walker();
        return switch (turn.status()) {
            case TURNING -> {
                BlockEntity machine = sweep.machine();
                int percent = Math.round(turn.speed() * 100.0F);
                Component who = animal != null ? animal.getDisplayName() : Component.translatable(key + "animal");
                yield machine != null
                        ? Component.translatable(key + "turning_machine", who, percent, machine.getBlockState().getBlock().getName())
                        : Component.translatable(key + "turning", who, percent);
            }
            case NO_ANIMAL -> Component.translatable(key + "no_animal");
            case BLOCKED -> Component.translatable(key + "blocked");
            case SICK -> Component.translatable(key + "sick", animal != null ? animal.getDisplayName() : Component.translatable(key + "animal"));
            case AWAY -> Component.translatable(key + "away");
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MillSweepBlockEntity sweep && sweep.hasWalker()) {
            sweep.unhitch(null);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mill_sweep.hint").withStyle(ChatFormatting.GRAY));
    }
}
