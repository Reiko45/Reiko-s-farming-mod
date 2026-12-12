package io.github.reiko45.reikosfarming.soil;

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
 * Vermicompost: worm castings from a Worm Composter. Use it on farmland, or on a crop, to make the
 * 3×3 of farmland around it rich for the next few harvests (see {@link RichSoil}). Dispensers can
 * spread it too. A Compost Tea Brewer can also steep it into tea, like Fertilizer.
 */
public class VermicompostItem extends Item {
    public VermicompostItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = RichSoil.soilFor(level, context.getClickedPos());
        if (soil == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!RichSoil.enrich((ServerLevel) level, soil, context.getPlayer())) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() == null || !context.getPlayer().hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.vermicompost.hint", RichSoil.harvests()).withStyle(ChatFormatting.GRAY));
    }

    /** Lets dispensers spread Vermicompost on the farmland in front of them (or under the crop in front of them). */
    public static void registerDispenserBehavior(VermicompostItem vermicompost) {
        DispenserBlock.registerBehavior(vermicompost, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
                BlockPos soil = RichSoil.soilFor(source.level(), front);
                setSuccess(soil != null && RichSoil.enrich(source.level(), soil, null));
                if (isSuccess()) {
                    stack.shrink(1);
                }
                return stack;
            }
        });
    }
}
