package io.github.reiko45.reikosfarming.soil;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Garden Lime (ground limestone) or Garden Sulfur. Spread on dirt, farmland or a crop, it raises (lime) or lowers (sulfur) the pH
 * of the 3x3 patch of soil round it by {@code soilAmendmentPhChange}. Dispensers spread it too.
 */
public class SoilAmendmentItem extends Item {
    /** 1 for lime, which raises the pH; -1 for sulfur, which lowers it. */
    private final int direction;

    public SoilAmendmentItem(int direction, Properties properties) {
        super(properties);
        this.direction = direction;
    }

    /** How far, in hundredths, one of this moves the pH: up for lime, down for sulfur. */
    public int change() {
        return direction * SoilAcidity.amendmentStep();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = SoilAcidity.soilFor(level, context.getClickedPos());
        if (soil == null) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (!SoilAcidity.amend(serverLevel, soil, change(), player)) {
            if (player != null) {
                player.displayClientMessage(Component.translatable(direction > 0 ? "soil.reikosfarming.ph.limit_alkaline"
                        : "soil.reikosfarming.ph.limit_acidic"), true);
            }
            return InteractionResult.CONSUME;
        }
        context.getItemInHand().consume(1, player);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint", SoilAcidity.format(SoilAcidity.amendmentStep()))
                .withStyle(ChatFormatting.GRAY));
    }

    /** Lets dispensers spread lime or sulfur on the soil in front of them (or under the crop in front of them). */
    public static void registerDispenserBehavior(SoilAmendmentItem amendment) {
        DispenserBlock.registerBehavior(amendment, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                BlockPos soil = SoilAcidity.soilFor(source.level(), front);
                setSuccess(soil != null && SoilAcidity.amend(source.level(), soil, amendment.change(), null));
                if (isSuccess()) {
                    stack.shrink(1);
                }
                return stack;
            }
        });
    }
}
