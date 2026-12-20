package io.github.reiko45.reikosfarming.frog;

import io.github.reiko45.reikosfarming.mixin.TadpoleAccessor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A Pond Lamp's night: it lights at dusk, and every {@code pondLampFeedTime} ticks of darkness the moths and midges it has
 * drawn in feed the pond round it ({@code pondLampRadius} blocks to each side, 3 up or down).
 *
 * <ul>
 *   <li>Every tadpole there eats as if fed a slime ball, and grows that much nearer to a frog.</li>
 *   <li>Each grown frog there that isn't already breeding has a {@code pondLampBreedChance} chance to come into breeding
 *       condition, as if fed: two that do find each other, and one lays frogspawn on the water. That stops once the pond
 *       holds {@code pondLampMaxFrogs} frogs and tadpoles.</li>
 * </ul>
 */
public class PondLampBlockEntity extends BlockEntity {
    /** Ticks between steps. */
    public static final int STEP = 20;
    /** How far up and down the light draws bugs in from. */
    public static final int HEIGHT = 3;

    private int clock;
    /** Ticks of darkness since the pond was last fed. */
    private int dark;

    public PondLampBlockEntity(BlockPos pos, BlockState state) {
        super(FrogPonds.POND_LAMP_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether it's dark out, so the lamp is lit: night in a world with days. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PondLampBlockEntity lamp) {
        if (++lamp.clock >= STEP) {
            lamp.clock = 0;
            lamp.step(STEP, isNight(level));
        }
    }

    /** Lets {@code ticks} pass, by night or by day: it lights or goes out, and feeds the pond once it's been dark long enough. */
    public void step(int ticks, boolean night) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(PondLampBlock.LIT) && state.getValue(PondLampBlock.LIT) != night) {
            server.setBlock(worldPosition, state.setValue(PondLampBlock.LIT, night), Block.UPDATE_ALL);
        }
        if (!night) {
            return;
        }
        dark += ticks;
        if (dark >= FrogPonds.lampFeedTime()) {
            dark = 0;
            feed(server);
        }
        setChanged();
    }

    /** The pond the lamp's bugs come down on. */
    public AABB reach() {
        int radius = FrogPonds.lampRadius();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    public List<Tadpole> tadpoles(ServerLevel level) {
        return level.getEntitiesOfClass(Tadpole.class, reach(), Tadpole::isAlive);
    }

    public List<Frog> frogs(ServerLevel level) {
        return level.getEntitiesOfClass(Frog.class, reach(), Frog::isAlive);
    }

    /** What one feeding did: how many tadpoles ate, and how many frogs came into breeding condition. */
    public record Feeding(int tadpoles, int frogs) {
    }

    /** Feeds the frogs and tadpoles under the lamp once (see the class). */
    public Feeding feed(ServerLevel level) {
        List<Tadpole> tadpoles = tadpoles(level);
        for (Tadpole tadpole : tadpoles) {
            TadpoleAccessor fed = (TadpoleAccessor) tadpole;
            fed.reikosfarming$ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(fed.reikosfarming$ticksLeftUntilAdult()));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, tadpole.getX(), tadpole.getY() + 0.3, tadpole.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        }
        List<Frog> frogs = frogs(level);
        int bred = 0;
        if (frogs.size() + tadpoles.size() < FrogPonds.lampMaxFrogs()) {
            for (Frog frog : frogs) {
                if (frog.getAge() == 0 && frog.canFallInLove() && level.random.nextDouble() < FrogPonds.lampBreedChance()) {
                    frog.setInLove(null);
                    bred++;
                }
            }
        }
        if (!tadpoles.isEmpty() || !frogs.isEmpty()) {
            level.playSound(null, worldPosition, SoundEvents.FROG_EAT, SoundSource.NEUTRAL, 0.5F, 1.2F);
        }
        return new Feeding(tadpoles.size(), bred);
    }

    /** What the lamp is doing, shown above the hotbar when it's right-clicked. */
    public Component status(ServerLevel level) {
        int frogs = frogs(level).size();
        int tadpoles = tadpoles(level).size();
        String key = "block.reikosfarming.pond_lamp." + (isNight(level) ? "night" : "day");
        if (frogs + tadpoles >= FrogPonds.lampMaxFrogs()) {
            key += "_full";
        }
        return Component.translatable(key, frogs, tadpoles, FrogPonds.lampMaxFrogs());
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Dark", dark);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dark = tag.getInt("Dark");
    }
}
