package io.github.reiko45.reikosfarming.crayfish;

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

/** A Bucket of Crayfish: names the colour of the crayfish in it, once there's one scooped up (a trader's is a surprise). */
public class CrayfishBucketItem extends MobBucketItem {
    public CrayfishBucketItem(Properties properties) {
        super(CrayfishPonds.ENTITY.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains("Variant")) {
            MutableComponent colour = Component.translatable("crayfish.reikosfarming.variant."
                    + CrayfishEntity.Variant.byName(tag.getString("Variant")).getSerializedName());
            if (tag.getInt("Age") < 0) {
                colour = Component.translatable("crayfish.reikosfarming.young", colour);
            }
            tooltip.add(colour.withStyle(ChatFormatting.GRAY));
        }
    }

    static Item.Properties properties() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }
}
