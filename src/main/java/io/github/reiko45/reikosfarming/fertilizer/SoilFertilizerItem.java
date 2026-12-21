package io.github.reiko45.reikosfarming.fertilizer;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Growth, Quality or Yield Fertilizer. Use it on farmland, or on a crop, to work it into the 3×3
 * of farmland around it for the next few harvests (see {@link SoilFertilizers}). Dispensers can
 * use it on the farmland in front of them, or under the crop in front of them.
 */
public class SoilFertilizerItem extends Item {
    private final FertilizerType type;

    public SoilFertilizerItem(FertilizerType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public FertilizerType type() {
        return type;
    }

    /** How far round where it's used it reaches: 1 for the usual 3×3 of farmland. */
    public int radius() {
        return SoilFertilizers.RADIUS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = SoilFertilizers.soilFor(level, context.getClickedPos());
        if (soil == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!SoilFertilizers.fertilize((ServerLevel) level, soil, type, context.getPlayer(), radius())) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() == null || !context.getPlayer().hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming." + type.getSerializedName() + "_fertilizer.hint",
                Config.FERTILIZER_HARVESTS.get()).withStyle(ChatFormatting.GRAY));
    }

    /** Lets dispensers fertilize the farmland in front of them (or under the crop in front of them). */
    public static void registerDispenserBehavior(SoilFertilizerItem fertilizer) {
        DispenserBlock.registerBehavior(fertilizer, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                BlockPos soil = SoilFertilizers.soilFor(source.level(), front);
                setSuccess(soil != null && SoilFertilizers.fertilize(source.level(), soil, fertilizer.type(), null, fertilizer.radius()));
                if (isSuccess()) {
                    stack.shrink(1);
                }
                return stack;
            }
        });
    }
}
