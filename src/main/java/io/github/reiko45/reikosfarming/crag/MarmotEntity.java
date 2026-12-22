package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A marmot: a fat ground squirrel of the high meadows with a white band across its nose, that lies about in the sun on a fine day
 * and boxes with its friends. See {@link CragAnimals}.
 *
 * <ul>
 *   <li>Its whistle carries: when a sentry sees danger, the bighorn sheep and mountain goats that hear it bolt too, and a snow
 *       leopard that's given away gives up its hunt for the night.</li>
 *   <li>It feels rain coming, and goes in {@value CragAnimals#RAIN_SENSE} ticks before it falls.</li>
 * </ul>
 */
public class MarmotEntity extends BurrowAnimal {
    private static final List<String> COATS = List.of("yellow_bellied", "hoary", "chocolate");

    public MarmotEntity(EntityType<? extends MarmotEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        int roll = random.nextInt(20);
        return roll < 11 ? 0 : roll < 18 ? 1 : 2;
    }

    @Override
    public TagKey<Item> food() {
        return CragAnimals.MARMOT_FOOD;
    }

    @Override
    public TagKey<EntityType<?>> threats() {
        return CragAnimals.MARMOT_THREATS;
    }

    @Override
    public ResourceKey<PoiType> burrowPoi() {
        return CragAnimals.MARMOT_BURROW_POI.getKey();
    }

    @Override
    protected BlockState newBurrow() {
        return CragAnimals.MARMOT_BURROW.get().defaultBlockState();
    }

    @Override
    protected TagKey<Block> diggable() {
        return CragAnimals.MARMOT_DIGGABLE;
    }

    @Override
    protected boolean digs() {
        return CragAnimals.marmotsDig();
    }

    /** It's in by night and in the rain, and in good time before the rain. */
    @Override
    public boolean wantsIn() {
        return !(level() instanceof ServerLevel level) || !CragAnimals.isMarmotWeather(level);
    }

    /** Any fine time of day will do to lie in the sun. */
    @Override
    protected int sunTime() {
        return PondTurtles.fineDay(level()) ? 300 + random.nextInt(400) : 0;
    }

    /** Down go the marmots, up go the sheep and goats, and off goes the leopard. */
    @Override
    protected void raiseAlarm(ServerLevel level, LivingEntity danger) {
        CragAnimals.alarm(level, position(), alarmReach(), danger.position());
        if (danger instanceof SnowLeopardEntity leopard && !leopard.isAsleep()) {
            leopard.seeOff(position());
        }
    }

    @Override
    protected SoundEvent alarmSound() {
        return CragAnimals.MARMOT_WHISTLE.get();
    }

    @Override
    protected SoundEvent digSound() {
        return Squirrels.DIG.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return CragAnimals.MARMOT_CHATTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CragAnimals.MARMOT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CragAnimals.MARMOT_DEATH.get();
    }
}
