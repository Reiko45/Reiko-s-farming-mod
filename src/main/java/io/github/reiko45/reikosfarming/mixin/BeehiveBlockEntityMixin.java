package io.github.reiko45.reikosfarming.mixin;

import io.github.reiko45.reikosfarming.bees.BeeQueens;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells {@link BeeQueens} each time a bee comes out of a hive having dropped off its nectar, so an Apiary's Hive Frames
 * fill and its queen's honey trait counts, even when the hive itself is already full of honey.
 */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {
    @Inject(method = "releaseOccupant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Bee;dropOffNectar()V"))
    private static void reikosfarming$nectarDelivered(Level level, BlockPos pos, BlockState state, BeehiveBlockEntity.Occupant occupant,
            List<Entity> storedInHives, BeehiveBlockEntity.BeeReleaseStatus releaseStatus, BlockPos storedFlowerPos,
            CallbackInfoReturnable<Boolean> callback) {
        BeeQueens.onNectarDelivered(level, pos, state);
    }
}
