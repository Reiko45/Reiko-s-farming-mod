package io.github.reiko45.reikosfarming.dyeing;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A hooped wooden tub for dyeing cloth.
 *
 * <ul>
 *   <li>Fill it with a bucket of water (or four bottles, or a pipe), then stir in a dye: any dye, or Indigo Leaves,
 *       Madder Root or Weld Flowers straight from the field, each worth two dyes. One dye colours
 *       {@code dyeVatClothPerDye} pieces.</li>
 *   <li>Right-click with Linen, Cotton Cloth or a Harvest Sack to put it in to soak. A few seconds later it's that
 *       colour: right-click with an empty hand to take it out, or let a hopper under the vat.</li>
 *   <li>One colour at a time. Use the dye up, or scoop the water out with a bucket and start again. Dyed cloth soaked in
 *       clear water comes out undyed. Sneak and right-click with an empty hand to take out whatever's in it.</li>
 * </ul>
 */
public class DyeVatBlock extends BaseEntityBlock {
    public static final MapCodec<DyeVatBlock> CODEC = simpleCodec(DyeVatBlock::new);
    /** How full of water it is, in bottles: 0 to 4. */
    public static final int MAX_LEVEL = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** Whether the water is dyed, and what colour. */
    public static final BooleanProperty DYED = BooleanProperty.create("dyed");
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    private static final VoxelShape SHAPE = Shapes.join(box(1, 0, 1, 15, 13, 15), box(2, 2, 2, 14, 13, 14), BooleanOp.ONLY_FIRST);
    private static final String KEY = "block.reikosfarming.dye_vat.";

    public DyeVatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(DYED, false).setValue(COLOR, DyeColor.WHITE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, DYED, COLOR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return box(1, 0, 1, 15, 13, 15);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DyeVatBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Dyeing.DYE_VAT_BLOCK_ENTITY.get(), DyeVatBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof DyeVatBlockEntity vat)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide()) {
                if (vat.fillWithWater()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "water_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (isWaterBottle(stack)) {
            if (!level.isClientSide()) {
                if (vat.addWater(DyeVatBlockEntity.BOTTLE)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "water_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.BUCKET)) {
            if (!level.isClientSide()) {
                if (vat.scoopWater()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.WATER_BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(vat.getSoaking().isEmpty() ? KEY + "scoop_not_full" : KEY + "scoop_soaking"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (Dyeing.isDyeable(stack)) {
            if (!level.isClientSide()) {
                int taken = vat.addCloth(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                } else {
                    player.displayClientMessage(refusal(vat, vat.clothRefusal(stack), stack), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (Dyeing.vatDye(stack) != null) {
            if (!level.isClientSide()) {
                // One at a time by hand, so a stack of dye isn't tipped in all at once.
                if (vat.addDye(stack.copyWithCount(1), false) > 0) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(bath(vat), true);
                } else {
                    player.displayClientMessage(refusal(vat, vat.dyeRefusal(stack), stack), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Finished cloth comes out with any click. Otherwise the item does what it normally does.
        return vat.isDone() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DyeVatBlockEntity vat)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() || vat.isDone()) {
            ItemStack taken = player.isSecondaryUseActive() ? vat.takeAll() : vat.takeResults();
            if (!taken.isEmpty()) {
                player.getInventory().placeItemBackInInventory(taken);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4F, 1.4F);
                return InteractionResult.CONSUME;
            }
        }
        player.displayClientMessage(status(vat), true);
        return InteractionResult.CONSUME;
    }

    /** What the vat is doing, for a player who clicks it. */
    public static Component status(DyeVatBlockEntity vat) {
        ItemStack soaking = vat.getSoaking();
        if (vat.isDone()) {
            return Component.translatable(KEY + "ready", soaking.getHoverName());
        }
        if (vat.isSoaking()) {
            int percent = Math.round(vat.fraction() * 100.0F);
            DyeColor color = vat.getSoakColor();
            return color != null
                    ? Component.translatable(KEY + "dyeing", soaking.getHoverName(), colorName(color), percent)
                    : Component.translatable(KEY + "washing", soaking.getHoverName(), percent);
        }
        if (vat.getWater() == 0) {
            return Component.translatable(KEY + "no_water");
        }
        if (!vat.isFull()) {
            return Component.translatable(KEY + "filling", vat.getWater() * 100 / DyeVatBlockEntity.FULL);
        }
        return bath(vat);
    }

    /** How much dye is in the bath, or that it's clear. */
    private static Component bath(DyeVatBlockEntity vat) {
        DyeColor color = vat.getColor();
        return color == null ? Component.translatable(KEY + "clear")
                : Component.translatable(KEY + "bath", colorName(color), vat.getCharges());
    }

    /** Why the vat took none of what the player held. */
    private static Component refusal(DyeVatBlockEntity vat, DyeVatBlockEntity.Refusal refusal, ItemStack stack) {
        return switch (refusal) {
            case NONE, NOT_DYE -> status(vat);
            case NO_WATER -> Component.translatable(KEY + "needs_water");
            case OTHER_COLOR -> Component.translatable(KEY + "other_color", colorName(vat.getColor()));
            case FULL_OF_DYE -> Component.translatable(KEY + "full_of_dye", DyeVatBlockEntity.MAX_CHARGES);
            case WASHING -> Component.translatable(KEY + "wait_washing");
            case TAKE_OUT_FIRST -> Component.translatable(KEY + "take_out_first", vat.getSoaking().getHoverName());
            case BUSY -> Component.translatable(KEY + "busy", vat.getSoaking().getHoverName());
            case NOT_DYED -> Component.translatable(KEY + "not_dyed");
            case SAME_COLOR -> Component.translatable(KEY + "same_color", stack.getHoverName());
            case NO_ROOM -> Component.translatable(KEY + "no_room");
        };
    }

    private static Component colorName(@Nullable DyeColor color) {
        return Component.translatable("color.minecraft." + (color == null ? DyeColor.WHITE : color).getName());
    }

    /** Bubbles rise from the bath while cloth soaks in it. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0 && level.getBlockEntity(pos) instanceof DyeVatBlockEntity vat && vat.isSoaking()) {
            double y = pos.getY() + 2.0 / 16.0 + state.getValue(LEVEL) * 2.5 / 16.0 + 0.02;
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.25 + random.nextDouble() * 0.5, y,
                    pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.01, 0.0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DyeVatBlockEntity vat) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), vat.contents().copy());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators: 15 when the cloth is done, otherwise how far the soak is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof DyeVatBlockEntity vat)) {
            return 0;
        }
        if (vat.isDone()) {
            return 15;
        }
        return vat.isSoaking() ? 1 + (int) (vat.fraction() * 13) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
