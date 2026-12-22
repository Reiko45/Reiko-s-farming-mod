package io.github.reiko45.reikosfarming.cave;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Cooked Cave Fish. A fish that finds its way by feeling the water move leaves you a little of that: everything alive within
 * {@value #RANGE} blocks shows up, through the walls, for {@code caveFishSenseTime} ticks.
 */
public class CaveFishItem extends Item {
    public static final double RANGE = 24.0;

    public CaveFishItem(Properties properties) {
        super(properties);
    }

    /** Everything alive near {@code eater} glows. Returns how many did. */
    public static int sense(ServerLevel level, LivingEntity eater) {
        int time = CaveAnimals.caveFishSenseTime();
        if (time <= 0) {
            return 0;
        }
        List<LivingEntity> alive = level.getEntitiesOfClass(LivingEntity.class, eater.getBoundingBox().inflate(RANGE),
                entity -> entity != eater && entity.isAlive() && !entity.isSpectator() && entity.distanceToSqr(eater) < RANGE * RANGE);
        alive.forEach(entity -> entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, time, 0, true, false), eater));
        return alive.size();
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (level instanceof ServerLevel server) {
            sense(server, eater);
            server.playSound(null, eater.blockPosition(), CaveAnimals.OLM_STIR.get(), eater.getSoundSource(), 0.7F, 0.8F);
        }
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.cooked_cave_fish.hint").withStyle(ChatFormatting.GRAY));
    }
}
