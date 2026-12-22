package io.github.reiko45.reikosfarming.hotspring;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** A Hot Spring Vent: on the client it steams and bubbles; on the server it cooks the eggs people leave in the water. It keeps nothing. */
public class HotSpringVentBlockEntity extends BlockEntity {
    /** How often it sees to the eggs, in ticks. */
    private static final int STEP = 20;

    public HotSpringVentBlockEntity(BlockPos pos, BlockState state) {
        super(HotSprings.VENT_BLOCK_ENTITY.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, HotSpringVentBlockEntity vent) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.asLong()) % STEP == 0) {
            cookEggs(server, pos);
        }
    }

    /** The eggs that have been in the hot water round the vent at {@code pos} long enough are done. Returns how many. */
    public static int cookEggs(ServerLevel level, BlockPos pos) {
        int cooked = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(HotSprings.RADIUS, HotSprings.HEIGHT, HotSprings.RADIUS),
                one -> one.isAlive() && one.getItem().is(HotSprings.EGGS) && one.getAge() >= HotSprings.EGG_TIME)) {
            if (!HotSprings.isHot(level, item.blockPosition()) && !HotSprings.isHot(level, item.blockPosition().below())) {
                continue;
            }
            int count = item.getItem().getCount();
            item.setItem(new ItemStack(HotSprings.ONSEN_EGG.get(), count));
            cooked += count;
            level.sendParticles(ParticleTypes.CLOUD, item.getX(), item.getY() + 0.3, item.getZ(), 5, 0.1, 0.1, 0.1, 0.01);
            level.playSound(null, item.blockPosition(), HotSprings.BUBBLE.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        }
        return cooked;
    }

    /** Steam off the water round it, and bubbles coming up from the crack. */
    static void clientTick(Level level, BlockPos pos, BlockState state, HotSpringVentBlockEntity vent) {
        RandomSource random = level.getRandom();
        for (int puff = 0; puff < 2; puff++) {
            BlockPos water = pos.offset(random.nextInt(HotSprings.RADIUS * 2 + 1) - HotSprings.RADIUS, 0, random.nextInt(HotSprings.RADIUS * 2 + 1) - HotSprings.RADIUS);
            for (int up = -1; up <= HotSprings.HEIGHT; up++) {
                BlockPos at = water.above(up);
                if (level.getFluidState(at).is(FluidTags.WATER) && level.getBlockState(at.above()).isAir()) {
                    // Mostly thin white wisps, and now and then a thick puff that hangs over the pool, to be seen from far off.
                    int kind = random.nextInt(30);
                    level.addParticle(kind == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : kind < 14 ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE,
                            at.getX() + random.nextDouble(), at.getY() + 0.95, at.getZ() + random.nextDouble(),
                            (random.nextDouble() - 0.5) * 0.01, 0.02 + random.nextDouble() * 0.02, (random.nextDouble() - 0.5) * 0.01);
                    if (random.nextInt(8) == 0) {
                        level.addParticle(ParticleTypes.BUBBLE_POP, at.getX() + random.nextDouble(), at.getY() + 0.9, at.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
                    }
                    break;
                }
            }
        }
        if (level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05,
                        pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.03, 0.0);
            }
            if (random.nextInt(140) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, HotSprings.BUBBLE.get(), SoundSource.BLOCKS,
                        0.5F + random.nextFloat() * 0.3F, 0.8F + random.nextFloat() * 0.3F, false);
            }
        }
    }
}
