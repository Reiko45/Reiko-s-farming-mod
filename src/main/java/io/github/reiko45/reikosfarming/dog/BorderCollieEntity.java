package io.github.reiko45.reikosfarming.dog;

import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A Border Collie: a quick, sleek sheepdog from the windswept hills. It's a Farm Dog in all it does, and better with
 * sheep, goats, alpacas, ducks and geese ({@code reikosfarming:border_collie_herds}): it gathers them from twice as far,
 * drives twice the flock at once, and moves them on faster. It ranges wider too, its field half as big again as a Farm
 * Dog's. Driving a flock, it creeps low behind them and holds them with its stare.
 */
public class BorderCollieEntity extends FarmDogEntity {
    /** How it herds its own kind: twelve at a time, gathered from 8 blocks round, at a brisk walk. */
    public static final Herder WITH_FLOCKS = new Herder(12, 8.0, 1.4);
    /** How much wider its field is than a Farm Dog's. */
    public static final float FIELD_SCALE = 1.5F;
    private static final List<DogCoat> COATS = List.of(DogCoat.BLACK_AND_WHITE, DogCoat.RED_AND_WHITE, DogCoat.BLUE_MERLE,
            DogCoat.TRICOLOUR);

    public BorderCollieEntity(EntityType<? extends BorderCollieEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    public TagKey<EntityType<?>> specialty() {
        return HerdingDogs.BORDER_COLLIE_HERDS;
    }

    @Override
    public Herder herderFor(Entity animal) {
        return isBestWith(animal) ? WITH_FLOCKS : Herder.FARM_DOG;
    }

    @Override
    public int fieldRadius() {
        return Math.round(FarmDogs.fieldRadius() * FIELD_SCALE);
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    /** Black and white, most often; red and white or blue merle now and then; tricolour least. */
    @Override
    protected DogCoat randomCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? DogCoat.BLACK_AND_WHITE : roll < 7 ? DogCoat.RED_AND_WHITE : roll < 9 ? DogCoat.BLUE_MERLE : DogCoat.TRICOLOUR;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.border_collie";
    }
}
