package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tavern.RareYeast;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden cask on a cradle, its tap facing out, where wort ferments into beer and the beer ages, and where mead and sake age
 * too.
 *
 * <ul>
 *   <li>Pour in Buckets of Wort from a Brew Kettle (it holds {@code aleCaskCapacity} buckets), or stand it beside the
 *       kettle and the wort runs in by itself. You can add more of the same wort while it's fermenting.</li>
 *   <li>Left alone, the wort ferments with wild yeast into an ale: pale wort into Ale, wheat wort into Wheat Beer, dark wort
 *       into Porter and black wort into Stout. Pitch Brewer's Yeast into it (right-click with it) and it ferments twice as
 *       fast; pitch Lager Yeast instead and it becomes Lager, Dark Lager or Black Lager, which only ferment and age somewhere
 *       cold. Each finished bucket leaves a yeast to skim off with an empty hand.</li>
 *   <li>It ferments in {@code aleFermentTime} ticks, and the beer then ages. Both go twice as fast in the dark, and faster
 *       again in a root cellar.</li>
 *   <li>Right-click with a glass bottle to draw off a bottle of beer (aged, once it has aged). Each bucket fills
 *       {@value AleCaskBlockEntity#BOTTLES_PER_BUCKET} bottles.</li>
 *   <li>Or pour in bottles of Mead from a Fermentation Crock instead: it ages into Aged Mead the way beer ages. Bottles of Rice
 *       Wine settle into Sake the way wort ferments, and the Sake then ages into Aged Sake. A cask holds one brew at a time,
 *       and a chalk mark on its head shows which.</li>
 *   <li>Break it and it keeps what's in it, so a full cask can be carried into the cellar.</li>
 * </ul>
 */
public class AleCaskBlock extends BaseEntityBlock {
    public static final MapCodec<AleCaskBlock> CODEC = simpleCodec(AleCaskBlock::new);
    /** Which way the tap faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    /** Which beer, mead or sake it holds: each has its own chalk mark on the head once it's ready. */
    public static final EnumProperty<Brew> BREW = EnumProperty.create("brew", Brew.class);

    private static final VoxelShape SHAPE_NORTH_SOUTH = box(1, 0, 1, 15, 15, 15);

    /** How far along the ale is: the brewer's chalk mark on the cask head shows it. */
    public enum Stage implements StringRepresentable {
        EMPTY,
        /** Wort, fermenting into beer (or rice wine settling into sake). */
        FERMENTING,
        /** Beer (or mead or sake), ready to drink and ageing. */
        ALE,
        /** Aged beer (or mead or sake). */
        AGED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public AleCaskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, Stage.EMPTY).setValue(BREW, Brew.ALE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE, BREW);
    }

    /** Tap toward the placer; a cask carried with a brew in it shows its mark straight away. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        CaskContents contents = context.getItemInHand().getOrDefault(Brewing.CASK_CONTENTS.get(), CaskContents.EMPTY);
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(STAGE, contents.isDry() ? Stage.EMPTY : contents.stage())
                .setValue(BREW, contents.isDry() ? Brew.ALE : contents.brew());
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_NORTH_SOUTH;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AleCaskBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Brewing.ALE_CASK_BLOCK_ENTITY.get(), AleCaskBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        String key = "block.reikosfarming.ale_cask.";
        Wort wort = Wort.ofBucket(stack);
        if (wort != null) {
            if (!level.isClientSide()) {
                if (cask.addWort(wort)) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    player.displayClientMessage(cask.getStage() == Stage.EMPTY || cask.getStage() == Stage.FERMENTING && cask.getBrew().wort() == wort
                            ? Component.translatable(key + "full", AleCaskBlockEntity.capacity())
                            : cask.isMead() ? Component.translatable(key + "not_while_mead")
                            : cask.getBrew() == Brew.SAKE ? Component.translatable(key + "not_while_sake")
                            : cask.getStage() == Stage.FERMENTING ? Component.translatable(key + "other_wort", name(cask.getBrew().young()))
                            : Component.translatable(key + "not_while_ale"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Brewing.MEAD.get())) {
            if (!level.isClientSide()) {
                if (cask.addMead()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    String refusal = cask.getStage() == Stage.EMPTY || cask.getStage() == Stage.ALE && cask.isMead() ? "full"
                            : cask.isMead() ? "mead_aged" : "not_while_ale_for_mead";
                    player.displayClientMessage(Component.translatable(key + refusal, AleCaskBlockEntity.capacity()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(SakeBrewing.RICE_WINE.get())) {
            if (!level.isClientSide()) {
                if (cask.addRiceWine()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    boolean sake = cask.getBrew() == Brew.SAKE;
                    String refusal = cask.getStage() == Stage.EMPTY || cask.getStage() == Stage.FERMENTING && sake ? "full"
                            : sake ? "sake_settled" : "not_while_other_for_sake";
                    player.displayClientMessage(Component.translatable(key + refusal, AleCaskBlockEntity.capacity()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean lagerYeast = stack.is(Brewing.LAGER_YEAST.get());
        if (lagerYeast || stack.is(Brewing.BREWERS_YEAST.get())) {
            if (!level.isClientSide()) {
                AleCaskBlockEntity.Pitch pitch = cask.pitch(lagerYeast);
                if (pitch == AleCaskBlockEntity.Pitch.PITCHED) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.3F);
                    player.displayClientMessage(Component.translatable(key + "yeast.pitched", name(cask.getBrew().young())), true);
                } else {
                    player.displayClientMessage(Component.translatable(key + "yeast." + pitch.name().toLowerCase(Locale.ROOT)), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        RareYeast rareYeast = RareYeast.of(stack);
        if (rareYeast != null) {
            if (!level.isClientSide()) {
                RareYeast.Pitch pitch = cask.pitchRareYeast(rareYeast);
                Component yeastName = new ItemStack(rareYeast.item()).getHoverName();
                if (pitch == RareYeast.Pitch.PITCHED) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 1.3F);
                    player.displayClientMessage(Component.translatable(key + "rare_yeast.pitched", yeastName, name(cask.getBrew().young())), true);
                } else {
                    player.displayClientMessage(Component.translatable(key + "rare_yeast." + pitch.name().toLowerCase(Locale.ROOT), yeastName),
                            true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                ItemStack drawn = cask.drawOff();
                if (!drawn.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, drawn));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
                } else {
                    player.displayClientMessage(status(cask), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand skims off the yeast waiting in the cask, if there is some; otherwise it reads the cask. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> yeast = cask.skimYeast();
            if (!yeast.isEmpty()) {
                yeast.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.6F, 1.4F);
            } else {
                player.displayClientMessage(status(cask), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the cask tells a player: how far along it is, how many bottles, and whether the cellar is speeding it up. */
    public static Component status(AleCaskBlockEntity cask) {
        String key = "block.reikosfarming.ale_cask.";
        int percent = Math.round(cask.fraction() * 100);
        Brew brew = cask.getBrew();
        Component status = switch (cask.getStage()) {
            case EMPTY -> Component.translatable(key + "empty");
            case FERMENTING -> brew == Brew.SAKE ? Component.translatable(key + "settling", cask.getBottles(), percent)
                    : Component.translatable(key + "fermenting", cask.getBottles(), name(brew.young()), percent);
            case ALE -> Component.translatable(key + "ready", name(brew.young()), cask.getBottles(), name(brew.aged()), percent);
            case AGED -> Component.translatable(key + "aged", name(brew.aged()), cask.getBottles());
        };
        if (cask.getStage() == Stage.FERMENTING || cask.getStage() == Stage.ALE) {
            if (cask.tooWarm()) {
                status = status.copy().append(" ").append(Component.translatable(key + "too_warm"));
            } else {
                String where = cask.inRootCellar() && cask.inCellar() ? "root_cellar" : cask.inRootCellar() ? "root_cellar_bright"
                        : cask.inCellar() ? "dark" : "bright";
                status = status.copy().append(" ").append(Component.translatable(key + "where." + where));
            }
            if (cask.getStage() == Stage.FERMENTING && brew.isBeer() && !cask.isPitched()) {
                status = status.copy().append(" ").append(Component.translatable(key + "wild_yeast"));
            }
        }
        if (cask.getYeastSteps() > 0 && cask.getStage() != Stage.EMPTY) {
            status = status.copy().append(" ").append(Component.translatable(key + "rare_yeast.better." + cask.getYeastSteps()));
        }
        int yeast = cask.getBrewersYeast() + cask.getLagerYeast();
        if (yeast > 0) {
            status = status.copy().append(" ").append(Component.translatable(key + "yeast_waiting", yeast));
        }
        return status;
    }

    private static Component name(Item item) {
        return item.getDescription();
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask) || cask.getBottles() <= 0) {
            return 0;
        }
        return Math.max(1, cask.getBottles() * 15 / AleCaskBlockEntity.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CaskContents contents = stack.get(Brewing.CASK_CONTENTS.get());
        if (contents != null && !contents.isDry()) {
            Brew brew = contents.brew();
            Component line = switch (contents.stage()) {
                case FERMENTING -> Component.translatable("block.reikosfarming.ale_cask.holds.fermenting", name(brew.young()), contents.bottles());
                case AGED -> Component.translatable("block.reikosfarming.ale_cask.holds.ready", name(brew.aged()), contents.bottles());
                default -> Component.translatable("block.reikosfarming.ale_cask.holds.ready", name(brew.young()), contents.bottles());
            };
            tooltip.add(line.copy().withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("block.reikosfarming.ale_cask.hint").withStyle(ChatFormatting.GRAY));
    }
}
