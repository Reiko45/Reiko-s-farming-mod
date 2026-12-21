package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * What ostriches, emus and rheas have in common: they're cocks or hens, the hens lay a giant egg every day or two (into a Nesting
 * Box nearby if there's one with room, or on the ground; a rhea hen gives hers to a cock to sit on, see {@link RheaEntity}), they
 * shed a feather or plume now and then, and they bound over an ordinary fence when they're spooked or unhappy
 * ({@link FenceLeaper}). Like other farm animals they get hungry, have moods and can fall sick ({@link AnimalCare}): a happy hen
 * lays two eggs now and then, and a sick bird gives nothing. Ostriches come in breeds ({@link Breeds}): an African Black sheds
 * its plumes twice as often, and a Blue-Necked hen lays half again as often.
 */
public abstract class RatiteEntity extends Animal {
    private static final EntityDataAccessor<Boolean> DATA_HEN = SynchedEntityData.defineId(RatiteEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(RatiteEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks until a hen lays her next egg. */
    public int eggTime;
    /** Ticks until it sheds its next feather. */
    public int featherTime;
    protected final FenceLeaper leaper = new FenceLeaper(this);

    protected RatiteEntity(EntityType<? extends RatiteEntity> type, Level level) {
        super(type, level);
        this.eggTime = nextEggTime(random);
        this.featherTime = nextFeatherTime(random);
    }

    /** The wait before a hen's next egg. */
    protected abstract int nextEggTime(RandomSource random);

    /** One of its giant eggs. */
    protected abstract ItemStack egg();

    /** {@code count} of the feathers (or plumes) it sheds. */
    protected abstract ItemStack feathers(int count);

    protected int nextFeatherTime(RandomSource random) {
        return random.nextInt(12000) + 12000;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEN, true);
        builder.define(DATA_LEAPING, false);
    }

    /** Whether it's in the air over a fence right now (synced, for its pose). */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    /** Whether it's a hen, who lays; a cock doesn't. */
    public boolean isHen() {
        return entityData.get(DATA_HEN);
    }

    public void setHen(boolean hen) {
        entityData.set(DATA_HEN, hen);
    }

    /** What it uses to bound over fences. */
    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Ratites.FOOD);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
        entityData.set(DATA_LEAPING, leaper.isLeaping());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive() && !isBaby()) {
            if (isHen() && --eggTime <= 0) {
                layEgg();
                eggTime = Breeds.layingTime(this, nextEggTime(random));
            }
            if (--featherTime <= 0) {
                dropFeathers();
                featherTime = Breeds.featherTime(this, nextFeatherTime(random));
            }
        }
    }

    /**
     * Lays a giant egg (two, sometimes, if she's happy): into a Nesting Box nearby if there's one with room, else on the
     * ground. A sick hen, or a cock, lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        if (!isHen()) {
            return 0;
        }
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 0.7F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = egg();
            FarmLedger.recordGoods(this, null, egg);
            if (!placeEgg(egg)) {
                spawnAtLocation(egg);
            }
        }
        gameEvent(GameEvent.ENTITY_PLACE);
        return eggs;
    }

    /**
     * Puts a freshly laid {@code egg} somewhere safe: into a Nesting Box nearby with room (a rhea hen gives it to a cock to sit on
     * first). Returns false if there's nowhere, and it's laid on the ground.
     */
    protected boolean placeEgg(ItemStack egg) {
        return ChickenCoop.layInNest(this, egg);
    }

    /** Whether it's sitting down (a rhea cock on his eggs), for its pose. */
    public boolean isSittingDown() {
        return false;
    }

    /** Drops a feather or plume (two, sometimes, if it's happy; none if it's sick). Returns how many. */
    public int dropFeathers() {
        int count = switch (AnimalCare.produce(this)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        if (count > 0) {
            ItemStack stack = feathers(count);
            FarmLedger.recordGoods(this, null, stack);
            spawnAtLocation(stack);
        }
        return count;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setHen(random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CAMEL_STEP, 0.15F, 1.3F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Hen", isHen());
        tag.putInt("EggLayTime", eggTime);
        tag.putInt("FeatherTime", featherTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Hen")) {
            setHen(tag.getBoolean("Hen"));
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        if (tag.contains("FeatherTime")) {
            featherTime = tag.getInt("FeatherTime");
        }
    }
}
