package io.github.reiko45.reikosfarming.reef;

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

/** A Bucket of Jellyfish: says what kind it is, once there's one scooped up. */
public class JellyfishBucketItem extends MobBucketItem {
    public JellyfishBucketItem(Properties properties) {
        super(ReefLife.JELLYFISH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
    }

    static Item.Properties properties() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    /** The kind in {@code bucket}. One out of the creative menu, that hasn't been scooped up anywhere, is a moon jelly. */
    public static JellyfishEntity.Kind kindIn(ItemStack bucket) {
        return JellyfishEntity.Kind.byName(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().getString("Kind"));
    }

    /** A bucket with one of {@code kind} in it. */
    public static ItemStack of(JellyfishEntity.Kind kind) {
        ItemStack bucket = new ItemStack(ReefLife.JELLYFISH_BUCKET.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind.getSerializedName());
        bucket.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(tag));
        return bucket;
    }

    static Component nameOf(JellyfishEntity.Kind kind) {
        return Component.translatable("entity.reikosfarming.jellyfish." + kind.getSerializedName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).contains("Kind")) {
            tooltip.add(nameOf(kindIn(stack)).copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
