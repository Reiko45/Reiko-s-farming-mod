package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** In the heat of the day an animal finds some mud and rolls about in it. */
public class WallowGoal<T extends SafariAnimal & Wallower> extends Goal {
    private final T animal;
    private final int search;
    private final int time;
    @Nullable
    private BlockPos mud;
    private int nextLook;
    private int ticks;
    private int wallowing;

    /**
     * @param search how far off it goes for mud, in blocks
     * @param time   how long it wallows, in ticks
     */
    public WallowGoal(T animal, int search, int time) {
        this.animal = animal;
        this.search = search;
        this.time = time;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The nearest mud {@code animal} can walk to within {@code search} blocks, or null. */
    @Nullable
    public static BlockPos findMud(SafariAnimal animal, ServerLevel level, int search) {
        List<BlockPos> mud = new ArrayList<>();
        BlockPos at = animal.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-search, -4, -search), at.offset(search, 2, search))) {
            if (level.getBlockState(pos).is(Savanna.WALLOWS) && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    && level.getFluidState(pos.above(2)).isEmpty()) {
                mud.add(pos.immutable());
            }
        }
        mud.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (BlockPos pos : mud.subList(0, Math.min(3, mud.size()))) {
            Path way = WayThere.plan(animal, pos.above(), 1);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !animal.wantsMud() || !(animal.level() instanceof ServerLevel level)) {
            return false;
        }
        nextLook = reducedTickDelay(200 + animal.getRandom().nextInt(100));
        mud = findMud(animal, level, search);
        return mud != null;
    }

    @Override
    public boolean canContinueToUse() {
        return mud != null && ticks < 600 && !animal.isFleeing() && animal.getTarget() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        wallowing = 0;
        walk();
    }

    private void walk() {
        if (mud != null) {
            animal.getNavigation().moveTo(mud.getX() + 0.5, mud.getY() + 1.0, mud.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public void tick() {
        if (mud == null || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        double dx = mud.getX() + 0.5 - animal.getX();
        double dz = mud.getZ() + 0.5 - animal.getZ();
        if (wallowing == 0 && dx * dx + dz * dz > 1.8 * 1.8) {
            if (animal.getNavigation().isDone() && !animal.closeIn(Vec3.atBottomCenterOf(mud.above())) && ticks % 10 == 0) {
                walk();
            }
            return;
        }
        animal.getNavigation().stop();
        animal.setWallowing(true);
        if (wallowing++ % 12 == 0) {
            animal.playSound(SoundEvents.MUD_STEP, 1.0F, 0.7F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(mud)), animal.getX(), animal.getY() + 0.3,
                    animal.getZ(), 16, animal.getBbWidth() * 0.47, 0.2, animal.getBbWidth() * 0.47, 0.1);
        }
        if (wallowing >= time) {
            animal.getMuddy();
            mud = null;
        }
    }

    @Override
    public void stop() {
        animal.setWallowing(false);
        animal.getNavigation().stop();
        mud = null;
    }
}
