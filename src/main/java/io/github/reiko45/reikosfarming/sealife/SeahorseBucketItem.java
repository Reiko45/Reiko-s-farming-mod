package io.github.reiko45.reikosfarming.sealife;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

/** A Bucket of Seahorse: says what colour it is, and whether it's a he or a she, once there's one scooped up. */
public class SeahorseBucketItem extends MobBucketItem {
    public SeahorseBucketItem(Properties properties) {
        super(SeaLife.SEAHORSE.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    static Item.Properties properties() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains("Colour")) {
            tooltip.add(Component.translatable("entity.reikosfarming.seahorse." + (tag.getBoolean("Male") ? "male" : "female"),
                            Component.translatable("entity.reikosfarming.seahorse." + SeahorseEntity.Colour.byName(tag.getString("Colour")).getSerializedName()))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
