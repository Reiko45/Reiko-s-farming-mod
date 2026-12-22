package io.github.reiko45.reikosfarming.reef;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Jellyfish Lamp: a tall glass of sea water between two brass caps. Tip a Bucket of Jellyfish into it, and the jellyfish drifts up and
 * down in there and lights the room; a Bucket gets it out again. It goes along, jellyfish and all, when the lamp's picked up.
 */
public class JellyfishLampBlock extends BaseEntityBlock {
    public static final MapCodec<JellyfishLampBlock> CODEC = simpleCodec(JellyfishLampBlock::new);
    public static final EnumProperty<Guest> GUEST = EnumProperty.create("jellyfish", Guest.class);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    /** Who's in it: no one, or a jellyfish of each kind. */
    public enum Guest implements StringRepresentable {
        EMPTY(null, 0), MOON(JellyfishEntity.Kind.MOON, 12), SEA_NETTLE(JellyfishEntity.Kind.SEA_NETTLE, 13), BLUE_BLUBBER(JellyfishEntity.Kind.BLUE_BLUBBER, 12),
        LIONS_MANE(JellyfishEntity.Kind.LIONS_MANE, 13), CRYSTAL(JellyfishEntity.Kind.CRYSTAL, 15);

        @Nullable
        private final JellyfishEntity.Kind kind;
        private final int light;

        Guest(@Nullable JellyfishEntity.Kind kind, int light) {
            this.kind = kind;
            this.light = light;
        }

        @Nullable
        public JellyfishEntity.Kind kind() {
            return kind;
        }

        public int light() {
            return light;
        }

        static Guest of(JellyfishEntity.Kind kind) {
            return values()[kind.ordinal() + 1];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public JellyfishLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GUEST, Guest.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GUEST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JellyfishLampBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Guest guest = state.getValue(GUEST);
        if (guest == Guest.EMPTY && stack.is(ReefLife.JELLYFISH_BUCKET.get())) {
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(GUEST, Guest.of(JellyfishBucketItem.kindIn(stack))));
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (guest.kind() != null && (stack.is(Items.BUCKET) || stack.is(Items.WATER_BUCKET))) {
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(GUEST, Guest.EMPTY));
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, JellyfishBucketItem.of(guest.kind()), false));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            JellyfishEntity.Kind kind = state.getValue(GUEST).kind();
            player.displayClientMessage(kind == null ? Component.translatable("block.reikosfarming.jellyfish_lamp.empty")
                    : Component.translatable("block.reikosfarming.jellyfish_lamp.lived_in", JellyfishBucketItem.nameOf(kind)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Guest guest = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(GUEST);
        if (guest != null && guest.kind() != null) {
            tooltip.add(JellyfishBucketItem.nameOf(guest.kind()).copy().withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("block.reikosfarming.jellyfish_lamp.hint").withStyle(ChatFormatting.GRAY));
    }
}
