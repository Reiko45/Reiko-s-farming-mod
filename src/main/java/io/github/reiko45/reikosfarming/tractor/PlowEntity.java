package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** A plow on a Farm Tractor. Lowered, it tills a strip three blocks wide into farmland as the tractor is driven forward. */
public class PlowEntity extends AttachmentEntity {
    public PlowEntity(EntityType<? extends PlowEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return ModRegistries.PLOW.get();
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.HOE_TILL;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.plow.lowered");
    }

    /** Just behind the moldboards. */
    @Override
    public double rearHitch() {
        return 6.0 / 16.0;
    }

    /** Turns the ground at {@code ground} into farmland, clearing grass and flowers off it, if it can and may. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockState soil = level.getBlockState(ground);
        if (!soil.is(ModTags.Blocks.PLOWABLE)) {
            return false;
        }
        BlockPos above = ground.above();
        BlockState cover = level.getBlockState(above);
        boolean plowUnder = !cover.isAir();
        if (plowUnder && !isPlowedUnder(cover)) {
            return false; // crops, saplings, anything solid: left alone
        }
        if (!mayChange(level, ground, driver) || plowUnder && !mayChange(level, above, driver)) {
            return false;
        }
        if (plowUnder) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState();
        level.setBlock(ground, farmland, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(driver, farmland));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), ground.getX() + 0.5, ground.getY() + 1.0,
                ground.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        // Breaking new ground turns up stones now and then.
        io.github.reiko45.reikosfarming.fieldstone.StonyGround.turnUp(level, ground, random);
        return true;
    }

    /** Plants a plow turns under: grass, ferns and small flowers. Never crops. */
    public static boolean isPlowedUnder(BlockState cover) {
        if (!cover.getFluidState().isEmpty() || cover.hasBlockEntity()) {
            return false;
        }
        return cover.is(BlockTags.SMALL_FLOWERS)
                || cover.canBeReplaced() && !cover.is(Blocks.LIGHT) && !cover.is(BlockTags.FIRE) && !cover.is(Blocks.STRUCTURE_VOID);
    }
}
