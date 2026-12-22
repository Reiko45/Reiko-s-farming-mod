package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.reef.ClingingAnimal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/** A live sea urchin in the hand. Use it on any side of a block, and it holds on there; a Shucking Knife opens it for its roe. */
public class SeaUrchinItem extends Item {
    private static final String MEALS = "Meals";
    /** How much roe there is in a hungry one, and in one that has had its fill of kelp. */
    public static final int ROE = 1;
    public static final int ROE_WHEN_FULL = 3;
    private final SeaUrchinEntity.Kind kind;

    public SeaUrchinItem(SeaUrchinEntity.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public SeaUrchinEntity.Kind kind() {
        return kind;
    }

    /** {@code urchin} in the hand, with its name, and as well fed as it is. */
    public static ItemStack of(SeaUrchinEntity urchin) {
        ItemStack stack = new ItemStack(KelpCoast.urchinItem(urchin.getKind()));
        if (urchin.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, urchin.getCustomName());
        }
        if (urchin.meals() > 0) {
            setMeals(stack, urchin.meals());
        }
        return stack;
    }

    public static void setMeals(ItemStack stack, int meals) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(MEALS, meals));
    }

    /** How many meals of kelp the one in {@code stack} has had. */
    public static int meals(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(MEALS);
    }

    /** What's in it when it's opened. */
    public static List<ItemStack> opened(ItemStack stack) {
        return List.of(new ItemStack(KelpCoast.UNI.get(), meals(stack) >= SeaUrchinEntity.FULL ? ROE_WHEN_FULL : ROE));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!context.getLevel().getBlockState(pos).isFaceSturdy(context.getLevel(), pos, side)
                || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(pos.relative(side), side, context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            SeaUrchinEntity urchin = KelpCoast.SEA_URCHIN.get().create(level);
            if (urchin == null) {
                return InteractionResult.FAIL;
            }
            ItemStack stack = context.getItemInHand();
            urchin.setKind(kind);
            urchin.setMeals(meals(stack));
            if (stack.has(DataComponents.CUSTOM_NAME)) {
                urchin.setCustomName(stack.getHoverName());
            }
            urchin.setPersistenceRequired();
            urchin.stickTo(ClingingAnimal.onFace(pos, side, context.getClickLocation()), side, context.getRotation());
            level.addFreshEntity(urchin);
            level.playSound(null, urchin.getX(), urchin.getY(), urchin.getZ(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.NEUTRAL, 0.4F, 1.4F);
            stack.consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(meals(stack) >= SeaUrchinEntity.FULL ? "item.reikosfarming.sea_urchin.full" : "item.reikosfarming.sea_urchin.hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
