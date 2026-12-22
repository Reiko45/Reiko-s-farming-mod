package io.github.reiko45.reikosfarming.cave;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

/** A Bucket of Salamander or of Olm: says which kind is in it, once there's one scooped up. */
public class CritterBucketItem extends MobBucketItem {
    private final EntityType<? extends CaveCritter> critter;

    public CritterBucketItem(EntityType<? extends CaveCritter> critter, Properties properties) {
        super(critter, Fluids.WATER, SoundEvents.BUCKET_EMPTY_AXOLOTL, properties);
        this.critter = critter;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains("Kind")) {
            tooltip.add(Component.translatable(critter.getDescriptionId() + "." + tag.getString("Kind")).withStyle(ChatFormatting.GRAY));
        }
    }
}
