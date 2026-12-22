package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.PocketPetItem;
import io.github.reiko45.reikosfarming.teahouse.TeapotBlock;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** A dormouse asleep in the hand. It goes on sleeping wherever it's put down, by day at least. Don't try to put it in the teapot. */
public class SleepingDormouseItem extends PocketPetItem {
    /** How many lines of its song it knows. */
    public static final int LINES = 3;

    public SleepingDormouseItem(Supplier<? extends EntityType<? extends Mob>> type, Properties properties) {
        super(type, properties);
    }

    @Override
    protected void putDown(Mob pet, @Nullable Player player) {
        if (pet instanceof DormouseEntity dormouse && DormouseEntity.sleepsNow(dormouse.level(), dormouse.blockPosition())) {
            dormouse.setAsleep(true);
        }
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (!(context.getLevel().getBlockState(pos).getBlock() instanceof TeapotBlock)) {
            return super.onItemUseFirst(stack, context);
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
            context.getPlayer().displayClientMessage(Component.translatable("item.reikosfarming.sleeping_dormouse.teapot." + level.random.nextInt(LINES)), true);
            level.playSound(null, pos, Woodlands.DORMOUSE_SQUEAK.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
            level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 1.0);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }
}
