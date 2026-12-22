package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.sealife.HintItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The chalky white bone a cuttlefish floats by, which is what people hang in a birdcage. A hen that's given one to peck at lays her next
 * egg within {@value #LAY_WITHIN} ticks, and it does any bird good ({@link KelpCoast#CUTTLEBONE_BIRDS}).
 */
public class CuttleboneItem extends HintItem {
    public static final int LAY_WITHIN = 200;

    public CuttleboneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(entity instanceof Animal bird) || !bird.getType().is(KelpCoast.CUTTLEBONE_BIRDS)) {
            return InteractionResult.PASS;
        }
        boolean lays = bird instanceof Chicken hen && !hen.isBaby() && hen.eggTime > LAY_WITHIN;
        if (!lays && bird.getHealth() >= bird.getMaxHealth()) {
            return InteractionResult.PASS;
        }
        if (bird.level() instanceof ServerLevel level) {
            if (lays) {
                ((Chicken) bird).eggTime = 1 + bird.getRandom().nextInt(LAY_WITHIN);
            }
            bird.heal(4.0F);
            stack.consume(1, player);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, bird.getX(), bird.getY(0.8), bird.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, bird, SoundEvents.PARROT_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }
}
