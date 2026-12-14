package io.github.reiko45.reikosfarming.florist;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;

/**
 * A row of cut flowers in the field. It grows like wheat, in eight steps drawn in four stages (a seedling, a leafy clump, buds,
 * full bloom), from its seeds, bulb or tuber on farmland. Being a plain {@link CropBlock} in {@code #minecraft:crops} lets
 * right-click harvest, sickles, the Auto-Harvester, the Farm Golem, watering, fertilizer, bees and diseases all work on it.
 *
 * <p>Cut with shears in full bloom, it gives {@value #SHEARS_BLOOMS} blooms and goes back to buds, without being dug up and
 * replanted: cut-and-come-again, as florists grow them.
 */
public class CutFlowerCropBlock extends CropBlock {
    /** Blooms cut with shears. */
    public static final int SHEARS_BLOOMS = 3;
    /** The age a plant cut with shears goes back to: in bud. */
    public static final int CUT_BACK_AGE = 5;

    private final CutFlowerKind kind;
    private final Supplier<? extends ItemLike> seeds;
    private final Supplier<? extends ItemLike> bloom;

    public CutFlowerCropBlock(Properties properties, CutFlowerKind kind, Supplier<? extends ItemLike> seeds, Supplier<? extends ItemLike> bloom) {
        super(properties);
        this.kind = kind;
        this.seeds = seeds;
        this.bloom = bloom;
    }

    public CutFlowerKind kind() {
        return kind;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Which of the four drawn stages an age (0 to 7) shows: a seedling, a leafy clump, in bud, in bloom. */
    public static int stage(int age) {
        return age >= MAX_AGE ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(Tags.Items.TOOLS_SHEAR) || !isMaxAge(state)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (level instanceof ServerLevel serverLevel) {
            cut(serverLevel, pos, state, player);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Cuts the blooms off a plant in full bloom, leaving it in bud. Returns false if it isn't in bloom. */
    public boolean cut(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (!isMaxAge(state)) {
            return false;
        }
        Block.popResource(level, pos, new ItemStack(bloom.get(), SHEARS_BLOOMS));
        BlockState cut = getStateForAge(CUT_BACK_AGE);
        level.setBlock(pos, cut, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, cut));
        level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.2F);
        return true;
    }
}
