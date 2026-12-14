package io.github.reiko45.reikosfarming.fryer;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlock;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Fryer: a deep cast-iron pot of oil with a wire basket, set right on top of a fire, for donuts, churros, fritters, beignets and
 * fries.
 *
 * <ul>
 *   <li>Right-click with oil (Cooking Oil, Olive Oil or Sunflower Oil from the Oil Press, or HarvestCraft's) to pour a bottle in.
 *       It holds four, and each fries eight things.</li>
 *   <li>Over something hot and lit right below it, like a Griddle (a campfire, fire, magma, a lit stove; a Charcoal Brazier heats it
 *       faster), the oil heats up, and bubbles once it's hot enough to fry in.</li>
 *   <li>Right-click with something that fries to drop it in the basket; four fit. Right-click with an empty hand to lift out what's
 *       done, or to see how long is left; sneak to take everything out.</li>
 *   <li>Hoppers and pipes can drop things in, pour oil in, and take what's done out. Comparators read how many are done.</li>
 * </ul>
 */
public class FryerBlock extends CookSpotsBlock {
    public static final MapCodec<FryerBlock> CODEC = simpleCodec(FryerBlock::new);
    public static final int MAX_OIL = 4;
    /** How full of oil the pot is, 0 to 4. */
    public static final IntegerProperty OIL = IntegerProperty.create("oil", 0, MAX_OIL);
    /** Whether the oil is hot enough to fry in: it bubbles. */
    public static final BooleanProperty HOT = BooleanProperty.create("hot");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 9.0, 15.0);

    public FryerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OIL, 0).setValue(HOT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OIL, HOT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FryerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Frying.FRYER_BLOCK_ENTITY.get(), FryerBlockEntity::serverTick);
    }

    /** Oil pours in; anything else goes in the basket if it fries. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (FryerBlockEntity.isOil(stack) && level.getBlockEntity(pos) instanceof FryerBlockEntity fryer) {
            if (!level.isClientSide()) {
                if (fryer.pourOil(stack)) {
                    ItemStack left = stack.getCraftingRemainingItem();
                    stack.consume(1, player);
                    if (!left.isEmpty() && !player.hasInfiniteMaterials()) {
                        player.getInventory().placeItemBackInInventory(left);
                    }
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 0.9F);
                } else {
                    player.displayClientMessage(Component.translatable(getDescriptionId() + ".oil_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** What it's doing: empty, no oil, waiting for a fire or for the oil to heat, or how long is left. */
    @Override
    protected Component status(Level level, CookSpotsBlockEntity<?> spots) {
        if (spots instanceof FryerBlockEntity fryer && spots.cookingCount() > 0 && !fryer.isWorking()) {
            if (fryer.oil() <= 0) {
                return Component.translatable(getDescriptionId() + ".no_oil", spots.cookingCount());
            }
            if (fryer.isOverAFire()) {
                return Component.translatable(getDescriptionId() + ".heating", spots.cookingCount());
            }
        }
        return super.status(level, spots);
    }

    @Override
    protected SoundEvent putSound() {
        return SoundEvents.FIRE_EXTINGUISH;
    }

    @Override
    protected SoundEvent takeSound() {
        return SoundEvents.ITEM_PICKUP;
    }

    // --- Bubbles and a crackle while it fries

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HOT)) {
            return;
        }
        double top = pos.getY() + (3.0 + state.getValue(OIL) * 1.25) / 16.0;
        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
            level.addParticle(ParticleTypes.BUBBLE_POP, x, top, z, 0.0, 0.02, 0.0);
        }
        if (level.getBlockEntity(pos) instanceof FryerBlockEntity fryer && fryer.cookingCount() > 0) {
            if (random.nextInt(3) == 0) {
                double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
                double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
                level.addParticle(ParticleTypes.WHITE_SMOKE, x, top + 0.05, z, 0.0, 0.02, 0.0);
            }
            if (random.nextInt(10) == 0) {
                level.playLocalSound(pos.getX() + 0.5, top, pos.getZ() + 0.5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.06F,
                        1.8F + random.nextFloat() * 0.2F, false);
            }
        } else if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, top, pos.getZ() + 0.5, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.1F,
                    1.6F + random.nextFloat() * 0.3F, false);
        }
    }
}
