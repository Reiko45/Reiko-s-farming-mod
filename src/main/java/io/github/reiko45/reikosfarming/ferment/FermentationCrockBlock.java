package io.github.reiko45.reikosfarming.ferment;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.tavern.RareYeast;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A stoneware crock that ferments the farm's crops.
 *
 * <ul>
 *   <li>Pour in a bucket of water (or bottles), then right-click with up to {@code crockCapacity}
 *       vegetables of one kind: beetroot, cucumbers, cabbage or onions, or fruit for vinegar. Bottles
 *       of grape juice need no water: they ferment into wine.</li>
 *   <li>Cabbage makes sauerkraut, or kimchi with a chili pepper, garlic, ginger, radish or scallion
 *       in the crock too.</li>
 *   <li>The lid goes on while it ferments: about two minutes, four for wine, half that in a dark
 *       cellar. Then right-click with an empty hand to take the batch out, or let a hopper under it.</li>
 *   <li>Sneak and right-click with an empty hand to take everything out. Wine fermented again turns
 *       to vinegar.</li>
 * </ul>
 */
public class FermentationCrockBlock extends BaseEntityBlock {
    public static final MapCodec<FermentationCrockBlock> CODEC = simpleCodec(FermentationCrockBlock::new);
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    private static final VoxelShape SHAPE = Shapes.or(box(3, 0, 3, 13, 12, 13), box(4, 12, 4, 12, 14, 12));
    private static final VoxelShape SHAPE_LIDDED = Shapes.or(SHAPE, box(3.5, 14, 3.5, 12.5, 15, 12.5), box(7, 15, 7, 9, 16, 9));

    /** What shows at the crock's mouth. */
    public enum Look implements StringRepresentable {
        /** Open and dry. */
        EMPTY,
        /** Open, with brine in it. */
        BRINE,
        /** Its lid on, fermenting. */
        LIDDED,
        /** Open, the batch done. */
        READY,
        /** Open, a finished batch of yogurt, kefir or sour cream. */
        CREAMY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public FermentationCrockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, Look.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(LOOK) == Look.LIDDED ? SHAPE_LIDDED : SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FermentationCrockBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Fermentation.CROCK_BLOCK_ENTITY.get(), FermentationCrockBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof FermentationCrockBlockEntity crock)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide()) {
                if (crock.fillWithWater()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.fermentation_crock.brine_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (isWaterBottle(stack)) {
            if (!level.isClientSide()) {
                if (crock.addWater(FermentationCrockBlockEntity.BOTTLE)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.fermentation_crock.brine_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // A rare yeast from the Barkeep is pitched into the batch.
        RareYeast rareYeast = RareYeast.of(stack);
        if (rareYeast != null) {
            if (!level.isClientSide()) {
                RareYeast.Pitch pitch = rareYeast.suitsCrock() ? crock.pitchYeast(rareYeast) : RareYeast.Pitch.WRONG_BATCH;
                String key = "block.reikosfarming.fermentation_crock.yeast.";
                Component yeastName = new ItemStack(rareYeast.item()).getHoverName();
                if (pitch == RareYeast.Pitch.PITCHED) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.3F);
                    player.displayClientMessage(Component.translatable(key + "pitched", yeastName, crock.getContents().getHoverName()), true);
                } else {
                    player.displayClientMessage(Component.translatable(key + pitch.name().toLowerCase(Locale.ROOT), yeastName), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // A seasoning goes in beside what's fermenting; anything that ferments goes in as the batch.
        boolean seasoning = crock.seasons(stack)
                && (!crock.ferments(stack) || !crock.getContents().isEmpty() && !ItemStack.isSameItemSameComponents(crock.getContents(), stack));
        if (seasoning || crock.ferments(stack)) {
            if (!level.isClientSide()) {
                int taken = seasoning ? crock.addSeasoning(stack, false) : crock.addIngredient(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8F, 1.0F);
                } else {
                    player.displayClientMessage(refusal(crock, seasoning), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // A finished batch comes out with any click. Otherwise the item does what it normally does.
        return crock.isFinished()
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Why the crock took none of what the player held. */
    private static Component refusal(FermentationCrockBlockEntity crock, boolean seasoning) {
        if (crock.isFinished()) {
            return Component.translatable("block.reikosfarming.fermentation_crock.take_out_first", crock.getContents().getHoverName());
        }
        if (seasoning) {
            return Component.translatable("block.reikosfarming.fermentation_crock.seasoning_full");
        }
        if (crock.getContents().getCount() >= FermentationCrockBlockEntity.capacity()) {
            return Component.translatable("block.reikosfarming.fermentation_crock.full", FermentationCrockBlockEntity.capacity());
        }
        return Component.translatable("block.reikosfarming.fermentation_crock.holds_other", crock.getContents().getHoverName());
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FermentationCrockBlockEntity crock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = crock.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT_FAIL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (crock.isFinished()) {
            player.getInventory().placeItemBackInInventory(crock.takeResults());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.9F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(statusMessage(crock), true);
        return InteractionResult.CONSUME;
    }

    /** What the crock is doing, for a player who clicks it. */
    public static Component statusMessage(FermentationCrockBlockEntity crock) {
        String key = "block.reikosfarming.fermentation_crock.";
        return switch (crock.status()) {
            case EMPTY -> Component.translatable(key + "empty");
            case BRINE -> Component.translatable(key + "brine");
            case NEEDS_BRINE -> Component.translatable(key + "needs_brine", crock.getContents().getHoverName());
            case NEEDS_WARMTH -> Component.translatable(key + "needs_warmth", crock.getContents().getHoverName(),
                    Math.round(crock.fraction() * 100.0F));
            case WAITING -> Component.translatable(key + "waiting");
            case FERMENTING -> withYeast(crock, Component.translatable(crock.inRootCellar() ? key + "fermenting_root_cellar"
                            : crock.inCellar() ? key + "fermenting_cellar" : key + "fermenting",
                    crock.getContents().getHoverName(), Math.round(crock.fraction() * 100.0F),
                    // What it's turning into, since a seasoning can change that (green grape juice into rosé, say).
                    crock.currentRecipe().map(recipe -> recipe.result().getHoverName()).orElse(Component.empty())));
            case READY -> Component.translatable(key + "ready", crock.getContents().getHoverName());
        };
    }

    /** {@code status}, and the rare yeast pitched into the batch, if there is one. */
    private static Component withYeast(FermentationCrockBlockEntity crock, MutableComponent status) {
        RareYeast yeast = crock.getYeast();
        return yeast == null ? status : status.append(Component.translatable("block.reikosfarming.fermentation_crock.with_yeast",
                new ItemStack(yeast.item()).getHoverName()));
    }

    /** Bubbles rise from the crock's mouth now and then while it ferments. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LOOK) == Look.LIDDED && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.92,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.01, 0.0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FermentationCrockBlockEntity crock) {
            for (ItemStack stack : crock.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators: 15 when a batch is done, otherwise how far along it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FermentationCrockBlockEntity crock)) {
            return 0;
        }
        if (crock.isFinished()) {
            return 15;
        }
        return crock.status() == FermentationCrockBlockEntity.Status.FERMENTING ? 1 + (int) (crock.fraction() * 13) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.fermentation_crock.hint").withStyle(ChatFormatting.GRAY));
    }
}
