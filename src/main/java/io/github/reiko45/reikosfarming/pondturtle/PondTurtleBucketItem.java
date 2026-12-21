package io.github.reiko45.reikosfarming.pondturtle;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

/** A Bucket of Pond Turtle: names the kind of turtle in it (and whether it's a hatchling), once there's one scooped up. */
public class PondTurtleBucketItem extends MobBucketItem {
    public PondTurtleBucketItem(Properties properties) {
        super(PondTurtles.ENTITY.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_TADPOLE, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains("Variant")) {
            MutableComponent kind = Component.translatable("pond_turtle.reikosfarming.variant."
                    + PondTurtleEntity.Variant.byName(tag.getString("Variant")).getSerializedName());
            if (tag.getInt("Age") < 0) {
                kind = Component.translatable("pond_turtle.reikosfarming.hatchling", kind);
            }
            tooltip.add(kind.withStyle(ChatFormatting.GRAY));
        }
    }

    static Item.Properties properties() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }
}
