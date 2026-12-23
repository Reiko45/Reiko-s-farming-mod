package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A Corgi: a low, long cattle dog with big ears and short legs, slower than a Farm Dog on its feet. It's a Farm Dog in all
 * it does, and better with cattle of every kind and ponies ({@code reikosfarming:corgi_herds}): it drives more of them at
 * once, gathered from further round, and moves them on faster, and it's a heeler, darting in to nip at their heels to
 * hurry them along. Told to stay, it lies down flat with its back legs stretched out behind.
 */
public class CorgiEntity extends FarmDogEntity {
    /** How it herds its own kind: ten at a time, gathered from 6 blocks round, at a brisk walk. */
    public static final Herder WITH_CATTLE = new Herder(10, 6.0, 1.4);
    private static final List<DogCoat> COATS = List.of(DogCoat.RED_AND_WHITE, DogCoat.SABLE, DogCoat.TRICOLOUR);

    public CorgiEntity(EntityType<? extends CorgiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    public TagKey<EntityType<?>> specialty() {
        return HerdingDogs.CORGI_HERDS;
    }

    @Override
    public Herder herderFor(Entity animal) {
        return isBestWith(animal) ? WITH_CATTLE : Herder.FARM_DOG;
    }

    @Override
    public boolean nipsHeelsOf(Entity animal) {
        return isBestWith(animal);
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    /** Red and white, most often; sable now and then; tricolour least. */
    @Override
    protected DogCoat randomCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? DogCoat.RED_AND_WHITE : roll < 8 ? DogCoat.SABLE : DogCoat.TRICOLOUR;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.corgi";
    }

    @Override
    protected SoundEvent getBarkSound() {
        return Voices.SMALL_DOG_BARK.get();
    }

    /** A small dog's higher bark. */
    @Override
    protected float pitchScale() {
        return 0.92F;
    }
}
