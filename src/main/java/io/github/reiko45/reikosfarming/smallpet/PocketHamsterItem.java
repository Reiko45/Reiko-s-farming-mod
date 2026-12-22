package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.critter.PocketPetItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A hamster in the hand. */
public class PocketHamsterItem extends PocketPetItem {
    public PocketHamsterItem(Supplier<? extends EntityType<? extends Mob>> type, Properties properties) {
        super(type, properties);
    }

    /** Which of {@link HamsterEntity#COATS} the hamster has that {@code stack} is. */
    public static int coat(ItemStack stack) {
        CompoundTag tag = KeptAnimal.on(stack);
        return tag == null ? 0 : Math.max(0, HamsterEntity.COATS.indexOf(tag.getString("Variant")));
    }

    /** A hamster that's used to people, in {@code coat}. */
    public static ItemStack of(String coat) {
        ItemStack stack = new ItemStack(SmallPets.POCKET_HAMSTER.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("id", EntityType.getKey(SmallPets.HAMSTER.get()).toString());
        tag.putString("Variant", coat);
        tag.putBoolean("Trusting", true);
        KeptAnimal.putOn(stack, tag, null);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("entity.reikosfarming.hamster.coat." + HamsterEntity.COATS.get(coat(stack))).withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
