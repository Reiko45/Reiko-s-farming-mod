package io.github.reiko45.reikosfarming.arctic;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Owl Hummock: a low mound of turf and moss, blown clear of snow, with a scrape in the top of it. Put one out in the open where it's
 * cold, and a pair of snowy owls comes to nest on it (see {@link ArcticLife}).
 *
 * <p>Some mornings she lays an egg ({@code snowyOwlEggChance}), up to {@value #MAX_EGGS}; when the clutch has been sat on for a day
 * with no more laid, they hatch.
 */
public class OwlHummockBlock extends Block {
    public static final MapCodec<OwlHummockBlock> CODEC = simpleCodec(OwlHummockBlock::new);
    public static final int MAX_EGGS = 3;
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, MAX_EGGS);
    /** How many grown owls live on one: a pair. */
    public static final int MAX_OWLS = 2;
    /** How many owls there can be round a hummock before there are no more eggs. */
    public static final int CROWD = 6;
    /** How high it is, in blocks. */
    public static final double HEIGHT = 7.0 / 16.0;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 7.0, 16.0);

    public OwlHummockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EGGS, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Where an owl sits on the hummock at {@code pos}. */
    public static Vec3 top(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0, HEIGHT, 0.0);
    }

    // --- Who lives there

    /** The grown owls that live on the hummock at {@code pos}. */
    public static List<SnowyOwlEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(SnowyOwlEntity.class, new AABB(pos).inflate(SnowyOwlEntity.RANGE + 20.0),
                owl -> owl.isAlive() && !owl.isBaby() && pos.equals(owl.getHome()));
    }

    /** {@code owl} makes its home on the hummock at {@code pos}, if there's room for one of its kind: a he and a she. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, SnowyOwlEntity owl) {
        List<SnowyOwlEntity> there = residents(level, pos);
        if (there.size() >= MAX_OWLS || there.stream().anyMatch(other -> other.isMale() == owl.isMale())) {
            return false;
        }
        owl.setHome(pos);
        return true;
    }

    /** Whether owls might come to it: it's cold there, and out in the open. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return Yaks.climate(level, pos) == Yaks.Climate.COLD && level.canSeeSky(pos.above());
    }

    // --- Mornings

    /** The morning on the hummock at {@code pos}: she may lay another egg, or else the ones there are hatch. */
    public static void morning(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof OwlHummockBlock)) {
            return;
        }
        int eggs = state.getValue(EGGS);
        int pair = residents(level, pos).size();
        if (pair == 0) {
            return;
        }
        boolean room = level.getEntitiesOfClass(SnowyOwlEntity.class, new AABB(pos).inflate(24.0)).size() + eggs < CROWD;
        if (pair >= MAX_OWLS && eggs < MAX_EGGS && room && random.nextDouble() < ArcticLife.owlEggChance()) {
            level.setBlockAndUpdate(pos, state.setValue(EGGS, eggs + 1));
        } else if (eggs > 0) {
            hatch(level, pos, state, random);
        }
    }

    /** The whole clutch hatches. Returns how many owlets there are. */
    public static int hatch(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        int eggs = state.getValue(EGGS);
        level.setBlockAndUpdate(pos, state.setValue(EGGS, 0));
        int hatched = 0;
        for (int i = 0; i < eggs; i++) {
            SnowyOwlEntity chick = SnowyOwlEntity.chick(level, random);
            if (chick != null) {
                Vec3 top = top(pos);
                chick.setBaby(true);
                chick.moveTo(top.x + (i - 1) * 0.3, top.y, top.z + (i % 2) * 0.25, random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(chick);
                hatched++;
            }
        }
        if (hatched > 0) {
            level.playSound(null, pos, ArcticLife.OWL_CHICK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        return hatched;
    }

    // --- Looking in

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked at: who lives there and how many eggs there are, or why no one does. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int owls = residents(level, pos).size();
        if (owls > 0) {
            int eggs = level.getBlockState(pos).getValue(EGGS);
            return eggs > 0 ? Component.translatable("block.reikosfarming.owl_hummock.eggs", owls, eggs)
                    : Component.translatable("block.reikosfarming.owl_hummock.lived_on", owls);
        }
        return Component.translatable("block.reikosfarming.owl_hummock." + (isGoodSpot(level, pos) ? "empty"
                : Yaks.climate(level, pos) == Yaks.Climate.COLD ? "covered" : "warm"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.owl_hummock.hint").withStyle(ChatFormatting.GRAY));
    }
}
